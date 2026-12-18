package com.imba.undyingarcana;

import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockStoneBrick;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;

/**
 * Realistic elemental interactions with the Minecraft world, liquids, blocks and entities, plus
 * sustained explosion aftermath (continuing elemental damage, burning, chilling, shocking, etc.
 * for the full visual duration of multi-second explosions and blasts).
 *
 * All world block changes strictly respect:
 * - {@link SpellTerrain#on(World)} (gamerule {@code uaSpellGrief})
 * - {@code !GateDimension.is(World)} (Gate Dungeons are never griefed)
 * - {@code player.capabilities.allowEdit}
 * - {@link Clans#canBuild(EntityPlayer, BlockPos)} and {@link BlockEvent.BreakEvent}
 * - Never touches TileEntities, bedrock, obsidian, portals, or planted farmland/crops.
 */
public final class ElementalWorld {
    public static final int FIRE = 0;
    public static final int ICE = 1;
    public static final int LIGHTNING = 2;
    public static final int WIND = 3;
    public static final int EARTH = 4;
    public static final int SHADOW = 5;
    public static final int HOLY = 6;
    public static final int POISON = 7;

    private ElementalWorld() {
    }

    /** Maps a SkillCtx to canonical magic element index 0..7, or -1 if non-elemental. */
    public static int resolveElement(SkillCtx c) {
        if (c == null) {
            return -1;
        }
        if (c.elId >= 0 && c.elId < 8) {
            return c.elId;
        }
        if (c.status != null && !c.status.isEmpty()) {
            for (int i = 0; i < Magic.ELEMENT.length; ++i) {
                if (Magic.ELEMENT[i].equals(c.status)) {
                    return i;
                }
            }
            if ("necromancy".equals(c.status)) {
                return SHADOW;
            }
            if ("healing".equals(c.status)) {
                return HOLY;
            }
        }
        return fromFx(c.el);
    }

    /** Maps an Fx element id (including combo elements) to canonical magic element index 0..7, or -1. */
    public static int fromFx(int fxEl) {
        int primary = Fx.primary(fxEl);
        for (int i = 0; i < Magic.ELEMENT_FX.length; ++i) {
            if (Magic.ELEMENT_FX[i] == primary) {
                return i;
            }
        }
        if (primary == Fx.NECRO) {
            return SHADOW;
        }
        if (primary == Fx.HEALING) {
            return HOLY;
        }
        return -1;
    }

    private static boolean canModifyWorld(World w, EntityPlayer p) {
        return w != null && !w.isRemote && p != null && p.capabilities.allowEdit
                && SpellTerrain.on(w) && !GateDimension.is(w);
    }

    private static boolean canEditPos(World w, EntityPlayer p, BlockPos pos) {
        if (!w.isBlockLoaded(pos) || pos.getY() < 1 || pos.getY() >= w.getHeight() - 1) {
            return false;
        }
        if (!Clans.canBuild(p, pos)) {
            return false;
        }
        IBlockState st = w.getBlockState(pos);
        Block b = st.getBlock();
        if (b.hasTileEntity(st)) {
            return false;
        }
        if (st.getMaterial() == Material.PORTAL || b == Blocks.BEDROCK
                || b == Blocks.OBSIDIAN || b == Blocks.END_PORTAL_FRAME
                || b == Blocks.FARMLAND) {
            return false;
        }
        return true;
    }

    private static boolean canBreakBlock(World w, EntityPlayer p, BlockPos pos, IBlockState st) {
        return canEditPos(w, p, pos) && !MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(w, pos, st, p));
    }

    private static boolean isWildFoliage(Block b) {
        return b == Blocks.TALLGRASS || b == Blocks.DEADBUSH
                || b == Blocks.RED_FLOWER || b == Blocks.YELLOW_FLOWER
                || b == Blocks.DOUBLE_PLANT || b == Blocks.VINE
                || b == Blocks.WATERLILY;
    }

    private static boolean isFragile(Block b) {
        return b == Blocks.GLASS || b == Blocks.GLASS_PANE
                || b == Blocks.STAINED_GLASS || b == Blocks.STAINED_GLASS_PANE
                || b == Blocks.ICE || b == Blocks.FROSTED_ICE
                || b == Blocks.SNOW_LAYER || b == Blocks.WEB
                || b == Blocks.TALLGRASS || b == Blocks.DEADBUSH;
    }

    private static boolean isFlammableNeighbor(World w, BlockPos pos) {
        for (EnumFacing f : EnumFacing.VALUES) {
            BlockPos adj = pos.offset(f);
            if (!w.isBlockLoaded(adj)) {
                continue;
            }
            IBlockState st = w.getBlockState(adj);
            Block b = st.getBlock();
            if (b.isFlammable(w, adj, f.getOpposite()) || st.getMaterial().getCanBurn()) {
                return true;
            }
        }
        return false;
    }

    private static boolean primeTnt(World w, EntityPlayer p, BlockPos pos, IBlockState st) {
        if (st.getBlock() != Blocks.TNT || !canBreakBlock(w, p, pos, st)) {
            return false;
        }
        w.setBlockToAir(pos);
        EntityTNTPrimed tnt = new EntityTNTPrimed(w, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p);
        tnt.setFuse(12 + w.rand.nextInt(12));
        w.spawnEntity(tnt);
        Fx.sound(w, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, "minecraft:entity.tnt.primed", 1.0f, 1.0f);
        return true;
    }

    private static boolean placeFire(World w, EntityPlayer p, BlockPos pos) {
        if (!canEditPos(w, p, pos)) {
            return false;
        }
        IBlockState st = w.getBlockState(pos);
        Block b = st.getBlock();
        boolean replaceable = b.isAir(st, w, pos) || isWildFoliage(b) || b == Blocks.SNOW_LAYER;
        if (!replaceable) {
            return false;
        }
        if (!b.isAir(st, w, pos) && !canBreakBlock(w, p, pos, st)) {
            return false;
        }
        BlockPos below = pos.down();
        if (!w.isBlockLoaded(below)) {
            return false;
        }
        IBlockState under = w.getBlockState(below);
        boolean solidTop = under.isSideSolid(w, below, EnumFacing.UP);
        if (!solidTop && !isFlammableNeighbor(w, pos)) {
            return false;
        }
        w.setBlockState(pos, Blocks.FIRE.getDefaultState(), 11);
        return true;
    }

    // ------------------------------------------------------------------ Primary Impact Effects

    /**
     * Applies realistic elemental world and environmental interactions at an impact site.
     */
    public static void impact(SkillCtx c, Vec3d at, double r, float baseDmg, boolean major) {
        if (c == null || c.w == null || c.w.isRemote || c.p == null || at == null) {
            return;
        }
        int el = resolveElement(c);
        if (el < 0) {
            return;
        }
        impactInternal(c.w, c.p, c, at, r, baseDmg, el, major);
    }

    /** Convenience overload for constructs (Mirage/Vortex) that only hold an owner and element id. */
    public static void impactFromOwner(World w, EntityPlayerMP p, Vec3d at, double r, float baseDmg, int el, boolean major) {
        if (w == null || w.isRemote || p == null || at == null || el < 0 || el >= 8) {
            return;
        }
        SkillCtx c = makeElementCtx(p, el, "Elemental Aftermath");
        impactInternal(w, p, c, at, r, baseDmg, el, major);
    }

    /** Lightweight periodic world pulse for sustained explosions, walls, tornadoes, blizzards, and vortices. */
    public static void pulseWorld(SkillCtx c, Vec3d at, double r, int el) {
        if (c == null || c.w == null || c.w.isRemote || c.p == null || at == null || el < 0 || el >= 8) {
            return;
        }
        pulseInternal(c.w, c.p, c, at, r, el);
    }

    public static void pulseWorldFromOwner(World w, EntityPlayerMP p, Vec3d at, double r, int el) {
        if (w == null || w.isRemote || p == null || at == null || el < 0 || el >= 8) {
            return;
        }
        pulseInternal(w, p, makeElementCtx(p, el, "Elemental Pulse"), at, r, el);
    }

    private static void impactInternal(World w, EntityPlayerMP p, SkillCtx c, Vec3d at, double r, float baseDmg, int el, boolean major) {
        double effR = Math.max(1.2, Math.min(major ? 7.5 : 4.5, r));
        int ri = MathHelper.ceil(effR);
        BlockPos center = new BlockPos(at);
        Random rnd = w.rand;
        boolean worldOk = canModifyWorld(w, p);

        switch (el) {
            case FIRE: {
                // Entity-level realism: ignite nearby foes and extend burn
                for (EntityLivingBase t : SkillShapes.around(w, at.x, at.y, at.z, effR + 0.6)) {
                    t.setFire(major ? 7 : 4);
                    SkillStatus.d(t).setLong("za_st_char", w.getTotalWorldTime() + (major ? 220L : 140L));
                }
                if (!worldOk) {
                    return;
                }
                int maxFires = major ? 22 : Math.max(2, Math.min(9, (int) Math.round(effR * 2.2)));
                int maxMelts = major ? 28 : 12;
                int fires = 0;
                int melts = 0;
                boolean steamed = false;
                for (int dy = -2; dy <= 2; ++dy) {
                    for (int dx = -ri; dx <= ri; ++dx) {
                        for (int dz = -ri; dz <= ri; ++dz) {
                            double d2 = dx * dx + dz * dz;
                            if (d2 > effR * effR) {
                                continue;
                            }
                            BlockPos pos = center.add(dx, dy, dz);
                            if (!w.isBlockLoaded(pos)) {
                                continue;
                            }
                            IBlockState st = w.getBlockState(pos);
                            Block b = st.getBlock();
                            if (b == Blocks.TNT) {
                                primeTnt(w, p, pos, st);
                                continue;
                            }
                            if ((b == Blocks.ICE || b == Blocks.FROSTED_ICE || b == Blocks.SNOW || b == Blocks.SNOW_LAYER) && melts < maxMelts) {
                                if (canBreakBlock(w, p, pos, st)) {
                                    if (b == Blocks.ICE || b == Blocks.FROSTED_ICE) {
                                        w.setBlockState(pos, Blocks.FLOWING_WATER.getDefaultState(), 3);
                                    } else {
                                        w.setBlockToAir(pos);
                                    }
                                    ++melts;
                                    steamed = true;
                                }
                                continue;
                            }
                            if (st.getMaterial() == Material.WATER && !steamed && d2 <= 4.0) {
                                steamed = true;
                            }
                            if (fires < maxFires && (b.isAir(st, w, pos) || isWildFoliage(b))) {
                                boolean nearFlammable = isFlammableNeighbor(w, pos);
                                float chance = nearFlammable ? (major ? 0.65f : 0.48f) : (d2 <= 2.5 ? 0.45f : (major ? 0.24f : 0.16f));
                                if (rnd.nextFloat() < chance && placeFire(w, p, pos)) {
                                    ++fires;
                                }
                            }
                        }
                    }
                }
                if (steamed) {
                    Fx.sound(w, at.x, at.y, at.z, "minecraft:block.fire.extinguish", 0.9f, 1.15f);
                    Fx.at(w, Fx.v(Fx.EXPLOSION, 1), Fx.WIND, at.x, at.y + 0.5, at.z, Math.min(3.5, effR * 0.7));
                }
                break;
            }
            case ICE: {
                // Extinguish burning entities & chill targets
                for (EntityLivingBase t : SkillShapes.around(w, at.x, at.y, at.z, effR + 0.5)) {
                    if (t.isBurning()) {
                        t.extinguish();
                    }
                }
                if (!worldOk) {
                    return;
                }
                int maxFreeze = major ? 28 : 10;
                int maxSnow = major ? 18 : 6;
                int maxCoolLava = 4;
                int frozen = 0;
                int snows = 0;
                int cooled = 0;
                boolean extinguishedFire = false;
                for (int dy = -2; dy <= 2; ++dy) {
                    for (int dx = -ri; dx <= ri; ++dx) {
                        for (int dz = -ri; dz <= ri; ++dz) {
                            double d2 = dx * dx + dz * dz;
                            if (d2 > effR * effR) {
                                continue;
                            }
                            BlockPos pos = center.add(dx, dy, dz);
                            if (!w.isBlockLoaded(pos)) {
                                continue;
                            }
                            IBlockState st = w.getBlockState(pos);
                            Block b = st.getBlock();
                            if (b == Blocks.FIRE && canBreakBlock(w, p, pos, st)) {
                                w.setBlockToAir(pos);
                                extinguishedFire = true;
                                continue;
                            }
                            if ((b == Blocks.WATER || b == Blocks.FLOWING_WATER) && frozen < maxFreeze) {
                                if (st.getValue(BlockLiquid.LEVEL) == 0 && w.isAirBlock(pos.up()) && canEditPos(w, p, pos)) {
                                    w.setBlockState(pos, Blocks.FROSTED_ICE.getDefaultState(), 3);
                                    w.scheduleUpdate(pos.toImmutable(), Blocks.FROSTED_ICE, (major ? 100 : 55) + rnd.nextInt(60));
                                    ++frozen;
                                }
                                continue;
                            }
                            if ((b == Blocks.LAVA || b == Blocks.FLOWING_LAVA) && cooled < maxCoolLava && canEditPos(w, p, pos)) {
                                int lvl = st.getValue(BlockLiquid.LEVEL);
                                w.setBlockState(pos, (lvl == 0 ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).getDefaultState(), 3);
                                extinguishedFire = true;
                                ++cooled;
                                continue;
                            }
                            if (snows < maxSnow && b.isAir(st, w, pos) && rnd.nextFloat() < (major ? 0.35f : 0.22f)) {
                                if (canEditPos(w, p, pos) && Blocks.SNOW_LAYER.canPlaceBlockAt(w, pos)) {
                                    IBlockState under = w.getBlockState(pos.down());
                                    if (under.getBlock() != Blocks.ICE && under.getBlock() != Blocks.FROSTED_ICE && under.getBlock() != Blocks.PACKED_ICE) {
                                        w.setBlockState(pos, Blocks.SNOW_LAYER.getDefaultState(), 3);
                                        ++snows;
                                    }
                                }
                            }
                        }
                    }
                }
                if (extinguishedFire) {
                    Fx.sound(w, at.x, at.y, at.z, "minecraft:block.fire.extinguish", 0.85f, 1.3f);
                }
                break;
            }
            case LIGHTNING: {
                // Real electricity: charge creepers, conduct across water/rain, ignite TNT & spark center
                double condR = effR + (major ? 4.5 : 3.0);
                boolean wetEnv = w.isRainingAt(center.up()) || hasWaterNear(w, center, Math.min(3, ri));
                List<EntityLivingBase> near = SkillShapes.around(w, at.x, at.y, at.z, condR, 4.0, 6.0);
                int conducted = 0;
                SkillCtx child = c.perkChild ? c : c.child();
                for (EntityLivingBase t : near) {
                    if (t instanceof EntityCreeper && !((EntityCreeper) t).getPowered() && t.getDistanceSq(at.x, at.y, at.z) <= (effR + 2.0) * (effR + 2.0)) {
                        t.onStruckByLightning(new EntityLightningBolt(w, t.posX, t.posY, t.posZ, true));
                    }
                    if (wetEnv && t.isWet() && conducted < (major ? 10 : 5)) {
                        Fx.send(w, Fx.LIGHTNING, Fx.LIGHTNING_E, at.x, at.y + 0.7, at.z,
                                t.posX, t.posY + t.height * 0.55, t.posZ, 0.75, 0.0, 5, -1);
                        DamageNumbers.markElement(t, Fx.LIGHTNING_E);
                        SkillShapes.damage(child, t, Math.max(2.5f, baseDmg * 0.35f), SkillShapes.hit().noFx());
                        SkillStatus.d(t).setLong("za_st_shock", w.getTotalWorldTime() + 140L);
                        ++conducted;
                    }
                }
                if (conducted > 0) {
                    Fx.sound(w, at.x, at.y, at.z, "minecraft:entity.lightning.impact", 0.7f, 1.65f);
                }
                if (!worldOk) {
                    return;
                }
                int sparks = 0;
                int maxSparks = major ? 5 : 2;
                int scanR = Math.min(4, ri);
                for (int dy = -1; dy <= 2; ++dy) {
                    for (int dx = -scanR; dx <= scanR; ++dx) {
                        for (int dz = -scanR; dz <= scanR; ++dz) {
                            if (dx * dx + dz * dz > scanR * scanR) {
                                continue;
                            }
                            BlockPos pos = center.add(dx, dy, dz);
                            if (!w.isBlockLoaded(pos)) {
                                continue;
                            }
                            IBlockState st = w.getBlockState(pos);
                            if (st.getBlock() == Blocks.TNT) {
                                primeTnt(w, p, pos, st);
                            } else if (sparks < maxSparks && st.getBlock().isAir(st, w, pos)
                                    && isFlammableNeighbor(w, pos) && rnd.nextFloat() < (major ? 0.35f : 0.2f)) {
                                if (placeFire(w, p, pos)) {
                                    ++sparks;
                                }
                            }
                        }
                    }
                }
                break;
            }
            case WIND: {
                // Aerodynamics: deflect enemy projectiles & scatter loose drops
                AxisAlignedBB box = new AxisAlignedBB(at.x - effR - 1.5, at.y - 3.0, at.z - effR - 1.5,
                        at.x + effR + 1.5, at.y + 4.5, at.z + effR + 1.5);
                for (Entity e : w.getEntitiesWithinAABB(Entity.class, box)) {
                    if (e instanceof IProjectile || e instanceof EntityFireball) {
                        if (e instanceof EntityArrow && ((EntityArrow) e).shootingEntity == p) {
                            continue;
                        }
                        Vec3d away = new Vec3d(e.posX - at.x, 0.25, e.posZ - at.z);
                        if (away.lengthSquared() < 1.0E-4) {
                            away = new Vec3d(-e.motionX, 0.25, -e.motionZ);
                        }
                        Vec3d n = away.normalize().scale(1.15);
                        e.motionX = n.x;
                        e.motionY = n.y;
                        e.motionZ = n.z;
                        e.velocityChanged = true;
                    } else if (e instanceof EntityItem || e instanceof EntityXPOrb) {
                        Vec3d away = new Vec3d(e.posX - at.x, 0.25, e.posZ - at.z);
                        if (away.lengthSquared() > 0.04) {
                            Vec3d n = away.normalize().scale(major ? 0.55 : 0.35);
                            e.motionX += n.x;
                            e.motionY = Math.max(e.motionY, 0.22);
                            e.motionZ += n.z;
                            e.velocityChanged = true;
                        }
                    }
                }
                if (!worldOk) {
                    return;
                }
                int cleared = 0;
                int maxClear = major ? 28 : 12;
                boolean snuffed = false;
                for (int dy = -2; dy <= 2; ++dy) {
                    for (int dx = -ri; dx <= ri; ++dx) {
                        for (int dz = -ri; dz <= ri; ++dz) {
                            if (dx * dx + dz * dz > effR * effR) {
                                continue;
                            }
                            BlockPos pos = center.add(dx, dy, dz);
                            if (!w.isBlockLoaded(pos)) {
                                continue;
                            }
                            IBlockState st = w.getBlockState(pos);
                            Block b = st.getBlock();
                            if (b == Blocks.FIRE && canBreakBlock(w, p, pos, st)) {
                                w.setBlockToAir(pos);
                                snuffed = true;
                            } else if ((isWildFoliage(b) || b == Blocks.WEB) && cleared < maxClear && canBreakBlock(w, p, pos, st)) {
                                b.dropBlockAsItem(w, pos, st, 0);
                                w.setBlockToAir(pos);
                                ++cleared;
                            }
                        }
                    }
                }
                if (snuffed) {
                    Fx.sound(w, at.x, at.y, at.z, "minecraft:block.fire.extinguish", 0.7f, 1.4f);
                }
                break;
            }
            case EARTH: {
                // Seismic impact: stagger grounded foes, shatter fragile glass/ice/snow, scuff grass/stonebrick
                for (EntityLivingBase t : SkillShapes.around(w, at.x, at.y, at.z, effR + 0.5)) {
                    if (t.onGround) {
                        t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, major ? 60 : 35, major ? 2 : 1, false, false));
                    }
                }
                if (!worldOk) {
                    return;
                }
                int broken = 0;
                int scuffed = 0;
                int maxBreak = major ? 24 : 10;
                int maxScuff = major ? 14 : 4;
                int fxCount = 0;
                for (int dy = -2; dy <= 2; ++dy) {
                    for (int dx = -ri; dx <= ri; ++dx) {
                        for (int dz = -ri; dz <= ri; ++dz) {
                            if (dx * dx + dz * dz > effR * effR) {
                                continue;
                            }
                            BlockPos pos = center.add(dx, dy, dz);
                            if (!w.isBlockLoaded(pos)) {
                                continue;
                            }
                            IBlockState st = w.getBlockState(pos);
                            Block b = st.getBlock();
                            if (isFragile(b) && broken < maxBreak && canBreakBlock(w, p, pos, st)) {
                                if (fxCount++ < 8) {
                                    w.playEvent(2001, pos, Block.getStateId(st));
                                }
                                b.dropBlockAsItem(w, pos, st, 0);
                                w.setBlockToAir(pos);
                                ++broken;
                            } else if (scuffed < maxScuff && rnd.nextFloat() < (major ? 0.25f : 0.12f) && canBreakBlock(w, p, pos, st)) {
                                if (b == Blocks.GRASS) {
                                    w.setBlockState(pos, Blocks.DIRT.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.COARSE_DIRT), 3);
                                    ++scuffed;
                                } else if (b == Blocks.STONEBRICK && st.getValue(BlockStoneBrick.VARIANT) == BlockStoneBrick.EnumType.DEFAULT) {
                                    w.setBlockState(pos, st.withProperty(BlockStoneBrick.VARIANT, BlockStoneBrick.EnumType.CRACKED), 3);
                                    ++scuffed;
                                }
                            }
                        }
                    }
                }
                break;
            }
            case SHADOW: {
                // Shroud: blind & weaken foes; snuff torches (dropped safely) and fires
                for (EntityLivingBase t : SkillShapes.around(w, at.x, at.y, at.z, effR + 0.5)) {
                    t.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, major ? 70 : 40, 0, false, false));
                    t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, major ? 90 : 50, 0, false, false));
                    if (major && t instanceof EntityLiving) {
                        ((EntityLiving) t).setAttackTarget(null);
                    }
                }
                if (!worldOk) {
                    return;
                }
                int snuffed = 0;
                int maxSnuff = major ? 16 : 6;
                for (int dy = -2; dy <= 3; ++dy) {
                    for (int dx = -ri; dx <= ri; ++dx) {
                        for (int dz = -ri; dz <= ri; ++dz) {
                            if (dx * dx + dz * dz > effR * effR) {
                                continue;
                            }
                            BlockPos pos = center.add(dx, dy, dz);
                            if (!w.isBlockLoaded(pos)) {
                                continue;
                            }
                            IBlockState st = w.getBlockState(pos);
                            Block b = st.getBlock();
                            if ((b == Blocks.TORCH || b == Blocks.FIRE) && snuffed < maxSnuff && canBreakBlock(w, p, pos, st)) {
                                if (b == Blocks.TORCH) {
                                    b.dropBlockAsItem(w, pos, st, 0);
                                }
                                w.setBlockToAir(pos);
                                ++snuffed;
                            }
                        }
                    }
                }
                if (snuffed > 0) {
                    Fx.sound(w, at.x, at.y, at.z, "minecraft:block.fire.extinguish", 0.65f, 0.7f);
                }
                break;
            }
            case HOLY: {
                // Purification: extinguish and cleanse allies; scorch & illuminate Undead
                AxisAlignedBB allyBox = new AxisAlignedBB(at.x - effR - 1.0, at.y - 3.0, at.z - effR - 1.0,
                        at.x + effR + 1.0, at.y + 4.0, at.z + effR + 1.0);
                for (EntityPlayer pl : w.getEntitiesWithinAABB(EntityPlayer.class, allyBox)) {
                    if (pl.isBurning()) {
                        pl.extinguish();
                    }
                    pl.removePotionEffect(MobEffects.POISON);
                    pl.removePotionEffect(MobEffects.WITHER);
                    pl.removePotionEffect(MobEffects.BLINDNESS);
                    if (major) {
                        pl.removePotionEffect(MobEffects.WEAKNESS);
                    }
                }
                for (EntityLivingBase t : SkillShapes.around(w, at.x, at.y, at.z, effR + 0.5)) {
                    if (t.isEntityUndead()) {
                        t.setFire(major ? 8 : 5);
                        t.addPotionEffect(new PotionEffect(MobEffects.GLOWING, major ? 100 : 60, 0, false, false));
                    }
                }
                break;
            }
            case POISON: {
                // Blight: wither wild vegetation and corrode armor slightly
                for (EntityLivingBase t : SkillShapes.around(w, at.x, at.y, at.z, effR + 0.5)) {
                    t.addPotionEffect(new PotionEffect(MobEffects.POISON, major ? 120 : 80, major ? 1 : 0, false, false));
                    t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, major ? 90 : 50, 0, false, false));
                    if (major) {
                        Pierce.addSunder(t, w.getTotalWorldTime(), 1);
                    }
                }
                if (!worldOk) {
                    return;
                }
                int withered = 0;
                int maxWither = major ? 24 : 10;
                for (int dy = -2; dy <= 2; ++dy) {
                    for (int dx = -ri; dx <= ri; ++dx) {
                        for (int dz = -ri; dz <= ri; ++dz) {
                            if (dx * dx + dz * dz > effR * effR) {
                                continue;
                            }
                            BlockPos pos = center.add(dx, dy, dz);
                            if (!w.isBlockLoaded(pos)) {
                                continue;
                            }
                            IBlockState st = w.getBlockState(pos);
                            Block b = st.getBlock();
                            if (isWildFoliage(b) && withered < maxWither && canBreakBlock(w, p, pos, st)) {
                                w.setBlockToAir(pos);
                                ++withered;
                            }
                        }
                    }
                }
                break;
            }
            default:
                break;
        }
    }

    /** Lightweight bounded pulse (<= 5 block edits) for ongoing storms, walls, and sustained explosions. */
    private static void pulseInternal(World w, EntityPlayerMP p, SkillCtx c, Vec3d at, double r, int el) {
        double effR = Math.max(1.2, Math.min(6.0, r));
        Random rnd = w.rand;
        boolean worldOk = canModifyWorld(w, p);
        BlockPos center = new BlockPos(at);

        if (el == WIND) {
            AxisAlignedBB box = new AxisAlignedBB(at.x - effR, at.y - 2.0, at.z - effR, at.x + effR, at.y + 4.0, at.z + effR);
            for (Entity e : w.getEntitiesWithinAABB(Entity.class, box)) {
                if ((e instanceof IProjectile || e instanceof EntityFireball)
                        && !(e instanceof EntityArrow && ((EntityArrow) e).shootingEntity == p)) {
                    Vec3d away = new Vec3d(e.posX - at.x, 0.2, e.posZ - at.z);
                    if (away.lengthSquared() > 1.0E-4) {
                        Vec3d n = away.normalize().scale(0.95);
                        e.motionX = n.x;
                        e.motionY = n.y;
                        e.motionZ = n.z;
                        e.velocityChanged = true;
                    }
                }
            }
        } else if (el == HOLY) {
            AxisAlignedBB box = new AxisAlignedBB(at.x - effR, at.y - 2.0, at.z - effR, at.x + effR, at.y + 4.0, at.z + effR);
            for (EntityPlayer pl : w.getEntitiesWithinAABB(EntityPlayer.class, box)) {
                if (pl.isBurning()) {
                    pl.extinguish();
                }
                pl.removePotionEffect(MobEffects.POISON);
                pl.removePotionEffect(MobEffects.WITHER);
            }
        }

        if (!worldOk) {
            return;
        }
        int ops = 0;
        for (int tries = 0; tries < 10 && ops < 4; ++tries) {
            double ang = rnd.nextDouble() * Math.PI * 2.0;
            double dist = Math.sqrt(rnd.nextDouble()) * effR;
            int bx = MathHelper.floor(at.x + Math.cos(ang) * dist);
            int bz = MathHelper.floor(at.z + Math.sin(ang) * dist);
            int gy = MathHelper.floor(SkillShapes.ground(w, bx + 0.5, at.y + 2.0, bz + 0.5));
            BlockPos pos = new BlockPos(bx, gy, bz);
            if (!w.isBlockLoaded(pos)) {
                continue;
            }
            IBlockState st = w.getBlockState(pos);
            Block b = st.getBlock();
            switch (el) {
                case FIRE: {
                    if (b == Blocks.TNT && primeTnt(w, p, pos, st)) {
                        ++ops;
                    } else if ((b == Blocks.SNOW_LAYER || b == Blocks.ICE || b == Blocks.FROSTED_ICE) && canBreakBlock(w, p, pos, st)) {
                        w.setBlockState(pos, b == Blocks.SNOW_LAYER ? Blocks.AIR.getDefaultState() : Blocks.FLOWING_WATER.getDefaultState(), 3);
                        ++ops;
                    } else if (placeFire(w, p, pos)) {
                        ++ops;
                    }
                    break;
                }
                case ICE: {
                    BlockPos waterPos = pos.down();
                    IBlockState wst = w.getBlockState(waterPos);
                    if (b == Blocks.FIRE && canBreakBlock(w, p, pos, st)) {
                        w.setBlockToAir(pos);
                        ++ops;
                    } else if ((wst.getBlock() == Blocks.WATER || wst.getBlock() == Blocks.FLOWING_WATER)
                            && wst.getValue(BlockLiquid.LEVEL) == 0 && w.isAirBlock(pos) && canEditPos(w, p, waterPos)) {
                        w.setBlockState(waterPos, Blocks.FROSTED_ICE.getDefaultState(), 3);
                        w.scheduleUpdate(waterPos.toImmutable(), Blocks.FROSTED_ICE, 70 + rnd.nextInt(50));
                        ++ops;
                    } else if (b.isAir(st, w, pos) && canEditPos(w, p, pos) && Blocks.SNOW_LAYER.canPlaceBlockAt(w, pos)) {
                        IBlockState under = w.getBlockState(waterPos);
                        if (under.getBlock() != Blocks.ICE && under.getBlock() != Blocks.FROSTED_ICE) {
                            w.setBlockState(pos, Blocks.SNOW_LAYER.getDefaultState(), 3);
                            ++ops;
                        }
                    }
                    break;
                }
                case LIGHTNING: {
                    if (b == Blocks.TNT && primeTnt(w, p, pos, st)) {
                        ++ops;
                    } else if (b.isAir(st, w, pos) && isFlammableNeighbor(w, pos) && rnd.nextFloat() < 0.25f && placeFire(w, p, pos)) {
                        ++ops;
                    }
                    break;
                }
                case WIND: {
                    if (b == Blocks.FIRE && canBreakBlock(w, p, pos, st)) {
                        w.setBlockToAir(pos);
                        ++ops;
                    } else if ((isWildFoliage(b) || b == Blocks.WEB) && canBreakBlock(w, p, pos, st)) {
                        b.dropBlockAsItem(w, pos, st, 0);
                        w.setBlockToAir(pos);
                        ++ops;
                    }
                    break;
                }
                case SHADOW: {
                    if ((b == Blocks.TORCH || b == Blocks.FIRE) && canBreakBlock(w, p, pos, st)) {
                        if (b == Blocks.TORCH) {
                            b.dropBlockAsItem(w, pos, st, 0);
                        }
                        w.setBlockToAir(pos);
                        ++ops;
                    }
                    break;
                }
                case POISON: {
                    if (isWildFoliage(b) && canBreakBlock(w, p, pos, st)) {
                        w.setBlockToAir(pos);
                        ++ops;
                    }
                    break;
                }
                default:
                    break;
            }
        }
        // Check direct center for fire extinguishing/snuffing during pulses
        if ((el == ICE || el == WIND || el == SHADOW) && w.isBlockLoaded(center)) {
            IBlockState cst = w.getBlockState(center);
            if (cst.getBlock() == Blocks.FIRE && canBreakBlock(w, p, center, cst)) {
                w.setBlockToAir(center);
            }
        }
    }

    // ------------------------------------------------------------------ Bolt & Beam World Hooks

    /** Lightweight interaction when a direct elemental bolt strikes a block. */
    public static void boltHitBlock(SkillCtx c, BlockPos hitPos, EnumFacing side, Vec3d hitVec) {
        if (c == null || c.w == null || c.w.isRemote || c.p == null || hitPos == null) {
            return;
        }
        int el = resolveElement(c);
        if (el < 0 || !canModifyWorld(c.w, c.p) || !c.w.isBlockLoaded(hitPos)) {
            return;
        }
        World w = c.w;
        EntityPlayerMP p = c.p;
        IBlockState st = w.getBlockState(hitPos);
        Block b = st.getBlock();
        BlockPos adj = side != null ? hitPos.offset(side) : hitPos.up();

        switch (el) {
            case FIRE: {
                if (b == Blocks.TNT) {
                    primeTnt(w, p, hitPos, st);
                } else if ((b == Blocks.SNOW_LAYER || b == Blocks.SNOW || b == Blocks.ICE || b == Blocks.FROSTED_ICE) && canBreakBlock(w, p, hitPos, st)) {
                    w.setBlockState(hitPos, (b == Blocks.ICE || b == Blocks.FROSTED_ICE) ? Blocks.FLOWING_WATER.getDefaultState() : Blocks.AIR.getDefaultState(), 3);
                    Fx.sound(w, hitVec.x, hitVec.y, hitVec.z, "minecraft:block.fire.extinguish", 0.6f, 1.3f);
                } else {
                    placeFire(w, p, adj);
                }
                break;
            }
            case ICE: {
                if (w.isBlockLoaded(adj) && w.getBlockState(adj).getBlock() == Blocks.FIRE && canBreakBlock(w, p, adj, w.getBlockState(adj))) {
                    w.setBlockToAir(adj);
                    Fx.sound(w, hitVec.x, hitVec.y, hitVec.z, "minecraft:block.fire.extinguish", 0.6f, 1.4f);
                } else if (w.isBlockLoaded(adj) && w.isAirBlock(adj) && canEditPos(w, p, adj) && Blocks.SNOW_LAYER.canPlaceBlockAt(w, adj)
                        && b != Blocks.ICE && b != Blocks.FROSTED_ICE) {
                    w.setBlockState(adj, Blocks.SNOW_LAYER.getDefaultState(), 3);
                }
                break;
            }
            case LIGHTNING: {
                if (b == Blocks.TNT) {
                    primeTnt(w, p, hitPos, st);
                } else if (w.isBlockLoaded(adj) && isFlammableNeighbor(w, adj) && w.rand.nextFloat() < 0.35f) {
                    placeFire(w, p, adj);
                }
                break;
            }
            case WIND: {
                if (w.isBlockLoaded(adj) && w.getBlockState(adj).getBlock() == Blocks.FIRE && canBreakBlock(w, p, adj, w.getBlockState(adj))) {
                    w.setBlockToAir(adj);
                    Fx.sound(w, hitVec.x, hitVec.y, hitVec.z, "minecraft:block.fire.extinguish", 0.55f, 1.5f);
                } else if ((isWildFoliage(b) || b == Blocks.WEB) && canBreakBlock(w, p, hitPos, st)) {
                    b.dropBlockAsItem(w, hitPos, st, 0);
                    w.setBlockToAir(hitPos);
                }
                break;
            }
            case EARTH: {
                if (isFragile(b) && canBreakBlock(w, p, hitPos, st)) {
                    w.playEvent(2001, hitPos, Block.getStateId(st));
                    b.dropBlockAsItem(w, hitPos, st, 0);
                    w.setBlockToAir(hitPos);
                }
                break;
            }
            case SHADOW: {
                if ((b == Blocks.TORCH || b == Blocks.FIRE) && canBreakBlock(w, p, hitPos, st)) {
                    if (b == Blocks.TORCH) {
                        b.dropBlockAsItem(w, hitPos, st, 0);
                    }
                    w.setBlockToAir(hitPos);
                }
                break;
            }
            case POISON: {
                if (isWildFoliage(b) && canBreakBlock(w, p, hitPos, st)) {
                    w.setBlockToAir(hitPos);
                }
                break;
            }
            default:
                break;
        }
    }

    /** Triggered once when an elemental bolt enters water. */
    public static void boltInWater(EntitySkillBolt b, BlockPos waterPos) {
        if (b == null || b.ctx == null || b.ctx.w == null || b.ctx.w.isRemote || b.ctx.p == null) {
            return;
        }
        SkillCtx c = b.ctx;
        World w = c.w;
        int el = resolveElement(c);
        switch (el) {
            case FIRE: {
                Fx.sound(w, b.posX, b.posY, b.posZ, "minecraft:block.fire.extinguish", 0.75f, 1.25f);
                Fx.at(w, Fx.v(Fx.EXPLOSION, 1), Fx.WIND, b.posX, b.posY + 0.3, b.posZ, 1.6);
                break;
            }
            case ICE: {
                if (canModifyWorld(w, c.p)) {
                    for (int dx = -1; dx <= 1; ++dx) {
                        for (int dz = -1; dz <= 1; ++dz) {
                            if (dx * dx + dz * dz > 1) {
                                continue;
                            }
                            BlockPos p = waterPos.add(dx, 0, dz);
                            if (!w.isBlockLoaded(p)) {
                                continue;
                            }
                            IBlockState st = w.getBlockState(p);
                            if ((st.getBlock() == Blocks.WATER || st.getBlock() == Blocks.FLOWING_WATER)
                                    && st.getValue(BlockLiquid.LEVEL) == 0 && w.isAirBlock(p.up()) && canEditPos(w, c.p, p)) {
                                w.setBlockState(p, Blocks.FROSTED_ICE.getDefaultState(), 3);
                                w.scheduleUpdate(p.toImmutable(), Blocks.FROSTED_ICE, 60 + w.rand.nextInt(40));
                            }
                        }
                    }
                }
                Fx.sound(w, b.posX, b.posY, b.posZ, "minecraft:block.glass.place", 0.65f, 1.3f);
                break;
            }
            case LIGHTNING: {
                SkillCtx child = c.perkChild ? c : c.child();
                int zapped = 0;
                for (EntityLivingBase t : SkillShapes.around(w, b.posX, b.posY, b.posZ, 5.5, 4.0, 4.0)) {
                    if (!t.isWet() || zapped >= 6) {
                        continue;
                    }
                    Fx.send(w, Fx.LIGHTNING, Fx.LIGHTNING_E, b.posX, b.posY + 0.3, b.posZ,
                            t.posX, t.posY + t.height * 0.5, t.posZ, 0.7, 0.0, 5, -1);
                    DamageNumbers.markElement(t, Fx.LIGHTNING_E);
                    SkillShapes.damage(child, t, Math.max(3.0f, b.damage * 0.45f), SkillShapes.hit().noFx());
                    SkillStatus.d(t).setLong("za_st_shock", w.getTotalWorldTime() + 140L);
                    ++zapped;
                }
                if (zapped > 0) {
                    Fx.sound(w, b.posX, b.posY, b.posZ, "minecraft:entity.lightning.impact", 0.7f, 1.7f);
                }
                break;
            }
            default:
                break;
        }
    }

    /** Applies world interaction at the point where a spell beam strikes terrain. */
    public static void beamHit(SkillCtx c, Vec3d from, Vec3d dir, double len) {
        if (c == null || c.w == null || c.w.isRemote || c.p == null) {
            return;
        }
        RayTraceResult hit = c.w.rayTraceBlocks(from, from.add(dir.scale(len)), true, true, false);
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK && hit.getBlockPos() != null) {
            boltHitBlock(c, hit.getBlockPos(), hit.sideHit, hit.hitVec);
        }
    }

    // ------------------------------------------------------------------ Sustained Explosion Aftermath

    /**
     * Sustains elemental damage, lingering status effects (burn, frostbite/chill, shock, poison,
     * darkness, radiant smite, tremor), and optional periodic world pulses for the ENTIRE visual
     * duration of a multi-second explosion or blast dome.
     */
    public static void sustainExplosion(SkillCtx c, Vec3d at, double radius, float totalAftermathDmg,
            int startDelayTicks, int durationTicks, int intervalTicks, boolean worldPulses) {
        if (c == null || c.w == null || c.w.isRemote || c.p == null || at == null) {
            return;
        }
        int interval = Math.max(8, intervalTicks);
        int pulses = Math.max(1, durationTicks / interval);
        int el = resolveElement(c);
        SkillCtx child = c.perkChild ? c : c.child();
        float baseTickDmg = Math.max(1.2f, totalAftermathDmg / (float) pulses);
        double effR = Math.max(1.5, radius);

        SkillServer.repeat(Math.max(1, startDelayTicks), interval, pulses, k -> {
            if (child.p == null || child.p.isDead || child.p.world != child.w) {
                return;
            }
            World w = child.w;
            long now = w.getTotalWorldTime();
            float progress = pulses <= 1 ? 0.0f : (float) k / (float) (pulses - 1);
            // Fierce right after detonation, gradually tapering off as the explosion dome fades
            float intensity = 1.15f - 0.55f * progress;
            double curR = effR * (1.0 - 0.12 * progress);
            float dmg = baseTickDmg * intensity;

            List<EntityLivingBase> foes = SkillShapes.around(w, at.x, at.y, at.z, curR, 5.0, 9.0);
            float shadowDrain = 0.0f;
            for (EntityLivingBase t : foes) {
                double dist = t.getDistance(at.x, at.y, at.z);
                float distFactor = (float) (1.0 - 0.4 * Math.min(1.0, dist / Math.max(1.0, curR)));
                float dealtDmg = dmg * distFactor;
                if (el == HOLY && t.isEntityUndead()) {
                    dealtDmg *= 1.45f;
                }
                DamageNumbers.markElement(t, child.el);
                float before = t.getHealth();
                SkillShapes.Hit h = SkillShapes.hit().noFx().noStatus();
                if (el == FIRE) {
                    h.fire(4);
                }
                if (SkillShapes.damage(child, t, dealtDmg, h)) {
                    shadowDrain += Math.max(0.0f, before - t.getHealth());
                }
                applySustainedElementStatus(w, child, t, el, now, curR, at);
            }

            if (el == SHADOW && shadowDrain > 0.0f) {
                child.p.heal(Math.min(4.0f, shadowDrain * 0.08f));
            }
            if (el == HOLY) {
                AxisAlignedBB box = new AxisAlignedBB(at.x - curR, at.y - 3.0, at.z - curR, at.x + curR, at.y + 4.0, at.z + curR);
                for (EntityPlayer pl : w.getEntitiesWithinAABB(EntityPlayer.class, box)) {
                    pl.heal(0.8f);
                    if (pl.isBurning()) {
                        pl.extinguish();
                    }
                    pl.removePotionEffect(MobEffects.POISON);
                    pl.removePotionEffect(MobEffects.WITHER);
                }
            }

            // Periodic world pulses & subtle atmospheric crackle while the explosion persists
            if (worldPulses && el >= 0 && (k == 0 || (k * interval) % 24 < interval)) {
                pulseInternal(w, child.p, child, at, curR * 0.85, el);
            }
            if (k % 3 == 0 && progress < 0.85f) {
                playAftermathSound(w, at, el, 0.45f * (1.0f - 0.4f * progress));
            }
        });
    }

    /** Sustained elemental aftermath for Weapon Ultimates (e.g. Caster Astral Convergence 80t dome). */
    public static void sustainWeaponExplosion(EntityPlayerMP p, Vec3d at, double radius, float totalAftermathDmg,
            int fxEl, int startDelayTicks, int durationTicks, int intervalTicks) {
        if (p == null || p.world == null || p.world.isRemote || at == null) {
            return;
        }
        int el = fromFx(fxEl);
        SkillCtx c = makeElementCtx(p, el >= 0 ? el : -1, "Ultimate Aftermath");
        if (el < 0) {
            c.el = fxEl;
        }
        if (el >= 0) {
            impact(c, at, radius * 0.85, totalAftermathDmg * 0.5f, true);
        }
        sustainExplosion(c, at, radius, totalAftermathDmg, startDelayTicks, durationTicks, intervalTicks, el >= 0);
    }

    private static void applySustainedElementStatus(World w, SkillCtx c, EntityLivingBase t, int el, long now, double curR, Vec3d at) {
        if (t.isDead) {
            return;
        }
        NBTTagCompound nd = SkillStatus.d(t);
        switch (el) {
            case FIRE: {
                t.setFire(4);
                nd.setLong("za_st_char", now + 140L);
                break;
            }
            case ICE: {
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 2, false, false));
                int stacks = nd.getLong("za_st_chillT") > now ? nd.getInteger("za_st_chill") : 0;
                nd.setInteger("za_st_chill", Math.min(3, stacks + 1));
                nd.setLong("za_st_chillT", now + 120L);
                if (stacks + 1 >= 3 && nd.getLong("za_st_frozen") <= now) {
                    nd.setInteger("za_st_chill", 0);
                    nd.setLong("za_st_frozen", now + 45L);
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 45, 6, false, false));
                    Fx.sound(t, "minecraft:block.glass.place", 0.7f, 0.7f);
                }
                break;
            }
            case LIGHTNING: {
                nd.setLong("za_st_shock", now + 120L);
                if (w.rand.nextFloat() < 0.35f) {
                    Fx.send(w, Fx.LIGHTNING, Fx.LIGHTNING_E, at.x, at.y + 1.2, at.z,
                            t.posX, t.posY + t.height * 0.5, t.posZ, 0.65, 0.0, 4, -1);
                }
                break;
            }
            case WIND: {
                if (t.isNonBoss()) {
                    Vec3d away = new Vec3d(t.posX - at.x, 0.0, t.posZ - at.z);
                    if (away.lengthSquared() > 0.09) {
                        Vec3d n = away.normalize();
                        t.motionX += n.x * 0.22;
                        t.motionZ += n.z * 0.22;
                        t.motionY = Math.max(t.motionY, 0.14);
                        t.velocityChanged = true;
                    }
                }
                break;
            }
            case EARTH: {
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 35, 1, false, false));
                nd.setLong("za_st_stagger", now + 100L);
                break;
            }
            case SHADOW: {
                t.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 40, 0, false, false));
                t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 50, 0, false, false));
                nd.setLong("za_st_expose", now + 120L);
                break;
            }
            case HOLY: {
                nd.setLong("za_st_radiant", now + 120L);
                if (t.isEntityUndead()) {
                    t.setFire(4);
                    t.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 60, 0, false, false));
                }
                break;
            }
            case POISON: {
                t.addPotionEffect(new PotionEffect(MobEffects.POISON, 70, 1, false, false));
                t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 55, 0, false, false));
                break;
            }
            default:
                break;
        }
    }

    private static void playAftermathSound(World w, Vec3d at, int el, float vol) {
        switch (el) {
            case FIRE:
                Fx.sound(w, at.x, at.y, at.z, "minecraft:block.fire.ambient", vol * 1.4f, 0.85f);
                break;
            case ICE:
                Fx.sound(w, at.x, at.y, at.z, "minecraft:block.glass.place", vol * 0.7f, 1.35f);
                break;
            case LIGHTNING:
                Fx.sound(w, at.x, at.y, at.z, "minecraft:entity.lightning.impact", vol * 0.65f, 1.6f);
                break;
            case WIND:
                Fx.sound(w, at.x, at.y, at.z, "minecraft:entity.enderdragon.flap", vol * 0.75f, 1.15f);
                break;
            case EARTH:
                Fx.sound(w, at.x, at.y, at.z, "minecraft:block.gravel.break", vol, 0.65f);
                break;
            case SHADOW:
                Fx.sound(w, at.x, at.y, at.z, "minecraft:entity.wither.ambient", vol * 0.5f, 0.7f);
                break;
            case HOLY:
                Fx.sound(w, at.x, at.y, at.z, "minecraft:block.beacon.ambient", vol * 0.8f, 1.35f);
                break;
            case POISON:
                Fx.sound(w, at.x, at.y, at.z, "minecraft:block.lava.pop", vol * 0.9f, 0.75f);
                break;
            default:
                break;
        }
    }

    private static boolean hasWaterNear(World w, BlockPos center, int r) {
        for (int dy = -2; dy <= 1; ++dy) {
            for (int dx = -r; dx <= r; ++dx) {
                for (int dz = -r; dz <= r; ++dz) {
                    BlockPos p = center.add(dx, dy, dz);
                    if (w.isBlockLoaded(p) && w.getBlockState(p).getMaterial() == Material.WATER) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static SkillCtx makeElementCtx(EntityPlayerMP p, int el, String name) {
        SkillCtx c = new SkillCtx(p, new SkillCatalog.Info("undyingarcana:catalyst", "m_orb", "iron", ""), 0);
        c.name = name;
        c.magic = true;
        c.perkChild = true;
        if (el >= 0 && el < Magic.ELEMENT.length) {
            c.elId = el;
            c.element = Magic.ELEMENT[el];
            c.status = Magic.ELEMENT[el];
            c.el = Magic.ELEMENT_FX[el];
        } else {
            c.el = Fx.ARCANE;
        }
        return c;
    }
}
