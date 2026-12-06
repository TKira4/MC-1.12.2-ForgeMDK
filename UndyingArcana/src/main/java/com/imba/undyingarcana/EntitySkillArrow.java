/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityTippedArrow;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

public class EntitySkillArrow
extends EntityTippedArrow {
    private int groundTicks;

    public EntitySkillArrow(World w) {
        super(w);
        this.pickupStatus = EntityArrow.PickupStatus.DISALLOWED;
    }

    public EntitySkillArrow(World w, double x, double y, double z) {
        super(w, x, y, z);
        this.pickupStatus = EntityArrow.PickupStatus.DISALLOWED;
    }

    public void onUpdate() {
        super.onUpdate();
        if (!this.world.isRemote && (this.inGround && ++this.groundTicks > 20 || this.ticksExisted > 200)) {
            this.setDead();
        }
    }

    public boolean writeToNBTOptional(NBTTagCompound c) {
        return false;
    }
}

