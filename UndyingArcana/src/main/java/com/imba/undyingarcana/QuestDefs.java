package com.imba.undyingarcana;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class QuestDefs {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final String[] TABS = new String[]{"story", "trials", "mastery", "hunts", "exploration", "daily"};
    public static final String[] TAB_NAMES = new String[]{"Story", "Build trials", "Weapon mastery", "Hunts", "Exploration", "Daily"};
    private static final String[] RANKS = new String[]{"E", "D", "C", "B", "A", "S"};

    public static volatile Map<String, Chapter> CHAPTERS = new LinkedHashMap<String, Chapter>();
    public static volatile Map<String, Quest> ALL = new LinkedHashMap<String, Quest>();
    public static volatile Map<String, Quest> DAILIES = new LinkedHashMap<String, Quest>();

    private QuestDefs() {
    }

    public static Quest find(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        Quest q = ALL.get(id);
        return q != null ? q : DAILIES.get(id);
    }

    public static String rankName(int r) {
        return r >= 0 && r < RANKS.length ? RANKS[r] : "E";
    }

    public static String pretty(String id) {
        if (id == null) {
            return "";
        }
        String s = id;
        int c = s.indexOf(58);
        if (c >= 0 && !s.startsWith("zombie:") && !s.startsWith("boss:")) {
            s = s.substring(c + 1);
        }
        if ("zombie".equals(s = s.replace("zombie:", "").replace("boss:", "").replace('_', ' ').replace("*", ""))) {
            return "zombies";
        }
        return s.trim();
    }

    public static boolean glob(String pattern, String value) {
        if (pattern == null || value == null) {
            return false;
        }
        int star = pattern.indexOf('*');
        if (star < 0) {
            return pattern.equals(value);
        }
        String pre = pattern.substring(0, star);
        String suf = pattern.substring(star + 1);
        if (!value.startsWith(pre)) {
            return false;
        }
        if (suf.isEmpty()) {
            return true;
        }
        if (suf.indexOf('*') < 0) {
            return value.length() >= pre.length() + suf.length() && value.endsWith(suf);
        }
        String rest = value.substring(pre.length());
        for (int i = 0; i <= rest.length(); ++i) {
            if (QuestDefs.glob(suf, rest.substring(i))) {
                return true;
            }
        }
        return false;
    }

    public static int tabIndex(String tab) {
        for (int i = 0; i < TABS.length; ++i) {
            if (!TABS[i].equals(tab)) continue;
            return i;
        }
        return 0;
    }

    public static class Pack {
        public int version = 1;
        public List<String> remove = new ArrayList<String>();
        public List<Chapter> chapters = new ArrayList<Chapter>();
        public List<Quest> quests = new ArrayList<Quest>();
        public List<Quest> dailies = new ArrayList<Quest>();
    }

    public static class Chapter {
        public String id = "";
        public String title = "";
        public String shortTitle = "";
        public String subtitle = "";
        public String icon = "minecraft:book";
        public String levelRange = "";
        public int color = 0xF0B848;
        public boolean daily = false;
        public int milestoneNeed = 0;
        public int milestoneXp = 0;
        public List<String> milestoneItems = new ArrayList<String>();
        public List<String> milestoneChoices = new ArrayList<String>();
    }

    public static class Quest {
        public String id = "";
        public String chapter = "";
        public String tab = "story";
        public String stage = "";
        public String title = "";
        public String story = "";
        public String tip = "";
        public String icon = "minecraft:book";
        public List<String> requires = new ArrayList<String>();
        public List<Goal> goals = new ArrayList<Goal>();
        public int xp;
        public List<String> items = new ArrayList<String>();
        public List<String> choices = new ArrayList<String>();
        public String repeat = "";
        public int tier = 1;
        public boolean retro = true;

        public String effectiveChapter() {
            if (this.chapter != null && !this.chapter.isEmpty()) {
                return this.chapter;
            }
            if ("daily".equals(this.repeat) || "daily".equals(this.tab)) {
                return "ch_daily";
            }
            if ("mastery".equals(this.tab)) {
                return "ch_mastery";
            }
            if ("hunts".equals(this.tab)) {
                return "ch_world";
            }
            return "ch_awakening";
        }
    }

    public static class Goal {
        public String type = "kill";
        public String target = "";
        public String with = "";
        public int count = 1;
        public String text = "";

        public String describe() {
            if (this.text != null && !this.text.isEmpty()) {
                return this.text;
            }
            switch (this.type) {
                case "kill": {
                    String n = QuestDefs.pretty(this.target);
                    if (this.count > 1 && !n.endsWith("s")) {
                        n = n.equals("boss") ? "bosses" : n + "s";
                    }
                    return "Slay " + this.count + " " + n + (this.with.isEmpty() ? "" : " (" + this.with + ")");
                }
                case "craft": {
                    return "Craft " + this.count + " " + QuestDefs.pretty(this.target);
                }
                case "craft_or_have": {
                    return "Craft or own " + this.count + " " + QuestDefs.pretty(this.target);
                }
                case "item": {
                    return "Have " + this.count + " " + QuestDefs.pretty(this.target);
                }
                case "level": {
                    return "Reach Level " + this.count;
                }
                case "build": {
                    return this.target.isEmpty() || "any".equals(this.target) ? "Unlock a Class Build (Lv 16)" : "Become a " + this.target;
                }
                case "bloodmoon": {
                    return "Survive " + this.count + " Blood Moon" + (this.count > 1 ? "s" : "");
                }
                case "biome": {
                    return "Visit a " + QuestDefs.pretty(this.target) + " biome";
                }
                case "wpn_level": {
                    return "Raise any weapon to Level " + this.count;
                }
                case "el_level": {
                    return "Reach Element Mastery Lv " + this.count;
                }
                case "relic_worn": {
                    return "Equip " + this.count + " Relic" + (this.count > 1 ? "s" : "");
                }
                case "gate_rank": {
                    int r = 0;
                    try {
                        r = Integer.parseInt(this.target);
                    } catch (Exception ignore) {}
                    return "Clear a Rank " + QuestDefs.rankName(r) + "+ Gate";
                }
                case "grimoire_bound": {
                    return "Bind a Grimoire";
                }
                case "action": {
                    if ("spend_stat".equals(this.target)) return "Spend " + this.count + " stat points (K)";
                    if ("weapon_skill".equals(this.target)) return "Use " + this.count + " weapon skills (Z / X / C)";
                    if ("parry_or_dodge".equals(this.target)) return "Dodge or Parry " + this.count + " times";
                    if ("cook_stew".equals(this.target)) return "Cook " + this.count + " Stew in a Cooking Pot";
                    if ("weapon_talent".equals(this.target)) return "Pick " + this.count + " Weapon Talent (J)";
                    if ("cut_gem".equals(this.target)) return "Cut " + this.count + " Gem at Jeweler's Bench";
                    if ("socket_gem".equals(this.target)) return "Socket " + this.count + " Jewel into gear";
                    if ("forge_relic".equals(this.target)) return "Forge " + this.count + " Relic at Relic Altar";
                    if ("weave_spell".equals(this.target)) return "Weave & save " + this.count + " Spell (Shift+V)";
                    if ("cast_spell".equals(this.target)) return "Cast " + this.count + " Spells (V)";
                    if ("gate_enter".equals(this.target)) return "Enter " + this.count + " Dimensional Gate";
                    if ("gate_clear".equals(this.target)) return "Clear " + this.count + " Dimensional Gate" + (this.count > 1 ? "s" : "");
                    if ("lair_clear".equals(this.target)) return "Clear " + this.count + " Faction Lair" + (this.count > 1 ? "s" : "");
                    if ("domain_expand".equals(this.target)) return "Expand a Domain " + (this.count > 1 ? this.count + " times " : "") + "(Y)";
                    if ("weapon_ult".equals(this.target)) return "Unleash " + this.count + " Weapon Ultimate (Y)";
                    return "Perform " + QuestDefs.pretty(this.target) + " (" + this.count + ")";
                }
            }
            return this.type + " " + this.target;
        }
    }
}
