package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Self test for 0.14.0 Domain Weave: validation, law points, shells, the new rules, events, upkeep and temporary terrain. */
final class DomainWeaveSelfTest {
    static BlockPos P;
    static final List<Entity> spawned = new ArrayList<Entity>();
    static ClanSelfTest.TP weaver;
    static SpellDomains.Exp d;
    static EntityUAZombie zIn, zDie;
    static EntityTippedArrow arrow;
    static float hpLow;
    static int ranBefore;
    static BlockPos chest;

    private DomainWeaveSelfTest() {
    }

    /** The test weave: a box shell with time, amplify, sanctuary, seal and an ice floor, and every event wired. */
    static SpellGraph weave() {
        SpellGraph g = new SpellGraph();
        g.name = "Glacier Court";
        SpellGraph.Node sh = g.add(SpellGraph.SHELL, 0, 0);
        sh.p[0] = 3;
        sh.p[1] = 8;
        sh.p[2] = 10;
        sh.p[3] = 2;
        SpellGraph.Node tf = g.add(SpellGraph.R_TIME, 0, 60);
        tf.p[0] = 30;
        tf.p[1] = 20;
        g.add(SpellGraph.R_AMPLIFY, 0, 100).p[0] = 20;
        g.add(SpellGraph.R_SANCTUARY, 0, 140).p[0] = 2;
        g.add(SpellGraph.R_SEAL, 0, 180);
        SpellGraph.Node te = g.add(SpellGraph.TERRAIN, 0, 220);
        te.p[0] = 1;
        te.p[1] = 3;
        int ex = g.nodes.size();
        g.add(SpellGraph.D_EXPAND, 150, 0);
        int shd = g.nodes.size();
        g.add(SpellGraph.SHIELD, 280, 0);
        g.link(ex, 0, shd, 0);
        int en = g.nodes.size();
        g.add(SpellGraph.D_ENTER, 150, 60);
        int st = g.nodes.size();
        g.add(SpellGraph.STATUSA, 280, 60).p[0] = 1;
        g.link(en, 0, st, 0);
        g.link(en, 1, st, 1);
        int pu = g.nodes.size();
        g.add(SpellGraph.D_PULSE, 150, 120).p[0] = 1;
        int ce = g.nodes.size();
        g.add(SpellGraph.D_CENTER, 150, 170);
        int fe = g.nodes.size();
        SpellGraph.Node each = g.add(SpellGraph.FOR_EACH, 280, 120);
        each.p[0] = 10;
        each.p[1] = 3;
        int dm = g.nodes.size();
        g.add(SpellGraph.DAMAGE, 400, 120).p[0] = 3;
        g.link(pu, 0, fe, 0);
        g.link(ce, 0, fe, 1);
        g.link(fe, 0, dm, 0);
        g.link(fe, 2, dm, 1);
        g.add(SpellGraph.D_DIES, 150, 220);
        g.add(SpellGraph.D_HURT, 150, 260);
        g.add(SpellGraph.D_COLLAPSE, 150, 300);
        return g;
    }

    static SpellDomains.Exp fake(int shape) {
        SpellDomains.Exp e = new SpellDomains.Exp();
        e.at = new Vec3d(0.0, 64.0, 0.0);
        e.radius = 10.0;
        e.rules.shape = shape;
        return e;
    }

    static void tickTerrain(World w, int times) {
        for (int i = 0; i < times; ++i) {
            DomainTerrain.onWorldTick(new TickEvent.WorldTickEvent(net.minecraftforge.fml.relauncher.Side.SERVER, TickEvent.Phase.END, w));
        }
    }

    static int count(World w, BlockPos c, int rad, net.minecraft.block.Block b) {
        int n = 0;
        for (BlockPos p : BlockPos.getAllInBox(c.add(-rad, -2, -rad), c.add(rad, 6, rad))) {
            if (w.getBlockState(p).getBlock() == b) {
                ++n;
            }
        }
        return n;
    }

    static void run(ClanSelfTest.Run r) {
        spawned.clear();
        SpellDomains.LIVE.clear();
        // ---- validation and law points (pure graph checks)
        for (int i = 0; i < DomainTemplates.NAME.length; ++i) {
            SpellGraph t = DomainTemplates.build(i);
            String bad = t.checkDomain(200);
            if (bad != null || t.domainPoints() > 40) {
                r.check(false, "template " + DomainTemplates.NAME[i] + " is a valid weave at the top budget (" + bad + ", " + t.domainPoints() + " points)");
            }
        }
        r.check(true, "all " + DomainTemplates.NAME.length + " domain templates are valid weaves");
        SpellGraph sure = DomainTemplates.build(0);
        String over = sure.checkDomain(0);
        r.check(over != null && over.startsWith("Too many law points"), "a weave over its law points is refused (" + over + ")");
        SpellGraph bad1 = DomainTemplates.build(1);
        bad1.add(16, 300, 0);
        String b1 = bad1.checkDomain(200);
        r.check(b1 != null && b1.contains("cannot be used in a domain"), "spell-only nodes (Cast Spell) are refused in a domain (" + b1 + ")");
        SpellGraph spell = SpellSelfTest.spell(0, 0, 10);
        spell.add(SpellGraph.R_GRAVITY, 300, 0);
        String b2 = spell.check(60, 3);
        r.check(b2 != null && b2.contains("only works in a Domain Weave"), "domain nodes are refused in a spell (" + b2 + ")");
        SpellGraph two = DomainTemplates.build(1);
        two.add(SpellGraph.SHELL, 300, 0);
        String b3 = two.checkDomain(200);
        r.check(b3 != null && b3.startsWith("A domain needs exactly one Shell"), "exactly one Shell (" + b3 + ")");
        SpellGraph dup = DomainTemplates.build(1);
        dup.add(SpellGraph.R_GRAVITY, 300, 0);
        String b4 = dup.checkDomain(200);
        r.check(b4 != null && b4.startsWith("Only one Gravity"), "each rule at most once (" + b4 + ")");
        r.check(new SpellGraph().checkDomain(200) != null, "an empty graph is not a domain");
        // the five laws rebuilt from nodes match their built-in presets
        DomainRules s0 = DomainRules.of(DomainTemplates.build(0));
        DomainRules l0 = DomainRules.ofLaw(SpellDomains.SURE_HIT);
        DomainRules s1 = DomainRules.of(DomainTemplates.build(1));
        DomainRules l1 = DomainRules.ofLaw(SpellDomains.GRAVITY);
        DomainRules s3 = DomainRules.of(DomainTemplates.build(3));
        DomainRules s4 = DomainRules.of(DomainTemplates.build(4));
        r.check(s0.steer == l0.steer && s0.ghost && s0.ampOwner == l0.ampOwner && s0.reach == l0.reach, "the Sure-Hit template weaves the same rules as the law");
        r.check(s1.gravity == l1.gravity && s1.liftHeight == l1.liftHeight && Math.abs(s1.floatAmp - l1.floatAmp) < 1.0E-4f && s1.crash, "the Inverted Gravity template weaves the same rules as the law");
        r.check(s3.chain == 0.25f && s3.chainRadius == 4.0 && s4.pain == 0.5f && DomainRules.of(DomainTemplates.build(2)).catchShots, "Chain, Shared Pain and Orbit templates match their laws");
        // ---- shells: what is inside each shape
        SpellDomains.Exp sp = fake(0);
        SpellDomains.Exp dmS = fake(1);
        SpellDomains.Exp pl = fake(2);
        SpellDomains.Exp bx = fake(3);
        SpellDomains.Exp rg = fake(4);
        r.check(sp.inside(9, 64, 0, 0) && sp.inside(0, 73.5, 0, 0) && !sp.inside(0, 75, 0, 0), "sphere shell: the old cylinder test");
        r.check(dmS.inside(0, 63, 0, 0) && !dmS.inside(0, 61, 0, 0) && !dmS.inside(8, 70, 0, 0) && dmS.inside(5, 68, 0, 0), "dome shell: a half sphere above the floor");
        r.check(pl.inside(5, 64, 0, 0) && !pl.inside(7, 64, 0, 0) && pl.inside(0, 82, 0, 0) && !pl.inside(0, 85, 0, 0), "pillar shell: narrow and twice as tall");
        r.check(bx.inside(9, 64, 9, 0) && !bx.inside(0, 72, 0, 0) && !bx.inside(11, 64, 0, 0), "box shell: square corners count");
        r.check(!rg.inside(0, 64, 0, 0) && rg.inside(7, 64, 0, 0) && !rg.inside(7, 71, 0, 0), "ring shell: the heart is outside");
        boolean walls = true;
        for (SpellDomains.Exp e : new SpellDomains.Exp[]{sp, dmS, pl, bx, rg}) {
            walls &= e.holds(5.0, 64, 0, 0.5) && e.holds(5.0, 57, 0, 0.5) && !e.holds(5.0, 53, 0, 0.0) && !e.holds(16, 64, 0, 0.0) && !e.holds(5.0, 85, 0, 0.0);
        }
        r.check(walls && !sp.holds(8, 72, 0, 0.0), "every shell shape has a wall around, above and below; a slope inside is no way out");

        // ---- a weaver: a maxed sword, WPN 120 (40 law points)
        P = r.w.getTopSolidOrLiquidBlock(r.s.add(110, 0, -170));
        for (int dx = -14; dx <= 14; ++dx) {
            for (int dz = -14; dz <= 14; ++dz) {
                r.w.setBlockState(P.add(dx, -2, dz), Blocks.STONE.getDefaultState(), 2);
                r.w.setBlockState(P.add(dx, -1, dz), Blocks.GRASS.getDefaultState(), 2);
                for (int dy = 0; dy <= 8; ++dy) {
                    r.w.setBlockState(P.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
        for (Entity e : r.w.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(P.add(-16, -3, -16), P.add(16, 10, 16)))) {
            if (!(e instanceof EntityPlayer)) {
                e.setDead();
            }
        }
        chest = P.add(3, -1, 3);
        r.w.setBlockState(chest, Blocks.CHEST.getDefaultState(), 2);
        weaver = DomainSelfTest.tp(r, "DwWeaver", P, DomainSelfTest.sword(400000), 60, WeaponDps.WPN, WeaponDps.STR);
        Stats.data(weaver).setInteger("s" + WeaponDps.WPN, 120);
        r.check(SpellDomains.wovenSlots(weaver) == 1 && SpellDomains.weaveStat(weaver) == 120, "one maxed path: one weave slot, sized by WPN (" + SpellDomains.wovenSlots(weaver) + ", " + SpellDomains.weaveStat(weaver) + ")");
        SpellGraph g = weave();
        int pts = g.domainPoints();
        SpellDomains.saveWeave(weaver, 1, g.toNBT());
        r.check(SpellDomains.woven(weaver, 1) == null, "a locked weave slot cannot be saved");
        SpellGraph heavy = weave();
        heavy.add(SpellGraph.R_CHAIN, 0, 400).p[0] = 30;
        heavy.add(SpellGraph.R_PAIN, 0, 440).p[0] = 60;
        SpellDomains.saveWeave(weaver, 0, heavy.toNBT());
        r.check(SpellDomains.woven(weaver, 0) == null, "the server refuses a weave over its law points (" + heavy.domainPoints() + "/" + SpellGraph.domainBudget(120) + ")");
        SpellDomains.saveWeave(weaver, 0, g.toNBT());
        SpellGraph saved = SpellDomains.woven(weaver, 0);
        r.check(saved != null && "Glacier Court".equals(saved.name) && saved.nodes.size() == g.nodes.size(), "a valid weave is saved to slot 1 (" + pts + "/" + SpellGraph.domainBudget(120) + " points)");
        // Shift+Y: the five laws, then the woven domain, then back
        Stats.data(weaver).setInteger("ua_dom_law", 4);
        SkillNet.dispatchAct(weaver, 34, 1, "");
        int a1 = SpellDomains.law(weaver);
        SkillNet.dispatchAct(weaver, 34, 1, "");
        int a2 = SpellDomains.law(weaver);
        SkillNet.dispatchAct(weaver, 34, 10 + SpellDomains.WOVEN, "");
        r.check(a1 == SpellDomains.WOVEN && a2 == 0 && SpellDomains.law(weaver) == SpellDomains.WOVEN, "Shift+Y cycles into the woven domain and back (" + a1 + "," + a2 + ")");
        r.check(SpellDomains.hud(weaver).contains("Glacier Court"), "the HUD names the woven domain (" + SpellDomains.hud(weaver) + ")");
        // expand
        zIn = DomainSelfTest.z(r, weaver, 4.0, 0.0);
        zDie = DomainSelfTest.z(r, weaver, -4.0, 2.0);
        spawned.add(zIn);
        spawned.add(zDie);
        Power.setMana(weaver, Power.maxMana(weaver));
        Power.setFocus(weaver, Power.maxFocus(weaver));
        float poured = Power.mana(weaver);
        float pool = SpellDomains.pool(weaver) * (1.0f + 120 / 100.0f);
        r.check(SpellDomains.check(weaver) == null, "the weaver may expand (" + SpellDomains.check(weaver) + ")");
        d = SpellDomains.expandNow(weaver);
        r.check(d != null && d.g != null && "Glacier Court".equals(d.name()) && d.rules.shape == 3 && d.radius == 8.0 && d.until - d.started == 200L,
                "the woven domain opens with its own name, box shell, radius 8, 10 s");
        r.check(d != null && d.weight == pts && Math.abs(d.strength - pool * (1.0f - pts / 150.0f)) < pool * 0.01f, "law points weaken it in a clash (x" + String.format("%.2f", 1.0f - pts / 150.0f) + ")");
        long cd = SpellDomains.cooldownLeft(weaver);
        r.check(Math.abs(cd - (90L * 20L + pts * 30L)) <= 2L, "law points add 1.5 s of cooldown each (" + cd + " ticks)");
        r.check(d != null && Math.abs(d.reserve - poured * 0.3f) < 1.0f, "30% of the mana poured in is kept as the events' reserve (" + (d == null ? 0 : d.reserve) + ")");
        r.check(weaver.getAbsorptionAmount() > 0.0f, "On Expand runs at once (Shield on the weaver)");
        ranBefore = d == null ? 0 : d.ran;
        // Seal: a shot from an enemy inside fades
        arrow = new EntityTippedArrow(r.w, zIn);
        arrow.setPosition(zIn.posX, zIn.posY + 1.5, zIn.posZ);
        arrow.shoot(zIn, 0.0f, -90.0f, 0.0f, 1.5f, 0.0f);
        r.w.spawnEntity(arrow);
        weaver.setHealth(weaver.getMaxHealth() - 8.0f);
        hpLow = weaver.getHealth();
    }

    static void mid(ClanSelfTest.Run r) {
        if (d == null) {
            r.check(false, "the woven domain is open for the mid checks");
            return;
        }
        r.check(SpellDomains.LIVE.contains(d), "the woven domain is still open");
        r.check(d.seen.contains(zIn.getEntityId()) && d.ran > ranBefore, "Enemy Enters runs for an enemy caught inside (" + d.ran + " runs)");
        r.check(d.pulse >= 1, "Pulse runs every second (" + d.pulse + ")");
        r.check(zIn.isPotionActive(MobEffects.SLOWNESS) && weaver.isPotionActive(MobEffects.SPEED), "Time Flow: enemies slowed, the weaver hastened");
        float amp = DomainSelfTest.hurtEvent(zIn, DamageSource.GENERIC, 10.0f);
        r.check(Math.abs(amp - 12.0f) < 0.01f, "Amplify: enemies inside take +20% from anyone (" + amp + ")");
        r.check(weaver.getHealth() > hpLow, "Sanctuary heals players inside (" + hpLow + " -> " + weaver.getHealth() + ")");
        r.check(arrow.isDead, "Seal: an enemy's shot from inside fades at once");
        int ice = count(r.w, P, 9, Blocks.PACKED_ICE);
        r.check(ice > 100, "Terrain: an ice floor replaces the grass (" + ice + " blocks)");
        r.check(r.w.getBlockState(chest).getBlock() == Blocks.CHEST, "Terrain never touches a chest");
        BlockPos icePos = null;
        for (BlockPos p : BlockPos.getAllInBox(P.add(-6, -1, -6), P.add(6, -1, 6))) {
            if (r.w.getBlockState(p).getBlock() == Blocks.PACKED_ICE) {
                icePos = p.toImmutable();
                break;
            }
        }
        if (icePos != null) {
            BlockEvent.BreakEvent be = new BlockEvent.BreakEvent(r.w, icePos, r.w.getBlockState(icePos), weaver);
            DomainTerrain.onBreak(be);
            r.check(be.isCanceled(), "temporary terrain cannot be broken");
        } else {
            r.check(false, "temporary terrain cannot be broken (no ice found)");
        }
        // upkeep: no reserve, no mana: the event is skipped
        d.reserve = 0.0f;
        Power.setMana(weaver, 0.0f);
        int ran = d.ran;
        int skip = d.skipped;
        SpellDomains.runEvent(r.w, d, SpellGraph.D_PULSE, false, 1.0);
        r.check(d.ran == ran && d.skipped == skip + 1, "upkeep: with no reserve and no mana a pulse is skipped");
        Power.setMana(weaver, Power.maxMana(weaver));
        SpellDomains.runEvent(r.w, d, SpellGraph.D_PULSE, false, 1.0);
        // > not ==: the pulse may kill an enemy, which runs Enemy Dies Inside too
        r.check(d.ran > ran && Power.mana(weaver) < Power.maxMana(weaver), "upkeep: with mana it runs and pays from it (" + (d.ran - ran) + " runs)");
        // Ally Hurt and Enemy Dies
        ran = d.ran;
        DomainSelfTest.hurtEvent(weaver, DamageSource.GENERIC, 2.0f);
        r.check(d.ran == ran + 1, "Ally Hurt Inside runs when a player inside is hurt");
        ran = d.ran;
        EntityUAZombie zD = DomainSelfTest.z(r, weaver, -3.0, -3.0);
        spawned.add(zD);
        zD.setHealth(0.0f);
        SpellDomains.onDeath(new LivingDeathEvent(zD, DamageSource.GENERIC));
        r.check(d.ran == ran + 1, "Enemy Dies Inside runs when an enemy dies inside");
    }

    static void later(ClanSelfTest.Run r) {
        if (d == null) {
            return;
        }
        int ran = d.ran;
        long id = d.id;
        SpellDomains.end(r.w, d, false);
        r.check(!SpellDomains.LIVE.contains(d) && d.ran == ran + 1, "On Collapse runs as the domain closes");
        int ice = count(r.w, P, 9, Blocks.PACKED_ICE);
        int grass = count(r.w, P, 6, Blocks.GRASS);
        boolean left = false;
        for (DomainTerrain.Change c : DomainTerrain.data(r.w).list) {
            left |= c.dom == id;
        }
        r.check(ice == 0 && grass > 100 && !left, "closing puts every block back (" + ice + " ice left, " + grass + " grass)");
        // a crash: the domain is gone from memory but its blocks are still in the world data
        SpellDomains.Exp ghost = fake(0);
        ghost.id = 9_000_000L;
        ghost.dim = r.w.provider.getDimension();
        ghost.at = new Vec3d(P.getX() + 0.5, P.getY(), P.getZ() + 0.5);
        ghost.radius = 7.0;
        ghost.rules.terrain = 2;
        ghost.rules.density = 2;
        DomainTerrain.raise(r.w, ghost);
        tickTerrain(r.w, 4);
        int bricks = count(r.w, P, 8, Blocks.STONEBRICK);
        DomainTerrain.PENDING.clear();
        DomainTerrain.TEMP.clear();
        int back = DomainTerrain.restoreDim(r.w);
        int after = count(r.w, P, 8, Blocks.STONEBRICK);
        r.check(bricks > 10 && back >= bricks && after == 0, "after a crash, loading the world puts the terrain back (" + bricks + " pillars blocks, " + back + " restored)");
        // clearing a slot resets the choice
        SpellDomains.saveWeave(weaver, 0, new SpellGraph().toNBT());
        r.check(SpellDomains.woven(weaver, 0) == null && SpellDomains.law(weaver) == 0, "an empty save clears the weave slot and the choice falls back to Sure-Hit");
        for (Entity e : spawned) {
            e.setDead();
        }
        SpellDomains.reach(weaver, false);
        SpellDomains.EXTRA.remove(weaver);
        SpellDomains.LIVE.clear();
    }
}
