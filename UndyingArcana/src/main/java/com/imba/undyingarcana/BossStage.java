package com.imba.undyingarcana;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

/**
 * What surrounds a boss as it comes in and as it dies, tick by tick (server side). The body's own motion is in its
 * clips boss.&lt;id&gt;.s12 and .s13 (tools/boss_stage_clips.py); the ticks here match their keys.
 */
final class BossStage {
    private BossStage() {
    }

    /** The first share of its entrance in which its body forms out of nothing; 0 for those that rise or drop in. */
    static float forms(String id) {
        switch (id) {
            case "frost_lich": return 0.45f;
            case "mirror_lich": return 0.3f;
            case "crimson_matriarch": return 0.5f;
            case "void_stalker": return 0.38f;
            case "gale_sovereign": return 0.5f;
            case "astral_calamity": return 0.45f;
            case "thunder_warden": return 0.12f;
            case "fallen_seraph": return 0.12f;
            default: return 0.0f;
        }
    }

    private static void fx(EntityLSBoss b, int kind, double up, double size, double extra, int dur) {
        Fx.sendFar(b.world, kind, b.fxElement(), b.posX, b.posY + up, b.posZ, 0.0, 0.0, 0.0, size, extra, dur, -1, 96.0);
    }

    private static void snd(EntityLSBoss b, String id, float vol, float pitch) {
        Fx.sound(b.world, b.posX, b.posY + 1.0, b.posZ, ModSounds.id(id), vol, pitch);
    }

    static void arrive(EntityLSBoss b, int t) {
        World w = b.world;
        if (t == 0) {
            fx(b, Fx.CINE, 0.0, b.height, 6.0, EntityLSBoss.ARRIVE);
        }
        if (t == 26) {
            name(b);
        }
        int hit = -1;
        switch (b.bossId()) {
            case "undying_king":
            case "bone_colossus":
            case "plague_mother":
                // out of the ground: it cracks, throws up earth while the body climbs
                if (t == 0) {
                    fx(b, Fx.M_CRACK, 0.05, 3.2, 0.0, 44);
                    snd(b, "magic_earth", 1.4f, 0.7f);
                }
                if (t < 20 && t % 5 == 0) {
                    fx(b, Fx.DEBRIS, 0.1, 1.8, 0.0, 16);
                }
                if (t == 20) {
                    fx(b, Fx.RING, 0.12, 4.0, 0.0, 16);
                }
                hit = 36;
                break;
            case "infernal_brute":
                if (t == 0) {
                    fx(b, Fx.RUNES, 0.08, 4.0, 0.0, 12);
                }
                if (t == 11) {
                    fx(b, Fx.v(Fx.IMPACT, 1), 0.3, 3.0, 0.0, 14);
                    fx(b, Fx.EXPLOSION, 0.4, 3.0, 0.0, 16);
                    fx(b, Fx.M_CRACK, 0.05, 4.5, 0.0, 40);
                    fx(b, Fx.DEBRIS, 0.1, 3.2, 0.0, 20);
                    snd(b, "blunt_slam", 1.8f, 0.8f);
                }
                hit = 30;
                break;
            case "thunder_warden":
                if (t == 1) {
                    Fx.sendFar(w, Fx.LIGHTNING, Fx.LIGHTNING_E, b.posX, b.posY + 22.0, b.posZ, b.posX, b.posY, b.posZ, 1.6, 0.0, 12, -1, 96.0);
                    fx(b, Fx.v(Fx.PILLAR, 1), 0.0, 2.4, 2.0, 14);
                    fx(b, Fx.M_CRACK, 0.05, 3.5, 0.0, 40);
                    snd(b, "magic_lightning", 1.8f, 0.8f);
                }
                hit = 35;
                break;
            case "fallen_seraph":
                if (t == 0) {
                    fx(b, Fx.v(Fx.PILLAR, 1), 0.0, 1.8, 2.4, 26);
                }
                if (t == 24) {
                    fx(b, Fx.v(Fx.IMPACT, 1), 0.2, 2.4, 0.0, 14);
                    fx(b, Fx.RING, 0.12, 4.5, 0.0, 18);
                    snd(b, "blunt_slam", 1.1f, 1.1f);
                }
                hit = 35;
                break;
            case "gale_sovereign":
                if (t == 0) {
                    fx(b, Fx.M_VORTEX, 0.2, 3.0, 0.0, 28);
                    snd(b, "magic_wind", 1.5f, 0.8f);
                }
                if (t == 12) {
                    snd(b, "magic_wind", 1.4f, 1.0f);
                }
                hit = 34;
                break;
            case "void_stalker":
                if (t == 0 || t == 9) {
                    fx(b, Fx.GATHER, 0.0, 2.6, 6.0, 16);
                }
                hit = 28;
                break;
            case "crimson_matriarch":
                if (t == 0) {
                    fx(b, Fx.SPIRAL, 0.1, 1.8, 3.2, 24);
                }
                if (t == 6) {
                    fx(b, Fx.GATHER, 0.4, 3.0, 6.0, 18);
                }
                hit = 26;
                break;
            case "mirror_lich":
                if (t == 0 || t == 7 || t == 14) {
                    // the three places its clip flickers between
                    double a = Math.toRadians(b.rotationYaw), side = t == 0 ? 1.4 : t == 7 ? -1.3 : 0.6;
                    Fx.sendFar(w, Fx.FLASH, Fx.ARCANE, b.posX + Math.cos(a) * side, b.posY + 1.6, b.posZ + Math.sin(a) * side, 0.0, 0.0, 0.0, 1.4, 0.0, 6, -1, 96.0);
                    snd(b, "magic_ice", 0.8f, 1.15f);
                }
                hit = 32;
                break;
            default:
                // the frost lich and the calamity gather high up and sink
                if (t == 0) {
                    fx(b, Fx.GATHER, b.height * 0.9 - 1.1, 3.4, 8.0, 20);
                    fx(b, Fx.RUNES, 0.08, 3.6, 0.0, 40);
                }
                if (t == 26) {
                    fx(b, Fx.NOVA, 0.3, 3.6, 0.0, 16);
                    snd(b, b.fxElement() == Fx.ICE ? "magic_ice" : "rift_pulse", 1.4f, 0.8f);
                }
                hit = 37;
        }
        if (t == hit) {
            fx(b, Fx.RING, 0.12, 7.0, 0.0, 18);
            fx(b, Fx.NOVA, 0.4, 4.0, 0.0, 14);
            b.voice("roar");
        }
    }

    /** Its name and what it is called, for everyone who stands near. */
    private static void name(EntityLSBoss b) {
        BossBestiary.Entry e = BossBestiary.byId(b.bossId());
        if (e == null) {
            return;
        }
        for (EntityPlayer p : b.playersNear(40.0)) {
            if (p instanceof EntityPlayerMP) {
                Titles.send((EntityPlayerMP) p, "\u00a7f\u00a7l" + b.getName().toUpperCase(java.util.Locale.ROOT), "\u00a77" + e.title, 6, 40, 14);
            }
        }
    }

    static void die(EntityLSBoss b, int t) {
        switch (b.bossId()) {
            case "infernal_brute":
            case "plague_mother":
                if (t == 29) {
                    thud(b, 3.2);
                }
                break;
            case "thunder_warden":
                if (t == 27) {
                    thud(b, 3.4);
                }
                break;
            case "bone_colossus":
                // piece by piece
                if (t == 10 || t == 16 || t == 21) {
                    fx(b, Fx.DEBRIS, b.height * 0.5, 1.4, 0.0, 16);
                    snd(b, "magic_earth", 0.9f, 1.1f);
                }
                if (t == 26) {
                    thud(b, 3.0);
                }
                break;
            case "undying_king":
            case "fallen_seraph":
                if (t == 16) {
                    fx(b, Fx.RING, 0.12, 3.0, 0.0, 14);
                    snd(b, "blunt_slam", 0.8f, 1.1f);
                }
                break;
            case "gale_sovereign":
                if (t == 18) {
                    fx(b, Fx.M_VORTEX, 0.2, 3.0, 0.0, 26);
                    snd(b, "magic_wind", 1.3f, 1.1f);
                }
                break;
            case "frost_lich":
                if (t == 20) {
                    fx(b, Fx.v(Fx.SPIKES, 1), 0.05, 1.8, 0.0, 26);
                    snd(b, "magic_ice", 1.2f, 0.85f);
                }
                break;
            default:
        }
    }

    private static void thud(EntityLSBoss b, double size) {
        double a = Math.toRadians(b.rotationYaw);
        double way = "infernal_brute".equals(b.bossId()) ? 1.6 : "bone_colossus".equals(b.bossId()) ? 0.0 : -1.6;
        double x = b.posX - Math.sin(a) * way, z = b.posZ + Math.cos(a) * way;
        Fx.sendFar(b.world, Fx.RING, b.fxElement(), x, b.posY + 0.12, z, 0.0, 0.0, 0.0, size, 0.0, 14, -1, 96.0);
        Fx.sendFar(b.world, Fx.DEBRIS, b.fxElement(), x, b.posY + 0.1, z, 0.0, 1.0, 0.0, size * 0.7, 0.0, 18, -1, 96.0);
        snd(b, "blunt_slam", 1.3f, 0.8f);
    }
}
