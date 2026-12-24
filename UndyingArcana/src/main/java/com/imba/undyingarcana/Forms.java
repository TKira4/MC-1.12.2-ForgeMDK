package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Shapeshifting (0.13.0): the Primal stat's role. Six beast forms, each with its own basic attack and
 * Z / X / C moves (FormMoves). Wolf, Spider and Terrain Golem come from Primal points; Storm, Bat Swarm and
 * Blaze from boss souls. Key M shifts or reverts, Shift + M picks the form.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class Forms {
    public static final int WOLF = 0, SPIDER = 1, GOLEM = 2, STORM = 3, BATS = 4, BLAZE = 5;
    public static final String[] ID = {"wolf", "spider", "golem", "storm", "bats", "blaze"};
    public static final String[] NAME = {"Wolf", "Spider", "Terrain Golem", "Storm", "Bat Swarm", "Blaze"};
    public static final int[] RGB = {0xC8C8D8, 0xB04A4A, 0xA89878, 0x7FC8FF, 0x8A6AAA, 0xFFA040};
    /** Fx element of each form (blood, poison, earth, lightning, shadow, fire). */
    public static final int[] EL = {9, 13, 5, 3, 10, 1};
    public static final String[] BASIC = {
        "Fast bites; every 3rd bite bleeds",
        "Venom bite: poisons",
        "Heavy pound with a 2.5 block shockwave",
        "Lightning lash that arcs to 3 more enemies",
        "Swarm bite: heals 20% of the damage",
        "Left click throws a small fireball; hits burn"};
    public static final String[] MOVES = {
        "+30% speed, high jumps",
        "Climbs walls, ignores cobwebs",
        "Slow, no knockback; the block under you picks the material",
        "Flies; lightning strikes what you pass over",
        "Flies, +40% speed",
        "Hovers and falls slowly, immune to fire"};
    public static final int[] MASTERY = {0, 200, 600, 1500, 3000, 6000};
    public static final String[] MAT = {"Stone", "Obsidian", "TNT", "Metal", "Wood", "Ice", "Earth", "Magma", "Glass"};
    public static final String[] MAT_DESC = {
        "Balanced: takes x0.8 damage", "Takes x0.4 damage, slower", "Blows up when hit; a big blast when the form ends",
        "Deals x1.5 damage, takes x0.9", "Knocks enemies far; fire hurts twice", "Hits chill and slow",
        "Heals 0.5 HP a second", "Burns enemies close by, immune to fire", "Deals x1.8, takes x1.5, shatters at the end"};
    public static final int M_STONE = 0, M_OBSIDIAN = 1, M_TNT = 2, M_METAL = 3, M_WOOD = 4, M_ICE = 5, M_EARTH = 6, M_MAGMA = 7, M_GLASS = 8;
    /** A block of each golem material, for the boulder and the client model. */
    public static final Block[] MAT_BLOCK = {Blocks.STONE, Blocks.OBSIDIAN, Blocks.TNT, Blocks.IRON_BLOCK, Blocks.LOG, Blocks.PACKED_ICE, Blocks.DIRT, Blocks.MAGMA, Blocks.GLASS};
    public static final int SOUL_INSIGHT = 250;
    static final String PET = "ua_form_pet";
    /** NetHandlerPlayServer.floatingTickCount, looked up once: reset while a spider climbs so it is not kicked for flying. */
    private static java.lang.reflect.Field FLOATING;

    private static final UUID SPEED_ID = UUID.fromString("6c1a7e52-3b9d-4f08-a2c4-5e7f9b1d3a60");
    private static final UUID KB_ID = UUID.fromString("6c1a7e52-3b9d-4f08-a2c4-5e7f9b1d3a61");
    private static final UUID HP_ID = UUID.fromString("6c1a7e52-3b9d-4f08-a2c4-5e7f9b1d3a62");
    private static final UUID ASPD_ID = UUID.fromString("6c1a7e52-3b9d-4f08-a2c4-5e7f9b1d3a63");
    private static final Random RNG = new Random();
    private static final Map<UUID, int[]> COMBO = new HashMap<>();
    private static final Map<UUID, Swing> SWING = new HashMap<>();

    /** The swing that is about to land: its main target, tick and charge. Other targets hurt in the same tick are sweeps. */
    private static final class Swing {
        final int target;
        final long tick;
        final float cool;

        Swing(int target, long tick, float cool) {
            this.target = target;
            this.tick = tick;
            this.cool = cool;
        }
    }
    static final List<Pet> PETS = new ArrayList<>();
    /** Extra players near a dying boss (self-test players are not in the world). */
    static final List<EntityPlayer> EXTRA = new ArrayList<>();
    private static boolean busy;
    public static Item SOUL;
    /** Last refusal (for the self-test). */
    static String lastRefusal = "";

    private Forms() {
    }

    private static Balance.Config cfg() {
        return Balance.get();
    }

    // ------------------------------------------------------------------ state

    /** The form the player wears, or -1. Works on both sides (the client copy comes from MsgForm). */
    public static int form(EntityPlayer p) {
        return p == null ? -1 : p.getEntityData().getInteger("ua_form") - 1;
    }

    public static int mat(EntityPlayer p) {
        return Math.max(0, Math.min(MAT.length - 1, p.getEntityData().getInteger("ua_form_mat")));
    }

    public static long until(EntityPlayer p) {
        return p.getEntityData().getLong("ua_form_until");
    }

    public static int pri(EntityPlayer p) {
        return Stats.stats(p)[Builds.PRI];
    }

    public static int need(int f) {
        return f == WOLF ? cfg().formWolfPri : (f == SPIDER ? cfg().formSpiderPri : (f == GOLEM ? cfg().formGolemPri : -1));
    }

    public static boolean knows(EntityPlayer p, int f) {
        if (f < 0 || f >= ID.length) {
            return false;
        }
        if ((Stats.data(p).getInteger("fm_learn") & 1 << f) != 0) {
            return true;
        }
        return f <= GOLEM && Stats.on(p.world) && pri(p) >= need(f);
    }

    public static int learned(EntityPlayer p) {
        int m = 0;
        for (int f = 0; f < ID.length; ++f) {
            if (Forms.knows(p, f)) {
                m |= 1 << f;
            }
        }
        return m;
    }

    public static void teach(EntityPlayer p, int f) {
        NBTTagCompound d = Stats.data(p);
        d.setInteger("fm_learn", d.getInteger("fm_learn") | 1 << f);
    }

    public static int selected(EntityPlayer p) {
        int s = Stats.data(p).hasKey("fm_sel") ? Stats.data(p).getInteger("fm_sel") : -1;
        if (Forms.knows(p, s)) {
            return s;
        }
        for (int f = 0; f < ID.length; ++f) {
            if (Forms.knows(p, f)) {
                return f;
            }
        }
        return -1;
    }

    public static int hits(EntityPlayer p, int f) {
        return Stats.data(p).getInteger("fm_mx" + f);
    }

    public static void addHits(EntityPlayer p, int f, int n) {
        NBTTagCompound d = Stats.data(p);
        d.setInteger("fm_mx" + f, d.getInteger("fm_mx" + f) + n);
    }

    public static int masteryFor(int hits) {
        int lv = 0;
        for (int i = 1; i < MASTERY.length; ++i) {
            if (hits >= MASTERY[i]) {
                lv = i;
            }
        }
        return lv;
    }

    public static int mastery(EntityPlayer p, int f) {
        return f < 0 ? 0 : Forms.masteryFor(Forms.hits(p, f));
    }

    public static long cooldownLeft(EntityPlayer p) {
        return Math.max(0L, Stats.data(p).getLong("fm_cd") - p.world.getTotalWorldTime());
    }

    public static int duration(EntityPlayer p) {
        return Math.round(cfg().formSeconds * 20.0f * (1.0f + pri(p) / 100.0f));
    }

    static float sig(EntityPlayer p, int build) {
        return Builds.sig(Stats.build(p), Stats.stats(p), build);
    }

    /** Character level part of the form multiplier (Balance formLevelScale / formLevelCap). */
    public static float levelScale(EntityPlayer p) {
        int lv = Math.min(cfg().formLevelCap, Math.max(0, Stats.level(p) - 1));
        return 1.0f + cfg().formLevelScale * lv;
    }

    /** Damage multiplier of everything the player does in form (basic hits and form moves). */
    public static float mult(EntityPlayer p, int f) {
        float m = (1.0f + pri(p) / 100.0f) * (1.0f + 0.05f * Forms.mastery(p, f)) * Forms.levelScale(p);
        long now = p.world.getTotalWorldTime();
        if (now < p.getEntityData().getLong("ua_wild_until")) {
            m *= 1.25f;
        }
        m *= 1.0f + 0.4f * Power.strength(p, Builds.PRI);
        float druid = Forms.sig(p, Builds.DRUID);
        if (druid > 0.0f && (f == STORM || f == BLAZE)) {
            m *= 1.0f + 0.25f * druid;
        }
        if (f == GOLEM) {
            int mt = Forms.mat(p);
            m *= mt == M_METAL ? 1.5f : (mt == M_GLASS ? 1.8f : 1.0f);
        }
        return m;
    }

    /** Extra reach in form (left-click past 3 blocks). */
    public static double reach(EntityPlayer p) {
        switch (Forms.form(p)) {
            case WOLF: case SPIDER: case BATS: return 0.5;
            case GOLEM: return 1.0;
            case STORM: return 2.0;
            default: return 0.0;
        }
    }

    public static int material(IBlockState s) {
        Block b = s.getBlock();
        Material m = s.getMaterial();
        if (b == Blocks.OBSIDIAN) return M_OBSIDIAN;
        if (b == Blocks.TNT) return M_TNT;
        if (b == Blocks.MAGMA || m == Material.LAVA || b == Blocks.NETHERRACK) return M_MAGMA;
        if (m == Material.GLASS || b == Blocks.GLASS || b == Blocks.STAINED_GLASS) return M_GLASS;
        if (m == Material.ICE || m == Material.PACKED_ICE || m == Material.SNOW || m == Material.CRAFTED_SNOW) return M_ICE;
        if (m == Material.IRON || m == Material.ANVIL) return M_METAL;
        if (m == Material.WOOD) return M_WOOD;
        if (m == Material.GROUND || m == Material.GRASS || m == Material.SAND || m == Material.CLAY) return M_EARTH;
        return M_STONE;
    }

    // ------------------------------------------------------------------ shift and revert

    /** Network op 35: a 0 toggles, 1 cycles the chosen form, 2 Blaze fireball, 10+f picks form f. */
    public static void act(EntityPlayerMP p, int a) {
        if (a == 0) {
            if (Forms.form(p) >= 0) {
                Forms.revert(p, false, false);
            } else {
                Forms.shift(p, Forms.selected(p), false);
            }
        } else if (a == 1) {
            Forms.cycle(p);
        } else if (a == 2) {
            Forms.blazeShot(p);
        } else if (a == 3) {
            SkillNet.NET.sendTo(new SkillNet.MsgMartial("F" + Forms.view(p)), p);
        } else if (a >= 10 && a < 10 + ID.length && Forms.knows(p, a - 10)) {
            Stats.data(p).setInteger("fm_sel", a - 10);
            p.sendStatusMessage(new TextComponentString("§2Form: §a" + NAME[a - 10]), true);
            SkillNet.NET.sendTo(new SkillNet.MsgMartial("F" + Forms.view(p)), p);
        }
    }

    static void cycle(EntityPlayer p) {
        int cur = Forms.selected(p);
        if (cur < 0) {
            Forms.refuse(p, "You know no form yet. " + cfg().formWolfPri + " Primal points (K) teach the Wolf.");
            return;
        }
        for (int k = 1; k <= ID.length; ++k) {
            int f = (cur + k) % ID.length;
            if (Forms.knows(p, f)) {
                Stats.data(p).setInteger("fm_sel", f);
                p.sendStatusMessage(new TextComponentString("§2Form: §a" + NAME[f] + " §7(M to shift)"), true);
                return;
            }
        }
    }

    private static void refuse(EntityPlayer p, String why) {
        lastRefusal = why;
        p.sendStatusMessage(new TextComponentString("§c" + why), true);
    }

    /** Shifts into form f. free skips the cooldown (Primal Rage). */
    public static boolean shift(EntityPlayerMP p, int f, boolean free) {
        if (!Stats.on(p.world) || p.isDead || p.isSpectator()) {
            return false;
        }
        if (f < 0) {
            Forms.refuse(p, "You know no form yet. " + cfg().formWolfPri + " Primal points (K) teach the Wolf.");
            return false;
        }
        if (!Forms.knows(p, f)) {
            Forms.refuse(p, "You have not learned the " + NAME[f] + " form.");
            return false;
        }
        if (p.isRiding()) {
            Forms.refuse(p, "Dismount first.");
            return false;
        }
        long now = p.world.getTotalWorldTime();
        long left = Forms.cooldownLeft(p);
        if (!free && left > 0L && !p.capabilities.isCreativeMode) {
            Forms.refuse(p, "Shapeshift ready in " + (left / 20L + 1L) + "s");
            return false;
        }
        int old = Forms.form(p);
        if (old >= 0) {
            Forms.strip(p);
        }
        NBTTagCompound d = p.getEntityData();
        int mt = f == GOLEM ? Forms.material(p.world.getBlockState(new BlockPos(p.posX, p.posY - 0.2, p.posZ))) : 0;
        float wh = Forms.sig(p, Builds.SHAPESHIFTER);
        if (wh > 0.0f && d.getInteger("ua_form_last") - 1 != f && d.hasKey("ua_form_last") && now - d.getLong("ua_form_lastAt") <= 200L) {
            d.setLong("ua_wild_until", now + 120L);
            p.sendStatusMessage(new TextComponentString("§2Wild Heart! §7+25% for 6s"), true);
        }
        d.setInteger("ua_form", f + 1);
        d.setInteger("ua_form_mat", mt);
        d.setLong("ua_form_start", now);
        d.setLong("ua_form_until", now + Forms.duration(p));
        Forms.apply(p);
        Forms.sync(p);
        Fx.at(p.world, Fx.v(3, 2), EL[f], p.posX, p.posY + 1.0, p.posZ, 2.2);
        Fx.at(p.world, f == GOLEM ? 17 : 8, EL[f], p.posX, p.posY + 0.6, p.posZ, 1.6);
        Fx.send(p.world, Fx.CINE, EL[f], p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 0.5, 3.0, 20, p.getEntityId());
        Fx.shake(p.world, p.posX, p.posY, p.posZ, 8.0, 0.35f, 6);
        String[] snd = {"minecraft:entity.wolf.howl", "minecraft:entity.spider.ambient", "minecraft:entity.irongolem.hurt", "minecraft:entity.lightning.thunder", "minecraft:entity.bat.takeoff", "minecraft:entity.blaze.ambient"};
        Fx.sound(p, snd[f], f == STORM ? 0.5f : 1.0f, f == GOLEM ? 0.6f : 1.0f);
        String head = f == GOLEM ? MAT[mt] + " Golem" : NAME[f];
        p.sendStatusMessage(new TextComponentString("§2⬢ " + head + " §7(" + Forms.duration(p) / 20 + "s) Z " + ArmoryMoves.quickName("form_" + ID[f]) + " · X " + ArmoryMoves.heavyName("form_" + ID[f]) + " · C " + ArmoryMoves.artName("form_" + ID[f])), true);
        Power.sync(p, true);
        return true;
    }

    /** Back to human. expired: the time ran out. silent: no cooldown, no effects (death, logout). */
    public static void revert(EntityPlayerMP p, boolean expired, boolean silent) {
        int f = Forms.form(p);
        if (f < 0) {
            return;
        }
        NBTTagCompound d = p.getEntityData();
        long now = p.world.getTotalWorldTime();
        long used = Math.max(0L, now - d.getLong("ua_form_start"));
        if (f == STORM || f == BATS || f == BLAZE || f == SPIDER) {
            // flyers, climbers and slow-fallers get to land safely
            d.setLong("ua_fall_safe_until", now + 120L);
        }
        d.removeTag("ua_form_warned");
        if (!silent) {
            double cd = expired ? cfg().formExpireCooldown * 20.0 : Math.max(cfg().formRevertMin * 20.0, used * cfg().formRevertPct / 100.0);
            cd *= 1.0 - 0.3 * Forms.sig(p, Builds.SHAPESHIFTER);
            cd *= 1.0 - 0.5 * Power.strength(p, Builds.PRI);
            Stats.data(p).setLong("fm_cd", now + Math.round(cd));
            if (f == GOLEM && Forms.mat(p) == M_TNT) {
                Forms.burst(p, 4.0, 10.0f * Forms.mult(p, f), 5);
            } else if (f == GOLEM && Forms.mat(p) == M_GLASS) {
                Forms.burst(p, 3.0, 4.0f * Forms.mult(p, f), 23);
                Fx.blow(p, "minecraft:block.glass.break", 1.0f, 0.8f);
            }
            float skw = Forms.sig(p, Builds.SKINWALKER);
            if (skw > 0.0f && used >= 200L && now >= d.getLong("ua_skw_next")) {
                d.setLong("ua_skw_next", now + 600L);
                NBTTagCompound c = p.getEntityData().getCompoundTag("za_cds");
                for (String k : new ArrayList<>(c.getKeySet())) {
                    if (!k.startsWith("t:form_")) {
                        c.removeTag(k);
                    }
                }
                d.setLong("ua_skw_until", now + 200L);
                p.sendStatusMessage(new TextComponentString("§2Skinwalker: §7weapon skills ready, next weapon hit x2"), true);
            }
            Fx.at(p.world, 8, EL[f], p.posX, p.posY + 1.0, p.posZ, 1.2);
            Fx.blow(p, "minecraft:entity.illusion_illager.mirror_move", 0.8f, 1.2f);
        }
        d.setInteger("ua_form_last", f + 1);
        d.setLong("ua_form_lastAt", now);
        Forms.strip(p);
        d.removeTag("ua_form");
        d.removeTag("ua_form_until");
        d.removeTag("ua_form_start");
        d.removeTag("ua_fort_until");
        d.removeTag("ua_scatter_until");
        Forms.sync(p);
        Power.sync(p, true);
    }

    /** Primal Rage (awakening of the Primal stat): instant free shift into the best form, or a full refill. */
    static void primalRage(EntityPlayerMP p, float s) {
        long now = p.world.getTotalWorldTime();
        if (Forms.form(p) >= 0) {
            p.getEntityData().setLong("ua_form_until", now + Forms.duration(p));
            return;
        }
        int best = -1;
        for (int f = 0; f < ID.length; ++f) {
            if (!Forms.knows(p, f)) continue;
            if (best < 0 || Forms.hits(p, f) >= Forms.hits(p, best)) {
                best = f;
            }
        }
        if (best >= 0) {
            Forms.shift(p, best, true);
        }
    }

    private static void setMod(IAttributeInstance a, UUID id, String name, double v, int op) {
        if (a == null) {
            return;
        }
        AttributeModifier old = a.getModifier(id);
        if (old != null) {
            if (old.getAmount() == v && old.getOperation() == op) {
                return;
            }
            a.removeModifier(old);
        }
        if (v != 0.0) {
            a.applyModifier(new AttributeModifier(id, name, v, op).setSaved(false));
        }
    }

    static void apply(EntityPlayerMP p) {
        int f = Forms.form(p);
        if (f < 0) {
            Forms.strip(p);
            return;
        }
        double[] speed = {0.30, 0.10, -0.25, 0.15, 0.40, 0.10};
        double spd = speed[f] + 0.2 * Forms.sig(p, Builds.STALKER) - (f == GOLEM && Forms.mat(p) == M_OBSIDIAN ? 0.15 : 0.0);
        Forms.setMod(p.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED), SPEED_ID, "UA form", spd, 1);
        Forms.setMod(p.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE), KB_ID, "UA form", f == GOLEM ? 1.0 : 0.0, 0);
        Forms.setMod(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), HP_ID, "UA form", 0.3 * Forms.sig(p, Builds.BEHEMOTH), 1);
        double[] aspd = {1.0, 0.5, -1.5, 0.0, 2.0, 0.0};
        Forms.setMod(p.getEntityAttribute(SharedMonsterAttributes.ATTACK_SPEED), ASPD_ID, "UA form", aspd[f], 0);
        boolean fly = f == STORM || f == BATS;
        if (fly && !p.capabilities.allowFlying) {
            p.capabilities.allowFlying = true;
            p.getEntityData().setBoolean("ua_form_fly", true);
            p.sendPlayerAbilities();
        }
    }

    static void strip(EntityPlayerMP p) {
        Forms.setMod(p.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED), SPEED_ID, "UA form", 0.0, 1);
        Forms.setMod(p.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE), KB_ID, "UA form", 0.0, 0);
        Forms.setMod(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), HP_ID, "UA form", 0.0, 1);
        Forms.setMod(p.getEntityAttribute(SharedMonsterAttributes.ATTACK_SPEED), ASPD_ID, "UA form", 0.0, 0);
        if (p.getHealth() > p.getMaxHealth()) {
            p.setHealth(p.getMaxHealth());
        }
        // only take away flight the form itself gave (another mod or a game mode may grant it too)
        if (p.getEntityData().getBoolean("ua_form_fly")) {
            p.getEntityData().removeTag("ua_form_fly");
            if (!p.capabilities.isCreativeMode && !p.isSpectator() && p.capabilities.allowFlying) {
                p.capabilities.allowFlying = false;
                p.capabilities.isFlying = false;
                p.sendPlayerAbilities();
            }
        }
    }

    /** Tells everyone who sees the player (and the player) what it looks like now. */
    static void sync(EntityPlayerMP p) {
        SkillNet.MsgForm m = new SkillNet.MsgForm(p.getEntityId(), Forms.form(p), Forms.mat(p));
        SkillNet.NET.sendTo(m, p);
        SkillNet.NET.sendToAllTracking(m, p);
    }

    /** A blast around the player that hurts enemies only. */
    static void burst(EntityPlayerMP p, double r, float dmg, int fx) {
        Fx.at(p.world, fx, 1, p.posX, p.posY + 0.8, p.posZ, r);
        Fx.shake(p.world, p.posX, p.posY, p.posZ, r + 8.0, 0.5f, 6);
        Fx.sound(p, ModSounds.id("explode"), 0.8f, 1.1f);
        boolean was = busy;
        busy = true;
        try {
            for (EntityLivingBase t : SkillShapes.around(p.world, p.posX, p.posY, p.posZ, r)) {
                t.hurtResistantTime = 0;
                DamageMeter.current = "Golem Blast";
                try {
                    t.attackEntityFrom(DamageSource.causePlayerDamage(p), dmg);
                } finally {
                    DamageMeter.current = null;
                }
            }
        } finally {
            busy = was;
        }
    }

    // ------------------------------------------------------------------ ticking

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || !(e.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)e.player;
        int f = Forms.form(p);
        if (f < 0) {
            NBTTagCompound d = p.getEntityData();
            if (d.hasKey("ua_fall_safe_until")) {
                if (p.onGround || p.isInWater() || p.world.getTotalWorldTime() >= d.getLong("ua_fall_safe_until")) {
                    d.removeTag("ua_fall_safe_until");
                } else {
                    p.fallDistance = 0.0f;
                }
            }
            return;
        }
        Forms.tick(p, f);
    }

    static void tick(EntityPlayerMP p, int f) {
        NBTTagCompound d = p.getEntityData();
        long now = p.world.getTotalWorldTime();
        if (!Stats.on(p.world)) {
            Forms.revert(p, false, true);
            return;
        }
        SpellDomains.Exp own = SpellDomains.ownedBy(p.getUniqueID());
        if (own != null && own.src == 3 && own.contains(p)) {
            d.setLong("ua_form_until", d.getLong("ua_form_until") + 1L);
        }
        if (now >= d.getLong("ua_form_until")) {
            Forms.revert(p, true, false);
            p.sendStatusMessage(new TextComponentString("§7Your form fades."), true);
            return;
        }
        if (d.getLong("ua_form_until") - now <= 100L && !d.getBoolean("ua_form_warned")) {
            d.setBoolean("ua_form_warned", true);
            p.sendStatusMessage(new TextComponentString("§e" + NAME[f] + " form ends in 5 s"), true);
            Fx.blow(p, "minecraft:block.note.pling", 0.6f, 0.7f);
        }
        if (f == STORM || f == BATS || f == BLAZE || f == SPIDER) {
            p.fallDistance = 0.0f;
        }
        if (f == BLAZE || f == GOLEM && Forms.mat(p) == M_MAGMA) {
            p.extinguish();
        }
        if ((f == STORM || f == BATS) && !p.capabilities.allowFlying) {
            Forms.apply(p);
        }
        if (f == SPIDER && p.collidedHorizontally) {
            try {
                if (FLOATING == null) {
                    FLOATING = net.minecraftforge.fml.relauncher.ReflectionHelper.findField(NetHandlerPlayServer.class, "floatingTickCount", "field_147365_f");
                }
                if (p.connection != null) {
                    FLOATING.setInt(p.connection, 0);
                }
            } catch (Exception ignored) {
                // a different mapping: wall climbs longer than 4 s may be flagged as flying
            }
        }
        float beh = Forms.sig(p, Builds.BEHEMOTH);
        if (now % 20L == 0L) {
            if (beh > 0.0f) {
                p.heal(p.getMaxHealth() * 0.01f * beh);
            }
            if (f == GOLEM && Forms.mat(p) == M_EARTH) {
                p.heal(0.5f);
            }
            if (f == GOLEM && Forms.mat(p) == M_MAGMA) {
                for (EntityLivingBase t : SkillShapes.around(p.world, p.posX, p.posY, p.posZ, 3.0)) {
                    if (Forms.hostile(t)) {
                        t.setFire(3);
                    }
                }
            }
            Forms.apply(p);
        }
        if (f == STORM && now % 10L == 0L) {
            Forms.stormTrail(p);
        }
        if (now < d.getLong("ua_fort_until") && now % 20L == 0L) {
            Fx.at(p.world, 2, 5, p.posX, p.posY + 0.1, p.posZ, 3.0);
        }
    }

    /** Storm form: lightning strikes the nearest enemy close below and around you. */
    static void stormTrail(EntityPlayerMP p) {
        EntityLivingBase best = null;
        double bd = 16.0;
        for (EntityLivingBase t : SkillShapes.around(p.world, p.posX, p.posY, p.posZ, 4.0, 10.0, 3.0)) {
            if (!Forms.hostile(t)) continue;
            double dd = t.getDistanceSq(p);
            if (dd < bd) {
                bd = dd;
                best = t;
            }
        }
        if (best == null) {
            return;
        }
        Fx.send(p.world, 15, 3, best.posX, best.posY, best.posZ, 0.0, 0.0, 0.0, 1.0, 0.0, 6, -1);
        if (Forms.zap(p, best, 3.0f * Forms.mult(p, STORM), "Storm Trail")) {
            Forms.addHits(p, STORM, 1);
        }
    }

    /** Damage from a form effect that is not a basic hit (no recursion into the basic-hit logic). */
    static boolean zap(EntityPlayerMP p, EntityLivingBase t, float dmg, String name) {
        boolean was = busy;
        busy = true;
        DamageMeter.current = name;
        try {
            t.hurtResistantTime = 0;
            return t.attackEntityFrom(DamageSource.causePlayerDamage(p), dmg);
        } finally {
            DamageMeter.current = null;
            busy = was;
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.world.isRemote || PETS.isEmpty()) {
            return;
        }
        Forms.tickPets(e.world);
    }

    static void tickPets(World w) {
        long now = w.getTotalWorldTime();
        Iterator<Pet> it = PETS.iterator();
        while (it.hasNext()) {
            Pet pet = it.next();
            if (pet.e.world != w) continue;
            if (pet.e.isDead || now >= pet.until || pet.owner.isDead || pet.owner.world != w || pet.owner instanceof EntityPlayerMP && ((EntityPlayerMP)pet.owner).hasDisconnected()) {
                if (!pet.e.isDead) {
                    Fx.at(w, 8, pet.kind == 0 ? 9 : 13, pet.e.posX, pet.e.posY + 0.4, pet.e.posZ, 0.6);
                    pet.e.setDead();
                }
                it.remove();
                continue;
            }
            if (pet.kind == 0) {
                EntityLiving wolf = (EntityLiving)pet.e;
                if (wolf.getAttackTarget() == null || !wolf.getAttackTarget().isEntityAlive()) {
                    EntityLivingBase t = Forms.nearest(w, wolf.posX, wolf.posY, wolf.posZ, 14.0);
                    if (t != null) {
                        wolf.setAttackTarget(t);
                    }
                }
                if (wolf.getDistanceSq(pet.owner) > 400.0) {
                    wolf.setPosition(pet.owner.posX, pet.owner.posY, pet.owner.posZ);
                }
            } else {
                Forms.tickSpiderling(w, pet);
            }
        }
    }

    private static void tickSpiderling(World w, Pet pet) {
        EntityLivingBase t = Forms.nearest(w, pet.e.posX, pet.e.posY, pet.e.posZ, 12.0);
        if (t == null) {
            return;
        }
        double dx = t.posX - pet.e.posX;
        double dz = t.posZ - pet.e.posZ;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 1.2 + t.width * 0.5) {
            Fx.at(w, 5, 13, pet.e.posX, pet.e.posY + 0.3, pet.e.posZ, 1.4);
            Fx.blow(w, pet.e.posX, pet.e.posY, pet.e.posZ, "minecraft:entity.spider.death", 0.7f, 1.6f);
            for (EntityLivingBase v : SkillShapes.around(w, pet.e.posX, pet.e.posY, pet.e.posZ, 2.0)) {
                if (pet.owner instanceof EntityPlayerMP) {
                    Forms.zap((EntityPlayerMP)pet.owner, v, pet.dmg, "Brood");
                }
                v.addPotionEffect(new PotionEffect(MobEffects.POISON, 60, 1));
            }
            pet.until = 0L;
            return;
        }
        double step = Math.min(0.4, dist);
        double nx = pet.e.posX + dx / dist * step;
        double nz = pet.e.posZ + dz / dist * step;
        double ny = SkillShapes.ground(w, nx, pet.e.posY + 1.0, nz);
        pet.e.setPositionAndRotation(nx, ny, nz, (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0), 0.0f);
    }

    /** Automatic form effects (trails, auras, pets) only go for monsters or whatever is attacking a player: never villagers or livestock. */
    static boolean hostile(EntityLivingBase t) {
        return t instanceof net.minecraft.entity.monster.IMob || t instanceof EntityLiving && ((EntityLiving)t).getAttackTarget() instanceof EntityPlayer;
    }

    static EntityLivingBase nearest(World w, double x, double y, double z, double r) {
        EntityLivingBase best = null;
        double bd = r * r;
        for (EntityLivingBase t : SkillShapes.around(w, x, y, z, r)) {
            if (t.getTags().contains(PET) || !Forms.hostile(t)) continue;
            double dd = t.getDistanceSq(x, y, z);
            if (dd < bd) {
                bd = dd;
                best = t;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ combat

    /** Attack strength of the swing that is about to land (vanilla resets it before the hurt event). */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        if (!p.world.isRemote && Forms.form(p) >= 0) {
            SWING.put(p.getUniqueID(), new Swing(e.getTarget().getEntityId(), p.world.getTotalWorldTime(), p.getCooledAttackStrength(0.5f)));
        }
    }

    static boolean basicHit(DamageSource s, EntityPlayer p) {
        return s.getImmediateSource() == p && DamageMeter.current == null && "player".equals(s.getDamageType());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote || busy || !Stats.on(t.world)) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        long now = t.world.getTotalWorldTime();
        if (src instanceof EntityPlayer && Forms.soulForm(t) >= 0) {
            NBTTagCompound td = t.getEntityData();
            NBTTagCompound hits = td.getCompoundTag("ua_soul_hits");
            hits.setBoolean(src.getUniqueID().toString(), true);
            td.setTag("ua_soul_hits", hits);
        }
        if (src instanceof EntityPlayerMP && src != t) {
            EntityPlayerMP p = (EntityPlayerMP)src;
            int f = Forms.form(p);
            if (f >= 0 && Forms.basicHit(e.getSource(), p)) {
                Forms.basic(e, p, t, f, now);
            } else if (f < 0 && Forms.basicHit(e.getSource(), p) && now < p.getEntityData().getLong("ua_skw_until") && !Martial.martialHands(p)) {
                e.setAmount(e.getAmount() * (1.0f + Forms.sig(p, Builds.SKINWALKER)));
                p.getEntityData().removeTag("ua_skw_until");
                Fx.at(p.world, 10, 9, t.posX, t.posY + t.height * 0.6, t.posZ, 1.2);
            }
            if (now < p.getEntityData().getLong("ua_howl_until")) {
                e.setAmount(e.getAmount() * 1.15f);
            }
        }
        if (t instanceof EntityPlayerMP && Forms.form((EntityPlayer)t) >= 0) {
            Forms.defend(e, (EntityPlayerMP)t, now);
        }
    }

    /** Claw marks across the target, from alternate sides. */
    private static void claw(EntityPlayerMP p, EntityLivingBase t, int el, int n, double size) {
        double dx = t.posX - p.posX, dz = t.posZ - p.posZ, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
        double side = n % 2 == 0 ? -1.0 : 1.0;
        for (int i = 0; i < 2; ++i) {
            Fx.send(p.world, 0, el, t.posX, t.posY + t.height * (0.48 + 0.2 * i), t.posZ, dx / d * side, 0.2 * side, dz / d * side, size, 1.7, 4, -1);
        }
    }

    /** A bite or a blow of the body: a burst on the side of the target that faces the beast. */
    private static void bite(EntityPlayerMP p, EntityLivingBase t, int el, double heavy) {
        double dx = t.posX - p.posX, dz = t.posZ - p.posZ, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
        Fx.send(p.world, Fx.IMPACT, el, t.posX - dx / d * t.width * 0.5, t.posY + t.height * 0.6, t.posZ - dz / d * t.width * 0.5, dx / d, 0.1, dz / d, 0.7 + heavy, heavy, 4, -1);
    }

    private static void basic(LivingHurtEvent e, EntityPlayerMP p, EntityLivingBase t, int f, long now) {
        NBTTagCompound d = p.getEntityData();
        Swing sw = SWING.get(p.getUniqueID());
        boolean fresh = sw != null && now - sw.tick <= 1L;
        if (fresh && sw.target != t.getEntityId()) {
            // a sword sweep: beasts do not sweep
            e.setCanceled(true);
            return;
        }
        float cool = fresh ? sw.cool : 1.0f;
        float amt = cfg().formBasic[Math.min(f, cfg().formBasic.length - 1)] * Forms.mult(p, f) * (0.2f + 0.8f * cool * cool);
        float rav = Forms.sig(p, Builds.RAVAGER);
        amt *= 1.0f + 0.25f * rav;
        float stk = Forms.sig(p, Builds.STALKER);
        if (stk > 0.0f && now - d.getLong("ua_fm_last") >= 60L) {
            amt *= 1.0f + stk;
            Fx.at(p.world, 10, 10, t.posX, t.posY + t.height * 0.6, t.posZ, 1.0);
        }
        d.setLong("ua_fm_last", now);
        e.setAmount(amt);
        Forms.addHits(p, f, 1);
        int[] c = COMBO.computeIfAbsent(p.getUniqueID(), k -> new int[2]);
        c[0] = now - c[1] <= 30L ? c[0] + 1 : 1;
        c[1] = (int)now;
        int weight = f == GOLEM ? WeaponKit.CRUSHER : (f == WOLF || f == SPIDER ? WeaponKit.REACH : WeaponKit.FIST);
        switch (f) {
            case WOLF:
                if (c[0] % 3 == 0) {
                    t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 80, 0));
                    Fx.at(p.world, Fx.v(10, 1), 9, t.posX, t.posY + t.height * 0.6, t.posZ, 1.0);
                }
                if (c[0] % 3 != 0) {
                    Fx.sound(p, ModSounds.id("slash_light"), 0.3f, 1.25f);
                } else {
                    Fx.sound(p, "minecraft:entity.wolf.growl", 0.7f, 1.3f);
                }
                Forms.claw(p, t, 9, c[0], 1.35);
                break;
            case SPIDER:
                t.addPotionEffect(new PotionEffect(MobEffects.POISON, 60, 0));
                Forms.bite(p, t, 13, 0.3);
                Fx.sound(p, ModSounds.id("thrust_pierce"), 0.35f, 1.3f);
                break;
            case GOLEM: {
                int mt = Forms.mat(p);
                for (EntityLivingBase o : SkillShapes.around(p.world, t.posX, t.posY, t.posZ, 2.5)) {
                    if (o == t) continue;
                    Forms.zap(p, o, amt * 0.5f, "Golem Pound");
                }
                Fx.at(p.world, 17, 5, t.posX, t.posY, t.posZ, 1.4);
                Forms.bite(p, t, 5, 0.6);
                Fx.sound(p, ModSounds.id("blunt_slam"), 0.55f, 0.95f);
                double push = mt == M_WOOD ? 1.6 : 0.6;
                double dx = t.posX - p.posX, dz = t.posZ - p.posZ, dl = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
                t.motionX = dx / dl * push;
                t.motionZ = dz / dl * push;
                t.velocityChanged = true;
                if (mt == M_ICE) {
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
                }
                if (mt == M_MAGMA) {
                    t.setFire(3);
                }
                break;
            }
            case STORM: {
                int n = 0;
                Fx.send(p.world, 15, 3, p.posX, p.posY + 1.0, p.posZ, t.posX, t.posY + t.height * 0.6, t.posZ, 0.7, 0.0, 6, -1);
                Forms.bite(p, t, 3, 0.35);
                Fx.sound(p, ModSounds.id("magic_lightning"), 0.4f, 1.2f);
                EntityLivingBase from = t;
                List<EntityLivingBase> done = new ArrayList<>();
                done.add(t);
                while (n < 3) {
                    EntityLivingBase next = null;
                    double bd = 25.0;
                    for (EntityLivingBase o : SkillShapes.around(p.world, from.posX, from.posY, from.posZ, 5.0)) {
                        if (done.contains(o)) continue;
                        double dd = o.getDistanceSq(from);
                        if (dd < bd) {
                            bd = dd;
                            next = o;
                        }
                    }
                    if (next == null) break;
                    Fx.send(p.world, 15, 3, from.posX, from.posY + from.height * 0.6, from.posZ, next.posX, next.posY + next.height * 0.6, next.posZ, 0.55, 0.0, 6, -1);
                    Forms.zap(p, next, amt * 0.5f, "Lightning Lash");
                    done.add(next);
                    from = next;
                    ++n;
                }
                break;
            }
            case BATS:
                p.heal(amt * 0.2f);
                Forms.claw(p, t, 10, c[0], 1.2);
                Fx.sound(p, ModSounds.id("slash_light"), 0.28f, 1.4f);
                break;
            case BLAZE:
                t.setFire(3);
                Forms.bite(p, t, 1, 0.35);
                Fx.sound(p, ModSounds.id("magic_fire"), 0.35f, 1.25f);
                break;
        }
        HitFeel.land(p, t, weight, false, cool >= 0.7f);
        if (rav > 0.0f) {
            p.heal(amt * 0.05f * rav);
        }
        float dr = Forms.sig(p, Builds.DRUID);
        int el = Magic.element(p, 0);
        if (dr > 0.0f && el >= 0) {
            SkillStatus.applyElement(p, t, el, amt * 0.3f * dr);
        }
    }

    private static void defend(LivingHurtEvent e, EntityPlayerMP p, long now) {
        int f = Forms.form(p);
        NBTTagCompound d = p.getEntityData();
        float m = 1.0f;
        if (f == GOLEM) {
            int mt = Forms.mat(p);
            m *= mt == M_OBSIDIAN ? 0.4f : (mt == M_GLASS ? 1.5f : (mt == M_STONE ? 0.8f : (mt == M_METAL ? 0.9f : 1.0f)));
            if (mt == M_WOOD && e.getSource().isFireDamage()) {
                m *= 2.0f;
            }
            if (mt == M_TNT && now >= d.getLong("ua_tnt_next")) {
                d.setLong("ua_tnt_next", now + 20L);
                Forms.burst(p, 2.5, 4.0f * Forms.mult(p, f), 5);
            }
        }
        if (now < d.getLong("ua_fort_until")) {
            m *= 0.3f;
        }
        float th = Forms.sig(p, Builds.THORNHIDE);
        if (th > 0.0f) {
            m *= 1.0f - 0.15f * th;
            Entity a = e.getSource().getTrueSource();
            if (a instanceof EntityLivingBase && a != p && e.getSource().getImmediateSource() == a) {
                boolean was = busy;
                busy = true;
                try {
                    a.attackEntityFrom(DamageSource.causeThornsDamage(p), e.getAmount() * 0.25f * th);
                } finally {
                    busy = was;
                }
            }
        }
        e.setAmount(e.getAmount() * m);
    }

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote || !(t instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer p = (EntityPlayer)t;
        int f = Forms.form(p);
        if (f < 0) {
            if (e.getSource() == DamageSource.FALL && p.world.getTotalWorldTime() < p.getEntityData().getLong("ua_fall_safe_until")) {
                e.setCanceled(true);
            }
            return;
        }
        DamageSource s = e.getSource();
        if (s.canHarmInCreative()) {
            return;
        }
        if (p.world.getTotalWorldTime() < p.getEntityData().getLong("ua_scatter_until")) {
            e.setCanceled(true);
            return;
        }
        if (s.isFireDamage() && (f == BLAZE || f == GOLEM && Forms.mat(p) == M_MAGMA)) {
            e.setCanceled(true);
            return;
        }
        if (s == DamageSource.FALL && (f == STORM || f == BATS || f == BLAZE || f == SPIDER)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead.world.isRemote) {
            return;
        }
        if (dead instanceof EntityPlayerMP && Forms.form((EntityPlayer)dead) >= 0) {
            Forms.revert((EntityPlayerMP)dead, false, true);
            // dying is not a free way to skip the shapeshift cooldown
            Stats.data((EntityPlayer)dead).setLong("fm_cd", dead.world.getTotalWorldTime() + cfg().formExpireCooldown * 20L);
        }
        Entity k = e.getSource().getTrueSource();
        if (k instanceof EntityPlayerMP && !(dead instanceof EntityPlayer) && Forms.form((EntityPlayer)k) >= 0) {
            EntityPlayerMP p = (EntityPlayerMP)k;
            float wc = Forms.sig(p, Builds.WILDCARD);
            if (wc > 0.0f && RNG.nextFloat() < 0.2f * wc) {
                p.getEntityData().setLong("ua_form_until", Forms.until(p) + 60L);
                p.sendStatusMessage(new TextComponentString("§2Wildcard! §7+3s in form"), true);
            }
        }
    }

    /** The boss whose soul teaches a form, or -1. */
    public static int soulForm(Entity boss) {
        if (boss instanceof EntityThunderWarden) return STORM;
        if (boss instanceof EntityVoidStalker) return BATS;
        if (boss instanceof EntityInfernalBrute) return BLAZE;
        return -1;
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead.world.isRemote) {
            return;
        }
        if (dead.getTags().contains(PET)) {
            e.getDrops().clear();
            e.setCanceled(true);
            return;
        }
        int f = Forms.soulForm(dead);
        if (f < 0 || !Stats.on(dead.world)) {
            return;
        }
        if (dead instanceof EntityLSBoss && ((EntityLSBoss)dead).isLesser()) {
            return;
        }
        Forms.dropSouls(e, dead, f);
    }

    static void dropSouls(LivingDropsEvent e, EntityLivingBase dead, int f) {
        boolean dropped = false;
        float chance = cfg().soulDropChance;
        List<EntityPlayer> near = new ArrayList<>(dead.world.getEntitiesWithinAABB(EntityPlayer.class, dead.getEntityBoundingBox().grow(48.0)));
        for (EntityPlayer x : EXTRA) {
            if (!near.contains(x) && x.getDistanceSq(dead) < 48.0 * 48.0) {
                near.add(x);
            }
        }
        NBTTagCompound hits = dead.getEntityData().getCompoundTag("ua_soul_hits");
        for (EntityPlayer pl : near) {
            // the guaranteed first soul is for players who fought the boss
            if (pl.isSpectator() || !EXTRA.contains(pl) && !hits.hasKey(pl.getUniqueID().toString())) continue;
            NBTTagCompound d = Stats.data(pl);
            chance = Math.max(chance, cfg().soulDropChance * (1.0f + Forms.sig(pl, Builds.WILDCARD)));
            if (!d.getBoolean("fm_kill" + f)) {
                d.setBoolean("fm_kill" + f, true);
                e.getDrops().add(new EntityItem(dead.world, pl.posX, pl.posY + 0.5, pl.posZ, Forms.soul(f)));
                dropped = true;
            }
        }
        if (!dropped && RNG.nextFloat() < chance) {
            e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, Forms.soul(f)));
        }
    }

    @SubscribeEvent
    public static void onXp(LivingExperienceDropEvent e) {
        if (e.getEntityLiving().getTags().contains(PET)) {
            e.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ no items in form

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem e) {
        if (Forms.form(e.getEntityPlayer()) >= 0) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock e) {
        int f = Forms.form(e.getEntityPlayer());
        if (f >= 0) {
            e.setUseItem(net.minecraftforge.fml.common.eventhandler.Event.Result.DENY);
            if (f == GOLEM) {
                e.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (Forms.form(e.getPlayer()) >= 0) {
            e.setCanceled(true);
        }
    }

    /** Beasts do not dig. */
    @SubscribeEvent
    public static void onBreakSpeed(net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed e) {
        if (!e.getEntityPlayer().world.isRemote && Forms.form(e.getEntityPlayer()) >= 0) {
            e.setNewSpeed(0.0f);
        }
    }

    // ------------------------------------------------------------------ lifecycle

    @SubscribeEvent
    public static void onTrack(StartTracking e) {
        if (e.getTarget() instanceof EntityPlayer && e.getEntityPlayer() instanceof EntityPlayerMP && Forms.form((EntityPlayer)e.getTarget()) >= 0) {
            EntityPlayer t = (EntityPlayer)e.getTarget();
            SkillNet.NET.sendTo(new SkillNet.MsgForm(t.getEntityId(), Forms.form(t), Forms.mat(t)), (EntityPlayerMP)e.getEntityPlayer());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP && Forms.form(e.player) >= 0) {
            Forms.apply((EntityPlayerMP)e.player);
            NBTTagCompound d = e.player.getEntityData();
            if (d.hasKey("ua_form_hp")) {
                // vanilla clamps health to the base maximum on load, before the Behemoth bonus is back
                e.player.setHealth(Math.min(d.getFloat("ua_form_hp"), e.player.getMaxHealth()));
                d.removeTag("ua_form_hp");
            }
            Forms.sync((EntityPlayerMP)e.player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (Forms.form(e.player) >= 0) {
            e.player.getEntityData().setFloat("ua_form_hp", e.player.getHealth());
        }
        COMBO.remove(e.player.getUniqueID());
        SWING.remove(e.player.getUniqueID());
        PETS.removeIf(x -> {
            if (x.owner == e.player) {
                x.e.setDead();
                return true;
            }
            return false;
        });
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.player instanceof EntityPlayerMP && Forms.form(e.player) >= 0) {
            Forms.apply((EntityPlayerMP)e.player);
            Forms.sync((EntityPlayerMP)e.player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.player instanceof EntityPlayerMP && Forms.form(e.player) >= 0) {
            Forms.revert((EntityPlayerMP)e.player, false, true);
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload e) {
        if (!e.getWorld().isRemote) {
            PETS.removeIf(x -> x.e.world == e.getWorld());
        }
    }

    // ------------------------------------------------------------------ Blaze basic shot

    static void blazeShot(EntityPlayerMP p) {
        if (Forms.form(p) != BLAZE || p.isDead) {
            return;
        }
        NBTTagCompound d = p.getEntityData();
        long now = p.world.getTotalWorldTime();
        if (now < d.getLong("ua_blaze_next")) {
            return;
        }
        d.setLong("ua_blaze_next", now + 12L);
        SkillCtx c = SkillServer.previewPrepare(p, Martial.heldInfo(p), 0);
        c.name = "Fireball";
        float dmg = cfg().formBasic[BLAZE] * Forms.mult(p, BLAZE) * (1.0f + 0.25f * Forms.sig(p, Builds.RAVAGER));
        EntitySkillBolt b = SkillMoves.bolt(c, "armory", 2, 0.35f, 1.4, p.getLookVec(), dmg);
        b.onHit = (bb, t) -> {
            if (SkillShapes.damage(bb.ctx, t, bb.damage, SkillShapes.hit().fire(3))) {
                Forms.addHits(bb.ctx.p, BLAZE, 1);
            }
        };
        b.onEnd = (bb, at) -> {};
        Fx.blow(p, "minecraft:entity.blaze.shoot", 0.6f, 1.2f);
    }

    // ------------------------------------------------------------------ pets

    static void addPet(EntityPlayerMP owner, EntityLiving e, int kind, long until, float dmg) {
        Pet pet = new Pet();
        pet.e = e;
        pet.owner = owner;
        pet.kind = kind;
        pet.until = until;
        pet.dmg = dmg;
        e.addTag(PET);
        PETS.add(pet);
    }

    /** A form pet that comes back from disk (chunk reload, restart after a crash) has no owner any more: remove it. */
    @SubscribeEvent
    public static void onJoin(net.minecraftforge.event.entity.EntityJoinWorldEvent e) {
        if (e.getWorld().isRemote || !e.getEntity().getTags().contains(PET)) {
            return;
        }
        for (Pet pet : PETS) {
            if (pet.e == e.getEntity()) {
                return;
            }
        }
        e.setCanceled(true);
    }

    static int pets(EntityPlayer owner, int kind) {
        int n = 0;
        for (Pet pet : PETS) {
            if (pet.owner == owner && pet.kind == kind && !pet.e.isDead) {
                ++n;
            }
        }
        return n;
    }

    static final class Pet {
        EntityLiving e;
        EntityPlayer owner;
        int kind;
        long until;
        float dmg;
    }

    // ------------------------------------------------------------------ view (GuiForms) and HUD

    public static String view(EntityPlayer p) {
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        o.addProperty("pri", Forms.pri(p));
        o.addProperty("sel", Forms.selected(p));
        o.addProperty("cur", Forms.form(p));
        o.addProperty("cd", (int)(Forms.cooldownLeft(p) / 20L));
        o.addProperty("dur", Forms.duration(p) / 20);
        com.google.gson.JsonArray k = new com.google.gson.JsonArray();
        com.google.gson.JsonArray h = new com.google.gson.JsonArray();
        for (int f = 0; f < ID.length; ++f) {
            k.add(Forms.knows(p, f));
            h.add(Forms.hits(p, f));
        }
        o.add("known", k);
        o.add("hits", h);
        return o.toString();
    }

    public static String hud(EntityPlayer p) {
        int f = Forms.form(p);
        if (f < 0) {
            long cd = Forms.cooldownLeft(p);
            int sel = Forms.selected(p);
            if (sel < 0) {
                return "";
            }
            return cd > 0L ? "§8⬢ " + NAME[sel] + " " + (cd / 20L + 1L) + "s" : "§2⬢ §7{M}: " + NAME[sel];
        }
        long left = Math.max(0L, Forms.until(p) - p.world.getTotalWorldTime());
        String head = f == GOLEM ? MAT[Forms.mat(p)] + " Golem" : NAME[f];
        return "§a⬢ " + head + " §f" + (left / 20L + 1L) + "s §7· Z " + ArmoryMoves.quickName("form_" + ID[f]) + " X " + ArmoryMoves.heavyName("form_" + ID[f]) + " C " + ArmoryMoves.artName("form_" + ID[f]);
    }

    // ------------------------------------------------------------------ skills

    /** Form moves: damage multiplier, Druid element. Called from Stats.skillBonus. */
    static void onSkill(SkillCtx c) {
        if (c.in == null || !c.in.type.startsWith("form_")) {
            return;
        }
        int f = Forms.form(c.p);
        if (f < 0) {
            return;
        }
        c.dmgMult *= Forms.mult(c.p, f);
        float dr = Forms.sig(c.p, Builds.DRUID);
        int el = Magic.element(c.p, 0);
        if (dr > 0.0f && el >= 0 && el < Magic.ELEMENT.length) {
            c.element = Magic.ELEMENT[el];
            c.status = c.element;
            c.el = Fx.elementOf(c.element);
        }
    }

    /** The skill-catalog entry of a form (what Martial.heldInfo hands to the skill system). */
    public static SkillCatalog.Info info(int f) {
        return new SkillCatalog.Info("form:" + ID[f], "form_" + ID[f], "iron", "");
    }

    // ------------------------------------------------------------------ the soul item

    public static void register(List<Item> all) {
        SOUL = new ItemSoul();
        SOUL.setRegistryName("undyingarcana", "beast_soul");
        SOUL.setUnlocalizedName("undyingarcana.beast_soul");
        SOUL.setCreativeTab(UndyingArcana.TAB);
        SOUL.setMaxStackSize(16);
        all.add(SOUL);
    }

    public static ItemStack soul(int f) {
        ItemStack s = new ItemStack(SOUL);
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("form", f);
        s.setTagCompound(t);
        return s;
    }

    public static int soulOf(ItemStack s) {
        int f = s.hasTagCompound() ? s.getTagCompound().getInteger("form") : STORM;
        return f >= STORM && f <= BLAZE ? f : STORM;
    }

    /** Right-click: learn the form, or +250 mastery if known. */
    static boolean useSoul(EntityPlayer p, ItemStack s) {
        if (!Stats.on(p.world)) {
            return false;
        }
        int f = Forms.soulOf(s);
        if (Forms.knows(p, f)) {
            Forms.addHits(p, f, SOUL_INSIGHT);
            int h = Forms.hits(p, f);
            int nx = Forms.mastery(p, f) + 1 < MASTERY.length ? MASTERY[Forms.mastery(p, f) + 1] : -1;
            p.sendMessage(new TextComponentString("§aSoul Insight: §7+" + SOUL_INSIGHT + " " + NAME[f] + " mastery §8(" + h + (nx > 0 ? " / " + nx : ", max") + ")"));
        } else {
            Forms.teach(p, f);
            Stats.data(p).setInteger("fm_sel", f);
            p.sendMessage(new TextComponentString("§2You learned the " + NAME[f] + " form! §7Press §fM§7 to shift (Shift + M picks the form)."));
        }
        if (!p.capabilities.isCreativeMode) {
            s.shrink(1);
        }
        Fx.at(p.world, 8, EL[f], p.posX, p.posY + 1.0, p.posZ, 1.4);
        Fx.blow(p, "minecraft:entity.player.levelup", 0.7f, 0.8f);
        return true;
    }

    public static class ItemSoul extends Item {
        @Override
        public String getItemStackDisplayName(ItemStack s) {
            return "§2Soul of the " + NAME[Forms.soulOf(s)];
        }

        @Override
        public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
            if (this.isInCreativeTab(tab)) {
                for (int f = STORM; f <= BLAZE; ++f) {
                    items.add(Forms.soul(f));
                }
            }
        }

        @Override
        public boolean hasEffect(ItemStack s) {
            return true;
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack s = p.getHeldItem(hand);
            if (!w.isRemote) {
                Forms.useSoul(p, s);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, s);
        }

        @SideOnly(Side.CLIENT)
        @Override
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            int f = Forms.soulOf(s);
            tip.add("§7Teaches the §a" + NAME[f] + "§7 beast form.");
            tip.add("§7" + MOVES[f]);
            tip.add("§7Basic: " + BASIC[f]);
            tip.add("§8Z / X / C: " + ArmoryMoves.quickName("form_" + ID[f]) + ", " + ArmoryMoves.heavyName("form_" + ID[f]) + ", " + ArmoryMoves.artName("form_" + ID[f]));
            tip.add("§8Right-click to learn it; known already: +" + SOUL_INSIGHT + " mastery.");
        }
    }
}
