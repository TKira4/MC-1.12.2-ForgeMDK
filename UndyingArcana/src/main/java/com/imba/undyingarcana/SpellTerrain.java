/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.Stats;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;

public final class SpellTerrain {
    public static final String RULE = "uaSpellGrief";
    private static final double MAX_R = 4.0;
    private static final int MAX_BLOCKS = 220;
    private static final int MAX_FX = 24;

    private SpellTerrain() {
    }

    public static boolean on(World w) {
        GameRules r = w.getGameRules();
        if (!r.hasRule(RULE)) {
            r.addGameRule(RULE, "true", GameRules.ValueType.BOOLEAN_VALUE);
        }
        return r.getBoolean(RULE) && Stats.on(w) && !StoryRoom.is(w);
    }

    public static void blast(SkillCtx c, Vec3d at, double r) {
        if (c == null || c.p == null || c.w.isRemote || r < 2.0 || !c.breaker || !c.p.capabilities.allowEdit || !SpellTerrain.on(c.w) || GateDimension.is(c.w)) {
            return;
        }
        SpellTerrain.dig(c, at, Math.min(4.0, r * 0.6), 220, 0.3f);
    }

    /** An Ultimate only digs its crater when the spell carries the Breaker rune. */
    public static void crater(SkillCtx c, Vec3d at, double cr) {
        if (c == null || c.p == null || c.w.isRemote || !c.breaker || !c.p.capabilities.allowEdit || !SpellTerrain.on(c.w) || GateDimension.is(c.w)) {
            return;
        }
        SpellTerrain.dig(c, at, Math.min(5.0, cr), 350, 0.06f);
    }

    private static void dig(SkillCtx c, Vec3d at, double cr, int maxBlocks, float drop) {
        int ri = MathHelper.ceil((double)cr);
        BlockPos center = new BlockPos(at);
        Random rnd = c.w.rand;
        int broken = 0;
        int fx = 0;
        for (int dy = ri; dy >= -ri && broken < maxBlocks; --dy) {
            for (int dx = -ri; dx <= ri && broken < maxBlocks; ++dx) {
                for (int dz = -ri; dz <= ri && broken < maxBlocks; ++dz) {
                    BlockEvent.BreakEvent ev;
                    float hard;
                    IBlockState st;
                    Block b;
                    BlockPos pos;
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d > cr || d > cr - 1.0 && rnd.nextFloat() < 0.5f || !c.w.isBlockLoaded(pos = center.add(dx, dy, dz)) || pos.getY() < 1 || (b = (st = c.w.getBlockState(pos)).getBlock()).isAir(st, c.w, pos) || st.getMaterial().isLiquid() || st.getMaterial() == Material.PORTAL || b.hasTileEntity(st) || (hard = st.getBlockHardness(c.w, pos)) < 0.0f || hard >= 10.0f || b.getExplosionResistance(c.w, pos, c.p, null) >= 30.0f || MinecraftForge.EVENT_BUS.post(ev = new BlockEvent.BreakEvent(c.w, pos, st, c.p))) continue;
                    if (fx++ < 24) {
                        c.w.playEvent(2001, pos, Block.getStateId((IBlockState)st));
                    }
                    b.dropBlockAsItemWithChance(c.w, pos, st, drop, 0);
                    c.w.setBlockToAir(pos);
                    ++broken;
                }
            }
        }
    }
}

