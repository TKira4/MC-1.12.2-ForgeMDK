/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillMoves;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.UndyingArcana;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializer;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class EntitySkillBolt
extends Entity {
    private static final DataParameter<Byte> ELEMENT = EntityDataManager.createKey(EntitySkillBolt.class, (DataSerializer)DataSerializers.BYTE);
    private static final DataParameter<Byte> LOOK = EntityDataManager.createKey(EntitySkillBolt.class, (DataSerializer)DataSerializers.BYTE);
    private static final DataParameter<Float> SIZE = EntityDataManager.createKey(EntitySkillBolt.class, (DataSerializer)DataSerializers.FLOAT);
    private static final DataParameter<ItemStack> ITEM = EntityDataManager.createKey(EntitySkillBolt.class, (DataSerializer)DataSerializers.ITEM_STACK);
    public SkillCtx ctx;
    public String move = "";
    public float damage;
    public int pierce;
    public int maxLife = 40;
    public double homing;
    public double radius;
    public int fire;
    public EntityLivingBase target;
    public BiConsumer<EntitySkillBolt, EntityLivingBase> onHit;
    public BiConsumer<EntitySkillBolt, Vec3d> onEnd;
    public Consumer<EntitySkillBolt> onTick;
    public boolean ghost;
    /** Times this bolt bounces off a block instead of ending there. */
    public int blockBounces;
    final Set<Integer> hit = new HashSet<Integer>();
    private boolean spent;
    private boolean touchedWater;
    private EntityLivingBase seek;
    private Vec3d sentDir;

    public EntitySkillBolt(World w) {
        super(w);
        this.setSize(0.4f, 0.4f);
        this.noClip = true;
    }

    public EntitySkillBolt(SkillCtx c, String move, int look, float size, double x, double y, double z, Vec3d vel) {
        this(c.w);
        this.ctx = c;
        this.move = move;
        this.setPosition(x, y, z);
        this.motionX = vel.x;
        this.motionY = vel.y;
        this.motionZ = vel.z;
        this.dataManager.set(ELEMENT, (byte)c.el);
        this.dataManager.set(LOOK, (byte)look);
        this.dataManager.set(SIZE, Float.valueOf(size));
    }

    protected void entityInit() {
        this.dataManager.register(ELEMENT, (byte)0);
        this.dataManager.register(LOOK, (byte)0);
        this.dataManager.register(SIZE, Float.valueOf(0.5f));
        this.dataManager.register(ITEM, ItemStack.EMPTY);
    }

    public void onUpdate() {
        RayTraceResult block;
        this.lastTickPosX = this.posX;
        this.lastTickPosY = this.posY;
        this.lastTickPosZ = this.posZ;
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        super.onUpdate();
        if (this.world.isRemote) {
            if (this.isInvisible()) {
                this.setPosition(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
                return;
            }
            UndyingArcana.proxy.boltTrail(this, ((Byte)this.dataManager.get(ELEMENT)).byteValue(), ((Float)this.dataManager.get(SIZE)).floatValue(), ((Byte)this.dataManager.get(LOOK)).byteValue());
            this.setPosition(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
            return;
        }
        if (this.spent) {
            if (this.ticksExisted >= 3) {
                this.setDead();
            }
            return;
        }
        if (this.ctx == null || this.ctx.p.isDead || this.ticksExisted > this.maxLife) {
            if (this.ctx != null) {
                SkillMoves.boltEnd(this, new Vec3d(this.posX, this.posY, this.posZ));
            }
            this.retire();
            return;
        }
        if (this.onTick != null) {
            this.onTick.accept(this);
            if (this.isDead || this.spent) {
                return;
            }
        }
        if (this.homing > 0.0 && this.ticksExisted > 2) {
            this.steer();
        }
        Vec3d from = new Vec3d(this.posX, this.posY, this.posZ);
        Vec3d to = from.addVector(this.motionX, this.motionY, this.motionZ);
        RayTraceResult rayTraceResult = block = this.ghost ? null : this.world.rayTraceBlocks(from, to, false, true, false);
        if (block != null) {
            to = block.hitVec;
        }
        float s = ((Float)this.dataManager.get(SIZE)).floatValue();
        AxisAlignedBB box = this.getEntityBoundingBox().expand(this.motionX, this.motionY, this.motionZ).grow((double)s + 0.5);
        ArrayList<Object[]> hits = new ArrayList<Object[]>();
        for (Entity e : this.world.getEntitiesWithinAABBExcludingEntity(this, box)) {
            if (!SkillShapes.isTarget(e) || this.hit.contains(e.getEntityId())) continue;
            AxisAlignedBB eb = e.getEntityBoundingBox().grow((double)s * 0.5 + 0.2);
            Vec3d hitPos = null;
            if (eb.contains(from)) {
                hitPos = from;
            } else {
                RayTraceResult r = eb.calculateIntercept(from, to);
                if (r != null) {
                    hitPos = r.hitVec;
                }
            }
            if (hitPos == null) continue;
            hits.add(new Object[]{e, hitPos, from.squareDistanceTo(hitPos)});
        }
        if (hits.size() > 1) {
            hits.sort((a, b) -> Double.compare((Double)a[2], (Double)b[2]));
        }
        for (Object[] h : hits) {
            Entity e = (Entity)h[0];
            Vec3d hp = (Vec3d)h[1];
            this.hit.add(e.getEntityId());
            this.setPosition(hp.x, hp.y, hp.z);
            SkillMoves.boltHit(this, (EntityLivingBase)e);
            if (this.pierce-- > 0) continue;
            SkillMoves.boltEnd(this, new Vec3d(e.posX, e.posY + (double)e.height * 0.5, e.posZ));
            this.retire();
            return;
        }
        if (block != null && this.blockBounces > 0 && block.sideHit != null) {
            --this.blockBounces;
            switch (block.sideHit.getAxis()) {
                case X: {
                    this.motionX = -this.motionX;
                    break;
                }
                case Y: {
                    this.motionY = -this.motionY;
                    break;
                }
                default: {
                    this.motionZ = -this.motionZ;
                }
            }
            this.setPosition(block.hitVec.x + this.motionX * 0.1, block.hitVec.y + this.motionY * 0.1, block.hitVec.z + this.motionZ * 0.1);
            this.velocityChanged = true;
            return;
        }
        if (block != null) {
            ElementalWorld.boltHitBlock(this.ctx, block.getBlockPos(), block.sideHit, block.hitVec);
            SkillMoves.boltEnd(this, block.hitVec);
            this.retire();
            return;
        }
        this.setPosition(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
        if (!this.touchedWater && !this.ghost && this.ticksExisted % 2 == 0) {
            net.minecraft.util.math.BlockPos wp = new net.minecraft.util.math.BlockPos(this.posX, this.posY, this.posZ);
            if (this.world.isBlockLoaded(wp) && this.world.getBlockState(wp).getMaterial() == net.minecraft.block.material.Material.WATER) {
                this.touchedWater = true;
                ElementalWorld.boltInWater(this, wp);
            }
        }
    }

    private void retire() {
        if (this.ticksExisted >= 3) {
            this.setDead();
            return;
        }
        this.spent = true;
        this.motionZ = 0.0;
        this.motionY = 0.0;
        this.motionX = 0.0;
        this.velocityChanged = true;
        this.setInvisible(true);
    }

    public void setItem(ItemStack s) {
        ItemStack c = s.copy();
        c.setCount(1);
        c.setTagCompound(null);
        this.dataManager.set(ITEM, c);
    }

    public ItemStack item() {
        return (ItemStack)this.dataManager.get(ITEM);
    }

    public void skip(Entity e) {
        this.hit.add(e.getEntityId());
    }

    public void clearHits() {
        this.hit.clear();
    }

    public void finish() {
        this.retire();
    }

    public int look() {
        return ((Byte)this.dataManager.get(LOOK)).byteValue();
    }

    public int element() {
        return ((Byte)this.dataManager.get(ELEMENT)).byteValue();
    }

    public float size() {
        return ((Float)this.dataManager.get(SIZE)).floatValue();
    }

    private void steer() {
        EntityLivingBase best = null;
        if (this.target != null && !this.target.isDead && this.target.getHealth() > 0.0f && !this.hit.contains(this.target.getEntityId())) {
            best = this.target;
        } else if (this.seek != null && !this.seek.isDead && this.seek.getHealth() > 0.0f && !this.hit.contains(this.seek.getEntityId()) && this.ticksExisted % 3 != 0) {
            best = this.seek;
        }
        double bd = 18.0;
        for (EntityLivingBase entityLivingBase : best != null ? Collections.<EntityLivingBase>emptyList() : SkillShapes.around(this.world, this.posX, this.posY, this.posZ, 9.0, 16.0, 6.0)) {
            if (this.hit.contains(entityLivingBase.getEntityId())) continue;
            Vec3d to = new Vec3d(entityLivingBase.posX - this.posX, entityLivingBase.posY + (double)entityLivingBase.height * 0.5 - this.posY, entityLivingBase.posZ - this.posZ);
            Vec3d v = new Vec3d(this.motionX, this.motionY, this.motionZ);
            double d = to.lengthVector();
            if (!(d < 18.0) || !(d < bd) || !(v.normalize().dotProduct(to.normalize()) > 0.3)) continue;
            bd = d;
            best = entityLivingBase;
        }
        EntityLivingBase entityLivingBase = this.seek = best == this.target ? this.seek : best;
        if (best == null) {
            return;
        }
        Vec3d v = new Vec3d(this.motionX, this.motionY, this.motionZ);
        double d = v.lengthVector();
        Vec3d want = new Vec3d(best.posX - this.posX, best.posY + (double)best.height * 0.5 - this.posY, best.posZ - this.posZ).normalize().scale(d);
        Vec3d nv = v.add(want.subtract(v).scale(this.homing)).normalize().scale(d);
        this.motionX = nv.x;
        this.motionY = nv.y;
        this.motionZ = nv.z;
        Vec3d dir = nv.normalize();
        if (this.sentDir == null || this.sentDir.dotProduct(dir) < 0.9986 || this.ticksExisted % 4 == 0) {
            this.sentDir = dir;
            this.velocityChanged = true;
        }
    }

    public boolean writeToNBTOptional(NBTTagCompound c) {
        return false;
    }

    protected void readEntityFromNBT(NBTTagCompound c) {
    }

    protected void writeEntityToNBT(NBTTagCompound c) {
    }

    public boolean isInRangeToRenderDist(double d) {
        return d < 16384.0;
    }
}

