package com.imba.undyingarcana;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.toasts.GuiToast;
import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Guided Onboarding & Contextual Milestone Hints (v0.19.0):
 * - Server: rich 1-time welcome summary on first join + non-spammy 1-time contextual milestone tips
 *   (unspent stat points, first Uncut Gem -> Jeweler's Bench, first Relic Shard -> Relic Altar,
 *   first Grimoire, Level 16 Class Build, Weapon Mastery Lv 3 Talent, Weapon Mastery Lv 10 Domain).
 * - Client: sleek non-blocking top-left Quick-Start Controls checklist for new players (auto-hides once
 *   early onboarding quests are done or dismissed from the Journal) + custom RPG Toasts.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class Onboarding {
    private static final String TAG_FLAGS = "ua_ob_flags";
    private static final int F_WELCOME = 1 << 0;
    private static final int F_STATS   = 1 << 1;
    private static final int F_GEM     = 1 << 2;
    private static final int F_SHARD   = 1 << 3;
    private static final int F_GRIM    = 1 << 4;
    private static final int F_BUILD16 = 1 << 5;
    private static final int F_WPN3    = 1 << 6;
    private static final int F_WPN10   = 1 << 7;
    private static final int F_ECHO    = 1 << 8;
    private static final int F_ABYSS   = 1 << 9;
    private static final int F_GATEKEY = 1 << 10;

    private Onboarding() {
    }

    private static NBTTagCompound pp(EntityPlayer p) {
        NBTTagCompound root = p.getEntityData();
        if (!root.hasKey("PlayerPersisted")) {
            root.setTag("PlayerPersisted", new NBTTagCompound());
        }
        return root.getCompoundTag("PlayerPersisted");
    }

    private static boolean trigger(EntityPlayerMP p, int bit) {
        NBTTagCompound d = pp(p);
        int flags = d.getInteger(TAG_FLAGS);
        if ((flags & bit) != 0) {
            return false;
        }
        d.setInteger(TAG_FLAGS, flags | bit);
        return true;
    }

    public static void onLogin(EntityPlayerMP p) {
        if (!Stats.on(p.world)) {
            return;
        }
        if (trigger(p, F_WELCOME)) {
            p.sendMessage(new TextComponentString("\u00a76\u00a7l\u2550\u2550\u2550 \u2726 UNDYING ARCANA \u2726 \u2550\u2550\u2550"));
            p.sendMessage(new TextComponentString("\u00a7e1. \u00a7fPress \u00a7b[U]\u00a7f to open \u00a76Quests & Guide Book \u00a77(every Story quest has a TIP + rewards!)"));
            p.sendMessage(new TextComponentString("\u00a7e2. \u00a7fCombat: \u00a7b[Z/X/C]\u00a77 Weapon Skills \u00a78| \u00a7b[Left Alt]\u00a77 Parry amber glint \u00a78| \u00a7b[2x WASD]\u00a77 Dodge"));
            p.sendMessage(new TextComponentString("\u00a7e3. \u00a7fPress \u00a7b[K]\u00a7f to spend Stat Points \u00a7a(100% FREE refunds until Level 16!)\u00a7f or open \u00a76Config\u00a7f tab for Graphics/HUD presets."));
            p.sendMessage(new TextComponentString("\u00a77Explore Ancient Wayshrines, Sunken Ruins, Astral Monoliths & dynamic Overworld Events as you progress!"));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || !(e.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) e.player;
        if (p.ticksExisted % 50 != 23 || !Stats.on(p.world)) {
            return;
        }
        int lvl = Stats.level(p);
        int unspent = Stats.unspent(p);
        if (lvl >= 2 && unspent >= 2 && trigger(p, F_STATS)) {
            p.sendMessage(new TextComponentString("\u00a76[Tip] \u00a7fYou have \u00a7e" + unspent + " Stat Points\u00a7f! Press \u00a7b[K]\u00a7f to power up \u00a7a(free refunds until Lv 16)\u00a7f."));
        }
        if (lvl >= 16 && trigger(p, F_BUILD16)) {
            p.sendMessage(new TextComponentString("\u00a76\u00a7l[Milestone] \u00a7fLevel 16 reached! Open \u00a7b[K]\u00a7f to check your \u00a7eClass Build\u00a7f and Signature Passive."));
        }
        ItemStack held = p.getHeldItemMainhand();
        if (!held.isEmpty() && WeaponLevel.levelable(held)) {
            int wlv = WeaponLevel.level(held);
            if (wlv >= 3 && trigger(p, F_WPN3)) {
                p.sendMessage(new TextComponentString("\u00a76[Tip] \u00a7fYour weapon reached \u00a7eLv " + wlv + "\u00a7f! Hold it and press \u00a7b[J]\u00a7f to pick a permanent Weapon Talent."));
            }
            if (wlv >= 10 && trigger(p, F_WPN10)) {
                p.sendMessage(new TextComponentString("\u00a7d\u00a7l[Domain Unlocked!] \u00a7fHold your Lv 10 weapon and press \u00a7b[Y]\u00a7f for \u00a7dDomain Expansion\u00a7f — press \u00a7b[Y]\u00a7f again inside for its \u00a76Ultimate\u00a7f!"));
            }
        }
        // Lightweight inventory milestone checks (first Uncut Gem, Relic Shard, Grimoire, Gate Key, Echo Vessel, Abyssal Key)
        NBTTagCompound d = pp(p);
        int flags = d.getInteger(TAG_FLAGS);
        int invMask = F_GEM | F_SHARD | F_GRIM | F_ECHO | F_ABYSS | F_GATEKEY;
        if ((flags & invMask) != invMask) {
            for (int i = 0; i < p.inventory.mainInventory.size(); ++i) {
                ItemStack s = p.inventory.mainInventory.get(i);
                if (s.isEmpty() || s.getItem().getRegistryName() == null) continue;
                if (!"undyingarcana".equals(s.getItem().getRegistryName().getResourceDomain())) continue;
                String path = s.getItem().getRegistryName().getResourcePath();
                if (path.startsWith("gem_") && trigger(p, F_GEM)) {
                    p.sendMessage(new TextComponentString("\u00a76[Tip] \u00a7fFound an \u00a7dUncut Gem\u00a7f! Keep it for a \u00a7eJeweler's Bench \u00a77(Mid-game: Gold + Diamond + Table)\u00a7f to cut & socket into Rare+ gear."));
                } else if ("relic_shard".equals(path) && trigger(p, F_SHARD)) {
                    p.sendMessage(new TextComponentString("\u00a76[Tip] \u00a7fFound a \u00a7dRelic Shard\u00a7f! Save them for Boss Sigils, Weapon Breakthrough, and the \u00a7eRelic Altar\u00a7f."));
                } else if ("grimoire".equals(path) && trigger(p, F_GRIM)) {
                    p.sendMessage(new TextComponentString("\u00a76[Tip] \u00a7fHold your \u00a7dGrimoire\u00a7f once to bind it, then press \u00a7b[Shift+V]\u00a7f anywhere to weave spells! Tap \u00a7b[V]\u00a7f to cast."));
                } else if ("gate_key".equals(path) && trigger(p, F_GATEKEY)) {
                    p.sendMessage(new TextComponentString("\u00a7b[Tip] \u00a7fRight-click a \u00a7eGate Key\u00a7f on open flat ground to open a private Dimensional Gate (dying inside keeps your inventory!)."));
                } else if ("echo_vessel".equals(path) && trigger(p, F_ECHO)) {
                    p.sendMessage(new TextComponentString("\u00a7d[Tip] \u00a7fGot an \u00a7eEcho Vessel\u00a7f! Slay any Bestiary Boss to unlock its spectral Echo, then Right-Click to summon or Shift+Right-Click to swap."));
                } else if ("abyssal_key".equals(path) && trigger(p, F_ABYSS)) {
                    p.sendMessage(new TextComponentString("\u00a75[Tip] \u00a7fGot an \u00a7eAbyssal Key\u00a7f! Right-Click in the Overworld to climb the Endless Abyssal Tower (checkpoints every 5 floors!)."));
                }
            }
        }
    }

    @SideOnly(Side.CLIENT)
    public static final class Client {
        public static boolean dismissedHud = false;
        private static boolean welcomeToastShown = false;
        private static boolean statToastShown = false;
        private static int joinTicks = 0;

        static final int CARD_H = 69;

        public static boolean shouldShowQuickCard() {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player != null && mc.player.dimension == GateDimension.ID) {
                return false;
            }
            if (dismissedHud || !ClientSettings.showQuickGuide || !GuiJournal.on || GuiJournal.defs.isEmpty()) {
                return false;
            }
            if (GuiStats.data != null && GuiStats.data.level >= 8) {
                return false;
            }
            boolean doneBasics = GuiJournal.claimed.contains("q_steel_reflex") && GuiJournal.claimed.contains("q_awakening_stats");
            return !doneBasics && GuiJournal.claimed.size() < 4;
        }

        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) {
                return;
            }
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.world == null || mc.player == null) {
                welcomeToastShown = false;
                statToastShown = false;
                joinTicks = 0;
                return;
            }
            ++joinTicks;
            if (!welcomeToastShown && joinTicks == 60 && shouldShowQuickCard()) {
                welcomeToastShown = true;
                mc.getToastGui().add(new TipToast("Undying Arcana", "Press [" + GuiJournal.keyName() + "] for Quests & Guide", new ItemStack(Items.WRITABLE_BOOK)));
            }
            if (!statToastShown && joinTicks > 100 && GuiStats.data != null && GuiStats.data.on && GuiStats.data.level >= 2 && GuiStats.data.level <= 10) {
                int spent = 0;
                for (int v : GuiStats.data.s) spent += v;
                int unspent = Builds.points(GuiStats.data.level) - spent;
                if (unspent >= 2) {
                    statToastShown = true;
                    mc.getToastGui().add(new TipToast("Stat Points Ready!", "Press [K] to spend " + unspent + " pts (free respec <Lv16)", new ItemStack(Items.EXPERIENCE_BOTTLE)));
                }
            }
        }

        @SubscribeEvent
        public void onOverlay(RenderGameOverlayEvent.Post e) {
            Minecraft mc = Minecraft.getMinecraft();
            if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || mc.player == null || mc.gameSettings.hideGUI
                    || mc.gameSettings.showDebugInfo || mc.currentScreen != null || DebugToggles.noHud) {
                return;
            }
            if (!shouldShowQuickCard()) {
                return;
            }
            FontRenderer fr = mc.fontRenderer;
            String jKey = GuiJournal.keyName();
            String pKey = CombatClient.parryLabel();
            boolean q1 = GuiJournal.claimed.contains("q_first_night") || GuiJournal.complete(GuiJournal.defs.get("q_first_night"));
            boolean q2 = GuiJournal.claimed.contains("q_steel_reflex") || GuiJournal.complete(GuiJournal.defs.get("q_steel_reflex"));
            boolean q3 = GuiJournal.claimed.contains("q_awakening_stats") || GuiJournal.complete(GuiJournal.defs.get("q_awakening_stats"));
            int spent = 0;
            int lvl = 1;
            if (GuiStats.data != null) {
                lvl = GuiStats.data.level;
                for (int v : GuiStats.data.s) spent += v;
            }
            int unspent = Math.max(0, Builds.points(lvl) - spent);

            String[] lines = new String[]{
                (q1 ? "\u00a7a\u2714 " : "\u00a7e\u25b8 ") + "\u00a7b[" + jKey + "]\u00a7f Quests & Visual Guide",
                (q2 ? "\u00a7a\u2714 " : "\u00a7e\u25b8 ") + "\u00a7b[Z/X/C]\u00a7f Weapon Skills",
                (q2 ? "\u00a7a\u2714 " : "\u00a7e\u25b8 ") + "\u00a7b[" + pKey + "]\u00a7f Parry",
                (q2 ? "\u00a7a\u2714 " : "\u00a7e\u25b8 ") + "\u00a7b[2xWASD]\u00a7f Dodge",
                (q3 ? "\u00a7a\u2714 " : "\u00a7e\u25b8 ") + "\u00a7b[K]\u00a7f Stats" + (unspent > 0 ? " \u00a7a(+" + unspent + " pts!)" : " \u00a77(free respec <16)")
            };
            // the first panel of the left column, as wide as the ones below it
            int x = AllyHud.X;
            int y = AllyHud.top();
            int bw = AllyHud.W;
            int bh = CARD_H;
            Gui.drawRect(x, y, x + bw, y + bh, 0xA80C0E16);
            Gui.drawRect(x, y, x + bw, y + 1, 0xFFD8A848);
            Gui.drawRect(x, y, x + 2, y + bh, 0xFF66CCFF);
            fr.drawStringWithShadow("\u00a76\u00a7lQUICK START GUIDE", x + 6, y + 3, 0xFFFFFF);
            int ly = y + 15;
            for (String l : lines) {
                fr.drawStringWithShadow(UiKit.fit(fr, "", l, bw - 9), x + 6, ly, 0xE8E4DC);
                ly += 10;
            }
        }
    }

    @SideOnly(Side.CLIENT)
    private static final class TipToast implements IToast {
        private final String head;
        private final String body;
        private final ItemStack icon;
        private long first = -1L;

        TipToast(String head, String body, ItemStack icon) {
            this.head = head;
            this.body = body;
            this.icon = icon;
        }

        @Override
        public IToast.Visibility draw(GuiToast gui, long delta) {
            if (this.first < 0L) {
                this.first = delta;
            }
            gui.getMinecraft().getTextureManager().bindTexture(TEXTURE_TOASTS);
            GlStateManager.color(1.0f, 1.0f, 1.0f);
            gui.drawTexturedModalRect(0, 0, 0, 32, 160, 32);
            gui.getMinecraft().fontRenderer.drawString(UiKit.fit(gui.getMinecraft().fontRenderer, "", this.head, 124), 30, 7, 0xFFD050);
            gui.getMinecraft().fontRenderer.drawString(UiKit.fit(gui.getMinecraft().fontRenderer, "", this.body, 124), 30, 18, 0xFFFFFF);
            RenderHelper.enableGUIStandardItemLighting();
            gui.getMinecraft().getRenderItem().renderItemAndEffectIntoGUI(null, this.icon, 8, 8);
            RenderHelper.disableStandardItemLighting();
            return delta - this.first < 6000L ? IToast.Visibility.SHOW : IToast.Visibility.HIDE;
        }
    }
}
