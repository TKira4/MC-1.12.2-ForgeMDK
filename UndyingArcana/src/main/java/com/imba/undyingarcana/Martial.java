/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.ArmoryMoves;
import com.imba.undyingarcana.DamageMeter;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.Pierce;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.UndyingArcana;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemShield;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Martial {
    public static final String[] ID = new String[]{"brawler", "ironleg", "tiger", "stone", "palm", "arcane"};
    public static final String[] NAME = new String[]{"Brawler", "Iron Leg", "Tiger Claw", "Stone Fist", "Flowing Palm", "Arcane Fist"};
    public static final int[] RGB = new int[]{14196832, 8378568, 13122106, 10123858, 11065599, 11563248};
    public static final String[] PASSIVE = new String[]{"Fast fists: +0.8 attack speed", "Kicks push enemies further", "Hits may bleed (20%; every hit during Tiger Frenzy)", "Heavy blows: +20% damage, -0.4 attack speed", "Every 4th hit heals you; Redirect guards against melee", "Hits burst with your element for 2 mana"};
    public static final String[] FINISHER = new String[]{"Uppercut: x1.6 and launches", "Sweeping kick: hits everyone in front", "Rend: x1.4 and heavy bleed", "Shatter: x1.8 and a short stun", "Palm blast: blows the target away, heals 2", "Elemental burst around the target"};
    static final int[] MASTERY = new int[]{0, 200, 600, 1500, 3000, 6000};
    public static final String[] MASTERY_PERK = new String[]{"", "+5% damage per level",
            "Combo window 1.5 s to 2.25 s",
            "Finisher on the 3rd hit",
            "Stronger passive",
            "Finishers +25%, start Flow"};
    public static final String[] PASSIVE_IV = new String[]{"Fast fists: +1.2 attack speed", "Kicks push even further", "Bleed chance 35%", "Heavy blows: +30% damage", "Every 3rd hit heals you", "Elemental bursts cost 1 mana"};
    public static final String[] STANCE_NAME = new String[]{"Rushing Strike", "Sky Drop", "Low Sweep"};
    public static final String[] STANCE_DESC = new String[]{"sprint - dash, x1.25, big knockback",
            "in the air - x1.5 + shockwave",
            "sneak - hit all close, slow"};
    public static final int INSIGHT = 250;
    public static final int FLOW_TICKS = 80;
    public static final int SWITCH_CD = 60;
    public static Item GREAVES;
    public static final int BRAWLER = 0;
    public static final int IRONLEG = 1;
    public static final int TIGER = 2;
    public static final int STONE = 3;
    public static final int PALM = 4;
    public static final int ARCANE = 5;
    public static final int POSE_COMBAT = 0;
    public static final int POSE_UPPERCUT = 1;
    public static final int POSE_HOOK = 2;
    public static final int POSE_JAB_L = 3;
    public static final int POSE_JAB_R = 4;
    public static final int POSE_KICK_R = 5;
    public static final int POSE_SPIN = 6;
    public static final int POSE_SWEEP = 7;
    public static final int POSE_SKYDROP = 8;
    public static final int POSE_KICK_L = 9;
    private static final UUID SPEED_ID = UUID.fromString("2d4f6a80-91b3-4c5d-8e7f-a0b1c2d3e4f5");
    public static Item MANUAL;
    private static final Map<UUID, Combo> COMBO;
    private static boolean inner;

    /** True while Martial deals its own extra hits (sweeps, stance bursts, parry counters): other combo systems must not count them. */
    static boolean innerHit() {
        return inner;
    }
    private static boolean shocking;

    private Martial() {
    }

    public static boolean isMartial(ItemStack s) {
        SkillCatalog.Info in = SkillCatalog.identify(s);
        return in != null && Martial.isMartialType(in.type);
    }

    public static boolean isMartialType(String type) {
        return "gauntlets".equals(type) || "claws".equals(type) || "wraps".equals(type) || "greaves".equals(type);
    }

    public static boolean isWraps(ItemStack s) {
        SkillCatalog.Info in = SkillCatalog.identify(s);
        return in != null && "wraps".equals(in.type);
    }

    public static boolean isPassiveBareHand(ItemStack s) {
        if (s == null || s.isEmpty()) {
            return true;
        }
        Item it = s.getItem();
        if (it instanceof ItemSword || it instanceof ItemTool || it instanceof ItemBow || it instanceof ItemShield || it instanceof ItemArmor || it instanceof ItemBlock || it instanceof ItemFood || it instanceof ItemPotion || it instanceof ItemGun || it instanceof BossSigil) {
            return false;
        }
        if (s.getItemUseAction() != EnumAction.NONE || Magic.isGrimoire(s) || it == MANUAL || Relics.isRelic(s) || SkillCatalog.identify(s) != null) {
            return false;
        }
        return true;
    }

    public static boolean usesStyleMoves(ItemStack s) {
        SkillCatalog.Info in = SkillCatalog.identify(s);
        if (in == null) {
            return false;
        }
        if ("wraps".equals(in.type)) {
            return true;
        }
        if ("gauntlets".equals(in.type) || "claws".equals(in.type)) {
            return s.hasTagCompound() && s.getTagCompound().getBoolean("ua_mstyle");
        }
        return false;
    }

    public static boolean bareOrWraps(EntityPlayer p) {
        ItemStack h = p.getHeldItemMainhand();
        return Martial.isPassiveBareHand(h) || Martial.isWraps(h);
    }

    public static boolean martialHands(EntityPlayer p) {
        ItemStack h = p.getHeldItemMainhand();
        return Martial.isPassiveBareHand(h) || Martial.isMartial(h);
    }

    public static int learned(EntityPlayer p) {
        NBTTagCompound d = Stats.data(p);
        return d.hasKey("ma_learn") ? d.getInteger("ma_learn") | 1 : 1;
    }

    public static boolean knows(EntityPlayer p, int st) {
        return (Martial.learned(p) & 1 << st) != 0;
    }

    public static int style(EntityPlayer p) {
        NBTTagCompound d = Stats.data(p);
        int s = d.hasKey("ma_style") ? d.getInteger("ma_style") : 0;
        return s >= 0 && s < ID.length && Martial.knows(p, s) ? s : 0;
    }

    public static int hits(EntityPlayer p, int st) {
        return Stats.data(p).getInteger("ma_mx" + st);
    }

    public static int mastery(EntityPlayer p, int st) {
        int n = Martial.hits(p, st);
        int lv = 0;
        for (int i = 1; i < MASTERY.length; ++i) {
            if (n < MASTERY[i]) continue;
            lv = i;
        }
        return lv;
    }

    public static SkillCatalog.Info heldInfo(EntityPlayer p) {
        int form = Forms.form(p);
        if (form >= 0 && Stats.on(p.world)) {
            return Forms.info(form);
        }
        ItemStack h = p.getHeldItemMainhand();
        SkillCatalog.Info in = SkillCatalog.identify(h);
        if (!Stats.on(p.world)) {
            return in;
        }
        String type = "fist_" + ID[Martial.style(p)];
        if (Martial.isPassiveBareHand(h)) {
            return new SkillCatalog.Info("martial:" + ID[Martial.style(p)], type, "iron", "");
        }
        if (in != null && Martial.usesStyleMoves(h)) {
            return new SkillCatalog.Info(in.id, type, in.mat, in.legend);
        }
        return in;
    }

    private static int nextLearnedStyle(EntityPlayer p, int cur) {
        for (int k = 1; k <= ID.length; ++k) {
            int cand = (cur + k) % ID.length;
            if (Martial.knows(p, cand)) {
                return cand;
            }
        }
        return 0;
    }

    private static boolean tryToggleMartialWeapon(EntityPlayer p, ItemStack s, EnumHand hand) {
        if (hand != EnumHand.MAIN_HAND || !p.isSneaking() || !Stats.on(p.world)) {
            return false;
        }
        SkillCatalog.Info in = SkillCatalog.identify(s);
        if (in == null || !("wraps".equals(in.type) || "gauntlets".equals(in.type) || "claws".equals(in.type))) {
            return false;
        }
        if (p.world.isRemote) {
            return true;
        }
        if (!s.hasTagCompound()) {
            s.setTagCompound(new NBTTagCompound());
        }
        NBTTagCompound d = Stats.data(p);
        if ("wraps".equals(in.type)) {
            int next = Martial.nextLearnedStyle(p, Martial.style(p));
            d.setInteger("ma_style", next);
            p.sendStatusMessage(new TextComponentString("\u00a76Martial Style: \u00a7e" + NAME[next] + " \u00a77(" + ArmoryMoves.quickName("fist_" + ID[next]) + " / " + ArmoryMoves.heavyName("fist_" + ID[next]) + " / " + ArmoryMoves.artName("fist_" + ID[next]) + ")"), true);
        } else {
            boolean cur = s.getTagCompound().getBoolean("ua_mstyle");
            s.getTagCompound().setBoolean("ua_mstyle", !cur);
            if (!cur) {
                int st = Martial.style(p);
                p.sendStatusMessage(new TextComponentString("\u00a76Skills switched to Martial Style: \u00a7e" + NAME[st] + " \u00a77(Sneak+RClick to switch back)"), true);
            } else {
                p.sendStatusMessage(new TextComponentString("\u00a7bSkills switched to Weapon Moves \u00a77(Sneak+RClick for Martial Style)"), true);
            }
        }
        Fx.sound(p, "minecraft:item.armor.equip_leather", 0.8f, 1.35f);
        return true;
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem e) {
        if (Martial.tryToggleMartialWeapon(e.getEntityPlayer(), e.getItemStack(), e.getHand())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        if (Martial.tryToggleMartialWeapon(e.getEntityPlayer(), e.getItemStack(), e.getHand())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void onItemPickup(EntityItemPickupEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p == null || p.world.isRemote || e.isCanceled() || e.getItem().isDead || !Stats.on(p.world)) {
            return;
        }
        if (!p.getHeldItemMainhand().isEmpty()) {
            return;
        }
        String owner = e.getItem().getOwner();
        if (owner != null && !owner.equals(p.getName())) {
            // the game asks here first and looks at the owner afterwards
            return;
        }
        ItemStack drop = e.getItem().getItem();
        if (drop.isEmpty() || drop.hasTagCompound() && drop.getTagCompound().hasKey("ua_supply")) {
            return;
        }
        if (SkillCatalog.identify(drop) != null || drop.getItem() instanceof ItemSword || drop.getItem() instanceof ItemBow) {
            return;
        }
        int cur = p.inventory.currentItem;
        boolean moved = false;
        for (int i = 0; i < p.inventory.mainInventory.size() && !drop.isEmpty(); ++i) {
            if (i == cur) continue;
            ItemStack slot = p.inventory.mainInventory.get(i);
            if (slot.isEmpty() || slot.getCount() >= slot.getMaxStackSize() || !slot.isItemEqual(drop) || !ItemStack.areItemStackTagsEqual(slot, drop)) continue;
            int space = Math.min(drop.getCount(), slot.getMaxStackSize() - slot.getCount());
            if (space <= 0) continue;
            slot.grow(space);
            slot.setAnimationsToGo(5);
            drop.shrink(space);
            moved = true;
        }
        for (int pass = 0; pass < 2 && !drop.isEmpty(); ++pass) {
            int start = pass == 0 ? 9 : 0;
            int end = pass == 0 ? p.inventory.mainInventory.size() : 9;
            for (int i = start; i < end && !drop.isEmpty(); ++i) {
                if (i == cur || !p.inventory.mainInventory.get(i).isEmpty()) continue;
                ItemStack copy = drop.copy();
                copy.setAnimationsToGo(5);
                p.inventory.mainInventory.set(i, copy);
                drop.setCount(0);
                moved = true;
            }
        }
        if (moved) {
            p.onItemPickup(e.getItem(), 1);
            p.world.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.2f, ((p.getRNG().nextFloat() - p.getRNG().nextFloat()) * 0.7f + 1.0f) * 2.0f);
            p.inventoryContainer.detectAndSendChanges();
            if (drop.isEmpty()) {
                e.getItem().setDead();
                e.setCanceled(true);
            }
        }
    }

    public static void pose(EntityPlayer p, int pose, int dur) {
        if (p.world.isRemote) {
            return;
        }
        SkillNet.MsgPose m = new SkillNet.MsgPose(p.getEntityId(), pose, Math.min(120, dur), Martial.style(p));
        SkillNet.NET.sendToAllTracking((IMessage)m, p);
        if (p instanceof EntityPlayerMP) {
            SkillNet.NET.sendTo(m, (EntityPlayerMP)p);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        COMBO.remove(e.player.getUniqueID());
    }

    public static int comboStep(EntityPlayer p) {
        Combo c = COMBO.get(p.getUniqueID());
        return c == null || p.world.getTotalWorldTime() - c.last > (long)Martial.comboWindow(p) ? 0 : c.step;
    }

    /** Ticks between hits that still count as one combo: mastery II widens it. */
    public static int comboWindow(EntityPlayer p) {
        return Martial.mastery(p, Martial.style(p)) >= 2 ? 45 : 30;
    }

    /** Hit number that lands the finisher: 3 from mastery III, else 4. */
    public static int finisherHit(EntityPlayer p) {
        return Martial.mastery(p, Martial.style(p)) >= 3 ? 3 : 4;
    }

    public static boolean wearsGreaves(EntityPlayer p) {
        return GREAVES != null && p.getItemStackFromSlot(net.minecraft.inventory.EntityEquipmentSlot.FEET).getItem() == GREAVES;
    }

    public static boolean inFlow(EntityPlayer p) {
        return p.world.getTotalWorldTime() < p.getEntityData().getLong("ua_flow_until");
    }

    static void startFlow(EntityPlayer p) {
        p.getEntityData().setLong("ua_flow_until", p.world.getTotalWorldTime() + (long)FLOW_TICKS);
        Fx.at(p.world, Fx.v(10, 4), 11, p.posX, p.posY + 1.0, p.posZ, 0.8);
    }

    /** Quick style switch (key N): next learned style, starts Flow (+20% martial damage for 4 s). */
    public static void quickSwitch(EntityPlayer p, int to) {
        if (!Stats.on(p.world)) {
            return;
        }
        NBTTagCompound pd = p.getEntityData();
        long now = p.world.getTotalWorldTime();
        int cur = Martial.style(p);
        int next = to >= 0 && to < ID.length ? to : Martial.nextLearnedStyle(p, cur);
        if (next == cur || !Martial.knows(p, next)) {
            p.sendStatusMessage(new TextComponentString(to >= 0 ? "\u00a77Already using " + NAME[cur] + "." : "\u00a77Learn another style from a Martial Manual to switch."), true);
            return;
        }
        Stats.data(p).setInteger("ma_style", next);
        if (now >= pd.getLong("ua_mswitch_cd") && Martial.martialHands(p)) {
            pd.setLong("ua_mswitch_cd", now + (long)SWITCH_CD);
            Martial.startFlow(p);
            p.sendStatusMessage(new TextComponentString("\u00a76" + NAME[next] + " \u00a7b- Flow! \u00a77+20% martial damage for 4 s"), true);
        } else {
            p.sendStatusMessage(new TextComponentString("\u00a76Martial Style: \u00a7e" + NAME[next]), true);
        }
        Fx.sound(p, "minecraft:item.armor.equip_leather", 0.8f, 1.5f);
    }

    /** Server side view for the Martial screen. */
    public static String view(EntityPlayer p) {
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        o.addProperty("style", Martial.style(p));
        o.addProperty("learned", Martial.learned(p));
        o.addProperty("greaves", Martial.wearsGreaves(p));
        com.google.gson.JsonArray h = new com.google.gson.JsonArray();
        for (int i = 0; i < ID.length; ++i) {
            h.add(Martial.hits(p, i));
        }
        o.add("hits", h);
        return o.toString();
    }

    public static int nextMastery(int lv) {
        return lv + 1 < MASTERY.length ? MASTERY[lv + 1] : -1;
    }

    public static int masteryFor(int hits) {
        int lv = 0;
        for (int i = 1; i < MASTERY.length; ++i) {
            if (hits >= MASTERY[i]) {
                lv = i;
            }
        }
        return lv;
    }

    private static boolean basicHit(DamageSource s, EntityPlayer p) {
        return s.getImmediateSource() == p && DamageMeter.current == null && "player".equals(s.getDamageType());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent e) {
        int el;
        boolean finisher;
        if (inner || MeleeCombat.procActive()) {
            return;
        }
        EntityLivingBase t = e.getEntityLiving();
        Entity src = e.getSource().getTrueSource();
        if (t.world.isRemote || !(src instanceof EntityPlayer) || src == t || !Stats.on(t.world)) {
            return;
        }
        EntityPlayer p = (EntityPlayer)src;
        if (Forms.form(p) >= 0 || !Martial.martialHands(p) || Pierce.isMagic(e.getSource()) || e.getSource().getImmediateSource() != p) {
            return;
        }
        int st = Martial.style(p);
        int mlv = Martial.mastery(p, st);
        e.setAmount(e.getAmount() * (1.0f + 0.05f * (float)mlv) * (Martial.inFlow(p) ? 1.2f : 1.0f));
        if (!Martial.basicHit(e.getSource(), p)) {
            return;
        }
        boolean greaves = Martial.wearsGreaves(p);
        long now = p.world.getTotalWorldTime();
        NBTTagCompound pd = p.getEntityData();
        if (Martial.isPassiveBareHand(p.getHeldItemMainhand())) {
            e.setAmount(e.getAmount() + 3.0f);
        }
        if (greaves && st == 1) {
            e.setAmount((e.getAmount() + 2.0f) * 1.2f);
        }
        Combo c = COMBO.computeIfAbsent(p.getUniqueID(), k -> new Combo());
        c.step = now - c.last <= (long)(mlv >= 2 ? 45 : 30) ? c.step + 1 : 1;
        c.last = now;
        NBTTagCompound d = Stats.data(p);
        d.setInteger("ma_mx" + st, d.getInteger("ma_mx" + st) + 1);
        boolean bl = finisher = c.step >= (mlv >= 3 ? 3 : 4);
        int stance = !finisher ? -1 : (p.isSprinting() ? 0 : (!p.onGround && p.fallDistance > 0.1f ? 1 : (p.isSneaking() ? 2 : -1)));
        if (finisher) {
            c.step = 0;
            int[] fp = new int[]{1, 7, 10, 11, 12, 13};
            if (stance >= 0) {
                Martial.pose(p, stance == 0 ? 5 : (stance == 1 ? 8 : 7), stance == 2 ? 14 : 12);
            } else {
                Martial.pose(p, fp[st], st == 1 ? 14 : 12);
            }
        } else {
            Martial.pose(p, 0, 0);
        }
        switch (st) {
            case 1: {
                t.knockBack(p, mlv >= 4 ? 0.8f : 0.5f, p.posX - t.posX, p.posZ - t.posZ);
                break;
            }
            case 2: {
                if (now >= pd.getLong("ua_tiger_until") && !(p.getRNG().nextFloat() < (mlv >= 4 ? 0.35f : 0.2f))) break;
                t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 40, 0));
                break;
            }
            case 3: {
                e.setAmount(e.getAmount() * (mlv >= 4 ? 1.3f : 1.2f));
                if (now >= pd.getLong("ua_stone_until")) break;
                Martial.shock(p, t, e.getAmount() * 0.4f, 2.5);
                break;
            }
            case 4: {
                if (++c.count % (mlv >= 4 ? 3 : 4) != 0) break;
                p.heal(1.0f);
                break;
            }
            case 5: {
                float cost = mlv >= 4 ? 1.0f : 2.0f;
                if (!(Power.mana(p) >= cost)) break;
                Power.setMana(p, Power.mana(p) - cost);
                e.setAmount(e.getAmount() * 1.25f);
                el = Magic.element(p, 0);
                Fx.at(p.world, 10, el >= 0 ? Magic.ELEMENT_FX[el] : 8, t.posX, t.posY + (double)t.height * 0.6, t.posZ, 0.6);
                if (now >= pd.getLong("ua_avatar_until")) break;
                Martial.shock(p, t, e.getAmount() * 0.5f, 2.0);
                break;
            }
        }
        if (!finisher) {
            return;
        }
        Fx.sound(p, "minecraft:entity.player.attack.crit", 1.0f, 0.9f);
        if (mlv >= 5) {
            e.setAmount(e.getAmount() * 1.25f);
            Martial.startFlow(p);
        }
        if (stance >= 0) {
            Martial.stanceFinisher(p, t, e, stance, greaves);
        }
        switch (st) {
            case 0: {
                e.setAmount(e.getAmount() * 1.6f);
                t.motionY += 0.55;
                t.velocityChanged = true;
                break;
            }
            case 1: {
                inner = true;
                try {
                    Martial.sweep(p, t, e.getAmount() * 0.6f);
                }
                finally {
                    inner = false;
                }
                t.knockBack(p, 1.2f, p.posX - t.posX, p.posZ - t.posZ);
                Fx.at(p.world, Fx.v(2, 2), 11, p.posX, p.posY + 0.5, p.posZ, 1.2);
                break;
            }
            case 2: {
                e.setAmount(e.getAmount() * 1.4f);
                t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 100, 1));
                break;
            }
            case 3: {
                e.setAmount(e.getAmount() * 1.8f);
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 30, 4));
                Fx.at(p.world, Fx.v(2, 4), 5, t.posX, t.posY + 0.1, t.posZ, 1.4);
                break;
            }
            case 4: {
                t.knockBack(p, 2.2f, p.posX - t.posX, p.posZ - t.posZ);
                p.heal(2.0f);
                Fx.at(p.world, Fx.v(2, 1), 11, t.posX, t.posY + 1.0, t.posZ, 1.0);
                break;
            }
            case 5: {
                el = Magic.element(p, 0);
                Fx.at(p.world, 5, el >= 0 ? Magic.ELEMENT_FX[el] : 8, t.posX, t.posY + 1.0, t.posZ, 1.2);
                Martial.shock(p, t, e.getAmount() * 0.8f, 3.0);
                break;
            }
        }
    }

    /** M1: finisher by stance, on top of the style's own finisher. Greaves add kick power. */
    private static void stanceFinisher(EntityPlayer p, EntityLivingBase t, LivingHurtEvent e, int stance, boolean greaves) {
        float kick = greaves ? 1.25f : 1.0f;
        p.sendStatusMessage(new TextComponentString("\u00a76" + STANCE_NAME[stance] + "!"), true);
        switch (stance) {
            case 0: {
                Vec look = new Vec(p);
                p.motionX += look.x * 0.6;
                p.motionZ += look.z * 0.6;
                p.velocityChanged = true;
                e.setAmount(e.getAmount() * 1.25f * kick);
                t.knockBack(p, 1.8f, p.posX - t.posX, p.posZ - t.posZ);
                Fx.at(p.world, Fx.v(2, 1), 11, p.posX, p.posY + 0.5, p.posZ, 1.0);
                break;
            }
            case 1: {
                e.setAmount(e.getAmount() * 1.5f * kick);
                inner = true;
                try {
                    Martial.shock(p, t, e.getAmount() * 0.4f, 2.5);
                }
                finally {
                    inner = false;
                }
                Fx.at(p.world, Fx.v(2, 4), 5, t.posX, t.posY + 0.1, t.posZ, 1.6);
                Fx.sound(p, ModSounds.id("explode"), 0.5f, 1.4f);
                break;
            }
            case 2: {
                e.setAmount(e.getAmount() * kick);
                inner = true;
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 2));
                try {
                    for (EntityLivingBase o : SkillShapes.around(p.world, p.posX, p.posY, p.posZ, 2.5)) {
                        if (o == t || o == p) continue;
                        o.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 2));
                        o.hurtResistantTime = 0;
                        o.attackEntityFrom(DamageSource.causePlayerDamage(p), e.getAmount() * 0.5f);
                    }
                }
                finally {
                    inner = false;
                }
                Fx.at(p.world, Fx.v(2, 3), 11, p.posX, p.posY + 0.2, p.posZ, 1.4);
                break;
            }
        }
    }

    private static void sweep(EntityPlayer p, EntityLivingBase t, float dmg) {
        Vec look = new Vec(p);
        for (EntityLivingBase o : SkillShapes.around(p.world, p.posX, p.posY, p.posZ, 3.5)) {
            double dx = o.posX - p.posX;
            double dz = o.posZ - p.posZ;
            double l = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
            if (o == t || !((dx * look.x + dz * look.z) / l > 0.3)) continue;
            o.hurtResistantTime = 0;
            o.attackEntityFrom(DamageSource.causePlayerDamage((EntityPlayer)p), dmg);
            o.knockBack(p, 1.0f, p.posX - o.posX, p.posZ - o.posZ);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void shock(EntityPlayer p, EntityLivingBase t, float dmg, double r) {
        if (shocking) {
            return;
        }
        shocking = true;
        try {
            for (EntityLivingBase o : SkillShapes.around(p.world, t.posX, t.posY, t.posZ, r)) {
                if (o == t) continue;
                o.hurtResistantTime = 0;
                o.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)p, (Entity)p), dmg);
            }
        }
        finally {
            shocking = false;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent e) {
        if (!(e.getEntityLiving() instanceof EntityPlayer) || e.getEntityLiving().world.isRemote) {
            return;
        }
        EntityPlayer p = (EntityPlayer)e.getEntityLiving();
        NBTTagCompound pd = p.getEntityData();
        Entity a = e.getSource().getTrueSource();
        if (p.world.getTotalWorldTime() >= pd.getLong("ua_parry_until") || !(a instanceof EntityLivingBase) || e.getSource().getImmediateSource() != a) {
            return;
        }
        e.setCanceled(true);
        pd.setLong("ua_parry_until", 0L);
        EntityLivingBase at = (EntityLivingBase)a;
        inner = true;
        try {
            at.attackEntityFrom(DamageSource.causePlayerDamage((EntityPlayer)p), Math.max(e.getAmount(), pd.getFloat("ua_parry_dmg")) * 1.5f);
        }
        finally {
            inner = false;
        }
        at.knockBack(p, 1.6f, p.posX - at.posX, p.posZ - at.posZ);
        p.heal(p.getMaxHealth() * 0.1f);
        Fx.at(p.world, Fx.v(10, 1), 11, at.posX, at.posY + 1.0, at.posZ, 1.2);
        Fx.sound(p, "minecraft:item.shield.block", 1.0f, 1.8f);
        p.sendStatusMessage(new TextComponentString("\u00a7bRedirected!"), true);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || p.ticksExisted % 10 != 7 || !(p instanceof EntityPlayerMP)) {
            return;
        }
        double v = 0.0;
        if (Stats.on(p.world) && Martial.martialHands(p)) {
            int st = Martial.style(p);
            v = st == 0 ? (Martial.mastery(p, 0) >= 4 ? 1.2 : 0.8) : (st == 3 ? -0.4 : 0.0);
        }
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.ATTACK_SPEED), SPEED_ID, "UA martial style", v, 0);
    }

    public static void register(List<Item> all) {
        MANUAL = new ItemManual();
        MANUAL.setRegistryName("undyingarcana", "martial_manual");
        MANUAL.setUnlocalizedName("undyingarcana.martial_manual");
        MANUAL.setCreativeTab(UndyingArcana.TAB);
        MANUAL.setMaxStackSize(1);
        all.add(MANUAL);
        GREAVES = new ItemGreaves();
        GREAVES.setRegistryName("undyingarcana", "iron_greaves");
        GREAVES.setUnlocalizedName("undyingarcana.iron_greaves");
        GREAVES.setCreativeTab(UndyingArcana.TAB);
        all.add(GREAVES);
    }

    /** M3: boots that power up kicks (Iron Leg hits and stance finishers). */
    public static class ItemGreaves extends ItemArmor {
        public ItemGreaves() {
            super(ItemArmor.ArmorMaterial.IRON, 0, net.minecraft.inventory.EntityEquipmentSlot.FEET);
            this.setMaxDamage(400);
        }

        @Override
        public String getItemStackDisplayName(ItemStack s) {
            return "Iron Greaves";
        }

        @SideOnly(value=Side.CLIENT)
        @Override
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            tip.add("\u00a77Iron Leg hits: +2 damage, then x1.2");
            tip.add("\u00a77Stance finishers (sprint, air, sneak): x1.25");
        }
    }

    public static ItemStack manual(int st) {
        ItemStack s = new ItemStack(MANUAL);
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("style", st);
        s.setTagCompound(t);
        return s;
    }

    public static ItemStack randomManual(Random r) {
        return Martial.manual(1 + r.nextInt(ID.length - 1));
    }

    public static int manualStyle(ItemStack s) {
        return s.hasTagCompound() ? Math.max(0, Math.min(ID.length - 1, s.getTagCompound().getInteger("style"))) : 0;
    }

    static {
        COMBO = new HashMap<UUID, Combo>();
    }

    public static class ItemManual
    extends Item {
        public String getItemStackDisplayName(ItemStack s) {
            return "\u00a76Martial Manual: " + NAME[Martial.manualStyle(s)];
        }

        public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
            if (this.isInCreativeTab(tab)) {
                for (int i = 0; i < ID.length; ++i) {
                    items.add(Martial.manual(i));
                }
            }
        }

        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack s = p.getHeldItem(hand);
            if (!w.isRemote && Stats.on(w)) {
                int st = Martial.manualStyle(s);
                NBTTagCompound d = Stats.data(p);
                if (Martial.knows(p, st) && p.isSneaking()) {
                    d.setInteger("ma_mx" + st, d.getInteger("ma_mx" + st) + INSIGHT);
                    if (!p.capabilities.isCreativeMode) {
                        s.shrink(1);
                    }
                    int h = d.getInteger("ma_mx" + st);
                    int lv = Martial.masteryFor(h);
                    int nx = Martial.nextMastery(lv);
                    p.sendMessage(new TextComponentString("\u00a7bInsight: \u00a77+" + INSIGHT + " " + NAME[st] + " mastery \u00a78(" + h + (nx > 0 ? " / " + nx : ", max") + ")"));
                    Fx.sound(p, "minecraft:entity.player.levelup", 0.6f, 1.6f);
                    return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
                }
                if (!Martial.knows(p, st)) {
                    d.setInteger("ma_learn", Martial.learned(p) | 1 << st);
                    if (!p.capabilities.isCreativeMode) {
                        s.shrink(1);
                    }
                    p.sendMessage(new TextComponentString("\u00a76You learned " + NAME[st] + "! \u00a77Hold nothing or a fist weapon and use Z / X / C."));
                    Fx.sound(p, "minecraft:entity.player.levelup", 0.7f, 1.2f);
                } else {
                    p.sendStatusMessage(new TextComponentString("\u00a77Style: \u00a76" + NAME[st]), true);
                }
                d.setInteger("ma_style", st);
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            int st = Martial.manualStyle(s);
            tip.add("\u00a77Passive: " + PASSIVE[st]);
            tip.add("\u00a77Finisher (4th hit): " + FINISHER[st]);
            tip.add("\u00a78Z / X / C: " + ArmoryMoves.quickName("fist_" + ID[st]) + ", " + ArmoryMoves.heavyName("fist_" + ID[st]) + ", " + ArmoryMoves.artName("fist_" + ID[st]));
            tip.add("\u00a78Right-click to learn it, or to switch to it if you know it.");
            tip.add("\u00a78Known already? Sneak + right-click for Insight (+" + INSIGHT + " mastery).");
        }
    }

    private static final class Vec {
        final double x;
        final double z;

        Vec(EntityPlayer p) {
            double yaw = Math.toRadians(p.rotationYaw);
            this.x = -Math.sin(yaw);
            this.z = Math.cos(yaw);
        }
    }

    private static final class Combo {
        int step;
        long last;
        int count;

        private Combo() {
        }
    }
}

