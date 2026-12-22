package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.ShapedOreRecipe;

/** The Cutting Board with its knife, and the Frying Pan. */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class Kitchen {
    public static Block BOARD, PAN;
    public static Item KNIFE;

    private Kitchen() {
    }

    // ================================================================ cutting board

    /** Up to eight of one food, chopped by a few cuts of the knife. */
    public static class TileBoard extends FoodBlocks.TileCook {
        static final int PILE = 8, CHOPS = 4;
        int chops;

        ItemStack pile() {
            return this.ingredients.isEmpty() ? ItemStack.EMPTY : this.ingredients.get(0);
        }

        /** Meat, fish, vegetables, mushrooms and fruit; not eggs, sugar, grain, or dishes already made. */
        static boolean choppable(ItemStack s) {
            return FoodBlocks.ingredient(s) && s.getItem() != Items.EGG && (Food.groups(s) & (1 << Food.PROTEIN | 1 << Food.VEG | 1 << Food.FRUIT)) != 0
                    && (Food.groups(s) & 1 << Food.GRAIN) == 0;
        }

        @Override
        void use(EntityPlayer p) {
            boolean held = this.held();
            ItemStack h = p.getHeldItemMainhand(), pile = this.pile();
            if (pile.isEmpty()) {
                if (!choppable(h)) {
                    this.msg(p, "\u00a77Lay meat, fish, vegetables or fruit on it, then chop with a Kitchen Knife.");
                } else if (Food.cut(h)) {
                    this.msg(p, "\u00a77That is chopped already.");
                } else {
                    ItemStack in = h.copy();
                    in.setCount(Math.min(PILE, h.getCount()));
                    if (!p.capabilities.isCreativeMode) {
                        h.shrink(in.getCount());
                    }
                    this.ingredients.add(in);
                    this.chops = 0;
                    this.sound(SoundEvents.BLOCK_WOOD_PLACE, 0.5f, 1.4f);
                    this.sync();
                }
                return;
            }
            if (h.getItem() == KNIFE && !Food.cut(pile)) {
                if (held) {
                    return;
                }
                ++this.stirs;
                h.damageItem(1, p);
                this.sound(SoundEvents.BLOCK_WOOD_HIT, 0.9f, 1.3f + 0.1f * this.chops);
                if (++this.chops >= CHOPS) {
                    pile.setTagInfo(Food.CUT, new NBTTagByte((byte) 1));
                    this.msg(p, "\u00a7aChopped. \u00a77Take it with an empty hand.");
                }
                this.sync();
            } else if (h.isEmpty()) {
                if (held) {
                    return;
                }
                this.ingredients.clear();
                this.chops = 0;
                give(p, pile);
                this.sync();
            } else {
                this.msg(p, Food.cut(pile) ? "\u00a77Take the food with an empty hand." : "\u00a77Chop it with a Kitchen Knife, or take it back with an empty hand.");
            }
        }

        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            this.chops = t.getInteger("chops");
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            super.writeToNBT(t);
            t.setInteger("chops", this.chops);
            return t;
        }
    }

    // ================================================================ frying pan

    public static final String[] FRY_NAME = {"Bacon & Eggs", "Mushroom Omelette", "Pancakes", "Fish & Chips", "Caramel Apple", "Stir-Fry"};
    public static final String[] FRY_HINT = {"pork + egg", "egg + mushroom", "wheat + egg", "fish + potato", "apple + sugar", "meat + 2 vegetables, all chopped"};
    static final int[] FRY_MEAL = {Food.M_MIGHT, Food.M_FRESH, Food.M_FOCUS, Food.M_ENDURANCE, Food.M_SWIFT, Food.M_FEAST};

    /** Named dish for these ingredients: an index into FRY_NAME, or -1. */
    static int recipe(List<ItemStack> in) {
        boolean egg = FoodBlocks.any(in, Items.EGG);
        if (egg && FoodBlocks.any(in, Items.PORKCHOP, Items.COOKED_PORKCHOP)) {
            return 0;
        }
        if (egg && FoodBlocks.any(in, Item.getItemFromBlock(Blocks.BROWN_MUSHROOM), Item.getItemFromBlock(Blocks.RED_MUSHROOM))) {
            return 1;
        }
        if (egg && FoodBlocks.any(in, Items.WHEAT)) {
            return 2;
        }
        boolean fish = false;
        int meat = 0, veg = 0, cut = 0;
        for (ItemStack s : in) {
            int g = Food.groups(s);
            fish |= FoodBlocks.fish(s);
            meat += (g & 1 << Food.PROTEIN) != 0 && s.getItem() != Items.EGG ? 1 : 0;
            veg += (g & 1 << Food.VEG) != 0 ? 1 : 0;
            cut += Food.cut(s) ? 1 : 0;
        }
        if (meat >= 1 && veg >= 2 && cut == in.size()) {
            return 5;
        }
        if (fish && FoodBlocks.any(in, Items.POTATO, Items.BAKED_POTATO)) {
            return 3;
        }
        return FoodBlocks.any(in, Items.APPLE) && FoodBlocks.any(in, Items.SUGAR) ? 4 : -1;
    }

    /**
     * The Frying Pan: up to three foods, fried on one side and then, flipped, on the other. Each side has its own time at its
     * best. As with the pot, a gentle fire never burns it and a strong one is twice as fast but does.
     */
    public static class TilePan extends FoodBlocks.TileCook implements ITickable {
        static final int MAX = 3;
        /** Per side, in ticks over a gentle fire: the shortest it takes, how long it is at its best, and from there until it burns. */
        static final int BASE = 60, BEST = 60, BURN = 300;
        /** How far each side is, and which one is down. */
        final int[] done = new int[2];
        int down;
        boolean burnt;

        int need() {
            int n = 0;
            for (ItemStack s : this.ingredients) {
                n += FoodBlocks.toughness(s);
            }
            return BASE + n / 2;
        }

        boolean cooking() {
            return !this.burnt && !this.ingredients.isEmpty();
        }

        boolean ready() {
            return this.cooking() && Math.min(this.done[0], this.done[1]) >= this.need();
        }

        /** The side that is down is done and the other is not. */
        boolean wantsFlip() {
            return this.cooking() && this.done[this.down] >= this.need() && !this.ready();
        }

        /** 0..100. Both sides past their best, but not burnt, nothing added: 45. */
        int score() {
            float n = 45.0f + this.prepared();
            for (int d : this.done) {
                int over = d - this.need() - BEST;
                n += over <= 0 ? 20.0f : -25.0f * Math.min(1.0f, (float) over / BURN);
            }
            return Math.min(100, Math.round(n));
        }

        @Override
        void use(EntityPlayer p) {
            boolean held = this.held();
            ItemStack h = p.getHeldItemMainhand();
            if (this.burnt) {
                if (!h.isEmpty()) {
                    this.msg(p, "\u00a78It is burnt. \u00a77Scrape it out with an empty hand.");
                } else if (!held) {
                    this.sound(SoundEvents.BLOCK_GRAVEL_HIT, 0.8f, 1.2f);
                    this.empty();
                }
                return;
            }
            if (h.getItem() == Food.SALT_ITEM) {
                this.addSalt(p, h);
                return;
            }
            if (FoodBlocks.ingredient(h)) {
                if (this.ingredients.size() >= MAX) {
                    this.msg(p, "\u00a77The pan is full (3 foods).");
                } else if (this.cooking() && (this.done[1] > 0 || this.down == 1 || this.done[0] >= this.need())) {
                    this.msg(p, "\u00a77Too late to add anything.");
                } else {
                    ItemStack one = h.copy();
                    one.setCount(1);
                    this.ingredients.add(one);
                    if (!p.capabilities.isCreativeMode) {
                        h.shrink(1);
                    }
                    this.sound(this.heat() > 0 ? SoundEvents.BLOCK_FIRE_EXTINGUISH : SoundEvents.BLOCK_METAL_PLACE, 0.3f, 1.8f);
                    this.sync();
                    this.msg(p, "\u00a77In the pan: " + this.ingredients.size() + "/3" + (this.heat() > 0 ? "" : " \u00a78- put fire, lava, magma or a lit furnace under it"));
                }
                return;
            }
            if (this.ingredients.isEmpty()) {
                this.msg(p, "\u00a77Put 1-3 foods in the pan. Eggs, wheat, sugar and mushrooms work too.");
                return;
            }
            if (!h.isEmpty()) {
                this.msg(p, "\u00a77Flip it and take it out with an empty hand.");
                return;
            }
            if (held) {
                return;
            }
            if (p.isSneaking() && !this.ready()) {
                if (this.done[1] > 0 || this.done[0] >= this.need() / 4) {
                    this.msg(p, "\u00a77Too late to take anything out: it is cooking.");
                    return;
                }
                give(p, this.ingredients.remove(this.ingredients.size() - 1));
                this.done[0] = this.down = 0;
                this.salt &= !this.ingredients.isEmpty();
                this.sync();
            } else if (this.ready()) {
                ItemStack dish = this.dish();
                int q = dish.getTagCompound().getInteger("q");
                String name = dish.getDisplayName();
                give(p, dish);
                Tutorial.did(p, Tutorial.COOK);
                this.sound(SoundEvents.ENTITY_ITEM_PICKUP, 0.5f, 0.9f);
                this.msg(p, Food.QUALITY_COLOR[q] + name + " \u00a78- " + Food.QUALITY_COLOR[q] + Food.QUALITY[q]);
                this.empty();
            } else if (this.heat() == 0) {
                this.msg(p, "\u00a77Needs fire, lava, magma or a lit furnace under it.");
            } else {
                this.down ^= 1;
                ++this.stirs;
                this.sound(SoundEvents.BLOCK_FIRE_EXTINGUISH, 0.35f, 1.6f);
                this.sync();
            }
        }

        @Override
        public void update() {
            if (this.world == null || !this.cooking()) {
                return;
            }
            int heat = this.heat(), need = this.need(), was = this.done[this.down];
            if (heat == 0) {
                return;
            }
            // a gentle fire takes a side just past its best and then keeps it warm
            int now = this.done[this.down] = was + (heat == 2 ? 2 : was <= need + BEST ? 1 : 0);
            if (this.world.isRemote) {
                java.util.Random r = this.world.rand;
                boolean burning = heat == 2 && now > need + BEST;
                if (r.nextInt(burning ? 3 : heat == 2 ? 6 : 12) == 0) {
                    this.world.spawnParticle(burning ? EnumParticleTypes.SMOKE_LARGE : EnumParticleTypes.SMOKE_NORMAL, this.pos.getX() + 0.3 + r.nextDouble() * 0.4, this.pos.getY() + 0.2,
                            this.pos.getZ() + 0.3 + r.nextDouble() * 0.4, 0.0, 0.03, 0.0);
                }
                return;
            }
            if (was == now) {
                return;
            }
            if (was < need && now >= need) {
                this.sound(SoundEvents.BLOCK_LAVA_POP, 1.0f, 1.2f);
            }
            if (was <= need + BEST && now > need + BEST && heat == 2) {
                this.sound(SoundEvents.BLOCK_FIRE_EXTINGUISH, 0.4f, 0.7f);
            }
            if (now >= need + BEST + BURN) {
                this.empty();
                this.burnt = true;
                this.sound(SoundEvents.BLOCK_FIRE_EXTINGUISH, 0.8f, 0.6f);
                this.sync();
            } else if (now / 40 != was / 40) {
                this.sync();
            }
        }

        private void empty() {
            this.ingredients.clear();
            this.done[0] = this.done[1] = this.down = 0;
            this.salt = this.burnt = false;
            this.sync();
        }

        ItemStack dish() {
            int food = 0, mask = 0, n = this.ingredients.size(), q = FoodBlocks.TilePot.quality(this.score()), named = recipe(this.ingredients);
            float sat = 0.0f;
            for (ItemStack s : this.ingredients) {
                ItemStack d = FoodBlocks.done(s);
                food += s.getItem() == Items.EGG ? 4 : FoodBlocks.value(s);
                sat += d.getItem() instanceof ItemFood ? ((ItemFood) d.getItem()).getSaturationModifier(d) : 0.3f;
                mask |= Food.groups(s);
            }
            int top = FoodBlocks.mainGroup(this.ingredients), tier = top < 0 ? 0 : named >= 0 ? 3 : n >= 2 ? 2 : 1;
            NBTTagCompound r = new NBTTagCompound();
            r.setInteger("q", q);
            r.setInteger("food", Math.min(20, Math.round(food * 1.25f * (q == Food.Q_POOR ? 0.75f : 1.0f))));
            r.setFloat("sat", Math.min(1.2f, sat / n * 1.3f));
            r.setInteger("g", mask);
            r.setString("name", named >= 0 ? FRY_NAME[named] : this.plainName(Math.max(0, top)));
            r.setInteger("meal", named >= 0 ? FRY_MEAL[named] : top < 0 ? 0 : Food.GROUP_MEAL[top]);
            r.setInteger("tier", tier);
            ItemStack s = new ItemStack(Food.DISH);
            s.setTagCompound(r);
            return s;
        }

        private String plainName(int top) {
            if (this.ingredients.size() == 1) {
                ItemStack s = this.ingredients.get(0);
                if (s.getItem() == Items.EGG) {
                    return "Fried Egg";
                }
                if (s.getItem() == Items.BEEF || s.getItem() == Items.COOKED_BEEF) {
                    return "Seared Steak";
                }
                if (FoodBlocks.fish(s)) {
                    return "Fried Fish";
                }
            }
            return new String[]{"Fried Meat", "Fried Bread", "Fried Vegetables", "Fried Fruit", "Caramel"}[top];
        }

        @Override
        List<ItemStack> drops() {
            return this.ready() ? Collections.singletonList(this.dish()) : new ArrayList<ItemStack>(this.ingredients);
        }

        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            this.done[0] = t.getInteger("a");
            this.done[1] = t.getInteger("b");
            this.down = t.getInteger("down") & 1;
            this.burnt = t.getBoolean("burnt");
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            super.writeToNBT(t);
            t.setInteger("a", this.done[0]);
            t.setInteger("b", this.done[1]);
            t.setInteger("down", this.down);
            t.setBoolean("burnt", this.burnt);
            return t;
        }
    }

    // ================================================================ blocks

    public static class BlockKitchen extends Block implements ITileEntityProvider {
        static final PropertyDirection FACING = BlockHorizontal.FACING;
        private static final AxisAlignedBB BOARD_NS = new AxisAlignedBB(0.0625, 0, 0.1875, 0.9375, 0.125, 0.8125), BOARD_EW = new AxisAlignedBB(0.1875, 0, 0.0625, 0.8125, 0.125, 0.9375),
                PAN_BOX = new AxisAlignedBB(0.125, 0, 0.125, 0.875, 0.1875, 0.875);
        private final boolean pan;

        BlockKitchen(boolean pan) {
            super(pan ? Material.IRON : Material.WOOD);
            this.pan = pan;
            FoodBlocks.named(this, pan ? "frying_pan" : "cutting_board");
            this.setHardness(1.0f);
            this.setResistance(5.0f);
            this.setSoundType(pan ? SoundType.METAL : SoundType.WOOD);
            this.setCreativeTab(UndyingArcana.TAB);
            this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return this.pan ? new TilePan() : new TileBoard();
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, FACING);
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return this.getDefaultState().withProperty(FACING, EnumFacing.getHorizontal(meta & 3));
        }

        @Override
        public int getMetaFromState(IBlockState s) {
            return s.getValue(FACING).getHorizontalIndex();
        }

        @Override
        public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e, EnumHand hand) {
            return this.getDefaultState().withProperty(FACING, e.getHorizontalFacing().getOpposite());
        }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos pos) {
            return this.pan ? PAN_BOX : s.getValue(FACING).getAxis() == EnumFacing.Axis.Z ? BOARD_NS : BOARD_EW;
        }

        @Override
        public boolean isOpaqueCube(IBlockState s) {
            return false;
        }

        @Override
        public boolean isFullCube(IBlockState s) {
            return false;
        }

        @Override
        public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState s, BlockPos pos, EnumFacing side) {
            return BlockFaceShape.UNDEFINED;
        }

        @Override
        public BlockRenderLayer getBlockLayer() {
            return BlockRenderLayer.CUTOUT;
        }

        @Override
        public boolean onBlockActivated(World w, BlockPos pos, IBlockState state, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
            TileEntity t = w.getTileEntity(pos);
            if (!w.isRemote && hand == EnumHand.MAIN_HAND && t instanceof FoodBlocks.TileCook) {
                ((FoodBlocks.TileCook) t).use(p);
            }
            return true;
        }

        @Override
        public void breakBlock(World w, BlockPos pos, IBlockState state) {
            FoodBlocks.spill(w, pos);
            super.breakBlock(w, pos, state);
        }
    }

    // ================================================================ registration

    static void registerBlocks(RegistryEvent.Register<Block> event) {
        BOARD = new BlockKitchen(false);
        PAN = new BlockKitchen(true);
        event.getRegistry().registerAll(BOARD, PAN);
        GameRegistry.registerTileEntity(TileBoard.class, new ResourceLocation("undyingarcana", "cutting_board"));
        GameRegistry.registerTileEntity(TilePan.class, new ResourceLocation("undyingarcana", "frying_pan"));
    }

    static void registerItems(List<Item> all) {
        for (Block b : new Block[]{BOARD, PAN}) {
            ItemBlock ib = new ItemBlock(b);
            ib.setRegistryName(b.getRegistryName());
            all.add(ib);
        }
        KNIFE = new Item().setMaxStackSize(1).setMaxDamage(400).setFull3D().setCreativeTab(UndyingArcana.TAB);
        KNIFE.setRegistryName("undyingarcana", "kitchen_knife").setUnlocalizedName("undyingarcana.kitchen_knife");
        all.add(KNIFE);
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        recipe(event, new ItemStack(BOARD), "WWS", 'W', "slabWood", 'S', "stickWood");
        recipe(event, new ItemStack(PAN), "II ", "IIS", 'I', "ingotIron", 'S', "stickWood");
        recipe(event, new ItemStack(KNIFE), " I", "S ", 'I', "ingotIron", 'S', "stickWood");
    }

    private static void recipe(RegistryEvent.Register<IRecipe> event, ItemStack out, Object... in) {
        ShapedOreRecipe r = new ShapedOreRecipe(new ResourceLocation("undyingarcana", "food"), out, in);
        r.setRegistryName(new ResourceLocation("undyingarcana", "fd_" + out.getItem().getRegistryName().getResourcePath()));
        event.getRegistry().register(r);
    }
}
