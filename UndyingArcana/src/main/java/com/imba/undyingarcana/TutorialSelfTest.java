package com.imba.undyingarcana;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/** The first steps: who gets them, what finishes each one, the reward, skipping and starting again. */
final class TutorialSelfTest {
    private TutorialSelfTest() {
    }

    private static ClanSelfTest.TP player(ClanSelfTest.Run r, String name) {
        ClanSelfTest.TP t = new ClanSelfTest.TP(r.w, name);
        t.getEntityData().removeTag("PlayerPersisted");
        t.inventory.clear();
        t.setPosition(r.s.getX() + 0.5, r.s.getY() + 1.0, r.s.getZ() + 0.5);
        return t;
    }

    static void run(ClanSelfTest.Run r) {
        ClanSelfTest.TP old = player(r, "TutOld");
        Tutorial.onLogin(old, false);
        ClanSelfTest.TP strong = player(r, "TutStrong");
        Stats.addXp(strong, 100000);
        Tutorial.onLogin(strong, true);
        r.check(!Tutorial.active(old) && !Tutorial.active(strong), "characters from before the tutorial do not get it");

        ClanSelfTest.TP t = player(r, "TutNew");
        Onboarding.onLogin(t);
        r.check(Tutorial.active(t) && Tutorial.current(t) == Tutorial.STATS, "a new character starts at the stat points");
        Onboarding.onLogin(t);
        r.check(Tutorial.active(t), "joining again keeps the tutorial going");

        t.onGround = true;
        CombatActive.dodge(t, 0);
        r.check(Tutorial.done(t, Tutorial.DODGE) && Tutorial.current(t) == Tutorial.STATS, "a step done early counts, the first open one stays up");
        Tutorial.act(t, Tutorial.OP_OPENED);
        r.check(!Tutorial.done(t, Tutorial.JOURNAL), "the Journal step waits for the others");

        Stats.act(t, 0, 3, 1);
        r.check(Tutorial.current(t) == Tutorial.WEAPON, "a stat point spent: next is the weapon");
        Tutorial.look(t, 6000L);
        r.check(Tutorial.current(t) == Tutorial.WEAPON, "an empty bag is no weapon");
        t.inventory.addItemStackToInventory(new ItemStack(Items.WOODEN_SWORD));
        Tutorial.look(t, 6000L);
        r.check(Tutorial.current(t) == Tutorial.SKILL, "a wooden sword will do");
        t.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, new ItemStack(Items.WOODEN_SWORD));
        SkillServer.castNow(t, 1, 1);
        r.check(Tutorial.current(t) == Tutorial.GUARD, "a weapon skill used: the dodge is already done, so the guard is next");
        CombatActive.setParryHeld(t, true);
        CombatActive.setParryHeld(t, false);
        r.check(Tutorial.current(t) == Tutorial.PRACTICE, "the guard needs no enemy");
        Tutorial.look(t, 6000L);
        Tutorial.look(t, 6000L);
        int dummies = 0;
        for (ItemStack s : t.inventory.mainInventory) {
            dummies += s.getItem() == TrainingDummy.ITEM ? s.getCount() : 0;
        }
        r.check(dummies == 1, "one training dummy is handed out for the practice (" + dummies + ")");
        for (int i = 0; i < Tutorial.GOOD; ++i) {
            Tutorial.practised(t, true);
        }
        r.check(Tutorial.current(t) == Tutorial.WATER, "after the practice comes the water");

        ItemStack flask = new ItemStack(SurvivalItems.WATERSKIN);
        SurvivalItems.ItemFlask.set(flask, 4, 1);
        t.inventory.addItemStackToInventory(flask);
        Tutorial.look(t, 6000L);
        boolean dirty = Tutorial.done(t, Tutorial.WATER);
        t.inventory.clear();
        flask = new ItemStack(SurvivalItems.WATERSKIN);
        SurvivalItems.ItemFlask.set(flask, 4, 0);
        t.inventory.addItemStackToInventory(flask);
        Tutorial.look(t, 6000L);
        r.check(!dirty && Tutorial.current(t) == Tutorial.COOK, "clean water counts, dirty water does not");

        MinecraftForge.EVENT_BUS.post(new PlayerEvent.ItemSmeltedEvent(t, new ItemStack(Items.IRON_INGOT)));
        boolean iron = Tutorial.done(t, Tutorial.COOK);
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.ItemSmeltedEvent(t, new ItemStack(Items.COOKED_BEEF)));
        r.check(!iron && Tutorial.current(t) == Tutorial.NIGHT, "food from a furnace counts, iron does not");

        Tutorial.look(t, 30000L);
        r.check(Tutorial.current(t) == Tutorial.NIGHT, "a morning without a night before it does not count");
        Tutorial.look(t, 24000L + 14000L);
        r.check(Tutorial.current(t) == Tutorial.NIGHT, "the night itself is not enough");
        Tutorial.look(t, 48000L + 100L);
        r.check(Tutorial.current(t) == Tutorial.JOURNAL, "sunrise after the night");

        int coins = Coins.balance(t), xp = Stats.xp(t), level = Stats.level(t);
        Tutorial.act(t, Tutorial.OP_OPENED);
        r.check(!Tutorial.active(t) && Coins.balance(t) == coins + Tutorial.REWARD_COINS && (Stats.xp(t) > xp || Stats.level(t) > level), "the Journal ends it and pays (" + (Coins.balance(t) - coins) + " coins)");

        coins = Coins.balance(t);
        Tutorial.act(t, Tutorial.OP_START);
        boolean again = Tutorial.active(t) && !Tutorial.done(t, Tutorial.SKILL);
        for (int i = 0; i < Tutorial.COUNT; ++i) {
            Tutorial.did(t, i);
        }
        Tutorial.did(t, Tutorial.JOURNAL); // always the last one, whatever its number
        r.check(again && !Tutorial.active(t) && Coins.balance(t) == coins, "it can be started again, but pays once");
        Tutorial.act(t, Tutorial.OP_START);
        Tutorial.act(t, Tutorial.OP_SKIP);
        r.check(!Tutorial.active(t), "it can be skipped");

        String day = r.w.getGameRules().getString("doDaylightCycle"), surv = r.w.getGameRules().getString(Survival.RULE);
        r.w.getGameRules().setOrCreateGameRule("doDaylightCycle", "false");
        r.w.getGameRules().setOrCreateGameRule(Survival.RULE, "false");
        int steps = Tutorial.steps(r.w);
        r.w.getGameRules().setOrCreateGameRule("doDaylightCycle", day);
        r.w.getGameRules().setOrCreateGameRule(Survival.RULE, surv.isEmpty() ? "true" : surv);
        r.check(Integer.bitCount(steps) == Tutorial.COUNT - 2 && (steps & (1 << Tutorial.WATER | 1 << Tutorial.NIGHT)) == 0, "no water or night step where the world has neither");
    }
}
