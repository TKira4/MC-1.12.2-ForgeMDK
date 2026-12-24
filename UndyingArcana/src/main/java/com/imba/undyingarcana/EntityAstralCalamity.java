package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.BossInfo;
import net.minecraft.world.World;

/**
 * Hidden Endgame Superboss: Astral Calamity (Sovereign Beyond the Stars).
 * Summoned under open Overworld night skies via Astral Calamity Sigil.
 * 3 escalating phases (100% / 66% / 33%) with Starfall Barrage, Astral Void Slash Combo,
 * Cosmic Rift Dash, Astral Pillars, Gravity Singularity Nova, Converging Triple Beams,
 * and Phase III Cataclysmic Starstorm. Drops Calamity Essence for Transcendent Relic Awakening!
 */
public class EntityAstralCalamity extends EntityLSBoss {
    private static final int COMBO = 0;
    private static final int RIFT_DASH = 1;
    private static final int STARFALL = 2;
    private static final int PILLARS = 3;
    private static final int SINGULARITY = 4;
    private static final int TRIPLE_BEAM = 5;
    private static final int CATACLYSM = 6;
    private static final int SHIFT = 7;

    private int invulnUntil = -1;
    private final List<Vec3d> beamTargets = new ArrayList<Vec3d>();

    public EntityAstralCalamity(World world) {
        super(world, BossInfo.Color.PURPLE);
        this.setSize(1.25f, 3.8f);
        this.isImmuneToFire = true;
        ItemStack blade = new ItemStack(Items.DIAMOND_SWORD);
        this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, blade);
        this.setDropChance(EntityEquipmentSlot.MAINHAND, 0.0f);
    }

    @Override
    protected String bossId() {
        return "astral_calamity";
    }

    @Override
    protected double baseHealth() {
        return 1400.0;
    }

    @Override
    protected double baseDamage() {
        return 20.0;
    }

    @Override
    protected double baseSpeed() {
        return 0.29;
    }

    @Override
    public boolean getCanSpawnHere() {
        return false;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.age < this.invulnUntil && source != DamageSource.OUT_OF_WORLD) {
            if (!this.world.isRemote && amount > 0.0f && this.ticksExisted % 4 == 0) {
                Fx.at(this.world, Fx.v(Fx.FLASH, 3), Fx.ARCANE, this.posX, this.posY + 2.2, this.posZ, 1.6);
            }
            return false;
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (this.age % 3 == 0) {
            EnumParticleTypes pt = this.phase >= 3 ? EnumParticleTypes.END_ROD
                    : (this.phase == 2 ? EnumParticleTypes.PORTAL : EnumParticleTypes.SPELL_WITCH);
            this.particles(pt, this.posX, this.posY + 3.2, this.posZ, 2 + this.phase, 0.55, 0.02);
        }
    }

    @Override
    protected void abilities(EntityLivingBase target) {
        float hp = this.getHealth() / Math.max(1.0f, this.getMaxHealth());
        int want = hp < 0.33f ? 3 : (hp < 0.66f ? 2 : 1);
        if (want > this.phase && this.move != SHIFT) {
            this.phase = want;
            this.start(SHIFT, target);
        }
        this.tickMoves(target);
    }

    @Override
    protected boolean anchored() {
        return this.move != RIFT_DASH || this.moveT < 14;
    }

    @Override
    protected boolean remembered(int m) {
        return m != SHIFT;
    }

    @Override
    protected int gapAfter() {
        return (this.phase == 1 ? 28 : (this.phase == 2 ? 20 : 14)) + this.rand.nextInt(12);
    }

    @Override
    protected int pickMove(EntityLivingBase t) {
        double d = this.getDistance(t);
        ArrayList<Integer> pool = new ArrayList<Integer>();
        weigh(pool, COMBO, d < 6.5 ? 4 : 1);
        weigh(pool, RIFT_DASH, d > 5.0 ? 3 : 1);
        weigh(pool, STARFALL, 3);
        weigh(pool, PILLARS, d > 3.5 ? 2 : 1);
        if (this.phase >= 2) {
            weigh(pool, SINGULARITY, 3);
            weigh(pool, TRIPLE_BEAM, d > 4.0 ? 3 : 2);
        }
        if (this.phase >= 3) {
            weigh(pool, CATACLYSM, 3);
        }
        return this.choose(pool);
    }

    @Override
    protected void runMove(int m, EntityLivingBase target) {
        switch (m) {
            case COMBO:
                this.combo(target);
                break;
            case RIFT_DASH:
                this.riftDash(target);
                break;
            case STARFALL:
                this.starfall(target);
                break;
            case PILLARS:
                this.pillars(target);
                break;
            case SINGULARITY:
                this.singularity(target);
                break;
            case TRIPLE_BEAM:
                this.tripleBeam(target);
                break;
            case CATACLYSM:
                this.cataclysm(target);
                break;
            case SHIFT:
                this.shift(target);
                break;
            default:
                this.end();
                break;
        }
    }

    /** 3-hit cosmic blade combo culminating in a shockwave cleave. */
    private void combo(EntityLivingBase t) {
        int[] at = new int[]{9, 22, 38};
        for (int i = 0; i < 3; ++i) {
            int wind = at[i] - 8;
            if (this.moveT == wind) {
                this.face(t);
                this.struck.clear();
                this.playAnim(i == 2 ? ANIM_RAISE : ANIM_WINDUP, 8);
                Vec3d f = this.facing();
                this.move(MoverType.SELF, f.x * 1.25, 0.0, f.z * 1.25);
                this.snd(ModSounds.id("slash_heavy"), 0.85f, i == 2 ? 0.65f : 1.25f);
                if (i == 2) {
                    Vec3d g = this.ground(this.posX + f.x * 3.4, this.posY, this.posZ + f.z * 3.4);
                    this.telegraphAt(Fx.ARCANE, g, 3.2, 8);
                }
            }
            if (this.moveT != at[i]) continue;
            Vec3d f = this.facing();
            if (i < 2) {
                this.playAnim(i == 0 ? ANIM_CLEAVE : ANIM_BACKHAND, 9);
                this.slashFx(Fx.ARCANE, i == 1, 3.8);
                this.strike(p -> this.inCone(p, 5.2, 75.0), 0.90f, 0.7, 0.18, true);
                continue;
            }
            this.playAnim(ANIM_SLAM, 14);
            Vec3d g = this.ground(this.posX + f.x * 3.4, this.posY, this.posZ + f.z * 3.4);
            Fx.sendFar(this.world, Fx.v(Fx.PILLAR, 1), Fx.ARCANE, g.x, g.y, g.z, 0.0, 1.0, 0.0, 3.6, 1.8, 16, -1, 64.0);
            Fx.sendFar(this.world, 2, Fx.HOLY, g.x, g.y + 0.25, g.z, 0.0, 0.0, 0.0, 5.2, 0.0, 10, -1, 64.0);
            Fx.shake(this.world, g.x, g.y, g.z, 18.0, 1.05f, 9);
            this.snd(ModSounds.id("meteor_impact"), 1.35f, 0.85f);
            this.strike(p -> p.getDistance(g.x, g.y, g.z) < 3.6 || nearLine(p, this.getPositionVector(), f, 10.5, 1.3),
                    1.25f, 0.7, 0.65, true);
        }
        if (this.moveT >= 54) {
            this.end();
        }
    }

    /** High-speed spatial blink-dash leaving an astral rift trail. */
    private void riftDash(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.face(t);
            this.playAnim(ANIM_LUNGE, 14);
            Vec3d f = this.facing();
            for (int i = 1; i <= 5; ++i) {
                Vec3d g = this.ground(this.posX + f.x * (double) i * 2.5, this.posY, this.posZ + f.z * (double) i * 2.5);
                this.telegraphAt(Fx.SHADOW, g, 1.35, 14);
            }
            this.snd(ModSounds.id("rift_pulse"), 1.0f, 1.25f);
        }
        if (this.moveT < 14) {
            if (this.moveT < 9) this.face(t);
            return;
        }
        if (this.moveT == 14) {
            this.playAnim(ANIM_THRUST, 12);
            this.dashDir = this.facing();
            this.snd(ModSounds.id("blink_rift"), 1.2f, 1.0f);
        }
        if (this.moveT <= 21) {
            Vec3d from = this.getPositionVector();
            this.move(MoverType.SELF, this.dashDir.x * 2.0, 0.0, this.dashDir.z * 2.0);
            Vec3d to = this.getPositionVector();
            Fx.sendFar(this.world, Fx.BEAM, Fx.ARCANE, from.x, from.y + 1.5, from.z, to.x, to.y + 1.5, to.z, 0.9, 0.0, 8, -1, 64.0);
            this.strike(p -> nearLine(p, from, this.dashDir, from.distanceTo(to) + 0.8, 1.9), 1.10f, 1.3, 0.35, true);
            return;
        }
        if (this.moveT == 22) {
            Fx.sendFar(this.world, 2, Fx.SHADOW, this.posX, this.posY + 1.0, this.posZ, 0.0, 0.0, 0.0, 3.8, 0.0, 10, -1, 64.0);
            this.motionX = 0.0;
            this.motionZ = 0.0;
        }
        if (this.moveT >= 36) {
            this.end();
        }
    }

    /** Calls down telegraphed falling star-meteors onto players and surrounding arena. */
    private void starfall(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_RAISE, 20);
            this.snd(ModSounds.id("meteor_whistle"), 1.2f, 0.95f);
            this.voice("warn");
            Fx.sendFar(this.world, Fx.v(6, 3), Fx.HOLY, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, 5.5, 0.9, 18, -1, 64.0);
        }
        if (this.moveT == 10) {
            List<Vec3d> spots = new ArrayList<Vec3d>();
            for (EntityPlayer p : this.playersNear(32.0)) {
                spots.add(this.ground(p.posX, p.posY, p.posZ));
                for (int k = 0; k < 1 + this.phase; ++k) {
                    double a = this.rand.nextDouble() * Math.PI * 2.0;
                    double r = 2.5 + this.rand.nextDouble() * 4.5;
                    spots.add(this.ground(p.posX + Math.cos(a) * r, p.posY, p.posZ + Math.sin(a) * r));
                }
            }
            int idx = 0;
            for (final Vec3d at : spots) {
                int delay = 18 + (idx++ % 5) * 4;
                this.telegraphAt(Fx.HOLY, at, 2.5, delay);
                this.later(delay, () -> {
                    Fx.sendFar(this.world, Fx.BEAM, Fx.HOLY, at.x + 2.5, at.y + 18.0, at.z - 2.0, at.x, at.y + 0.3, at.z, 1.1, 0.0, 12, -1, 72.0);
                    Fx.sendFar(this.world, Fx.v(Fx.PILLAR, 1), Fx.ARCANE, at.x, at.y, at.z, 0.0, 1.0, 0.0, 2.8, 1.4, 14, -1, 72.0);
                    Fx.shake(this.world, at.x, at.y, at.z, 16.0, 0.85f, 7);
                    this.snd(ModSounds.id("meteor_impact"), 1.0f, 0.9f + this.rand.nextFloat() * 0.25f);
                    this.struck.clear();
                    this.strike(p -> p.getDistance(at.x, at.y, at.z) < 2.85, 0.95f, 0.8, 0.45, true);
                });
            }
        }
        if (this.moveT >= 52) {
            this.end();
        }
    }

    /** Expanding ring of Astral Light Pillars radiating outward from the boss. */
    private void pillars(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_CHANNEL, 22);
            this.snd(ModSounds.id("obelisk_chime"), 1.25f, 0.7f);
            this.voice("voice");
            int spokes = 6 + this.phase * 2;
            for (int ring = 0; ring < 2; ++ring) {
                double rad = ring == 0 ? 5.0 : 10.0;
                int delay = ring == 0 ? 18 : 30;
                for (int i = 0; i < spokes; ++i) {
                    double ang = (Math.PI * 2.0 * i) / spokes + ring * 0.35;
                    final Vec3d at = this.ground(this.posX + Math.cos(ang) * rad, this.posY, this.posZ + Math.sin(ang) * rad);
                    this.telegraphAt(Fx.ARCANE, at, 2.0, delay);
                    this.later(delay, () -> {
                        Fx.sendFar(this.world, Fx.v(Fx.PILLAR, 1), Fx.ARCANE, at.x, at.y, at.z, 0.0, 1.0, 0.0, 2.2, 1.7, 14, -1, 64.0);
                        this.struck.clear();
                        this.strike(p -> p.getDistance(at.x, at.y, at.z) < 2.4, 0.90f, 0.6, 0.55, true);
                    });
                }
            }
        }
        if (this.moveT == 18 || this.moveT == 30) {
            this.playAnim(ANIM_SLAM, 10);
            this.snd(ModSounds.id("eclipse_bell"), 1.1f, this.moveT == 18 ? 1.15f : 0.85f);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 22.0, 0.9f, 8);
        }
        if (this.moveT >= 46) {
            this.end();
        }
    }

    /** Phase II+: Gravity Singularity pulls all players inward, then detonates a massive Void Supernova! */
    private void singularity(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_CHANNEL, 34);
            this.snd(ModSounds.id("rift_pulse"), 1.4f, 0.6f);
            this.telegraphAt(Fx.SHADOW, this.getPositionVector(), 8.5, 34);
            this.announce("Astral Calamity bends gravity into a Singularity!", TextFormatting.LIGHT_PURPLE);
            this.voice("warn");
        }
        if (this.moveT >= 4 && this.moveT < 32) {
            if (this.moveT % 6 == 0) {
                Fx.sendFar(this.world, 2, Fx.ARCANE, this.posX, this.posY + 1.4, this.posZ, 0.0, 0.0, 0.0, 8.5 - this.moveT * 0.22, 0.0, 8, -1, 64.0);
            }
            for (EntityPlayer p : this.playersNear(18.0)) {
                double dx = this.posX - p.posX;
                double dz = this.posZ - p.posZ;
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > 2.2 && dist < 18.0) {
                    p.motionX += (dx / dist) * 0.13;
                    p.motionZ += (dz / dist) * 0.13;
                    p.velocityChanged = true;
                }
            }
        }
        if (this.moveT == 34) {
            this.playAnim(ANIM_SLAM, 14);
            Fx.sendFar(this.world, Fx.v(Fx.PILLAR, 1), Fx.SHADOW, this.posX, this.posY, this.posZ, 0.0, 1.0, 0.0, 8.5, 2.2, 20, -1, 72.0);
            Fx.sendFar(this.world, 2, Fx.HOLY, this.posX, this.posY + 0.4, this.posZ, 0.0, 0.0, 0.0, 10.0, 0.0, 14, -1, 72.0);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 28.0, 1.6f, 14);
            this.snd(ModSounds.id("meteor_impact"), 1.8f, 0.55f);
            this.struck.clear();
            this.strike(p -> p.getDistance(this) < 8.8f, 1.35f, 1.9, 0.75, true);
            for (EntityPlayer p : this.playersNear(8.8)) {
                p.addPotionEffect(new PotionEffect(MobEffects.WITHER, 100, 1, false, false));
            }
        }
        if (this.moveT >= 52) {
            this.end();
        }
    }

    /** Phase II+: Fires 3 sequential locked-on high-energy Astral Beams. */
    private void tripleBeam(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_CHANNEL, 42);
            this.beamTargets.clear();
            this.snd(ModSounds.id("turret_beam"), 1.2f, 0.65f);
            this.voice("voice");
        }
        int[] locks = new int[]{6, 18, 30};
        int[] fires = new int[]{16, 28, 40};
        for (int i = 0; i < 3; ++i) {
            if (this.moveT == locks[i]) {
                this.face(t);
                Vec3d tg = this.ground(t.posX, t.posY, t.posZ);
                this.beamTargets.add(tg);
                this.telegraphAt(Fx.HOLY, tg, 2.4, 10);
                this.snd(ModSounds.id("obelisk_chime"), 0.85f, 1.15f + i * 0.15f);
            }
            if (this.moveT == fires[i] && i < this.beamTargets.size()) {
                Vec3d tg = this.beamTargets.get(i);
                Vec3d eye = new Vec3d(this.posX, this.posY + 2.8, this.posZ);
                Fx.sendFar(this.world, Fx.BEAM, Fx.ARCANE, eye.x, eye.y, eye.z, tg.x, tg.y + 0.6, tg.z, 1.4, 0.0, 12, -1, 72.0);
                Fx.sendFar(this.world, 2, Fx.HOLY, tg.x, tg.y + 0.3, tg.z, 0.0, 0.0, 0.0, 3.0, 0.0, 10, -1, 72.0);
                Fx.shake(this.world, tg.x, tg.y, tg.z, 16.0, 0.85f, 6);
                this.snd(ModSounds.id("turret_beam"), 1.35f, 1.1f + i * 0.1f);
                Vec3d dir = tg.subtract(eye);
                double len = dir.lengthVector();
                Vec3d norm = len > 0.01 ? dir.scale(1.0 / len) : this.facing();
                this.struck.clear();
                this.strike(p -> p.getDistance(tg.x, tg.y, tg.z) < 2.8 || nearLine(p, eye, norm, len, 1.5),
                        1.05f, 0.8, 0.35, true);
            }
        }
        if (this.moveT >= 52) {
            this.end();
        }
    }

    /** Phase III Ultimate: Cataclysmic Starstorm — calls a cosmic canopy barrage across the battlefield! */
    private void cataclysm(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.playAnim(ANIM_DOMAIN, 50);
            this.announce("The heavens fracture! CATACLYSMIC STARSTORM!", TextFormatting.DARK_PURPLE);
            this.snd(ModSounds.id("eclipse_bell"), 1.8f, 0.6f);
            this.voice("warn");
            Fx.sendFar(this.world, Fx.CINE, Fx.ARCANE, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, 3.0, 5.0, 36, -1, 80.0);
        }
        if (this.moveT == 12 || this.moveT == 26 || this.moveT == 40) {
            int count = 5;
            for (int i = 0; i < count; ++i) {
                double a = this.rand.nextDouble() * Math.PI * 2.0;
                double r = 3.0 + this.rand.nextDouble() * 12.0;
                final Vec3d at = this.ground(this.posX + Math.cos(a) * r, this.posY, this.posZ + Math.sin(a) * r);
                this.telegraphAt(Fx.HOLY, at, 2.8, 16);
                this.later(16, () -> {
                    Fx.sendFar(this.world, Fx.BEAM, Fx.ARCANE, at.x, at.y + 22.0, at.z, at.x, at.y + 0.2, at.z, 1.5, 0.0, 14, -1, 80.0);
                    Fx.sendFar(this.world, Fx.v(Fx.PILLAR, 1), Fx.HOLY, at.x, at.y, at.z, 0.0, 1.0, 0.0, 3.2, 1.8, 16, -1, 80.0);
                    Fx.shake(this.world, at.x, at.y, at.z, 20.0, 1.0f, 8);
                    this.snd(ModSounds.id("meteor_impact"), 1.15f, 0.8f + this.rand.nextFloat() * 0.3f);
                    this.struck.clear();
                    this.strike(p -> p.getDistance(at.x, at.y, at.z) < 3.1, 1.15f, 0.9, 0.5, true);
                });
            }
            for (EntityPlayer p : this.playersNear(28.0)) {
                final Vec3d at = this.ground(p.posX, p.posY, p.posZ);
                this.telegraphAt(Fx.SHADOW, at, 2.6, 18);
                this.later(18, () -> {
                    Fx.sendFar(this.world, Fx.BEAM, Fx.SHADOW, at.x, at.y + 22.0, at.z, at.x, at.y + 0.2, at.z, 1.4, 0.0, 14, -1, 80.0);
                    Fx.sendFar(this.world, 2, Fx.ARCANE, at.x, at.y + 0.25, at.z, 0.0, 0.0, 0.0, 3.4, 0.0, 12, -1, 80.0);
                    this.struck.clear();
                    this.strike(pl -> pl.getDistance(at.x, at.y, at.z) < 2.9, 1.20f, 1.0, 0.55, true);
                });
            }
        }
        if (this.moveT >= 66) {
            this.end();
        }
    }

    /** Phase II & Phase III Cosmic Ascension transition. */
    private void shift(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.invulnUntil = this.age + 48;
            this.playAnim(ANIM_DOMAIN, 46);
            Fx.sendFar(this.world, Fx.CINE, this.phase >= 3 ? Fx.HOLY : Fx.ARCANE, this.posX, this.posY, this.posZ, 0.0, 0.0, 0.0, 3.2, 4.5, 42, -1, 80.0);
            this.snd(ModSounds.id("eclipse_bell"), 1.8f, this.phase >= 3 ? 0.55f : 0.75f);
            this.voice("roar");
            this.announce(this.phase == 2
                    ? "Astral Calamity awakens the Singularity! Phase II"
                    : "Astral Calamity tears open the Starlit Abyss! Phase III", TextFormatting.GOLD);
        }
        if (this.moveT == 44) {
            this.playAnim(ANIM_SLAM, 12);
            Fx.sendFar(this.world, Fx.v(Fx.PILLAR, 1), Fx.ARCANE, this.posX, this.posY, this.posZ, 0.0, 1.0, 0.0, 9.0, 2.4, 22, -1, 80.0);
            Fx.sendFar(this.world, 2, Fx.HOLY, this.posX, this.posY + 0.4, this.posZ, 0.0, 0.0, 0.0, 11.0, 0.0, 14, -1, 80.0);
            Fx.shake(this.world, this.posX, this.posY, this.posZ, 30.0, 1.7f, 14);
            this.snd(ModSounds.id("meteor_impact"), 1.8f, 0.55f);
            this.strike(p -> p.getDistance(this) < 8.5f, 0.75f, 2.0, 0.7, true);
            if (this.phase >= 3) {
                this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(this.baseSpeed() * 1.25);
                this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getBaseValue() * 1.2);
            }
        }
        if (this.moveT >= 56) {
            this.end();
            this.gap = 12;
        }
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int looting) {
        int extra = Math.max(0, this.fighters() - 1);
        int essences = 2 + (this.rand.nextFloat() < 0.5f + 0.15f * looting ? 1 : 0) + extra;
        this.entityDropItem(new ItemStack(ModItems.CALAMITY_ESSENCE, essences), 1.0f);
        this.entityDropItem(new ItemStack(ModItems.MYTHIC_CORE, 3 + extra), 1.0f);
        this.entityDropItem(new ItemStack(ModItems.RELIC_SHARD, 16 + this.rand.nextInt(5 + looting * 2) + 4 * extra), 1.0f);
        this.entityDropItem(GateBlocks.Key.of(5), 1.0f); // Guaranteed S-Rank Gate Key
        this.entityDropItem(new ItemStack(AbyssTower.ABYSSAL_KEY), 1.0f);
        if (!ModItems.BLUEPRINTS.isEmpty()) {
            this.entityDropItem(new ItemStack(ModItems.BLUEPRINTS.get(this.rand.nextInt(ModItems.BLUEPRINTS.size()))), 1.0f);
        }
        ItemStack mbp = MythicItems.randomMythicBlueprint(this.rand);
        if (!mbp.isEmpty()) {
            this.entityDropItem(mbp, 1.0f);
        }
        if (this.rand.nextFloat() < 0.35f) {
            this.entityDropItem(new ItemStack(MythicItems.MYTHIC_HEART_STONE), 1.0f);
        }
        if (!ModItems.TOMES.isEmpty()) {
            this.entityDropItem(new ItemStack(ModItems.TOMES.get(this.rand.nextInt(ModItems.TOMES.size()))), 1.0f);
        }
        this.entityDropItem(new ItemStack(Items.NETHER_STAR), 1.0f);
    }

    @Override
    public void onDeath(DamageSource cause) {
        super.onDeath(cause);
        if (!this.world.isRemote && !this.isLesser()) {
            for (EntityPlayer p : this.playersNear(64.0)) {
                if (p instanceof EntityPlayerMP) {
                    Quests.recordAction((EntityPlayerMP) p, "astral_calamity", 1);
                }
            }
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("UaCalamityInvuln", this.invulnUntil);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.invulnUntil = tag.hasKey("UaCalamityInvuln") ? tag.getInteger("UaCalamityInvuln") : -1;
    }
}
