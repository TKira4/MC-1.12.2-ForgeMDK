package com.imba.undyingarcana;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Client side of shapeshifting: draws the beast instead of the player, hides the hand, climbing and slow fall. */
@SideOnly(Side.CLIENT)
public final class FormClient {
    /** Dummy mobs used as models, one per player and form. */
    private static final Map<Integer, EntityLivingBase> DUMMY = new HashMap<>();
    /** Forms that arrived before their player entity. */
    private static final Map<Integer, int[]> PENDING = new HashMap<>();
    private static final float[] SCALE = {1.35f, 1.0f, 1.0f, 1.0f, 1.0f, 1.05f};

    /** MsgForm on the client thread. */
    public static void receive(int entity, int form, int mat) {
        World w = Minecraft.getMinecraft().world;
        Entity e = w == null ? null : w.getEntityByID(entity);
        if (e instanceof EntityPlayer) {
            FormClient.set((EntityPlayer)e, form, mat);
        } else {
            PENDING.put(entity, new int[]{form, mat});
        }
    }

    private static void set(EntityPlayer p, int form, int mat) {
        NBTTagCompound d = p.getEntityData();
        if (form < 0) {
            d.removeTag("ua_form");
        } else {
            d.setInteger("ua_form", form + 1);
        }
        d.setInteger("ua_form_mat", mat);
        DUMMY.remove(p.getEntityId());
        p.refreshDisplayName();
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.getWorld().isRemote && e.getEntity() instanceof EntityPlayer) {
            int[] v = PENDING.remove(e.getEntity().getEntityId());
            if (v != null) {
                FormClient.set((EntityPlayer)e.getEntity(), v[0], v[1]);
            }
        }
    }

    private static EntityLivingBase dummy(EntityPlayer p, int f) {
        EntityLivingBase d = DUMMY.get(p.getEntityId());
        boolean ok = d != null && d.world == p.world && (f == Forms.WOLF && d instanceof EntityWolf || f == Forms.SPIDER && d instanceof EntitySpider
                || f == Forms.BLAZE && d instanceof EntityBlaze || f == Forms.BATS && d instanceof EntityBat);
        if (!ok) {
            switch (f) {
                case Forms.WOLF: {
                    EntityWolf w = new EntityWolf(p.world);
                    w.setAngry(true);
                    d = w;
                    break;
                }
                case Forms.SPIDER:
                    d = new EntitySpider(p.world);
                    break;
                case Forms.BLAZE:
                    d = new EntityBlaze(p.world);
                    break;
                case Forms.BATS: {
                    EntityBat b = new EntityBat(p.world);
                    b.setIsBatHanging(false);
                    d = b;
                    break;
                }
                default:
                    return null;
            }
            DUMMY.put(p.getEntityId(), d);
        }
        d.setPosition(p.posX, p.posY, p.posZ);
        d.prevPosX = p.prevPosX;
        d.prevPosY = p.prevPosY;
        d.prevPosZ = p.prevPosZ;
        d.lastTickPosX = p.lastTickPosX;
        d.lastTickPosY = p.lastTickPosY;
        d.lastTickPosZ = p.lastTickPosZ;
        d.rotationYaw = p.rotationYaw;
        d.prevRotationYaw = p.prevRotationYaw;
        d.rotationPitch = p.rotationPitch;
        d.prevRotationPitch = p.prevRotationPitch;
        d.renderYawOffset = p.renderYawOffset;
        d.prevRenderYawOffset = p.prevRenderYawOffset;
        d.rotationYawHead = p.rotationYawHead;
        d.prevRotationYawHead = p.prevRotationYawHead;
        d.limbSwing = p.limbSwing;
        d.limbSwingAmount = p.limbSwingAmount;
        d.prevLimbSwingAmount = p.prevLimbSwingAmount;
        d.swingProgress = p.swingProgress;
        d.prevSwingProgress = p.prevSwingProgress;
        d.ticksExisted = p.ticksExisted;
        d.hurtTime = p.hurtTime;
        d.maxHurtTime = p.maxHurtTime;
        d.deathTime = p.deathTime;
        d.onGround = p.onGround;
        d.setInvisible(p.isInvisible());
        return d;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onRenderPlayer(RenderPlayerEvent.Pre e) {
        EntityPlayer p = e.getEntityPlayer();
        int f = Forms.form(p);
        if (f < 0) {
            return;
        }
        e.setCanceled(true);
        if (p.isInvisible()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        float pt = e.getPartialRenderTick();
        double x = e.getX(), y = e.getY(), z = e.getZ();
        GlStateManager.pushMatrix();
        try {
            if (f == Forms.STORM) {
                FormClient.storm(mc, p, x, y, z, pt);
            } else if (f == Forms.GOLEM) {
                FormClient.golem(mc, p, Forms.mat(p), x, y, z, pt);
            } else if (f == Forms.BATS) {
                EntityLivingBase bat = FormClient.dummy(p, f);
                float lunge = FormClient.strike(p, pt);
                net.minecraft.util.math.Vec3d fwd = net.minecraft.util.math.Vec3d.fromPitchYaw(0.0f, p.rotationYaw);
                for (int i = 0; i < 12; ++i) {
                    double a = (p.ticksExisted + pt) * 0.12 + i * Math.PI * 2.0 / 12.0;
                    double r = 0.45 + 0.25 * Math.sin(i * 1.7 + (p.ticksExisted + pt) * 0.09);
                    double bx, bz;
                    if (p.isPotionActive(net.minecraft.init.MobEffects.SPEED)) {
                        r *= 2.1; // Scatter: the swarm breaks up
                    }
                    bx = Math.cos(a) * r + fwd.x * lunge * 1.5;
                    bz = Math.sin(a) * r + fwd.z * lunge * 1.5;
                    double by = 0.3 + (i % 4) * 0.42 + 0.12 * Math.sin((p.ticksExisted + pt) * 0.3 + i);
                    bat.ticksExisted = p.ticksExisted + i * 3;
                    GlStateManager.pushMatrix();
                    try {
                        GlStateManager.translate(x + bx, y + by, z + bz);
                        GlStateManager.scale(0.7f, 0.7f, 0.7f);
                        mc.getRenderManager().renderEntity(bat, 0.0, 0.0, 0.0, (float)Math.toDegrees(-a), pt, false);
                    } finally {
                        GlStateManager.popMatrix();
                    }
                }
            } else {
                EntityLivingBase d = FormClient.dummy(p, f);
                if (d != null) {
                    float s = SCALE[f];
                    GlStateManager.translate(x, y + (f == Forms.BLAZE ? 0.15 + 0.08 * Math.sin((p.ticksExisted + pt) * 0.2) : 0.0), z);
                    // the whole beast goes into the blow: the wolf snaps, the spider rears and drops, the blaze rams
                    float k = FormClient.strike(p, pt);
                    if (k > 0.0f) {
                        float yaw = p.prevRenderYawOffset + (p.renderYawOffset - p.prevRenderYawOffset) * pt;
                        GlStateManager.rotate(-yaw, 0.0f, 1.0f, 0.0f);
                        GlStateManager.translate(0.0f, k * (f == Forms.WOLF ? 0.16f : 0.1f), k * (f == Forms.BLAZE ? 0.75f : 0.6f));
                        GlStateManager.rotate((f == Forms.SPIDER ? -26.0f : f == Forms.WOLF ? -14.0f : 24.0f) * k, 1.0f, 0.0f, 0.0f);
                        GlStateManager.rotate(yaw, 0.0f, 1.0f, 0.0f);
                    }
                    GlStateManager.scale(s, s, s);
                    mc.getRenderManager().renderEntity(d, 0.0, 0.0, 0.0, p.rotationYaw, pt, false);
                }
            }
        } catch (RuntimeException ex) {
            // a broken model must never crash the frame
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            GlStateManager.enableLighting();
        }
        FormClient.nameTag(mc, p, f, x, y, z);
    }

    /** The strike of a plain blow, 0 to 1 and back: out fast, back slowly. */
    private static float strike(EntityPlayer p, float pt) {
        float s = p.prevSwingProgress + (p.swingProgress < p.prevSwingProgress ? p.swingProgress + 1.0f - p.prevSwingProgress : p.swingProgress - p.prevSwingProgress) * pt;
        if (p.swingProgress <= 0.0f && p.prevSwingProgress <= 0.0f || s >= 1.0f) {
            return 0.0f;
        }
        return (float)Math.sin(Math.PI * Math.sqrt(s));
    }

    /** Other players still see who the beast is (the cancelled player render would have drawn it). */
    private static void nameTag(Minecraft mc, EntityPlayer p, int f, double x, double y, double z) {
        if (p == mc.getRenderViewEntity() || p.isSneaking() || mc.gameSettings.hideGUI || p.getDistanceSq(mc.getRenderManager().renderViewEntity) > 64.0 * 64.0) {
            return;
        }
        float h = f == Forms.GOLEM ? 2.6f : (f == Forms.STORM || f == Forms.BATS ? 2.3f : (f == Forms.SPIDER ? 1.3f : 1.4f));
        try {
            boolean front = mc.getRenderManager().options != null && mc.getRenderManager().options.thirdPersonView == 2;
            net.minecraft.client.renderer.EntityRenderer.drawNameplate(mc.fontRenderer, p.getDisplayName().getFormattedText(), (float)x, (float)y + h, (float)z, 0, mc.getRenderManager().playerViewY, mc.getRenderManager().playerViewX, front, false);
        } catch (RuntimeException ex) {
            // never break the frame for a name
        }
    }

    /** Storm form: a few grey cloud puffs turning slowly, so the player is not only particles. */
    private static void storm(Minecraft mc, EntityPlayer p, double x, double y, double z, float pt) {
        IBlockState st = net.minecraft.init.Blocks.WOOL.getStateFromMeta(8);
        BlockRendererDispatcher br = mc.getBlockRendererDispatcher();
        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        float t = p.ticksExisted + pt;
        GlStateManager.translate(x, y + 0.9 + 0.08 * Math.sin(t * 0.15), z);
        GlStateManager.rotate(t * 1.5f, 0.0f, 1.0f, 0.0f);
        float light = p.getBrightness();
        double[][] puff = {{0.0, 0.25, 0.0, 0.8}, {0.45, 0.15, 0.1, 0.55}, {-0.45, 0.2, -0.05, 0.6}, {0.1, 0.55, 0.3, 0.5}, {-0.1, 0.5, -0.35, 0.5}};
        for (double[] q : puff) {
            double s = q[3] * (1.0 + 0.06 * Math.sin(t * 0.2 + q[0] * 5.0));
            FormClient.part(br, st, light, q[0], q[1], q[2], s, s * 0.7, s, 0.0f, 0.0);
        }
    }

    /** A golem built from blocks of its material: legs, body, head and swinging arms. */
    private static void golem(Minecraft mc, EntityPlayer p, int mat, double x, double y, double z, float pt) {
        IBlockState st = Forms.MAT_BLOCK[Math.max(0, Math.min(Forms.MAT_BLOCK.length - 1, mat))].getDefaultState();
        BlockRendererDispatcher br = mc.getBlockRendererDispatcher();
        mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        float yaw = p.prevRenderYawOffset + (p.renderYawOffset - p.prevRenderYawOffset) * pt;
        float swing = p.limbSwing - p.limbSwingAmount * (1.0f - pt);
        float amt = Math.min(1.0f, p.prevLimbSwingAmount + (p.limbSwingAmount - p.prevLimbSwingAmount) * pt);
        float leg = (float)Math.sin(swing * 0.6662f) * 30.0f * amt;
        // fists by turns, straight out in front
        float k = FormClient.strike(p, pt);
        boolean left = (p.ticksExisted - p.swingProgressInt) / 5 % 2 == 0;
        float right = k > 0.0f && !left ? 86.0f * k : -leg, other = k > 0.0f && left ? 86.0f * k : leg;
        float br2 = p.getBrightness();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(180.0f - yaw, 0.0f, 1.0f, 0.0f);
        if (k > 0.0f) {
            GlStateManager.translate(0.0f, 0.0f, -0.35f * k);
            GlStateManager.rotate((left ? -16.0f : 16.0f) * k, 0.0f, 1.0f, 0.0f);
            GlStateManager.rotate(-8.0f * k, 1.0f, 0.0f, 0.0f);
        }
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        // part: x, y, z (centre bottom), sx, sy, sz, rotation about x at the top of the part
        FormClient.part(br, st, br2, -0.25, 0.0, 0.0, 0.38, 0.85, 0.38, leg, 0.85);
        FormClient.part(br, st, br2, 0.25, 0.0, 0.0, 0.38, 0.85, 0.38, -leg, 0.85);
        FormClient.part(br, st, br2, 0.0, 0.85, 0.0, 1.0, 0.95, 0.62, 0.0f, 0.0);
        FormClient.part(br, st, br2, 0.0, 1.8, 0.05, 0.48, 0.48, 0.48, 0.0f, 0.0);
        FormClient.part(br, st, br2, -0.68, 0.75, 0.0, 0.34, 1.05, 0.34, other, 1.05);
        FormClient.part(br, st, br2, 0.68, 0.75, 0.0, 0.34, 1.05, 0.34, right, 1.05);
        // shoulders, and two eyes that glow
        FormClient.part(br, st, br2, -0.66, 1.5, 0.0, 0.46, 0.4, 0.5, 0.0f, 0.0);
        FormClient.part(br, st, br2, 0.66, 1.5, 0.0, 0.46, 0.4, 0.5, 0.0f, 0.0);
        IBlockState eye = (mat == Forms.M_ICE || mat == Forms.M_GLASS ? net.minecraft.init.Blocks.SEA_LANTERN : net.minecraft.init.Blocks.GLOWSTONE).getDefaultState();
        FormClient.part(br, eye, 1.0f, -0.12, 2.02, -0.2, 0.1, 0.08, 0.04, 0.0f, 0.0);
        FormClient.part(br, eye, 1.0f, 0.12, 2.02, -0.2, 0.1, 0.08, 0.04, 0.0f, 0.0);
        GlStateManager.disableBlend();
    }

    private static void part(BlockRendererDispatcher br, IBlockState st, float light, double x, double y, double z, double sx, double sy, double sz, float rot, double pivot) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + pivot, z);
        if (rot != 0.0f) {
            GlStateManager.rotate(rot, 1.0f, 0.0f, 0.0f);
        }
        GlStateManager.translate(-sx / 2.0, -pivot, -sz / 2.0);
        GlStateManager.scale(sx, sy, sz);
        br.renderBlockBrightness(st, light);
        GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public void onJump(net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent e) {
        if (e.getEntityLiving() == Minecraft.getMinecraft().player && Forms.form((EntityPlayer)e.getEntityLiving()) == Forms.WOLF) {
            e.getEntityLiving().motionY += 0.18;
        }
    }

    @SubscribeEvent
    public void onHand(RenderHandEvent e) {
        EntityPlayerSP p = Minecraft.getMinecraft().player;
        if (p != null && Forms.form(p) >= 0) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || mc.player == null || mc.world == null || mc.isGamePaused()) {
            return;
        }
        EntityPlayerSP p = mc.player;
        int f = Forms.form(p);
        if (f == Forms.SPIDER && p.collidedHorizontally && !p.isSneaking()) {
            p.motionY = 0.22;
            p.fallDistance = 0.0f;
        } else if (f == Forms.SPIDER && p.collidedHorizontally) {
            p.motionY = Math.max(p.motionY, 0.0);
        }
        if (f == Forms.BLAZE && !p.onGround && p.motionY < -0.12 && !p.isSneaking()) {
            p.motionY = -0.12;
            p.fallDistance = 0.0f;
        }
        for (EntityPlayer o : mc.world.playerEntities) {
            int of = Forms.form(o);
            if (of == Forms.STORM) {
                FormClient.storm(mc.world, o);
            } else if (of == Forms.BLAZE && o.ticksExisted % 3 == 0) {
                mc.world.spawnParticle(EnumParticleTypes.FLAME, o.posX + (o.getRNG().nextDouble() - 0.5) * 0.6, o.posY + 0.3, o.posZ + (o.getRNG().nextDouble() - 0.5) * 0.6, 0.0, -0.05, 0.0);
            }
        }
        if (mc.world.getTotalWorldTime() % 200L == 0L) {
            DUMMY.entrySet().removeIf(x -> mc.world.getEntityByID(x.getKey()) == null);
            PENDING.clear();
        }
    }

    /** Leaving a server: drop the dummy mobs, which still point at the old client world. */
    @SubscribeEvent
    public void onDisconnect(net.minecraftforge.fml.common.network.FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            DUMMY.clear();
            PENDING.clear();
        });
    }

    private static void storm(World w, EntityPlayer o) {
        java.util.Random r = o.getRNG();
        for (int i = 0; i < 5; ++i) {
            double a = r.nextDouble() * Math.PI * 2.0;
            double rr = 0.3 + r.nextDouble() * 0.6;
            w.spawnParticle(EnumParticleTypes.CLOUD, o.posX + Math.cos(a) * rr, o.posY + 0.2 + r.nextDouble() * 1.6, o.posZ + Math.sin(a) * rr, 0.0, 0.01, 0.0);
        }
        if (o.ticksExisted % 4 == 0) {
            w.spawnParticle(EnumParticleTypes.END_ROD, o.posX + (r.nextDouble() - 0.5), o.posY + 0.5 + r.nextDouble(), o.posZ + (r.nextDouble() - 0.5), 0.0, -0.08, 0.0);
        }
        if (o.ticksExisted % 7 == 0) {
            w.spawnParticle(EnumParticleTypes.SMOKE_LARGE, o.posX, o.posY + 1.6, o.posZ, 0.0, 0.0, 0.0);
        }
    }
}
