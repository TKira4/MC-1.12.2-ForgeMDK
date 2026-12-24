package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/** The end of the story: the truth in the room, the King with and without all ten breaths, the last daybreak and the lantern. */
final class StoryEndSelfTest {
    private static final String T = "story's end: ";
    private static WorldServer w;
    private static BlockPos o;

    private StoryEndSelfTest() {
    }

    /** A player with so many breaths who has heard the scenes in these bits. */
    private static StoryRoomSelfTest.Guest hero(String name, int breaths, int seen) {
        StoryRoomSelfTest.Guest p = StoryRoomSelfTest.guest(w, o, name);
        p.inventory.clear();
        for (int i = 0; i < breaths; ++i) {
            BossBestiary.credit(p, Story.KEEPERS.get(i));
        }
        Story.data(p).setInteger("seen", seen);
        return p;
    }

    /** What was said to this player since the last time, without the name. */
    private static String said(EntityPlayerMP p) {
        StringBuilder b = new StringBuilder();
        for (String s : new ArrayList<String>(Story.heard)) {
            if (s.startsWith(p.getName() + " ")) {
                b.append(b.length() == 0 ? "" : ",").append(s.substring(p.getName().length() + 1));
                Story.heard.remove(s);
            }
        }
        return b.toString();
    }

    private static void gone(EntityPlayer p) {
        EntityNell n = EntityNell.of(p);
        if (n != null) {
            n.setDead();
        }
    }

    /** Who Nell came for this time, or -2 if she did not. She is gone afterwards. */
    private static int comes(EntityPlayerMP p) {
        Story.look(p);
        EntityNell n = EntityNell.of(p);
        int s = n == null ? -2 : n.scene;
        gone(p);
        return s;
    }

    /** The end of a night whose next day is no Blood Moon either. */
    private static void dawn(int minute) {
        StorySelfTest.evening();
        w.setWorldTime(w.getWorldTime() - 12000L + minute);
    }

    private static List<EntityItem> lanterns() {
        return w.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(o).grow(16.0), e -> !e.isDead && NellLantern.is(e.getItem()));
    }

    private static int carried(EntityPlayer p) {
        int n = 0;
        for (ItemStack s : p.inventory.mainInventory) {
            n += NellLantern.is(s) ? s.getCount() : 0;
        }
        return n;
    }

    /** Hears the truth in the room and goes out again. */
    private static boolean truth(StoryRoomSelfTest.Guest p, String answers) {
        StoryRoom.enter(p);
        StoryRoom.watch((WorldServer) p.world);
        Quests.act(p, Story.OP_FINISH, answers, Story.TEN);
        Quests.act(p, Story.OP_LEAVE, "", 0);
        return Story.seen(p, Story.TEN);
    }

    static void run(ClanSelfTest.Run r, WorldServer world, BlockPos at) {
        w = world;
        o = at;
        long clock = w.getWorldTime();
        BlockPos sh = o.add(3, 0, 3);
        IBlockState was = w.getBlockState(sh);
        Story.heard = new ArrayList<String>();
        try {
            w.setBlockState(sh, ModItems.SHRINE.getDefaultState(), 2);
            StoryRoom.reset();
            truths(r);
            kings(r);
            together(r);
            daybreak(r);
            settings(r);
        } finally {
            Story.heard = null;
            w.setWorldTime(clock);
            w.setBlockState(sh, was, 2);
            StoryRoom.reset();
            for (EntityItem e : lanterns()) {
                e.setDead();
            }
            for (WorldServer x : w.getMinecraftServer().worlds) {
                for (EntityPlayer e : new ArrayList<EntityPlayer>(x.playerEntities)) {
                    if (e instanceof StoryRoomSelfTest.Guest) {
                        gone(e);
                        x.removeEntityDangerously(e);
                    }
                }
            }
        }
    }

    private static final int SIX = (1 << Story.TEN) - 1;

    private static void truths(ClanSelfTest.Run r) {
        StorySelfTest.evening();
        StoryRoomSelfTest.Guest nine = hero("EndNine", 9, SIX), skipped = hero("EndSkipped", 10, SIX & ~(1 << Story.QUESTION)), p = hero("EndTen", 10, SIX);
        r.check(!Story.ready(nine, Story.TEN) && Story.next(skipped) == Story.QUESTION && Story.next(p) == Story.TEN && Story.ready(p, Story.TEN), T + "the truth takes all ten breaths, and comes after everything else");
        r.check(!truth(nine, "a") && !truth(skipped, "a"), T + "with nine, or before the question, it cannot be ended");
        r.check(comes(p) == -2 && !Story.expects(p), T + "she does not come outside for it, and no event waits for her");
        Quests.act(p, Story.OP_FINISH, "a", Story.TEN);
        r.check(!Story.seen(p, Story.TEN), T + "it cannot be ended out there");
        StoryRoom.enter(p);
        StoryRoom.watch((WorldServer) p.world);
        boolean in = StoryRoomSelfTest.in(p);
        Quests.act(p, Story.OP_LAMP, "", 0);
        r.check(in && carried(p) == 0, T + "her lantern cannot be taken while she needs it");
        double x = p.posX;
        p.setPosition(x + 30.0, p.posY, p.posZ);
        Quests.act(p, Story.OP_FINISH, "ab", Story.TEN);
        boolean far = Story.seen(p, Story.TEN);
        p.setPosition(x, p.posY, p.posZ);
        Quests.act(p, Story.OP_LEAVE, "", 0);
        r.check(!far && !Story.seen(p, Story.TEN) && Story.ready(p, Story.TEN), T + "whoever walks out in the middle can hear it again");
        r.check(truth(p, "ab") && Story.data(p).getString("said_" + Story.TEN).equals("ab") && Story.next(p) == Story.DAWN && !Story.ready(p, Story.DAWN), T + "told in the room, then it is the King's turn");
        r.check(Story.last(p) && !Story.over(p) && !Story.last(skipped), T + "from now on he can be laid to rest");
        ClanSelfTest.TP asked = hero("EndAsked", 10, SIX);
        Story.data(asked).setString("said_" + Story.MOON, "a");
        r.check((Story.facts(asked, Story.TEN) & Story.ASKED) != 0 && (Story.facts(hero("EndMute", 10, SIX), Story.TEN) & Story.ASKED) == 0, T + "she knows whether they once asked whose funeral it was");
    }

    private static void kings(ClanSelfTest.Run r) {
        StorySelfTest.evening();
        w.setWorldTime(w.getWorldTime() + 3000L);
        Story.heard.clear();
        StoryRoomSelfTest.Guest early = hero("EndEarly", 0, 0), few = hero("EndFew", 4, 7), one = hero("EndOne", 9, SIX), untold = hero("EndUntold", 10, SIX), p = hero("EndReady", 10, SIX | 1 << Story.TEN);
        Story.heard.clear();

        // what he says at first sight, and again once they have all ten
        EntityLSBoss k = new EntityUndyingKing(w);
        k.setPosition(o.getX() + 6.5, o.getY(), o.getZ() + 0.5);
        w.spawnEntity(k);
        Story.look(few);
        Story.look(few);
        Story.look(p);
        String a = said(few), b = said(p);
        Story.data(few).setInteger("seen", SIX | 1 << Story.TEN);
        for (String s : Story.KEEPERS) {
            BossBestiary.credit(few, s);
        }
        said(few);
        Story.look(few);
        String c = said(few);
        r.check(a.equals("undying_king.meet") && b.equals("undying_king.meet.full") && c.equals("undying_king.meet.full"), T + "the King knows whether they bring all ten (" + a + "; " + b + "; " + c + ")");
        Story.rises(p);
        r.check(said(p).equals("undying_king.rise"), T + "he speaks when he gets up again");
        k.setDead();
        w.removeEntityDangerously(k);

        // too early
        BossBestiary.credit(early, Story.KING);
        r.check(said(early).equals("undying_king.fall") && !Story.over(early) && EntityNell.of(early) == null, T + "beaten by somebody who has never met Nell he only falls");
        few = hero("EndFew2", 4, 7);
        Story.heard.clear();
        BossBestiary.credit(few, Story.KING);
        BossBestiary.credit(one, Story.KING);
        BossBestiary.credit(untold, Story.KING);
        a = said(few);
        b = said(one);
        c = said(untold);
        r.check(a.equals("undying_king.fall,nell.king") && b.equals("undying_king.fall,nell.king.one") && c.equals("undying_king.fall,nell.king.wait"), T + "Nell says what is still missing (" + a + "; " + b + "; " + c + ")");
        r.check(BossBestiary.kills(few, Story.KING) == 1 && !Story.over(few) && !Story.over(one) && !Story.over(untold) && EntityNell.of(untold) == null, T + "the victory counts as always, the story goes on");
        dawn(22500);
        r.check(comes(few) == -2 && comes(one) == -2 && comes(untold) == -2, T + "and no last scene comes of it");

        // the rest of the way, then once more
        BossBestiary.credit(one, Story.KEEPERS.get(9));
        StorySelfTest.evening();
        Story.heard.clear();
        r.check(truth(one, "b") && Story.next(one) == Story.DAWN && !Story.ready(one, Story.DAWN), T + "an old victory over the King does not count for the end");
        BossBestiary.credit(one, Story.KING);
        r.check(said(one).equals("undying_king.fall.full") && Story.over(one) && Story.ready(one, Story.DAWN), T + "beaten again with all ten he falls for good");
        EntityNell n = EntityNell.of(one);
        r.check(n != null && n.scene == -1, T + "Nell stands there and watches");
        if (n != null) {
            Quests.act(one, Story.OP_FINISH, "", Story.DAWN);
            Quests.act(one, Story.OP_FINISH, "", -1);
            n.processInteract(one, net.minecraft.util.EnumHand.MAIN_HAND);
            r.check(Story.data(one).getInteger("seen") == (SIX | 1 << Story.TEN), T + "that is no talk and ends nothing");
            for (int i = 0; i < 175; ++i) {
                n.watch(one);
            }
            r.check(n.going > 0, T + "and is gone after a few breaths");
            n.setDead();
        }
        BossBestiary.credit(one, Story.KING);
        Story.rises(one);
        r.check(said(one).isEmpty() && EntityNell.of(one) == null, T + "later victories are only a fight");
    }

    /** One King, three players: each has the end that is theirs. */
    private static void together(ClanSelfTest.Run r) {
        StorySelfTest.evening();
        w.setWorldTime(w.getWorldTime() + 3000L);
        StoryRoomSelfTest.Guest p = hero("EndA", 10, SIX | 1 << Story.TEN), q = hero("EndB", 10, SIX | 1 << Story.TEN), z = hero("EndC", 2, 7);
        q.setPosition(o.getX() - 2.5, o.getY(), o.getZ() + 0.5);
        z.setPosition(o.getX() + 0.5, o.getY(), o.getZ() - 3.5);
        for (EntityPlayer e : new EntityPlayer[]{p, q, z}) {
            w.spawnEntity(e);
        }
        Story.heard.clear();
        EntityLSBoss k = new EntityUndyingKing(w);
        k.setPosition(o.getX() + 5.5, o.getY(), o.getZ() + 0.5);
        w.spawnEntity(k);
        p.rotationYaw = -90.0f;
        q.rotationYaw = -90.0f;
        MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(k, DamageSource.causePlayerDamage(p)));
        String a = said(p), b = said(q), c = said(z);
        r.check(a.equals("undying_king.fall.full") && b.equals(a) && c.equals("undying_king.fall,nell.king"), T + "three beat him together, each hears their own (" + a + "; " + b + "; " + c + ")");
        EntityNell np = EntityNell.of(p), nq = EntityNell.of(q);
        r.check(np != null && nq != null && np != nq && np.isSpectatedByPlayer(p) && !np.isSpectatedByPlayer(q) && EntityNell.of(z) == null, T + "and sees their own Nell or none");
        r.check(np != null && nq != null && np.getDistanceSq(5.5 + o.getX(), o.getY(), 0.5 + o.getZ()) > 20.0 && nq.getDistanceSq(5.5 + o.getX(), o.getY(), 0.5 + o.getZ()) > 20.0, T + "who does not stand where the King lies");
        k.setDead();
        w.removeEntityDangerously(k);
        gone(p);
        gone(q);
        dawn(22400);
        Story.look(p);
        Story.look(q);
        r.check(comes(z) == -2, T + "the third has no last scene yet");
        np = EntityNell.of(p);
        nq = EntityNell.of(q);
        r.check(np != null && nq != null && np != nq && np.scene == Story.DAWN && nq.scene == Story.DAWN, T + "at daybreak she comes to each of the two");
        Quests.act(p, Story.OP_FINISH, "", Story.DAWN);
        List<EntityItem> l = lanterns();
        r.check(Story.seen(p, Story.DAWN) && !Story.seen(q, Story.DAWN) && nq != null && nq.going == 0 && l.size() == 1 && p.getName().equals(l.get(0).getOwner()), T + "one hears it out, the other's goes on, one lantern lies there (" + l.size() + ")");
        for (EntityItem i : l) {
            i.setNoPickupDelay();
            i.onCollideWithPlayer(q);
            boolean mine = carried(q) == 0;
            i.onCollideWithPlayer(p);
            r.check(mine && carried(p) == 1 && lanterns().isEmpty(), T + "nobody else can take it");
        }
        Quests.act(q, Story.OP_FINISH, "", Story.DAWN);
        r.check(Story.seen(q, Story.DAWN) && lanterns().size() == 1, T + "the other finds one too");
        for (EntityItem i : lanterns()) {
            i.setDead();
        }
        for (EntityPlayer e : new EntityPlayer[]{p, q, z}) {
            gone(e);
            w.removeEntityDangerously(e);
        }
    }

    private static void daybreak(ClanSelfTest.Run r) {
        StoryRoomSelfTest.Guest p = hero("EndDawn", 10, SIX | 1 << Story.TEN);
        Story.data(p).setBoolean("king", true);
        StorySelfTest.evening();
        r.check(comes(p) == -2 && !Story.expects(p), T + "the last scene is not at dusk");
        w.setWorldTime(w.getWorldTime() + 8000L);
        r.check(comes(p) == -2, T + "nor in the middle of the night");
        ZombieDirector.StateData st = ZombieDirector.state(w);
        long forced = st.forcedBloodMoonDay;
        dawn(22500);
        st.forcedBloodMoonDay = w.getWorldTime() / 24000L;
        r.check(comes(p) == -2, T + "nor in a Blood Moon that is not over");
        st.forcedBloodMoonDay = forced;
        EntityNell n;
        Story.look(p);
        n = EntityNell.of(p);
        r.check(n != null && n.scene == Story.DAWN, T + "she comes when the night ends");
        if (n == null) {
            return;
        }
        MinecraftForge.EVENT_BUS.post(new LivingHurtEvent(p, DamageSource.causeMobDamage(new net.minecraft.entity.monster.EntityZombie(w)), 1.0f));
        Quests.act(p, Story.OP_FINISH, "", Story.DAWN);
        r.check(n.going > 0 && !Story.seen(p, Story.DAWN) && lanterns().isEmpty(), T + "an attack breaks it off, and nothing is lost or left");
        n.setDead();
        p.setRevengeTarget(null);
        w.setWorldTime((w.getWorldTime() / 24000L + 1L) * 24000L + 300L);
        r.check(comes(p) == -2, T + "the sunrise belongs to the same morning: only once");
        // logging out keeps only what is saved
        NBTTagCompound saved = p.getEntityData().getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG).copy();
        p = StoryRoomSelfTest.guest(w, o, "EndDawn");
        p.inventory.clear();
        p.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, saved);
        // slept through the night: the first hour of the morning will do
        StorySelfTest.evening();
        StorySelfTest.evening();
        w.setWorldTime(w.getWorldTime() - 12000L + 200L);
        Story.look(p);
        n = EntityNell.of(p);
        r.check(n != null && n.scene == Story.DAWN, T + "another morning she comes again, also after a night's sleep and a new login");
        p.inventory.addItemStackToInventory(new ItemStack(net.minecraft.init.Blocks.LOG));
        Quests.act(p, Story.OP_FINISH, "a", Story.DAWN);
        r.check(Story.seen(p, Story.DAWN) && Story.next(p) == Story.COUNT && Story.over(p) && lanterns().size() == 1, T + "heard to the end, the story is over and the lantern stays");
        gone(p);
        for (int i = 0; i < 4; ++i) {
            dawn(i % 2 == 0 ? 22500 : 12000);
            Story.look(p);
        }
        r.check(EntityNell.of(p) == null && Story.next(p) == Story.COUNT, T + "after that nobody comes any more");

        // the lantern lies there for as long as it takes, and is never lost for good
        EntityItem i = lanterns().get(0);
        i.attackEntityFrom(DamageSource.LAVA, 100.0f);
        i.attackEntityFrom(DamageSource.causeExplosionDamage((net.minecraft.world.Explosion) null), 100.0f);
        for (int t = 0; t < 6500; ++t) {
            i.onUpdate();
        }
        r.check(!i.isDead, T + "it does not burn, blow up or vanish");
        i.setDead();
        StoryRoom.reset();
        StorySelfTest.evening();
        StoryRoom.enter(p);
        StoryRoom.watch((WorldServer) p.world);
        EntityNell home = StoryRoom.nell(p.world);
        r.check(StoryRoomSelfTest.in(p) && home != null && !home.isSpectatedByPlayer(p) && home.isSpectatedByPlayer(hero("EndStill", 3, 7)), T + "the room stays open, her chair is empty for them and for nobody else");
        for (int k = 0; k < 36; ++k) {
            p.inventory.setInventorySlotContents(k, new ItemStack(Items.DIAMOND, 64));
        }
        Quests.act(p, Story.OP_LAMP, "", 0);
        boolean full = carried(p) == 0;
        p.inventory.clear();
        Quests.act(p, Story.OP_LAMP, "", 0);
        Quests.act(p, Story.OP_LAMP, "", 0);
        r.check(full && carried(p) == 1, T + "a lost lantern stands on it, to be taken once (" + carried(p) + ")");
        Quests.act(p, Story.OP_LEAVE, "", 0);
        p.inventory.clear();
        Quests.act(p, Story.OP_LAMP, "", 0);
        r.check(carried(p) == 0, T + "and only from in there");
        IBlockState lamp = NellLantern.BLOCK.getDefaultState();
        r.check(lamp.getLightValue(w, o) == 15 && NellLantern.BLOCK.getItemDropped(lamp, w.rand, 0) == net.minecraft.item.Item.getItemFromBlock(NellLantern.BLOCK), T + "set down it gives light and can be picked up again");
    }

    private static void settings(ClanSelfTest.Run r) {
        Story.heard.clear();
        StoryRoomSelfTest.Guest j = hero("EndJournal", 10, SIX), f = hero("EndOff", 10, SIX | 1 << Story.TEN);
        Story.heard.clear();
        Quests.act(j, Story.OP_MODE, "", Story.JOURNAL);
        Quests.act(f, Story.OP_MODE, "", Story.OFF);
        StorySelfTest.evening();
        Story.look(j);
        boolean read = Story.seen(j, Story.TEN) && !Story.seen(j, Story.DAWN);
        BossBestiary.credit(j, Story.KING);
        Story.look(j);
        r.check(read && Story.seen(j, Story.DAWN) && EntityNell.of(j) == null && said(j).isEmpty() && lanterns().size() == 1, T + "Journal only: both scenes to read, nobody speaks, the lantern lies at their feet (" + lanterns().size() + ")");
        for (EntityItem i : lanterns()) {
            i.setDead();
        }
        BossBestiary.credit(f, Story.KING);
        dawn(22500);
        r.check(comes(f) == -2 && said(f).isEmpty() && !Story.seen(f, Story.DAWN), T + "turned off: nothing at all");
        Quests.act(f, Story.OP_MODE, "", Story.FULL);
        r.check(comes(f) == Story.DAWN, T + "and turned on again the last scene is still to come");
        String rule = w.getGameRules().getString(Quests.RULE);
        StoryRoomSelfTest.Guest q = hero("EndRule", 10, SIX | 1 << Story.TEN);
        said(q);
        w.getGameRules().setOrCreateGameRule(Quests.RULE, "false");
        BossBestiary.credit(q, Story.KING);
        boolean quiet = said(q).isEmpty() && !Story.over(q);
        w.getGameRules().setOrCreateGameRule(Quests.RULE, rule);
        r.check(quiet, T + "off with the quest rule: no words, no end");
    }
}
