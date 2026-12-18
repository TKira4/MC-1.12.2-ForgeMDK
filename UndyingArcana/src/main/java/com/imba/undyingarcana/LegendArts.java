/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntitySkillBolt;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillMoves;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;

final class LegendArts {
    private LegendArts() {
    }

    static String name(String k) {
        switch (k) {
            case "stormcaller": {
                return "Raijin's Thousand Cuts";
            }
            case "earthbreaker": {
                return "Tectonic Rupture";
            }
            case "bloodthirst": {
                return "Crimson Feast";
            }
            case "frostfang": {
                return "Absolute Zero";
            }
            case "aegis_edge": {
                return "Sanctuary";
            }
            case "dawnbreaker": {
                return "Solar Flare";
            }
            case "gravewarden": {
                return "Reaper's Toll";
            }
            case "shadowfang": {
                return "Night Assassin";
            }
            case "windpiercer": {
                return "Hurricane Arrow";
            }
            case "starfall": {
                return "Constellation";
            }
            case "thunderstring": {
                return "Thunder God's Volley";
            }
            case "hydra": {
                return "Nine-Headed Hydra";
            }
            case "venomstring": {
                return "Plague Cloud";
            }
            case "peacemaker": {
                return "Judgement Day";
            }
            case "dragons_roar": {
                return "Dragon's Breath";
            }
            case "widowmaker": {
                return "Final Verdict";
            }
            case "thunderclap": {
                return "Storm Artillery";
            }
            case "phoenix": {
                return "Rebirth Flame";
            }
            case "glacier": {
                return "Eternal Winter";
            }
            case "stormlord": {
                return "Tempest Crown";
            }
            case "lich": {
                return "Wraith Legion";
            }
            case "gaia": {
                return "Nature's Wrath";
            }
            case "archon": {
                return "Singularity";
            }
            case "seraph": {
                return "Seraph's Wings";
            }
            case "mythic_astral_blade": {
                return "Astral Severance";
            }
            case "mythic_worldbreaker": {
                return "Cataclysmic Quake";
            }
            case "mythic_soul_reaper": {
                return "Eclipse Harvest";
            }
            case "mythic_celestial_bow": {
                return "Celestial Barrage";
            }
            case "mythic_void_staff": {
                return "Astral Singularity";
            }
            case "mythic_nova_cannon": {
                return "Hypernova Orbital Strike";
            }
        }
        return "";
    }

    static String desc(String k) {
        switch (k) {
            case "stormcaller": {
                return "Flash between up to 8 enemies with lightning cuts, then the sky strikes every one of them.";
            }
            case "earthbreaker": {
                return "Leap and slam: a ring of stone spires launches enemies, then the ground caves in and drags them down.";
            }
            case "bloodthirst": {
                return "Hurl a spinning blood axe out and back; every hit drains life to you.";
            }
            case "frostfang": {
                return "Freeze everything within 10 blocks, shatter them with 12 thrusts, then a final frost nova.";
            }
            case "aegis_edge": {
                return "A holy dome for 6s: allies inside get Resistance and Regeneration, enemies are smitten and pushed out.";
            }
            case "dawnbreaker": {
                return "Raise a small sun overhead, then hurl it forward as a wave of solar fire.";
            }
            case "gravewarden": {
                return "Four spectral halberds orbit you for 4s; enemies they kill burst into souls.";
            }
            case "shadowfang": {
                return "Blind every enemy and vanish; six blinks behind the weakest enemies for x3 backstabs.";
            }
            case "windpiercer": {
                return "A giant arrow pierces everything in a line and leaves a fire tornado that drags enemies in.";
            }
            case "starfall": {
                return "Mark up to 7 enemies as a constellation, then a falling star hits each of them.";
            }
            case "thunderstring": {
                return "40 lightning arrows; every hit chains to two more enemies.";
            }
            case "hydra": {
                return "Nine snaking streams of hydra arrows; every hit splits in two.";
            }
            case "venomstring": {
                return "An arrow bursts into a plague cloud for 8s; enemies that die inside spread it.";
            }
            case "peacemaker": {
                return "Mark every enemy in sight, then a holy shot for each; kills heal you.";
            }
            case "dragons_roar": {
                return "Breathe dragon fire in a cone for 3s.";
            }
            case "widowmaker": {
                return "Aim for 1.5s, then a rift round pierces everything; a rift implodes at each enemy hit.";
            }
            case "thunderclap": {
                return "Fire a storm shell into the sky; the storm drops 10 lightning shells on enemies.";
            }
            case "mythic_astral_blade": {
                return "Blink through up to 8 foes with cosmic slashes, then rain Starfall Beams on every marked target.";
            }
            case "mythic_worldbreaker": {
                return "Vault and shatter the earth with three expanding seismic magma waves that launch and crush all foes.";
            }
            case "mythic_soul_reaper": {
                return "Unleash a 360-degree Eclipse Scythe cyclone that pulls enemies inward, withers them, and drains life.";
            }
            case "mythic_celestial_bow": {
                return "Mark up to 9 foes under the Starweaver constellation and call down piercing Celestial Beams.";
            }
            case "mythic_void_staff": {
                return "Open an Astral Singularity vortex that drags foes inward before detonating in a massive void supernova.";
            }
            case "mythic_nova_cannon": {
                return "Lock onto the battlefield and unleash an orbital bombardment of 6 Hypernova Plasma Beams.";
            }
            case "phoenix": {
                return "Dash as a phoenix through enemies, burst into flame, and cheat death once in the next 30s.";
            }
            case "glacier": {
                return "A 6s blizzard chills and spikes enemies, then everything inside freezes solid.";
            }
            case "stormlord": {
                return "A crown of storms for 6s: lightning strikes a nearby enemy every half second.";
            }
            case "lich": {
                return "Six wraiths hunt enemies, pass through them and drain life back to you.";
            }
            case "gaia": {
                return "Vines root every enemy within 12 blocks with thorns, then stone spires burst under them.";
            }
            case "archon": {
                return "Open a black hole that drags in everything within 15 blocks, then it collapses.";
            }
            case "seraph": {
                return "Spread wings of light: allies are healed to full over 3s while holy light smites enemies (x2 on undead).";
            }
        }
        return "";
    }

    static boolean cast(SkillCtx c) {
        switch (c.legend) {
            case "stormcaller": {
                LegendArts.stormcaller(c);
                return true;
            }
            case "earthbreaker": {
                LegendArts.earthbreaker(c);
                return true;
            }
            case "bloodthirst": {
                LegendArts.bloodthirst(c);
                return true;
            }
            case "frostfang": {
                LegendArts.frostfang(c);
                return true;
            }
            case "aegis_edge": {
                LegendArts.aegis(c);
                return true;
            }
            case "dawnbreaker": {
                LegendArts.dawnbreaker(c);
                return true;
            }
            case "gravewarden": {
                LegendArts.gravewarden(c);
                return true;
            }
            case "shadowfang": {
                LegendArts.shadowfang(c);
                return true;
            }
            case "windpiercer": {
                LegendArts.windpiercer(c);
                return true;
            }
            case "starfall": {
                LegendArts.starfall(c);
                return true;
            }
            case "thunderstring": {
                LegendArts.thunderstring(c);
                return true;
            }
            case "hydra": {
                LegendArts.hydra(c);
                return true;
            }
            case "venomstring": {
                LegendArts.venomstring(c);
                return true;
            }
            case "peacemaker": {
                LegendArts.peacemaker(c);
                return true;
            }
            case "dragons_roar": {
                LegendArts.dragonsRoar(c);
                return true;
            }
            case "widowmaker": {
                LegendArts.widowmaker(c);
                return true;
            }
            case "thunderclap": {
                LegendArts.thunderclap(c);
                return true;
            }
            case "phoenix": {
                LegendArts.phoenix(c);
                return true;
            }
            case "glacier": {
                LegendArts.glacier(c);
                return true;
            }
            case "stormlord": {
                LegendArts.stormlord(c);
                return true;
            }
            case "lich": {
                LegendArts.lich(c);
                return true;
            }
            case "gaia": {
                LegendArts.gaia(c);
                return true;
            }
            case "archon": {
                LegendArts.archon(c);
                return true;
            }
            case "seraph": {
                LegendArts.seraph(c);
                return true;
            }
            case "mythic_astral_blade": {
                LegendArts.mythicAstralBlade(c);
                return true;
            }
            case "mythic_worldbreaker": {
                LegendArts.mythicWorldbreaker(c);
                return true;
            }
            case "mythic_soul_reaper": {
                LegendArts.mythicSoulReaper(c);
                return true;
            }
            case "mythic_celestial_bow": {
                LegendArts.mythicCelestialBow(c);
                return true;
            }
            case "mythic_void_staff": {
                LegendArts.mythicVoidStaff(c);
                return true;
            }
            case "mythic_nova_cannon": {
                LegendArts.mythicNovaCannon(c);
                return true;
            }
        }
        return false;
    }

    private static boolean gone(EntityPlayerMP p) {
        return p.isDead || p.getHealth() <= 0.0f;
    }

    private static Vec3d mid(EntityLivingBase t) {
        return new Vec3d(t.posX, t.posY + (double)t.height * 0.6, t.posZ);
    }

    private static List<EntityLivingBase> near(SkillCtx c, double x, double y, double z, double r) {
        return SkillShapes.around(c.w, x, y, z, r, 6.0, 8.0);
    }

    private static List<EntityLivingBase> nearest(SkillCtx c, double r, int max) {
        List<EntityLivingBase> l = LegendArts.near(c, c.p.posX, c.p.posY, c.p.posZ, r);
        l.sort((a, b) -> Double.compare(a.getDistanceSq(c.p), b.getDistanceSq(c.p)));
        return l.size() > max ? new ArrayList<EntityLivingBase>(l.subList(0, max)) : l;
    }

    private static void sound(SkillCtx c, Vec3d at, String id, float v, float pitch) {
        Fx.sound(c.w, at.x, at.y, at.z, id, v, pitch);
    }

    private static void blinkBehind(EntityPlayerMP p, EntityLivingBase t) {
        double dx = t.posX - p.posX;
        double dz = t.posZ - p.posZ;
        double d = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
        double bx = t.posX + dx / d * ((double)t.width * 0.5 + 0.9);
        double bz = t.posZ + dz / d * ((double)t.width * 0.5 + 0.9);
        float yaw = (float)(Math.atan2(-dx, dz) * 180.0 / Math.PI) + 180.0f;
        SkillShapes.safeTeleport(p, bx, t.posY, bz, yaw, p.rotationPitch);
    }

    private static void killHeal(SkillCtx c, EntityLivingBase t, float hp) {
        if (t.getHealth() <= 0.0f || t.isDead) {
            c.p.heal(hp);
            SkillMoves.fx(c, 18, 7, c.p.posX, c.p.posY, c.p.posZ, 0.0, 0.0, 0.0, 1.0, 0.0, 8);
        }
    }

    private static void stormcaller(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(9.0, true);
        List<EntityLivingBase> list = LegendArts.nearest(c, 14.0, 8);
        SkillMoves.effect(p, MobEffects.RESISTANCE, 40, 4);
        if (list.isEmpty()) {
            Vec3d a = SkillMoves.aimGround(c, 10.0);
            SkillMoves.fx(c, 9, c.el, p.posX, p.posY, p.posZ, a.x, a.y, a.z, 0.0, 0.0, 4);
            p.connection.setPlayerLocation(a.x, a.y, a.z, p.rotationYaw, p.rotationPitch);
            SkillMoves.fx(c, 37, c.el, a.x, a.y + 16.0, a.z, a.x, a.y, a.z, 0.3, 0.0, 8);
            SkillShapes.area(c, a.x, a.y, a.z, 4.0, per * 2.0f, SkillShapes.hit().from(a));
            SkillMoves.artBoom(c, a, 1.0f);
            return;
        }
        int n = list.size();
        for (int i = 0; i < n; ++i) {
            EntityLivingBase t = list.get(i);
            int k = i;
            SkillServer.schedule(2 + i * 3, () -> {
                if (LegendArts.gone(p) || t.isDead) {
                    return;
                }
                Vec3d from = new Vec3d(p.posX, p.posY + 1.0, p.posZ);
                LegendArts.blinkBehind(p, t);
                SkillMoves.fx(c, 15, c.el, from.x, from.y, from.z, p.posX, p.posY + 1.0, p.posZ, 0.8, 0.0, 4);
                Fx.send(c.w, 1, c.el, t.posX, t.posY + (double)t.height * 0.55, t.posZ, p.posX - t.posX, 0.0, p.posZ - t.posZ, 1.6, 0.0, 6, -1);
                SkillShapes.damage(c, t, per, SkillShapes.hit().stagger());
                SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 1.0f, 1.4f + (float)k * 0.05f);
                SkillMoves.snd(c, "minecraft:entity.lightning.impact", 0.4f, 1.8f);
            });
        }
        int end = 2 + n * 3 + 6;
        SkillServer.schedule(end, () -> {
            Vec3d at = new Vec3d(p.posX, p.posY, p.posZ);
            for (EntityLivingBase t : list) {
                if (t.isDead) continue;
                SkillMoves.fx(c, 37, c.el, t.posX, t.posY + 16.0, t.posZ, t.posX, t.posY, t.posZ, 0.35, 0.0, 8);
                Fx.at(c.w, Fx.v(10, 1), c.el, t.posX, t.posY + 0.5, t.posZ, 1.6);
                SkillShapes.damage(c, t, per * 2.0f, SkillShapes.hit().stagger().lift(0.3));
            }
            LegendArts.sound(c, at, "minecraft:entity.lightning.thunder", 1.2f, 1.0f);
            SkillMoves.artBoom(c, at, 1.1f);
        });
    }

    private static void earthbreaker(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(14.0, false);
        double R = 8.0f * c.size;
        SkillShapes.launch(p, 0.0, 0.95, 0.0);
        SkillMoves.snd(c, "minecraft:entity.enderdragon.flap", 1.0f, 0.6f);
        SkillMoves.onLanding(p, 6, 60, () -> {
            double a;
            int k;
            Vec3d at = new Vec3d(p.posX, p.posY, p.posZ);
            for (k = 0; k < 8; ++k) {
                a = Math.PI * 2 * (double)k / 8.0;
                Fx.send(c.w, 32, c.el, at.x, at.y + 0.05, at.z, Math.cos(a), 0.0, Math.sin(a), R, 0.0, 40, -1);
            }
            for (k = 0; k < 12; ++k) {
                a = Math.PI * 2 * (double)k / 12.0;
                double rr = 2.5 + (double)(k % 3) * (R - 2.5) / 2.0;
                Fx.send(c.w, Fx.v(6, 4), c.el, at.x + Math.cos(a) * rr, at.y, at.z + Math.sin(a) * rr, 0.0, 0.0, 0.0, 3.5, 1.4, 14, -1);
            }
            Fx.send(c.w, 16, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R * 0.7, 0.0, 1, -1);
            SkillShapes.area(c, at.x, at.y, at.z, R, per, SkillShapes.hit().lift(1.0).from(at));
            SkillMoves.artBoom(c, at, 1.3f);
            SkillMoves.snd(c, "minecraft:entity.generic.explode", 1.2f, 0.5f);
            SkillServer.schedule(24, () -> {
                Fx.send(c.w, 33, c.el, at.x, at.y + 0.2, at.z, 0.0, 0.0, 0.0, R * 0.55, 3.0, 22, -1);
                SkillServer.repeat(0, 2, 8, i -> {
                    for (EntityLivingBase t : LegendArts.near(c, at.x, at.y, at.z, R + 4.0)) {
                        SkillShapes.pull(t, at.x, at.z, 0.6);
                    }
                });
                SkillServer.schedule(18, () -> {
                    Fx.at(c.w, Fx.v(5, 2), c.el, at.x, at.y, at.z, R * 0.6);
                    Fx.send(c.w, 17, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R * 0.6, 0.0, 20, -1);
                    SkillShapes.area(c, at.x, at.y, at.z, R * 0.7, per * 1.5f, SkillShapes.hit().from(at).stagger());
                    for (EntityLivingBase t : LegendArts.near(c, at.x, at.y, at.z, R * 0.7)) {
                        SkillMoves.effect(t, MobEffects.SLOWNESS, 80, 3);
                    }
                    SkillMoves.artBoom(c, at, 1.0f);
                });
            });
        });
    }

    private static void bloodthirst(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(7.0, true);
        Vec3d start = SkillMoves.chest(p);
        Vec3d dir = c.look.normalize();
        double out = 14.0f * c.size;
        int half = 12;
        SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 1.0f, 0.6f);
        SkillServer.repeat(0, 1, 24, i -> {
            int hits;
            Vec3d pt;
            if (LegendArts.gone(p)) {
                return;
            }
            if (i < 12) {
                pt = start.add(dir.scale(out * Math.sin((double)(i + 1) / 12.0 * Math.PI / 2.0)));
            } else {
                double t = (double)(i - 12 + 1) / 12.0;
                Vec3d far = start.add(dir.scale(out));
                Vec3d me = SkillMoves.chest(p);
                pt = far.add(me.subtract(far).scale(t * t));
            }
            Fx.send(c.w, 21, c.el, pt.x, pt.y - 1.0, pt.z, 0.0, 0.0, 0.0, 1.8, 0.0, 3, -1);
            if (i % 2 == 0) {
                Fx.send(c.w, 14, c.el, pt.x, pt.y, pt.z, dir.x, 0.0, dir.z, 1.6, 0.8, 3, -1);
                SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 0.5f, 0.8f + (float)i * 0.03f);
            }
            if (i % 3 == 0 && (hits = SkillShapes.area(c, pt.x, pt.y - 1.0, pt.z, 2.8 * (double)c.size, per, SkillShapes.hit().noFx())) > 0) {
                p.heal((float)hits * per * 0.2f);
                Fx.send(c.w, 15, 9, pt.x, pt.y, pt.z, p.posX, p.posY + 1.1, p.posZ, 0.5, 0.0, 4, -1);
            }
        });
        SkillServer.schedule(25, () -> {
            SkillMoves.fx(c, 18, 9, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 1.5, 0.0, 10);
            Fx.at(c.w, Fx.v(3, 2), c.el, p.posX, p.posY + 1.0, p.posZ, 2.0);
            SkillMoves.artBoom(c, new Vec3d(p.posX, p.posY, p.posZ), 0.7f);
        });
    }

    private static void frostfang(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(5.0, true);
        double R = 10.0f * c.size;
        Vec3d at = new Vec3d(p.posX, p.posY, p.posZ);
        List<EntityLivingBase> list = LegendArts.near(c, at.x, at.y, at.z, R);
        long until = c.w.getTotalWorldTime() + 60L;
        Fx.send(c.w, 34, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R, 0.0, 16, -1);
        Fx.send(c.w, 16, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R * 0.7, 0.0, 1, -1);
        for (EntityLivingBase t : list) {
            t.getEntityData().setLong("za_st_frozen", until);
            t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 9, false, false));
            SkillMoves.fx(c, 6, c.el, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, (double)t.height + 0.6, (double)t.width + 0.6, 12);
        }
        SkillMoves.snd(c, "minecraft:block.glass.place", 1.2f, 0.5f);
        SkillServer.repeat(8, 2, 12, i -> {
            if (LegendArts.gone(p) || list.isEmpty()) {
                return;
            }
            EntityLivingBase t = (EntityLivingBase)list.get(i % list.size());
            if (t.isDead) {
                return;
            }
            Vec3d from = SkillMoves.chest(p);
            Vec3d to = LegendArts.mid(t);
            SkillMoves.fx(c, 4, c.el, from.x, from.y, from.z, to.x, to.y, to.z, 0.35, 0.0, 2);
            Fx.at(c.w, Fx.v(10, 3), c.el, to.x, to.y, to.z, 1.0);
            SkillShapes.damage(c, t, per, SkillShapes.hit().noFx());
            SkillMoves.snd(c, "minecraft:entity.player.attack.crit", 0.8f, 1.5f + (float)i * 0.04f);
        });
        SkillServer.schedule(34, () -> {
            Fx.at(c.w, Fx.v(3, 3), c.el, at.x, at.y + 1.0, at.z, R * 0.5);
            Fx.send(c.w, 16, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R * 0.8, 0.0, 1, -1);
            SkillShapes.area(c, at.x, at.y, at.z, R, per * 3.0f, SkillShapes.hit().from(at).push(0.6));
            LegendArts.sound(c, at, "minecraft:block.glass.break", 1.5f, 0.5f);
            SkillMoves.artBoom(c, at, 1.1f);
        });
    }

    private static void aegis(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(10.0, false);
        double R = 7.0f * c.size;
        Vec3d at = new Vec3d(p.posX, p.posY, p.posZ);
        Fx.send(c.w, 34, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R, 1.0, 120, -1);
        Fx.send(c.w, 12, c.el, at.x, at.y + 0.05, at.z, 0.0, 0.0, 0.0, R, 0.0, 120, -1);
        LegendArts.sound(c, at, "minecraft:block.enchantment_table.use", 1.2f, 1.2f);
        SkillServer.repeat(0, 10, 12, i -> {
            for (EntityPlayer a : c.w.getEntitiesWithinAABB(EntityPlayer.class, new AxisAlignedBB(at.x - R, at.y - 3.0, at.z - R, at.x + R, at.y + 6.0, at.z + R))) {
                if (!(a.getDistance(at.x, a.posY, at.z) <= R)) continue;
                a.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 25, 1, false, false));
                a.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 30, 1, false, false));
            }
            for (EntityLivingBase t : LegendArts.near(c, at.x, at.y, at.z, R)) {
                SkillMoves.fx(c, 6, c.el, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, 3.0, 0.6, 6);
                SkillShapes.damage(c, t, per * 0.4f, SkillShapes.hit().push(0.8).from(at).noFx());
            }
        });
        SkillServer.schedule(120, () -> {
            Fx.send(c.w, 30, c.el, at.x, at.y, at.z, c.lx, 0.0, c.lz, 5.0, 4.0, 20, -1);
            SkillServer.schedule(6, () -> {
                Fx.at(c.w, Fx.v(5, 4), c.el, at.x, at.y, at.z, R * 0.6);
                SkillShapes.area(c, at.x, at.y, at.z, R, per * 2.5f, SkillShapes.hit().from(at).lift(0.5));
                SkillMoves.artBoom(c, at, 1.2f);
            });
        });
    }

    private static void dawnbreaker(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(12.0, false);
        SkillMoves.effect(p, MobEffects.SLOWNESS, 28, 3);
        SkillMoves.effect(p, MobEffects.RESISTANCE, 28, 2);
        Vec3d sun = new Vec3d(p.posX, p.posY + 5.0, p.posZ);
        Fx.send(c.w, 36, c.el, sun.x, sun.y, sun.z, sun.x, sun.y, sun.z, 2.2, 0.0, 28, -1);
        Fx.send(c.w, 8, c.el, sun.x, sun.y, sun.z, 0.0, 0.0, 0.0, 3.0, 3.0, 24, -1);
        Fx.send(c.w, Fx.v(6, 3), c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 5.0, 1.2, 26, -1);
        LegendArts.sound(c, sun, "minecraft:entity.blaze.ambient", 1.2f, 0.5f);
        SkillServer.schedule(26, () -> {
            if (LegendArts.gone(p)) {
                return;
            }
            Vec3d dir = p.getLookVec();
            Vec3d h = new Vec3d(dir.x, 0.0, dir.z).normalize();
            double len = 18.0f * c.size;
            Vec3d s0 = new Vec3d(p.posX, p.posY + 5.0, p.posZ);
            Vec3d end = SkillMoves.aimGround(c, len);
            Fx.send(c.w, 36, c.el, s0.x, s0.y, s0.z, end.x, end.y + 1.0, end.z, 2.0, 0.0, 8, -1);
            Set<Integer> once = SkillShapes.set();
            int steps = (int)(len / 2.0);
            SkillServer.repeat(1, 1, steps, i -> {
                double x = p.posX + h.x * 2.0 * (double)(i + 1);
                double z = p.posZ + h.z * 2.0 * (double)(i + 1);
                double y = SkillShapes.ground(c.w, x, p.posY + 2.0, z);
                Fx.at(c.w, 5, c.el, x, y, z, 1.6);
                SkillShapes.areaOnce(c, x, y, z, 3.0 * (double)c.size, per, SkillShapes.hit().fire(5).noFx().push(0.5), once);
                if (i % 2 == 0) {
                    Fx.sound(c.w, x, y, z, "minecraft:entity.blaze.shoot", 0.8f, 0.7f);
                }
            });
            SkillServer.schedule(8, () -> {
                Fx.at(c.w, Fx.v(5, 1), c.el, end.x, end.y, end.z, 4.0);
                Fx.send(c.w, 13, c.el, end.x, end.y, end.z, 0.0, 0.0, 0.0, 4.5, 0.0, 60, -1);
                SkillShapes.area(c, end.x, end.y, end.z, 5.0f * c.size, per * 2.0f, SkillShapes.hit().fire(6).lift(0.6).from(end));
                SkillMoves.artBoom(c, end, 1.3f);
            });
        });
    }

    private static void gravewarden(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(6.0, true);
        Fx.on(p, 19, c.el, 1.4, 0.0, 80);
        SkillMoves.snd(c, "minecraft:entity.wither.ambient", 0.8f, 1.4f);
        SkillServer.repeat(0, 2, 40, i -> {
            if (LegendArts.gone(p)) {
                return;
            }
            for (int k = 0; k < 4; ++k) {
                double a = (double)i * 0.35 + 1.5707963267948966 * (double)k;
                double x = p.posX + Math.cos(a) * 3.2 * (double)c.size;
                double z = p.posZ + Math.sin(a) * 3.2 * (double)c.size;
                Fx.send(c.w, 14, c.el, x, p.posY + 1.0, z, -Math.sin(a), 0.0, Math.cos(a), 1.4, 0.8, 3, -1);
                if (i % 2 != 0) continue;
                for (EntityLivingBase t : LegendArts.near(c, x, p.posY, z, 1.9)) {
                    if (!SkillShapes.damage(c, t, per, SkillShapes.hit().noFx()) || !t.isDead && !(t.getHealth() <= 0.0f)) continue;
                    Fx.at(c.w, Fx.v(3, 4), 4, t.posX, t.posY + 1.0, t.posZ, 1.6);
                    SkillShapes.area(c, t.posX, t.posY, t.posZ, 3.5, per * 1.5f, SkillShapes.hit().noFx());
                    p.heal(2.0f);
                    Fx.sound(t, "minecraft:entity.vex.death", 0.8f, 0.8f);
                }
            }
            if (i % 5 == 0) {
                SkillMoves.snd(c, "minecraft:entity.player.attack.sweep", 0.6f, 0.6f);
            }
        });
        SkillServer.schedule(81, () -> SkillMoves.artBoom(c, new Vec3d(p.posX, p.posY, p.posZ), 0.6f));
    }

    private static void shadowfang(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(8.0, true);
        for (EntityLivingBase t : LegendArts.near(c, p.posX, p.posY, p.posZ, 16.0)) {
            t.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 100, 0, false, false));
            t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1, false, false));
        }
        SkillMoves.effect(p, MobEffects.INVISIBILITY, 100, 0);
        SkillMoves.effect(p, MobEffects.SPEED, 100, 1);
        Fx.send(c.w, 33, c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 4.0, 4.0, 20, -1);
        SkillMoves.snd(c, "minecraft:entity.endermen.stare", 0.6f, 1.6f);
        Set<Integer> done = SkillShapes.set();
        SkillServer.repeat(6, 5, 6, i -> {
            if (LegendArts.gone(p)) {
                return;
            }
            EntityLivingBase best = null;
            double bk = Double.MAX_VALUE;
            for (EntityLivingBase t : LegendArts.near(c, p.posX, p.posY, p.posZ, 14.0)) {
                int n = done.contains(t.getEntityId()) ? 10000 : 0;
                double key = (float)n + t.getHealth();
                if (!(key < bk)) continue;
                bk = key;
                best = t;
            }
            if (best == null) {
                return;
            }
            done.add(best.getEntityId());
            Vec3d from = new Vec3d(p.posX, p.posY + 1.0, p.posZ);
            LegendArts.blinkBehind(p, best);
            SkillMoves.fx(c, 9, c.el, from.x, from.y - 1.0, from.z, p.posX, p.posY, p.posZ, 0.0, 0.0, 4);
            Fx.send(c.w, 1, c.el, best.posX, best.posY + (double)best.height * 0.55, best.posZ, best.posX - p.posX, 0.0, best.posZ - p.posZ, 1.4, 0.0, 6, -1);
            SkillShapes.damage(c, best, per * 3.0f, SkillShapes.hit().stagger());
            SkillMoves.snd(c, "minecraft:entity.player.attack.crit", 1.0f, 0.7f);
            SkillMoves.snd(c, "minecraft:entity.endermen.teleport", 0.5f, 1.6f);
        });
        SkillServer.schedule(38, () -> SkillMoves.artBoom(c, new Vec3d(p.posX, p.posY, p.posZ), 0.7f));
    }

    private static void windpiercer(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(14.0, false);
        Vec3d dir = c.look.normalize();
        Vec3d from = new Vec3d(p.posX + dir.x, c.eyeY() - 0.1, p.posZ + dir.z);
        EntitySkillBolt b = new EntitySkillBolt(c, "arrow", 3, 1.2f, from.x, from.y, from.z, dir.scale(2.2));
        b.damage = per;
        b.pierce = 99;
        b.maxLife = 14;
        b.onEnd = (bb, at) -> LegendArts.tornado(c, at, per);
        c.w.spawnEntity(b);
        SkillMoves.fx(c, 31, c.el, from.x, from.y, from.z, dir.x, dir.y, dir.z, 4.0, 2.2, 14);
        SkillMoves.fx(c, 9, 11, p.posX, p.posY, p.posZ, p.posX + dir.x * 6.0, p.posY, p.posZ + dir.z * 6.0, 0.0, 0.0, 4);
        SkillShapes.launch(p, -dir.x * 0.6, 0.2, -dir.z * 0.6);
        SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.2f, 0.4f);
        SkillMoves.snd(c, "minecraft:entity.enderdragon.flap", 0.8f, 1.4f);
    }

    private static void tornado(SkillCtx c, Vec3d hitAt, float per) {
        double gy = SkillShapes.ground(c.w, hitAt.x, hitAt.y + 1.0, hitAt.z);
        Vec3d at = new Vec3d(hitAt.x, gy, hitAt.z);
        Fx.send(c.w, 33, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, 2.6, 6.0, 80, -1);
        Fx.send(c.w, 7, 11, at.x, at.y, at.z, 0.0, 0.0, 0.0, 3.0, 0.0, 80, -1);
        Fx.at(c.w, 5, c.el, at.x, at.y, at.z, 2.5);
        LegendArts.sound(c, at, "minecraft:entity.generic.explode", 1.0f, 0.8f);
        SkillServer.repeat(4, 4, 19, i -> {
            for (EntityLivingBase t : LegendArts.near(c, at.x, at.y, at.z, 8.0)) {
                SkillShapes.pull(t, at.x, at.z, 0.45);
                t.motionY = Math.max(t.motionY, 0.25);
                SkillShapes.damage(c, t, per * 0.25f, SkillShapes.hit().fire(3).noFx());
            }
            if (i % 3 == 0) {
                LegendArts.sound(c, at, "minecraft:entity.enderdragon.flap", 0.6f, 0.6f);
            }
        });
    }

    private static void starfall(SkillCtx c) {
        Vec3d a;
        EntityPlayerMP p = c.p;
        float per = c.dmg(16.0, false);
        List<EntityLivingBase> marks = SkillMoves.aimTargets(c, 28.0, 0.1);
        while (marks.size() > 7) {
            marks.remove(marks.size() - 1);
        }
        for (int i2 = 0; i2 < marks.size(); ++i2) {
            EntityLivingBase t = marks.get(i2);
            Fx.send(c.w, 12, c.el, t.posX, t.posY + 0.05, t.posZ, 0.0, 0.0, 0.0, 1.4, 0.0, 30, -1);
            t.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 40, 0, false, false));
            if (i2 <= 0) continue;
            a = LegendArts.mid(marks.get(i2 - 1));
            Vec3d b = LegendArts.mid(t);
            Fx.send(c.w, 4, c.el, a.x, a.y + 1.0, a.z, b.x, b.y + 1.0, b.z, 0.12, 0.0, 28, -1);
        }
        SkillMoves.snd(c, "minecraft:entity.firework.twinkle", 1.0f, 0.8f);
        ArrayList<Vec3d> extra = new ArrayList<Vec3d>();
        for (int i3 = marks.size(); i3 < 3; ++i3) {
            a = SkillMoves.aimGround(c, 24.0);
            extra.add(a.addVector((SkillMoves.RNG.nextDouble() - 0.5) * 6.0, 0.0, (SkillMoves.RNG.nextDouble() - 0.5) * 6.0));
        }
        SkillServer.repeat(28, 3, marks.size() + extra.size(), i -> {
            Vec3d at;
            if (i < marks.size()) {
                EntityLivingBase t = (EntityLivingBase)marks.get(i);
                at = new Vec3d(t.posX, t.posY, t.posZ);
            } else {
                at = (Vec3d)extra.get(i - marks.size());
            }
            Vec3d to = at;
            SkillMoves.fx(c, 31, c.el, to.x + 3.0, to.y + 14.0, to.z, -0.2, -1.0, 0.0, 3.0, 5.0, 6);
            SkillServer.schedule(3, () -> {
                Fx.at(c.w, Fx.v(5, 2), c.el, to.x, to.y, to.z, 2.4);
                Fx.send(c.w, 20, c.el, to.x, to.y, to.z, 0.0, 0.0, 0.0, 1.0, 2.0, 8, -1);
                SkillShapes.area(c, to.x, to.y, to.z, 3.2 * (double)c.size, per, SkillShapes.hit().from(to).lift(0.4));
                Fx.sound(c.w, to.x, to.y, to.z, "minecraft:entity.firework.large_blast", 1.0f, 0.8f);
            });
        });
        SkillServer.schedule(32 + 3 * (marks.size() + extra.size()), () -> SkillMoves.artBoom(c, new Vec3d(p.posX, p.posY, p.posZ), 0.8f));
    }

    private static void thunderstring(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(4.0, true);
        SkillServer.repeat(0, 2, 8, w -> {
            if (LegendArts.gone(p)) {
                return;
            }
            List<EntityLivingBase> tg = SkillMoves.aimTargets(c, 30.0, 0.2);
            Vec3d look = p.getLookVec();
            for (int k = 0; k < 5; ++k) {
                double ang = (SkillMoves.RNG.nextDouble() - 0.5) * 0.9;
                double up = SkillMoves.RNG.nextDouble() * 0.25;
                double ca = Math.cos(ang);
                double sa = Math.sin(ang);
                EntitySkillBolt b = SkillMoves.arrow(c, p.posX + look.x, c.eyeY() - 0.1, p.posZ + look.z, (look.x * ca - look.z * sa) * 2.6, (look.y + up) * 2.6, (look.x * sa + look.z * ca) * 2.6, per, false, SkillMoves.pick(tg, w * 5 + k), tg.isEmpty() ? 0.1 : 0.3);
                b.onHit = (bb, t) -> {
                    c.direct = bb;
                    boolean ok = SkillShapes.damage(c, t, bb.damage, SkillShapes.hit().noFx());
                    c.direct = null;
                    if (!ok) {
                        return;
                    }
                    int chains = 2;
                    for (EntityLivingBase o : SkillShapes.around(c.w, t.posX, t.posY, t.posZ, 6.0)) {
                        if (o == t || chains <= 0) continue;
                        --chains;
                        Fx.send(c.w, 15, c.el, t.posX, t.posY + (double)t.height * 0.6, t.posZ, o.posX, o.posY + (double)o.height * 0.6, o.posZ, 0.8, 0.0, 4, -1);
                        SkillShapes.damage(c, o, bb.damage * 0.5f, SkillShapes.hit().noFx());
                    }
                };
            }
            SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 1.0f + (float)w * 0.08f);
            SkillMoves.snd(c, "minecraft:entity.lightning.impact", 0.3f, 2.0f);
        });
        SkillServer.schedule(18, () -> SkillMoves.artBoom(c, new Vec3d(p.posX, p.posY, p.posZ), 0.6f));
    }

    private static void hydra(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(3.5, true);
        List<EntityLivingBase> tg = SkillMoves.aimTargets(c, 28.0, 0.1);
        int h = 0;
        while (h < 9) {
            int head = h++;
            double side = (double)(head - 4) * 0.32;
            SkillServer.repeat(head % 3, 2, 5, k -> {
                if (LegendArts.gone(p)) {
                    return;
                }
                Vec3d look = p.getLookVec();
                double ang = side + Math.sin((double)k * 1.4 + (double)head) * 0.25;
                double ca = Math.cos(ang);
                double sa = Math.sin(ang);
                double ox = -look.z * side * 1.2;
                double oz = look.x * side * 1.2;
                EntitySkillBolt b = SkillMoves.arrow(c, p.posX + ox, c.eyeY() + 0.3 + Math.abs(side) * 0.5, p.posZ + oz, (look.x * ca - look.z * sa) * 2.0, look.y * 2.0 + 0.3, (look.x * sa + look.z * ca) * 2.0, per, false, SkillMoves.pick(tg, head), tg.isEmpty() ? 0.08 : 0.28);
                b.move = "hydra";
                if (k == 0) {
                    SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 0.7f, 0.7f + (float)head * 0.08f);
                }
            });
        }
        SkillMoves.snd(c, "minecraft:entity.enderdragon.growl", 0.5f, 1.6f);
        SkillServer.schedule(16, () -> SkillMoves.artBoom(c, new Vec3d(p.posX, p.posY, p.posZ), 0.6f));
    }

    private static void venomstring(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(8.0, false);
        Vec3d dir = c.look.normalize();
        EntitySkillBolt b = SkillMoves.arrow(c, p.posX + dir.x, c.eyeY() - 0.1, p.posZ + dir.z, dir.x * 2.4, dir.y * 2.4, dir.z * 2.4, per, false, null, 0.15);
        b.maxLife = 16;
        int[] spreads = new int[]{0};
        b.onEnd = (bb, at) -> LegendArts.plague(c, new Vec3d(at.x, SkillShapes.ground(c.w, at.x, at.y + 1.0, at.z), at.z), 5.0f * c.size, 160, per, spreads);
        SkillMoves.snd(c, "minecraft:entity.arrow.shoot", 1.0f, 0.6f);
        SkillMoves.snd(c, "minecraft:entity.witch.throw", 1.0f, 0.8f);
    }

    private static void plague(SkillCtx c, Vec3d at, double r, int ticks, float per, int[] spreads) {
        Fx.send(c.w, 13, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, r, 0.0, ticks, -1);
        Fx.send(c.w, 34, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, r, 0.0, Math.min(40, ticks), -1);
        Fx.at(c.w, Fx.v(5, 3), c.el, at.x, at.y, at.z, r * 0.4);
        LegendArts.sound(c, at, "minecraft:entity.splash_potion.break", 1.2f, 0.6f);
        SkillServer.repeat(5, 10, ticks / 10, i -> {
            for (EntityLivingBase t : LegendArts.near(c, at.x, at.y, at.z, r)) {
                t.addPotionEffect(new PotionEffect(MobEffects.POISON, 60, 1, false, false));
                t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 1, false, false));
                if (!SkillShapes.damage(c, t, per * 0.35f, SkillShapes.hit().noFx()) || !t.isDead && !(t.getHealth() <= 0.0f) || spreads[0] >= 4) continue;
                spreads[0] = spreads[0] + 1;
                LegendArts.plague(c, new Vec3d(t.posX, t.posY, t.posZ), 3.0f * c.size, 60, per, spreads);
            }
        });
    }

    private static void peacemaker(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(14.0, false);
        List<EntityLivingBase> marks = SkillMoves.aimTargets(c, 32.0, 0.2);
        while (marks.size() > 12) {
            marks.remove(marks.size() - 1);
        }
        SkillMoves.effect(p, MobEffects.SLOWNESS, 16 + marks.size() * 2, 2);
        for (EntityLivingBase t : marks) {
            Fx.send(c.w, 20, c.el, t.posX, t.posY + (double)t.height, t.posZ, 0.0, 0.0, 0.0, 1.0, 1.0, 16, -1);
            t.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 30, 0, false, false));
        }
        SkillMoves.snd(c, "minecraft:block.note.bell", 1.0f, 1.2f);
        int shots = Math.max(6, marks.size());
        SkillServer.repeat(16, 2, shots, i -> {
            if (LegendArts.gone(p)) {
                return;
            }
            Vec3d mz = SkillMoves.muzzle(c);
            EntityLivingBase t = i < marks.size() ? (EntityLivingBase)marks.get(i) : null;
            Vec3d dir = t != null && !t.isDead ? new Vec3d(t.posX, t.posY + (double)t.getEyeHeight(), t.posZ).subtract(mz) : SkillShapes.aim(p, 30.0).subtract(mz);
            EntitySkillBolt b = SkillMoves.bullet(c, "bullet", mz, dir, 6.0, per, 0, 10);
            b.onHit = (bb, tt) -> {
                c.direct = bb;
                SkillShapes.damage(c, tt, bb.damage, SkillShapes.hit().noFx().push(0.3));
                c.direct = null;
                Fx.at(c.w, Fx.v(10, 3), c.el, bb.posX, bb.posY, bb.posZ, 1.2);
                LegendArts.killHeal(c, tt, 4.0f);
            };
            Fx.at(c.w, Fx.v(23, 1), c.el, mz.x, mz.y, mz.z, 0.7);
            SkillMoves.snd(c, "minecraft:entity.firework.blast", 1.0f, 1.4f + (float)(i % 3) * 0.1f);
            SkillNet.NET.sendTo(new SkillNet.MsgShake(0.6f, 3), p);
        });
        SkillServer.schedule(18 + shots * 2, () -> SkillMoves.artBoom(c, new Vec3d(p.posX, p.posY, p.posZ), 0.6f));
    }

    private static void dragonsRoar(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(6.0, true);
        SkillMoves.effect(p, MobEffects.SLOWNESS, 60, 0);
        SkillMoves.effect(p, MobEffects.FIRE_RESISTANCE, 80, 0);
        SkillMoves.snd(c, "minecraft:entity.enderdragon.growl", 1.2f, 1.2f);
        SkillServer.repeat(4, 2, 28, i -> {
            if (LegendArts.gone(p)) {
                return;
            }
            Vec3d look = p.getLookVec();
            Vec3d h = new Vec3d(look.x, 0.0, look.z).normalize();
            c.lx = h.x;
            c.lz = h.z;
            c.look = look;
            Vec3d mz = SkillMoves.muzzle(c);
            for (int k = 0; k < 3; ++k) {
                double d = 2.0 + SkillMoves.RNG.nextDouble() * 7.0 * (double)c.size;
                double sp = (SkillMoves.RNG.nextDouble() - 0.5) * d * 0.7;
                Fx.at(c.w, 23, c.el, mz.x + look.x * d - h.z * sp, mz.y + look.y * d + (SkillMoves.RNG.nextDouble() - 0.4), mz.z + look.z * d + h.x * sp, 0.9 + d * 0.15);
            }
            if (i % 3 == 0) {
                Fx.send(c.w, 4, c.el, mz.x, mz.y, mz.z, mz.x + look.x * 8.0, mz.y + look.y * 8.0, mz.z + look.z * 8.0, 1.2, 0.0, 4, -1);
            }
            SkillShapes.cone(c, 9.0f * c.size, 0.5, per * 0.3f, SkillShapes.hit().fire(4).push(0.15).noFx());
            if (i % 4 == 0) {
                SkillMoves.snd(c, "minecraft:item.firecharge.use", 1.0f, 0.6f);
                SkillNet.NET.sendTo(new SkillNet.MsgShake(0.3f, 3), p);
            }
        });
        SkillServer.schedule(62, () -> SkillMoves.artBoom(c, new Vec3d(p.posX, p.posY, p.posZ), 0.5f));
    }

    private static void widowmaker(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(40.0, false);
        SkillMoves.effect(p, MobEffects.SLOWNESS, 30, 5);
        Fx.on(p, 8, c.el, 2.0, 3.0, 28);
        SkillMoves.snd(c, "minecraft:block.portal.trigger", 0.4f, 2.0f);
        SkillServer.repeat(0, 6, 5, i -> {
            Vec3d from = SkillMoves.chest(p);
            Vec3d to = from.add(p.getLookVec().scale(40.0));
            Fx.send(c.w, 4, c.el, from.x, from.y, from.z, to.x, to.y, to.z, 0.06, 0.0, 6, -1);
        });
        SkillServer.schedule(30, () -> {
            Vec3d dir;
            Vec3d far;
            if (LegendArts.gone(p)) {
                return;
            }
            Vec3d from = SkillMoves.chest(p);
            RayTraceResult rt = c.w.rayTraceBlocks(from, far = from.add((dir = p.getLookVec().normalize()).scale(64.0)), false, true, false);
            double len = rt != null ? rt.hitVec.distanceTo(from) : 64.0;
            Vec3d end = from.add(dir.scale(len));
            SkillMoves.fx(c, 4, c.el, from.x, from.y, from.z, end.x, end.y, end.z, 1.0, 0.0, 8);
            SkillMoves.fx(c, 31, c.el, from.x, from.y, from.z, dir.x, dir.y, dir.z, 3.0, 8.0, 8);
            for (EntityLivingBase t : SkillShapes.lineTargets(c.w, from, dir, len, 0.8)) {
                SkillShapes.damage(c, t, per, SkillShapes.hit().push(0.6).stagger());
                Vec3d at = LegendArts.mid(t);
                SkillServer.schedule(6, () -> {
                    Fx.send(c.w, 33, c.el, at.x, at.y - 0.8, at.z, 0.0, 0.0, 0.0, 1.8, 4.0, 14, -1);
                    for (EntityLivingBase o : LegendArts.near(c, at.x, at.y, at.z, 5.0)) {
                        SkillShapes.pull(o, at.x, at.z, 0.5);
                    }
                    SkillServer.schedule(10, () -> {
                        Fx.at(c.w, Fx.v(5, 2), c.el, at.x, at.y, at.z, 2.2);
                        SkillShapes.area(c, at.x, at.y, at.z, 4.0, per * 0.5f, SkillShapes.hit().from(at).noFx());
                        Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.endermen.teleport", 1.0f, 0.5f);
                    });
                });
            }
            SkillShapes.launch(p, -dir.x * 1.2, 0.3, -dir.z * 1.2);
            SkillMoves.snd(c, "minecraft:entity.generic.explode", 1.0f, 1.6f);
            SkillMoves.snd(c, "minecraft:entity.lightning.thunder", 0.5f, 2.0f);
            SkillNet.NET.sendTo(new SkillNet.MsgShake(1.6f, 8), p);
            SkillMoves.artBoom(c, end, 1.0f);
        });
    }

    private static void thunderclap(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(14.0, false);
        Vec3d center = SkillMoves.aimGround(c, 26.0);
        double R = 8.0f * c.size;
        Vec3d mz = SkillMoves.muzzle(c);
        Fx.send(c.w, 36, c.el, mz.x, mz.y, mz.z, center.x, center.y + 18.0, center.z, 0.8, 0.0, 10, -1);
        SkillMoves.snd(c, "minecraft:entity.generic.explode", 1.0f, 1.2f);
        SkillNet.NET.sendTo(new SkillNet.MsgShake(1.0f, 6), p);
        SkillServer.schedule(10, () -> {
            Fx.send(c.w, 12, c.el, center.x, center.y + 16.0, center.z, 0.0, 0.0, 0.0, R, 0.0, 50, -1);
            Fx.send(c.w, 12, c.el, center.x, center.y + 0.05, center.z, 0.0, 0.0, 0.0, R, 0.0, 50, -1);
            LegendArts.sound(c, center, "minecraft:entity.lightning.thunder", 1.2f, 0.7f);
        });
        SkillServer.repeat(14, 4, 10, i -> {
            Vec3d to;
            List<EntityLivingBase> l = LegendArts.near(c, center.x, center.y, center.z, R + 2.0);
            if (!l.isEmpty()) {
                EntityLivingBase t = l.get(SkillMoves.RNG.nextInt(l.size()));
                to = new Vec3d(t.posX, t.posY, t.posZ);
            } else {
                to = center.addVector((SkillMoves.RNG.nextDouble() - 0.5) * R * 2.0, 0.0, (SkillMoves.RNG.nextDouble() - 0.5) * R * 2.0);
            }
            Fx.send(c.w, 36, c.el, to.x, to.y + 16.0, to.z, to.x, to.y, to.z, 0.7, 0.0, 4, -1);
            SkillServer.schedule(4, () -> {
                Fx.at(c.w, Fx.v(5, 4), c.el, to.x, to.y, to.z, 2.4);
                Fx.send(c.w, 37, c.el, to.x, to.y + 16.0, to.z, to.x, to.y, to.z, 0.25, 0.0, 6, -1);
                SkillShapes.area(c, to.x, to.y, to.z, 3.5 * (double)c.size, per, SkillShapes.hit().from(to).lift(0.3));
                Fx.shake(c.w, to.x, to.y, to.z, 14.0, 0.6f, 5);
                Fx.sound(c.w, to.x, to.y, to.z, "minecraft:entity.generic.explode", 0.9f, 1.1f);
                Fx.sound(c.w, to.x, to.y, to.z, "minecraft:entity.lightning.impact", 0.8f, 1.0f);
            });
        });
        SkillServer.schedule(58, () -> SkillMoves.artBoom(c, center, 1.0f));
    }

    private static void phoenix(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(10.0, false);
        List<Vec3d> trail = new ArrayList<Vec3d>();
        SkillMoves.effect(p, MobEffects.RESISTANCE, 20, 3);
        SkillMoves.effect(p, MobEffects.FIRE_RESISTANCE, 200, 0);
        double go = SkillShapes.freeDistance(p, c.lx, c.lz, 12.0f * c.size);
        double v = SkillShapes.dashSpeed(p, go);
        SkillShapes.launch(p, c.lx * v, 0.25, c.lz * v);
        Fx.on(p, 19, c.el, 1.6, 0.0, 10);
        SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 1.2f, 0.6f);
        SkillMoves.snd(c, "minecraft:entity.enderdragon.flap", 1.0f, 1.2f);
        SkillServer.repeat(1, 1, 8, i -> {
            Vec3d at = new Vec3d(p.posX, p.posY, p.posZ);
            trail.add(at);
            Fx.send(c.w, 14, c.el, at.x - c.lz * 0.8, at.y + 1.3, at.z + c.lx * 0.8, -c.lz, 0.4, c.lx, 2.0, 0.8, 4, -1);
            Fx.send(c.w, 14, c.el, at.x + c.lz * 0.8, at.y + 1.3, at.z - c.lx * 0.8, c.lz, 0.4, -c.lx, 2.0, 0.8, 4, -1);
            Fx.at(c.w, Fx.v(23, 2), c.el, at.x, at.y + 1.0, at.z, 1.2);
            SkillShapes.area(c, at.x, at.y, at.z, 2.5, per * 0.4f, SkillShapes.hit().fire(5).noFx());
        });
        SkillServer.schedule(10, () -> {
            Vec3d at = new Vec3d(p.posX, p.posY, p.posZ);
            Fx.at(c.w, Fx.v(5, 1), c.el, at.x, at.y, at.z, 4.5);
            SkillShapes.area(c, at.x, at.y, at.z, 5.0f * c.size, per * 2.5f, SkillShapes.hit().fire(6).lift(0.6).from(at));
            SkillMoves.artBoom(c, at, 1.2f);
            for (Vec3d t : trail) {
                Fx.send(c.w, 13, c.el, t.x, t.y, t.z, 0.0, 0.0, 0.0, 1.6, 0.0, 60, -1);
            }
        });
        SkillServer.repeat(16, 10, 6, i -> {
            for (Vec3d t : trail) {
                SkillShapes.area(c, t.x, t.y, t.z, 1.8, per * 0.2f, SkillShapes.hit().fire(3).noFx().noStatus());
            }
        });
        p.getEntityData().setLong("za_phoenix", c.w.getTotalWorldTime() + 600L);
        SkillServer.msg(p, "\u00a76Phoenix blessing: you will rise once if you fall in the next 30s.");
    }

    private static void glacier(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(10.0, false);
        Vec3d at = SkillMoves.aimGround(c, 24.0);
        double R = 9.0f * c.size;
        Fx.send(c.w, 13, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R, 0.0, 120, -1);
        Fx.send(c.w, 12, c.el, at.x, at.y + 0.05, at.z, 0.0, 0.0, 0.0, R, 0.0, 120, -1);
        Fx.send(c.w, 7, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R * 0.8, 0.0, 120, -1);
        LegendArts.sound(c, at, "minecraft:item.elytra.flying", 0.6f, 0.6f);
        SkillServer.repeat(5, 10, 11, i -> {
            for (EntityLivingBase t : LegendArts.near(c, at.x, at.y, at.z, R)) {
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 20, 3, false, false));
                SkillShapes.damage(c, t, per * 0.25f, SkillShapes.hit().noFx());
            }
            for (int k = 0; k < 2; ++k) {
                double a = SkillMoves.RNG.nextDouble() * Math.PI * 2.0;
                double r = SkillMoves.RNG.nextDouble() * R;
                double x = at.x + Math.cos(a) * r;
                double z = at.z + Math.sin(a) * r;
                Fx.send(c.w, 16, c.el, x, at.y, z, 0.0, 0.0, 0.0, 1.2, 0.0, 1, -1);
                SkillShapes.area(c, x, at.y, z, 1.6, per * 0.6f, SkillShapes.hit().lift(0.4).noFx());
            }
            LegendArts.sound(c, at, "minecraft:block.glass.break", 0.5f, 1.4f);
        });
        SkillServer.schedule(120, () -> {
            long until = c.w.getTotalWorldTime() + 60L;
            for (EntityLivingBase t : LegendArts.near(c, at.x, at.y, at.z, R)) {
                t.getEntityData().setLong("za_st_frozen", until);
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 9, false, false));
                SkillMoves.fx(c, 6, c.el, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, (double)t.height + 0.6, (double)t.width + 0.6, 12);
            }
            Fx.at(c.w, Fx.v(3, 1), c.el, at.x, at.y + 1.0, at.z, R * 0.5);
            Fx.send(c.w, 16, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, R * 0.8, 0.0, 1, -1);
            SkillShapes.area(c, at.x, at.y, at.z, R, per * 2.0f, SkillShapes.hit().from(at));
            SkillMoves.artBoom(c, at, 1.1f);
        });
    }

    private static void stormlord(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(9.0, false);
        Fx.on(p, 19, c.el, 1.2, 0.0, 120);
        Fx.send(c.w, 20, c.el, p.posX, p.posY + 1.4, p.posZ, 0.0, 0.0, 0.0, 1.0, 1.0, 120, p.getEntityId());
        SkillMoves.effect(p, MobEffects.SPEED, 120, 0);
        SkillMoves.snd(c, "minecraft:entity.lightning.thunder", 1.0f, 1.4f);
        SkillServer.repeat(4, 10, 12, i -> {
            if (LegendArts.gone(p)) {
                return;
            }
            List<EntityLivingBase> l = LegendArts.near(c, p.posX, p.posY, p.posZ, 14.0);
            if (l.isEmpty()) {
                return;
            }
            EntityLivingBase t = l.get(SkillMoves.RNG.nextInt(l.size()));
            SkillMoves.fx(c, 37, c.el, t.posX, t.posY + 16.0, t.posZ, t.posX, t.posY, t.posZ, 0.3, 0.0, 6);
            Fx.send(c.w, 15, c.el, p.posX, p.posY + 2.2, p.posZ, t.posX, t.posY + 1.0, t.posZ, 0.6, 0.0, 4, -1);
            SkillShapes.damage(c, t, per, SkillShapes.hit().stagger());
            for (EntityLivingBase o : SkillShapes.around(c.w, t.posX, t.posY, t.posZ, 5.0)) {
                if (o == t) continue;
                Fx.send(c.w, 15, c.el, t.posX, t.posY + 1.0, t.posZ, o.posX, o.posY + 1.0, o.posZ, 0.6, 0.0, 4, -1);
                SkillShapes.damage(c, o, per * 0.5f, SkillShapes.hit().noFx());
                break;
            }
            Fx.sound(t, "minecraft:entity.lightning.impact", 0.8f, 1.0f + SkillMoves.RNG.nextFloat() * 0.3f);
        });
    }

    private static void lich(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(9.0, false);
        List<EntityLivingBase> tg = LegendArts.nearest(c, 20.0, 12);
        Fx.on(p, 19, c.el, 1.4, 0.0, 30);
        SkillMoves.snd(c, "minecraft:entity.wither.spawn", 0.5f, 1.6f);
        for (int k = 0; k < 6; ++k) {
            int i = k;
            SkillServer.schedule(4 + k * 2, () -> {
                double a = Math.PI * 2 * (double)i / 6.0;
                Vec3d from = new Vec3d(p.posX + Math.cos(a) * 1.5, p.posY + 2.2, p.posZ + Math.sin(a) * 1.5);
                Vec3d vel = new Vec3d(Math.cos(a) * 0.5, 0.4, Math.sin(a) * 0.5);
                EntitySkillBolt b = new EntitySkillBolt(c, "soul", 0, 0.6f, from.x, from.y, from.z, vel.scale(1.6));
                b.damage = per;
                b.pierce = 3;
                b.homing = 0.22;
                b.maxLife = 120;
                b.target = tg.isEmpty() ? null : (EntityLivingBase)tg.get(i % tg.size());
                c.w.spawnEntity(b);
                Fx.at(c.w, Fx.v(23, 4), c.el, from.x, from.y, from.z, 0.8);
                Fx.sound(c.w, from.x, from.y, from.z, "minecraft:entity.vex.charge", 0.8f, 0.8f);
            });
        }
    }

    private static void gaia(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(10.0, false);
        List<EntityLivingBase> list = LegendArts.near(c, p.posX, p.posY, p.posZ, 12.0f * c.size);
        Fx.send(c.w, 12, 13, p.posX, p.posY + 0.05, p.posZ, 0.0, 0.0, 0.0, 12.0f * c.size, 0.0, 80, -1);
        SkillMoves.snd(c, "minecraft:block.grass.break", 1.2f, 0.5f);
        for (EntityLivingBase t : list) {
            t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 80, 9, false, false));
            t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 80, 1, false, false));
            Fx.send(c.w, 7, 13, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, (double)t.width + 0.4, 0.0, 80, -1);
            Fx.send(c.w, Fx.v(6, 1), 13, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, (double)t.height * 0.6, (double)t.width + 0.4, 80, -1);
        }
        SkillServer.repeat(10, 10, 7, i -> {
            for (EntityLivingBase t : list) {
                if (t.isDead) continue;
                t.motionX = 0.0;
                t.motionZ = 0.0;
                t.velocityChanged = true;
                SkillShapes.damage(c, t, per * 0.25f, SkillShapes.hit().noFx());
            }
        });
        SkillServer.schedule(80, () -> {
            for (EntityLivingBase t : list) {
                if (t.isDead) continue;
                Fx.send(c.w, 16, 5, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, 1.6, 0.0, 1, -1);
                Fx.send(c.w, Fx.v(6, 4), 5, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, 3.0, 1.0, 10, -1);
                SkillShapes.damage(c, t, per * 2.0f, SkillShapes.hit().lift(1.0).stagger());
            }
            SkillMoves.snd(c, "minecraft:entity.generic.explode", 1.0f, 0.6f);
            SkillMoves.artBoom(c, new Vec3d(p.posX, p.posY, p.posZ), 1.0f);
        });
    }

    private static void archon(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(10.0, false);
        Vec3d g = SkillMoves.aimGround(c, 20.0);
        Vec3d at = new Vec3d(g.x, g.y + 1.8, g.z);
        double R = 15.0f * c.size;
        Fx.send(c.w, 33, c.el, g.x, g.y, g.z, 0.0, 0.0, 0.0, 3.0, 5.0, 66, -1);
        Fx.send(c.w, 36, c.el, at.x, at.y, at.z, at.x, at.y, at.z, 1.4, 0.0, 64, -1);
        Fx.send(c.w, 12, c.el, g.x, g.y + 0.05, g.z, 0.0, 0.0, 0.0, R * 0.6, 0.0, 64, -1);
        LegendArts.sound(c, at, "minecraft:block.portal.travel", 0.4f, 0.6f);
        SkillServer.repeat(2, 2, 30, i -> {
            for (EntityLivingBase t : LegendArts.near(c, at.x, at.y, at.z, R)) {
                double dy = at.y - t.posY;
                SkillShapes.pull(t, at.x, at.z, 0.38);
                t.motionY = Math.max(-0.2, Math.min(0.3, dy * 0.1));
                if (i % 5 != 0) continue;
                SkillShapes.damage(c, t, per * 0.3f, SkillShapes.hit().noFx());
            }
            if (i % 6 == 0) {
                Fx.send(c.w, 8, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, 4.0, 3.0, 6, -1);
            }
        });
        SkillServer.schedule(64, () -> {
            Fx.at(c.w, Fx.v(5, 3), c.el, at.x, at.y, at.z, 6.0);
            Fx.send(c.w, 34, c.el, g.x, g.y, g.z, 0.0, 0.0, 0.0, 7.0, 0.0, 10, -1);
            SkillShapes.area(c, at.x, at.y, at.z, 7.0f * c.size, per * 3.0f, SkillShapes.hit().lift(0.8).push(1.2).from(at));
            LegendArts.sound(c, at, "minecraft:entity.generic.explode", 1.4f, 0.5f);
            SkillMoves.artBoom(c, at, 1.4f);
        });
    }

    private static void seraph(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(6.0, false);
        Fx.on(p, 19, c.el, 1.6, 0.0, 60);
        Fx.send(c.w, Fx.v(6, 3), c.el, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 8.0, 1.6, 30, -1);
        SkillMoves.snd(c, "minecraft:block.enchantment_table.use", 1.2f, 1.4f);
        SkillServer.repeat(0, 5, 12, i -> {
            if (LegendArts.gone(p)) {
                return;
            }
            double ry = Math.toRadians(p.renderYawOffset);
            double sx = Math.cos(ry);
            double sz = Math.sin(ry);
            double bx = Math.sin(ry) * 0.4;
            double bz = -Math.cos(ry) * 0.4;
            Fx.send(c.w, 14, c.el, p.posX + bx + sx * 0.9, p.posY + 1.5, p.posZ + bz + sz * 0.9, sx, 0.5, sz, 2.4, 1.0, 6, -1);
            Fx.send(c.w, 14, c.el, p.posX + bx - sx * 0.9, p.posY + 1.5, p.posZ + bz - sz * 0.9, -sx, 0.5, -sz, 2.4, 1.0, 6, -1);
            for (EntityPlayer a : c.w.getEntitiesWithinAABB(EntityPlayer.class, p.getEntityBoundingBox().grow(16.0, 6.0, 16.0))) {
                a.heal(a.getMaxHealth() / 12.0f);
                if (i % 3 != 0) continue;
                SkillMoves.fx(c, 18, c.el, a.posX, a.posY, a.posZ, 0.0, 0.0, 0.0, 1.0, 0.0, 8);
            }
            for (int k = 0; k < 3; ++k) {
                double a = SkillMoves.RNG.nextDouble() * Math.PI * 2.0;
                double r = SkillMoves.RNG.nextDouble() * 12.0;
                double x = p.posX + Math.cos(a) * r;
                double z = p.posZ + Math.sin(a) * r;
                double y = SkillShapes.ground(c.w, x, p.posY + 3.0, z);
                Fx.send(c.w, Fx.v(6, 3), 12, x, y, z, 0.0, 0.0, 0.0, 6.0, 0.5, 6, -1);
                for (EntityLivingBase t : LegendArts.near(c, x, y, z, 2.2)) {
                    SkillShapes.damage(c, t, t.isEntityUndead() ? per * 2.0f : per, SkillShapes.hit().noFx());
                }
            }
        });
        SkillServer.schedule(62, () -> SkillMoves.artBoom(c, new Vec3d(p.posX, p.posY, p.posZ), 0.6f));
    }

    private static void mythicAstralBlade(SkillCtx c) {
        EntityPlayerMP p = c.p;
        List<EntityLivingBase> foes = LegendArts.near(c, p.posX, p.posY, p.posZ, 16.0);
        if (foes.size() > 8) foes = foes.subList(0, 8);
        float slashDmg = c.dmg(14.0, true);
        float beamDmg = c.dmg(18.0, false);
        Fx.sendFar(c.w, Fx.CINE, Fx.ARCANE, p.posX, p.posY, p.posZ, 0.0, 0.0, 0.0, 2.4, 3.0, 24, -1, 64.0);
        SkillMoves.snd(c, ModSounds.id("slash_heavy"), 1.2f, 1.3f);
        if (foes.isEmpty()) {
            Vec3d at = p.getPositionVector().add(p.getLookVec().scale(5.0));
            Fx.sendFar(c.w, Fx.BEAM, Fx.ARCANE, at.x, at.y + 18.0, at.z, at.x, at.y + 0.3, at.z, 1.5, 0.0, 14, -1, 64.0);
            SkillShapes.area(c, at.x, at.y, at.z, 5.5f * c.size, beamDmg, SkillShapes.hit().lift(0.4));
            return;
        }
        final List<EntityLivingBase> targets = new ArrayList<EntityLivingBase>(foes);
        for (int i = 0; i < targets.size(); ++i) {
            final EntityLivingBase t = targets.get(i);
            SkillServer.schedule(i * 3, () -> {
                if (LegendArts.gone(p) || !t.isEntityAlive()) return;
                Fx.sendFar(c.w, Fx.v(Fx.SLASH, 0), Fx.ARCANE, t.posX, t.posY + t.height * 0.5, t.posZ, 0.0, 0.2, 0.0, 3.2, 0.0, 8, -1, 64.0);
                SkillShapes.damage(c, t, slashDmg, SkillShapes.hit());
            });
        }
        SkillServer.schedule(targets.size() * 3 + 8, () -> {
            for (EntityLivingBase t : targets) {
                if (!t.isEntityAlive()) continue;
                Fx.sendFar(c.w, Fx.BEAM, Fx.HOLY, t.posX, t.posY + 18.0, t.posZ, t.posX, t.posY + 0.3, t.posZ, 1.4, 0.0, 14, -1, 64.0);
                Fx.sendFar(c.w, Fx.v(Fx.PILLAR, 1), Fx.ARCANE, t.posX, t.posY, t.posZ, 0.0, 1.0, 0.0, 3.0, 1.5, 14, -1, 64.0);
                SkillShapes.damage(c, t, beamDmg, SkillShapes.hit().lift(0.45));
            }
            SkillMoves.artBoom(c, p.getPositionVector(), 1.3f);
        });
    }

    private static void mythicWorldbreaker(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float dmg = c.dmg(16.0, true);
        Vec3d center = p.getPositionVector();
        SkillMoves.snd(c, ModSounds.id("meteor_impact"), 1.5f, 0.65f);
        for (int wave = 0; wave < 3; ++wave) {
            final int wv = wave;
            SkillServer.schedule(wave * 10, () -> {
                double rad = (4.5 + wv * 3.0) * c.size;
                Fx.sendFar(c.w, Fx.v(Fx.PILLAR, 1), Fx.FIRE, center.x, center.y, center.z, 0.0, 1.0, 0.0, rad, 1.8, 16, -1, 64.0);
                Fx.sendFar(c.w, 2, Fx.EARTH, center.x, center.y + 0.2, center.z, 0.0, 0.0, 0.0, rad + 1.0, 0.0, 12, -1, 64.0);
                SkillShapes.area(c, center.x, center.y, center.z, (float) rad, dmg * (1.0f + 0.15f * wv), SkillShapes.hit().lift(0.65).push(0.9).from(center));
                Fx.shake(c.w, center.x, center.y, center.z, 22.0, 1.2f, 8);
            });
        }
    }

    private static void mythicSoulReaper(SkillCtx c) {
        EntityPlayerMP p = c.p;
        float per = c.dmg(10.0, true);
        SkillMoves.snd(c, ModSounds.id("rift_pulse"), 1.3f, 0.75f);
        SkillServer.repeat(0, 4, 8, i -> {
            if (LegendArts.gone(p)) return;
            Vec3d at = p.getPositionVector();
            Fx.sendFar(c.w, 2, Fx.BLOOD, at.x, at.y + 0.9, at.z, 0.0, 0.0, 0.0, 7.5, 0.0, 10, -1, 56.0);
            Fx.sendFar(c.w, Fx.v(Fx.SLASH, 0), Fx.SHADOW, at.x, at.y + 1.1, at.z, 0.0, 0.1, 0.0, 6.5, 0.0, 8, -1, 56.0);
            int hits = 0;
            for (EntityLivingBase t : LegendArts.near(c, at.x, at.y, at.z, 8.0 * c.size)) {
                SkillShapes.pull(t, at.x, at.z, 0.9);
                t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 100, 2));
                SkillShapes.damage(c, t, per, SkillShapes.hit());
                hits++;
            }
            if (hits > 0) p.heal(Math.min(6.0f, hits * 1.5f));
        });
    }

    private static void mythicCelestialBow(SkillCtx c) {
        EntityPlayerMP p = c.p;
        List<EntityLivingBase> foes = LegendArts.near(c, p.posX, p.posY, p.posZ, 26.0);
        if (foes.size() > 9) foes = foes.subList(0, 9);
        float dmg = c.dmg(22.0, false);
        SkillMoves.snd(c, ModSounds.id("obelisk_chime"), 1.3f, 1.35f);
        if (foes.isEmpty()) {
            Vec3d at = p.getPositionVector().add(p.getLookVec().scale(10.0));
            Fx.sendFar(c.w, Fx.BEAM, Fx.HOLY, at.x, at.y + 20.0, at.z, at.x, at.y + 0.3, at.z, 1.6, 0.0, 14, -1, 72.0);
            SkillShapes.area(c, at.x, at.y, at.z, 6.0f * c.size, dmg, SkillShapes.hit());
            return;
        }
        int idx = 0;
        for (final EntityLivingBase t : foes) {
            SkillServer.schedule(idx++ * 4, () -> {
                if (!t.isEntityAlive()) return;
                Fx.sendFar(c.w, Fx.BEAM, Fx.HOLY, t.posX, t.posY + 20.0, t.posZ, t.posX, t.posY + 0.4, t.posZ, 1.4, 0.0, 14, -1, 72.0);
                Fx.sendFar(c.w, 2, Fx.ARCANE, t.posX, t.posY + 0.3, t.posZ, 0.0, 0.0, 0.0, 3.6, 0.0, 10, -1, 64.0);
                SkillShapes.area(c, t.posX, t.posY, t.posZ, 3.4f * c.size, dmg, SkillShapes.hit().lift(0.35));
            });
        }
    }

    private static void mythicVoidStaff(SkillCtx c) {
        EntityPlayerMP p = c.p;
        Vec3d eye = p.getPositionEyes(1.0f);
        RayTraceResult rtr = c.w.rayTraceBlocks(eye, eye.add(p.getLookVec().scale(16.0)), false, true, false);
        final Vec3d at = rtr != null ? rtr.hitVec : eye.add(p.getLookVec().scale(10.0));
        float tickDmg = c.dmg(7.5, false);
        float boomDmg = c.dmg(28.0, false);
        SkillMoves.snd(c, ModSounds.id("rift_pulse"), 1.4f, 0.6f);
        SkillServer.repeat(0, 5, 6, i -> {
            Fx.sendFar(c.w, 2, Fx.ARCANE, at.x, at.y + 1.2, at.z, 0.0, 0.0, 0.0, 8.5 - i * 1.3, 0.0, 8, -1, 64.0);
            for (EntityLivingBase t : LegendArts.near(c, at.x, at.y, at.z, 9.5 * c.size)) {
                SkillShapes.pull(t, at.x, at.z, 1.1);
                SkillShapes.damage(c, t, tickDmg, SkillShapes.hit());
            }
        });
        SkillServer.schedule(34, () -> {
            Fx.sendFar(c.w, Fx.v(Fx.PILLAR, 1), Fx.SHADOW, at.x, at.y, at.z, 0.0, 1.0, 0.0, 8.0, 2.2, 18, -1, 72.0);
            Fx.sendFar(c.w, 2, Fx.HOLY, at.x, at.y + 0.4, at.z, 0.0, 0.0, 0.0, 9.5, 0.0, 14, -1, 72.0);
            SkillShapes.area(c, at.x, at.y, at.z, 8.5f * c.size, boomDmg, SkillShapes.hit().lift(0.9).push(1.3).from(at));
            SkillMoves.artBoom(c, at, 1.5f);
        });
    }

    private static void mythicNovaCannon(SkillCtx c) {
        EntityPlayerMP p = c.p;
        Vec3d eye = p.getPositionEyes(1.0f);
        RayTraceResult rtr = c.w.rayTraceBlocks(eye, eye.add(p.getLookVec().scale(22.0)), false, true, false);
        final Vec3d center = rtr != null ? rtr.hitVec : eye.add(p.getLookVec().scale(14.0));
        float dmg = c.dmg(24.0, false);
        SkillMoves.snd(c, ModSounds.id("gun_heavy"), 1.5f, 0.7f);
        for (int i = 0; i < 6; ++i) {
            final int k = i;
            SkillServer.schedule(i * 5, () -> {
                double a = k * (Math.PI / 3.0);
                double rad = k == 0 ? 0.0 : 4.2;
                double bx = center.x + Math.cos(a) * rad;
                double bz = center.z + Math.sin(a) * rad;
                double by = SkillShapes.ground(c.w, bx, center.y + 4.0, bz);
                Fx.sendFar(c.w, Fx.BEAM, Fx.ARCANE, bx, by + 24.0, bz, bx, by + 0.3, bz, 1.8, 0.0, 14, -1, 80.0);
                Fx.sendFar(c.w, Fx.v(Fx.PILLAR, 1), Fx.HOLY, bx, by, bz, 0.0, 1.0, 0.0, 4.2, 1.8, 16, -1, 80.0);
                Fx.shake(c.w, bx, by, bz, 24.0, 1.1f, 8);
                SkillShapes.area(c, bx, by, bz, 4.6f * c.size, dmg, SkillShapes.hit().lift(0.55));
            });
        }
    }
}

