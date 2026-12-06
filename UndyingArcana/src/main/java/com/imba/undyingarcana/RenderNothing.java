/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class RenderNothing<T extends Entity>
extends Render<T> {
    public RenderNothing(RenderManager m) {
        super(m);
    }

    public void doRender(T entity, double x, double y, double z, float yaw, float pt) {
    }

    protected ResourceLocation getEntityTexture(T entity) {
        return null;
    }
}

