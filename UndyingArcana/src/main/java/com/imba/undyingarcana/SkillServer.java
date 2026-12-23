/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.ArmoryMoves;
import com.imba.undyingarcana.Catalyst;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.GunLogic;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.Martial;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.Signatures;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillMoves;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.Stats;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntConsumer;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Enchantments;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketSoundEffect;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class SkillServer {
    private static long tick;
    private static final List<Task> TASKS;
    private static final List<Task> PENDING;
    private static final Map<UUID, State> STATES;
    static boolean preview;
    private static final Set<String> LIGHT;

    private SkillServer() {
    }

    static String cdKey(SkillCatalog.Info in) {
        return in.legend.isEmpty() ? "t:" + in.type : in.id;
    }

    static int drawTicks(SkillCatalog.Info in) {
        return "heavy".equals(in.family) ? 30 : (LIGHT.contains(in.type) || "fist".equals(in.family) ? 12 : 20);
    }

    public static int focusCost(int slot, int tier) {
        return slot == 0 ? 15 : (slot == 2 ? 40 : 20 + 5 * Math.max(1, tier));
    }

    public static long drawLeft(EntityPlayer p) {
        State s = STATES.get(p.getUniqueID());
        return s == null ? 0L : Math.max(0L, s.drawUntil - p.world.getTotalWorldTime());
    }

    private static State state(EntityPlayer p) {
        return STATES.computeIfAbsent(p.getUniqueID(), k -> new State());
    }

    /** The player whose skill, spell or form move is running right now: tasks scheduled meanwhile belong to them. */
    private static EntityPlayer owner;
    private static final Set<String> TASK_ERRORS = new HashSet<String>();

    static EntityPlayer pushOwner(EntityPlayer p) {
        EntityPlayer prev = owner;
        owner = p;
        return prev;
    }

    static void popOwner(EntityPlayer prev) {
        owner = prev;
    }

    public static void schedule(int delay, Runnable r) {
        PENDING.add(new Task(tick + (long)Math.max(1, delay), r, owner));
    }

    /** A task stops when its owner died, logged out or changed dimension since it was scheduled. */
    private static boolean ownerGone(Task t) {
        EntityPlayer o = t.owner;
        return o != null && (o.isDead || o.world != t.world || o instanceof EntityPlayerMP && ((EntityPlayerMP)o).hasDisconnected());
    }

    public static void repeat(int delay, int every, int times, IntConsumer r) {
        for (int i = 0; i < times; ++i) {
            int k = i;
            SkillServer.schedule(delay + i * every, () -> r.accept(k));
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        ++tick;
        if (!PENDING.isEmpty()) {
            TASKS.addAll(PENDING);
            PENDING.clear();
        }
        if (TASKS.isEmpty()) {
            return;
        }
        ArrayList<Task> due = new ArrayList<Task>();
        TASKS.removeIf(t -> {
            if (t.at <= tick) {
                due.add(t);
                return true;
            }
            return false;
        });
        for (Task t2 : due) {
            if (SkillServer.ownerGone(t2)) {
                continue;
            }
            EntityPlayer prev = SkillServer.pushOwner(t2.owner);
            try {
                t2.r.run();
            }
            catch (RuntimeException ex) {
                StackTraceElement[] st = ex.getStackTrace();
                String key = ex.getClass().getName() + (st.length > 0 ? "@" + st[0] : "");
                if (TASK_ERRORS.add(key)) {
                    org.apache.logging.log4j.LogManager.getLogger("UndyingArcana").warn("Skill task failed (logged once per place)", ex);
                }
            }
            finally {
                SkillServer.popOwner(prev);
            }
        }
    }

    public static void cmd(String c) {
        MinecraftServer s = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (s != null) {
            s.getCommandManager().executeCommand(s, c);
        }
    }

    public static void score(EntityPlayer p, String objective, int add) {
        Scoreboard sb = p.world.getScoreboard();
        ScoreObjective obj = sb.getObjective(objective);
        if (obj != null) {
            sb.getOrCreateScore(p.getName(), obj).increaseScore(add);
        }
    }

    public static void scoreSet(EntityPlayer p, String objective, int value) {
        Scoreboard sb = p.world.getScoreboard();
        ScoreObjective obj = sb.getObjective(objective);
        if (obj != null) {
            sb.getOrCreateScore(p.getName(), obj).setScorePoints(value);
        }
    }

    public static void msg(EntityPlayer p, String s) {
        p.sendStatusMessage(new TextComponentString(s), true);
    }

    public static void privateSound(EntityPlayerMP p, String id, float vol, float pitch) {
        SoundEvent s = (SoundEvent)SoundEvent.REGISTRY.getObject(new ResourceLocation(id));
        if (s != null) {
            p.connection.sendPacket(new SPacketSoundEffect(s, SoundCategory.PLAYERS, p.posX, p.posY, p.posZ, vol, pitch));
        }
    }

    public static String tagValue(EntityPlayer p, String prefix) {
        for (String t : p.getTags()) {
            if (!t.startsWith(prefix)) continue;
            return t.substring(prefix.length());
        }
        return "";
    }

    public static boolean hasTag(EntityPlayer p, String tag) {
        return p.getTags().contains(tag);
    }

    private static int skillLevel(EntityPlayer p, SkillCatalog.Info in) {
        return Stats.skillLevel(p, in);
    }

    private static String skillWord(SkillCatalog.Info in) {
        return in.isRanged() ? "Archery" : (in.isWand() ? "Magic" : "Attack");
    }

    public static int needLevel(int slot) {
        return slot == 0 ? 4 : (slot == 2 ? 16 : 1);
    }

    private static boolean unlocked(EntityPlayer p, SkillCatalog.Info in, int slot) {
        return !in.legend.isEmpty() || SkillServer.skillLevel(p, in) >= SkillServer.needLevel(slot);
    }

    public static int tune(EntityPlayer p, String family) {
        return Math.max(0, Math.min(3, p.getEntityData().getCompoundTag("PlayerPersisted").getInteger("za_tune_" + family)));
    }

    private static NBTTagCompound cds(EntityPlayer p) {
        NBTTagCompound d = p.getEntityData();
        if (!d.hasKey("za_cds")) {
            d.setTag("za_cds", new NBTTagCompound());
        }
        return d.getCompoundTag("za_cds");
    }

    public static long cdEnd(EntityPlayer p, SkillCatalog.Info in, int slot) {
        return in == null ? 0L : SkillServer.cds(p).getLong(SkillServer.cdKey(in) + "#" + slot);
    }

    public static int cdTotal(EntityPlayer p, SkillCatalog.Info in, int slot) {
        return in == null ? 1 : Math.max(1, SkillServer.cds(p).getInteger(SkillServer.cdKey(in) + "#" + slot + "t"));
    }

    public static long cdLeft(EntityPlayer p, SkillCatalog.Info in, int slot) {
        return Math.max(0L, SkillServer.cdEnd(p, in, slot) - p.world.getTotalWorldTime());
    }

    private static void setCooldown(EntityPlayer p, SkillCatalog.Info in, int slot, long end, int total) {
        NBTTagCompound c = SkillServer.cds(p);
        long now = p.world.getTotalWorldTime();
        for (String k : new ArrayList<String>(c.getKeySet())) {
            if (k.endsWith("t") || c.getLong(k) >= now) continue;
            c.removeTag(k);
            c.removeTag(k + "t");
        }
        c.setLong(SkillServer.cdKey(in) + "#" + slot, end);
        c.setInteger(SkillServer.cdKey(in) + "#" + slot + "t", total);
    }

    public static void clearCooldown(EntityPlayer p, SkillCatalog.Info in, int slot) {
        NBTTagCompound c = SkillServer.cds(p);
        String k = SkillServer.cdKey(in) + "#" + slot;
        c.removeTag(k);
        c.removeTag(k + "t");
        State s = STATES.get(p.getUniqueID());
        if (s != null) {
            s.hudHash = 0;
        }
    }

    public static void reduceCooldown(EntityPlayer p, int slot, int ticks) {
        NBTTagCompound c = SkillServer.cds(p);
        for (String k : new ArrayList<String>(c.getKeySet())) {
            if (k.endsWith("t") || slot >= 0 && !k.endsWith("#" + slot)) continue;
            c.setLong(k, c.getLong(k) - (long)ticks);
        }
    }

    private static String imbueElement(EntityPlayer p) {
        String e = SkillServer.wandElementOf(p, p.getHeldItemOffhand());
        if (!e.isEmpty()) {
            return e;
        }
        for (int i = 0; i < 9; ++i) {
            e = SkillServer.wandElementOf(p, p.inventory.getStackInSlot(i));
            if (e.isEmpty()) continue;
            return e;
        }
        return "";
    }

    static String wandElementOf(EntityPlayer p, ItemStack stack) {
        if (stack.isEmpty()) {
            return "";
        }
        if (Catalyst.kind(stack) >= 0) {
            int el = Catalyst.attuned(stack, p);
            return el >= 0 && el < Magic.ELEMENT.length ? Magic.ELEMENT[el] : "";
        }
        SkillCatalog.Info in = SkillCatalog.identify(stack);
        if (in != null && in.isWand()) {
            String we = in.wandElement();
            if (!we.isEmpty()) {
                return we;
            }
            int el = Magic.element(p, 0);
            return el >= 0 && el < Magic.ELEMENT.length ? Magic.ELEMENT[el] : "";
        }
        return "";
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static SkillCtx previewPrepare(EntityPlayerMP p, SkillCatalog.Info in, int slot) {
        preview = true;
        try {
            SkillCtx skillCtx = SkillServer.prepare(p, in, slot);
            return skillCtx;
        }
        finally {
            preview = false;
        }
    }

    private static String capital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static SkillCtx prepare(EntityPlayerMP p, SkillCatalog.Info in, int slot) {
        String ie;
        SkillCtx c = new SkillCtx(p, in, slot);
        NBTTagCompound d = p.getEntityData();
        boolean newStats = Stats.on(p.world);
        if (in.isRanged() && Stats.isRanger(p)) {
            c.rr = Stats.rank(p, 'r');
        }
        if (in.isMelee() && Stats.isWarrior(p)) {
            c.er = Stats.rank(p, 'w');
        }
        if (in.isWand() && Stats.isMage(p)) {
            c.er = Stats.rank(p, 'm');
        }
        c.path = SkillServer.tagValue(p, "za_path_");
        c.build = d.getString("za_build");
        c.level = SkillServer.skillLevel(p, in);
        c.lvlK = in.isRanged() ? 0.25f : (in.isWand() ? 0.25f : 0.2f);
        c.tierDmg = SkillCatalog.tierDamage(in.mat);
        c.magic = in.isWand();
        c.projectile = in.isRanged();
        if (in.isBow()) {
            ItemStack bowStack = p.getHeldItemMainhand();
            int power = EnchantmentHelper.getEnchantmentLevel((Enchantment)Enchantments.POWER, (ItemStack)bowStack);
            c.dmgMult *= 1.0f + 0.2f * (float)power;
            c.punch = EnchantmentHelper.getEnchantmentLevel((Enchantment)Enchantments.PUNCH, (ItemStack)bowStack);
            c.flame = EnchantmentHelper.getEnchantmentLevel((Enchantment)Enchantments.FLAME, (ItemStack)bowStack) > 0;
        }
        c.element = SkillCatalog.elementOf(in);
        ArmoryMoves.element(c);
        if (in.isWand() || !in.legend.isEmpty() && !"steel".equals(c.element) || ArmoryMoves.has(in.type) && !"steel".equals(c.element) && !"blood".equals(c.element)) {
            c.status = c.element;
        }
        if ((newStats ? Stats.imbues(p) && (in.isMelee() || in.isRanged()) : "spellblade".equals(c.build) && in.isMelee() || "arcane_archer".equals(c.build) && in.isRanged()) && !(ie = SkillServer.imbueElement(p)).isEmpty()) {
            c.element = ie;
            c.status = ie;
            c.imbued = true;
            c.dmgMult *= 1.1f;
        }
        c.el = Fx.elementOf(c.element);
        if (newStats) {
            Stats.skillBonus(c);
        } else if ("warrior".equals(c.build) && in.isMelee() || "marksman".equals(c.build) && in.isRanged() || "mage".equals(c.build) && in.isWand()) {
            c.dmgMult *= 1.15f;
        }
        if ("mage".equals(c.build) && in.isWand()) {
            c.size *= 1.15f;
        }
        if ("juggernaut".equals(c.build) && in.isMelee() || "sentinel".equals(c.build) && in.isRanged()) {
            c.dmgMult *= 1.1f;
        }
        switch (SkillServer.tune(p, in.family)) {
            case 1: {
                c.dmgMult *= 1.3f;
                c.size *= 0.85f;
                break;
            }
            case 2: {
                c.dmgMult *= 0.85f;
                c.size *= 1.4f;
                break;
            }
            case 3: {
                c.dmgMult *= 0.85f;
                c.speed *= 1.4f;
                break;
            }
        }
        if (!in.legend.isEmpty()) {
            c.dmgMult *= 1.25f;
        }
        if (slot == 0) {
            c.name = SkillCatalog.quickName(in);
        } else if (slot == 2) {
            c.name = SkillCatalog.artName(in);
        } else {
            c.name = SkillCatalog.heavyName(in.type);
            String[] evo = SkillCatalog.evoNames(in.type);
            if (in.isRanged()) {
                if (c.rr >= 4 && !"switch".equals(in.type)) {
                    c.name = evo[1];
                } else if (c.rr >= 2 && !"switch".equals(in.type)) {
                    c.name = evo[0];
                }
                if ("crossbow".equals(in.type)) {
                    c.dmgMult = c.dmgMult * (c.rr >= 4 ? 1.8199999f : (c.rr >= 2 ? 1.4f : 1.0f));
                } else if (in.isGun()) {
                    c.dmgMult = c.dmgMult * (c.rr >= 4 ? 1.6f : (c.rr >= 2 ? 1.3f : 1.0f));
                }
            } else if (c.er >= 4) {
                c.name = evo[1];
                c.dmgMult *= 1.6f;
            } else if (c.er >= 2) {
                c.name = evo[0];
                c.dmgMult *= 1.3f;
            }
        }
        int rank = Math.max(c.er, c.rr);
        if (slot != 1) {
            c.rankMult = rank >= 4 ? 1.3f : (rank >= 2 ? 1.15f : 1.0f);
            c.dmgMult = c.dmgMult * c.rankMult;
        }
        return c;
    }

    private static int cooldownTicks(SkillCtx c, double base) {
        double m = SkillCatalog.tierCooldown(c.in.mat);
        if (Stats.isWarrior(c.p) && c.in.isMelee() || Stats.isMage(c.p) && c.in.isWand()) {
            m *= 0.8;
        } else if (Stats.isRanger(c.p) && c.in.isRanged()) {
            m *= 0.7;
            if (c.rr >= 3) {
                m *= 0.85;
            }
        }
        if (c.er >= 3) {
            m *= 0.85;
        }
        if (c.slot == 0 && Relics.has(c.p, 18)) {
            m *= 0.8;
        }
        if ("assassin".equals(c.path) && "dagger".equals(c.in.type) && c.slot == 1) {
            m *= 0.75;
        }
        if (SkillServer.hasTag(c.p, "za_tr_quick")) {
            m *= 0.9;
        }
        if (c.in.isRanged() && SkillServer.hasTag(c.p, "za_tr_volley")) {
            m *= 0.8;
        }
        if (SkillServer.tune(c.p, c.in.family) == 3) {
            m *= 0.75;
        }
        if ("marksman".equals(c.build) && c.in.isRanged() && c.slot == 0) {
            m *= 0.7;
        }
        if ("warden".equals(c.build) && c.slot == 2) {
            m *= 0.8;
        }
        if ("adept".equals(c.build)) {
            m *= 0.9;
        }
        if (Stats.on(c.w)) {
            m *= Gear.cooldownMult(c.p) * Power.cooldownMult(c.p);
        }
        return Math.max(10, (int)(base * m));
    }

    private static double baseCooldown(SkillCatalog.Info in, int slot) {
        if (slot == 0) {
            return SkillCatalog.quickStats(in)[2];
        }
        if (slot == 2) {
            return SkillCatalog.artStats(in)[2];
        }
        return SkillCatalog.heavyStats(in.type)[2];
    }

    private static int chargeNeed(EntityPlayer p, SkillCatalog.Info in) {
        double n = SkillCatalog.chargeTicks(in.type);
        String b = p.getEntityData().getString("za_build");
        if ("warrior".equals(b) && in.isMelee()) {
            n *= 0.75;
        }
        if (SkillServer.tune(p, in.family) == 3) {
            n *= 0.75;
        }
        return Math.max(6, (int)n);
    }

    public static void onKey(EntityPlayerMP p, int slot, boolean down) {
        if (slot < 0 || slot > 2 || p.isDead || p.isSpectator() || down && StoryRoom.is(p.world)) {
            return;
        }
        if (slot == 1) {
            if (down) {
                SkillServer.startCharge(p, 2);
            } else {
                State s = SkillServer.state(p);
                if (s.src == 2) {
                    SkillServer.release(p);
                }
            }
            return;
        }
        if (down) {
            SkillServer.tryCast(p, slot, 1, false);
        }
    }

    public static int artWindTicks(int arch) {
        switch (arch) {
            case WeaponKit.IAI:
            case WeaponKit.FENCER:
            case WeaponKit.DUAL:
            case WeaponKit.FIST:
            case WeaponKit.THROWN:
                return 6;
            case WeaponKit.HEAVY:
            case WeaponKit.CRUSHER:
            case WeaponKit.LANCE:
                return 10;
            default:
                return 8;
        }
    }

    private static int quickAnimDur(int arch) {
        switch (arch) {
            case WeaponKit.FENCER:
            case WeaponKit.DUAL:
            case WeaponKit.IAI:
            case WeaponKit.FIST:
                return 10;
            case WeaponKit.HEAVY:
            case WeaponKit.CRUSHER:
                return 15;
            default:
                return 12;
        }
    }

    private static int heavyAnimDur(int arch) {
        switch (arch) {
            case WeaponKit.HEAVY:
            case WeaponKit.CRUSHER:
            case WeaponKit.LANCE:
                return 20;
            case WeaponKit.FENCER:
            case WeaponKit.IAI:
            case WeaponKit.DUAL:
                return 14;
            default:
                return 16;
        }
    }

    private static int artStrikeDur(int arch) {
        switch (arch) {
            case WeaponKit.HEAVY:
            case WeaponKit.CRUSHER:
            case WeaponKit.LANCE:
                return 22;
            case WeaponKit.FENCER:
            case WeaponKit.IAI:
                return 16;
            default:
                return 18;
        }
    }

    private static void stopChargePose(EntityPlayerMP p, State s) {
        if (s != null && s.chargeArch >= 0) {
            WeaponKit.sendSkillPose(p, WeaponKit.skillPose(s.chargeArch, WeaponKit.SK_CHARGE), 0, 0);
            s.chargeArch = -1;
        }
    }

    private static void updateDraw(EntityPlayer p, State s, SkillCatalog.Info held, long now) {
        String key;
        if (held != null && held.type.startsWith("form_")) {
            s.drawKey = SkillServer.cdKey(held);
            return;
        }
        if (held != null && !(key = SkillServer.cdKey(held)).equals(s.drawKey)) {
            if (!s.drawKey.isEmpty() && Stats.on(p.world)) {
                s.drawTotal = SkillServer.drawTicks(held);
                s.drawUntil = now + (long)s.drawTotal;
            }
            s.drawKey = key;
        }
    }

    private static boolean checkReady(EntityPlayerMP p, SkillCatalog.Info in, int slot) {
        String need;
        SkillServer.updateDraw(p, SkillServer.state(p), in, p.world.getTotalWorldTime());
        if (!in.legend.isEmpty() && !Stats.isClass(p, need = SkillCatalog.legendClass(in.legend))) {
            SkillServer.msg(p, "\u00a7cOnly a " + need + " can awaken this legend's skills.");
            return false;
        }
        if (!SkillServer.unlocked(p, in, slot)) {
            if (Stats.on(p.world)) {
                int pts = Builds.pointsFor(SkillServer.needLevel(slot));
                SkillServer.msg(p, "\u00a77" + SkillCatalog.KIND[slot] + " skill unlocks at " + pts + " " + (in.type.startsWith("form_") ? "Primal" : (in.isWand() ? "Magic" : ("fist".equals(in.family) ? "Strength" : "Weapons"))) + " points (K).");
            } else {
                SkillServer.msg(p, "\u00a77" + SkillCatalog.KIND[slot] + " skill unlocks at " + SkillServer.skillWord(in) + " level " + SkillServer.needLevel(slot) + ".");
            }
            return false;
        }
        long draw = SkillServer.drawLeft(p);
        if (draw > 0L) {
            SkillServer.msg(p, "\u00a77Drawing weapon... \u00a7f" + String.format("%.1f", (double)draw / 20.0) + "s");
            return false;
        }
        long left = SkillServer.cdLeft(p, in, slot);
        if (left > 0L) {
            String n = slot == 0 ? SkillCatalog.quickName(in) : (slot == 2 ? SkillCatalog.artName(in) : SkillCatalog.heavyName(in.type));
            SkillServer.msg(p, "\u00a77" + n + " ready in \u00a7f" + (left / 20L + 1L) + "s");
            return false;
        }
        return true;
    }

    private static void startCharge(EntityPlayerMP p, int src) {
        SkillCatalog.Info in = Martial.heldInfo(p);
        if (in == null) {
            if (src == 2) {
                SkillServer.msg(p, "\u00a77Hold a weapon, bow or wand to use a skill.");
            }
            return;
        }
        State s = SkillServer.state(p);
        if (s.src != 0) {
            return;
        }
        if (!SkillServer.checkReady(p, in, 1)) {
            s.lastSignal = p.world.getTotalWorldTime();
            return;
        }
        if (!in.isWand() && Stats.on(p.world) && !Power.hasFocus(p, SkillServer.focusCost(1, 1))) {
            s.lastSignal = p.world.getTotalWorldTime();
            return;
        }
        s.src = src;
        s.lastSignal = s.start = p.world.getTotalWorldTime();
        s.item = in.id;
        s.need = SkillServer.chargeNeed(p, in);
        s.tierShown = 0;
        Fx.sound(p, ModSounds.id("skill_charge"), 0.7f, 0.95f);
        if (!in.type.startsWith("form_")) {
            int arch = WeaponKit.arch(in.type, in.family);
            s.chargeArch = arch;
            WeaponKit.sendSkillPose(p, WeaponKit.skillPose(arch, WeaponKit.SK_CHARGE), Math.min(120, s.need * 2 + 65), 0);
        } else {
            s.chargeArch = -1;
        }
        s.hudHash = 0;
    }

    private static void release(EntityPlayerMP p) {
        State s = SkillServer.state(p);
        if (s.src == 0) {
            return;
        }
        long el = p.world.getTotalWorldTime() - s.start;
        int need = s.need;
        String chargedItem = s.item;
        s.src = 0;
        s.hudHash = 0;
        s.lastSignal = p.world.getTotalWorldTime();
        SkillCatalog.Info held = Martial.heldInfo(p);
        if (held == null || !held.id.equals(chargedItem)) {
            SkillServer.stopChargePose(p, s);
            SkillServer.msg(p, "\u00a77Charge cancelled");
            return;
        }
        if (el < (long)need) {
            SkillServer.stopChargePose(p, s);
            if (el > 4L) {
                SkillServer.msg(p, "\u00a77Charge cancelled");
            }
            return;
        }
        int tier = el >= (long)(need * 2) ? 3 : (el >= (long)(need * 3 / 2) ? 2 : 1);
        // short on stamina (or mana) for the tier you held to: release at the best tier you can pay
        if (Stats.on(p.world) && !p.capabilities.isCreativeMode) {
            while (tier > 1 && (held.isWand() ? Power.mana(p) < (float)Power.wandCost(1, tier) : !Power.hasFocus(p, SkillServer.focusCost(1, tier)))) {
                --tier;
            }
        }
        s.chargeArch = -1;
        SkillServer.tryCast(p, 1, tier, false);
    }

    /** Self-test hook: casts slot at a tier as if the key had been held long enough. */
    static void castNow(EntityPlayerMP p, int slot, int tier) {
        SkillServer.tryCast(p, slot, tier, true);
    }

    private static void tryCast(EntityPlayerMP p, int slot, int tier, boolean instant) {
        net.minecraft.entity.player.EntityPlayer prevOwner = SkillServer.pushOwner(p);
        try {
            tryCastOwn(p, slot, tier, instant);
        }
        finally {
            SkillServer.popOwner(prevOwner);
        }
    }

    private static void tryCastOwn(EntityPlayerMP p, int slot, int tier, boolean instant) {
        String ac;
        boolean wandFree;
        if (WeaponUltimate.isActive(p)) {
            return;
        }
        State st = SkillServer.state(p);
        long now = p.world.getTotalWorldTime();
        if (slot == 2 && !instant && now < st.artCastUntil) {
            return;
        }
        SkillCatalog.Info in = Martial.heldInfo(p);
        if (in == null) {
            SkillServer.msg(p, "\u00a77Hold a weapon, bow or wand to use a skill.");
            return;
        }
        if (!SkillServer.checkReady(p, in, slot)) {
            return;
        }
        boolean bl = wandFree = in.isWand() && Signatures.nextWandFree(p);
        if (in.isWand() && Stats.on(p.world) && !wandFree && !Power.spend(p, Power.wandCost(slot, tier))) {
            return;
        }
        if (!in.isWand() && Stats.on(p.world) && !Power.spendFocus(p, SkillServer.focusCost(slot, tier))) {
            return;
        }
        SkillCtx c = SkillServer.prepare(p, in, slot);
        if (slot == 1) {
            c.tier = tier;
            c.dmgMult = c.dmgMult * (tier >= 3 ? 1.33f : (tier == 2 ? 1.15f : 1.0f));
            c.size = c.size * (tier >= 3 ? 1.2f : (tier == 2 ? 1.1f : 1.0f));
        }
        if (slot == 1 && in.isWand() && c.er >= 1 && !(ac = SkillServer.tagValue(p, "za_ac_")).isEmpty()) {
            try {
                int n = Integer.parseInt(ac);
                c.dmgMult *= 1.0f + 0.1f * (float)n;
                p.removeTag("za_ac_" + ac);
            }
            catch (NumberFormatException n) {
                // empty catch block
            }
        }
        int cd = c.freeCast ? 10 : SkillServer.cooldownTicks(c, SkillServer.baseCooldown(in, slot));
        SkillServer.setCooldown(p, in, slot, c.now + (long)cd, cd);
        st.hudHash = 0;
        boolean formMove = in.type.startsWith("form_");
        int arch = WeaponKit.arch(in.type, in.family);
        if (slot == 2 && !formMove && !instant) {
            int wind = SkillServer.artWindTicks(arch);
            st.artCastUntil = now + (long)wind + 2L;
            WeaponKit.sendSkillPose(p, WeaponKit.skillPose(arch, WeaponKit.SK_ART_WIND), wind + 2, 0);
            Fx.sound(p, ModSounds.id("skill_art"), 0.85f, wind >= 10 ? 0.85f : (wind <= 6 ? 1.15f : 1.0f));
            int windFx = (arch == WeaponKit.CASTER || in.isWand()) ? Fx.RUNES : Fx.GATHER;
            Fx.send(p.world, windFx, c.el, p.posX, p.posY + (windFx == Fx.RUNES ? 0.08 : 0.9), p.posZ, 0.0, 0.0, 0.0, windFx == Fx.RUNES ? 2.2 : 1.8, 0.0, wind, p.getEntityId());
            p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, wind, 1, false, false));
            SkillServer.schedule(wind, () -> {
                if (p.isDead || WeaponUltimate.isActive(p)) {
                    return;
                }
                c.refreshAim();
                WeaponKit.sendSkillPose(p, WeaponKit.skillPose(arch, WeaponKit.SK_ART_STRIKE), SkillServer.artStrikeDur(arch), 3);
                SkillServer.executeSkillCast(p, in, slot, tier, c);
            });
            return;
        }
        if (!formMove) {
            if (slot == 0) {
                WeaponKit.sendSkillPose(p, WeaponKit.skillPose(arch, WeaponKit.SK_QUICK), SkillServer.quickAnimDur(arch), 0);
            } else if (slot == 1) {
                WeaponKit.sendSkillPose(p, WeaponKit.skillPose(arch, WeaponKit.SK_HEAVY), SkillServer.heavyAnimDur(arch), tier >= 3 ? 3 : (tier == 2 ? 2 : 0));
            } else if (slot == 2) {
                WeaponKit.sendSkillPose(p, WeaponKit.skillPose(arch, WeaponKit.SK_ART_STRIKE), SkillServer.artStrikeDur(arch), 3);
            }
        } else if (!in.isRanged()) {
            Fx.swing(p, EnumHand.MAIN_HAND);
        }
        SkillServer.executeSkillCast(p, in, slot, tier, c);
    }

    private static void executeSkillCast(EntityPlayerMP p, SkillCatalog.Info in, int slot, int tier, SkillCtx c) {
        SkillMoves.cast(c);
        Tutorial.did(p, Tutorial.SKILL); // a miss counts too: there may be nothing to hit yet
        if (c.aborted) {
            return;
        }
        Quests.recordAction(p, "weapon_skill", 1);
        if ("warden".equals(c.build)) {
            p.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 160, 0, false, true));
        }
        if ("juggernaut".equals(c.build)) {
            p.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 50, 1, false, true));
        }
        if ("sentinel".equals(c.build)) {
            p.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 60, 0, false, true));
        }
        if ("paladin".equals(c.build)) {
            for (EntityPlayer o : p.world.getEntitiesWithinAABB(EntityPlayer.class, p.getEntityBoundingBox().grow(6.0))) {
                o.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 120, 0, false, true));
                o.heal(2.0f);
            }
            Fx.on(p, 18, 12, 3.0, 0.0, 10);
        }
        SkillServer.scoreSet(p, "za_t_skill", 1);
        if (in.isRanged()) {
            SkillServer.score(p, "za_p_bowsk", 1);
            SkillServer.scoreSet(p, "za_t_bow", 1);
        }
        if (in.isWand()) {
            SkillServer.scoreSet(p, "za_t_wand", 1);
        }
        if (slot == 0) {
            SkillServer.scoreSet(p, "za_wa_quick", 1);
        } else if (slot == 2) {
            SkillServer.scoreSet(p, "za_wa_art", 1);
        } else if (tier >= 3) {
            SkillServer.scoreSet(p, "za_wa_t3", 1);
        }
        if (c.imbued) {
            SkillServer.scoreSet(p, "za_wa_imbue", 1);
        }
        SkillCtx fc = c;
        SkillServer.schedule(2, () -> {
            if (fc.p.isDead) {
                return;
            }
            String col = SkillCatalog.tierColor(fc.in.mat);
            if (Math.max(fc.er, fc.rr) >= 2 || !fc.legend.isEmpty()) {
                col = "\u00a76";
            }
            String t = fc.slot == 1 && fc.tier > 1 ? " \u00a7e" + (fc.tier == 3 ? "III" : "II") : "";
            SkillServer.msg(fc.p, col + fc.name + "!" + t + (fc.hits > 0 ? " \u00a77" + fc.hits + " hit" : ""));
            if ("vanguard".equals(fc.build) && fc.hits > 0) {
                int red = Math.min(60, fc.hits * 10);
                for (int i = 0; i < 3; ++i) {
                    if (i == fc.slot) continue;
                    SkillServer.reduceCooldown(fc.p, i, red);
                }
            }
        });
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        String heldId;
        int cut;
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || !(e.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)e.player;
        State s = SkillServer.state(p);
        long now = p.world.getTotalWorldTime();
        if (s.src != 0) {
            SkillCatalog.Info in = Martial.heldInfo(p);
            if (in == null || !in.id.equals(s.item) || p.isDead) {
                s.src = 0;
                s.hudHash = 0;
                SkillServer.stopChargePose(p, s);
                SkillServer.msg(p, "\u00a77Charge cancelled");
            } else if (s.src == 1 && now - s.lastSignal > 6L) {
                SkillServer.release(p);
            } else {
                long el = now - s.start;
                int tier = el >= (long)s.need * 2L ? 3 : (el >= (long)s.need * 3L / 2L ? 2 : (el >= (long)s.need ? 1 : 0));
                int elId = Fx.elementOf(in.isWand() && !SkillServer.wandElementOf(p, p.getHeldItemMainhand()).isEmpty() ? SkillServer.wandElementOf(p, p.getHeldItemMainhand()) : SkillCatalog.elementOf(in));
                if (tier > s.tierShown) {
                    s.tierShown = tier;
                    Fx.send(p.world, 20, elId, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 1.0, tier, 6, p.getEntityId());
                    Fx.sound(p, ModSounds.id("skill_tier"), 0.8f, 0.85f + 0.18f * (float)tier);
                }
                if (el % 3L == 0L) {
                    Fx.send(p.world, 8, elId, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 1.8, tier, 4, p.getEntityId());
                }
                if (el > (long)s.need * 2L + 60L) {
                    SkillServer.release(p);
                }
            }
        }
        if ((cut = p.getEntityData().getInteger("za_cd_cut")) > 0) {
            p.getEntityData().setInteger("za_cd_cut", 0);
            SkillServer.reduceCooldown(p, -1, cut);
        }
        SkillCatalog.Info held = Martial.heldInfo(p);
        SkillServer.updateDraw(p, s, held, now);
        String string = heldId = held == null ? "" : held.id;
        if (!heldId.equals(s.coolItem)) {
            s.coolItem = heldId;
            s.cooling[1] = false;
            s.cooling[2] = false;
        }
        for (int i = 1; i < 3; ++i) {
            boolean cooling;
            boolean bl = cooling = SkillServer.cdLeft(p, held, i) > 0L;
            if (s.cooling[i] && !cooling) {
                SkillServer.privateSound(p, "minecraft:block.note.pling", 0.4f, i == 2 ? 2.0f : 1.6f);
            }
            s.cooling[i] = cooling;
        }
        if (s.hudHash == 0 || now % 4L == 0L) {
            SkillServer.syncHud(p, s, now);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void syncHud(EntityPlayerMP p, State s, long now) {
        int hash;
        SkillNet.MsgHud m = new SkillNet.MsgHud();
        SkillCatalog.Info in = Martial.heldInfo(p);
        NBTTagCompound d = p.getEntityData();
        if (in == null) {
            m.active = false;
            hash = 1;
        } else {
            int tune;
            SkillCtx c;
            m.active = true;
            m.type = in.id;
            preview = true;
            try {
                c = SkillServer.prepare(p, in, 1);
            }
            finally {
                preview = false;
            }
            String head = SkillCatalog.buildName(c.build);
            if (c.imbued) {
                head = head + " [" + SkillServer.capital(c.element) + "]";
            }
            if ((tune = SkillServer.tune(p, in.family)) > 0) {
                head = head + (head.isEmpty() ? "" : " - ") + SkillCatalog.presetNames()[Math.min(3, tune)];
            }
            if (in.type.startsWith("form_") && Forms.form(p) >= 0) {
                int ff = Forms.form(p);
                int lv = Forms.mastery(p, ff);
                head = "\u00a72" + Forms.NAME[ff] + (lv > 0 ? " " + (new String[]{"I", "II", "III", "IV", "V"})[Math.min(5, lv) - 1] : "");
                m.combo = 0;
            } else if ("fist".equals(in.family)) {
                int st = Martial.style(p);
                int lv = Martial.mastery(p, st);
                head = "\u00a76" + Martial.NAME[st] + (lv > 0 ? " " + (new String[]{"I", "II", "III", "IV", "V"})[lv - 1] : "") + (head.isEmpty() ? "" : "\u00a7r - " + head);
                m.combo = Martial.comboStep(p);
            }
            m.header = head;
            m.name[0] = SkillCatalog.quickName(in);
            m.name[1] = c.name;
            m.name[2] = SkillCatalog.artName(in);
            long draw = Math.max(0L, s.drawUntil - now);
            for (int i = 0; i < 3; ++i) {
                m.icon[i] = SkillCatalog.icon(in, i);
                m.cdLeft[i] = (int)SkillServer.cdLeft(p, in, i);
                m.cdTotal[i] = SkillServer.cdTotal(p, in, i);
                if (draw > (long)m.cdLeft[i]) {
                    m.cdLeft[i] = (int)draw;
                    m.cdTotal[i] = s.drawTotal;
                }
                m.cost[i] = in.isWand() || !Stats.on(p.world) ? 0 : Power.focusCost(p, SkillServer.focusCost(i, 1));
                m.unlocked[i] = SkillServer.unlocked(p, in, i);
                m.need[i] = Stats.on(p.world) ? Builds.pointsFor(SkillServer.needLevel(i)) : SkillServer.needLevel(i);
            }
            if (s.src != 0) {
                m.chargeEl = (int)(now - s.start);
                m.chargeNeed = s.need;
            }
            if (in.isGun()) {
                ItemStack gs = p.getHeldItemMainhand();
                m.gun = true;
                m.mag = GunLogic.mag(gs);
                m.magMax = GunLogic.magSize(gs, in.type);
                m.reserve = p.capabilities.isCreativeMode ? 999 : GunLogic.reserve(p, in.type);
                m.reloadLeft = (int)GunLogic.reloadLeft(p, gs);
                m.reloadTotal = gs.hasTagCompound() ? Math.max(1, gs.getTagCompound().getInteger("ReloadT")) : 1;
            }
            m.focus = (int)Power.focus(p);
            int comboHash = m.combo;
            m.focusMax = Power.maxFocus(p);
            hash = Objects.hash(in.id, m.header, m.name[1], SkillServer.cdEnd(p, in, 0), SkillServer.cdEnd(p, in, 1), SkillServer.cdEnd(p, in, 2), m.focus, m.focusMax, s.drawUntil, comboHash, m.unlocked[0], m.unlocked[1], m.unlocked[2], s.src, s.start, m.mag, m.reserve, m.reloadLeft > 0);
        }
        if (hash != s.hudHash || now - s.hudSent >= 40L) {
            s.hudHash = hash;
            s.hudSent = now;
            SkillNet.NET.sendTo(m, p);
        }
    }

    /** Skill cooldowns live in the root entity data, which Forge drops on respawn: carry them over so dying does not reset them. */
    @SubscribeEvent
    public static void onClone(net.minecraftforge.event.entity.player.PlayerEvent.Clone e) {
        NBTTagCompound od = e.getOriginal().getEntityData();
        if (od.hasKey("za_cds")) {
            e.getEntityPlayer().getEntityData().setTag("za_cds", od.getCompoundTag("za_cds").copy());
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload e) {
        if (!e.getWorld().isRemote && e.getWorld().provider.getDimension() == 0) {
            TASKS.clear();
            PENDING.clear();
            STATES.clear();
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        STATES.remove(e.player.getUniqueID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        State s = STATES.get(e.player.getUniqueID());
        if (s != null) {
            s.src = 0;
            s.hudHash = 0;
            s.chargeArch = -1;
            s.artCastUntil = 0L;
        }
    }

    static {
        TASKS = new ArrayList<Task>();
        PENDING = new ArrayList<Task>();
        STATES = new HashMap<UUID, State>();
        LIGHT = new HashSet<String>(Arrays.asList("dagger", "knives", "rapier", "sickles", "claws", "gauntlets", "chakram", "twinblades", "katana", "boomerang"));
    }

    private static final class State {
        int src;
        long start;
        long lastSignal;
        String item = "";
        int need;
        int tierShown;
        int hudHash;
        long hudSent;
        final boolean[] cooling = new boolean[3];
        String coolItem = "";
        String drawKey = "";
        long drawUntil;
        int drawTotal = 1;
        int chargeArch = -1;
        long artCastUntil;

        private State() {
        }
    }

    private static final class Task {
        final long at;
        final Runnable r;
        final EntityPlayer owner;
        final net.minecraft.world.World world;

        Task(long at, Runnable r, EntityPlayer owner) {
            this.at = at;
            this.r = r;
            this.owner = owner;
            this.world = owner == null ? null : owner.world;
        }
    }
}

