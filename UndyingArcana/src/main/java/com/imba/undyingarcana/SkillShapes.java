/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.DamageMeter;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.HitStop;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillStatus;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class SkillShapes {
    private SkillShapes() {
    }

    public static Hit hit() {
        return new Hit();
    }

    public static boolean isTarget(Entity e) {
        return e instanceof EntityLivingBase && !e.isDead && ((EntityLivingBase)e).getHealth() > 0.0f && SkillShapes.isFoe(e);
    }

    /** isTarget without the alive check, for death events: the victim's health is already 0 there. */
    public static boolean isFoe(Entity e) {
        if (!(e instanceof EntityLivingBase)) {
            return false;
        }
        if (e instanceof EntityPlayer || e instanceof EntityArmorStand || e.getTags().contains("za_caravan") || e.getTags().contains(Forms.PET)) {
            return false;
        }
        if (e instanceof AbstractHorse && ((AbstractHorse)e).isTame()) {
            return false;
        }
        for (Entity r : e.getPassengers()) {
            if (!(r instanceof EntityPlayer)) continue;
            return false;
        }
        return !(e instanceof EntityTameable) || !((EntityTameable)e).isTamed();
    }

    public static List<EntityLivingBase> around(World w, double x, double y, double z, double r) {
        return SkillShapes.around(w, x, y, z, r, 2.5, 4.0);
    }

    public static List<EntityLivingBase> around(World w, double x, double y, double z, double r, double down, double up) {
        ArrayList<EntityLivingBase> out = new ArrayList<EntityLivingBase>();
        AxisAlignedBB box = new AxisAlignedBB(x - r - 1.0, y - down, z - r - 1.0, x + r + 1.0, y + up, z + r + 1.0);
        for (Entity e : w.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            double dz;
            double dx;
            if (!SkillShapes.isTarget(e) || !(Math.sqrt((dx = e.posX - x) * dx + (dz = e.posZ - z) * dz) <= r + (double)e.width * 0.5 + 0.3)) continue;
            out.add((EntityLivingBase)e);
        }
        return out;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static boolean damage(SkillCtx c, EntityLivingBase t, float dmg, Hit h) {
        double dz;
        double dx;
        double d;
        Vec3d o;
        boolean ok;
        if (t.isDead || dmg <= 0.0f) {
            return false;
        }
        float amount = dmg * SkillStatus.damageMult(c, t);
        DamageSource src = c.projectile ? new EntityDamageSourceIndirect("arrow", c.direct != null ? c.direct : c.p, c.p).setProjectile() : (c.magic ? DamageSource.causeIndirectMagicDamage((Entity)c.p, (Entity)c.p) : DamageSource.causePlayerDamage((EntityPlayer)c.p));
        t.hurtResistantTime = 0;
        DamageMeter.current = c.name;
        SkillCtx prevHit = SpellHit.current;
        SpellHit.current = c;
        float hpBefore = t.getHealth();
        try {
            ok = t.attackEntityFrom(src, amount);
        }
        finally {
            DamageMeter.current = null;
            SpellHit.current = prevHit;
        }
        if (!ok) {
            return false;
        }
        ElementMastery.onDamage(c, t, hpBefore - Math.max(0.0f, t.getHealth()));
        Adaptation.record(c, t, hpBefore - Math.max(0.0f, t.getHealth()));
        ++c.hits;
        Vec3d vec3d = o = h.from != null ? h.from : new Vec3d(c.p.posX, c.p.posY, c.p.posZ);
        if (h.lift > 0.0) {
            t.motionY = h.lift;
            t.velocityChanged = true;
        }
        if (h.push != 0.0 && (d = Math.sqrt((dx = t.posX - o.x) * dx + (dz = t.posZ - o.z) * dz)) > 0.01) {
            t.motionX = dx / d * h.push;
            t.motionZ = dz / d * h.push;
            t.velocityChanged = true;
        }
        if (h.fire > 0) {
            t.setFire(h.fire);
        }
        int nowTick = (int)c.w.getTotalWorldTime();
        if (h.lift > 0.0 || h.stagger) {
            SkillShapes.mark(t, "za_by_", c.p.getName(), false);
        }
        if (h.lift > 0.0) {
            SkillShapes.mark(t, "za_air_", String.valueOf(nowTick + 60), true);
        }
        if (h.stagger) {
            SkillShapes.mark(t, "za_stg_", String.valueOf(nowTick + 100), true);
        }
        double heavy = Math.max(0.0f, Math.min(1.0f, amount / Math.max(1.0f, t.getMaxHealth()) * 3.0f));
        if (!h.noFx) {
            double hdx = t.posX - o.x;
            double hdy = t.posY + (double)t.height * 0.6 - (o.y + 1.0);
            double hdz = t.posZ - o.z;
            double hl = Math.sqrt(hdx * hdx + hdy * hdy + hdz * hdz);
            if (hl < 0.001) {
                hdx = 0.0;
                hdy = 1.0;
                hdz = 0.0;
                hl = 1.0;
            }
            Fx.send(c.w, 10, c.el, t.posX, t.posY + (double)t.height * 0.6, t.posZ, hdx / hl, hdy / hl * 0.5 + 0.15, hdz / hl, 0.8 + 0.7 * heavy, heavy, 4, -1);
        }
        SkillStatus.afterHit(c, t, amount, h.noStatus);
        HitStop.onHit(c, t, heavy);
        return true;
    }

    public static void mark(Entity e, String prefix, String value, boolean unused) {
        ArrayList<String> old = new ArrayList<String>();
        for (String tg : e.getTags()) {
            if (!tg.startsWith(prefix)) continue;
            old.add(tg);
        }
        for (String tg : old) {
            e.removeTag(tg);
        }
        e.addTag(prefix + value);
    }

    public static boolean checkMark(Entity e, String prefix, long now, boolean consume) {
        boolean ok;
        String found = null;
        for (String tg : e.getTags()) {
            if (!tg.startsWith(prefix)) continue;
            found = tg;
            break;
        }
        if (found == null) {
            return false;
        }
        long until = 0L;
        try {
            until = Long.parseLong(found.substring(prefix.length()));
        }
        catch (NumberFormatException ignored) {
            until = Long.MAX_VALUE;
        }
        boolean bl = ok = now <= until;
        if (consume || !ok) {
            e.removeTag(found);
        }
        return ok;
    }

    public static int area(SkillCtx c, double x, double y, double z, double r, float dmg, Hit h) {
        int n = 0;
        for (EntityLivingBase t : SkillShapes.around(c.w, x, y, z, r)) {
            if (!SkillShapes.damage(c, t, dmg, h)) continue;
            ++n;
        }
        return n;
    }

    public static int areaOnce(SkillCtx c, double x, double y, double z, double r, float dmg, Hit h, Set<Integer> once) {
        int n = 0;
        for (EntityLivingBase t : SkillShapes.around(c.w, x, y, z, r)) {
            if (!once.add(t.getEntityId()) || !SkillShapes.damage(c, t, dmg, h)) continue;
            ++n;
        }
        return n;
    }

    public static int cone(SkillCtx c, double r, double halfAngle, float dmg, Hit h) {
        int n = 0;
        double cos = Math.cos(halfAngle);
        for (EntityLivingBase t : SkillShapes.around(c.w, c.p.posX, c.p.posY, c.p.posZ, r)) {
            double dx = t.posX - c.p.posX;
            double dz = t.posZ - c.p.posZ;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (!(d < 1.2) && !((dx * c.lx + dz * c.lz) / d >= cos) || !SkillShapes.damage(c, t, dmg, h)) continue;
            ++n;
        }
        return n;
    }

    public static List<EntityLivingBase> coneTargets(SkillCtx c, double r, double halfAngle) {
        ArrayList<EntityLivingBase> out = new ArrayList<EntityLivingBase>();
        double cos = Math.cos(halfAngle);
        for (EntityLivingBase t : SkillShapes.around(c.w, c.p.posX, c.p.posY, c.p.posZ, r)) {
            double dx = t.posX - c.p.posX;
            double dz = t.posZ - c.p.posZ;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (!(d < 1.2) && !((dx * c.lx + dz * c.lz) / d >= cos)) continue;
            out.add(t);
        }
        return out;
    }

    public static List<EntityLivingBase> lineTargets(World w, Vec3d from, Vec3d dir, double len, double width) {
        ArrayList<EntityLivingBase> out = new ArrayList<EntityLivingBase>();
        Vec3d to = from.add(dir.scale(len));
        AxisAlignedBB box = new AxisAlignedBB(from.x, from.y, from.z, to.x, to.y, to.z).grow(width + 1.5);
        for (Entity e : w.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
            Vec3d rel;
            double t;
            Vec3d near;
            Vec3d c;
            double d;
            if (!SkillShapes.isTarget(e) || !((d = (c = new Vec3d(e.posX, e.posY + (double)e.height * 0.5, e.posZ)).distanceTo(near = from.add(dir.scale(t = Math.max(0.0, Math.min(len, (rel = c.subtract(from)).dotProduct(dir))))))) <= width + (double)e.width * 0.5 + (double)e.height * 0.25)) continue;
            out.add((EntityLivingBase)e);
        }
        return out;
    }

    public static int line(SkillCtx c, Vec3d from, Vec3d dir, double len, double width, float dmg, Hit h, Set<Integer> once) {
        int n = 0;
        for (EntityLivingBase t : SkillShapes.lineTargets(c.w, from, dir, len, width)) {
            if (once != null && !once.add(t.getEntityId()) || !SkillShapes.damage(c, t, dmg, h)) continue;
            ++n;
        }
        return n;
    }

    public static Set<Integer> set() {
        return new HashSet<Integer>();
    }

    public static Vec3d aim(EntityPlayer p, double range) {
        Vec3d dir;
        Vec3d end;
        Vec3d eye = new Vec3d(p.posX, p.posY + (double)p.getEyeHeight(), p.posZ);
        RayTraceResult r = p.world.rayTraceBlocks(eye, end = eye.add((dir = p.getLookVec()).scale(range)), false, true, false);
        double best = r != null ? r.hitVec.distanceTo(eye) : range;
        Vec3d hit = r != null ? r.hitVec : end;
        for (EntityLivingBase t : SkillShapes.lineTargets(p.world, eye, dir, best, 0.6)) {
            double d = new Vec3d(t.posX, t.posY, t.posZ).distanceTo(eye);
            if (!(d < best)) continue;
            best = d;
            hit = new Vec3d(t.posX, t.posY, t.posZ);
        }
        return hit;
    }

    public static double ground(World w, double x, double y, double z) {
        BlockPos.MutableBlockPos bp = new BlockPos.MutableBlockPos((int)Math.floor(x), (int)Math.floor(y + 0.5), (int)Math.floor(z));
        for (int i = 0; i < 12; ++i) {
            IBlockState below = w.getBlockState(bp.down());
            if (below.getMaterial().blocksMovement()) {
                return bp.getY();
            }
            bp.setY(bp.getY() - 1);
        }
        return y;
    }

    private static boolean passable(World w, double x, double y, double z) {
        IBlockState s = w.getBlockState(new BlockPos(x, y, z));
        return !s.getMaterial().blocksMovement() || s.getMaterial() == Material.PLANTS;
    }

    public static double freeDistance(EntityPlayer p, double dx, double dz, double dist) {
        double z;
        double x;
        double go = 0.0;
        for (double s = 0.5; s <= dist && SkillShapes.passable(p.world, x = p.posX + dx * s, p.posY + 0.1, z = p.posZ + dz * s) && SkillShapes.passable(p.world, x, p.posY + 1.1, z); s += 0.5) {
            go = s;
        }
        return go;
    }

    public static double blink(EntityPlayerMP p, double dx, double dz, double dist) {
        double go = SkillShapes.freeDistance(p, dx, dz, dist);
        if (go >= 0.5) {
            p.connection.setPlayerLocation(p.posX + dx * go, p.posY, p.posZ + dz * go, p.rotationYaw, p.rotationPitch);
        }
        return go;
    }

    public static boolean safeTeleport(EntityPlayerMP p, double tx, double ty, double tz, float yaw, float pitch) {
        double[] ys;
        if (p.isDead) {
            return false;
        }
        World w = p.world;
        for (double y : ys = new double[]{ty, ty + 1.0}) {
            BlockPos below;
            if (y < 1.0 || !SkillShapes.passable(w, tx, y + 0.1, tz) || !SkillShapes.passable(w, tx, y + 1.1, tz) || w.getBlockState(below = new BlockPos(tx, y - 0.5, tz)).getMaterial() == Material.LAVA) continue;
            boolean floor = false;
            for (int d = 1; d <= 5; ++d) {
                IBlockState bs = w.getBlockState(new BlockPos(tx, y - (double)d, tz));
                if (bs.getMaterial() == Material.LAVA) {
                    floor = false;
                    break;
                }
                if (!bs.getMaterial().blocksMovement()) continue;
                floor = true;
                break;
            }
            if (!floor && !p.capabilities.allowFlying) continue;
            p.connection.setPlayerLocation(tx, y, tz, yaw, pitch);
            p.fallDistance = 0.0f;
            return true;
        }
        return false;
    }

    public static void launch(EntityPlayerMP p, double vx, double vy, double vz) {
        p.motionX = vx;
        p.motionY = vy;
        p.motionZ = vz;
        p.velocityChanged = true;
    }

    public static double dashSpeed(EntityPlayer p, double dist) {
        return p.onGround ? dist / 2.3 : dist / 7.0;
    }

    public static void pull(Entity t, double x, double z, double strength) {
        double dx = x - t.posX;
        double dz = z - t.posZ;
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d > 0.6) {
            t.motionX = dx / d * strength;
            t.motionZ = dz / d * strength;
            t.motionY = Math.max(t.motionY, 0.1);
            t.velocityChanged = true;
        }
    }

    public static final class Hit {
        public double lift;
        public double push;
        public int fire;
        public boolean stagger;
        public boolean noStatus;
        public boolean noFx;
        public Vec3d from;

        public Hit lift(double v) {
            this.lift = v;
            return this;
        }

        public Hit push(double v) {
            this.push = v;
            return this;
        }

        public Hit fire(int s) {
            this.fire = s;
            return this;
        }

        public Hit stagger() {
            this.stagger = true;
            return this;
        }

        public Hit noStatus() {
            this.noStatus = true;
            return this;
        }

        public Hit noFx() {
            this.noFx = true;
            return this;
        }

        public Hit from(Vec3d v) {
            this.from = v;
            return this;
        }
    }
}

