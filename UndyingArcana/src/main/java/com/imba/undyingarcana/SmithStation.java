package com.imba.undyingarcana;

import java.util.Arrays;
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
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The three places a piece is forged at, all in the world: it heats on the coals of the forge, is struck on the anvil and
 * quenched in the barrel. Between them the player carries it. What has been done to a piece is kept in the piece.
 */
public final class SmithStation {
    static final int FORGE = 0, ANVIL = 1, BARREL = 2;
    static final String[] ID = {"smithing_forge", "smithing_anvil", "quenching_barrel"};
    static final Block[] BLOCKS = new Block[3];
    public static Item HAMMER, PIECE;

    /** Scales per second: the fire, the ring closing in (faster with each blow), the quench. */
    static final float HEAT_SPEED = 0.18f, RING_SPEED = 0.6f, QUENCH_SPEED = 0.28f;
    /** Seconds between two rings, and seconds hot metal takes to cool in the open. Below COLD it cannot be shaped. */
    static final float REST = 0.3f, COOL = 45.0f, COLD = 0.22f;
    static final int MAX_BATH = 8;

    private SmithStation() {
    }

    // ================================================================ the unfinished piece

    static NBTTagCompound data(ItemStack piece) {
        return piece.getOrCreateSubCompound("sm");
    }

    static ItemStack piece(int product, int tier, long seed) {
        ItemStack s = new ItemStack(PIECE);
        data(s).setInteger("p", product);
        data(s).setInteger("t", tier);
        data(s).setLong("s", seed);
        return s;
    }

    static boolean isPiece(ItemStack s) {
        return !s.isEmpty() && s.getItem() == PIECE && product(s) != null;
    }

    /** What it will be, or null for a piece with no (or broken) data. */
    static Item product(ItemStack s) {
        NBTTagCompound d = s.getSubCompound("sm");
        return d == null ? null : Smithing.item(d.getInteger("p"), d.getInteger("t"));
    }

    static Smithing.Work work(ItemStack s) {
        return new Smithing.Work(data(s).getLong("s"), data(s).getInteger("t"));
    }

    /** How well each blow so far was timed, in thousandths. */
    static int[] blows(ItemStack s) {
        NBTTagCompound d = s.getSubCompound("sm");
        return d == null ? new int[0] : d.getIntArray("b");
    }

    static boolean shaped(ItemStack s) {
        return blows(s).length >= Smithing.STRIKES;
    }

    /** Its heat in the open, 0..1: it cools from the moment it left the fire. */
    static float heat(ItemStack s, long now) {
        NBTTagCompound d = s.getSubCompound("sm");
        return d == null ? 0.0f : d.getFloat("h") * Math.max(0.0f, 1.0f - Math.max(0L, now - d.getLong("ht")) / (20.0f * COOL));
    }

    // ================================================================ what is in a station

    public static class Tile extends TileEntity {
        ItemStack piece = ItemStack.EMPTY;
        /** World time the present step began; every new step has a new beat. */
        long since;
        int beat;
        /** How well the last step went (-1: nothing to show), and a line to show over the station. */
        float last = -1.0f;
        String note = "";
        int bath, charges;
        /** Server: when it was last used, so that one click is not taken twice. */
        long used = -100L;
        /** Client: when the present step began on this machine's own clock. */
        long began;

        int kind() {
            Block b = this.getBlockType();
            return b == BLOCKS[ANVIL] ? ANVIL : b == BLOCKS[BARREL] ? BARREL : FORGE;
        }

        /** How far the present step is after so many seconds, 0..1. On the anvil a ring that was not used comes again. */
        float at(float secs) {
            if (this.piece.isEmpty()) {
                return 0.0f;
            }
            if (this.kind() != ANVIL) {
                return Math.max(0.0f, Math.min(1.0f, secs * (this.kind() == FORGE ? HEAT_SPEED : QUENCH_SPEED)));
            }
            int n = blows(this.piece).length;
            if (n >= Smithing.STRIKES) {
                return 0.0f;
            }
            Smithing.Work w = work(this.piece);
            float speed = RING_SPEED * (1.0f + 0.06f * n), end = Math.min(1.0f, w.strike[n] + 2.0f * w.half);
            return Math.max(0.0f, secs % (end / speed + REST) - REST) * speed;
        }

        float target() {
            Smithing.Work w = work(this.piece);
            return this.kind() == FORGE ? w.heat : this.kind() == BARREL ? w.quench : w.strike[Math.min(blows(this.piece).length, Smithing.STRIKES - 1)];
        }

        private void next(float last, String note) {
            this.last = last;
            this.note = note;
            this.since = this.world.getTotalWorldTime();
            ++this.beat;
            this.used = this.since;
            this.sync();
        }

        void sync() {
            this.markDirty();
            if (this.world != null && !this.world.isRemote) {
                IBlockState s = this.world.getBlockState(this.pos);
                this.world.notifyBlockUpdate(this.pos, s, s, 2);
            }
        }

        private static void say(EntityPlayer p, String s) {
            p.sendStatusMessage(new TextComponentString(s), true);
        }

        private void sound(String id, float volume, float pitch) {
            Fx.sound(this.world, this.pos.getX() + 0.5, this.pos.getY() + 1.0, this.pos.getZ() + 0.5, id, volume, pitch);
        }

        private void puff(EnumParticleTypes t, int n, double spread, double speed) {
            ((WorldServer) this.world).spawnParticle(t, this.pos.getX() + 0.5, this.pos.getY() + 1.1, this.pos.getZ() + 0.5, n, spread, 0.05, spread, speed);
        }

        /** Puts a new or half-made piece on the coals. A warm one goes on heating from where it is. */
        void lay(ItemStack piece) {
            long now = this.world.getTotalWorldTime();
            float h = this.kind() == FORGE ? heat(piece, now) : 0.0f;
            this.piece = piece;
            this.next(-1.0f, "");
            this.since = now - (long) (h / HEAT_SPEED * 20.0f);
            this.sync();
            this.sound(this.kind() == FORGE ? "minecraft:item.flintandsteel.use" : this.kind() == ANVIL ? "minecraft:block.metal.place" : "minecraft:block.fire.extinguish", 0.8f, this.kind() == FORGE ? 0.7f : 1.0f);
        }

        /** A plain right-click, on the server: putting things in, and taking out what needs no timing. */
        void use(EntityPlayerMP p) {
            if (this.world.getTotalWorldTime() - this.used < 6L) {
                return;
            }
            ItemStack held = p.getHeldItemMainhand();
            int kind = this.kind();
            if (this.piece.isEmpty() && isPiece(held)) {
                if (kind == BARREL && !shaped(held)) {
                    say(p, "\u00a7eStrike it on an anvil first (" + blows(held).length + "/" + Smithing.STRIKES + ").");
                } else if (kind != BARREL && shaped(held)) {
                    say(p, "\u00a7eIt has its shape: quench it in a barrel.");
                } else if (kind == ANVIL && heat(held, this.world.getTotalWorldTime()) < COLD) {
                    say(p, "\u00a7eIt is too cold to shape: heat it in a forge.");
                } else {
                    this.lay(held.splitStack(1));
                }
            } else if (kind == FORGE && this.piece.isEmpty()) {
                SkillNet.NET.sendTo(new SkillNet.MsgOpen(7, "{\"pos\":\"" + this.pos.toLong() + "\"}"), p);
            } else if (kind == ANVIL && !this.piece.isEmpty() && held.isEmpty()) {
                p.setHeldItem(EnumHand.MAIN_HAND, this.piece);
                this.piece = ItemStack.EMPTY;
                this.next(-1.0f, "");
            } else if (kind == BARREL && this.piece.isEmpty()) {
                this.fill(p, held);
            }
        }

        private void fill(EntityPlayerMP p, ItemStack held) {
            if (held.isEmpty()) {
                if (p.isSneaking() && this.charges > 0) {
                    this.charges = this.bath = 0;
                    this.sync();
                    this.sound("minecraft:item.bucket.empty", 0.8f, 1.0f);
                }
                return;
            }
            for (int q = 1; q < Smithing.QUENCH.length; ++q) {
                if (!Smithing.quenches(q, held)) {
                    continue;
                }
                int cost = Smithing.QUENCH_COUNT[q], add = held.getItem() == Items.WATER_BUCKET ? 4 : 1;
                if (this.charges > 0 && this.bath != q) {
                    say(p, "\u00a7eThere is " + Smithing.QUENCH[this.bath].toLowerCase() + " in it. Sneak and right-click with an empty hand to pour it out.");
                } else if (this.charges + add > MAX_BATH) {
                    say(p, "\u00a7eThe barrel is full.");
                } else if (held.getCount() < cost) {
                    say(p, "\u00a7eIt takes " + Smithing.QUENCH_NEED[q] + ".");
                } else {
                    this.bath = q;
                    this.charges += add;
                    if (!p.capabilities.isCreativeMode) {
                        ItemStack back = q != 1 ? ItemStack.EMPTY : new ItemStack(held.getItem() == Items.WATER_BUCKET ? Items.BUCKET : Items.GLASS_BOTTLE);
                        held.shrink(cost);
                        if (held.isEmpty()) {
                            p.setHeldItem(EnumHand.MAIN_HAND, back); // the empty bucket stays in the hand
                        } else {
                            Smithing.give(p, back);
                        }
                    }
                    this.used = this.world.getTotalWorldTime();
                    this.sync();
                    this.sound("minecraft:item.bucket.empty", 0.8f, 1.2f);
                    say(p, "\u00a7a" + Smithing.QUENCH[q] + " for " + this.charges + (this.charges == 1 ? " piece." : " pieces."));
                }
                return;
            }
        }

        /**
         * A timed click: taking it out of the fire, a blow, pulling it out of the barrel. The player's own game says how far the
         * step was when they clicked; a claim too far from the server's own clock is not believed.
         */
        void act(EntityPlayerMP p, float at) {
            long now = this.world.getTotalWorldTime();
            if (this.piece.isEmpty() || now - this.used < 4L) {
                return;
            }
            int kind = this.kind();
            ItemStack held = p.getHeldItemMainhand();
            float mine = this.at((now - this.since) / 20.0f);
            at = !(at >= 0.0f && at <= 1.0f) || kind != ANVIL && Math.abs(at - mine) > 0.2f ? mine : at;
            Smithing.Work w = work(this.piece);
            float acc = Smithing.accuracy(at, this.target(), w.half);
            NBTTagCompound d = data(this.piece);
            if (kind == ANVIL) {
                int[] b = blows(this.piece);
                if (held.getItem() != HAMMER || b.length >= Smithing.STRIKES) {
                    return;
                }
                if (heat(this.piece, now) < COLD) {
                    this.sound("minecraft:block.anvil.land", 0.4f, 0.5f);
                    say(p, "\u00a7eToo cold to shape: take it off and heat it again.");
                    this.used = now;
                    return;
                }
                b = Arrays.copyOf(b, b.length + 1);
                b[b.length - 1] = Math.round(acc * 1000.0f);
                d.setIntArray("b", b);
                held.damageItem(1, p);
                this.next(acc, "");
                this.sound("minecraft:block.anvil.land", 0.7f, acc >= 1.0f ? 1.3f + 0.06f * b.length : acc >= 0.6f ? 1.1f : 0.7f);
                this.puff(EnumParticleTypes.CRIT, 4 + Math.round(acc * 12.0f), 0.1, 0.35); // small and short: the next ring must be seen
                this.puff(EnumParticleTypes.FLAME, Math.round(acc * 3.0f), 0.1, 0.06);
                return;
            }
            if (!held.isEmpty()) {
                say(p, "\u00a7eYou need an empty hand to take it.");
                return;
            }
            ItemStack out = this.piece;
            this.piece = ItemStack.EMPTY;
            if (kind == FORGE) {
                d.setFloat("h", at);
                d.setLong("ht", now);
                d.setFloat("a", d.hasKey("a") ? Math.min(d.getFloat("a"), acc) : acc); // heating it again mends nothing
                p.setHeldItem(EnumHand.MAIN_HAND, out);
                this.next(acc, "");
                this.sound("minecraft:item.firecharge.use", 0.5f, 1.4f);
                this.puff(EnumParticleTypes.FLAME, 8, 0.15, 0.03);
                return;
            }
            int q = this.charges > 0 ? this.bath : 0;
            this.charges = Math.max(0, this.charges - 1);
            ItemStack made = Smithing.finish(p, out, acc, q);
            int quality = Gear.quality(made);
            this.next(acc, Gear.QUALITY_COLOR[quality] + "\u00a7l" + Gear.QUALITY[quality]);
            this.sound("minecraft:block.fire.extinguish", 0.6f, 1.2f);
            this.sound(quality >= 3 ? "minecraft:ui.toast.challenge_complete" : "minecraft:entity.player.levelup", 0.6f, quality >= 3 ? 1.1f : 1.4f);
            this.puff(EnumParticleTypes.CLOUD, 14, 0.2, 0.04);
            this.puff(quality >= 3 ? EnumParticleTypes.TOTEM : EnumParticleTypes.CRIT_MAGIC, 10 + quality * 12, 0.25, 0.35);
        }

        @Override
        public void readFromNBT(NBTTagCompound t) {
            super.readFromNBT(t);
            this.piece = t.hasKey("piece") ? new ItemStack(t.getCompoundTag("piece")) : ItemStack.EMPTY;
            this.since = t.getLong("since");
            this.bath = Math.max(0, Math.min(Smithing.QUENCH.length - 1, t.getInteger("bath")));
            this.charges = t.getInteger("charges");
            this.beat = t.getInteger("beat");
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            super.writeToNBT(t);
            if (!this.piece.isEmpty()) {
                t.setTag("piece", this.piece.writeToNBT(new NBTTagCompound()));
            }
            t.setLong("since", this.since);
            t.setInteger("bath", this.bath);
            t.setInteger("charges", this.charges);
            t.setInteger("beat", this.beat);
            return t;
        }

        @Override
        public NBTTagCompound getUpdateTag() {
            NBTTagCompound t = this.writeToNBT(new NBTTagCompound());
            t.setLong("age", this.world.getTotalWorldTime() - this.since);
            t.setFloat("last", this.last);
            t.setString("note", this.note);
            return t;
        }

        @Override
        public void handleUpdateTag(NBTTagCompound t) {
            int was = this.beat;
            boolean first = this.began == 0L;
            long old = this.since;
            this.readFromNBT(t);
            if (first || was != this.beat || old != this.since) {
                this.began = System.nanoTime() - t.getLong("age") * 50000000L;
                this.last = first ? -1.0f : t.getFloat("last"); // what happened before we came is no news
                this.note = first ? "" : t.getString("note");
            }
        }

        @Override
        public SPacketUpdateTileEntity getUpdatePacket() {
            return new SPacketUpdateTileEntity(this.pos, 0, this.getUpdateTag());
        }

        @Override
        public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
            this.handleUpdateTag(pkt.getNbtCompound());
        }

        float secs() {
            return (System.nanoTime() - this.began) / 1.0e9f;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public AxisAlignedBB getRenderBoundingBox() {
            return new AxisAlignedBB(this.pos).grow(1.0);
        }
    }

    // ================================================================ blocks

    public static class BlockStation extends Block implements ITileEntityProvider {
        static final PropertyDirection FACING = BlockHorizontal.FACING;
        private static final AxisAlignedBB[] BOX = {new AxisAlignedBB(0, 0, 0, 1, 0.8125, 1), new AxisAlignedBB(0.0625, 0, 0.0625, 0.9375, 0.9375, 0.9375), new AxisAlignedBB(0.0625, 0, 0.0625, 0.9375, 0.9375, 0.9375)};
        final int kind;

        BlockStation(int kind) {
            super(kind == BARREL ? Material.WOOD : kind == ANVIL ? Material.IRON : Material.ROCK);
            this.kind = kind;
            this.setHardness(2.5f);
            this.setResistance(15.0f);
            this.setSoundType(kind == BARREL ? SoundType.WOOD : kind == ANVIL ? SoundType.ANVIL : SoundType.STONE);
            this.setHarvestLevel(kind == BARREL ? "axe" : "pickaxe", 0);
            this.setLightLevel(kind == FORGE ? 0.85f : 0.0f);
            this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return new Tile();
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
            return BOX[this.kind];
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
        public boolean onBlockActivated(World w, BlockPos pos, IBlockState state, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
            TileEntity t = w.getTileEntity(pos);
            if (!w.isRemote && hand == EnumHand.MAIN_HAND && t instanceof Tile && p instanceof EntityPlayerMP) {
                if (Stats.on(w)) {
                    ((Tile) t).use((EntityPlayerMP) p);
                } else {
                    p.sendMessage(new TextComponentString("\u00a77This works in the new world (game rule uaBuilds)."));
                }
            }
            return true;
        }

        @Override
        public void breakBlock(World w, BlockPos pos, IBlockState state) {
            TileEntity t = w.getTileEntity(pos);
            if (t instanceof Tile && !((Tile) t).piece.isEmpty()) {
                InventoryHelper.spawnItemStack(w, pos.getX(), pos.getY(), pos.getZ(), ((Tile) t).piece);
            }
            super.breakBlock(w, pos, state);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void randomDisplayTick(IBlockState s, World w, BlockPos pos, java.util.Random r) {
            TileEntity t = w.getTileEntity(pos);
            boolean busy = t instanceof Tile && !((Tile) t).piece.isEmpty();
            double x = pos.getX() + 0.25 + r.nextFloat() * 0.5, z = pos.getZ() + 0.25 + r.nextFloat() * 0.5;
            if (this.kind == FORGE) {
                for (int i = 0; i < (busy ? 2 : 1); ++i) {
                    w.spawnParticle(EnumParticleTypes.FLAME, pos.getX() + 0.2 + r.nextFloat() * 0.6, pos.getY() + 0.68, pos.getZ() + 0.2 + r.nextFloat() * 0.6, 0.0, busy ? 0.03 : 0.005, 0.0);
                }
                w.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, x, pos.getY() + 0.9, z, 0.0, 0.03, 0.0);
                if (busy || r.nextInt(6) == 0) {
                    w.playSound(x, pos.getY() + 0.5, z, net.minecraft.init.SoundEvents.BLOCK_FIRE_AMBIENT, net.minecraft.util.SoundCategory.BLOCKS, 0.6f, 0.8f + r.nextFloat() * 0.5f, false);
                }
            } else if (this.kind == BARREL && busy) {
                w.spawnParticle(EnumParticleTypes.CLOUD, x, pos.getY() + 0.9, z, 0.0, 0.02, 0.0);
            }
        }
    }

    /** The unfinished piece: looks like what it will be, glowing with its heat (drawn by SmithClient). */
    public static class ItemPiece extends Item {
        @Override
        public String getItemStackDisplayName(ItemStack s) {
            Item it = product(s);
            return it == null ? super.getItemStackDisplayName(s) : "Unfinished " + new ItemStack(it).getDisplayName();
        }

        /** Its cooling is not a reason to show the hand taking it up again. */
        @Override
        public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slot) {
            return slot || a.getItem() != b.getItem();
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            if (!isPiece(s) || w == null) {
                return;
            }
            float h = heat(s, w.getTotalWorldTime());
            tip.add("\u00a77Heat: " + (h < COLD ? "\u00a78cold" : h < 0.5f ? "\u00a7cred" : "\u00a76glowing"));
            tip.add("\u00a77Blows: \u00a7f" + blows(s).length + "/" + Smithing.STRIKES);
            tip.add("\u00a7eNext: " + (shaped(s) ? "quench it in a Quenching Barrel" : h < COLD ? "heat it in a Smithing Forge" : "strike it on a Smithing Anvil"));
        }
    }

    // ================================================================ registration

    static void registerBlocks(RegistryEvent.Register<Block> event) {
        for (int i = 0; i < 3; ++i) {
            BLOCKS[i] = new BlockStation(i);
            BLOCKS[i].setRegistryName("undyingarcana", ID[i]);
            BLOCKS[i].setUnlocalizedName("undyingarcana." + ID[i]);
            BLOCKS[i].setCreativeTab(UndyingArcana.TAB);
            event.getRegistry().register(BLOCKS[i]);
        }
        GameRegistry.registerTileEntity(Tile.class, new ResourceLocation("undyingarcana", "smith_station"));
    }

    static void registerItems(List<Item> all) {
        for (Block b : BLOCKS) {
            ItemBlock ib = new ItemBlock(b);
            ib.setRegistryName(b.getRegistryName());
            all.add(ib);
        }
        HAMMER = new Item().setMaxStackSize(1).setMaxDamage(300).setFull3D().setCreativeTab(UndyingArcana.TAB);
        HAMMER.setRegistryName("undyingarcana", "smithing_hammer").setUnlocalizedName("undyingarcana.smithing_hammer");
        PIECE = new ItemPiece().setMaxStackSize(1);
        PIECE.setRegistryName("undyingarcana", "unfinished_piece").setUnlocalizedName("undyingarcana.unfinished_piece");
        all.add(HAMMER);
        all.add(PIECE);
    }
}
