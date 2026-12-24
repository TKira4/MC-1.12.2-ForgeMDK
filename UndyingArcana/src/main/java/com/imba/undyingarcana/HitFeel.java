package com.imba.undyingarcana;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * The weight of a plain blow, per weapon archetype: how long the struck creature hangs, how far it is pushed
 * after that, how much the view of the one who struck it jolts, and how hard it looks and sounds.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class HitFeel {
    //                                    Blade   Iai     Fencer  Dual    Heavy   Crusher Reach   Lance   Chain   Fist    Thrown  Caster  Bow     Gun
    private static final int[] STOP =    {2, 1, 1, 1, 3, 3, 2, 2, 2, 1, 1, 0, 0, 0};
    private static final int[] STOP_F =  {4, 3, 2, 2, 5, 6, 4, 5, 4, 3, 2, 0, 1, 1};
    private static final float[] PUSH =  {0.85f, 0.7f, 0.45f, 0.45f, 1.05f, 1.1f, 0.95f, 1.0f, 0.8f, 0.6f, 0.6f, 0.5f, 1.0f, 1.0f};
    private static final float[] JOLT =  {0.16f,  0.14f,  0.06f,  0.08f,  0.34f,  0.42f,  0.18f,  0.3f,   0.18f,  0.12f,  0.08f,  0.0f,   0.1f,   0.1f};
    private static final float[] HEAVY = {0.2f,   0.22f,  0.1f,   0.1f,   0.4f,   0.44f,  0.24f,  0.38f,  0.22f,  0.2f,   0.12f,  0.05f,  0.15f,  0.15f};
    private static final Map<EntityLivingBase, Push> PUSHES = new WeakHashMap<>();

    private static final class Push {
        long tick;
        int by;
        float mul;
    }

    private HitFeel() {
    }

    private static int at(int arch) {
        return arch < 0 || arch >= WeaponKit.COUNT ? WeaponKit.BLADE : arch;
    }

    /** Ticks a blow hangs on contact, for the struck creature and for the arm that struck it. */
    static int stop(int arch, boolean finisher) {
        return (finisher ? STOP_F : STOP)[at(arch)];
    }

    /** How hard a blow looks, 0 to 1. */
    static float heavy(int arch, boolean finisher) {
        float h = HEAVY[at(arch)];
        return finisher ? Math.min(1.0f, h + 0.3f) : h;
    }

    /** Blunt weapons and fists strike, points pierce; only edges leave a slash. */
    static boolean cuts(int arch) {
        return arch != WeaponKit.CRUSHER && arch != WeaponKit.FIST && arch != WeaponKit.LANCE && arch != WeaponKit.CASTER && arch != WeaponKit.BOW && arch != WeaponKit.GUN;
    }

    /** The sound of a plain blow and of a finisher: knuckles thud, points pierce, claws and blades cut. */
    static String sound(int arch, String type) {
        switch (type) {
            case "claws": case "fist_tiger":
                return ModSounds.id("slash_light");
            case "spear": case "trident": case "pike": case "javelin":
                return ModSounds.id("thrust_pierce");
            case "staff": case "nunchaku": case "flail":
                return ModSounds.id("blunt_slam");
            default:
                return arch == WeaponKit.FIST ? ModSounds.id("blunt_slam") : MeleeCombat.finisherSound(arch);
        }
    }

    /** Light weapons sound higher than their class: a knuckle is no hammer. */
    static float pitch(int arch, String type) {
        String s = sound(arch, type);
        return s.endsWith("blunt_slam") && arch != WeaponKit.CRUSHER ? (arch == WeaponKit.FIST ? 1.55f : 1.3f) : 1.0f;
    }

    /** The sound of a mob's own blow, by what it strikes with: steel cuts, tusks and fists thud, fangs snap. */
    static void mobBlow(net.minecraft.entity.EntityLivingBase a) {
        net.minecraft.item.Item it = a.getHeldItemMainhand().getItem();
        String id;
        float pitch;
        if (it instanceof net.minecraft.item.ItemSword) {
            id = a.height > 2.1f ? "slash_heavy" : "slash_light";
            pitch = a.height > 2.1f ? 0.95f : 1.1f;
        } else if (it instanceof net.minecraft.item.ItemTool) {
            id = "slash_heavy";
            pitch = a.height > 2.1f ? 0.85f : 1.05f;
        } else if (a instanceof net.minecraft.entity.monster.EntitySpider || a instanceof EntityFaction && ((EntityFaction) a).kind() == EntityFaction.SPIDER) {
            id = "slash_light";
            pitch = 1.5f;
        } else {
            id = "blunt_slam";
            pitch = Math.max(0.8f, 1.75f - 0.45f * a.width * a.height);
        }
        Fx.sound(a.world, a.posX, a.posY + 1.0, a.posZ, ModSounds.id(id), 0.7f, pitch * (0.94f + a.getRNG().nextFloat() * 0.12f));
    }

    /** Call from the hurt event of a plain blow, once everything else has set the target moving. */
    static void land(EntityPlayerMP p, EntityLivingBase t, int arch, boolean finisher, boolean charged) {
        Push u = new Push();
        u.tick = t.world.getTotalWorldTime();
        u.by = p.getEntityId();
        u.mul = PUSH[at(arch)] * (charged ? 1.0f : 0.6f);
        PUSHES.put(t, u);
        if (!charged) {
            return;
        }
        float jolt = JOLT[at(arch)];
        if (!finisher && jolt > 0.0f && p.connection != null) {
            SkillNet.NET.sendTo(new SkillNet.MsgShake(jolt, 2), p);
        }
        int n = stop(arch, finisher);
        // bosses are too big to hang on a plain blow: only a finisher gives them pause
        HitStop.pin(t, t.isNonBoss() ? n : (finisher ? Math.min(2, n - 1) : 0));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKnock(LivingKnockBackEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote) {
            return;
        }
        Push u = PUSHES.get(t);
        if (u != null) {
            if (u.tick != t.world.getTotalWorldTime()) {
                PUSHES.remove(t);
            } else if (e.getAttacker() != null && e.getAttacker().getEntityId() == u.by) {
                e.setStrength(e.getStrength() * u.mul);
            }
        }
        if (HitStop.push(t, e.getStrength(), e.getRatioX(), e.getRatioZ())) {
            e.setCanceled(true);
        }
    }
}
