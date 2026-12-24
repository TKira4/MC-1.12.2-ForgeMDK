/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.SkillNet;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.SPacketAnimation;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.NetworkRegistry;

public final class Fx {
    public static final int SLASH = 0;
    public static final int XSLASH = 1;
    public static final int RING = 2;
    public static final int NOVA = 3;
    public static final int BEAM = 4;
    public static final int EXPLOSION = 5;
    public static final int PILLAR = 6;
    public static final int SPIRAL = 7;
    public static final int GATHER = 8;
    public static final int DASH = 9;
    public static final int IMPACT = 10;
    public static final int METEOR = 11;
    public static final int RUNES = 12;
    public static final int FIELD = 13;
    public static final int CRESCENT = 14;
    public static final int LIGHTNING = 15;
    public static final int SPIKES = 16;
    public static final int DEBRIS = 17;
    public static final int HEAL = 18;
    public static final int AURA = 19;
    public static final int TIERUP = 20;
    public static final int SPIN = 21;
    public static final int BARRAGE = 22;
    public static final int FLASH = 23;
    public static final int SPELL_HIT = 24;
    public static final int ULTIMATE = 25;
    /** The big moments (client FxCine), the moment in extra: 0 domain open, 1 domain fade, 2 domain break, 3 transform, 4 boss phase, 5 boss death. */
    public static final int CINE = 26;
    public static final int M_SWORD = 30;
    public static final int M_SPEAR = 31;
    public static final int M_CRACK = 32;
    public static final int M_VORTEX = 33;
    public static final int M_DOME = 34;
    public static final int M_WALL = 35;
    public static final int M_ORB = 36;
    public static final int M_BOLT = 37;
    public static final int SCREEN_FLASH = 50;
    public static final int VIGNETTE = 51;
    public static final int STEEL = 0;
    public static final int FIRE = 1;
    public static final int ICE = 2;
    public static final int LIGHTNING_E = 3;
    public static final int NECRO = 4;
    public static final int EARTH = 5;
    public static final int SORCERY = 6;
    public static final int HEALING = 7;
    public static final int ARCANE = 8;
    public static final int BLOOD = 9;
    public static final int SHADOW = 10;
    public static final int WIND = 11;
    public static final int HOLY = 12;
    public static final int POISON = 13;
    public static final int COMBO = 32;
    public static final int METEOR_TICKS = 30;

    private Fx() {
    }

    /** A kind with one of its alternative looks (FxVariants): pass it anywhere a kind goes. Variant 0 is the original look. */
    public static int v(int kind, int variant) {
        return kind | variant << 8;
    }

    public static int combo(int a, int b) {
        return 32 + a * 8 + b;
    }

    public static int primary(int el) {
        return el >= 32 && el < 96 ? Magic.ELEMENT_FX[(el - 32) / 8] : el;
    }

    public static int secondary(int el) {
        return el >= 32 && el < 96 ? Magic.ELEMENT_FX[(el - 32) % 8] : el;
    }

    public static boolean is(int el, int x) {
        return el == x || Fx.primary(el) == x || Fx.secondary(el) == x;
    }

    public static int elementOf(String name) {
        switch (name) {
            case "fire": {
                return 1;
            }
            case "ice": {
                return 2;
            }
            case "lightning": {
                return 3;
            }
            case "necromancy": {
                return 4;
            }
            case "earth": {
                return 5;
            }
            case "sorcery": {
                return 6;
            }
            case "healing": {
                return 7;
            }
            case "magic": {
                return 8;
            }
            case "blood": {
                return 9;
            }
            case "shadow": {
                return 10;
            }
            case "wind": {
                return 11;
            }
            case "holy": {
                return 12;
            }
            case "poison": {
                return 13;
            }
        }
        return 0;
    }

    public static void send(World w, int kind, int el, double x, double y, double z, double ax, double ay, double az, double size, double extra, int dur, int entity) {
        Fx.sendFar(w, kind, el, x, y, z, ax, ay, az, size, extra, dur, entity, 80.0);
    }

    public static void sendFar(World w, int kind, int el, double x, double y, double z, double ax, double ay, double az, double size, double extra, int dur, int entity, double range) {
        if (w.isRemote) {
            return;
        }
        SkillNet.MsgFx m = new SkillNet.MsgFx();
        m.kind = kind & 0xFF;
        m.variant = kind >> 8 & 0xFF;
        m.element = el;
        m.x = (float)x;
        m.y = (float)y;
        m.z = (float)z;
        m.ax = (float)ax;
        m.ay = (float)ay;
        m.az = (float)az;
        m.size = (float)size;
        m.extra = (float)extra;
        m.seed = w.rand.nextInt();
        m.dur = dur;
        m.entity = entity;
        SkillNet.NET.sendToAllAround(m, new NetworkRegistry.TargetPoint(w.provider.getDimension(), x, y, z, range));
    }

    public static void at(World w, int kind, int el, double x, double y, double z, double size) {
        Fx.send(w, kind, el, x, y, z, 0.0, 0.0, 0.0, size, 0.0, Fx.atDur(kind), -1);
    }

    static int atDur(int kind) {
        return (kind & 0xFF) == 2 ? 7 : 20;
    }

    public static void on(Entity e, int kind, int el, double size, double extra, int dur) {
        Fx.send(e.world, kind, el, e.posX, e.posY, e.posZ, 0.0, 0.0, 0.0, size, extra, dur, e.getEntityId());
    }

    public static void shake(World w, double x, double y, double z, double radius, float power, int ticks) {
        if (w.isRemote) {
            return;
        }
        for (EntityPlayer pl : w.playerEntities) {
            double d = pl.getDistance(x, y, z);
            if (!(d < radius) || !(pl instanceof EntityPlayerMP)) continue;
            float pw = power * (float)(1.0 - d / radius * 0.7);
            SkillNet.NET.sendTo(new SkillNet.MsgShake(pw, ticks), (EntityPlayerMP)pl);
        }
    }

    public static void sound(World w, double x, double y, double z, String id, float vol, float pitch) {
        SoundEvent s = (SoundEvent)SoundEvent.REGISTRY.getObject(new ResourceLocation(id));
        if (s != null) {
            w.playSound(null, x, y, z, s, SoundCategory.PLAYERS, vol, pitch);
        }
    }

    public static void sound(Entity e, String id, float vol, float pitch) {
        Fx.sound(e.world, e.posX, e.posY, e.posZ, id, vol, pitch);
    }

    /** A sound of a player's fight: played with this mod's own blow, element or bow where it has one. */
    public static void blow(World w, double x, double y, double z, String id, float vol, float pitch) {
        String own = ModSounds.own(id);
        if (own != null) {
            id = own;
            pitch = Math.max(0.75f, Math.min(1.45f, 1.0f + (pitch - 1.0f) * 0.5f));
        }
        Fx.sound(w, x, y, z, id, vol, pitch);
    }

    public static void blow(Entity e, String id, float vol, float pitch) {
        Fx.blow(e.world, e.posX, e.posY, e.posZ, id, vol, pitch);
    }

    public static void swing(EntityPlayer p, EnumHand hand) {
        p.swingArm(hand);
        if (p instanceof EntityPlayerMP && ((EntityPlayerMP)p).connection != null) {
            ((EntityPlayerMP)p).connection.sendPacket(new SPacketAnimation(p, hand == EnumHand.OFF_HAND ? 3 : 0));
        }
    }
}

