package com.imba.undyingarcana;

import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Everyday stamina: sprinting, jumping and melee swings cost stamina. Running dry leaves you winded
 * (no sprint, lower jumps, half-strength slower swings) until stamina is back to 30%.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class Exertion {
    /** Sprint cost per 4-tick pulse: 5 per second. */
    public static final float SPRINT = 1.0f;
    public static final float JUMP = 5.0f;
    public static final float RECOVER = 0.3f;
    static final String WINDED = "ua_winded";
    static final UUID SLOW_ID = UUID.fromString("5d1e7b2a-8c3f-4e6d-9a1b-2c3d4e5f6a7b");

    private Exertion() {
    }

    static boolean exempt(EntityPlayer p) {
        return p.capabilities.isCreativeMode || p.isSpectator() || !Stats.on(p.world);
    }

    public static boolean winded(EntityPlayer p) {
        return p.getEntityData().getBoolean(WINDED);
    }

    static void setWinded(EntityPlayer p, boolean on) {
        if (on) {
            p.getEntityData().setBoolean(WINDED, true);
        } else {
            p.getEntityData().removeTag(WINDED);
        }
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.ATTACK_SPEED), SLOW_ID, "UA winded", on ? -0.3 : 0.0, 2);
        if (on) {
            p.setSprinting(false);
        }
        if (p instanceof EntityPlayerMP) {
            Power.sync((EntityPlayerMP) p, true);
        }
    }

    /** Takes stamina for an everyday action; never blocks it, but emptying the bar leaves you winded. */
    public static void spend(EntityPlayer p, float amount) {
        if (amount <= 0.0f || p.world.isRemote || exempt(p)) {
            return;
        }
        float left = Power.focus(p) - amount;
        Power.setFocus(p, left);
        Power.markStaminaSpent(p);
        if (left <= 0.5f && !winded(p)) {
            setWinded(p, true);
            p.sendStatusMessage(new TextComponentString("§cOut of breath! §7Ease off until your stamina comes back."), true);
        }
    }

    /** Melee swing cost by weapon speed: fists and daggers 4, swords 6, axes and hammers 10. */
    public static int swingCost(double attackSpeed) {
        return (int) Math.max(4L, Math.min(10L, Math.round(10.0 / Math.max(0.1, attackSpeed))));
    }

    public static int swingCost(EntityPlayer p) {
        return swingCost(p.getEntityAttribute(SharedMonsterAttributes.ATTACK_SPEED).getAttributeValue() / (winded(p) ? 0.7 : 1.0));
    }

    /** Server, every 4 ticks from Power: sprint drain and recovery from being winded. */
    static void pulse(EntityPlayerMP p) {
        if (exempt(p)) {
            if (winded(p)) {
                setWinded(p, false);
            }
            return;
        }
        if (p.isSprinting()) {
            if (winded(p)) {
                p.setSprinting(false);
            } else {
                spend(p, SPRINT * Food.sprintCostMul(p) * RelicFx.mult(p, RelicFx.SPRINT_COST));
            }
        }
        if (winded(p) && Power.focus(p) >= RelicFx.recover(p) * Power.maxFocus(p)) {
            setWinded(p, false);
            p.sendStatusMessage(new TextComponentString("§aYou catch your breath."), true);
        }
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent e) {
        if (!(e.getEntityLiving() instanceof EntityPlayer)) {
            return;
        }
        EntityPlayer p = (EntityPlayer) e.getEntityLiving();
        if (p.world.isRemote) {
            // the client moves its own player: lower the jump there
            if (UndyingArcana.proxy.isWinded()) {
                p.motionY *= 0.75;
            }
            return;
        }
        if (winded(p)) {
            p.motionY *= 0.75;
        }
        spend(p, JUMP * Food.jumpCostMul(p) * RelicFx.mult(p, RelicFx.JUMP_COST));
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        Entity t = e.getTarget();
        if (p.world.isRemote || t == null || !t.canBeAttackedWithItem()) {
            return;
        }
        spend(p, swingCost(p));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        Entity src = e.getSource().getTrueSource();
        if (src instanceof EntityPlayer && src == e.getSource().getImmediateSource() && !src.world.isRemote && winded((EntityPlayer) src)) {
            e.setAmount(e.getAmount() * 0.5f);
        }
    }
}
