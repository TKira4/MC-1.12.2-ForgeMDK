package com.imba.undyingarcana;

import java.util.List;
import java.util.Set;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityCaveSpider;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.Vec3d;

/**
 * The Z / X / C moves of the six beast forms (types form_wolf ... form_blaze). ArmoryMoves appends these
 * tables to its own, so names, cooldowns, charge and the HUD work like any weapon's moves.
 */
final class FormMoves {
    static final String[][] T = {
        {"form_wolf", "fist", "blood", "Pounce", "Howl", "Pack Call"},
        {"form_spider", "fist", "poison", "Web Shot", "Leap Back", "Brood"},
        {"form_golem", "fist", "earth", "Ground Slam", "Boulder Toss", "Fortress"},
        {"form_storm", "fist", "lightning", "Thunderclap", "Cyclone", "Eye of the Storm"},
        {"form_bats", "fist", "shadow", "Scatter", "Screech", "Blood Feast"},
        {"form_blaze", "fist", "fire", "Flame Dash", "Eruption", "Furnace"}};
    static final String[][] DESC = {
        {"Leap onto an enemy within 8 blocks and stun it briefly.", "Allies within 10 blocks deal +15% damage for 8s; enemies are driven back.", "Call 2 spirit wolves that fight for 12s."},
        {"Spit web: the enemy hit is rooted for 2s.", "Spring backwards, leaving a web patch that slows enemies.", "6 spiderlings rush at enemies and burst with poison."},
        {"Slam the ground: enemies around you fly up.", "Throw a boulder of your material; it bursts where it lands.", "Stand fast for 4s: x0.3 damage taken, enemies must fight you, shockwaves."},
        {"Thunder strikes every enemy within 5 blocks.", "A cyclone at your aim pulls enemies in for 3s.", "For 6s lightning strikes every enemy within 10 blocks twice a second."},
        {"Burst into bats: 2s untouchable, enemies lose you.", "A screech: enemies in front are blinded, dizzy and weak.", "Drain every enemy within 6 blocks and heal from it."},
        {"Dash 6 blocks in a trail of flame.", "Fire erupts under up to 5 enemies, throwing them up.", "For 5s throw 3 seeking fireballs twice a second."}};
    static final double[][] QS = {{6.0, 8.0, 120.0}, {4.0, 0.0, 100.0}, {8.0, 4.0, 140.0}, {6.0, 5.0, 120.0}, {0.0, 0.0, 200.0}, {6.0, 6.0, 120.0}};
    static final double[][] HS = {{0.0, 10.0, 360.0, 0.0, 0.0, 0.0}, {3.0, 3.0, 200.0, 0.0, 0.0, 0.0}, {10.0, 2.5, 220.0, 0.0, 0.0, 0.0}, {2.0, 6.0, 260.0, 0.0, 0.0, 0.0}, {3.0, 6.0, 240.0, 0.0, 0.0, 0.0}, {8.0, 10.0, 240.0, 0.0, 0.0, 0.0}};
    static final double[][] AS = {{4.0, 12.0, 900.0}, {6.0, 12.0, 900.0}, {5.0, 3.0, 900.0}, {5.0, 10.0, 900.0}, {5.0, 6.0, 900.0}, {4.0, 14.0, 900.0}};
    static final int[] CHARGE = {12, 10, 18, 14, 10, 14};

    private FormMoves() {
    }

    static boolean cast(SkillCtx c) {
        if (c.in == null || !c.in.type.startsWith("form_")) {
            return false;
        }
        int f = -1;
        for (int i = 0; i < T.length; ++i) {
            if (T[i][0].equals(c.in.type)) {
                f = i;
            }
        }
        if (f < 0) {
            return false;
        }
        if (Forms.form(c.p) != f) {
            SkillServer.msg(c.p, "§7Shift into the " + Forms.NAME[f] + " form first (M).");
            FormMoves.refund(c, false);
            return true;
        }
        if (c.slot == 0) {
            FormMoves.quick(c, f);
        } else if (c.slot == 2) {
            SkillMoves.artIntro(c);
            FormMoves.art(c, f);
        } else {
            FormMoves.heavy(c, f);
        }
        return true;
    }

    private static void refund(SkillCtx c, boolean msg) {
        c.aborted = true;
        SkillServer.clearCooldown(c.p, c.in, c.slot);
        if (Stats.on(c.w)) {
            Power.addFocus(c.p, Power.focusCost(c.p, SkillServer.focusCost(c.slot, c.tier)));
        }
        if (msg) {
            SkillServer.msg(c.p, "§7No target in range");
        }
    }

    static EntityLivingBase target(SkillCtx c, double range) {
        List<EntityLivingBase> l = SkillMoves.aimTargets(c, range, 0.5);
        if (!l.isEmpty()) {
            return l.get(0);
        }
        return Forms.nearest(c.w, c.p.posX, c.p.posY, c.p.posZ, range);
    }

    private static Vec3d eye(SkillCtx c) {
        return new Vec3d(c.p.posX, c.eyeY() - 0.2, c.p.posZ);
    }

    // ------------------------------------------------------------------ Z

    private static void quick(SkillCtx c, int f) {
        EntityPlayerMP p = c.p;
        double[] st = QS[f];
        float dmg = c.dmg(st[0], false);
        long now = c.now;
        switch (f) {
            case Forms.WOLF: {
                EntityLivingBase t = FormMoves.target(c, st[1]);
                if (t == null) {
                    FormMoves.refund(c, true);
                    return;
                }
                double dx = t.posX - p.posX, dz = t.posZ - p.posZ, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
                double v = SkillShapes.dashSpeed(p, Math.max(1.0, d - 1.0));
                SkillShapes.launch(p, dx / d * v, 0.35, dz / d * v);
                Fx.send(c.w, 9, 9, p.posX, p.posY + 0.5, p.posZ, t.posX, t.posY + 0.5, t.posZ, 1.2, 0.0, 6, p.getEntityId());
                SkillMoves.snd(c, "minecraft:entity.wolf.growl", 1.0f, 1.2f);
                SkillServer.schedule(5, () -> {
                    if (!t.isDead && t.getDistanceSq(p) < 16.0 && SkillShapes.damage(c, t, dmg, SkillShapes.hit().push(0.3).stagger())) {
                        SkillMoves.effect(t, MobEffects.SLOWNESS, 10, 6);
                        Fx.at(c.w, Fx.v(10, 1), 9, t.posX, t.posY + t.height * 0.6, t.posZ, 1.2);
                    }
                });
                break;
            }
            case Forms.SPIDER: {
                EntitySkillBolt b = SkillMoves.bolt(c, "armory", 1, 0.4f, 1.3, p.getLookVec(), dmg);
                b.onHit = (bb, t) -> {
                    if (SkillShapes.damage(bb.ctx, t, bb.damage, SkillShapes.hit())) {
                        SkillMoves.effect(t, MobEffects.SLOWNESS, 40, 9);
                        Fx.at(bb.world, 13, 13, t.posX, t.posY + 0.1, t.posZ, 1.0);
                    }
                };
                b.onEnd = (bb, at) -> {};
                SkillMoves.snd(c, "minecraft:entity.spider.ambient", 0.8f, 1.6f);
                break;
            }
            case Forms.GOLEM: {
                double r = st[1] * c.size;
                SkillShapes.area(c, p.posX, p.posY, p.posZ, r, dmg, SkillShapes.hit().lift(0.6).push(0.4));
                Fx.at(c.w, 17, 5, p.posX, p.posY, p.posZ, r);
                Fx.at(c.w, Fx.v(2, 4), 5, p.posX, p.posY + 0.1, p.posZ, r);
                SkillMoves.shake(c, r + 8.0, 0.6f, 8);
                SkillMoves.snd(c, "minecraft:entity.irongolem.attack", 1.0f, 0.6f);
                break;
            }
            case Forms.STORM: {
                double r = st[1] * c.size;
                for (EntityLivingBase t : SkillShapes.around(c.w, p.posX, p.posY, p.posZ, r)) {
                    Fx.send(c.w, 15, 3, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, 1.0, 0.0, 6, -1);
                    SkillShapes.damage(c, t, dmg, SkillShapes.hit().push(0.3));
                }
                Fx.at(c.w, Fx.v(3, 1), 3, p.posX, p.posY + 1.0, p.posZ, r);
                SkillMoves.snd(c, "minecraft:entity.lightning.thunder", 0.6f, 1.4f);
                break;
            }
            case Forms.BATS: {
                p.getEntityData().setLong("ua_scatter_until", now + 40L);
                for (EntityLiving m : c.w.getEntitiesWithinAABB(EntityLiving.class, p.getEntityBoundingBox().grow(16.0))) {
                    if (m.getAttackTarget() == p) {
                        m.setAttackTarget(null);
                    }
                }
                SkillMoves.effect(p, MobEffects.SPEED, 40, 1);
                Fx.at(c.w, Fx.NOVA, 10, p.posX, p.posY + 1.0, p.posZ, 2.6);
                Fx.at(c.w, Fx.SPIN, 10, p.posX, p.posY + 0.4, p.posZ, 2.0);
                SkillMoves.snd(c, "minecraft:entity.bat.takeoff", 1.0f, 0.9f);
                break;
            }
            case Forms.BLAZE: {
                double go = Math.max(1.0, SkillShapes.freeDistance(p, c.lx, c.lz, st[1] * c.size));
                double v = SkillShapes.dashSpeed(p, go);
                Vec3d from = new Vec3d(p.posX, p.posY + 0.8, p.posZ);
                SkillShapes.launch(p, c.lx * v, p.onGround ? 0.1 : p.motionY, c.lz * v);
                Set<Integer> once = SkillShapes.set();
                SkillShapes.line(c, from, new Vec3d(c.lx, 0.0, c.lz), go, 1.5, dmg, SkillShapes.hit().fire(3), once);
                Fx.send(c.w, 9, 1, p.posX, p.posY + 0.5, p.posZ, p.posX + c.lx * go, p.posY + 0.5, p.posZ + c.lz * go, 1.4, 0.0, 8, p.getEntityId());
                SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 1.0f, 0.8f);
                break;
            }
        }
    }

    // ------------------------------------------------------------------ X

    private static void heavy(SkillCtx c, int f) {
        EntityPlayerMP p = c.p;
        double[] st = HS[f];
        float dmg = c.dmg(st[0], false);
        long now = c.now;
        switch (f) {
            case Forms.WOLF: {
                double r = st[1] * c.size;
                for (EntityPlayer a : SkillMoves.allies(c, r)) {
                    a.getEntityData().setLong("ua_howl_until", now + 160L);
                }
                p.getEntityData().setLong("ua_howl_until", now + 160L);
                for (EntityLivingBase t : SkillShapes.around(c.w, p.posX, p.posY, p.posZ, r)) {
                    double dx = t.posX - p.posX, dz = t.posZ - p.posZ, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
                    t.motionX = dx / d * 0.9;
                    t.motionZ = dz / d * 0.9;
                    t.velocityChanged = true;
                    SkillMoves.effect(t, MobEffects.SLOWNESS, 40, 1);
                    SkillMoves.effect(t, MobEffects.WEAKNESS, 40, 0);
                    if (t instanceof EntityLiving && ((EntityLiving)t).getAttackTarget() == p) {
                        ((EntityLiving)t).setAttackTarget(null);
                    }
                }
                Fx.at(c.w, Fx.v(2, 1), 9, p.posX, p.posY + 0.2, p.posZ, r);
                SkillMoves.snd(c, "minecraft:entity.wolf.howl", 1.2f, 0.9f);
                break;
            }
            case Forms.SPIDER: {
                double ox = p.posX, oy = p.posY, oz = p.posZ;
                double r = st[1] * c.size;
                SkillShapes.area(c, ox, oy, oz, r, dmg, SkillShapes.hit());
                SkillShapes.launch(p, -c.lx * 1.3, 0.6, -c.lz * 1.3);
                Fx.send(c.w, 13, 13, ox, oy + 0.05, oz, 0.0, 0.0, 0.0, r, 0.0, 60, -1);
                SkillServer.repeat(0, 10, 6, k -> SkillMoves.debuffArea(c, ox, oy, oz, r, MobEffects.SLOWNESS, 30, 3));
                SkillMoves.snd(c, "minecraft:entity.spider.step", 1.0f, 0.8f);
                break;
            }
            case Forms.GOLEM: {
                Vec3d d = p.getLookVec();
                EntitySkillBolt b = ArmoryMoves.toss(c, d, 1.0, dmg, 0, 40, false, 1.0f);
                b.setItem(new ItemStack(Forms.MAT_BLOCK[Forms.mat(p)]));
                double r = st[1] * c.size;
                b.onEnd = (bb, at) -> {
                    SkillShapes.area(bb.ctx, at.x, at.y, at.z, r, bb.damage * 0.6f, SkillShapes.hit().push(0.5).from(at).noFx());
                    Fx.at(bb.world, 17, 5, at.x, at.y, at.z, r);
                    Fx.sound(bb.world, at.x, at.y, at.z, ModSounds.id("explode"), 0.7f, 0.7f);
                };
                SkillMoves.snd(c, "minecraft:entity.irongolem.attack", 1.0f, 0.8f);
                break;
            }
            case Forms.STORM: {
                Vec3d at = SkillShapes.aim(p, 14.0);
                double r = st[1] * c.size;
                Fx.send(c.w, 33, 3, at.x, at.y, at.z, 0.0, 0.0, 0.0, r * 0.7, 0.0, 60, -1);
                SkillServer.repeat(0, 3, 20, k -> {
                    for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, r)) {
                        SkillShapes.pull(t, at.x, at.z, 0.35);
                        if (k % 4 == 0) {
                            SkillShapes.damage(c, t, dmg, SkillShapes.hit().noFx());
                        }
                    }
                });
                SkillMoves.snd(c, "minecraft:entity.enderdragon.flap", 0.8f, 1.4f);
                break;
            }
            case Forms.BATS: {
                double r = st[1] * c.size;
                for (EntityLivingBase t : SkillShapes.coneTargets(c, r, Math.toRadians(60.0))) {
                    SkillShapes.damage(c, t, dmg, SkillShapes.hit());
                    SkillMoves.effect(t, MobEffects.BLINDNESS, 60, 0);
                    SkillMoves.effect(t, MobEffects.NAUSEA, 100, 0);
                    SkillMoves.effect(t, MobEffects.WEAKNESS, 60, 0);
                    if (t instanceof EntityLiving) {
                        ((EntityLiving)t).setAttackTarget(null);
                    }
                }
                Fx.send(c.w, 14, 10, p.posX + c.lx, p.posY + 1.2, p.posZ + c.lz, c.lx, 0.0, c.lz, r * 0.7, 0.6, 8, -1);
                SkillMoves.snd(c, "minecraft:entity.bat.hurt", 1.2f, 0.5f);
                break;
            }
            case Forms.BLAZE: {
                double r = st[1] * c.size;
                int n = 0;
                for (EntityLivingBase t : SkillShapes.around(c.w, p.posX, p.posY, p.posZ, r)) {
                    if (n++ >= 5) break;
                    Fx.at(c.w, Fx.v(6, 2), 1, t.posX, t.posY, t.posZ, 1.2);
                    SkillShapes.damage(c, t, dmg, SkillShapes.hit().lift(0.8).fire(4));
                }
                if (n == 0) {
                    FormMoves.refund(c, true);
                    return;
                }
                SkillMoves.snd(c, "minecraft:item.firecharge.use", 1.0f, 0.7f);
                break;
            }
        }
    }

    // ------------------------------------------------------------------ C

    private static void art(SkillCtx c, int f) {
        EntityPlayerMP p = c.p;
        double[] st = AS[f];
        float per = c.dmg(st[0], st[0] < 10.0);
        long now = c.now;
        switch (f) {
            case Forms.WOLF: {
                for (int i = 0; i < 2; ++i) {
                    EntityWolf w = new EntityWolf(c.w);
                    double a = Math.toRadians(p.rotationYaw + (i == 0 ? 60 : -60));
                    w.setPosition(p.posX - Math.sin(a) * 1.5, p.posY, p.posZ + Math.cos(a) * 1.5);
                    w.setTamed(true);
                    w.setOwnerId(p.getUniqueID());
                    w.setCustomNameTag("§7Spirit Wolf");
                    w.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(per);
                    w.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.4);
                    c.w.spawnEntity(w);
                    Forms.addPet(p, w, 0, now + 240L, per);
                    Fx.at(c.w, 8, 9, w.posX, w.posY + 0.4, w.posZ, 0.8);
                }
                SkillMoves.snd(c, "minecraft:entity.wolf.howl", 1.0f, 1.2f);
                break;
            }
            case Forms.SPIDER: {
                for (int i = 0; i < 6; ++i) {
                    EntityCaveSpider s = new EntityCaveSpider(c.w);
                    double a = Math.PI * 2.0 * i / 6.0;
                    s.setPosition(p.posX + Math.cos(a) * 1.2, p.posY, p.posZ + Math.sin(a) * 1.2);
                    s.setNoAI(true);
                    s.setSilent(true);
                    s.setEntityInvulnerable(true);
                    c.w.spawnEntity(s);
                    Forms.addPet(p, s, 1, now + 160L, per);
                }
                Fx.at(c.w, 17, 13, p.posX, p.posY, p.posZ, 1.5);
                SkillMoves.snd(c, "minecraft:entity.spider.ambient", 1.0f, 1.8f);
                break;
            }
            case Forms.GOLEM: {
                NBTTagCompound d = p.getEntityData();
                d.setLong("ua_fort_until", now + 80L);
                SkillMoves.effect(p, MobEffects.SLOWNESS, 80, 6);
                SkillMoves.effect(p, MobEffects.RESISTANCE, 80, 0);
                for (EntityLiving m : c.w.getEntitiesWithinAABB(EntityLiving.class, p.getEntityBoundingBox().grow(12.0))) {
                    if (SkillShapes.isTarget(m)) {
                        m.setAttackTarget(p);
                    }
                }
                double r = st[1] * c.size;
                SkillServer.repeat(0, 20, 4, k -> {
                    SkillShapes.area(c, p.posX, p.posY, p.posZ, r, per, SkillShapes.hit().push(0.5));
                    Fx.at(c.w, 16, 5, p.posX, p.posY, p.posZ, r);
                });
                SkillMoves.snd(c, "minecraft:block.anvil.land", 0.8f, 0.5f);
                break;
            }
            case Forms.STORM: {
                double r = st[1] * c.size;
                Fx.on(p, 19, 3, 1.4, 0.0, 120);
                SkillServer.repeat(0, 10, 12, k -> {
                    for (EntityLivingBase t : SkillShapes.around(c.w, p.posX, p.posY, p.posZ, r)) {
                        Fx.send(c.w, 15, 3, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, 1.0, 0.0, 6, -1);
                        SkillShapes.damage(c, t, per, SkillShapes.hit().noFx());
                    }
                    if (k % 3 == 0) {
                        SkillMoves.snd(c, "minecraft:entity.lightning.thunder", 0.4f, 1.6f);
                    }
                });
                break;
            }
            case Forms.BATS: {
                double r = st[1] * c.size;
                int n = 0;
                for (EntityLivingBase t : SkillShapes.around(c.w, p.posX, p.posY, p.posZ, r)) {
                    if (SkillShapes.damage(c, t, per, SkillShapes.hit())) {
                        ++n;
                        Fx.send(c.w, 4, 9, t.posX, t.posY + t.height * 0.6, t.posZ, p.posX, p.posY + 1.0, p.posZ, 0.3, 0.0, 8, -1);
                    }
                }
                if (n == 0) {
                    FormMoves.refund(c, true);
                    return;
                }
                p.heal(per * 0.25f * n);
                Fx.at(c.w, 18, 9, p.posX, p.posY + 1.0, p.posZ, 1.2);
                SkillMoves.snd(c, "minecraft:entity.bat.ambient", 1.2f, 0.6f);
                break;
            }
            case Forms.BLAZE: {
                double r = st[1] * c.size;
                Fx.on(p, 19, 1, 1.2, 0.0, 100);
                SkillServer.repeat(0, 10, 10, k -> {
                    List<EntityLivingBase> l = SkillShapes.around(c.w, p.posX, p.posY, p.posZ, r);
                    for (int i = 0; i < 3; ++i) {
                        EntityLivingBase t = l.isEmpty() ? null : l.get(i % l.size());
                        Vec3d dir = t == null ? p.getLookVec() : new Vec3d(t.posX - p.posX, t.posY + t.height * 0.5 - c.eyeY(), t.posZ - p.posZ);
                        EntitySkillBolt b = SkillMoves.bolt(c, "armory", 2, 0.35f, 0.9, dir.normalize().add(new Vec3d((i - 1) * 0.25, 0.15, 0.0)), per);
                        b.target = t;
                        b.homing = 0.3;
                        b.maxLife = 50;
                        b.onHit = (bb, tt) -> SkillShapes.damage(bb.ctx, tt, bb.damage, SkillShapes.hit().fire(3));
                        b.onEnd = (bb, at) -> {};
                    }
                    SkillMoves.snd(c, "minecraft:entity.blaze.shoot", 0.6f, 1.1f);
                });
                break;
            }
        }
    }
}
