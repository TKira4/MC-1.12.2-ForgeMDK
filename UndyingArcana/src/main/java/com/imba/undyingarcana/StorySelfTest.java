package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/** The story: when Nell comes and when she does not, missed and broken-off talks, older characters, the settings. */
final class StorySelfTest {
    private static WorldServer w;
    private static BlockPos o;
    private static long day;

    private StorySelfTest() {
    }

    private static ClanSelfTest.TP player(String name) {
        ClanSelfTest.TP t = new ClanSelfTest.TP(w, name);
        t.getEntityData().removeTag("PlayerPersisted");
        t.setPosition(o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
        return t;
    }

    /** The next evening that is no Blood Moon. */
    private static void evening() {
        do {
            w.setWorldTime(++day * 24000L + 12000L);
        } while (ZombieDirector.isBloodMoonDay(w));
    }

    /** What the player sees this evening: the scene Nell came for, or -1. She is gone afterwards. */
    private static int comes(ClanSelfTest.TP p) {
        Story.look(p);
        EntityNell n = EntityNell.of(p);
        int s = n == null ? -1 : n.scene;
        if (n != null) {
            n.setDead();
        }
        return s;
    }

    /** What else could keep her away, for a failed line. */
    private static String around(ClanSelfTest.TP p) {
        if (Story.calm(p)) {
            return "";
        }
        WorldEvents.Data v = WorldEvents.data(w);
        StringBuilder b = new StringBuilder(" [events " + v.riftActive + " " + v.meteorActive + " " + v.eclipseActive + " " + v.obeliskActive + ", hit by " + p.getRevengeTarget());
        for (net.minecraft.entity.EntityLivingBase e : w.getEntitiesWithinAABB(net.minecraft.entity.EntityLivingBase.class, p.getEntityBoundingBox().grow(32.0), x -> x instanceof net.minecraft.entity.monster.IMob)) {
            b.append(", ").append(e.getClass().getSimpleName()).append(e.isEntityAlive() ? " at " : " dead at ").append((int) (e.posX - p.posX)).append(' ').append((int) (e.posY - p.posY)).append(' ').append((int) (e.posZ - p.posZ))
                    .append(w.canSeeSky(new BlockPos(e.posX, e.posY + e.getEyeHeight(), e.posZ)) ? " outside" : p.canEntityBeSeen(e) ? " in sight" : " hidden");
        }
        return b.append("]").toString();
    }

    private static boolean talk(ClanSelfTest.TP p) {
        Story.look(p);
        EntityNell n = EntityNell.of(p);
        if (n == null) {
            return false;
        }
        int s = n.scene;
        Quests.act(p, Story.OP_FINISH, "", s);
        boolean ok = Story.seen(p, s) && n.going > 0;
        n.setDead();
        return ok;
    }

    static void run(ClanSelfTest.Run r) {
        w = r.w;
        long clock = w.getWorldTime();
        day = clock / 24000L + 1L;
        o = new BlockPos(r.s.getX(), Math.min(230, r.s.getY() + 60), r.s.getZ());
        List<BlockPos> floor = new ArrayList<BlockPos>();
        List<IBlockState> old = new ArrayList<IBlockState>();
        for (BlockPos b : BlockPos.getAllInBox(o.add(-11, -1, -11), o.add(11, -1, 11))) {
            floor.add(b);
            old.add(w.getBlockState(b));
            w.setBlockState(b, Blocks.STONE.getDefaultState(), 2);
        }
        // an event the world began by chance would rightly keep her away
        WorldEvents.Data ev = WorldEvents.data(w);
        boolean rift = ev.riftActive, meteor = ev.meteorActive, eclipse = ev.eclipseActive, obelisk = ev.obeliskActive;
        ev.riftActive = ev.meteorActive = ev.eclipseActive = ev.obeliskActive = false;
        String rule = w.getGameRules().getString(Quests.RULE);
        try {
            checks(r);
        } finally {
            w.getGameRules().setOrCreateGameRule(Quests.RULE, rule);
            w.setWorldTime(clock);
            ev.riftActive = rift;
            ev.meteorActive = meteor;
            ev.eclipseActive = eclipse;
            ev.obeliskActive = obelisk;
            for (int i = 0; i < floor.size(); ++i) {
                w.setBlockState(floor.get(i), old.get(i), 2);
            }
        }
    }

    private static void checks(ClanSelfTest.Run r) {
        ClanSelfTest.TP p = player("StoryNew");
        evening();
        r.check(comes(p) == -1 && Story.next(p) == Story.LANTERN, "story: nobody comes to a character that has not lived a night");
        w.setWorldTime(day * 24000L + 14000L);
        Story.look(p);
        r.check(!Story.ready(p, Story.LANTERN), "story: the first night is not over yet");
        w.setWorldTime(++day * 24000L + 500L);
        Story.look(p);
        r.check(Story.ready(p, Story.LANTERN) && EntityNell.of(p) == null, "story: the night survived opens scene 1, she waits for the evening");

        // around her
        evening();
        w.setWorldTime(day * 24000L + 6000L);
        r.check(comes(p) == -1, "story: she does not come at noon");
        w.setWorldTime(day * 24000L + 12000L);
        EntityZombie z = new EntityZombie(w);
        z.setPosition(o.getX() + 8.5, o.getY(), o.getZ() + 0.5);
        w.spawnEntity(z);
        r.check(comes(p) == -1, "story: she does not come with a monster near");
        z.setPosition(o.getX() + 4.5, o.getY() - 8, o.getZ() + 0.5);
        w.updateEntityWithOptionalForce(z, false);
        r.check(Story.calm(p), "story: a monster in a cave below does not keep her away" + around(p));
        z.setDead();
        w.removeEntityDangerously(z);
        ZombieDirector.StateData st = ZombieDirector.state(w);
        long forced = st.forcedBloodMoonDay;
        st.forcedBloodMoonDay = day;
        r.check(comes(p) == -1, "story: she does not come before a Blood Moon");
        st.forcedBloodMoonDay = forced;

        WorldEvents.Data ev = WorldEvents.data(w);
        boolean obelisk = ev.obeliskActive;
        ev.obeliskActive = true;
        r.check(comes(p) == -1, "story: she does not come during a world event");
        ev.obeliskActive = obelisk;
        r.check(Story.expects(p) && !Story.expects(player("StoryIdle")), "story: the evening's event waits only for those she may visit");

        // she is there
        Story.look(p);
        EntityNell n = EntityNell.of(p);
        r.check(Story.expects(p), "story: and while she is there");
        r.check(n != null && n.scene == Story.LANTERN && p.lastStatus.length() > 0, "story: she comes at dusk and says so (" + p.lastStatus + ")");
        if (n == null) {
            return;
        }
        double d = Math.sqrt(n.getDistanceSq(p));
        r.check(d > 5.0 && d < 11.5 && w.isAirBlock(new BlockPos(n)), "story: she stands 6 to 10 blocks away on open ground (" + Math.round(d) + ")");
        ClanSelfTest.TP other = player("StoryOther");
        r.check(n.isSpectatedByPlayer(p) && !n.isSpectatedByPlayer(other), "story: only her player is told about her");
        r.check(!n.attackEntityFrom(DamageSource.causePlayerDamage(p), 50.0f) && !n.isDead && !n.canBeCollidedWith() && !n.canBePushed() && !n.preventEntitySpawning, "story: she cannot be hurt, hit or stood against");
        r.check(!n.writeToNBTOptional(new NBTTagCompound()) && !n.writeToNBTAtomically(new NBTTagCompound()), "story: she is never saved with the world");

        // broken off, then missed
        Quests.act(other, Story.OP_FINISH, "", Story.LANTERN);
        Quests.act(p, Story.OP_FINISH, "", Story.MOON);
        r.check(!Story.seen(other, Story.LANTERN) && !Story.seen(p, Story.MOON), "story: only the scene she came for can be finished, by her player");
        p.setPosition(o.getX() + 60.5, o.getY(), o.getZ() + 0.5);
        Quests.act(p, Story.OP_FINISH, "", Story.LANTERN);
        r.check(!Story.seen(p, Story.LANTERN), "story: not from far away");
        p.setPosition(o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
        MinecraftForge.EVENT_BUS.post(new LivingHurtEvent(p, DamageSource.STARVE, 1.0f));
        r.check(EntityNell.of(p) == n && n.going == 0, "story: hunger does not send her away");
        MinecraftForge.EVENT_BUS.post(new LivingHurtEvent(p, DamageSource.causeMobDamage(z), 2.0f));
        Quests.act(p, Story.OP_FINISH, "", Story.LANTERN);
        r.check(EntityNell.of(p) == null && n.going > 0 && !Story.seen(p, Story.LANTERN), "story: an attack does, and the scene is not counted as seen");
        n.setDead();
        r.check(comes(p) == -1 && !Story.expects(p), "story: missed is missed for this evening, the event may start");
        evening();
        Story.look(p);
        n = EntityNell.of(p);
        r.check(n != null && n.scene == Story.LANTERN, "story: the next evening she comes again for the same scene");
        r.check((Story.facts(p, Story.LANTERN) & Story.LATE) != 0 && (Story.facts(p, Story.LANTERN) & Story.BITES) == 0, "story: and knows that she waited in vain");
        z = new EntityZombie(w);
        z.setPosition(o.getX() + 4.5, o.getY(), o.getZ() + 0.5);
        w.spawnEntity(z);
        z.setAttackTarget(p);
        if (n != null) {
            n.processInteract(p, net.minecraft.util.EnumHand.MAIN_HAND);
            r.check(p.lastStatus.contains("after you") && n.going == 0, "story: no talk while something is after the player (" + p.lastStatus + ")");
            z.setAttackTarget(null);
            n.processInteract(p, net.minecraft.util.EnumHand.MAIN_HAND);
            for (int i = 0; i < 6; ++i) {
                n.watch(p);
            }
            boolean stays = n.going == 0;
            z.setAttackTarget(p);
            for (int i = 0; i < 6; ++i) {
                n.watch(p);
            }
            r.check(stays && n.going > 0, "story: a monster that turns on the player ends the talk before it strikes");
            n.setDead();
        }
        z.setDead();
        w.removeEntityDangerously(z);

        // logging out keeps only what is saved
        NBTTagCompound saved = p.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG).copy();
        p = player("StoryNew");
        p.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, saved);
        evening();
        r.check(talk(p) && Story.next(p) == Story.MOON, "story: after joining again the talk is there and can be finished");
        evening();
        r.check(comes(p) == -1, "story: scene 2 waits for a Blood Moon");
        Quests.bloodMoonSurvived(p);
        r.check(comes(p) == Story.MOON && !Story.alt(p, Story.MOON), "story: the Blood Moon survived opens scene 2");
        evening();
        r.check(talk(p) && Story.next(p) == Story.BREATH, "story: scene 2 done");
        r.check((Story.facts(p, Story.BREATH) & Story.LATE) == 0 && (Story.facts(p, Story.MOON) & Story.LATE) != 0, "story: the next one starts afresh, what was told stays as it was told");
        evening();
        r.check(comes(p) == -1 && Story.breaths(p) == 0, "story: scene 3 waits for a breath");

        // the boss
        EntityLSBoss b = new EntityPlagueMother(w);
        b.setPosition(o.getX() + 6.5, o.getY(), o.getZ() + 0.5);
        w.spawnEntity(b);
        NBTTagCompound s = p.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG).getCompoundTag("ua_story");
        Story.look(p);
        r.check(s.getBoolean("met_plague_mother") && EntityNell.of(p) == null, "story: the Plague Mother speaks at first sight");
        b.setDead();
        w.removeEntityDangerously(b);
        BossBestiary.credit(p, "undying_king");
        r.check(Story.breaths(p) == 0, "story: the King keeps no breath");
        BossBestiary.credit(p, "plague_mother");
        BossBestiary.credit(p, "bone_colossus");
        r.check(Integer.bitCount(Story.breaths(p)) == 2 && Story.first(p).equals("plague_mother") && Story.alt(p, Story.BREATH), "story: two breaths, the first one from the swamp");
        r.check(comes(p) == Story.BREATH, "story: a breath opens scene 3");
        evening();
        r.check(talk(p) && Story.next(p) == Story.COUNT && !Story.alt(p, Story.MOON) && Story.alt(p, Story.BREATH), "story: all three scenes done, each keeps the words that were said");
        evening();
        r.check(comes(p) == -1, "story: after the last scene nobody comes");

        // a character from before the story
        ClanSelfTest.TP v = player("StoryOld");
        BossBestiary.credit(v, "void_stalker");
        BossBestiary.credit(v, "plague_mother");
        Stats.addXp(v, 1000000);
        r.check(Story.first(v).equals("void_stalker"), "story: whose breath came first is kept");
        int order = 0;
        for (int i = 0; i < 3; ++i) {
            evening();
            order = order * 10 + (talk(v) ? Story.next(v) : 9);
            r.check(comes(v) == -1, "story: an older character gets one scene an evening (" + (i + 1) + ")");
        }
        r.check(order == 123 && Story.alt(v, Story.MOON) && !Story.alt(v, Story.BREATH), "story: and all of them in order (" + order + ")");

        // she remembers
        ClanSelfTest.TP m = player("StoryBites");
        Stats.addXp(m, 1000000);
        evening();
        Story.look(m);
        Quests.act(m, Story.OP_FINISH, "b", Story.LANTERN);
        r.check((Story.facts(m, Story.MOON) & Story.BITES) != 0 && (Story.facts(v, Story.MOON) & Story.BITES) == 0, "story: she remembers the question whether she is one of them");
        ClanSelfTest.TP m2 = player("StoryJunk");
        Stats.addXp(m2, 1000000);
        Story.look(m2);
        Quests.act(m2, Story.OP_FINISH, "b<junk>", Story.LANTERN);
        r.check(Story.seen(m2, Story.LANTERN) && (Story.facts(m2, Story.MOON) & Story.BITES) == 0, "story: an answer that is none is not kept");

        // the setting, the rule
        ClanSelfTest.TP j = player("StoryQuiet");
        Stats.addXp(j, 1000000);
        evening();
        Quests.act(j, Story.OP_MODE, "", Story.OFF);
        r.check(comes(j) == -1 && !Story.seen(j, Story.LANTERN), "story: turned off, nobody comes and nothing is lost");
        Story.look(j);
        Quests.act(j, Story.OP_MODE, "", Story.JOURNAL);
        Story.look(j);
        Story.look(j);
        r.check(EntityNell.of(j) == null && Story.seen(j, Story.LANTERN) && Story.seen(j, Story.MOON) && !Story.seen(j, Story.BREATH), "story: Journal only, the open scenes are there to read without her");
        Quests.act(j, Story.OP_MODE, "", 77);
        r.check(Story.mode(j) == Story.OFF, "story: a wrong setting is kept in range");
        ClanSelfTest.TP q = player("StoryRule");
        Stats.addXp(q, 1000000);
        w.getGameRules().setOrCreateGameRule(Quests.RULE, "false");
        r.check(comes(q) == -1, "story: off with the quest rule");
        w.getGameRules().setOrCreateGameRule(Quests.RULE, "true");
        r.check(comes(q) == Story.LANTERN, "story: and on again with it");
    }
}
