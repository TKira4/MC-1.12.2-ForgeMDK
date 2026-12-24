package com.imba.undyingarcana;

import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The lantern the smith once made for a girl who was afraid of the dark. It gives light and nothing else. Golden for whoever paid the king's debt. */
public class NellLantern extends Block {
    static final PropertyBool GOLD = PropertyBool.create("gold");
    static NellLantern BLOCK;
    /** How near its owner must be for one that stands somewhere to turn. */
    private static final double NEAR = 16.0;
    private static final AxisAlignedBB BOX = new AxisAlignedBB(0.3125, 0.0, 0.3125, 0.6875, 0.6875, 0.6875);

    NellLantern() {
        super(Material.CIRCUITS);
        this.setHardness(0.4f);
        // neither fire nor blast ever put it out
        this.setResistance(6000.0f);
        this.setLightLevel(1.0f);
        this.setSoundType(SoundType.METAL);
        this.setRegistryName("undyingarcana", "nells_lantern");
        this.setUnlocalizedName("undyingarcana.nells_lantern");
        this.setCreativeTab(UndyingArcana.TAB);
        this.setDefaultState(this.blockState.getBaseState().withProperty(GOLD, false));
        this.setTickRandomly(true);
    }

    /** One as it is for this player. */
    static ItemStack of(EntityPlayer p) {
        return new ItemStack(BLOCK, 1, Story.gold(p) ? 1 : 0);
    }

    /** Those the player carries turn golden. */
    static void turn(EntityPlayer p) {
        for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
            if (is(p.inventory.getStackInSlot(i))) {
                p.inventory.getStackInSlot(i).setItemDamage(1);
            }
        }
    }

    static void shine(World w, double x, double y, double z) {
        Fx.at(w, Fx.TIERUP, Fx.HOLY, x, y, z, 1.0);
        Fx.sound(w, x, y, z, ModSounds.id("wayshrine_bless"), 0.7f, 1.1f);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, GOLD);
    }

    @Override
    public int getMetaFromState(IBlockState s) {
        return s.getValue(GOLD) ? 1 : 0;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(GOLD, (meta & 1) != 0);
    }

    @Override
    public int damageDropped(IBlockState s) {
        return this.getMetaFromState(s);
    }

    @Override
    public void getSubBlocks(CreativeTabs tab, NonNullList<ItemStack> all) {
        all.add(new ItemStack(this));
        all.add(new ItemStack(this, 1, 1));
    }

    /** One left at home before the debt was paid turns too, some time after its owner comes back. */
    @Override
    public void updateTick(World w, BlockPos pos, IBlockState s, Random rnd) {
        if (!w.isRemote && !s.getValue(GOLD)) {
            for (EntityPlayer p : w.playerEntities) {
                if (p.getDistanceSqToCenter(pos) < NEAR * NEAR && Story.gold(p)) {
                    w.setBlockState(pos, s.withProperty(GOLD, true));
                    shine(w, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                    return;
                }
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState s, World w, BlockPos pos, Random rnd) {
        if (s.getValue(GOLD) && rnd.nextInt(3) == 0) {
            w.spawnParticle(EnumParticleTypes.SPELL_MOB, pos.getX() + 0.3 + rnd.nextDouble() * 0.4, pos.getY() + 0.5, pos.getZ() + 0.3 + rnd.nextDouble() * 0.4, 1.0, 0.82, 0.35);
        }
    }

    static boolean is(ItemStack s) {
        return !s.isEmpty() && s.getItem() == Item.getItemFromBlock(BLOCK);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess w, BlockPos pos) {
        return BOX;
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
    public BlockFaceShape getBlockFaceShape(IBlockAccess w, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getBlockLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    static final class Held extends ItemBlock {
        Held(Block b) {
            super(b);
            this.setHasSubtypes(true);
        }

        @Override
        public int getMetadata(int damage) {
            return damage & 1;
        }

        @Override
        public void onUpdate(ItemStack s, World w, Entity e, int slot, boolean held) {
            // one that lay in a chest or on the ground meanwhile
            if (!w.isRemote && s.getItemDamage() == 0 && e instanceof EntityPlayer && Story.gold((EntityPlayer) e)) {
                s.setItemDamage(1);
            }
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, @Nullable World w, List<String> tip, ITooltipFlag flag) {
            tip.add("\u00a77\u00a7o" + I18n.format("tile.undyingarcana.nells_lantern" + (s.getItemDamage() == 1 ? ".gold.note" : ".note")));
        }
    }
}
