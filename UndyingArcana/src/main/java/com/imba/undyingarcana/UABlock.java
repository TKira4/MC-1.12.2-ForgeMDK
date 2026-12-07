/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Econ;
import com.imba.undyingarcana.Shop;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.Stats;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

public class UABlock
extends Block {
    public static final int JEWELER = 0;
    public static final int EXCHANGE = 1;
    public static final int SHRINE = 3;
    public static final int FORGE = 4;
    private final int kind;

    public UABlock(int kind) {
        super(Material.ROCK);
        this.kind = kind;
        this.setHardness(3.0f);
        this.setResistance(20.0f);
        this.setLightLevel(kind == 0 ? 0.2f : 0.5f);
        this.setHarvestLevel("pickaxe", 1);
    }

    public static boolean near(EntityPlayer p, Block target, int r) {
        if (p == null || p.isDead || p.isSpectator()) {
            return false;
        }
        if (p.capabilities.isCreativeMode) {
            return true;
        }
        if (target == ModItems.EXCHANGE && !p.world.isRemote && EntityClanNPC.merchantNear(p, r)) {
            return true;
        }
        BlockPos c = p.getPosition();
        for (int dx = -r; dx <= r; ++dx) {
            for (int dy = -r; dy <= r; ++dy) {
                for (int dz = -r; dz <= r; ++dz) {
                    BlockPos bp = c.add(dx, dy, dz);
                    if (!p.world.isBlockLoaded(bp) || p.world.getBlockState(bp).getBlock() != target) continue;
                    return true;
                }
            }
        }
        return false;
    }

    public boolean onBlockActivated(World w, BlockPos pos, IBlockState state, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        if (!w.isRemote && p instanceof EntityPlayerMP) {
            if (!Stats.on(w)) {
                p.sendMessage(new TextComponentString("\u00a77This works in the new world (game rule uaBuilds)."));
                return true;
            }
            SkillNet.NET.sendTo(new SkillNet.MsgOpen(this.kind, this.kind == 1 ? Shop.json : (this.kind == 3 ? Econ.state(p) : "")), (EntityPlayerMP)p);
            if (this.kind == 3) {
                Clans.opened((EntityPlayerMP)p, pos);
            }
            if (this.kind == 1) {
                Econ.sendState((EntityPlayerMP)p);
            }
        }
        return true;
    }
}

