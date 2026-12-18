/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityBoneColossus;
import com.imba.undyingarcana.EntityFrostLich;
import com.imba.undyingarcana.EntityInfernalBrute;
import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.EntityPlagueMother;
import com.imba.undyingarcana.EntityThunderWarden;
import com.imba.undyingarcana.EntityUndyingKing;
import com.imba.undyingarcana.EntityVoidStalker;
import com.imba.undyingarcana.GlintItem;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeDesert;
import net.minecraft.world.biome.BiomeHills;
import net.minecraft.world.biome.BiomeMesa;
import net.minecraft.world.biome.BiomeSwamp;

public class BossSigil
extends GlintItem {
    public final String boss;

    public BossSigil(String boss) {
        this.boss = boss;
        this.setMaxStackSize(1);
    }

    private String regionProblem(World world, EntityPlayer p) {
        BlockPos pos = p.getPosition();
        int dim = world.provider.getDimension();
        if ("infernal_brute".equals(this.boss)) {
            return dim == -1 ? "" : "The Infernal Sigil only answers in the Nether.";
        }
        if ("frost_lich".equals(this.boss)) {
            return world.getBiome(pos).getTemperature(pos) < 0.2f ? "" : "The Frost Sigil only answers in a snowy biome.";
        }
        if ("void_stalker".equals(this.boss)) {
            return dim == 1 || pos.getY() < 20 ? "" : "The Void Sigil only answers in the End or below Y 20.";
        }
        Biome biome = world.getBiome(pos);
        if ("plague_mother".equals(this.boss)) {
            return biome instanceof BiomeSwamp ? "" : "The Plague Sigil only answers in a swamp.";
        }
        if ("bone_colossus".equals(this.boss)) {
            return biome instanceof BiomeDesert || biome instanceof BiomeMesa ? "" : "The Bone Sigil only answers in a desert or a mesa.";
        }
        if ("thunder_warden".equals(this.boss)) {
            return biome instanceof BiomeHills || pos.getY() >= 100 ? "" : "The Thunder Sigil only answers in the mountains (or above Y 100).";
        }
        if ("mirror_lich".equals(this.boss)) {
            return BossSigil.mirrorProblem(world.isDaytime(), p);
        }
        if ("undying_king".equals(this.boss)) {
            return dim == 0 && !world.isDaytime() ? "" : "The Crown of the Undying only answers at night in the Overworld.";
        }
        if ("crimson_matriarch".equals(this.boss)) {
            return dim == 0 && !world.isDaytime() && biome instanceof net.minecraft.world.biome.BiomeForest
                    ? "" : "The Crimson Sigil only answers at night in a forest.";
        }
        if ("gale_sovereign".equals(this.boss)) {
            return pos.getY() >= 90 ? "" : "The Gale Sigil only answers up high (Y 90 or above).";
        }
        if ("fallen_seraph".equals(this.boss)) {
            return dim == 0 && world.isDaytime() && world.canSeeSky(pos.up()) ? "" : "The Seraph Sigil only answers under the open sky by day.";
        }
        if ("astral_calamity".equals(this.boss)) {
            return dim == 0 && !world.isDaytime() && world.canSeeSky(pos.up())
                    ? "" : "The Astral Calamity Sigil only answers at night under the open Overworld sky.";
        }
        return "";
    }

    /** Mirror Sigil: only at night, and only for someone with a spell worth copying (cast 20+ times). */
    static String mirrorProblem(boolean day, EntityPlayer p) {
        if (day) {
            return "The Mirror Sigil only answers at night.";
        }
        net.minecraft.nbt.NBTTagCompound m = Magic.magicData(p);
        int open = Math.min(6, Magic.spellSlots(p));
        for (int slot = 0; slot < open; ++slot) {
            if (m.getInteger("mx" + slot) >= 20) {
                return "";
            }
        }
        return "The mirror has nothing to reflect - cast one of your spells 20 times first.";
    }

    private EntityLSBoss create(World world) {
        return BossSigil.create(world, this.boss);
    }

    public static EntityLSBoss create(World world, String boss) {
        switch (boss) {
            case "infernal_brute": {
                return new EntityInfernalBrute(world);
            }
            case "frost_lich": {
                return new EntityFrostLich(world);
            }
            case "void_stalker": {
                return new EntityVoidStalker(world);
            }
            case "plague_mother": {
                return new EntityPlagueMother(world);
            }
            case "bone_colossus": {
                return new EntityBoneColossus(world);
            }
            case "thunder_warden": {
                return new EntityThunderWarden(world);
            }
            case "mirror_lich": {
                return new EntityMirrorLich(world);
            }
            case "crimson_matriarch": {
                return new EntityCrimsonMatriarch(world);
            }
            case "gale_sovereign": {
                return new EntityGaleSovereign(world);
            }
            case "fallen_seraph": {
                return new EntityFallenSeraph(world);
            }
            case "astral_calamity": {
                return new EntityAstralCalamity(world);
            }
        }
        return new EntityUndyingKing(world);
    }

    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (world.isRemote) {
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
        }
        if (world.getDifficulty() == EnumDifficulty.PEACEFUL) {
            player.sendStatusMessage(new TextComponentString((Object)((Object)TextFormatting.GRAY) + "Bosses cannot be summoned on Peaceful difficulty."), true);
            return new ActionResult<ItemStack>(EnumActionResult.FAIL, stack);
        }
        String problem = this.regionProblem(world, player);
        if (!problem.isEmpty()) {
            player.sendStatusMessage(new TextComponentString((Object)((Object)TextFormatting.GRAY) + problem), true);
            return new ActionResult<ItemStack>(EnumActionResult.FAIL, stack);
        }
        EntityLSBoss e = this.create(world);
        e.markSummoned();
        double lx = -Math.sin(Math.toRadians(player.rotationYaw));
        double lz = Math.cos(Math.toRadians(player.rotationYaw));
        BlockPos at = null;
        block0: for (int dist = 6; dist >= 2 && at == null; dist -= 2) {
            double x = player.posX + lx * (double)dist;
            double z = player.posZ + lz * (double)dist;
            for (int dy = 0; dy <= 5; ++dy) {
                BlockPos cand = new BlockPos(x, player.posY + (double)dy, z);
                if (!world.isAirBlock(cand) || !world.isAirBlock(cand.up()) || !world.isAirBlock(cand.up(2)) || !world.isAirBlock(cand.up(3)) || world.getBlockState(cand.down()).getMaterial().isLiquid()) continue;
                at = cand;
                continue block0;
            }
        }
        if (at == null) {
            player.sendStatusMessage(new TextComponentString((Object)((Object)TextFormatting.GRAY) + "Not enough open space ahead to summon the boss (needs 4 blocks of headroom)."), true);
            return new ActionResult<ItemStack>(EnumActionResult.FAIL, stack);
        }
        double x = (double)at.getX() + 0.5;
        double z = (double)at.getZ() + 0.5;
        e.setLocationAndAngles(x, at.getY(), z, player.rotationYaw + 180.0f, 0.0f);
        e.onInitialSpawn(world.getDifficultyForLocation(at), null);
        world.spawnEntity(e);
        world.addWeatherEffect(new EntityLightningBolt(world, x, at.getY(), z, true));
        world.playSound(null, x, at.getY(), z, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.0f, 1.0f);
        for (EntityPlayer p : world.playerEntities) {
            p.sendMessage(new TextComponentString((Object)((Object)TextFormatting.DARK_RED) + player.getName() + " summoned the " + e.getName() + "!"));
        }
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}

