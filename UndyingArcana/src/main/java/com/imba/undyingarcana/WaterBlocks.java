package com.imba.undyingarcana;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.potion.PotionUtils;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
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

/**
 * The Water Dispenser: a jug on a stand with a tap. Any water goes in at the top, the filter inside cleans it sip by
 * sip, and clean water comes out of the tap. Without a filter it only stores water as it is.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class WaterBlocks {
    /** Sips the jug holds, and what the usual containers are worth. */
    static final int CAP = 24, BUCKET = 8, BOTTLE = 2;
    static final String[] FILTER = {"cloth_filter", "charcoal_filter", "relic_filter"};
    /** Sips a filter cleans before it is used up, and ticks it needs for each. */
    static final int[] LIFE = {24, 128, 512}, TICKS = {60, 30, 10};

    public static Block DISPENSER;
    public static final Item[] FILTERS = new Item[FILTER.length];

    static final PropertyDirection FACING = BlockHorizontal.FACING;
    static final PropertyInteger LEVEL = PropertyInteger.create("level", 0, 4);
    static final PropertyBool CLEAR = PropertyBool.create("clear");
    /** 0 none, else 1 + the filter's kind. */
    static final PropertyInteger FILTERED = PropertyInteger.create("filter", 0, FILTER.length);

    private WaterBlocks() {
    }

    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        DISPENSER = new BlockDispenser();
        DISPENSER.setCreativeTab(UndyingArcana.TAB);
        event.getRegistry().register(DISPENSER);
        GameRegistry.registerTileEntity(TileDispenser.class, new ResourceLocation("undyingarcana", "water_dispenser"));
    }

    public static void registerItems(List<Item> all) {
        ItemBlock ib = new ItemBlock(DISPENSER) {
            @Override
            @SideOnly(Side.CLIENT)
            public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
                tip.add("\u00a77Holds " + CAP + " sips. Fit a filter and it");
                tip.add("\u00a77turns any water into clean water.");
            }
        };
        ib.setRegistryName(DISPENSER.getRegistryName());
        all.add(ib);
        for (int i = 0; i < FILTER.length; ++i) {
            Item f = new ItemFilter(i);
            f.setRegistryName("undyingarcana", FILTER[i]);
            f.setUnlocalizedName("undyingarcana." + FILTER[i]);
            f.setCreativeTab(UndyingArcana.TAB);
            FILTERS[i] = f;
            all.add(f);
        }
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        reg(event, "water_dispenser", new ItemStack(DISPENSER), "GGG", "IHI", "PPP", 'G', "blockGlass", 'I', "ingotIron", 'H', Blocks.TRIPWIRE_HOOK, 'P', "plankWood");
        reg(event, FILTER[0], new ItemStack(FILTERS[0]), "SWS", "WDW", "SWS", 'S', "string", 'W', Blocks.WOOL, 'D', "sand");
        reg(event, FILTER[1], new ItemStack(FILTERS[1]), "ICI", "CFC", "ICI", 'I', "nuggetIron", 'C', new ItemStack(Items.COAL, 1, 1), 'F', FILTERS[0]);
        reg(event, FILTER[2], new ItemStack(FILTERS[2]), "GRG", "QFQ", "GRG", 'G', "nuggetGold", 'R', ModItems.RELIC_SHARD, 'Q', "gemQuartz", 'F', FILTERS[1]);
    }

    private static void reg(RegistryEvent.Register<IRecipe> event, String name, ItemStack out, Object... shape) {
        ShapedOreRecipe r = new ShapedOreRecipe(new ResourceLocation("undyingarcana", "water"), out, shape);
        r.setRegistryName(new ResourceLocation("undyingarcana", "wt_" + name));
        event.getRegistry().register(r);
    }

    static int left(ItemStack filter) {
        return filter.isEmpty() ? 0 : filter.getMaxDamage() - filter.getItemDamage();
    }

    public static class ItemFilter extends Item {
        public final int kind;

        public ItemFilter(int kind) {
            this.kind = kind;
            this.setMaxStackSize(1);
            this.setMaxDamage(LIFE[kind]);
            this.setNoRepair();
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            tip.add("\u00a79Cleans " + left(s) + "/" + LIFE[this.kind] + " sips");
            tip.add("\u00a77" + (this.kind == 2 ? "Also takes the salt out of sea water." : "Does not work on sea water."));
            tip.add("\u00a78Right-click a Water Dispenser to fit it.");
        }
    }

    public static class TileDispenser extends TileEntity implements ITickable {
        /** Sips waiting to be cleaned, their quality (1 dirty, 2 salty), and sips ready to drink. */
        int raw, rawQ = 1, clean, work;
        ItemStack filter = ItemStack.EMPTY;

        int total() {
            return this.raw + this.clean;
        }

        int kind() {
            return this.filter.getItem() instanceof ItemFilter ? ((ItemFilter) this.filter.getItem()).kind : -1;
        }

        /** Whether the fitted filter can clean the water that is waiting. */
        boolean works() {
            int k = this.kind();
            return k >= 0 && (this.rawQ < 2 || k == 2);
        }

        @Override
        public void update() {
            if (this.world == null || this.world.isRemote) {
                return;
            }
            if (this.raw <= 0 || !this.works()) {
                this.work = 0;
                return;
            }
            if (++this.work < TICKS[this.kind()]) {
                return;
            }
            this.work = 0;
            --this.raw;
            ++this.clean;
            if (left(this.filter) <= 1) {
                this.filter = ItemStack.EMPTY;
                this.sound(SoundEvents.ENTITY_ITEM_BREAK, 0.6f, 1.2f);
            } else {
                this.filter.setItemDamage(this.filter.getItemDamage() + 1);
            }
            this.changed();
        }

        void use(EntityPlayer p) {
            ItemStack h = p.getHeldItemMainhand();
            boolean creative = p.capabilities.isCreativeMode;
            Item it = h.getItem();
            if (it instanceof ItemFilter) {
                ItemStack old = this.filter;
                this.filter = h.copy();
                this.filter.setCount(1);
                if (!creative) {
                    h.shrink(1);
                }
                this.give(p, old);
                this.sound(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 0.8f, 1.2f);
                this.changed();
                this.status(p);
            } else if (it == Items.WATER_BUCKET) {
                if (this.room(p, BUCKET)) {
                    if (!creative) {
                        p.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.BUCKET));
                    }
                    this.pour(p, BUCKET, 1);
                }
            } else if (SurvivalItems.isWaterBottle(h) || it == SurvivalItems.DRINKS[0]) {
                if (this.room(p, BOTTLE)) {
                    if (!creative) {
                        h.shrink(1);
                        this.give(p, new ItemStack(Items.GLASS_BOTTLE));
                    }
                    this.pour(p, BOTTLE, it == SurvivalItems.DRINKS[0] ? 0 : 1);
                }
            } else if (it instanceof SurvivalItems.ItemFlask) {
                this.flask(p, h);
            } else if (it == Items.GLASS_BOTTLE) {
                int q = this.tap(p, BOTTLE);
                if (q == 2) {
                    this.msg(p, "\u00a7cSea water cannot be bottled. \u00a77Fit a Relic Filter to take the salt out.");
                } else if (q >= 0) {
                    this.draw(BOTTLE, q);
                    if (!creative) {
                        h.shrink(1);
                    }
                    this.give(p, q == 0 ? new ItemStack(SurvivalItems.DRINKS[0]) : PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM), PotionTypes.WATER));
                    this.sound(SoundEvents.ITEM_BOTTLE_FILL, 0.8f, 1.0f);
                    this.status(p);
                }
            } else if (h.isEmpty() && p.isSneaking()) {
                if (this.filter.isEmpty()) {
                    this.msg(p, "\u00a77There is no filter to take out.");
                    return;
                }
                this.give(p, this.filter);
                this.filter = ItemStack.EMPTY;
                this.sound(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 0.8f, 0.9f);
                this.changed();
            } else if (h.isEmpty() && p instanceof EntityPlayerMP && Survival.on(this.world) && Survival.thirst(p) < 20.0f && this.total() > 0) {
                int q = this.tap(p, 1);
                if (q >= 0) {
                    this.draw(1, q);
                    Survival.drink((EntityPlayerMP) p, q == 2 ? 1.0f : 3.0f, q == 2 ? 0.0f : 2.0f, q);
                    this.sound(SoundEvents.ENTITY_GENERIC_DRINK, 0.6f, 1.0f);
                    if (q == 0) {
                        this.status(p); // dirty water may have something more important to say
                    }
                }
            } else {
                this.status(p);
            }
        }

        /** A flask with dirty water is emptied into the jug; an empty or clean one is filled from the tap. */
        private void flask(EntityPlayer p, ItemStack h) {
            int have = SurvivalItems.ItemFlask.sips(h), q = SurvivalItems.ItemFlask.quality(h), cap = ((SurvivalItems.ItemFlask) h.getItem()).cap;
            if (have > 0 && q != 0) {
                int n = Math.min(have, CAP - this.total());
                if (this.room(p, 1)) {
                    SurvivalItems.ItemFlask.set(h, have - n, q);
                    this.pour(p, n, q);
                }
                return;
            }
            if (have >= cap) {
                this.status(p);
                return;
            }
            int from = this.tap(p, 1);
            if (from < 0) {
                return;
            }
            if (have > 0 && from != 0) {
                this.msg(p, "\u00a77Only dirty water is left, and your flask holds clean water.");
                return;
            }
            int n = Math.min(cap - have, from == 0 ? this.clean : this.raw);
            SurvivalItems.ItemFlask.set(h, have + n, from);
            this.draw(n, from);
            this.sound(SoundEvents.ITEM_BOTTLE_FILL, 0.8f, 1.0f);
            this.status(p);
        }

        private boolean room(EntityPlayer p, int n) {
            if (this.total() + n <= CAP) {
                return true;
            }
            this.msg(p, "\u00a77The jug is too full for that \u00a78(" + this.total() + "/" + CAP + " sips)\u00a77.");
            return false;
        }

        private void pour(EntityPlayer p, int n, int q) {
            if (q == 0) {
                this.clean += n;
            } else {
                this.rawQ = this.raw > 0 ? Math.max(this.rawQ, q) : q;
                this.raw += n;
            }
            this.sound(SoundEvents.ITEM_BUCKET_EMPTY, 0.8f, 1.1f);
            this.changed();
            this.status(p);
        }

        /** The quality of the next n sips from the tap, or -1 (and the player is told why) when it gives none. */
        private int tap(EntityPlayer p, int n) {
            if (this.clean >= n) {
                return 0;
            }
            if (this.raw >= n && !this.works()) {
                return this.rawQ;
            }
            this.msg(p, this.raw > 0 && this.works() ? "\u00a7bStill filtering... \u00a77" + this.clean + " clean, " + this.raw + " to go."
                    : "\u00a77Not enough water. Pour some in with a bucket, bottle or flask.");
            return -1;
        }

        private void draw(int n, int q) {
            if (q == 0) {
                this.clean -= n;
            } else {
                this.raw -= n;
            }
            this.changed();
        }

        private void status(EntityPlayer p) {
            String s = this.total() == 0 ? "\u00a77Empty" : "\u00a7b" + this.clean + " clean" + (this.raw > 0 ? (this.rawQ == 2 ? " \u00a7c" : " \u00a76") + this.raw + (this.rawQ == 2 ? " salty" : " dirty") : "");
            String f = this.filter.isEmpty() ? "\u00a76no filter" : this.raw > 0 && !this.works() ? "\u00a7cthis filter cannot clean sea water"
                    : "\u00a7a" + this.filter.getDisplayName() + " " + left(this.filter) + "/" + this.filter.getMaxDamage();
            this.msg(p, s + " \u00a77(" + this.total() + "/" + CAP + ") - " + f);
        }

        private void msg(EntityPlayer p, String s) {
            p.sendStatusMessage(new TextComponentString(s), true);
        }

        private void give(EntityPlayer p, ItemStack s) {
            if (!s.isEmpty() && !p.inventory.addItemStackToInventory(s)) {
                p.dropItem(s, false);
            }
        }

        private void sound(SoundEvent s, float vol, float pitch) {
            this.world.playSound(null, this.pos, s, SoundCategory.BLOCKS, vol, pitch);
        }

        private int look() {
            return (this.total() * 4 + CAP - 1) / CAP * 10 + (this.clean >= this.raw ? 5 : 0) + this.kind() + 1;
        }

        private int sent = -1;

        /** Saves, and tells the clients only when the block would look different. */
        private void changed() {
            this.markDirty();
            if (this.look() != this.sent) {
                this.sent = this.look();
                IBlockState s = this.world.getBlockState(this.pos);
                this.world.notifyBlockUpdate(this.pos, s, s, 2);
            }
        }

        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            this.raw = Math.max(0, Math.min(CAP, t.getInteger("raw")));
            this.clean = Math.max(0, Math.min(CAP - this.raw, t.getInteger("clean")));
            this.rawQ = t.getInteger("rawQ") == 2 ? 2 : 1;
            this.filter = t.hasKey("filter") ? new ItemStack(t.getCompoundTag("filter")) : ItemStack.EMPTY;
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            super.writeToNBT(t);
            t.setInteger("raw", this.raw);
            t.setInteger("clean", this.clean);
            t.setInteger("rawQ", this.rawQ);
            if (!this.filter.isEmpty()) {
                t.setTag("filter", this.filter.writeToNBT(new NBTTagCompound()));
            }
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
            this.readFromNBT(pkt.getNbtCompound());
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
    }

    public static class BlockDispenser extends Block implements ITileEntityProvider {
        private static final AxisAlignedBB BOX = new AxisAlignedBB(0.125, 0.0, 0.125, 0.875, 1.0, 0.875);

        public BlockDispenser() {
            super(Material.IRON);
            this.setRegistryName("undyingarcana", "water_dispenser");
            this.setUnlocalizedName("undyingarcana.water_dispenser");
            this.setHardness(1.5f);
            this.setResistance(5.0f);
            this.setSoundType(SoundType.GLASS);
            this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(LEVEL, 0).withProperty(CLEAR, false).withProperty(FILTERED, 0));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, FACING, LEVEL, CLEAR, FILTERED);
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
        public IBlockState getActualState(IBlockState s, IBlockAccess w, BlockPos pos) {
            TileEntity te = w.getTileEntity(pos);
            if (!(te instanceof TileDispenser)) {
                return s;
            }
            TileDispenser d = (TileDispenser) te;
            return s.withProperty(LEVEL, (d.total() * 4 + CAP - 1) / CAP).withProperty(CLEAR, d.clean >= d.raw).withProperty(FILTERED, d.kind() + 1);
        }

        @Override
        public IBlockState getStateForPlacement(World w, BlockPos pos, EnumFacing side, float hx, float hy, float hz, int meta, EntityLivingBase e, EnumHand hand) {
            return this.getDefaultState().withProperty(FACING, e.getHorizontalFacing().getOpposite());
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
            return side == EnumFacing.DOWN ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public BlockRenderLayer getBlockLayer() {
            return BlockRenderLayer.CUTOUT;
        }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState s, IBlockAccess w, BlockPos pos) {
            return BOX;
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return new TileDispenser();
        }

        @Override
        public boolean onBlockActivated(World w, BlockPos pos, IBlockState state, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
            if (hand == EnumHand.MAIN_HAND && !w.isRemote) {
                TileEntity te = w.getTileEntity(pos);
                if (te instanceof TileDispenser) {
                    ((TileDispenser) te).use(p);
                }
            }
            return true;
        }

        @Override
        public void breakBlock(World w, BlockPos pos, IBlockState state) {
            TileEntity te = w.getTileEntity(pos);
            if (te instanceof TileDispenser && !((TileDispenser) te).filter.isEmpty()) {
                InventoryHelper.spawnItemStack(w, pos.getX(), pos.getY(), pos.getZ(), ((TileDispenser) te).filter);
            }
            super.breakBlock(w, pos, state);
        }
    }
}
