package com.imba.undyingarcana;

import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Gate blocks (portal, frame, rune door, exit pad) and items (Gate Key, Gate Compass). */
final class GateBlocks {
    static final String[] RANK = {"E", "D", "C", "B", "A", "S"};
    static final int[] RGB = {0xA8A8B0, 0x4CD964, 0x3C8CFF, 0xA25CFF, 0xFF9A2A, 0xFF3838};
    static final String[] COL = {"§7", "§a", "§9", "§5", "§6", "§c"};
    static final int[] RANK_EL = {Fx.STEEL, Fx.POISON, Fx.ICE, Fx.ARCANE, Fx.FIRE, Fx.BLOOD};

    static Portal PORTAL;
    static Block FRAME;
    static Block RUNE_DOOR;
    static Exit EXIT;
    static ThemedBlock DUNGEON_BRICK;
    static ThemedBlock DUNGEON_RUNE;
    static ShrineCore SHRINE_CORE;
    static Key KEY;
    static Compass COMPASS;

    private GateBlocks() {
    }

    static String rank(int r) {
        return COL[Math.max(0, Math.min(5, r))] + RANK[Math.max(0, Math.min(5, r))];
    }

    static void registerBlocks(RegistryEvent.Register<Block> event) {
        PORTAL = name(new Portal(), "gate_portal");
        FRAME = name(new InvisibleSolid(Material.ROCK, MapColor.BLACK, 0.0f), "gate_frame");
        RUNE_DOOR = name(new InvisibleSolid(Material.ROCK, MapColor.PURPLE, 0.65f), "rune_door");
        EXIT = name(new Exit(), "gate_exit");
        DUNGEON_BRICK = name(new ThemedBlock(Material.ROCK, MapColor.STONE, 0.0f), "dungeon_brick");
        DUNGEON_RUNE = name(new ThemedBlock(Material.ROCK, MapColor.GOLD, 0.92f), "dungeon_rune");
        SHRINE_CORE = name(new ShrineCore(), "shrine_core");
        event.getRegistry().registerAll(PORTAL, FRAME, RUNE_DOOR, EXIT, DUNGEON_BRICK, DUNGEON_RUNE, SHRINE_CORE);
    }

    static IBlockState brick(int theme) {
        return DUNGEON_BRICK.getDefaultState().withProperty(ThemedBlock.THEME, Math.max(0, Math.min(7, theme)));
    }

    static IBlockState rune(int theme) {
        return DUNGEON_RUNE.getDefaultState().withProperty(ThemedBlock.THEME, Math.max(0, Math.min(7, theme)));
    }

    static IBlockState shrine(int kind) {
        return SHRINE_CORE.getDefaultState().withProperty(ShrineCore.KIND, Math.max(0, Math.min(1, kind)));
    }

    static void registerItems(List<Item> all) {
        KEY = new Key();
        KEY.setRegistryName("undyingarcana", "gate_key");
        KEY.setUnlocalizedName("undyingarcana.gate_key");
        KEY.setCreativeTab(UndyingArcana.TAB);
        all.add(KEY);
        COMPASS = new Compass();
        COMPASS.setRegistryName("undyingarcana", "gate_compass");
        COMPASS.setUnlocalizedName("undyingarcana.gate_compass");
        COMPASS.setCreativeTab(UndyingArcana.TAB);
        all.add(COMPASS);
    }

    private static <T extends Block> T name(T b, String id) {
        b.setRegistryName("undyingarcana", id);
        b.setUnlocalizedName("undyingarcana." + id);
        return b;
    }

    /** Unbreakable solid blocks: the gate frame and the rune doors that seal dungeon rooms. */
    static class Solid extends Block {
        Solid(Material m, MapColor c, float light) {
            super(m, c);
            this.setBlockUnbreakable();
            this.setResistance(6000000.0f);
            this.setLightLevel(light);
        }

        @Override
        public EnumPushReaction getMobilityFlag(IBlockState state) {
            return EnumPushReaction.BLOCK;
        }

        @Override
        public boolean canEntityDestroy(IBlockState state, IBlockAccess world, BlockPos pos, Entity entity) {
            return false;
        }

        @Override
        public int quantityDropped(Random random) {
            return 0;
        }
    }

    /** Unbreakable solid collision blocks whose visual is rendered by sculpted 3D models (Gate Archway, Double Gate Doors). */
    static class InvisibleSolid extends Solid {
        InvisibleSolid(Material m, MapColor c, float light) {
            super(m, c, light);
        }

        @Override
        public boolean isOpaqueCube(IBlockState state) {
            return false;
        }

        @Override
        public boolean isFullCube(IBlockState state) {
            return false;
        }

        @Override
        public EnumBlockRenderType getRenderType(IBlockState state) {
            return EnumBlockRenderType.INVISIBLE;
        }
    }

    /** Unbreakable themed architectural dungeon blocks (8 variants matching the 8 Gate Themes). */
    static class ThemedBlock extends Solid {
        static final PropertyInteger THEME = PropertyInteger.create("theme", 0, 7);

        ThemedBlock(Material m, MapColor c, float light) {
            super(m, c, light);
            this.setDefaultState(this.blockState.getBaseState().withProperty(THEME, 0));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, THEME);
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return this.getDefaultState().withProperty(THEME, Math.max(0, Math.min(7, meta)));
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(THEME);
        }
    }

    /** Clickable invisible-render core for 3D Sanctuary Fountain (kind=0) and 3D Cursed Altar (kind=1). */
    static class ShrineCore extends InvisibleSolid {
        static final PropertyInteger KIND = PropertyInteger.create("kind", 0, 1);
        static final AxisAlignedBB BOX = new AxisAlignedBB(0.1, 0.0, 0.1, 0.9, 1.4, 0.9);

        ShrineCore() {
            super(Material.ROCK, MapColor.GOLD, 0.75f);
            this.setDefaultState(this.blockState.getBaseState().withProperty(KIND, 0));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, KIND);
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return this.getDefaultState().withProperty(KIND, Math.max(0, Math.min(1, meta)));
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(KIND);
        }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess w, BlockPos pos) {
            return BOX;
        }
    }

    /** The swirling face of a gate. Walk in to enter. Rendered seamlessly inside the 3D Gate Archway. */
    static class Portal extends Block {
        static final PropertyInteger RANK = PropertyInteger.create("rank", 0, 5);

        Portal() {
            super(Material.PORTAL);
            this.setBlockUnbreakable();
            this.setResistance(6000000.0f);
            this.setLightLevel(0.8f);
            this.setDefaultState(this.blockState.getBaseState().withProperty(RANK, 0));
        }

        @Override
        protected BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, RANK);
        }

        @Override
        public IBlockState getStateFromMeta(int meta) {
            return this.getDefaultState().withProperty(RANK, Math.max(0, Math.min(5, meta)));
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(RANK);
        }

        @Nullable
        @Override
        public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess w, BlockPos pos) {
            return NULL_AABB;
        }

        @Override
        public boolean isOpaqueCube(IBlockState state) {
            return false;
        }

        @Override
        public boolean isFullCube(IBlockState state) {
            return false;
        }

        @Override
        public boolean isPassable(IBlockAccess w, BlockPos pos) {
            return true;
        }

        @Override
        public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState state, BlockPos pos, EnumFacing face) {
            return BlockFaceShape.UNDEFINED;
        }

        @Override
        public EnumBlockRenderType getRenderType(IBlockState state) {
            return EnumBlockRenderType.INVISIBLE;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public BlockRenderLayer getBlockLayer() {
            return BlockRenderLayer.TRANSLUCENT;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean shouldSideBeRendered(IBlockState state, IBlockAccess w, BlockPos pos, EnumFacing side) {
            IBlockState o = w.getBlockState(pos.offset(side));
            return o.getBlock() != this && !o.isOpaqueCube();
        }

        @Override
        public int quantityDropped(Random random) {
            return 0;
        }

        @Override
        public EnumPushReaction getMobilityFlag(IBlockState state) {
            return EnumPushReaction.BLOCK;
        }

        @Override
        public boolean canEntityDestroy(IBlockState state, IBlockAccess world, BlockPos pos, Entity entity) {
            return false;
        }

        @Override
        public void onEntityCollidedWithBlock(World w, BlockPos pos, IBlockState state, Entity e) {
            if (!w.isRemote && e instanceof EntityPlayerMP && !e.isRiding() && !e.isBeingRidden()) {
                Gates.tryEnter((EntityPlayerMP) e, pos);
            }
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void randomDisplayTick(IBlockState state, World w, BlockPos pos, Random r) {
            if (r.nextInt(3) == 0) {
                w.spawnParticle(EnumParticleTypes.PORTAL, pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(), pos.getZ() + r.nextDouble(),
                        (r.nextDouble() - 0.5) * 0.5, (r.nextDouble() - 0.5) * 0.5, (r.nextDouble() - 0.5) * 0.5);
            }
        }
    }

    /** The glowing pad that takes players out of a gate dungeon. */
    static class Exit extends Block {
        static final AxisAlignedBB PAD = new AxisAlignedBB(0.0, 0.0, 0.0, 1.0, 0.0625, 1.0);

        Exit() {
            super(Material.PORTAL);
            this.setBlockUnbreakable();
            this.setResistance(6000000.0f);
            this.setLightLevel(1.0f);
        }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess w, BlockPos pos) {
            return PAD;
        }

        @Nullable
        @Override
        public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess w, BlockPos pos) {
            return NULL_AABB;
        }

        @Override
        public boolean isOpaqueCube(IBlockState state) {
            return false;
        }

        @Override
        public boolean isFullCube(IBlockState state) {
            return false;
        }

        @Override
        public boolean isPassable(IBlockAccess w, BlockPos pos) {
            return true;
        }

        @Override
        public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState state, BlockPos pos, EnumFacing face) {
            return BlockFaceShape.UNDEFINED;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public BlockRenderLayer getBlockLayer() {
            return BlockRenderLayer.TRANSLUCENT;
        }

        @Override
        public int quantityDropped(Random random) {
            return 0;
        }

        @Override
        public void onEntityCollidedWithBlock(World w, BlockPos pos, IBlockState state, Entity e) {
            if (!w.isRemote && e instanceof EntityPlayerMP) {
                Gates.onExitPad((EntityPlayerMP) e);
            }
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void randomDisplayTick(IBlockState state, World w, BlockPos pos, Random r) {
            w.spawnParticle(EnumParticleTypes.END_ROD, pos.getX() + r.nextDouble(), pos.getY() + 0.1, pos.getZ() + r.nextDouble(), 0.0, 0.05 + r.nextDouble() * 0.05, 0.0);
        }
    }

    /** A Gate Key of one rank (NBT "rank"): right-click to open a private gate in front of you. */
    static class Key extends Item {
        Key() {
            this.setMaxStackSize(16);
            this.setHasSubtypes(true);
        }

        static ItemStack of(int rank) {
            ItemStack s = new ItemStack(KEY);
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("rank", Math.max(0, Math.min(5, rank)));
            s.setTagCompound(t);
            return s;
        }

        static int rankOf(ItemStack s) {
            return s.hasTagCompound() ? Math.max(0, Math.min(5, s.getTagCompound().getInteger("rank"))) : 0;
        }

        @Override
        public String getItemStackDisplayName(ItemStack s) {
            return "§fGate Key " + rank(rankOf(s));
        }

        @Override
        public void getSubItems(net.minecraft.creativetab.CreativeTabs tab, NonNullList<ItemStack> items) {
            if (this.isInCreativeTab(tab)) {
                for (int r = 0; r < 6; ++r) {
                    items.add(of(r));
                }
            }
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack s = p.getHeldItem(hand);
            if (!w.isRemote && p instanceof EntityPlayerMP) {
                String err = Gates.openKeyGate((EntityPlayerMP) p, rankOf(s));
                if (err != null) {
                    p.sendStatusMessage(new TextComponentString("§c" + err), true);
                    return new ActionResult<ItemStack>(EnumActionResult.FAIL, s);
                }
                if (!p.capabilities.isCreativeMode) {
                    s.shrink(1);
                }
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, @Nullable World w, List<String> tip, ITooltipFlag flag) {
            int r = rankOf(s);
            tip.add("§7Right-click on open ground to tear open a");
            tip.add("§7rank " + rank(r) + "§7 gate in front of you.");
            tip.add("§8Up to " + Gates.cap(r) + " may enter in the first 30 s.");
            tip.add("§8Your clan and allies may always follow.");
            tip.add("§8A key gate never breaks; it fades after a day unused.");
        }
    }

    /** Points at the nearest wild gate. Shares the needle of the Boss Compass. */
    static class Compass extends ItemBossCompass {
        @Override
        public String getItemStackDisplayName(ItemStack s) {
            return "§bGate Compass";
        }

        static Gates.Gate aimGate(ItemStack s, EntityPlayer p) {
            NBTTagCompound t = s.hasTagCompound() ? s.getTagCompound() : new NBTTagCompound();
            Gates.Gate g = Gates.nearest(p.world, p.posX, p.posZ);
            if (g == null) {
                t.removeTag("tx");
                t.removeTag("tz");
            } else {
                t.setInteger("tx", g.x);
                t.setInteger("tz", g.z);
                t.setInteger("trank", g.rank);
            }
            s.setTagCompound(t);
            return g;
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack s = p.getHeldItem(hand);
            if (!w.isRemote) {
                if (p.dimension != 0) {
                    p.sendStatusMessage(new TextComponentString("§7The needle spins: gates open in the Overworld."), true);
                    return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
                }
                Gates.Gate g = aimGate(s, p);
                if (g == null) {
                    p.sendStatusMessage(new TextComponentString("§7No gate is open right now."), true);
                } else {
                    int dist = (int) Math.sqrt((g.x - p.posX) * (g.x - p.posX) + (g.z - p.posZ) * (g.z - p.posZ));
                    p.sendStatusMessage(new TextComponentString("§bGate " + rank(g.rank) + " §7" + GateBuilder.THEME[g.theme] + ", "
                            + dist + " blocks away" + (g.broken ? " §c(BROKEN)" : "")), true);
                }
                Fx.sound(p, "minecraft:block.portal.trigger", 0.15f, 1.6f);
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
        }

        @Override
        public void onUpdate(ItemStack s, World w, Entity e, int slot, boolean held) {
            if (!w.isRemote && held && e instanceof EntityPlayer && w.getTotalWorldTime() % 100L == 0L && e.dimension == 0) {
                aimGate(s, (EntityPlayer) e);
            }
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, @Nullable World w, List<String> tip, ITooltipFlag flag) {
            tip.add("§7Points at the nearest open gate.");
            tip.add("§7Right-click: name it and its distance.");
            NBTTagCompound t = s.getTagCompound();
            if (t != null && t.hasKey("tx")) {
                tip.add("§8Last seen: rank " + rank(t.getInteger("trank")) + "§8 at " + t.getInteger("tx") + ", " + t.getInteger("tz"));
            }
        }
    }

    @SideOnly(Side.CLIENT)
    static void initClient() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        mc.getBlockColors().registerBlockColorHandler((state, world, pos, tint) -> RGB[state.getValue(Portal.RANK)], PORTAL);
        mc.getItemColors().registerItemColorHandler((s, tint) -> tint == 1 ? RGB[Key.rankOf(s)] : -1, KEY);
    }
}
