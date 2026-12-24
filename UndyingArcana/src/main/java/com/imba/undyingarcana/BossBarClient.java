package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Custom dark-gold RPG Boss Bar for EntityLSBoss and EntityZombieWarlord.
 * Replaces the vanilla purple boss bar with a UiKit dark-gold bar featuring:
 * - Trailing lag damage bar (Soulsborne style)
 * - Exact HP readout + Phase I/II/III badge
 * - Live Posture / Stagger meter (reads EntityLSBoss.postureSynced() / stunSynced())
 * - Pulsing UNBLOCKABLE and DOMAIN EXPANSION telegraph warnings
 */
@SideOnly(Side.CLIENT)
public final class BossBarClient {
    private static final int BAR_W = 248;
    private static final Map<Integer, Float> LAG_HP = new HashMap<Integer, Float>();
    private static final List<EntityLSBoss> CACHED_BOSSES = new ArrayList<EntityLSBoss>();
    private static final List<EntityZombieWarlord> CACHED_WARLORDS = new ArrayList<EntityZombieWarlord>();
    private static final List<EntityFaction> CACHED_LEADERS = new ArrayList<EntityFaction>();
    private static long lastFrameNs = System.nanoTime();
    /** Where the next bar goes, and where the bars of the last frame ended: cards and other bars start below. */
    private static int nextY = 12, ends, nextEnds;
    /** The bosses whose bar is up: the list of nearby bosses need not name them again. */
    private static java.util.Set<String> shown = new java.util.HashSet<String>(), nextShown = new java.util.HashSet<String>();
    /** When each bar was last up: the list of nearby bosses is a second behind. */
    private static final Map<String, Long> LAST = new HashMap<String, Long>();

    static int bottom() {
        return ends;
    }

    /** A boss is close enough to fight. */
    static boolean fighting() {
        Minecraft mc = Minecraft.getMinecraft();
        for (EntityLSBoss b : CACHED_BOSSES) {
            if (!b.isDead && b.getDistanceSq(mc.player) < 40.0 * 40.0) return true;
        }
        for (EntityZombieWarlord b : CACHED_WARLORDS) {
            if (!b.isDead && b.isEntityAlive() && b.getDistanceSq(mc.player) < 40.0 * 40.0) return true;
        }
        for (EntityFaction b : CACHED_LEADERS) {
            // a leader keeps to its lair: only when it is close
            if (!b.isDead && b.isEntityAlive() && b.getDistanceSq(mc.player) < 24.0 * 24.0) return true;
        }
        return false;
    }

    static boolean shows(String name) {
        Long at = LAST.get(strip(name));
        return shown.contains(strip(name)) || at != null && System.currentTimeMillis() - at < 2500L;
    }

    @SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.HIGHEST)
    public void onFrame(RenderGameOverlayEvent.Pre e) {
        if (e.getType() == RenderGameOverlayEvent.ElementType.ALL) {
            ends = nextEnds;
            nextEnds = 0;
            nextY = 12;
            java.util.Set<String> last = shown;
            shown = nextShown;
            nextShown = last;
            nextShown.clear();
        }
    }
    private static int scanTick = 0;

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload e) {
        if (e.getWorld().isRemote) {
            CACHED_BOSSES.clear();
            CACHED_WARLORDS.clear();
            CACHED_LEADERS.clear();
            LAG_HP.clear();
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) {
            CACHED_BOSSES.clear();
            CACHED_WARLORDS.clear();
            CACHED_LEADERS.clear();
            return;
        }
        // Scan nearby bosses & warlords only every 5 ticks (4x/sec instead of 144x/sec!)
        if (++scanTick % 5 != 0) return;
        CACHED_BOSSES.clear();
        CACHED_BOSSES.addAll(mc.world.getEntitiesWithinAABB(EntityLSBoss.class,
                mc.player.getEntityBoundingBox().grow(80.0)));
        CACHED_WARLORDS.clear();
        CACHED_LEADERS.clear();
        CACHED_LEADERS.addAll(mc.world.getEntitiesWithinAABB(EntityFaction.class,
                mc.player.getEntityBoundingBox().grow(32.0), f -> f.isBoss()));
        CACHED_WARLORDS.addAll(mc.world.getEntitiesWithinAABB(EntityZombieWarlord.class,
                mc.player.getEntityBoundingBox().grow(56.0)));
    }

    private static String strip(String s) {
        if (s == null) return "";
        String out = TextFormatting.getTextWithoutFormattingCodes(s);
        return out == null ? s : out.trim();
    }

    private static float frameDt() {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (float) (now - lastFrameNs) / 1.0E9f);
        lastFrameNs = now;
        return dt;
    }

    private static float updateLag(int id, float targetPct, float dt) {
        Float prev = LAG_HP.get(id);
        float cur = prev == null ? targetPct : prev;
        if (cur < targetPct) {
            cur = targetPct;
        } else if (cur > targetPct) {
            cur = Math.max(targetPct, cur - Math.max(0.18f, (cur - targetPct) * 2.2f) * dt);
        }
        LAG_HP.put(id, cur);
        return cur;
    }

    @SubscribeEvent
    public void onBossInfo(RenderGameOverlayEvent.BossInfo e) {
        if (CACHED_BOSSES.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) {
            return;
        }
        String barName = strip(e.getBossInfo().getName().getUnformattedText());
        EntityLSBoss match = null;
        double bestDist = Double.MAX_VALUE;
        for (EntityLSBoss b : CACHED_BOSSES) {
            // a dying boss keeps its bar until its body is gone
            if (b == null || b.isDead) continue;
            String bn = strip(b.getDisplayName().getUnformattedText());
            String raw = strip(b.getName());
            if (bn.equalsIgnoreCase(barName) || raw.equalsIgnoreCase(barName)) {
                double d = b.getDistanceSq(mc.player);
                if (d < bestDist) {
                    bestDist = d;
                    match = b;
                }
            }
        }
        if (match == null) {
            return;
        }
        e.setCanceled(true);
        // room for the warning that hangs under the bar
        e.setIncrement(54);
        nextY = e.getY() + 54;
        nextEnds = Math.max(nextEnds, e.getY() + 44);
        nextShown.add(barName);
        LAST.put(barName, System.currentTimeMillis());
        ScaledResolution sr = e.getResolution();
        drawBossBar(mc, match, sr.getScaledWidth(), e.getY(), frameDt());
        AllyHud.topBar((sr.getScaledWidth() - BAR_W) / 2 - 6, e.getY() + 32);
    }

    private static final int PLAIN_W = 190;

    private static int plainColor(net.minecraft.world.BossInfo.Color c) {
        switch (c) {
            case PINK: return 0xFFC8508C;
            case BLUE: return 0xFF2E88C8;
            case RED: return 0xFFB83028;
            case GREEN: return 0xFF3E9C32;
            case YELLOW: return 0xFFC8961E;
            case PURPLE: return 0xFF8242C4;
            default: return 0xFFB8B0A4;
        }
    }

    /** The bars of leaders, events, sieges and raids (the game's own kind), cut from the same plate as the great bosses' bar. */
    @SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST)
    public void onPlainBar(RenderGameOverlayEvent.BossInfo e) {
        FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
        String name = e.getBossInfo().getName().getFormattedText();
        int nw = fr.getStringWidth(name), w = Math.max(PLAIN_W, nw + 8);
        int x = (e.getResolution().getScaledWidth() - w) / 2, y = e.getY();
        e.setCanceled(true);
        e.setIncrement(25);
        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        UiKit.rect(x - 5, y - 12, x + w + 5, y + 10, 0xCC110F14);
        UiKit.rect(x - 5, y - 12, x + w + 5, y - 11, UiKit.GOLD_EDGE);
        UiKit.rect(x - 5, y + 9, x + w + 5, y + 10, UiKit.GOLD_DARK);
        fr.drawStringWithShadow(name, x + (w - nw) / 2, y - 9, 0xFFFFFF);
        UiKit.inset(x, y + 1, w, 6, 0xFF141116);
        int col = plainColor(e.getBossInfo().getColor());
        int fill = Math.round((w - 2) * UiKit.clamp01(e.getBossInfo().getPercent()));
        if (fill > 0) {
            UiKit.rect(x + 1, y + 2, x + 1 + fill, y + 6, col);
            UiKit.rect(x + 1, y + 2, x + 1 + fill, y + 3, UiKit.blend(col, 0xFFFFFFFF, 0.35f));
        }
        for (int q = 1; q <= 3; ++q) {
            int tx = x + 1 + ((w - 2) * q) / 4;
            UiKit.rect(tx, y + 2, tx + 1, y + 6, 0x55C0A060);
        }
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
        GlStateManager.popMatrix();
        AllyHud.topBar(x - 5, y + 10);
        nextY = Math.max(nextY, y + e.getIncrement());
        nextEnds = Math.max(nextEnds, y + 12);
    }

    @SubscribeEvent
    public void onPostOverlay(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.BOSSHEALTH) {
            return;
        }
        if (CACHED_WARLORDS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) {
            return;
        }
        int baseY = nextY;
        int drawnWl = 0;
        float dt = frameDt();
        for (EntityZombieWarlord wl : CACHED_WARLORDS) {
            if (wl == null || wl.isDead || !wl.isEntityAlive()) continue;
            if (drawnWl >= 1) break;
            drawWarlordBar(mc, wl, e.getResolution().getScaledWidth(), baseY + drawnWl * 36, dt);
            AllyHud.topBar((e.getResolution().getScaledWidth() - BAR_W) / 2 - 6, baseY + drawnWl * 36 + 25);
            nextEnds = Math.max(nextEnds, baseY + drawnWl * 36 + 26);
            nextShown.add(strip(wl.getDisplayName().getUnformattedText()));
            drawnWl++;
        }
        if (mc.player.ticksExisted % 100 == 0 && !LAG_HP.isEmpty()) {
            Iterator<Integer> it = LAG_HP.keySet().iterator();
            while (it.hasNext()) {
                if (mc.world.getEntityByID(it.next()) == null) {
                    it.remove();
                }
            }
        }
    }

    private static int elementBarColor(int fxEl) {
        switch (Fx.primary(fxEl)) {
            case Fx.FIRE: return 0xFFC8401E;
            case Fx.ICE: return 0xFF2E88C8;
            case Fx.LIGHTNING_E: return 0xFFC8A020;
            case Fx.POISON: return 0xFF3E9C32;
            case Fx.NECRO: return 0xFF428E5C;
            case Fx.ARCANE: return 0xFF8242C4;
            case Fx.SHADOW: return 0xFF5C2E9C;
            case Fx.HOLY: return 0xFFD4A628;
            case Fx.WIND: return 0xFF3EA698;
            case Fx.EARTH: return 0xFFA66E32;
            default: return 0xFFB0222A;
        }
    }

    private static int elementBarLight(int fxEl) {
        return UiKit.blend(elementBarColor(fxEl), 0xFFFFFFFF, 0.35f);
    }

    private static void drawBossBar(Minecraft mc, EntityLSBoss boss, int sw, int y, float dt) {
        FontRenderer fr = mc.fontRenderer;
        int x = (sw - BAR_W) / 2;
        float maxHp = Math.max(1.0f, boss.getMaxHealth());
        float hp = Math.max(0.0f, Math.min(maxHp, boss.getHealth()));
        float pct = hp / maxHp;
        float lagPct = updateLag(boss.getEntityId(), pct, dt);
        int phase = boss.phaseSynced();
        int posture = Math.max(0, Math.min(3, boss.postureSynced()));
        int stun = boss.stunSynced();
        int anim = boss.animState();
        int el = boss.fxElement();

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);

        // Backdrop plate (dark obsidian with antique gold bevel matching UiKit)
        UiKit.rect(x - 6, y - 3, x + BAR_W + 6, y + 32, 0xCC110F14);
        UiKit.rect(x - 5, y - 2, x + BAR_W + 5, y - 1, UiKit.GOLD_EDGE);
        UiKit.rect(x - 5, y + 30, x + BAR_W + 5, y + 31, UiKit.GOLD_DARK);
        UiKit.rect(x - 5, y - 2, x - 4, y + 31, UiKit.GOLD_EDGE);
        UiKit.rect(x + BAR_W + 4, y - 2, x + BAR_W + 5, y + 31, UiKit.GOLD_DARK);
        // Gold corner studs
        UiKit.rect(x - 6, y - 3, x - 3, y, 0xFFC9A04A);
        UiKit.rect(x + BAR_W + 3, y - 3, x + BAR_W + 6, y, 0xFFC9A04A);
        UiKit.rect(x - 6, y + 29, x - 3, y + 32, 0xFFC9A04A);
        UiKit.rect(x + BAR_W + 3, y + 29, x + BAR_W + 6, y + 32, 0xFFC9A04A);

        // Title & Phase pill
        String name = strip(boss.getDisplayName().getUnformattedText());
        String hpTxt = Math.round(hp) + " / " + Math.round(maxHp);
        String phaseTxt = phase >= 3 ? "PHASE III" : (phase == 2 ? "PHASE II" : "PHASE I");
        int phaseBg = phase >= 3 ? 0xFF5A1C4A : (phase == 2 ? 0xFF6B2218 : 0xFF3A301A);
        int phaseCol = phase >= 3 ? 0xFFE6A0FF : (phase == 2 ? 0xFFFF9A62 : 0xFFF4D070);

        int pw = fr.getStringWidth(phaseTxt) + 8;
        int px = x + BAR_W - pw;
        UiKit.rect(px, y, px + pw, y + 10, phaseBg);
        UiKit.rect(px, y, px + pw, y + 1, UiKit.GOLD_EDGE);
        fr.drawStringWithShadow(phaseTxt, px + 4, y + 1, phaseCol);

        int hpW = fr.getStringWidth(hpTxt);
        fr.drawStringWithShadow(hpTxt, px - hpW - 6, y + 1, 0xE6DFD2);

        String titleFit = UiKit.fit(fr, "\u00a7l", name, BAR_W - pw - hpW - 12);
        fr.drawStringWithShadow(titleFit, x + 2, y + 1, UiKit.GOLD_TEXT);

        // Main HP Bar with trailing lag damage bar
        int by = y + 12;
        int bh = 9;
        UiKit.inset(x, by, BAR_W, bh, 0xFF141116);
        int innerW = BAR_W - 2;
        int lagW = Math.round(innerW * UiKit.clamp01(lagPct));
        int fillW = Math.round(innerW * UiKit.clamp01(pct));
        if (lagW > fillW) {
            UiKit.rect(x + 1 + fillW, by + 1, x + 1 + lagW, by + bh - 1, 0xFFE6A638);
        }
        if (fillW > 0) {
            int barCol = elementBarColor(el);
            int barHi = elementBarLight(el);
            UiKit.rect(x + 1, by + 1, x + 1 + fillW, by + bh - 1, barCol);
            UiKit.rect(x + 1, by + 1, x + 1 + fillW, by + 3, barHi);
        }
        // Phase / quartile milestone ticks
        for (int q = 1; q <= 3; ++q) {
            int tx = x + 1 + (innerW * q) / 4;
            UiKit.rect(tx, by + 1, tx + 1, by + bh - 1, q == 2 ? 0x99F4D070 : 0x55C0A060);
        }

        // Posture / Stagger Bar
        int sy = y + 23;
        if (stun > 0) {
            float stunPct = Math.min(1.0f, stun / 60.0f);
            boolean pulse = (System.currentTimeMillis() / 160L) % 2 == 0;
            UiKit.bar(x, sy, BAR_W, 5, stunPct, pulse ? 0xFFFFD84A : 0xFFE0A422, 0xFFFFFFCC);
            String stTxt = "\u2726 STAGGERED (+45% DMG) \u2726";
            int stW = fr.getStringWidth(stTxt);
            UiKit.rect(x + (BAR_W - stW) / 2 - 4, y + 32, x + (BAR_W + stW) / 2 + 4, y + 42, 0xD0241A08);
            fr.drawStringWithShadow(stTxt, x + (BAR_W - stW) / 2, y + 33, pulse ? 0xFFFFF090 : 0xFFFFC840);
        } else {
            // 3 discrete posture pips
            int segGap = 3;
            int segW = (BAR_W - segGap * 2) / 3;
            for (int i = 0; i < 3; ++i) {
                int sx = x + i * (segW + segGap);
                int w = (i == 2) ? (x + BAR_W - sx) : segW;
                UiKit.inset(sx, sy, w, 5, 0xFF1A1610);
                if (i < posture) {
                    UiKit.rect(sx + 1, sy + 1, sx + w - 1, sy + 4, 0xFFE5B338);
                    UiKit.rect(sx + 1, sy + 1, sx + w - 1, sy + 2, 0xFFFFF09A);
                }
            }
        }

        // Unblockable / Domain Expansion warning banner below bar
        if (stun <= 0) {
            boolean domain = anim == EntityLSBoss.ANIM_DOMAIN;
            boolean red = anim == EntityLSBoss.ANIM_CHANNEL || anim == EntityLSBoss.ANIM_LUNGE
                    || anim == EntityLSBoss.ANIM_KNEEL || anim == EntityLSBoss.ANIM_RAISE;
            if (domain || red) {
                boolean flash = (System.currentTimeMillis() / 140L) % 2 == 0;
                String warn = domain ? "\u2726 DOMAIN EXPANSION \u2726" : "!! UNBLOCKABLE ATTACK — DODGE !!";
                int ww = fr.getStringWidth(warn);
                int wx = x + (BAR_W - ww) / 2;
                int bg = domain ? 0xD8241038 : 0xD8380E10;
                int edge = domain ? 0xFFC678FF : 0xFFFF4C4C;
                int fg = domain ? (flash ? 0xFFF4D8FF : 0xFFC68BFF) : (flash ? 0xFFFFE066 : 0xFFFF5A5A);
                UiKit.rect(wx - 6, y + 32, wx + ww + 6, y + 43, bg);
                UiKit.rect(wx - 6, y + 32, wx + ww + 6, y + 33, edge);
                fr.drawStringWithShadow(warn, wx, y + 34, fg);
            }
        }

        GlStateManager.popMatrix();
    }

    private static void drawWarlordBar(Minecraft mc, EntityLivingBase wl, int sw, int y, float dt) {
        FontRenderer fr = mc.fontRenderer;
        int x = (sw - BAR_W) / 2;
        float maxHp = Math.max(1.0f, wl.getMaxHealth());
        float hp = Math.max(0.0f, Math.min(maxHp, wl.getHealth()));
        float pct = hp / maxHp;
        float lagPct = updateLag(wl.getEntityId(), pct, dt);

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        UiKit.rect(x - 6, y - 3, x + BAR_W + 6, y + 25, 0xCC160D0E);
        UiKit.rect(x - 5, y - 2, x + BAR_W + 5, y - 1, UiKit.GOLD_EDGE);
        UiKit.rect(x - 5, y + 23, x + BAR_W + 5, y + 24, UiKit.GOLD_DARK);

        String name = strip(wl.getDisplayName().getUnformattedText());
        String hpTxt = Math.round(hp) + " / " + Math.round(maxHp);
        fr.drawStringWithShadow("\u00a7l" + name, x + 2, y + 1, 0xFFFF8A78);
        fr.drawStringWithShadow(hpTxt, x + BAR_W - fr.getStringWidth(hpTxt) - 2, y + 1, 0xE6DFD2);

        int by = y + 12;
        UiKit.inset(x, by, BAR_W, 8, 0xFF141116);
        int innerW = BAR_W - 2;
        int lagW = Math.round(innerW * UiKit.clamp01(lagPct));
        int fillW = Math.round(innerW * UiKit.clamp01(pct));
        if (lagW > fillW) {
            UiKit.rect(x + 1 + fillW, by + 1, x + 1 + lagW, by + 7, 0xFFE6A638);
        }
        if (fillW > 0) {
            UiKit.rect(x + 1, by + 1, x + 1 + fillW, by + 7, 0xFFA81E28);
            UiKit.rect(x + 1, by + 1, x + 1 + fillW, by + 3, 0xFFE45058);
        }
        GlStateManager.popMatrix();
    }
}
