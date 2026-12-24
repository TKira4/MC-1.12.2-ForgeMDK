package com.imba.undyingarcana;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

/**
 * What a boss does between two moves: walks up when the player is far, then keeps its own distance and circles,
 * always facing the player, and closes in as its next move comes up. After a move it stands still for a moment:
 * the time to hit back. Takes the place of the game's melee and ranged attack tasks, which ran into the player and
 * stood there.
 */
final class BossFootwork extends EntityAIBase {
    /** Ticks before the next move when a fighter closes in. */
    private static final int CLOSE = 16;

    private final EntityLSBoss boss;
    private final boolean ranged;
    /** Distance it circles at (between the two bodies), how fast it circles and steps in or out (1 = its walk). */
    private final double ring, side, step;
    /** Ticks between two changes of direction, and of standing still after a move. */
    private final int turnEvery, breath;
    /** Degrees a tick. */
    private final float turnSpeed;

    private int dir = 1, turn, path, rest, blow, shot;

    BossFootwork(EntityLSBoss boss, double ring, double side, double step, int turnEvery, int breath) {
        this.boss = boss;
        this.ranged = boss instanceof IRangedAttackMob;
        this.ring = ring;
        this.side = side;
        this.step = step;
        this.turnEvery = turnEvery;
        this.breath = breath;
        // the light ones wheel round at once, the heavy ones can be got behind
        this.turnSpeed = side >= 1.0 ? 45.0f : side >= 0.75 ? 26.0f : 15.0f;
        this.setMutexBits(3);
    }

    static BossFootwork of(EntityLSBoss b) {
        switch (b.bossId()) {
            case "bone_colossus": return new BossFootwork(b, 1.8, 0.45, 0.8, 70, 14);
            case "infernal_brute": return new BossFootwork(b, 1.8, 0.55, 0.9, 50, 12);
            case "plague_mother": return new BossFootwork(b, 3.0, 0.6, 0.7, 45, 10);
            case "thunder_warden": return new BossFootwork(b, 2.2, 0.5, 0.8, 80, 10);
            case "undying_king": return new BossFootwork(b, 2.4, 0.6, 0.85, 60, 10);
            case "fallen_seraph": return new BossFootwork(b, 3.0, 0.8, 0.9, 45, 8);
            case "gale_sovereign": return new BossFootwork(b, 4.0, 1.0, 1.0, 40, 6);
            case "crimson_matriarch": return new BossFootwork(b, 2.6, 0.75, 0.9, 40, 7);
            case "void_stalker": return new BossFootwork(b, 3.0, 1.05, 1.1, 18, 5);
            case "astral_calamity": return new BossFootwork(b, 3.5, 0.8, 0.9, 45, 7);
            case "frost_lich": return new BossFootwork(b, 8.0, 0.75, 0.8, 45, 8);
            case "mirror_lich": return new BossFootwork(b, 8.0, 0.85, 0.8, 22, 8);
            default: return new BossFootwork(b, 2.4, 0.6, 0.85, 50, 10);
        }
    }

    @Override
    public boolean shouldExecute() {
        EntityLivingBase t = this.boss.getAttackTarget();
        return t != null && t.isEntityAlive() && !(t instanceof EntityPlayer && (((EntityPlayer) t).isSpectator() || ((EntityPlayer) t).isCreative()));
    }

    @Override
    public void startExecuting() {
        this.path = 0;
        this.shot = 20;
        this.dir = this.boss.getRNG().nextBoolean() ? 1 : -1;
    }

    @Override
    public void resetTask() {
        this.boss.getNavigator().clearPath();
    }

    @Override
    public void updateTask() {
        EntityLivingBase t = this.boss.getAttackTarget();
        if (t == null) {
            return;
        }
        EntityLSBoss b = this.boss;
        b.getLookHelper().setLookPositionWithEntity(t, this.turnSpeed + 12.0f, 30.0f);
        --this.blow;
        --this.shot;
        if (b.busy()) {
            this.rest = this.breath;
            this.path = 0;
            return;
        }
        this.faceTo(t);
        double d = Math.sqrt(sq(t.posX - b.posX) + sq(t.posZ - b.posZ)) - (b.width + t.width) * 0.5;
        boolean sees = b.getEntitySenses().canSee(t);
        this.plainBlow(t, sees);
        if (this.rest > 0) {
            --this.rest;
            b.getNavigator().clearPath();
            return;
        }
        double far = this.ring + (this.ranged ? 5.0 : 3.0);
        if (d > far || !sees || b.isInWater() || Math.abs(t.posY - b.posY) > 2.5) {
            if (--this.path <= 0) {
                this.path = 6 + b.getRNG().nextInt(5);
                b.getNavigator().tryMoveToEntityLiving(t, 1.0);
            }
            return;
        }
        this.path = 0;
        b.getNavigator().clearPath();
        boolean closing = !this.ranged && b.gap <= CLOSE;
        double want = closing ? 0.7 : this.ring;
        double in = MathHelper.clamp((d - want) / 1.2, -1.0, 1.0);
        if (Math.abs(in) < 0.2) {
            in = 0.0;
        }
        // it gives ground slower than it takes it, so a player who presses still reaches it
        in *= in < 0.0 ? this.step * 0.6 : this.step;
        if (--this.turn <= 0) {
            this.turn = this.turnEvery + b.getRNG().nextInt(this.turnEvery);
            this.dir = b.getRNG().nextInt(4) == 0 ? this.dir : -this.dir;
        }
        double round = this.dir * this.side * (closing ? 0.5 : 1.0);
        if (!this.footing(in, round)) {
            this.dir = -this.dir;
            round = -round;
            if (!this.footing(in, round)) {
                round = 0.0;
                if (!this.footing(in, 0.0)) {
                    in = 0.0;
                }
            }
        }
        b.mover().step(in, round);
    }

    /** The blow of the plain melee, or the liches' bolt: only between moves (the boss itself refuses it during one). */
    private void plainBlow(EntityLivingBase t, boolean sees) {
        EntityLSBoss b = this.boss;
        if (this.ranged) {
            if (this.shot <= 0 && sees && b.getDistanceSq(t) <= 256.0) {
                this.shot = 30;
                ((IRangedAttackMob) b).attackEntityWithRangedAttack(t, 1.0f);
            }
            return;
        }
        double reach = b.width * 2.0f * b.width * 2.0f + t.width;
        if (this.blow <= 0 && sees && b.getDistanceSq(t.posX, t.getEntityBoundingBox().minY, t.posZ) <= reach) {
            this.blow = 20;
            b.swingArm(EnumHand.MAIN_HAND);
            b.attackEntityAsMob(t);
        }
    }

    private void faceTo(EntityLivingBase t) {
        EntityLSBoss b = this.boss;
        float want = (float) Math.toDegrees(Math.atan2(-(t.posX - b.posX), t.posZ - b.posZ));
        b.rotationYaw += MathHelper.clamp(MathHelper.wrapDegrees(want - b.rotationYaw), -this.turnSpeed, this.turnSpeed);
    }

    /** Solid ground and room a step that way: no pits, walls, lava or fire. */
    private boolean footing(double in, double round) {
        if (in == 0.0 && round == 0.0) {
            return true;
        }
        EntityLSBoss b = this.boss;
        double a = Math.toRadians(b.rotationYaw), c = Math.cos(a), s = Math.sin(a);
        double x = round * c - in * s, z = in * c + round * s;
        double l = Math.sqrt(x * x + z * z), far = 0.7 + b.width * 0.5;
        BlockPos at = new BlockPos(b.posX + x / l * far, b.posY + 0.1, b.posZ + z / l * far);
        if (!this.open(at) || !this.open(at.up())) {
            return false;
        }
        for (int i = 1; i <= 2; ++i) {
            IBlockState g = b.world.getBlockState(at.down(i));
            if (g.getMaterial() == Material.LAVA) {
                return false;
            }
            if (g.getMaterial().blocksMovement()) {
                return true;
            }
        }
        return false;
    }

    private boolean open(BlockPos p) {
        Material m = this.boss.world.getBlockState(p).getMaterial();
        return !m.blocksMovement() && m != Material.LAVA && m != Material.FIRE;
    }

    private static double sq(double v) {
        return v * v;
    }

    /** Steps sideways and back without turning away; the game's own only strafes at a fixed crawl. */
    static final class Mover extends EntityMoveHelper {
        private double in, round;
        private boolean stepping;

        Mover(EntityLSBoss b) {
            super(b);
        }

        /** This tick: towards (+) or away, left (+) or right, as shares of the boss's walk. */
        void step(double in, double round) {
            this.in = in;
            this.round = round;
            this.stepping = true;
        }

        @Override
        public void onUpdateMoveHelper() {
            if (!this.stepping) {
                this.entity.setMoveStrafing(0.0f);
                super.onUpdateMoveHelper();
                return;
            }
            this.stepping = false;
            this.action = Action.WAIT;
            double walk = this.entity.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue();
            // setAIMoveSpeed also sets the forward input, so it goes first
            this.entity.setAIMoveSpeed((float) (walk * walk));
            this.entity.setMoveForward((float) this.in);
            this.entity.setMoveStrafing((float) this.round);
        }
    }

    /** The body faces where the boss faces, at once: the game's own drags it after the head, away from a blow's line. */
    static final class Body extends net.minecraft.entity.EntityBodyHelper {
        private final EntityLSBoss b;

        Body(EntityLSBoss b) {
            super(b);
            this.b = b;
        }

        @Override
        public void updateRenderAngles() {
            this.b.renderYawOffset = this.b.rotationYaw;
        }
    }
}
