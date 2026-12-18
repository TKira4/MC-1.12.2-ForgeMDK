package com.imba.undyingarcana;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Client input for weapon archetypes: long reach, caster bolts, talent key, bow handling. */
@SideOnly(Side.CLIENT)
public class WeaponClient {
    static KeyBinding talentKey;
    private static float prevStrength = 1.0f;
    private static int castLocalUntil;

    public static void registerKey() {
        talentKey = new KeyBinding("key.undyingarcana.weapon_talents", KeyConflictContext.IN_GAME, 36, "key.categories.undyingarcana");
        ClientRegistry.registerKeyBinding(talentKey);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.player;
        if (e.phase != TickEvent.Phase.END || p == null) {
            return;
        }
        prevStrength = p.getCooledAttackStrength(0.0f);
        // an engraved blade sheds a few sparks of its element
        if (mc.currentScreen == null && p.ticksExisted % 5 == 0 && !p.isInvisible()) {
            net.minecraft.nbt.NBTTagCompound eng = Engrave.data(p.getHeldItemMainhand());
            if (eng != null) {
                int el = Math.max(0, Math.min(7, p.ticksExisted / 5 % 2 == 0 || eng.getInteger("el2") < 0 ? eng.getInteger("el") : eng.getInteger("el2")));
                int rgb = Magic.ELEMENT_RGB[el];
                net.minecraft.util.math.Vec3d look = p.getLookVec();
                double yaw = Math.toRadians(p.rotationYaw);
                double x = p.posX + look.x * 0.5 - Math.cos(yaw) * 0.4;
                double z = p.posZ + look.z * 0.5 - Math.sin(yaw) * 0.4;
                double y = p.posY + 0.9 + p.getRNG().nextDouble() * 0.6;
                p.world.spawnParticle(net.minecraft.util.EnumParticleTypes.REDSTONE, x, y, z, Math.max(0.01, (rgb >> 16 & 255) / 255.0), (rgb >> 8 & 255) / 255.0, (rgb & 255) / 255.0);
            }
        }
        if (talentKey != null && talentKey.isPressed() && mc.currentScreen == null) {
            if (WeaponLevel.levelable(p.getHeldItemMainhand())) {
                mc.displayGuiScreen(new GuiWeaponTalent());
            } else {
                p.sendStatusMessage(new net.minecraft.util.text.TextComponentString("§7Hold a weapon to see its talents."), true);
            }
        }
    }

    private static int arch(EntityPlayerSP p) {
        return WeaponKit.archOf(p);
    }

    /** Left click on air: casters fire a bolt, reach weapons look for a target past 3 blocks. */
    @SubscribeEvent
    public void onLeftEmpty(PlayerInteractEvent.LeftClickEmpty e) {
        EntityPlayerSP p = Minecraft.getMinecraft().player;
        if (e.getEntityPlayer() != p) {
            return;
        }
        int a = arch(p);
        if (Forms.form(p) == Forms.BLAZE) {
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(35, 2, ""));
            return;
        }
        if (a == WeaponKit.CASTER) {
            cast(p);
            return;
        }
        double extra = WeaponActions.reach(p);
        if (extra <= 0.0 || prevStrength < 0.7f) {
            return;
        }
        Entity t = pick(p, 3.0 + extra);
        if (t != null) {
            SkillNet.NET.sendToServer(new SkillNet.MsgAct(28, 0, String.valueOf(t.getEntityId())));
        }
    }

    @SubscribeEvent
    public void onLeftBlock(PlayerInteractEvent.LeftClickBlock e) {
        EntityPlayerSP p = Minecraft.getMinecraft().player;
        if (e.getEntityPlayer() == p && e.getWorld().isRemote && arch(p) == WeaponKit.CASTER) {
            cast(p);
        }
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        EntityPlayerSP p = Minecraft.getMinecraft().player;
        if (e.getEntityPlayer() == p && p.world.isRemote && arch(p) == WeaponKit.CASTER) {
            cast(p);
        }
    }

    private static void cast(EntityPlayerSP p) {
        SkillNet.NET.sendToServer(new SkillNet.MsgAct(26, 0, ""));
        if (p.ticksExisted >= castLocalUntil) {
            castLocalUntil = p.ticksExisted + 6;
            WeaponAnim.local(WeaponKit.pose(WeaponKit.CASTER, WeaponKit.P_CAST), 10);
        }
    }

    /** Nearest living entity under the crosshair within {@code range}, not behind a block. */
    static Entity pick(EntityPlayerSP p, double range) {
        Vec3d eye = p.getPositionEyes(1.0f);
        Vec3d look = p.getLook(1.0f);
        Vec3d end = eye.addVector(look.x * range, look.y * range, look.z * range);
        RayTraceResult block = p.world.rayTraceBlocks(eye, end, false, true, false);
        double max = block == null ? range : block.hitVec.distanceTo(eye);
        AxisAlignedBB box = p.getEntityBoundingBox().expand(look.x * range, look.y * range, look.z * range).grow(1.0);
        List<Entity> list = p.world.getEntitiesInAABBexcluding(p, box, x -> x instanceof EntityLivingBase && x.canBeCollidedWith() && !x.isDead);
        Entity best = null;
        double bestD = max;
        for (Entity x : list) {
            AxisAlignedBB bb = x.getEntityBoundingBox().grow(x.getCollisionBorderSize() + 0.1);
            RayTraceResult hit = bb.calculateIntercept(eye, end);
            if (hit == null) {
                continue;
            }
            double d = eye.distanceTo(hit.hitVec);
            if (d < bestD && !x.isRidingOrBeingRiddenBy(p)) {
                bestD = d;
                best = x;
            }
        }
        return best;
    }

    private static int bowKind(ItemStack s) {
        return s.getItem() instanceof Armory.Bow ? ((Armory.Bow) s.getItem()).kind() : -1;
    }

    @SubscribeEvent
    public void onTooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent e) {
        ItemStack st = e.getItemStack();
        if (st.getItem() instanceof Armory.Bow && ((Armory.Bow) st.getItem()).loader()) {
            boolean rep = ((Armory.Bow) st.getItem()).kind() == 29;
            int loaded = WeaponActions.loaded(st);
            int max = WeaponActions.loadCount(st, rep);
            if (loaded > 0) {
                e.getToolTip().add("\u00a7aLoaded: \u00a7f" + loaded + "/" + max + " \u00a77(Right-click to fire)");
            } else {
                e.getToolTip().add("\u00a77Unloaded \u00a78(Hold right-click to load)");
            }
        }
        WeaponLevel.tooltip(st, e.getToolTip());
    }

    /** Shortbows can be drawn while moving at near full speed; charged crossbows don't slow down if RMB is still held. */
    @SubscribeEvent
    public void onInput(InputUpdateEvent e) {
        EntityPlayerSP p = Minecraft.getMinecraft().player;
        if (p == null || !p.isHandActive() || p.isRiding()) {
            return;
        }
        ItemStack active = p.getActiveItemStack();
        int k = bowKind(active);
        if (k == 26) {
            e.getMovementInput().moveStrafe *= 3.5f;
            e.getMovementInput().moveForward *= 3.5f;
        } else if ((k == 28 || k == 29) && WeaponActions.loaded(active) > 0) {
            e.getMovementInput().moveStrafe *= 5.0f;
            e.getMovementInput().moveForward *= 5.0f;
        }
    }

    /** Longbows zoom in further once fully drawn. */
    @SubscribeEvent
    public void onFov(FOVUpdateEvent e) {
        EntityPlayerSP p = Minecraft.getMinecraft().player;
        if (p == null || !p.isHandActive()) {
            return;
        }
        ItemStack s = p.getActiveItemStack();
        if (bowKind(s) != 27) {
            return;
        }
        float pull = ((Armory.Bow) s.getItem()).drawFactor(s) * (s.getMaxItemUseDuration() - p.getItemInUseCount()) / 20.0f;
        if (pull >= 1.0f) {
            e.setNewfov(e.getNewfov() * 0.72f);
        }
    }
}
