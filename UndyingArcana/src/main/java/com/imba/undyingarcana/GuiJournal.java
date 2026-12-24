package com.imba.undyingarcana;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.toasts.GuiToast;
import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/**
 * Undying Arcana Quest Journal (V3 — Classic UiKit Art Style + Modern 2-Pane Chapter Layout):
 * - Top Horizontal 8-Chapter Ribbon (with active arcane ring & green ready indicator pip)
 * - Spacious 2-Pane Open Journal: Left Chapter Milestone Strip + Quest Cards with 1-click inline Claim;
 *   Right Open Detail View with TIP box, clickable Locked Prerequisites, Objectives, Fixed & Choice Rewards
 * - Level-Scaled Rotating Daily Bounties with Free/Coin Reroll & Daily Bonus Chest
 */
@SideOnly(Side.CLIENT)
public class GuiJournal extends GuiScreen {
    static boolean on;
    static Map<String, QuestDefs.Chapter> chapters = new LinkedHashMap<String, QuestDefs.Chapter>();
    static Map<String, QuestDefs.Quest> defs = new LinkedHashMap<String, QuestDefs.Quest>();
    static Map<String, QuestDefs.Quest> dailyDefs = new LinkedHashMap<String, QuestDefs.Quest>();
    static Map<String, int[]> prog = new HashMap<String, int[]>();
    static Set<String> claimed = new HashSet<String>();
    static Set<String> claimedMilestones = new HashSet<String>();
    static List<String> tracked = new ArrayList<String>();
    static List<String> activeDailyIds = new ArrayList<String>();
    static int dailyTier = 1;
    static boolean dailyFreeReroll = true;
    static boolean dailyBonusClaimed = false;
    static int pouch = 0;

    private static String[] parts = new String[0];
    private static KeyBinding key;
    private static String lastChapter = "";
    private static String lastSel = "";
    private static final Map<String, ItemStack> STACKS = new HashMap<String, ItemStack>();
    private static final Map<String, Integer> CHOICE_PICK = new HashMap<String, Integer>();
    private static final ItemStack CHEST_ICON = new ItemStack(Blocks.CHEST);

    private static final int CARD_H = 31;
    private static final int CARD_STEP = 33;
    private static final String[] STATE_NAME = new String[]{"Locked", "In Progress", "Ready to Claim", "Completed"};
    private static final int[] STATE_COL = new int[]{0x8A8070, 0xFFD050, 0x70FF88, 0x6EC07A};

    private final UiKit.Anim a = new UiKit.Anim();
    private int x0, y0, W, H;
    private String chapterId = lastChapter;
    private String sel = lastSel;
    private int filterMode = 0; // 0=All, 1=Ready, 2=Active
    private boolean inspectingMilestone = false;
    private float scroll = 0.0f;
    private int scrollTarget = 0;
    private long selChanged = System.nanoTime();
    private int seenHash = 0;

    private List<QuestDefs.Chapter> chapterList = new ArrayList<QuestDefs.Chapter>();
    private List<QuestDefs.Quest> rows = new ArrayList<QuestDefs.Quest>();
    private ItemStack hoverItem;
    private List<String> hoverLines;

    // Click hitboxes populated each draw frame
    private final List<Hit> hits = new ArrayList<Hit>();

    private static final class Hit {
        final int x, y, w, h;
        final Runnable action;
        Hit(int x, int y, int w, int h, Runnable action) {
            this.x = x; this.y = y; this.w = w; this.h = h; this.action = action;
        }
    }

    public static String keyName() {
        return key == null ? "U" : key.getDisplayName();
    }

    public static void registerKey() {
        key = new KeyBinding("key.undyingarcana.journal", KeyConflictContext.IN_GAME, 22, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(key);
    }

    static QuestDefs.Quest findDef(String id) {
        if (id == null || id.isEmpty()) return null;
        QuestDefs.Quest q = defs.get(id);
        return q != null ? q : dailyDefs.get(id);
    }

    static void receiveDefs(SkillNet.MsgQuestDefs m) {
        on = m.on;
        if (!m.on) {
            chapters = new LinkedHashMap<String, QuestDefs.Chapter>();
            defs = new LinkedHashMap<String, QuestDefs.Quest>();
            dailyDefs = new LinkedHashMap<String, QuestDefs.Quest>();
            prog.clear();
            claimed.clear();
            claimedMilestones.clear();
            tracked.clear();
            activeDailyIds.clear();
            pouch = 0;
            parts = new String[0];
            return;
        }
        if (m.index == 0 || parts.length != m.total) {
            parts = new String[m.total];
        }
        parts[m.index] = m.part;
        for (String s : parts) {
            if (s == null) return;
        }
        QuestDefs.Pack pack = QuestDefs.GSON.fromJson(String.join("", parts), QuestDefs.Pack.class);
        LinkedHashMap<String, QuestDefs.Chapter> chMap = new LinkedHashMap<String, QuestDefs.Chapter>();
        if (pack.chapters != null) {
            for (QuestDefs.Chapter c : pack.chapters) {
                chMap.put(c.id, c);
            }
        }
        LinkedHashMap<String, QuestDefs.Quest> qMap = new LinkedHashMap<String, QuestDefs.Quest>();
        if (pack.quests != null) {
            for (QuestDefs.Quest q : pack.quests) {
                qMap.put(q.id, q);
            }
        }
        LinkedHashMap<String, QuestDefs.Quest> dMap = new LinkedHashMap<String, QuestDefs.Quest>();
        if (pack.dailies != null) {
            for (QuestDefs.Quest q : pack.dailies) {
                dMap.put(q.id, q);
            }
        }
        chapters = chMap;
        defs = qMap;
        dailyDefs = dMap;
    }

    static void receiveProgress(String json) {
        JsonObject root = new JsonParser().parse(json).getAsJsonObject();
        HashMap<String, int[]> np = new HashMap<String, int[]>();
        HashSet<String> nc = new HashSet<String>();
        if (root.has("q") && root.get("q").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("q").entrySet()) {
                JsonObject o = e.getValue().getAsJsonObject();
                JsonArray a = o.getAsJsonArray("p");
                int[] v = new int[a.size()];
                for (int i = 0; i < v.length; ++i) {
                    v[i] = a.get(i).getAsInt();
                }
                np.put(e.getKey(), v);
                if (o.has("c") && o.get("c").getAsBoolean()) {
                    nc.add(e.getKey());
                }
            }
        }
        // Trigger completion toast for newly completed quests
        if (!prog.isEmpty() || !claimed.isEmpty()) {
            for (QuestDefs.Quest q : defs.values()) {
                if (!nc.contains(q.id) && done(q, np.get(q.id)) && !done(q, prog.get(q.id))) {
                    Minecraft.getMinecraft().getToastGui().add(new Toast(q.title, stackOf(q.icon)));
                }
            }
            for (String did : activeDailyIds) {
                QuestDefs.Quest q = dailyDefs.get(did);
                if (q != null && !nc.contains(q.id) && done(q, np.get(q.id)) && !done(q, prog.get(q.id))) {
                    Minecraft.getMinecraft().getToastGui().add(new Toast(q.title, stackOf(q.icon)));
                }
            }
        }
        prog = np;
        claimed = nc;

        ArrayList<String> t = new ArrayList<String>();
        if (root.has("t") && root.get("t").isJsonArray()) {
            for (JsonElement e : root.getAsJsonArray("t")) {
                t.add(e.getAsString());
            }
        }
        tracked = t;

        HashSet<String> mcSet = new HashSet<String>();
        if (root.has("mc") && root.get("mc").isJsonArray()) {
            for (JsonElement e : root.getAsJsonArray("mc")) {
                mcSet.add(e.getAsString());
            }
        }
        claimedMilestones = mcSet;
        pouch = root.has("pouch") ? root.get("pouch").getAsInt() : 0;

        if (root.has("daily") && root.get("daily").isJsonObject()) {
            JsonObject dj = root.getAsJsonObject("daily");
            dailyTier = dj.has("tier") ? Math.max(1, dj.get("tier").getAsInt()) : 1;
            dailyFreeReroll = !dj.has("freeReroll") || dj.get("freeReroll").getAsBoolean();
            dailyBonusClaimed = dj.has("bonusClaimed") && dj.get("bonusClaimed").getAsBoolean();
            ArrayList<String> dids = new ArrayList<String>();
            if (dj.has("ids") && dj.get("ids").isJsonArray()) {
                for (JsonElement e : dj.getAsJsonArray("ids")) {
                    dids.add(e.getAsString());
                }
            }
            activeDailyIds = dids;
        }
    }

    static boolean done(QuestDefs.Quest q, int[] p) {
        if (q == null || p == null) return false;
        for (int i = 0; i < q.goals.size(); ++i) {
            if (i < p.length && p[i] >= q.goals.get(i).count) continue;
            return false;
        }
        return true;
    }

    static boolean complete(QuestDefs.Quest q) {
        return q != null && done(q, prog.get(q.id));
    }

    static boolean unlocked(QuestDefs.Quest q) {
        if (q == null) return false;
        for (String r : q.requires) {
            QuestDefs.Quest req = findDef(r);
            if (req == null || claimed.contains(r) || complete(req)) continue;
            return false;
        }
        return true;
    }

    static int state(QuestDefs.Quest q) {
        if (q == null) return 0;
        if (claimed.contains(q.id)) return 3;
        if (!unlocked(q)) return 0;
        return complete(q) ? 2 : 1;
    }

    static boolean hasAnyReady() {
        if (!on) return false;
        for (QuestDefs.Quest q : defs.values()) {
            if (state(q) == 2) return true;
        }
        int dailyClaimed = 0;
        for (String did : activeDailyIds) {
            QuestDefs.Quest q = dailyDefs.get(did);
            if (q == null) continue;
            if (state(q) == 2) return true;
            if (claimed.contains(q.id)) dailyClaimed++;
        }
        return dailyClaimed >= 3 && !dailyBonusClaimed;
    }

    static ItemStack stackOf(String spec) {
        return STACKS.computeIfAbsent(spec, s -> {
            try {
                ItemStack st = Quests.parseStack(s);
                return st.isEmpty() ? new ItemStack(Items.BOOK) : st;
            } catch (Exception e) {
                return new ItemStack(Items.BOOK);
            }
        });
    }

    public GuiJournal() {
        this(0);
    }

    public GuiJournal(int ignored) {
    }

    public void initGui() {
        this.W = Math.max(360, Math.min(476, this.width - 10));
        // 238: the smallest page that holds a quest with its reward choices; a smaller screen shrinks it
        this.H = Math.max(238, Math.min(266, this.height - 32));
        this.x0 = (this.width - this.W) / 2;
        this.y0 = HubNav.panelY(this.height, this.H);
        this.rebuild();
        if (Tutorial.Client.on) {
            SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(Tutorial.OP_OPENED, ""));
        }
    }

    private List<QuestDefs.Quest> questsInChapter(QuestDefs.Chapter ch) {
        ArrayList<QuestDefs.Quest> out = new ArrayList<QuestDefs.Quest>();
        if (ch == null) return out;
        if (ch.daily) {
            for (String id : activeDailyIds) {
                QuestDefs.Quest q = dailyDefs.get(id);
                if (q != null) out.add(q);
            }
            return out;
        }
        for (QuestDefs.Quest q : defs.values()) {
            if (ch.id.equals(q.effectiveChapter())) {
                out.add(q);
            }
        }
        return out;
    }

    private int claimedInChapter(QuestDefs.Chapter ch) {
        int n = 0;
        for (QuestDefs.Quest q : this.questsInChapter(ch)) {
            if (claimed.contains(q.id)) ++n;
        }
        return n;
    }

    private boolean milestoneReady(QuestDefs.Chapter ch) {
        if (ch == null) return false;
        if (ch.daily) {
            return !dailyBonusClaimed && this.claimedInChapter(ch) >= 3;
        }
        return ch.milestoneNeed > 0 && !claimedMilestones.contains(ch.id) && this.claimedInChapter(ch) >= ch.milestoneNeed;
    }

    private boolean milestoneClaimed(QuestDefs.Chapter ch) {
        if (ch == null) return false;
        return ch.daily ? dailyBonusClaimed : claimedMilestones.contains(ch.id);
    }

    private int readyInChapter(QuestDefs.Chapter ch) {
        int n = this.milestoneReady(ch) ? 1 : 0;
        for (QuestDefs.Quest q : this.questsInChapter(ch)) {
            if (state(q) == 2) ++n;
        }
        return n;
    }

    private int countReadyClaimAll() {
        int n = 0;
        for (QuestDefs.Quest q : defs.values()) {
            if (state(q) == 2 && (q.choices == null || q.choices.isEmpty())) ++n;
        }
        for (String id : activeDailyIds) {
            QuestDefs.Quest q = dailyDefs.get(id);
            if (q != null && state(q) == 2 && (q.choices == null || q.choices.isEmpty())) ++n;
        }
        return n;
    }

    private int countCoreClaimed() {
        int n = 0;
        for (QuestDefs.Quest q : defs.values()) {
            if (claimed.contains(q.id)) ++n;
        }
        return n;
    }

    private QuestDefs.Chapter currentChapter() {
        QuestDefs.Chapter ch = chapters.get(this.chapterId);
        if (ch == null && !this.chapterList.isEmpty()) {
            ch = this.chapterList.get(0);
            this.chapterId = ch.id;
        }
        return ch;
    }

    private void rebuild() {
        this.chapterList = new ArrayList<QuestDefs.Chapter>(chapters.values());
        QuestDefs.Chapter ch = this.currentChapter();
        this.rows = new ArrayList<QuestDefs.Quest>();
        if (ch != null) {
            for (QuestDefs.Quest q : this.questsInChapter(ch)) {
                int st = state(q);
                if (this.filterMode == 1 && st != 2) continue;
                if (this.filterMode == 2 && st != 1 && st != 2) continue;
                this.rows.add(q);
            }
            this.rows.sort((p, q) -> Integer.compare(sortRank(state(p)), sortRank(state(q))));
        }
        boolean foundSel = false;
        for (QuestDefs.Quest q : this.rows) {
            if (q.id.equals(this.sel)) {
                foundSel = true;
                break;
            }
        }
        if (!foundSel && !this.inspectingMilestone) {
            this.select(this.rows.isEmpty() ? "" : this.rows.get(0).id);
        }
    }

    private static int sortRank(int st) {
        return st == 2 ? 0 : (st == 1 ? 1 : (st == 0 ? 2 : 3));
    }

    private void select(String id) {
        this.inspectingMilestone = false;
        if (!id.equals(this.sel)) {
            this.sel = id;
            this.selChanged = System.nanoTime();
        }
    }

    private void jumpToQuest(String id) {
        QuestDefs.Quest q = findDef(id);
        if (q == null) return;
        this.chapterId = q.effectiveChapter();
        this.filterMode = 0;
        this.scrollTarget = 0;
        this.inspectingMilestone = false;
        this.sel = q.id;
        this.selChanged = System.nanoTime();
        this.rebuild();
    }

    private void rebuildIfChanged() {
        int h = defs.size() * 31 + claimed.hashCode() * 7 + claimedMilestones.hashCode() * 13 + prog.size() * 5 + activeDailyIds.hashCode() + (dailyBonusClaimed ? 1 : 0);
        for (QuestDefs.Quest q : defs.values()) {
            h = h * 31 + state(q);
        }
        if (h != this.seenHash) {
            this.seenHash = h;
            this.rebuild();
        }
    }

    private void addHit(int x, int y, int w, int h, Runnable action) {
        this.hits.add(new Hit(x, y, w, h, action));
    }

    private void drawBevelBtn(int x, int y, int w, int h, String label, boolean enabled, float hover, int bgBase, int bgHover, int topCol, int textCol) {
        int bg = enabled ? UiKit.blend(bgBase, bgHover, hover) : 0xFF1A1816;
        int top = enabled ? topCol : 0xFF3E3A34;
        UiKit.rect(x, y, x + w, y + h, 0xFF000000);
        UiKit.rect(x + 1, y + 1, x + w - 1, y + h - 1, bg);
        UiKit.rect(x + 1, y + 1, x + w - 1, y + 2, top);
        UiKit.rect(x + 1, y + h - 2, x + w - 1, y + h - 1, 0xFF14100C);
        int tw = this.fontRenderer.getStringWidth(label);
        this.fontRenderer.drawStringWithShadow(label, x + (w - tw) / 2, y + (h - 8) / 2, textCol);
        GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static String shortItemName(ItemStack s) {
        String n = s.getDisplayName();
        n = n.replace("Iron ", "").replace("Uncut ", "").replace("Scroll of ", "");
        return n;
    }

    protected void mouseClicked(int rawX, int rawY, int button) throws IOException {
        int mx = UiKit.fitX(this, this.fitScale(), rawX);
        int my = UiKit.fitY(this, this.fitScale(), rawY);
        super.mouseClicked(mx, my, button);
        if (button != 0) {
            return;
        }
        if (HubNav.click(this.mc, this, HubNav.QUESTS, this.x0, this.y0, this.W, mx, my)) {
            return;
        }
        if (this.a.openT(0.24f) < 0.85f) {
            return;
        }
        // Iterate in reverse so top-most inline buttons win over underlying card clicks!
        for (int i = this.hits.size() - 1; i >= 0; --i) {
            Hit h = this.hits.get(i);
            if (UiKit.in(mx, my, h.x, h.y, h.w, h.h)) {
                h.action.run();
                return;
            }
        }
    }

    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) {
            int maxScroll = Math.max(0, this.rows.size() * CARD_STEP - this.deckH());
            this.scrollTarget = Math.max(0, Math.min(maxScroll, this.scrollTarget + (d > 0 ? -CARD_STEP : CARD_STEP)));
        }
    }

    protected void keyTyped(char c, int code) throws IOException {
        if (key != null && code == key.getKeyCode()) {
            this.mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(c, code);
    }

    public void onGuiClosed() {
        lastChapter = this.chapterId;
        lastSel = this.sel;
    }

    public boolean doesGuiPauseGame() {
        return false;
    }

    private int bodyY() { return this.y0 + 53; }
    private int bodyH() { return this.H - 61; }
    private int leftX() { return this.x0 + 9; }
    private int leftW() { return Math.round((float) (this.W - 22) * 0.445f); }
    private int rightX() { return this.leftX() + this.leftW() + 5; }
    private int rightW() { return this.x0 + this.W - 9 - this.rightX(); }
    private int deckY() { return this.bodyY() + 49; }
    private int deckH() { return Math.max(40, this.bodyY() + this.bodyH() - this.deckY() - 3); }

    public void drawScreen(int rawX, int rawY, float pt) {
        float k = this.fitScale();
        UiKit.beginFit(this, k);
        try {
            this.drawFitted(UiKit.fitX(this, k, rawX), UiKit.fitY(this, k, rawY), pt);
        } finally {
            UiKit.endOpen();
        }
    }

    private float fitScale() {
        return UiKit.fit(this, this.W, this.H + HubNav.HEIGHT + HubNav.GAP);
    }

    private void drawFitted(int mx, int my, float pt) {
        this.a.frame();
        this.rebuildIfChanged();
        this.hits.clear();
        this.hoverItem = null;
        this.hoverLines = null;

        float open = UiKit.easeOutCubic(this.a.openT(0.22f));
        int dim = Math.round(144.0f * open);
        this.drawGradientRect(-this.width, -this.height, this.width * 2, this.height * 2, dim << 24, (dim + 16) << 24);
        UiKit.beginOpen(this.a, this.x0 + this.W / 2, this.y0 + this.H / 2);

        // Unified Character Hub tab bar
        HubNav.draw(this.fontRenderer, this.a, HubNav.QUESTS, this.x0, this.y0, this.W, mx, my);

        // Classic UiKit panel + header
        UiKit.panel(this.x0, this.y0, this.W, this.H);
        this.fontRenderer.drawStringWithShadow("\u00a7lQUEST JOURNAL", this.x0 + 11, this.y0 + 8, 0xFFE38A);
        UiKit.rect(this.x0 + 9, this.y0 + 21, this.x0 + this.W - 9, this.y0 + 22, 0xFF6B5A36);

        // Overall progress bar next to title
        int coreDone = this.countCoreClaimed();
        int coreTotal = Math.max(1, defs.size());
        int progX = this.x0 + 17 + this.fontRenderer.getStringWidth("\u00a7lQUEST JOURNAL");

        // Top-right action buttons
        int rx = this.x0 + this.W - 9;
        String tipLbl = Tutorial.Client.tipsOff ? "Tips:Off" : "Tips:On";
        int tw = this.fontRenderer.getStringWidth(tipLbl) + 8;
        boolean th = UiKit.in(mx, my, rx - tw, this.y0 + 5, tw, 14);
        this.drawBevelBtn(rx - tw, this.y0 + 5, tw, 14, tipLbl, true, this.a.to("tips", th ? 1.0f : 0.0f, 18.0f), 0xFF34302C, 0xFF464038, 0xFF827866, 0xFFDAD2C2);
        this.addHit(rx - tw, this.y0 + 5, tw, 14, () -> { Tutorial.Client.tipsOff = !Tutorial.Client.tipsOff; UiKit.click(); });
        rx -= tw + 3;

        if (StoryClient.state.on) {
            String sLbl = I18n.format(StoryClient.K + "title") + (StoryClient.state.waiting && StoryClient.state.mode == Story.FULL ? " \u00a7a!" : "");
            int sw = this.fontRenderer.getStringWidth(sLbl) + 8;
            boolean sh = UiKit.in(mx, my, rx - sw, this.y0 + 5, sw, 14);
            this.drawBevelBtn(rx - sw, this.y0 + 5, sw, 14, sLbl, true, this.a.to("story", sh ? 1.0f : 0.0f, 18.0f), 0xFF4A3214, 0xFF6A481C, 0xFFE8A84A, 0xFFFFEAC0);
            this.addHit(rx - sw, this.y0 + 5, sw, 14, () -> { UiKit.click(); this.mc.displayGuiScreen(new GuiStoryLog()); });
            rx -= sw + 3;
        }

        String gLbl = "Guide";
        int gw = this.fontRenderer.getStringWidth(gLbl) + 8;
        boolean gh = UiKit.in(mx, my, rx - gw, this.y0 + 5, gw, 14);
        this.drawBevelBtn(rx - gw, this.y0 + 5, gw, 14, gLbl, true, this.a.to("guide", gh ? 1.0f : 0.0f, 18.0f), 0xFF26425C, 0xFF345C80, 0xFF66CCFF, 0xFFE8F6FF);
        this.addHit(rx - gw, this.y0 + 5, gw, 14, () -> { UiKit.click(); this.mc.displayGuiScreen(new GuiGuideBook(this)); });
        rx -= gw + 3;

        String uLbl = I18n.format(Tutorial.Client.on ? "tutorial.undyingarcana.btn.skip" : "tutorial.undyingarcana.btn.start");
        int uw = this.fontRenderer.getStringWidth(uLbl) + 8;
        boolean uh = UiKit.in(mx, my, rx - uw, this.y0 + 5, uw, 14);
        this.drawBevelBtn(rx - uw, this.y0 + 5, uw, 14, uLbl, true, this.a.to("tutorial", uh ? 1.0f : 0.0f, 18.0f), 0xFF34302C, 0xFF464038, 0xFF827866, 0xFFDAD2C2);
        this.addHit(rx - uw, this.y0 + 5, uw, 14, () -> { Tutorial.Client.toggle(); UiKit.click(); });
        rx -= uw + 3;

        int readyAll = this.countReadyClaimAll();
        if (readyAll >= 1) {
            String cLbl = "\u2726 Claim All (" + readyAll + ")";
            int cw = this.fontRenderer.getStringWidth(cLbl) + 8;
            boolean ch = UiKit.in(mx, my, rx - cw, this.y0 + 5, cw, 14);
            this.drawBevelBtn(rx - cw, this.y0 + 5, cw, 14, cLbl, true, this.a.to("claimall", ch ? 1.0f : 0.0f, 18.0f), 0xFF225C30, 0xFF2E7E42, 0xFF6CE87E, 0xFFECFFEC);
            this.addHit(rx - cw, this.y0 + 5, cw, 14, () -> {
                SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(4, "", 0));
                UiKit.click();
            });
            rx -= cw + 3;
        }
        if (pouch > 0) {
            String pLbl = "Pouch (" + pouch + ")";
            int pw = this.fontRenderer.getStringWidth(pLbl) + 8;
            boolean ph = UiKit.in(mx, my, rx - pw, this.y0 + 5, pw, 14);
            this.drawBevelBtn(rx - pw, this.y0 + 5, pw, 14, pLbl, true, this.a.to("pouch", ph ? 1.0f : 0.0f, 18.0f), 0xFF4C3A18, 0xFF6A5222, 0xFFFFD050, 0xFFFFF0C0);
            this.addHit(rx - pw, this.y0 + 5, pw, 14, () -> {
                SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(3, "", 0));
                UiKit.click();
            });
            rx -= pw + 3;
        }
        // the progress takes what the buttons leave
        String prog = coreDone + "/" + defs.size();
        int pgw = this.fontRenderer.getStringWidth(prog);
        if (progX + 58 + pgw < rx) {
            UiKit.bar(progX, this.y0 + 9, 54, 6, (float) coreDone / (float) coreTotal, 0xFFC4902A, 0xFFFFE070);
            this.fontRenderer.drawString(prog, progX + 58, this.y0 + 8, 0xD8CEB8);
        } else if (progX + pgw < rx) {
            this.fontRenderer.drawString(prog, progX, this.y0 + 8, 0xD8CEB8);
        }

        // TOP HORIZONTAL 8-CHAPTER RIBBON
        this.drawChapterRibbon(mx, my);

        // 2-PANE OPEN JOURNAL
        int lx = this.leftX(), lw = this.leftW(), by = this.bodyY(), bh = this.bodyH();
        int dx = this.rightX(), dw = this.rightW();
        UiKit.inset(lx, by, lw, bh, 0xDA0E0C0A);
        UiKit.inset(dx, by, dw, bh, 0xDA0E0C0A);

        QuestDefs.Chapter curCh = this.currentChapter();
        this.drawLeftPane(mx, my, curCh, lx, by, lw, bh);
        this.drawRightPane(mx, my, curCh, dx, by, dw, bh);

        UiKit.endOpen();
        super.drawScreen(mx, my, pt);

        if (this.hoverItem != null) {
            this.renderToolTip(this.hoverItem, mx, my);
        } else if (this.hoverLines != null && !this.hoverLines.isEmpty()) {
            this.drawHoveringText(this.hoverLines, mx, my);
        }
    }

    private void drawChapterRibbon(int mx, int my) {
        int count = this.chapterList.size();
        if (count == 0) return;
        int ribbonX = this.x0 + 9;
        int ribbonY = this.y0 + 25;
        int availW = this.W - 18;
        int gap = 2;
        int tabW = (availW - gap * (count - 1)) / count;

        for (int i = 0; i < count; ++i) {
            final QuestDefs.Chapter ch = this.chapterList.get(i);
            int tx = ribbonX + i * (tabW + gap);
            boolean sel = ch.id.equals(this.chapterId);
            boolean hov = UiKit.in(mx, my, tx, ribbonY, tabW, 24);
            float anim = this.a.to("ch_" + ch.id, sel ? 1.0f : (hov ? 0.45f : 0.0f), 18.0f);
            int bg = UiKit.blend(0xD212100F, 0xEB2C2518, anim);
            UiKit.inset(tx, ribbonY, tabW, 24, bg);

            int accent = 0xFF000000 | (ch.color & 0xFFFFFF);
            if (sel) {
                UiKit.magicCircle(1, tx + 11, ribbonY + 12, 10.0f, this.a.time() * 0.7f, (128 << 24) | (ch.color & 0xFFFFFF));
                GlStateManager.enableBlend();
                UiKit.rect(tx + 1, ribbonY + 22, tx + tabW - 1, ribbonY + 24, accent);
            }
            UiKit.item(this.itemRender, stackOf(ch.icon), tx + 3, ribbonY + 4);
            int done = this.claimedInChapter(ch);
            int tot = this.questsInChapter(ch).size();
            int ready = this.readyInChapter(ch);

            if (tabW >= 46) {
                int txtX = tx + 21;
                int maxW = tabW - 23;
                // the number alone says more than a name cut off after two letters; the full title shows on hover
                int dot = ch.shortTitle.indexOf(". ");
                String lbl = dot > 0 && this.fontRenderer.getStringWidth(ch.shortTitle) > maxW ? ch.shortTitle.substring(0, dot) : UiKit.fit(this.fontRenderer, "", ch.shortTitle, maxW);
                this.fontRenderer.drawStringWithShadow(lbl, txtX, ribbonY + 4, sel ? 0xFFF4D4 : 0xB8B0A0);
                this.fontRenderer.drawString(done + "/" + tot, txtX, ribbonY + 14, sel ? (ch.color & 0xFFFFFF) : 0x7A7266);
            }
            if (ready > 0) {
                UiKit.rect(tx + tabW - 6, ribbonY + 2, tx + tabW - 2, ribbonY + 6, 0xFF5CF280);
            }
            if (hov) {
                ArrayList<String> tip = new ArrayList<String>();
                tip.add("\u00a76\u00a7l" + ch.title + (ch.levelRange.isEmpty() ? "" : " \u00a77(" + ch.levelRange + ")"));
                if (!ch.subtitle.isEmpty()) tip.add("\u00a77" + ch.subtitle);
                tip.add("\u00a7fProgress: \u00a7e" + done + "/" + tot + (ready > 0 ? " \u00a7a(" + ready + " ready!)" : ""));
                this.hoverLines = tip;
            }
            this.addHit(tx, ribbonY, tabW, 24, () -> {
                if (!ch.id.equals(this.chapterId) || this.inspectingMilestone) {
                    this.chapterId = ch.id;
                    this.scrollTarget = 0;
                    this.inspectingMilestone = false;
                    this.sel = "";
                    this.rebuild();
                    UiKit.click();
                }
            });
        }
    }

    private void drawLeftPane(int mx, int my, QuestDefs.Chapter ch, int lx, int by, int lw, int bh) {
        if (ch == null) return;
        int bx = lx + 4;
        int bw = lw - 8;
        int stripY = by + 4;
        int accent = 0xFF000000 | (ch.color & 0xFFFFFF);

        // Chapter Milestone / Daily Banner Strip (30px)
        UiKit.rect(bx, stripY, bx + bw, stripY + 30, ch.daily ? 0xE6162020 : 0xE61C1813);
        UiKit.rect(bx, stripY, bx + bw, stripY + 1, accent);

        int done = this.claimedInChapter(ch);
        int need = ch.daily ? 3 : Math.max(1, ch.milestoneNeed);
        boolean mReady = this.milestoneReady(ch);
        boolean mClaimed = this.milestoneClaimed(ch);

        if (ch.daily) {
            String tierLbl = "Tier " + (dailyTier == 1 ? "I" : (dailyTier == 2 ? "II" : "III")) + " Daily";
            this.fontRenderer.drawStringWithShadow(tierLbl, bx + 4, stripY + 4, ch.color & 0xFFFFFF);

            // Reroll button (top-right of daily banner)
            String rrLbl = dailyFreeReroll ? "Reroll Free" : "Reroll 25c";
            int rrw = this.fontRenderer.getStringWidth(rrLbl) + 8;
            boolean rrh = UiKit.in(mx, my, bx + bw - rrw - 2, stripY + 3, rrw, 12);
            this.drawBevelBtn(bx + bw - rrw - 2, stripY + 3, rrw, 12, rrLbl, true, this.a.to("reroll", rrh ? 1.0f : 0.0f, 18.0f), 0xFF1C4248, 0xFF285C64, 0xFF5CE8D6, 0xFFE4FFFA);
            this.addHit(bx + bw - rrw - 2, stripY + 3, rrw, 12, () -> {
                SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(6, "", 0));
                UiKit.click();
            });

            // Daily Bonus Progress + Bonus Chest button
            String bLbl = mClaimed ? "\u2714 Bonus" : (mReady ? "\u2726 Bonus!" : "Bonus " + Math.min(done, 3) + "/3");
            int bbw = this.fontRenderer.getStringWidth(bLbl) + 8;
            UiKit.bar(bx + 4, stripY + 19, Math.max(30, bw - bbw - 12), 6, (float) done / 3.0f, 0xFF3AC6B4, 0xFFA0FFF2);
            boolean bbh = UiKit.in(mx, my, bx + bw - bbw - 2, stripY + 16, bbw, 12);
            float pulse = mReady ? 0.5f + 0.5f * (float) Math.sin(this.a.time() * 5.0f) : 0.0f;
            this.drawBevelBtn(bx + bw - bbw - 2, stripY + 16, bbw, 12, bLbl, !mClaimed, Math.max(pulse * 0.5f, bbh ? 1.0f : 0.0f),
                    mReady ? 0xFF483614 : 0xFF242220, 0xFF684E1E, mReady ? 0xFFFFD856 : 0xFF6C6252, mClaimed ? 0xFF70DF80 : (mReady ? 0xFFFFF4B8 : 0xFFB8B0A0));
            this.addHit(bx + bw - bbw - 2, stripY + 16, bbw, 12, () -> {
                this.inspectingMilestone = true;
                this.selChanged = System.nanoTime();
                UiKit.click();
            });
        } else {
            String cLbl = mClaimed ? "\u2714 Chest" : (mReady ? "\u2726 Chest!" : "Chest " + Math.min(done, need) + "/" + need);
            int cbw = this.fontRenderer.getStringWidth(cLbl) + 10;
            UiKit.drawFit(this.fontRenderer, ch.title, bx + 4, stripY + 4, bw - cbw - 10, ch.color & 0xFFFFFF, true);
            this.fontRenderer.drawString(ch.levelRange, bx + 4, stripY + 13, 0x9E9484);
            UiKit.bar(bx + 4, stripY + 22, Math.max(30, bw - cbw - 12), 5, (float) done / (float) need, accent, 0xFFFFE482);

            boolean cbh = UiKit.in(mx, my, bx + bw - cbw - 2, stripY + 7, cbw, 16);
            float pulse = mReady ? 0.5f + 0.5f * (float) Math.sin(this.a.time() * 5.0f) : 0.0f;
            this.drawBevelBtn(bx + bw - cbw - 2, stripY + 7, cbw, 16, cLbl, true, Math.max(pulse * 0.5f, cbh ? 1.0f : 0.0f),
                    mReady ? 0xFF4A3816 : (this.inspectingMilestone ? 0xFF3A301A : 0xFF26221C), 0xFF6A5020,
                    mReady ? 0xFFFFD45A : (mClaimed ? 0xFF5CA866 : 0xFF8A764E), mClaimed ? 0xFF78DF88 : (mReady ? 0xFFFFF2B0 : 0xFFE6D6B0));
            if (cbh) {
                ArrayList<String> tip = new ArrayList<String>();
                tip.add("\u00a76\u00a7l" + ch.shortTitle + " Milestone Chest");
                tip.add("\u00a77Complete " + need + " quests in this chapter (" + done + "/" + need + ")");
                tip.add("\u00a7eClick to view" + (mReady ? " & claim!" : " rewards"));
                this.hoverLines = tip;
            }
            this.addHit(bx + bw - cbw - 2, stripY + 7, cbw, 16, () -> {
                this.inspectingMilestone = true;
                this.selChanged = System.nanoTime();
                UiKit.click();
            });
        }

        // Clean text filter tabs (All / Ready / Active) — NO bulky boxes!
        int fy = stripY + 33;
        List<QuestDefs.Quest> chAll = this.questsInChapter(ch);
        int cntReady = 0, cntAct = 0;
        for (QuestDefs.Quest q : chAll) {
            int st = state(q);
            if (st == 2) ++cntReady;
            if (st == 1 || st == 2) ++cntAct;
        }
        String[] fLabels = new String[]{"All(" + chAll.size() + ")", "Ready(" + cntReady + ")", "Active(" + cntAct + ")"};
        int fx = bx + 3;
        for (int f = 0; f < 3; ++f) {
            final int fm = f;
            int fw = this.fontRenderer.getStringWidth(fLabels[f]);
            boolean active = this.filterMode == f;
            int col = active ? 0xFFE38A : (f == 1 && cntReady > 0 ? 0x84EC8E : 0x948C7E);
            this.fontRenderer.drawStringWithShadow(fLabels[f], fx, fy, col);
            if (active) {
                UiKit.rect(fx, fy + 9, fx + fw, fy + 10, accent);
            }
            this.addHit(fx - 2, fy - 1, fw + 4, 11, () -> {
                if (this.filterMode != fm) {
                    this.filterMode = fm;
                    this.scrollTarget = 0;
                    this.rebuild();
                    UiKit.click();
                }
            });
            fx += fw + 8;
        }

        // Scrollable Spacious Quest Cards (Scissor-clipped)
        int dY = this.deckY();
        int dH = this.deckH();
        int maxScroll = Math.max(0, this.rows.size() * CARD_STEP - dH);
        if (this.scrollTarget > maxScroll) this.scrollTarget = maxScroll;
        this.scroll = this.a.to("qscroll", this.scrollTarget, 18.0f);

        boolean inDeck = UiKit.in(mx, my, lx, dY, lw, dH);
        ScaledResolution sr = new ScaledResolution(this.mc);
        int sf = sr.getScaleFactor();
        GL11.glEnable(3089);
        float k = this.fitScale();
        float sx = this.width / 2.0f + (lx - this.width / 2.0f) * k;
        float sy = this.height / 2.0f + (dY + dH - this.height / 2.0f) * k;
        GL11.glScissor(Math.round(sx * sf), this.mc.displayHeight - Math.round(sy * sf), Math.round(lw * k * sf), Math.round(dH * k * sf));

        if (this.rows.isEmpty()) {
            this.fontRenderer.drawString("No quests match filter.", bx + 6, dY + 8, 0x847C70);
        } else {
            for (int i = 0; i < this.rows.size(); ++i) {
                final QuestDefs.Quest q = this.rows.get(i);
                int cy = Math.round(dY + i * CARD_STEP - this.scroll);
                if (cy + CARD_H < dY || cy > dY + dH) continue;
                int st = state(q);
                boolean isSel = !this.inspectingMilestone && q.id.equals(this.sel);
                boolean hov = inDeck && UiKit.in(mx, my, bx, cy, bw, CARD_H);
                int bg = isSel ? 0xF02E2618 : (hov ? 0xE2221E18 : (st == 0 ? 0xA812100E : 0xDC181512));

                UiKit.rect(bx, cy, bx + bw, cy + CARD_H, bg);
                UiKit.rect(bx, cy + CARD_H - 1, bx + bw, cy + CARD_H, 0xFF302A20); // soft hairline divider
                if (isSel) {
                    UiKit.rect(bx, cy, bx + 2, cy + CARD_H, accent);
                    UiKit.rect(bx, cy, bx + bw, cy + 1, 0xA0BA984E);
                } else if (st == 2) {
                    UiKit.rect(bx, cy, bx + 2, cy + CARD_H, 0xFF58E474);
                }

                // Icon pedestal
                UiKit.inset(bx + 5, cy + 6, 18, 18, 0xFF0A0908);
                UiKit.item(this.itemRender, stackOf(q.icon), bx + 6, cy + 7);

                // Inline right action pill (1-click Claim for non-choice ready quests!)
                boolean hasChoices = q.choices != null && !q.choices.isEmpty();
                int rightReserve = 12;
                if (st == 2) {
                    String bText = hasChoices ? "Choose>" : "Claim";
                    int ibw = this.fontRenderer.getStringWidth(bText) + 8;
                    int ibx = bx + bw - ibw - 3;
                    int iby = cy + 8;
                    boolean ibh = inDeck && UiKit.in(mx, my, ibx, iby, ibw, 14);
                    if (hasChoices) {
                        this.drawBevelBtn(ibx, iby, ibw, 14, bText, true, ibh ? 1.0f : 0.0f, 0xFF483818, 0xFF664E22, 0xFFF4C858, 0xFFFFEEAE);
                    } else {
                        this.drawBevelBtn(ibx, iby, ibw, 14, bText, true, ibh ? 1.0f : 0.0f, 0xFF226C34, 0xFF2E8E46, 0xFF70F484, 0xFFF2FFF0);
                    }
                    rightReserve = ibw + 8;
                    if (inDeck) {
                        int hitTop = Math.max(dY, iby);
                        int hitBot = Math.min(dY + dH, iby + 14);
                        if (hitBot > hitTop) {
                            this.addHit(ibx, hitTop, ibw, hitBot - hitTop, () -> {
                                if (hasChoices) {
                                    this.select(q.id);
                                } else {
                                    SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(0, q.id, 0));
                                }
                                UiKit.click();
                            });
                        }
                    }
                } else if (st == 3) {
                    this.fontRenderer.drawStringWithShadow("\u2714", bx + bw - 11, cy + 11, 0x70D47E);
                    rightReserve = 14;
                } else if (st == 0) {
                    this.fontRenderer.drawString("-", bx + bw - 9, cy + 11, 0x6A6258);
                    rightReserve = 12;
                }

                // Title & subtitle + live mini progress bar
                int tx = bx + 27;
                int maxTW = bw - 29 - rightReserve;
                int tCol = st == 2 ? 0xBCFFC0 : (st == 3 ? 0x88A48C : (st == 0 ? 0x7A7266 : 0xF2EAD6));
                UiKit.drawFit(this.fontRenderer, q.title, tx, cy + 4, maxTW, tCol, true);

                float ratio = this.questRatio(q, st);
                String sub = st == 3 ? "Completed" : (st == 0 ? "Locked" : (st == 2 ? (hasChoices ? "Pick 1 Reward" : "Ready!") : this.shortGoalProgress(q) + (tracked.contains(q.id) ? " \u00a7b*" : "")));
                this.fontRenderer.drawString(UiKit.fit(this.fontRenderer, "", sub, maxTW), tx, cy + 13, st == 2 ? 0x84F492 : 0x9A9080);
                int barCol = st == 2 ? 0xFF44C05C : (st == 3 ? 0xFF5C8E62 : 0xFFD8A234);
                int barHi = st == 2 ? 0xFF92FFA0 : (st == 3 ? 0xFF84B68A : 0xFFFFE07A);
                UiKit.bar(tx, cy + 23, Math.max(24, maxTW), 4, ratio, barCol, barHi);

                // Underlying card click hit (added BEFORE inline button? No — hits scan in reverse, so add card FIRST! Wait: we already added inline button above! Let's insert card at index 0 of hits or add card BEFORE inline!)
                if (inDeck) {
                    int hitTop = Math.max(dY, cy);
                    int hitBot = Math.min(dY + dH, cy + CARD_H);
                    if (hitBot > hitTop) {
                        this.hits.add(0, new Hit(bx, hitTop, bw, hitBot - hitTop, () -> {
                            this.select(q.id);
                            UiKit.click();
                        }));
                    }
                }
            }
        }
        GL11.glDisable(3089);

        // Scrollbar
        if (maxScroll > 0) {
            int barH = Math.max(14, dH * dH / (this.rows.size() * CARD_STEP));
            int barY = dY + Math.round((float) (dH - barH) * (this.scroll / (float) maxScroll));
            UiKit.rect(lx + lw - 3, dY, lx + lw - 1, dY + dH, 0x28FFFFFF);
            UiKit.rect(lx + lw - 3, barY, lx + lw - 1, barY + barH, 0xFF8A764E);
        }
    }

    private float questRatio(QuestDefs.Quest q, int st) {
        if (st == 3) return 1.0f;
        if (q.goals.isEmpty()) return 0.0f;
        int[] p = prog.get(q.id);
        float sum = 0.0f;
        for (int i = 0; i < q.goals.size(); ++i) {
            int v = p != null && i < p.length ? p[i] : 0;
            sum += Math.min(1.0f, (float) v / (float) Math.max(1, q.goals.get(i).count));
        }
        return sum / (float) q.goals.size();
    }

    private String shortGoalProgress(QuestDefs.Quest q) {
        if (q.goals.isEmpty()) return "";
        int[] p = prog.get(q.id);
        int v = p != null && p.length > 0 ? p[0] : 0;
        int c = q.goals.get(0).count;
        return v + "/" + c + (q.goals.size() > 1 ? " (+" + (q.goals.size() - 1) + ")" : "");
    }

    private void drawRightPane(int mx, int my, QuestDefs.Chapter ch, int dx0, int by, int dw, int bh) {
        float in = UiKit.easeOutCubic(UiKit.clamp01((float) (System.nanoTime() - this.selChanged) / 1.0E9f / 0.20f));
        int dx = dx0 + Math.round((1.0f - in) * 8.0f);
        int al = Math.max(8, Math.round(255.0f * in)) << 24;

        if (this.inspectingMilestone && ch != null) {
            this.drawMilestoneInspector(mx, my, ch, dx0, dx, by, dw, bh, in, al);
            return;
        }
        QuestDefs.Quest q = findDef(this.sel);
        if (q == null) {
            this.fontRenderer.drawString("Select a quest on the left.", dx0 + 10, by + 12, 0x8A8274);
            return;
        }
        int st = state(q);
        QuestDefs.Chapter qCh = chapters.get(q.effectiveChapter());
        int stCol = STATE_COL[st];

        // Subtle top tint gradient + rotating arcane ring behind quest icon
        this.drawGradientRect(dx0 + 1, by + 1, dx0 + dw - 1, by + 30, Math.round(64.0f * in) << 24 | (stCol & 0xFFFFFF), 0);
        UiKit.magicCircle(0, dx0 + 19, by + 16, 15.0f, this.a.time() * 0.5f, Math.max(8, Math.round(115.0f * in)) << 24 | (stCol & 0xFFFFFF));
        GlStateManager.enableBlend();
        UiKit.inset(dx0 + 9, by + 6, 20, 20, 0xFF0C0B0A);
        UiKit.item(this.itemRender, stackOf(q.icon), dx0 + 11, by + 8);
        UiKit.drawFit(this.fontRenderer, "\u00a7l" + q.title, dx + 34, by + 6, dw - 38, al | 0xFFD862, true);
        String subMeta = STATE_NAME[st] + (qCh != null ? " \u00a77- " + qCh.shortTitle : "");
        this.fontRenderer.drawString(subMeta, dx + 34, by + 17, al | stCol);

        int y = by + 32;
        int footY = by + bh - 22;
        int px = dx + 8;
        int pw = dw - 16;

        ArrayList<QuestDefs.Quest> missing = new ArrayList<QuestDefs.Quest>();
        if (st == 0) {
            for (String r : q.requires) {
                QuestDefs.Quest rq = findDef(r);
                if (rq != null && !claimed.contains(r) && !complete(rq)) missing.add(rq);
            }
        }
        // What must be seen comes first: goals, rewards and the reward to choose. Tip and story take the room that is left.
        boolean choose = q.choices != null && !q.choices.isEmpty();
        boolean hasTip = !Tutorial.Client.tipsOff && q.tip != null && !q.tip.isEmpty();
        int space = footY - 5 - y - (missing.isEmpty() ? 0 : 30) - 12 - 32 - (choose ? 38 : 0);
        int goalStep = space >= q.goals.size() * 15 ? 15 : 10;
        space -= q.goals.size() * goalStep;
        int tipRows = hasTip ? Math.min(4, this.fontRenderer.listFormattedStringToWidth("\u00a7bTIP: \u00a7f" + q.tip, pw - 10).size()) : 0;
        // all of it when there is room, two lines of smaller letters when there is not
        while (tipRows > 2 && space < tipRows * 9 + 9 + 20) --tipRows;
        boolean showTip = hasTip && space >= tipRows * 9 + 9;
        if (showTip) space -= tipRows * 9 + 9;
        int storyRows = Math.max(0, Math.min(2, (space - 2) / 9));

        // Story (compact 2 lines max)
        List<String> storyLines = this.fontRenderer.listFormattedStringToWidth(q.story, pw);
        if (storyRows > 0) {
            int sh = Math.min(storyRows, storyLines.size()) * 9;
            UiKit.para(this.fontRenderer, q.story, px, y, pw, sh, 9, al | 0xC2B49A, false);
            y += sh;
        }
        if (storyRows > 0) y += 2;

        // TIP Callout (cyan left stripe)
        if (showTip) {
            List<String> tipLines = this.fontRenderer.listFormattedStringToWidth("\u00a7bTIP: \u00a7f" + q.tip, pw - 10);
            int showT = Math.min(tipRows, tipLines.size());
            int th = showT * 9 + 5;
            UiKit.rect(dx0 + 8, y, dx0 + dw - 8, y + th, 0xA0101A28);
            UiKit.rect(dx0 + 8, y, dx0 + 10, y + th, 0xFF58CEFF);
            UiKit.para(this.fontRenderer, "\u00a7bTIP: \u00a7f" + q.tip, px + 5, y + 3, pw - 10, showT * 9, 9, al | 0xD8F0FF, false);
            y += th + 4;
        }

        // Clickable Prerequisite Jump box when Locked!
        if (st == 0) {
            if (!missing.isEmpty()) {
                int rboxH = 26;
                UiKit.rect(dx0 + 8, y, dx0 + dw - 8, y + rboxH, 0xB8341A12);
                UiKit.rect(dx0 + 8, y, dx0 + 10, y + rboxH, 0xFFE0844A);
                this.fontRenderer.drawString("\u00a76Requires (click to jump):", px + 5, y + 2, al | 0xF8B280);
                int jx = dx0 + 13;
                for (final QuestDefs.Quest rq : missing) {
                    String jl = UiKit.fit(this.fontRenderer, "", rq.title + " ->", Math.min(112, (pw - 14) / missing.size()));
                    int jw = this.fontRenderer.getStringWidth(jl) + 8;
                    if (jx + jw > dx0 + dw - 10) break;
                    boolean jh = UiKit.in(mx, my, jx, y + 12, jw, 12);
                    this.drawBevelBtn(jx, y + 12, jw, 12, jl, true, jh ? 1.0f : 0.0f, 0xFF3E2216, 0xFF5A3220, 0xFFE88C52, 0xFFFFE2C6);
                    this.addHit(jx, y + 12, jw, 12, () -> { this.jumpToQuest(rq.id); UiKit.click(); });
                    jx += jw + 4;
                }
                y += rboxH + 4;
            }
        }

        // Objectives
        this.fontRenderer.drawStringWithShadow("\u00a7lOBJECTIVES", px, y, al | 0xFFE38A);
        if (hasTip && !showTip) {
            String more = "\u00a7b[?] Tip";
            int mw = this.fontRenderer.getStringWidth(more);
            this.fontRenderer.drawStringWithShadow(more, dx0 + dw - 8 - mw, y, al | 0x58CEFF);
            if (UiKit.in(mx, my, dx0 + dw - 10 - mw, y - 2, mw + 4, 12)) {
                this.hoverLines = new ArrayList<String>(this.fontRenderer.listFormattedStringToWidth("\u00a7bTIP: \u00a7f" + q.tip, 200));
                this.hoverLines.addAll(this.fontRenderer.listFormattedStringToWidth("\u00a77" + q.story, 200));
            }
        }
        y += 10;
        int[] p = prog.get(q.id);
        for (int i = 0; i < q.goals.size(); ++i) {
            QuestDefs.Goal g = q.goals.get(i);
            int v = st == 3 ? g.count : (p != null && i < p.length ? p[i] : 0);
            boolean gDone = v >= g.count;
            String cnt = v + "/" + g.count;
            int cw = this.fontRenderer.getStringWidth(cnt);
            String mark = gDone ? "\u00a7a\u2714 " : "\u00a7e\u25b8 ";
            this.fontRenderer.drawStringWithShadow(UiKit.fit(this.fontRenderer, mark, g.describe(), pw - cw - 6), px, y, al | (gDone ? 0xA6FCA8 : 0xE6DFCF));
            this.fontRenderer.drawString(cnt, dx0 + dw - 8 - cw, y, al | (gDone ? 0x7EF88C : 0xA89C86));
            float fill = this.a.from("g_" + q.id + "_" + i, 0.0f, Math.min(1.0f, (float) v / (float) Math.max(1, g.count)) * in, 10.0f);
            if (goalStep == 15) {
                UiKit.bar(dx0 + 8, y + 9, pw, 4, fill, gDone ? 0xFF42BA58 : 0xFFD8A234, gDone ? 0xFF90FFA0 : 0xFFFFE07A);
            }
            y += goalStep;
        }
        y += 2;

        // Fixed Rewards
        this.fontRenderer.drawStringWithShadow("\u00a7lREWARDS", px, y, al | 0xFFE38A);
        y += 10;
        int rx = dx0 + 8;
        if (q.xp > 0) {
            String xs = "+" + q.xp + " XP";
            int xw = this.fontRenderer.getStringWidth(xs) + 8;
            UiKit.inset(rx, y, xw, 18, 0xFF382C14);
            UiKit.rect(rx + 1, y + 1, rx + xw - 1, y + 2, 0xFFC49A3E);
            this.fontRenderer.drawStringWithShadow(xs, rx + 4, y + 5, 0xFFDC66);
            rx += xw + 4;
        }
        if (q.items != null) {
            for (String spec : q.items) {
                ItemStack s = stackOf(spec);
                if (s.isEmpty() || rx + 18 > dx0 + dw - 8) continue;
                UiKit.inset(rx, y, 18, 18, 0xFF141210);
                UiKit.item(this.itemRender, s, rx + 1, y + 1);
                this.overlay(s, rx + 1, y + 1, null);
                if (UiKit.in(mx, my, rx, y, 18, 18)) this.hoverItem = s;
                rx += 20;
            }
        }
        y += 22;

        // Choice Rewards Picker (when quest has choices!)
        int pick = choose ? picked(q.id, q.choices.size()) : 0;
        if (choose) {
            String what = pick < 0 ? "\u00a7eclick the one you want" : "\u00a7b" + stackOf(q.choices.get(pick)).getDisplayName();
            this.fontRenderer.drawStringWithShadow("\u00a76CHOOSE 1: " + UiKit.fit(this.fontRenderer, "", what, pw - 62), px, y, al | 0xFFD050);
            y += 10;
            int n = q.choices.size();
            int gap = 3;
            int cardW = Math.min(44, (pw - gap * (n - 1)) / n);
            for (int i = 0; i < n; ++i) {
                final int cIdx = i;
                ItemStack cs = stackOf(q.choices.get(i));
                int cx = dx0 + 8 + i * (cardW + gap);
                boolean cSel = i == pick;
                UiKit.inset(cx, y, cardW, 28, cSel ? 0xFF382C16 : 0xFF141210);
                if (cSel) {
                    UiKit.rect(cx, y, cx + cardW, y + 1, 0xFFFFD656);
                    UiKit.rect(cx, y + 27, cx + cardW, y + 28, 0xFFFFD656);
                    UiKit.rect(cx, y, cx + 1, y + 28, 0xFFFFD656);
                    UiKit.rect(cx + cardW - 1, y, cx + cardW, y + 28, 0xFFFFD656);
                }
                UiKit.item(this.itemRender, cs, cx + (cardW - 16) / 2, y + 2);
                this.overlay(cs, cx + (cardW - 16) / 2, y + 2, null);
                if (cSel) {
                    this.fontRenderer.drawString("\u2714", cx + cardW - 7, y + 1, 0xFFE66C);
                }
                String lbl = UiKit.fit(this.fontRenderer, "", shortItemName(cs), cardW - 4);
                this.fontRenderer.drawString(lbl, cx + (cardW - this.fontRenderer.getStringWidth(lbl)) / 2, y + 19, cSel ? 0xFFF0B6 : 0xA8A090);
                if (UiKit.in(mx, my, cx, y, cardW, 28)) this.hoverItem = cs;
                this.addHit(cx, y, cardW, 28, () -> { CHOICE_PICK.put(q.id, cIdx); UiKit.click(); });
            }
        }

        // Footer Action Bar
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        UiKit.rect(dx0 + 8, footY - 4, dx0 + dw - 8, footY - 3, 0xFF423828);
        if (st == 1 || st == 2) {
            boolean pinned = tracked.contains(q.id);
            boolean th = UiKit.in(mx, my, dx0 + 8, footY, 68, 16);
            this.drawBevelBtn(dx0 + 8, footY, 68, 16, pinned ? "\u2605 Pinned" : "\u2606 Pin HUD", true,
                    this.a.to("pin", th ? 1.0f : 0.0f, 18.0f), pinned ? 0xFF22385C : 0xFF1C2D4A, 0xFF325488, 0xFF7CBAFF, 0xFFF2F8FF);
            this.addHit(dx0 + 8, footY, 68, 16, () -> {
                SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(pinned ? 2 : 1, q.id, 0));
                UiKit.click();
            });

            int cw = 84;
            int cx = dx0 + dw - 8 - cw;
            boolean chv = UiKit.in(mx, my, cx, footY, cw, 16);
            float pulse = st == 2 ? 0.5f + 0.5f * (float) Math.sin(this.a.time() * 5.0f) : 0.0f;
            boolean ready = st == 2 && pick >= 0;
            this.drawBevelBtn(cx, footY, cw, 16, ready ? "\u2726 Claim Reward" : (st == 2 ? "Choose first" : "In Progress"), ready,
                    Math.max(pulse * 0.45f, chv ? 1.0f : 0.0f), 0xFF227638, 0xFF30964A,
                    ready ? 0xFF7EFC8E : 0xFF4A4640, ready ? 0xFFFFFFC6 : (st == 2 ? 0xFFFFDC66 : 0xFF7E766A));
            if (ready) {
                this.addHit(cx, footY, cw, 16, () -> {
                    SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(0, q.id, pick));
                    UiKit.click();
                });
            }
        } else if (st == 3) {
            this.fontRenderer.drawStringWithShadow("\u2714 Quest Completed", dx0 + dw - 96, footY + 4, 0x70DF80);
        }
    }

    /** Stack size on an item. The game leaves the light on after it, which turns whatever is drawn next grey. */
    private void overlay(ItemStack s, int x, int y, String text) {
        this.itemRender.renderItemOverlayIntoGUI(this.fontRenderer, s, x, y, text);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.enableBlend();
    }

    /** The reward chosen for a quest or chest, or -1: nothing is handed out that the player did not pick. */
    private static int picked(String key, int n) {
        Integer i = CHOICE_PICK.get(key);
        return i == null || i < 0 || i >= n ? -1 : i;
    }

    private void drawMilestoneInspector(int mx, int my, QuestDefs.Chapter ch, int dx0, int dx, int by, int dw, int bh, float in, int al) {
        int done = this.claimedInChapter(ch);
        int need = ch.daily ? 3 : Math.max(1, ch.milestoneNeed);
        boolean ready = this.milestoneReady(ch);
        boolean doneClaim = this.milestoneClaimed(ch);
        int accent = 0xFF000000 | (ch.color & 0xFFFFFF);

        this.drawGradientRect(dx0 + 1, by + 1, dx0 + dw - 1, by + 32, Math.round(68.0f * in) << 24 | (ch.color & 0xFFFFFF), 0);
        UiKit.magicCircle(0, dx0 + 19, by + 17, 16.0f, this.a.time() * 0.6f, Math.max(8, Math.round(135.0f * in)) << 24 | 0xFFD050);
        GlStateManager.enableBlend();
        UiKit.inset(dx0 + 9, by + 7, 20, 20, 0xFF221A0E);
        UiKit.item(this.itemRender, CHEST_ICON, dx0 + 11, by + 9);

        String title = ch.daily ? "Daily Bonus Chest (Tier " + dailyTier + ")" : ch.shortTitle + " Milestone Chest";
        this.fontRenderer.drawStringWithShadow("\u00a7l" + UiKit.fit(this.fontRenderer, "", title, dw - 40), dx + 34, by + 6, al | 0xFFE38A);
        this.fontRenderer.drawString(doneClaim ? "Already Claimed" : (ready ? "Ready to Open!" : "Complete " + need + " quests (" + done + "/" + need + ")"),
                dx + 34, by + 18, al | (doneClaim ? 0x70DF80 : (ready ? 0x8CFF8C : 0xC8BFA8)));

        int px = dx + 8;
        int pw = dw - 16;
        int y = by + 36;
        UiKit.bar(dx0 + 8, y, pw, 6, (float) done / (float) need, ready ? 0xFF44C05C : accent, 0xFFFFE482);
        y += 14;

        int xp = ch.daily ? (dailyTier == 1 ? 150 : (dailyTier == 2 ? 300 : 500)) : ch.milestoneXp;
        List<String> fixedItems = ch.daily
                ? java.util.Arrays.asList("undyingarcana:soul_coin*" + (dailyTier == 1 ? 30 : (dailyTier == 2 ? 60 : 100)), "undyingarcana:relic_shard*" + (dailyTier == 1 ? 1 : (dailyTier == 2 ? 2 : 4)))
                : ch.milestoneItems;

        this.fontRenderer.drawStringWithShadow("\u00a7lCHEST CONTENTS", px, y, al | 0xFFE38A);
        y += 12;
        int rx = dx0 + 8;
        if (xp > 0) {
            String xs = "+" + xp + " XP";
            int xw = this.fontRenderer.getStringWidth(xs) + 8;
            UiKit.inset(rx, y, xw, 18, 0xFF382C14);
            UiKit.rect(rx + 1, y + 1, rx + xw - 1, y + 2, 0xFFC49A3E);
            this.fontRenderer.drawStringWithShadow(xs, rx + 4, y + 5, 0xFFDC66);
            rx += xw + 4;
        }
        if (fixedItems != null) {
            for (String spec : fixedItems) {
                ItemStack s = stackOf(spec);
                if (s.isEmpty() || rx + 18 > dx0 + dw - 8) continue;
                UiKit.inset(rx, y, 18, 18, 0xFF141210);
                UiKit.item(this.itemRender, s, rx + 1, y + 1);
                this.overlay(s, rx + 1, y + 1, null);
                if (UiKit.in(mx, my, rx, y, 18, 18)) this.hoverItem = s;
                rx += 20;
            }
        }
        y += 26;

        String mKey = "m_" + ch.id;
        boolean choose = !ch.daily && ch.milestoneChoices != null && !ch.milestoneChoices.isEmpty();
        int pick = choose ? picked(mKey, ch.milestoneChoices.size()) : 0;
        if (choose) {
            String what = pick < 0 ? "\u00a7eclick one" : "\u00a7b" + stackOf(ch.milestoneChoices.get(pick)).getDisplayName();
            this.fontRenderer.drawStringWithShadow("\u00a76CHOOSE 1 BONUS: " + UiKit.fit(this.fontRenderer, "", what, pw - 88), px, y, al | 0xFFD050);
            y += 11;
            int n = ch.milestoneChoices.size();
            int cardW = Math.min(60, (pw - 4 * (n - 1)) / n);
            for (int i = 0; i < n; ++i) {
                final int cIdx = i;
                ItemStack cs = stackOf(ch.milestoneChoices.get(i));
                int cx = dx0 + 8 + i * (cardW + 4);
                boolean cSel = i == pick;
                UiKit.inset(cx, y, cardW, 30, cSel ? 0xFF382C16 : 0xFF141210);
                if (cSel) {
                    UiKit.rect(cx, y, cx + cardW, y + 1, 0xFFFFD656);
                    UiKit.rect(cx, y + 29, cx + cardW, y + 30, 0xFFFFD656);
                    UiKit.rect(cx, y, cx + 1, y + 30, 0xFFFFD656);
                    UiKit.rect(cx + cardW - 1, y, cx + cardW, y + 30, 0xFFFFD656);
                }
                UiKit.item(this.itemRender, cs, cx + (cardW - 16) / 2, y + 2);
                this.overlay(cs, cx + (cardW - 16) / 2, y + 2, null);
                if (cSel) this.fontRenderer.drawString("\u2714", cx + cardW - 7, y + 1, 0xFFE66C);
                String lbl = UiKit.fit(this.fontRenderer, "", shortItemName(cs), cardW - 4);
                this.fontRenderer.drawString(lbl, cx + (cardW - this.fontRenderer.getStringWidth(lbl)) / 2, y + 20, cSel ? 0xFFF0B6 : 0xA8A090);
                if (UiKit.in(mx, my, cx, y, cardW, 30)) this.hoverItem = cs;
                this.addHit(cx, y, cardW, 30, () -> { CHOICE_PICK.put(mKey, cIdx); UiKit.click(); });
            }
        }

        int footY = by + bh - 22;
        UiKit.rect(dx0 + 8, footY - 4, dx0 + dw - 8, footY - 3, 0xFF423828);
        boolean backH = UiKit.in(mx, my, dx0 + 8, footY, 54, 16);
        this.drawBevelBtn(dx0 + 8, footY, 54, 16, "< Back", true, backH ? 1.0f : 0.0f, 0xFF282522, 0xFF3A3530, 0xFF8A7E6A, 0xFFE8E0D0);
        this.addHit(dx0 + 8, footY, 54, 16, () -> { this.inspectingMilestone = false; UiKit.click(); });

        if (doneClaim) {
            this.fontRenderer.drawStringWithShadow("\u2714 Chest Claimed", dx0 + dw - 92, footY + 4, 0x70DF80);
        } else {
            int cw = 92;
            int cx = dx0 + dw - 8 - cw;
            boolean chv = UiKit.in(mx, my, cx, footY, cw, 16);
            boolean open = ready && pick >= 0;
            float pulse = open ? 0.5f + 0.5f * (float) Math.sin(this.a.time() * 5.0f) : 0.0f;
            this.drawBevelBtn(cx, footY, cw, 16, open ? "\u2726 Open Chest!" : (ready ? "Choose first" : "Locked (" + done + "/" + need + ")"), open,
                    Math.max(pulse * 0.5f, chv ? 1.0f : 0.0f), 0xFF564016, 0xFF7A5B20,
                    open ? 0xFFFFDA5E : 0xFF4A4640, open ? 0xFFFFF8C8 : (ready ? 0xFFFFDC66 : 0xFF7E766A));
            if (open) {
                this.addHit(cx, footY, cw, 16, () -> {
                    int op = ch.daily ? 7 : 5;
                    SkillNet.NET.sendToServer(new SkillNet.MsgQuestAct(op, ch.id, pick));
                    UiKit.click();
                });
            }
        }
    }

    static class Toast implements IToast {
        private final String title;
        private final ItemStack icon;
        private long first = -1L;

        Toast(String title, ItemStack icon) {
            this.title = title;
            this.icon = icon == null || icon.isEmpty() ? new ItemStack(Items.WRITABLE_BOOK) : icon;
        }

        public IToast.Visibility draw(GuiToast gui, long delta) {
            if (this.first < 0L) this.first = delta;
            gui.getMinecraft().getTextureManager().bindTexture(TEXTURE_TOASTS);
            GlStateManager.color(1.0f, 1.0f, 1.0f);
            gui.drawTexturedModalRect(0, 0, 0, 32, 160, 32);
            gui.getMinecraft().fontRenderer.drawString("Quest ready to claim!", 30, 7, 0xFFD050);
            gui.getMinecraft().fontRenderer.drawString(UiKit.fit(gui.getMinecraft().fontRenderer, "", this.title, 125), 30, 18, 0xFFFFFF);
            RenderHelper.enableGUIStandardItemLighting();
            gui.getMinecraft().getRenderItem().renderItemAndEffectIntoGUI(null, this.icon, 8, 8);
            RenderHelper.disableStandardItemLighting();
            return delta - this.first < 5000L ? IToast.Visibility.SHOW : IToast.Visibility.HIDE;
        }
    }

    public static class Client {
        @SubscribeEvent
        public void onTick(TickEvent.ClientTickEvent e) {
            Minecraft mc = Minecraft.getMinecraft();
            if (e.phase != TickEvent.Phase.END) return;
            if (mc.world == null) {
                if (!prog.isEmpty() || !claimed.isEmpty() || !tracked.isEmpty() || pouch != 0) {
                    prog.clear();
                    claimed.clear();
                    claimedMilestones.clear();
                    tracked.clear();
                    activeDailyIds.clear();
                    pouch = 0;
                    parts = new String[0];
                    lastChapter = "";
                    lastSel = "";
                }
                return;
            }
            if (key == null || mc.player == null) return;
            while (key.isPressed()) {
                if (mc.currentScreen != null) continue;
                mc.displayGuiScreen(on ? new GuiJournal() : new GuiGuideBook(null));
            }
        }

        private static float aside;
        private static long asideAt;

        @SubscribeEvent
        public void onOverlay(RenderGameOverlayEvent.Post e) {
            Minecraft mc = Minecraft.getMinecraft();
            if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || !on || tracked.isEmpty() || Tutorial.Client.shown() || StoryRoomClient.here()
                    || mc.gameSettings.hideGUI || mc.gameSettings.showDebugInfo || mc.currentScreen != null || DebugToggles.noHud) {
                return;
            }
            ScaledResolution sr = e.getResolution();
            // a boss, a clash or a card has the screen to itself: the quests slide out, and back in after it
            long now = System.currentTimeMillis();
            boolean away = BossBarClient.fighting() || TopCard.showing() || DomainClient.naming() || DomainClient.clashing();
            aside = Math.max(0.0f, Math.min(1.0f, aside + (away ? 1.0f : -1.0f) * Math.min(100L, now - asideAt) / 260.0f));
            asideAt = now;
            if (aside >= 1.0f) {
                return;
            }
            int w = 166;
            int x = sr.getScaledWidth() - w - 5 + Math.round(aside * aside * (w + 10));
            int y = sr.getScaledHeight() / 2 - 48;
            for (String id : tracked) {
                QuestDefs.Quest q = findDef(id);
                if (q == null || claimed.contains(id)) continue;
                boolean isDone = complete(q);
                boolean showTip = !isDone && !Tutorial.Client.tipsOff && q.tip != null && !q.tip.isEmpty()
                        && ("ch_awakening".equals(q.effectiveChapter()) || "ch_survival".equals(q.effectiveChapter()));
                int boxH = isDone ? 22 : (13 + q.goals.size() * 13 + (showTip ? 10 : 0));
                if (StoryClient.covers(x - 3, y - 2, x + w, y + boxH)) {
                    // somebody is speaking there: back in a few seconds
                    y += boxH + 6;
                    continue;
                }
                Gui.drawRect(x - 3, y - 2, x + w, y + boxH, 0xB80C0E14);
                Gui.drawRect(x - 3, y - 2, x - 1, y + boxH, isDone ? 0xFF55EE77 : 0xFFF0B848);
                mc.fontRenderer.drawStringWithShadow(UiKit.fit(mc.fontRenderer, "", q.title, w - 6), x + 1, y, 0xFFD65C);
                y += 10;
                if (isDone) {
                    mc.fontRenderer.drawStringWithShadow("\u2726 Ready to claim (" + keyName() + ")", x + 3, y + 1, 0x6EFF7E);
                    y += 12;
                } else {
                    int[] p = prog.get(id);
                    for (int i = 0; i < q.goals.size(); ++i) {
                        QuestDefs.Goal g = q.goals.get(i);
                        int v = p != null && i < p.length ? p[i] : 0;
                        String cnt = v + "/" + g.count;
                        int cw = mc.fontRenderer.getStringWidth(cnt);
                        mc.fontRenderer.drawStringWithShadow(UiKit.fit(mc.fontRenderer, "", g.describe(), w - cw - 10), x + 3, y, v >= g.count ? 0x70FF88 : 0xDCD6C8);
                        mc.fontRenderer.drawString(cnt, x + w - cw - 3, y, v >= g.count ? 0x70FF88 : 0xB8AE9A);
                        UiKit.bar(x + 3, y + 8, w - 7, 3, (float) v / (float) Math.max(1, g.count), v >= g.count ? 0xFF42BA58 : 0xFFD8A234, 0xFFFFE27A);
                        y += 13;
                    }
                    if (showTip) {
                        mc.fontRenderer.drawStringWithShadow(UiKit.fit(mc.fontRenderer, "\u00a7b", q.tip, w - 8), x + 3, y, 0x8ED8FF);
                        y += 10;
                    }
                }
                y += 6;
            }
        }
    }
}
