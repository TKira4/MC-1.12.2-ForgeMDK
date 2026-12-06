/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(value=Side.CLIENT)
public class ZombieClient {
    public static volatile boolean bloodMoon;
    private float mix;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            bloodMoon = false;
            this.mix = 0.0f;
            return;
        }
        boolean on = bloodMoon && mc.world.provider.getDimension() == 0;
        this.mix += ((on ? 1.0f : 0.0f) - this.mix) * 0.06f;
    }

    @SubscribeEvent
    public void onFog(EntityViewRenderEvent.FogColors e) {
        if (this.mix < 0.01f) {
            return;
        }
        e.setRed(e.getRed() + (0.45f - e.getRed()) * this.mix);
        e.setGreen(e.getGreen() * (1.0f - 0.8f * this.mix));
        e.setBlue(e.getBlue() * (1.0f - 0.8f * this.mix));
    }
}

