package com.imba.undyingarcana;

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
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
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

/**
 * Native Java migration of the modpack's CraftTweaker gameplay scripts:
 * - Last-hit kill credit tracker (8 s window, used by Stats, Coins and Quests)
 * - Combat Combo system (Airborne x1.5, Stagger x1.3, Marked x1.2, Team Combo x1.2 + XP)
 * - Relic Altar forging (Blueprints -> Legendaries, Diamond Path Armor -> Mythic Armor)
 * - 24 Legendary weapon passives, Ranger Focus (+10%/hit up to +60%), Ranger Bow Speed I
 * - Mythic 4-piece armor set bonuses (Titan's Bulwark, Windrunner, Archon's Vestments)
 * - Shield War Cry active (sneak + right-click shield)
 * - Client tooltips for Legendaries, Blueprints, Boss Sigils, Special Arrows, Mythic Armor & Relic items
 */
@Mod.EventBusSubscriber(modid = UndyingArcana.MODID)
public final class PackSystems {
    private PackSystems() {
    }

    // ------------------------------------------------------------------ state maps (cleaned on death/logout/unload)
    private static final class LastHit {
        UUID player;
        long tick;
        long teamCd;

        LastHit(UUID player, long tick) {
            this.player = player;
            this.tick = tick;
        }
    }

    private static final class FocusState {
        int targetId;
        int stacks;
        long tick;
    }

    private static final Map<Integer, LastHit> LAST_HIT = new HashMap<>();
    private static final Map<UUID, FocusState> FOCUS = new HashMap<>();
    private static final Map<UUID, Long> WARCRY_CD = new HashMap<>();
    private static final Map<UUID, Long> AEGIS_CD = new HashMap<>();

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

    /** Last player who hurt this mob within the last 8 seconds (for DoT / environmental kill credit). */
    public static EntityPlayerMP lastHitPlayer(EntityLivingBase dead) {
        if (dead == null || dead.world.isRemote || dead.world.getMinecraftServer() == null) {
            return null;
        }
        LastHit lh = LAST_HIT.get(dead.getEntityId());
        if (lh == null || dead.world.getTotalWorldTime() - lh.tick > 160) {
            return null;
        }
        EntityPlayerMP p = dead.world.getMinecraftServer().getPlayerList().getPlayerByUUID(lh.player);
        return p != null && p.world == dead.world ? p : null;
    }

    // ------------------------------------------------------------------ Relic Altar Forging
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        EntityPlayer p = e.getEntityPlayer();
        if (e.getHand() != EnumHand.MAIN_HAND || p.world.getBlockState(e.getPos()).getBlock() != ModItems.RELIC_ALTAR) {
            return;
        }
        if (tryAltarForge(p, e.getPos().getX() + 0.5, e.getPos().getY() + 1.0, e.getPos().getZ() + 0.5)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem e) {
        EntityPlayer p = e.getEntityPlayer();
        if (e.getHand() == EnumHand.MAIN_HAND && UABlock.near(p, ModItems.RELIC_ALTAR, 3)) {
            if (tryAltarForge(p, p.posX, p.posY + 1.0, p.posZ)) {
                e.setCanceled(true);
                return;
            }
        }
        // Shield War Cry: sneak + right-click a shield (vanilla or Spartan Shields) when mainhand is not a skill weapon
        if (!p.world.isRemote && p instanceof EntityPlayerMP && p.isSneaking() && isShield(e.getItemStack())) {
            ItemStack main = p.getHeldItemMainhand();
            if (e.getHand() == EnumHand.MAIN_HAND || main.isEmpty() || SkillCatalog.identify(main) == null) {
                triggerWarCry((EntityPlayerMP) p);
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
        if (!UndyingArcana.MODID.equals(rl.getResourceDomain())) {
            return false;
        }
        String path = rl.getResourcePath();
        // 1) Blueprint -> Legendary Weapon (8 Relic Shards + 4 Diamonds)
        if (path.startsWith("blueprint_")) {
            if (p.world.isRemote) {
                return true;
            }
            String key = path.substring("blueprint_".length());
            Item target = Item.getByNameOrId(UndyingArcana.MODID + ":legend_" + key);
            if (target == null) {
                return false;
            }
            boolean creative = p.capabilities.isCreativeMode;
            int shards = countItem(p, ModItems.RELIC_SHARD);
            int diamonds = countItem(p, Items.DIAMOND);
            if (!creative && (shards < 8 || diamonds < 4)) {
                p.sendStatusMessage(new TextComponentString("\u00a7cNeed 8 Relic Shards (" + shards + "/8) and 4 Diamonds (" + diamonds + "/4)."), true);
                return true;
            }
            if (!creative) {
                takeItem(p, ModItems.RELIC_SHARD, 8);
                takeItem(p, Items.DIAMOND, 4);
                held.shrink(1);
            }
            ItemStack out = new ItemStack(target);
            Gear.setQuality(out, 4); // Legendary
            give(p, out);
            Fx.at(p.world, Fx.PILLAR, Fx.HOLY, fx, fy, fz, 1.4);
            Fx.sound(p.world, fx, fy, fz, "minecraft:entity.enderdragon.growl", 0.6F, 1.3F);
            p.sendMessage(new TextComponentString("\u00a76[Relic Altar] \u00a7eForged Legendary: " + out.getDisplayName() + "\u00a7e!"));
            return true;
        }
        // 2) Diamond Path Armor -> Mythic Armor (1 Mythic Core + 12 Relic Shards)
        if (held.getItem() instanceof PathArmor && path.contains("_diamond_")) {
            if (p.world.isRemote) {
                return true;
            }
            int idx = path.indexOf("_diamond_");
            String sub = path.substring(0, idx);
            String slot = path.substring(idx + "_diamond_".length());
            String cls = classOfPath(sub);
            if (cls == null) {
                return false;
            }
            Item target = Item.getByNameOrId(UndyingArcana.MODID + ":mythic_" + cls + "_" + slot);
            if (target == null) {
                return false;
            }
            boolean creative = p.capabilities.isCreativeMode;
            int cores = countItem(p, ModItems.MYTHIC_CORE);
            int shards = countItem(p, ModItems.RELIC_SHARD);
            if (!creative && (cores < 1 || shards < 12)) {
                p.sendStatusMessage(new TextComponentString("\u00a7cNeed 1 Mythic Core (" + cores + "/1) and 12 Relic Shards (" + shards + "/12)."), true);
                return true;
            }
            ItemStack out = new ItemStack(target);
            if (held.hasTagCompound()) {
                out.setTagCompound(held.getTagCompound().copy());
            }
            if (Gear.quality(out) < 3) {
                Gear.setQuality(out, 3); // at least Exotic
            }
            if (!creative) {
                takeItem(p, ModItems.MYTHIC_CORE, 1);
                takeItem(p, ModItems.RELIC_SHARD, 12);
                held.shrink(1);
            }
            give(p, out);
            Fx.at(p.world, Fx.PILLAR, Fx.ARCANE, fx, fy, fz, 1.4);
            Fx.sound(p.world, fx, fy, fz, "minecraft:block.anvil.use", 0.9F, 1.2F);
            p.sendMessage(new TextComponentString("\u00a7d[Relic Altar] \u00a7fAscended to Mythic: " + out.getDisplayName() + "\u00a7f!"));
            return true;
        }
        return false;
    }

    private static String classOfPath(String path) {
        if ("berserker".equals(path) || "guardian".equals(path) || "assassin".equals(path)) {
            return "warrior";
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
            if (!s.isEmpty() && s.getItem() == item) {
                n += s.getCount();
            }
        }
        return n;
    }

    private static void takeItem(EntityPlayer p, Item item, int need) {
        for (int i = 0; i < p.inventory.mainInventory.size() && need > 0; i++) {
            ItemStack s = p.inventory.mainInventory.get(i);
            if (!s.isEmpty() && s.getItem() == item) {
                int take = Math.min(need, s.getCount());
                s.shrink(take);
                need -= take;
            }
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

    // ------------------------------------------------------------------ Shield War Cry
    private static void triggerWarCry(EntityPlayerMP p) {
        if (p.isDead || p.isSpectator()) {
            return;
        }
        long now = p.world.getTotalWorldTime();
        Long ready = WARCRY_CD.get(p.getUniqueID());
        if (ready != null && now < ready && !p.capabilities.isCreativeMode) {
            int left = (int) ((ready - now + 19) / 20);
            p.sendStatusMessage(new TextComponentString("\u00a77War Cry ready in " + left + "s"), true);
            return;
        }
        WARCRY_CD.put(p.getUniqueID(), now + 600); // 30 s cooldown
        p.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 160, 0, false, true));
        p.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 160, 0, false, true));
        p.heal(8.0F);
        int b = Stats.build(p);
        boolean tank = b == Builds.WARDEN || b == Builds.PALADIN || b == Builds.JUGGERNAUT || b == Builds.SENTINEL;
        if (tank) {
            AxisAlignedBB box = p.getEntityBoundingBox().grow(8.0);
            for (EntityPlayer ally : p.world.getEntitiesWithinAABB(EntityPlayer.class, box)) {
                if (ally != p && ally.isEntityAlive() && !ally.isSpectator()) {
                    ally.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 160, 0, false, true));
                }
            }
        }
        Fx.at(p.world, Fx.RING, Fx.HOLY, p.posX, p.posY + 0.1, p.posZ, 4.5);
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:entity.enderdragon.growl", 0.5F, 1.4F);
        p.sendStatusMessage(new TextComponentString("\u00a76War Cry! \u00a77(+Strength, +Resistance, +8 HP" + (tank ? ", Allies shielded" : "") + ")"), true);
    }

    // ------------------------------------------------------------------ Mythic Armor Set Detection & Ticks
    public static String mythicSet(EntityPlayer p) {
        String cls = null;
        for (EntityEquipmentSlot slot : new EntityEquipmentSlot[]{EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST,
                EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET}) {
            ItemStack s = p.getItemStackFromSlot(slot);
            if (s.isEmpty() || s.getItem().getRegistryName() == null) {
                return null;
            }
            ResourceLocation rl = s.getItem().getRegistryName();
            if (!UndyingArcana.MODID.equals(rl.getResourceDomain()) || !rl.getResourcePath().startsWith("mythic_")) {
                return null;
            }
            String rest = rl.getResourcePath().substring("mythic_".length());
            int u = rest.indexOf('_');
            if (u <= 0) {
                return null;
            }
            String c = rest.substring(0, u);
            if (cls == null) {
                cls = c;
            } else if (!cls.equals(c)) {
                return null;
            }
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
        // Mythic 4-piece passives
        String set = mythicSet(p);
        if ("ranger".equals(set)) {
            p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 60, 1, true, false));
        } else if ("mage".equals(set) && p.ticksExisted % 400 == 5) {
            p.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 440, 1, true, false));
        }
        // Ranger bow mobility: Speed I while holding a bow (if not already Speed II from Windrunner)
        ItemStack held = p.getHeldItemMainhand();
        if (held.getItem() instanceof ItemBow && !"ranger".equals(set)) {
            if (Stats.stats(p)[Builds.AGI] >= 10 || held.getItem() instanceof LegendBow) {
                p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 45, 0, true, false));
            }
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (!e.getEntityLiving().world.isRemote && e.getEntityLiving() instanceof EntityPlayer) {
            if ("ranger".equals(mythicSet((EntityPlayer) e.getEntityLiving()))) {
                e.setCanceled(true);
            }
        }
    }

    // ------------------------------------------------------------------ Combat Passives, Combos & Mythic Defense
    private static boolean thornsGuard;
    private static boolean procGuard;

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase target = e.getEntityLiving();
        if (target.world.isRemote || e.getAmount() <= 0) {
            return;
        }
        DamageSource ds = e.getSource();
        long now = target.world.getTotalWorldTime();

        // 1) Mythic Warrior defensive bonus (-20% dmg taken + 25% melee thorns reflect)
        if (target instanceof EntityPlayer) {
            EntityPlayer dp = (EntityPlayer) target;
            if ("warrior".equals(mythicSet(dp))) {
                e.setAmount(e.getAmount() * 0.80F);
                Entity att = ds.getTrueSource();
                if (!thornsGuard && att instanceof EntityLivingBase && att != dp
                        && !ds.isProjectile() && !ds.isMagicDamage() && !"thorns".equals(ds.getDamageType())) {
                    thornsGuard = true;
                    try {
                        att.attackEntityFrom(DamageSource.causeThornsDamage(dp), Math.max(1.0F, e.getAmount() * 0.25F));
                    } finally {
                        thornsGuard = false;
                    }
                }
            }
        }

        // 2) Attacker-side bonuses (player attacking a non-player mob)
        Entity src = ds.getTrueSource();
        if (!(src instanceof EntityPlayerMP) || target == src) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) src;
        float dmg = e.getAmount();
        boolean isProj = ds.isProjectile();
        boolean isMagic = ds.isMagicDamage() || ds.getDamageType().contains("magic") || ds.getDamageType().contains("wizardry");
        boolean isMelee = !isProj && !isMagic && "player".equals(ds.getDamageType());

        // Mythic offensive bonuses
        String set = mythicSet(p);
        if ("ranger".equals(set) && isProj) {
            dmg *= 1.25F;
        } else if ("mage".equals(set) && isMagic) {
            dmg *= 1.30F;
        }

        // Ranger Focus (+10% per consecutive projectile hit on same target within 4s, up to +60%)
        if (isProj) {
            FocusState f = FOCUS.computeIfAbsent(p.getUniqueID(), k -> new FocusState());
            if (f.targetId == target.getEntityId() && now - f.tick <= 80) {
                f.stacks = Math.min(6, f.stacks + 1);
            } else {
                f.targetId = target.getEntityId();
                f.stacks = 1;
            }
            f.tick = now;
            if (f.stacks > 1) {
                dmg *= 1.0F + 0.10F * (f.stacks - 1);
            }
        }

        // Legendary Weapon Passives (mainhand or offhand for bows/wands)
        String mainKey = legendKey(p.getHeldItemMainhand());
        String offKey = legendKey(p.getHeldItemOffhand());

        // Warrior 8 Legend Swords (melee hit)
        if (isMelee && mainKey != null) {
            dmg = applyLegendSword(p, target, mainKey, dmg, now);
        }
        // Off-Hand Spell-Blade Imbue: holding a Catalyst in off-hand imbues melee strikes with its attuned element!
        if (isMelee && !(target instanceof EntityPlayer) && Catalyst.kind(p.getHeldItemOffhand()) != Catalyst.NONE) {
            int offEl = Catalyst.attuned(p.getHeldItemOffhand(), p);
            if (offEl >= 0 && offEl < Magic.ELEMENT.length) {
                SkillStatus.applyElement(p, target, offEl, dmg);
                Fx.at(p.world, Fx.IMPACT, Magic.ELEMENT_FX[offEl], target.posX, target.posY + target.height * 0.6, target.posZ, 0.75);
            }
        }
        // Ranger 5 Legend Bows (projectile hit)
        if (isProj) {
            String bowKey = isLegendBow(mainKey) ? mainKey : isLegendBow(offKey) ? offKey : null;
            if (bowKey != null) {
                dmg = applyLegendBow(p, target, bowKey, dmg);
            }
        }
        // Mage 7 Legend Wands (magic/spell hit while held in either hand)
        if (isMagic) {
            String wandKey = isLegendWand(mainKey) ? mainKey : isLegendWand(offKey) ? offKey : null;
            if (wandKey != null) {
                dmg = applyLegendWand(p, target, wandKey, dmg);
            }
        }

        // Combat Combos (non-player targets only)
        if (!(target instanceof EntityPlayer)) {
            if (SkillShapes.checkMark(target, "za_air_", now, true)) {
                dmg *= 1.5F;
                Fx.at(p.world, Fx.IMPACT, Fx.WIND, target.posX, target.posY + target.height * 0.6, target.posZ, 1.0);
                p.sendStatusMessage(new TextComponentString("\u00a7bAirborne Combo! x1.5"), true);
            } else if (SkillShapes.checkMark(target, "za_stg_", now, true)) {
                dmg *= 1.3F;
                Fx.at(p.world, Fx.IMPACT, Fx.STEEL, target.posX, target.posY + target.height * 0.6, target.posZ, 0.9);
                p.sendStatusMessage(new TextComponentString("\u00a7eStagger Combo! x1.3"), true);
            }
            if (SkillShapes.checkMark(target, "za_hm_", now, false)) {
                dmg *= 1.2F;
            }
            LastHit prev = LAST_HIT.get(target.getEntityId());
            if (prev != null && !prev.player.equals(p.getUniqueID()) && now - prev.tick <= 100 && now - prev.teamCd >= 40) {
                prev.teamCd = now;
                dmg *= 1.2F;
                if (Stats.on(p.world)) {
                    Stats.addXp(p, 3);
                    if (p.getServer() != null) {
                        EntityPlayerMP ally = p.getServer().getPlayerList().getPlayerByUUID(prev.player);
                        if (ally != null && ally.world == p.world && ally.isEntityAlive()) {
                            Stats.addXp(ally, 3);
                        }
                    }
                }
                p.sendStatusMessage(new TextComponentString("\u00a7dTeam Combo! x1.2"), true);
            }
        }

        e.setAmount(dmg);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurtTrack(LivingHurtEvent e) {
        EntityLivingBase target = e.getEntityLiving();
        if (target.world.isRemote || e.getAmount() <= 0 || target instanceof EntityPlayer) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        if (src instanceof EntityPlayerMP && src != target) {
            long now = target.world.getTotalWorldTime();
            LastHit cur = LAST_HIT.get(target.getEntityId());
            if (cur == null) {
                LAST_HIT.put(target.getEntityId(), new LastHit(src.getUniqueID(), now));
            } else {
                cur.player = src.getUniqueID();
                cur.tick = now;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeathCleanup(LivingDeathEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead.world.isRemote) {
            return;
        }
        // Gravewarden on-kill heal
        Entity src = e.getSource().getTrueSource();
        if (src instanceof EntityPlayerMP && "gravewarden".equals(legendKey(((EntityPlayerMP) src).getHeldItemMainhand()))) {
            ((EntityPlayerMP) src).heal(2.0F);
        }
        LAST_HIT.remove(dead.getEntityId());
    }

    private static String legendKey(ItemStack s) {
        if (s.isEmpty() || s.getItem().getRegistryName() == null) {
            return null;
        }
        ResourceLocation rl = s.getItem().getRegistryName();
        if (!UndyingArcana.MODID.equals(rl.getResourceDomain())) {
            return null;
        }
        String p = rl.getResourcePath();
        return p.startsWith("legend_") ? p.substring("legend_".length()) : null;
    }

    private static boolean isLegendBow(String k) {
        return "windpiercer".equals(k) || "starfall".equals(k) || "thunderstring".equals(k) || "hydra".equals(k) || "venomstring".equals(k);
    }

    private static boolean isLegendWand(String k) {
        return "phoenix".equals(k) || "glacier".equals(k) || "stormlord".equals(k) || "lich".equals(k)
                || "gaia".equals(k) || "archon".equals(k) || "seraph".equals(k);
    }

    private static float applyLegendSword(EntityPlayerMP p, EntityLivingBase t, String k, float dmg, long now) {
        switch (k) {
            case "stormcaller":
                if (p.getRNG().nextFloat() < 0.25F) {
                    chainSpark(p, t, 4.0F, 2, 5.0);
                }
                break;
            case "earthbreaker":
                dmg *= 1.20F;
                if ((p.fallDistance > 0 && !p.onGround) || p.getRNG().nextFloat() < 0.25F) {
                    for (EntityLivingBase o : p.world.getEntitiesWithinAABB(EntityLivingBase.class, t.getEntityBoundingBox().grow(3.5))) {
                        if (o != p && o != t && SkillShapes.isTarget(o)) {
                            double dx = o.posX - t.posX, dz = o.posZ - t.posZ;
                            double d = Math.max(0.2, Math.sqrt(dx * dx + dz * dz));
                            o.motionX += dx / d * 0.45;
                            o.motionY = Math.max(o.motionY, 0.3);
                            o.motionZ += dz / d * 0.45;
                        }
                    }
                    Fx.at(p.world, Fx.RING, Fx.EARTH, t.posX, t.posY + 0.1, t.posZ, 3.2);
                }
                break;
            case "bloodthirst":
                p.heal(Math.min(6.0F, dmg * 0.15F));
                break;
            case "frostfang":
                if (t.isPotionActive(MobEffects.SLOWNESS)) {
                    dmg *= 1.15F;
                }
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
                break;
            case "aegis_edge": {
                Long cd = AEGIS_CD.get(p.getUniqueID());
                if (cd == null || now >= cd) {
                    AEGIS_CD.put(p.getUniqueID(), now + 120);
                    p.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 80, 0, true, false));
                }
                break;
            }
            case "dawnbreaker":
                t.setFire(4);
                if (t.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD) {
                    dmg *= 1.35F;
                }
                break;
            case "gravewarden":
                t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 80, 1));
                break;
            case "shadowfang": {
                Vec3d tLook = t.getLookVec();
                Vec3d fromBack = new Vec3d(t.posX - p.posX, 0, t.posZ - p.posZ).normalize();
                if (tLook.x * fromBack.x + tLook.z * fromBack.z > 0.35) {
                    dmg *= 1.35F;
                }
                p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 40, 0, true, false));
                break;
            }
            default:
                break;
        }
        return dmg;
    }

    private static float applyLegendBow(EntityPlayerMP p, EntityLivingBase t, String k, float dmg) {
        switch (k) {
            case "windpiercer":
                if (p.getDistanceSq(t) > 16 * 16) {
                    dmg *= 1.20F;
                }
                p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 40, 0, true, false));
                break;
            case "starfall":
                if (p.getRNG().nextFloat() < 0.30F) {
                    dmg += 4.0F;
                    Fx.at(p.world, Fx.IMPACT, Fx.ARCANE, t.posX, t.posY + t.height * 0.6, t.posZ, 1.0);
                }
                break;
            case "thunderstring":
                if (p.getRNG().nextFloat() < 0.25F) {
                    chainSpark(p, t, 4.0F, 2, 5.0);
                }
                break;
            case "hydra":
                if (!procGuard && p.getRNG().nextFloat() < 0.25F) {
                    procGuard = true;
                    try {
                        int n = 0;
                        for (EntityLivingBase o : p.world.getEntitiesWithinAABB(EntityLivingBase.class, t.getEntityBoundingBox().grow(3.5))) {
                            if (o != p && o != t && SkillShapes.isTarget(o)) {
                                o.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), Math.max(2.0F, dmg * 0.5F));
                                if (++n >= 2) {
                                    break;
                                }
                            }
                        }
                    } finally {
                        procGuard = false;
                    }
                }
                break;
            case "venomstring":
                if (t.isPotionActive(MobEffects.POISON)) {
                    dmg *= 1.15F;
                }
                t.addPotionEffect(new PotionEffect(MobEffects.POISON, 100, 1));
                break;
            default:
                break;
        }
        return dmg;
    }

    private static float applyLegendWand(EntityPlayerMP p, EntityLivingBase t, String k, float dmg) {
        dmg *= 1.20F;
        switch (k) {
            case "phoenix":
                t.setFire(4);
                break;
            case "glacier":
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
                break;
            case "stormlord":
                if (p.getRNG().nextFloat() < 0.20F) {
                    chainSpark(p, t, 3.0F, 2, 5.0);
                }
                break;
            case "lich":
                t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, 1));
                break;
            case "gaia":
                t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 0));
                break;
            case "archon":
                Power.addMana(p, 5.0F);
                break;
            case "seraph":
                p.heal(1.5F);
                break;
            default:
                break;
        }
        return dmg;
    }

    private static void chainSpark(EntityPlayerMP p, EntityLivingBase from, float dmg, int max, double r) {
        if (procGuard) {
            return;
        }
        procGuard = true;
        try {
            int hit = 0;
            for (EntityLivingBase o : p.world.getEntitiesWithinAABB(EntityLivingBase.class, from.getEntityBoundingBox().grow(r))) {
                if (o != p && o != from && SkillShapes.isTarget(o)) {
                    o.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), dmg);
                    Fx.send(p.world, Fx.LIGHTNING, Fx.LIGHTNING_E, from.posX, from.posY + from.height * 0.5, from.posZ,
                            o.posX, o.posY + o.height * 0.5, o.posZ, 0.7, 0, 10, -1);
                    if (++hit >= max) {
                        break;
                    }
                }
            }
        } finally {
            procGuard = false;
        }
    }

    // ------------------------------------------------------------------ Client Tooltips
    @SideOnly(Side.CLIENT)
    public static final class ClientTooltips {
        private static final Map<String, String> LEGEND_TIP = new HashMap<>();
        private static final Map<String, String> SIGIL_TIP = new HashMap<>();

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
            SIGIL_TIP.put("undying_king", "Use anywhere in the Overworld at night to summon the Undying King");
        }

        @SubscribeEvent
        public void onTooltip(ItemTooltipEvent e) {
            ItemStack s = e.getItemStack();
            if (s.isEmpty() || s.getItem().getRegistryName() == null) {
                return;
            }
            ResourceLocation rl = s.getItem().getRegistryName();
            if (!UndyingArcana.MODID.equals(rl.getResourceDomain())) {
                return;
            }
            String p = rl.getResourcePath();
            List<String> tip = e.getToolTip();
            if (p.startsWith("legend_")) {
                String info = LEGEND_TIP.get(p.substring("legend_".length()));
                if (info != null) {
                    tip.add("\u00a76Passive: \u00a7e" + info);
                }
            } else if (p.startsWith("blueprint_")) {
                tip.add("\u00a77Right-click a \u00a7eRelic Altar\u00a77 with");
                tip.add("\u00a7b8 Relic Shards \u00a77+ \u00a7b4 Diamonds \u00a77to forge.");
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
                tip.add("\u00a764pc Archon's Vestments: \u00a77+30% spell dmg, Absorption II/20s");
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
    }
}
