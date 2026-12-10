/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import java.util.Locale;
import java.util.Random;

public enum ZType {
    WALKER(22.0, 4.0, 0.22, 2.0, 0.0, 0.0f, 0.0, 0.6f, 1.95f, 1.0f, 5, 50, 0),
    RUNNER(14.0, 3.0, 0.36, 0.0, 0.0, 0.0f, 0.0, 0.6f, 2.0f, 1.05f, 6, 18, 0),
    CRAWLER(16.0, 4.0, 0.28, 0.0, 0.0, 0.0f, 0.0, 0.8f, 0.7f, 0.9f, 6, 10, 1),
    BRUTE(80.0, 10.0, 0.2, 10.0, 4.0, 0.0f, 1.0, 1.0f, 3.1f, 1.6f, 25, 4, 2),
    SCREAMER(18.0, 2.0, 0.27, 0.0, 0.0, 0.0f, 0.0, 0.6f, 2.15f, 1.1f, 12, 5, 1),
    SPITTER(20.0, 3.0, 0.24, 1.0, 0.0, 0.0f, 0.0, 0.6f, 1.95f, 1.0f, 10, 8, 1),
    BLOATER(30.0, 2.0, 0.2, 2.0, 0.0, 0.0f, 0.3, 0.9f, 2.3f, 1.2f, 10, 6, 2),
    ARMORED(30.0, 5.0, 0.23, 16.0, 6.0, 0.0f, 0.5, 0.65f, 2.05f, 1.05f, 15, 6, 3),
    NECROMANCER(45.0, 4.0, 0.22, 4.0, 0.0, 0.5f, 0.2, 0.65f, 2.2f, 1.15f, 30, 2, 4);

    public final double health;
    public final double damage;
    public final double speed;
    public final double armor;
    public final double toughness;
    public final double kbResist;
    public final float magicResist;
    public final float width;
    public final float height;
    public final float scale;
    public final int xp;
    public final int weight;
    public final int minWeek;

    private ZType(double health, double damage, double speed, double armor, double toughness, float magicResist, double kbResist, float width, float height, float scale, int xp, int weight, int minWeek) {
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.armor = armor;
        this.toughness = toughness;
        this.magicResist = magicResist;
        this.kbResist = kbResist;
        this.width = width;
        this.height = height;
        this.scale = scale;
        this.xp = xp;
        this.weight = weight;
        this.minWeek = minWeek;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public String display() {
        String s = this.id();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    public static ZType byId(String id) {
        for (ZType t : ZType.values()) {
            if (!t.id().equalsIgnoreCase(id)) continue;
            return t;
        }
        return null;
    }

    /** values() copies the array on every call; type() runs many times per zombie per tick. */
    private static final ZType[] ALL = ZType.values();

    public static ZType of(int ordinal) {
        return ordinal >= 0 && ordinal < ALL.length ? ALL[ordinal] : WALKER;
    }

    public static ZType pick(Random r, long week) {
        int total = 0;
        for (ZType t : ZType.values()) {
            if (week < (long)t.minWeek) continue;
            total += t.weight;
        }
        int n = r.nextInt(total);
        for (ZType t : ZType.values()) {
            if (week < (long)t.minWeek || (n -= t.weight) >= 0) continue;
            return t;
        }
        return WALKER;
    }
}

