package com.imba.undyingarcana;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** The lantern the smith once made for a girl who was afraid of the dark. It gives light and nothing else. */
public class NellLantern extends Block {
    static NellLantern BLOCK;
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
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, @Nullable World w, List<String> tip, ITooltipFlag flag) {
            tip.add("\u00a77\u00a7o" + I18n.format("tile.undyingarcana.nells_lantern.note"));
        }
    }
}
