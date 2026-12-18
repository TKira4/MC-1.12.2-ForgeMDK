package com.imba.undyingarcana;

import java.util.List;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Per-item weapon level (1-10) from kills and finishers, +2% damage a level, and a talent pick at
 * levels 3, 6 and 9 from the weapon archetype's pool. Everything lives in the item's NBT.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class WeaponLevel {
    /** XP (in tenths) needed for levels 1..10. */
    public static final int[] XP = {0, 400, 1200, 2500, 4500, 7500, 11500, 17000, 24000, 33000};
    public static final int MAX = 10;
    public static final int[] TALENT_LEVEL = {3, 6, 9};
    static final String K_XP = "ua_wxp";
    static final String K_T = "ua_wt";
    public static final String K_BT = "ua_bt";
    public static final int MAX_BT = 2;
    public static final String[] BT_NAME = {"Awakened", "Ascended", "Sovereign"};
    public static final String[] BT_ROMAN = {"I", "II", "III"};
    static final UUID SPEED_ID = UUID.fromString("7b1c2d3e-4f50-4a61-8b72-9c83d4e5f601");

    public static final int T_DMG = 0, T_COMBO = 1, T_LIFESTEAL = 2, T_ATK_SPEED = 3, T_FINISH_DMG = 4, T_FINISH_AREA = 5, T_FINISH_STAMINA = 6,
        T_EXECUTE = 7, T_IAI_DRAW = 8, T_BACKSTAB = 9, T_ECHO = 10, T_STUN_LONG = 11, T_SUNDER = 12, T_REACH = 13, T_KNOCK = 14,
        T_THROW_EXTRA = 15, T_THROW_CD = 16, T_THROW_MARK = 17, T_PROJ_PIERCE = 18, T_CAST_BURST = 19, T_CAST_MANA = 20, T_CAST_SPEED = 21,
        T_CAST_CHAIN = 22, T_DRAW_SPEED = 23, T_EXTRA_SHOT = 24, T_AMMO_SAVE = 25, T_MAG = 26, T_RELOAD = 27, T_LAST_ROUND = 28, T_PROJ_DMG = 29, TYPES = 30;

    /** One talent: effect type, value, name, description. */
    public static final class Talent {
        public final int type;
        public final float val;
        public final String name;
        public final String desc;

        Talent(int type, float val, String name, String desc) {
            this.type = type;
            this.val = val;
            this.name = name;
            this.desc = desc;
        }
    }

    private static Talent t(int type, float v, String name, String desc) {
        return new Talent(type, v, name, desc);
    }

    // shared talents
    private static final Talent COMBO = t(T_COMBO, 1, "Flowing Strikes", "Combo +1 hit before the finisher");
    private static final Talent LEECH = t(T_LIFESTEAL, 0.04f, "Bloodletter", "Heal 4% of the melee damage you deal");
    private static final Talent SPEED = t(T_ATK_SPEED, 0.08f, "Light Grip", "+8% attack speed");
    private static final Talent FDMG = t(T_FINISH_DMG, 0.25f, "Crushing End", "Finisher +25% damage");
    private static final Talent FAREA = t(T_FINISH_AREA, 0.3f, "Wide Finish", "Finisher area +30%");
    private static final Talent FSTAM = t(T_FINISH_STAMINA, 6, "Second Breath", "Finishers restore 6 more stamina");
    private static final Talent MASTER = t(T_DMG, 0.12f, "Mastery", "+12% damage with this weapon");
    private static final Talent EXEC = t(T_EXECUTE, 0.25f, "Merciless", "+25% damage to enemies under 30% health");
    private static final Talent KNOCK = t(T_KNOCK, 0.5f, "Impact", "Finishers knock the target far back");
    private static final Talent REACH = t(T_REACH, 0.5f, "Long Arm", "+0.5 block reach");

    /** TALENTS[arch][tier][choice]. */
    public static final Talent[][][] TALENTS = {
        // BLADE
        {{COMBO, LEECH, SPEED}, {FDMG, FAREA, FSTAM}, {MASTER, EXEC, KNOCK}},
        // IAI
        {{t(T_IAI_DRAW, 0.25f, "Swift Draw", "Iai Draw x1.75 instead of x1.5"), SPEED, LEECH}, {FDMG, FAREA, FSTAM}, {MASTER, EXEC, COMBO}},
        // FENCER
        {{t(T_BACKSTAB, 0.2f, "Assassin", "Backstab x1.6 instead of x1.4"), SPEED, COMBO}, {t(T_FINISH_DMG, 0.3f, "Deep Lunge", "Lunge +30% damage"), LEECH, FSTAM}, {MASTER, EXEC, FAREA}},
        // DUAL
        {{COMBO, LEECH, SPEED}, {t(T_FINISH_AREA, 0.4f, "Cyclone", "Cross spin area +40%"), FDMG, FSTAM}, {MASTER, t(T_ECHO, 0.2f, "Twin Echo", "Second strike deals 45% instead of 25%"), EXEC}},
        // HEAVY
        {{FAREA, t(T_STUN_LONG, 20, "Concussion", "Staggers last 1s longer"), LEECH}, {t(T_FINISH_DMG, 0.3f, "Executioner's Arc", "Great arc +30% damage"), t(T_COMBO, -1, "Brutal Rhythm", "Combo -1 hit: finisher comes sooner"), FSTAM}, {t(T_DMG, 0.15f, "Mastery", "+15% damage with this weapon"), EXEC, KNOCK}},
        // CRUSHER
        {{t(T_FINISH_AREA, 0.5f, "Earthquake", "Earthshock area +50%"), t(T_STUN_LONG, 20, "Concussion", "Stuns last 1s longer"), t(T_SUNDER, 1, "Armor Crusher", "Every hit adds 1 more Sunder")}, {FDMG, t(T_COMBO, -1, "Brutal Rhythm", "Combo -1 hit: finisher comes sooner"), FSTAM}, {t(T_DMG, 0.15f, "Mastery", "+15% damage with this weapon"), EXEC, KNOCK}},
        // REACH
        {{REACH, FAREA, LEECH}, {FDMG, COMBO, FSTAM}, {MASTER, EXEC, KNOCK}},
        // LANCE
        {{REACH, KNOCK, LEECH}, {t(T_FINISH_DMG, 0.3f, "Jousting", "Charge +30% damage"), FSTAM, SPEED}, {t(T_DMG, 0.15f, "Mastery", "+15% damage with this weapon"), EXEC, COMBO}},
        // CHAIN
        {{REACH, COMBO, SPEED}, {FDMG, FAREA, FSTAM}, {MASTER, LEECH, EXEC}},
        // FIST
        {{COMBO, SPEED, LEECH}, {FDMG, FSTAM, FAREA}, {MASTER, EXEC, KNOCK}},
        // THROWN
        {{t(T_THROW_EXTRA, 1, "Extra Throw", "Throw one more (knives +1, others a second copy)"), t(T_THROW_CD, 0.4f, "Quick Hands", "Throws recover 40% faster"), t(T_THROW_MARK, 0.5f, "Marked Prey", "A thrown hit marks the target: your next melee hit x1.5")},
         {t(T_PROJ_DMG, 0.25f, "Weighted", "Throws +25% damage"), t(T_PROJ_PIERCE, 1, "Through and Through", "Throws pierce 1 more enemy"), LEECH}, {MASTER, t(T_THROW_CD, 0.3f, "Juggler", "Throws recover 30% faster"), EXEC}},
        // CASTER
        {{t(T_CAST_BURST, 1, "Overcharge", "Every 4th bolt explodes"), t(T_CAST_MANA, 0.3f, "Efficient", "Bolts cost 30% less mana"), t(T_PROJ_PIERCE, 1, "Lance of Light", "Bolts pierce 1 enemy")},
         {t(T_CAST_SPEED, 0.25f, "Quickcast", "Bolts fire 25% faster"), t(T_PROJ_DMG, 0.25f, "Focused", "Bolts +25% damage"), t(T_CAST_CHAIN, 1, "Arc", "Bolts chain to 1 more enemy")}, {MASTER, EXEC, t(T_CAST_MANA, 0.25f, "Attuned", "Bolts cost 25% less mana")}},
        // BOW
        {{t(T_DRAW_SPEED, 0.3f, "Quick Draw", "Draw and load 30% faster"), t(T_EXTRA_SHOT, 1, "Multishot", "Crossbows fire 3 bolts, repeaters load 2 more shots, bows loose a second arrow"), t(T_PROJ_PIERCE, 1, "Piercing", "Arrows pierce 1 more enemy")},
         {t(T_PROJ_DMG, 0.2f, "Heavy Heads", "+20% arrow damage"), t(T_AMMO_SAVE, 0.25f, "Recovery", "25% chance an arrow is not used"), t(T_DRAW_SPEED, 0.2f, "Practiced", "Draw and load 20% faster")}, {MASTER, EXEC, t(T_PROJ_PIERCE, 1, "Piercing", "Arrows pierce 1 more enemy")}},
        // GUN
        {{t(T_MAG, 0.5f, "Extended Mag", "+50% magazine"), t(T_RELOAD, 0.3f, "Speed Loader", "Reload 30% faster"), t(T_LAST_ROUND, 1, "Last Round", "The last round of a magazine deals double")},
         {t(T_PROJ_DMG, 0.2f, "Hot Loads", "+20% shot damage"), t(T_AMMO_SAVE, 0.25f, "Thrifty", "25% chance a round is not used"), t(T_RELOAD, 0.2f, "Drilled", "Reload 20% faster")}, {MASTER, EXEC, t(T_MAG, 0.5f, "Drum Mag", "+50% magazine")}}};

    private WeaponLevel() {
    }

    public static boolean levelable(ItemStack s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        SkillCatalog.Info in = SkillCatalog.identify(s);
        return in != null && !in.type.startsWith("fist_");
    }

    static NBTTagCompound tag(ItemStack s) {
        if (!s.hasTagCompound()) {
            s.setTagCompound(new NBTTagCompound());
        }
        return s.getTagCompound();
    }

    public static int xp(ItemStack s) {
        return s.hasTagCompound() ? s.getTagCompound().getInteger(K_XP) : 0;
    }

    public static int level(ItemStack s) {
        int x = xp(s);
        int lv = 1;
        for (int i = 1; i < XP.length; ++i) {
            if (x >= XP[i]) {
                lv = i + 1;
            }
        }
        return lv;
    }

    /** Talent choice (1-3) taken at tier 0-2, or 0. */
    public static int picked(ItemStack s, int tier) {
        return s.hasTagCompound() ? s.getTagCompound().getByte(K_T + tier) : 0;
    }

    public static int arch(ItemStack s) {
        SkillCatalog.Info in = SkillCatalog.identify(s);
        return in == null ? -1 : WeaponKit.arch(in.type, in.family);
    }

    /** Sum of a talent effect on a stack. */
    public static float talent(ItemStack s, int type) {
        if (s == null || s.isEmpty() || !s.hasTagCompound()) {
            return 0.0f;
        }
        int a = -1;
        float v = 0.0f;
        for (int tier = 0; tier < 3; ++tier) {
            int c = picked(s, tier);
            if (c <= 0) {
                continue;
            }
            if (a < 0) {
                a = arch(s);
                if (a < 0) {
                    return 0.0f;
                }
            }
            Talent t = TALENTS[a][tier][Math.min(2, c - 1)];
            if (t.type == type) {
                v += t.val;
            }
        }
        return v;
    }

    /** Talent effect of what the player holds in the main hand. */
    public static float talent(EntityPlayer p, int type) {
        return p == null ? 0.0f : talent(p.getHeldItemMainhand(), type);
    }

    /** Breakthrough stage on this weapon: 0 = Tier I (Awakened), 1 = Tier II (Ascended, +10% dmg), 2 = Tier III (Sovereign, +20% dmg). */
    public static int breakthrough(ItemStack s) {
        if (s == null || s.isEmpty() || !s.hasTagCompound()) {
            return 0;
        }
        return Math.max(0, Math.min(MAX_BT, s.getTagCompound().getByte(K_BT)));
    }

    public static void setBreakthrough(ItemStack s, int tier) {
        if (s == null || s.isEmpty()) {
            return;
        }
        tag(s).setByte(K_BT, (byte) Math.max(0, Math.min(MAX_BT, tier)));
    }

    public static float breakthroughDmgBonus(ItemStack s) {
        return breakthrough(s) * 0.10f;
    }

    public static float damageMult(ItemStack s) {
        return 1.0f + 0.02f * (level(s) - 1) + talent(s, T_DMG) + breakthroughDmgBonus(s);
    }

    /** Adds XP in tenths; announces level-ups and open talent picks. */
    public static void addXp(EntityPlayer p, ItemStack s, int tenths) {
        if (!levelable(s) || tenths <= 0 || p.world.isRemote) {
            return;
        }
        int before = level(s);
        int x = Math.min(XP[XP.length - 1], xp(s) + tenths);
        tag(s).setInteger(K_XP, x);
        int after = level(s);
        if (after > before) {
            p.sendMessage(new TextComponentString("§6⚔ " + s.getDisplayName() + " §ereached weapon level " + after + "! §7(+" + 2 * (after - 1) + "% damage)"));
            Fx.sound(p, ModSounds.id("level_up"), 0.75f, 1.05f);
            for (int tier = 0; tier < 3; ++tier) {
                if (after >= TALENT_LEVEL[tier] && before < TALENT_LEVEL[tier]) {
                    ITextComponent c = new TextComponentString("§b» A weapon talent is ready: press §fJ§b or §n[click here]");
                    c.setStyle(new Style().setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/uaweapon")));
                    p.sendMessage(c);
                }
            }
            if (after >= MAX && before < MAX) {
                p.sendMessage(new TextComponentString("§6✦ Max Weapon Mastery! §eVisit a Relic Altar → Breakthrough tab §7to Ascend this weapon & empower its Domain."));
            }
        }
    }

    /** Server: pick talent {@code choice} (1-3) at {@code tier} (0-2) on the held weapon. */
    public static boolean pick(EntityPlayer p, int tier, int choice) {
        ItemStack s = p.getHeldItemMainhand();
        if (!levelable(s) || tier < 0 || tier > 2 || choice < 1 || choice > 3) {
            return false;
        }
        if (level(s) < TALENT_LEVEL[tier] || picked(s, tier) != 0) {
            return false;
        }
        int a = arch(s);
        if (a < 0) {
            return false;
        }
        tag(s).setByte(K_T + tier, (byte) choice);
        Talent t = TALENTS[a][tier][choice - 1];
        p.sendStatusMessage(new TextComponentString("§b✦ Talent learned: §f" + t.name + " §7- " + t.desc), false);
        Fx.sound(p, "minecraft:block.enchantment_table.use", 0.8f, 1.2f);
        Quests.recordAction(p, "weapon_talent", 1);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        Entity src = e.getSource().getTrueSource();
        if (!(src instanceof EntityPlayerMP) || src.world.isRemote || e.getAmount() <= 0.0f) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) src;
        ItemStack s = p.getHeldItemMainhand();
        if (!levelable(s) || Forms.form(p) >= 0) {
            return;
        }
        if (Pierce.isMagic(e.getSource())) {
            // Grimoire spells do not get stronger from the sword in hand; wands and staves still level their own spells
            SkillCatalog.Info wi = SkillCatalog.identify(s);
            if (wi == null || !wi.isWand()) {
                return;
            }
        }
        float m = damageMult(s);
        EntityLivingBase t = e.getEntityLiving();
        float exec = talent(s, T_EXECUTE);
        if (exec > 0.0f && t.getHealth() < t.getMaxHealth() * 0.3f) {
            m += exec;
        }
        // a real swing: not a skill, throw, spell or proc (those set DamageMeter.current or use another damage type)
        boolean melee = e.getSource().getImmediateSource() == p && DamageMeter.current == null && "player".equals(e.getSource().getDamageType());
        if (melee && t.getEntityData().getLong("ua_tmark") > p.world.getTotalWorldTime()) {
            t.getEntityData().removeTag("ua_tmark");
            m *= 1.5f;
            Fx.at(p.world, 10, 12, t.posX, t.posY + t.height * 0.6, t.posZ, 1.0);
        }
        e.setAmount(e.getAmount() * m);
        float leech = talent(s, T_LIFESTEAL);
        if (melee && leech > 0.0f) {
            p.heal(e.getAmount() * leech);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        Entity src = e.getSource().getTrueSource();
        EntityLivingBase dead = e.getEntityLiving();
        if (!(src instanceof EntityPlayerMP) || dead.world.isRemote || dead instanceof EntityPlayer) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) src;
        ItemStack s = p.getHeldItemMainhand();
        if (!levelable(s) || !SkillShapes.isFoe(dead)) {
            return;
        }
        int x = 10;
        if (dead instanceof EntityLSBoss && !((EntityLSBoss) dead).isLesser() || dead instanceof EntityUndyingKing || dead instanceof EntityFaction && ((EntityFaction) dead).isBoss()) {
            x = 250;
        } else if (Affixes.isElite(dead) || dead instanceof EntityLSBoss || dead instanceof EntityZombieWarlord) {
            x = 50;
        }
        addXp(p, s, x);
    }

    /** +0.2 XP per finisher. */
    static void onFinisher(EntityPlayer p) {
        addXp(p, p.getHeldItemMainhand(), 2);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || e.player.ticksExisted % 10 != 3) {
            return;
        }
        Stats.setModifier(e.player.getEntityAttribute(SharedMonsterAttributes.ATTACK_SPEED), SPEED_ID, "UA weapon talent", talent(e.player, T_ATK_SPEED), 2);
    }

    /** Tooltip lines (called from WeaponClient; tooltip events are client-only classes). */
    static void tooltip(ItemStack s, List<String> tip) {
        if (!levelable(s)) {
            return;
        }
        int lv = level(s);
        int x = xp(s);
        String bar;
        if (lv >= MAX) {
            bar = "§6MAX";
        } else {
            int need = XP[lv] - XP[lv - 1];
            int have = x - XP[lv - 1];
            int fill = Math.max(0, Math.min(10, have * 10 / Math.max(1, need)));
            StringBuilder b = new StringBuilder("§a");
            for (int i = 0; i < 10; ++i) {
                if (i == fill) {
                    b.append("§8");
                }
                b.append('|');
            }
            bar = b + " §7" + have / 10 + "/" + need / 10;
        }
        int a = arch(s);
        int bt = breakthrough(s);
        int totalPct = 2 * (lv - 1) + bt * 10;
        tip.add(1, "§6Weapon Lv " + lv + " §7(" + (a >= 0 ? WeaponKit.NAME[a] : "?") + ", +" + totalPct + "% dmg) " + bar);
        int at = 2;
        if (bt > 0) {
            tip.add(at++, "§6✦ " + BT_NAME[bt] + " Breakthrough §7(+" + (bt * 10) + "% dmg · Domain Tier " + BT_ROMAN[bt] + ")");
        } else if (lv >= MAX) {
            tip.add(at++, "§e✦ Breakthrough ready §7(Upgrade at Relic Altar)");
        }
        for (int tier = 0; tier < 3 && a >= 0; ++tier) {
            int c = picked(s, tier);
            if (c > 0) {
                Talent t = TALENTS[a][tier][Math.max(0, Math.min(TALENTS[a][tier].length - 1, c - 1))];
                tip.add(at++, " §b✦ " + t.name + " §7" + t.desc);
            } else if (lv >= TALENT_LEVEL[tier]) {
                tip.add(at++, " §e✦ Talent ready §7(press J)");
            }
        }
    }
}
