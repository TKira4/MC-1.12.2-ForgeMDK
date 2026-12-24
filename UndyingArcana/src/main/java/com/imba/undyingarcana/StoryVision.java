package com.imba.undyingarcana;

import com.imba.undyingarcana.StoryStage.Actor;
import com.imba.undyingarcana.StoryStage.Light;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * What the keepers of the breaths remember, five lines each, played on the {@link StoryStage} in the places of
 * {@link StoryHalls}. Also where Nell takes the player, and whom the first breath sets free.
 */
@SideOnly(Side.CLIENT)
final class StoryVision {
    /** The light each of them leaves behind, in the order of Story.MEMORIES. */
    static final int[] GLOW = {StoryStage.SICK, 0xE8DCC0, 0x9AE0FF, 0xFF8A3C, 0xFF5058, 0x8CC8FF, 0x90F0E0, 0xC890FF, 0xFFE9A0, 0x9040FF, 0xB8A8FF};
    private static final int PALE = StoryStage.PALE, BLUE = StoryStage.BLUE, RED = StoryStage.RED;
    /** The shot of whoever is set free by the first breath, or null for the one in the house. */
    static String home;
    private static Actor one, two, king;

    private StoryVision() {
    }

    // ------------------------------------------------------------------------------------------ helpers

    private static Vec3d s(double r, double u, double f) {
        return StoryStage.s(r, u, f);
    }

    /** Somebody at a point of the place who looks toward another. */
    private static Actor who(String geo, double r, double u, double f, double toR, double toF, String pose) {
        return StoryStage.add(geo, s(r, u, f), StoryStage.yaw(s(toR, 0.0, toF).subtract(s(r, 0.0, f))), pose).show(1.0f, 0.0f, 0.01f);
    }

    private static void turn(Actor a, double r, double f) {
        a.yaw = StoryStage.yaw(s(r, 0.0, f).subtract(a.at(0.0)));
    }

    private static Actor lord(double r, double f, double toR, double toF, String pose) {
        king = who("npc/osric", r, 0.0, f, toR, toF, pose);
        king.tint = PALE;
        return king;
    }

    private static void gone(Actor a) {
        a.show(0.0f, 0.0f, 0.01f);
    }

    private static void glow(int color, double size, double delay, double seconds, double rest, Vec3d... path) {
        StoryStage.LIGHTS.add(new Light(color, (float) size, (float) delay, (float) seconds, (float) rest, path));
    }

    private static void sound(SoundEvent e, double vol, double pitch) {
        StoryStage.sound(e, (float) vol, (float) pitch);
    }

    private static void later(double seconds, Runnable r) {
        StoryStage.later((float) seconds, r);
    }

    private static void harp(int... steps) {
        for (int i = 0; i < steps.length; ++i) {
            int k = steps[i];
            later(i * 0.75, () -> sound(SoundEvents.BLOCK_NOTE_HARP, 0.45, StoryStage.pitch(k)));
        }
    }

    /** The breath goes from the king's hand to whoever keeps it. */
    private static void hands(Actor to, int color) {
        king.to("give", 0.2f, 1.2f);
        Vec3d a = king.at(1.6), b = to.at(1.15);
        glow(color, 0.55, 1.0, 2.2, 1.0, a, a.add(b).scale(0.5).addVector(0.0, 0.45, 0.0), b);
        later(1.0, () -> sound(ModSounds.EVENTS.get("obelisk_chime"), 0.4, 0.6));
    }

    /** What a keeper has become, in a flash of its light. */
    private static void change(Actor a, String boss, double size, int color, double delay) {
        a.become("boss/" + boss, (float) delay);
        later(delay + 0.35, () -> a.size = (float) size);
        glow(color, 1.7, delay - 0.2, 0.5, 0.4, a.at(1.1), a.at(1.4));
        later(delay, () -> sound(SoundEvents.BLOCK_NOTE_BASEDRUM, 0.7, 0.5));
        later(delay + 0.1, () -> sound(ModSounds.EVENTS.get("magic_light"), 0.35, 0.5));
    }

    // ------------------------------------------------------------------------------------------ the memories

    static void play(int keeper, int step) {
        StoryStage.skip();
        switch (keeper) {
            case 1:
                seventh(step);
                break;
            case 2:
                physician(step);
                break;
            case 3:
                smith(step);
                break;
            case 4:
                queen(step);
                break;
            case 5:
                captain(step);
                break;
            case 6:
                brother(step);
                break;
            case 7:
                scribe(step);
                break;
            case 8:
                herald(step);
                break;
            case 10:
                lender(step);
                break;
            default:
                tenth(step);
        }
    }

    private static final Actor[] ROW = new Actor[5];

    private static void row(String geo, String pose) {
        for (int i = 0; i < ROW.length; ++i) {
            ROW[i] = who(geo, -2.3 + i * 1.12, 0.0, -1.3 - i % 2 * 0.55, -0.3, 6.0, pose);
        }
    }

    private static void seventh(int step) {
        switch (step) {
            case 0:
                StoryStage.enter(StoryHalls.field(StoryHalls.WAR), "field", 0.0);
                row("npc/guard", "stiff");
                one = who("npc/captain", -0.5, 0.0, 1.5, -0.3, -1.4, "point");
                StoryStage.view("=1.3,1.75,3.8>1.0,1.7,3.2/-0.4,1.3,-0.6>-0.4,1.3,-0.9/50>46/9");
                later(0.4, () -> sound(SoundEvents.BLOCK_ANVIL_LAND, 0.12, 0.6));
                harp(0, 5);
                break;
            case 1:
                gone(one);
                // days later: the fire is out and nobody has moved much
                StoryStage.swap(StoryHalls.field(StoryHalls.WAR));
                StoryStage.place.ambient = new float[]{0.46f, 0.47f, 0.55f};
                StoryStage.place.low = 0xB8C0D0;
                StoryStage.place.high = 0x5C6C90;
                for (StorySet.Lamp l : StoryStage.place.lamps) {
                    l.lit = false;
                }
                for (int i = 0; i < ROW.length; ++i) {
                    ROW[i].to(i == 2 ? "tired" : i % 2 == 0 ? "doze" : "tired", 0.0f, 0.01f);
                }
                StoryStage.view("=1.1,1.45,0.6>0.7,1.5,0.1/-0.1,1.4,-1.3>-0.1,1.4,-1.3/46>40/8");
                break;
            case 2:
                lord(0.8, 0.5, -0.2, -1.4, "still");
                for (Actor a : ROW) {
                    a.to("stiff", 0.3f, 0.7f);
                }
                StoryStage.view("=-0.75,1.6,-3.1>-0.7,1.62,-2.75/0.75,1.4,0.4>0.75,1.45,0.4/46>42/8");
                harp(0, 1);
                break;
            case 3:
                king.to("give", 0.0f, 1.0f);
                for (int i = 0; i < ROW.length; ++i) {
                    ROW[i].to("salute", 0.4f + i * 0.08f, 0.5f);
                    glow(0xE8DCC0, 0.4, 1.4 + i * 0.12, 1.5, 0.6, king.at(1.6), king.at(2.6), ROW[i].at(1.2));
                }
                later(1.4, () -> sound(ModSounds.EVENTS.get("obelisk_chime"), 0.4, 0.6));
                StoryStage.view("=2.5,1.5,2.4>1.9,1.45,1.9/-0.3,1.2,-1.2>-0.4,1.2,-1.4/52>48/8");
                break;
            default:
                StoryStage.enter(StoryHalls.field(StoryHalls.BONES), "field_late", 0.0);
                row("bone/legionary", "guard");
                one = who("boss/bone_colossus", 0.0, 0.0, -3.6, -0.2, 6.0, "stiff");
                one.size = 1.75f;
                StoryStage.view("=0.7,1.0,1.9>0.2,2.7,5.6/-0.2,1.5,-1.6>-0.2,1.4,-2.0/52>60/8");
                sound(ModSounds.EVENTS.get("eclipse_horn"), 0.3, 0.5);
                harp(5, 1, 0);
        }
    }

    private static void physician(int step) {
        switch (step) {
            case 0:
                StoryStage.enter(StoryHalls.nursery(StoryHalls.COLD), "cold", 0.0);
                one = who("npc/physician", 1.5, 0.0, -3.1, 0.2, 0.6, "point");
                StoryStage.view("=-0.3,1.5,1.4>0.0,1.5,0.6/1.4,1.6,-3.2>1.4,1.55,-3.2/52>46/8");
                for (int i = 0; i < 3; ++i) {
                    later(0.6 + i * 2.1, () -> sound(SoundEvents.ENTITY_PLAYER_BREATH, 0.35, 1.5));
                }
                break;
            case 1:
                lord(-0.1, -0.4, -1.6, -3.0, "tired");
                one = null;
                StoryStage.CAST.removeIf(a -> a != king);
                one = who("npc/physician", 0.35, 0.0, -2.3, -1.6, -3.0, "sitting");
                StoryStage.view("=-0.35,1.25,-3.9>-0.25,1.3,-3.75/-0.1,1.35,-0.5>-0.1,1.45,-0.5/52>48/7");
                harp(0, 1);
                break;
            case 2:
                one.to("asks", 0.4f, 1.4f);
                StoryStage.view("=-1.0,1.3,-2.75>-0.85,1.27,-2.7/0.3,1.12,-2.3>0.3,1.14,-2.3/48>44/8");
                sound(SoundEvents.ENTITY_PLAYER_BREATH, 0.4, 1.4);
                break;
            case 3:
                one.to("take", 0.2f, 1.0f);
                turn(one, -0.1, -0.4);
                turn(king, 0.35, -2.3);
                hands(one, GLOW[2]);
                StoryStage.view("=2.7,1.5,-0.9>2.3,1.4,-1.1/0.1,1.2,-1.4>0.1,1.2,-1.4/52>50/8");
                break;
            default:
                gone(king);
                one.to("stiff", 0.0f, 0.8f);
                turn(one, 0.9, 2.0);
                change(one, "frost_lich", 1.1, GLOW[2], 1.2);
                StoryStage.place.ambient = new float[]{0.22f, 0.30f, 0.46f};
                StoryStage.place.stale();
                StoryStage.view("=1.7,1.4,0.5>2.4,2.5,3.3/0.1,1.2,-2.4>-0.4,1.1,-2.7/48>62/9");
                harp(12, 7, 5, 0);
        }
    }

    private static void smith(int step) {
        switch (step) {
            case 0:
                StoryStage.enter(StoryHalls.forge(StoryHalls.WORK, true), "forge", 0.0);
                one = who("npc/smith", -0.75, 0.0, -1.0, 0.7, 0.3, "show");
                two = who("npc/nell", 1.05, 0.0, -0.1, -0.5, -0.9, "still");
                two.size = 0.62f;
                two.hide = "lantern";
                StoryStage.view("=1.2,1.6,2.1>0.8,1.45,1.6/-0.2,1.15,-0.7>-0.2,1.15,-0.7/50>46/8");
                later(0.2, () -> sound(SoundEvents.BLOCK_ANVIL_LAND, 0.2, 1.3));
                break;
            case 1:
                // it is hers now
                StoryStage.swap(StoryHalls.forge(StoryHalls.WORK, false));
                two.hide = null;
                turn(two, 0.2, 1.4);
                two.to("raise", 0.0f, 0.9f);
                glow(StoryStage.WARM, 0.5, 0.0, 0.1, 30.0, two.at(0.85), two.at(0.86));
                StoryStage.view("=0.15,1.0,1.35>0.3,0.98,1.1/1.05,0.85,-0.1>1.05,0.88,-0.1/44>40/8");
                sound(SoundEvents.BLOCK_NOTE_CHIME, 0.4, StoryStage.pitch(17));
                break;
            case 2:
                gone(two);
                StoryStage.LIGHTS.clear();
                lord(1.0, 0.7, -0.7, -1.0, "still");
                one.to("still", 0.0f, 0.5f);
                turn(one, 1.0, 0.7);
                StoryStage.view("=0.05,1.65,-2.4>0.2,1.62,-2.0/0.8,1.4,0.6>0.9,1.48,0.6/50>46/7");
                harp(0, 1);
                break;
            case 3:
                one.to("take", 0.4f, 1.2f);
                hands(one, GLOW[3]);
                StoryStage.view("=0.35,1.6,0.9>0.15,1.55,0.6/-0.7,1.4,-1.0>-0.72,1.42,-1.0/44>40/8");
                break;
            default:
                StoryStage.enter(StoryHalls.forge(StoryHalls.BLAZE, false), "forge", 0.0);
                one = who("npc/smith", 0.0, 0.0, -2.0, 0.0, 6.0, "stiff");
                change(one, "infernal_brute", 1.45, GLOW[3], 1.3);
                StoryStage.view("=0.7,1.2,2.6>0.2,2.0,6.4/0,1.3,-2>0,1.5,-2/48>58/8");
                sound(SoundEvents.BLOCK_FIRE_AMBIENT, 0.9, 0.7);
                later(1.4, () -> sound(SoundEvents.BLOCK_FIRE_AMBIENT, 0.9, 0.6));
                later(3.0, () -> sound(SoundEvents.BLOCK_FIRE_AMBIENT, 0.8, 0.8));
        }
    }

    /** The queen on her stool beside the bed. */
    private static void sings() {
        StoryStage.enter(StoryHalls.nursery(StoryHalls.SINGING), "singing", 0.0);
        one = who("npc/queen", 0.35, 0.0, -2.3, -1.7, -3.1, "sing");
    }

    private static void queen(int step) {
        switch (step) {
            case 0:
                sings();
                StoryStage.refrain(0.8f);
                StoryStage.view("=2.0,1.05,0.3>1.5,1.1,-0.3/0.15,1.0,-2.5>0.2,1.05,-2.4/46>42/10");
                break;
            case 1:
                one.to("asks", 0.3f, 1.4f);
                for (int i = 0; i < 3; ++i) {
                    later(0.2 + i * 1.3, () -> sound(SoundEvents.BLOCK_NOTE_BELL, 0.35, 0.5));
                }
                StoryStage.view("=-1.0,1.3,-2.75>-0.85,1.27,-2.7/0.3,1.14,-2.3>0.3,1.16,-2.3/48>44/8");
                break;
            case 2:
                lord(1.3, -0.8, 0.35, -2.3, "still");
                king.to("give", 0.5f, 1.2f);
                StoryStage.view("=0.0,1.6,1.0>0.1,1.5,0.6/0.8,1.15,-1.5>0.8,1.15,-1.5/50>46/8");
                harp(0, 1);
                break;
            case 3:
                one.to("hushed", 0.2f, 1.0f);
                glow(GLOW[4], 0.5, 0.9, 2.0, 0.8, one.at(1.2), one.at(1.7).add(king.at(1.7)).scale(0.5), king.at(1.5));
                StoryStage.view("=2.1,1.35,-3.7>1.75,1.3,-3.5/0.3,1.15,-2.1>0.35,1.15,-2.2/46>42/8");
                break;
            default:
                gone(king);
                one.to("sing", 0.0f, 0.8f);
                change(one, "crimson_matriarch", 1.0, GLOW[4], 4.2);
                StoryStage.refrain(0.9f);
                // and only now one sees the bed
                StoryStage.view("=1.0,1.35,-1.0>-0.2,2.5,-0.1/0.1,1.0,-2.5>-1.5,0.6,-3/44>54/8");
        }
    }

    private static void captain(int step) {
        switch (step) {
            case 0:
                StoryStage.enter(StoryHalls.corridor(false), "corridor", 0.0);
                one = who("npc/captain", 0.0, 0.0, -5.4, 0.0, 6.0, "guard");
                StoryStage.view("=1.0,1.4,0.6>0.7,1.5,-2.0/0,1.6,-5.4>0,1.6,-5.4/48>44/9");
                break;
            case 1:
                lord(0.35, -2.7, 0.0, -5.4, "still");
                StoryStage.view("=-0.9,1.75,-6.25>-0.8,1.7,-6.15/0.35,1.5,-2.7>0.35,1.55,-2.7/50>46/7");
                harp(0, 1);
                break;
            case 2:
                one.to("stiff", 0.2f, 0.8f);
                StoryStage.view("=0.55,1.6,-3.7>0.42,1.6,-4.0/0,1.58,-5.4>0,1.58,-5.4/42>38/7");
                break;
            case 3:
                one.to("take", 0.4f, 1.0f);
                king.to("give", 0.0f, 1.0f);
                king.move(s(0.0, 0.0, -0.8).subtract(s(0.0, 0.0, 0.0)), 0.0f, 0.9f);
                Vec3d a = king.at(1.6), b = one.at(1.2);
                glow(GLOW[5], 0.55, 1.2, 1.4, 0.9, a, a.add(b).scale(0.5).addVector(0.0, 0.4, 0.0), b);
                later(1.3, () -> sound(ModSounds.EVENTS.get("obelisk_chime"), 0.4, 0.6));
                later(2.8, () -> sound(SoundEvents.ENTITY_LIGHTNING_THUNDER, 0.25, 1.4));
                StoryStage.view("=2.2,1.4,-4.3>1.95,1.4,-4.3/0,1.25,-4.4>0,1.25,-4.5/62>58/8");
                break;
            default:
                StoryStage.enter(StoryHalls.corridor(true), "corridor_late", 0.0);
                one = who("boss/thunder_warden", -0.55, 0.0, -5.3, -0.2, 6.0, "stiff");
                one.size = 1.15f;
                glow(GLOW[5], 0.9, 0.4, 0.2, 0.2, one.at(1.6), one.at(1.2));
                glow(GLOW[5], 0.7, 2.3, 0.2, 0.1, one.at(0.9), one.at(1.5));
                later(0.4, () -> sound(SoundEvents.ENTITY_LIGHTNING_THUNDER, 0.2, 1.6));
                // past him, through the door that stands open
                StoryStage.view("=0.9,1.6,0.6>1.15,1.7,-4.4/0.1,1.5,-5.4>0.9,1.2,-13/50>56/10");
                harp(12, 5, 1, 0);
        }
    }

    private static void brother(int step) {
        switch (step) {
            case 0:
                StoryStage.enter(StoryHalls.pass(StoryHalls.DAY), "pass", 0.0);
                one = who("npc/rider", 0.5, 0.0, 0.7, 0.4, 4.0, "still");
                lord(0.3, 3.3, 0.5, 0.7, "tired");
                StoryStage.view("=1.5,1.85,5.2>1.2,1.75,4.6/0.4,1.45,0.7>0.45,1.45,0.7/50>44/8");
                sound(ModSounds.EVENTS.get("magic_wind"), 0.4, 0.9);
                break;
            case 1:
                StoryStage.enter(StoryHalls.pass(StoryHalls.STORM), "pass_storm", 0.0);
                one = who("npc/rider", 1.6, 0.0, -6.6, 0.9, 1.0, "run");
                one.walk = 1.15f;
                one.walkFrom = StoryStage.now;
                StoryStage.view("=0.2,0.75,1.9>0.4,0.8,2.6/1.4,1.2,-6>0.9,1.2,-2/46>54/6");
                for (int i = 0; i < 9; ++i) {
                    later(0.2 + i * 0.36, () -> sound(SoundEvents.BLOCK_STONE_STEP, 0.4, 1.0));
                }
                sound(ModSounds.EVENTS.get("magic_wind"), 0.6, 0.7);
                break;
            case 2:
                StoryStage.CAST.clear();
                one = who("npc/rider", 2.5, 0.0, -1.0, 6.0, 1.0, "run");
                one.to("fall", 0.2f, 0.7f);
                one.move(s(1.9, -2.6, 0.3).subtract(s(0.0, 0.0, 0.0)), 0.35f, 2.6f);
                // far away, on another hill, something begins
                glow(RED, 3.2, 1.2, 1.2, 20.0, s(12.0, 9.0, -26.0), s(12.0, 13.0, -26.0));
                StoryStage.view("=6.6,-2.2,4.6>6.9,-2.4,4.4/3.0,0.4,-1.2>4.4,-1.2,-1.0/54>58/3.2");
                sound(SoundEvents.BLOCK_GRAVEL_BREAK, 0.8, 0.8);
                later(1.2, () -> sound(ModSounds.EVENTS.get("eclipse_horn"), 0.35, 0.7));
                break;
            case 3:
                one.to("held", 0.0f, 1.6f);
                for (int i = 0; i < 4; ++i) {
                    ring(one.at(0.4 + i * 0.45), 1.1 - i * 0.1, 0.3 + i * 0.35, 5.0);
                }
                StoryStage.view("=5.9,-1.5,1.3>5.7,-1.4,1.0/4.4,-1.3,-0.7>4.4,-1.2,-0.7/48>44/7");
                sound(ModSounds.EVENTS.get("magic_wind"), 0.7, 0.6);
                break;
            default:
                one.to("held", 0.0f, 0.1f);
                change(one, "gale_sovereign", 1.1, GLOW[6], 1.4);
                later(2.2, () -> one.to("welcome", 0.0f, 2.0f));
                for (int i = 0; i < 6; ++i) {
                    ring(one.at(0.2 + i * 0.35), 1.5 - i * 0.12, 0.2 + i * 0.5, 6.0);
                }
                StoryStage.view("=6.0,-1.8,1.6>8.2,-1.6,5.2/4.4,-1.3,-0.7>4.4,-0.9,-0.9/48>56/9");
                sound(ModSounds.EVENTS.get("magic_wind"), 0.7, 0.8);
                harp(5, 8, 12, 0);
        }
    }

    /** A wisp of wind twice around a point. */
    private static void ring(Vec3d mid, double r, double delay, double seconds) {
        Vec3d[] p = new Vec3d[17];
        for (int i = 0; i < p.length; ++i) {
            double a = Math.PI * i / 4.0 + delay * 3.0;
            p[i] = mid.addVector(Math.sin(a) * r, Math.sin(a * 0.5) * 0.12, Math.cos(a) * r);
        }
        glow(GLOW[6], 0.2, delay, seconds, 0.0, p);
    }

    private static void scribe(int step) {
        switch (step) {
            case 0:
                StoryStage.enter(StoryHalls.library(StoryHalls.NIGHT), "library", 0.0);
                one = who("npc/scribe", 0.0, 0.0, -1.3, 0.0, 6.0, "asks");
                lord(1.25, 1.5, 0.0, -1.3, "still");
                StoryStage.view("=-1.1,1.55,1.5>-0.75,1.45,1.0/0.0,1.2,-1.2>0.0,1.2,-1.2/46>42/8");
                break;
            case 1:
                king.to("tired", 0.2f, 0.8f);
                StoryStage.view("=-0.95,1.7,-2.5>-0.85,1.65,-2.3/1.2,1.45,1.5>1.2,1.5,1.5/48>44/7");
                harp(0, 1);
                break;
            case 2:
                turn(king, 0.6, 8.0);
                king.walk = 0.75f;
                king.walkFrom = StoryStage.now;
                king.to("still", 0.0f, 0.3f);
                king.show(0.0f, 1.6f, 1.2f);
                for (int i = 0; i < 4; ++i) {
                    later(0.2 + i * 0.6, () -> sound(SoundEvents.BLOCK_STONE_STEP, 0.35, 0.8));
                }
                later(3.0, () -> sound(SoundEvents.BLOCK_WOODEN_DOOR_CLOSE, 0.35, 0.6));
                StoryStage.view("=0.6,1.7,-3.1>0.5,1.65,-2.8/0.5,1.3,1.6>0.3,1.3,2.0/54>56/6");
                break;
            case 3:
                gone(king);
                one.to("write", 0.4f, 1.2f);
                StoryStage.view("=0.55,1.75,0.7>0.3,1.6,0.35/0.0,0.95,-0.55>-0.05,0.88,-0.35/44>36/8");
                for (int i = 0; i < 4; ++i) {
                    later(1.4 + i * 0.45, () -> sound(SoundEvents.BLOCK_CLOTH_STEP, 0.35, 1.8));
                }
                break;
            default:
                StoryStage.enter(StoryHalls.library(StoryHalls.COPIES), "library", 0.0);
                one = who("npc/scribe", 0.0, 0.0, -1.3, 0.0, 6.0, "write");
                for (double[] m : StoryHalls.MIRRORS) {
                    // in every mirror she writes it again
                    double in = Math.toRadians(m[2]);
                    Actor a = who("npc/scribe", m[0] + Math.sin(in) * 0.08, 0.35, m[1] + Math.cos(in) * 0.08, m[0] + Math.sin(in) * 5.0, m[1] + Math.cos(in) * 5.0, "write");
                    a.tint = GLOW[7];
                    a.show(0.55f, 0.6f, 1.6f);
                    a.become("boss/mirror_lich", 2.6f);
                }
                change(one, "mirror_lich", 1.0, GLOW[7], 1.8);
                StoryStage.view("=0.4,1.45,1.0>0.5,2.3,4.0/0,1.2,-1.4>0,1.4,-2.2/46>66/9");
                harp(12, 13, 12, 13);
        }
    }

    private static void herald(int step) {
        switch (step) {
            case 0:
                StoryStage.enter(StoryHalls.tower(), "tower", 0.0);
                one = who("npc/herald", 0.0, 2.7, -0.5, 0.0, 6.0, "welcome");
                one.move(new Vec3d(0.0, -2.35, 0.0), 0.3f, 5.0f);
                glow(GLOW[8], 2.2, 0.0, 5.0, 60.0, s(0.0, 4.2, -0.9), s(0.0, 1.7, -0.9));
                StoryStage.view("=1.3,0.9,4.8>1.0,1.1,4.0/0,3.2,-0.5>0,1.7,-0.5/54>48/6");
                for (int i = 0; i < 4; ++i) {
                    int k = i;
                    later(0.3 + i * 0.9, () -> sound(SoundEvents.BLOCK_NOTE_CHIME, 0.35, StoryStage.pitch(new int[]{17, 15, 12, 8}[k])));
                }
                break;
            case 1:
                lord(0.4, 2.6, 0.0, -0.5, "still");
                who("npc/guard", -1.3, 0.0, 3.0, 0.0, -0.5, "guard");
                who("npc/guard", 1.9, 0.0, 3.1, 0.0, -0.5, "guard");
                StoryStage.view("=-2.4,1.5,0.1>-2.0,1.5,0.4/0.4,1.4,2.6>0.4,1.45,2.6/50>46/7");
                harp(0, 1);
                break;
            case 2:
                one.to("still", 0.2f, 1.2f);
                StoryStage.view("=0.7,2.0,1.3>0.55,2.0,1.0/0,2.0,-0.5>0,2.0,-0.5/44>40/7");
                break;
            case 3:
                StoryStage.CAST.removeIf(a -> a != one && a != king);
                king.to("point", 0.1f, 0.6f);
                who("npc/guard", -1.1, 0.0, -0.3, 0.0, -0.5, "seize").show(1.0f, 0.5f, 0.3f);
                who("npc/guard", 1.1, 0.0, -0.6, 0.0, -0.5, "seize").show(1.0f, 0.5f, 0.3f);
                one.to("broken", 0.9f, 0.7f);
                one.move(new Vec3d(0.0, -0.35, 0.0), 0.9f, 0.5f);
                StoryStage.view("=1.9,0.6,3.4>1.6,0.7,2.9/-0.1,1.4,-0.2>-0.1,1.1,-0.3/54>50/7");
                later(0.9, () -> sound(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 0.7, 0.5));
                later(1.3, () -> sound(SoundEvents.ENTITY_ITEM_BREAK, 0.7, 0.5));
                feathers(1.0);
                break;
            default:
                StoryStage.CAST.removeIf(a -> a != one && a != king);
                StoryStage.LIGHTS.clear();
                Vec3d hand = one.at(1.0);
                glow(GLOW[8], 0.6, 0.3, 2.6, 0.6, hand, hand.addVector(0.0, 1.4, 0.0), king.at(1.5));
                king.to("take", 0.0f, 1.0f);
                king.show(0.0f, 4.0f, 1.5f);
                one.become("boss/fallen_seraph", 1.8f);
                one.to("broken", 0.0f, 0.1f);
                feathers(0.2);
                // under the glass, in the light, is the room of the child it came for
                StoryStage.view("=1.1,1.5,2.4>0.4,5.4,4.2/0,0.9,-0.4>0,0.2,-0.1/48>56/9");
                harp(17, 12, 8, 5, 0);
        }
    }

    private static void feathers(double delay) {
        for (int i = 0; i < 12; ++i) {
            double a = i * 2.39996, r = 0.5 + i * 0.12;
            Vec3d at = one.at(1.9 + i % 3 * 0.25).addVector(Math.sin(a) * r, 0.0, Math.cos(a) * r);
            glow(0xFFFFFF, 0.13, delay + i * 0.12, 3.4, 1.5, at, at.addVector(0.3, -0.7, 0.1), at.addVector(-0.1, -1.3, 0.25), new Vec3d(at.x + 0.15, one.y + 0.08, at.z));
        }
    }

    /** A star that falls through these two points. */
    private static void star(double r, double u, double f, double toR, double toU, double toF, double delay, double seconds, double size) {
        glow(0xD8C0FF, size, delay, seconds, 0.15, s(r, u, f), s((r + toR) / 2.0, (u + toU) / 2.0, (f + toF) / 2.0), s(toR, toU, toF));
    }

    private static void lender(int step) {
        switch (step) {
            case 0:
                StoryStage.enter(StoryHalls.temple(StoryHalls.PRAYER), "temple", 0.0);
                lord(0.0, -3.4, 0.0, -10.0, "kneel");
                StoryStage.view("=2.0,1.9,5.6>1.5,1.7,3.2/-0.7,2.3,-3.6>-0.4,2.2,-4.4/62>56/9");
                harp(0, 3, 7);
                break;
            case 1:
                // the candles at their feet go out, one god after the other
                for (int i = 0; i < 6; ++i) {
                    StorySet.Lamp l = StoryStage.place.lamps.get(i);
                    later(0.5 + i * 0.55, () -> {
                        StoryStage.place.light(l, false);
                        sound(SoundEvents.BLOCK_FIRE_EXTINGUISH, 0.12, 1.5);
                    });
                }
                StoryStage.view("=-1.9,0.9,1.9>-1.7,0.9,-1.9/3.6,2.8,-0.6>3.6,3.0,-4.0/52>50/7");
                break;
            case 2:
                king.to("bow", 0.0f, 0.01f);
                king.to("lost", 1.0f, 1.6f);
                StoryStage.view("=0.75,1.5,-7.6>0.55,1.6,-6.6/0,1.05,-3.4>0,1.55,-3.4/46>42/8");
                harp(0, 1);
                break;
            case 3:
                king.to("sky", 0.2f, 1.0f);
                star(8.0, 19.0, -24.0, -1.1, 9.5, -24.0, 0.2, 1.5, 1.8);
                later(0.2, () -> sound(ModSounds.EVENTS.get("meteor_whistle"), 0.5, 0.7));
                later(1.65, () -> {
                    StoryStage.swap(StoryHalls.temple(StoryHalls.ANSWER));
                    sound(ModSounds.EVENTS.get("eclipse_bell"), 0.7, 0.5);
                });
                glow(0xC8A8FF, 6.0, 1.45, 0.4, 0.2, s(-0.9, 8.5, -21.0), s(-0.9, 8.5, -20.0));
                StoryStage.view("=1.2,1.75,1.4>0.9,1.8,0.0/0,3.4,-10>0,3.7,-10/60>52/8");
                break;
            default:
                // the same place in our time, and what came down there more than once
                StoryStage.enter(StoryHalls.temple(StoryHalls.RUIN), "temple_late", 0.0);
                for (int i = 0; i < 7; ++i) {
                    double r = -16.0 + i * 11 % 30;
                    star(r + 9.0, 22.0 - i % 3 * 2.0, -22.0, r, 6.0 + i % 4, -23.0, 0.5 + i * 0.8, 1.1, 0.9 + i % 3 * 0.3);
                }
                glow(0xC8A8FF, 0.9, 0.0, 0.1, 60.0, s(-0.6, 0.0, -2.2), s(-0.6, 0.05, -2.2));
                StoryStage.view("=1.6,1.7,4.8>2.2,2.6,7.0/-0.2,3.9,-10>-0.3,4.3,-10/60>62/10");
                sound(ModSounds.EVENTS.get("eclipse_horn"), 0.3, 0.6);
                later(1.4, () -> sound(ModSounds.EVENTS.get("meteor_impact"), 0.15, 0.6));
                harp(12, 7, 3, 0);
        }
    }

    private static final Actor[] RING = new Actor[9];

    private static void tenth(int step) {
        Vec3d on = s(0.0, 0.22, 3.6);
        switch (step) {
            case 0:
                StoryStage.enter(StoryPlaces.vault(true), "vault_after", 0.0);
                String[] cast = {"npc/healer", "npc/guard", "npc/physician", "npc/smith", "npc/farmer", "npc/captain", "npc/archer", "npc/scribe", "npc/merchant"};
                for (int i = 0; i < RING.length; ++i) {
                    double r = Math.PI * 2.0 * (i + 1) / 10.0, x = Math.sin(r), z = Math.cos(r);
                    RING[i] = who(cast[i], x * 3.6, 0.0, z * 3.6, 0.0, 0.0, "mourn");
                    RING[i].tint = PALE;
                }
                lord(0.0, -1.6, 0.0, 6.0, "point");
                glow(RED, 0.6, 0.0, 0.1, 600.0, on, on.addVector(0.0, 0.01, 0.0));
                StoryStage.view("=0.45,0.6,5.0>0.3,0.6,4.6/0,1.0,0>0,1.1,-1.0/56>50/8");
                sound(SoundEvents.ENTITY_PLAYER_BREATH, 0.4, 0.5);
                break;
            case 1:
                // one after the other they look away
                for (int i = 0; i < RING.length; ++i) {
                    double r = Math.PI * 2.0 * (i + 1) / 10.0;
                    turn(RING[i], Math.sin(r + 1.1) * 5.5, Math.cos(r + 1.1) * 5.5);
                }
                StoryStage.view("=1.5,1.6,1.7>-1.2,1.6,1.7/3.4,1.35,0.2>-3.4,1.35,0.4/54>54/7");
                break;
            case 2:
                for (Actor a : RING) {
                    gone(a);
                }
                turn(king, 0.6, 9.0);
                king.move(s(0.5, 0.0, 4.2).subtract(s(0.0, 0.0, 0.0)), 0.0f, 0.01f);
                king.walk = 0.7f;
                king.walkFrom = StoryStage.now + 0.1f;
                king.to("tired", 0.0f, 0.2f);
                for (int i = 0; i < 9; ++i) {
                    StorySet.Lamp l = StoryStage.place.lamps.get(i);
                    later(0.5 + i * 0.28, () -> {
                        StoryStage.place.light(l, false);
                        sound(SoundEvents.BLOCK_LAVA_EXTINGUISH, 0.12, 1.6);
                    });
                }
                StoryStage.view("=-1.6,1.0,-0.4>-1.4,0.7,0.6/0.5,1.1,4.2>0.1,0.5,4.4/56>50/6");
                later(3.4, () -> sound(SoundEvents.BLOCK_IRON_DOOR_CLOSE, 0.5, 0.5));
                break;
            case 3:
                StoryStage.CAST.clear();
                StoryStage.place.ambient = new float[]{0.20f, 0.13f, 0.17f};
                for (StorySet.Lamp l : StoryStage.place.lamps) {
                    l.lit = false;
                }
                StoryStage.place.lamp(0.0, 0.5, 3.6, 5.0f, RED, 0.8f, 0.0f);
                StoryStage.place.stale();
                one = who("boss/void_stalker", 0.0, 0.0, 3.6, 0.0, -6.0, "crouch");
                one.show(0.0f, 0.0f, 0.01f);
                one.show(1.0f, 2.2f, 1.4f);
                one.size = 0.95f;
                later(3.0, () -> one.to("undead", 0.0f, 2.0f));
                StoryStage.view("=0.8,0.6,0.6>0.35,1.0,-0.4/0,0.35,3.6>0,1.0,3.6/44>48/6.5");
                for (int i = 0; i < 5; ++i) {
                    later(0.3 + i * 1.1, () -> sound(SoundEvents.BLOCK_NOTE_BASEDRUM, 0.7, 0.5));
                }
                later(2.6, () -> sound(SoundEvents.ENTITY_PLAYER_BREATH, 0.6, 0.45));
                break;
            default:
                StoryStage.LIGHTS.clear();
                one.to("give", 0.0f, 1.4f);
                StoryStage.view("=0.35,1.5,1.0>0.12,1.55,2.1/0,1.5,3.6>0,1.6,3.6/42>40/7");
                sound(SoundEvents.ENTITY_ENDERMEN_STARE, 0.25, 0.5);
        }
    }

    // ------------------------------------------------------------------------------------------ where Nell takes the player

    private static final Actor[] FOLK = new Actor[9];

    /** The places of the later scenes; false for an event that is not one of these. */
    static boolean walk(String e) {
        switch (e) {
            case "kindle":
                if (GuiStory.fact(Story.WOOD)) {
                    later(0.5, () -> sound(SoundEvents.ITEM_FLINTANDSTEEL_USE, 0.5, 0.9));
                    later(1.0, () -> sound(SoundEvents.BLOCK_FIRE_AMBIENT, 0.7, 1.0));
                }
                return true;
            case "gate":
                StoryStage.enter(StoryHalls.rift(), "rift", 4.4);
                sound(SoundEvents.BLOCK_PORTAL_AMBIENT, 0.3, 0.6);
                return true;
            case "street":
                StoryStage.enter(StoryHalls.street(false), "street", 4.4);
                // as that night found them: nobody has taken a step since
                String[] cast = {"npc/farmer", "npc/merchant", "npc/healer", "npc/guard", "npc/miner", "npc/archer", "npc/farmer", "npc/smith"};
                double[][] at = {{-1.5, -3.2, 2, -4}, {2.2, -6.6, -2, -6}, {0.6, -5.2, 1.7, -2}, {-2.7, -9.2, 3, -9}, {1.0, -8.6, -1, -12}, {-0.6, -7.2, 0.6, -5}, {2.6, 0.6, -3, 1}, {-1.9, -5.6, -1.5, -3}};
                for (int i = 0; i < cast.length; ++i) {
                    FOLK[i] = who(cast[i], at[i][0], 0.0, at[i][1], at[i][2], at[i][3], i % 3 == 0 ? "point" : i % 3 == 1 ? "show" : "stiff");
                    FOLK[i].tint = PALE;
                }
                who("npc/smith", -5.0, 0.0, -0.4, 0.0, -0.8, "show").tint = PALE;
                // somebody hides behind the well, and is a bit too tall
                FOLK[8] = who("npc/child", 1.75, 0.0, -3.35, 0.6, 6.0, "stiff");
                FOLK[8].size = 0.72f;
                FOLK[8].tint = PALE;
                sound(SoundEvents.BLOCK_NOTE_BELL, 0.3, 0.5);
                return true;
            case "bow":
                // they know her
                for (int i = 0; i < FOLK.length; ++i) {
                    Actor a = FOLK[i];
                    double wait = 0.5 + i * 0.22;
                    later(wait, () -> {
                        turn(a, 0.0, 4.4);
                        a.to("lost", 0.0f, 0.5f);
                    });
                    later(wait + 0.8, () -> {
                        a.to("bow", 0.0f, 0.9f);
                        sound(SoundEvents.BLOCK_CLOTH_STEP, 0.3, 0.7);
                    });
                }
                return true;
            case "singing":
                sings();
                StoryStage.refrain(1.0f);
                return true;
            case "oak":
                StoryStage.enter(StoryHalls.oak(false), "oak", 4.4);
                sound(ModSounds.EVENTS.get("magic_wind"), 0.2, 1.2);
                return true;
            case "sapling":
                StoryStage.enter(StoryHalls.oak(true), "sapling", 0.0);
                one = who("npc/nell", -0.75, 0.0, 0.35, 0.0, 0.0, "tend");
                one.size = 0.62f;
                one.hide = "lantern";
                lord(0.75, -0.75, -0.3, 0.2, "kneel");
                for (int i = 0; i < 3; ++i) {
                    int k = i;
                    later(0.4 + i * 0.5, () -> sound(SoundEvents.BLOCK_NOTE_CHIME, 0.35, StoryStage.pitch(new int[]{12, 15, 17}[k])));
                }
                return true;
            case "grown":
                StoryStage.enter(StoryHalls.oak(false), "oak", 4.4);
                sound(ModSounds.EVENTS.get("magic_wind"), 0.35, 1.0);
                return true;
            default:
                return false;
        }
    }

    /** What the first breath sets right, by whose it was; false where the house with the old man says it best. */
    static boolean healed(int keeper) {
        switch (keeper) {
            case 1:
                StoryStage.enter(StoryHalls.field(StoryHalls.PEACE), "field_peace", 0.0);
                for (int i = 0; i < ROW.length; ++i) {
                    ROW[i] = who("npc/guard", -2.3 + i * 1.12, 0.0, -1.0 - i % 2 * 0.35, -2.3 + i * 1.12 + i % 3 * 0.25, 6.0, "dead");
                }
                home = "=2.9,2.0,3.6>1.4,1.7,2.4/-0.2,0.6,-0.8>-0.2,0.3,-0.7/54>50/8";
                wisp(0.0, 0.5, -0.8);
                return true;
            case 3:
                StoryStage.enter(StoryHalls.forge(StoryHalls.ASHES, false), "forge_cold", 0.0);
                who("npc/smith", -0.6, 0.0, -0.55, -2.2, 3.0, "doze");
                home = "=1.4,1.7,3.6>0.0,1.1,2.4/-0.6,0.8,-0.7>-0.6,0.6,-0.6/52>46/8";
                wisp(-0.6, 0.8, -0.4);
                return true;
            case 4:
                StoryStage.enter(StoryHalls.field(StoryHalls.PEACE), "field_peace", 0.0);
                who("npc/guard", 0.0, 0.0, 0.0, 0.0, 6.0, "asleep");
                who("npc/healer", -0.85, 0.0, 0.7, 0.1, 0.7, "tend");
                home = "=2.9,1.6,3.6>2.2,1.2,3.0/-0.4,0.7,0.5>-0.4,0.65,0.5/52>50/8";
                wisp(0.0, 0.5, 0.6);
                return true;
            case 5:
                StoryStage.enter(StoryHalls.street(true), "street_dawn", 0.0);
                who("npc/guard", 1.7, 0.0, -1.05, 0.9, 4.0, "doze");
                who("npc/farmer", -1.0, 0.0, -4.4, 1.5, -1.0, "lost");
                home = "=-0.6,1.6,3.4>0.6,1.1,2.0/1.6,0.9,-1.4>1.65,0.6,-1.1/52>46/8";
                wisp(1.7, 0.8, -0.8);
                return true;
            case 6:
                StoryStage.enter(StoryHalls.pass(StoryHalls.DAWN), "pass_dawn", 0.0);
                double[] l = StoryHalls.LEDGE;
                who("npc/archer", l[0], l[1], l[2] - 0.6, l[0], 6.0, "asleep");
                home = "=7.9,-1.7,2.0>7.5,-2.3,1.1/5.9,-3.6,-0.5>5.9,-3.75,-0.9/50>44/8";
                wisp(l[0], l[1] + 0.5, l[2]);
                return true;
            case 7:
                StoryStage.enter(StoryHalls.library(StoryHalls.DUST), "library_late", 0.0);
                home = "=-2.6,2.0,3.6>-1.4,1.5,2.0/0.2,1.0,-0.8>0.0,0.9,-0.5/56>48/8";
                wisp(0.0, 1.1, -0.4);
                return true;
            case 9:
                StoryStage.enter(StoryHalls.street(true), "street_dawn", 0.0);
                who("npc/healer", -1.7, 0.0, -1.0, 3.0, 2.0, "lost");
                who("npc/farmer", 0.6, 0.0, -3.6, 4.0, 0.0, "sky");
                home = "=1.8,1.2,4.6>1.0,1.6,3.6/-0.6,1.4,-2>-0.4,1.8,-3/56>60/8";
                wisp(0.0, 2.2, -2.0);
                return true;
            default:
                return false;
        }
    }

    private static void wisp(double r, double u, double f) {
        glow(BLUE, 0.55, 0.6, 3.4, 0.4, s(r - 4.0, u + 2.6, f + 2.4), s(r - 1.8, u + 1.9, f + 1.6), s(r + 0.7, u + 1.2, f + 0.6), s(r, u, f));
        later(3.8, () -> sound(SoundEvents.BLOCK_NOTE_CHIME, 0.4, StoryStage.pitch(17)));
    }
}
