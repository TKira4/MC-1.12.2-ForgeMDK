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
    /** The rank bonus folded into dmgMult; basic attacks take it back out. */
    public float rankMult = 1.0f;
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
    /** Set when the move found nothing to hit and refunded itself: no announcement, buffs or tutorial credit. */
    public boolean aborted;
    public int fusion = -1;
    /** Element index (Magic.ELEMENT) of a spell's main element, -1 for non-spells. */
    public int elId = -1;
    /** Id of the spell cast this hit belongs to; 0 for weapons. A cast never reacts with its own statuses. */
    public int castId;
    /** Set on effects spawned by an element branch, so they don't trigger branches again. */
    public boolean perkChild;
    /** Cast from a Spell Scroll: power frozen by the writer, no mastery XP. */
    public boolean scroll;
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

    /**
     * Damage of a weapon's basic attack (bolt, throw, crossbow bolt, gun shot): the level bonus grows
     * with the base instead of a flat add per hit, and the skill rank bonus does not apply.
     */
    public void refreshAim() {
        this.look = this.p.getLookVec();
        double l = Math.sqrt(this.look.x * this.look.x + this.look.z * this.look.z);
        this.lx = l < 1.0E-4 ? 0.0 : this.look.x / l;
        this.lz = l < 1.0E-4 ? 1.0 : this.look.z / l;
        this.now = this.p.world.getTotalWorldTime();
    }

    /** A copy for an effect spawned by an element branch: same damage, never triggers branches again. */
    public SkillCtx child() {
        SkillCtx c = new SkillCtx(this.p, this.in, this.slot);
        c.name = this.name;
        c.element = this.element;
        c.el = this.el;
        c.status = this.status;
        c.magic = this.magic;
        c.level = this.level;
        c.lvlK = this.lvlK;
        c.tierDmg = this.tierDmg;
        c.dmgMult = this.dmgMult;
        c.rankMult = this.rankMult;
        c.size = this.size;
        c.speed = this.speed;
        c.fusion = this.fusion;
        c.elId = this.elId;
        c.castId = this.castId;
        c.perkChild = true;
        return c;
    }

    public float basic(double base) {
        return (float)(base * (1.0 + (double)(this.lvlK * (float)this.level) * 0.3 / 6.0) * (double)this.tierDmg * (double)this.dmgMult / (double)this.rankMult);
    }

    /** Multiplier of a basic attack's level bonus and damage bonuses, without tier (bows keep their own tier). */
    public float basicMult() {
        return (float)((1.0 + (double)(this.lvlK * (float)this.level) * 0.3 / 6.0) * (double)this.dmgMult / (double)this.rankMult);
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

