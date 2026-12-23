package com.imba.undyingarcana;

/** The training dummy: real parries and dodges, what it says about the timing, and that it never hurts or pays. */
final class TrainingSelfTest {
    private static ClanSelfTest.TP p;
    private static TrainingDummy.EntityDummy d;
    private static net.minecraft.world.World w;

    private TrainingSelfTest() {
    }

    private static void time(long t) {
        w.getWorldInfo().setWorldTotalTime(t);
    }

    /** One swing; the key goes down press ticks from the blow (0 and up = after it), as a packet would: before the clock moves. */
    private static int swing(boolean parry, int... press) {
        Power.setFocus(p, 100.0f);
        CombatActive.setParryHeld(p, false);
        d.lastResult = -1;
        p.setPosition(d.posX, d.posY, d.posZ + 2.0);
        long from = w.getTotalWorldTime();
        for (int i = 0; i < 160 && d.lastResult < 0; ++i) {
            long now = w.getTotalWorldTime();
            for (int k : press) {
                if (d.blowAt != 0L && now == d.blowAt + k) {
                    if (parry) {
                        CombatActive.setParryHeld(p, false);
                        CombatActive.setParryHeld(p, true);
                    } else {
                        p.onGround = true;
                        CombatActive.dodge(p, 1);
                    }
                }
            }
            time(now + 1L);
            d.train(now + 1L);
        }
        // the locks of this swing must be over before the next
        time(Math.max(w.getTotalWorldTime(), from) + 60L);
        return d.lastResult;
    }

    static void run(ClanSelfTest.Run r) {
        w = r.w;
        long clock = w.getTotalWorldTime();
        p = new ClanSelfTest.TP(r.w, "DummyPupil");
        p.getEntityData().removeTag("PlayerPersisted");
        p.inventory.clear();
        d = new TrainingDummy.EntityDummy(w);
        d.setPosition(r.s.getX() + 0.5, r.s.getY() + 1.0, r.s.getZ() + 0.5);
        p.setPosition(d.posX, d.posY, d.posZ + 2.0);
        p.makeVulnerable(20.0f);
        Tutorial.start(p);
        try {
            d.start(p, TrainingDummy.PARRY);
            float hp = p.getHealth();
            Power.setMana(p, 0.0f);
            int a = swing(true, -4);
            r.check(a == TrainingDummy.PARRIED && d.lastDelta == -4 && !d.red, "dummy: a key at the glint parries (" + a + ", " + d.lastDelta + ")");
            r.check(Power.mana(p) == 0.0f, "dummy: a parry on it gives no mana (" + Power.mana(p) + ")");
            a = swing(true, -CombatActive.PARRY_WINDOW);
            int b = swing(true, -1);
            r.check(a == TrainingDummy.PARRIED && b == TrainingDummy.PARRIED && d.streak == 3, "dummy: both ends of the window parry, three in a row (" + a + ", " + b + ", " + d.streak + ")");
            a = swing(true, -CombatActive.PARRY_WINDOW - 1);
            r.check(a == TrainingDummy.EARLY && d.streak == 0, "dummy: a tick sooner is too early (" + a + ", " + d.lastDelta + ")");
            a = swing(true, 0);
            r.check(a == TrainingDummy.LATE && d.lastDelta == 1, "dummy: right after the blow is too late (" + a + ", " + d.lastDelta + ")");
            a = swing(true, -15, -4);
            r.check(a == TrainingDummy.LOCKED, "dummy: a second press while the key is locked is told apart (" + a + ")");
            a = swing(true);
            r.check(a == TrainingDummy.NOTHING, "dummy: no key at all (" + a + ")");
            d.start(p, TrainingDummy.DODGE);
            a = swing(false, -4);
            r.check(a == TrainingDummy.DODGED && d.red, "dummy: a red blow is dodged (" + a + ")");
            a = swing(true, -4);
            r.check(a == TrainingDummy.WRONG, "dummy: a red blow cannot be parried (" + a + ")");
            r.check(p.getHealth() == hp && hp > 0.0f, "dummy: no blow hurts (" + hp + " -> " + p.getHealth() + ")");
            r.check(!SkillShapes.isTarget(d) && !d.attackEntityFrom(net.minecraft.util.DamageSource.causePlayerDamage(p), 50.0f) && !d.isDead, "dummy: skills do not aim at it and it does not break");

            r.check(Tutorial.done(p, Tutorial.PRACTICE), "tutorial: three good answers finish the practice");
            Tutorial.start(p);
            for (int i = 0; i < Tutorial.TRIES - 1; ++i) {
                Tutorial.practised(p, false);
            }
            boolean before = Tutorial.done(p, Tutorial.PRACTICE);
            Tutorial.practised(p, false);
            r.check(!before && Tutorial.done(p, Tutorial.PRACTICE), "tutorial: nobody is stuck on the practice (" + Tutorial.TRIES + " tries)");

            p.setPosition(d.posX + 40.0, d.posY, d.posZ);
            d.train(w.getTotalWorldTime());
            r.check(d.pupil == null && d.drill() == TrainingDummy.OFF, "dummy: it stops when the player leaves");
            p.setPosition(d.posX, d.posY, d.posZ + 2.0);
            p.setSneaking(true);
            d.applyPlayerInteraction(p, net.minecraft.util.math.Vec3d.ZERO, net.minecraft.util.EnumHand.MAIN_HAND);
            p.setSneaking(false);
            r.check(d.isDead && p.inventory.hasItemStack(new net.minecraft.item.ItemStack(TrainingDummy.ITEM)), "dummy: sneak and right-click packs it up");
        } finally {
            time(clock);
        }
    }
}
