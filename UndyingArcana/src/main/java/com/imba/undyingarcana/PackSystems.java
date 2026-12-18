/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Catalyst;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.LegendBow;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.PathArmor;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.SkillStatus;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.UABlock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class PackSystems {
    private static final Map<Integer, LastHit> LAST_HIT = new HashMap<Integer, LastHit>();
    private static final Map<UUID, FocusState> FOCUS = new HashMap<UUID, FocusState>();
    private static final Map<UUID, Long> WARCRY_CD = new HashMap<UUID, Long>();
    private static final Map<UUID, Long> AEGIS_CD = new HashMap<UUID, Long>();
    private static boolean thornsGuard;
    private static boolean procGuard;

    private PackSystems() {
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID id = e.player.getUniqueID();
        FOCUS.remove(id);
        WARCRY_CD.remove(id);
        AEGIS_CD.remove(id);
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload e) {
        if (!e.getWorld().isRemote && e.getWorld().provider.getDimension() == 0) {
            LAST_HIT.clear();
            FOCUS.clear();
            WARCRY_CD.clear();
            AEGIS_CD.clear();
        }
    }

    public static EntityPlayerMP lastHitPlayer(EntityLivingBase dead) {
        if (dead == null || dead.world.isRemote || dead.world.getMinecraftServer() == null) {
            return null;
        }
        LastHit lh = LAST_HIT.get(dead.getEntityId());
        if (lh == null || dead.world.getTotalWorldTime() - lh.tick > 160L) {
            return null;
        }
        EntityPlayerMP p = dead.world.getMinecraftServer().getPlayerList().getPlayerByUUID(lh.player);
        return p != null && p.world == dead.world ? p : null;
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        EntityPlayer p = e.getEntityPlayer();
        if (e.getHand() != EnumHand.MAIN_HAND || p.world.getBlockState(e.getPos()).getBlock() != ModItems.RELIC_ALTAR) {
            return;
        }
        if (PackSystems.tryAltarForge(p, (double)e.getPos().getX() + 0.5, (double)e.getPos().getY() + 1.0, (double)e.getPos().getZ() + 0.5)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem e) {
        EntityPlayer p = e.getEntityPlayer();
        if (e.getHand() == EnumHand.MAIN_HAND && UABlock.near(p, ModItems.RELIC_ALTAR, 3) && PackSystems.tryAltarForge(p, p.posX, p.posY + 1.0, p.posZ)) {
            e.setCanceled(true);
            return;
        }
        if (!p.world.isRemote && p instanceof EntityPlayerMP && p.isSneaking() && PackSystems.isShield(e.getItemStack())) {
            ItemStack main = p.getHeldItemMainhand();
            if (e.getHand() == EnumHand.MAIN_HAND || main.isEmpty() || SkillCatalog.identify(main) == null) {
                PackSystems.triggerWarCry((EntityPlayerMP)p);
                e.setCanceled(true);
            }
        }
    }

    private static boolean tryAltarForge(EntityPlayer p, double fx, double fy, double fz) {
        ItemStack held = p.getHeldItemMainhand();
        if (held.isEmpty() || held.getItem().getRegistryName() == null) {
            return false;
        }
        ResourceLocation rl = held.getItem().getRegistryName();
        if (!"undyingarcana".equals(rl.getResourceDomain())) {
            return false;
        }
        String path = rl.getResourcePath();
        if (path.startsWith("blueprint_mythic_")) {
            if (p.world.isRemote) {
                return true;
            }
            String key = path.substring("blueprint_mythic_".length());
            Item target = Item.getByNameOrId((String)("undyingarcana:mythic_" + key));
            if (target == null) {
                return false;
            }
            boolean creative = p.capabilities.isCreativeMode;
            int cores = PackSystems.countItem(p, ModItems.MYTHIC_CORE);
            int ess = PackSystems.countItem(p, ModItems.CALAMITY_ESSENCE);
            int shards = PackSystems.countItem(p, ModItems.RELIC_SHARD);
            if (!(creative || (cores >= 2 && ess >= 1 && shards >= 12))) {
                p.sendStatusMessage(new TextComponentString("\u00a7cNeed 2 Mythic Cores (" + cores + "/2), 1 Calamity Essence (" + ess + "/1), and 12 Relic Shards (" + shards + "/12)."), true);
                return true;
            }
            if (!creative) {
                PackSystems.takeItem(p, ModItems.MYTHIC_CORE, 2);
                PackSystems.takeItem(p, ModItems.CALAMITY_ESSENCE, 1);
                PackSystems.takeItem(p, ModItems.RELIC_SHARD, 12);
                held.shrink(1);
            }
            ItemStack out = new ItemStack(target);
            Gear.setQuality(out, 4);
            PackSystems.give(p, out);
            Fx.sendFar(p.world, Fx.v(Fx.PILLAR, 1), Fx.ARCANE, fx, fy, fz, 0.0, 1.0, 0.0, 3.0, 2.0, 20, -1, 56.0);
            Fx.sound(p.world, fx, fy, fz, "minecraft:entity.enderdragon.growl", 0.8f, 1.2f);
            p.sendMessage(new TextComponentString("\u00a7d\u00a7l[Relic Altar] \u00a76Forged MYTHIC Weapon: " + out.getDisplayName() + "\u00a76!"));
            if (p instanceof EntityPlayerMP) {
                Quests.recordAction((EntityPlayerMP) p, "forge_mythic", 1);
            }
            return true;
        }
        if (path.startsWith("blueprint_")) {
            if (p.world.isRemote) {
                return true;
            }
            String key = path.substring("blueprint_".length());
            Item target = Item.getByNameOrId((String)("undyingarcana:legend_" + key));
            if (target == null) {
                return false;
            }
            boolean creative = p.capabilities.isCreativeMode;
            int shards = PackSystems.countItem(p, ModItems.RELIC_SHARD);
            int diamonds = PackSystems.countItem(p, Items.DIAMOND);
            if (!(creative || shards >= 8 && diamonds >= 4)) {
                p.sendStatusMessage(new TextComponentString("\u00a7cNeed 8 Relic Shards (" + shards + "/8) and 4 Diamonds (" + diamonds + "/4)."), true);
                return true;
            }
            if (!creative) {
                PackSystems.takeItem(p, ModItems.RELIC_SHARD, 8);
                PackSystems.takeItem(p, Items.DIAMOND, 4);
                held.shrink(1);
            }
            ItemStack out = new ItemStack(target);
            Gear.setQuality(out, 4);
            PackSystems.give(p, out);
            Fx.at(p.world, Fx.v(6, 3), 12, fx, fy, fz, 1.4);
            Fx.sound(p.world, fx, fy, fz, "minecraft:entity.enderdragon.growl", 0.6f, 1.3f);
            p.sendMessage(new TextComponentString("\u00a76[Relic Altar] \u00a7eForged Legendary: " + out.getDisplayName() + "\u00a7e!"));
            return true;
        }
        if (held.getItem() instanceof PathArmor && path.contains("_diamond_")) {
            if (p.world.isRemote) {
                return true;
            }
            int idx = path.indexOf("_diamond_");
            String sub = path.substring(0, idx);
            String slot = path.substring(idx + "_diamond_".length());
            String cls = PackSystems.classOfPath(sub);
            if (cls == null) {
                return false;
            }
            Item target = Item.getByNameOrId((String)("undyingarcana:mythic_" + cls + "_" + slot));
            if (target == null) {
                return false;
            }
            boolean creative = p.capabilities.isCreativeMode;
            int cores = PackSystems.countItem(p, ModItems.MYTHIC_CORE);
            int shards = PackSystems.countItem(p, ModItems.RELIC_SHARD);
            if (!(creative || cores >= 1 && shards >= 12)) {
                p.sendStatusMessage(new TextComponentString("\u00a7cNeed 1 Mythic Core (" + cores + "/1) and 12 Relic Shards (" + shards + "/12)."), true);
                return true;
            }
            ItemStack out = new ItemStack(target);
            if (held.hasTagCompound()) {
                out.setTagCompound(held.getTagCompound().copy());
            }
            if (Gear.quality(out) < 3) {
                Gear.setQuality(out, 3);
            }
            if (!creative) {
                PackSystems.takeItem(p, ModItems.MYTHIC_CORE, 1);
                PackSystems.takeItem(p, ModItems.RELIC_SHARD, 12);
                held.shrink(1);
            }
            PackSystems.give(p, out);
            Fx.at(p.world, Fx.v(6, 1), 8, fx, fy, fz, 1.4);
            Fx.sound(p.world, fx, fy, fz, "minecraft:block.anvil.use", 0.9f, 1.2f);
            p.sendMessage(new TextComponentString("\u00a7d[Relic Altar] \u00a7fAscended to Mythic: " + out.getDisplayName() + "\u00a7f!"));
            return true;
        }
        return false;
    }

    private static String classOfPath(String path) {
        if ("berserker".equals(path)) {
            return "warrior";
        }
        if ("assassin".equals(path)) {
            return "assassin";
        }
        if ("guardian".equals(path)) {
            return "paladin";
        }
        if ("sharpshooter".equals(path) || "beastmaster".equals(path) || "skirmisher".equals(path)) {
            return "ranger";
        }
        if ("elementalist".equals(path) || "summoner".equals(path) || "cleric".equals(path)) {
            return "mage";
        }
        return null;
    }

    private static int countItem(EntityPlayer p, Item item) {
        int n = 0;
        for (ItemStack s : p.inventory.mainInventory) {
            if (s.isEmpty() || s.getItem() != item) continue;
            n += s.getCount();
        }
        return n;
    }

    private static void takeItem(EntityPlayer p, Item item, int need) {
        for (int i = 0; i < p.inventory.mainInventory.size() && need > 0; ++i) {
            ItemStack s = (ItemStack)p.inventory.mainInventory.get(i);
            if (s.isEmpty() || s.getItem() != item) continue;
            int take = Math.min(need, s.getCount());
            s.shrink(take);
            need -= take;
        }
    }

    private static void give(EntityPlayer p, ItemStack s) {
        if (!s.isEmpty() && !p.inventory.addItemStackToInventory(s)) {
            p.dropItem(s, false);
        }
        p.inventoryContainer.detectAndSendChanges();
    }

    private static boolean isShield(ItemStack s) {
        if (s.isEmpty()) {
            return false;
        }
        if (s.getItem() == Items.SHIELD) {
            return true;
        }
        ResourceLocation rl = s.getItem().getRegistryName();
        return rl != null && ("spartanshields".equals(rl.getResourceDomain()) || rl.getResourcePath().contains("shield"));
    }

    private static void triggerWarCry(EntityPlayerMP p) {
        boolean tank;
        if (p.isDead || p.isSpectator()) {
            return;
        }
        long now = p.world.getTotalWorldTime();
        Long ready = WARCRY_CD.get(p.getUniqueID());
        if (ready != null && now < ready && !p.capabilities.isCreativeMode) {
            int left = (int)((ready - now + 19L) / 20L);
            p.sendStatusMessage(new TextComponentString("\u00a77War Cry ready in " + left + "s"), true);
            return;
        }
        WARCRY_CD.put(p.getUniqueID(), now + 600L);
        p.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 160, 0, false, true));
        p.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 160, 0, false, true));
        p.heal(8.0f);
        int b = Stats.build(p);
        boolean bl = tank = b == 1 || b == 8 || b == 9 || b == 24;
        if (tank) {
            AxisAlignedBB box = p.getEntityBoundingBox().grow(8.0);
            for (EntityPlayer ally : p.world.getEntitiesWithinAABB(EntityPlayer.class, box)) {
                if (ally == p || !ally.isEntityAlive() || ally.isSpectator()) continue;
                ally.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 160, 0, false, true));
            }
        }
        Fx.at(p.world, Fx.v(2, 1), 12, p.posX, p.posY + 0.1, p.posZ, 4.5);
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:entity.enderdragon.growl", 0.5f, 1.4f);
        p.sendStatusMessage(new TextComponentString("\u00a76War Cry! \u00a77(+Strength, +Resistance, +8 HP" + (tank ? ", Allies shielded" : "") + ")"), true);
    }

    public static String mythicSet(EntityPlayer p) {
        String cls = null;
        for (EntityEquipmentSlot slot : new EntityEquipmentSlot[]{EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET}) {
            ItemStack s = p.getItemStackFromSlot(slot);
            if (s.isEmpty() || s.getItem().getRegistryName() == null) {
                return null;
            }
            ResourceLocation rl = s.getItem().getRegistryName();
            if (!"undyingarcana".equals(rl.getResourceDomain()) || !rl.getResourcePath().startsWith("mythic_")) {
                return null;
            }
            String rest = rl.getResourcePath().substring("mythic_".length());
            int u = rest.indexOf(95);
            if (u <= 0) {
                return null;
            }
            String c = rest.substring(0, u);
            if (cls == null) {
                cls = c;
                continue;
            }
            if (cls.equals(c)) continue;
            return null;
        }
        return cls;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || e.player.isDead || e.player.isSpectator()) {
            return;
        }
        EntityPlayer p = e.player;
        if (p.ticksExisted % 20 != 5) {
            return;
        }
        String set = PackSystems.mythicSet(p);
        if ("ranger".equals(set)) {
            PackSystems.refresh(p, MobEffects.SPEED, 60, 1);
        } else if ("mage".equals(set) && p.ticksExisted % 400 == 5) {
            p.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 440, 1, true, false));
        }
        ItemStack held = p.getHeldItemMainhand();
        if (held.getItem() instanceof ItemBow && !"ranger".equals(set) && (Stats.stats(p)[4] >= 10 || held.getItem() instanceof LegendBow)) {
            PackSystems.refresh(p, MobEffects.SPEED, 45, 0);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (!e.getEntityLiving().world.isRemote && e.getEntityLiving() instanceof EntityPlayer && "ranger".equals(PackSystems.mythicSet((EntityPlayer)e.getEntityLiving()))) {
            e.setCanceled(true);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        int offEl;
        Entity src;
        EntityPlayer dp;
        EntityLivingBase target = e.getEntityLiving();
        if (target.world.isRemote || e.getAmount() <= 0.0f) {
            return;
        }
        DamageSource ds = e.getSource();
        long now = target.world.getTotalWorldTime();
        if (target instanceof EntityPlayer && "warrior".equals(PackSystems.mythicSet(dp = (EntityPlayer)target))) {
            e.setAmount(e.getAmount() * 0.8f);
            Entity att = ds.getTrueSource();
            if (!(thornsGuard || !(att instanceof EntityLivingBase) || att == dp || ds.isProjectile() || ds.isMagicDamage() || "thorns".equals(ds.getDamageType()))) {
                thornsGuard = true;
                try {
                    att.attackEntityFrom(DamageSource.causeThornsDamage((Entity)dp), Math.max(1.0f, e.getAmount() * 0.25f));
                }
                finally {
                    thornsGuard = false;
                }
            }
        }
        if (!((src = ds.getTrueSource()) instanceof EntityPlayerMP) || target == src) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)src;
        float dmg = e.getAmount();
        boolean isProj = ds.isProjectile();
        boolean isMagic = ds.isMagicDamage() || ds.getDamageType().contains("magic") || ds.getDamageType().contains("wizardry");
        boolean isMelee = !isProj && !isMagic && "player".equals(ds.getDamageType());
        String set = PackSystems.mythicSet(p);
        if ("ranger".equals(set) && isProj) {
            dmg *= 1.25f;
        } else if ("mage".equals(set) && isMagic) {
            dmg *= 1.3f;
        }
        if (isProj) {
            FocusState f = FOCUS.computeIfAbsent(p.getUniqueID(), k -> new FocusState());
            if (f.targetId == target.getEntityId() && now - f.tick <= 80L) {
                f.stacks = Math.min(6, f.stacks + 1);
            } else {
                f.targetId = target.getEntityId();
                f.stacks = 1;
            }
            f.tick = now;
            if (f.stacks > 1) {
                dmg *= 1.0f + 0.1f * (float)(f.stacks - 1);
            }
        }
        String mainKey = PackSystems.legendKey(p.getHeldItemMainhand());
        String offKey = PackSystems.legendKey(p.getHeldItemOffhand());
        if (isMelee && mainKey != null) {
            dmg = PackSystems.applyLegendSword(p, target, mainKey, dmg, now);
        }
        if (isMelee && !(target instanceof EntityPlayer) && Catalyst.kind(p.getHeldItemOffhand()) != 0 && (offEl = Catalyst.attuned(p.getHeldItemOffhand(), p)) >= 0 && offEl < Magic.ELEMENT.length) {
            SkillStatus.applyElement(p, target, offEl, dmg);
            Fx.at(p.world, 10, Magic.ELEMENT_FX[offEl], target.posX, target.posY + (double)target.height * 0.6, target.posZ, 0.75);
        }
        if (isProj) {
            String bowKey = PackSystems.isLegendBow(mainKey) ? mainKey : (PackSystems.isLegendBow(offKey) ? offKey : null);
            if (bowKey != null) {
                dmg = PackSystems.applyLegendBow(p, target, bowKey, dmg);
            }
        }
        if (isMagic) {
            String wandKey = PackSystems.isLegendWand(mainKey) ? mainKey : (PackSystems.isLegendWand(offKey) ? offKey : null);
            if (wandKey != null) {
                dmg = PackSystems.applyLegendWand(p, target, wandKey, dmg);
            }
        }
        if (!(target instanceof EntityPlayer)) {
            LastHit prev;
            if (SkillShapes.checkMark(target, "za_air_", now, true)) {
                dmg *= 1.5f;
                Fx.at(p.world, 10, 11, target.posX, target.posY + (double)target.height * 0.6, target.posZ, 1.0);
                p.sendStatusMessage(new TextComponentString("\u00a7bAirborne Combo! x1.5"), true);
            } else if (SkillShapes.checkMark(target, "za_stg_", now, true)) {
                dmg *= 1.3f;
                Fx.at(p.world, 10, 0, target.posX, target.posY + (double)target.height * 0.6, target.posZ, 0.9);
                p.sendStatusMessage(new TextComponentString("\u00a7eStagger Combo! x1.3"), true);
            }
            if (SkillShapes.checkMark(target, "za_hm_", now, false)) {
                dmg *= 1.2f;
            }
            if ((prev = LAST_HIT.get(target.getEntityId())) != null && !prev.player.equals(p.getUniqueID()) && now - prev.tick <= 100L && now - prev.teamCd >= 40L) {
                prev.teamCd = now;
                dmg *= 1.2f;
                if (Stats.on(p.world)) {
                    EntityPlayerMP ally;
                    Stats.addXp(p, 3);
                    if (p.getServer() != null && (ally = p.getServer().getPlayerList().getPlayerByUUID(prev.player)) != null && ally.world == p.world && ally.isEntityAlive()) {
                        Stats.addXp(ally, 3);
                    }
                }
                p.sendStatusMessage(new TextComponentString("\u00a7dTeam Combo! x1.2"), true);
            }
        }
        e.setAmount(dmg);
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void onHurtTrack(LivingHurtEvent e) {
        EntityLivingBase target = e.getEntityLiving();
        if (target.world.isRemote || e.getAmount() <= 0.0f || target instanceof EntityPlayer) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        if (src instanceof EntityPlayerMP && src != target) {
            long now = target.world.getTotalWorldTime();
            LastHit cur = LAST_HIT.get(target.getEntityId());
            if (cur == null) {
                if (LAST_HIT.size() > 256) {
                    LAST_HIT.values().removeIf(h -> now - h.tick > 600L);
                }
                LAST_HIT.put(target.getEntityId(), new LastHit(src.getUniqueID(), now));
            } else {
                cur.player = src.getUniqueID();
                cur.tick = now;
            }
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void onDeathCleanup(LivingDeathEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead.world.isRemote) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        if (src instanceof EntityPlayerMP && "gravewarden".equals(PackSystems.legendKey(((EntityPlayerMP)src).getHeldItemMainhand()))) {
            ((EntityPlayerMP)src).heal(2.0f);
        }
        LAST_HIT.remove(dead.getEntityId());
    }

    private static void refresh(EntityPlayer p, Potion pot, int dur, int amp) {
        PotionEffect cur = p.getActivePotionEffect(pot);
        if (cur == null || cur.getAmplifier() < amp || cur.getDuration() < 25) {
            p.addPotionEffect(new PotionEffect(pot, dur, amp, true, false));
        }
    }

    private static String legendKey(ItemStack s) {
        if (s.isEmpty() || s.getItem().getRegistryName() == null) {
            return null;
        }
        ResourceLocation rl = s.getItem().getRegistryName();
        if (!"undyingarcana".equals(rl.getResourceDomain())) {
            return null;
        }
        String p = rl.getResourcePath();
        return p.startsWith("legend_") ? p.substring("legend_".length()) : null;
    }

    private static boolean isLegendBow(String k) {
        return "windpiercer".equals(k) || "starfall".equals(k) || "thunderstring".equals(k) || "hydra".equals(k) || "venomstring".equals(k);
    }

    private static boolean isLegendWand(String k) {
        return "phoenix".equals(k) || "glacier".equals(k) || "stormlord".equals(k) || "lich".equals(k) || "gaia".equals(k) || "archon".equals(k) || "seraph".equals(k);
    }

    private static float applyLegendSword(EntityPlayerMP p, EntityLivingBase t, String k, float dmg, long now) {
        switch (k) {
            case "stormcaller": {
                if (!(p.getRNG().nextFloat() < 0.25f)) break;
                PackSystems.chainSpark(p, t, 4.0f, 2, 5.0);
                break;
            }
            case "earthbreaker": {
                dmg *= 1.2f;
                if (!(p.fallDistance > 0.0f && !p.onGround) && !(p.getRNG().nextFloat() < 0.25f)) break;
                for (EntityLivingBase o : p.world.getEntitiesWithinAABB(EntityLivingBase.class, t.getEntityBoundingBox().grow(3.5))) {
                    if (o == p || o == t || !SkillShapes.isTarget(o)) continue;
                    double dx = o.posX - t.posX;
                    double dz = o.posZ - t.posZ;
                    double d = Math.max(0.2, Math.sqrt(dx * dx + dz * dz));
                    o.motionX += dx / d * 0.45;
                    o.motionY = Math.max(o.motionY, 0.3);
                    o.motionZ += dz / d * 0.45;
                }
                Fx.at(p.world, Fx.v(2, 4), 5, t.posX, t.posY + 0.1, t.posZ, 3.2);
                break;
            }
            case "bloodthirst": {
                p.heal(Math.min(6.0f, dmg * 0.15f));
                break;
            }
            case "frostfang": {
                if (t.isPotionActive(MobEffects.SLOWNESS)) {
                    dmg *= 1.15f;
                }
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
                break;
            }
            case "aegis_edge": {
                Long cd = AEGIS_CD.get(p.getUniqueID());
                if (cd != null && now < cd) break;
                AEGIS_CD.put(p.getUniqueID(), now + 120L);
                p.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 80, 0, true, false));
                break;
            }
            case "dawnbreaker": {
                t.setFire(4);
                if (t.getCreatureAttribute() != EnumCreatureAttribute.UNDEAD) break;
                dmg *= 1.35f;
                break;
            }
            case "gravewarden": {
                t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 80, 1));
                break;
            }
            case "shadowfang": {
                Vec3d tLook = t.getLookVec();
                Vec3d fromBack = new Vec3d(t.posX - p.posX, 0.0, t.posZ - p.posZ).normalize();
                if (tLook.x * fromBack.x + tLook.z * fromBack.z > 0.35) {
                    dmg *= 1.35f;
                }
                p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 40, 0, true, false));
                break;
            }
        }
        return dmg;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static float applyLegendBow(EntityPlayerMP p, EntityLivingBase t, String k, float dmg) {
        block8 : switch (k) {
            case "windpiercer": {
                if (p.getDistanceSq(t) > 256.0) {
                    dmg *= 1.2f;
                }
                p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 40, 0, true, false));
                break;
            }
            case "starfall": {
                if (!(p.getRNG().nextFloat() < 0.3f)) break;
                dmg += 4.0f;
                Fx.at(p.world, Fx.v(10, 1), 8, t.posX, t.posY + (double)t.height * 0.6, t.posZ, 1.0);
                break;
            }
            case "thunderstring": {
                if (!(p.getRNG().nextFloat() < 0.25f)) break;
                PackSystems.chainSpark(p, t, 4.0f, 2, 5.0);
                break;
            }
            case "hydra": {
                if (procGuard || !(p.getRNG().nextFloat() < 0.25f)) break;
                procGuard = true;
                try {
                    int n = 0;
                    for (EntityLivingBase o : p.world.getEntitiesWithinAABB(EntityLivingBase.class, t.getEntityBoundingBox().grow(3.5))) {
                        if (o == p || o == t || !SkillShapes.isTarget(o)) continue;
                        o.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)p, (Entity)p), Math.max(2.0f, dmg * 0.5f));
                        if (++n < 2) continue;
                        break block8;
                    }
                    break;
                }
                finally {
                    procGuard = false;
                }
            }
            case "venomstring": {
                if (t.isPotionActive(MobEffects.POISON)) {
                    dmg *= 1.15f;
                }
                t.addPotionEffect(new PotionEffect(MobEffects.POISON, 100, 1));
                break;
            }
        }
        return dmg;
    }

    private static float applyLegendWand(EntityPlayerMP p, EntityLivingBase t, String k, float dmg) {
        dmg *= 1.2f;
        switch (k) {
            case "phoenix": {
                t.setFire(4);
                break;
            }
            case "glacier": {
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
                break;
            }
            case "stormlord": {
                if (!(p.getRNG().nextFloat() < 0.2f)) break;
                PackSystems.chainSpark(p, t, 3.0f, 2, 5.0);
                break;
            }
            case "lich": {
                t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, 1));
                break;
            }
            case "gaia": {
                t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 0));
                break;
            }
            case "archon": {
                Power.addMana(p, 5.0f);
                break;
            }
            case "seraph": {
                p.heal(1.5f);
                break;
            }
        }
        return dmg;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void chainSpark(EntityPlayerMP p, EntityLivingBase from, float dmg, int max, double r) {
        if (procGuard) {
            return;
        }
        procGuard = true;
        try {
            int hit = 0;
            for (EntityLivingBase o : p.world.getEntitiesWithinAABB(EntityLivingBase.class, from.getEntityBoundingBox().grow(r))) {
                if (o == p || o == from || !SkillShapes.isTarget(o)) continue;
                o.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)p, (Entity)p), dmg);
                Fx.send(p.world, 15, 3, from.posX, from.posY + (double)from.height * 0.5, from.posZ, o.posX, o.posY + (double)o.height * 0.5, o.posZ, 0.7, 0.0, 10, -1);
                if (++hit < max) continue;
                break;
            }
        }
        finally {
            procGuard = false;
        }
    }

    @SideOnly(value=Side.CLIENT)
    public static final class ClientTooltips {
        private static final Map<String, String> LEGEND_TIP = new HashMap<String, String>();
        private static final Map<String, String> SIGIL_TIP = new HashMap<String, String>();

        @SubscribeEvent
        public void onTooltip(ItemTooltipEvent e) {
            ItemStack s = e.getItemStack();
            if (s.isEmpty() || s.getItem().getRegistryName() == null) {
                return;
            }
            ResourceLocation rl = s.getItem().getRegistryName();
            if (!"undyingarcana".equals(rl.getResourceDomain())) {
                return;
            }
            String p = rl.getResourcePath();
            List<String> tip = e.getToolTip();
            if (p.startsWith("legend_")) {
                String info = LEGEND_TIP.get(p.substring("legend_".length()));
                if (info != null) {
                    tip.add("\u00a76Passive: \u00a7e" + info);
                }
            } else if (p.startsWith("blueprint_mythic_")) {
                tip.add("\u00a7d\u2726 Mythic Weapon Blueprint");
                tip.add("\u00a77Right-click a \u00a7eRelic Altar\u00a77 with");
                tip.add("\u00a762 Mythic Cores \u00a77+ \u00a7d1 Calamity Essence \u00a77+ \u00a7b12 Relic Shards\u00a77.");
            } else if (p.startsWith("blueprint_")) {
                tip.add("\u00a77Right-click a \u00a7eRelic Altar\u00a77 with");
                tip.add("\u00a7b8 Relic Shards \u00a77+ \u00a7b4 Diamonds \u00a77to forge.");
            } else if (p.startsWith("mythic_astral_blade")) {
                tip.add("\u00a7d\u2726 MYTHIC KATANA \u00a77(Art: Astral Severance)");
                tip.add("\u00a76Passive: \u00a7e+15% Crit (x1.55); every 3rd hit calls a Starfall Beam AoE!");
            } else if (p.startsWith("mythic_worldbreaker")) {
                tip.add("\u00a7d\u2726 MYTHIC WARHAMMER \u00a77(Art: Cataclysmic Quake)");
                tip.add("\u00a76Passive: \u00a7e+6% target Max HP bonus dmg; 35%/jump seismic launch AoE!");
            } else if (p.startsWith("mythic_soul_reaper")) {
                tip.add("\u00a7d\u2726 MYTHIC HALBERD \u00a77(Art: Eclipse Harvest)");
                tip.add("\u00a76Passive: \u00a7e18% Lifesteal, Wither III, kills trigger Soul Detonation AoE!");
            } else if (p.startsWith("mythic_celestial_bow")) {
                tip.add("\u00a7d\u2726 MYTHIC LONGBOW \u00a77(Art: Celestial Barrage)");
                tip.add("\u00a76Passive: \u00a7eArrow hits summon 3 Starlight Bolts from the sky; 40% ammo save!");
            } else if (p.startsWith("mythic_void_staff")) {
                tip.add("\u00a7d\u2726 MYTHIC ARCANE STAFF \u00a77(Art: Astral Singularity)");
                tip.add("\u00a76Passive: \u00a7e+35% Spell Dmg, -20% Mana cost, spell hits echo AoE & +8 Mana!");
            } else if (p.startsWith("mythic_nova_cannon")) {
                tip.add("\u00a7d\u2726 MYTHIC RAIL-CANNON \u00a77(Art: Hypernova Orbital Strike)");
                tip.add("\u00a76Passive: \u00a7e+2 Mag, +35% Plasma Dmg, 4.5-block blast radius, pierces 2 foes!");
            } else if (p.startsWith("sigil_")) {
                String info = SIGIL_TIP.get(p.substring("sigil_".length()));
                if (info != null) {
                    tip.add("\u00a7c" + info);
                }
            } else if (p.startsWith("mythic_warrior_")) {
                tip.add("\u00a764pc Titan's Bulwark: \u00a77-20% dmg taken, 25% melee reflect");
            } else if (p.startsWith("mythic_ranger_")) {
                tip.add("\u00a764pc Windrunner: \u00a77No fall dmg, Speed II, +25% projectile dmg");
            } else if (p.startsWith("mythic_mage_")) {
                tip.add("\u00a764pc Archon's Vestments: \u00a77+30% spell dmg, Absorption II/20s, +300 Mana");
            } else if (p.startsWith("mythic_assassin_")) {
                tip.add("\u00a754pc Shadow Sovereign: \u00a77Speed II, 15% Dodge -> Stealth, +18% Crit, +35% Ambush");
            } else if (p.startsWith("mythic_paladin_")) {
                tip.add("\u00a7e4pc Dawnforged Aegis: \u00a77+10 HP, Fire/KB Immune, Ally Heal, Low-HP Absorption IV");
            } else if ("mythic_core".equals(p)) {
                tip.add("\u00a77Right-click a \u00a7eRelic Altar \u00a77holding Diamond Path Armor");
                tip.add("\u00a77with \u00a7b12 Relic Shards \u00a77to ascend to Mythic Armor.");
            } else if ("relic_shard".equals(p)) {
                tip.add("\u00a778 at Relic Altar -> random Relic; raises Jewel grade at Bench.");
            } else if ("relic_altar".equals(p)) {
                tip.add("\u00a77Empty hand: Relic Forge | 8 Shards: Relic | Blueprint/Armor: Forge");
            } else if ("frost_arrow".equals(p)) {
                tip.add("\u00a7bChills targets on impact (Slowness II)");
            } else if ("storm_arrow".equals(p)) {
                tip.add("\u00a7eStrikes targets with chain lightning");
            } else if ("blast_arrow".equals(p)) {
                tip.add("\u00a7cExplodes on impact (no block griefing)");
            }
        }

        static {
            LEGEND_TIP.put("stormcaller", "25% chain lightning on hit (2 nearby foes)");
            LEGEND_TIP.put("earthbreaker", "+20% melee dmg; crits unleash knockback shockwave");
            LEGEND_TIP.put("bloodthirst", "Lifesteal 15% of melee damage dealt (max 6 HP)");
            LEGEND_TIP.put("frostfang", "Slows foes; +15% damage vs slowed targets");
            LEGEND_TIP.put("aegis_edge", "Hits grant Absorption I (6s cooldown)");
            LEGEND_TIP.put("dawnbreaker", "Ignites foes; +35% damage vs Undead");
            LEGEND_TIP.put("gravewarden", "Inflicts Wither II; heals 2 HP on kill");
            LEGEND_TIP.put("shadowfang", "+35% backstab damage; grants Speed I on hit");
            LEGEND_TIP.put("windpiercer", "+20% damage beyond 16 blocks; grants Speed I");
            LEGEND_TIP.put("starfall", "30% bonus arcane burst on arrow hits");
            LEGEND_TIP.put("thunderstring", "25% chain lightning on arrow hits");
            LEGEND_TIP.put("hydra", "25% arrow splash to 2 nearby enemies");
            LEGEND_TIP.put("venomstring", "Poisons foes; +15% damage vs poisoned targets");
            LEGEND_TIP.put("phoenix", "+20% spell damage; spells ignite targets");
            LEGEND_TIP.put("glacier", "+20% spell damage; spells chill targets");
            LEGEND_TIP.put("stormlord", "+20% spell damage; 20% chain lightning");
            LEGEND_TIP.put("lich", "+20% spell damage; spells inflict Wither");
            LEGEND_TIP.put("gaia", "+20% spell damage; spells weaken targets");
            LEGEND_TIP.put("archon", "+20% spell damage; restores 5 Mana on hit");
            LEGEND_TIP.put("seraph", "+20% spell damage; heals 1.5 HP on spell hit");
            LEGEND_TIP.put("peacemaker", "Legendary Pistol: rapid high-crit shots");
            LEGEND_TIP.put("dragons_roar", "Legendary Shotgun: fiery pellet spread");
            LEGEND_TIP.put("widowmaker", "Legendary Rifle: extreme piercing sniper");
            LEGEND_TIP.put("thunderclap", "Legendary Cannon: shockwave artillery");
            SIGIL_TIP.put("infernal_brute", "Use in the Nether to summon the Infernal Brute");
            SIGIL_TIP.put("frost_lich", "Use in a snowy/cold biome to summon the Frost Lich");
            SIGIL_TIP.put("void_stalker", "Use in The End to summon the Void Stalker");
            SIGIL_TIP.put("plague_mother", "Use in a Swamp biome to summon the Plague Mother");
            SIGIL_TIP.put("bone_colossus", "Use in a Desert/Mesa to summon the Bone Colossus");
            SIGIL_TIP.put("thunder_warden", "Use in Mountains/Hills to summon the Thunder Warden");
            SIGIL_TIP.put("mirror_lich", "Use at night once one of your spells has been cast 20 times: the Mirror Lich copies your favourite spell");
            SIGIL_TIP.put("crimson_matriarch", "Use at night in a forest to summon the Crimson Matriarch");
            SIGIL_TIP.put("gale_sovereign", "Use up high (Y 90+) to summon the Gale Sovereign");
            SIGIL_TIP.put("fallen_seraph", "Use under the open sky by day to summon the Fallen Seraph");
            SIGIL_TIP.put("undying_king", "Use anywhere in the Overworld at night to summon the Undying King");
            SIGIL_TIP.put("astral_calamity", "Use at night under the open Overworld sky to summon the Astral Calamity (Superboss)");
        }
    }

    private static final class FocusState {
        int targetId;
        int stacks;
        long tick;

        private FocusState() {
        }
    }

    private static final class LastHit {
        UUID player;
        long tick;
        long teamCd;

        LastHit(UUID player, long tick) {
            this.player = player;
            this.tick = tick;
        }
    }
}

