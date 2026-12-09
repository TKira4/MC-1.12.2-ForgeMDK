/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntitySkillBolt;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.Martial;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillMoves;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.Stats;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class ArmoryMoves {
    private static final String[][] T = ArmoryMoves.join(new String[][]{{"twinblades", "blade", "steel", "Twin Cut", "Blade Tornado", "Dance of Eight"}, {"sickles", "blade", "blood", "Hook Slash", "Reaping Hooks", "Pounce"}, {"claws", "blade", "blood", "Rake", "Shred Dash", "Frenzy"}, {"nunchaku", "blade", "wind", "Flurry Combo", "Whirling Guard", "Hundred Strikes"}, {"cleaver", "heavy", "blood", "Butcher Chop", "Grinder Slam", "Execution"}, {"greataxe", "heavy", "earth", "Overhead Chop", "Double Whirl", "Earth Rend"}, {"handaxe", "heavy", "steel", "Returning Axe", "Axe Fan", "Axe Orbit"}, {"flail", "heavy", "steel", "Flail Lash", "Spinning Crush", "Chain Hook"}, {"gauntlets", "heavy", "earth", "Triple Jab", "Haymaker", "Earthshaker Fist"}, {"scythe", "polearm", "necromancy", "Wide Reap", "Soul Harvest", "Death Wheel"}, {"trident", "polearm", "lightning", "Tide Thrust", "Storm Call", "Tidal Surge"}, {"whip", "polearm", "steel", "Lash", "Snare Pull", "Five-Way Lash"}, {"repeater", "bow", "steel", "Burst Fire", "Bolt Spray", "Bolt Storm"}, {"knives", "bow", "shadow", "Knife Toss", "Blade Ring", "Mark of Death"}, {"chakram", "bow", "wind", "Ricochet", "Spinning Ring", "Triple Orbit"}, {"boomerang", "bow", "wind", "Boomerang", "Wide Arc", "Giant Boomerang"}, {"javelin", "bow", "steel", "Piercing Javelin", "Explosive Javelin", "Skyfall Javelin"}, {"m_wand", "wand", "", "Quick Bolt", "Chain Bolt", "Bolt Storm"}, {"m_staff", "wand", "", "Grand Orb", "Pillar", "Elemental Meteor"}, {"m_orb", "wand", "", "Seeker", "Orbiting Wisps", "Singularity"}, {"m_scepter", "wand", "", "Royal Bolt", "Sanctum", "Blessing"}, {"m_rune", "wand", "", "Rune Mine", "Triple Trap", "Grand Circle"}, {"fist_brawler", "fist", "steel", "One-Two", "Rising Uppercut", "Haymaker Rush"}, {"fist_ironleg", "fist", "wind", "Snap Kick", "Whirlwind Kick", "Sky Drop"}, {"fist_tiger", "fist", "blood", "Tiger Rake", "Pounce", "Tiger Frenzy"}, {"fist_stone", "fist", "earth", "Stone Jab", "Earthbreaker", "Mountain Stance"}, {"fist_palm", "fist", "wind", "Palm Push", "Redirect", "Hundred Palms"}, {"fist_arcane", "fist", "", "Spark Jab", "Arcane Burst", "Elemental Avatar"}}, FormMoves.T);
    private static final String[][] DESC = ArmoryMoves.join(new String[][]{{"Dash a short way and cut twice.", "A tornado of blades spins around you, hitting 6 times.", "Blink to the target and cut it 8 times."}, {"Two hooking cuts in front of you; enemies bleed.", "Hook enemies around you in, then a spinning cut.", "Leap onto the target and cut it 6 times."}, {"Three fast rakes in front of you.", "Dash through enemies, raking everything on the way.", "Frenzy for 5s: much faster attacks, Strength and Speed."}, {"A 4-hit combo in front of you.", "Spin the sticks for 3s: half damage taken and part of it struck back.", "Ten strikes on one enemy, then it is stunned."}, {"A heavy chop in front of you; enemies bleed.", "Slam the ground: everyone around you bleeds.", "Execute one enemy: more damage the less health it has."}, {"A slow overhead chop that cracks the ground ahead.", "Two full spins with the axe.", "Split the ground 14 blocks ahead, throwing enemies up."}, {"Throw the axe; it flies back to your hand.", "Throw three axes in a fan.", "Three axes circle you for 4s."}, {"Lash 4 blocks ahead with the ball.", "Spin the ball and crush: Weakness on everyone hit.", "Throw the ball: the first enemy hit is dragged to you."}, {"Three quick jabs.", "A charged punch that launches enemies away.", "Punch the ground: three shockwaves roll outwards."}, {"A wide reaping sweep in front of you.", "A full 360 reap; you heal for every enemy hit.", "Throw the scythe: it spins out and back, hitting twice."}, {"A piercing thrust that hits a line.", "Throw the trident: lightning strikes where it lands.", "Three tidal waves push enemies back."}, {"A long lash that reaches 6 blocks.", "Lash and drag enemies to you; they are slowed.", "Lash in five directions; everything hit is slowed."}, {"Fire 5 bolts in quick succession.", "Fire 12 bolts in a wide fan.", "Bolts rain on the area you aim at in three waves."}, {"Throw three knives in a narrow fan.", "Eight knives fly out in a ring.", "Mark up to 5 enemies; the marks explode after 3s."}, {"Throw the chakram; it bounces to 3 enemies.", "The chakram spins in place for 3s, cutting around it.", "Three chakrams circle you, then fly at enemies."}, {"Throw the boomerang; it comes back, hitting twice.", "The boomerang flies a wide circle around you.", "A giant boomerang pierces everything, out and back."}, {"Throw a javelin that pierces 5 enemies.", "Throw a javelin that explodes where it lands.", "A giant javelin falls from the sky at your aim."}, {"A fast, cheap bolt of your element.", "A bolt that chains to 2 more enemies.", "Bolts pour from the wand for 2s at enemies ahead."}, {"A big, slow orb that explodes.", "A pillar of your element erupts at your aim.", "Call down a meteor of your element."}, {"A seeking orb that follows its target.", "Three wisps circle you for 4s and burn what they touch.", "A black hole at your aim pulls enemies in, then bursts."}, {"A bolt; allies near you get Speed and a little health.", "Heal allies around you, with Absorption and Resistance.", "Allies within 10 blocks deal 20% more damage for 8s."}, {"Place a rune at your aim that explodes when an enemy steps on it.", "Three runes: slowing, exploding and rooting.", "A great circle at your aim burns enemies for 5s."}, {"Two fast jabs; the second knocks back.", "A charged uppercut that launches enemies.", "Rush the target: six punches, then a huge knockback."}, {"A long, fast kick that pushes enemies away.", "Two spinning kicks hit everything around you.", "Leap high and drop: a shockwave where you land."}, {"Three rakes in front of you; enemies bleed.", "Pounce forward through enemies; they bleed heavily.", "Frenzy for 6s: much faster hits, every hit bleeds."}, {"One heavy jab that weakens the target.", "Smash the ground: enemies around you are stunned.", "Stance for 6s: Resistance, no knockback, hits send shockwaves."}, {"A palm strike that blows enemies far away.", "Guard for 1.5s: a melee hit on you is redirected back.", "Twelve palm strikes on the target; each heals you a little."}, {"A jab that bursts with your element.", "Your fist explodes with your element around you.", "For 8s your hits burst with your element (2 mana each)."}}, FormMoves.DESC);
    private static final double[][] QS = ArmoryMoves.join(new double[][]{{4.5, 3.0, 80.0}, {4.5, 3.5, 80.0}, {2.5, 3.0, 70.0}, {2.2, 3.0, 70.0}, {6.0, 3.5, 100.0}, {8.0, 4.0, 110.0}, {6.0, 1.0, 80.0}, {6.0, 4.0, 90.0}, {2.5, 3.0, 70.0}, {6.0, 4.5, 90.0}, {6.5, 6.0, 80.0}, {5.0, 6.0, 70.0}, {4.0, 0.0, 70.0}, {4.0, 0.0, 60.0}, {5.0, 0.0, 70.0}, {5.0, 0.0, 70.0}, {8.0, 0.0, 80.0}, {5.0, 0.0, 40.0}, {9.0, 2.5, 80.0}, {6.0, 0.0, 60.0}, {5.0, 0.0, 70.0}, {10.0, 2.5, 80.0}, {3.0, 3.0, 50.0}, {4.0, 4.0, 60.0}, {2.4, 3.0, 60.0}, {7.0, 3.0, 80.0}, {2.0, 4.0, 60.0}, {4.0, 3.0, 50.0}}, FormMoves.QS);
    private static final double[][] HS = ArmoryMoves.join(new double[][]{{3.5, 3.5, 160.0, 0.0, 0.2, 0.0}, {6.0, 5.0, 180.0, 0.0, 0.3, 0.0}, {7.0, 6.0, 160.0, 0.0, 0.2, 0.0}, {3.0, 3.0, 220.0, 0.0, 0.4, 0.0}, {8.0, 4.5, 200.0, 0.2, 0.4, 0.0}, {9.0, 4.5, 220.0, 0.0, 0.8, 0.0}, {7.0, 0.0, 160.0, 0.0, 0.0, 0.0}, {9.0, 4.0, 220.0, 0.0, 0.6, 0.0}, {14.0, 3.5, 200.0, 0.35, 1.6, 0.0}, {7.0, 5.0, 200.0, 0.0, 0.4, 0.0}, {10.0, 3.0, 220.0, 0.0, 0.3, 0.0}, {6.0, 7.0, 180.0, 0.0, 0.0, 0.0}, {3.5, 0.0, 180.0, 0.0, 0.0, 0.0}, {3.5, 0.0, 180.0, 0.0, 0.0, 0.0}, {3.0, 2.5, 200.0, 0.0, 0.0, 0.0}, {6.0, 5.0, 180.0, 0.0, 0.0, 0.0}, {10.0, 3.0, 200.0, 0.3, 0.5, 0.0}, {6.0, 0.0, 160.0, 0.0, 0.0, 0.0}, {10.0, 2.5, 200.0, 0.6, 0.0, 0.0}, {4.0, 2.2, 240.0, 0.0, 0.0, 0.0}, {0.0, 8.0, 400.0, 0.0, 0.0, 0.0}, {9.0, 2.5, 240.0, 0.0, 0.0, 0.0}, {11.0, 3.0, 160.0, 0.7, 0.3, 0.0}, {6.0, 3.5, 180.0, 0.2, 0.6, 0.0}, {9.0, 7.0, 180.0, 0.0, 0.2, 0.0}, {10.0, 4.0, 200.0, 0.4, 0.2, 0.0}, {6.0, 0.0, 200.0, 0.0, 0.0, 0.0}, {9.0, 3.0, 180.0, 0.0, 0.4, 0.0}}, FormMoves.HS);
    private static final double[][] AS = ArmoryMoves.join(new double[][]{{5.0, 10.0, 1200.0}, {6.0, 8.0, 1200.0}, {6.0, 3.0, 1200.0}, {3.0, 8.0, 1200.0}, {22.0, 6.0, 1200.0}, {14.0, 14.0, 1200.0}, {4.0, 2.2, 1200.0}, {14.0, 18.0, 1200.0}, {14.0, 7.0, 1200.0}, {10.0, 10.0, 1200.0}, {12.0, 10.0, 1200.0}, {10.0, 7.0, 1200.0}, {5.0, 4.0, 1200.0}, {22.0, 12.0, 1200.0}, {6.0, 2.2, 1200.0}, {20.0, 20.0, 1200.0}, {28.0, 6.0, 1200.0}, {5.0, 16.0, 1200.0}, {26.0, 6.0, 1200.0}, {4.0, 5.0, 1200.0}, {0.0, 10.0, 1200.0}, {4.0, 6.0, 1200.0}, {4.0, 10.0, 1000.0}, {16.0, 5.0, 1000.0}, {6.0, 4.0, 1000.0}, {12.0, 4.0, 1000.0}, {2.5, 8.0, 1000.0}, {6.0, 4.0, 1000.0}}, FormMoves.AS);
    private static final int[] CHARGE = ArmoryMoves.joinInt(new int[]{12, 12, 12, 14, 20, 24, 14, 20, 22, 18, 18, 14, 15, 13, 14, 14, 16, 16, 18, 18, 18, 18, 14, 14, 12, 20, 10, 14}, FormMoves.CHARGE);

    private ArmoryMoves() {
    }

    @SuppressWarnings("unchecked")
    private static <A> A[] join(A[] a, A[] b) {
        A[] out = java.util.Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    private static int[] joinInt(int[] a, int[] b) {
        int[] out = java.util.Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    private static int idx(String t) {
        if ("wraps".equals(t)) {
            t = "fist_brawler";
        }
        for (int i = 0; i < T.length; ++i) {
            if (!T[i][0].equals(t)) continue;
            return i;
        }
        return -1;
    }

    public static boolean has(String t) {
        return ArmoryMoves.idx(t) >= 0;
    }

    public static String family(String t) {
        int i = ArmoryMoves.idx(t);
        return i < 0 ? null : T[i][1];
    }

    public static String elementOf(String t) {
        int i = ArmoryMoves.idx(t);
        return i < 0 ? "" : T[i][2];
    }

    public static String quickName(String t) {
        return T[ArmoryMoves.idx(t)][3];
    }

    public static String heavyName(String t) {
        return T[ArmoryMoves.idx(t)][4];
    }

    public static String artName(String t) {
        return T[ArmoryMoves.idx(t)][5];
    }

    public static String quickDesc(String t) {
        return DESC[ArmoryMoves.idx(t)][0];
    }

    public static String heavyDesc(String t) {
        return DESC[ArmoryMoves.idx(t)][1];
    }

    public static String artDesc(String t) {
        return DESC[ArmoryMoves.idx(t)][2];
    }

    public static double[] quickStats(String t) {
        return (double[])QS[ArmoryMoves.idx(t)].clone();
    }

    public static double[] heavyStats(String t) {
        return (double[])HS[ArmoryMoves.idx(t)].clone();
    }

    public static double[] artStats(String t) {
        return (double[])AS[ArmoryMoves.idx(t)].clone();
    }

    public static int chargeTicks(String t) {
        return CHARGE[ArmoryMoves.idx(t)];
    }

    public static String[] evoNames(String t) {
        return new String[]{"Greater " + ArmoryMoves.heavyName(t), "Ultimate " + ArmoryMoves.heavyName(t)};
    }

    public static String icon(String t, int slot) {
        return (slot == 0 ? "q_" : (slot == 1 ? "h_" : "a_")) + t;
    }

    public static void element(SkillCtx c) {
        if (!ArmoryMoves.has(c.in.type) || !"wand".equals(T[ArmoryMoves.idx(c.in.type)][1]) && !"fist_arcane".equals(c.in.type)) {
            return;
        }
        int e = Magic.element(c.p, 0);
        c.element = e >= 0 && e < Magic.ELEMENT.length ? Magic.ELEMENT[e] : "magic";
    }

    private static Vec3d dir(SkillCtx c, double deg) {
        double a = Math.toRadians(deg);
        double x = c.lx * Math.cos(a) - c.lz * Math.sin(a);
        double z = c.lx * Math.sin(a) + c.lz * Math.cos(a);
        return new Vec3d(x, 0.0, z);
    }

    private static Vec3d eye(SkillCtx c) {
        return new Vec3d(c.p.posX, c.eyeY() - 0.2, c.p.posZ);
    }

    private static EntityLivingBase target(SkillCtx c, double range) {
        List<EntityLivingBase> l = SkillMoves.aimTargets(c, range, 0.5);
        if (!l.isEmpty()) {
            return l.get(0);
        }
        EntityLivingBase best = null;
        double bd = range * range;
        for (EntityLivingBase t : SkillShapes.around(c.w, c.p.posX, c.p.posY, c.p.posZ, range)) {
            double d = t.getDistanceSq(c.p);
            if (!(d < bd)) continue;
            bd = d;
            best = t;
        }
        return best;
    }

    private static void bleed(EntityLivingBase t, int ticks) {
        SkillMoves.effect(t, MobEffects.WITHER, ticks, 0);
    }

    static EntitySkillBolt toss(SkillCtx c, Vec3d d, double speed, float dmg, int pierce, int life, boolean flat, float size) {
        Vec3d n = d.normalize();
        Vec3d from = ArmoryMoves.eye(c).add(n.scale(0.7));
        EntitySkillBolt b = new EntitySkillBolt(c, "armory", flat ? 5 : 4, size, from.x, from.y, from.z, n.scale(speed));
        b.setItem(c.p.getHeldItemMainhand());
        b.damage = dmg;
        b.pierce = pierce;
        b.maxLife = life;
        b.onHit = (bb, t) -> SkillShapes.damage(bb.ctx, t, bb.damage, SkillShapes.hit());
        b.onEnd = (bb, at) -> {};
        c.w.spawnEntity(b);
        return b;
    }

    private static void returning(EntitySkillBolt b, int out, double speed) {
        b.ghost = true;
        b.maxLife = out + 60;
        b.pierce = 999;
        b.onTick = bb -> {
            if (bb.ticksExisted == out) {
                bb.clearHits();
            }
            if (bb.ticksExisted >= out) {
                EntityPlayerMP p = bb.ctx.p;
                Vec3d to = new Vec3d(p.posX - bb.posX, p.posY + 1.2 - bb.posY, p.posZ - bb.posZ);
                double d = to.lengthVector();
                if (d < 1.3) {
                    bb.finish();
                    return;
                }
                Vec3d v = to.scale(speed / Math.max(0.01, d));
                bb.motionX = v.x;
                bb.motionY = v.y;
                bb.motionZ = v.z;
                bb.velocityChanged = true;
            }
        };
    }

    private static void orbit(EntitySkillBolt b, double r, double phase, int life, double turn) {
        b.ghost = true;
        b.maxLife = life;
        b.pierce = 999;
        b.onTick = bb -> {
            EntityPlayerMP p = bb.ctx.p;
            double a = phase + (double)bb.ticksExisted * turn;
            double nx = p.posX + Math.cos(a) * r;
            double nz = p.posZ + Math.sin(a) * r;
            double ny = p.posY + 1.0;
            bb.motionX = nx - bb.posX;
            bb.motionY = ny - bb.posY;
            bb.motionZ = nz - bb.posZ;
            bb.velocityChanged = true;
            if (bb.ticksExisted % 10 == 0) {
                bb.clearHits();
            }
        };
    }

    private static EntitySkillBolt mbolt(SkillCtx c, Vec3d d, float size, double speed, float dmg, int look) {
        EntitySkillBolt b = SkillMoves.bolt(c, "armory", look, size, speed, d, dmg);
        b.onHit = (bb, t) -> SkillShapes.damage(bb.ctx, t, bb.damage, SkillShapes.hit());
        b.onEnd = (bb, at) -> {};
        return b;
    }

    private static void boom(SkillCtx c, Vec3d at, double r, float dmg, double lift) {
        Fx.at(c.w, 5, c.el, at.x, at.y, at.z, r);
        SkillShapes.area(c, at.x, at.y, at.z, r, dmg, SkillShapes.hit().push(0.4).lift(lift).from(at).noFx());
        Fx.shake(c.w, at.x, at.y, at.z, 10.0, 0.6f, 5);
        Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 0.8f, 1.3f);
    }

    private static void slashFx(SkillCtx c, double x, double y, double z, Vec3d d, double size) {
        SkillMoves.fx(c, 0, c.el, x, y, z, d.x, 0.0, d.z, size, size, 3);
    }

    public static boolean cast(SkillCtx c) {
        if (FormMoves.cast(c)) {
            return true;
        }
        int i = ArmoryMoves.idx(c.in.type);
        if (i < 0) {
            return false;
        }
        if (c.slot == 0) {
            ArmoryMoves.quick(c, i);
        } else if (c.slot == 2) {
            ArmoryMoves.art(c, i);
            if (!c.aborted) {
                SkillMoves.artIntro(c);
            }
        } else {
            ArmoryMoves.heavy(c, i);
        }
        return true;
    }

    private static void quick(SkillCtx c, int i) {
        EntityPlayerMP p = c.p;
        double[] st = QS[i];
        float dmg = c.dmg(st[0], false);
        double r = st[1] * (double)c.size;
        double px = p.posX;
        double py = p.posY;
        double pz = p.posZ;
        Vec3d f = new Vec3d(c.lx, 0.0, c.lz);
        switch (c.in.type) {
            case "twinblades": {
                double go = Math.max(1.0, SkillShapes.freeDistance(p, c.lx, c.lz, 3.0f * c.size));
                double v = SkillShapes.dashSpeed(p, go);
                SkillShapes.launch(p, c.lx * v, p.onGround ? 0.1 : p.motionY, c.lz * v);
                Set<Integer> once = SkillShapes.set();
                SkillShapes.line(c, new Vec3d(px, py + 1.0, pz), f, go + 1.0, 1.3, dmg, SkillShapes.hit(), once);
                SkillMoves.fx(c, 9, c.el, px, py, pz, px + c.lx * go, py, pz + c.lz * go, 0.0, 0.0, 4);
                SkillServer.repeat(2, 3, 2, k -> {
                    ArmoryMoves.slashFx(c, p.posX, p.posY + 1.1, p.posZ, ArmoryMoves.dir(c, k == 0 ? 25.0 : -25.0), 2.2);
                    SkillShapes.area(c, p.posX + c.lx, p.posY, p.posZ + c.lz, 2.2, dmg * 0.7f, SkillShapes.hit().noFx());
                    SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 0.8f, 1.5f + (float)k * 0.2f);
                });
                break;
            }
            case "sickles": {
                SkillServer.repeat(0, 3, 2, k -> {
                    ArmoryMoves.slashFx(c, p.posX, p.posY + 1.0, p.posZ, ArmoryMoves.dir(c, k == 0 ? 30.0 : -30.0), 2.4);
                    for (EntityLivingBase t : SkillShapes.around(c.w, p.posX, p.posY, p.posZ, r)) {
                        double dx = t.posX - p.posX;
                        double dz = t.posZ - p.posZ;
                        double d = Math.sqrt(dx * dx + dz * dz);
                        if (!(d < 1.2) && !((dx * c.lx + dz * c.lz) / d > 0.4) || !SkillShapes.damage(c, t, dmg, SkillShapes.hit().noFx())) continue;
                        ArmoryMoves.bleed(t, 60);
                    }
                    SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 0.8f, 1.6f);
                });
                break;
            }
            case "claws": {
                SkillServer.repeat(0, 2, 3, k -> {
                    ArmoryMoves.slashFx(c, p.posX, p.posY + 1.0, p.posZ, ArmoryMoves.dir(c, (k - 1) * 20), 1.8);
                    SkillShapes.cone(c, r, Math.toRadians(45.0), dmg, SkillShapes.hit().noFx());
                    SkillMoves.snd(c, "minecraft:entity.player.attack.weak", 0.9f, 1.6f + (float)k * 0.1f);
                });
                break;
            }
            case "nunchaku": {
                SkillServer.repeat(0, 2, 4, k -> {
                    SkillShapes.cone(c, r, Math.toRadians(50.0), dmg, SkillShapes.hit().push(k == 3 ? 0.6 : 0.05));
                    Fx.at(c.w, Fx.v(10, 1), c.el, p.posX + c.lx * 1.6, p.posY + 1.1, p.posZ + c.lz * 1.6, 0.6);
                    SkillMoves.snd(c, "minecraft:entity.player.attack.knockback", 0.7f, 1.4f + (float)k * 0.15f);
                });
                break;
            }
            case "cleaver": {
                ArmoryMoves.slashFx(c, px, py + 1.2, pz, f, 2.8);
                for (EntityLivingBase t : SkillShapes.around(c.w, px, py, pz, r)) {
                    double dx = t.posX - px;
                    double dz = t.posZ - pz;
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (!(d < 1.2) && !((dx * c.lx + dz * c.lz) / d > 0.6) || !SkillShapes.damage(c, t, dmg, SkillShapes.hit().push(0.2))) continue;
                    ArmoryMoves.bleed(t, 80);
                }
                SkillMoves.snd(c, "minecraft:entity.player.attack.strong", 1.0f, 0.8f);
                break;
            }
            case "greataxe": {
                Vec3d from = new Vec3d(px, py + 0.5, pz);
                SkillShapes.line(c, from, f, r, 1.3, dmg, SkillShapes.hit().lift(0.2), null);
                Fx.send(c.w, 32, c.el, px + c.lx, py, pz + c.lz, c.lx, 0.0, c.lz, r, 0.0, 30, -1);
                SkillMoves.fx(c, 17, c.el, px + c.lx * 2.0, py, pz + c.lz * 2.0, 0.0, 0.0, 0.0, 1.2, 0.0, 6);
                SkillMoves.shake(c, 8.0, 0.6f, 5);
                SkillMoves.snd(c, "minecraft:entity.generic.explode", 0.6f, 1.4f);
                break;
            }
            case "handaxe": {
                EntitySkillBolt b = ArmoryMoves.toss(c, c.p.getLookVec(), 1.3 * (double)c.speed, dmg, 3, 40, false, 0.35f);
                ArmoryMoves.returning(b, 9, 1.4);
                SkillMoves.snd(c, "minecraft:entity.snowball.throw", 1.0f, 0.6f);
                break;
            }
            case "flail": {
                Vec3d from = new Vec3d(px, py + 1.0, pz);
                SkillShapes.line(c, from, f, r, 1.2, dmg, SkillShapes.hit().push(0.5), null);
                Fx.at(c.w, Fx.v(10, 2), c.el, px + c.lx * r, py + 1.0, pz + c.lz * r, 1.0);
                SkillMoves.snd(c, "minecraft:entity.irongolem.attack", 0.9f, 1.1f);
                break;
            }
            case "gauntlets": {
                SkillServer.repeat(0, 3, 3, k -> {
                    SkillShapes.cone(c, r, Math.toRadians(40.0), dmg, SkillShapes.hit().push(k == 2 ? 0.8 : 0.1));
                    Fx.at(c.w, Fx.v(10, 4), c.el, p.posX + c.lx * 1.5, p.posY + 1.2, p.posZ + c.lz * 1.5, 0.7);
                    SkillMoves.snd(c, "minecraft:entity.player.attack.knockback", 0.9f, 1.2f + (float)k * 0.15f);
                });
                break;
            }
            case "fist_brawler": {
                SkillServer.repeat(0, 3, 2, k -> {
                    Martial.pose(p, k == 0 ? 3 : 4, 6);
                    SkillShapes.cone(c, r, Math.toRadians(40.0), dmg, SkillShapes.hit().push(k == 1 ? 0.9 : 0.05));
                    Fx.at(c.w, 10, c.el, p.posX + c.lx * 1.5, p.posY + 1.3, p.posZ + c.lz * 1.5, 0.7);
                    SkillMoves.snd(c, "minecraft:entity.player.attack.strong", 0.8f, 1.3f + (float)k * 0.2f);
                });
                break;
            }
            case "fist_ironleg": {
                Martial.pose(p, 5, 8);
                SkillShapes.cone(c, r, Math.toRadians(30.0), dmg, SkillShapes.hit().push(1.1));
                SkillMoves.fx(c, 14, c.el, px + c.lx, py + 0.6, pz + c.lz, c.lx, 0.0, c.lz, r * 0.7, 0.6, 6);
                SkillMoves.snd(c, "minecraft:entity.player.attack.knockback", 1.0f, 1.1f);
                break;
            }
            case "fist_tiger": {
                SkillServer.repeat(0, 2, 3, k -> {
                    ArmoryMoves.slashFx(c, p.posX, p.posY + 1.0, p.posZ, ArmoryMoves.dir(c, (k - 1) * 25), 1.6);
                    for (EntityLivingBase t : SkillShapes.coneTargets(c, r, Math.toRadians(45.0))) {
                        if (!SkillShapes.damage(c, t, dmg, SkillShapes.hit().noFx())) continue;
                        ArmoryMoves.bleed(t, 40);
                    }
                    SkillMoves.snd(c, "minecraft:entity.player.attack.weak", 0.9f, 1.5f + (float)k * 0.1f);
                });
                break;
            }
            case "fist_stone": {
                for (EntityLivingBase t : SkillShapes.coneTargets(c, r, Math.toRadians(35.0))) {
                    if (!SkillShapes.damage(c, t, dmg, SkillShapes.hit().push(0.5))) continue;
                    SkillMoves.effect(t, MobEffects.WEAKNESS, 80, 1);
                }
                Fx.at(c.w, Fx.v(10, 2), c.el, px + c.lx * 1.6, py + 1.2, pz + c.lz * 1.6, 1.0);
                SkillMoves.snd(c, "minecraft:entity.irongolem.attack", 0.8f, 1.3f);
                break;
            }
            case "fist_palm": {
                SkillShapes.cone(c, r, Math.toRadians(40.0), dmg, SkillShapes.hit().push(2.0));
                SkillMoves.fx(c, 2, c.el, px + c.lx * 1.5, py + 1.1, pz + c.lz * 1.5, c.lx, 0.0, c.lz, 1.2, 0.0, 6);
                SkillMoves.snd(c, "minecraft:entity.enderdragon.flap", 0.7f, 1.6f);
                break;
            }
            case "fist_arcane": {
                SkillShapes.cone(c, r, Math.toRadians(40.0), dmg, SkillShapes.hit().push(0.3));
                Fx.at(c.w, 5, c.el, px + c.lx * 1.6, py + 1.2, pz + c.lz * 1.6, 0.6);
                SkillMoves.snd(c, "minecraft:entity.firework.blast", 0.6f, 1.6f);
                break;
            }
            case "scythe": {
                SkillMoves.fx(c, 14, c.el, px + c.lx, py + 0.9, pz + c.lz, c.lx, 0.0, c.lz, r * 0.9, 0.9, 8);
                SkillShapes.cone(c, r, Math.toRadians(80.0), dmg, SkillShapes.hit().push(0.3));
                SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 1.0f, 0.7f);
                break;
            }
            case "trident": {
                Vec3d from = new Vec3d(px, py + 1.1, pz);
                SkillShapes.line(c, from, f, r, 0.9, dmg, SkillShapes.hit().push(0.3), null);
                SkillMoves.fx(c, 4, 2, from.x, from.y, from.z, from.x + c.lx * r, from.y, from.z + c.lz * r, 0.35, 0.0, 3);
                SkillMoves.snd(c, "minecraft:entity.player.attack.strong", 0.9f, 1.3f);
                break;
            }
            case "whip": {
                Vec3d from = new Vec3d(px, py + 1.1, pz);
                SkillShapes.line(c, from, f, r, 0.8, dmg, SkillShapes.hit().push(0.2), null);
                SkillMoves.fx(c, 4, c.el, from.x, from.y, from.z, from.x + c.lx * r, from.y, from.z + c.lz * r, 0.15, 0.0, 3);
                SkillMoves.snd(c, "minecraft:entity.firework.blast", 0.7f, 1.8f);
                break;
            }
            case "repeater": {
                SkillServer.repeat(0, 2, 5, k -> {
                    Vec3d l = c.p.getLookVec();
                    Vec3d m = SkillMoves.muzzle(c);
                    SkillMoves.arrow(c, m.x, m.y, m.z, l.x * 3.0 * (double)c.speed, l.y * 3.0 * (double)c.speed, l.z * 3.0 * (double)c.speed, dmg, false);
                    SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 0.7f, 1.4f + (float)k * 0.05f);
                });
                break;
            }
            case "knives": {
                for (int a = -1; a <= 1; ++a) {
                    Vec3d l = c.p.getLookVec();
                    Vec3d d = new Vec3d(l.x * Math.cos((double)a * 0.12) - l.z * Math.sin((double)a * 0.12), l.y, l.x * Math.sin((double)a * 0.12) + l.z * Math.cos((double)a * 0.12));
                    ArmoryMoves.toss(c, d, 1.8 * (double)c.speed, dmg, 0, 25, false, 0.25f);
                }
                SkillMoves.snd(c, "minecraft:entity.snowball.throw", 1.0f, 1.4f);
                break;
            }
            case "chakram": {
                EntitySkillBolt b = ArmoryMoves.toss(c, c.p.getLookVec(), 1.4 * (double)c.speed, dmg, 3, 50, true, 0.4f);
                b.homing = 0.5;
                SkillMoves.snd(c, "minecraft:entity.snowball.throw", 1.0f, 1.0f);
                break;
            }
            case "boomerang": {
                EntitySkillBolt b = ArmoryMoves.toss(c, c.p.getLookVec(), 1.2 * (double)c.speed, dmg, 99, 40, true, 0.4f);
                ArmoryMoves.returning(b, 11, 1.3);
                SkillMoves.snd(c, "minecraft:entity.snowball.throw", 1.0f, 0.8f);
                break;
            }
            case "javelin": {
                ArmoryMoves.toss(c, c.p.getLookVec(), 2.2 * (double)c.speed, dmg, 5, 30, false, 0.4f);
                SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 0.6f);
                break;
            }
            case "m_wand": {
                ArmoryMoves.mbolt(c, c.p.getLookVec(), 0.25f, 1.6 * (double)c.speed, dmg, 1);
                SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 0.6f, 1.6f);
                break;
            }
            case "m_staff": {
                EntitySkillBolt b = ArmoryMoves.mbolt(c, c.p.getLookVec(), 0.6f, 0.7 * (double)c.speed, dmg, 2);
                double rr = r;
                b.onEnd = (bb, at) -> ArmoryMoves.boom(bb.ctx, at, rr, bb.damage * 0.6f, 0.2);
                SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 0.8f, 0.8f);
                break;
            }
            case "m_orb": {
                EntitySkillBolt b = ArmoryMoves.mbolt(c, c.p.getLookVec(), 0.4f, 0.9 * (double)c.speed, dmg, 0);
                b.homing = 0.35;
                b.target = ArmoryMoves.target(c, 20.0);
                b.maxLife = 60;
                SkillMoves.snd(c, "minecraft:entity.illusion_illager.cast_spell", 0.7f, 1.4f);
                break;
            }
            case "m_scepter": {
                ArmoryMoves.mbolt(c, c.p.getLookVec(), 0.35f, 1.3 * (double)c.speed, dmg, 0);
                for (EntityPlayer o : SkillMoves.allies(c, 6.0)) {
                    SkillMoves.effect(o, MobEffects.SPEED, 80, 0);
                    o.heal(2.0f);
                }
                Fx.on(p, 18, 12, 1.2, 0.0, 8);
                SkillMoves.snd(c, "minecraft:block.note.chime", 0.8f, 1.4f);
                break;
            }
            case "m_rune": {
                Vec3d at2 = SkillMoves.aimGround(c, 16.0);
                ArmoryMoves.rune(c, at2, 0, dmg, r);
                SkillMoves.snd(c, "minecraft:block.enchantment_table.use", 0.8f, 1.2f);
                break;
            }
        }
    }

    private static void heavy(SkillCtx c, int i) {
        EntityPlayerMP p = c.p;
        double[] st = HS[i];
        float dmg = c.dmg(st[0], false);
        double r = Math.max(2.0, st[1]) * (double)c.size;
        double px = p.posX;
        double py = p.posY;
        double pz = p.posZ;
        Vec3d f = new Vec3d(c.lx, 0.0, c.lz);
        switch (c.in.type) {
            case "twinblades": {
                Fx.send(c.w, 21, c.el, px, py, pz, 0.0, 0.0, 0.0, r * 0.6, 0.0, 18, p.getEntityId());
                SkillServer.repeat(0, 3, 6, k -> {
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, r, dmg, SkillShapes.hit().push(0.15).noFx());
                    SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 0.7f, 1.2f + (float)k * 0.08f);
                });
                break;
            }
            case "sickles": {
                for (EntityLivingBase t2 : SkillShapes.around(c.w, px, py, pz, r)) {
                    SkillShapes.pull(t2, px, pz, 0.7);
                }
                SkillMoves.fx(c, 8, c.el, px, py, pz, 0.0, 0.0, 0.0, r * 0.5, 2.0, 6);
                SkillServer.schedule(6, () -> {
                    Fx.send(c.w, 21, c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 2.2, 0.0, 6, p.getEntityId());
                    for (EntityLivingBase t : SkillShapes.around(c.w, p.posX, p.posY, p.posZ, 3.0)) {
                        if (!SkillShapes.damage(c, t, dmg, SkillShapes.hit().noFx())) continue;
                        ArmoryMoves.bleed(t, 80);
                    }
                    SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 1.0f, 0.9f);
                });
                break;
            }
            case "claws": {
                double go = Math.max(1.0, SkillShapes.freeDistance(p, c.lx, c.lz, r));
                double v = SkillShapes.dashSpeed(p, go);
                SkillShapes.launch(p, c.lx * v, p.onGround ? 0.1 : p.motionY, c.lz * v);
                SkillMoves.fx(c, 9, c.el, px, py, pz, px + c.lx * go, py, pz + c.lz * go, 0.0, 0.0, 4);
                Set<Integer> once = SkillShapes.set();
                for (EntityLivingBase t3 : SkillShapes.lineTargets(c.w, new Vec3d(px, py + 1.0, pz), f, go + 1.0, 1.4)) {
                    if (!once.add(t3.getEntityId()) || !SkillShapes.damage(c, t3, dmg, SkillShapes.hit())) continue;
                    ArmoryMoves.bleed(t3, 60);
                }
                SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 1.0f, 1.8f);
                break;
            }
            case "nunchaku": {
                p.getEntityData().setLong("ua_guard_until", c.w.getTotalWorldTime() + 60L);
                Fx.send(c.w, 21, c.el, px, py, pz, 0.0, 0.0, 0.0, 1.6, 0.0, 60, p.getEntityId());
                SkillServer.repeat(0, 15, 4, k -> SkillShapes.area(c, p.posX, p.posY, p.posZ, r, dmg, SkillShapes.hit().push(0.4).noFx()));
                SkillMoves.snd(c, "minecraft:item.shield.block", 1.0f, 1.2f);
                break;
            }
            case "cleaver": {
                SkillMoves.fx(c, 17, c.el, px, py, pz, 0.0, 0.0, 0.0, r * 0.4, 0.0, 8);
                SkillMoves.fx(c, 2, c.el, px, py + 0.1, pz, 0.0, 0.0, 0.0, r, 0.0, 6);
                for (EntityLivingBase t4 : SkillShapes.around(c.w, px, py, pz, r)) {
                    if (!SkillShapes.damage(c, t4, dmg, SkillShapes.hit().lift(st[3]).push(st[4]))) continue;
                    ArmoryMoves.bleed(t4, 100);
                }
                SkillMoves.shake(c, 10.0, 0.8f, 6);
                SkillMoves.snd(c, "minecraft:entity.generic.explode", 0.7f, 1.2f);
                break;
            }
            case "greataxe": {
                for (int k2 = 0; k2 < 2; ++k2) {
                    int kk = k2;
                    SkillServer.schedule(1 + k2 * 7, () -> {
                        Fx.send(c.w, 21, c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, r * 0.6, 0.0, 6, p.getEntityId());
                        SkillShapes.area(c, p.posX, p.posY, p.posZ, r, dmg * (kk == 0 ? 0.8f : 1.0f), SkillShapes.hit().push(0.8).noFx());
                        SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 1.0f, 0.6f);
                    });
                }
                break;
            }
            case "handaxe": {
                for (int a = -1; a <= 1; ++a) {
                    ArmoryMoves.toss(c, ArmoryMoves.dir(c, a * 20).addVector(0.0, c.p.getLookVec().y, 0.0), 1.4 * (double)c.speed, dmg, 2, 30, false, 0.35f);
                }
                SkillMoves.snd(c, "minecraft:entity.snowball.throw", 1.0f, 0.7f);
                break;
            }
            case "flail": {
                Fx.send(c.w, 21, c.el, px, py, pz, 0.0, 0.0, 0.0, r * 0.6, 0.0, 10, p.getEntityId());
                SkillServer.schedule(10, () -> {
                    Fx.at(c.w, Fx.v(5, 4), c.el, p.posX + c.lx * 2.0, p.posY, p.posZ + c.lz * 2.0, r * 0.6);
                    for (EntityLivingBase t : SkillShapes.around(c.w, p.posX, p.posY, p.posZ, r)) {
                        if (!SkillShapes.damage(c, t, dmg, SkillShapes.hit().push(0.6).noFx())) continue;
                        SkillMoves.effect(t, MobEffects.WEAKNESS, 100, 1);
                    }
                    SkillMoves.shake(c, 10.0, 0.8f, 6);
                    SkillMoves.snd(c, "minecraft:entity.irongolem.attack", 1.0f, 0.7f);
                });
                break;
            }
            case "fist_brawler": {
                Martial.pose(p, 1, 10);
                SkillShapes.cone(c, r, Math.toRadians(40.0), dmg, SkillShapes.hit().lift(st[3]).push(st[4]).stagger());
                Fx.at(c.w, 5, c.el, px + c.lx * 1.5, py + 1.6, pz + c.lz * 1.5, 1.0);
                SkillMoves.shake(c, 8.0, 0.6f, 4);
                SkillMoves.snd(c, "minecraft:entity.player.attack.crit", 1.0f, 0.8f);
                break;
            }
            case "fist_ironleg": {
                Martial.pose(p, 6, 14);
                Fx.send(c.w, 21, c.el, px, py, pz, 0.0, 0.0, 0.0, r * 0.6, 0.0, 12, p.getEntityId());
                SkillServer.repeat(0, 6, 2, k -> {
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, r, dmg, SkillShapes.hit().lift(st[3]).push(st[4]).noFx());
                    SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 0.9f, 1.0f + (float)k * 0.2f);
                });
                break;
            }
            case "fist_tiger": {
                double go = Math.max(1.0, SkillShapes.freeDistance(p, c.lx, c.lz, r));
                double v = SkillShapes.dashSpeed(p, go);
                SkillShapes.launch(p, c.lx * v, 0.25, c.lz * v);
                SkillMoves.fx(c, 9, c.el, px, py, pz, px + c.lx * go, py, pz + c.lz * go, 0.0, 0.0, 4);
                Set<Integer> once = SkillShapes.set();
                for (EntityLivingBase t5 : SkillShapes.lineTargets(c.w, new Vec3d(px, py + 1.0, pz), f, go + 1.0, 1.5)) {
                    if (!once.add(t5.getEntityId()) || !SkillShapes.damage(c, t5, dmg, SkillShapes.hit())) continue;
                    ArmoryMoves.bleed(t5, 100);
                }
                SkillMoves.snd(c, "minecraft:entity.wolf.growl", 0.8f, 1.4f);
                break;
            }
            case "fist_stone": {
                SkillMoves.fx(c, 2, c.el, px, py + 0.1, pz, 0.0, 0.0, 0.0, r, 0.0, 6);
                SkillMoves.fx(c, 17, c.el, px, py, pz, 0.0, 0.0, 0.0, r * 0.4, 0.0, 8);
                for (EntityLivingBase t6 : SkillShapes.around(c.w, px, py, pz, r)) {
                    if (!SkillShapes.damage(c, t6, dmg, SkillShapes.hit().lift(st[3]).push(st[4]))) continue;
                    SkillMoves.effect(t6, MobEffects.SLOWNESS, 40, 4);
                }
                SkillMoves.shake(c, 10.0, 1.0f, 6);
                SkillMoves.snd(c, "minecraft:entity.generic.explode", 0.8f, 0.7f);
                break;
            }
            case "fist_palm": {
                p.getEntityData().setLong("ua_parry_until", c.w.getTotalWorldTime() + 30L);
                p.getEntityData().setFloat("ua_parry_dmg", dmg);
                Fx.on(p, 19, c.el, 0.9, 0.0, 30);
                SkillMoves.snd(c, "minecraft:item.shield.block", 0.9f, 1.5f);
                break;
            }
            case "fist_arcane": {
                Fx.at(c.w, Fx.v(5, 3), c.el, px + c.lx, py + 1.0, pz + c.lz, 1.4);
                SkillShapes.area(c, px + c.lx, py, pz + c.lz, r, dmg, SkillShapes.hit().push(st[4]));
                SkillMoves.snd(c, "minecraft:entity.generic.explode", 0.6f, 1.4f);
                break;
            }
            case "gauntlets": {
                SkillShapes.cone(c, r, Math.toRadians(45.0), dmg, SkillShapes.hit().lift(st[3]).push(st[4]));
                Fx.at(c.w, Fx.v(5, 4), c.el, px + c.lx * 1.8, py + 1.1, pz + c.lz * 1.8, 1.2);
                SkillMoves.shake(c, 8.0, 0.8f, 5);
                SkillMoves.snd(c, "minecraft:entity.irongolem.attack", 1.0f, 1.0f);
                break;
            }
            case "scythe": {
                SkillMoves.fx(c, 14, c.el, px, py + 0.9, pz, c.lx, 0.0, c.lz, r, 2.0, 10);
                int n = SkillShapes.area(c, px, py, pz, r, dmg, SkillShapes.hit().push(0.4));
                if (n > 0) {
                    p.heal(Math.min(8.0f, (float)n * 1.0f));
                    Fx.on(p, 18, c.el, 1.0, 0.0, 8);
                }
                SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 1.0f, 0.5f);
                break;
            }
            case "trident": {
                EntitySkillBolt b = ArmoryMoves.toss(c, c.p.getLookVec(), 1.8 * (double)c.speed, dmg * 0.5f, 0, 30, false, 0.45f);
                float big = dmg;
                double rr = r;
                b.onEnd = (bb, at) -> {
                    bb.world.addWeatherEffect(new EntityLightningBolt(bb.world, at.x, at.y, at.z, true));
                    Fx.at(bb.world, Fx.v(5, 1), 3, at.x, at.y, at.z, rr);
                    SkillShapes.area(bb.ctx, at.x, at.y, at.z, rr, big, SkillShapes.hit().lift(0.3).from((Vec3d)at).noFx());
                };
                SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 0.5f);
                break;
            }
            case "whip": {
                Vec3d from = new Vec3d(px, py + 1.1, pz);
                SkillMoves.fx(c, 4, c.el, from.x, from.y, from.z, from.x + c.lx * r, from.y, from.z + c.lz * r, 0.18, 0.0, 4);
                for (EntityLivingBase t7 : SkillShapes.lineTargets(c.w, from, f, r, 1.0)) {
                    if (!SkillShapes.damage(c, t7, dmg, SkillShapes.hit())) continue;
                    SkillShapes.pull(t7, px, pz, 1.2);
                    SkillMoves.effect(t7, MobEffects.SLOWNESS, 60, 2);
                }
                SkillMoves.snd(c, "minecraft:entity.firework.blast", 0.9f, 1.4f);
                break;
            }
            case "repeater": {
                for (int k3 = 0; k3 < 12; ++k3) {
                    Vec3d d = ArmoryMoves.dir(c, -45.0 + (double)k3 * 8.181818181818182);
                    Vec3d m = SkillMoves.muzzle(c);
                    SkillMoves.arrow(c, m.x, m.y, m.z, d.x * 2.6 * (double)c.speed, c.p.getLookVec().y * 2.6, d.z * 2.6 * (double)c.speed, dmg, false);
                }
                SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 1.0f);
                break;
            }
            case "knives": {
                for (int k4 = 0; k4 < 8; ++k4) {
                    ArmoryMoves.toss(c, ArmoryMoves.dir(c, k4 * 45), 1.5 * (double)c.speed, dmg, 1, 20, false, 0.25f);
                }
                SkillMoves.snd(c, "minecraft:entity.snowball.throw", 1.0f, 1.6f);
                break;
            }
            case "chakram": {
                EntitySkillBolt b = ArmoryMoves.toss(c, c.p.getLookVec(), 1.2 * (double)c.speed, dmg, 999, 70, true, 0.5f);
                b.ghost = true;
                double rr = r;
                b.onTick = bb -> {
                    if (bb.ticksExisted == 6) {
                        bb.motionZ = 0.0;
                        bb.motionY = 0.0;
                        bb.motionX = 0.0;
                        bb.velocityChanged = true;
                    }
                    if (bb.ticksExisted > 6 && bb.ticksExisted % 5 == 0) {
                        SkillShapes.area(bb.ctx, bb.posX, bb.posY - 1.0, bb.posZ, rr, bb.damage, SkillShapes.hit().noFx());
                        Fx.at(bb.world, 0, bb.ctx.el, bb.posX, bb.posY, bb.posZ, rr * 0.6);
                    }
                };
                SkillMoves.snd(c, "minecraft:entity.snowball.throw", 1.0f, 1.2f);
                break;
            }
            case "boomerang": {
                for (int k5 = 0; k5 < 1; ++k5) {
                    EntitySkillBolt b = ArmoryMoves.toss(c, f, 0.5, dmg, 999, 50, true, 0.45f);
                    ArmoryMoves.orbit(b, r, Math.atan2(c.lz, c.lx), 50, 0.16);
                }
                SkillMoves.snd(c, "minecraft:entity.snowball.throw", 1.0f, 0.9f);
                break;
            }
            case "javelin": {
                EntitySkillBolt b = ArmoryMoves.toss(c, c.p.getLookVec(), 2.0 * (double)c.speed, dmg * 0.5f, 0, 30, false, 0.45f);
                float big = dmg;
                double rr = r;
                b.onEnd = (bb, at) -> ArmoryMoves.boom(bb.ctx, at, rr, big, 0.3);
                SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 0.5f);
                break;
            }
            case "m_wand": {
                EntitySkillBolt b = ArmoryMoves.mbolt(c, c.p.getLookVec(), 0.3f, 1.5 * (double)c.speed, dmg, 1);
                b.onHit = (bb, t) -> {
                    SkillShapes.damage(bb.ctx, t, bb.damage, SkillShapes.hit());
                    int chains = 2;
                    for (EntityLivingBase o : SkillShapes.around(bb.world, t.posX, t.posY, t.posZ, 6.0)) {
                        if (o == t || chains-- <= 0) continue;
                        Fx.send(bb.world, 15, bb.ctx.el, t.posX, t.posY + (double)t.height * 0.6, t.posZ, o.posX, o.posY + (double)o.height * 0.6, o.posZ, 0.6, 0.0, 4, -1);
                        SkillShapes.damage(bb.ctx, o, bb.damage * 0.7f, SkillShapes.hit().noFx());
                    }
                };
                SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 0.7f, 1.4f);
                break;
            }
            case "m_staff": {
                Vec3d at2 = SkillMoves.aimGround(c, 18.0);
                SkillMoves.fx(c, 6, c.el, at2.x, at2.y, at2.z, 0.0, 0.0, 0.0, r, 1.0, 10);
                SkillServer.schedule(4, () -> {
                    SkillShapes.area(c, at2.x, at2.y, at2.z, r, dmg, SkillShapes.hit().lift(st[3]).from(at2));
                    SkillMoves.shake(c, 10.0, 0.6f, 5);
                });
                SkillMoves.snd(c, "minecraft:entity.evocation_illager.cast_spell", 0.9f, 1.0f);
                break;
            }
            case "m_orb": {
                for (int k6 = 0; k6 < 3; ++k6) {
                    EntitySkillBolt b = ArmoryMoves.mbolt(c, f, 0.35f, 0.5, dmg, 0);
                    ArmoryMoves.orbit(b, r, (double)k6 * Math.PI * 2.0 / 3.0, 80, 0.18);
                }
                SkillMoves.snd(c, "minecraft:entity.illusion_illager.cast_spell", 0.8f, 1.2f);
                break;
            }
            case "m_scepter": {
                SkillMoves.fx(c, 2, 12, px, py + 0.1, pz, 0.0, 0.0, 0.0, r, 0.0, 10);
                for (EntityPlayer o : SkillMoves.allies(c, r)) {
                    o.heal(6.0f);
                    SkillMoves.effect(o, MobEffects.ABSORPTION, 160, 0);
                    SkillMoves.effect(o, MobEffects.RESISTANCE, 120, 0);
                    Fx.on(o, 18, 12, 1.5, 0.0, 10);
                }
                SkillMoves.snd(c, "minecraft:block.note.chime", 1.0f, 1.0f);
                break;
            }
            case "m_rune": {
                Vec3d at3 = SkillMoves.aimGround(c, 14.0);
                Vec3d s = new Vec3d(-c.lz, 0.0, c.lx);
                for (int k7 = -1; k7 <= 1; ++k7) {
                    ArmoryMoves.rune(c, at3.add(s.scale((double)k7 * 2.5)), k7 + 2, dmg, r);
                }
                SkillMoves.snd(c, "minecraft:block.enchantment_table.use", 1.0f, 0.9f);
                break;
            }
        }
    }

    private static void rune(SkillCtx c, Vec3d at, int kind, float dmg, double r) {
        Fx.send(c.w, 12, c.el, at.x, at.y + 0.05, at.z, 0.0, 0.0, 0.0, 1.4, 0.0, 200, -1);
        boolean[] done = new boolean[]{false};
        SkillServer.repeat(10, 5, 40, k -> {
            if (done[0]) {
                return;
            }
            if (SkillShapes.around(c.w, at.x, at.y, at.z, 1.6).isEmpty()) {
                return;
            }
            done[0] = true;
            if (kind == 1) {
                Fx.at(c.w, Fx.v(3, 3), c.el, at.x, at.y + 0.5, at.z, r);
                for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, r)) {
                    SkillShapes.damage(c, t, dmg * 0.4f, SkillShapes.hit().noFx());
                    SkillMoves.effect(t, MobEffects.SLOWNESS, 80, 2);
                }
            } else if (kind == 3) {
                Fx.at(c.w, Fx.v(6, 3), c.el, at.x, at.y, at.z, r * 0.6);
                for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, r)) {
                    SkillShapes.damage(c, t, dmg * 0.4f, SkillShapes.hit().noFx());
                    SkillMoves.effect(t, MobEffects.SLOWNESS, 50, 6);
                }
            } else {
                ArmoryMoves.boom(c, at.addVector(0.0, 0.5, 0.0), r, dmg, 0.3);
            }
        });
    }

    private static void art(SkillCtx c, int i) {
        EntityPlayerMP p = c.p;
        double[] st = AS[i];
        float per = c.dmg(st[0], st[0] < 10.0);
        double R = st[1] * (double)c.size;
        double px = p.posX;
        double py = p.posY;
        double pz = p.posZ;
        switch (c.in.type) {
            case "twinblades": {
                EntityLivingBase t2 = ArmoryMoves.target(c, R);
                if (t2 == null) {
                    ArmoryMoves.refundMiss(c);
                    break;
                }
                double dx = p.posX - t2.posX;
                double dz = p.posZ - t2.posZ;
                double d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
                SkillShapes.safeTeleport(p, t2.posX + dx / d * 1.4, t2.posY, t2.posZ + dz / d * 1.4, p.rotationYaw, p.rotationPitch);
                SkillMoves.effect(p, MobEffects.RESISTANCE, 40, 2);
                SkillServer.repeat(2, 2, 8, k -> {
                    if (!t2.isDead && !p.isDead) {
                        SkillShapes.damage(c, t2, per, SkillShapes.hit().noFx());
                        Fx.at(c.w, 1, c.el, t2.posX, t2.posY + (double)t2.height * 0.6, t2.posZ, 1.0);
                        SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 0.8f, 1.3f + (float)k * 0.08f);
                    }
                });
                break;
            }
            case "sickles": {
                EntityLivingBase t3 = ArmoryMoves.target(c, R);
                if (t3 == null) {
                    ArmoryMoves.refundMiss(c);
                    break;
                }
                Vec3d to = new Vec3d(t3.posX - px, 0.0, t3.posZ - pz);
                double d = Math.max(0.1, to.lengthVector());
                SkillShapes.launch(p, to.x / d * Math.min(2.2, d / 4.0), 0.55, to.z / d * Math.min(2.2, d / 4.0));
                SkillMoves.onLanding(p, 4, 30, () -> SkillServer.repeat(0, 2, 6, k -> {
                    if (!t3.isDead && !p.isDead) {
                        SkillShapes.damage(c, t3, per, SkillShapes.hit().noFx());
                        ArmoryMoves.bleed(t3, 100);
                        Fx.at(c.w, 0, c.el, t3.posX, t3.posY + (double)t3.height * 0.5, t3.posZ, 1.4);
                        SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 0.8f, 1.5f);
                    }
                }));
                break;
            }
            case "claws": {
                SkillMoves.effect(p, MobEffects.HASTE, 100, 3);
                SkillMoves.effect(p, MobEffects.STRENGTH, 100, 0);
                SkillMoves.effect(p, MobEffects.SPEED, 100, 1);
                Fx.on(p, 19, c.el, 0.9, 0.0, 100);
                SkillShapes.area(c, px, py, pz, R, per, SkillShapes.hit().push(0.3));
                SkillMoves.snd(c, "minecraft:entity.wolf.growl", 1.0f, 0.8f);
                break;
            }
            case "nunchaku": {
                EntityLivingBase t4 = ArmoryMoves.target(c, R);
                if (t4 == null) {
                    ArmoryMoves.refundMiss(c);
                    break;
                }
                SkillServer.repeat(0, 2, 10, k -> {
                    if (!t4.isDead && !p.isDead) {
                        SkillShapes.damage(c, t4, per, SkillShapes.hit().noFx());
                        Fx.at(c.w, Fx.v(10, 1), c.el, t4.posX, t4.posY + (double)t4.height * 0.6, t4.posZ, 0.6);
                        SkillMoves.snd(c, "minecraft:entity.player.attack.knockback", 0.7f, 1.0f + (float)k * 0.08f);
                        if (k == 9) {
                            SkillMoves.effect(t4, MobEffects.SLOWNESS, 40, 6);
                            SkillMoves.effect(t4, MobEffects.WEAKNESS, 40, 2);
                        }
                    }
                });
                break;
            }
            case "cleaver": {
                EntityLivingBase t5 = ArmoryMoves.target(c, R);
                if (t5 == null) {
                    ArmoryMoves.refundMiss(c);
                    break;
                }
                float miss = 1.0f - t5.getHealth() / Math.max(1.0f, t5.getMaxHealth());
                SkillShapes.damage(c, t5, per * (1.0f + 2.0f * miss), SkillShapes.hit().push(0.5));
                Fx.at(c.w, Fx.v(5, 2), 9, t5.posX, t5.posY + (double)t5.height * 0.5, t5.posZ, 1.5);
                SkillMoves.fx(c, 30, 9, t5.posX, t5.posY, t5.posZ, c.lx, 0.0, c.lz, 4.0, 6.0, 20);
                SkillMoves.shake(c, 10.0, 1.0f, 6);
                SkillMoves.snd(c, "minecraft:entity.generic.explode", 0.8f, 0.8f);
                break;
            }
            case "greataxe": {
                Vec3d from = new Vec3d(px, py, pz);
                Vec3d f = new Vec3d(c.lx, 0.0, c.lz);
                Fx.send(c.w, 32, c.el, px, py, pz, c.lx, 0.0, c.lz, R, 0.0, 40, -1);
                SkillMoves.fx(c, 16, 5, px + c.lx, py, pz + c.lz, c.lx, 0.0, c.lz, 0.0, R, 8);
                Set<Integer> once = SkillShapes.set();
                SkillServer.repeat(0, 2, 7, k -> {
                    double a = (double)k * R / 7.0;
                    double b = (double)(k + 1) * R / 7.0;
                    SkillShapes.line(c, from.add(f.scale(a)), f, b - a, 1.6, per, SkillShapes.hit().lift(0.6), once);
                });
                SkillMoves.shake(c, 14.0, 1.2f, 8);
                SkillMoves.snd(c, "minecraft:entity.generic.explode", 1.0f, 0.6f);
                break;
            }
            case "handaxe": {
                for (int k2 = 0; k2 < 3; ++k2) {
                    EntitySkillBolt b = ArmoryMoves.toss(c, new Vec3d(c.lx, 0.0, c.lz), 0.5, per, 999, 80, false, 0.35f);
                    ArmoryMoves.orbit(b, R, (double)k2 * Math.PI * 2.0 / 3.0, 80, 0.25);
                }
                SkillMoves.snd(c, "minecraft:entity.snowball.throw", 1.0f, 0.8f);
                break;
            }
            case "flail": {
                EntitySkillBolt b = ArmoryMoves.toss(c, c.p.getLookVec(), 1.6 * (double)c.speed, per, 0, (int)(R / 1.6) + 4, false, 0.5f);
                b.onHit = (bb, t) -> {
                    SkillShapes.damage(bb.ctx, t, bb.damage, SkillShapes.hit());
                    SkillShapes.pull(t, bb.ctx.p.posX, bb.ctx.p.posZ, 1.6);
                    SkillMoves.effect(t, MobEffects.SLOWNESS, 40, 3);
                    Fx.send(bb.world, 15, 0, bb.ctx.p.posX, bb.ctx.p.posY + 1.2, bb.ctx.p.posZ, t.posX, t.posY + 1.0, t.posZ, 0.4, 0.0, 6, -1);
                };
                SkillMoves.snd(c, "minecraft:entity.irongolem.attack", 1.0f, 0.6f);
                break;
            }
            case "fist_brawler": {
                EntityLivingBase t6 = ArmoryMoves.target(c, R);
                if (t6 == null) {
                    ArmoryMoves.refundMiss(c);
                    break;
                }
                double dx = p.posX - t6.posX;
                double dz = p.posZ - t6.posZ;
                double d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
                SkillShapes.safeTeleport(p, t6.posX + dx / d * 1.3, t6.posY, t6.posZ + dz / d * 1.3, p.rotationYaw, p.rotationPitch);
                SkillServer.repeat(2, 3, 6, k -> {
                    if (p.isDead) {
                        return;
                    }
                    Martial.pose(p, k == 5 ? 2 : (k % 2 == 0 ? 3 : 4), k == 5 ? 10 : 4);
                    if (!t6.isDead) {
                        SkillShapes.damage(c, t6, k == 5 ? per * 2.0f : per, k == 5 ? SkillShapes.hit().push(2.2).lift(0.4) : SkillShapes.hit().noFx());
                        Fx.at(c.w, Fx.v(10, 3), c.el, t6.posX, t6.posY + (double)t6.height * 0.6, t6.posZ, k == 5 ? 1.4 : 0.6);
                        SkillMoves.snd(c, "minecraft:entity.player.attack.strong", 0.8f, 1.0f + (float)k * 0.1f);
                    }
                });
                break;
            }
            case "fist_ironleg": {
                Martial.pose(p, 8, 26);
                SkillShapes.launch(p, p.motionX, 1.15, p.motionZ);
                SkillMoves.snd(c, "minecraft:entity.enderdragon.flap", 0.8f, 1.2f);
                SkillServer.schedule(12, () -> {
                    if (!p.isDead && !p.onGround) {
                        SkillShapes.launch(p, 0.0, -1.5, 0.0);
                        p.fallDistance = 0.0f;
                    }
                });
                SkillMoves.onLanding(p, 4, 60, () -> {
                    if (p.isDead) {
                        return;
                    }
                    p.fallDistance = 0.0f;
                    SkillMoves.fx(c, 2, c.el, p.posX, p.posY + 0.1, p.posZ, 0.0, 0.0, 0.0, R, 0.0, 8);
                    SkillMoves.fx(c, 17, c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, R * 0.4, 0.0, 8);
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, R, per, SkillShapes.hit().lift(0.5).push(0.6));
                    SkillMoves.shake(c, 14.0, 1.2f, 6);
                    SkillMoves.snd(c, "minecraft:entity.generic.explode", 1.0f, 0.8f);
                });
                break;
            }
            case "fist_tiger": {
                SkillMoves.effect(p, MobEffects.HASTE, 120, 3);
                SkillMoves.effect(p, MobEffects.SPEED, 120, 1);
                p.getEntityData().setLong("ua_tiger_until", c.w.getTotalWorldTime() + 120L);
                Fx.on(p, 19, c.el, 0.9, 0.0, 120);
                for (EntityLivingBase t7 : SkillShapes.around(c.w, px, py, pz, R)) {
                    if (!SkillShapes.damage(c, t7, per, SkillShapes.hit().push(0.3))) continue;
                    ArmoryMoves.bleed(t7, 80);
                }
                SkillMoves.snd(c, "minecraft:entity.wolf.growl", 1.0f, 0.7f);
                break;
            }
            case "fist_stone": {
                SkillMoves.effect(p, MobEffects.RESISTANCE, 120, 1);
                p.getEntityData().setLong("ua_stone_until", c.w.getTotalWorldTime() + 120L);
                Fx.on(p, 19, c.el, 1.0, 0.0, 120);
                SkillMoves.fx(c, 2, c.el, px, py + 0.1, pz, 0.0, 0.0, 0.0, R, 0.0, 6);
                SkillShapes.area(c, px, py, pz, R, per, SkillShapes.hit().lift(0.3).push(0.5));
                SkillMoves.shake(c, 10.0, 0.8f, 5);
                SkillMoves.snd(c, "minecraft:block.anvil.land", 0.7f, 0.6f);
                break;
            }
            case "fist_palm": {
                EntityLivingBase t8 = ArmoryMoves.target(c, R);
                if (t8 == null) {
                    ArmoryMoves.refundMiss(c);
                    break;
                }
                SkillServer.repeat(0, 3, 12, k -> {
                    if (!t8.isDead && !p.isDead) {
                        SkillShapes.damage(c, t8, per, k == 11 ? SkillShapes.hit().push(2.5) : SkillShapes.hit().noFx());
                        p.heal(0.5f);
                        Fx.at(c.w, Fx.v(10, 4), c.el, t8.posX, t8.posY + (double)t8.height * 0.6, t8.posZ, 0.5);
                        SkillMoves.snd(c, "minecraft:entity.player.attack.weak", 0.7f, 1.2f + (float)k * 0.04f);
                    }
                });
                break;
            }
            case "fist_arcane": {
                p.getEntityData().setLong("ua_avatar_until", c.w.getTotalWorldTime() + 160L);
                Fx.on(p, 19, c.el, 1.0, 0.0, 160);
                Fx.at(c.w, Fx.v(3, 2), c.el, px, py + 1.0, pz, 1.6);
                SkillShapes.area(c, px, py, pz, R, per, SkillShapes.hit().push(0.5));
                SkillMoves.snd(c, "minecraft:entity.evocation_illager.cast_spell", 0.9f, 1.2f);
                break;
            }
            case "gauntlets": {
                SkillServer.repeat(0, 6, 3, k -> {
                    double rr = 3 + k * 2;
                    SkillMoves.fx(c, 2, c.el, p.posX, p.posY + 0.1, p.posZ, 0.0, 0.0, 0.0, rr * (double)c.size, 0.0, 6);
                    SkillMoves.fx(c, 17, c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, rr * 0.4, 0.0, 6);
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, rr * (double)c.size, per, SkillShapes.hit().lift(0.5).push(0.4).noFx());
                    SkillMoves.shake(c, 12.0, 1.0f, 5);
                    SkillMoves.snd(c, "minecraft:entity.generic.explode", 0.8f, 1.0f - (float)k * 0.1f);
                });
                break;
            }
            case "scythe": {
                EntitySkillBolt b = ArmoryMoves.toss(c, c.p.getLookVec(), 0.9, per, 999, 60, true, 0.9f);
                ArmoryMoves.returning(b, 14, 1.0);
                double rr = 2.5 * (double)c.size;
                Consumer<EntitySkillBolt> back = b.onTick;
                b.onTick = bb -> {
                    back.accept((EntitySkillBolt)bb);
                    if (bb.ticksExisted % 4 == 0) {
                        SkillShapes.area(bb.ctx, bb.posX, bb.posY - 1.0, bb.posZ, rr, bb.damage * 0.5f, SkillShapes.hit().noFx());
                    }
                };
                SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 1.0f, 0.4f);
                break;
            }
            case "trident": {
                int k3 = -1;
                while (k3 <= 1) {
                    Vec3d d = ArmoryMoves.dir(c, k3 * 40);
                    Vec3d from = new Vec3d(px, py + 0.6, pz);
                    int kk = k3++;
                    SkillServer.schedule(2 + (kk + 1) * 4, () -> {
                        SkillMoves.fx(c, 14, 2, from.x + d.x, from.y, from.z + d.z, d.x, 0.0, d.z, 3.0, 1.0, 10);
                        SkillShapes.line(c, from, d, R, 1.8, per, SkillShapes.hit().push(1.2).lift(0.2), null);
                        SkillMoves.snd(c, "minecraft:entity.generic.splash", 1.0f, 0.8f);
                    });
                }
                break;
            }
            case "whip": {
                for (int k4 = -2; k4 <= 2; ++k4) {
                    Vec3d d = ArmoryMoves.dir(c, k4 * 30);
                    Vec3d from = new Vec3d(px, py + 1.1, pz);
                    SkillMoves.fx(c, 4, c.el, from.x, from.y, from.z, from.x + d.x * R, from.y, from.z + d.z * R, 0.15, 0.0, 4);
                    for (EntityLivingBase t9 : SkillShapes.lineTargets(c.w, from, d, R, 0.9)) {
                        if (!SkillShapes.damage(c, t9, per, SkillShapes.hit().noFx())) continue;
                        SkillMoves.effect(t9, MobEffects.SLOWNESS, 80, 2);
                    }
                }
                SkillMoves.snd(c, "minecraft:entity.firework.blast", 1.0f, 1.2f);
                break;
            }
            case "repeater": {
                Vec3d at = SkillMoves.aimGround(c, 28.0);
                SkillMoves.fx(c, 12, c.el, at.x, at.y + 0.05, at.z, 0.0, 0.0, 0.0, R, 0.0, 40);
                SkillServer.repeat(6, 10, 3, k -> SkillMoves.rain(c, at.x, at.y, at.z, R, 20, per, false));
                break;
            }
            case "knives": {
                List<EntityLivingBase> list = SkillMoves.aimTargets(c, R, 0.3);
                int n = 0;
                for (EntityLivingBase t10 : list) {
                    if (n++ >= 5) break;
                    Fx.send(c.w, 12, 10, t10.posX, t10.posY + 0.05, t10.posZ, 0.0, 0.0, 0.0, 1.0, 0.0, 60, t10.getEntityId());
                    SkillServer.schedule(60, () -> {
                        if (!t10.isDead) {
                            Fx.at(c.w, Fx.v(5, 3), 10, t10.posX, t10.posY + (double)t10.height * 0.5, t10.posZ, 1.6);
                            SkillShapes.damage(c, t10, per, SkillShapes.hit().push(0.3).noFx());
                            Fx.sound(c.w, t10.posX, t10.posY, t10.posZ, "minecraft:entity.generic.explode", 0.6f, 1.6f);
                        }
                    });
                }
                SkillMoves.snd(c, "minecraft:entity.evocation_illager.prepare_attack", 1.0f, 1.4f);
                break;
            }
            case "chakram": {
                for (int k5 = 0; k5 < 3; ++k5) {
                    EntitySkillBolt b = ArmoryMoves.toss(c, new Vec3d(c.lx, 0.0, c.lz), 0.5, per, 999, 120, true, 0.4f);
                    ArmoryMoves.orbit(b, R, (double)k5 * Math.PI * 2.0 / 3.0, 120, 0.3);
                    Consumer<EntitySkillBolt> spin = b.onTick;
                    b.onTick = bb -> {
                        if (bb.ticksExisted < 40) {
                            spin.accept((EntitySkillBolt)bb);
                            return;
                        }
                        if (bb.ticksExisted == 40) {
                            EntityLivingBase t = ArmoryMoves.target(bb.ctx, 16.0);
                            Vec3d to = t == null ? bb.ctx.p.getLookVec() : new Vec3d(t.posX - bb.posX, t.posY + (double)t.height * 0.5 - bb.posY, t.posZ - bb.posZ).normalize();
                            bb.motionX = to.x * 1.5;
                            bb.motionY = to.y * 1.5;
                            bb.motionZ = to.z * 1.5;
                            bb.homing = 0.5;
                            bb.target = t;
                            bb.clearHits();
                            bb.velocityChanged = true;
                        }
                    };
                }
                SkillMoves.snd(c, "minecraft:entity.snowball.throw", 1.0f, 1.1f);
                break;
            }
            case "boomerang": {
                EntitySkillBolt b = ArmoryMoves.toss(c, c.p.getLookVec(), 1.4, per, 999, 80, true, 1.4f);
                ArmoryMoves.returning(b, (int)(R / 1.4), 1.4);
                SkillMoves.snd(c, "minecraft:entity.enderdragon.flap", 1.0f, 1.2f);
                break;
            }
            case "javelin": {
                Vec3d at = SkillMoves.aimGround(c, 26.0);
                SkillMoves.fx(c, 31, c.el, at.x, at.y + 14.0, at.z, 0.0, -1.0, 0.0, 4.0, 2.0, 10);
                SkillMoves.fx(c, 12, c.el, at.x, at.y + 0.05, at.z, 0.0, 0.0, 0.0, R, 0.0, 12);
                SkillServer.schedule(10, () -> {
                    ArmoryMoves.boom(c, at, R, per, 0.6);
                    SkillMoves.artBoom(c, at, 1.0f);
                });
                break;
            }
            case "m_wand": {
                SkillServer.repeat(0, 3, 13, k -> {
                    EntityLivingBase t = ArmoryMoves.target(c, R);
                    EntitySkillBolt b = ArmoryMoves.mbolt(c, c.p.getLookVec(), 0.25f, 1.6, per, 1);
                    b.target = t;
                    b.homing = 0.3;
                    if (k % 3 == 0) {
                        SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 0.6f, 1.6f);
                    }
                });
                break;
            }
            case "m_staff": {
                Vec3d at = SkillMoves.aimGround(c, 24.0);
                SkillMoves.fx(c, 11, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R, 0.0, 30);
                SkillServer.schedule(30, () -> {
                    ArmoryMoves.boom(c, at, R, per, 0.5);
                    SkillMoves.artBoom(c, at, 1.0f);
                });
                break;
            }
            case "m_orb": {
                Vec3d at = SkillMoves.aimGround(c, 20.0).addVector(0.0, 1.2, 0.0);
                Fx.send(c.w, 33, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R * 0.5, 5.0, 60, -1);
                SkillServer.repeat(0, 5, 12, k -> {
                    for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, R)) {
                        SkillShapes.pull(t, at.x, at.z, 0.35);
                        SkillShapes.damage(c, t, per, SkillShapes.hit().noFx());
                    }
                });
                SkillServer.schedule(62, () -> ArmoryMoves.boom(c, at, R, per * 3.0f, 0.5));
                SkillMoves.snd(c, "minecraft:entity.endermen.teleport", 1.0f, 0.5f);
                break;
            }
            case "m_scepter": {
                Fx.send(c.w, 34, 12, px, py, pz, 0.0, 0.0, 0.0, R * 0.7, 0.0, 20, -1);
                for (EntityPlayer o : SkillMoves.allies(c, R)) {
                    o.getEntityData().setLong("ua_bless_until", c.w.getTotalWorldTime() + 160L);
                    SkillMoves.effect(o, MobEffects.STRENGTH, 160, 0);
                    Fx.on(o, 19, 12, 0.9, 0.0, 160);
                }
                SkillMoves.snd(c, "minecraft:entity.player.levelup", 1.0f, 1.2f);
                break;
            }
            case "m_rune": {
                Vec3d at = SkillMoves.aimGround(c, 18.0);
                SkillMoves.fx(c, 13, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R * 0.8, 0.0, 100);
                SkillMoves.fx(c, 12, c.el, at.x, at.y + 0.05, at.z, 0.0, 0.0, 0.0, R, 0.0, 100);
                SkillServer.repeat(0, 10, 10, k -> SkillShapes.area(c, at.x, at.y, at.z, R, per, SkillShapes.hit().noFx()));
                break;
            }
        }
    }

    private static void refundMiss(SkillCtx c) {
        c.aborted = true;
        SkillServer.clearCooldown(c.p, c.in, c.slot);
        if (!c.in.isWand() && Stats.on(c.w)) {
            Power.addFocus(c.p, Power.focusCost(c.p, SkillServer.focusCost(c.slot, c.tier)));
        }
        SkillServer.msg(c.p, "\u00a77No target in range");
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        Entity src;
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote) {
            return;
        }
        long now = t.world.getTotalWorldTime();
        if (t instanceof EntityPlayer && t.getEntityData().getLong("ua_guard_until") > now) {
            float a = e.getAmount();
            e.setAmount(a * 0.5f);
            Entity src2 = e.getSource().getTrueSource();
            if (src2 instanceof EntityLivingBase && src2 != t && e.getSource().getImmediateSource() == src2 && !"thorns".equals(e.getSource().getDamageType()) && !e.getSource().isMagicDamage()) {
                src2.attackEntityFrom(DamageSource.causeThornsDamage((Entity)t), a * 0.4f);
            }
        }
        if ((src = e.getSource().getTrueSource()) instanceof EntityPlayer && src.getEntityData().getLong("ua_bless_until") > now) {
            e.setAmount(e.getAmount() * 1.2f);
        }
    }
}

