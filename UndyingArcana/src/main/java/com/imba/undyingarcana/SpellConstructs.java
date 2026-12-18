/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.SkillStatus;
import com.imba.undyingarcana.Stats;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class SpellConstructs {
    private static final List<Domain> DOMAINS = new ArrayList<Domain>();
    private static final List<Vortex> VORTICES = new ArrayList<Vortex>();
    private static final List<Turret> TURRETS = new ArrayList<Turret>();
    private static final List<Mirage> MIRAGES = new ArrayList<Mirage>();
    private static final Map<String, Mark> MARKS = new HashMap<String, Mark>();

    private SpellConstructs() {
    }

    private static int elFx(int el) {
        return el >= 0 && el < Magic.ELEMENT_FX.length ? Magic.ELEMENT_FX[el] : 8;
    }

    public static void spawnDomain(EntityPlayerMP p, int el, Vec3d at, double radius, int seconds) {
        int dim = p.world.provider.getDimension();
        long now = p.world.getTotalWorldTime();
        int dur = Math.max(40, Math.min(240, seconds * 20));
        double r = Math.max(3.0, Math.min(10.0, radius));
        DOMAINS.removeIf(d -> d.owner.equals(p.getUniqueID()));
        DOMAINS.add(new Domain(p.getUniqueID(), dim, Math.max(0, Math.min(7, el)), at, r, now + (long)dur));
        int fx = SpellConstructs.elFx(el);
        Fx.send(p.world, 34, fx, at.x, at.y, at.z, 0.0, 0.0, 0.0, r, 0.0, dur, -1);
        Fx.send(p.world, 12, fx, at.x, at.y + 0.08, at.z, 0.0, 0.0, 0.0, r, 0.0, dur, -1);
        Fx.sound(p, "minecraft:block.enchantment_table.use", 1.1f, 0.75f);
        p.sendStatusMessage(new TextComponentString("\u00a7d\u2726 " + Magic.ELEMENT_NAME[Math.max(0, Math.min(7, el))] + " Domain opened! \u00a77(-40% Mana, +1 Ring)"), true);
        Power.sync(p, true);
    }

    public static void spawnVortex(EntityPlayerMP p, int el, Vec3d at, double radius, int seconds, float tickDmg) {
        int dim = p.world.provider.getDimension();
        long now = p.world.getTotalWorldTime();
        int dur = Math.max(20, Math.min(160, seconds * 20));
        double r = Math.max(2.5, Math.min(9.0, radius));
        SpellConstructs.enforceCap(VORTICES, p.getUniqueID(), 2);
        VORTICES.add(new Vortex(p.getUniqueID(), dim, Math.max(0, Math.min(7, el)), at, r, tickDmg, now + (long)dur));
        int fx = SpellConstructs.elFx(el);
        Fx.send(p.world, 33, fx, at.x, at.y + 0.3, at.z, 0.0, 0.0, 0.0, r * 0.7, 0.0, dur, -1);
        Fx.sound(p, "minecraft:entity.endermen.teleport", 0.7f, 0.55f);
    }

    public static void spawnTurret(EntityPlayerMP p, int el, Vec3d at, int seconds, float shotDmg) {
        int dim = p.world.provider.getDimension();
        long now = p.world.getTotalWorldTime();
        int dur = Math.max(40, Math.min(200, seconds * 20));
        SpellConstructs.enforceCap(TURRETS, p.getUniqueID(), 2);
        Vec3d pos = new Vec3d(at.x, SkillShapes.ground(p.world, at.x, at.y + 1.0, at.z) + 1.2, at.z);
        TURRETS.add(new Turret(p.getUniqueID(), dim, Math.max(0, Math.min(7, el)), pos, shotDmg, now + (long)dur, now + 10L));
        int fx = SpellConstructs.elFx(el);
        Fx.send(p.world, Fx.v(6, 1), fx, pos.x, pos.y - 1.0, pos.z, 0.0, 0.0, 0.0, 1.8, 0.4, 15, -1);
        Fx.send(p.world, 36, fx, pos.x, pos.y, pos.z, 0.0, 0.0, 0.0, 0.55, 0.0, dur, -1);
        Fx.sound(p, "minecraft:block.glass.place", 0.9f, 1.4f);
    }

    public static void spawnMirage(EntityPlayerMP p, int el, Vec3d at, int seconds, float burstDmg) {
        int dim = p.world.provider.getDimension();
        long now = p.world.getTotalWorldTime();
        int dur = Math.max(30, Math.min(160, seconds * 20));
        MIRAGES.removeIf(m -> m.owner.equals(p.getUniqueID()));
        Vec3d pos = new Vec3d(at.x, SkillShapes.ground(p.world, at.x, at.y + 1.0, at.z) + 0.9, at.z);
        MIRAGES.add(new Mirage(p.getUniqueID(), dim, Math.max(0, Math.min(7, el)), pos, burstDmg, now + (long)dur));
        int fx = SpellConstructs.elFx(el);
        Fx.send(p.world, 19, fx, pos.x, pos.y, pos.z, 0.0, 0.0, 0.0, 1.0, 0.0, dur, -1);
        Fx.send(p.world, 36, fx, pos.x, pos.y + 0.4, pos.z, 0.0, 0.0, 0.0, 0.5, 0.0, dur, -1);
        Fx.sound(p, "minecraft:entity.illusion_illager.mirror_move", 0.9f, 1.2f);
    }

    public static boolean addMark(EntityPlayerMP p, EntityLivingBase target, int threshold) {
        if (target == null || !target.isEntityAlive()) {
            return false;
        }
        int need = Math.max(2, Math.min(5, threshold));
        long now = p.world.getTotalWorldTime();
        String key = p.getUniqueID() + ":" + target.getEntityId();
        Mark m = MARKS.get(key);
        if (m == null || now > m.until) {
            m = new Mark();
            MARKS.put(key, m);
        }
        ++m.stacks;
        m.until = now + 160L;
        if (m.stacks >= need) {
            MARKS.remove(key);
            Fx.at(p.world, Fx.v(23, 1), 8, target.posX, target.posY + (double)target.height * 0.5, target.posZ, 1.6);
            Fx.at(p.world, Fx.v(2, 2), 12, target.posX, target.posY + 0.3, target.posZ, 2.2);
            Fx.sound(target, "minecraft:entity.experience_orb.pickup", 1.0f, 1.85f);
            p.sendStatusMessage(new TextComponentString("\u00a7d\u2726 MARK DETONATED! (" + need + "/" + need + ")"), true);
            return true;
        }
        Fx.at(p.world, 12, 8, target.posX, target.posY + 0.15, target.posZ, 0.8 + 0.25 * (double)m.stacks);
        Fx.sound(target, "minecraft:block.note.bell", 0.7f, 0.8f + 0.25f * (float)m.stacks);
        return false;
    }

    public static int domainFor(EntityPlayer p) {
        if (p == null || p.world == null) {
            return -1;
        }
        int exp = SpellDomains.spellDomainEl(p);
        if (exp >= 0 || DOMAINS.isEmpty()) {
            return exp;
        }
        int dim = p.world.provider.getDimension();
        long now = p.world.getTotalWorldTime();
        for (Domain d : DOMAINS) {
            if (d.dim != dim || now > d.until || !(p.getDistanceSq(d.at.x, d.at.y, d.at.z) <= d.radius * d.radius)) continue;
            return d.el;
        }
        return -1;
    }

    public static void checkResonance(EntityPlayerMP caster, Vec3d impactAt, int castEl) {
        if (DOMAINS.isEmpty() || caster == null || impactAt == null || castEl < 0 || castEl >= Magic.ELEMENT.length) {
            return;
        }
        int dim = caster.world.provider.getDimension();
        long now = caster.world.getTotalWorldTime();
        for (Domain d : DOMAINS) {
            if (d.dim != dim || now > d.until || now < d.resonanceCdUntil || d.el == castEl || !(impactAt.squareDistanceTo(d.at) <= (d.radius + 1.5) * (d.radius + 1.5))) continue;
            d.resonanceCdUntil = now + 30L;
            boolean coop = !d.owner.equals(caster.getUniqueID());
            float resDmg = (coop ? 12.0f : 7.5f) + (float)Stats.stats(caster)[1] * 0.3f;
            int comboFx = Fx.combo(d.el, castEl);
            Fx.at(caster.world, Fx.v(3, 3), comboFx, impactAt.x, impactAt.y + 0.4, impactAt.z, d.radius * 0.85);
            Fx.at(caster.world, Fx.v(2, 1), comboFx, d.at.x, d.at.y + 0.2, d.at.z, d.radius);
            Fx.sound(caster.world, impactAt.x, impactAt.y, impactAt.z, "minecraft:entity.firework.large_blast", 1.0f, 1.15f);
            for (EntityLivingBase t : SkillShapes.around(caster.world, impactAt.x, impactAt.y, impactAt.z, Math.min(6.0, d.radius))) {
                if (t == caster || !SkillShapes.isTarget(t)) continue;
                t.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)caster, (Entity)caster), resDmg);
                SkillStatus.applyElement(caster, t, d.el, resDmg);
                SkillStatus.applyElement(caster, t, castEl, resDmg);
            }
            caster.sendStatusMessage(new TextComponentString(coop ? "\u00a7d\u2726 CO-OP DOMAIN RESONANCE! \u00a7e(" + Magic.ELEMENT_NAME[d.el] + " + " + Magic.ELEMENT_NAME[castEl] + ")" : "\u00a7b\u2726 DOMAIN RESONANCE! \u00a77(" + Magic.ELEMENT_NAME[d.el] + " + " + Magic.ELEMENT_NAME[castEl] + ")"), true);
            break;
        }
    }

    private static <T> void enforceCap(List<T> list, UUID owner, int max) {
        UUID id;
        int count = 0;
        for (T o : list) {
            id = o instanceof Vortex ? ((Vortex)o).owner : ((Turret)o).owner;
            if (!owner.equals(id)) continue;
            ++count;
        }
        if (count >= max) {
            Iterator<T> it = list.iterator();
            while (it.hasNext()) {
                T o;
                o = it.next();
                id = o instanceof Vortex ? ((Vortex)o).owner : ((Turret)o).owner;
                if (!owner.equals(id)) continue;
                it.remove();
                break;
            }
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        EntityPlayerMP owner;
        World w = e.world;
        if (e.phase != TickEvent.Phase.END || w.isRemote) {
            return;
        }
        int dim = w.provider.getDimension();
        long now = w.getTotalWorldTime();
        if (!DOMAINS.isEmpty()) {
            Iterator<Domain> it = DOMAINS.iterator();
            while (it.hasNext()) {
                Domain d = it.next();
                if (d.dim != dim) continue;
                if (now > d.until) {
                    it.remove();
                    continue;
                }
                if (now % 20L != 0L) continue;
                Fx.send(w, 2, SpellConstructs.elFx(d.el), d.at.x, d.at.y + 0.12, d.at.z, 0.0, 0.0, 0.0, d.radius, 0.0, 20, -1);
            }
        }
        if (!VORTICES.isEmpty() && now % 4L == 0L) {
            for (Vortex v : new ArrayList<Vortex>(VORTICES)) {
                if (v.dim != dim) continue;
                if (now > v.until) {
                    VORTICES.remove(v);
                    continue;
                }
                owner = SpellConstructs.findPlayer(w, v.owner);
                if (owner != null && now % 24L == 0L) {
                    ElementalWorld.pulseWorldFromOwner(w, owner, v.at, v.radius * 0.75, v.el);
                }
                for (EntityLivingBase t : SkillShapes.around(w, v.at.x, v.at.y, v.at.z, v.radius)) {
                    if (t == owner || !SkillShapes.isTarget(t)) continue;
                    Vec3d pull = new Vec3d(v.at.x - t.posX, v.at.y + 0.4 - t.posY, v.at.z - t.posZ);
                    double len = pull.lengthVector();
                    if (len > 0.6) {
                        double str = t instanceof EntityLSBoss ? 0.08 : 0.24;
                        t.motionX += pull.x / len * str;
                        t.motionZ += pull.z / len * str;
                        t.motionY = Math.max(t.motionY, 0.05);
                        t.velocityChanged = true;
                    }
                    if (now % 12L != 0L || owner == null || !(v.dmg > 0.0f)) continue;
                    DamageNumbers.markElement(t, SpellConstructs.elFx(v.el));
                    t.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)owner, (Entity)owner), v.dmg);
                    SkillStatus.applyElement(owner, t, v.el, v.dmg);
                }
            }
        }
        if (!TURRETS.isEmpty()) {
            for (Turret tr : new ArrayList<Turret>(TURRETS)) {
                if (tr.dim != dim) continue;
                if (now > tr.until) {
                    TURRETS.remove(tr);
                    continue;
                }
                if (now < tr.nextFire) continue;
                tr.nextFire = now + 18L;
                owner = SpellConstructs.findPlayer(w, tr.owner);
                if (owner == null) continue;
                EntityLivingBase best = null;
                double bestD = 144.0;
                for (EntityLivingBase cand : SkillShapes.around(w, tr.at.x, tr.at.y, tr.at.z, 12.0)) {
                    double d2;
                    if (cand == owner || !SkillShapes.isTarget(cand) || !((d2 = cand.getDistanceSq(tr.at.x, tr.at.y, tr.at.z)) < bestD)) continue;
                    bestD = d2;
                    best = cand;
                }
                if (best == null) continue;
                int fx = SpellConstructs.elFx(tr.el);
                Fx.send(w, 4, fx, tr.at.x, tr.at.y, tr.at.z, best.posX, best.posY + (double)best.height * 0.5, best.posZ, 0.25, 0.0, 5, -1);
                Fx.sound(w, tr.at.x, tr.at.y, tr.at.z, "minecraft:entity.blaze.shoot", 0.35f, 1.75f);
                best.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)owner, (Entity)owner), tr.dmg);
                SkillStatus.applyElement(owner, best, tr.el, tr.dmg);
            }
        }
        if (!MIRAGES.isEmpty() && now % 5L == 0L) {
            for (Mirage m : new ArrayList<Mirage>(MIRAGES)) {
                if (m.dim != dim) continue;
                owner = SpellConstructs.findPlayer(w, m.owner);
                boolean explode = now > m.until;
                for (EntityLivingBase t : SkillShapes.around(w, m.at.x, m.at.y, m.at.z, 8.0)) {
                    Vec3d to;
                    double len;
                    if (t == owner || !SkillShapes.isTarget(t)) continue;
                    if (t.getDistanceSq(m.at.x, m.at.y, m.at.z) <= 3.6) {
                        explode = true;
                        break;
                    }
                    if (!(t instanceof EntityMob) || t instanceof EntityLSBoss || !((len = (to = new Vec3d(m.at.x - t.posX, 0.0, m.at.z - t.posZ)).lengthVector()) > 0.5)) continue;
                    t.motionX += to.x / len * 0.14;
                    t.motionZ += to.z / len * 0.14;
                    t.velocityChanged = true;
                }
                if (!explode) continue;
                MIRAGES.remove(m);
                int fx = SpellConstructs.elFx(m.el);
                Fx.at(w, 3, fx, m.at.x, m.at.y, m.at.z, 4.0);
                Fx.at(w, Fx.v(23, 2), fx, m.at.x, m.at.y, m.at.z, 1.6);
                Fx.sound(w, m.at.x, m.at.y, m.at.z, "minecraft:entity.generic.explode", 0.75f, 1.35f);
                if (owner == null) continue;
                ElementalWorld.impactFromOwner(w, owner, m.at, 3.2, m.dmg, m.el, false);
                for (EntityLivingBase t : SkillShapes.around(w, m.at.x, m.at.y, m.at.z, 4.2)) {
                    if (t == owner || !SkillShapes.isTarget(t)) continue;
                    DamageNumbers.markElement(t, fx);
                    t.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)owner, (Entity)owner), m.dmg);
                    SkillStatus.applyElement(owner, t, m.el, m.dmg);
                }
            }
        }
        if (now % 100L == 0L && !MARKS.isEmpty()) {
            MARKS.entrySet().removeIf(en -> now > ((Mark)en.getValue()).until);
        }
    }

    private static EntityPlayerMP findPlayer(World w, UUID id) {
        EntityPlayer p = w.getPlayerEntityByUUID(id);
        return p instanceof EntityPlayerMP && !p.isDead ? (EntityPlayerMP)p : null;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID id = e.player.getUniqueID();
        DOMAINS.removeIf(d -> d.owner.equals(id));
        VORTICES.removeIf(v -> v.owner.equals(id));
        TURRETS.removeIf(t -> t.owner.equals(id));
        MIRAGES.removeIf(m -> m.owner.equals(id));
        String prefix = id.toString() + ":";
        MARKS.keySet().removeIf(k -> k.startsWith(prefix));
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload e) {
        if (!e.getWorld().isRemote && e.getWorld().provider.getDimension() == 0) {
            DOMAINS.clear();
            VORTICES.clear();
            TURRETS.clear();
            MIRAGES.clear();
            MARKS.clear();
        }
    }

    private static final class Mark {
        int stacks;
        long until;

        private Mark() {
        }
    }

    private static final class Mirage {
        final UUID owner;
        final int dim;
        final int el;
        final Vec3d at;
        final float dmg;
        final long until;

        Mirage(UUID owner, int dim, int el, Vec3d at, float dmg, long until) {
            this.owner = owner;
            this.dim = dim;
            this.el = el;
            this.at = at;
            this.dmg = dmg;
            this.until = until;
        }
    }

    private static final class Turret {
        final UUID owner;
        final int dim;
        final int el;
        final Vec3d at;
        final float dmg;
        final long until;
        long nextFire;

        Turret(UUID owner, int dim, int el, Vec3d at, float dmg, long until, long nextFire) {
            this.owner = owner;
            this.dim = dim;
            this.el = el;
            this.at = at;
            this.dmg = dmg;
            this.until = until;
            this.nextFire = nextFire;
        }
    }

    private static final class Vortex {
        final UUID owner;
        final int dim;
        final int el;
        final Vec3d at;
        final double radius;
        final float dmg;
        final long until;

        Vortex(UUID owner, int dim, int el, Vec3d at, double radius, float dmg, long until) {
            this.owner = owner;
            this.dim = dim;
            this.el = el;
            this.at = at;
            this.radius = radius;
            this.dmg = dmg;
            this.until = until;
        }
    }

    private static final class Domain {
        final UUID owner;
        final int dim;
        final int el;
        final Vec3d at;
        final double radius;
        long until;
        long resonanceCdUntil;

        Domain(UUID owner, int dim, int el, Vec3d at, double radius, long until) {
            this.owner = owner;
            this.dim = dim;
            this.el = el;
            this.at = at;
            this.radius = radius;
            this.until = until;
        }
    }
}

