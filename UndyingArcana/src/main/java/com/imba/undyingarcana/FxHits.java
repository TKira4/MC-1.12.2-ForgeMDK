package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.monster.AbstractSkeleton;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityShulker;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityStray;
import net.minecraft.entity.monster.EntityVex;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * VFX wave 2, hits: what the target is made of decides what flies off it (blood, ichor, bone, metal sparks, goo,
 * spirit wisps, embers, ice), sprayed along the blow; the target flashes and squashes for a few frames; heavy blows
 * send a shock ring along the ground; deaths break apart by material. All client side, from the effect packets
 * that already mark a hit (impact, spell hit, melee slash on a target).
 */
@SideOnly(value=Side.CLIENT)
public final class FxHits {
    static final int FLESH = 0, UNDEAD = 1, BONE = 2, METAL = 3, GOO = 4, SPIRIT = 5, EMBER = 6, ICE = 7, BUG = 8;
    static final String[] NAMES = {"flesh", "undead", "bone", "metal", "goo", "spirit", "ember", "ice", "bug"};
    static volatile boolean off;
    private static final Map<Integer, long[]> FLASH = new HashMap<Integer, long[]>();
    private static final Map<Integer, Long> DEAD = new HashMap<Integer, Long>();
    private static final Map<EntityLivingBase, Boolean> PUSHED = new IdentityHashMap<EntityLivingBase, Boolean>();
    private static long tick;
    private static int spraysThisTick;
    private static World lastWorld;

    /** Called for every effect packet before it is drawn. */
    static void onFx(SkillNet.MsgFx m) {
        if (off) {
            return;
        }
        int k = m.kind;
        double heavy;
        Vec3d dir = new Vec3d(m.ax, m.ay, m.az);
        if (k == Fx.IMPACT) {
            heavy = Math.max(0.0, Math.min(1.0, (double)m.extra));
            if (heavy <= 0.0) {
                heavy = Math.max(0.0, Math.min(1.0, ((double)m.size - 0.6) * 0.6));
            }
        } else if (k == Fx.SPELL_HIT) {
            heavy = Math.max(0.0, Math.min(1.0, (double)m.size * 0.25));
            dir = Vec3d.ZERO;
        } else if (k == Fx.SLASH || k == Fx.XSLASH) {
            heavy = Math.max(0.0, Math.min(1.0, ((double)m.size - 1.2) * 0.8));
            dir = new Vec3d(m.ax, 0.0, m.az);
        } else {
            return;
        }
        EntityLivingBase t = FxHits.targetAt(m.x, m.y, m.z);
        if (t == null) {
            return;
        }
        FxHits.hit(t, new Vec3d(m.x, m.y, m.z), dir, heavy, m.element);
    }

    private static EntityLivingBase targetAt(double x, double y, double z) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            return null;
        }
        Entity view = mc.getRenderViewEntity();
        if (view != null && view.getDistanceSq(x, y, z) > 1600.0) {
            return null;
        }
        EntityLivingBase best = null;
        double bd = Double.MAX_VALUE;
        for (EntityLivingBase e : mc.world.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(x - 2.0, y - 3.0, z - 2.0, x + 2.0, y + 2.0, z + 2.0))) {
            if (e == view && mc.gameSettings.thirdPersonView == 0) continue;
            if (!e.getEntityBoundingBox().grow(0.6).contains(new Vec3d(x, y, z))) continue;
            double d = e.getDistanceSq(x, y - (double)e.height * 0.5, z);
            if (d >= bd) continue;
            bd = d;
            best = e;
        }
        return best;
    }

    static int material(EntityLivingBase e) {
        if (e instanceof AbstractSkeleton || e instanceof EntityBoneColossus || e instanceof EntityWither) {
            return e instanceof EntityStray ? ICE : BONE;
        }
        if (e instanceof EntityFrostLich || e instanceof EntitySnowman) {
            return ICE;
        }
        if (e instanceof EntityMagmaCube || e instanceof EntityBlaze || e instanceof EntityInfernalBrute) {
            return EMBER;
        }
        if (e instanceof EntitySlime || e instanceof EntityPlagueMother) {
            return GOO;
        }
        if (e instanceof EntityVex || e instanceof EntityGhast || e instanceof EntityEnderman || e instanceof EntityVoidStalker || e instanceof EntityWraith || e instanceof EntityMirrorLich) {
            return SPIRIT;
        }
        if (e instanceof EntityIronGolem || e instanceof EntityShulker || e instanceof EntityThunderWarden || e instanceof EntityUndyingKing || e.getTotalArmorValue() >= 12) {
            return METAL;
        }
        if (e.getCreatureAttribute() == EnumCreatureAttribute.ARTHROPOD) {
            return BUG;
        }
        if (e.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD) {
            return UNDEAD;
        }
        return FLESH;
    }

    static void hit(EntityLivingBase t, Vec3d at, Vec3d dir, double heavy, int el) {
        FLASH.put(t.getEntityId(), new long[]{tick, Math.round(heavy * 100.0)});
        if (spraysThisTick >= 8) {
            return;
        }
        ++spraysThisTick;
        int mat = FxHits.material(t);
        Vec3d d = dir.lengthSquared() > 1.0E-4 ? dir.normalize() : new Vec3d(0.0, 0.3, 0.0);
        FxHits.spray(mat, at.x, at.y, at.z, d, 3.0 + 7.0 * heavy, 0.18 + 0.22 * heavy);
        if (heavy >= 0.45 && t.onGround) {
            FxVariants.VRing g = new FxVariants.VRing(new Vec3d(t.posX, t.posY + 0.06, t.posZ), 1.0 + 1.6 * heavy + (double)t.width * 0.5, 6, 0);
            g.el = mat == METAL || mat == EMBER ? Fx.FIRE : (mat == ICE ? Fx.ICE : (mat == SPIRIT ? Fx.SHADOW : Fx.EARTH));
            FxMesh.add(g);
            FxClient.debrisAt(t.posX, t.posY, t.posZ, 0.6 + heavy, (int)(3.0 + heavy * 6.0));
        }
    }

    /** Bits flying off a target of material mat, mostly along d. */
    static void spray(int mat, double x, double y, double z, Vec3d d, double count, double speed) {
        int n = FxClient.n(count);
        java.util.Random R = FxClient.RNG;
        for (int i = 0; i < n; ++i) {
            double sp = speed * (0.6 + R.nextDouble() * 0.8);
            double vx = d.x * sp + FxClient.rnd(speed * 0.7);
            double vy = d.y * sp + FxClient.rnd(speed * 0.5) + 0.08;
            double vz = d.z * sp + FxClient.rnd(speed * 0.7);
            switch (mat) {
                case UNDEAD: {
                    FxClient.P(x, y, z, vx, vy, vz, 0).color(0.24f, 0.3f, 0.09f).toColor(0.12f, 0.12f, 0.04f).scale(0.8f).life(14 + R.nextInt(6)).gravity(1.0f).drag(0.96f);
                    if (i % 3 == 0) {
                        FxClient.P(x, y, z, vx * 0.3, 0.03, vz * 0.3, 2).color(0.35f, 0.33f, 0.28f).scale(1.4f).life(16).glow(false).alpha(0.55f).drag(0.92f);
                    }
                    break;
                }
                case BONE: {
                    FxClient.vanilla(EnumParticleTypes.ITEM_CRACK, x, y, z, vx, vy + 0.1, vz, Item.getIdFromItem(Items.BONE));
                    if (i % 3 == 0) {
                        FxClient.P(x, y, z, vx * 0.3, 0.02, vz * 0.3, 2).color(0.85f, 0.83f, 0.76f).scale(1.2f).life(14).glow(false).alpha(0.5f).drag(0.92f);
                    }
                    break;
                }
                case METAL: {
                    FxClient.P(x, y, z, vx * 1.6, vy * 1.4 + 0.05, vz * 1.6, 0).color(1.0f, 0.93f, 0.6f).toColor(1.0f, 0.45f, 0.1f).scale(0.6f).life(9 + R.nextInt(8)).gravity(0.9f).drag(0.97f).collide(true);
                    break;
                }
                case GOO: {
                    FxClient.P(x, y, z, vx, vy, vz, 0).color(0.16f, 0.42f, 0.1f).toColor(0.1f, 0.25f, 0.06f).scale(1.0f).life(16 + R.nextInt(6)).gravity(1.1f).drag(0.95f);
                    if (i % 2 == 0) {
                        FxClient.vanilla(EnumParticleTypes.SLIME, x, y, z, vx, vy, vz);
                    }
                    break;
                }
                case SPIRIT: {
                    FxClient.P(x, y, z, vx * 0.6, Math.abs(vy) * 0.5 + 0.04, vz * 0.6, 1).color(0.75f, 0.6f, 1.0f).toColor(0.3f, 0.15f, 0.55f).scale(1.1f).life(16 + R.nextInt(8)).drag(0.9f);
                    break;
                }
                case EMBER: {
                    FxClient.P(x, y, z, vx, Math.abs(vy) + 0.04, vz, 1).color(1.0f, 0.75f, 0.3f).toColor(0.9f, 0.25f, 0.05f).scale(0.8f).life(14 + R.nextInt(10)).gravity(-0.15f).drag(0.94f).style(FxSprite.EMBERY);
                    break;
                }
                case ICE: {
                    FxClient.P(x, y, z, vx, vy + 0.05, vz, 0).color(0.9f, 0.97f, 1.0f).toColor(0.45f, 0.65f, 0.95f).scale(1.0f).life(14 + R.nextInt(6)).gravity(0.8f).drag(0.96f).style(FxSprite.SHARDS);
                    break;
                }
                case BUG: {
                    FxClient.P(x, y, z, vx, vy, vz, 0).color(0.3f, 0.36f, 0.08f).toColor(0.18f, 0.2f, 0.04f).scale(0.7f).life(12 + R.nextInt(6)).gravity(1.0f).drag(0.96f);
                    break;
                }
                default: {
                    FxClient.P(x, y, z, vx, vy, vz, 0).color(0.55f, 0.03f, 0.04f).toColor(0.28f, 0.0f, 0.01f).scale(0.75f).life(12 + R.nextInt(8)).gravity(1.0f).drag(0.96f);
                }
            }
        }
    }

    /** A body breaking apart as it dies: a bigger burst of its material, and a soul for the undead and spirits. */
    private static void death(EntityLivingBase e) {
        int mat = FxHits.material(e);
        double y = e.posY + (double)e.height * 0.5;
        double size = Math.max(0.5, (double)e.width * (double)e.height);
        FxHits.spray(mat, e.posX, y, e.posZ, new Vec3d(0.0, 0.4, 0.0), Math.min(30.0, 8.0 + size * 6.0), 0.22);
        if (mat == UNDEAD || mat == SPIRIT || mat == BONE) {
            for (int i = 0; i < 3; ++i) {
                FxClient.P(e.posX + FxClient.rnd(0.3), y, e.posZ + FxClient.rnd(0.3), 0.0, 0.05 + i * 0.015, 0.0, 1).color(0.75f, 0.95f, 1.0f).toColor(0.3f, 0.5f, 0.7f).scale(1.6f - i * 0.3f).life(28).drag(0.97f).style(FxSprite.STARRY);
            }
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world != lastWorld) {
            FLASH.clear();
            DEAD.clear();
            PUSHED.clear();
            lastWorld = mc.world;
        }
        if (mc.world == null || mc.isGamePaused()) {
            return;
        }
        ++tick;
        spraysThisTick = 0;
        if (tick % 20L == 0L) {
            FLASH.values().removeIf(v -> tick - v[0] > 10L);
            DEAD.values().removeIf(v -> tick - v > 200L);
        }
        if (off || DebugToggles.noFx) {
            return;
        }
        Entity view = mc.getRenderViewEntity();
        if (view == null) {
            return;
        }
        // indexed walk, no copy: nothing here adds or removes entities
        List<Entity> list = mc.world.loadedEntityList;
        for (int i = 0; i < list.size(); ++i) {
            Entity en = list.get(i);
            if (!(en instanceof EntityLivingBase)) continue;
            EntityLivingBase l = (EntityLivingBase)en;
            if (l.deathTime != 1 || l == view || DEAD.containsKey(l.getEntityId()) || l.getDistanceSq(view) > 1600.0) continue;
            DEAD.put(l.getEntityId(), tick);
            FxHits.death(l);
        }
    }

    @SubscribeEvent
    public void onRenderPre(RenderLivingEvent.Pre<EntityLivingBase> e) {
        if (FLASH.isEmpty()) {
            return;
        }
        EntityLivingBase t = e.getEntity();
        long[] f = FLASH.get(t.getEntityId());
        if (f == null) {
            return;
        }
        float pt = Minecraft.getMinecraft().getRenderPartialTicks();
        double age = (double)(tick - f[0]) + (double)pt;
        if (age > 4.0) {
            return;
        }
        double heavy = (double)f[1] / 100.0;
        if (age < 2.0) {
            OpenGlHelper.setLightmapTextureCoords((int)OpenGlHelper.lightmapTexUnit, (float)240.0f, (float)240.0f);
        }
        double k = (1.0 - age / 4.0) * (0.05 + 0.09 * heavy);
        GlStateManager.pushMatrix();
        // the body shivers while it hangs on the blow
        double shiver = age < 3.0 ? Math.sin(age * 7.5) * 0.09 * heavy * (1.0 - age / 3.0) : 0.0;
        GlStateManager.translate(e.getX() + shiver, e.getY(), e.getZ() - shiver);
        GlStateManager.scale(1.0 + k, 1.0 - k, 1.0 + k);
        GlStateManager.translate(-e.getX(), -e.getY(), -e.getZ());
        PUSHED.put(t, Boolean.TRUE);
    }

    @SubscribeEvent
    public void onRenderPost(RenderLivingEvent.Post<EntityLivingBase> e) {
        if (PUSHED.remove(e.getEntity()) != null) {
            GlStateManager.popMatrix();
        }
    }

    static String toggle() {
        off = !off;
        return off ? "Hit effects (material spray, flash, death burst): off" : "Hit effects: on";
    }
}
