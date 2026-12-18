package com.imba.undyingarcana;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Arcane Defense Turret (v0.27.0):
 * Automated magical defense spire that fires elemental beams at hostile mobs, Bandit Raiders,
 * and Blood Moon invaders. Supercharged inside a Clan Base by Base Core level & Turret Conduit upgrades!
 * Right-click cycles 3 modes: Arcane Beam (pierce) -> Frost Nova (AoE slow) -> Solar Flame (burn burst).
 */
public class ArcaneTurret extends Block {
    public static final int MODE_ARCANE = 0;
    public static final int MODE_FROST = 1;
    public static final int MODE_FLAME = 2;
    public static final String[] MODE_NAMES = {"Arcane Beam", "Frost Nova", "Solar Flame"};
    public static final String[] MODE_COL = {"\u00a7d", "\u00a7b", "\u00a76"};
    public static final int[] MODE_FX = {Fx.ARCANE, Fx.ICE, Fx.FIRE};
    private static final AxisAlignedBB BOX = new AxisAlignedBB(0.0625, 0.0, 0.0625, 0.9375, 1.0, 0.9375);

    public ArcaneTurret() {
        super(Material.ROCK);
        this.setHardness(4.0f);
        this.setResistance(45.0f);
        this.setLightLevel(0.72f);
        this.setHarvestLevel("pickaxe", 1);
    }

    public static int maxTurretsFor(Clans.Clan c) {
        return c == null ? 4 : (2 + c.level * 2);
    }

    public static int countInBase(World w, Clans.Clan c) {
        if (w == null || c == null || !c.hasBase || w.provider.getDimension() != c.dim) {
            return 0;
        }
        int n = 0;
        for (TileEntity te : w.loadedTileEntityList) {
            if (te instanceof Tile && c.contains(w, te.getPos())) {
                n++;
            }
        }
        return n;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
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
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new Tile();
    }

    @Override
    public void onBlockPlacedBy(World w, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(w, pos, state, placer, stack);
        if (w.isRemote) return;
        TileEntity te = w.getTileEntity(pos);
        if (te instanceof Tile && placer instanceof EntityPlayer) {
            Tile t = (Tile) te;
            t.ownerUuid = placer.getUniqueID().toString();
            Clans.Clan base = Clans.baseAt(w, pos);
            if (base != null) {
                t.clanId = base.id;
                int cap = maxTurretsFor(base);
                int cur = countInBase(w, base);
                if (cur > cap) {
                    placer.sendMessage(new TextComponentString("\u00a7eNote: Base turret cap (" + cap + ") exceeded; extra turrets operate at reduced power."));
                } else {
                    placer.sendMessage(new TextComponentString("\u00a7d\u2726 Arcane Defense Turret linked to \u00a76" + base.name
                            + "\u00a7d (" + cur + "/" + cap + " turrets). Right-click to switch element."));
                }
            } else {
                placer.sendMessage(new TextComponentString("\u00a7d\u2726 Arcane Defense Turret deployed! Right-click to switch mode (Arcane / Frost / Flame)."));
            }
            t.markDirty();
            Fx.at(w, Fx.RUNES, Fx.ARCANE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 1.4);
            Fx.sound(w, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, ModSounds.id("obelisk_chime"), 0.7f, 1.25f);
        }
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState state, EntityPlayer p, EnumHand hand, EnumFacing facing, float hx, float hy, float hz) {
        if (hand != EnumHand.MAIN_HAND) return true;
        if (w.isRemote) return true;
        TileEntity te = w.getTileEntity(pos);
        if (!(te instanceof Tile)) return true;
        Tile t = (Tile) te;
        Clans.Clan base = Clans.baseAt(w, pos);
        if (base != null && !Clans.friendlyTo(p, base.id) && !p.capabilities.isCreativeMode) {
            p.sendStatusMessage(new TextComponentString("\u00a7cOnly " + base.name + " members can reconfigure this turret."), true);
            return true;
        }
        t.mode = (t.mode + 1) % 3;
        t.markDirty();
        float dmg = t.effectiveDamage(base);
        double rng = t.effectiveRange(base);
        Fx.at(w, Fx.RING, MODE_FX[t.mode], pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 1.2);
        Fx.sound(w, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, ModSounds.id("obelisk_chime"), 0.7f, 0.95f + t.mode * 0.18f);
        p.sendStatusMessage(new TextComponentString(MODE_COL[t.mode] + "\u2726 Arcane Turret: " + MODE_NAMES[t.mode]
                + " \u00a77(" + String.format("%.1f", dmg) + " dmg \u00b7 " + Math.round(rng) + "m \u00b7 " + t.kills + " kills)"), true);
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World w, List<String> tip, ITooltipFlag flag) {
        tip.add("\u00a77Automated magical defense turret for Clan Bases & outposts.");
        tip.add("\u00a7dModes (Right-Click):\u00a77 Arcane Beam \u00b7 Frost Nova \u00b7 Solar Flame");
        tip.add("\u00a76Clan Synergy:\u00a77 Empowered by Base Core level & Turret Conduit upgrades!");
    }

    public static class Tile extends TileEntity implements ITickable {
        public int mode = MODE_ARCANE;
        public String ownerUuid = "";
        public String clanId = "";
        public int kills = 0;
        private int cd = 15;
        private int idleTick = 0;

        float effectiveDamage(@Nullable Clans.Clan base) {
            float d = 8.0f;
            if (base != null && !base.broken) {
                d += base.level * 1.8f;
                float[] mult = {1.0f, 1.20f, 1.40f, 1.65f};
                d *= mult[Math.max(0, Math.min(3, base.upTurret))];
            }
            if (this.mode == MODE_ARCANE) return d * 1.15f;
            if (this.mode == MODE_FROST) return d * 0.85f;
            return d;
        }

        double effectiveRange(@Nullable Clans.Clan base) {
            double r = 16.0;
            if (base != null && !base.broken) {
                r += base.level * 1.5 + base.upTurret * 3.0;
            }
            return Math.min(34.0, r);
        }

        int effectiveCooldown(@Nullable Clans.Clan base) {
            int c = 32;
            if (base != null && !base.broken) {
                int[] cut = {0, 5, 9, 13};
                c = Math.max(16, c - cut[Math.max(0, Math.min(3, base.upTurret))]);
            }
            return c;
        }

        @Override
        public void update() {
            if (this.world == null || this.world.isRemote) {
                return;
            }
            if (--this.cd > 0) {
                return;
            }
            // Idle throttle: only scan every 14 ticks when no target is found
            Clans.Clan base = Clans.baseAt(this.world, this.pos);
            double range = this.effectiveRange(base);
            if (++this.idleTick % 6 == 0) {
                Fx.at(this.world, Fx.RUNES, MODE_FX[this.mode], this.pos.getX() + 0.5, this.pos.getY() + 1.05, this.pos.getZ() + 0.5, 0.75);
            }

            EntityLiving target = this.pickTarget(base, range);
            if (target == null) {
                this.cd = 14;
                return;
            }
            this.fireAt(target, base);
            this.cd = this.effectiveCooldown(base);
        }

        @Nullable
        private EntityLiving pickTarget(@Nullable Clans.Clan base, double range) {
            AxisAlignedBB box = new AxisAlignedBB(this.pos).grow(range, Math.min(14.0, range * 0.6), range);
            List<EntityLiving> list = this.world.getEntitiesWithinAABB(EntityLiving.class, box);
            if (list.isEmpty()) return null;

            Vec3d eye = new Vec3d(this.pos.getX() + 0.5, this.pos.getY() + 1.15, this.pos.getZ() + 0.5);
            double r2 = range * range;
            EntityLiving best = null;
            double bestScore = Double.MAX_VALUE;
            for (EntityLiving m : list) {
                if (!m.isEntityAlive() || !(m instanceof IMob)) continue;
                if (m instanceof EntityClanNPC || m instanceof EntityMercenary || m instanceof EntityBossEcho || m instanceof EntityArcaneMerchant) {
                    continue;
                }
                double d2 = m.getDistanceSq(eye.x, eye.y, eye.z);
                if (d2 > r2) continue;
                Vec3d mid = new Vec3d(m.posX, m.posY + m.height * 0.55, m.posZ);
                if (this.world.rayTraceBlocks(eye, mid, false, true, false) != null) continue;

                // Prioritize Bandit Raiders and mobs attacking close to Base Core
                double score = d2;
                if (m instanceof EntityBandit && !((EntityBandit) m).raid.isEmpty()) {
                    score *= 0.45;
                }
                if (base != null && base.hasBase) {
                    score = score * 0.65 + m.getDistanceSq(base.x + 0.5, base.y + 0.5, base.z + 0.5) * 0.35;
                }
                if (score < bestScore) {
                    bestScore = score;
                    best = m;
                }
            }
            return best;
        }

        private void fireAt(EntityLiving target, @Nullable Clans.Clan base) {
            double ox = this.pos.getX() + 0.5;
            double oy = this.pos.getY() + 1.12;
            double oz = this.pos.getZ() + 0.5;
            double tx = target.posX;
            double ty = target.posY + target.height * 0.55;
            double tz = target.posZ;
            int el = MODE_FX[this.mode];
            float dmg = this.effectiveDamage(base);

            // Beam (absolute endpoint tx,ty,tz!) + impact VFX
            Fx.send(this.world, Fx.BEAM, el, ox, oy, oz, tx, ty, tz, 0.45, 0.0, 8, -1);
            Fx.at(this.world, Fx.SPELL_HIT, el, tx, ty, tz, this.mode == MODE_FROST ? 2.2 : 1.4);
            String sfx = this.mode == MODE_FROST ? "magic_ice" : (this.mode == MODE_FLAME ? "magic_fire" : "magic_lightning");
            Fx.sound(this.world, ox, oy, oz, ModSounds.id(sfx), 0.45f, 1.25f);

            boolean wasAlive = target.isEntityAlive();
            target.attackEntityFrom(DamageSource.MAGIC, dmg);

            if (this.mode == MODE_FROST) {
                target.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 80, 1));
                for (EntityLiving splash : this.world.getEntitiesWithinAABB(EntityLiving.class, target.getEntityBoundingBox().grow(3.5, 2.0, 3.5))) {
                    if (splash != target && splash instanceof IMob && splash.isEntityAlive()) {
                        splash.attackEntityFrom(DamageSource.MAGIC, dmg * 0.55f);
                        splash.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
                    }
                }
            } else if (this.mode == MODE_FLAME) {
                target.setFire(5);
                for (EntityLiving splash : this.world.getEntitiesWithinAABB(EntityLiving.class, target.getEntityBoundingBox().grow(2.6, 1.5, 2.6))) {
                    if (splash != target && splash instanceof IMob && splash.isEntityAlive()) {
                        splash.attackEntityFrom(DamageSource.MAGIC, dmg * 0.45f);
                        splash.setFire(3);
                    }
                }
            }

            if (wasAlive && !target.isEntityAlive()) {
                this.kills++;
                this.markDirty();
            }
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            n.setInteger("m", this.mode);
            n.setString("o", this.ownerUuid == null ? "" : this.ownerUuid);
            n.setString("c", this.clanId == null ? "" : this.clanId);
            n.setInteger("k", this.kills);
            return n;
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            this.mode = Math.max(0, Math.min(2, n.getInteger("m")));
            this.ownerUuid = n.getString("o");
            this.clanId = n.getString("c");
            this.kills = n.getInteger("k");
        }
    }
}
