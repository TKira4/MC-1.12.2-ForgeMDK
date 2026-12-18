package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * 12 Custom Undying Arcana Enchantments registered natively with Forge:
 * appear in Enchanting Tables, Anvil books, Boss drops, Pantheon rewards & Traveling Arcane Merchant!
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class ArcaneEnchants {
    public static Enchantment SOULBOUND;
    public static Enchantment VAMPIRIC;
    public static Enchantment GIANT_SLAYER;
    public static Enchantment ARCANE_CONDUIT;
    public static Enchantment EXECUTIONER;
    public static Enchantment FROSTBITE;
    public static Enchantment THUNDERSTRIKE;
    public static Enchantment AEGIS_WARD;
    public static Enchantment VITALITY;
    public static Enchantment FEATHERSTRIDE;
    public static Enchantment SWIFT_DRAW;
    public static Enchantment SOUL_HARVESTER;

    public static final List<Enchantment> ALL = new ArrayList<Enchantment>();
    private static final Map<UUID, List<ItemStack>> KEPT_SOULBOUND = new HashMap<UUID, List<ItemStack>>();
    private static final UUID VITALITY_HP_ID = UUID.fromString("3b9f1102-8c4a-4e21-9b34-112233445566");
    private static final UUID FEATHER_SPD_ID = UUID.fromString("3b9f1102-8c4a-4e21-9b34-112233445567");
    private static boolean chainGuard = false;

    private ArcaneEnchants() {
    }

    private static Enchantment make(String id, Enchantment.Rarity rarity, EnumEnchantmentType type, int maxLv, EntityEquipmentSlot... slots) {
        UAEnchant e = new UAEnchant(id, rarity, type, maxLv, slots);
        ALL.add(e);
        return e;
    }

    @SubscribeEvent
    public static void registerEnchantments(RegistryEvent.Register<Enchantment> ev) {
        EntityEquipmentSlot[] allSlots = EntityEquipmentSlot.values();
        EntityEquipmentSlot[] armorSlots = {EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET};

        SOULBOUND      = make("soulbound",      Enchantment.Rarity.VERY_RARE, EnumEnchantmentType.ALL,         1, allSlots);
        VAMPIRIC       = make("vampiric",       Enchantment.Rarity.RARE,      EnumEnchantmentType.WEAPON,      3, EntityEquipmentSlot.MAINHAND);
        GIANT_SLAYER   = make("giant_slayer",   Enchantment.Rarity.RARE,      EnumEnchantmentType.WEAPON,      3, EntityEquipmentSlot.MAINHAND);
        ARCANE_CONDUIT = make("arcane_conduit", Enchantment.Rarity.UNCOMMON,  EnumEnchantmentType.WEAPON,      3, EntityEquipmentSlot.MAINHAND);
        EXECUTIONER    = make("executioner",    Enchantment.Rarity.RARE,      EnumEnchantmentType.WEAPON,      3, EntityEquipmentSlot.MAINHAND);
        FROSTBITE      = make("frostbite",      Enchantment.Rarity.UNCOMMON,  EnumEnchantmentType.WEAPON,      2, EntityEquipmentSlot.MAINHAND);
        THUNDERSTRIKE  = make("thunderstrike",  Enchantment.Rarity.RARE,      EnumEnchantmentType.WEAPON,      2, EntityEquipmentSlot.MAINHAND);
        AEGIS_WARD     = make("aegis_ward",     Enchantment.Rarity.RARE,      EnumEnchantmentType.ARMOR,       3, armorSlots);
        VITALITY       = make("vitality",       Enchantment.Rarity.UNCOMMON,  EnumEnchantmentType.ARMOR_CHEST, 3, EntityEquipmentSlot.CHEST);
        FEATHERSTRIDE  = make("featherstride",  Enchantment.Rarity.UNCOMMON,  EnumEnchantmentType.ARMOR_FEET,  2, EntityEquipmentSlot.FEET);
        SWIFT_DRAW     = make("swift_draw",     Enchantment.Rarity.UNCOMMON,  EnumEnchantmentType.BOW,         3, EntityEquipmentSlot.MAINHAND);
        SOUL_HARVESTER = make("soul_harvester", Enchantment.Rarity.RARE,      EnumEnchantmentType.WEAPON,      3, EntityEquipmentSlot.MAINHAND);

        for (Enchantment e : ALL) {
            ev.getRegistry().register(e);
        }
    }

    public static ItemStack randomBook(Random r) {
        if (ALL.isEmpty()) return new ItemStack(Items.BOOK);
        int idx = r.nextInt(ALL.size());
        Enchantment e = ALL.get(idx);
        int lv = 1 + r.nextInt(Math.max(1, e.getMaxLevel()));
        return ItemEnchantedBook.getEnchantedItemStack(new EnchantmentData(e, lv));
    }

    public static ItemStack bookOf(int idx, int lv) {
        if (ALL.isEmpty()) return new ItemStack(Items.BOOK);
        Enchantment e = ALL.get(Math.floorMod(idx, ALL.size()));
        int clamped = Math.max(1, Math.min(e.getMaxLevel(), lv));
        return ItemEnchantedBook.getEnchantedItemStack(new EnchantmentData(e, clamped));
    }

    public static float coinMult(EntityPlayer p) {
        if (p == null || SOUL_HARVESTER == null) return 1.0f;
        int lv = EnchantmentHelper.getEnchantmentLevel(SOUL_HARVESTER, p.getHeldItemMainhand());
        return 1.0f + 0.15f * lv;
    }

    public static float xpMult(EntityPlayer p) {
        if (p == null || SOUL_HARVESTER == null) return 1.0f;
        int lv = EnchantmentHelper.getEnchantmentLevel(SOUL_HARVESTER, p.getHeldItemMainhand());
        return 1.0f + 0.15f * lv;
    }

    // ---- Soulbound preservation across death ----
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerDrops(PlayerDropsEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p == null || p.world.isRemote || SOULBOUND == null) return;
        if (p.world.getGameRules().getBoolean("keepInventory")) return;
        List<ItemStack> keep = new ArrayList<ItemStack>();
        for (Iterator<EntityItem> it = e.getDrops().iterator(); it.hasNext(); ) {
            EntityItem ei = it.next();
            ItemStack st = ei.getItem();
            if (!st.isEmpty() && EnchantmentHelper.getEnchantmentLevel(SOULBOUND, st) > 0) {
                keep.add(st.copy());
                it.remove();
            }
        }
        if (!keep.isEmpty()) {
            KEPT_SOULBOUND.computeIfAbsent(p.getUniqueID(), k -> new ArrayList<ItemStack>()).addAll(keep);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        if (!e.isWasDeath()) return;
        EntityPlayer p = e.getEntityPlayer();
        if (p == null || p.world.isRemote) return;
        List<ItemStack> kept = KEPT_SOULBOUND.remove(p.getUniqueID());
        if (kept == null || kept.isEmpty()) return;
        int restored = 0;
        for (ItemStack st : kept) {
            if (!st.isEmpty()) {
                if (!p.inventory.addItemStackToInventory(st)) {
                    p.dropItem(st, false);
                }
                restored++;
            }
        }
        if (restored > 0) {
            p.sendMessage(new TextComponentString("\u00a7d\u2726 Soulbound preserved " + restored + " enchanted item" + (restored > 1 ? "s" : "") + "!"));
        }
    }

    // ---- Passive Armor Enchantments (Vitality, Featherstride) ----
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || !(p instanceof EntityPlayerMP)) return;
        if (p.ticksExisted % 30 != 11) return;
        int vit = VITALITY == null ? 0 : EnchantmentHelper.getEnchantmentLevel(VITALITY, p.getItemStackFromSlot(EntityEquipmentSlot.CHEST));
        int fth = FEATHERSTRIDE == null ? 0 : EnchantmentHelper.getEnchantmentLevel(FEATHERSTRIDE, p.getItemStackFromSlot(EntityEquipmentSlot.FEET));
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), VITALITY_HP_ID, "UA Vitality Ench", vit * 2.0, 0);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED), FEATHER_SPD_ID, "UA Featherstride", fth * 0.08, 1);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (e.getEntityLiving() instanceof EntityPlayer && !e.getEntityLiving().world.isRemote && FEATHERSTRIDE != null) {
            EntityPlayer p = (EntityPlayer) e.getEntityLiving();
            int fth = EnchantmentHelper.getEnchantmentLevel(FEATHERSTRIDE, p.getItemStackFromSlot(EntityEquipmentSlot.FEET));
            if (fth > 0) {
                e.setDamageMultiplier(e.getDamageMultiplier() * Math.max(0.15f, 1.0f - 0.35f * fth));
            }
        }
    }

    @SubscribeEvent
    public static void onArrowLoose(ArrowLooseEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p == null || p.world.isRemote || p.capabilities.isCreativeMode || SWIFT_DRAW == null) return;
        int lv = EnchantmentHelper.getEnchantmentLevel(SWIFT_DRAW, e.getBow());
        if (lv > 0 && p.getRNG().nextFloat() < 0.15f * lv) {
            ItemStack arrow = new ItemStack(Items.ARROW);
            if (!p.inventory.addItemStackToInventory(arrow)) {
                p.dropItem(arrow, false);
            }
        }
    }

    // ---- Combat Enchantments (Vampiric, Giant Slayer, Arcane Conduit, Executioner, Frostbite, Thunderstrike, Aegis Ward, Swift Draw) ----
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase target = e.getEntityLiving();
        if (target == null || target.world.isRemote || e.getAmount() <= 0.0f) return;
        DamageSource ds = e.getSource();
        float dmg = e.getAmount();

        // Defensive: Aegis Ward reduces magic & Boss damage
        if (target instanceof EntityPlayer && AEGIS_WARD != null && !ds.canHarmInCreative()) {
            EntityPlayer victim = (EntityPlayer) target;
            boolean magicOrBoss = Pierce.isMagic(ds) || ds.getTrueSource() instanceof EntityLSBoss;
            if (magicOrBoss) {
                int totalLv = 0;
                for (ItemStack armor : victim.getArmorInventoryList()) {
                    totalLv += EnchantmentHelper.getEnchantmentLevel(AEGIS_WARD, armor);
                }
                if (totalLv > 0) {
                    dmg *= Math.max(0.60f, 1.0f - 0.03f * totalLv);
                }
            }
        }

        // Offensive
        Entity src = ds.getTrueSource();
        if (src instanceof EntityPlayerMP && src != target) {
            EntityPlayerMP p = (EntityPlayerMP) src;
            ItemStack held = p.getHeldItemMainhand();
            if (!held.isEmpty()) {
                int giant = GIANT_SLAYER == null ? 0 : EnchantmentHelper.getEnchantmentLevel(GIANT_SLAYER, held);
                if (giant > 0) {
                    dmg += Math.min(30.0f, target.getMaxHealth() * (0.02f * giant));
                }
                int exec = EXECUTIONER == null ? 0 : EnchantmentHelper.getEnchantmentLevel(EXECUTIONER, held);
                if (exec > 0 && target.getHealth() < target.getMaxHealth() * 0.35f) {
                    dmg *= (1.0f + 0.12f * exec);
                }
                int frost = FROSTBITE == null ? 0 : EnchantmentHelper.getEnchantmentLevel(FROSTBITE, held);
                if (frost > 0) {
                    if (target.isPotionActive(MobEffects.SLOWNESS)) {
                        dmg *= (1.0f + 0.10f * frost);
                    }
                    target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
                }
                if (ds.isProjectile() && SWIFT_DRAW != null) {
                    int sw = EnchantmentHelper.getEnchantmentLevel(SWIFT_DRAW, held);
                    if (sw > 0) {
                        dmg *= (1.0f + 0.12f * sw);
                    }
                }
                int vamp = VAMPIRIC == null ? 0 : EnchantmentHelper.getEnchantmentLevel(VAMPIRIC, held);
                if (vamp > 0) {
                    p.heal(Math.min(8.0f, dmg * (0.04f * vamp)));
                }
                int cond = ARCANE_CONDUIT == null ? 0 : EnchantmentHelper.getEnchantmentLevel(ARCANE_CONDUIT, held);
                if (cond > 0) {
                    Power.addMana(p, 3.0f * cond);
                }
                int thund = THUNDERSTRIKE == null ? 0 : EnchantmentHelper.getEnchantmentLevel(THUNDERSTRIKE, held);
                if (thund > 0 && !chainGuard && p.getRNG().nextFloat() < 0.10f * thund) {
                    chainGuard = true;
                    try {
                        float chainDmg = 4.0f + 3.0f * thund;
                        int jumped = 0;
                        for (EntityLivingBase o : p.world.getEntitiesWithinAABB(EntityLivingBase.class, target.getEntityBoundingBox().grow(5.0))) {
                            if (o == p || o == target || !SkillShapes.isTarget(o)) continue;
                            Fx.sendFar(p.world, Fx.BEAM, Fx.LIGHTNING_E, target.posX, target.posY + 1.0, target.posZ,
                                    o.posX, o.posY + 1.0, o.posZ, 0.5, 0.0, 6, -1, 48.0);
                            o.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), chainDmg);
                            if (++jumped >= 2) break;
                        }
                        if (jumped > 0) {
                            Fx.sound(p, "minecraft:entity.lightning.impact", 0.5f, 1.5f);
                        }
                    } finally {
                        chainGuard = false;
                    }
                }
            }
        }
        e.setAmount(dmg);
    }

    public static final class UAEnchant extends Enchantment {
        private final int maxLv;

        UAEnchant(String id, Rarity rarity, EnumEnchantmentType type, int maxLv, EntityEquipmentSlot... slots) {
            super(rarity, type, slots);
            this.maxLv = maxLv;
            this.setRegistryName("undyingarcana", id);
            this.setName("undyingarcana." + id);
        }

        @Override
        public int getMaxLevel() {
            return this.maxLv;
        }

        @Override
        public int getMinEnchantability(int level) {
            return 10 + (level - 1) * 11;
        }

        @Override
        public int getMaxEnchantability(int level) {
            return getMinEnchantability(level) + 25;
        }
    }
}
