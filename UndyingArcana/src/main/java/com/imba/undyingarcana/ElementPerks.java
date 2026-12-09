package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * The 72 element branches of ElementMastery (8 elements x levels 3/6/9 x 3 choices). A branch changes
 * every spell whose main element is its element, whatever the shape, through the hooks below:
 * preHit (damage multiplier), onHit, onImpact, onBolt, onCast, onKill and a few status tweaks.
 * Effects spawned by a branch use a child context (perkChild) and never trigger branches again.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class ElementPerks {
    public static final int FIRE = 0;
    public static final int ICE = 1;
    public static final int LIGHTNING = 2;
    public static final int WIND = 3;
    public static final int EARTH = 4;
    public static final int SHADOW = 5;
    public static final int HOLY = 6;
    public static final int POISON = 7;

    public static final String[] ULT_NAME = new String[]{"Sun Core", "Ice Age", "Thunder God", "Eye of the Storm", "Earthquake", "Eclipse Night", "Judgement", "Pandemic"};
    public static final String[] ULT_DESC = new String[]{
        "A small sun hovers for 4 s, raining meteors, then collapses.",
        "Freezes every enemy in the area for 3 s, then shatters them all (x1.8).",
        "12 lightning strikes in 3 s, each on the healthiest enemy.",
        "A giant whirlwind pulls everything in for 5 s, then flings it skyward.",
        "Three shockwave rings roll out; the last launches enemies upward.",
        "4 s of night: enemies lose track of you and you drain 10% of damage.",
        "A light pillar strikes every enemy; allies in the area heal 30%.",
        "A plague cloud spreads for 6 s and jumps between monsters."};

    public static final class Perk {
        public final String name;
        public final String desc;

        Perk(String name, String desc) {
            this.name = name;
            this.desc = desc;
        }
    }

    /** PERKS[element][tier][choice-1]. */
    static final Perk[][][] PERKS = new Perk[8][3][3];

    private static void def(int el, int tier, String n1, String d1, String n2, String d2, String n3, String d3) {
        PERKS[el][tier][0] = new Perk(n1, d1);
        PERKS[el][tier][1] = new Perk(n2, d2);
        PERKS[el][tier][2] = new Perk(n3, d3);
    }

    static {
        def(FIRE, 0, "Wildfire", "A burning enemy that dies spreads fire to 2 enemies within 4 blocks.",
            "Searing Stacks", "Each fire hit on a burning enemy deals +8% more, up to 5 stacks (4 s).",
            "Ember Bomb", "Impacts leave an ember that explodes 1 s later for 35%.");
        def(FIRE, 1, "Fire Trail", "Fire bolts leave burning ground along their path.",
            "Cremation", "Enemies killed by fire explode for 20% of their max HP (radius 3).",
            "Heat Sink", "Impacts pull enemies toward the center.");
        def(FIRE, 2, "Cinders", "Impacts scatter 5 cinders (25% each).",
            "Immolate", "+4% damage per second the target has burned, up to +40%.",
            "Fire Echo", "Fire spells cast again at 40% one second later.");
        def(ICE, 0, "Frozen Path", "Ice impacts freeze nearby water into melting ice.",
            "Deep Cold", "Freezes last twice as long; chill damage bonus doubled.",
            "Ricochet Shards", "Ice bolts bounce to one more enemy.");
        def(ICE, 1, "Shatterpoint", "Shatter deals x1.8 instead of x1.5.",
            "Stasis", "Freezing locks the target in place for 0.5 s (3 s per target).",
            "Splinter", "Ice impacts split into 2 bolts (60%).");
        def(ICE, 2, "Blizzard", "Impacts leave a 4 s blizzard (radius 3) that chills and hurts.",
            "Ice Lance", "Ice bolts pierce one more enemy, +15% per enemy pierced.",
            "Cold Snap", "A shattered enemy freezes enemies within 4 blocks.");
        def(LIGHTNING, 0, "Forked", "Shock arcs jump to one more enemy.",
            "Conductor", "Wet enemies take +30% and spread the hit to every wet enemy within 6.",
            "Ball Lightning", "Impacts leave a ball that zaps the nearest enemy for 3 s.");
        def(LIGHTNING, 1, "Resonance", "+10% per lightning hit on the same enemy within 3 s, up to +50%.",
            "Paralyze", "Hits stun for 0.4 s (3 s per target).",
            "Seeker", "Lightning bolts home in on enemies.");
        def(LIGHTNING, 2, "Skyfall", "Impacts call a strike from the sky for 60%.",
            "Endless Chain", "Shock arcs keep full damage and reach 4 enemies.",
            "Cascade", "Overload jumps to the next enemy.");
        def(WIND, 0, "Tailwind", "Wind bolts fly 40% faster.",
            "Gale", "Double knockback.",
            "Rebound", "Wind bolts bounce off a wall once.");
        def(WIND, 1, "Vortex", "Impacts leave a 2 s whirlwind that pulls enemies in.",
            "Cyclone", "Bolts circle you once before launching, +20% damage.",
            "Deflect", "Casting reverses enemy projectiles within 4 blocks.");
        def(WIND, 2, "Wind Rider", "Casting in the air lifts you once; no fall damage for 3 s.",
            "Carrier", "Wind hits also apply the last other element you cast.",
            "Fair Wind", "Each enemy hit cuts all spell cooldowns by 0.5 s (3 s per cast).");
        def(EARTH, 0, "Rock Shards", "Impacts throw 4 rock shards (20% each).",
            "Sunder", "Each hit removes 2 armor, up to 5 stacks.",
            "Heavy", "Hits slow by 30% for 2 s.");
        def(EARTH, 1, "Drag", "Hits pull the target toward you.",
            "Concuss", "Impacts stun for 0.5 s (4 s per target).",
            "Quicksand", "Impacts leave 3 s of quicksand that roots enemies.");
        def(EARTH, 2, "Upheaval", "Impacts launch enemies into the air.",
            "Earthquake", "Impacts send a shockwave 8 blocks forward for 50%.",
            "Bulwark", "Each hit grants +1 absorption, up to 10.");
        def(SHADOW, 0, "Unseen", "Shadow bolts are invisible; +15% to enemies not targeting you.",
            "Leech", "Heal 5% of shadow damage dealt.",
            "Dread", "Hits make enemies flee for 1 s (5 s per target).");
        def(SHADOW, 1, "Soul Call", "Slain enemies release a soul that hunts the nearest enemy.",
            "Soul Link", "Links the target to a nearby enemy for 4 s; 30% of damage is shared.",
            "Nightfall", "+25% to enemies below 30% HP.");
        def(SHADOW, 2, "Void", "Impacts open a void that pulls hard for 1.5 s, then bursts for 40%.",
            "Harvest", "Shadow kills restore 6% of max mana.",
            "Doppelganger", "25%: a shadow behind you casts the spell again at 50%.");
        def(HOLY, 0, "Mending Light", "Impacts heal allies in the area for 10% of the damage.",
            "Shieldbreaker", "+40% to Shielded and Warded elites.",
            "Blind", "Hits blind for 2 s; mobs lose their target (4 s per target).");
        def(HOLY, 1, "Sanctum", "Impacts leave a 4 s holy circle: allies heal, undead burn.",
            "Piercing Light", "Ignores half of magic resistance.",
            "Aegis", "Each holy cast grants +2 absorption, up to 8.");
        def(HOLY, 2, "Pillar of Light", "0.6 s after impact a pillar strikes for 60% (radius 2).",
            "Smite", "+1% damage per 2% of the target's missing HP, up to +50%.",
            "Purify", "Each cast removes one harmful effect from you and allies within 6.");
        def(POISON, 0, "Toxic Cloud", "Impacts leave a 3 s poison cloud.",
            "Virulence", "Poison stacks up to level 5.",
            "Enfeeble", "Poisoned enemies deal 15% less damage.");
        def(POISON, 1, "Contagion", "A poisoned enemy that dies infects 3 enemies nearby.",
            "Corrode", "Each hit removes 1 armor, up to 6.",
            "Creeping Cloud", "Impacts leave a 4 s cloud that drifts toward enemies.");
        def(POISON, 2, "Plague", "Every 2 s poison jumps to a new enemy within 5 (3 times).",
            "Rupture", "Toxic Burst deals double damage.",
            "Bloodtoxin", "10% of poison damage over time heals you.");
    }

    private static final Map<UUID, Integer> LAST_EL = new HashMap<UUID, Integer>();
    private static final Map<UUID, long[]> FAIR_WIND = new HashMap<UUID, long[]>();
    private static boolean linking;

    private ElementPerks() {
    }

    /** "FIRE: a, b, c | d, e, f | g, h, i" for the guide book. */
    public static String bookLine(int el) {
        StringBuilder b = new StringBuilder("§6§l" + Magic.ELEMENT_NAME[el].toUpperCase() + "§r: ");
        for (int t = 0; t < 3; ++t) {
            for (int c = 1; c <= 3; ++c) {
                b.append(ElementPerks.get(el, t, c).name).append(c < 3 ? ", " : (t < 2 ? " | " : ""));
            }
        }
        return b.toString();
    }

    public static Perk get(int el, int tier, int choice) {
        return PERKS[Math.max(0, Math.min(7, el))][Math.max(0, Math.min(2, tier))][Math.max(0, Math.min(2, choice - 1))];
    }

    /** True if this is a spell of element el (not a branch effect) and its caster took the branch. */
    static boolean on(SkillCtx c, int el, int tier, int choice) {
        return c != null && c.p != null && c.magic && c.elId == el && !c.perkChild && ElementMastery.has(c.p, el, tier, choice);
    }

    /** True if the caster took the branch, whatever this hit's element. */
    static boolean owns(SkillCtx c, int el, int tier, int choice) {
        return c != null && c.p != null && ElementMastery.has(c.p, el, tier, choice);
    }

    private static boolean cd(EntityLivingBase t, String key, int ticks) {
        NBTTagCompound nd = SkillStatus.d(t);
        long now = t.world.getTotalWorldTime();
        if (nd.getLong(key) > now) {
            return false;
        }
        nd.setLong(key, now + (long)ticks);
        return true;
    }

    private static Vec3d mid(EntityLivingBase t) {
        return new Vec3d(t.posX, t.posY + (double)t.height * 0.5, t.posZ);
    }

    private static void hurt(SkillCtx c, EntityLivingBase t, float dmg) {
        SkillShapes.damage(c, t, dmg, SkillShapes.hit().noStatus());
    }

    private static void area(SkillCtx c, Vec3d at, double r, float dmg, boolean status) {
        for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, r)) {
            SkillShapes.damage(c, t, dmg, status ? SkillShapes.hit() : SkillShapes.hit().noStatus());
        }
    }

    /** Runs each every `every` ticks for `ticks` ticks while the caster is around. */
    private static void zone(SkillCtx c, int ticks, int every, Runnable each) {
        SkillServer.repeat(every, every, Math.max(1, ticks / every), k -> {
            if (c.p != null && !c.p.isDead && c.p.world == c.w) {
                each.run();
            }
        });
    }

    private static EntityLivingBase nearest(World w, Vec3d at, double r, EntityLivingBase not, java.util.Set<Integer> skip) {
        EntityLivingBase best = null;
        double bd = r * r;
        for (EntityLivingBase o : SkillShapes.around(w, at.x, at.y, at.z, r)) {
            if (o == not || skip != null && skip.contains(o.getEntityId())) continue;
            double d = o.getDistanceSq(at.x, at.y, at.z);
            if (d >= bd) continue;
            bd = d;
            best = o;
        }
        return best;
    }

    /** A plain bolt for branch effects (cinders, shards, souls): hits once, deals dmg, no further branches. */
    static EntitySkillBolt bolt(SkillCtx c, Vec3d from, Vec3d dir, float dmg, float size, double speed, double homing) {
        SkillCtx k = c.perkChild ? c : c.child();
        Vec3d d = dir.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 1.0, 0.0) : dir.normalize();
        EntitySkillBolt b = new EntitySkillBolt(k, "spell", 0, size, from.x, from.y, from.z, d.scale(speed));
        b.damage = dmg;
        b.maxLife = 30;
        b.radius = 0.8;
        b.homing = homing;
        b.onHit = (bb, t) -> SkillShapes.damage(k, t, bb.damage, SkillShapes.hit().noStatus());
        b.onEnd = (bb, at) -> {};
        c.w.spawnEntity(b);
        return b;
    }

    private static void stun(EntityLivingBase t, int ticks) {
        t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, ticks, 10, false, false));
        t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, ticks, 2, false, false));
        t.motionX = 0.0;
        t.motionZ = 0.0;
        t.velocityChanged = true;
    }

    // ------------------------------------------------------------ damage multiplier before a hit

    static float preHit(SkillCtx c, EntityLivingBase t) {
        if (c == null || c.perkChild || !c.magic || c.elId < 0 || c.p == null) {
            return 1.0f;
        }
        float m = 1.0f;
        long now = c.w.getTotalWorldTime();
        NBTTagCompound nd = SkillStatus.d(t);
        if (on(c, FIRE, 0, 2) && t.isBurning()) {
            int st = nd.getLong("za_pk_burnT") > now ? nd.getInteger("za_pk_burn") : 0;
            m *= 1.0f + 0.08f * (float)st;
            nd.setInteger("za_pk_burn", Math.min(5, st + 1));
            nd.setLong("za_pk_burnT", now + 80L);
        }
        if (on(c, FIRE, 2, 2)) {
            if (t.isBurning()) {
                if (nd.getLong("za_pk_igT") < now - 40L) {
                    nd.setLong("za_pk_ig0", now);
                }
                nd.setLong("za_pk_igT", now);
                float secs = (float)(now - nd.getLong("za_pk_ig0")) / 20.0f;
                m *= 1.0f + Math.min(0.4f, 0.04f * secs);
            }
        }
        if (on(c, LIGHTNING, 0, 2) && SkillStatus.wet(t)) {
            m *= 1.3f;
        }
        if (on(c, LIGHTNING, 1, 1)) {
            int st = nd.getLong("za_pk_resT") > now ? nd.getInteger("za_pk_res") : 0;
            m *= 1.0f + 0.1f * (float)st;
            nd.setInteger("za_pk_res", Math.min(5, st + 1));
            nd.setLong("za_pk_resT", now + 60L);
        }
        if (on(c, SHADOW, 0, 1) && t instanceof EntityLiving && ((EntityLiving)t).getAttackTarget() != c.p) {
            m *= 1.15f;
        }
        if (on(c, SHADOW, 1, 3) && t.getHealth() < t.getMaxHealth() * 0.3f) {
            m *= 1.25f;
        }
        if (on(c, HOLY, 0, 2) && t instanceof EntityUAZombie && (((EntityUAZombie)t).affixes() & 33) != 0) {
            m *= 1.4f;
        }
        if (on(c, HOLY, 2, 2) && t.getMaxHealth() > 0.0f) {
            float missing = 1.0f - t.getHealth() / t.getMaxHealth();
            m *= 1.0f + Math.min(0.5f, missing * 0.5f);
        }
        return m;
    }

    // ------------------------------------------------------------ after a hit

    static void onHit(SkillCtx c, EntityLivingBase t, float dmg) {
        if (c == null || c.perkChild || !c.magic || c.elId < 0 || c.p == null) {
            return;
        }
        long now = c.w.getTotalWorldTime();
        NBTTagCompound nd = SkillStatus.d(t);
        Vec3d at = ElementPerks.mid(t);
        if (on(c, ICE, 0, 1)) {
            ElementPerks.freezeWater(c.w, at, 2);
        }
        if (on(c, LIGHTNING, 0, 2) && SkillStatus.wet(t)) {
            SkillCtx k = c.child();
            for (EntityLivingBase o : SkillShapes.around(c.w, at.x, at.y, at.z, 6.0)) {
                if (o == t || !SkillStatus.wet(o)) continue;
                Fx.send(c.w, 15, 3, at.x, at.y, at.z, o.posX, o.posY + (double)o.height * 0.5, o.posZ, 0.7, 0.0, 4, -1);
                ElementPerks.hurt(k, o, dmg * 0.5f);
            }
        }
        if (on(c, LIGHTNING, 1, 2) && ElementPerks.cd(t, "za_pk_para", 60)) {
            ElementPerks.stun(t, 8);
        }
        if (on(c, WIND, 0, 2)) {
            Vec3d away = new Vec3d(t.posX - c.p.posX, 0.0, t.posZ - c.p.posZ);
            if (away.lengthSquared() > 1.0E-4) {
                away = away.normalize().scale(0.7);
                t.motionX += away.x;
                t.motionZ += away.z;
                t.motionY = Math.max(t.motionY, 0.25);
                t.velocityChanged = true;
            }
        }
        if (on(c, WIND, 2, 2)) {
            Integer last = LAST_EL.get(c.p.getUniqueID());
            if (last != null && last != WIND && last >= 0 && last < 8) {
                SkillCtx k = c.child();
                k.status = Magic.ELEMENT[last];
                k.castId = 0;
                SkillStatus.addStatus(k, t, dmg);
            }
        }
        if (on(c, WIND, 2, 3)) {
            long[] fw = FAIR_WIND.computeIfAbsent(c.p.getUniqueID(), u -> new long[2]);
            if (fw[0] != (long)c.castId) {
                fw[0] = c.castId;
                fw[1] = 0L;
            }
            if (fw[1] < 60L) {
                fw[1] += 10L;
                NBTTagCompound m = Magic.magicData(c.p);
                for (int s = 0; s < 6; ++s) {
                    if (m.getLong("cd" + s) <= now) continue;
                    m.setLong("cd" + s, m.getLong("cd" + s) - 10L);
                }
            }
        }
        if (on(c, EARTH, 0, 2)) {
            Pierce.addSunder(t, now, 2);
        }
        if (on(c, EARTH, 0, 3)) {
            t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 1, false, false));
        }
        if (on(c, EARTH, 1, 1)) {
            SkillShapes.pull(t, c.p.posX, c.p.posZ, 0.6);
        }
        if (on(c, EARTH, 2, 3)) {
            c.p.setAbsorptionAmount(Math.min(10.0f, c.p.getAbsorptionAmount() + 1.0f));
        }
        if (on(c, SHADOW, 0, 2)) {
            c.p.heal(dmg * 0.05f);
        }
        if (on(c, SHADOW, 0, 3) && t instanceof EntityCreature && ElementPerks.cd(t, "za_pk_dread", 100)) {
            EntityCreature cr = (EntityCreature)t;
            cr.setAttackTarget(null);
            Vec3d away = new Vec3d(t.posX - c.p.posX, 0.0, t.posZ - c.p.posZ);
            if (away.lengthSquared() > 1.0E-4) {
                away = away.normalize().scale(6.0);
                cr.getNavigator().tryMoveToXYZ(t.posX + away.x, t.posY, t.posZ + away.z, 1.4);
            }
        }
        if (on(c, SHADOW, 1, 2)) {
            EntityLivingBase o = ElementPerks.nearest(c.w, at, 6.0, t, null);
            if (o != null) {
                nd.setInteger("za_pk_link", o.getEntityId());
                nd.setLong("za_pk_linkT", now + 80L);
                nd.setString("za_pk_linkBy", c.p.getUniqueID().toString());
                Fx.send(c.w, 4, c.el, at.x, at.y, at.z, o.posX, o.posY + (double)o.height * 0.5, o.posZ, 0.4, 0.0, 10, -1);
            }
        }
        if (on(c, HOLY, 0, 3) && ElementPerks.cd(t, "za_pk_blind", 80)) {
            t.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 40, 0, false, false));
            if (t instanceof EntityLiving) {
                ((EntityLiving)t).setAttackTarget(null);
            }
        }
        if (c.elId == POISON && !c.perkChild && t.isPotionActive(MobEffects.POISON)) {
            if (on(c, POISON, 0, 3)) {
                nd.setLong("za_pk_weak", now + 100L);
            }
            if (on(c, POISON, 2, 3)) {
                nd.setInteger("za_pk_leech", c.p.getEntityId());
                nd.setLong("za_pk_leechT", now + 100L);
            }
            if (on(c, POISON, 2, 1) && nd.getLong("za_pk_plague") <= now) {
                nd.setLong("za_pk_plague", now + 120L);
                ElementPerks.plague(c.child(), t, 3);
            }
        }
        if (on(c, POISON, 1, 2)) {
            Pierce.addSunder(t, now, 1);
        }
    }

    private static void plague(SkillCtx k, EntityLivingBase from, int jumps) {
        if (jumps <= 0) {
            return;
        }
        SkillServer.schedule(40, () -> {
            if (from.world != k.w) {
                return;
            }
            Vec3d at = ElementPerks.mid(from);
            for (EntityLivingBase o : SkillShapes.around(k.w, at.x, at.y, at.z, 5.0)) {
                if (o == from || o.isPotionActive(MobEffects.POISON)) continue;
                o.addPotionEffect(new PotionEffect(MobEffects.POISON, 100, 1, false, false));
                Fx.send(k.w, 4, k.el, at.x, at.y, at.z, o.posX, o.posY + (double)o.height * 0.5, o.posZ, 0.3, 0.0, 8, -1);
                ElementPerks.plague(k, o, jumps - 1);
                return;
            }
        });
    }

    // ------------------------------------------------------------ impacts (bolt ends, blasts, novas)

    static void onImpact(SkillCtx c, Vec3d at, double r, float d) {
        if (c == null || c.perkChild || !c.magic || c.elId < 0 || c.p == null) {
            return;
        }
        double rr = Math.max(1.5, r);
        SkillCtx k = c.child();
        switch (c.elId) {
            case FIRE: {
                if (on(c, FIRE, 0, 3)) {
                    SkillServer.schedule(20, () -> {
                        Fx.at(k.w, 24, k.el, at.x, at.y, at.z, rr * 0.8);
                        Fx.sound(k.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 0.6f, 1.4f);
                        ElementPerks.area(k, at, rr * 0.8, d * 0.35f, false);
                    });
                }
                if (on(c, FIRE, 1, 3)) {
                    for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, rr + 2.0)) {
                        SkillShapes.pull(t, at.x, at.z, 0.5);
                    }
                }
                if (on(c, FIRE, 2, 1)) {
                    for (int i = 0; i < 5; ++i) {
                        double a = (double)i * Math.PI * 2.0 / 5.0;
                        ElementPerks.bolt(k, at.addVector(0.0, 0.5, 0.0), new Vec3d(Math.cos(a), 0.45, Math.sin(a)), d * 0.25f, 0.25f, 0.55, 0.15);
                    }
                }
                break;
            }
            case ICE: {
                if (on(c, ICE, 0, 1)) {
                    ElementPerks.freezeWater(c.w, at, (int)Math.min(4.0, rr));
                }
                if (on(c, ICE, 1, 3)) {
                    Vec3d f = new Vec3d(at.x - c.p.posX, 0.0, at.z - c.p.posZ);
                    if (f.lengthSquared() < 1.0E-4) {
                        f = c.p.getLookVec();
                    }
                    for (int s = -1; s <= 1; s += 2) {
                        ElementPerks.bolt(k, at.addVector(0.0, 0.4, 0.0), f.normalize().rotateYaw(0.45f * (float)s), d * 0.6f, 0.3f, 0.9, 0.1);
                    }
                }
                if (on(c, ICE, 2, 1)) {
                    Fx.send(c.w, 13, k.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, 3.0, 0.0, 80, -1);
                    float tick = 1.5f * c.dmgMult;
                    ElementPerks.zone(c, 80, 10, () -> {
                        for (EntityLivingBase t : SkillShapes.around(k.w, at.x, at.y, at.z, 3.0)) {
                            SkillShapes.damage(k, t, tick, SkillShapes.hit().noFx());
                        }
                    });
                }
                break;
            }
            case LIGHTNING: {
                if (on(c, LIGHTNING, 0, 3)) {
                    Vec3d orb = at.addVector(0.0, 1.5, 0.0);
                    ElementPerks.zone(c, 60, 10, () -> {
                        Fx.at(k.w, 20, k.el, orb.x, orb.y, orb.z, 0.6);
                        EntityLivingBase t = ElementPerks.nearest(k.w, orb, 6.0, null, null);
                        if (t != null) {
                            Fx.send(k.w, 15, 3, orb.x, orb.y, orb.z, t.posX, t.posY + (double)t.height * 0.5, t.posZ, 0.6, 0.0, 4, -1);
                            ElementPerks.hurt(k, t, d * 0.3f);
                        }
                    });
                }
                if (on(c, LIGHTNING, 2, 1)) {
                    SkillServer.schedule(6, () -> {
                        Fx.send(k.w, 15, 3, at.x, at.y + 14.0, at.z, at.x, at.y, at.z, 1.4, 0.0, 6, -1);
                        Fx.sound(k.w, at.x, at.y, at.z, "minecraft:entity.lightning.thunder", 0.8f, 1.3f);
                        ElementPerks.area(k, at, 2.0, d * 0.6f, false);
                    });
                }
                break;
            }
            case WIND: {
                if (on(c, WIND, 1, 1)) {
                    SpellConstructs.spawnVortex(c.p, WIND, at, rr + 1.5, 2, 0.5f * c.dmgMult);
                }
                break;
            }
            case EARTH: {
                if (on(c, EARTH, 0, 1)) {
                    for (int i = 0; i < 4; ++i) {
                        double a = (double)i * Math.PI / 2.0 + 0.4;
                        ElementPerks.bolt(k, at.addVector(0.0, 0.5, 0.0), new Vec3d(Math.cos(a), 0.3, Math.sin(a)), d * 0.2f, 0.3f, 0.7, 0.0);
                    }
                }
                if (on(c, EARTH, 1, 2)) {
                    for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, rr)) {
                        if (!ElementPerks.cd(t, "za_pk_conc", 80)) continue;
                        ElementPerks.stun(t, 10);
                    }
                }
                if (on(c, EARTH, 1, 3)) {
                    Fx.send(c.w, 13, k.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, 2.5, 0.0, 60, -1);
                    ElementPerks.zone(c, 60, 10, () -> {
                        for (EntityLivingBase t : SkillShapes.around(k.w, at.x, at.y, at.z, 2.5)) {
                            t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 15, 3, false, false));
                            t.motionX *= 0.2;
                            t.motionZ *= 0.2;
                            t.velocityChanged = true;
                        }
                    });
                }
                if (on(c, EARTH, 2, 1)) {
                    for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, rr)) {
                        t.motionY = 1.0;
                        t.velocityChanged = true;
                    }
                    Fx.at(c.w, 3, k.el, at.x, at.y, at.z, rr);
                }
                if (on(c, EARTH, 2, 2)) {
                    Vec3d f = new Vec3d(at.x - c.p.posX, 0.0, at.z - c.p.posZ);
                    if (f.lengthSquared() < 1.0E-4) {
                        f = new Vec3d(c.p.getLookVec().x, 0.0, c.p.getLookVec().z);
                    }
                    Vec3d dir = f.normalize();
                    for (int s = 1; s <= 4; ++s) {
                        int step = s;
                        SkillServer.schedule(3 * s, () -> {
                            Vec3d p = at.add(dir.scale(2.0 * (double)step));
                            Fx.at(k.w, 24, k.el, p.x, p.y, p.z, 1.6);
                            ElementPerks.area(k, p, 1.8, d * 0.5f, false);
                        });
                    }
                }
                break;
            }
            case SHADOW: {
                if (on(c, SHADOW, 2, 1)) {
                    Fx.send(c.w, 34, k.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, rr, 0.0, 30, -1);
                    ElementPerks.zone(c, 30, 2, () -> {
                        for (EntityLivingBase t : SkillShapes.around(k.w, at.x, at.y, at.z, rr + 3.0)) {
                            SkillShapes.pull(t, at.x, at.z, 0.45);
                        }
                    });
                    SkillServer.schedule(32, () -> {
                        Fx.at(k.w, 24, k.el, at.x, at.y, at.z, rr);
                        ElementPerks.area(k, at, rr + 1.0, d * 0.4f, false);
                    });
                }
                break;
            }
            case HOLY: {
                if (on(c, HOLY, 0, 1)) {
                    float heal = Math.min(8.0f, d * 0.1f);
                    for (EntityPlayer pl : c.w.getEntitiesWithinAABB(EntityPlayer.class, new AxisAlignedBB(at.x - rr, at.y - 3.0, at.z - rr, at.x + rr, at.y + 3.0, at.z + rr))) {
                        pl.heal(heal);
                    }
                }
                if (on(c, HOLY, 1, 1)) {
                    Fx.send(c.w, 13, k.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, 3.0, 0.0, 80, -1);
                    float tick = 1.0f * c.dmgMult;
                    ElementPerks.zone(c, 80, 10, () -> {
                        AxisAlignedBB box = new AxisAlignedBB(at.x - 3.0, at.y - 2.0, at.z - 3.0, at.x + 3.0, at.y + 3.0, at.z + 3.0);
                        for (EntityPlayer pl : k.w.getEntitiesWithinAABB(EntityPlayer.class, box)) {
                            pl.heal(0.5f);
                        }
                        for (EntityLivingBase t : SkillShapes.around(k.w, at.x, at.y, at.z, 3.0)) {
                            if (!t.isEntityUndead()) continue;
                            SkillShapes.damage(k, t, tick, SkillShapes.hit().noStatus().noFx());
                        }
                    });
                }
                if (on(c, HOLY, 2, 1)) {
                    SkillServer.schedule(12, () -> {
                        Fx.send(k.w, 36, k.el, at.x, at.y + 12.0, at.z, at.x, at.y, at.z, 1.4, 0.0, 10, -1);
                        Fx.sound(k.w, at.x, at.y, at.z, "minecraft:block.beacon.activate", 0.8f, 1.6f);
                        ElementPerks.area(k, at, 2.0, d * 0.6f, false);
                    });
                }
                break;
            }
            case POISON: {
                if (on(c, POISON, 0, 1)) {
                    ElementPerks.cloud(c, k, at, 2.5, 60, false);
                }
                if (on(c, POISON, 1, 3)) {
                    ElementPerks.cloud(c, k, at, 2.0, 80, true);
                }
                break;
            }
            default:
        }
    }

    private static void cloud(SkillCtx c, SkillCtx k, Vec3d start, double r, int ticks, boolean drift) {
        Vec3d[] pos = new Vec3d[]{start};
        float tick = 0.8f * c.dmgMult;
        ElementPerks.zone(c, ticks, 10, () -> {
            if (drift) {
                EntityLivingBase t = ElementPerks.nearest(k.w, pos[0], 10.0, null, null);
                if (t != null) {
                    Vec3d to = new Vec3d(t.posX - pos[0].x, 0.0, t.posZ - pos[0].z);
                    if (to.lengthSquared() > 0.25) {
                        pos[0] = pos[0].add(to.normalize().scale(1.2));
                    }
                }
            }
            Vec3d p = pos[0];
            Fx.send(k.w, 13, k.el, p.x, p.y, p.z, 0.0, 0.0, 0.0, r, 0.0, 12, -1);
            for (EntityLivingBase t : SkillShapes.around(k.w, p.x, p.y, p.z, r)) {
                t.addPotionEffect(new PotionEffect(MobEffects.POISON, 60, 0, false, false));
                SkillShapes.damage(k, t, tick, SkillShapes.hit().noStatus().noFx());
            }
        });
    }

    private static void freezeWater(World w, Vec3d at, int r) {
        BlockPos c = new BlockPos(at);
        for (int dx = -r; dx <= r; ++dx) {
            for (int dz = -r; dz <= r; ++dz) {
                if (dx * dx + dz * dz > r * r) continue;
                for (int dy = -2; dy <= 1; ++dy) {
                    BlockPos p = c.add(dx, dy, dz);
                    IBlockState s = w.getBlockState(p);
                    if (s.getBlock() != Blocks.WATER || s.getValue(net.minecraft.block.BlockLiquid.LEVEL) != 0 || !w.isAirBlock(p.up())) continue;
                    w.setBlockState(p, Blocks.FROSTED_ICE.getDefaultState());
                    w.scheduleUpdate(p.toImmutable(), Blocks.FROSTED_ICE, 60 + w.rand.nextInt(60));
                }
            }
        }
    }

    // ------------------------------------------------------------ bolts

    /** Extra enemies a spell bolt bounces to. */
    static int extraBounces(SkillCtx c) {
        return on(c, ICE, 0, 3) ? 1 : 0;
    }

    static void onBolt(SkillCtx c, EntitySkillBolt b) {
        if (c == null || c.perkChild || !c.magic || c.elId < 0 || c.p == null) {
            return;
        }
        if (on(c, FIRE, 1, 1)) {
            java.util.function.Consumer<EntitySkillBolt> prev = b.onTick;
            SkillCtx k = c.child();
            float tick = 1.5f * c.dmgMult;
            b.onTick = bb -> {
                if (prev != null) {
                    prev.accept(bb);
                }
                if (bb.ticksExisted % 4 != 0 || bb.ticksExisted > 40) {
                    return;
                }
                Vec3d p = new Vec3d(bb.posX, SkillShapes.ground(k.w, bb.posX, bb.posY + 0.5, bb.posZ), bb.posZ);
                Fx.send(k.w, 13, k.el, p.x, p.y, p.z, 0.0, 0.0, 0.0, 1.2, 0.0, 40, -1);
                SkillServer.repeat(10, 10, 4, n -> {
                    for (EntityLivingBase t : SkillShapes.around(k.w, p.x, p.y, p.z, 1.2)) {
                        t.setFire(2);
                        SkillShapes.damage(k, t, tick, SkillShapes.hit().noStatus().noFx());
                    }
                });
            };
        }
        if (on(c, ICE, 2, 2)) {
            ++b.pierce;
            java.util.function.BiConsumer<EntitySkillBolt, EntityLivingBase> prevHit = b.onHit;
            b.onHit = (bb, t) -> {
                if (prevHit != null) {
                    prevHit.accept(bb, t);
                }
                bb.damage *= 1.15f;
            };
        }
        if (on(c, LIGHTNING, 1, 3)) {
            b.homing = Math.max(b.homing, 0.25);
        }
        if (on(c, WIND, 0, 1)) {
            b.motionX *= 1.4;
            b.motionY *= 1.4;
            b.motionZ *= 1.4;
            b.maxLife = Math.max(10, (int)((double)b.maxLife / 1.4));
        }
        if (on(c, WIND, 0, 3)) {
            b.blockBounces = Math.max(b.blockBounces, 1);
        }
        if (on(c, WIND, 1, 2)) {
            ElementPerks.cyclone(c, b);
        }
        if (on(c, SHADOW, 0, 1)) {
            b.setInvisible(true);
        }
    }

    /** Wind Cyclone: the bolt circles the caster once (16 ticks), then flies on toward the aim, +20%. */
    private static void cyclone(SkillCtx c, EntitySkillBolt b) {
        double speed = Math.sqrt(b.motionX * b.motionX + b.motionY * b.motionY + b.motionZ * b.motionZ);
        Vec3d aimDir = new Vec3d(b.motionX, b.motionY, b.motionZ).normalize();
        double start = Math.atan2(b.posZ - c.p.posZ, b.posX - c.p.posX);
        java.util.function.Consumer<EntitySkillBolt> prev = b.onTick;
        b.damage *= 1.2f;
        b.maxLife += 16;
        b.ghost = true;
        b.onTick = bb -> {
            if (bb.ticksExisted <= 16) {
                double a = start + Math.PI * 2.0 * (double)bb.ticksExisted / 16.0;
                Vec3d want = new Vec3d(c.p.posX + Math.cos(a) * 2.0, c.p.posY + 1.2, c.p.posZ + Math.sin(a) * 2.0);
                bb.motionX = want.x - bb.posX;
                bb.motionY = want.y - bb.posY;
                bb.motionZ = want.z - bb.posZ;
                bb.velocityChanged = true;
                if (bb.ticksExisted == 16) {
                    Vec3d look = c.p.getLookVec();
                    Vec3d d = look.lengthSquared() > 0.0 ? look : aimDir;
                    bb.motionX = d.x * speed;
                    bb.motionY = d.y * speed;
                    bb.motionZ = d.z * speed;
                    bb.ghost = false;
                }
                return;
            }
            if (prev != null) {
                prev.accept(bb);
            }
        };
    }

    // ------------------------------------------------------------ casts

    static void onCast(EntityPlayerMP p, int el, int slot, SpellGraph g, float mult, int rings) {
        if (el < 0 || el >= 8) {
            return;
        }
        if (el != WIND) {
            LAST_EL.put(p.getUniqueID(), el);
        }
        World w = p.world;
        if (el == FIRE && ElementMastery.has(p, FIRE, 2, 3)) {
            SkillServer.schedule(20, () -> {
                if (!p.isDead && p.world == w) {
                    Fx.at(w, 12, Magic.ELEMENT_FX[FIRE], p.posX, p.posY + 0.05, p.posZ, 1.2);
                    SpellVM.cast(p, slot, g, mult * 0.4f, null, null, null, rings);
                }
            });
        }
        if (el == SHADOW && ElementMastery.has(p, SHADOW, 2, 3) && w.rand.nextFloat() < 0.25f) {
            Vec3d look = p.getLookVec();
            Vec3d behind = new Vec3d(p.posX - look.x * 2.0, p.posY + (double)p.getEyeHeight() - 0.2, p.posZ - look.z * 2.0);
            Vec3d aim = SkillShapes.aim(p, 24.0);
            SkillServer.schedule(6, () -> {
                if (!p.isDead && p.world == w) {
                    Fx.at(w, 20, Magic.ELEMENT_FX[SHADOW], behind.x, behind.y, behind.z, 1.0);
                    SpellVM.cast(p, slot, g, mult * 0.5f, behind, aim, null, rings);
                }
            });
        }
        if (el == WIND && ElementMastery.has(p, WIND, 1, 3)) {
            AxisAlignedBB box = p.getEntityBoundingBox().grow(4.0);
            for (Entity e : w.getEntitiesWithinAABB(Entity.class, box)) {
                if (!(e instanceof IProjectile || e instanceof EntityFireball)) continue;
                if (e instanceof EntityArrow && ((EntityArrow)e).shootingEntity == p) continue;
                e.motionX = -e.motionX;
                e.motionY = -e.motionY;
                e.motionZ = -e.motionZ;
                if (e instanceof EntityArrow) {
                    ((EntityArrow)e).shootingEntity = p;
                }
                e.velocityChanged = true;
            }
            Fx.at(w, 21, Magic.ELEMENT_FX[WIND], p.posX, p.posY + 1.0, p.posZ, 4.0);
        }
        if (el == WIND && ElementMastery.has(p, WIND, 2, 1)) {
            NBTTagCompound d = p.getEntityData();
            long now = w.getTotalWorldTime();
            d.setLong("za_pk_nofall", now + 60L);
            if (!p.onGround && d.getLong("za_pk_hop") <= now) {
                d.setLong("za_pk_hop", now + 60L);
                p.motionY = Math.max(p.motionY, 0.75);
                p.fallDistance = 0.0f;
                p.velocityChanged = true;
            }
        }
        if (el == HOLY && ElementMastery.has(p, HOLY, 1, 3)) {
            p.setAbsorptionAmount(Math.min(8.0f, p.getAbsorptionAmount() + 2.0f));
        }
        if (el == HOLY && ElementMastery.has(p, HOLY, 2, 3)) {
            AxisAlignedBB box = p.getEntityBoundingBox().grow(6.0);
            for (EntityPlayer pl : w.getEntitiesWithinAABB(EntityPlayer.class, box)) {
                for (PotionEffect fx : new ArrayList<PotionEffect>(pl.getActivePotionEffects())) {
                    if (!fx.getPotion().isBadEffect()) continue;
                    pl.removePotionEffect(fx.getPotion());
                    break;
                }
            }
        }
    }

    // ------------------------------------------------------------ status tweaks (called from SkillStatus)

    static float chillScale(SkillCtx c) {
        return owns(c, ICE, 0, 2) ? 2.0f : 1.0f;
    }

    static int freezeTicks(SkillCtx c) {
        return owns(c, ICE, 0, 2) ? 60 : 30;
    }

    static float shatterMult(SkillCtx c) {
        return owns(c, ICE, 1, 1) ? 1.8f : 1.5f;
    }

    static void onFreeze(SkillCtx c, EntityLivingBase t) {
        if (owns(c, ICE, 1, 2) && ElementPerks.cd(t, "za_pk_stasis", 60)) {
            ElementPerks.stun(t, 10);
            SkillServer.repeat(1, 1, 10, k -> {
                t.motionX = 0.0;
                t.motionZ = 0.0;
                t.velocityChanged = true;
            });
        }
    }

    static void onShatter(SkillCtx c, EntityLivingBase t) {
        if (!owns(c, ICE, 2, 3)) {
            return;
        }
        long now = c.w.getTotalWorldTime();
        for (EntityLivingBase o : SkillShapes.around(c.w, t.posX, t.posY, t.posZ, 4.0)) {
            if (o == t) continue;
            SkillStatus.d(o).setLong("za_st_frozen", now + 30L);
            o.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 30, 6, false, false));
            Fx.send(c.w, Fx.v(6, 4), 2, o.posX, o.posY, o.posZ, 0.0, 0.0, 0.0, (double)o.height + 0.4, (double)o.width + 0.4, 10, -1);
        }
    }

    static int arcCap(SkillCtx c) {
        if (owns(c, LIGHTNING, 2, 2)) {
            return 4;
        }
        return owns(c, LIGHTNING, 0, 1) ? 3 : 2;
    }

    static float arcMult(SkillCtx c) {
        return owns(c, LIGHTNING, 2, 2) ? 1.0f : 0.5f;
    }

    static int poisonAmp(SkillCtx c, EntityLivingBase t) {
        if (!owns(c, POISON, 0, 2)) {
            return 1;
        }
        PotionEffect cur = t.getActivePotionEffect(MobEffects.POISON);
        return cur == null ? 1 : Math.min(4, cur.getAmplifier() + 1);
    }

    static float toxicMult(SkillCtx c) {
        return owns(c, POISON, 2, 2) ? 2.0f : 1.0f;
    }

    static void onOverload(SkillCtx c, EntityLivingBase t, float boom) {
        if (!owns(c, LIGHTNING, 2, 3) || c.perkChild) {
            return;
        }
        Vec3d at = ElementPerks.mid(t);
        java.util.Set<Integer> skip = new java.util.HashSet<Integer>();
        for (EntityLivingBase o : SkillShapes.around(c.w, at.x, at.y, at.z, 3.0)) {
            skip.add(o.getEntityId());
        }
        EntityLivingBase next = ElementPerks.nearest(c.w, at, 8.0, t, skip);
        if (next == null) {
            return;
        }
        SkillCtx k = c.child();
        Fx.send(c.w, 15, 3, at.x, at.y, at.z, next.posX, next.posY + (double)next.height * 0.5, next.posZ, 1.0, 0.0, 6, -1);
        Vec3d n = ElementPerks.mid(next);
        Fx.at(c.w, Fx.v(5, 4), 3, n.x, n.y, n.z, 3.0);
        ElementPerks.area(k, n, 3.0, boom * 0.6f, false);
    }

    /** Holy Piercing Light: the share of magic resistance that still applies. */
    static float resistKept(SkillCtx c) {
        return on(c, HOLY, 1, 2) ? 0.5f : 1.0f;
    }

    // ------------------------------------------------------------ events

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        SkillCtx c = SpellHit.current;
        EntityLivingBase dead = e.getEntityLiving();
        if (c == null || c.perkChild || !c.magic || c.elId < 0 || c.p == null || dead.world.isRemote || dead instanceof EntityPlayer) {
            return;
        }
        Vec3d at = ElementPerks.mid(dead);
        SkillCtx k = c.child();
        if (on(c, FIRE, 0, 1) && dead.isBurning()) {
            int n = 0;
            for (EntityLivingBase o : SkillShapes.around(c.w, at.x, at.y, at.z, 4.0)) {
                if (o == dead || n >= 2) continue;
                ++n;
                o.setFire(4);
                SkillStatus.d(o).setLong("za_st_char", c.w.getTotalWorldTime() + 100L);
                Fx.send(c.w, 4, k.el, at.x, at.y, at.z, o.posX, o.posY + (double)o.height * 0.5, o.posZ, 0.4, 0.0, 8, -1);
            }
        }
        if (on(c, FIRE, 1, 2)) {
            float boom = Math.min(30.0f * c.dmgMult, dead.getMaxHealth() * 0.2f);
            SkillServer.schedule(1, () -> {
                Fx.at(k.w, 24, k.el, at.x, at.y, at.z, 3.0);
                Fx.sound(k.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 0.7f, 1.2f);
                ElementPerks.area(k, at, 3.0, boom, false);
            });
        }
        if (on(c, SHADOW, 1, 1)) {
            float dmg = Math.min(20.0f * c.dmgMult, dead.getMaxHealth() * 0.3f);
            SkillServer.schedule(2, () -> {
                EntityLivingBase t = ElementPerks.nearest(k.w, at, 12.0, dead, null);
                if (t != null) {
                    ElementPerks.bolt(k, at, ElementPerks.mid(t).subtract(at), dmg, 0.35f, 0.7, 0.6);
                }
            });
        }
        if (on(c, SHADOW, 2, 2)) {
            Power.addMana(c.p, (float)Power.maxMana(c.p) * 0.06f);
        }
        if (c.elId == POISON && on(c, POISON, 1, 1) && dead.isPotionActive(MobEffects.POISON)) {
            int n = 0;
            // the 3 nearest, hostile mobs before passive animals, so a stray cow never takes an infection
            List<EntityLivingBase> list = SkillShapes.around(c.w, at.x, at.y, at.z, 5.0);
            list.sort(java.util.Comparator.comparingDouble(o -> (o instanceof net.minecraft.entity.monster.IMob ? 0.0 : 1000.0) + o.getDistanceSq(at.x, at.y, at.z)));
            for (EntityLivingBase o : list) {
                if (o == dead || n >= 3) continue;
                ++n;
                o.addPotionEffect(new PotionEffect(MobEffects.POISON, 100, 1, false, false));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote) {
            return;
        }
        long now = t.world.getTotalWorldTime();
        Entity src = e.getSource().getTrueSource();
        if (src instanceof EntityLivingBase && !(src instanceof EntityPlayer)) {
            NBTTagCompound sd = SkillStatus.d((EntityLivingBase)src);
            if (sd.getLong("za_pk_weak") > now) {
                e.setAmount(e.getAmount() * 0.85f);
            }
        }
        if (t instanceof EntityPlayer) {
            return;
        }
        NBTTagCompound nd = SkillStatus.d(t);
        if (e.getSource() == DamageSource.MAGIC && nd.getLong("za_pk_leechT") > now) {
            Entity p = t.world.getEntityByID(nd.getInteger("za_pk_leech"));
            if (p instanceof EntityPlayer) {
                ((EntityPlayer)p).heal(e.getAmount() * 0.1f);
            }
        }
        if (!linking && nd.getLong("za_pk_linkT") > now && e.getAmount() > 0.0f) {
            Entity o = t.world.getEntityByID(nd.getInteger("za_pk_link"));
            if (o instanceof EntityLivingBase && !o.isDead && o != t) {
                linking = true;
                try {
                    o.hurtResistantTime = 0;
                    EntityPlayer by = t.world.getPlayerEntityByUUID(UUID.fromString(nd.getString("za_pk_linkBy")));
                    o.attackEntityFrom(by != null ? DamageSource.causeIndirectMagicDamage(by, by) : DamageSource.MAGIC, e.getAmount() * 0.3f);
                }
                catch (IllegalArgumentException ignored) {
                    // a bad uuid in old data
                }
                finally {
                    linking = false;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (e.getEntityLiving() instanceof EntityPlayer && e.getEntityLiving().getEntityData().getLong("za_pk_nofall") > e.getEntityLiving().world.getTotalWorldTime()) {
            e.setDamageMultiplier(0.0f);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        LAST_EL.remove(e.player.getUniqueID());
        FAIR_WIND.remove(e.player.getUniqueID());
    }
}
