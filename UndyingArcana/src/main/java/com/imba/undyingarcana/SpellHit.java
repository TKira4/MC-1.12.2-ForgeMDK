package com.imba.undyingarcana;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * Spell hit bookkeeping: the spell context of the hit being dealt right now (so LivingHurtEvent and
 * LivingDeathEvent handlers know the element), and the variety bonus that rewards switching spells.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class SpellHit {
    /** Context of the spell hit inside attackEntityFrom right now, else null. */
    public static SkillCtx current;

    static final float STEP_UP = 0.06f;
    static final int MAX_STREAK = 5;
    static final float STEP_DOWN = 0.08f;
    static final int MAX_REPEATS = 4;
    static final long RESET_TICKS = 160L;

    private static final Map<UUID, Variety> VAR = new HashMap<UUID, Variety>();

    static final class Variety {
        int last = -1;
        int streak;
        int repeats;
        long at;
        float mult = 1.0f;
    }

    private SpellHit() {
    }

    /**
     * Records a cast of (shape, element) and returns its damage multiplier: +6% for each different
     * spell in a row (up to +30%), -8% for each repeat of the same one (down to -32%), reset after 8 s.
     */
    public static float variety(EntityPlayer p, int shape, int el) {
        Variety v = VAR.computeIfAbsent(p.getUniqueID(), k -> new Variety());
        long now = p.world.getTotalWorldTime();
        if (now - v.at > RESET_TICKS) {
            v.last = -1;
            v.streak = 0;
            v.repeats = 0;
        }
        int key = shape * 16 + Math.max(0, el);
        if (v.last < 0) {
            v.streak = 0;
            v.repeats = 0;
        } else if (key != v.last) {
            v.streak = Math.min(MAX_STREAK, v.streak + 1);
            v.repeats = 0;
        } else {
            v.repeats = Math.min(MAX_REPEATS, v.repeats + 1);
            v.streak = 0;
        }
        v.last = key;
        v.at = now;
        v.mult = v.repeats > 0 ? 1.0f - STEP_DOWN * (float)v.repeats : 1.0f + STEP_UP * (float)v.streak;
        return v.mult;
    }

    /** The bonus shown on the HUD, in percent (negative for repeats); 0 once it has reset. */
    public static int percent(EntityPlayer p) {
        Variety v = VAR.get(p.getUniqueID());
        if (v == null || p.world.getTotalWorldTime() - v.at > RESET_TICKS) {
            return 0;
        }
        return Math.round((v.mult - 1.0f) * 100.0f);
    }

    static void reset(EntityPlayer p) {
        VAR.remove(p.getUniqueID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        VAR.remove(e.player.getUniqueID());
    }
}
