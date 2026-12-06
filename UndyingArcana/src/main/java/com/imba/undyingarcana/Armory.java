/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.common.collect.HashMultimap
 *  com.google.common.collect.Multimap
 */
package com.imba.undyingarcana;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.UndyingArcana;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.IItemPropertyGetter;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Armory {
    public static final String[] TIER = new String[]{"iron", "steel", "arcane", "soulforged"};
    public static final String[] TIER_NAME = new String[]{"Iron", "Steel", "Arcane", "Soulforged"};
    public static final String[] TYPE = new String[]{"longsword", "claymore", "katana", "rapier", "scimitar", "dagger", "twinblades", "cleaver", "spear", "glaive", "halberd", "scythe", "lance", "trident", "battleaxe", "greataxe", "handaxe", "warhammer", "mace", "flail", "whip", "sickles", "gauntlets", "claws", "nunchaku", "bostaff", "shortbow", "longbow", "crossbow", "repeater", "knives", "chakram", "boomerang", "javelin", "wand", "staff", "orb", "scepter", "runefocus", "wraps"};
    public static final String[] NAME = new String[]{"Longsword", "Claymore", "Katana", "Rapier", "Scimitar", "Dagger", "Twin Blades", "Cleaver", "Spear", "Glaive", "Halberd", "Scythe", "Lance", "Trident", "Battleaxe", "Greataxe", "Hand Axe", "Warhammer", "Mace", "Flail", "Whip", "Twin Sickles", "Gauntlets", "Claws", "Nunchaku", "Bo Staff", "Shortbow", "Longbow", "Crossbow", "Repeater", "Throwing Knives", "Chakram", "Boomerang", "Javelin", "Wand", "Staff", "Orb", "Scepter", "Rune Focus", "Hand Wraps"};
    public static final String[] MOVE = new String[]{"longsword", "greatsword", "katana", "rapier", "saber", "dagger", "twinblades", "cleaver", "spear", "glaive", "halberd", "scythe", "lance", "trident", "battleaxe", "greataxe", "handaxe", "warhammer", "mace", "flail", "whip", "sickles", "gauntlets", "claws", "nunchaku", "staff", "bow", "longbow", "crossbow", "repeater", "knives", "chakram", "boomerang", "javelin", "m_wand", "m_staff", "m_orb", "m_scepter", "m_rune", "wraps"};
    private static final float[] DMG = new float[]{6.0f, 8.0f, 5.5f, 4.5f, 5.5f, 4.0f, 4.5f, 7.0f, 5.5f, 6.5f, 7.0f, 7.0f, 6.5f, 6.0f, 8.0f, 9.5f, 6.0f, 9.0f, 7.0f, 7.5f, 4.5f, 4.5f, 5.0f, 4.0f, 4.5f, 5.0f, 0.0f, 0.0f, 0.0f, 0.0f, 3.5f, 5.0f, 5.0f, 6.0f, 3.0f, 4.0f, 3.0f, 3.5f, 3.0f, 2.5f};
    private static final float[] SPD = new float[]{-2.4f, -3.0f, -2.1f, -1.8f, -2.2f, -1.5f, -1.6f, -2.8f, -2.6f, -2.8f, -3.0f, -2.9f, -2.9f, -2.7f, -3.0f, -3.3f, -2.6f, -3.2f, -2.7f, -2.9f, -2.2f, -1.8f, -1.6f, -1.4f, -1.7f, -2.2f, 0.0f, 0.0f, 0.0f, 0.0f, -1.4f, -2.2f, -2.4f, -2.6f, -2.0f, -2.6f, -2.2f, -2.2f, -2.2f, -1.0f};
    private static final float[] BOW_DMG = new float[]{1.0f, 1.25f, 1.4f, 1.05f};
    private static final float[] TIER_DMG = new float[]{0.0f, 1.0f, 2.5f, 4.0f};
    private static final float[] TIER_ARROW = new float[]{1.0f, 1.15f, 1.3f, 1.45f};
    private static final int[] TIER_DUR = new int[]{300, 700, 1300, 2200};
    private static final int FIRST_BOW = 26;
    public static final boolean[] PAIRED = new boolean[TYPE.length];
    private static final String[][] RECIPE;
    public static final Item[][] ITEMS;
    private static final Item.ToolMaterial[] MATS;
    public static final int[] QUALITY_FLOOR;

    private Armory() {
    }

    public static boolean isBow(int type) {
        return type >= 26 && type < 30;
    }

    public static int typeIndex(String t) {
        for (int i = 0; i < TYPE.length; ++i) {
            if (!TYPE[i].equals(t)) continue;
            return i;
        }
        return -1;
    }

    public static int[] parse(String id) {
        int[] nArray;
        String pre = "undyingarcana:arm_";
        if (!id.startsWith(pre)) {
            return null;
        }
        String rest = id.substring(pre.length());
        int u = rest.lastIndexOf(95);
        if (u < 0) {
            return null;
        }
        int t = Armory.typeIndex(rest.substring(0, u));
        int r = -1;
        for (int i = 0; i < TIER.length; ++i) {
            if (!TIER[i].equals(rest.substring(u + 1))) continue;
            r = i;
        }
        if (t < 0 || r < 0) {
            nArray = null;
        } else {
            int[] nArray2 = new int[2];
            nArray2[0] = t;
            nArray = nArray2;
            nArray2[1] = r;
        }
        return nArray;
    }

    private static EnumRarity rarity(int tier) {
        return tier == 0 ? EnumRarity.COMMON : (tier == 1 ? EnumRarity.UNCOMMON : (tier == 2 ? EnumRarity.RARE : EnumRarity.EPIC));
    }

    public static void register(List<Item> all) {
        int[] ench = new int[]{14, 10, 18, 22};
        for (int r = 0; r < TIER.length; ++r) {
            Armory.MATS[r] = EnumHelper.addToolMaterial("UA_ARMORY_" + TIER[r].toUpperCase(), 2, TIER_DUR[r], 6.0f, 2.0f, ench[r]);
            MATS[r].setRepairItem(r < 2 ? new ItemStack(Items.IRON_INGOT) : new ItemStack(ModItems.RELIC_SHARD));
        }
        for (int t = 0; t < TYPE.length; ++t) {
            for (int r = 0; r < TIER.length; ++r) {
                Item it = Armory.isBow(t) ? new Bow(t, r) : new Weapon(t, r);
                String name = "arm_" + TYPE[t] + "_" + TIER[r];
                it.setRegistryName("undyingarcana", name);
                it.setUnlocalizedName("undyingarcana." + name);
                it.setCreativeTab(UndyingArcana.TAB);
                Armory.ITEMS[t][r] = it;
                all.add(it);
            }
        }
    }

    private static Object key(char c) {
        switch (c) {
            case 'I': {
                return "ingotIron";
            }
            case 'N': {
                return "nuggetIron";
            }
            case 'S': {
                return "stickWood";
            }
            case 'L': {
                return "leather";
            }
            case 'T': {
                return "string";
            }
            case 'F': {
                return Items.FLINT;
            }
            case 'B': {
                return "blockIron";
            }
            case 'E': {
                return "feather";
            }
            case 'P': {
                return "gemLapis";
            }
            case 'G': {
                return "ingotGold";
            }
            case 'X': {
                return "stone";
            }
            case 'C': {
                return "chestWood";
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        ResourceLocation group = new ResourceLocation("undyingarcana", "armory");
        for (int t = 0; t < TYPE.length; ++t) {
            String[] rows = RECIPE[t];
            StringBuilder keys = new StringBuilder();
            ArrayList<Object> args = new ArrayList<Object>();
            Collections.addAll(args, (Object[])rows);
            for (String row : rows) {
                for (char c : row.toCharArray()) {
                    if (c == ' ' || keys.indexOf(String.valueOf(c)) >= 0) continue;
                    keys.append(c);
                    args.add(Character.valueOf(c));
                    args.add(Armory.key(c));
                }
            }
            ShapedOreRecipe craft = new ShapedOreRecipe(group, new ItemStack(ITEMS[t][0]), args.toArray());
            craft.setRegistryName("undyingarcana", "arm_" + TYPE[t] + "_iron");
            event.getRegistry().register(craft);
            Object[][] extra = new Object[][]{{"blockIron", Items.COAL, Items.COAL}, {ModItems.RELIC_SHARD, ModItems.RELIC_SHARD, "blockLapis"}, {ModItems.MYTHIC_CORE, ModItems.RELIC_SHARD, ModItems.RELIC_SHARD}};
            for (int r = 1; r < TIER.length; ++r) {
                Object[] in = new Object[1 + extra[r - 1].length];
                in[0] = ITEMS[t][r - 1];
                System.arraycopy(extra[r - 1], 0, in, 1, extra[r - 1].length);
                Upgrade up = new Upgrade(group, new ItemStack(ITEMS[t][r]), in);
                up.setRegistryName("undyingarcana", "arm_" + TYPE[t] + "_" + TIER[r]);
                event.getRegistry().register(up);
            }
        }
    }

    public static ItemStack random(Random r, int tier) {
        return new ItemStack(ITEMS[r.nextInt(TYPE.length)][Math.max(0, Math.min(TIER.length - 1, tier))]);
    }

    public static void shopOffers(List<String> specs, List<Integer> prices) {
        for (int t = 0; t < TYPE.length; ++t) {
            specs.add("undyingarcana:arm_" + TYPE[t] + "_iron");
            prices.add(30);
            specs.add("undyingarcana:arm_" + TYPE[t] + "_steel");
            prices.add(90);
        }
    }

    static {
        for (String t : new String[]{"twinblades", "sickles", "gauntlets", "claws", "wraps"}) {
            Armory.PAIRED[Armory.typeIndex((String)t)] = true;
        }
        RECIPE = new String[][]{{" I ", " I ", " L "}, {"II", "II", "L "}, {"  I", " I ", "L  "}, {"  N", " N ", "IL "}, {" II", " I ", "L  "}, {"I", "L"}, {"I I", "L L"}, {"III", "IL "}, {"  I", " S ", "S  "}, {" II", " S ", "S  "}, {"FI ", " SI", "S  "}, {"III", " S ", "S  "}, {" I ", "III", " S "}, {"I I", "ISI", " S "}, {"III", "ISI", " S "}, {"BI ", "BS ", " S "}, {"II", "IS"}, {"BBB", " S ", " S "}, {" N ", "NIN", " S "}, {"SN ", "  N", "  I"}, {"  L", " L ", "S  "}, {"II ", "I I", "S S"}, {"I I", "ILI"}, {"NNN", "ILI"}, {"SNS"}, {"  N", " S ", "S  "}, {" ST", "L T", " ST"}, {"IST", "S T", "IST"}, {"ITI", " S ", " S "}, {"ICI", "ITI", " S "}, {"III", "LLL"}, {"NIN", "I I", "NIN"}, {"SSI", "S  ", "I  "}, {"  I", " S ", "E  "}, {" P", "S "}, {"  P", " S ", "S  "}, {" P ", "IPI", " S "}, {"GPG", " S ", " S "}, {"XPX", "XLX"}, {"L L", "T T"}};
        ITEMS = new Item[TYPE.length][TIER.length];
        MATS = new Item.ToolMaterial[TIER.length];
        QUALITY_FLOOR = new int[]{0, 1, 2, 3};
    }

    public static class Upgrade
    extends ShapelessOreRecipe {
        public Upgrade(ResourceLocation group, ItemStack out, Object ... in) {
            super(group, out, in);
        }

        public ItemStack getCraftingResult(InventoryCrafting inv) {
            int[] at;
            ItemStack out = this.output.copy();
            for (int i = 0; i < inv.getSizeInventory(); ++i) {
                ItemStack s = inv.getStackInSlot(i);
                if (s.isEmpty() || s.getItem().getRegistryName() == null || Armory.parse(s.getItem().getRegistryName().toString()) == null || !s.hasTagCompound()) continue;
                out.setTagCompound(s.getTagCompound().copy());
            }
            int[] nArray = at = out.getItem().getRegistryName() == null ? null : Armory.parse(out.getItem().getRegistryName().toString());
            if (at != null) {
                if (!Gear.rolled(out)) {
                    Gear.roll(out, new Random((long)at[0] * 31L + (long)at[1]), 0);
                }
                if (Gear.quality(out) < QUALITY_FLOOR[at[1]]) {
                    Gear.setQuality(out, QUALITY_FLOOR[at[1]]);
                }
            }
            return out;
        }
    }

    public static class Bow
    extends ItemBow {
        private final int type;
        private final int tier;

        public Bow(int type, int tier) {
            this.type = type;
            this.tier = tier;
            this.setMaxDamage(TIER_DUR[tier]);
            this.addPropertyOverride(new ResourceLocation("pull"), new IItemPropertyGetter(){

                public float apply(ItemStack stack, World world, EntityLivingBase e) {
                    if (e == null || e.getActiveItemStack() != stack) {
                        return 0.0f;
                    }
                    return (float)(stack.getMaxItemUseDuration() - e.getItemInUseCount()) / 20.0f;
                }
            });
        }

        @Override
        public EntityArrow customizeArrow(EntityArrow arrow) {
            arrow.setDamage(arrow.getDamage() * (double)BOW_DMG[this.type - 26] * (double)TIER_ARROW[this.tier]);
            return arrow;
        }

        public EnumRarity getRarity(ItemStack stack) {
            return Armory.rarity(this.tier);
        }

        public int getItemEnchantability() {
            return 10 + 4 * this.tier;
        }

        public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
            return repair.getItem() == (this.tier < 2 ? Items.IRON_INGOT : ModItems.RELIC_SHARD);
        }
    }

    public static class Weapon
    extends ItemSword {
        private final int type;
        private final int tier;

        public Weapon(int type, int tier) {
            super(MATS[tier]);
            this.type = type;
            this.tier = tier;
            String n = TYPE[type];
            if (n.equals("nunchaku") || n.equals("flail") || n.equals("whip")) {
                this.addPropertyOverride(new ResourceLocation("undyingarcana", "swing"), new IItemPropertyGetter(){

                    public float apply(ItemStack stack, World world, EntityLivingBase e) {
                        if (e == null || !e.isSwingInProgress) {
                            return 0.0f;
                        }
                        if (e.swingingHand == null || e.getHeldItem(e.swingingHand) != stack) {
                            return 0.0f;
                        }
                        return e.swingProgress + 0.01f;
                    }
                });
            }
        }

        public Multimap<String, AttributeModifier> getItemAttributeModifiers(EntityEquipmentSlot slot) {
            HashMultimap map = HashMultimap.create();
            if (slot == EntityEquipmentSlot.MAINHAND) {
                map.put((Object)SharedMonsterAttributes.ATTACK_DAMAGE.getName(), (Object)new AttributeModifier(ATTACK_DAMAGE_MODIFIER, "Weapon modifier", (double)(DMG[this.type] + TIER_DMG[this.tier]) - 1.0, 0));
                map.put((Object)SharedMonsterAttributes.ATTACK_SPEED.getName(), (Object)new AttributeModifier(ATTACK_SPEED_MODIFIER, "Weapon modifier", SPD[this.type], 0));
            }
            return map;
        }

        public EnumRarity getRarity(ItemStack stack) {
            return Armory.rarity(this.tier);
        }
    }
}

