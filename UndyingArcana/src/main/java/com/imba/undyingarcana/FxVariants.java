package com.imba.undyingarcana;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Alternative looks for the six most used effect kinds (explosion, nova, impact, pillar, ring, flash), so skills
 * that share a kind do not all look alike. The server picks one with Fx.v(kind, variant); variant 0 is the original.
 * particles() replaces the kind's particle code, meshes() its mesh code; both return false for a variant they do not know.
 */
@SideOnly(value=Side.CLIENT)
final class FxVariants {
    static final int COUNT = 5;
    static final int[] KINDS = {Fx.EXPLOSION, Fx.NOVA, Fx.IMPACT, Fx.PILLAR, Fx.RING, Fx.FLASH};
    static final String[] KIND_NAMES = {"explosion", "nova", "impact", "pillar", "ring", "flash"};
    static final String[][] NAMES = {
        {"Burst", "Mushroom", "Shatter", "Implode", "Shock Dome"},
        {"Bloom", "Starburst", "Spiral", "Petals", "Pulse Rings"},
        {"Spark", "Cross", "Dust", "Pierce", "Ripple"},
        {"Column", "Helix", "Geyser", "Light Shaft", "Crystals"},
        {"Wave", "Double", "Segments", "Wave Wall", "Fissure"},
        {"Flash", "Star Glint", "Ring Flash", "Sparkle", "Dark Flash"}};
    private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);

    private FxVariants() {
    }

    static String name(int kind, int variant) {
        for (int i = 0; i < KINDS.length; ++i) {
            if (KINDS[i] == kind && variant >= 0 && variant < COUNT) {
                return NAMES[i][variant];
            }
        }
        return "?";
    }

    // ------------------------------------------------------------------ particles

    static boolean particles(SkillNet.MsgFx m, Entity follow) {
        int el = m.element;
        double x = m.x;
        double y = m.y;
        double z = m.z;
        switch (m.kind) {
            case Fx.EXPLOSION:
                return FxVariants.explosion(m.variant, el, x, y, z, Math.max(0.5, (double)m.size));
            case Fx.NOVA:
                return FxVariants.nova(m.variant, el, x, y, z, Math.max(0.5, (double)m.size));
            case Fx.IMPACT:
                return FxVariants.impact(m.variant, el, x, y, z, Math.max(0.4, (double)m.size), m.ax, m.ay, m.az);
            case Fx.PILLAR:
                return FxVariants.pillar(m.variant, el, x, y, z, Math.max(1.0, (double)m.size), m.extra > 0.0f ? (double)m.extra : 1.0);
            case Fx.RING:
                return FxVariants.ring(m.variant, el, x, y, z, Math.max(1.0, (double)m.size), Math.max(3, m.dur));
            case Fx.FLASH:
                return FxVariants.flash(m.variant, el, x, y, z, Math.max(0.3, (double)m.size));
            default:
                return false;
        }
    }

    private static Random rng() {
        return FxClient.RNG;
    }

    private static FxParticle glowAt(int el, double x, double y, double z, double vx, double vy, double vz, float scale, int life) {
        return FxClient.P(x, y, z, vx, vy, vz, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(scale).life(life).style(FxSprite.glowStyle(el));
    }

    private static boolean explosion(int v, int el, double x, double y, double z, double r) {
        Random R = FxVariants.rng();
        switch (v) {
            case 1: {
                // mushroom: a rising stem, then a cap that rolls outward at the top
                FxClient.P(x, y + 0.3, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(3.0 + r)).life(4).shrink(0.2f);
                for (int i = 0; i < FxClient.n(10.0 + r * 4.0); ++i) {
                    FxVariants.glowAt(el, x + FxClient.rnd(r * 0.15), y + 0.2, z + FxClient.rnd(r * 0.15), FxClient.rnd(0.02), 0.06 + R.nextDouble() * 0.05 * r, FxClient.rnd(0.02), 1.5f, 12 + R.nextInt(6)).drag(0.9f);
                }
                double top = y + r * 0.9;
                FxClient.run(age -> {
                    if (age < 5) {
                        return false;
                    }
                    int c = FxClient.n(16.0 + r * 6.0);
                    for (int i = 0; i < c; ++i) {
                        double a = Math.PI * 2 * (double)i / (double)c + R.nextDouble() * 0.2;
                        double sp = 0.05 + r * 0.03;
                        FxClient.puff(el, x, top, z, Math.cos(a) * sp, -0.01 + R.nextDouble() * 0.03, Math.sin(a) * sp, 1.8f);
                        if (i % 2 == 0) {
                            FxVariants.glowAt(el, x, top, z, Math.cos(a) * sp * 1.3, 0.0, Math.sin(a) * sp * 1.3, 1.2f, 10).drag(0.9f);
                        }
                    }
                    for (int i = 0; i < FxClient.n(4.0 + r); ++i) {
                        FxClient.P(x + FxClient.rnd(r * 0.4), top, z + FxClient.rnd(r * 0.4), FxClient.rnd(0.02), 0.03, FxClient.rnd(0.02), 2).color(FxClient.dark(el)).scale((float)(2.5 + r * 0.4)).life(30 + R.nextInt(15)).glow(false).alpha(0.7f).drag(0.95f);
                    }
                    return true;
                });
                return true;
            }
            case 2: {
                // shatter: crystal shards flung out under gravity, a hard short flash, rubble
                FxClient.P(x, y + 0.4, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(2.0 + r)).life(3).shrink(0.1f);
                for (int i = 0; i < FxClient.n(24.0 + r * 10.0); ++i) {
                    double u = R.nextDouble() * 1.2 - 0.2;
                    double a = R.nextDouble() * Math.PI * 2.0;
                    double s = Math.sqrt(Math.max(0.0, 1.0 - u * u));
                    double sp = r * 0.12 * (0.6 + R.nextDouble() * 0.8);
                    FxClient.P(x, y + 0.4, z, s * Math.cos(a) * sp, Math.abs(u) * sp + 0.1, s * Math.sin(a) * sp, 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.3f).life(16 + R.nextInt(10)).gravity(0.7f).drag(0.96f).style(FxSprite.SHARDS);
                }
                FxClient.debrisAt(x, y, z, r * 0.8, (int)(14.0 + r * 6.0));
                return true;
            }
            case 3: {
                // implode: everything is pulled into the centre for 6 ticks, then it bursts
                double R0 = r * 1.3;
                for (int i = 0; i < FxClient.n(26.0 + r * 8.0); ++i) {
                    double u = R.nextDouble() * 2.0 - 1.0;
                    double a = R.nextDouble() * Math.PI * 2.0;
                    double s = Math.sqrt(1.0 - u * u);
                    double dx = s * Math.cos(a) * R0;
                    double dy = u * R0 * 0.6;
                    double dz = s * Math.sin(a) * R0;
                    FxClient.P(x + dx, y + 0.5 + dy, z + dz, -dx / 6.0, -dy / 6.0, -dz / 6.0, 1).color(FxClient.main(el)).toColor(FxClient.core(el)).scale(1.0f).life(6).drag(1.0f).fade(false);
                }
                FxClient.run(age -> {
                    if (age < 6) {
                        return false;
                    }
                    FxClient.P(x, y + 0.5, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(4.0 + r * 2.0)).life(5).shrink(0.1f);
                    for (int i = 0; i < FxClient.n(30.0 + r * 12.0); ++i) {
                        double u = R.nextDouble() * 2.0 - 1.0;
                        double a = R.nextDouble() * Math.PI * 2.0;
                        double s = Math.sqrt(1.0 - u * u);
                        double sp = r * 0.13 * (0.6 + R.nextDouble() * 0.6);
                        FxClient.P(x, y + 0.5, z, s * Math.cos(a) * sp, u * sp * 0.7, s * Math.sin(a) * sp, i % 2 == 0 ? 1 : 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.2f).life(10 + R.nextInt(6)).drag(0.88f);
                    }
                    return true;
                });
                return true;
            }
            case 4: {
                // shock dome: a ground wave of dust under the dome mesh, little else
                int c = FxClient.n(20.0 + r * 6.0);
                for (int i = 0; i < c; ++i) {
                    double a = Math.PI * 2 * (double)i / (double)c;
                    double sp = 0.12 + r * 0.05;
                    FxClient.puff(el, x, y + 0.15, z, Math.cos(a) * sp, 0.02, Math.sin(a) * sp, 1.4f);
                }
                FxClient.P(x, y + 0.6, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(3.0 + r)).life(4).shrink(0.2f);
                FxClient.debrisAt(x, y, z, r * 1.2, (int)(8.0 + r * 4.0));
                return true;
            }
            default:
                return false;
        }
    }

    private static boolean nova(int v, int el, double x, double y, double z, double r) {
        Random R = FxVariants.rng();
        switch (v) {
            case 1: {
                // starburst: long straight needles of light
                FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(3.0 + r)).life(5).shrink(0.2f).style(FxSprite.STARRY);
                for (int i = 0; i < FxClient.n(14.0 + r * 4.0); ++i) {
                    double a = R.nextDouble() * Math.PI * 2.0;
                    double u = (R.nextDouble() - 0.5) * 0.5;
                    double sp = r * 0.22 * (0.7 + R.nextDouble() * 0.5);
                    FxClient.spark(el, x, y, z, Math.cos(a) * sp, u * sp, Math.sin(a) * sp, 1.0f, 7 + R.nextInt(3));
                }
                return true;
            }
            case 2: {
                // spiral: three arms flung out with a twist
                int c = FxClient.n(30.0 + r * 10.0);
                double base = R.nextDouble() * Math.PI * 2.0;
                for (int i = 0; i < c; ++i) {
                    double u = (double)i / (double)c;
                    double a = base + (double)(i % 3) * Math.PI * 2.0 / 3.0 + u * 2.6;
                    double sp = r * 0.11 * (0.25 + u);
                    FxVariants.glowAt(el, x, y, z, Math.cos(a) * sp, 0.01, Math.sin(a) * sp, 1.1f, 12).drag(0.88f);
                }
                FxClient.flash(el, x, y, z, r * 0.4);
                return true;
            }
            case 3: {
                // petals: the mesh opens a flower; glints sit on the petal tips
                int petals = 6;
                for (int i = 0; i < petals; ++i) {
                    double a = Math.PI * 2 * (double)i / (double)petals;
                    FxVariants.glowAt(el, x + Math.cos(a) * r * 0.85, y + 0.2, z + Math.sin(a) * r * 0.85, 0.0, 0.02, 0.0, 1.4f, 12).style(FxSprite.STARRY);
                }
                FxClient.P(x, y + 0.2, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(2.0 + r * 0.6)).life(6).shrink(0.3f);
                return true;
            }
            case 4: {
                // pulse rings: three rings of light one after another
                FxClient.run(age -> {
                    if (age % 3 == 0 && age <= 6) {
                        FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(2.0f).life(9).shrink((float)(1.5 + r * 2.5)).style(FxSprite.RINGY);
                        int c = FxClient.n(14.0 + r * 3.0);
                        for (int i = 0; i < c; ++i) {
                            double a = Math.PI * 2 * (double)i / (double)c;
                            double sp = r * 0.1;
                            FxVariants.glowAt(el, x, y, z, Math.cos(a) * sp, 0.0, Math.sin(a) * sp, 0.9f, 8).drag(0.88f);
                        }
                    }
                    return age >= 6;
                });
                return true;
            }
            default:
                return false;
        }
    }

    private static boolean impact(int v, int el, double x, double y, double z, double s, double dx, double dy, double dz) {
        Random R = FxVariants.rng();
        double dl = Math.sqrt(dx * dx + dy * dy + dz * dz);
        switch (v) {
            case 1: {
                // cross: an X of light (mesh) and a few sparks
                FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(1.6 * s)).life(3).shrink(0.2f);
                for (int i = 0; i < FxClient.n(5.0 * s); ++i) {
                    FxClient.spark(el, x, y, z, FxClient.rnd(0.3), FxClient.rnd(0.3) + 0.05, FxClient.rnd(0.3), 0.7f, 7 + R.nextInt(3));
                }
                return true;
            }
            case 2: {
                // dust: a heavy hit that throws up the ground
                FxClient.debrisAt(x, y - 0.8, z, 0.6 * s, (int)(6.0 + 4.0 * s));
                for (int i = 0; i < 8; ++i) {
                    double a = Math.PI * 2 * (double)i / 8.0;
                    FxClient.puff(el, x, y - 0.6, z, Math.cos(a) * 0.09 * s, 0.03, Math.sin(a) * 0.09 * s, 1.1f);
                }
                FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(1.4 * s)).life(3).shrink(0.2f);
                return true;
            }
            case 3: {
                // pierce: a spray out the other side of the target
                double ux = dl > 1.0E-3 ? dx / dl : 0.0;
                double uy = dl > 1.0E-3 ? dy / dl : 1.0;
                double uz = dl > 1.0E-3 ? dz / dl : 0.0;
                for (int i = 0; i < FxClient.n(10.0 * s); ++i) {
                    double sp = 0.35 + R.nextDouble() * 0.3;
                    FxClient.spark(el, x, y, z, ux * sp + FxClient.rnd(0.12), uy * sp + FxClient.rnd(0.12), uz * sp + FxClient.rnd(0.12), 0.8f, 6 + R.nextInt(4));
                }
                FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(1.2 * s)).life(3).shrink(0.2f);
                return true;
            }
            case 4: {
                // ripple: a ring of light spreading from the point of impact
                FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(1.5 * s)).life(3).shrink(0.2f);
                FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale((float)(1.2 * s)).life(7).shrink(4.0f).style(FxSprite.RINGY);
                for (int i = 0; i < FxClient.n(4.0 * s); ++i) {
                    FxClient.spark(el, x, y, z, FxClient.rnd(0.2), FxClient.rnd(0.2), FxClient.rnd(0.2), 0.6f, 6);
                }
                return true;
            }
            default:
                return false;
        }
    }

    private static boolean pillar(int v, int el, double x, double y, double z, double h, double w) {
        Random R = FxVariants.rng();
        switch (v) {
            case 1: {
                // helix: two strands winding up
                FxClient.run(age -> {
                    if (age > 9) {
                        return true;
                    }
                    double top = h * Math.min(1.0, (double)(age + 1) / 4.0);
                    for (double d = 0.0; d < top; d += 0.4) {
                        for (int arm = 0; arm < 2; ++arm) {
                            double a = (double)arm * Math.PI + d * 2.4 + (double)age * 0.5;
                            FxClient.P(x + Math.cos(a) * w * 0.55, y + d, z + Math.sin(a) * w * 0.55, 0.0, 0.02, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale((float)(0.9 * w)).life(4).shrink(0.3f);
                        }
                    }
                    return false;
                });
                return true;
            }
            case 2: {
                // geyser: it erupts from the ground and rains back down
                double v0 = Math.sqrt(0.08 * h);
                for (int i = 0; i < 10; ++i) {
                    double a = Math.PI * 2 * (double)i / 10.0;
                    FxClient.puff(el, x, y + 0.1, z, Math.cos(a) * 0.12, 0.04, Math.sin(a) * 0.12, 1.3f);
                }
                FxClient.run(age -> {
                    if (age > 7) {
                        return true;
                    }
                    for (int i = 0; i < FxClient.n(6.0 * w); ++i) {
                        FxVariants.glowAt(el, x + FxClient.rnd(w * 0.3), y + 0.2, z + FxClient.rnd(w * 0.3), FxClient.rnd(0.06), v0 * (0.8 + R.nextDouble() * 0.3), FxClient.rnd(0.06), 1.2f, 22 + R.nextInt(8)).gravity(1.0f).drag(0.99f);
                    }
                    return false;
                });
                return true;
            }
            case 3: {
                // light shaft: light falls from above, motes rise from the ground
                for (int i = 0; i < FxClient.n(10.0 + h * 2.0); ++i) {
                    FxVariants.glowAt(el, x + FxClient.rnd(w * 0.35), y + h * R.nextDouble(), z + FxClient.rnd(w * 0.35), 0.0, -0.18, 0.0, 0.9f, 8 + R.nextInt(5));
                }
                for (int i = 0; i < FxClient.n(8.0 * w); ++i) {
                    FxVariants.glowAt(el, x + FxClient.rnd(w), y + 0.1, z + FxClient.rnd(w), 0.0, 0.04 + R.nextDouble() * 0.03, 0.0, 0.7f, 20).style(FxSprite.STARRY);
                }
                return true;
            }
            case 4: {
                // crystals: a cluster of spikes (mesh), shards and rubble at the base
                for (int i = 0; i < FxClient.n(10.0 * w); ++i) {
                    FxClient.P(x + FxClient.rnd(w), y + 0.2, z + FxClient.rnd(w), FxClient.rnd(0.12), 0.15 + R.nextDouble() * 0.15, FxClient.rnd(0.12), 0).color(FxClient.core(el)).toColor(FxClient.main(el)).scale(1.0f).life(14).gravity(0.6f).style(FxSprite.SHARDS);
                }
                FxClient.debrisAt(x, y, z, w, (int)(6.0 + w * 4.0));
                return true;
            }
            default:
                return false;
        }
    }

    private static boolean ring(int v, int el, double x, double y, double z, double rMax, int dur) {
        Random R = FxVariants.rng();
        switch (v) {
            case 1: {
                // double: two waves, the second half a beat later
                FxVariants.ringJob(el, x, y, z, rMax, dur, 0, 0.7);
                FxVariants.ringJob(el, x, y, z, rMax * 0.65, dur, Math.max(2, dur / 2), 0.5);
                return true;
            }
            case 2: {
                // segments: sparks only where the turning arcs are
                FxClient.run(age -> {
                    if (age > dur) {
                        return true;
                    }
                    double t = (double)(age + 1) / (double)(dur + 1);
                    double r = rMax * (1.0 - (1.0 - t) * (1.0 - t));
                    for (int s = 0; s < 6; ++s) {
                        double a = Math.PI * 2 * (double)s / 6.0 + (double)age * 0.15;
                        FxVariants.glowAt(el, x + Math.cos(a) * r, y + 0.3, z + Math.sin(a) * r, 0.0, 0.02, 0.0, 1.1f, 5).style(FxSprite.STARRY);
                    }
                    return false;
                });
                return true;
            }
            case 3: {
                // wave wall: the wave rises as it spreads
                FxClient.run(age -> {
                    if (age > dur) {
                        return true;
                    }
                    double t = (double)(age + 1) / (double)(dur + 1);
                    double r = rMax * (1.0 - (1.0 - t) * (1.0 - t));
                    int c = FxClient.n(8.0 + r * 4.0);
                    for (int i = 0; i < c; ++i) {
                        double a = Math.PI * 2 * (double)i / (double)c + R.nextDouble() * 0.2;
                        FxVariants.glowAt(el, x + Math.cos(a) * r, y + 0.2, z + Math.sin(a) * r, 0.0, 0.12 + R.nextDouble() * 0.06, 0.0, 1.0f, 7).drag(0.9f);
                    }
                    return false;
                });
                return true;
            }
            case 4: {
                // fissure: no light, the ground cracks open in a ring
                FxClient.run(age -> {
                    if (age > dur) {
                        return true;
                    }
                    double t = (double)(age + 1) / (double)(dur + 1);
                    double r = rMax * (1.0 - (1.0 - t) * (1.0 - t));
                    int c = FxClient.n(4.0 + r * 2.0);
                    for (int i = 0; i < c; ++i) {
                        double a = R.nextDouble() * Math.PI * 2.0;
                        FxClient.debrisAt(x + Math.cos(a) * r, y, z + Math.sin(a) * r, 0.3, 1);
                        if (i % 2 == 0) {
                            FxClient.P(x + Math.cos(a) * r, y + 0.2, z + Math.sin(a) * r, 0.0, 0.05, 0.0, 2).color(FxClient.dark(el)).scale(2.0f).life(20).glow(false).alpha(0.6f).drag(0.94f);
                        }
                    }
                    return false;
                });
                return true;
            }
            default:
                return false;
        }
    }

    private static void ringJob(int el, double x, double y, double z, double rMax, int dur, int delay, double density) {
        FxClient.run(age -> {
            int a0 = age - delay;
            if (a0 < 0) {
                return false;
            }
            if (a0 > dur) {
                return true;
            }
            double t = (double)(a0 + 1) / (double)(dur + 1);
            double r = rMax * (1.0 - (1.0 - t) * (1.0 - t));
            int c = FxClient.n((10.0 + r * 7.0) * density);
            for (int i = 0; i < c; ++i) {
                double a = Math.PI * 2 * (double)i / (double)c;
                FxVariants.glowAt(el, x + Math.cos(a) * r, y + 0.3, z + Math.sin(a) * r, Math.cos(a) * 0.05, 0.02, Math.sin(a) * 0.05, 1.0f, 5);
            }
            return false;
        });
    }

    private static boolean flash(int v, int el, double x, double y, double z, double s) {
        Random R = FxVariants.rng();
        switch (v) {
            case 1: {
                // star glint: one big four-point star (and the lens lines of the mesh)
                FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale((float)(5.0 + s * 3.0)).life(7).shrink(0.3f).style(FxSprite.STARRY);
                return true;
            }
            case 2: {
                // ring flash: a short burst and a ring that races out
                FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).scale((float)(3.0 + s * 2.0)).life(3).shrink(0.1f);
                FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale((float)(2.0 + s)).life(8).shrink((float)(3.0 + s)).style(FxSprite.RINGY);
                return true;
            }
            case 3: {
                // sparkle: little stars wink in and out around it for half a second
                FxClient.run(age -> {
                    if (age > 10) {
                        return true;
                    }
                    for (int i = 0; i < 3; ++i) {
                        double rr = s + 0.6;
                        FxClient.P(x + FxClient.rnd(rr), y + FxClient.rnd(rr), z + FxClient.rnd(rr), 0.0, 0.01, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale((float)(0.8 + R.nextDouble() * 0.6)).life(5 + R.nextInt(3)).shrink(0.2f).style(FxSprite.STARRY);
                    }
                    return false;
                });
                return true;
            }
            case 4: {
                // dark flash: a burst of darkness with a bright rim
                FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(0.04f, 0.02f, 0.06f).toColor(FxClient.dark(el)).scale((float)(4.0 + s * 2.0)).life(6).shrink(1.6f);
                FxClient.P(x, y, z, 0.0, 0.0, 0.0, 1).color(FxClient.core(el)).toColor(FxClient.main(el)).scale((float)(2.5 + s)).life(6).shrink((float)(2.0 + s * 0.5)).style(FxSprite.RINGY);
                for (int i = 0; i < FxClient.n(6.0 + s * 3.0); ++i) {
                    FxClient.P(x, y, z, FxClient.rnd(0.25), FxClient.rnd(0.25), FxClient.rnd(0.25), 0).color(0.05f, 0.03f, 0.08f).scale(0.9f).life(8).drag(0.85f);
                }
                return true;
            }
            default:
                return false;
        }
    }

    // ------------------------------------------------------------------ meshes

    static boolean meshes(SkillNet.MsgFx m, Vec3d pos, Vec3d dir, Entity follow) {
        int el = m.element;
        int v = m.variant;
        double s = m.size;
        long seed = m.seed;
        switch (m.kind) {
            case Fx.EXPLOSION: {
                double r = Math.max(0.5, s);
                switch (v) {
                    case 1: {
                        FxMesh.Orb o = new FxMesh.Orb(pos.addVector(0.0, 0.4, 0.0), pos.addVector(0.0, r * 0.9, 0.0), r * 0.45, 7);
                        o.trail = 0.35;
                        FxVariants.add(o, el);
                        FxVariants.add(new VRing(pos.addVector(0.0, 0.08, 0.0), r * 1.3, 9, 0), el);
                        FxVariants.add(new VRing(pos.addVector(0.0, r * 0.9, 0.0), r * 0.9, 12, 5), el);
                        return true;
                    }
                    case 2: {
                        FxVariants.add(new Rays(pos.addVector(0.0, 0.4, 0.0), r * 1.5, 18, seed, 6, 0.4), el);
                        FxVariants.add(new FxMesh.Orb(pos.addVector(0.0, 0.4, 0.0), pos.addVector(0.0, 0.4, 0.0), r * 0.35, 4), el);
                        return true;
                    }
                    case 3: {
                        FxVariants.add(new Implode(pos.addVector(0.0, 0.5, 0.0), r, 6, 14), el);
                        return true;
                    }
                    case 4: {
                        FxVariants.add(new Shell(pos, r * 1.4, 11), el);
                        VRing g = new VRing(pos.addVector(0.0, 0.08, 0.0), r * 1.6, 10, 0);
                        g.wall = 0.6;
                        FxVariants.add(g, el);
                        return true;
                    }
                    default:
                        return false;
                }
            }
            case Fx.NOVA: {
                double r = Math.max(0.5, s);
                switch (v) {
                    case 1: {
                        FxVariants.add(new Rays(pos, r * 1.3, 20, seed, 7, 0.0), el);
                        return true;
                    }
                    case 2: {
                        VRing g = new VRing(pos, r, 10, 0);
                        g.segs = 3;
                        g.spin = 0.3;
                        FxVariants.add(g, el);
                        FxVariants.add(new FxMesh.Orb(pos, pos, r * 0.35, 6), el);
                        return true;
                    }
                    case 3: {
                        FxVariants.add(new Petals(pos.addVector(0.0, 0.1, 0.0), r * 0.9, 6, 12), el);
                        return true;
                    }
                    case 4: {
                        for (int i = 0; i < 3; ++i) {
                            FxVariants.add(new VRing(pos, r, 9 + i * 3, i * 3), el);
                        }
                        return true;
                    }
                    default:
                        return false;
                }
            }
            case Fx.IMPACT: {
                double sz = Math.max(0.4, s);
                boolean hasDir = dir.lengthSquared() > 1.0E-4;
                switch (v) {
                    case 1: {
                        FxVariants.add(new Cross(pos, 0.5 + 0.5 * sz, false, 5), el);
                        return true;
                    }
                    case 2: {
                        FxVariants.add(new VRing(pos.addVector(0.0, -0.7, 0.0), 1.2 * sz, 6, 0), el);
                        return true;
                    }
                    case 3: {
                        Vec3d d = hasDir ? dir.normalize() : UP;
                        FxVariants.add(new Rays(pos, 1.0, new Vec3d[]{d.scale(1.5 + sz), d.scale(-0.6)}, 4), el);
                        return true;
                    }
                    case 4: {
                        FxVariants.add(new Ripple(pos, hasDir ? dir.normalize() : UP, 0.8 + 0.6 * sz, 7), el);
                        return true;
                    }
                    default:
                        return false;
                }
            }
            case Fx.PILLAR: {
                double h = Math.max(1.0, s);
                double w = Math.max(0.3, m.extra > 0.0f ? (double)m.extra * 0.5 : 0.5);
                switch (v) {
                    case 1: {
                        FxVariants.add(new Helix(pos, h, w, Math.max(8, m.dur + 4)), el);
                        return true;
                    }
                    case 2: {
                        FxVariants.add(new FxMesh.Pillar(pos, h, w * 0.4, 7), el);
                        FxVariants.add(new VRing(pos.addVector(0.0, 0.08, 0.0), w * 3.0, 8, 0), el);
                        return true;
                    }
                    case 3: {
                        FxVariants.add(new Shaft(pos, h, w, Math.max(10, m.dur + 6)), el);
                        return true;
                    }
                    case 4: {
                        FxVariants.add(new Crystals(pos, h * 0.6, w * 2.0, seed, Math.max(14, m.dur + 8)), el);
                        return true;
                    }
                    default:
                        return false;
                }
            }
            case Fx.RING: {
                double r = Math.max(1.0, s);
                int life = Math.max(4, m.dur + 2);
                Vec3d c = pos.addVector(0.0, 0.08, 0.0);
                switch (v) {
                    case 1: {
                        VRing a = new VRing(c, r, life, 0);
                        a.wall = 0.9;
                        FxVariants.add(a, el);
                        FxVariants.add(new VRing(c, r * 0.65, life + life / 2, life / 2), el);
                        return true;
                    }
                    case 2: {
                        VRing a = new VRing(c, r, life, 0);
                        a.segs = 6;
                        a.spin = 0.15;
                        a.wall = 0.6;
                        FxVariants.add(a, el);
                        return true;
                    }
                    case 3: {
                        VRing a = new VRing(c, r, life, 0);
                        a.wall = 2.2;
                        FxVariants.add(a, el);
                        return true;
                    }
                    case 4: {
                        VRing a = new VRing(c, r, life + 4, 0);
                        a.dark = true;
                        FxVariants.add(a, el);
                        return true;
                    }
                    default:
                        return false;
                }
            }
            case Fx.FLASH: {
                double sz = Math.max(0.3, s);
                switch (v) {
                    case 1: {
                        FxVariants.add(new Cross(pos, 1.0 + sz * 1.6, true, 6), el);
                        return true;
                    }
                    case 2: {
                        FxVariants.add(new FxMesh.Orb(pos, pos, 0.4 + sz * 0.6, 4), el);
                        return true;
                    }
                    case 3:
                    case 4:
                        return true;
                    default:
                        return false;
                }
            }
            default:
                return false;
        }
    }

    private static void add(FxMesh.Mesh m, int el) {
        m.el = el;
        FxMesh.add(m);
    }

    /** A horizontal wave ring: delayed start, optional wall, split into turning arcs, or dark (no glow). */
    static final class VRing
    extends FxMesh.Mesh {
        final Vec3d c;
        final double rMax;
        final int delay;
        double wall;
        int segs;
        double spin;
        boolean dark;

        VRing(Vec3d c, double rMax, int life, int delay) {
            this.c = c;
            this.rMax = rMax;
            this.life = Math.max(delay + 2, life);
            this.delay = delay;
        }

        @Override
        Vec3d centre() {
            return this.c;
        }

        @Override
        double radius() {
            return this.rMax * 1.05 + 1.6 + this.wall;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double tt = t - (double)this.delay;
            if (tt < 0.0) {
                return;
            }
            double k = Math.min(1.0, tt / (double)(this.life - this.delay));
            double r = this.rMax * (1.0 - (1.0 - k) * (1.0 - k));
            double a = 1.0 - k;
            double bw = 0.35 + this.rMax * 0.08;
            float[] in = this.dark ? this.dark() : this.main();
            float[] out = this.dark ? this.dark() : this.core();
            double h = this.wall > 0.0 ? this.wall * (1.0 - k) + 0.2 : 0.0;
            if (this.segs <= 0) {
                FxMesh.flatRing(b, this.c.x, this.c.y, this.c.z, FxMesh.seg(56, 20), Math.max(0.0, r - bw), r, r + bw * 0.35, in, out, a * 0.8, a, h, a * 0.6);
                return;
            }
            int sub = FxMesh.seg(8, 4);
            double span = Math.PI * 2 / (double)this.segs;
            for (int s = 0; s < this.segs; ++s) {
                double a0 = span * (double)s + this.spin * t;
                double a1 = a0 + span * 0.55;
                for (int i = 0; i < sub; ++i) {
                    double u0 = a0 + (a1 - a0) * (double)i / (double)sub;
                    double u1 = a0 + (a1 - a0) * (double)(i + 1) / (double)sub;
                    double c0 = Math.cos(u0);
                    double s0 = Math.sin(u0);
                    double c1 = Math.cos(u1);
                    double s1 = Math.sin(u1);
                    double ri = Math.max(0.0, r - bw);
                    double ro = r + bw * 0.5;
                    FxMesh.quad(b, this.c.x + c0 * ri, this.c.y, this.c.z + s0 * ri, this.c.x + c1 * ri, this.c.y, this.c.z + s1 * ri, this.c.x + c1 * r, this.c.y, this.c.z + s1 * r, this.c.x + c0 * r, this.c.y, this.c.z + s0 * r, in, 0.0, 0.0, a, a);
                    FxMesh.quad(b, this.c.x + c0 * r, this.c.y, this.c.z + s0 * r, this.c.x + c1 * r, this.c.y, this.c.z + s1 * r, this.c.x + c1 * ro, this.c.y, this.c.z + s1 * ro, this.c.x + c0 * ro, this.c.y, this.c.z + s0 * ro, out, a, a, 0.0, 0.0);
                    if (h > 0.0) {
                        FxMesh.quad(b, this.c.x + c0 * r, this.c.y, this.c.z + s0 * r, this.c.x + c1 * r, this.c.y, this.c.z + s1 * r, this.c.x + c1 * r, this.c.y + h, this.c.z + s1 * r, this.c.x + c0 * r, this.c.y + h, this.c.z + s0 * r, in, a * 0.6, a * 0.6, 0.0, 0.0);
                    }
                }
            }
        }
    }

    /** Tapered spikes of light shooting out from a point. */
    static final class Rays
    extends FxMesh.Mesh {
        final Vec3d c;
        final double r;
        final Vec3d[] rays;

        Rays(Vec3d c, double r, int n, long seed, int life, double upBias) {
            this.c = c;
            this.r = r;
            Random rr = new Random(seed);
            this.rays = new Vec3d[n];
            for (int i = 0; i < n; ++i) {
                double a = Math.PI * 2 * (double)i / (double)n + rr.nextDouble() * 0.25;
                double up = (rr.nextDouble() - 0.5) * 0.5 + upBias;
                this.rays[i] = new Vec3d(Math.cos(a), up, Math.sin(a)).normalize().scale(0.6 + rr.nextDouble() * 0.6);
            }
            this.life = life;
        }

        Rays(Vec3d c, double r, Vec3d[] rays, int life) {
            this.c = c;
            this.r = r;
            this.rays = rays;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c;
        }

        @Override
        double radius() {
            double m = 0.0;
            for (Vec3d v : this.rays) {
                m = Math.max(m, v.lengthVector());
            }
            return this.r * m * 1.4 + 0.6;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double k = Math.min(1.0, t / (double)this.life);
            double fade = 1.0 - k * k;
            double grow = 1.0 - (1.0 - Math.min(1.0, t / 2.0)) * (1.0 - Math.min(1.0, t / 2.0));
            for (Vec3d ray : this.rays) {
                Vec3d p0 = this.c.add(ray.scale(this.r * (0.05 + 0.35 * k)));
                Vec3d p1 = this.c.add(ray.scale(this.r * (0.3 + 0.9 * grow)));
                FxMesh.taper(b, new Vec3d[]{p0, p0.add(p1.subtract(p0).scale(0.5)), p1}, 0.1 + this.r * 0.025, fade, cam, this.main(), this.core());
            }
        }
    }

    /** Pulled into a shrinking core, then a burst. */
    static final class Implode
    extends FxMesh.Mesh {
        final Vec3d c;
        final double r;
        final int delay;

        Implode(Vec3d c, double r, int delay, int life) {
            this.c = c;
            this.r = r;
            this.delay = delay;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c;
        }

        @Override
        double radius() {
            return this.r * 2.4 + 0.6;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            if (t < (double)this.delay) {
                double k = t / (double)this.delay;
                double rr = this.r * 1.3 * (1.0 - k) + 0.2;
                FxMesh.flatRing(b, this.c.x, this.c.y - 0.3, this.c.z, FxMesh.seg(40, 16), Math.max(0.0, rr - 0.3), rr, rr + 0.1, this.main(), this.core(), 0.6 * k, 0.8 * k, 0.0, 0.0);
                FxMesh.disc(b, this.c, this.r * 0.15 + this.r * 0.2 * k, cam, this.core(), this.main(), 0.4 + 0.6 * k);
                return;
            }
            double u = Math.min(1.0, (t - (double)this.delay) / (double)(this.life - this.delay));
            double e = 1.0 - (1.0 - u) * (1.0 - u);
            FxMesh.disc(b, this.c, this.r * (0.8 + 1.4 * e), cam, this.main(), this.dark(), (1.0 - u) * 0.5);
            FxMesh.disc(b, this.c, this.r * (0.4 + 0.8 * e), cam, this.core(), this.main(), 1.0 - u);
        }
    }

    /** A see-through half sphere that swells and fades: a shock dome. */
    static final class Shell
    extends FxMesh.Mesh {
        final Vec3d c;
        final double R;

        Shell(Vec3d c, double R, int life) {
            this.c = c;
            this.R = R;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c.addVector(0.0, this.R * 0.5, 0.0);
        }

        @Override
        double radius() {
            return this.R * 1.2 + 0.6;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double k = Math.min(1.0, t / (double)this.life);
            double r = this.R * (1.0 - Math.pow(1.0 - k, 3.0));
            double a = (1.0 - k) * 0.55;
            int n = FxMesh.seg(28, 14);
            int lat = 6;
            double[] cs = FxMesh.cosTable(n);
            double[] sn = FxMesh.sinTable(n);
            float[] col = this.main();
            for (int j = 0; j < lat; ++j) {
                double p0 = Math.PI / 2.0 * (double)j / (double)lat;
                double p1 = Math.PI / 2.0 * (double)(j + 1) / (double)lat;
                double r0 = Math.cos(p0) * r;
                double r1 = Math.cos(p1) * r;
                double y0 = this.c.y + Math.sin(p0) * r;
                double y1 = this.c.y + Math.sin(p1) * r;
                double a0 = a * (1.0 - (double)j / (double)lat * 0.8);
                double a1 = a * (1.0 - (double)(j + 1) / (double)lat * 0.8);
                for (int i = 0; i < n; ++i) {
                    FxMesh.quad(b, this.c.x + cs[i] * r0, y0, this.c.z + sn[i] * r0, this.c.x + cs[i + 1] * r0, y0, this.c.z + sn[i + 1] * r0, this.c.x + cs[i + 1] * r1, y1, this.c.z + sn[i + 1] * r1, this.c.x + cs[i] * r1, y1, this.c.z + sn[i] * r1, col, a0, a0, a1, a1);
                }
            }
            FxMesh.flatRing(b, this.c.x, this.c.y + 0.06, this.c.z, n, Math.max(0.0, r - 0.6), r, r + 0.25, this.main(), this.core(), a, a * 1.4, 0.0, 0.0);
        }
    }

    /** A flower of light petals opening flat on the ground. */
    static final class Petals
    extends FxMesh.Mesh {
        final Vec3d c;
        final double r;
        final int n;

        Petals(Vec3d c, double r, int n, int life) {
            this.c = c;
            this.r = r;
            this.n = n;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c;
        }

        @Override
        double radius() {
            return this.r + 0.8;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double open = Math.min(1.0, t / ((double)this.life * 0.4));
            open = 1.0 - (1.0 - open) * (1.0 - open);
            double fade = this.fade(t, 0.0, (double)this.life * 0.5);
            for (int layer = 0; layer < 2; ++layer) {
                double L = this.r * (0.3 + 0.7 * open) * (layer == 0 ? 1.0 : 0.6);
                double W = L * 0.32;
                float[] col = layer == 0 ? this.main() : this.core();
                double a = fade * (layer == 0 ? 0.7 : 0.9);
                double off = layer == 0 ? 0.0 : Math.PI / (double)this.n;
                for (int i = 0; i < this.n; ++i) {
                    double ang = Math.PI * 2 * (double)i / (double)this.n + off + t * 0.03;
                    double dx = Math.cos(ang);
                    double dz = Math.sin(ang);
                    Vec3d tip = this.c.addVector(dx * L, 0.12 * L * open, dz * L);
                    Vec3d mid = this.c.addVector(dx * L * 0.45, 0.04 * L, dz * L * 0.45);
                    Vec3d left = mid.addVector(-dz * W, 0.0, dx * W);
                    Vec3d right = mid.addVector(dz * W, 0.0, -dx * W);
                    FxMesh.quad(b, this.c, left, tip, right, col, a, a * 0.5, 0.0, a * 0.5);
                }
            }
        }
    }

    /** Two strands of light winding up around a point. */
    static final class Helix
    extends FxMesh.Mesh {
        final Vec3d c;
        final double h;
        final double w;

        Helix(Vec3d c, double h, double w, int life) {
            this.c = c;
            this.h = h;
            this.w = w;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c.addVector(0.0, this.h / 2.0, 0.0);
        }

        @Override
        double radius() {
            return this.h / 2.0 + this.w + 0.6;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double fade = this.fade(t, 0.0, (double)this.life * 0.5);
            double top = this.h * Math.min(1.0, t / 4.0);
            int steps = Math.max(2, (int)(top / 0.25) + 1);
            for (int arm = 0; arm < 2; ++arm) {
                Vec3d[] p = new Vec3d[steps];
                for (int i = 0; i < steps; ++i) {
                    double d = top * (double)i / (double)(steps - 1);
                    double ang = (double)arm * Math.PI + d * 2.4 + t * 0.5;
                    p[i] = this.c.addVector(Math.cos(ang) * this.w, d, Math.sin(ang) * this.w);
                }
                FxMesh.beamLine(b, p, 0.08 + this.w * 0.12, fade, cam, this.main(), this.core());
            }
            FxMesh.flatDisc(b, this.c.addVector(0.0, 0.1, 0.0), this.w * 2.5, this.core(), this.main(), fade * 0.6);
        }
    }

    /** A shaft of light that comes down from the sky to the ground. */
    static final class Shaft
    extends FxMesh.Mesh {
        final Vec3d c;
        final double h;
        final double r;

        Shaft(Vec3d c, double h, double r, int life) {
            this.c = c;
            this.h = h;
            this.r = r;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c.addVector(0.0, this.h / 2.0, 0.0);
        }

        @Override
        double radius() {
            return this.h / 2.0 + this.r * 2.5 + 0.5;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double fade = this.fade(t, 0.0, (double)this.life * 0.5);
            double y1 = this.c.y + this.h;
            double yb = y1 - this.h * Math.min(1.0, t / 3.0);
            int n = FxMesh.seg(20, 10);
            double[] cs = FxMesh.cosTable(n);
            double[] sn = FxMesh.sinTable(n);
            for (int layer = 0; layer < 2; ++layer) {
                double rr = layer == 0 ? this.r : this.r * 0.4;
                float[] col = layer == 0 ? this.main() : this.core();
                double a = fade * (layer == 0 ? 0.5 : 0.9);
                for (int i = 0; i < n; ++i) {
                    FxMesh.quad(b, this.c.x + cs[i] * rr, yb, this.c.z + sn[i] * rr, this.c.x + cs[i + 1] * rr, yb, this.c.z + sn[i + 1] * rr, this.c.x + cs[i + 1] * rr, y1, this.c.z + sn[i + 1] * rr, this.c.x + cs[i] * rr, y1, this.c.z + sn[i] * rr, col, a, a, a * 0.05, a * 0.05);
                }
            }
            if (t >= 2.0) {
                FxMesh.flatDisc(b, this.c.addVector(0.0, 0.1, 0.0), this.r * 2.8, this.core(), this.main(), fade * 0.9);
            }
        }
    }

    /** A cluster of crystal spikes growing out of the ground. */
    static final class Crystals
    extends FxMesh.Mesh {
        final Vec3d c;
        final Vec3d[] base;
        final Vec3d[] tip;
        final double w;

        Crystals(Vec3d c, double h, double w, long seed, int life) {
            this.c = c;
            this.w = w;
            Random rr = new Random(seed);
            int n = 5 + rr.nextInt(3);
            this.base = new Vec3d[n];
            this.tip = new Vec3d[n];
            for (int i = 0; i < n; ++i) {
                double a = rr.nextDouble() * Math.PI * 2.0;
                double d = i == 0 ? 0.0 : w * (0.3 + rr.nextDouble() * 0.5);
                double tilt = i == 0 ? 0.05 : 0.25 + rr.nextDouble() * 0.35;
                double len = h * (i == 0 ? 1.0 : 0.45 + rr.nextDouble() * 0.45);
                this.base[i] = c.addVector(Math.cos(a) * d, 0.0, Math.sin(a) * d);
                this.tip[i] = new Vec3d(Math.cos(a) * tilt, 1.0, Math.sin(a) * tilt).normalize().scale(len);
            }
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c.addVector(0.0, 1.0, 0.0);
        }

        @Override
        double radius() {
            double m = 0.0;
            for (Vec3d v : this.tip) {
                m = Math.max(m, v.lengthVector());
            }
            return m + this.w + 0.6;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double fade = this.fade(t, 0.0, (double)this.life * 0.4);
            for (int i = 0; i < this.base.length; ++i) {
                double g = Math.min(1.0, Math.max(0.0, (t - (double)i * 0.6) / 3.0));
                if (g <= 0.0) continue;
                g = 1.0 - (1.0 - g) * (1.0 - g);
                Vec3d p0 = this.base[i];
                Vec3d p1 = p0.add(this.tip[i].scale(g));
                FxMesh.taper(b, new Vec3d[]{p0, p0.add(p1.subtract(p0).scale(0.5)), p1}, 0.18 + this.w * 0.12, fade, cam, this.main(), this.core());
            }
            FxMesh.flatDisc(b, this.c.addVector(0.0, 0.08, 0.0), this.w * 1.5, this.main(), this.dark(), fade * 0.6);
        }
    }

    /** An X (or a + for a lens flare) of light laid flat towards the camera. */
    static final class Cross
    extends FxMesh.Mesh {
        final Vec3d c;
        final double size;
        final boolean lens;

        Cross(Vec3d c, double size, boolean lens, int life) {
            this.c = c;
            this.size = size;
            this.lens = lens;
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c;
        }

        @Override
        double radius() {
            return this.size * 2.4 + 0.5;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double k = Math.min(1.0, t / (double)this.life);
            double fade = 1.0 - k;
            Vec3d d = this.c.subtract(cam);
            if (d.lengthSquared() < 1.0E-4) {
                return;
            }
            d = d.normalize();
            Vec3d right = d.crossProduct(UP);
            if (right.lengthSquared() < 1.0E-4) {
                right = new Vec3d(1.0, 0.0, 0.0);
            }
            right = right.normalize();
            Vec3d up = right.crossProduct(d).normalize();
            double grow = 0.6 + 0.6 * Math.min(1.0, t / 2.0);
            Vec3d a1;
            Vec3d a2;
            double l1;
            double l2;
            if (this.lens) {
                a1 = right;
                a2 = up;
                l1 = this.size * 1.6 * grow;
                l2 = this.size * 0.9 * grow;
            } else {
                a1 = right.add(up).normalize();
                a2 = right.subtract(up).normalize();
                l1 = this.size * grow;
                l2 = l1;
            }
            double w = 0.05 + this.size * 0.04;
            FxMesh.beamLine(b, new Vec3d[]{this.c.subtract(a1.scale(l1)), this.c, this.c.add(a1.scale(l1))}, w, fade, cam, this.main(), this.core());
            FxMesh.beamLine(b, new Vec3d[]{this.c.subtract(a2.scale(l2)), this.c, this.c.add(a2.scale(l2))}, w, fade, cam, this.main(), this.core());
            FxMesh.disc(b, this.c, this.size * 0.35, cam, this.core(), this.main(), fade);
        }
    }

    /** A ring of light spreading in the plane facing the hit direction. */
    static final class Ripple
    extends FxMesh.Mesh {
        final Vec3d c;
        final Vec3d u;
        final Vec3d v;
        final double r;

        Ripple(Vec3d c, Vec3d n, double r, int life) {
            this.c = c;
            this.r = r;
            Vec3d a = n.crossProduct(UP);
            if (a.lengthSquared() < 1.0E-4) {
                a = new Vec3d(1.0, 0.0, 0.0);
            }
            this.u = a.normalize();
            this.v = n.crossProduct(this.u).normalize();
            this.life = life;
        }

        @Override
        Vec3d centre() {
            return this.c;
        }

        @Override
        double radius() {
            return this.r * 1.3 + 0.5;
        }

        @Override
        void draw(BufferBuilder b, double t, Vec3d cam) {
            double k = Math.min(1.0, t / (double)this.life);
            double rr = this.r * (1.0 - (1.0 - k) * (1.0 - k));
            double a = 1.0 - k;
            double bw = 0.12 + 0.06 * this.r;
            int n = FxMesh.seg(28, 12);
            double[] cs = FxMesh.cosTable(n);
            double[] sn = FxMesh.sinTable(n);
            double ri = Math.max(0.0, rr - bw);
            double ro = rr + bw * 0.5;
            for (int i = 0; i < n; ++i) {
                Vec3d d0 = this.u.scale(cs[i]).add(this.v.scale(sn[i]));
                Vec3d d1 = this.u.scale(cs[i + 1]).add(this.v.scale(sn[i + 1]));
                FxMesh.quad(b, this.c.add(d0.scale(ri)), this.c.add(d1.scale(ri)), this.c.add(d1.scale(rr)), this.c.add(d0.scale(rr)), this.main(), 0.0, 0.0, a, a);
                FxMesh.quad(b, this.c.add(d0.scale(rr)), this.c.add(d1.scale(rr)), this.c.add(d1.scale(ro)), this.c.add(d0.scale(ro)), this.core(), a, a, 0.0, 0.0);
            }
        }
    }

    // ------------------------------------------------------------------ preview command

    /** /uadebug fxtest <kind> [variant|all] [element]: plays a variant 5 blocks in front of you (client only). */
    static String demo(String kindName, String which, int el) {
        int ki = -1;
        for (int i = 0; i < KIND_NAMES.length; ++i) {
            if (KIND_NAMES[i].equalsIgnoreCase(kindName)) {
                ki = i;
            }
        }
        if (ki < 0) {
            return "kinds: explosion, nova, impact, pillar, ring, flash";
        }
        Entity p = Minecraft.getMinecraft().player;
        if (p == null) {
            return "no player";
        }
        Vec3d look = p.getLookVec();
        Vec3d f = new Vec3d(look.x, 0.0, look.z);
        f = f.lengthSquared() < 1.0E-4 ? new Vec3d(0.0, 0.0, 1.0) : f.normalize();
        Vec3d side = new Vec3d(-f.z, 0.0, f.x);
        int kind = KINDS[ki];
        int from;
        int to;
        if ("all".equalsIgnoreCase(which)) {
            from = 0;
            to = COUNT - 1;
        } else {
            try {
                from = to = Math.max(0, Math.min(COUNT - 1, Integer.parseInt(which)));
            }
            catch (NumberFormatException ex) {
                from = to = 0;
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int v = from; v <= to; ++v) {
            double offset = (double)(v - (from + to) / 2.0) * 5.0;
            Vec3d at = p.getPositionVector().add(f.scale(7.0)).add(side.scale(offset));
            SkillNet.MsgFx m = new SkillNet.MsgFx();
            m.kind = kind;
            m.variant = v;
            m.element = el;
            m.x = (float)at.x;
            m.y = (float)(at.y + (kind == Fx.IMPACT || kind == Fx.FLASH || kind == Fx.NOVA ? 1.0 : 0.0));
            m.z = (float)at.z;
            m.seed = FxClient.RNG.nextInt();
            m.entity = -1;
            switch (kind) {
                case Fx.EXPLOSION:
                case Fx.NOVA:
                    m.size = 3.0f;
                    break;
                case Fx.IMPACT:
                    m.size = 1.2f;
                    m.ax = (float)f.x;
                    m.az = (float)f.z;
                    break;
                case Fx.PILLAR:
                    m.size = 5.0f;
                    m.extra = 1.0f;
                    m.dur = 8;
                    break;
                case Fx.RING:
                    m.size = 5.0f;
                    m.dur = 8;
                    break;
                default:
                    m.size = 1.5f;
                    break;
            }
            FxClient.play(m);
            sb.append(sb.length() > 0 ? ", " : "").append(v).append(" ").append(NAMES[ki][v]);
        }
        return KIND_NAMES[ki] + ": " + sb;
    }
}
