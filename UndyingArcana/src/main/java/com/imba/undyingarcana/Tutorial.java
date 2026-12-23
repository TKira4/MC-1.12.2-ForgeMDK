package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The first steps of a new character: one card, one thing to do at a time. The server watches what the player does and
 * keeps the steps with the player; the client only draws the first one still open. A step done early counts, so nobody
 * gets stuck. Characters from before the tutorial never get it on their own, but can start it from the Journal.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class Tutorial {
    static final int STATS = 0, WEAPON = 1, SKILL = 2, DODGE = 3, GUARD = 4, WATER = 5, COOK = 6, NIGHT = 7, JOURNAL = 8, PRACTICE = 9, COUNT = 10;
    /** Saved by number, shown in this order. */
    private static final int[] ORDER = {STATS, WEAPON, SKILL, DODGE, GUARD, PRACTICE, WATER, COOK, NIGHT, JOURNAL};
    /** Good answers to the dummy that finish the practice, and blows after which it is done anyway. */
    static final int GOOD = 3, TRIES = 12;
    static final int REWARD_XP = 60, REWARD_COINS = 20;
    /** Client requests, sent as quest actions. */
    static final int OP_OPENED = 8, OP_SKIP = 9, OP_START = 10;
    private static final String TAG = "ua_tut";

    private Tutorial() {
    }

    private static NBTTagCompound data(EntityPlayer p) {
        NBTTagCompound root = p.getEntityData();
        if (!root.hasKey("PlayerPersisted")) {
            root.setTag("PlayerPersisted", new NBTTagCompound());
        }
        NBTTagCompound pp = root.getCompoundTag("PlayerPersisted");
        if (!pp.hasKey(TAG)) {
            pp.setTag(TAG, new NBTTagCompound());
        }
        return pp.getCompoundTag(TAG);
    }

    static boolean active(EntityPlayer p) {
        return data(p).getBoolean("on") && Stats.on(p.world);
    }

    /** The steps this world has: no water without the survival rule, no first night when time stands still. */
    static int steps(World w) {
        int m = (1 << COUNT) - 1;
        if (!Survival.on(w)) {
            m &= ~(1 << WATER);
        }
        if (!w.getGameRules().getBoolean("doDaylightCycle")) {
            m &= ~(1 << NIGHT);
        }
        if (!Quests.on(w)) {
            m &= ~(1 << JOURNAL);
        }
        return m;
    }

    /** The first open step, or -1. */
    static int current(int steps, int done) {
        for (int s : ORDER) {
            if ((steps & ~done & 1 << s) != 0) {
                return s;
            }
        }
        return -1;
    }

    static int current(EntityPlayer p) {
        return active(p) ? current(steps(p.world), data(p).getInteger("done")) : -1;
    }

    static boolean done(EntityPlayer p, int step) {
        return (data(p).getInteger("done") & 1 << step) != 0;
    }

    /** isNew: this character has never joined with the mod before. */
    static void onLogin(EntityPlayerMP p, boolean isNew) {
        NBTTagCompound d = data(p);
        if (!d.hasKey("on")) {
            d.setBoolean("on", isNew && Stats.level(p) <= 1);
        }
        sync(p);
    }

    static void start(EntityPlayerMP p) {
        NBTTagCompound d = data(p);
        d.setBoolean("on", true);
        d.setInteger("done", 0);
        d.setBoolean("night", false);
        d.setInteger("good", 0);
        d.setInteger("tries", 0);
        sync(p);
    }

    static void skip(EntityPlayerMP p) {
        data(p).setBoolean("on", false);
        sync(p);
    }

    static void did(EntityPlayer p, int step) {
        if (p.world.isRemote || !active(p) || done(p, step)) {
            return;
        }
        NBTTagCompound d = data(p);
        int all = steps(p.world);
        if ((all & 1 << step) == 0 || step == JOURNAL && current(p) != JOURNAL) {
            return;
        }
        d.setInteger("done", d.getInteger("done") | 1 << step);
        boolean over = current(p) < 0;
        if (over) {
            d.setBoolean("on", false);
            if (!d.getBoolean("paid")) {
                d.setBoolean("paid", true);
                Coins.add(p, REWARD_COINS);
                Stats.addXp(p, REWARD_XP);
            }
        }
        if (p instanceof EntityPlayerMP) {
            Fx.sound((EntityPlayerMP) p, over ? "minecraft:ui.toast.challenge_complete" : "minecraft:entity.experience_orb.pickup", 0.7f, over ? 1.0f : 1.3f);
            sync((EntityPlayerMP) p);
        }
    }

    /** A blow of the dummy came, or a real one was parried or dodged in time. */
    static void practised(EntityPlayer p, boolean good) {
        if (p.world.isRemote || !active(p) || done(p, PRACTICE)) {
            return;
        }
        NBTTagCompound d = data(p);
        d.setInteger("tries", d.getInteger("tries") + 1);
        if (good) {
            d.setInteger("good", d.getInteger("good") + 1);
        }
        if (d.getInteger("good") >= GOOD || d.getInteger("tries") >= TRIES) {
            did(p, PRACTICE);
        } else if (p instanceof EntityPlayerMP) {
            sync((EntityPlayerMP) p);
        }
    }

    /** What the quests already hear about. */
    static void onAction(EntityPlayer p, String action) {
        if ("spend_stat".equals(action)) {
            did(p, STATS);
        } else if ("cook_stew".equals(action)) {
            did(p, COOK);
        }
    }

    static void act(EntityPlayerMP p, int op) {
        if (op == OP_OPENED) {
            did(p, JOURNAL);
        } else if (op == OP_SKIP) {
            skip(p);
        } else if (op == OP_START && Stats.on(p.world)) {
            start(p);
        }
    }

    /** The steps that are seen in the bag, the stats or the sky. */
    static void look(EntityPlayer p, long time) {
        if (!active(p)) {
            return;
        }
        if (!done(p, STATS) && Stats.unspent(p) <= 0) {
            did(p, STATS);
        }
        if (current(p) == PRACTICE && !data(p).getBoolean("dummy")) {
            data(p).setBoolean("dummy", true);
            ItemStack s = new ItemStack(TrainingDummy.ITEM);
            if (!p.inventory.addItemStackToInventory(s)) {
                p.dropItem(s, false);
            }
        }
        if (!done(p, WEAPON) || !done(p, WATER)) {
            for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
                ItemStack s = p.inventory.getStackInSlot(i);
                if (s.isEmpty()) {
                    continue;
                }
                if (SkillCatalog.identify(s) != null) {
                    did(p, WEAPON);
                }
                if (s.getItem() == SurvivalItems.DRINKS[0] || s.getItem() instanceof SurvivalItems.ItemFlask && SurvivalItems.ItemFlask.sips(s) > 0 && SurvivalItems.ItemFlask.clean(s)) {
                    did(p, WATER);
                }
            }
        }
        if (!done(p, NIGHT)) {
            long t = Math.floorMod(time, 24000L);
            if (t >= 13000L && t < 23000L) {
                data(p).setBoolean("night", true);
            } else if (t < 12000L && data(p).getBoolean("night")) {
                did(p, NIGHT);
            }
        }
    }

    static void sync(EntityPlayerMP p) {
        SkillNet.NET.sendTo(new SkillNet.MsgTutorial(active(p), steps(p.world), data(p).getInteger("done"), Math.min(GOOD, data(p).getInteger("good"))), p);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && !e.player.world.isRemote && e.player.ticksExisted % 20 == 7) {
            look(e.player, e.player.world.getWorldTime());
        }
    }

    @SubscribeEvent
    public static void onSmelted(PlayerEvent.ItemSmeltedEvent e) {
        if (e.smelting.getItem() instanceof ItemFood) {
            did(e.player, COOK);
        }
    }

    @SideOnly(Side.CLIENT)
    public static final class Client {
        private static final int W = 184, PRAISE_MS = 1600;
        /** Quest tips under the tracked quests and in the Journal (the button there). */
        public static boolean tipsOff = false;
        static boolean on;
        private static int steps, done, good;
        /** The step just finished, shown with a tick before the next one. */
        private static int praise = -1;
        private static long praiseAt;
        private static String cached = "";
        private static List<String> lines = new ArrayList<String>();

        static void receive(boolean nowOn, int nowSteps, int nowDone, int nowGood) {
            int was = on ? current(steps, done) : -1;
            if (was >= 0 && (nowDone & 1 << was) != 0) {
                praise = was;
                praiseAt = 0L;
            } else if (!nowOn || nowDone == 0) {
                praise = -1;
            }
            on = nowOn;
            steps = nowSteps;
            done = nowDone;
            good = nowGood;
        }

        /** True while the card is up: the tracked quests wait until it is gone. */
        public static boolean shown() {
            Minecraft mc = Minecraft.getMinecraft();
            return (on || praise >= 0) && ClientSettings.showQuickGuide && mc.player != null && mc.player.dimension != GateDimension.ID && step() >= 0;
        }

        private static int step() {
            return praise >= 0 ? praise : current(steps, done);
        }

        static void toggle() {
            if (on) {
                SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(OP_SKIP, ""));
                return;
            }
            if (!ClientSettings.showQuickGuide) {
                ClientSettings.showQuickGuide = true;
                ClientSettings.save();
            }
            SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(OP_START, ""));
        }

        private static String text(int s) {
            Minecraft mc = Minecraft.getMinecraft();
            String k = "tutorial.undyingarcana." + s + ".text";
            switch (s) {
                case STATS:
                    return I18n.format(k, GuiStats.keyName());
                case SKILL:
                    return I18n.format(k, SkillKeys.label(1), SkillKeys.label(0), SkillKeys.label(2));
                case DODGE:
                    return I18n.format(k, mc.gameSettings.keyBindForward.getDisplayName(), mc.gameSettings.keyBindLeft.getDisplayName(),
                            mc.gameSettings.keyBindBack.getDisplayName(), mc.gameSettings.keyBindRight.getDisplayName());
                case GUARD:
                    return I18n.format(k, CombatClient.parryLabel());
                case PRACTICE:
                    return I18n.format(k, CombatClient.parryLabel(), good, GOOD);
                case JOURNAL:
                    return I18n.format(k, GuiJournal.keyName());
                default:
                    return I18n.format(k);
            }
        }

        /** The card's text, wrapped; kept until it changes. */
        private static List<String> lines(FontRenderer fr) {
            String t;
            if (praise < 0) {
                t = text(step());
            } else if (current(steps, done) < 0) {
                t = I18n.format("tutorial.undyingarcana.over", REWARD_XP, REWARD_COINS);
            } else {
                t = I18n.format("tutorial.undyingarcana.done");
            }
            if (!t.equals(cached)) {
                cached = t;
                lines = fr.listFormattedStringToWidth(t, W - 13);
            }
            return lines;
        }

        static int height() {
            return 23 + lines(Minecraft.getMinecraft().fontRenderer).size() * 10 + (praise < 0 ? 12 : 1);
        }

        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            if (e.phase == TickEvent.Phase.END && Minecraft.getMinecraft().world == null) {
                on = false;
                praise = -1;
            }
        }

        @SubscribeEvent
        public void onOverlay(RenderGameOverlayEvent.Post e) {
            Minecraft mc = Minecraft.getMinecraft();
            if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || mc.gameSettings.hideGUI || mc.gameSettings.showDebugInfo
                    || mc.currentScreen != null || DebugToggles.noHud || !shown() || StoryRoomClient.here()) {
                return;
            }
            long now = System.currentTimeMillis();
            if (praise >= 0) {
                // counted from when it is first seen: a step can be finished behind an open screen
                if (praiseAt == 0L) {
                    praiseAt = now;
                }
                if (now - praiseAt > (current(steps, done) < 0 ? 2 * PRAISE_MS : PRAISE_MS)) {
                    praise = -1;
                    if (!shown()) {
                        return;
                    }
                }
            }
            FontRenderer fr = mc.fontRenderer;
            boolean ok = praise >= 0;
            int s = step(), total = Integer.bitCount(steps), have = Integer.bitCount(steps & done);
            int x = AllyHud.X, y = AllyHud.top(), h = height();
            AllyHud.reach(x + W);
            Gui.drawRect(x, y, x + W, y + h, 0xC80C0E16);
            Gui.drawRect(x, y, x + W, y + 1, ok ? 0xFF55EE77 : 0xFFD8A848);
            Gui.drawRect(x, y, x + 2, y + h, ok ? 0xFF55EE77 : 0xFFD8A848);
            String n = have + "/" + total;
            int nw = fr.getStringWidth(n);
            fr.drawStringWithShadow(n, x + W - nw - 5, y + 5, 0xB8AE9A);
            fr.drawStringWithShadow(UiKit.fit(fr, "", (ok ? "\u2714 " : "") + I18n.format("tutorial.undyingarcana." + s), W - nw - 18), x + 7, y + 5, ok ? 0x70FF88 : 0xFFD65C);
            UiKit.bar(x + 6, y + 15, W - 11, 4, (float) have / (float) Math.max(1, total), 0xFFD8A234, 0xFFFFE27A);
            int ly = y + 22;
            for (String l : lines(fr)) {
                fr.drawStringWithShadow(l, x + 7, ly, 0xE8E4DC);
                ly += 10;
            }
            if (!ok) {
                fr.drawString(UiKit.fit(fr, "", I18n.format("tutorial.undyingarcana.skip", GuiJournal.keyName()), W - 13), x + 7, ly + 1, 0x8A8478);
            }
        }
    }
}
