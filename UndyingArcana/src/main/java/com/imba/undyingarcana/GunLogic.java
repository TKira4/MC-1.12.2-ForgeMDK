/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntitySkillBolt;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.ItemGun;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillMoves;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.ZombieDirector;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.Vec3d;

public final class GunLogic {
    private GunLogic() {
    }

    public static int magSize(String t) {
        switch (t) {
            case "shotgun": {
                return 4;
            }
            case "rifle": {
                return 5;
            }
            case "cannon": {
                return 1;
            }
        }
        return 8;
    }

    /** Gun tier 0-3 (Iron..Soulforged), kept in the gun's NBT. */
    public static int tier(ItemStack st) {
        return st.hasTagCompound() ? Math.max(0, Math.min(3, st.getTagCompound().getInteger("ua_tier"))) : 0;
    }

    /** Magazine of this gun: +1 per tier (+2 for Mythic Nova Cannon), +50% with the magazine talents. */
    public static int magSize(ItemStack st, String t) {
        int base = GunLogic.magSize(t);
        int mythicBonus = (st.getItem() instanceof ItemGun && "mythic_nova_cannon".equals(((ItemGun) st.getItem()).legend)) ? 2 : 0;
        return base + mythicBonus + GunLogic.tier(st) + Math.round((float)base * WeaponLevel.talent(st, WeaponLevel.T_MAG));
    }

    public static int interval(String t) {
        switch (t) {
            case "shotgun": {
                return 16;
            }
            case "rifle": {
                return 22;
            }
            case "cannon": {
                return 30;
            }
        }
        return 6;
    }

    public static int reloadTicks(String t) {
        switch (t) {
            case "shotgun": {
                return 44;
            }
            case "rifle": {
                return 40;
            }
            case "cannon": {
                return 40;
            }
        }
        return 30;
    }

    public static int needLevel(String t) {
        switch (t) {
            case "shotgun": {
                return 10;
            }
            case "rifle": {
                return 16;
            }
            case "cannon": {
                return 24;
            }
        }
        return 4;
    }

    public static double baseDamage(String t) {
        switch (t) {
            case "shotgun": {
                return 2.5;
            }
            case "rifle": {
                return 13.0;
            }
            case "cannon": {
                return 18.0;
            }
        }
        return 5.0;
    }

    public static Item ammoItem(String t) {
        switch (t) {
            case "shotgun": {
                return ModItems.AMMO_SHELL;
            }
            case "cannon": {
                return ModItems.AMMO_BALL;
            }
        }
        return ModItems.AMMO_BULLET;
    }

    public static String ammoName(String t) {
        switch (t) {
            case "shotgun": {
                return "Shotgun Shells";
            }
            case "cannon": {
                return "Cannonballs";
            }
        }
        return "Bullets";
    }

    private static NBTTagCompound tag(ItemStack st) {
        if (!st.hasTagCompound()) {
            st.setTagCompound(new NBTTagCompound());
        }
        return st.getTagCompound();
    }

    public static int mag(ItemStack st) {
        return st.hasTagCompound() ? st.getTagCompound().getInteger("Mag") : 0;
    }

    public static long reloadLeft(EntityPlayer p, ItemStack st) {
        if (!st.hasTagCompound()) {
            return 0L;
        }
        return Math.max(0L, st.getTagCompound().getLong("Reload") - p.world.getTotalWorldTime());
    }

    public static int reserve(EntityPlayer p, String type) {
        Item a = GunLogic.ammoItem(type);
        int n = 0;
        for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (s.isEmpty() || s.getItem() != a) continue;
            n += s.getCount();
        }
        return n;
    }

    private static int take(EntityPlayer p, String type, int want) {
        if (p.capabilities.isCreativeMode) {
            return want;
        }
        Item a = GunLogic.ammoItem(type);
        int got = 0;
        for (int i = 0; i < p.inventory.getSizeInventory() && got < want; ++i) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (s.isEmpty() || s.getItem() != a) continue;
            int k = Math.min(want - got, s.getCount());
            s.shrink(k);
            got += k;
        }
        int saved = RelicFx.ammoSaved(p, got, p.getRNG());
        if (saved > 0) {
            ItemStack back = new ItemStack(a, saved);
            if (!p.inventory.addItemStackToInventory(back)) {
                p.dropItem(back, false);
            }
        }
        return got;
    }

    static boolean ranger(EntityPlayer p) {
        return Stats.isRanger(p);
    }

    public static void startReload(EntityPlayerMP p, ItemStack st, String type) {
        NBTTagCompound t = GunLogic.tag(st);
        if (t.getLong("Reload") > p.world.getTotalWorldTime() || t.getInteger("Mag") >= GunLogic.magSize(st, type)) {
            return;
        }
        if (!p.capabilities.isCreativeMode && GunLogic.reserve(p, type) <= 0) {
            SkillServer.msg(p, "\u00a7cNo ammo \u00a77(" + GunLogic.ammoName(type) + ")");
            Fx.sound(p, "minecraft:block.dispenser.fail", 0.6f, 1.4f);
            return;
        }
        int ticks = GunLogic.reloadTicks(type);
        if (GunLogic.ranger(p)) {
            ticks = ticks * 3 / 4;
        }
        ticks = Math.max(6, Math.round((float)ticks * (1.0f - WeaponLevel.talent(st, WeaponLevel.T_RELOAD))));
        t.setLong("Reload", p.world.getTotalWorldTime() + (long)ticks);
        t.setInteger("ReloadT", ticks);
        WeaponKit.sendPose(p, WeaponKit.GUN, WeaponKit.P_RELOAD, ticks);
        SkillNet.NET.sendTo(new SkillNet.MsgPose(p.getEntityId(), WeaponKit.pose(WeaponKit.GUN, WeaponKit.P_RELOAD), Math.max(2, Math.min(120, ticks)), 0), p);
        Fx.sound(p, "minecraft:block.iron_trapdoor.open", 0.6f, 1.6f);
        SkillServer.msg(p, "\u00a77Reloading...");
    }

    public static void instantReload(EntityPlayerMP p, ItemStack st, String type) {
        NBTTagCompound t = GunLogic.tag(st);
        int need = GunLogic.magSize(st, type) - t.getInteger("Mag");
        if (need > 0) {
            int got = GunLogic.take(p, type, need);
            float save = WeaponLevel.talent(st, WeaponLevel.T_AMMO_SAVE);
            int kept = 0;
            for (int i = 0; i < got && save > 0.0f; ++i) {
                if (p.getRNG().nextFloat() < save) {
                    ++kept;
                }
            }
            if (kept > 0 && !p.capabilities.isCreativeMode) {
                ItemStack back = new ItemStack(GunLogic.ammoItem(type), kept);
                if (!p.inventory.addItemStackToInventory(back)) {
                    p.dropItem(back, false);
                }
            }
            t.setInteger("Mag", t.getInteger("Mag") + got);
        }
        t.setLong("Reload", 0L);
        Fx.sound(p, "minecraft:block.iron_trapdoor.close", 0.7f, 1.8f);
    }

    public static void tick(EntityPlayerMP p, ItemStack st, boolean selected) {
        if (!st.hasTagCompound()) {
            return;
        }
        NBTTagCompound t = st.getTagCompound();
        long r = t.getLong("Reload");
        if (r <= 0L) {
            return;
        }
        if (!selected) {
            t.setLong("Reload", 0L);
            return;
        }
        if (p.world.getTotalWorldTime() >= r && st.getItem() instanceof ItemGun) {
            GunLogic.instantReload(p, st, ((ItemGun)st.getItem()).type);
        }
    }

    public static void trigger(EntityPlayerMP p, ItemStack st) {
        if (!(st.getItem() instanceof ItemGun)) {
            return;
        }
        ItemGun gun = (ItemGun)st.getItem();
        SkillCatalog.Info in = SkillCatalog.identify(st);
        if (in == null) {
            return;
        }
        if (!gun.legend.isEmpty() && !gun.legend.startsWith("mythic_") && !GunLogic.ranger(p)) {
            SkillServer.msg(p, "\u00a7cOnly a ranger can wield this legend.");
            return;
        }
        int lv = Stats.skillLevel(p, in);
        if (lv < GunLogic.needLevel(gun.type) && gun.legend.isEmpty()) {
            SkillServer.msg(p, "\u00a7cNeeds " + (Stats.on(p.world) ? "Weapons " : "Archery ") + GunLogic.needLevel(gun.type) + " \u00a77(you have " + lv + ")");
            return;
        }
        NBTTagCompound t = GunLogic.tag(st);
        long now = p.world.getTotalWorldTime();
        if (t.getLong("Reload") > now) {
            return;
        }
        if (p.isSneaking()) {
            GunLogic.startReload(p, st, gun.type);
            return;
        }
        if (now < t.getLong("Next")) {
            return;
        }
        if (t.getInteger("Mag") <= 0) {
            GunLogic.startReload(p, st, gun.type);
            return;
        }
        boolean lastRound = t.getInteger("Mag") == 1 && WeaponLevel.talent(st, WeaponLevel.T_LAST_ROUND) > 0.0f;
        t.setInteger("Mag", t.getInteger("Mag") - 1);
        int iv = GunLogic.interval(gun.type);
        if (GunLogic.ranger(p)) {
            iv = Math.max(3, iv * 85 / 100);
        }
        t.setLong("Next", now + (long)iv);
        GunLogic.fire(p, in, gun.type, (1.0f + WeaponLevel.talent(st, WeaponLevel.T_PROJ_DMG)) * (lastRound ? 2.0f : 1.0f));
        WeaponKit.sendPose(p, WeaponKit.GUN, WeaponKit.P_FIRE, Math.max(4, iv));
        if (!p.capabilities.isCreativeMode) {
            st.damageItem(1, p);
        }
    }

    static void fire(EntityPlayerMP p, SkillCatalog.Info in, String type) {
        GunLogic.fire(p, in, type, 1.0f);
    }

    static void fire(EntityPlayerMP p, SkillCatalog.Info in, String type, float mult) {
        SkillCtx c = SkillServer.previewPrepare(p, in, 0);
        float dmg = c.basic(GunLogic.baseDamage(type)) * mult;
        Vec3d look = p.getLookVec();
        Vec3d muzzle = new Vec3d(p.posX + look.x * 0.9, p.posY + (double)p.getEyeHeight() - 0.15 + look.y * 0.9, p.posZ + look.z * 0.9);
        switch (type) {
            case "shotgun": {
                for (int i = 0; i < 8; ++i) {
                    SkillMoves.bullet(c, "pellet", muzzle, GunLogic.spread(p, look, 0.11), 3.6, dmg, 0, 7);
                }
                Fx.sound(p, ModSounds.id("gun_heavy"), 0.9f, 1.2f);
                GunLogic.recoil(p, 0.9f, -0.25);
                break;
            }
            case "rifle": {
                SkillMoves.bullet(c, "rifle", muzzle, look, 6.0, dmg, 2, 14);
                Fx.sound(p, ModSounds.id("gun_pistol"), 1.0f, 0.82f);
                Fx.send(p.world, 4, c.el, muzzle.x, muzzle.y, muzzle.z, muzzle.x + look.x * 12.0, muzzle.y + look.y * 12.0, muzzle.z + look.z * 12.0, 0.12, 0.0, 3, -1);
                GunLogic.recoil(p, 1.1f, 0.0);
                break;
            }
            case "cannon": {
                boolean nova = "mythic_nova_cannon".equals(in.legend);
                EntitySkillBolt b = SkillMoves.bullet(c, "shell", muzzle, look.addVector(0.0, nova ? 0.01 : 0.04, 0.0), nova ? 3.8 : 2.2, nova ? dmg * 1.35f : dmg, nova ? 2 : 0, 30);
                b.radius = nova ? 4.5 : 2.8;
                if (nova) {
                    Fx.sendFar(p.world, Fx.BEAM, Fx.ARCANE, muzzle.x, muzzle.y, muzzle.z, muzzle.x + look.x * 16.0, muzzle.y + look.y * 16.0, muzzle.z + look.z * 16.0, 0.45, 0.0, 8, -1, 64.0);
                    Fx.sound(p, ModSounds.id("turret_beam"), 1.0f, 0.85f);
                }
                Fx.sound(p, ModSounds.id("gun_heavy"), 1.1f, nova ? 0.72f : 0.85f);
                Fx.at(p.world, 5, nova ? Fx.ARCANE : c.el, muzzle.x, muzzle.y - 0.5, muzzle.z, nova ? 1.1 : 0.6);
                GunLogic.recoil(p, 1.6f, -0.5);
                break;
            }
            default: {
                SkillMoves.bullet(c, "bullet", muzzle, GunLogic.spread(p, look, 0.012), 4.5, dmg, 0, 10);
                Fx.sound(p, ModSounds.id("gun_pistol"), 0.85f, 1.08f);
                GunLogic.recoil(p, 0.45f, 0.0);
            }
        }
        Fx.at(p.world, Fx.v(23, 1), c.el == 0 ? 1 : c.el, muzzle.x, muzzle.y, muzzle.z, 0.5);
        ZombieDirector.noise(p.world, p.posX, p.posY, p.posZ, "cannon".equals(type) ? 56.0 : 40.0, p, true);
    }

    static Vec3d spread(EntityPlayer p, Vec3d dir, double s) {
        return dir.addVector((p.getRNG().nextDouble() - 0.5) * 2.0 * s, (p.getRNG().nextDouble() - 0.5) * 2.0 * s, (p.getRNG().nextDouble() - 0.5) * 2.0 * s).normalize();
    }

    static void recoil(EntityPlayerMP p, float power, double push) {
        SkillNet.NET.sendTo(new SkillNet.MsgShake(power, 4), p);
        if (push != 0.0) {
            Vec3d l = p.getLookVec();
            SkillShapes.launch(p, p.motionX + l.x * push, p.motionY, p.motionZ + l.z * push);
        }
    }
}

