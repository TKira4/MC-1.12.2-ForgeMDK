/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Food;
import com.imba.undyingarcana.Survival;
import com.imba.undyingarcana.SurvivalItems;
import com.imba.undyingarcana.UndyingArcana;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.oredict.ShapedOreRecipe;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class FoodBlocks {
    public static Block ICEBOX;
    public static Block POT;
    public static final PropertyBool FILLED;
    private static final AxisAlignedBB POT_BOX;

    private FoodBlocks() {
    }

    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        ICEBOX = new BlockIcebox();
        POT = new BlockPot();
        for (Block b : new Block[]{ICEBOX, POT}) {
            b.setCreativeTab(UndyingArcana.TAB);
            event.getRegistry().register(b);
        }
        GameRegistry.registerTileEntity(TileIcebox.class, new ResourceLocation("undyingarcana", "icebox"));
        GameRegistry.registerTileEntity(TilePot.class, new ResourceLocation("undyingarcana", "cooking_pot"));
    }

    public static void registerItems(List<Item> all) {
        for (Block b : new Block[]{ICEBOX, POT}) {
            ItemBlock ib = new ItemBlock(b);
            ib.setRegistryName(b.getRegistryName());
            all.add(ib);
        }
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        ResourceLocation g = new ResourceLocation("undyingarcana", "food");
        ShapedOreRecipe ice = new ShapedOreRecipe(g, new ItemStack(ICEBOX), "PSP", "SIS", "PSP", Character.valueOf('P'), "plankWood", Character.valueOf('S'), Blocks.SNOW, Character.valueOf('I'), "ingotIron");
        ice.setRegistryName(new ResourceLocation("undyingarcana", "fd_icebox"));
        event.getRegistry().register(ice);
        ShapedOreRecipe pot = new ShapedOreRecipe(g, new ItemStack(POT), " S ", "I I", "III", Character.valueOf('S'), "stickWood", Character.valueOf('I'), "ingotIron");
        pot.setRegistryName(new ResourceLocation("undyingarcana", "fd_cooking_pot"));
        event.getRegistry().register(pot);
    }

    private static void named(Block b, String name) {
        b.setRegistryName("undyingarcana", name);
        b.setUnlocalizedName("undyingarcana." + name);
    }

    static {
        FILLED = PropertyBool.create((String)"filled");
        POT_BOX = new AxisAlignedBB(0.125, 0.0, 0.125, 0.875, 0.625, 0.875);
    }

    /** Non-food pot ingredients: sugar, egg, wheat, mushrooms, cocoa. */
    static boolean extra(ItemStack s) {
        Item it = s.getItem();
        return it == Items.SUGAR || it == Items.EGG || it == Items.WHEAT || it == Item.getItemFromBlock(Blocks.BROWN_MUSHROOM)
                || it == Item.getItemFromBlock(Blocks.RED_MUSHROOM) || it == Items.DYE && s.getMetadata() == 3;
    }

    static boolean ingredient(ItemStack s) {
        Item it = s.getItem();
        if (FoodBlocks.extra(s)) {
            return true;
        }
        return it instanceof ItemFood && it != Food.STEW && it != Food.SPOILED && it != Items.ROTTEN_FLESH && it != Items.SPIDER_EYE && it != Items.POISONOUS_POTATO;
    }

    static int value(ItemStack s) {
        return s.getItem() instanceof ItemFood ? ((ItemFood)s.getItem()).getHealAmount(s) : 1;
    }

    public static final String[] RECIPE_NAME = {"Steak & Potatoes", "Chicken Soup", "Fisherman's Stew", "Fruit Compote", "Sweet Porridge", "Hunter's Feast", "Hearty Stew"};
    public static final String[] RECIPE_HINT = {"red meat + potato", "chicken + carrot", "fish + a vegetable", "2 fruits + sugar", "wheat or bread + sugar", "4 food groups", "3 food groups"};

    private static boolean any(List<ItemStack> in, Item... items) {
        for (ItemStack s : in) {
            for (Item it : items) {
                if (s.getItem() == it) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean fish(ItemStack s) {
        if (s.getItem() == Items.FISH || s.getItem() == Items.COOKED_FISH) {
            return true;
        }
        ResourceLocation rl = s.getItem().getRegistryName();
        String n = rl == null ? "" : rl.getResourcePath();
        return n.contains("fish") || n.contains("salmon") || n.contains("cod") || n.contains("piranha") || n.contains("eel");
    }

    /** Named dish for these ingredients (mask: their food groups OR-ed): {recipe, meal, tier}, or null. */
    static int[] recipe(List<ItemStack> in, int mask) {
        if (FoodBlocks.any(in, Items.BEEF, Items.COOKED_BEEF, Items.PORKCHOP, Items.COOKED_PORKCHOP, Items.MUTTON, Items.COOKED_MUTTON)
                && FoodBlocks.any(in, Items.POTATO, Items.BAKED_POTATO)) {
            return new int[]{0, Food.M_MIGHT, 3};
        }
        if (FoodBlocks.any(in, Items.CHICKEN, Items.COOKED_CHICKEN) && FoodBlocks.any(in, Items.CARROT)) {
            return new int[]{1, Food.M_FRESH, 3};
        }
        boolean fish = false, veg = false;
        int fruit = 0;
        for (ItemStack s : in) {
            if (FoodBlocks.fish(s)) {
                fish = true;
            } else if ((Food.groups(s) & 1 << Food.VEG) != 0) {
                veg = true;
            }
            if ((Food.groups(s) & 1 << Food.FRUIT) != 0) {
                ++fruit;
            }
        }
        if (fish && veg) {
            return new int[]{2, Food.M_ENDURANCE, 3};
        }
        if (fruit >= 2 && FoodBlocks.any(in, Items.SUGAR)) {
            return new int[]{3, Food.M_SWIFT, 3};
        }
        if (FoodBlocks.any(in, Items.WHEAT, Items.BREAD) && FoodBlocks.any(in, Items.SUGAR)) {
            return new int[]{4, Food.M_FOCUS, 3};
        }
        int n = Integer.bitCount(mask);
        if (n >= 4) {
            return new int[]{5, Food.M_FEAST, 3};
        }
        if (n == 3) {
            return new int[]{6, Food.M_FEAST, 2};
        }
        return null;
    }

    public static class ItemStew
    extends ItemFood {
        public ItemStew() {
            super(6, 0.6f, false);
        }

        public int getHealAmount(ItemStack s) {
            return s.hasTagCompound() ? s.getTagCompound().getInteger("food") : 6;
        }

        public float getSaturationModifier(ItemStack s) {
            return s.hasTagCompound() ? s.getTagCompound().getFloat("sat") : 0.6f;
        }

        public String getItemStackDisplayName(ItemStack s) {
            return s.hasTagCompound() && !s.getTagCompound().getString("name").isEmpty() ? s.getTagCompound().getString("name") : super.getItemStackDisplayName(s);
        }

        protected void onFoodEaten(ItemStack s, World w, EntityPlayer p) {
            if (w.isRemote || !s.hasTagCompound()) {
                return;
            }
            int buff = s.getTagCompound().getInteger("buff");
            if (buff >= 1) {
                p.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, buff >= 2 ? 2400 : 1200, 0));
            }
            if (buff >= 2) {
                p.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 300, 0));
            }
            Survival.drink(p, 2.0f, 1.0f, 0);
        }

        public ItemStack onItemUseFinish(ItemStack s, World w, EntityLivingBase e) {
            super.onItemUseFinish(s, w, e);
            if (e instanceof EntityPlayer && ((EntityPlayer)e).capabilities.isCreativeMode) {
                return s;
            }
            return new ItemStack(Items.BOWL);
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            if (!s.hasTagCompound()) {
                return;
            }
            int buff = s.getTagCompound().getInteger("buff");
            tip.add("\u00a77Food " + this.getHealAmount(s) + ", +2 thirst, nutrition x1.5");
            int meal = s.getTagCompound().getInteger("meal"), tier = Math.max(0, Math.min(3, s.getTagCompound().getInteger("tier")));
            if (meal > 0 && meal < Food.MEAL.length && tier > 0) {
                tip.add("\u00a7aWell Fed: " + Food.MEAL_COLOR[meal] + Food.MEAL[meal] + " \u00a78(" + Food.TIER_TICKS[tier] / 1200 + " min)");
                tip.add("\u00a78" + Food.mealText(meal, Food.TIER_POW[tier]));
            }
            if (buff >= 2) {
                tip.add("\u00a7aRegeneration 15s, Absorption 2 min");
            } else if (buff == 1) {
                tip.add("\u00a7aAbsorption 1 min");
            }
        }
    }

    public static class TilePot
    extends TileEntity
    implements ITickable {
        final List<ItemStack> ingredients = new ArrayList<ItemStack>();
        boolean water;
        int cook;
        int servings;
        NBTTagCompound result;

        private void msg(EntityPlayer p, String s) {
            p.sendStatusMessage(new TextComponentString(s), true);
        }

        private void setWater(boolean on) {
            this.water = on;
            IBlockState s = this.world.getBlockState(this.pos);
            if (s.getBlock() == POT && (Boolean)s.getValue(FILLED) != on) {
                this.world.setBlockState(this.pos, s.withProperty(FILLED, Boolean.valueOf(on)), 3);
            }
            this.markDirty();
        }

        boolean heated() {
            IBlockState b = this.world.getBlockState(this.pos.down());
            Block k = b.getBlock();
            return k == Blocks.FIRE || k == Blocks.LAVA || k == Blocks.FLOWING_LAVA || k == Blocks.MAGMA || k == Blocks.LIT_FURNACE;
        }

        void use(EntityPlayer p) {
            ItemStack h = p.getHeldItemMainhand();
            boolean creative = p.capabilities.isCreativeMode;
            if (this.result != null) {
                if (h.getItem() == Items.BOWL) {
                    if (!creative) {
                        h.shrink(1);
                    }
                    ItemStack stew = new ItemStack(Food.STEW);
                    stew.setTagCompound(this.result.copy());
                    if (!p.inventory.addItemStackToInventory(stew)) {
                        p.dropItem(stew, false);
                    }
                    this.world.playSound(null, this.pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 0.8f, 0.8f);
                    Quests.recordAction(p, "cook_stew", 1);
                    if (--this.servings <= 0) {
                        this.result = null;
                        this.setWater(false);
                    }
                    this.markDirty();
                } else {
                    this.msg(p, "\u00a76" + this.result.getString("name") + " \u00a77is ready: take it with a bowl (" + this.servings + " left).");
                }
                return;
            }
            if (!this.water) {
                if (h.getItem() == Items.WATER_BUCKET) {
                    if (!creative) {
                        p.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.BUCKET));
                    }
                } else if (SurvivalItems.isWaterBottle(h) || h.getItem() == SurvivalItems.DRINKS[0]) {
                    if (!creative) {
                        h.shrink(1);
                        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                        if (!p.inventory.addItemStackToInventory(bottle)) {
                            p.dropItem(bottle, false);
                        }
                    }
                } else if (h.getItem() instanceof SurvivalItems.ItemFlask && SurvivalItems.ItemFlask.sips(h) >= 2) {
                    if (!creative) {
                        SurvivalItems.ItemFlask.set(h, SurvivalItems.ItemFlask.sips(h) - 2, SurvivalItems.ItemFlask.quality(h));
                    }
                } else {
                    this.msg(p, "\u00a77Fill the pot with water first (bucket, water bottle, purified water or 2 sips from a flask).");
                    return;
                }
                this.world.playSound(null, this.pos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 0.8f, 1.0f);
                this.setWater(true);
                return;
            }
            if (FoodBlocks.ingredient(h)) {
                if (this.ingredients.size() >= 4) {
                    this.msg(p, "\u00a77The pot is full (4 ingredients).");
                    return;
                }
                ItemStack one = h.copy();
                one.setCount(1);
                this.ingredients.add(one);
                if (!creative) {
                    h.shrink(1);
                }
                this.cook = 0;
                this.world.playSound(null, this.pos, SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.BLOCKS, 0.4f, 1.4f);
                this.markDirty();
                this.msg(p, "\u00a77Ingredients: " + this.ingredients.size() + "/4" + (this.ingredients.size() < 2 ? " \u00a78(at least 2)" : (this.heated() ? " \u00a76- cooking..." : " \u00a78- put fire, lava or magma under the pot")));
                return;
            }
            if (h.isEmpty() && p.isSneaking() && !this.ingredients.isEmpty()) {
                ItemStack back = this.ingredients.remove(this.ingredients.size() - 1);
                if (!p.inventory.addItemStackToInventory(back)) {
                    p.dropItem(back, false);
                }
                this.cook = 0;
                this.markDirty();
                return;
            }
            this.msg(p, "\u00a77Water + " + this.ingredients.size() + "/4 ingredients. " + (this.ingredients.size() < 2 ? "Add at least 2 foods (sugar, eggs, wheat, mushrooms and cocoa work too)." : (this.heated() ? "\u00a76Cooking " + this.cook * 100 / 200 + "%" : "Needs fire, lava or magma under it.")));
        }

        public void update() {
            if (this.world == null || this.world.isRemote || !this.water || this.result != null || this.ingredients.size() < 2) {
                return;
            }
            if (!this.heated()) {
                return;
            }
            ++this.cook;
            if (this.cook % 20 == 0) {
                this.markDirty();
            }
            if (this.cook % 10 == 0 && this.world instanceof WorldServer) {
                ((WorldServer)this.world).spawnParticle(EnumParticleTypes.CLOUD, (double)this.pos.getX() + 0.5, (double)this.pos.getY() + 0.7, (double)this.pos.getZ() + 0.5, 1, 0.15, 0.02, 0.15, 0.01, new int[0]);
            }
            if (this.cook >= 200) {
                this.finish();
            }
        }

        private void finish() {
            int i;
            int food = 0;
            int mask = 0;
            float sat = 0.0f;
            int[] per = new int[Food.GROUP.length];
            for (ItemStack s : this.ingredients) {
                int v = FoodBlocks.value(s);
                food += v;
                sat += s.getItem() instanceof ItemFood ? ((ItemFood)s.getItem()).getSaturationModifier(s) : 0.1f;
                int g = Food.groups(s);
                mask |= g;
                for (i = 0; i < per.length; ++i) {
                    if ((g & 1 << i) == 0) continue;
                    int n = i;
                    per[n] = per[n] + v;
                }
            }
            int n = this.ingredients.size();
            this.servings = n >= 4 ? 2 : 1;
            int groups = Integer.bitCount(mask);
            NBTTagCompound r = new NBTTagCompound();
            r.setInteger("food", Math.min(20, Math.round((float)food * 1.25f / (float)this.servings)));
            r.setFloat("sat", Math.min(1.2f, sat / (float)n * 1.3f));
            r.setInteger("g", mask);
            r.setInteger("buff", groups >= 3 ? 2 : (groups == 2 ? 1 : 0));
            int top = 0;
            for (i = 1; i < per.length; ++i) {
                if (per[i] <= per[top]) continue;
                top = i;
            }
            String[] names = new String[]{"Meat Stew", "Porridge", "Vegetable Soup", "Fruit Soup", "Sweet Pudding"};
            int[] recipe = FoodBlocks.recipe(this.ingredients, mask);
            if (recipe != null) {
                r.setString("name", RECIPE_NAME[recipe[0]]);
                r.setInteger("meal", recipe[1]);
                r.setInteger("tier", recipe[2]);
            } else {
                r.setString("name", groups == 0 ? "Thin Soup" : names[top]);
                r.setInteger("meal", groups == 0 ? 0 : Food.GROUP_MEAL[top]);
                r.setInteger("tier", groups == 0 ? 0 : 2);
            }
            this.result = r;
            this.ingredients.clear();
            this.cook = 0;
            this.water = false;
            this.markDirty();
            this.world.playSound(null, this.pos, SoundEvents.BLOCK_BREWING_STAND_BREW, SoundCategory.BLOCKS, 0.7f, 1.2f);
        }

        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            this.ingredients.clear();
            NBTTagList l = t.getTagList("in", 10);
            for (int i = 0; i < l.tagCount(); ++i) {
                this.ingredients.add(new ItemStack(l.getCompoundTagAt(i)));
            }
            this.water = t.getBoolean("water");
            this.cook = t.getInteger("cook");
            this.servings = t.getInteger("servings");
            this.result = t.hasKey("result") ? t.getCompoundTag("result") : null;
        }

        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            super.writeToNBT(t);
            NBTTagList l = new NBTTagList();
            for (ItemStack s : this.ingredients) {
                l.appendTag(s.writeToNBT(new NBTTagCompound()));
            }
            t.setTag("in", l);
            t.setBoolean("water", this.water);
            t.setInteger("cook", this.cook);
            t.setInteger("servings", this.servings);
            if (this.result != null) {
                t.setTag("result", this.result);
            }
            return t;
        }

        @Override
        public boolean shouldRefresh(World w, BlockPos pos, IBlockState oldState, IBlockState newState) {
            return oldState.getBlock() != newState.getBlock();
        }
    }

    public static class BlockPot
    extends Block
    implements ITileEntityProvider {
        public BlockPot() {
            super(Material.IRON);
            FoodBlocks.named(this, "cooking_pot");
            this.setHardness(2.0f);
            this.setResistance(5.0f);
            this.setSoundType(SoundType.METAL);
            this.setDefaultState(this.blockState.getBaseState().withProperty(FILLED, Boolean.valueOf(false)));
        }

        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer((Block)this, FILLED);
        }

        public IBlockState getStateFromMeta(int meta) {
            return this.getDefaultState().withProperty(FILLED, Boolean.valueOf(meta == 1));
        }

        public int getMetaFromState(IBlockState s) {
            return (Boolean)s.getValue(FILLED) != false ? 1 : 0;
        }

        public boolean isOpaqueCube(IBlockState s) {
            return false;
        }

        public boolean isFullCube(IBlockState s) {
            return false;
        }

        public BlockRenderLayer getBlockLayer() {
            return BlockRenderLayer.CUTOUT;
        }

        public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos pos) {
            return POT_BOX;
        }

        public TileEntity createNewTileEntity(World w, int meta) {
            return new TilePot();
        }

        public boolean onBlockActivated(World w, BlockPos pos, IBlockState state, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
            TileEntity te;
            if (hand != EnumHand.MAIN_HAND) {
                return true;
            }
            if (!w.isRemote && (te = w.getTileEntity(pos)) instanceof TilePot) {
                ((TilePot)te).use(p);
            }
            return true;
        }

        public void breakBlock(World w, BlockPos pos, IBlockState state) {
            TileEntity te = w.getTileEntity(pos);
            if (te instanceof TilePot) {
                TilePot pot = (TilePot)te;
                for (ItemStack s : pot.ingredients) {
                    InventoryHelper.spawnItemStack((World)w, (double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), (ItemStack)s);
                }
                if (pot.result != null && pot.servings > 0) {
                    for (int i = 0; i < pot.servings; ++i) {
                        ItemStack stew = new ItemStack(Food.STEW);
                        stew.setTagCompound(pot.result.copy());
                        InventoryHelper.spawnItemStack((World)w, (double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), (ItemStack)stew);
                    }
                }
            }
            super.breakBlock(w, pos, state);
        }
    }

    public static class TileIcebox
    extends TileEntity
    implements IInventory,
    ITickable {
        private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
        /** World time last counted, and time owed to the food (less than one 6000-tick step). */
        long last, credit;

        public void update() {
            if (this.world == null || this.world.isRemote || this.world.getTotalWorldTime() % 8000L != 3L) {
                return;
            }
            this.preserve(this.world.getTotalWorldTime());
        }

        /**
         * Food inside ages at a quarter speed: every 8000 ticks it gets 6000 back. Counted from the last visit,
         * so the box keeps working while its chunk is unloaded. Steps of 6000 keep stacks merging with fresh food.
         */
        void preserve(long now) {
            if (this.last <= 0L || this.last > now) {
                this.last = now;
                this.markDirty();
                return;
            }
            this.credit += (now - this.last) * 3L / 4L;
            this.last = now;
            int steps = (int) Math.min(10000L, this.credit / 6000L);
            this.credit -= steps * 6000L;
            this.markDirty();
            if (steps <= 0) {
                Food.merge(this.items, -1);
                return;
            }
            for (int i = 0; i < this.items.size(); ++i) {
                ItemStack s = this.items.get(i);
                long lf = Food.life(s);
                if (s.isEmpty() || lf <= 0L) continue;
                if (!s.hasTagCompound() || !s.getTagCompound().hasKey("ua_bb")) {
                    // first seen here: its clock starts now, nothing owed for the time before
                    Food.stamp(s, now, lf);
                    continue;
                }
                s.getTagCompound().setLong("ua_bb", s.getTagCompound().getLong("ua_bb") + steps * 6000L);
            }
            Food.merge(this.items, -1);
        }

        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            this.items = NonNullList.withSize(27, ItemStack.EMPTY);
            ItemStackHelper.loadAllItems((NBTTagCompound)t, this.items);
            this.last = t.getLong("last");
            this.credit = t.getLong("credit");
        }

        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            super.writeToNBT(t);
            ItemStackHelper.saveAllItems((NBTTagCompound)t, this.items);
            t.setLong("last", this.last);
            t.setLong("credit", this.credit);
            return t;
        }

        public int getSizeInventory() {
            return this.items.size();
        }

        public boolean isEmpty() {
            for (ItemStack s : this.items) {
                if (s.isEmpty()) continue;
                return false;
            }
            return true;
        }

        public ItemStack getStackInSlot(int i) {
            return this.items.get(i);
        }

        public ItemStack decrStackSize(int i, int n) {
            if (this.world != null && !this.world.isRemote) {
                // catch up first, so food taken right after the chunk loads gets its icebox time
                this.preserve(this.world.getTotalWorldTime());
            }
            ItemStack s = ItemStackHelper.getAndSplit(this.items, (int)i, (int)n);
            if (!s.isEmpty()) {
                this.markDirty();
            }
            return s;
        }

        public ItemStack removeStackFromSlot(int i) {
            return ItemStackHelper.getAndRemove(this.items, (int)i);
        }

        public void setInventorySlotContents(int i, ItemStack s) {
            this.items.set(i, s);
            if (s.getCount() > this.getInventoryStackLimit()) {
                s.setCount(this.getInventoryStackLimit());
            }
            this.markDirty();
        }

        public int getInventoryStackLimit() {
            return 64;
        }

        public boolean isUsableByPlayer(EntityPlayer p) {
            return this.world.getTileEntity(this.pos) == this && p.getDistanceSq((double)this.pos.getX() + 0.5, (double)this.pos.getY() + 0.5, (double)this.pos.getZ() + 0.5) <= 64.0;
        }

        public void openInventory(EntityPlayer p) {
        }

        public void closeInventory(EntityPlayer p) {
        }

        public boolean isItemValidForSlot(int i, ItemStack s) {
            return true;
        }

        public int getField(int id) {
            return 0;
        }

        public void setField(int id, int v) {
        }

        public int getFieldCount() {
            return 0;
        }

        public void clear() {
            this.items.clear();
        }

        public String getName() {
            return "Icebox";
        }

        public boolean hasCustomName() {
            return true;
        }

        public ITextComponent getDisplayName() {
            return new TextComponentString("Icebox");
        }
    }

    public static class BlockIcebox
    extends Block
    implements ITileEntityProvider {
        public BlockIcebox() {
            super(Material.WOOD);
            FoodBlocks.named(this, "icebox");
            this.setHardness(2.0f);
            this.setResistance(5.0f);
            this.setSoundType(SoundType.WOOD);
        }

        public TileEntity createNewTileEntity(World w, int meta) {
            return new TileIcebox();
        }

        public boolean onBlockActivated(World w, BlockPos pos, IBlockState state, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
            TileEntity te;
            if (!w.isRemote && (te = w.getTileEntity(pos)) instanceof TileIcebox) {
                ((TileIcebox)te).preserve(w.getTotalWorldTime());
                p.displayGUIChest((TileIcebox)te);
            }
            return true;
        }

        public void breakBlock(World w, BlockPos pos, IBlockState state) {
            TileEntity te = w.getTileEntity(pos);
            if (te instanceof TileIcebox) {
                InventoryHelper.dropInventoryItems((World)w, (BlockPos)pos, (IInventory)((TileIcebox)te));
            }
            super.breakBlock(w, pos, state);
        }
    }
}

