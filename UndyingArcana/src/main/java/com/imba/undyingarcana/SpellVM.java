/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.SkillStatus;
import com.imba.undyingarcana.SpellArts;
import com.imba.undyingarcana.SpellConstructs;
import com.imba.undyingarcana.SpellForge;
import com.imba.undyingarcana.SpellGraph;
import com.imba.undyingarcana.Stats;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class SpellVM {
    public static final int MAX_STEPS = 300;
    public static final int MAX_SHAPES = 24;
    public static final int MAX_DEPTH = 2;
    public static final int KILL_WINDOW = 200;
    private static final List<Run> ACTIVE = new ArrayList<Run>();
    static int nextCastId;

    private SpellVM() {
    }

    public static void cast(EntityPlayerMP p, int slot, SpellGraph g, float mult, Vec3d origin, Vec3d aim, Run parent) {
        SpellVM.cast(p, slot, g, mult, origin, aim, parent, 0);
    }

    public static void cast(EntityPlayerMP p, int slot, SpellGraph g, float mult, Vec3d origin, Vec3d aim, Run parent, int rings) {
        SpellVM.cast(p, slot, g, mult, origin, aim, parent, rings, null);
    }

    /** A cast whose power was frozen into a Spell Scroll: the reader's elements, cap and stats do not matter. */
    public static void cast(EntityPlayerMP p, int slot, SpellGraph g, float mult, Vec3d origin, Vec3d aim, Run parent, int rings, SpellScrolls.Frozen scroll) {
        net.minecraft.entity.player.EntityPlayer prevOwner = SkillServer.pushOwner(p);
        try {
            castOwn(p, slot, g, mult, origin, aim, parent, rings, scroll);
        }
        finally {
            SkillServer.popOwner(prevOwner);
        }
    }

        private static void castOwn(EntityPlayerMP p, int slot, SpellGraph g, float mult, Vec3d origin, Vec3d aim, Run parent, int rings, SpellScrolls.Frozen scroll) {
        Run root;
        Run r = new Run();
        r.scroll = parent != null ? parent.scroll : scroll;
        r.rings = parent != null ? parent.rings : rings;
        r.size = 1.0f + 0.1f * (float)r.rings;
        r.p = p;
        r.g = g;
        r.slot = slot;
        r.mult = mult;
        r.origin = origin;
        r.aim = aim != null ? aim : SkillShapes.aim(p, 24.0);
        if (parent == null) {
            r.restoreCap = restoreBudget;
            restoreBudget = 0.0f;
        }
        int n = r.depth = parent == null ? 0 : parent.depth + 1;
        r.root = parent == null ? null : (parent.root == null ? parent : parent.root);
        Run run = root = r.root == null ? r : r.root;
        if (slot >= 0 && slot < 6) {
            root.called[slot] = true;
        }
        long now = p.world.getTotalWorldTime();
        long extraWindow = 0L;
        for (SpellGraph.Node n2 : g.nodes) {
            if (n2.type != 2) continue;
            extraWindow = Math.max(extraWindow, (long)n2.p[0] * 2L * (long)n2.p[1]);
        }
        r.until = now + 200L + extraWindow;
        ACTIVE.removeIf(o -> now > o.until || o.p.isDead || o.p.hasDisconnected());
        ACTIVE.add(r);
        for (int i = 0; i < g.nodes.size(); ++i) {
            SpellGraph.Node n2;
            n2 = g.nodes.get(i);
            if (n2.type == 0) {
                Frame f = new Frame().with(i * 16 + 1, p).with(i * 16 + 2, r.aim);
                SpellVM.follow(r, f, i, 0);
                continue;
            }
            if (n2.type != 2) continue;
            int idx = i;
            int every = n2.p[0] * 2;
            int times = n2.p[1];
            SkillServer.repeat(every, every, times, k -> {
                if (!p.isDead && !p.hasDisconnected() && p.world == r.p.world) {
                    SpellVM.follow(r, new Frame().with(idx * 16 + 1, (double)k), idx, 0);
                }
            });
        }
    }

    /** Runs one event node of a Domain Weave: outs[k] is the value of the event's output k + 1. */
    static void runDomain(EntityPlayerMP p, SpellDomains.Exp d, int node, Object... outs) {
        net.minecraft.entity.player.EntityPlayer prevOwner = SkillServer.pushOwner(p);
        try {
            Run r = new Run();
            r.p = p;
            r.g = d.g;
            r.slot = -1;
            r.dom = d;
            r.aim = SkillShapes.aim(p, 16.0);
            r.until = p.world.getTotalWorldTime() + 200L;
            Frame f = new Frame();
            for (int k = 0; k < outs.length; ++k) {
                if (outs[k] != null) {
                    f = f.with(node * 16 + k + 1, outs[k]);
                }
            }
            SpellVM.follow(r, f, node, 0);
        }
        finally {
            SkillServer.popOwner(prevOwner);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getEntityLiving() instanceof EntityPlayerMP) || e.getAmount() <= 0.0f) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)e.getEntityLiving();
        if (!Stats.on(p.world) || !Magic.hasGrimoire(p) || p.isDead || p.isSpectator()) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        long now = p.world.getTotalWorldTime();
        ACTIVE.removeIf(o -> now > o.until || o.p.isDead || o.p.hasDisconnected());
        int open = Magic.spellSlots(p);
        int fire = Magic.triggerSlots(p, open, 8);
        if (fire == 0) {
            return;
        }
        for (int slot = 0; slot < open; ++slot) {
            if ((fire >> slot & 1) == 0) continue;
            SpellGraph g = Magic.graph(p, slot);
            ArrayList<Integer> hurtNodes = new ArrayList<Integer>();
            for (int i = 0; i < g.nodes.size(); ++i) {
                if (g.nodes.get((int)i).type != 3) continue;
                hurtNodes.add(i);
            }
            if (hurtNodes.isEmpty() || Magic.check(p, slot, g) != null || !Magic.payFor(p, slot, g, true)) continue;
            SpellVM.runTrigger(p, slot, g, hurtNodes, src, now);
        }
    }

    public static boolean onParry(EntityPlayerMP p, Entity src) {
        if (!Stats.on(p.world) || !Magic.hasGrimoire(p) || p.isDead || p.isSpectator()) {
            return false;
        }
        long now = p.world.getTotalWorldTime();
        ACTIVE.removeIf(o -> now > o.until || o.p.isDead || o.p.hasDisconnected());
        boolean fired = false;
        int open = Magic.spellSlots(p);
        int fire = Magic.triggerSlots(p, open, 40);
        if (fire == 0) {
            return false;
        }
        for (int slot = 0; slot < open; ++slot) {
            if ((fire >> slot & 1) == 0) continue;
            SpellGraph g = Magic.graph(p, slot);
            ArrayList<Integer> nodes = new ArrayList<Integer>();
            for (int i = 0; i < g.nodes.size(); ++i) {
                int t = g.nodes.get((int)i).type;
                if (t != 5 && t != 3) continue;
                nodes.add(i);
            }
            if (nodes.isEmpty() || Magic.check(p, slot, g) != null || !Magic.payFor(p, slot, g, true, 0.5f)) continue;
            Vec3d at = src != null ? new Vec3d(src.posX, src.posY + (double)src.height * 0.5, src.posZ) : SkillShapes.aim(p, 16.0);
            SpellVM.runTrigger(p, slot, g, nodes, src, at, now);
            fired = true;
        }
        return fired;
    }

    public static void onMeleeHit(EntityPlayerMP p, EntityLivingBase target, Vec3d hitPos) {
        if (!Stats.on(p.world) || !Magic.hasGrimoire(p) || p.isDead || p.isSpectator() || target == null) {
            return;
        }
        long now = p.world.getTotalWorldTime();
        ACTIVE.removeIf(o -> now > o.until || o.p.isDead || o.p.hasDisconnected());
        int open = Magic.spellSlots(p);
        int fire = Magic.triggerSlots(p, open, 16);
        if (fire == 0) {
            return;
        }
        for (int slot = 0; slot < open; ++slot) {
            if ((fire >> slot & 1) == 0) continue;
            SpellGraph g = Magic.graph(p, slot);
            ArrayList<Integer> nodes = new ArrayList<Integer>();
            for (int i = 0; i < g.nodes.size(); ++i) {
                if (g.nodes.get((int)i).type != 4) continue;
                nodes.add(i);
            }
            if (nodes.isEmpty() || Magic.check(p, slot, g) != null || !Magic.payFor(p, slot, g, true, 0.5f)) continue;
            SpellVM.runTrigger(p, slot, g, nodes, target, hitPos, now);
        }
    }

    public static void onDodge(EntityPlayerMP p, Vec3d fromPos) {
        if (!Stats.on(p.world) || !Magic.hasGrimoire(p) || p.isDead || p.isSpectator() || fromPos == null) {
            return;
        }
        long now = p.world.getTotalWorldTime();
        ACTIVE.removeIf(o -> now > o.until || o.p.isDead || o.p.hasDisconnected());
        int open = Magic.spellSlots(p);
        int fire = Magic.triggerSlots(p, open, 64);
        if (fire == 0) {
            return;
        }
        for (int slot = 0; slot < open; ++slot) {
            if ((fire >> slot & 1) == 0) continue;
            SpellGraph g = Magic.graph(p, slot);
            ArrayList<Integer> nodes = new ArrayList<Integer>();
            for (int i = 0; i < g.nodes.size(); ++i) {
                if (g.nodes.get((int)i).type != 6) continue;
                nodes.add(i);
            }
            if (nodes.isEmpty() || Magic.check(p, slot, g) != null || !Magic.payFor(p, slot, g, true, 0.5f)) continue;
            Run r = new Run();
            r.p = p;
            r.g = g;
            r.slot = slot;
            r.called[slot] = true;
            r.mult = Magic.masteryMult(p, slot);
            r.aim = fromPos;
            r.until = now + 200L;
            ACTIVE.add(r);
            Iterator iterator = nodes.iterator();
            while (iterator.hasNext()) {
                int at = (Integer)iterator.next();
                Frame f = new Frame().with(at * 16 + 1, fromPos);
                SpellVM.follow(r, f, at, 0);
            }
        }
    }

    private static void runTrigger(EntityPlayerMP p, int slot, SpellGraph g, List<Integer> nodes, Entity src, long now) {
        Vec3d at = src != null ? new Vec3d(src.posX, src.posY + (double)src.height * 0.5, src.posZ) : SkillShapes.aim(p, 16.0);
        SpellVM.runTrigger(p, slot, g, nodes, src, at, now);
    }

    private static void runTrigger(EntityPlayerMP p, int slot, SpellGraph g, List<Integer> nodes, Entity src, Vec3d hitPos, long now) {
        net.minecraft.entity.player.EntityPlayer prevOwner = SkillServer.pushOwner(p);
        try {
            runTriggerOwn(p, slot, g, nodes, src, hitPos, now);
        }
        finally {
            SkillServer.popOwner(prevOwner);
        }
    }

        private static void runTriggerOwn(EntityPlayerMP p, int slot, SpellGraph g, List<Integer> nodes, Entity src, Vec3d hitPos, long now) {
        Run r = new Run();
        r.p = p;
        r.g = g;
        r.slot = slot;
        r.called[slot] = true;
        r.mult = Magic.masteryMult(p, slot);
        r.restoreCap = restoreBudget;
        restoreBudget = 0.0f;
        r.aim = hitPos;
        r.until = now + 200L;
        ACTIVE.add(r);
        for (int at : nodes) {
            int type;
            Frame f = new Frame();
            if (src instanceof EntityLivingBase && src != p) {
                f = f.with(at * 16 + 1, src);
            }
            if ((type = g.nodes.get((int)at).type) == 4 || type == 5) {
                f = f.with(at * 16 + 2, hitPos);
            }
            SpellVM.follow(r, f, at, 0);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead.world.isRemote || ACTIVE.isEmpty()) {
            return;
        }
        long now = dead.world.getTotalWorldTime();
        ArrayList<Run> fire = new ArrayList<Run>();
        Iterator<Run> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Run r = it.next();
            if (now > r.until || r.p.isDead || r.p.hasDisconnected()) {
                it.remove();
                continue;
            }
            if (r.p.world != dead.world || !r.hurt.contains(dead.getEntityId())) continue;
            fire.add(r);
        }
        for (Run r : fire) {
            for (int i = 0; i < r.g.nodes.size(); ++i) {
                if (r.g.nodes.get((int)i).type != 1) continue;
                Frame f = new Frame().with(i * 16 + 1, dead).with(i * 16 + 2, SpellVM.center(dead));
                SpellVM.follow(r, f, i, 0);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        ACTIVE.removeIf(o -> o.p == e.player || o.p.getUniqueID().equals(e.player.getUniqueID()));
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload e) {
        if (!e.getWorld().isRemote && e.getWorld().provider.getDimension() == 0) {
            ACTIVE.clear();
            Magic.clearCache();
        }
    }

    static void follow(Run r, Frame f, int from, int op) {
        for (int j : r.g.next(from, op)) {
            SpellVM.exec(r, f, j);
        }
    }

    private static void exec(final Run r, final Frame f, final int i) {
        if (!r.budget()) {
            return;
        }
        SpellGraph.Node n = r.g.nodes.get(i);
        EntityPlayerMP p = r.p;
        switch (n.type) {
            case 10: {
                Object c = SpellVM.in(r, f, i, 1);
                SpellVM.follow(r, f, i, Boolean.TRUE.equals(c) ? 0 : 1);
                break;
            }
            case 11: {
                SpellVM.follow(r, f, i, p.getRNG().nextInt(100) < n.p[0] ? 0 : 1);
                break;
            }
            case 12: {
                int times = n.p[0];
                int gap = n.p[1];
                if (gap <= 0) {
                    for (int k2 = 0; k2 < times; ++k2) {
                        SpellVM.follow(r, f.with(i * 16 + 2, (double)k2), i, 0);
                    }
                    SpellVM.follow(r, f, i, 1);
                    break;
                }
                SkillServer.repeat(0, gap, times, k -> {
                    SpellVM.follow(r, f.with(i * 16 + 2, (double)k), i, 0);
                    if (k == times - 1) {
                        SpellVM.follow(r, f, i, 1);
                    }
                });
                break;
            }
            case 13: {
                Vec3d c = SpellVM.pos(SpellVM.in(r, f, i, 1), SpellVM.center(p));
                List<EntityLivingBase> l = SkillShapes.around(p.world, c.x, c.y, c.z, n.p[0]);
                l.sort((a, b) -> Double.compare(a.getDistanceSq(c.x, c.y, c.z), b.getDistanceSq(c.x, c.y, c.z)));
                for (int k3 = 0; k3 < l.size() && k3 < n.p[1]; ++k3) {
                    SpellVM.follow(r, f.with(i * 16 + 2, l.get(k3)), i, 0);
                }
                SpellVM.follow(r, f, i, 1);
                break;
            }
            case 14: {
                SkillServer.schedule(n.p[0] * 2, () -> SpellVM.follow(r, f, i, 0));
                break;
            }
            case 15: {
                SpellVM.follow(r, f, i, 0);
                SpellVM.follow(r, f, i, 1);
                SpellVM.follow(r, f, i, 2);
                break;
            }
            case 16: {
                Run root;
                int slot = n.p[0] - 1;
                Run run = root = r.root == null ? r : r.root;
                if (r.depth < 2 && slot >= 0 && slot < Magic.spellSlots(p) && !root.called[slot]) {
                    root.called[slot] = true;
                    SpellGraph g = Magic.graph(p, slot);
                    if (Magic.check(p, slot, g) == null && Magic.payFor(p, slot, g, false, 0.5f)) {
                        Vec3d from = SpellVM.pos(SpellVM.in(r, f, i, 1), null);
                        Vec3d to = SpellVM.pos(SpellVM.in(r, f, i, 2), null);
                        SpellVM.cast(p, slot, g, r.mult, from, to != null ? to : from, r);
                    }
                }
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 40: {
                SpellVM.shape(r, f, i, n);
                break;
            }
            case 48: {
                Run root;
                Run run = root = r.root == null ? r : r.root;
                if (++root.shapes <= 24) {
                    Vec3d at = SpellVM.pos(SpellVM.in(r, f, i, 1), r.aim);
                    Hooks h = new Hooks(){

                        @Override
                        public void onHit(EntityLivingBase t, Vec3d hitAt) {
                            r.hurt.add(t.getEntityId());
                            SpellVM.follow(r, f.with(i * 16 + 2, t), i, 1);
                        }

                        @Override
                        public void onEnd(Vec3d end) {
                            SpellVM.follow(r, f.with(i * 16 + 4, end), i, 3);
                        }
                    };
                    SpellArts.cast(p, n.p[0], r.slot, r.mult, at, h);
                }
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 41: {
                SkillCtx c;
                EntityLivingBase t = SpellVM.ent(SpellVM.in(r, f, i, 1));
                if (t != null && t != p && SkillShapes.isTarget(t) && (c = SpellVM.ctx(r, n.p[0])) != null) {
                    SkillStatus.addStatus(c, t, 3.0f);
                    Fx.at(p.world, 10, c.el, t.posX, t.posY + (double)t.height * 0.5, t.posZ, 0.6);
                    r.hurt.add(t.getEntityId());
                }
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 42: {
                EntityLivingBase t = SpellVM.ent(SpellVM.in(r, f, i, 1));
                SkillCtx c = SpellVM.ctx(r, 0);
                if (t != null && t != p && SkillShapes.isTarget(t) && c != null) {
                    c.status = "";
                    SkillShapes.damage(c, t, c.dmg(n.p[0], false), SkillShapes.hit());
                    Fx.at(p.world, 10, c.el, t.posX, t.posY + (double)t.height * 0.5, t.posZ, 0.5);
                    r.hurt.add(t.getEntityId());
                }
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 43: {
                EntityLivingBase t = SpellVM.ent(SpellVM.in(r, f, i, 1));
                if (t == null) {
                    t = p;
                }
                if (SpellVM.ally(p, t)) {
                    t.heal((float)n.p[0] * (1.0f + 0.01f * (float)Stats.stats(p)[1]));
                    Fx.on(t, 18, 12, 1.0, 0.0, 10);
                }
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 44: {
                EntityLivingBase t = SpellVM.ent(SpellVM.in(r, f, i, 1));
                if (t == null) {
                    t = p;
                }
                if (SpellVM.ally(p, t)) {
                    t.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, n.p[1] * 20, n.p[0] - 1, false, true));
                    Fx.on(t, 18, 5, 1.2, 0.0, 10);
                }
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 45: {
                Vec3d to = SpellVM.pos(SpellVM.in(r, f, i, 1), r.aim);
                SpellVM.blink(p, to, n.p[0]);
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 46: {
                EntityLivingBase t = SpellVM.ent(SpellVM.in(r, f, i, 1));
                if (t != null && t != p && SkillShapes.isTarget(t)) {
                    Vec3d from = SpellVM.pos(SpellVM.in(r, f, i, 2), SpellVM.center(p));
                    Vec3d d = new Vec3d(t.posX - from.x, 0.0, t.posZ - from.z);
                    if (d.lengthSquared() < 1.0E-4) {
                        d = new Vec3d(p.getLookVec().x, 0.0, p.getLookVec().z);
                    }
                    d = d.normalize().scale((double)n.p[0] * 0.18);
                    t.motionX += d.x;
                    t.motionZ += d.z;
                    t.motionY += (double)Math.abs(n.p[0]) * 0.03;
                    t.velocityChanged = true;
                }
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 47: {
                Vec3d at = SpellVM.pos(SpellVM.in(r, f, i, 1), r.aim);
                SkillCtx c = SpellVM.ctx(r, n.p[0]);
                Run zroot = r.root == null ? r : r.root;
                // lingering zones count toward the 24 shapes of one cast
                if (c != null && ++zroot.shapes <= 24) {
                    double rad = n.p[1];
                    float d = c.dmg(1.2, true);
                    Fx.send(p.world, 13, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, rad * 0.8, 0.0, n.p[2] * 20, -1);
                    SkillServer.repeat(0, 10, n.p[2] * 2, k -> {
                        for (EntityLivingBase t : SkillShapes.around(p.world, at.x, at.y, at.z, rad)) {
                            if (!SkillShapes.damage(c, t, d, SkillShapes.hit())) continue;
                            r.hurt.add(t.getEntityId());
                        }
                    });
                }
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 49: {
                Run root = r.root == null ? r : r.root;
                float give = Math.min((float)n.p[0], Math.min(30.0f, root.restoreCap) - root.restored);
                if (give > 0.0f) {
                    root.restored += give;
                    Power.setMana(p, Power.mana(p) + give);
                }
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 50: {
                EntityLivingBase t = SpellVM.ent(SpellVM.in(r, f, i, 1));
                if (t != null && t != p && SkillShapes.isTarget(t) && t.isEntityAlive() && p.getDistanceSq(t) <= 625.0) {
                    double px = p.posX;
                    double py = p.posY;
                    double pz = p.posZ;
                    double tx = t.posX;
                    double ty = t.posY;
                    double tz = t.posZ;
                    Fx.at(p.world, 7, 8, px, py + 0.8, pz, 1.4);
                    Fx.at(p.world, 7, 8, tx, ty + 0.8, tz, 1.4);
                    p.connection.setPlayerLocation(tx, ty, tz, p.rotationYaw, p.rotationPitch);
                    if (!(t instanceof EntityLSBoss)) {
                        t.setPositionAndUpdate(px, py, pz);
                    }
                    Fx.sound(p, "minecraft:entity.endermen.teleport", 0.9f, 1.25f);
                }
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 51: {
                Vec3d at = SpellVM.pos(SpellVM.in(r, f, i, 1), r.aim);
                SkillCtx c = SpellVM.ctx(r, n.p[0]);
                float d = c != null ? c.dmg(1.4, true) : 2.0f;
                SpellConstructs.spawnVortex(p, n.p[0], at, n.p[1], n.p[2], d);
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 52: {
                Vec3d at = SpellVM.pos(SpellVM.in(r, f, i, 1), r.aim);
                SkillCtx c = SpellVM.ctx(r, n.p[0]);
                float d = c != null ? c.dmg(4.2, true) : 5.0f;
                SpellConstructs.spawnTurret(p, n.p[0], at, n.p[1], d);
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 53: {
                boolean beneficial;
                EntityLivingBase t = SpellVM.ent(SpellVM.in(r, f, i, 1));
                if (t == null) {
                    t = p;
                }
                int eff = Math.max(0, Math.min(5, n.p[0]));
                int dur = Math.max(20, Math.min(300, n.p[1] * 20));
                boolean bl = beneficial = eff <= 2;
                if (beneficial && SpellVM.ally(p, t)) {
                    Potion pot = eff == 0 ? MobEffects.SPEED : (eff == 1 ? MobEffects.HASTE : MobEffects.INVISIBILITY);
                    t.addPotionEffect(new PotionEffect(pot, dur, eff == 2 ? 0 : 1, false, true));
                    Fx.on(t, 19, 12, 1.2, 0.0, 14);
                } else if (!beneficial && !SpellVM.ally(p, t)) {
                    Potion pot = eff == 3 ? MobEffects.SLOWNESS : (eff == 4 ? MobEffects.LEVITATION : MobEffects.BLINDNESS);
                    t.addPotionEffect(new PotionEffect(pot, eff == 4 ? Math.min(dur, 60) : dur, eff == 3 ? 2 : 0, false, true));
                    Fx.on(t, Fx.v(2, 2), 10, 1.2, 0.0, 12);
                }
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 54: {
                Vec3d at = SpellVM.pos(SpellVM.in(r, f, i, 1), new Vec3d(p.posX, p.posY, p.posZ));
                SpellConstructs.spawnDomain(p, n.p[0], at, n.p[1], n.p[2]);
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 55: {
                EntityLivingBase t = SpellVM.ent(SpellVM.in(r, f, i, 1));
                if (t != null && t != p && !SpellVM.ally(p, t) && SpellConstructs.addMark(p, t, n.p[0])) {
                    SpellVM.follow(r, f, i, 1);
                }
                SpellVM.follow(r, f, i, 0);
                break;
            }
            case 56: {
                Vec3d at = SpellVM.pos(SpellVM.in(r, f, i, 1), r.aim);
                SkillCtx c = SpellVM.ctx(r, n.p[0]);
                float d = c != null ? c.dmg(7.5, false) : 8.0f;
                SpellConstructs.spawnMirage(p, n.p[0], at, n.p[1], d);
                SpellVM.follow(r, f, i, 0);
                break;
            }
        }
    }

    private static void shape(final Run r, final Frame f, final int i, SpellGraph.Node n) {
        boolean self;
        Run root;
        EntityPlayerMP p = r.p;
        Run run = root = r.root == null ? r : r.root;
        if (++root.shapes > 24) {
            return;
        }
        Magic.Spell sp = SpellGraph.shapeSpell(n);
        sp.pw = Math.min(sp.pw, r.dom != null ? SpellDomains.powerCap(p) : (r.scroll != null ? r.scroll.cap : Magic.powerCap(p)));
        sp.sz = Math.min(sp.sz, Magic.SIZE_CAP);
        SkillCtx c = r.dom != null ? SpellDomains.prepare(p, sp, n.p[1], n.p[2]) : (r.scroll != null ? Magic.prepareScroll(p, sp, n.p[1], n.p[2], r.scroll) : Magic.prepareEl(p, r.slot, sp, n.p[1], n.p[2]));
        if (c == null) {
            return;
        }
        c.castId = r.castId();
        c.dmgMult *= r.mult;
        c.size = Math.min(c.size * r.size, 6.0f);
        c.breaker = sp.has(11);
        Vec3d from = SpellVM.pos(SpellVM.in(r, f, i, 1), r.origin);
        EntityLivingBase tgt = SpellVM.ent(SpellVM.in(r, f, i, 3));
        Vec3d to = tgt != null ? SpellVM.center(tgt) : SpellVM.pos(SpellVM.in(r, f, i, 2), null);
        boolean bl = self = sp.shape == 3 || sp.shape == 6 || sp.shape == 10 || sp.shape == 11 || sp.shape == 12 || sp.shape == 13;
        if (self && from == null) {
            to = null;
        }
        if (to == null && from != null) {
            to = r.aim;
        }
        if (from == null && to != null) {
            from = new Vec3d(p.posX, p.posY + (double)p.getEyeHeight() - 0.2, p.posZ);
        }
        int el = r.scroll != null || r.dom != null ? c.elId : (Magic.slotOf(p, n.p[1]) >= 0 ? n.p[1] : Magic.element(p, 0));
        int el2 = r.scroll != null || r.dom != null ? (n.p[2] >= 0 && n.p[2] < 8 ? n.p[2] : -1) : (n.p[2] >= 0 && Magic.slotOf(p, n.p[2]) >= 0 ? n.p[2] : -1);
        String e2 = el2 >= 0 && el2 != el ? Magic.ELEMENT[el2] : "";
        Hooks h = new Hooks(){

            @Override
            public void onHit(EntityLivingBase t, Vec3d at) {
                r.hurt.add(t.getEntityId());
                if (!r.masteryAwarded) {
                    r.masteryAwarded = true;
                    Magic.addMastery(r.p, r.slot);
                }
                SpellVM.follow(r, f.with(i * 16 + 2, t).with(i * 16 + 3, at), i, 1);
            }

            @Override
            public void onEnd(Vec3d at) {
                SpellVM.follow(r, f.with(i * 16 + 5, at), i, 4);
            }
        };
        SpellForge.castShape(c, sp, e2, from, to, h);
        SpellVM.follow(r, f, i, 0);
    }

    private static SkillCtx ctx(Run r, int element) {
        Magic.Spell s = new Magic.Spell();
        s.shape = 0;
        SkillCtx c = r.dom != null ? SpellDomains.prepare(r.p, s, element, -1) : (r.scroll != null ? Magic.prepareScroll(r.p, s, element, -1, r.scroll) : Magic.prepareEl(r.p, r.slot, s, element, -1));
        if (c != null) {
            c.dmgMult *= r.mult;
            c.castId = r.castId();
        }
        return c;
    }

    static Object in(Run r, Frame f, int i, int k) {
        int l = r.g.nodes.get((int)i).link[k];
        if (l < 0) {
            return null;
        }
        int sz = r.g.nodes.size();
        return SpellVM.value(r, f, l / 16, l % 16, 0, new boolean[sz], new boolean[sz], new Object[sz]);
    }

    private static Object value(Run r, Frame f, int src, int op, int depth, boolean[] visiting, boolean[] done, Object[] memo) {
        if (depth > 24 || src < 0 || src >= r.g.nodes.size()) {
            return null;
        }
        SpellGraph.Node n = r.g.nodes.get(src);
        if (n.def().cat != 2) {
            return f.v.get(src * 16 + op);
        }
        if (done[src]) {
            return memo[src];
        }
        if (visiting[src] || !r.budget()) {
            return null;
        }
        visiting[src] = true;
        Object out = SpellVM.evalValue(r, f, src, n, depth, visiting, done, memo);
        visiting[src] = false;
        done[src] = true;
        memo[src] = out;
        return out;
    }

    private static Object evalValue(Run r, Frame f, int src, SpellGraph.Node n, int depth, boolean[] visiting, boolean[] done, Object[] memo) {
        EntityPlayerMP p = r.p;
        switch (n.type) {
            case 20: {
                return p;
            }
            case 21: {
                return SkillShapes.aim(p, n.p[0]);
            }
            case 22: {
                EntityLivingBase t = SpellVM.ent(SpellVM.arg(r, f, src, 0, depth, visiting, done, memo));
                return t == null ? null : SpellVM.center(t);
            }
            case 23: {
                Vec3d c = SpellVM.pos(SpellVM.arg(r, f, src, 0, depth, visiting, done, memo), SpellVM.center(p));
                EntityLivingBase skip = SpellVM.ent(SpellVM.arg(r, f, src, 1, depth, visiting, done, memo));
                EntityLivingBase best = null;
                double bd = Double.MAX_VALUE;
                for (EntityLivingBase t : SkillShapes.around(p.world, c.x, c.y, c.z, n.p[0])) {
                    double q = t.getDistanceSq(c.x, c.y, c.z);
                    if (t == skip || !(q < bd)) continue;
                    bd = q;
                    best = t;
                }
                return best;
            }
            case 24: {
                EntityLivingBase t = SpellVM.ent(SpellVM.arg(r, f, src, 0, depth, visiting, done, memo));
                return t == null ? null : Double.valueOf(t.getHealth() * 100.0f / Math.max(1.0f, t.getMaxHealth()));
            }
            case 25: {
                Vec3d a = SpellVM.pos(SpellVM.arg(r, f, src, 0, depth, visiting, done, memo), SpellVM.center(p));
                Vec3d b = SpellVM.pos(SpellVM.arg(r, f, src, 1, depth, visiting, done, memo), SpellVM.center(p));
                return a.distanceTo(b);
            }
            case 26: {
                EntityLivingBase t = SpellVM.ent(SpellVM.arg(r, f, src, 0, depth, visiting, done, memo));
                return t != null && SkillStatus.is(t, n.p[0]);
            }
            case 27: {
                Vec3d c = SpellVM.pos(SpellVM.arg(r, f, src, 0, depth, visiting, done, memo), SpellVM.center(p));
                return (double)SkillShapes.around(p.world, c.x, c.y, c.z, n.p[0]).size();
            }
            case 28: {
                return (double)(Power.mana(p) * 100.0f / (float)Math.max(1, Power.maxMana(p)));
            }
            case 29: {
                return (double)n.p[0];
            }
            case 30: {
                Double a = SpellVM.num(SpellVM.arg(r, f, src, 0, depth, visiting, done, memo));
                Double b = SpellVM.num(SpellVM.arg(r, f, src, 1, depth, visiting, done, memo));
                if (a == null) {
                    return false;
                }
                double bb = b == null ? (double)n.p[1] : b;
                switch (n.p[0]) {
                    case 0: {
                        return a < bb;
                    }
                    case 1: {
                        return a > bb;
                    }
                    case 2: {
                        return Math.abs(a - bb) < 0.5;
                    }
                    case 3: {
                        return a <= bb;
                    }
                }
                return a >= bb;
            }
            case 31: {
                Double a = SpellVM.num(SpellVM.arg(r, f, src, 0, depth, visiting, done, memo));
                Double b = SpellVM.num(SpellVM.arg(r, f, src, 1, depth, visiting, done, memo));
                double x = a == null ? 0.0 : a;
                double y = b == null ? 0.0 : b;
                switch (n.p[0]) {
                    case 0: {
                        return x + y;
                    }
                    case 1: {
                        return x - y;
                    }
                    case 2: {
                        return x * y;
                    }
                    case 3: {
                        return y == 0.0 ? 0.0 : x / y;
                    }
                    case 4: {
                        return Math.min(x, y);
                    }
                }
                return Math.max(x, y);
            }
            case 32: {
                boolean a = Boolean.TRUE.equals(SpellVM.arg(r, f, src, 0, depth, visiting, done, memo));
                boolean b = Boolean.TRUE.equals(SpellVM.arg(r, f, src, 1, depth, visiting, done, memo));
                return n.p[0] == 0 ? a && b : (n.p[0] == 1 ? a || b : !a);
            }
            case 33: {
                return (double)p.getRNG().nextInt(101);
            }
            case 34: {
                switch (n.p[0]) {
                    case 0: {
                        return !p.world.isDaytime();
                    }
                    case 1: {
                        return p.world.isRaining();
                    }
                    case 2: {
                        return p.isSneaking();
                    }
                    case 3: {
                        return p.isInWater();
                    }
                    case 4: {
                        return p.onGround;
                    }
                }
                return p.getHealth() < p.getMaxHealth() * 0.5f;
            }
            case 35: {
                EntityLivingBase t = SpellVM.ent(SpellVM.arg(r, f, src, 0, depth, visiting, done, memo));
                return t != null && (!t.isNonBoss() || t instanceof EntityLSBoss);
            }
            case 37: {
                Run root = r.root == null ? r : r.root;
                return (double)Math.max(r.rings, root.rings);
            }
            case 70: {
                return r.dom != null ? r.dom.at : SpellVM.center(p);
            }
            case 71: {
                return r.dom != null ? (double)Math.max(0L, r.dom.until - p.world.getTotalWorldTime()) / 20.0 : 0.0;
            }
            case 72: {
                return r.dom != null ? (double)SpellDomains.targets(p.world, r.dom).size() : 0.0;
            }
            case 73: {
                return r.dom != null ? (double)r.dom.strength : 0.0;
            }
            case 36: {
                Vec3d a = SpellVM.pos(SpellVM.arg(r, f, src, 0, depth, visiting, done, memo), SpellVM.center(p));
                Vec3d look = p.getLookVec();
                Vec3d h = new Vec3d(look.x, 0.0, look.z);
                h = h.lengthSquared() < 1.0E-4 ? new Vec3d(0.0, 0.0, 0.0) : h.normalize();
                return a.addVector(h.x * (double)n.p[1], n.p[0], h.z * (double)n.p[1]);
            }
        }
        return null;
    }

    private static Object arg(Run r, Frame f, int node, int k, int depth, boolean[] visiting, boolean[] done, Object[] memo) {
        int l = r.g.nodes.get((int)node).link[k];
        return l < 0 ? null : SpellVM.value(r, f, l / 16, l % 16, depth + 1, visiting, done, memo);
    }

    static Vec3d center(Entity e) {
        return new Vec3d(e.posX, e.posY + (double)e.height * 0.5, e.posZ);
    }

    private static EntityLivingBase ent(Object o) {
        return o instanceof EntityLivingBase && !((EntityLivingBase)o).isDead ? (EntityLivingBase)o : null;
    }

    private static Vec3d pos(Object o, Vec3d def) {
        if (o instanceof Vec3d) {
            return (Vec3d)o;
        }
        if (o instanceof EntityLivingBase) {
            return SpellVM.center((EntityLivingBase)o);
        }
        return def;
    }

    private static Double num(Object o) {
        return o instanceof Double ? (Double)o : null;
    }

    private static boolean ally(EntityPlayer p, EntityLivingBase t) {
        return t == p || t instanceof EntityPlayer || !(t instanceof IMob) && t instanceof EntityTameable && ((EntityTameable)t).isOwner(p);
    }

    private static void blink(EntityPlayerMP p, Vec3d to, int max) {
        Vec3d from = new Vec3d(p.posX, p.posY, p.posZ);
        Vec3d d = new Vec3d(to.x - from.x, 0.0, to.z - from.z);
        double len = Math.min((double)max, d.lengthVector());
        if (len < 0.5) {
            return;
        }
        d = d.normalize();
        Vec3d best = null;
        for (double s = 0.5; s <= len; s += 0.5) {
            Vec3d at = from.add(d.scale(s));
            BlockPos b = new BlockPos(at.x, at.y + 0.1, at.z);
            if (!p.world.isAirBlock(b) && p.world.getBlockState(b).getMaterial().blocksMovement() || !p.world.isAirBlock(b.up()) && p.world.getBlockState(b.up()).getMaterial().blocksMovement()) break;
            best = at;
        }
        if (best != null) {
            Fx.send(p.world, 9, 10, from.x, from.y, from.z, best.x, best.y, best.z, 0.0, 0.0, 4, -1);
            p.setPositionAndUpdate(best.x, best.y, best.z);
            p.fallDistance = 0.0f;
        }
    }

    static final class Frame {
        final Map<Integer, Object> v = new HashMap<Integer, Object>();

        Frame() {
        }

        Frame with(int key, Object o) {
            Frame f = new Frame();
            f.v.putAll(this.v);
            f.v.put(key, o);
            return f;
        }
    }

    /** Set by Magic.payFor to the mana just paid; the next root cast or trigger takes it as its Restore Mana cap. */
    static float restoreBudget;

    static final class Run {
        EntityPlayerMP p;
        SpellGraph g;
        int slot;
        int depth;
        int steps;
        int shapes;
        int rings;
        float mult = 1.0f;
        float restored;
        /** Mana the player really paid for this root cast: Restore Mana never gives back more. */
        float restoreCap;
        float size = 1.0f;
        Vec3d origin;
        Vec3d aim;
        long until;
        final Set<Integer> hurt = new HashSet<Integer>();
        final boolean[] called = new boolean[6];
        boolean masteryAwarded;
        Run root;
        int castId;
        SpellScrolls.Frozen scroll;
        /** Set when a Domain Weave event runs this graph. */
        SpellDomains.Exp dom;

        Run() {
        }

        /** One id per root cast, shared by every shape and trigger it spawns. */
        int castId() {
            Run r = this.root == null ? this : this.root;
            if (r.castId == 0) {
                r.castId = ++nextCastId;
            }
            return r.castId;
        }

        boolean budget() {
            Run r = this.root == null ? this : this.root;
            return ++r.steps <= 300 && !this.p.isDead && !this.p.hasDisconnected();
        }
    }

    public static interface Hooks {
        public void onHit(EntityLivingBase var1, Vec3d var2);

        public void onEnd(Vec3d var1);
    }
}

