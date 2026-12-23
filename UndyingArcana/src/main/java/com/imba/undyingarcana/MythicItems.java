package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Ultimate Mythic Arsenal (v0.29.0):
 * - 6 Mythic Weapons (+ 6 Mythic Blueprints forged at Relic Altar)
 * - 4 Mythic Artifacts & Tools (Starforged 3x3 Pickaxe, Aegis of Eternity, Astral Waystone Mirror, Heart of the Cosmos)
 * - 2 New Mythic Armor Set Bonuses (Shadow Sovereign Assassin & Dawnforged Aegis Paladin)
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class MythicItems {
    public static final int MAX_COSMOS_HEARTS = 5;
    public static final String[] MYTHIC_WEAPON_KEYS = {
            "astral_blade", "worldbreaker", "soul_reaper",
            "celestial_bow", "void_staff", "nova_cannon"
    };
    public static final List<Item> MYTHIC_BLUEPRINTS = new ArrayList<Item>();

    public static Item MYTHIC_ASTRAL_BLADE;
    public static Item MYTHIC_WORLDBREAKER;
    public static Item MYTHIC_SOUL_REAPER;
    public static Item MYTHIC_CELESTIAL_BOW;
    public static Item MYTHIC_VOID_STAFF;
    public static Item MYTHIC_NOVA_CANNON;

    public static Item MYTHIC_PICKAXE;
    public static Item MYTHIC_AEGIS_TALISMAN;
    public static Item MYTHIC_RIFT_MIRROR;
    public static Item MYTHIC_HEART_STONE;

    private static Item.ToolMaterial MYTHIC_TOOL;
    private static final UUID COSMOS_HP_ID = UUID.fromString("7a2c8e91-31b4-4f6a-8c12-901234567890");
    private static final UUID PALADIN_HP_ID = UUID.fromString("7a2c8e91-31b4-4f6a-8c12-901234567891");
    private static final UUID PALADIN_KB_ID = UUID.fromString("7a2c8e91-31b4-4f6a-8c12-901234567892");

    private static final Map<UUID, Integer> ASTRAL_HIT_COUNT = new HashMap<UUID, Integer>();
    private static final Map<UUID, Long> PALADIN_AEGIS_CD = new HashMap<UUID, Long>();
    private static final Map<UUID, Long> PHANTOM_STRIKE_UNTIL = new HashMap<UUID, Long>();
    private static boolean breaking3x3 = false;
    private static boolean soulBoomGuard = false;

    private MythicItems() {
    }

    private static Item regMythicWeapon(List<Item> all, String key, Item weapon) {
        weapon.setRegistryName("undyingarcana", "mythic_" + key);
        weapon.setUnlocalizedName("undyingarcana.mythic_" + key);
        weapon.setCreativeTab(UndyingArcana.TAB);
        all.add(weapon);

        Item bp = new GlintItem();
        bp.setRegistryName("undyingarcana", "blueprint_mythic_" + key);
        bp.setUnlocalizedName("undyingarcana.blueprint_mythic_" + key);
        bp.setCreativeTab(UndyingArcana.TAB);
        bp.setMaxStackSize(1);
        MYTHIC_BLUEPRINTS.add(bp);
        all.add(bp);
        return weapon;
    }

    public static void register(List<Item> all) {
        MYTHIC_TOOL = EnumHelper.addToolMaterial("UA_MYTHIC", 4, 6000, 14.0f, 6.0f, 24);
        MYTHIC_ASTRAL_BLADE = regMythicWeapon(all, "astral_blade", new LegendSword(MYTHIC_TOOL, 14.0, -2.0));
        MYTHIC_WORLDBREAKER = regMythicWeapon(all, "worldbreaker", new LegendSword(MYTHIC_TOOL, 17.0, -3.0));
        MYTHIC_SOUL_REAPER = regMythicWeapon(all, "soul_reaper", new LegendSword(MYTHIC_TOOL, 15.0, -2.6));
        MYTHIC_CELESTIAL_BOW = regMythicWeapon(all, "celestial_bow", new LegendBow());
        MYTHIC_VOID_STAFF = regMythicWeapon(all, "void_staff", new LegendSword(MYTHIC_TOOL, 8.0, -2.4));
        MYTHIC_NOVA_CANNON = regMythicWeapon(all, "nova_cannon", new ItemGun("cannon", "mythic_nova_cannon"));

        MYTHIC_PICKAXE = new ItemMythicPickaxe(MYTHIC_TOOL);
        MYTHIC_PICKAXE.setRegistryName("undyingarcana", "mythic_pickaxe");
        MYTHIC_PICKAXE.setUnlocalizedName("undyingarcana.mythic_pickaxe");
        MYTHIC_PICKAXE.setCreativeTab(UndyingArcana.TAB);
        all.add(MYTHIC_PICKAXE);

        MYTHIC_AEGIS_TALISMAN = new ItemAegisTalisman();
        MYTHIC_AEGIS_TALISMAN.setRegistryName("undyingarcana", "mythic_aegis_talisman");
        MYTHIC_AEGIS_TALISMAN.setUnlocalizedName("undyingarcana.mythic_aegis_talisman");
        MYTHIC_AEGIS_TALISMAN.setCreativeTab(UndyingArcana.TAB);
        all.add(MYTHIC_AEGIS_TALISMAN);

        MYTHIC_RIFT_MIRROR = new ItemRiftMirror();
        MYTHIC_RIFT_MIRROR.setRegistryName("undyingarcana", "mythic_rift_mirror");
        MYTHIC_RIFT_MIRROR.setUnlocalizedName("undyingarcana.mythic_rift_mirror");
        MYTHIC_RIFT_MIRROR.setCreativeTab(UndyingArcana.TAB);
        all.add(MYTHIC_RIFT_MIRROR);

        MYTHIC_HEART_STONE = new ItemCosmosHeart();
        MYTHIC_HEART_STONE.setRegistryName("undyingarcana", "mythic_heart_stone");
        MYTHIC_HEART_STONE.setUnlocalizedName("undyingarcana.mythic_heart_stone");
        MYTHIC_HEART_STONE.setCreativeTab(UndyingArcana.TAB);
        all.add(MYTHIC_HEART_STONE);
    }

    public static ItemStack randomMythicBlueprint(java.util.Random r) {
        if (MYTHIC_BLUEPRINTS.isEmpty()) return ItemStack.EMPTY;
        return new ItemStack(MYTHIC_BLUEPRINTS.get(r.nextInt(MYTHIC_BLUEPRINTS.size())));
    }

    public static int cosmosHearts(EntityPlayer p) {
        if (p == null) return 0;
        return Math.max(0, Math.min(MAX_COSMOS_HEARTS, Stats.data(p).getInteger("ua_cosmos_hearts")));
    }

    public static int bonusManaFromHearts(EntityPlayer p) {
        return cosmosHearts(p) * 20;
    }

    public static boolean holdingVoidStaff(EntityPlayer p) {
        if (p == null) return false;
        return p.getHeldItemMainhand().getItem() == MYTHIC_VOID_STAFF
                || p.getHeldItemOffhand().getItem() == MYTHIC_VOID_STAFF;
    }

    public static String mythicWeaponKey(ItemStack s) {
        if (s == null || s.isEmpty() || s.getItem().getRegistryName() == null) return null;
        ResourceLocation rl = s.getItem().getRegistryName();
        if (!"undyingarcana".equals(rl.getResourceDomain())) return null;
        String path = rl.getResourcePath();
        if (!path.startsWith("mythic_")) return null;
        String k = path.substring("mythic_".length());
        for (String wk : MYTHIC_WEAPON_KEYS) {
            if (wk.equals(k)) return k;
        }
        return null;
    }

    public static void markPhantomStrike(EntityPlayer p) {
        if (p != null && p.world != null) {
            PHANTOM_STRIKE_UNTIL.put(p.getUniqueID(), p.world.getTotalWorldTime() + 80L);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID u = e.player.getUniqueID();
        ASTRAL_HIT_COUNT.remove(u);
        PALADIN_AEGIS_CD.remove(u);
        PHANTOM_STRIKE_UNTIL.remove(u);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || !(p instanceof EntityPlayerMP)) {
            return;
        }
        if (p.ticksExisted % 40 != 9) {
            return;
        }
        if (!Stats.on(p.world)) {
            Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), COSMOS_HP_ID, "UA Cosmos Hearts", 0.0, 0);
            Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), PALADIN_HP_ID, "UA Paladin Set", 0.0, 0);
            Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE), PALADIN_KB_ID, "UA Paladin KB", 0.0, 0);
            return;
        }
        int hearts = cosmosHearts(p);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), COSMOS_HP_ID, "UA Cosmos Hearts", hearts * 2.0, 0);

        String set = PackSystems.mythicSet(p);
        boolean paladin = "paladin".equals(set);
        boolean assassin = "assassin".equals(set);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), PALADIN_HP_ID, "UA Paladin Set", paladin ? 10.0 : 0.0, 0);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE), PALADIN_KB_ID, "UA Paladin KB", paladin ? 1.0 : 0.0, 0);

        if (paladin) {
            Relics.keep(p, MobEffects.FIRE_RESISTANCE, 0);
            if (p.ticksExisted % 80 == 9) {
                for (EntityPlayer ally : p.world.getEntitiesWithinAABB(EntityPlayer.class, p.getEntityBoundingBox().grow(10.0))) {
                    if (ally != p && !Clans.friendly(p, ally)) continue;
                    if (ally.getHealth() < ally.getMaxHealth()) {
                        ally.heal(1.5f);
                    }
                }
            }
        }
        if (assassin) {
            Relics.keep(p, MobEffects.SPEED, 1);
            if (p.isSneaking()) {
                Relics.keep(p, MobEffects.INVISIBILITY, 0);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase target = e.getEntityLiving();
        if (target == null || target.world.isRemote || !Stats.on(target.world) || e.getAmount() <= 0.0f) {
            return;
        }
        long now = target.world.getTotalWorldTime();
        DamageSource ds = e.getSource();

        // Defensive Mythic Set checks: Shadow Sovereign dodge + Dawnforged Aegis last-stand shield
        if (target instanceof EntityPlayer && !ds.canHarmInCreative()) {
            EntityPlayer victim = (EntityPlayer) target;
            String vset = PackSystems.mythicSet(victim);
            if ("assassin".equals(vset) && victim.getRNG().nextFloat() < 0.15f) {
                e.setCanceled(true);
                victim.addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, 60, 0, true, false));
                markPhantomStrike(victim);
                Fx.at(victim.world, Fx.v(Fx.FLASH, 1), Fx.SHADOW, victim.posX, victim.posY + 1.0, victim.posZ, 1.2);
                Fx.sound(victim, "minecraft:entity.endermen.teleport", 0.6f, 1.55f);
                return;
            }
            if ("paladin".equals(vset)) {
                float after = victim.getHealth() - e.getAmount();
                if (after > 0.0f && after <= victim.getMaxHealth() * 0.25f) {
                    Long ready = PALADIN_AEGIS_CD.get(victim.getUniqueID());
                    if (ready == null || now >= ready) {
                        PALADIN_AEGIS_CD.put(victim.getUniqueID(), now + 1200L);
                        victim.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 160, 3, true, false));
                        victim.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 120, 1, true, false));
                        Fx.at(victim.world, Fx.v(6, 3), Fx.HOLY, victim.posX, victim.posY + 0.5, victim.posZ, 2.2);
                        Fx.sound(victim, ModSounds.id("wayshrine_bless"), 1.0f, 1.25f);
                        for (EntityLivingBase mob : victim.world.getEntitiesWithinAABB(EntityLivingBase.class, victim.getEntityBoundingBox().grow(6.0))) {
                            if (mob == victim || !SkillShapes.isTarget(mob)) continue;
                            double dx = mob.posX - victim.posX;
                            double dz = mob.posZ - victim.posZ;
                            double d = Math.max(0.2, Math.sqrt(dx * dx + dz * dz));
                            mob.motionX += dx / d * 1.1;
                            mob.motionY = Math.max(mob.motionY, 0.4);
                            mob.motionZ += dz / d * 1.1;
                            mob.velocityChanged = true;
                        }
                        victim.sendStatusMessage(new TextComponentString("\u00a76\u2726 Dawnforged Aegis Activated!"), true);
                    }
                }
            }
        }

        // Offensive Mythic Weapon & Assassin Set hooks
        Entity src = ds.getTrueSource();
        if (!(src instanceof EntityPlayerMP) || src == target) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) src;
        float dmg = e.getAmount();
        boolean isProj = ds.isProjectile();
        boolean isMagic = Pierce.isMagic(ds);
        boolean isMelee = !isProj && !isMagic && "player".equals(ds.getDamageType());

        // Shadow Sovereign (Assassin 4pc): +18% Crit & +35% Phantom Strike from stealth/dodge
        if ("assassin".equals(PackSystems.mythicSet(p))) {
            Long until = PHANTOM_STRIKE_UNTIL.get(p.getUniqueID());
            if (p.isInvisible() || (until != null && now <= until)) {
                dmg *= 1.35f;
                PHANTOM_STRIKE_UNTIL.remove(p.getUniqueID());
                Fx.at(p.world, Fx.v(Fx.SLASH, 0), Fx.SHADOW, target.posX, target.posY + target.height * 0.6, target.posZ, 1.4);
            }
            if (p.getRNG().nextFloat() < 0.18f) {
                dmg *= 1.45f;
                Fx.at(p.world, Fx.v(Fx.FLASH, 1), Fx.ARCANE, target.posX, target.posY + target.height * 0.7, target.posZ, 0.9);
            }
        }

        String mk = mythicWeaponKey(p.getHeldItemMainhand());
        String offMk = mythicWeaponKey(p.getHeldItemOffhand());

        if (isMelee && mk != null) {
            switch (mk) {
                case "astral_blade": {
                    if (p.getRNG().nextFloat() < 0.15f) {
                        dmg *= 1.55f;
                    }
                    int cnt = ASTRAL_HIT_COUNT.getOrDefault(p.getUniqueID(), 0) + 1;
                    if (cnt >= 3) {
                        ASTRAL_HIT_COUNT.put(p.getUniqueID(), 0);
                        Fx.sendFar(p.world, Fx.BEAM, Fx.ARCANE, target.posX, target.posY + 12.0, target.posZ,
                                target.posX, target.posY + 0.4, target.posZ, 1.1, 0.0, 10, -1, 56.0);
                        Fx.at(p.world, 2, Fx.HOLY, target.posX, target.posY + 0.3, target.posZ, 3.8);
                        Fx.sound(p, ModSounds.id("meteor_impact"), 0.7f, 1.35f);
                        float burst = Math.max(4.0f, dmg * 0.45f);
                        for (EntityLivingBase o : p.world.getEntitiesWithinAABB(EntityLivingBase.class, target.getEntityBoundingBox().grow(3.8))) {
                            if (o == p || !SkillShapes.isTarget(o)) continue;
                            o.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), burst);
                        }
                    } else {
                        ASTRAL_HIT_COUNT.put(p.getUniqueID(), cnt);
                    }
                    break;
                }
                case "worldbreaker": {
                    float pctDmg = Math.min(24.0f, target.getMaxHealth() * 0.06f);
                    dmg += pctDmg;
                    if ((p.fallDistance > 0.0f && !p.onGround) || p.getRNG().nextFloat() < 0.35f) {
                        Fx.sendFar(p.world, Fx.v(Fx.PILLAR, 1), Fx.FIRE, target.posX, target.posY, target.posZ, 0.0, 1.0, 0.0, 3.5, 1.3, 12, -1, 48.0);
                        Fx.sound(p, ModSounds.id("blunt_slam"), 0.85f, 0.8f);
                        for (EntityLivingBase o : p.world.getEntitiesWithinAABB(EntityLivingBase.class, target.getEntityBoundingBox().grow(4.5))) {
                            if (o == p || o == target || !SkillShapes.isTarget(o)) continue;
                            o.motionY = Math.max(o.motionY, 0.42);
                            o.velocityChanged = true;
                            o.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 2));
                            o.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), dmg * 0.35f);
                        }
                    }
                    break;
                }
                case "soul_reaper": {
                    p.heal(Math.min(8.0f, dmg * 0.18f));
                    target.addPotionEffect(new PotionEffect(MobEffects.WITHER, 80, 2));
                    break;
                }
                default:
                    break;
            }
        }

        if (isProj && ("celestial_bow".equals(mk) || "celestial_bow".equals(offMk))) {
            // 3 Starlight Bolts descend onto target & nearby foes
            Fx.sendFar(p.world, Fx.BEAM, Fx.HOLY, target.posX, target.posY + 14.0, target.posZ,
                    target.posX, target.posY + 0.5, target.posZ, 0.9, 0.0, 9, -1, 64.0);
            Fx.sound(p, ModSounds.id("obelisk_chime"), 0.65f, 1.45f);
            List<EntityLivingBase> foes = p.world.getEntitiesWithinAABB(EntityLivingBase.class, target.getEntityBoundingBox().grow(4.5));
            foes.removeIf(x -> x == p || !SkillShapes.isTarget(x));
            int bolts = 0;
            for (EntityLivingBase o : foes) {
                if (bolts >= 3) break;
                Fx.sendFar(p.world, Fx.BEAM, Fx.ARCANE, o.posX, o.posY + 11.0, o.posZ, o.posX, o.posY + 0.5, o.posZ, 0.7, 0.0, 8, -1, 56.0);
                o.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), Math.max(4.0f, dmg * 0.35f));
                bolts++;
            }
        }

        if (isMagic && !soulBoomGuard && ("void_staff".equals(mk) || "void_staff".equals(offMk))) {
            dmg *= 1.35f;
            Power.addMana(p, 8.0f);
            soulBoomGuard = true;
            try {
                Fx.at(p.world, 2, Fx.ARCANE, target.posX, target.posY + target.height * 0.5, target.posZ, 3.2);
                for (EntityLivingBase o : p.world.getEntitiesWithinAABB(EntityLivingBase.class, target.getEntityBoundingBox().grow(3.8))) {
                    if (o == p || o == target || !SkillShapes.isTarget(o)) continue;
                    o.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), Math.max(3.0f, dmg * 0.25f));
                }
            } finally {
                soulBoomGuard = false;
            }
        }

        e.setAmount(dmg);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead == null || dead.world.isRemote || soulBoomGuard) return;
        Entity src = e.getSource() != null ? e.getSource().getTrueSource() : null;
        if (src instanceof EntityPlayerMP && "soul_reaper".equals(mythicWeaponKey(((EntityPlayerMP) src).getHeldItemMainhand()))) {
            EntityPlayerMP p = (EntityPlayerMP) src;
            p.heal(3.0f);
            float boom = Math.min(35.0f, 12.0f + dead.getMaxHealth() * 0.20f);
            Fx.sendFar(dead.world, 2, Fx.BLOOD, dead.posX, dead.posY + 0.6, dead.posZ, 0.0, 0.0, 0.0, 4.5, 0.0, 12, -1, 48.0);
            Fx.sound(dead.world, dead.posX, dead.posY, dead.posZ, ModSounds.id("rift_pulse"), 0.85f, 0.85f);
            soulBoomGuard = true;
            try {
                for (EntityLivingBase o : dead.world.getEntitiesWithinAABB(EntityLivingBase.class, dead.getEntityBoundingBox().grow(4.5))) {
                    if (o == p || o == dead || !SkillShapes.isTarget(o)) continue;
                    o.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), boom);
                }
            } finally {
                soulBoomGuard = false;
            }
        }
    }

    @SubscribeEvent
    public static void onArrowLoose(ArrowLooseEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p == null || p.world.isRemote || p.capabilities.isCreativeMode) return;
        if (e.getBow().getItem() == MYTHIC_CELESTIAL_BOW && p.getRNG().nextFloat() < 0.40f) {
            ItemStack a = new ItemStack(Items.ARROW);
            if (!p.inventory.addItemStackToInventory(a)) {
                p.dropItem(a, false);
            }
        }
    }

    @SubscribeEvent
    public static void onHarvestDrops(BlockEvent.HarvestDropsEvent e) {
        EntityPlayer p = e.getHarvester();
        if (p == null || e.getWorld().isRemote || e.isSilkTouching()) return;
        if (p.getHeldItemMainhand().getItem() != MYTHIC_PICKAXE) return;
        List<ItemStack> drops = e.getDrops();
        for (int i = 0; i < drops.size(); ++i) {
            ItemStack orig = drops.get(i);
            ItemStack smelted = FurnaceRecipes.instance().getSmeltingResult(orig);
            if (!smelted.isEmpty()) {
                ItemStack copy = smelted.copy();
                copy.setCount(Math.max(1, orig.getCount() * smelted.getCount()));
                drops.set(i, copy);
            }
        }
    }

    // =========================================================================
    // 1. STARFORGED WORLD-BREAKER PICKAXE (3x3 Tunnel Mining + Auto-Smelt)
    // =========================================================================
    public static final class ItemMythicPickaxe extends ItemPickaxe {
        public ItemMythicPickaxe(ToolMaterial mat) {
            super(mat);
        }

        @Override
        public EnumRarity getRarity(ItemStack stack) {
            return EnumRarity.EPIC;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean hasEffect(ItemStack stack) {
            return true;
        }

        @Override
        public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
            return repair.getItem() == ModItems.RELIC_SHARD || super.getIsRepairable(toRepair, repair);
        }

        @Override
        public boolean onBlockDestroyed(ItemStack stack, World w, IBlockState state, BlockPos pos, EntityLivingBase entity) {
            boolean res = super.onBlockDestroyed(stack, w, state, pos, entity);
            if (!w.isRemote && !breaking3x3 && entity instanceof EntityPlayerMP && !entity.isSneaking()) {
                EntityPlayerMP p = (EntityPlayerMP) entity;
                RayTraceResult rtr = rayTrace(w, p, false);
                EnumFacing face = (rtr != null && rtr.sideHit != null) ? rtr.sideHit : EnumFacing.NORTH;
                breaking3x3 = true;
                try {
                    for (int a = -1; a <= 1; ++a) {
                        for (int b = -1; b <= 1; ++b) {
                            if (a == 0 && b == 0) continue;
                            BlockPos np;
                            if (face == EnumFacing.UP || face == EnumFacing.DOWN) {
                                np = pos.add(a, 0, b);
                            } else if (face == EnumFacing.NORTH || face == EnumFacing.SOUTH) {
                                np = pos.add(a, b, 0);
                            } else {
                                np = pos.add(0, b, a);
                            }
                            IBlockState ns = w.getBlockState(np);
                            Block blk = ns.getBlock();
                            float hard = ns.getBlockHardness(w, np);
                            if (hard < 0.0f || hard > 55.0f || w.isAirBlock(np)) continue;
                            if (blk.canHarvestBlock(w, np, p)) {
                                p.interactionManager.tryHarvestBlock(np);
                            }
                        }
                    }
                } finally {
                    breaking3x3 = false;
                }
            }
            return res;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, @Nullable World w, List<String> tip, ITooltipFlag flag) {
            tip.add("\u00a76\u2726 Mythic Tool \u00a77(Durability 6,000)");
            tip.add("\u00a7b3x3 Area Mining \u00a77(hold Shift for 1x1 precision)");
            tip.add("\u00a7eAuto-Smelts \u00a77ores & stone directly on harvest.");
        }
    }

    // =========================================================================
    // 2. AEGIS OF ETERNITY (Active Invulnerability Dome Artifact, 45s CD)
    // =========================================================================
    public static final class ItemAegisTalisman extends Item {
        public ItemAegisTalisman() {
            this.setMaxStackSize(1);
        }

        @Override
        public EnumRarity getRarity(ItemStack s) {
            return EnumRarity.EPIC;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean hasEffect(ItemStack s) {
            return true;
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack st = p.getHeldItem(hand);
            if (!w.isRemote) {
                long now = w.getTotalWorldTime();
                long ready = Stats.data(p).getLong("ua_aegis_cd");
                if (now < ready && !p.capabilities.isCreativeMode) {
                    long sec = (ready - now + 19L) / 20L;
                    p.sendStatusMessage(new TextComponentString("\u00a77Aegis of Eternity ready in \u00a7e" + sec + "s"), true);
                    return new ActionResult<ItemStack>(EnumActionResult.FAIL, st);
                }
                Stats.data(p).setLong("ua_aegis_cd", now + 900L); // 45s CD
                p.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 80, 3, true, false));
                p.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 200, 3, true, false));
                for (PotionEffect pe : new ArrayList<PotionEffect>(p.getActivePotionEffects())) {
                    if (pe.getPotion().isBadEffect()) {
                        p.removePotionEffect(pe.getPotion());
                    }
                }
                p.extinguish();
                for (EntityLivingBase mob : w.getEntitiesWithinAABB(EntityLivingBase.class, p.getEntityBoundingBox().grow(7.0))) {
                    if (mob == p || !SkillShapes.isTarget(mob)) continue;
                    double dx = mob.posX - p.posX;
                    double dz = mob.posZ - p.posZ;
                    double d = Math.max(0.2, Math.sqrt(dx * dx + dz * dz));
                    mob.motionX += dx / d * 1.4;
                    mob.motionY = Math.max(mob.motionY, 0.5);
                    mob.motionZ += dz / d * 1.4;
                    mob.velocityChanged = true;
                    mob.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 80, 2));
                }
                Fx.sendFar(w, Fx.v(Fx.PILLAR, 1), Fx.HOLY, p.posX, p.posY, p.posZ, 0.0, 1.0, 0.0, 5.5, 1.8, 20, -1, 56.0);
                Fx.sound(p, ModSounds.id("wayshrine_bless"), 1.0f, 1.2f);
                p.sendStatusMessage(new TextComponentString("\u00a76\u2726 Aegis of Eternity! \u00a7e4s Invulnerability Dome & Cleanse"), true);
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, st);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, @Nullable World w, List<String> tip, ITooltipFlag flag) {
            tip.add("\u00a76\u2726 Mythic Artifact \u00a77(45s Cooldown)");
            tip.add("\u00a7eRight-Click: \u00a7f4s Resistance IV + Absorption IV + Cleanse");
            tip.add("\u00a77Knocks back & slows all enemies within 7 blocks.");
        }
    }

    // =========================================================================
    // 3. ASTRAL WAYSTONE MIRROR (Reusable Anchor Teleport, 30s CD)
    // =========================================================================
    public static final class ItemRiftMirror extends Item {
        public ItemRiftMirror() {
            this.setMaxStackSize(1);
        }

        @Override
        public EnumRarity getRarity(ItemStack s) {
            return EnumRarity.EPIC;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean hasEffect(ItemStack s) {
            return true;
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack st = p.getHeldItem(hand);
            if (!w.isRemote) {
                if (p.dimension == GateDimension.ID || StoryRoom.is(w)) {
                    p.sendStatusMessage(new TextComponentString("\u00a7cCannot anchor or warp here."), true);
                    return new ActionResult<ItemStack>(EnumActionResult.FAIL, st);
                }
                NBTTagCompound tag = st.hasTagCompound() ? st.getTagCompound() : new NBTTagCompound();
                if (p.isSneaking() || !tag.getBoolean("ua_bound")) {
                    tag.setBoolean("ua_bound", true);
                    tag.setInteger("ua_dim", p.dimension);
                    tag.setDouble("ua_x", p.posX);
                    tag.setDouble("ua_y", p.posY);
                    tag.setDouble("ua_z", p.posZ);
                    st.setTagCompound(tag);
                    Fx.at(w, Fx.v(6, 3), Fx.ARCANE, p.posX, p.posY + 0.5, p.posZ, 1.4);
                    Fx.sound(p, ModSounds.id("obelisk_chime"), 0.9f, 1.3f);
                    p.sendStatusMessage(new TextComponentString("\u00a7b\u2726 Waystone Anchored at \u00a7f"
                            + (int) p.posX + ", " + (int) p.posY + ", " + (int) p.posZ + " \u00a77(Dim " + p.dimension + ")"), true);
                    return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, st);
                }
                int dim = tag.getInteger("ua_dim");
                if (dim != p.dimension) {
                    p.sendStatusMessage(new TextComponentString("\u00a7cAnchor is in Dimension " + dim + " — return to that dimension first."), true);
                    return new ActionResult<ItemStack>(EnumActionResult.FAIL, st);
                }
                long now = w.getTotalWorldTime();
                long ready = Stats.data(p).getLong("ua_mirror_cd");
                if (now < ready && !p.capabilities.isCreativeMode) {
                    long sec = (ready - now + 19L) / 20L;
                    p.sendStatusMessage(new TextComponentString("\u00a77Astral Mirror ready in \u00a7e" + sec + "s"), true);
                    return new ActionResult<ItemStack>(EnumActionResult.FAIL, st);
                }
                Stats.data(p).setLong("ua_mirror_cd", now + 600L); // 30s CD
                double tx = tag.getDouble("ua_x");
                double ty = tag.getDouble("ua_y");
                double tz = tag.getDouble("ua_z");
                Fx.at(w, Fx.v(3, 2), Fx.ARCANE, p.posX, p.posY + 1.0, p.posZ, 1.6);
                p.setPositionAndUpdate(tx, ty + 0.2, tz);
                p.fallDistance = 0.0f;
                Fx.at(w, Fx.v(6, 3), Fx.HOLY, tx, ty + 0.5, tz, 1.6);
                Fx.sound(p, "minecraft:entity.endermen.teleport", 1.0f, 0.9f);
                p.sendStatusMessage(new TextComponentString("\u00a7d\u2726 Warped to Waystone Anchor!"), true);
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, st);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, @Nullable World w, List<String> tip, ITooltipFlag flag) {
            tip.add("\u00a7d\u2726 Mythic Artifact \u00a77(Reusable · 30s Cooldown)");
            if (s.hasTagCompound() && s.getTagCompound().getBoolean("ua_bound")) {
                NBTTagCompound t = s.getTagCompound();
                tip.add("\u00a7bAnchored: \u00a7f" + (int) t.getDouble("ua_x") + ", " + (int) t.getDouble("ua_y")
                        + ", " + (int) t.getDouble("ua_z") + " \u00a78(Dim " + t.getInteger("ua_dim") + ")");
            } else {
                tip.add("\u00a77Unbound — Shift + Right-Click to set anchor.");
            }
            tip.add("\u00a7eRight-Click: \u00a77Warp instantly to anchor.");
            tip.add("\u00a7eShift + Right-Click: \u00a77Rebind anchor to current spot.");
        }
    }

    // =========================================================================
    // 4. HEART OF THE COSMOS (Permanent +2 Max HP & +20 Max Mana, max 5x)
    // =========================================================================
    public static final class ItemCosmosHeart extends Item {
        public ItemCosmosHeart() {
            this.setMaxStackSize(8);
        }

        @Override
        public EnumRarity getRarity(ItemStack s) {
            return EnumRarity.EPIC;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean hasEffect(ItemStack s) {
            return true;
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack st = p.getHeldItem(hand);
            if (!w.isRemote) {
                int used = cosmosHearts(p);
                if (used >= MAX_COSMOS_HEARTS) {
                    p.sendStatusMessage(new TextComponentString("\u00a76You have already absorbed all " + MAX_COSMOS_HEARTS + " Hearts of the Cosmos!"), true);
                    return new ActionResult<ItemStack>(EnumActionResult.FAIL, st);
                }
                int next = used + 1;
                Stats.data(p).setInteger("ua_cosmos_hearts", next);
                Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), COSMOS_HP_ID, "UA Cosmos Hearts", next * 2.0, 0);
                p.heal(4.0f);
                if (!p.capabilities.isCreativeMode) {
                    st.shrink(1);
                }
                Fx.sendFar(w, Fx.v(Fx.PILLAR, 1), Fx.ARCANE, p.posX, p.posY, p.posZ, 0.0, 1.0, 0.0, 2.8, 1.8, 18, -1, 48.0);
                Fx.sound(p, ModSounds.id("level_up"), 1.0f, 1.3f);
                p.sendMessage(new TextComponentString("\u00a7d\u2726 Heart of the Cosmos Absorbed! \u00a7e+2 Permanent Max HP & +20 Max Mana \u00a77("
                        + next + "/" + MAX_COSMOS_HEARTS + ")"));
                if (p instanceof EntityPlayerMP) {
                    Power.sync((EntityPlayerMP) p, true);
                }
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, st);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, @Nullable World w, List<String> tip, ITooltipFlag flag) {
            tip.add("\u00a7d\u2726 Mythic Permanent Upgrade \u00a77(Max 5 per player)");
            tip.add("\u00a7eRight-Click: \u00a7fPermanently grants \u00a7a+2 Max HP \u00a7f& \u00a7b+20 Max Mana");
            tip.add("\u00a78Total max bonus: +10 Max HP & +100 Max Mana.");
        }
    }
}
