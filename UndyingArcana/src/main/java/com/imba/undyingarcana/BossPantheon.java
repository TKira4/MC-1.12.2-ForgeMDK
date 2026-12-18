package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Boss Pantheon Gauntlet (4-Tier Boss Rush Arena):
 * Activated via Chalice of the Pantheon (craftable or 250c in Shop) or /uapantheon.
 * Chains escalating Bosses back-to-back with intermission heals, Best Clear Time records,
 * guaranteed Boss Trophies, Arcane Enchanted Books, Calamity Essence & Mythic Blueprints!
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class BossPantheon {
    public static Item PANTHEON_CHALICE;

    public static final String[] TIER_NAME = {
            "Pantheon of the Wilds",
            "Pantheon of Elements",
            "Pantheon of Sovereigns",
            "Pantheon of Calamity"
    };
    public static final String[] TIER_ROMAN = {"I", "II", "III", "IV"};
    public static final String[][] ROSTER = {
            {"plague_mother", "bone_colossus", "frost_lich"},
            {"mirror_lich", "crimson_matriarch", "infernal_brute", "gale_sovereign"},
            {"thunder_warden", "fallen_seraph", "void_stalker", "undying_king"},
            {"fallen_seraph", "void_stalker", "thunder_warden", "undying_king", "astral_calamity"}
    };

    private static final class ActiveRun {
        int dim;
        BlockPos center;
        int tier; // 0..3
        int wave; // 0..ROSTER[tier].length-1
        UUID currentBossUuid;
        long startTick;
        long nextSpawnAt;
        long emptySince;
        BossInfoServer bar;
    }

    private static ActiveRun ACTIVE = null;

    private BossPantheon() {
    }

    public static void register(List<Item> all) {
        PANTHEON_CHALICE = new ItemPantheonChalice();
        PANTHEON_CHALICE.setRegistryName("undyingarcana", "pantheon_chalice");
        PANTHEON_CHALICE.setUnlocalizedName("undyingarcana.pantheon_chalice");
        PANTHEON_CHALICE.setCreativeTab(UndyingArcana.TAB);
        PANTHEON_CHALICE.setMaxStackSize(8);
        all.add(PANTHEON_CHALICE);
    }

    public static void reset() {
        clearBar();
        ACTIVE = null;
    }

    private static void clearBar() {
        if (ACTIVE != null && ACTIVE.bar != null) {
            for (EntityPlayerMP p : new ArrayList<EntityPlayerMP>(ACTIVE.bar.getPlayers())) {
                ACTIVE.bar.removePlayer(p);
            }
        }
    }

    public static String start(EntityPlayerMP p, int tier0, boolean consume, ItemStack held) {
        if (p == null || p.world.isRemote) return "Unavailable.";
        if (!Stats.on(p.world)) return "Undying Arcana is disabled in this world.";
        if (p.world.getDifficulty() == EnumDifficulty.PEACEFUL) return "Pantheon cannot run on Peaceful difficulty.";
        if (p.dimension == GateDimension.ID) return "Use the Pantheon Chalice in the Overworld, not inside a Gate.";
        if (ACTIVE != null) return "A Pantheon Gauntlet is already active!";
        int tier = Math.max(0, Math.min(3, tier0));
        if (consume && !p.capabilities.isCreativeMode && held != null && !held.isEmpty()) {
            held.shrink(1);
        }
        ActiveRun r = new ActiveRun();
        r.dim = p.dimension;
        r.center = p.getPosition();
        r.tier = tier;
        r.wave = 0;
        r.startTick = p.world.getTotalWorldTime();
        r.nextSpawnAt = r.startTick + 40L;
        r.emptySince = -1L;
        r.bar = new BossInfoServer(
                new TextComponentString("\u00a76\u2726 " + TIER_NAME[tier] + " \u00a77(Starting...)"),
                tier >= 3 ? BossInfo.Color.PURPLE : BossInfo.Color.YELLOW,
                BossInfo.Overlay.NOTCHED_10);
        ACTIVE = r;

        Fx.sendFar(p.world, Fx.CINE, Fx.HOLY, r.center.getX() + 0.5, r.center.getY(), r.center.getZ() + 0.5, 0.0, 0.0, 0.0, 2.5, 4.0, 32, -1, 72.0);
        p.world.playSound(null, r.center, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.0f, 1.15f);
        for (EntityPlayer pl : nearby(p.world, r.center, 80.0)) {
            pl.sendMessage(new TextComponentString("\u00a76\u00a7l\u2726 PANTHEON GAUNTLET BEGINS! \u00a7eTier "
                    + TIER_ROMAN[tier] + ": " + TIER_NAME[tier] + " \u00a77(" + ROSTER[tier].length + " Bosses)"));
        }
        return null;
    }

    public static void abort(World w, String reason) {
        if (ACTIVE == null) return;
        ActiveRun r = ACTIVE;
        if (w != null && r.currentBossUuid != null && w instanceof WorldServer) {
            Entity e = ((WorldServer) w).getEntityFromUuid(r.currentBossUuid);
            if (e != null && !e.isDead) e.setDead();
        }
        if (w != null) {
            for (EntityPlayer pl : nearby(w, r.center, 96.0)) {
                pl.sendMessage(new TextComponentString("\u00a7c\u2620 Pantheon Gauntlet ended: \u00a77" + reason));
            }
        }
        clearBar();
        ACTIVE = null;
    }

    private static List<EntityPlayer> nearby(World w, BlockPos c, double rad) {
        List<EntityPlayer> out = new ArrayList<EntityPlayer>();
        double r2 = rad * rad;
        for (EntityPlayer p : w.playerEntities) {
            if (!p.isSpectator() && p.isEntityAlive() && p.getDistanceSq(c) <= r2) {
                out.add(p);
            }
        }
        return out;
    }

    private static void spawnWave(WorldServer w, ActiveRun r) {
        String[] list = ROSTER[r.tier];
        if (r.wave >= list.length) {
            complete(w, r);
            return;
        }
        String bossId = list[r.wave];
        EntityLSBoss boss = BossSigil.create(w, bossId);
        boss.markSummoned();
        boss.addTag("ua_pantheon_boss");
        double ang = w.rand.nextDouble() * Math.PI * 2.0;
        double sx = r.center.getX() + 0.5 + Math.cos(ang) * 7.0;
        double sz = r.center.getZ() + 0.5 + Math.sin(ang) * 7.0;
        BlockPos top = w.getTopSolidOrLiquidBlock(new BlockPos(sx, r.center.getY() + 2, sz));
        int sy = Math.abs(top.getY() - r.center.getY()) <= 10 ? top.getY() : r.center.getY() + 1;
        boss.setLocationAndAngles(sx, sy, sz, w.rand.nextFloat() * 360.0f, 0.0f);
        boss.onInitialSpawn(w.getDifficultyForLocation(new BlockPos(sx, sy, sz)), null);
        w.spawnEntity(boss);
        w.addWeatherEffect(new EntityLightningBolt(w, sx, sy, sz, true));
        Fx.sendFar(w, Fx.v(Fx.PILLAR, 1), Fx.ARCANE, sx, sy, sz, 0.0, 1.0, 0.0, 3.0, 2.0, 18, -1, 72.0);
        r.currentBossUuid = boss.getUniqueID();
        r.nextSpawnAt = -1L;

        BossBestiary.Entry e = BossBestiary.byId(bossId);
        String bName = e != null ? e.name : bossId;
        for (EntityPlayer pl : nearby(w, r.center, 80.0)) {
            pl.sendMessage(new TextComponentString("\u00a7e\u2694 Pantheon Wave " + (r.wave + 1) + "/" + list.length
                    + ": \u00a76" + bName + " \u00a77enters the arena!"));
        }
    }

    private static void complete(WorldServer w, ActiveRun r) {
        int sec = Math.max(1, (int) ((w.getTotalWorldTime() - r.startTick) / 20L));
        String timeStr = String.format("%d:%02d", sec / 60, sec % 60);
        String[] list = ROSTER[r.tier];
        String trophyBoss = list[list.length - 1];
        int[] coins = {400, 700, 1200, 2500};
        int[] cores = {2, 3, 5, 6};
        int[] shards = {10, 15, 20, 25};

        Fx.sendFar(w, Fx.CINE, Fx.HOLY, r.center.getX() + 0.5, r.center.getY() + 1.0, r.center.getZ() + 0.5, 0.0, 0.0, 0.0, 3.0, 5.0, 36, -1, 80.0);
        for (EntityPlayer pl : nearby(w, r.center, 80.0)) {
            NBTTagCompound d = Stats.data(pl);
            String bkey = "ua_pan_best_" + r.tier;
            int prev = d.getInteger(bkey);
            boolean record = (prev <= 0 || sec < prev);
            if (record) d.setInteger(bkey, sec);

            Coins.add(pl, coins[r.tier]);
            Econ.give(pl, new ItemStack(ModItems.MYTHIC_CORE, cores[r.tier]));
            Econ.give(pl, new ItemStack(ModItems.RELIC_SHARD, shards[r.tier]));
            Econ.give(pl, BossTrophy.stackOf(trophyBoss));
            Econ.give(pl, ArcaneEnchants.randomBook(w.rand));
            if (r.tier == 1) {
                Econ.give(pl, Shop.stack("relic:" + Relics.shopDef(w.rand).id + ":3"));
            } else if (r.tier == 2) {
                Econ.give(pl, new ItemStack(ModItems.CALAMITY_ESSENCE, 1));
                ItemStack mbp = MythicItems.randomMythicBlueprint(w.rand);
                if (!mbp.isEmpty()) Econ.give(pl, mbp);
            } else if (r.tier >= 3) {
                Econ.give(pl, new ItemStack(ModItems.CALAMITY_ESSENCE, 3));
                Econ.give(pl, new ItemStack(MythicItems.MYTHIC_HEART_STONE, 1));
                Econ.give(pl, ArcaneEnchants.randomBook(w.rand));
                ItemStack mbp = MythicItems.randomMythicBlueprint(w.rand);
                if (!mbp.isEmpty()) Econ.give(pl, mbp);
            }
            Fx.sound(pl, "minecraft:ui.toast.challenge_complete", 1.0f, 1.1f);
            pl.sendMessage(new TextComponentString("\u00a76\u00a7l\u2726 PANTHEON CLEARED! \u00a7e" + TIER_NAME[r.tier]
                    + " \u00a7fin \u00a7b" + timeStr + (record ? " \u00a7a[NEW RECORD!]" : "")));
            pl.sendMessage(new TextComponentString("\u00a7eRewards: +" + coins[r.tier] + "c, " + cores[r.tier]
                    + " Mythic Cores, " + shards[r.tier] + " Shards, Boss Trophy & Arcane Enchant Book"
                    + (r.tier >= 2 ? " + Calamity Essence & Mythic Blueprint!" : "!")));
        }
        clearBar();
        ACTIVE = null;
    }

    @SubscribeEvent
    public static void onBossDeath(LivingDeathEvent e) {
        if (ACTIVE == null || e.getEntityLiving() == null || e.getEntityLiving().world.isRemote) return;
        EntityLivingBase dead = e.getEntityLiving();
        if (ACTIVE.currentBossUuid == null || !ACTIVE.currentBossUuid.equals(dead.getUniqueID())) return;
        ActiveRun r = ACTIVE;
        r.currentBossUuid = null;
        r.wave++;
        int total = ROSTER[r.tier].length;
        if (r.wave >= total) {
            if (dead.world instanceof WorldServer) {
                complete((WorldServer) dead.world, r);
            }
            return;
        }
        r.nextSpawnAt = dead.world.getTotalWorldTime() + 80L; // 4s intermission
        for (EntityPlayer pl : nearby(dead.world, r.center, 80.0)) {
            pl.heal(pl.getMaxHealth() * 0.50f);
            Power.setMana(pl, Power.maxMana(pl));
            Power.setFocus(pl, Power.maxFocus(pl));
            if (pl instanceof EntityPlayerMP) Power.sync((EntityPlayerMP) pl, true);
            Fx.sound(pl, ModSounds.id("wayshrine_bless"), 0.85f, 1.2f);
            pl.sendStatusMessage(new TextComponentString("\u00a7a\u2714 Boss Defeated! Restored +50% HP & Full Mana. Next Boss in 4s..."), true);
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        if (ACTIVE == null || e.phase != TickEvent.Phase.END || e.world.isRemote) return;
        if (e.world.provider.getDimension() != ACTIVE.dim || !(e.world instanceof WorldServer)) return;
        WorldServer w = (WorldServer) e.world;
        ActiveRun r = ACTIVE;
        long now = w.getTotalWorldTime();

        // Timeout after 18 minutes
        if (now - r.startTick > 21600L) {
            abort(w, "Time limit expired (18 min).");
            return;
        }
        // Check players in arena
        List<EntityPlayer> inArena = nearby(w, r.center, 84.0);
        if (inArena.isEmpty()) {
            if (r.emptySince < 0L) r.emptySince = now;
            if (now - r.emptySince > 600L) {
                abort(w, "All challengers left the arena.");
                return;
            }
        } else {
            r.emptySince = -1L;
        }

        // Spawn next boss if intermission finished
        if (r.currentBossUuid == null && r.nextSpawnAt > 0L && now >= r.nextSpawnAt) {
            spawnWave(w, r);
        } else if (r.currentBossUuid != null && now % 40 == 0) {
            Entity b = w.getEntityFromUuid(r.currentBossUuid);
            if (b == null || b.isDead) {
                r.currentBossUuid = null;
                r.wave++;
                r.nextSpawnAt = now + 40L;
            }
        }

        // Update BossInfo bar every 10 ticks
        if (now % 10 == 0 && ACTIVE != null) {
            int total = ROSTER[r.tier].length;
            int sec = Math.max(0, (int) ((now - r.startTick) / 20L));
            String curBoss = r.wave < total ? ROSTER[r.tier][r.wave] : "";
            BossBestiary.Entry be = BossBestiary.byId(curBoss);
            String bn = be != null ? be.name : curBoss;
            r.bar.setName(new TextComponentString("\u00a76\u2726 Pantheon " + TIER_ROMAN[r.tier]
                    + " \u00b7 Wave " + Math.min(total, r.wave + 1) + "/" + total
                    + (bn.isEmpty() ? "" : ": \u00a7e" + bn)
                    + String.format(" \u00a77(%d:%02d)", sec / 60, sec % 60)));
            r.bar.setPercent(Math.max(0.0f, Math.min(1.0f, 1.0f - (float) r.wave / (float) total)));
            for (EntityPlayerMP p : new ArrayList<EntityPlayerMP>(r.bar.getPlayers())) {
                if (!inArena.contains(p)) r.bar.removePlayer(p);
            }
            for (EntityPlayer pl : inArena) {
                if (pl instanceof EntityPlayerMP && !r.bar.getPlayers().contains(pl)) {
                    r.bar.addPlayer((EntityPlayerMP) pl);
                }
            }
        }
    }

    public static final class ItemPantheonChalice extends Item {
        @Override
        public EnumRarity getRarity(ItemStack s) {
            return EnumRarity.EPIC;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean hasEffect(ItemStack s) {
            return true;
        }

        private static int tierOf(ItemStack s) {
            return s.hasTagCompound() ? Math.max(0, Math.min(3, s.getTagCompound().getInteger("ua_pan_tier"))) : 0;
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack st = p.getHeldItem(hand);
            if (!w.isRemote && p instanceof EntityPlayerMP) {
                int tier = tierOf(st);
                if (p.isSneaking()) {
                    int next = (tier + 1) % 4;
                    NBTTagCompound tag = st.hasTagCompound() ? st.getTagCompound() : new NBTTagCompound();
                    tag.setInteger("ua_pan_tier", next);
                    st.setTagCompound(tag);
                    Fx.sound(p, "minecraft:block.note.chime", 0.75f, 1.0f + 0.15f * next);
                    p.sendStatusMessage(new TextComponentString("\u00a76\u2726 Pantheon Selected: \u00a7eTier "
                            + TIER_ROMAN[next] + " — " + TIER_NAME[next] + " \u00a77(" + ROSTER[next].length + " Bosses)"), true);
                } else {
                    String err = BossPantheon.start((EntityPlayerMP) p, tier, true, st);
                    if (err != null) {
                        p.sendStatusMessage(new TextComponentString("\u00a7c" + err), true);
                    }
                }
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, st);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, @Nullable World w, List<String> tip, ITooltipFlag flag) {
            int t = tierOf(s);
            tip.add("\u00a76\u2726 Boss Rush Gauntlet Chalice");
            tip.add("\u00a7eSelected: \u00a7fTier " + TIER_ROMAN[t] + " — " + TIER_NAME[t] + " \u00a77(" + ROSTER[t].length + " Bosses)");
            tip.add("\u00a7bRight-Click: \u00a77Begin Boss Rush Gauntlet here");
            tip.add("\u00a7bShift + Right-Click: \u00a77Cycle Pantheon Tier (I \u2192 IV)");
            tip.add("\u00a78Drops Boss Trophies, Arcane Enchant Books & Mythic loot.");
        }
    }

    public static final class Command extends CommandBase {
        @Override
        public String getName() {
            return "uapantheon";
        }

        @Override
        public String getUsage(ICommandSender sender) {
            return "/uapantheon <start 1-4|stop|best>";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 2;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            if (!(sender instanceof EntityPlayerMP)) {
                sender.sendMessage(new TextComponentString("Players only."));
                return;
            }
            EntityPlayerMP p = (EntityPlayerMP) sender;
            String sub = args.length > 0 ? args[0].toLowerCase() : "best";
            if ("stop".equals(sub)) {
                BossPantheon.abort(p.world, "Stopped by command.");
                return;
            }
            if ("start".equals(sub)) {
                int tier = args.length > 1 ? Math.max(1, Math.min(4, parseInt(args[1]))) - 1 : 0;
                String err = BossPantheon.start(p, tier, false, ItemStack.EMPTY);
                if (err != null) p.sendMessage(new TextComponentString("\u00a7c" + err));
                return;
            }
            NBTTagCompound d = Stats.data(p);
            p.sendMessage(new TextComponentString("\u00a76\u2726 Pantheon Best Clear Times:"));
            for (int i = 0; i < 4; ++i) {
                int s = d.getInteger("ua_pan_best_" + i);
                String t = s > 0 ? String.format("\u00a7a%d:%02d", s / 60, s % 60) : "\u00a78Not cleared";
                p.sendMessage(new TextComponentString("  \u00a7eTier " + TIER_ROMAN[i] + " (" + TIER_NAME[i] + "): " + t));
            }
        }
    }
}
