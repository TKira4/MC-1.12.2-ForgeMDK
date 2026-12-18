package com.imba.undyingarcana;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Disabled in 0.19.0: flying 3D terrain block cubes looked cluttered and distracting on skills & Domains.
 * Kept as a clean no-op stub for binary compatibility.
 */
@SideOnly(Side.CLIENT)
public final class BlockDebrisClient {
    public static void spawnErupt(double cx, double cy, double cz, double radius, int count, double power) {
    }

    public static void spawnOrbit(double cx, double cy, double cz, double radius, int count, int life) {
    }

    public static void spawnDomainFloat(double cx, double cy, double cz, double radius, int count, int life) {
    }
}
