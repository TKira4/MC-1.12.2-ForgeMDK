package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/** Self test for 0.9.0: horde adaptation (per player) and the Mirror Lich (copying, replayed shapes, Ultimate, reflection, sigil, loot). */
final class AdaptSelfTest {
    static final int FIRE = 0, ICE = 1, LIGHTNING = 2, WIND = 3, EARTH = 4, SHADOW = 5, HOLY = 6, POISON = 7;
    /** Replayed shapes checked one by one: shape, element, and the status the element must leave. The last row is the Ultimate. */
    static final int[][] SEQ = new int[][]{
            {MirrorCast.BOLT, FIRE}, {MirrorCast.BEAM, ICE}, {MirrorCast.CHAIN, LIGHTNING}, {MirrorCast.METEOR, EARTH},
            {MirrorCast.NOVA, SHADOW}, {MirrorCast.BLINK, POISON}, {MirrorCast.BLAST, HOLY}, {MirrorCast.METEOR, FIRE}};

    static EntityMirrorLich lich;
    static ClanSelfTest.TP a;
    static ClanSelfTest.TP b;
    static EntityUAZombie z;
    static double lx, ly, lz;
    static double ax, ay, az;
    static float hpA, hpB, hpZ;
    static final List<ClanSelfTest.TP> tps = new ArrayList<>();
    static final List<EntityUAZombie> zs = new ArrayList<>();

    private AdaptSelfTest() {
    }

    // ------------------------------------------------------------ helpers

    static BlockPos stand(ClanSelfTest.Run r, BlockPos p) {
        return r.w.getTopSolidOrLiquidBlock(p);
    }

    static ClanSelfTest.TP tp(ClanSelfTest.Run r, String name, BlockPos at, boolean world) {
        ClanSelfTest.TP p = SpellSelfTest.mage(r, name, at, false);
        p.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -90.0f, 0.0f);
        p.rotationYawHead = -90.0f;
        if (world) {
            p.makeVulnerable(1000.0f);
            r.w.spawnEntity(p);
        }
        tps.add(p);
        return p;
    }

    /** The damage a hit of 10 would deal after the horde hooks, with the given spell context (null = weapon hit). */
    static float hurt(ClanSelfTest.TP p, EntityLivingBase t, SkillCtx c) {
        SkillCtx prev = SpellHit.current;
        SpellHit.current = c;
        try {
            LivingHurtEvent ev = new LivingHurtEvent(t, DamageSource.causePlayerDamage(p), 10.0f);
            ZombieDirector.onHurt(ev);
            return ev.getAmount();
        } finally {
            SpellHit.current = prev;
        }
    }

    static EntityUAZombie zombie(ClanSelfTest.Run r, ClanSelfTest.TP p, double dx) {
        EntityUAZombie e = SpellSelfTest.zombie(r, p, dx, 0.0);
        zs.add(e);
        return e;
    }

    static boolean near(float a, float b, float tol) {
        return Math.abs(a - b) <= tol;
    }

    static void reset(ClanSelfTest.TP p, double x, double y, double z) {
        p.clearActivePotions();
        p.extinguish();
        p.setHealth(p.getMaxHealth());
        p.hurtResistantTime = 0;
        p.motionX = p.motionY = p.motionZ = 0.0;
        p.setPosition(x, y, z);
    }

    static boolean has(ClanSelfTest.TP p, Potion pot, int amp) {
        return p.isPotionActive(pot) && p.getActivePotionEffect(pot).getAmplifier() >= amp;
    }

    // ------------------------------------------------------------ main step

    static void run(ClanSelfTest.Run r) {
        tps.clear();
        zs.clear();
        adaptation(r);
        mirror(r);
        start(r, 0);
    }

    static void adaptation(ClanSelfTest.Run r) {
        BlockPos A = r.s.add(10, 0, -60);
        ClanSelfTest.TP ad = tp(r, "AdIce", A, false);
        ClanSelfTest.TP fresh = tp(r, "AdFresh", A.add(0, 0, 3), false);
        EntityUAZombie z0 = zombie(r, ad, 3.0);
        // C1: a big share of one element -> level II, counter element +20%
        Adaptation.record(SpellSelfTest.ctx(ad, ICE, 9001), z0, 3000.0f);
        Adaptation.record(SpellSelfTest.ctx(ad, FIRE, 9002), z0, 1500.0f);
        int st = Adaptation.state(ad);
        r.check(st == ICE * 4 + 2 && Adaptation.element(st) == ICE && Adaptation.level(st) == 2,
                "3000 Ice + 1500 Fire spell damage -> horde adapts to Ice II (state " + st + ", HUD byte " + (byte)st + ")");
        r.check(near(Adaptation.mult(ad, ICE), 0.7f, 0.001f) && near(Adaptation.mult(ad, FIRE), 1.2f, 0.001f) && Adaptation.mult(ad, LIGHTNING) == 1.0f,
                "Ice II: Ice x" + Adaptation.mult(ad, ICE) + ", counter Fire x" + Adaptation.mult(ad, FIRE) + ", Lightning x" + Adaptation.mult(ad, LIGHTNING));
        // C2: measured on the real hurt hook against a player with no adaptation
        float base = hurt(fresh, zombie(r, fresh, 3.0), SpellSelfTest.ctx(fresh, ICE, 9003));
        float ice = hurt(ad, zombie(r, ad, 4.0), SpellSelfTest.ctx(ad, ICE, 9004));
        float baseF = hurt(fresh, zombie(r, fresh, 5.0), SpellSelfTest.ctx(fresh, FIRE, 9005));
        float fire = hurt(ad, zombie(r, ad, 5.0), SpellSelfTest.ctx(ad, FIRE, 9006));
        float baseW = hurt(fresh, zombie(r, fresh, 6.0), null);
        float wpn = hurt(ad, zombie(r, ad, 6.0), null);
        r.check(base > 0.0f && near(ice / base, 0.7f, 0.02f), "zombie hurt hook: adapted Ice spell does 70% (" + ice + " vs " + base + ")");
        r.check(baseF > 0.0f && near(fire / baseF, 1.2f, 0.02f), "zombie hurt hook: counter Fire spell does 120% (" + fire + " vs " + baseF + ")");
        r.check(baseW > 0.0f && near(wpn, baseW, 0.001f), "weapon hits ignore adaptation (" + wpn + " vs " + baseW + ")");
        // C3: per player: someone else's Ice is untouched
        r.check(Adaptation.state(fresh) == 0 && Adaptation.mult(fresh, ICE) == 1.0f, "adaptation is per player: another player's Ice is not resisted");
        // C4: too little damage, or weapon (non-magic) damage, never adapts
        ClanSelfTest.TP nov = tp(r, "AdNovice", A.add(0, 0, 6), false);
        Adaptation.record(SpellSelfTest.ctx(nov, FIRE, 9007), z0, 1000.0f);
        SkillCtx wc = SpellSelfTest.ctx(nov, FIRE, 0);
        wc.magic = false;
        Adaptation.record(wc, z0, 5000.0f);
        float[] nv = Adaptation.recent(nov);
        r.check(Adaptation.state(nov) == 0 && near(nv[FIRE], 1000.0f, 1.0f), "under 1500 spell damage no adaptation; weapon damage not counted (" + nv[FIRE] + ")");
        // C5: fading with the half-life
        ClanSelfTest.TP dec = tp(r, "AdDecay", A.add(0, 0, 9), false);
        Adaptation.record(SpellSelfTest.ctx(dec, ICE, 9008), z0, 3000.0f);
        Adaptation.record(SpellSelfTest.ctx(dec, FIRE, 9009), z0, 1500.0f);
        NBTTagCompound m = Magic.magicData(dec);
        long now = r.w.getTotalWorldTime();
        int hl = Balance.get().adaptHalfLife;
        m.setLong("adT", now - (long)hl);
        float[] one = Adaptation.recent(dec);
        int s1 = Adaptation.state(dec);
        m.setLong("adT", now - 2L * (long)hl);
        int s2 = Adaptation.state(dec);
        r.check(near(one[ICE], 1500.0f, 2.0f) && s1 == ICE * 4 + 2 && s2 == 0,
                "half-life: after 1 half-life Ice " + one[ICE] + " (still II), after 2 the horde forgets (state " + s2 + ")");
        r.check(Adaptation.describe(st).contains("Ice") && Adaptation.describe(st).contains("Fire"), "describe: " + Adaptation.describe(st));
        z0.setDead();
    }

    static void mirror(ClanSelfTest.Run r) {
        BlockPos P0 = stand(r, r.s.add(-20, 0, -90));
        // a flat, open arena: new worlds put trees and hills in the way of blinks and warning circles
        for (int dx = -6; dx <= 12; ++dx) {
            for (int dz = -8; dz <= 6; ++dz) {
                r.w.setBlockState(P0.add(dx, -1, dz), net.minecraft.init.Blocks.STONE.getDefaultState(), 2);
                for (int dy = 0; dy <= 10; ++dy) {
                    r.w.setBlockState(P0.add(dx, dy, dz), net.minecraft.init.Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
        // M1: sigil and registration
        EntityLSBoss boss = BossSigil.create(r.w, "mirror_lich");
        r.check(boss instanceof EntityMirrorLich, "Mirror Sigil creates the Mirror Lich (" + boss.getClass().getSimpleName() + ")");
        lich = (EntityMirrorLich)boss;
        lich.setLocationAndAngles(P0.getX() + 0.5, P0.getY(), P0.getZ() + 0.5, -90.0f, 0.0f);
        lich.setNoAI(true);
        r.w.spawnEntity(lich);
        lx = lich.posX;
        ly = lich.posY;
        lz = lich.posZ;
        ResourceLocation key = EntityList.getKey(lich);
        r.check(key != null && "undyingarcana:mirror_lich".equals(key.toString()) && "mirror_lich".equals(lich.bossId()) && lich.baseHealth() == 340.0,
                "Mirror Lich registered as " + key + ", HP base " + lich.baseHealth() + ", max HP " + lich.getMaxHealth());
        // M2: copying the most-cast spell
        BlockPos PA = P0.add(6, 0, 0);
        a = tp(r, "MlMeteor", PA, true);
        ax = a.posX;
        ay = a.posY;
        az = a.posZ;
        WeaponDps.stats(a, 30, WeaponDps.MAG, WeaponDps.WPN);
        SpellSelfTest.learn(a, FIRE);
        Magic.saveGraph(a, 0, SpellSelfTest.spell(MirrorCast.METEOR, FIRE, 20).toNBT());
        Magic.magicData(a).setInteger("mx0", 50);
        b = tp(r, "MlBolt", P0.add(6, 0, -3), true);
        WeaponDps.stats(b, 30, WeaponDps.MAG, WeaponDps.WPN);
        SpellSelfTest.learn(b, ICE);
        Magic.saveGraph(b, 0, SpellSelfTest.spell(MirrorCast.BOLT, ICE, 20).toNBT());
        Magic.magicData(b).setInteger("mx0", 10);
        lich.phase = 2;
        lich.copyNow();
        MirrorCast.Spell c1 = lich.copy;
        r.check(c1 != null && c1.shape == MirrorCast.METEOR && c1.el == FIRE && "MlMeteor".equals(c1.owner),
                "phase 2 copies the most-cast spell nearby (" + (c1 == null ? "none" : c1.owner + "'s " + c1.describe()) + ")");
        lich.phase = 3;
        lich.copyNow();
        MirrorCast.Spell c2 = lich.copy2;
        r.check(c2 != null && c2.shape == MirrorCast.BOLT && c2.el == ICE && "MlBolt".equals(c2.owner) && lich.copy == c1,
                "phase 3 copies a second spell (" + (c2 == null ? "none" : c2.owner + "'s " + c2.describe()) + ")");
        NBTTagCompound saved = new NBTTagCompound();
        lich.writeEntityToNBT(saved);
        MirrorCast.Spell back = MirrorCast.Spell.fromNBT(saved.getCompoundTag("MirrorCopy"));
        r.check(back != null && back.shape == c1.shape && back.el == c1.el && back.owner.equals(c1.owner), "copied spells survive a save");
        // M3: sigil conditions
        ClanSelfTest.TP none = tp(r, "MlNobody", P0.add(-40, 0, 0), false);
        r.check(!BossSigil.mirrorProblem(true, a).isEmpty() && BossSigil.mirrorProblem(false, a).isEmpty() && !BossSigil.mirrorProblem(false, none).isEmpty(),
                "Mirror Sigil: refused by day and without a spell cast 20 times; works at night for a 50-cast spell");
        // M4: reflection in phase 3 for copied elements only
        lich.copy = new MirrorCast.Spell("Fire Test", MirrorCast.BOLT, FIRE, -1, 20, 20, 0);
        lich.copy2 = null;
        float[] lost = new float[3];
        int[][] cases = new int[][]{{3, FIRE}, {3, LIGHTNING}, {2, FIRE}};
        for (int i = 0; i < 3; ++i) {
            lich.phase = cases[i][0];
            reset(a, ax, ay, az);
            SkillCtx c = SpellSelfTest.ctx(a, cases[i][1], 9100 + i);
            float h0 = a.getHealth();
            SkillCtx prev = SpellHit.current;
            SpellHit.current = c;
            try {
                lich.hurtResistantTime = 0;
                lich.attackEntityFrom(DamageSource.causePlayerDamage(a), 10.0f);
            } finally {
                SpellHit.current = prev;
            }
            lost[i] = h0 - a.getHealth();
        }
        r.check(lost[0] > 0.0f && lost[0] <= 3.01f && lost[1] == 0.0f && lost[2] == 0.0f,
                "phase 3 reflects 30% of a copied element back (Fire lost " + lost[0] + " of 10; uncopied Lightning " + lost[1] + "; phase 2 " + lost[2] + ")");
        r.check(a.lastStatus.contains("Reflected"), "reflection tells the caster (" + a.lastStatus + ")");
        // M5: adaptation also applies to bosses
        ClanSelfTest.TP fr = tp(r, "MlFresh", P0.add(-40, 0, 3), false);
        ClanSelfTest.TP ad = tp(r, "MlAdapted", P0.add(-40, 0, 6), false);
        Adaptation.record(SpellSelfTest.ctx(ad, ICE, 9200), lich, 3000.0f);
        Adaptation.record(SpellSelfTest.ctx(ad, FIRE, 9201), lich, 1500.0f);
        float bb = hurt(fr, lich, SpellSelfTest.ctx(fr, ICE, 9202));
        float ba = hurt(ad, lich, SpellSelfTest.ctx(ad, ICE, 9203));
        r.check(bb > 0.0f && near(ba / bb, 0.7f, 0.02f), "bosses use the caster's adaptation too (" + ba + " vs " + bb + ")");
        lich.setHealth(lich.getMaxHealth());
        // M6: Shield and Summon act at once
        int sh = lich.ticksExisted;
        MirrorCast.cast(lich, new MirrorCast.Spell("Shield", MirrorCast.SHIELD, HOLY, -1, 20, 20, 0), a, false);
        r.check(lich.shieldUntil >= sh + 99, "copied Shield: the lich takes 40% less for 5 s (until " + lich.shieldUntil + ", now " + sh + ")");
        reset(a, ax, ay, az);
        float hs = a.getHealth();
        lich.shieldUntil = -1;
        int before = lich.countNear(EntityUAZombie.class, 24.0);
        MirrorCast.cast(lich, new MirrorCast.Spell("Summon", MirrorCast.SUMMON, POISON, -1, 20, 20, 0), a, false);
        int after = lich.countNear(EntityUAZombie.class, 24.0);
        r.check(after == before + 2 && a.getHealth() == hs, "copied Summon raises 2 zombies (" + before + " -> " + after + ")");
        for (EntityUAZombie e : r.w.getEntitiesWithinAABB(EntityUAZombie.class, lich.getEntityBoundingBox().grow(24.0))) {
            e.setDead();
        }
        // the zombie standing next to the target in every replay: spells must never hurt it
        z = SpellSelfTest.zombie(r, ax, ay, az + 1.0);
        zs.add(z);
    }

    static MirrorCast.Spell seqSpell(int k) {
        int[] s = SEQ[k];
        return k == SEQ.length - 1 ? new MirrorCast.Spell("Mirror Ultimate", s[0], s[1], -1, 40, 30, 10)
                : new MirrorCast.Spell("Mirror " + Magic.SHAPE[s[0]], s[0], s[1], -1, 20, 20, 0);
    }

    static void start(ClanSelfTest.Run r, int k) {
        if (lich == null || !lich.isEntityAlive()) {
            r.check(false, "Mirror Lich alive for replay " + k);
            return;
        }
        lich.setPositionAndUpdate(lx, ly, lz);
        lich.rotationYaw = -90.0f;
        // stray night mobs must not hit the test players between checks
        for (net.minecraft.entity.monster.IMob mob : r.w.getEntitiesWithinAABB(net.minecraft.entity.EntityLiving.class, lich.getEntityBoundingBox().grow(32.0),
                e -> e instanceof net.minecraft.entity.monster.IMob && e != lich && e != z).toArray(new net.minecraft.entity.monster.IMob[0])) {
            ((net.minecraft.entity.Entity)mob).setDead();
        }
        reset(a, ax, ay, az);
        reset(b, b.posX, b.posY, b.posZ);
        z.setHealth(z.getMaxHealth());
        z.hurtResistantTime = 0;
        hpA = a.getHealth();
        hpB = b.getHealth();
        hpZ = z.getHealth();
        MirrorCast.Spell s = seqSpell(k);
        if (k == SEQ.length - 1) {
            lich.copy = s;
            lich.phase = 2;
            int ra = lich.ultReady;
            // a harmless 10-ring copy (Shield) shows the rule without hitting anyone
            MirrorCast.Spell ring = new MirrorCast.Spell("Ring Test", MirrorCast.SHIELD, ICE, -1, 20, 20, 10);
            lich.castCopy(ring, a);
            boolean noUltInP2 = lich.ultReady == ra;
            lich.phase = 3;
            int busy = lich.castCopy(s, a);
            int ready = lich.ultReady;
            lich.castCopy(ring, a);
            lich.shieldUntil = -1;
            r.check(noUltInP2 && busy >= 60 && ready == lich.age + EntityMirrorLich.ULT_COOLDOWN && lich.ultReady == ready,
                    "a copied 10-ring spell becomes the Ultimate in phase 3 only (warning " + busy + " ticks, next in " + (ready - lich.age) + ")");
            r.check(near(MirrorCast.mult(s, true), 2.0f * MirrorCast.mult(new MirrorCast.Spell("x", s.shape, s.el, -1, s.pw, s.sz, 0), false), 0.001f)
                    && MirrorCast.radius(s, true) > MirrorCast.radius(s, false), "the mirrored Ultimate hits x2 over a wider circle");
            return;
        }
        MirrorCast.cast(lich, s, a, false);
    }

    static void verify(ClanSelfTest.Run r, int k) {
        int[] s = SEQ[k];
        boolean status;
        switch (s[1]) {
            case FIRE: status = a.isBurning(); break;
            case ICE: status = has(a, MobEffects.SLOWNESS, 1); break;
            case LIGHTNING: status = has(a, MobEffects.SLOWNESS, 9) && a.isPotionActive(MobEffects.MINING_FATIGUE); break;
            case EARTH: status = a.isPotionActive(MobEffects.WEAKNESS); break;
            case SHADOW: status = a.isPotionActive(MobEffects.BLINDNESS) && a.isPotionActive(MobEffects.WITHER); break;
            case HOLY: status = a.isPotionActive(MobEffects.GLOWING); break;
            default: status = a.isPotionActive(MobEffects.POISON);
        }
        String name = (k == SEQ.length - 1 ? "Ultimate " : "") + Magic.SHAPE[s[0]] + " (" + Magic.ELEMENT_NAME[s[1]] + ")";
        boolean chainB = s[0] != MirrorCast.CHAIN || b.getHealth() < hpB;
        r.check(a.getHealth() < hpA && status && chainB, "mirrored " + name + " hits the player with its element (HP " + hpA + " -> " + a.getHealth()
                + (s[0] == MirrorCast.CHAIN ? ", chained to 2nd player " + hpB + " -> " + b.getHealth() : "") + ")");
        r.check(z.getHealth() == hpZ, "mirrored " + name + " spares the zombie beside the player (" + hpZ + " -> " + z.getHealth() + ")");
    }

    static void seq(ClanSelfTest.Run r, int k) {
        verify(r, k - 1);
        start(r, k);
    }

    static void end(ClanSelfTest.Run r) {
        verify(r, SEQ.length - 1);
        // the smoke run below throws everything at once: keep the test players out of it
        a.vulnerable = false;
        b.vulnerable = false;
        // every shape x element, normal and Ultimate, sets up without an exception
        int ok = 0;
        String err = "";
        try {
            for (int sh = 0; sh < Magic.SHAPE.length; ++sh) {
                for (int el = 0; el < 8; ++el) {
                    lich.setPositionAndUpdate(lx, ly, lz);
                    int busy = MirrorCast.cast(lich, new MirrorCast.Spell("Smoke", sh, el, (el + 3) % 8, 30, 25, sh % 6), a, false);
                    ok += busy > 0 ? 1 : 0;
                }
            }
            for (int el = 0; el < 8; ++el) {
                ok += MirrorCast.cast(lich, new MirrorCast.Spell("Smoke Ult", el * 2, el, -1, 30, 25, 10), a, true) > 0 ? 1 : 0;
            }
        } catch (RuntimeException e) {
            err = e.toString();
        }
        int want = Magic.SHAPE.length * 8 + 8;
        r.check(ok == want && err.isEmpty(), "all " + Magic.SHAPE.length + " shapes x 8 elements (+ 8 Ultimates) replay without errors (" + ok + "/" + want + " " + err + ")");
        // loot: a guaranteed Arcane Scroll
        AxisAlignedBB box = lich.getEntityBoundingBox().grow(4.0);
        for (EntityItem it : r.w.getEntitiesWithinAABB(EntityItem.class, box)) {
            it.setDead();
        }
        lich.dropFewItems(true, 0);
        int scrolls = 0;
        for (EntityItem it : r.w.getEntitiesWithinAABB(EntityItem.class, box)) {
            if (!it.isDead && it.getItem().getItem() == SpellArts.SCROLL) {
                scrolls += it.getItem().getCount();
            }
            it.setDead();
        }
        r.check(scrolls >= 1 && scrolls <= 2, "Mirror Lich drops 1-2 Arcane Scrolls (" + scrolls + ")");
    }

    static void cleanup(ClanSelfTest.Run r) {
        if (lich != null) {
            lich.setDead();
        }
        for (EntityUAZombie e : zs) {
            e.setDead();
        }
        if (lich != null) {
            for (EntityUAZombie e : r.w.getEntitiesWithinAABB(EntityUAZombie.class, lich.getEntityBoundingBox().grow(32.0))) {
                e.setDead();
            }
        }
        for (ClanSelfTest.TP p : tps) {
            if (r.w.playerEntities.contains(p)) {
                r.w.removeEntity(p);
            }
        }
        tps.clear();
        zs.clear();
        r.check(lich != null && !lich.isEntityAlive(), "Mirror Lich test cleaned up");
    }
}
