/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Fx;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

public final class SpellSounds {
    private static final Object[][][] CAST = new Object[][][]{{{"minecraft:entity.blaze.shoot", Float.valueOf(0.8f), Float.valueOf(1.0f)}, {"minecraft:item.firecharge.use", Float.valueOf(0.6f), Float.valueOf(0.9f)}}, {{"minecraft:block.glass.break", Float.valueOf(0.5f), Float.valueOf(1.7f)}, {"minecraft:block.snow.break", Float.valueOf(0.9f), Float.valueOf(0.8f)}, {"minecraft:entity.player.attack.sweep", Float.valueOf(0.4f), Float.valueOf(1.6f)}}, {{"minecraft:entity.firework.blast", Float.valueOf(0.7f), Float.valueOf(1.4f)}, {"minecraft:entity.lightning.impact", Float.valueOf(0.3f), Float.valueOf(1.8f)}}, {{"minecraft:entity.enderdragon.flap", Float.valueOf(0.6f), Float.valueOf(1.4f)}, {"minecraft:entity.player.attack.sweep", Float.valueOf(0.7f), Float.valueOf(0.8f)}}, {{"minecraft:block.stone.break", Float.valueOf(0.9f), Float.valueOf(0.7f)}, {"minecraft:block.gravel.break", Float.valueOf(0.8f), Float.valueOf(0.8f)}}, {{"minecraft:entity.wither.shoot", Float.valueOf(0.35f), Float.valueOf(1.3f)}, {"minecraft:entity.endermen.teleport", Float.valueOf(0.6f), Float.valueOf(0.8f)}}, {{"minecraft:entity.firework.twinkle", Float.valueOf(0.6f), Float.valueOf(1.3f)}, {"minecraft:block.note.bell", Float.valueOf(0.5f), Float.valueOf(1.5f)}}, {{"minecraft:entity.witch.throw", Float.valueOf(0.8f), Float.valueOf(0.9f)}, {"minecraft:entity.slime.squish", Float.valueOf(0.7f), Float.valueOf(0.8f)}}};
    private static final Object[][][] HIT = new Object[][][]{{{"minecraft:entity.blaze.shoot", Float.valueOf(0.7f), Float.valueOf(0.6f)}, {"minecraft:block.fire.extinguish", Float.valueOf(0.4f), Float.valueOf(1.1f)}}, {{"minecraft:block.glass.break", Float.valueOf(0.8f), Float.valueOf(1.1f)}, {"minecraft:block.snow.break", Float.valueOf(0.8f), Float.valueOf(0.6f)}}, {{"minecraft:entity.firework.large_blast", Float.valueOf(0.7f), Float.valueOf(1.3f)}, {"minecraft:entity.lightning.thunder", Float.valueOf(0.25f), Float.valueOf(1.9f)}}, {{"minecraft:entity.player.attack.sweep", Float.valueOf(0.8f), Float.valueOf(0.6f)}, {"minecraft:entity.enderdragon.flap", Float.valueOf(0.5f), Float.valueOf(0.9f)}}, {{"minecraft:entity.irongolem.attack", Float.valueOf(0.8f), Float.valueOf(0.7f)}, {"minecraft:block.stone.break", Float.valueOf(0.9f), Float.valueOf(0.6f)}}, {{"minecraft:entity.endermen.teleport", Float.valueOf(0.6f), Float.valueOf(0.6f)}, {"minecraft:entity.wither.hurt", Float.valueOf(0.25f), Float.valueOf(1.4f)}}, {{"minecraft:block.enchantment_table.use", Float.valueOf(0.8f), Float.valueOf(1.3f)}, {"minecraft:entity.firework.twinkle", Float.valueOf(0.6f), Float.valueOf(1.0f)}}, {{"minecraft:entity.splash_potion.break", Float.valueOf(0.8f), Float.valueOf(0.8f)}, {"minecraft:entity.slime.squish", Float.valueOf(0.7f), Float.valueOf(0.6f)}}};
    private static long hitTick;
    private static int hitCount;

    private static final String[] ELEMENT_SND = {
        "magic_fire", "magic_ice", "magic_lightning", "magic_wind",
        "magic_earth", "magic_shadow", "magic_light", "magic_poison"
    };

    private SpellSounds() {
    }

    public static void cast(EntityPlayer p, int el, int rings) {
        if (p.world.isRemote) {
            return;
        }
        float pitch = Math.max(0.6f, 1.15f - 0.07f * (float)rings);
        float vol = Math.min(1.4f, 0.65f + 0.1f * (float)rings);
        if (el >= 0 && el < ELEMENT_SND.length) {
            Fx.sound(p, ModSounds.id(ELEMENT_SND[el]), vol * 0.85f, pitch);
            SpellSounds.play(p.world, p.posX, p.posY + 1.0, p.posZ, CAST[el], vol * 0.45f, pitch);
        }
        if (rings >= 3) {
            Fx.sound(p, "minecraft:entity.evocation_illager.prepare_summon", 0.5f, 1.3f);
            Fx.sound(p, "minecraft:entity.generic.explode", 0.25f + 0.05f * (float)rings, 1.6f);
        }
    }

    public static void impact(World w, double x, double y, double z, int el, double r) {
        if (w.isRemote) {
            return;
        }
        long now = w.getTotalWorldTime();
        if (now != hitTick) {
            hitTick = now;
            hitCount = 0;
        }
        if (++hitCount > 3) {
            return;
        }
        float vol = (float)Math.min(1.3, 0.6 + r * 0.15);
        if (el >= 0 && el < ELEMENT_SND.length) {
            Fx.sound(w, x, y, z, ModSounds.id(ELEMENT_SND[el]), vol * 0.85f, 0.92f);
            SpellSounds.play(w, x, y, z, HIT[el], vol * 0.45f, 1.0f);
        }
        if (r >= 2.0) {
            Fx.sound(w, x, y, z, "minecraft:entity.generic.explode", (float)Math.min(1.5, 0.45 + r * 0.12), 1.15f - (float)Math.min(0.4, r * 0.05));
        }
    }

    public static void reaction(World w, double x, double y, double z, float pitch) {
        if (!w.isRemote) {
            Fx.sound(w, x, y, z, ModSounds.id("magic_reaction"), 0.9f, pitch);
        }
    }

    private static void play(World w, double x, double y, double z, Object[][] layers, float vol, float pitch) {
        for (Object[] l : layers) {
            float jitter = 0.94f + w.rand.nextFloat() * 0.12f;
            Fx.sound(w, x, y, z, (String)l[0], ((Float)l[1]).floatValue() * vol, ((Float)l[2]).floatValue() * pitch * jitter);
        }
    }
}

