package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumHand;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Basic weapon actions beyond the vanilla swing: extended reach, caster bolts on left-click,
 * throwing on right-click, and crossbow/repeater loading.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class WeaponActions {
    private static final Map<UUID, List<EntitySkillBolt>> RUNES = new HashMap<>();

    private WeaponActions() {
    }

    // ------------------------------------------------------------------ reach

    /** Total extra reach of the held weapon (type + talent). */
    public static double reach(EntityPlayer p) {
        if (Forms.form(p) >= 0) {
            return Forms.reach(p);
        }
        ItemStack h = p.getHeldItemMainhand();
        double r = WeaponKit.reach(WeaponKit.typeOf(h));
        return r <= 0.0 ? 0.0 : r + WeaponLevel.talent(h, WeaponLevel.T_REACH);
    }

    /** Server, op 25: a reach weapon hits an entity beyond the vanilla 3 blocks. */
    public static boolean reachAttack(EntityPlayerMP p, int entityId) {
        double extra = reach(p);
        if (extra <= 0.0 || p.isSpectator() || p.isDead) {
            return false;
        }
        Entity e = p.world.getEntityByID(entityId);
        if (!(e instanceof EntityLivingBase) || !e.isEntityAlive() || e == p || !e.canBeAttackedWithItem()) {
            return false;
        }
        double max = 3.0 + extra + 0.75 + e.width * 0.5;
        if (p.getDistanceSq(e.posX, e.posY + e.height * 0.5, e.posZ) > max * max + 4.0 || !p.canEntityBeSeen(e)) {
            return false;
        }
        if (p.getCooledAttackStrength(0.0f) < 0.7f) {
            return false;
        }
        p.attackTargetEntityWithCurrentItem(e);
        p.swingArm(EnumHand.MAIN_HAND);
        return true;
    }

    // ------------------------------------------------------------------ casters

    /** Mana cost and base damage of a caster's basic bolt. */
    static int castCost(String type) {
        switch (type) {
            case "m_staff": return 6;
            case "m_rune": return 5;
            case "m_orb": case "m_scepter": return 4;
            default: return 3;
        }
    }

    static double castBase(String type) {
        switch (type) {
            case "m_staff": return 6.5;
            case "m_rune": return 6.0;
            case "m_orb": return 4.5;
            case "m_scepter": return 3.5;
            default: return 4.0;
        }
    }

    /** Ticks between basic bolts. */
    public static int castInterval(EntityPlayer p) {
        float period = p.getCooldownPeriod();
        float sp = WeaponLevel.talent(p, WeaponLevel.T_CAST_SPEED);
        return Math.max(5, Math.round(period * (1.0f - sp)));
    }

    /** Server, op 26: a caster fires its basic bolt. Returns the bolt (or rune) spawned, null when refused. */
    public static EntitySkillBolt cast(EntityPlayerMP p) {
        ItemStack h = p.getHeldItemMainhand();
        SkillCatalog.Info in = SkillCatalog.identify(h);
        if (in == null || WeaponKit.arch(in.type, in.family) != WeaponKit.CASTER || p.isSpectator() || p.isDead || Forms.form(p) >= 0) {
            return null;
        }
        NBTTagCompound d = p.getEntityData();
        long now = p.world.getTotalWorldTime();
        if (now < d.getLong("ua_castNext")) {
            return null;
        }
        String type = in.type.startsWith("m_") ? in.type : "m_wand";
        int cost = Math.max(1, Math.round(castCost(type) * (1.0f - WeaponLevel.talent(h, WeaponLevel.T_CAST_MANA))));
        if (Stats.on(p.world) && !p.capabilities.isCreativeMode && !Power.spend(p, cost)) {
            SkillServer.msg(p, "§9Not enough mana");
            return null;
        }
        d.setLong("ua_castNext", now + castInterval(p));
        int n = d.getInteger("ua_castN") + 1;
        d.setInteger("ua_castN", n);
        boolean fourth = n % 4 == 0;
        SkillCtx c = SkillServer.previewPrepare(p, in, 0);
        c.name = "Bolt";
        float dmg = c.basic(castBase(type)) * (1.0f + WeaponLevel.talent(h, WeaponLevel.T_PROJ_DMG)) * (fourth ? 1.3f : 1.0f);
        boolean burst = fourth && WeaponLevel.talent(h, WeaponLevel.T_CAST_BURST) > 0.0f;
        int pierce = (int) WeaponLevel.talent(h, WeaponLevel.T_PROJ_PIERCE);
        int chain = (int) WeaponLevel.talent(h, WeaponLevel.T_CAST_CHAIN);
        Vec3d look = p.getLookVec();
        EntitySkillBolt b;
        switch (type) {
            case "m_rune":
                b = rune(c, dmg);
                break;
            case "m_staff":
                b = SkillMoves.bolt(c, "armory", 0, 0.6f, 1.0, look, dmg);
                b.onHit = (bb, t) -> SkillShapes.damage(bb.ctx, t, bb.damage, SkillShapes.hit());
                b.onEnd = (bb, at) -> blast(bb.ctx, at, 2.0, bb.damage * 0.6f);
                break;
            case "m_orb":
                b = SkillMoves.bolt(c, "armory", 0, 0.45f, 0.9, look, dmg);
                b.homing = 0.25;
                b.maxLife = 60;
                b.onHit = (bb, t) -> SkillShapes.damage(bb.ctx, t, bb.damage, SkillShapes.hit());
                b.onEnd = (bb, at) -> {};
                break;
            case "m_scepter":
                b = SkillMoves.bolt(c, "spark", 0, 0.3f, 1.6, look, dmg);
                b.radius = 2 + chain;
                break;
            default:
                b = SkillMoves.bolt(c, "armory", 0, 0.3f, 1.8, look, dmg);
                b.onHit = (bb, t) -> SkillShapes.damage(bb.ctx, t, bb.damage, SkillShapes.hit());
                b.onEnd = (bb, at) -> {};
                break;
        }
        if (b == null) {
            return null;
        }
        b.pierce += pierce;
        if (chain > 0 && !"m_scepter".equals(type) && !"m_rune".equals(type)) {
            final int links = chain;
            java.util.function.BiConsumer<EntitySkillBolt, EntityLivingBase> hit = b.onHit;
            b.onHit = (bb, t) -> {
                if (hit != null) {
                    hit.accept(bb, t);
                }
                int left = links;
                for (EntityLivingBase o : SkillShapes.around(bb.world, t.posX, t.posY, t.posZ, 6.0)) {
                    if (o == t || o == bb.ctx.p || left <= 0) {
                        continue;
                    }
                    --left;
                    Fx.send(bb.world, 15, bb.ctx.el, t.posX, t.posY + t.height * 0.6, t.posZ, o.posX, o.posY + o.height * 0.6, o.posZ, 0.8, 0.0, 4, -1);
                    SkillShapes.damage(bb.ctx, o, bb.damage * 0.7f, SkillShapes.hit().noFx());
                }
            };
        }
        if (burst) {
            java.util.function.BiConsumer<EntitySkillBolt, Vec3d> end = b.onEnd;
            b.onEnd = (bb, at) -> {
                if (end != null) {
                    end.accept(bb, at);
                }
                blast(bb.ctx, at, 2.5, bb.damage * 0.8f);
            };
        }
        Fx.sound(p, fourth ? "minecraft:entity.blaze.shoot" : "minecraft:entity.evocation_illager.cast_spell", 0.5f, fourth ? 1.2f : 1.7f);
        WeaponKit.sendPose(p, WeaponKit.CASTER, fourth ? WeaponKit.P_FINISH : WeaponKit.P_CAST, Math.max(6, castInterval(p)));
        return b;
    }

    static void blast(SkillCtx c, Vec3d at, double r, float dmg) {
        Fx.at(c.w, 3, c.el, at.x, at.y, at.z, r);
        Fx.sound(c.w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 0.4f, 1.6f);
        for (EntityLivingBase o : SkillShapes.around(c.w, at.x, at.y, at.z, r)) {
            if (o != c.p) {
                SkillShapes.damage(c, o, dmg, SkillShapes.hit().noFx());
            }
        }
    }

    /** A rune on the ground at the player's aim: explodes when an enemy steps on it. Max 3 per player. */
    private static EntitySkillBolt rune(SkillCtx c, float dmg) {
        EntityPlayerMP p = c.p;
        List<EntitySkillBolt> mine = RUNES.computeIfAbsent(p.getUniqueID(), k -> new ArrayList<>());
        mine.removeIf(r -> r.isDead || r.isInvisible());
        while (mine.size() >= 3) {
            mine.remove(0).finish();
        }
        Vec3d at = SkillShapes.aim(p, 16.0);
        EntitySkillBolt b = new EntitySkillBolt(c, "armory", 0, 0.5f, at.x, at.y + 0.15, at.z, Vec3d.ZERO);
        b.damage = dmg;
        b.ghost = true;
        b.maxLife = 400;
        b.onHit = (bb, t) -> {};
        b.onTick = bb -> {
            if (bb.ticksExisted % 10 == 0) {
                Fx.at(bb.world, 17, bb.ctx.el, bb.posX, bb.posY, bb.posZ, 0.9);
            }
            if (bb.ticksExisted < 10) {
                return;
            }
            for (EntityLivingBase o : SkillShapes.around(bb.world, bb.posX, bb.posY, bb.posZ, 1.4)) {
                if (o != bb.ctx.p) {
                    blast(bb.ctx, new Vec3d(bb.posX, bb.posY, bb.posZ), 2.5, bb.damage);
                    bb.finish();
                    return;
                }
            }
        };
        b.onEnd = (bb, at2) -> {};
        c.w.spawnEntity(b);
        mine.add(b);
        Fx.at(c.w, 17, c.el, at.x, at.y + 0.1, at.z, 1.4);
        return b;
    }

    // ------------------------------------------------------------------ thrown

    static double throwBase(String type) {
        switch (type) {
            case "knives": return 3.5;
            case "chakram": return 5.0;
            case "boomerang": return 5.5;
            case "javelin": return 9.0;
            default: return 6.5;
        }
    }

    static int throwCooldown(String type) {
        switch (type) {
            case "knives": return 10;
            case "javelin": return 30;
            case "boomerang": return 18;
            case "chakram": return 16;
            default: return 20;
        }
    }

    /** Right-click with a throwing weapon is allowed when the off hand is free (or holds a catalyst). */
    public static boolean canThrow(EntityPlayer p) {
        ItemStack off = p.getHeldItemOffhand();
        return off.isEmpty() || Catalyst.kind(off) != 0;
    }

    /** Server: throw the held weapon. */
    public static boolean toss(EntityPlayerMP p) {
        ItemStack h = p.getHeldItemMainhand();
        SkillCatalog.Info in = SkillCatalog.identify(h);
        if (in == null || WeaponKit.arch(in.type, in.family) != WeaponKit.THROWN || !canThrow(p)) {
            return false;
        }
        Item item = h.getItem();
        if (p.getCooldownTracker().hasCooldown(item)) {
            return false;
        }
        SkillCtx c = SkillServer.previewPrepare(p, in, 0);
        c.name = "Throw";
        c.projectile = true;
        String type = in.type;
        float dmg = c.basic(throwBase(type)) * (1.0f + WeaponLevel.talent(h, WeaponLevel.T_PROJ_DMG));
        int extra = (int) WeaponLevel.talent(h, WeaponLevel.T_THROW_EXTRA);
        int pierce = (int) WeaponLevel.talent(h, WeaponLevel.T_PROJ_PIERCE);
        boolean mark = WeaponLevel.talent(h, WeaponLevel.T_THROW_MARK) > 0.0f;
        float cdMul = Math.max(0.3f, 1.0f - WeaponLevel.talent(h, WeaponLevel.T_THROW_CD));
        Vec3d look = p.getLookVec();
        boolean returns = "chakram".equals(type) || "boomerang".equals(type) || "handaxe".equals(type);
        int copies = "knives".equals(type) ? 3 + extra : 1 + extra;
        double spread = "knives".equals(type) ? 8.0 : 10.0;
        int[] back = {0};
        for (int i = 0; i < copies; ++i) {
            double deg = (i - (copies - 1) / 2.0) * spread;
            Vec3d dir = rotY(look, deg);
            EntitySkillBolt b;
            switch (type) {
                case "knives":
                    b = ArmoryMoves.toss(c, dir, 2.2, dmg, pierce, 14, false, 0.25f);
                    break;
                case "javelin":
                    b = ArmoryMoves.toss(c, dir, 2.4, dmg, 2 + pierce, 24, false, 0.35f);
                    break;
                case "chakram":
                    b = ArmoryMoves.toss(c, dir, 1.6, dmg, 0, 40, true, 0.4f);
                    bounce(b, 3 + pierce);
                    break;
                case "boomerang":
                    b = ArmoryMoves.toss(c, dir, 1.5, dmg, 0, 40, true, 0.4f);
                    ret(b, 11, 1.4);
                    break;
                default:
                    b = ArmoryMoves.toss(c, dir, 1.6, dmg, pierce, 40, false, 0.4f);
                    ret(b, 9, 1.5);
                    java.util.function.BiConsumer<EntitySkillBolt, EntityLivingBase> hit0 = b.onHit;
                    b.onHit = (bb, t) -> {
                        hit0.accept(bb, t);
                        t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 30, 1));
                    };
                    break;
            }
            if (mark) {
                java.util.function.BiConsumer<EntitySkillBolt, EntityLivingBase> hit1 = b.onHit;
                b.onHit = (bb, t) -> {
                    hit1.accept(bb, t);
                    t.getEntityData().setLong("ua_tmark", bb.world.getTotalWorldTime() + 100L);
                };
            }
            if (returns) {
                ++back[0];
                boolean[] done = {false};
                Runnable caught = () -> {
                    if (!done[0]) {
                        done[0] = true;
                        if (--back[0] <= 0) {
                            p.getCooldownTracker().setCooldown(item, Math.max(1, Math.round(4 * cdMul)));
                        }
                    }
                };
                java.util.function.Consumer<EntitySkillBolt> tick = b.onTick;
                b.onTick = bb -> {
                    if (tick != null) {
                        tick.accept(bb);
                    }
                    if (bb.isInvisible() || bb.isDead) {
                        return;
                    }
                    Vec3d to = new Vec3d(p.posX - bb.posX, p.posY + 1.2 - bb.posY, p.posZ - bb.posZ);
                    if (bb.ticksExisted > 6 && to.lengthVector() < 1.4) {
                        caught.run();
                        bb.finish();
                    }
                };
                b.onEnd = (bb, at) -> caught.run();
            }
        }
        // returning weapons stay "out" until they come back (or the timeout)
        int cd = returns ? 60 : Math.round(throwCooldown(type) * cdMul);
        p.getCooldownTracker().setCooldown(item, cd);
        if (!p.capabilities.isCreativeMode && "knives".equals(type)) {
            h.damageItem(1, p);
        }
        Fx.sound(p, ModSounds.id("slash_light"), 0.8f, "javelin".equals(type) ? 0.85f : 1.15f);
        WeaponKit.sendPose(p, WeaponKit.THROWN, WeaponKit.P_THROW, 10);
        return true;
    }

    static Vec3d rotY(Vec3d v, double deg) {
        double a = Math.toRadians(deg);
        double cos = Math.cos(a);
        double sin = Math.sin(a);
        return new Vec3d(v.x * cos - v.z * sin, v.y, v.x * sin + v.z * cos);
    }

    /** Flies out {@code out} ticks, then back to the thrower, hitting on both legs. */
    private static void ret(EntitySkillBolt b, int out, double speed) {
        b.ghost = true;
        b.pierce = 999;
        b.maxLife = out + 50;
        b.onTick = bb -> {
            if (bb.ticksExisted == out) {
                bb.clearHits();
            }
            if (bb.ticksExisted >= out) {
                EntityPlayerMP p = bb.ctx.p;
                Vec3d to = new Vec3d(p.posX - bb.posX, p.posY + 1.2 - bb.posY, p.posZ - bb.posZ);
                Vec3d v = to.scale(speed / Math.max(0.01, to.lengthVector()));
                bb.motionX = v.x;
                bb.motionY = v.y;
                bb.motionZ = v.z;
                bb.velocityChanged = true;
            }
        };
    }

    /** Chakram: each hit turns to the nearest enemy not hit yet; after {@code n} hits it flies home. */
    private static void bounce(EntitySkillBolt b, int n) {
        b.ghost = true;
        b.pierce = 999;
        b.maxLife = 80;
        int[] hits = {0};
        boolean[] home = {false};
        java.util.function.BiConsumer<EntitySkillBolt, EntityLivingBase> hit = b.onHit;
        b.onHit = (bb, t) -> {
            if (home[0]) {
                return;
            }
            hit.accept(bb, t);
            ++hits[0];
            EntityLivingBase next = null;
            double best = 49.0;
            for (EntityLivingBase o : SkillShapes.around(bb.world, t.posX, t.posY, t.posZ, 7.0)) {
                if (o == t || o == bb.ctx.p || bb.hit.contains(o.getEntityId())) {
                    continue;
                }
                double dd = o.getDistanceSq(t);
                if (dd < best) {
                    best = dd;
                    next = o;
                }
            }
            if (next == null || hits[0] >= n) {
                home[0] = true;
                return;
            }
            Vec3d v = new Vec3d(next.posX - bb.posX, next.posY + next.height * 0.5 - bb.posY, next.posZ - bb.posZ).normalize().scale(1.6);
            bb.motionX = v.x;
            bb.motionY = v.y;
            bb.motionZ = v.z;
            bb.velocityChanged = true;
        };
        b.onTick = bb -> {
            if (!home[0] && bb.ticksExisted < 14) {
                return;
            }
            home[0] = true;
            EntityPlayerMP p = bb.ctx.p;
            Vec3d to = new Vec3d(p.posX - bb.posX, p.posY + 1.2 - bb.posY, p.posZ - bb.posZ);
            Vec3d v = to.scale(1.6 / Math.max(0.01, to.lengthVector()));
            bb.motionX = v.x;
            bb.motionY = v.y;
            bb.motionZ = v.z;
            bb.velocityChanged = true;
        };
    }

    // ------------------------------------------------------------------ crossbow / repeater

    static final String K_LOAD = "ua_load";

    public static int loaded(ItemStack s) {
        return s.hasTagCompound() ? s.getTagCompound().getInteger(K_LOAD) : 0;
    }

    /** Base damage of a crossbow bolt or a repeater shot. */
    static double boltBase(boolean repeater) {
        return repeater ? 6.0 : 11.0;
    }

    public static int loadTicks(ItemStack s, boolean repeater) {
        float sp = WeaponLevel.talent(s, WeaponLevel.T_DRAW_SPEED);
        return Math.max(6, Math.round((repeater ? 30 : 18) * (1.0f - sp)));
    }

    public static int loadCount(ItemStack s, boolean repeater) {
        int extra = (int) WeaponLevel.talent(s, WeaponLevel.T_EXTRA_SHOT);
        return repeater ? 3 + 2 * extra : 1;
    }

    /** Arrow stack the player would load from, or EMPTY. */
    static ItemStack ammo(EntityPlayer p) {
        for (ItemStack s : new ItemStack[]{p.getHeldItemOffhand(), p.getHeldItemMainhand()}) {
            if (s.getItem() instanceof ItemArrow) {
                return s;
            }
        }
        for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (s.getItem() instanceof ItemArrow) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    static boolean freeAmmo(EntityPlayer p, ItemStack bow) {
        return p.capabilities.isCreativeMode || net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(net.minecraft.init.Enchantments.INFINITY, bow) > 0;
    }

    /** Server: finish loading; takes up to the load count of arrows. */
    public static void load(EntityPlayer p, ItemStack bow, boolean repeater) {
        int want = loadCount(bow, repeater);
        int got = 0;
        if (freeAmmo(p, bow)) {
            got = want;
        } else {
            float save = WeaponLevel.talent(bow, WeaponLevel.T_AMMO_SAVE);
            while (got < want) {
                ItemStack a = ammo(p);
                if (a.isEmpty()) {
                    break;
                }
                if (save <= 0.0f || p.getRNG().nextFloat() >= save) {
                    a.shrink(1);
                }
                ++got;
            }
        }
        if (got <= 0) {
            return;
        }
        WeaponLevel.tag(bow).setInteger(K_LOAD, got);
        Fx.sound(p, "minecraft:block.tripwire.click_on", 0.9f, repeater ? 1.45f : 1.05f);
        Fx.sound(p, "minecraft:block.iron_trapdoor.close", 0.45f, repeater ? 1.65f : 1.35f);
        if (p instanceof EntityPlayerMP) {
            String label = repeater ? ("\u00a7aRepeater Loaded \u00a7f(" + got + "/" + want + ") \u00a77- Right-click to fire") : "\u00a7aCrossbow Loaded \u00a77- Right-click to fire";
            p.sendStatusMessage(new net.minecraft.util.text.TextComponentString(label), true);
        }
    }

    /** Server: fire one loaded shot. */
    public static void fireLoaded(EntityPlayerMP p, ItemStack bow, boolean repeater) {
        int left = loaded(bow);
        if (left <= 0) {
            return;
        }
        WeaponLevel.tag(bow).setInteger(K_LOAD, left - 1);
        SkillCatalog.Info in = SkillCatalog.identify(bow);
        if (in == null) {
            return;
        }
        SkillCtx c = SkillServer.previewPrepare(p, in, 0);
        c.name = repeater ? "Repeater" : "Crossbow";
        c.projectile = true;
        float dmg = c.basic(boltBase(repeater)) * (1.0f + WeaponLevel.talent(bow, WeaponLevel.T_PROJ_DMG));
        int pierce = (repeater ? 0 : 2) + (int) WeaponLevel.talent(bow, WeaponLevel.T_PROJ_PIERCE);
        int shots = !repeater && WeaponLevel.talent(bow, WeaponLevel.T_EXTRA_SHOT) > 0.0f ? 3 : 1;
        Vec3d look = p.getLookVec();
        Vec3d from = new Vec3d(p.posX + look.x * 0.8, p.posY + p.getEyeHeight() - 0.12 + look.y * 0.8, p.posZ + look.z * 0.8);
        for (int i = 0; i < shots; ++i) {
            Vec3d dir = rotY(look, (i - (shots - 1) / 2.0) * 7.0);
            EntitySkillBolt b = new EntitySkillBolt(c, "armory", 3, 0.25f, from.x, from.y, from.z, dir.scale(repeater ? 3.0 : 3.6));
            b.damage = dmg;
            b.pierce = pierce;
            b.maxLife = 30;
            b.onHit = (bb, t) -> {
                bb.ctx.direct = bb;
                SkillShapes.damage(bb.ctx, t, bb.damage, SkillShapes.hit().push(0.15).noFx());
                bb.ctx.direct = null;
            };
            b.onEnd = (bb, at) -> {};
            p.world.spawnEntity(b);
        }
        if (!p.capabilities.isCreativeMode) {
            bow.damageItem(1, p);
        }
        Fx.sound(p, ModSounds.id("bow_release"), 0.95f, repeater ? 1.25f : 0.95f);
        p.getCooldownTracker().setCooldown(bow.getItem(), repeater ? 5 : 8);
        WeaponKit.sendPose(p, WeaponKit.BOW, WeaponKit.P_FIRE, 6);
    }

    // ------------------------------------------------------------------ arrows: pierce and twin shots

    private static java.lang.reflect.Field knockbackField;
    private static java.lang.reflect.Method arrowHitMethod;

    /** What vanilla's arrow onHit would have done for a target we let the arrow pass through: Flame, Punch and tipped potions. */
    static void arrowEffects(EntityArrow a, EntityLivingBase t) {
        if (a.isBurning() && !(t instanceof net.minecraft.entity.monster.EntityEnderman)) {
            t.setFire(5);
        }
        try {
            if (knockbackField == null) {
                knockbackField = net.minecraftforge.fml.relauncher.ReflectionHelper.findField(EntityArrow.class, "knockbackStrength", "field_70256_ap");
            }
            int kb = knockbackField.getInt(a);
            double h = Math.sqrt(a.motionX * a.motionX + a.motionZ * a.motionZ);
            if (kb > 0 && h > 0.0) {
                t.addVelocity(a.motionX * kb * 0.6 / h, 0.1, a.motionZ * kb * 0.6 / h);
            }
        }
        catch (Exception ignored) {
        }
        try {
            if (arrowHitMethod == null) {
                arrowHitMethod = net.minecraftforge.fml.relauncher.ReflectionHelper.findMethod(EntityArrow.class, "arrowHit", "func_184548_a", EntityLivingBase.class);
            }
            arrowHitMethod.invoke(a, t);
        }
        catch (Exception ignored) {
        }
    }

    /** Runes and engraving state hold on to players and worlds: let them go. */
    @SubscribeEvent
    public static void onLogout(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent e) {
        RUNES.remove(e.player.getUniqueID());
        Engrave.forget(e.player);
    }

    @SubscribeEvent
    public static void onWorldUnload(net.minecraftforge.event.world.WorldEvent.Unload e) {
        for (List<EntitySkillBolt> l : RUNES.values()) {
            l.removeIf(b -> b.world == e.getWorld());
        }
        RUNES.values().removeIf(List::isEmpty);
    }

    /** Arrows tagged ua_pierce go through that many living targets. */
    @SubscribeEvent
    public static void onArrowImpact(ProjectileImpactEvent.Arrow e) {
        EntityArrow a = e.getArrow();
        RayTraceResult r = e.getRayTraceResult();
        if (a.world.isRemote || r == null || !(r.entityHit instanceof EntityLivingBase)) {
            return;
        }
        NBTTagCompound d = a.getEntityData();
        int left = d.getInteger("ua_pierce");
        Entity t = r.entityHit;
        if (left <= 0 || t == a.shootingEntity) {
            return;
        }
        int[] ids = d.getIntArray("ua_hit");
        for (int id : ids) {
            if (id == t.getEntityId()) {
                e.setCanceled(true);
                return;
            }
        }
        double sp = Math.sqrt(a.motionX * a.motionX + a.motionY * a.motionY + a.motionZ * a.motionZ);
        int dmg = MathHelper.ceil(sp * a.getDamage());
        if (a.getIsCritical()) {
            dmg += a.world.rand.nextInt(dmg / 2 + 2);
        }
        Entity owner = a.shootingEntity == null ? a : a.shootingEntity;
        if (!t.attackEntityFrom(DamageSource.causeArrowDamage(a, owner), dmg)) {
            // blocked by hurt immunity: fly on, but the pierce is not used up
            e.setCanceled(true);
            return;
        }
        WeaponActions.arrowEffects(a, (EntityLivingBase)t);
        int[] more = java.util.Arrays.copyOf(ids, ids.length + 1);
        more[ids.length] = t.getEntityId();
        d.setIntArray("ua_hit", more);
        d.setInteger("ua_pierce", left - 1);
        e.setCanceled(true);
    }

    /** Multishot talent on a pull bow: a second arrow a few degrees off, that can't be picked up. */
    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent e) {
        if (e.getWorld().isRemote || !(e.getEntity() instanceof EntityArrow)) {
            return;
        }
        EntityArrow a = (EntityArrow) e.getEntity();
        if (!a.getEntityData().getBoolean("ua_twin")) {
            return;
        }
        a.getEntityData().removeTag("ua_twin");
        if (!(a.shootingEntity instanceof EntityLivingBase)) {
            return;
        }
        EntityTippedArrow b = new EntityTippedArrow(e.getWorld(), (EntityLivingBase) a.shootingEntity);
        Vec3d v = rotY(new Vec3d(a.motionX, a.motionY, a.motionZ), 6.0);
        b.setPosition(a.posX, a.posY, a.posZ);
        b.motionX = v.x;
        b.motionY = v.y;
        b.motionZ = v.z;
        b.setDamage(a.getDamage());
        b.setIsCritical(a.getIsCritical());
        b.pickupStatus = EntityArrow.PickupStatus.DISALLOWED;
        if (a.getEntityData().hasKey("ua_pierce")) {
            b.getEntityData().setInteger("ua_pierce", a.getEntityData().getInteger("ua_pierce"));
        }
        e.getWorld().spawnEntity(b);
    }
}
