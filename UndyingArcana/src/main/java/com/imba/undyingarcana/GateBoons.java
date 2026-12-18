package com.imba.undyingarcana;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Gate Dungeon Mutators (8 run-wide modifiers with +15%..+40% loot scaling)
 * and Roguelike Run Boons (12 stackable run-only player blessings picked via GuiGateBoon).
 */
@Mod.EventBusSubscriber(modid = UndyingArcana.MODID)
public final class GateBoons {

    // ---- 8 Gate Mutators ----
    public static final int MUT_BLOODLUST = 0;
    public static final int MUT_ARCANE_SURGE = 1;
    public static final int MUT_VOLATILE = 2;
    public static final int MUT_GILDED = 3;
    public static final int MUT_IRONCLAD = 4;
    public static final int MUT_SWIFT_HUNT = 5;
    public static final int MUT_VAMPIRIC = 6;
    public static final int MUT_GLASS_CANNON = 7;

    public static final String[] MUT_NAME = {
            "Bloodlust", "Arcane Surge", "Volatile", "Gilded Hoard",
            "Ironclad", "Swift Hunt", "Vampiric", "Glass Cannon"
    };
    public static final String[] MUT_DESC = {
            "Foes deal +20% dmg & move faster",
            "+40% mana regen; foes +15% dmg",
            "Slain foes burst in arcane blast",
            "+35% Coins & bonus vault loot",
            "Foes take 18% less damage",
            "20% shorter timer; Speed I buff",
            "Both sides siphon life on hit",
            "All damage dealt +35% both ways"
    };
    public static final int[] MUT_BONUS = {20, 15, 25, 35, 20, 25, 20, 40};
    public static final int[] MUT_COL = {
            0xE04444, 0xB870FF, 0xFF8838, 0xFFD048,
            0x9AA6B8, 0x62E6D0, 0xC83058, 0xFF5288
    };

    // ---- 12 Roguelike Run Boons ----
    public static final int B_EXECUTIONER = 0;
    public static final int B_TEMPEST = 1;
    public static final int B_SIPHON = 2;
    public static final int B_OVERCLOCK = 3;
    public static final int B_AEGIS = 4;
    public static final int B_CRIT = 5;
    public static final int B_FROSTBITE = 6;
    public static final int B_PHOENIX = 7;
    public static final int B_FORTUNE = 8;
    public static final int B_POISE = 9;
    public static final int B_WINDWALKER = 10;
    public static final int B_RESERVOIR = 11;

    public static final String[] BOON_NAME = {
            "Executioner's Edge", "Tempest Strikes", "Siphoning Aura", "Arcane Overclock",
            "Aegis Ward", "Relentless Crit", "Frostbite Pulse", "Phoenix Ember",
            "Fortune's Favor", "Titan's Poise", "Windwalker", "Arcane Reservoir"
    };
    public static final String[] BOON_DESC = {
            "+28% damage to enemies under 40% HP.",
            "25% chance on hit to strike with a lightning arc (+6 magic dmg).",
            "Restore 1.5 HP and 12 Mana on every kill inside this Gate.",
            "+50% faster Mana and Stamina recovery inside this Gate.",
            "Take 18% less damage from all monsters in this Gate.",
            "+20% Critical Hit chance and +25% Critical Hit damage.",
            "Attacks chill foes (Slowness II) and deal +15% dmg to slowed targets.",
            "Cheat death once in this Gate: revive at 50% HP with a fiery nova!",
            "+35% Soul Coins and +1 extra reward roll when clearing this Gate.",
            "+20% damage to Elites & Bosses and strong resistance to knockback.",
            "Permanent Speed II and Jump Boost I throughout this Gate.",
            "+18% total damage dealt with all weapons and spells."
    };
    public static final int[] BOON_COL = {
            0xE84448, 0xFFEE58, 0x62E884, 0xB878FF,
            0x58B4F0, 0xFFD040, 0x68DFFF, 0xFF7830,
            0xF4C844, 0xD8A262, 0x80F2D4, 0xC880FF
    };
    public static final String[] BOON_ICON = {
            "minecraft:diamond_sword", "undyingarcana:storm_arrow", "undyingarcana:mana_potion", "undyingarcana:grimoire",
            "minecraft:shield", "undyingarcana:gem_citrine", "undyingarcana:frost_arrow", "minecraft:blaze_powder",
            "undyingarcana:soul_coin", "undyingarcana:mythic_core", "minecraft:feather", "undyingarcana:relic_shard"
    };

    private static boolean procGuard = false;

    private GateBoons() {
    }

    /** Deterministically rolls 1 mutator (rank E-C) or 2 distinct mutators (rank B-S) from the gate seed. */
    static int[] rollMutators(long seed, int rank) {
        Random r = new Random(seed ^ 0x6A09E667F3BCC908L);
        int count = rank >= 3 ? 2 : 1;
        List<Integer> pool = new ArrayList<Integer>();
        for (int i = 0; i < MUT_NAME.length; ++i) {
            pool.add(i);
        }
        Collections.shuffle(pool, r);
        int[] out = new int[count];
        for (int i = 0; i < count; ++i) {
            out[i] = pool.get(i);
        }
        return out;
    }

    static boolean hasMutator(Gates.Run r, int id) {
        if (r == null || r.mutators == null) return false;
        for (int m : r.mutators) {
            if (m == id) return true;
        }
        return false;
    }

    static int lootBonusPct(Gates.Run r) {
        if (r == null || r.mutators == null) return 0;
        int sum = 0;
        for (int m : r.mutators) {
            if (m >= 0 && m < MUT_BONUS.length) sum += MUT_BONUS[m];
        }
        return sum;
    }

    static int countBoon(Gates.Run r, UUID u, int id) {
        if (r == null || u == null) return 0;
        List<Integer> list = r.boons.get(u);
        if (list == null) return 0;
        int n = 0;
        for (int b : list) {
            if (b == id) n++;
        }
        return n;
    }

    static boolean hasBoon(Gates.Run r, UUID u, int id) {
        return countBoon(r, u, id) > 0;
    }

    /** Offers 3 distinct roguelike boons to player p and opens GuiGateBoon on their client. */
    static void offer(Gates.Run r, EntityPlayerMP p, String title, String subtitle) {
        if (r == null || p == null || p.world.isRemote || p instanceof net.minecraftforge.common.util.FakePlayer) {
            return;
        }
        List<Integer> fresh = new ArrayList<Integer>();
        List<Integer> all = new ArrayList<Integer>();
        for (int i = 0; i < BOON_NAME.length; ++i) {
            all.add(i);
            if (!hasBoon(r, p.getUniqueID(), i)) {
                fresh.add(i);
            }
        }
        Random rand = p.getRNG();
        Collections.shuffle(fresh, rand);
        Collections.shuffle(all, rand);
        int[] picks = new int[3];
        int filled = 0;
        for (int id : fresh) {
            if (filled >= 3) break;
            picks[filled++] = id;
        }
        for (int id : all) {
            if (filled >= 3) break;
            boolean dup = false;
            for (int j = 0; j < filled; ++j) if (picks[j] == id) dup = true;
            if (!dup) picks[filled++] = id;
        }
        JsonObject o = new JsonObject();
        o.addProperty("title", title);
        o.addProperty("sub", subtitle);
        JsonArray arr = new JsonArray();
        for (int id : picks) arr.add(id);
        o.add("picks", arr);
        java.util.ArrayDeque<Offer> q = r.pendingBoon.computeIfAbsent(p.getUniqueID(), k -> new java.util.ArrayDeque<Offer>());
        q.add(new Offer(picks, o.toString()));
        if (q.size() == 1) {
            resend(r, p);
        }
    }

    /** One set of boons to choose from; it waits until the player picks, whatever closes the screen. */
    static final class Offer {
        final int[] picks;
        final String json;

        Offer(int[] picks, String json) {
            this.picks = picks;
            this.json = json;
        }
    }

    static int waiting(Gates.Run r, EntityPlayerMP p) {
        java.util.ArrayDeque<Offer> q = r.pendingBoon.get(p.getUniqueID());
        return q == null ? 0 : q.size();
    }

    /** Shows the oldest boon offer the player has not answered, if any. */
    static void resend(Gates.Run r, EntityPlayerMP p) {
        if (waiting(r, p) > 0) {
            SkillNet.NET.sendTo(new SkillNet.MsgGateBoon(r.pendingBoon.get(p.getUniqueID()).peek().json), p);
        }
    }

    /** Handles client click on boon card index (0..2) via MsgAct op 38. */
    public static void pick(EntityPlayerMP p, int idx) {
        if (p == null || p.world.isRemote || !GateDimension.is(p.world)) return;
        Gates.Run r = Gates.runAt(p.posX, p.posZ);
        if (r == null) return;
        if (waiting(r, p) == 0) return;
        int[] offered = r.pendingBoon.get(p.getUniqueID()).peek().picks;
        if (idx < 0 || idx >= offered.length) return;
        int id = offered[idx];
        if (id < 0 || id >= BOON_NAME.length) return;
        r.pendingBoon.get(p.getUniqueID()).poll();
        r.boons.computeIfAbsent(p.getUniqueID(), k -> new ArrayList<Integer>()).add(id);
        Fx.send(p.world, Fx.TIERUP, Fx.HOLY, p.posX, p.posY + 0.2, p.posZ, 0.0, 1.0, 0.0, 1.4, 0.0, 20, p.getEntityId());
        Fx.sound(p, "minecraft:entity.player.levelup", 0.75f, 1.35f);
        p.sendStatusMessage(new TextComponentString("\u00a76\u2726 Boon Active: \u00a7e" + BOON_NAME[id]), true);
        Gates.hud(p, r, Gates.now());
        resend(r, p);
    }

    // ---- Server Event Hooks (Active ONLY inside GateDimension!) ----

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase target = e.getEntityLiving();
        if (target == null || target.world.isRemote || !GateDimension.is(target.world) || e.getAmount() <= 0.0f || procGuard) {
            return;
        }
        Gates.Run r = Gates.runAt(target.posX, target.posZ);
        if (r == null) return;
        DamageSource ds = e.getSource();
        Entity src = ds != null ? ds.getTrueSource() : null;

        // 1. Rift Crystal shield check on Elite/Mini-Boss leader
        int ri = r.roomAt(target.posX, target.posY, target.posZ);
        if (ri >= 0 && ri < r.rooms.length) {
            Gates.RoomRun rr = r.rooms[ri];
            if (rr.leader == target && !rr.crystals.isEmpty()) {
                e.setAmount(e.getAmount() * 0.45f);
                if (src instanceof EntityPlayerMP && target.ticksExisted % 20 < 4) {
                    ((EntityPlayerMP) src).sendStatusMessage(new TextComponentString("\u00a7d\u2726 Rift Crystals shield the guardian (-55% dmg)! Shatter them first!"), true);
                }
            }
        }

        // 2. Player attacking Monster in Gate
        if (src instanceof EntityPlayer && !(target instanceof EntityPlayer)) {
            EntityPlayer p = (EntityPlayer) src;
            UUID u = p.getUniqueID();
            float mult = 1.0f;

            // Mutators affecting monster incoming damage
            if (hasMutator(r, MUT_IRONCLAD)) mult *= 0.82f;
            if (hasMutator(r, MUT_GLASS_CANNON)) mult *= 1.35f;

            // Boons affecting player outgoing damage
            int exec = countBoon(r, u, B_EXECUTIONER);
            if (exec > 0 && target.getHealth() <= target.getMaxHealth() * 0.4f) {
                mult *= 1.0f + 0.28f * exec;
            }
            int res = countBoon(r, u, B_RESERVOIR);
            if (res > 0) mult *= 1.0f + 0.18f * res;

            int poise = countBoon(r, u, B_POISE);
            if (poise > 0 && (target instanceof EntityLSBoss || target.getMaxHealth() >= 80.0f)) {
                mult *= 1.0f + 0.20f * poise;
            }

            int frost = countBoon(r, u, B_FROSTBITE);
            if (frost > 0) {
                if (target.isPotionActive(MobEffects.SLOWNESS)) {
                    mult *= 1.0f + 0.15f * frost;
                }
                target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 50, 1));
            }

            int critB = countBoon(r, u, B_CRIT);
            if (critB > 0 && p.getRNG().nextFloat() < Math.min(0.6f, 0.20f * critB)) {
                mult *= 1.25f + 0.15f * (critB - 1);
                DamageNumbers.markCrit(target);
            }

            float dmg = e.getAmount() * mult;
            e.setAmount(dmg);

            if (hasMutator(r, MUT_VAMPIRIC)) {
                p.heal(Math.min(4.0f, dmg * 0.05f));
            }

            int temp = countBoon(r, u, B_TEMPEST);
            if (temp > 0 && p.getRNG().nextFloat() < Math.min(0.6f, 0.25f * temp)) {
                procGuard = true;
                try {
                    Fx.at(target.world, Fx.LIGHTNING, Fx.LIGHTNING_E, target.posX, target.posY, target.posZ, 0.8);
                    Fx.sound(target.world, target.posX, target.posY, target.posZ, "minecraft:entity.lightning.thunder", 0.45f, 1.55f);
                    DamageNumbers.markElement(target, Fx.LIGHTNING_E);
                    target.hurtResistantTime = 0;
                    target.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), 6.0f * temp);
                } finally {
                    procGuard = false;
                }
            }
            return;
        }

        // 3. Player taking damage in Gate
        if (target instanceof EntityPlayerMP && !(src instanceof EntityPlayer)) {
            EntityPlayerMP p = (EntityPlayerMP) target;
            UUID u = p.getUniqueID();
            float mult = 1.0f;

            if (hasMutator(r, MUT_BLOODLUST)) mult *= 1.20f;
            if (hasMutator(r, MUT_ARCANE_SURGE)) mult *= 1.15f;
            if (hasMutator(r, MUT_GLASS_CANNON)) mult *= 1.35f;

            int aegis = countBoon(r, u, B_AEGIS);
            if (aegis > 0) mult *= Math.max(0.50f, 1.0f - 0.18f * aegis);

            float dmg = e.getAmount() * mult;

            if (hasMutator(r, MUT_VAMPIRIC) && src instanceof EntityLivingBase) {
                ((EntityLivingBase) src).heal(Math.min(8.0f, dmg * 0.20f));
            }

            // Phoenix Ember: cheat death once per Gate run!
            if (hasBoon(r, u, B_PHOENIX) && !r.phoenixUsed.contains(u)
                    && dmg >= p.getHealth() + p.getAbsorptionAmount()) {
                r.phoenixUsed.add(u);
                e.setCanceled(true);
                p.setHealth(Math.max(4.0f, p.getMaxHealth() * 0.5f));
                p.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 80, 2));
                p.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 100, 1));
                Fx.at(p.world, Fx.NOVA, Fx.FIRE, p.posX, p.posY + 0.5, p.posZ, 3.5);
                Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:item.totem.use", 0.9f, 1.1f);
                p.sendStatusMessage(new TextComponentString("\u00a76\u2726 PHOENIX EMBER! \u00a7eSaved from death!"), true);
                procGuard = true;
                try {
                    for (EntityLiving m : p.world.getEntitiesWithinAABB(EntityLiving.class, p.getEntityBoundingBox().grow(4.5), x -> x instanceof IMob && x.isEntityAlive())) {
                        m.setFire(4);
                        m.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), 14.0f);
                    }
                } finally {
                    procGuard = false;
                }
                return;
            }
            e.setAmount(dmg);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead == null || dead.world.isRemote || !GateDimension.is(dead.world) || dead instanceof EntityPlayer) {
            return;
        }
        Gates.Run r = Gates.runAt(dead.posX, dead.posZ);
        if (r == null) return;

        // Siphoning Aura boon on kill
        Entity src = e.getSource() != null ? e.getSource().getTrueSource() : null;
        if (src instanceof EntityPlayerMP) {
            EntityPlayerMP p = (EntityPlayerMP) src;
            int siph = countBoon(r, p.getUniqueID(), B_SIPHON);
            if (siph > 0) {
                p.heal(1.5f * siph);
                Power.addMana(p, 12.0f * siph);
            }
        }

        // Volatile mutator: slain monsters burst in a small radius
        if (hasMutator(r, MUT_VOLATILE) && dead instanceof IMob) {
            Fx.at(dead.world, Fx.EXPLOSION, Fx.FIRE, dead.posX, dead.posY + 0.7, dead.posZ, 1.8);
            Fx.sound(dead.world, dead.posX, dead.posY, dead.posZ, "minecraft:entity.generic.explode", 0.45f, 1.5f);
            for (EntityPlayerMP p : r.inside()) {
                if (p.getDistanceSq(dead) <= 4.0) {
                    p.attackEntityFrom(DamageSource.MAGIC, 3.0f + r.gate.rank * 0.8f);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || !(e.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) e.player;
        if (!GateDimension.is(p.world) || p.ticksExisted % 20 != 7) {
            return;
        }
        Gates.Run r = Gates.runAt(p.posX, p.posZ);
        if (r == null) return;
        UUID u = p.getUniqueID();

        if (hasMutator(r, MUT_SWIFT_HUNT) && !hasBoon(r, u, B_WINDWALKER)) {
            p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 45, 0, true, false));
        }
        if (hasMutator(r, MUT_ARCANE_SURGE)) {
            Power.addMana(p, Math.max(3.0f, Power.maxMana(p) * 0.03f));
        }
        int oc = countBoon(r, u, B_OVERCLOCK);
        if (oc > 0) {
            Power.addMana(p, Math.max(4.0f, Power.maxMana(p) * 0.04f * oc));
            Power.addFocus(p, 6.0f * oc);
        }
        if (hasBoon(r, u, B_WINDWALKER)) {
            p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 45, 1, true, false));
            p.addPotionEffect(new PotionEffect(MobEffects.JUMP_BOOST, 45, 0, true, false));
        }
    }
}
