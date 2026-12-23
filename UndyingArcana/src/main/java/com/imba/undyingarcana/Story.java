package com.imba.undyingarcana;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.stats.StatList;
import net.minecraft.stats.StatisticsManagerServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * The story, per player: Nell's scenes, the ten last breaths and what the bosses say. Death was torn into ten breaths and
 * each regional boss keeps one. The breaths are read from the Bestiary, so bosses beaten before the story count too.
 * It gives no power and holds nothing back: a scene that is missed or broken off comes again another evening.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class Story {
    static final int LANTERN = 0, MOON = 1, BREATH = 2, GATE = 3, SONG = 4, QUESTION = 5, COUNT = 6;
    static final int FULL = 0, JOURNAL = 1, OFF = 2;
    /** Client requests, sent as quest actions. */
    static final int OP_FINISH = 11, OP_MODE = 12, OP_ROOM = 13, OP_LEAVE = 14;
    /** Dusk: before most of the dead are up. */
    static final int FROM = 11500, UNTIL = 13500;
    static final int STAY = 3600, SAFE = 24;
    /** What her lines take up: the swamp came first, she waited in vain before, the player fell often or never, "are you one of them?". */
    static final int ALT = 1, LATE = 2, DEATHS = 4, NEVER = 8, BITES = 16;
    /** More of them: other breaths came first, three or more, all ten, firewood was brought, "whose funeral?" was asked. */
    static final int SOME = 32, MANY = 64, WOOD = 128, ASKED = 4096, ALL = 8192;
    /** Above this bit stands whose breath came first, as its place in KEEPERS plus one. */
    static final int FIRST = 8;
    /** How many breaths open the scene at the gate and the one with the question. */
    static final int FOR_GATE = 3, FOR_QUESTION = 6;
    private static final int OFTEN = 3;
    private static final String TAG = "ua_story";
    /** Who keeps a breath. */
    static final List<String> KEEPERS = Arrays.asList("plague_mother", "bone_colossus", "frost_lich", "infernal_brute", "crimson_matriarch",
            "thunder_warden", "gale_sovereign", "mirror_lich", "fallen_seraph", "void_stalker");
    /** Bosses that speak and leave a memory. */
    static final Set<String> VOICED = new HashSet<String>(KEEPERS);

    private Story() {
    }

    static NBTTagCompound data(EntityPlayer p) {
        NBTTagCompound root = p.getEntityData();
        if (!root.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) {
            root.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        NBTTagCompound pp = root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!pp.hasKey(TAG)) {
            pp.setTag(TAG, new NBTTagCompound());
        }
        return pp.getCompoundTag(TAG);
    }

    static boolean on(World w) {
        return Stats.on(w) && Quests.on(w);
    }

    static int mode(EntityPlayer p) {
        return data(p).getInteger("mode");
    }

    /** One bit for each keeper beaten, in the order of KEEPERS. */
    static int breaths(EntityPlayer p) {
        int bits = 0;
        for (int i = 0; i < KEEPERS.size(); ++i) {
            bits |= BossBestiary.kills(p, KEEPERS.get(i)) > 0 ? 1 << i : 0;
        }
        return bits;
    }

    /** Whose breath came back first. Bosses beaten before the story are taken in the order of KEEPERS. */
    static String first(EntityPlayer p) {
        String f = data(p).getString("first");
        for (int i = 0; f.isEmpty() && i < KEEPERS.size(); ++i) {
            f = BossBestiary.kills(p, KEEPERS.get(i)) > 0 ? KEEPERS.get(i) : "";
        }
        return f;
    }

    /** What the lines of a scene take up. Once it was told it stays as it was told, for reading it again. */
    static int facts(EntityPlayer p, int scene) {
        NBTTagCompound d = data(p);
        if (seen(p, scene)) {
            return d.getInteger("facts_" + scene);
        }
        int n = deaths(p, scene), got = Integer.bitCount(breaths(p));
        return more(p, scene, got) | (scene == MOON && BossBestiary.kills(p, "plague_mother") > 0 || scene == BREATH && first(p).equals("plague_mother") ? ALT : 0)
                | (d.getInteger("visits") > 1 ? LATE : 0) | (n >= OFTEN ? DEATHS : n == 0 ? NEVER : 0) | (d.getString("said_" + LANTERN).startsWith("b") ? BITES : 0);
    }

    private static int more(EntityPlayer p, int scene, int got) {
        String said = data(p).getString("said_" + MOON);
        switch (scene) {
            case MOON:
                return got > 0 ? SOME : 0;
            case BREATH:
                return (got > 1 ? SOME : 0) | (got >= FOR_GATE ? MANY : 0) | KEEPERS.indexOf(first(p)) + 1 << FIRST;
            case GATE:
                return hasWood(p) ? WOOD : 0;
            case SONG:
            case QUESTION:
                // the fire stays lit once the wood was there
                return (seen(p, GATE) ? data(p).getInteger("facts_" + GATE) & WOOD : 0) | (said.startsWith("a") ? ASKED : 0) | (got == KEEPERS.size() ? ALL : 0);
            default:
                return 0;
        }
    }

    private static boolean hasWood(EntityPlayer p) {
        for (net.minecraft.item.ItemStack s : p.inventory.mainInventory) {
            if (!s.isEmpty() && net.minecraft.block.Block.getBlockFromItem(s.getItem()) instanceof net.minecraft.block.BlockLog) {
                return true;
            }
        }
        return false;
    }

    static boolean alt(EntityPlayer p, int scene) {
        return (facts(p, scene) & ALT) != 0;
    }

    /** How often the player died, as far as the scene knows. */
    static int deaths(EntityPlayer p, int scene) {
        if (seen(p, scene)) {
            return data(p).getInteger("deaths_" + scene);
        }
        StatisticsManagerServer s = p instanceof EntityPlayerMP ? ((EntityPlayerMP) p).getStatFile() : null;
        return s == null ? 0 : s.readStat(StatList.DEATHS);
    }

    static boolean seen(EntityPlayer p, int scene) {
        return (data(p).getInteger("seen") & 1 << scene) != 0;
    }

    /**
     * The scene that comes next, or COUNT when there is none left. The first three tell one thing after the other; what
     * follows depends on which bosses fell, so of those the first that may be told goes ahead of one that still waits.
     */
    static int next(EntityPlayer p) {
        int waits = COUNT;
        for (int s = 0; s < COUNT; ++s) {
            if (!seen(p, s)) {
                if (s <= BREATH || ready(p, s)) {
                    return s;
                }
                waits = Math.min(waits, s);
            }
        }
        return waits;
    }

    static boolean ready(EntityPlayer p, int scene) {
        switch (scene) {
            case LANTERN:
                return data(p).getBoolean("dawn") || Stats.level(p) >= 3;
            case MOON:
                return data(p).getBoolean("moon") || Stats.level(p) >= 12;
            case BREATH:
                return breaths(p) != 0;
            case GATE:
                return Integer.bitCount(breaths(p)) >= FOR_GATE;
            case SONG:
                return BossBestiary.kills(p, "crimson_matriarch") > 0;
            case QUESTION:
                return Integer.bitCount(breaths(p)) >= FOR_QUESTION;
            default:
                return false;
        }
    }

    private static void mark(EntityPlayer p, int scene) {
        NBTTagCompound d = data(p);
        d.setInteger("facts_" + scene, facts(p, scene));
        d.setInteger("deaths_" + scene, deaths(p, scene));
        d.removeTag("visits");
        d.setInteger("seen", d.getInteger("seen") | 1 << scene);
        if (scene == MOON) {
            p.sendMessage(new net.minecraft.util.text.TextComponentTranslation("story.undyingarcana.room.open"));
        }
    }

    private static long day(World w) {
        return w.getWorldTime() / 24000L;
    }

    static void moonSurvived(EntityPlayer p) {
        if (on(p.world)) {
            data(p).setBoolean("moon", true);
            if (p instanceof EntityPlayerMP) {
                sync((EntityPlayerMP) p);
            }
        }
    }

    /** What the sky says, and whether Nell should come. */
    static void look(EntityPlayerMP p) {
        World w = p.world;
        if (!on(w)) {
            return;
        }
        meet(p);
        NBTTagCompound d = data(p);
        long t = Math.floorMod(w.getWorldTime(), 24000L);
        if (w.provider.getDimension() == 0 && !d.getBoolean("dawn")) {
            if (t >= 13000L && t < 23000L) {
                d.setBoolean("night", true);
            } else if (t < 11000L && d.getBoolean("night")) {
                d.setBoolean("dawn", true);
                sync(p);
            }
        }
        int s = next(p);
        boolean open = s < COUNT && ready(p, s);
        if (d.getInteger("told") != (open ? s + 1 : 0)) {
            // a level or a breath opened the next scene: the Journal should say so
            d.setInteger("told", open ? s + 1 : 0);
            sync(p);
        }
        if (!open || mode(p) == OFF) {
            return;
        }
        if (mode(p) == JOURNAL) {
            // nobody comes: the scene is simply there to be read
            mark(p, s);
            sync(p);
            return;
        }
        if (t >= FROM && t < UNTIL && d.getLong("came") != day(w) + 1L && calm(p) && EntityNell.of(p) == null) {
            BlockPos at = spot(p);
            if (at != null) {
                // once an evening, whether they talk or not
                d.setLong("came", day(w) + 1L);
                d.setInteger("visits", d.getInteger("visits") + 1);
                EntityNell.come(p, s, at);
            }
        }
    }

    /** Whether Nell is with this player or may still come this evening. */
    static boolean expects(EntityPlayer p) {
        if (EntityNell.of(p) != null) {
            return true;
        }
        int s = next(p);
        return s < COUNT && ready(p, s) && mode(p) == FULL && on(p.world) && p.world.getWorldTime() % 24000L < UNTIL && data(p).getLong("came") != day(p.world) + 1L;
    }

    /** The evening's world event waits until the talk is over: its title and noise would drown her out. */
    static boolean holdsEvening(World w) {
        for (EntityPlayer p : w.playerEntities) {
            if (p instanceof EntityPlayerMP && expects(p)) {
                return true;
            }
        }
        return false;
    }

    /** At rest, nothing hostile near, no Blood Moon coming up, no world event going on. */
    static boolean calm(EntityPlayerMP p) {
        World w = p.world;
        if (w.provider.getDimension() != 0 || p.isDead || p.isSpectator() || p.isRiding() || p.isPlayerSleeping() || ZombieDirector.isBloodMoonDay(w)) {
            return false;
        }
        WorldEvents.Data v = WorldEvents.data(w);
        if (v.riftActive || v.meteorActive || v.eclipseActive || v.obeliskActive) {
            return false;
        }
        EntityLivingBase by = p.getRevengeTarget();
        if (by != null && by.isEntityAlive() && p.ticksExisted - p.getRevengeTimer() < 200) {
            return false;
        }
        // there is always something in the caves below: only what is outside or sees the player counts
        return w.getEntitiesWithinAABB(EntityLivingBase.class, p.getEntityBoundingBox().grow(SAFE), e -> e instanceof IMob && e.isEntityAlive()
                && (w.canSeeSky(new BlockPos(e.posX, e.posY + e.getEyeHeight(), e.posZ)) || p.canEntityBeSeen(e))).isEmpty();
    }

    /** Open ground under the sky 6 to 10 blocks away, about as high as the player, in front of them if there is any. */
    static BlockPos spot(EntityPlayer p) {
        World w = p.world;
        for (int i = 0; i < 24; ++i) {
            // 0, +15, -15, +30, ... degrees from where the player looks
            double yaw = Math.toRadians(p.rotationYaw + (i % 2 == 0 ? -1 : 1) * ((i + 1) / 2) * 15.0);
            double r = 6.0 + (i * 7 % 5);
            int x = MathHelper.floor(p.posX - Math.sin(yaw) * r), z = MathHelper.floor(p.posZ + Math.cos(yaw) * r);
            for (int dy = 3; dy >= -3; --dy) {
                BlockPos b = new BlockPos(x, MathHelper.floor(p.posY) + dy, z);
                if (!w.isBlockLoaded(b) || !w.getBlockState(b.down()).isSideSolid(w, b.down(), net.minecraft.util.EnumFacing.UP)
                        || w.getBlockState(b).getCollisionBoundingBox(w, b) != null || w.getBlockState(b).getMaterial().isLiquid()
                        || w.getBlockState(b.up()).getCollisionBoundingBox(w, b.up()) != null || !w.canSeeSky(b.up())) {
                    continue;
                }
                return b;
            }
        }
        return null;
    }

    static void act(EntityPlayerMP p, int op, String said, int arg) {
        if (op == OP_LEAVE) {
            // whatever the rules say by now, the way out stays open
            if (StoryRoom.is(p.world)) {
                StoryRoom.leave(p);
            }
            return;
        }
        if (!on(p.world)) {
            return;
        }
        if (op == OP_ROOM) {
            StoryRoom.enter(p);
        } else if (op == OP_MODE) {
            data(p).setInteger("mode", MathHelper.clamp(arg, FULL, OFF));
            EntityNell n = EntityNell.of(p);
            if (n != null && arg != FULL) {
                n.leave();
            }
            sync(p);
        } else if (op == OP_FINISH) {
            EntityNell n = EntityNell.of(p);
            if (n != null && n.scene == arg && !seen(p, arg) && n.getDistanceSq(p) < 144.0) {
                data(p).setString("said_" + arg, said.matches("[ab]{1,4}") ? said : "");
                mark(p, arg);
                n.leave();
                sync(p);
            }
        }
    }

    /** An attack breaks the talk off and she leaves; the scene is not counted as seen. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntityLiving() instanceof EntityPlayerMP && e.getAmount() > 0.0f && e.getSource().getTrueSource() != null) {
            EntityNell n = EntityNell.of((EntityPlayer) e.getEntityLiving());
            if (n != null) {
                n.leave();
                SkillNet.NET.sendTo(SkillNet.MsgStory.close(), (EntityPlayerMP) e.getEntityLiving());
            }
        }
    }

    /** A boss that stands in view for the first time speaks to this player. */
    private static void meet(EntityPlayerMP p) {
        NBTTagCompound d = data(p);
        if (mode(p) != FULL || p.isDead) {
            return;
        }
        for (EntityLSBoss b : p.world.getEntitiesWithinAABB(EntityLSBoss.class, p.getEntityBoundingBox().grow(28.0), e -> e.isEntityAlive() && !e.isLesser())) {
            String id = b.bossId();
            if (VOICED.contains(id) && !d.getBoolean("met_" + id) && BossBestiary.kills(p, id) == 0 && p.canEntityBeSeen(b)) {
                d.setBoolean("met_" + id, true);
                SkillNet.NET.sendTo(SkillNet.MsgStory.line(id + ".meet"), p);
            }
        }
    }

    /** The first time this player beat the boss. */
    static void fell(EntityPlayerMP p, String boss) {
        if (!on(p.world)) {
            return;
        }
        NBTTagCompound d = data(p);
        if (d.getString("first").isEmpty() && KEEPERS.contains(boss)) {
            d.setString("first", first(p));
        }
        if (mode(p) == FULL && VOICED.contains(boss)) {
            SkillNet.NET.sendTo(SkillNet.MsgStory.line(boss + ".fall"), p);
        }
        sync(p);
    }

    static void sync(EntityPlayerMP p) {
        int s = next(p);
        int[] facts = new int[COUNT], deaths = new int[COUNT];
        for (int i = 0; i < COUNT; ++i) {
            facts[i] = seen(p, i) ? facts(p, i) : 0;
            deaths[i] = seen(p, i) ? deaths(p, i) : 0;
        }
        SkillNet.NET.sendTo(SkillNet.MsgStory.state(on(p.world), data(p).getInteger("seen"), facts, deaths, breaths(p), s, s < COUNT && ready(p, s), mode(p)), p);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP) {
            sync((EntityPlayerMP) e.player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof EntityPlayerMP && e.player.ticksExisted % 40 == 19) {
            look((EntityPlayerMP) e.player);
        }
    }
}
