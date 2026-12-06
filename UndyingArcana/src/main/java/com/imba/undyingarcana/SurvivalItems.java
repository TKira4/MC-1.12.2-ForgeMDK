/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Food;
import com.imba.undyingarcana.Survival;
import com.imba.undyingarcana.UndyingArcana;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.EnumAction;
import net.minecraft.item.IItemPropertyGetter;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import net.minecraftforge.registries.IForgeRegistryEntry;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class SurvivalItems {
    public static final String LINING = "ua_lining";
    public static final String[] DRINK = new String[]{"purified_water", "apple_juice", "melon_juice", "hot_cocoa", "chilled_water"};
    public static final int[] DRINK_COLOR = new int[]{7125247, 15249980, 14831710, 8014378, 12120319};
    private static final float[][] DRINK_STATS = new float[][]{{6.0f, 3.0f, 0.0f, 0.0f, 0.0f}, {8.0f, 4.0f, 2.0f, 0.3f, 0.0f}, {8.0f, 3.0f, 1.0f, 0.2f, 0.0f}, {6.0f, 2.0f, 1.0f, 0.2f, 3600.0f}, {6.0f, 2.0f, 0.0f, 0.0f, -3600.0f}};
    public static Item WATERSKIN;
    public static Item CANTEEN;
    public static final Item[] DRINKS;

    private SurvivalItems() {
    }

    public static void register(List<Item> all) {
        WATERSKIN = SurvivalItems.named(new ItemFlask(4), "waterskin", all);
        CANTEEN = SurvivalItems.named(new ItemFlask(8), "iron_canteen", all);
        for (int i = 0; i < DRINK.length; ++i) {
            SurvivalItems.DRINKS[i] = SurvivalItems.named(new ItemDrink(i), DRINK[i], all);
            DRINKS[i].setMaxStackSize(8);
        }
    }

    private static Item named(Item item, String name, List<Item> all) {
        item.setRegistryName("undyingarcana", name);
        item.setUnlocalizedName("undyingarcana." + name);
        item.setCreativeTab(UndyingArcana.TAB);
        all.add(item);
        return item;
    }

    private static void give(EntityPlayer p, ItemStack s) {
        if (!p.inventory.addItemStackToInventory(s)) {
            p.dropItem(s, false);
        }
    }

    static boolean isWaterBottle(ItemStack s) {
        return s.getItem() == Items.POTIONITEM && PotionUtils.getPotionFromItem((ItemStack)s) == PotionTypes.WATER;
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        ResourceLocation g = new ResourceLocation("undyingarcana", "survival");
        SurvivalItems.reg(event, new ShapedOreRecipe(g, new ItemStack(WATERSKIN), " S ", "L L", " L ", Character.valueOf('S'), Items.STRING, Character.valueOf('L'), Items.LEATHER), "waterskin");
        SurvivalItems.reg(event, new ShapedOreRecipe(g, new ItemStack(CANTEEN), " L ", "I I", " I ", Character.valueOf('L'), Items.LEATHER, Character.valueOf('I'), "ingotIron"), "iron_canteen");
        ItemStack pure = new ItemStack(DRINKS[0]);
        SurvivalItems.reg(event, new ShapelessOreRecipe(g, new ItemStack(DRINKS[1]), pure, Items.APPLE, Items.SUGAR), "apple_juice");
        SurvivalItems.reg(event, new ShapelessOreRecipe(g, new ItemStack(DRINKS[2]), pure, Items.MELON, Items.MELON), "melon_juice");
        SurvivalItems.reg(event, new ShapelessOreRecipe(g, new ItemStack(DRINKS[3]), pure, new ItemStack(Items.DYE, 1, 3), Items.SUGAR), "hot_cocoa");
        SurvivalItems.reg(event, new ShapelessOreRecipe(g, new ItemStack(DRINKS[4]), pure, Items.SNOWBALL, Items.SNOWBALL), "chilled_water");
        SurvivalItems.reg(event, new Purify(), "purify");
        SurvivalItems.reg(event, new Lining(), "lining");
    }

    private static void reg(RegistryEvent.Register<IRecipe> event, IRecipe r, String name) {
        r.setRegistryName(new ResourceLocation("undyingarcana", "sv_" + name));
        event.getRegistry().register(r);
    }

    static {
        DRINKS = new Item[DRINK.length];
    }

    public static class Lining
    extends IForgeRegistryEntry.Impl<IRecipe>
    implements IRecipe {
        private int[] scan(InventoryCrafting inv) {
            int cur;
            int armorAt = -1;
            int wool = 0;
            int string = 0;
            int other = 0;
            for (int i = 0; i < inv.getSizeInventory(); ++i) {
                ItemStack s = inv.getStackInSlot(i);
                if (s.isEmpty()) continue;
                if (s.getItem() instanceof ItemArmor && armorAt < 0) {
                    armorAt = i;
                    continue;
                }
                if (s.getItem() == Item.getItemFromBlock((Block)Blocks.WOOL)) {
                    ++wool;
                    continue;
                }
                if (s.getItem() == Items.STRING) {
                    ++string;
                    continue;
                }
                ++other;
            }
            if (armorAt < 0 || other > 0) {
                return null;
            }
            ItemStack a = inv.getStackInSlot(armorAt);
            int n = cur = a.hasTagCompound() ? a.getTagCompound().getInteger(SurvivalItems.LINING) : 0;
            if (wool == 4 && string == 0 && cur != 1) {
                return new int[]{armorAt, 1};
            }
            if (string == 4 && wool == 0 && cur != 2) {
                return new int[]{armorAt, 2};
            }
            if (wool == 0 && string == 0 && cur != 0) {
                return new int[]{armorAt, 0};
            }
            return null;
        }

        public boolean matches(InventoryCrafting inv, World w) {
            return this.scan(inv) != null;
        }

        public ItemStack getCraftingResult(InventoryCrafting inv) {
            int[] r = this.scan(inv);
            if (r == null) {
                return ItemStack.EMPTY;
            }
            ItemStack out = inv.getStackInSlot(r[0]).copy();
            out.setCount(1);
            if (r[1] == 0) {
                out.getTagCompound().removeTag(SurvivalItems.LINING);
            } else {
                if (!out.hasTagCompound()) {
                    out.setTagCompound(new NBTTagCompound());
                }
                out.getTagCompound().setInteger(SurvivalItems.LINING, r[1]);
            }
            return out;
        }

        public boolean canFit(int w, int h) {
            return true;
        }

        public ItemStack getRecipeOutput() {
            return ItemStack.EMPTY;
        }

        public boolean isDynamic() {
            return true;
        }

        public NonNullList<ItemStack> getRemainingItems(InventoryCrafting inv) {
            return NonNullList.withSize(inv.getSizeInventory(), ItemStack.EMPTY);
        }
    }

    public static class Purify
    extends IForgeRegistryEntry.Impl<IRecipe>
    implements IRecipe {
        private ItemStack[] scan(InventoryCrafting inv) {
            ItemStack[] itemStackArray;
            ItemStack water = ItemStack.EMPTY;
            int coal = 0;
            int other = 0;
            for (int i = 0; i < inv.getSizeInventory(); ++i) {
                ItemStack s = inv.getStackInSlot(i);
                if (s.isEmpty()) continue;
                if (s.getItem() == Items.COAL && s.getMetadata() == 1) {
                    ++coal;
                    continue;
                }
                if (water.isEmpty() && (s.getItem() instanceof ItemFlask && ItemFlask.sips(s) > 0 && !ItemFlask.clean(s) || SurvivalItems.isWaterBottle(s))) {
                    water = s;
                    continue;
                }
                ++other;
            }
            if (coal == 1 && other == 0 && !water.isEmpty()) {
                ItemStack[] itemStackArray2 = new ItemStack[1];
                itemStackArray = itemStackArray2;
                itemStackArray2[0] = water;
            } else {
                itemStackArray = null;
            }
            return itemStackArray;
        }

        public boolean matches(InventoryCrafting inv, World w) {
            return this.scan(inv) != null;
        }

        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack[] f = this.scan(inv);
            if (f == null) {
                return ItemStack.EMPTY;
            }
            if (SurvivalItems.isWaterBottle(f[0])) {
                return new ItemStack(DRINKS[0]);
            }
            ItemStack out = f[0].copy();
            ItemFlask.set(out, ItemFlask.sips(out), 0);
            return out;
        }

        public boolean canFit(int w, int h) {
            return w * h >= 2;
        }

        public ItemStack getRecipeOutput() {
            return new ItemStack(DRINKS[0]);
        }

        public boolean isDynamic() {
            return true;
        }
    }

    public static class ItemDrink
    extends Item {
        public final int kind;

        public ItemDrink(int kind) {
            this.kind = kind;
        }

        public int getMaxItemUseDuration(ItemStack s) {
            return 32;
        }

        public EnumAction getItemUseAction(ItemStack s) {
            return EnumAction.DRINK;
        }

        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            p.setActiveHand(hand);
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, p.getHeldItem(hand));
        }

        public ItemStack onItemUseFinish(ItemStack s, World w, EntityLivingBase e) {
            if (!w.isRemote && e instanceof EntityPlayerMP) {
                EntityPlayerMP p = (EntityPlayerMP)e;
                float[] st = DRINK_STATS[this.kind];
                Survival.drink(p, st[0], st[1], 0);
                if (st[2] > 0.0f) {
                    p.getFoodStats().addStats((int)st[2], st[3]);
                }
                if (this.kind == 1 || this.kind == 2) {
                    Food.addGroup(p, 3, 12.0f);
                    Food.addGroup(p, 4, 10.0f);
                } else if (this.kind == 3) {
                    Food.addGroup(p, 4, 20.0f);
                }
                if (st[4] > 0.0f) {
                    Survival.warm(p, (int)st[4]);
                } else if (st[4] < 0.0f) {
                    Survival.cool(p, (int)(-st[4]));
                }
                if (!p.capabilities.isCreativeMode) {
                    s.shrink(1);
                    SurvivalItems.give(p, new ItemStack(Items.GLASS_BOTTLE));
                }
            }
            return s;
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            float[] st = DRINK_STATS[this.kind];
            tip.add("\u00a79+" + (int)st[0] + " thirst" + (st[2] > 0.0f ? "\u00a77, \u00a76+" + (int)st[2] + " food" : ""));
            if (st[4] > 0.0f) {
                tip.add("\u00a76Warms you for 3 min");
            } else if (st[4] < 0.0f) {
                tip.add("\u00a7bCools you for 3 min");
            }
        }
    }

    public static class ItemFlask
    extends Item {
        public final int cap;

        public ItemFlask(int cap) {
            this.cap = cap;
            this.setMaxStackSize(1);
            this.addPropertyOverride(new ResourceLocation("undyingarcana", "full"), new IItemPropertyGetter(){

                public float apply(ItemStack s, World w, EntityLivingBase e) {
                    return ItemFlask.sips(s) > 0 ? 1.0f : 0.0f;
                }
            });
        }

        public static int sips(ItemStack s) {
            return s.hasTagCompound() ? s.getTagCompound().getInteger("sips") : 0;
        }

        public static boolean clean(ItemStack s) {
            return s.hasTagCompound() && s.getTagCompound().getBoolean("clean");
        }

        public static int quality(ItemStack s) {
            return ItemFlask.clean(s) ? 0 : (s.hasTagCompound() && s.getTagCompound().getBoolean("salty") ? 2 : 1);
        }

        static void set(ItemStack s, int sips, int quality) {
            NBTTagCompound t = s.hasTagCompound() ? s.getTagCompound() : new NBTTagCompound();
            t.setInteger("sips", sips);
            t.setBoolean("clean", sips > 0 && quality == 0);
            t.setBoolean("salty", sips > 0 && quality == 2);
            s.setTagCompound(t);
        }

        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            boolean canRefill;
            ItemStack s = p.getHeldItem(hand);
            RayTraceResult r = this.rayTrace(w, p, true);
            boolean bl = canRefill = ItemFlask.sips(s) == 0 || !ItemFlask.clean(s) || p.isSneaking();
            if (canRefill && r != null && r.typeOfHit == RayTraceResult.Type.BLOCK && w.getBlockState(r.getBlockPos()).getMaterial() == Material.WATER && ItemFlask.sips(s) < this.cap) {
                if (!w.isRemote) {
                    int q = Survival.waterAt(p, 5.0);
                    ItemFlask.set(s, this.cap, q < 0 ? 1 : q);
                    w.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ITEM_BUCKET_FILL, SoundCategory.PLAYERS, 0.8f, 1.2f);
                }
                return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
            }
            if (ItemFlask.sips(s) > 0) {
                p.setActiveHand(hand);
                return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
            }
            return new ActionResult<ItemStack>(EnumActionResult.PASS, s);
        }

        public int getMaxItemUseDuration(ItemStack s) {
            return 32;
        }

        public EnumAction getItemUseAction(ItemStack s) {
            return EnumAction.DRINK;
        }

        public ItemStack onItemUseFinish(ItemStack s, World w, EntityLivingBase e) {
            if (!w.isRemote && e instanceof EntityPlayerMP && ItemFlask.sips(s) > 0) {
                EntityPlayerMP p = (EntityPlayerMP)e;
                if (Survival.thirst(p) >= 20.0f) {
                    p.sendStatusMessage(new TextComponentString("\u00a77You are not thirsty."), true);
                    return s;
                }
                int q = ItemFlask.quality(s);
                Survival.drink(p, q == 2 ? 1.0f : 3.0f, q == 2 ? 0.0f : 2.0f, q);
                ItemFlask.set(s, ItemFlask.sips(s) - 1, q);
            }
            return s;
        }

        @Override
        public boolean showDurabilityBar(ItemStack s) {
            return ItemFlask.sips(s) > 0;
        }

        @Override
        public double getDurabilityForDisplay(ItemStack s) {
            return 1.0 - (double)ItemFlask.sips(s) / (double)this.cap;
        }

        @Override
        public int getRGBDurabilityForDisplay(ItemStack s) {
            return ItemFlask.clean(s) ? 4168447 : 10127944;
        }

        @Override
        public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean changed) {
            return changed || a.getItem() != b.getItem();
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            int n = ItemFlask.sips(s);
            if (n <= 0) {
                tip.add("\u00a77Empty. Right-click water to fill.");
            } else {
                int q = ItemFlask.quality(s);
                tip.add("\u00a79Water " + n + "/" + this.cap + " \u00a78- " + (q == 0 ? "\u00a7bclean" : (q == 2 ? "\u00a7csalty" : "\u00a76dirty")));
                if (q != 0) {
                    tip.add("\u00a78Craft with charcoal to make it clean.");
                }
            }
        }
    }
}

