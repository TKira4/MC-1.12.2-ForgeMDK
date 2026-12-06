/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.Gson
 *  com.google.gson.GsonBuilder
 */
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
    public static volatile Map<String, Quest> ALL = new LinkedHashMap<String, Quest>();

    private QuestDefs() {
    }

    public static String pretty(String id) {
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
        if (pattern.endsWith("*")) {
            return value.startsWith(pattern.substring(0, pattern.length() - 1));
        }
        return pattern.equals(value);
    }

    public static int tabIndex(String tab) {
        for (int i = 0; i < TABS.length; ++i) {
            if (!TABS[i].equals(tab)) continue;
            return i;
        }
        return 0;
    }

    public static class Pack {
        public List<Quest> quests = new ArrayList<Quest>();
    }

    public static class Quest {
        public String id = "";
        public String tab = "story";
        public String title = "";
        public String story = "";
        public String icon = "minecraft:book";
        public List<String> requires = new ArrayList<String>();
        public List<Goal> goals = new ArrayList<Goal>();
        public int xp;
        public List<String> items = new ArrayList<String>();
        public String repeat = "";
    }

    public static class Goal {
        public String type = "kill";
        public String target = "";
        public String with = "";
        public int count = 1;
        public String text = "";

        public String describe() {
            if (!this.text.isEmpty()) {
                return this.text;
            }
            switch (this.type) {
                case "kill": {
                    String n = QuestDefs.pretty(this.target);
                    if (this.count > 1 && !n.endsWith("s")) {
                        n = n.equals("boss") ? "bosses" : n + "s";
                    }
                    return "Kill " + this.count + " " + n + (this.with.isEmpty() ? "" : " (" + this.with + ")");
                }
                case "craft": {
                    return "Craft " + this.count + " " + QuestDefs.pretty(this.target);
                }
                case "item": {
                    return "Have " + this.count + " " + QuestDefs.pretty(this.target);
                }
                case "level": {
                    return "Reach level " + this.count;
                }
                case "build": {
                    return this.target.isEmpty() || "any".equals(this.target) ? "Have a build (level 16)" : "Become a " + this.target;
                }
                case "bloodmoon": {
                    return "Survive " + this.count + " Blood Moon" + (this.count > 1 ? "s" : "");
                }
                case "biome": {
                    return "Visit a " + QuestDefs.pretty(this.target) + " biome";
                }
            }
            return this.type + " " + this.target;
        }
    }
}

