/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.SkillCatalog;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class SkillCtx {
    public final EntityPlayerMP p;
    public final World w;
    public final SkillCatalog.Info in;
    public final int slot;
    public String name = "";
    public String element = "steel";
    public int el = 0;
    public String status = "";
    public boolean imbued;
    public boolean freeCast;
    public boolean magic;
    public boolean projectile;
    public Entity direct;
    public int level = 1;
    public float lvlK = 0.2f;
    public float tierDmg = 1.0f;
    public float dmgMult = 1.0f;
    public float size = 1.0f;
    public float speed = 1.0f;
    public int tier = 1;
    public int rr;
    public int er;
    public String path = "";
    public String build = "";
    public String legend = "";
    public double lx;
    public double lz;
    public Vec3d look;
    public int hits;
    public int punch;
    public boolean flame;
    public boolean breaker;
    public int fusion = -1;
    public long lastDing;
    public long now;

    public SkillCtx(EntityPlayerMP p, SkillCatalog.Info in, int slot) {
        this.p = p;
        this.w = p.world;
        this.in = in;
        this.slot = slot;
        this.look = p.getLookVec();
        double l = Math.sqrt(this.look.x * this.look.x + this.look.z * this.look.z);
        this.lx = l < 1.0E-4 ? 0.0 : this.look.x / l;
        this.lz = l < 1.0E-4 ? 1.0 : this.look.z / l;
        this.legend = in.legend;
        this.now = p.world.getTotalWorldTime();
    }

    public float dmg(double base, boolean perHit) {
        double lv = (double)(this.lvlK * (float)this.level) * (perHit ? 0.3 : 1.0);
        return (float)((base + lv) * (double)this.tierDmg * (double)this.dmgMult);
    }

    public double chestY() {
        return this.p.posY + 1.1;
    }

    public double eyeY() {
        return this.p.posY + (double)this.p.getEyeHeight();
    }

    public double fx(double d) {
        return this.p.posX + this.lx * d;
    }

    public double fz(double d) {
        return this.p.posZ + this.lz * d;
    }
}

