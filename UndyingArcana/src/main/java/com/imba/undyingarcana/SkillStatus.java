/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.DamageMeter;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.Pierce;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;

public final class SkillStatus {
    private static boolean chaining;
    public static final int DUR = 200;

    private SkillStatus() {
    }

    public static void applyElement(EntityPlayerMP p, EntityLivingBase t, int magicEl, float dmg) {
        if (p == null || t == null || magicEl < 0 || magicEl >= Magic.ELEMENT.length || t.isDead) {
            return;
        }
        SkillCtx c = new SkillCtx(p, new SkillCatalog.Info("undyingarcana:catalyst", "m_orb", "iron", ""), 0);
        c.name = Magic.ELEMENT_NAME[magicEl] + " Imbue";
        c.element = Magic.ELEMENT[magicEl];
        c.status = Magic.ELEMENT[magicEl];
        c.el = Magic.ELEMENT_FX[magicEl];
        c.magic = true;
        SkillStatus.afterHit(c, t, Math.max(4.0f, dmg), false);
    }

    private static boolean charred(NBTTagCompound nd, EntityLivingBase t, long now) {
        return nd.getLong("za_st_char") > now || t.isBurning();
    }

    static boolean wet(EntityLivingBase t) {
        return t.isWet();
    }

    static NBTTagCompound d(EntityLivingBase t) {
        return t.getEntityData();
    }

    private static boolean has(EntityLivingBase t, String key, long now) {
        return SkillStatus.d(t).getLong(key) > now;
    }

    public static boolean is(EntityLivingBase t, int which) {
        long now = t.world.getTotalWorldTime();
        NBTTagCompound nd = SkillStatus.d(t);
        switch (which) {
            case 0: {
                return SkillStatus.charred(nd, t, now);
            }
            case 1: {
                return nd.getLong("za_st_chillT") > now && nd.getInteger("za_st_chill") > 0;
            }
            case 2: {
                return nd.getLong("za_st_frozen") > now;
            }
            case 3: {
                return nd.getLong("za_st_shock") > now;
            }
            case 4: {
                return SkillStatus.wet(t);
            }
            case 5: {
                return nd.getLong("za_st_drain") > now;
            }
            case 6: {
                return nd.getLong("za_st_stagger") > now;
            }
            case 7: {
                return nd.getLong("za_st_expose") > now;
            }
            case 8: {
                return nd.getLong("za_st_radiant") > now;
            }
        }
        return t.isPotionActive(MobEffects.POISON);
    }

    public static float damageMult(SkillCtx c, EntityLivingBase t) {
        float m = 1.0f;
        long now = c.w.getTotalWorldTime();
        if (SkillStatus.has(t, "za_st_char", now)) {
            m *= 1.15f;
        }
        if (SkillStatus.has(t, "za_st_frozen", now)) {
            m *= 1.15f;
        } else if (SkillStatus.has(t, "za_st_chillT", now)) {
            m *= 1.0f + 0.05f * ElementPerks.chillScale(c) * (float)Math.min(2, SkillStatus.d(t).getInteger("za_st_chill"));
        }
        if (SkillStatus.has(t, "za_st_shock", now)) {
            m *= 1.1f;
        }
        if (SkillStatus.has(t, "za_st_drain", now)) {
            m *= 1.1f;
        }
        if (SkillStatus.has(t, "za_st_stagger", now)) {
            m *= 1.15f;
        }
        if (SkillStatus.has(t, "za_st_expose", now)) {
            m *= 1.1f;
        }
        if (SkillStatus.has(t, "za_st_radiant", now)) {
            m *= 1.1f;
        }
        if (SkillStatus.has(t, "za_st_frozen", now) && ("lightning".equals(c.status) || "earth".equals(c.status) || c.slot == 1 && c.status.isEmpty())) {
            m *= ElementPerks.shatterMult(c);
            SkillStatus.d(t).setLong("za_st_frozen", 0L);
            ElementPerks.onShatter(c, t);
            t.removePotionEffect(MobEffects.SLOWNESS);
            Fx.at(c.w, Fx.v(3, 1), 2, t.posX, t.posY + (double)t.height * 0.5, t.posZ, 2.5);
            Fx.sound(t, "minecraft:block.glass.break", 1.2f, 0.7f);
            SkillStatus.banner(c, "\u00a7bShatter!");
        }
        return m;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void afterHit(SkillCtx c, EntityLivingBase t, float amount, boolean noStatus) {
        long now = c.w.getTotalWorldTime();
        NBTTagCompound nd = SkillStatus.d(t);
        if (c.magic) {
            Pierce.addHex(t, now, 1);
        } else {
            Pierce.addSunder(t, now, "steel".equals(c.element) ? 2 : 1);
        }
        if (nd.getLong("za_st_drain") > now) {
            c.p.heal(amount * 0.2f);
        }
        if (nd.getLong("za_st_shock") > now && !chaining) {
            nd.setLong("za_st_shock", 0L);
            chaining = true;
            try {
                int arcs = 0;
                for (EntityLivingBase o : SkillShapes.around(c.w, t.posX, t.posY, t.posZ, 6.0)) {
                    if (o == t || arcs >= ElementPerks.arcCap(c)) continue;
                    ++arcs;
                    Fx.send(c.w, 15, 3, t.posX, t.posY + (double)t.height * 0.6, t.posZ, o.posX, o.posY + (double)o.height * 0.6, o.posZ, 0.8, 0.0, 4, -1);
                    SkillShapes.damage(c, o, amount * ElementPerks.arcMult(c), SkillShapes.hit().noStatus().noFx());
                }
                if (arcs > 0) {
                    Fx.sound(t, "minecraft:entity.lightning.impact", 0.5f, 1.8f);
                }
            }
            finally {
                chaining = false;
            }
        }
        if (noStatus) {
            return;
        }
        SkillStatus.addStatus(c, t, amount);
    }

    public static void addStatus(SkillCtx c, EntityLivingBase t, float amount) {
        if (c.status.isEmpty() || t.isDead) {
            return;
        }
        long now = c.w.getTotalWorldTime();
        NBTTagCompound nd = SkillStatus.d(t);
        boolean react = c.castId == 0 || nd.getInteger("za_st_src") != c.castId;
        nd.setInteger("za_st_src", c.castId);
        switch (c.status) {
            case "fire": {
                if (react && (nd.getLong("za_st_frozen") > now || nd.getInteger("za_st_chill") > 0 && nd.getLong("za_st_chillT") > now || SkillStatus.wet(t))) {
                    SkillStatus.steam(c, t, amount);
                    break;
                }
                nd.setLong("za_st_char", now + 200L);
                t.setFire(3);
                break;
            }
            case "ice": {
                if (react && SkillStatus.charred(nd, t, now)) {
                    SkillStatus.steam(c, t, amount);
                    break;
                }
                int stacks = nd.getLong("za_st_chillT") > now ? nd.getInteger("za_st_chill") : 0;
                if ((stacks += SkillStatus.wet(t) ? 3 : 1) >= 3) {
                    nd.setInteger("za_st_chill", 0);
                    int fz = ElementPerks.freezeTicks(c);
                    nd.setLong("za_st_frozen", now + (long)fz);
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, fz, 6, false, false));
                    t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, fz, 1, false, false));
                    ElementPerks.onFreeze(c, t);
                    Fx.send(c.w, Fx.v(6, 4), 2, t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, (double)t.height + 0.4, (double)t.width + 0.4, 10, -1);
                    Fx.sound(t, "minecraft:block.glass.place", 1.0f, 0.6f);
                    break;
                }
                nd.setInteger("za_st_chill", stacks);
                nd.setLong("za_st_chillT", now + 200L);
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, stacks - 1, false, false));
                break;
            }
            case "lightning": {
                if (react && (SkillStatus.charred(nd, t, now) || SkillStatus.wet(t))) {
                    SkillStatus.overload(c, t, amount);
                    break;
                }
                nd.setLong("za_st_shock", now + 200L);
                break;
            }
            case "necromancy": {
                nd.setLong("za_st_drain", now + 200L);
                t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, 0, false, false));
                break;
            }
            case "earth": {
                SkillShapes.mark(t, "za_stg_", String.valueOf(now + 200L), true);
                nd.setLong("za_st_stagger", now + 200L);
                break;
            }
            case "poison": {
                if (react && SkillStatus.charred(nd, t, now)) {
                    SkillStatus.toxicBurst(c, t, amount);
                    break;
                }
                t.addPotionEffect(new PotionEffect(MobEffects.POISON, 80, ElementPerks.poisonAmp(c, t), false, false));
                break;
            }
            case "wind": {
                if (react && SkillStatus.charred(nd, t, now)) {
                    SkillStatus.firestorm(c, t, amount);
                    break;
                }
                if (react && t.isPotionActive(MobEffects.POISON)) {
                    SkillStatus.miasma(c, t);
                    break;
                }
                t.motionY = Math.max(t.motionY, 0.35);
                t.velocityChanged = true;
                break;
            }
            case "shadow": {
                if (react && nd.getLong("za_st_radiant") > now) {
                    SkillStatus.eclipse(c, t, amount);
                    break;
                }
                t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 0, false, false));
                nd.setLong("za_st_expose", now + 200L);
                break;
            }
            case "sorcery": 
            case "magic": {
                t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 0, false, false));
                nd.setLong("za_st_expose", now + 200L);
                break;
            }
            case "holy": {
                if (react && nd.getLong("za_st_expose") > now) {
                    SkillStatus.eclipse(c, t, amount);
                    break;
                }
                nd.setLong("za_st_radiant", now + 200L);
                if (!t.isEntityUndead()) break;
                t.setFire(2);
                break;
            }
            case "healing": {
                if (!t.isEntityUndead()) break;
                t.setFire(2);
                break;
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void steam(SkillCtx c, EntityLivingBase t, float amount) {
        t.extinguish();
        NBTTagCompound nd = SkillStatus.d(t);
        nd.setLong("za_st_char", 0L);
        nd.setLong("za_st_frozen", 0L);
        nd.setInteger("za_st_chill", 0);
        Fx.at(c.w, Fx.v(5, 1), 11, t.posX, t.posY + 0.5, t.posZ, 3.0);
        Fx.sound(t, "minecraft:block.fire.extinguish", 1.2f, 0.7f);
        Fx.sound(t, "minecraft:entity.generic.explode", 0.6f, 1.4f);
        float boom = amount * 0.5f + 4.0f;
        String prev = DamageMeter.current;
        DamageMeter.current = c.name;
        chaining = true;
        try {
            List<EntityLivingBase> list = SkillShapes.around(c.w, t.posX, t.posY, t.posZ, 3.0);
            for (EntityLivingBase o : list) {
                o.hurtResistantTime = 0;
                o.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)c.p, (Entity)c.p), boom);
                o.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 60, 0, false, false));
                o.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1, false, false));
            }
        }
        finally {
            chaining = false;
            DamageMeter.current = prev;
        }
        SkillStatus.banner(c, "\u00a7fSteam Burst!");
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void overload(SkillCtx c, EntityLivingBase t, float amount) {
        SkillStatus.d(t).setLong("za_st_char", 0L);
        Fx.at(c.w, Fx.v(5, 4), 3, t.posX, t.posY + 0.5, t.posZ, 3.0);
        Fx.sound(t, "minecraft:entity.lightning.impact", 1.0f, 1.0f);
        Fx.sound(t, "minecraft:entity.generic.explode", 0.8f, 1.1f);
        float boom = amount * 0.6f + 4.0f;
        String prev = DamageMeter.current;
        DamageMeter.current = c.name;
        chaining = true;
        try {
            for (EntityLivingBase o : SkillShapes.around(c.w, t.posX, t.posY, t.posZ, 3.0)) {
                o.hurtResistantTime = 0;
                o.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)c.p, (Entity)c.p), boom);
                double dx = o.posX - t.posX;
                double dz = o.posZ - t.posZ;
                double dd = Math.max(0.3, Math.sqrt(dx * dx + dz * dz));
                o.motionX = dx / dd * 0.9;
                o.motionZ = dz / dd * 0.9;
                o.motionY = 0.35;
                o.velocityChanged = true;
            }
        }
        finally {
            chaining = false;
            DamageMeter.current = prev;
        }
        ElementPerks.onOverload(c, t, boom);
        ElementalWorld.pulseWorld(c, new Vec3d(t.posX, t.posY, t.posZ), 3.0, ElementalWorld.LIGHTNING);
        SkillStatus.banner(c, "\u00a7eOverload!");
    }

    private static void firestorm(SkillCtx c, EntityLivingBase t, float amount) {
        SkillStatus.d(t).setLong("za_st_char", 0L);
        Fx.at(c.w, 7, 1, t.posX, t.posY, t.posZ, 3.5);
        Fx.sound(t, "minecraft:item.firecharge.use", 1.0f, 0.6f);
        ElementalWorld.pulseWorld(c, new Vec3d(t.posX, t.posY, t.posZ), 3.5, ElementalWorld.FIRE);
        SkillStatus.burst(c, t, 4.0, amount * 0.5f + 3.0f, o -> {
            o.setFire(5);
            SkillStatus.d(o).setLong("za_st_char", c.w.getTotalWorldTime() + 100L);
        });
        SkillStatus.banner(c, "\u00a76Firestorm!");
    }

    private static void miasma(SkillCtx c, EntityLivingBase t) {
        Fx.at(c.w, 13, 13, t.posX, t.posY, t.posZ, 3.5);
        SkillStatus.burst(c, t, 4.5, 2.0f, o -> o.addPotionEffect(new PotionEffect(MobEffects.POISON, 120, 1, false, false)));
        SkillStatus.banner(c, "\u00a72Miasma!");
    }

    private static void toxicBurst(SkillCtx c, EntityLivingBase t, float amount) {
        SkillStatus.d(t).setLong("za_st_char", 0L);
        Fx.at(c.w, 5, 13, t.posX, t.posY + 0.5, t.posZ, 3.0);
        Fx.sound(t, "minecraft:entity.generic.explode", 0.7f, 1.6f);
        SkillStatus.burst(c, t, 3.5, (amount * 0.6f + 4.0f) * ElementPerks.toxicMult(c), o -> o.addPotionEffect(new PotionEffect(MobEffects.POISON, 100, 2, false, false)));
        SkillStatus.banner(c, "\u00a7aToxic Burst!");
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void eclipse(SkillCtx c, EntityLivingBase t, float amount) {
        SkillStatus.d(t).setLong("za_st_expose", 0L);
        SkillStatus.d(t).setLong("za_st_radiant", 0L);
        Fx.at(c.w, 36, 10, t.posX, t.posY + (double)t.height * 0.5, t.posZ, 2.0);
        Fx.at(c.w, Fx.v(23, 4), 12, t.posX, t.posY + (double)t.height * 0.5, t.posZ, 2.5);
        Fx.sound(t, "minecraft:block.end_portal.spawn", 0.5f, 1.8f);
        String prev = DamageMeter.current;
        DamageMeter.current = c.name;
        chaining = true;
        try {
            t.hurtResistantTime = 0;
            t.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)c.p, (Entity)c.p).setDamageBypassesArmor(), amount + 6.0f);
        }
        finally {
            chaining = false;
            DamageMeter.current = prev;
        }
        SkillStatus.banner(c, "\u00a75Eclipse!");
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void burst(SkillCtx c, EntityLivingBase t, double r, float dmg, Consumer<EntityLivingBase> extra) {
        String prev = DamageMeter.current;
        DamageMeter.current = c.name;
        chaining = true;
        try {
            for (EntityLivingBase o : SkillShapes.around(c.w, t.posX, t.posY, t.posZ, r)) {
                o.hurtResistantTime = 0;
                o.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)c.p, (Entity)c.p), dmg);
                extra.accept(o);
            }
        }
        finally {
            chaining = false;
            DamageMeter.current = prev;
        }
    }

    private static void banner(SkillCtx c, String s) {
        c.p.sendStatusMessage(new TextComponentString(s), true);
        SkillServer.score(c.p, "za_wa_combo", 1);
        SpellSounds.reaction(c.w, c.p.posX, c.p.posY + 1.0, c.p.posZ, 1.0f);
    }
}

