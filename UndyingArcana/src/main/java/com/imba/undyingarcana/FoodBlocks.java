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
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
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

    static void spill(World w, BlockPos pos) {
        TileEntity te = w.getTileEntity(pos);
        if (te instanceof TileCook) {
            for (ItemStack s : ((TileCook)te).drops()) {
                InventoryHelper.spawnItemStack(w, pos.getX(), pos.getY(), pos.getZ(), s);
            }
        }
    }

    static void named(Block b, String name) {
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
        return it instanceof ItemFood && !(it instanceof ItemStew) && it != Food.SPOILED && it != Items.ROTTEN_FLESH && it != Items.SPIDER_EYE && it != Items.POISONOUS_POTATO;
    }

    /** The food as it is once cooked: the pot cooks raw meat and potatoes just as a furnace does. */
    static ItemStack done(ItemStack s) {
        ItemStack r = FurnaceRecipes.instance().getSmeltingResult(s);
        return s.getItem() instanceof ItemFood && r.getItem() instanceof ItemFood && ((ItemFood)r.getItem()).getHealAmount(r) > ((ItemFood)s.getItem()).getHealAmount(s) ? r : s;
    }

    static int value(ItemStack s) {
        s = FoodBlocks.done(s);
        return s.getItem() instanceof ItemFood ? ((ItemFood)s.getItem()).getHealAmount(s) : 1;
    }

    /** How long one ingredient takes, in ticks over a gentle fire: raw meat longest, then hard roots, cooked food least. Chopped it takes three fifths of that. */
    static int toughness(ItemStack s) {
        return Food.cut(s) ? FoodBlocks.whole(s) * 3 / 5 : FoodBlocks.whole(s);
    }

    private static int whole(ItemStack s) {
        if (Food.cooked(s)) {
            return 20;
        }
        Item it = s.getItem();
        if ((Food.groups(s) & 1 << Food.PROTEIN) != 0) {
            return 80;
        }
        return it == Items.POTATO || it == Items.CARROT || it == Items.BEETROOT ? 60 : 35;
    }

    /** The food group the pot has most of, or -1 if it has none. */
    static int mainGroup(List<ItemStack> in) {
        int[] per = new int[Food.GROUP.length];
        int top = 0;
        for (ItemStack s : in) {
            int g = Food.groups(s), v = FoodBlocks.value(s);
            for (int i = 0; i < per.length; ++i) {
                per[i] += (g & 1 << i) != 0 ? v : 0;
            }
        }
        for (int i = 1; i < per.length; ++i) {
            top = per[i] > per[top] ? i : top;
        }
        return per[top] > 0 ? top : -1;
    }

    public static final String[] RECIPE_NAME = {"Steak & Potatoes", "Chicken Soup", "Fisherman's Stew", "Fruit Compote", "Sweet Porridge", "Hunter's Feast", "Hearty Stew"};
    public static final String[] RECIPE_HINT = {"red meat + potato", "chicken + carrot", "fish + a vegetable", "2 fruits + sugar", "wheat or bread + sugar", "4 food groups", "3 food groups"};

    static boolean any(List<ItemStack> in, Item... items) {
        for (ItemStack s : in) {
            for (Item it : items) {
                if (s.getItem() == it) {
                    return true;
                }
            }
        }
        return false;
    }

    static boolean fish(ItemStack s) {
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

    /** A dish of the Cooking Pot, in a bowl, or of the Frying Pan, without one. */
    public static class ItemStew
    extends ItemFood {
        private final boolean bowl;

        public ItemStew(boolean bowl) {
            super(6, 0.6f, false);
            this.bowl = bowl;
        }

        public int getHealAmount(ItemStack s) {
            return s.hasTagCompound() ? s.getTagCompound().getInteger("food") : 6;
        }

        public float getSaturationModifier(ItemStack s) {
            return s.hasTagCompound() ? s.getTagCompound().getFloat("sat") : 0.6f;
        }

        public String getItemStackDisplayName(ItemStack s) {
            if (!s.hasTagCompound() || s.getTagCompound().getString("name").isEmpty()) {
                return super.getItemStackDisplayName(s);
            }
            int q = s.getTagCompound().getInteger("q");
            return (q == Food.Q_POOR ? "Poor " : q == Food.Q_PERFECT ? "Perfect " : "") + s.getTagCompound().getString("name");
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
            if (this.bowl) {
                Survival.drink(p, 2.0f, 1.0f, 0);
            }
        }

        public ItemStack onItemUseFinish(ItemStack s, World w, EntityLivingBase e) {
            super.onItemUseFinish(s, w, e);
            if (!this.bowl || e instanceof EntityPlayer && ((EntityPlayer)e).capabilities.isCreativeMode) {
                return s;
            }
            return new ItemStack(Items.BOWL);
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            if (!s.hasTagCompound()) {
                return;
            }
            if (s.getTagCompound().getBoolean("burnt")) {
                tip.add("\u00a78Food " + this.getHealAmount(s) + ". Burnt: no nutrition and no meal.");
                return;
            }
            int buff = s.getTagCompound().getInteger("buff"), q = Food.quality(s.getTagCompound().getInteger("q"));
            if (q > 0) {
                tip.add("\u00a77Quality: " + Food.QUALITY_COLOR[q] + Food.QUALITY[q]);
            }
            tip.add("\u00a77Food " + this.getHealAmount(s) + (this.bowl ? ", +2 thirst" : "") + ", nutrition x1.5");
            int meal = s.getTagCompound().getInteger("meal"), tier = Math.max(0, Math.min(3, s.getTagCompound().getInteger("tier")));
            if (meal > 0 && meal < Food.MEAL.length && tier > 0) {
                tip.add("\u00a7aWell Fed: " + Food.MEAL_COLOR[meal] + Food.MEAL[meal] + " \u00a78(" + Math.round(Food.TIER_TICKS[tier] * Food.QUALITY_TIME[q]) / 1200 + " min)");
                tip.add("\u00a78" + Food.mealText(meal, Food.TIER_POW[tier] * Food.QUALITY_POW[q]));
            }
            if (buff >= 2) {
                tip.add("\u00a7aRegeneration 15s, Absorption 2 min");
            } else if (buff == 1) {
                tip.add("\u00a7aAbsorption 1 min");
            }
        }
    }

    /** Something food is prepared on: what lies on it, how it reaches the client, and what the Cooking Pot, the Frying Pan and the Cutting Board share. */
    abstract static class TileCook
    extends TileEntity {
        final List<ItemStack> ingredients = new ArrayList<ItemStack>();
        boolean salt;
        /** How often it was stirred, flipped or chopped: one more tells the client to show it. */
        int stirs;
        /** Server: world time of the last click. A held button is one stir, not one every four ticks. */
        long clicked = -100L;
        /** Client: when that last happened, on this machine's own clock. */
        long swirl;

        void msg(EntityPlayer p, String s) {
            p.sendStatusMessage(new TextComponentString(s), true);
        }

        void sync() {
            this.markDirty();
            if (this.world != null && !this.world.isRemote) {
                IBlockState s = this.world.getBlockState(this.pos);
                this.world.notifyBlockUpdate(this.pos, s, s, 2);
            }
        }

        void sound(net.minecraft.util.SoundEvent e, float volume, float pitch) {
            this.world.playSound(null, this.pos, e, SoundCategory.BLOCKS, volume, pitch);
        }

        /** To be asked once per click: is this the button still held down from the last one? */
        boolean held() {
            long now = this.world.getTotalWorldTime();
            boolean held = now - this.clicked < 6L;
            this.clicked = now;
            return held;
        }

        static void give(EntityPlayer p, ItemStack s) {
            if (!p.inventory.addItemStackToInventory(s)) {
                p.dropItem(s, false);
            }
        }

        /** The fire under it: 0 none, 1 gentle, 2 strong. */
        int heat() {
            Block k = this.world.getBlockState(this.pos.down()).getBlock();
            return k == Blocks.FIRE || k == Blocks.LAVA || k == Blocks.FLOWING_LAVA ? 2 : k == Blocks.MAGMA || k == Blocks.LIT_FURNACE ? 1 : 0;
        }

        boolean seasoned() {
            for (ItemStack s : this.ingredients) {
                if (s.hasTagCompound() && s.getTagCompound().getBoolean(Food.SALT)) {
                    return true;
                }
            }
            return this.salt;
        }

        /** What salt, chopping and freshness do to the score of a dish. */
        float prepared() {
            float stale = 0.0f, cut = 0.0f;
            for (ItemStack s : this.ingredients) {
                float f = Food.freshness(s, this.world.getTotalWorldTime());
                stale += f < 0.0f ? 0.0f : Math.max(0.0f, 1.0f - 2.0f * f);
                cut += Food.cut(s) ? 1.0f : 0.0f;
            }
            return (this.seasoned() ? 10.0f : 0.0f) + (10.0f * cut - 40.0f * stale) / Math.max(1, this.ingredients.size());
        }

        void addSalt(EntityPlayer p, ItemStack h) {
            if (this.ingredients.isEmpty()) {
                this.msg(p, "\u00a77Put some food in before the salt.");
            } else if (this.seasoned()) {
                this.msg(p, "\u00a77It is salty enough.");
            } else {
                this.salt = true;
                if (!p.capabilities.isCreativeMode) {
                    h.shrink(1);
                }
                this.sound(SoundEvents.BLOCK_SAND_PLACE, 0.5f, 1.6f);
                this.sync();
                this.msg(p, "\u00a7aSalted.");
            }
        }

        abstract void use(EntityPlayer p);

        /** The block is broken: what falls out. */
        List<ItemStack> drops() {
            return this.ingredients;
        }

        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            this.ingredients.clear();
            NBTTagList l = t.getTagList("in", 10);
            for (int i = 0; i < l.tagCount(); ++i) {
                this.ingredients.add(new ItemStack(l.getCompoundTagAt(i)));
            }
            this.salt = t.getBoolean("salt");
            this.stirs = t.getInteger("stirs");
        }

        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            super.writeToNBT(t);
            NBTTagList l = new NBTTagList();
            for (ItemStack s : this.ingredients) {
                l.appendTag(s.writeToNBT(new NBTTagCompound()));
            }
            t.setTag("in", l);
            t.setBoolean("salt", this.salt);
            t.setInteger("stirs", this.stirs);
            return t;
        }

        @Override
        public NBTTagCompound getUpdateTag() {
            return this.writeToNBT(new NBTTagCompound());
        }

        @Override
        public SPacketUpdateTileEntity getUpdatePacket() {
            return new SPacketUpdateTileEntity(this.pos, 0, this.getUpdateTag());
        }

        @Override
        public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
            int was = this.stirs;
            this.readFromNBT(pkt.getNbtCompound());
            if (this.stirs > was) {
                this.swirl = System.nanoTime();
            }
        }

        @Override
        public boolean shouldRefresh(World w, BlockPos pos, IBlockState oldState, IBlockState newState) {
            return oldState.getBlock() != newState.getBlock();
        }
    }

    /**
     * The Cooking Pot. Two or more ingredients in water over a fire cook for as long as they need. It wants stirring twice on
     * the way, may be salted, and is at its best for a while after it is done. The first bowl settles how well it was made.
     * Over a gentle fire (magma, a lit furnace) it can be left alone: it stays warm and comes out plain. A strong fire (fire,
     * lava) is twice as fast, but burns a dish nobody takes off.
     */
    public static class TilePot
    extends TileCook
    implements ITickable {
        static final int MAX = 4, STIRS = 2;
        /** All in ticks over a gentle fire: the shortest a dish takes, how long it is at its best, and from there until it burns. */
        static final int BASE = 200, BEST = 160, BURN = 800;
        boolean water;
        int cook;
        int servings;
        NBTTagCompound result;
        /** Which of the stirs were made in time (a bit each), and how often it was stirred for nothing. */
        int stirred, fuss;
        /** The main food group of the finished dish, for its colour; -1 for none. */
        int dish = -1;
        private void setWater(boolean on) {
            this.water = on;
            IBlockState s = this.world.getBlockState(this.pos);
            if (s.getBlock() == POT && (Boolean)s.getValue(FILLED) != on) {
                this.world.setBlockState(this.pos, s.withProperty(FILLED, Boolean.valueOf(on)), 3);
            }
            this.sync();
        }

        boolean cooking() {
            return this.water && this.result == null && this.ingredients.size() >= 2;
        }

        int need() {
            int n = BASE;
            for (ItemStack s : this.ingredients) {
                n += FoodBlocks.toughness(s);
            }
            return n;
        }

        boolean ready() {
            return this.cooking() && this.cook >= this.need();
        }

        /** Half the time a stir is good for, and the middle of the i-th one. */
        static int stirHalf(int need) {
            return Math.min(50, need / 8);
        }

        static int stirAt(int need, int i) {
            return need * (i + 1) / (STIRS + 1);
        }

        /** The stir it wants right now, or -1. */
        int wants() {
            int need = this.need();
            for (int i = 0; i < STIRS; ++i) {
                if ((this.stirred & 1 << i) == 0 && Math.abs(this.cook - stirAt(need, i)) <= stirHalf(need)) {
                    return i;
                }
            }
            return -1;
        }

        /** 0..100. Left alone over a gentle fire, with food that is still fresh: 50. */
        int score() {
            int need = this.need(), over = this.cook - need - BEST;
            return Math.min(100, Math.round(50.0f + 10.0f * Integer.bitCount(this.stirred) + (over <= 0 ? 20.0f : -30.0f * Math.min(1.0f, (float)over / BURN)) + this.prepared()
                    - 5.0f * Math.min(3, this.fuss)));
        }

        static int quality(int score) {
            return score >= 95 ? Food.Q_PERFECT : score >= 70 ? Food.Q_GOOD : score >= 40 ? Food.Q_PLAIN : Food.Q_POOR;
        }

        @Override
        void use(EntityPlayer p) {
            boolean held = this.held();
            ItemStack h = p.getHeldItemMainhand();
            boolean creative = p.capabilities.isCreativeMode;
            if (h.getItem() == Items.BOWL && this.ready()) {
                this.finish();
            }
            if (this.result != null) {
                boolean burnt = this.result.getBoolean("burnt");
                if (h.getItem() == Items.BOWL) {
                    if (!creative) {
                        h.shrink(1);
                    }
                    ItemStack stew = new ItemStack(Food.STEW);
                    stew.setTagCompound(this.result.copy());
                    if (!p.inventory.addItemStackToInventory(stew)) {
                        p.dropItem(stew, false);
                    }
                    this.sound(SoundEvents.ITEM_BOTTLE_FILL, 0.8f, 0.8f);
                    if (!burnt) {
                        int q = Food.quality(this.result.getInteger("q"));
                        this.msg(p, Food.QUALITY_COLOR[q] + stew.getDisplayName() + (q > 0 ? " \u00a78- " + Food.QUALITY_COLOR[q] + Food.QUALITY[q] : ""));
                        Quests.recordAction(p, "cook_stew", 1);
                    }
                    if (--this.servings <= 0) {
                        this.empty();
                    } else {
                        this.sync();
                    }
                } else if (burnt && h.isEmpty() && p.isSneaking()) {
                    this.sound(SoundEvents.ITEM_BUCKET_EMPTY, 0.8f, 0.8f);
                    this.empty();
                } else if (burnt) {
                    this.msg(p, "\u00a78It is burnt. \u00a77Sneak and right-click with an empty hand to throw it out.");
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
                this.sound(SoundEvents.ITEM_BUCKET_EMPTY, 0.8f, 1.0f);
                this.setWater(true);
                return;
            }
            if (this.ready()) {
                this.msg(p, "\u00a7aIt is done: \u00a77take it with a bowl.");
                return;
            }
            if (FoodBlocks.ingredient(h)) {
                if (this.ingredients.size() >= MAX) {
                    this.msg(p, "\u00a77The pot is full (4 ingredients).");
                    return;
                }
                ItemStack one = h.copy();
                one.setCount(1);
                this.ingredients.add(one);
                if (!creative) {
                    h.shrink(1);
                }
                this.sound(SoundEvents.ENTITY_GENERIC_SPLASH, 0.4f, 1.4f);
                this.sync();
                this.msg(p, "\u00a77Ingredients: " + this.ingredients.size() + "/4" + (this.ingredients.size() < 2 ? " \u00a78(at least 2)" : (this.heat() > 0 ? " \u00a76- cooking..." : " \u00a78- put fire, lava, magma or a lit furnace under the pot")));
                return;
            }
            if (h.getItem() == Food.SALT_ITEM) {
                this.addSalt(p, h);
                return;
            }
            if (h.isEmpty() && p.isSneaking() && !this.ingredients.isEmpty()) {
                if (this.cooking() && this.cook >= this.need() / 4) {
                    this.msg(p, "\u00a77Too late to take anything out: it is cooking.");
                    return;
                }
                ItemStack back = this.ingredients.remove(this.ingredients.size() - 1);
                if (!p.inventory.addItemStackToInventory(back)) {
                    p.dropItem(back, false);
                }
                this.cook = this.stirred = this.fuss = 0;
                this.sync();
                return;
            }
            if (h.isEmpty() && this.cooking() && this.heat() > 0) {
                if (!held) {
                    this.stir(p);
                }
                return;
            }
            this.msg(p, "\u00a77Water + " + this.ingredients.size() + "/4 ingredients. " + (this.ingredients.size() < 2 ? "Add at least 2 foods (sugar, eggs, wheat, mushrooms and cocoa work too)." : (this.heat() > 0 ? "\u00a76Cooking " + this.cook * 100 / this.need() + "%" : "Needs fire, lava, magma or a lit furnace under it.")));
        }

        private void stir(EntityPlayer p) {
            int i = this.wants();
            if (i >= 0) {
                this.stirred |= 1 << i;
            } else {
                ++this.fuss;
            }
            ++this.stirs;
            this.sound(SoundEvents.ENTITY_GENERIC_SWIM, 0.35f, i >= 0 ? 1.5f : 0.9f);
            this.msg(p, i >= 0 ? "\u00a7aWell stirred." : "\u00a7eIt did not need stirring. \u00a77Wait until it bubbles up.");
            this.sync();
        }

        public void update() {
            if (this.world == null || !this.cooking()) {
                return;
            }
            int heat = this.heat(), need = this.need(), was = this.cook;
            if (heat == 0) {
                return;
            }
            // a gentle fire takes it just past its best and then keeps it warm
            this.cook += heat == 2 ? 2 : was <= need + BEST ? 1 : 0;
            if (this.world.isRemote) {
                this.steam(heat, need);
                return;
            }
            if (was == this.cook) {
                return;
            }
            for (int i = 0; i < STIRS; ++i) {
                int from = stirAt(need, i) - stirHalf(need);
                if (was < from && this.cook >= from) {
                    this.sound(SoundEvents.BLOCK_LAVA_POP, 1.0f, 0.7f);
                }
            }
            if (was < need && this.cook >= need) {
                this.sound(SoundEvents.BLOCK_BREWING_STAND_BREW, 0.7f, 1.2f);
            }
            if (was <= need + BEST && this.cook > need + BEST && heat == 2) {
                this.sound(SoundEvents.BLOCK_FIRE_EXTINGUISH, 0.4f, 0.7f);
            }
            if (this.cook >= need + BEST + BURN) {
                this.burn();
            } else if (this.cook / 40 != was / 40) {
                this.sync();
            }
        }

        /** Client: steam, more of it over a strong fire, splashes when it wants stirring, smoke once it catches. */
        private void steam(int heat, int need) {
            java.util.Random r = this.world.rand;
            double x = this.pos.getX() + 0.3 + r.nextDouble() * 0.4, y = this.pos.getY() + 0.55, z = this.pos.getZ() + 0.3 + r.nextDouble() * 0.4;
            boolean burning = heat == 2 && this.cook > need + BEST;
            if (r.nextInt(heat == 2 ? 5 : 12) == 0) {
                this.world.spawnParticle(burning ? EnumParticleTypes.SMOKE_LARGE : EnumParticleTypes.CLOUD, x, y, z, 0.0, 0.03, 0.0);
            }
            if (r.nextInt(this.wants() >= 0 ? 2 : heat == 2 ? 8 : 20) == 0) {
                this.world.spawnParticle(EnumParticleTypes.WATER_SPLASH, x, y, z, 0.0, 0.05, 0.0);
            }
        }

        private void burn() {
            NBTTagCompound r = new NBTTagCompound();
            r.setString("name", "Burnt Stew");
            r.setBoolean("burnt", true);
            r.setInteger("food", 2);
            r.setFloat("sat", 0.1f);
            this.serve(r, 1);
            this.dish = -1;
            this.sound(SoundEvents.BLOCK_FIRE_EXTINGUISH, 0.8f, 0.6f);
            this.sync();
        }

        /** Puts the finished dish in the pot. */
        private void serve(NBTTagCompound r, int servings) {
            this.dish = FoodBlocks.mainGroup(this.ingredients);
            this.result = r;
            this.servings = servings;
            this.ingredients.clear();
            this.cook = this.stirred = this.fuss = 0;
            this.salt = false;
            this.water = false;
        }

        /** Eaten up or thrown out. */
        private void empty() {
            this.result = null;
            this.servings = 0;
            this.dish = -1;
            this.setWater(false);
        }

        void finish() {
            int food = 0;
            int mask = 0;
            float sat = 0.0f;
            for (ItemStack s : this.ingredients) {
                ItemStack d = FoodBlocks.done(s);
                food += FoodBlocks.value(s);
                sat += d.getItem() instanceof ItemFood ? ((ItemFood)d.getItem()).getSaturationModifier(d) : 0.1f;
                mask |= Food.groups(s);
            }
            int n = this.ingredients.size(), servings = n >= MAX ? 2 : 1, groups = Integer.bitCount(mask), top = Math.max(0, FoodBlocks.mainGroup(this.ingredients)), q = quality(this.score());
            NBTTagCompound r = new NBTTagCompound();
            r.setInteger("q", q);
            r.setInteger("food", Math.min(20, Math.round((float)food * 1.25f / (float)servings * (q == Food.Q_POOR ? 0.75f : 1.0f))));
            r.setFloat("sat", Math.min(1.2f, sat / (float)n * 1.3f));
            r.setInteger("g", mask);
            r.setInteger("buff", groups >= 3 ? 2 : (groups == 2 ? 1 : 0));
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
            this.serve(r, servings);
            this.sync();
        }

        @Override
        List<ItemStack> drops() {
            if (this.ready()) {
                this.finish();
            }
            List<ItemStack> l = new ArrayList<ItemStack>(this.ingredients);
            for (int i = 0; this.result != null && i < this.servings; ++i) {
                ItemStack stew = new ItemStack(Food.STEW);
                stew.setTagCompound(this.result.copy());
                l.add(stew);
            }
            return l;
        }

        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            this.water = t.getBoolean("water");
            this.cook = t.getInteger("cook");
            this.stirred = t.getInteger("stirred");
            this.fuss = t.getInteger("fuss");
            this.dish = t.hasKey("dish") ? t.getInteger("dish") : -1;
            this.servings = t.getInteger("servings");
            this.result = t.hasKey("result") ? t.getCompoundTag("result") : null;
        }

        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            super.writeToNBT(t);
            t.setBoolean("water", this.water);
            t.setInteger("cook", this.cook);
            t.setInteger("stirred", this.stirred);
            t.setInteger("fuss", this.fuss);
            t.setInteger("dish", this.dish);
            t.setInteger("servings", this.servings);
            if (this.result != null) {
                t.setTag("result", this.result);
            }
            return t;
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
            FoodBlocks.spill(w, pos);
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

