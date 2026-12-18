package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * 3D floating damage numbers and combat callouts (CRIT, PARRY!, DODGE!, RIPOSTE!, STAGGER!, SHIELD BREAK!).
 * Server captures final post-armor damage at LOWEST priority and broadcasts MsgDamagePop to nearby players.
 */
@Mod.EventBusSubscriber(modid = UndyingArcana.MODID)
public final class DamageNumbers {
    public static final int FLAG_CRIT = 1;
    public static final int FLAG_HEAL = 2;
    public static final int FLAG_PARRY = 4;
    public static final int FLAG_DODGE = 8;
    public static final int FLAG_COUNTER = 16;
    public static final int FLAG_STAGGER = 32;
    public static final int FLAG_SHIELD_BREAK = 64;
    public static final int FLAG_PLAYER_HIT = 128;

    private static int critEntity = -1;
    private static long critTick = -1L;
    private static int counterEntity = -1;
    private static long counterTick = -1L;
    private static int elemEntity = -1;
    private static long elemTick = -1L;
    private static int elemValue = Fx.STEEL;

    private DamageNumbers() {
    }

    /** Mark that the current hit on target t is a critical strike. */
    public static void markCrit(EntityLivingBase t) {
        if (t != null && !t.world.isRemote) {
            critEntity = t.getEntityId();
            critTick = t.world.getTotalWorldTime();
        }
    }

    /** Mark that the current hit on target t is a riposte/counter strike. */
    public static void markCounter(EntityLivingBase t) {
        if (t != null && !t.world.isRemote) {
            counterEntity = t.getEntityId();
            counterTick = t.world.getTotalWorldTime();
        }
    }

    /** Hint an Fx element color for the current hit on target t. */
    public static void markElement(EntityLivingBase t, int fxElement) {
        if (t != null && !t.world.isRemote) {
            elemEntity = t.getEntityId();
            elemTick = t.world.getTotalWorldTime();
            elemValue = fxElement;
        }
    }

    /** Send a floating combat callout above entity at (PARRY!, DODGE!, STAGGER!, SHIELD BREAK!, etc.). */
    public static void callout(EntityLivingBase at, int flag) {
        if (at == null || at.world.isRemote) {
            return;
        }
        int el = flag == FLAG_PARRY ? Fx.HOLY
                : (flag == FLAG_DODGE ? Fx.WIND
                : (flag == FLAG_STAGGER ? Fx.HOLY
                : (flag == FLAG_SHIELD_BREAK ? Fx.ARCANE : Fx.FIRE)));
        broadcast(at.world, (float) at.posX, (float) (at.posY + at.height + 0.35), (float) at.posZ, 0.0f, el, flag);
    }

    private static void broadcast(World w, float x, float y, float z, float amount, int element, int flags) {
        if (w == null || w.isRemote || w.playerEntities.isEmpty()) {
            return;
        }
        SkillNet.MsgDamagePop msg = new SkillNet.MsgDamagePop(x, y, z, amount, element, flags);
        for (EntityPlayer p : w.playerEntities) {
            if (!(p instanceof EntityPlayerMP)) {
                continue;
            }
            double dx = p.posX - x;
            double dy = p.posY - y;
            double dz = p.posZ - z;
            if (dx * dx + dy * dy + dz * dz <= 784.0) {
                SkillNet.NET.sendTo(msg, (EntityPlayerMP) p);
            }
        }
    }

    private static int resolveElement(EntityLivingBase t, DamageSource ds, long now) {
        if (elemEntity == t.getEntityId() && elemTick == now) {
            elemEntity = -1;
            return elemValue;
        }
        if (ds == null) {
            return Fx.STEEL;
        }
        if (ds.isFireDamage() || ds == DamageSource.LAVA || ds == DamageSource.IN_FIRE || ds == DamageSource.ON_FIRE) {
            return Fx.FIRE;
        }
        if (ds == DamageSource.LIGHTNING_BOLT) {
            return Fx.LIGHTNING_E;
        }
        if (ds == DamageSource.WITHER) {
            return Fx.NECRO;
        }
        String tag = DamageMeter.current;
        if (tag != null && !tag.isEmpty()) {
            String low = tag.toLowerCase(Locale.ROOT);
            if (low.contains("fire") || low.contains("flame") || low.contains("burn") || low.contains("inferno") || low.contains("ember") || low.contains("pyro")) return Fx.FIRE;
            if (low.contains("ice") || low.contains("frost") || low.contains("glacier") || low.contains("chill")) return Fx.ICE;
            if (low.contains("storm") || low.contains("lightning") || low.contains("thunder") || low.contains("spark") || low.contains("tempest")) return Fx.LIGHTNING_E;
            if (low.contains("poison") || low.contains("venom") || low.contains("plague") || low.contains("acid")) return Fx.POISON;
            if (low.contains("shadow") || low.contains("void") || low.contains("dark") || low.contains("eclipse")) return Fx.SHADOW;
            if (low.contains("necro") || low.contains("death") || low.contains("grave") || low.contains("soul") || low.contains("wither")) return Fx.NECRO;
            if (low.contains("holy") || low.contains("light") || low.contains("seraph") || low.contains("dawn") || low.contains("radiant")) return Fx.HOLY;
            if (low.contains("wind") || low.contains("gale") || low.contains("zephyr")) return Fx.WIND;
            if (low.contains("blood") || low.contains("crimson") || low.contains("bleed")) return Fx.BLOOD;
            if (low.contains("earth") || low.contains("quake") || low.contains("stone")) return Fx.EARTH;
            if (low.contains("arcane") || low.contains("echo") || low.contains("star")) return Fx.ARCANE;
        }
        String dt = ds.getDamageType();
        if (dt != null) {
            if (dt.contains("fire") || dt.contains("lava")) return Fx.FIRE;
            if (dt.contains("lightning")) return Fx.LIGHTNING_E;
            if (dt.contains("wither")) return Fx.NECRO;
            if (dt.contains("magic")) return Fx.ARCANE;
        }
        return ds.isMagicDamage() ? Fx.ARCANE : Fx.STEEL;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (t == null || t.world.isRemote || e.getAmount() < 0.25f) {
            return;
        }
        DamageSource ds = e.getSource();
        Entity src = ds != null ? ds.getTrueSource() : null;
        boolean playerDealt = src instanceof EntityPlayer;
        boolean playerHit = t instanceof EntityPlayer;
        if (!playerDealt && !playerHit) {
            // Only show numbers involving players (or bosses taking damage near players)
            if (!(t instanceof EntityLSBoss) && !(t instanceof EntityZombieWarlord)) {
                return;
            }
        }
        long now = t.world.getTotalWorldTime();
        int flags = 0;
        if (playerHit) {
            flags |= FLAG_PLAYER_HIT;
        }
        if (critEntity == t.getEntityId() && critTick == now) {
            flags |= FLAG_CRIT;
            critEntity = -1;
        }
        if (counterEntity == t.getEntityId() && counterTick == now) {
            flags |= FLAG_COUNTER;
            counterEntity = -1;
        }
        int el = resolveElement(t, ds, now);
        float px = (float) t.posX;
        float py = (float) (t.posY + t.height * 0.72 + 0.15);
        float pz = (float) t.posZ;
        broadcast(t.world, px, py, pz, e.getAmount(), el, flags);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHeal(LivingHealEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (t == null || t.world.isRemote || !(t instanceof EntityPlayerMP)) {
            return;
        }
        // Only show notable active heals (>= 1.5 HP) so passive food ticks don't spam the screen
        if (e.getAmount() < 1.5f || t.getHealth() >= t.getMaxHealth() - 0.1f) {
            return;
        }
        broadcast(t.world, (float) t.posX, (float) (t.posY + t.height + 0.1), (float) t.posZ, e.getAmount(), Fx.HEALING, FLAG_HEAL);
    }

    @SideOnly(Side.CLIENT)
    public static final class Client {
        private static final int MAX_POPS = 48;
        private static final List<Pop> POPS = new ArrayList<Pop>();

        public static void add(SkillNet.MsgDamagePop msg) {
            Minecraft mc = Minecraft.getMinecraft();
            if (!ClientSettings.damageNumbers || mc.world == null || mc.player == null) {
                return;
            }
            if (POPS.size() >= MAX_POPS) {
                POPS.remove(0);
            }
            Pop p = new Pop();
            p.x = msg.x + (float) ((Math.random() - 0.5) * 0.55);
            p.y = msg.y + (float) (Math.random() * 0.22);
            p.z = msg.z + (float) ((Math.random() - 0.5) * 0.55);
            p.vx = (float) ((Math.random() - 0.5) * 0.045);
            p.vy = (msg.flags & FLAG_CRIT) != 0 ? 0.095f : ((msg.flags & (FLAG_PARRY | FLAG_DODGE | FLAG_STAGGER | FLAG_SHIELD_BREAK)) != 0 ? 0.072f : 0.078f);
            p.vz = (float) ((Math.random() - 0.5) * 0.045);
            p.startMs = System.currentTimeMillis();
            p.lifeMs = (msg.flags & (FLAG_CRIT | FLAG_STAGGER | FLAG_SHIELD_BREAK)) != 0 ? 1150L : 880L;
            p.flags = msg.flags;
            p.text = formatText(msg.amount, msg.flags);
            p.color = colorFor(msg.element, msg.flags);
            p.scale = scaleFor(msg.flags);
            POPS.add(p);
        }

        private static String formatText(float amount, int flags) {
            if ((flags & FLAG_SHIELD_BREAK) != 0) return "\u2726 SHIELD BREAK!";
            if ((flags & FLAG_STAGGER) != 0) return "\u2726 STAGGER!";
            if ((flags & FLAG_PARRY) != 0) return "\u2726 PARRY!";
            if ((flags & FLAG_DODGE) != 0) return "\u2726 DODGE!";
            String num = amount >= 10.0f ? String.valueOf(Math.round(amount)) : String.format(Locale.ROOT, "%.1f", amount);
            if ((flags & FLAG_HEAL) != 0) return "+" + num;
            if ((flags & FLAG_COUNTER) != 0) return "\u2726 " + num + " RIPOSTE!";
            if ((flags & FLAG_CRIT) != 0) return "\u2726 " + num + "!";
            if ((flags & FLAG_PLAYER_HIT) != 0) return "-" + num;
            return num;
        }

        private static float scaleFor(int flags) {
            if ((flags & (FLAG_SHIELD_BREAK | FLAG_STAGGER)) != 0) return 0.036f;
            if ((flags & (FLAG_CRIT | FLAG_COUNTER)) != 0) return 0.035f;
            if ((flags & (FLAG_PARRY | FLAG_DODGE)) != 0) return 0.031f;
            if ((flags & FLAG_HEAL) != 0) return 0.022f;
            if ((flags & FLAG_PLAYER_HIT) != 0) return 0.023f;
            return 0.025f;
        }

        private static int colorFor(int el, int flags) {
            if ((flags & FLAG_SHIELD_BREAK) != 0) return 0xD88CFF;
            if ((flags & FLAG_STAGGER) != 0) return 0xFFD95A;
            if ((flags & FLAG_PARRY) != 0) return 0xFFE678;
            if ((flags & FLAG_DODGE) != 0) return 0x76F2FF;
            if ((flags & FLAG_HEAL) != 0) return 0x62F084;
            if ((flags & FLAG_COUNTER) != 0) return 0xFFB838;
            if ((flags & FLAG_CRIT) != 0) return 0xFFD44A;
            if ((flags & FLAG_PLAYER_HIT) != 0) return 0xF05858;
            switch (Fx.primary(el)) {
                case Fx.FIRE: return 0xFF7B38;
                case Fx.ICE: return 0x7CE6FF;
                case Fx.LIGHTNING_E: return 0xFFEE66;
                case Fx.POISON: return 0x72E85A;
                case Fx.NECRO: return 0x8CE09C;
                case Fx.ARCANE: return 0xC68BFF;
                case Fx.SHADOW: return 0x9C68E8;
                case Fx.HOLY: return 0xFFF2A6;
                case Fx.BLOOD: return 0xE84452;
                case Fx.WIND: return 0xA8F5E0;
                case Fx.EARTH: return 0xD8A866;
                case Fx.HEALING: return 0x62F084;
                default: return 0xF4EFE6;
            }
        }

        @SubscribeEvent
        public void onWorldUnload(WorldEvent.Unload e) {
            if (e.getWorld().isRemote) {
                POPS.clear();
            }
        }

        @SubscribeEvent
        public void onRenderWorld(RenderWorldLastEvent e) {
            if (POPS.isEmpty()) {
                return;
            }
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.world == null || mc.player == null || mc.gameSettings.hideGUI) {
                return;
            }
            RenderManager rm = mc.getRenderManager();
            FontRenderer fr = mc.fontRenderer;
            long now = System.currentTimeMillis();
            float yaw = rm.playerViewY;
            float pitch = rm.playerViewX;
            boolean thirdFront = mc.gameSettings.thirdPersonView == 2;

            GlStateManager.pushMatrix();
            GlStateManager.disableLighting();
            GlStateManager.depthMask(false);
            GlStateManager.disableDepth();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);

            Iterator<Pop> it = POPS.iterator();
            while (it.hasNext()) {
                Pop p = it.next();
                long age = now - p.startMs;
                if (age >= p.lifeMs) {
                    it.remove();
                    continue;
                }
                float t = (float) age / (float) p.lifeMs;
                float sec = (float) age / 50.0f; // ticks elapsed (~20/s)
                boolean callout = (p.flags & (FLAG_PARRY | FLAG_DODGE | FLAG_STAGGER | FLAG_SHIELD_BREAK)) != 0;
                float grav = callout ? 0.0022f : 0.0048f;
                double px = p.x + p.vx * sec;
                double py = p.y + p.vy * sec - 0.5f * grav * sec * sec;
                double pz = p.z + p.vz * sec;

                double rx = px - rm.viewerPosX;
                double ry = py - rm.viewerPosY;
                double rz = pz - rm.viewerPosZ;
                double distSq = rx * rx + ry * ry + rz * rz;
                if (distSq > 900.0) {
                    continue;
                }

                float alpha = t < 0.65f ? 1.0f : Math.max(0.05f, 1.0f - (t - 0.65f) / 0.35f);
                float popBounce = t < 0.14f ? (1.42f - 0.42f * (t / 0.14f)) : 1.0f;
                float distScale = 1.0f + (float) Math.sqrt(distSq) * 0.032f;
                float sc = p.scale * popBounce * Math.min(2.1f, distScale);

                int aByte = Math.max(8, Math.min(255, (int) (alpha * 255.0f)));
                int col = (aByte << 24) | (p.color & 0xFFFFFF);
                int sh = (Math.max(8, (int) (alpha * 210.0f)) << 24) | 0x140E08;

                GlStateManager.pushMatrix();
                GlStateManager.translate(rx, ry, rz);
                GlStateManager.rotate(-yaw, 0.0f, 1.0f, 0.0f);
                GlStateManager.rotate((thirdFront ? -1.0f : 1.0f) * pitch, 1.0f, 0.0f, 0.0f);
                GlStateManager.scale(-sc, -sc, sc);
                int tw = fr.getStringWidth(p.text);
                int hx = -tw / 2;
                // Subtle dark outline shadow for sharp legibility against bright VFX
                fr.drawString(p.text, hx + 1, 1, sh, false);
                fr.drawString(p.text, hx - 1, 0, sh, false);
                fr.drawString(p.text, hx, 0, col, false);
                GlStateManager.popMatrix();
            }

            GlStateManager.enableDepth();
            GlStateManager.depthMask(true);
            GlStateManager.enableLighting();
            GlStateManager.disableBlend();
            GlStateManager.color(1.0f, 1.0f, 1.0f, 1.0f);
            GlStateManager.popMatrix();
        }

        private static final class Pop {
            float x, y, z;
            float vx, vy, vz;
            long startMs, lifeMs;
            int flags;
            int color;
            float scale;
            String text;
        }
    }
}
