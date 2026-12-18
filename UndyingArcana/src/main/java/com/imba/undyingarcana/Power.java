/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Builds;
import com.imba.undyingarcana.Catalyst;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.CombatActive;
import com.imba.undyingarcana.DamageMeter;
import com.imba.undyingarcana.Econ;
import com.imba.undyingarcana.Food;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.MeleeCombat;
import com.imba.undyingarcana.Pierce;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.SpellConstructs;
import com.imba.undyingarcana.Stats;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Power {
    public static final int AWAKEN_LEVEL = 60;
    public static final int AWAKEN_TICKS = 240;
    public static final int AWAKEN_CD = 3600;
    public static final String[] AWAKENING = new String[]{"Titan", "Ascension", "Rampage", "Blade Storm", "Phantom", "Bastion", "Fortune", "Primal Rage"};
    private static final UUID KB_ID = UUID.fromString("f5a7b9c1-4d6e-4f80-b1a2-3c4d5e6f7081");
    private static final Map<UUID, float[]> AWAKE = new HashMap<UUID, float[]>();
    private static final Map<UUID, Long> AWAKE_UNTIL = new HashMap<UUID, Long>();
    private static final Map<UUID, Integer> SENT = new HashMap<UUID, Integer>();
    public static Item MANA_POTION;

    private Power() {
    }

    public static int maxMana(EntityPlayer p) {
        int mag = Math.max(0, Stats.stats(p)[1]);
        boolean sage = Relics.has(p, 1);
        boolean archon = Gear.hasArchonSet(p);
        float base = 100.0f + 8.0f * (float)mag + (float)(mag * mag) / 14.0f + (float)Gear.bonusMana(p) + (float)Catalyst.extraMana(p) + (float)MythicItems.bonusManaFromHearts(p) + (sage ? 120.0f : 0.0f) + (archon ? 300.0f : 0.0f);
        base += RelicFx.sum(p, RelicFx.MAX_MANA, null);
        float mult = (sage ? 1.15f : 1.0f) * (archon ? 1.25f : 1.0f) * RelicFx.mult(p, RelicFx.MAX_MANA_PCT);
        return Math.max(60, Math.round(base * mult));
    }

    /** Mana regained per second; x1.5 when not hurt for 5 s. */
    public static float manaRegen(EntityPlayer p, boolean untouched) {
        int mag = Stats.stats(p)[1];
        int maxM = Power.maxMana(p);
        float regen = (3.0f + 0.12f * (float)mag + 0.018f * (float)maxM) * Food.manaMul(p) * (Relics.has(p, 1) ? 1.35f : 1.0f) * Catalyst.regenMult(p) * (Econ.blessed(p.world, 2) ? 1.2f : 1.0f) * RelicFx.mult(p, RelicFx.MANA_REGEN);
        return untouched ? regen * 1.5f : regen;
    }

    public static float manaEffMult(EntityPlayer p) {
        int mag = Math.max(0, Stats.stats(p)[1]);
        return 1.0f - Math.min(0.35f, 0.002f * (float)mag);
    }

    public static float mana(EntityPlayer p) {
        NBTTagCompound d = p.getEntityData();
        return d.hasKey("ua_mana") ? d.getFloat("ua_mana") : (float)Power.maxMana(p);
    }

    public static void setMana(EntityPlayer p, float v) {
        p.getEntityData().setFloat("ua_mana", Math.max(0.0f, Math.min((float)Power.maxMana(p), v)));
    }

    public static void addMana(EntityPlayer p, float delta) {
        Power.setMana(p, Power.mana(p) + delta);
    }

    public static int cost(EntityPlayer p, int base) {
        float s = Power.strength(p, 1);
        float staffMul = MythicItems.holdingVoidStaff(p) ? 0.80f : 1.0f;
        return Math.max(1, Math.round((float)base * Power.manaEffMult(p) * staffMul * (1.0f - 0.5f * s)));
    }

    public static boolean spend(EntityPlayer p, int base) {
        return Power.spendOrOvercast(p, base, false) > 0;
    }

    public static int spendOrOvercast(EntityPlayer p, int base, boolean allowOvercast) {
        if (p.capabilities.isCreativeMode) {
            return 1;
        }
        int c = Power.cost(p, base);
        float m = Power.mana(p);
        if (m >= (float)c) {
            Power.setMana(p, m - (float)c);
            return 1;
        }
        int maxM = Power.maxMana(p);
        if (allowOvercast && maxM > 0 && m >= 0.5f * (float)maxM) {
            float deficit = (float)c - m;
            float hpCost = Math.max(0.5f, deficit / 25.0f);
            if (p.getHealth() - hpCost >= 2.0f) {
                Power.setMana(p, 0.0f);
                p.setHealth(p.getHealth() - hpCost);
                p.getEntityData().setLong("ua_lasthurt", p.world.getTotalWorldTime());
                Fx.at(p.world, 20, 9, p.posX, p.posY + 1.0, p.posZ, 1.2);
                Fx.sound(p, "minecraft:entity.illusion_illager.cast_spell", 0.9f, 0.7f);
                p.sendStatusMessage(new TextComponentString("\u00a74\u2726 BLOOD OVERCAST! \u00a7c-" + String.format("%.1f", Float.valueOf(hpCost)) + " HP \u00a77(" + c + " MP)"), true);
                return 2;
            }
            p.sendStatusMessage(new TextComponentString("\u00a7cToo low HP for Blood Overcast \u00a77(needs " + String.format("%.1f", Float.valueOf(hpCost + 2.0f)) + " HP for " + c + " MP)"), true);
            return 0;
        }
        p.sendStatusMessage(new TextComponentString("\u00a79Not enough mana \u00a77(" + (int)m + "/" + c + ")"), true);
        return 0;
    }

    public static int wandCost(int slot, int tier) {
        return slot == 0 ? 12 : (slot == 2 ? 45 : 16 + 6 * Math.max(1, tier));
    }

    public static int maxFocus(EntityPlayer p) {
        int[] s = Stats.stats(p);
        return Math.round((100 + (s[0] + s[2] + s[3] + s[4] + s[7]) / 2 + Food.staminaBonus(p)) * Food.staminaMaxMul(p));
    }

    public static float focus(EntityPlayer p) {
        NBTTagCompound d = p.getEntityData();
        return d.hasKey("ua_focus") ? d.getFloat("ua_focus") : (float)Power.maxFocus(p);
    }

    public static void setFocus(EntityPlayer p, float v) {
        p.getEntityData().setFloat("ua_focus", Math.max(0.0f, Math.min((float)Power.maxFocus(p), v)));
    }

    public static void addFocus(EntityPlayer p, float delta) {
        Power.setFocus(p, Power.focus(p) + delta);
    }

    public static void markStaminaSpent(EntityPlayer p) {
        p.getEntityData().setLong("ua_stam_spent", p.world.getTotalWorldTime());
    }

    static float focusRegenMult(EntityPlayer p) {
        return Relics.set(p, 2) >= 2 ? 1.5f : 1.0f;
    }

    public static int focusCost(EntityPlayer p, int base) {
        return Math.round((float)base * (1.0f - 0.5f * Power.strength(p, 3)) * (Relics.has(p, 16) ? 0.85f : 1.0f));
    }

    public static boolean hasFocus(EntityPlayer p, int base) {
        if (p.capabilities.isCreativeMode) {
            return true;
        }
        int c = Power.focusCost(p, base);
        if (Power.focus(p) < (float)c) {
            p.sendStatusMessage(new TextComponentString("\u00a76Not enough stamina \u00a77(" + (int)Power.focus(p) + "/" + c + ")"), true);
            return false;
        }
        return true;
    }

    public static boolean spendFocus(EntityPlayer p, int base) {
        if (!Power.hasFocus(p, base)) {
            return false;
        }
        if (!p.capabilities.isCreativeMode) {
            Power.setFocus(p, Power.focus(p) - (float)Power.focusCost(p, base));
            Power.markStaminaSpent(p);
        }
        return true;
    }

    public static boolean spendStamina(EntityPlayer p, float amount, boolean silent) {
        if (p.capabilities.isCreativeMode) {
            return true;
        }
        if (Power.focus(p) < amount) {
            if (!silent) {
                p.sendStatusMessage(new TextComponentString("\u00a76Not enough stamina \u00a77(" + (int)Power.focus(p) + "/" + (int)Math.ceil(amount) + ")"), true);
            }
            return false;
        }
        Power.setFocus(p, Power.focus(p) - amount);
        Power.markStaminaSpent(p);
        return true;
    }

    public static float strength(EntityPlayer p, int stat) {
        float[] a = AWAKE.get(p.getUniqueID());
        Long until = AWAKE_UNTIL.get(p.getUniqueID());
        if (a == null || until == null || p.world.getTotalWorldTime() >= until) {
            return 0.0f;
        }
        return a[stat];
    }

    public static boolean awake(EntityPlayer p) {
        Long until = AWAKE_UNTIL.get(p.getUniqueID());
        return until != null && AWAKE.containsKey(p.getUniqueID()) && p.world.getTotalWorldTime() < until;
    }

    public static float[] plan(EntityPlayer p) {
        float[] out = new float[Builds.COUNT];
        int b = Stats.build(p);
        int[] s = Stats.stats(p);
        if (Builds.isPure(b)) {
            for (int st = 0; st < Builds.COUNT; ++st) {
                if (Builds.PURE[st] != b) continue;
                out[st] = 1.0f;
            }
        } else if (b == 29) {
            int a = -1;
            int c = -1;
            for (int st = 0; st < Builds.COUNT; ++st) {
                if (a < 0 || s[st] > s[a]) {
                    c = a;
                    a = st;
                    continue;
                }
                if (c >= 0 && s[st] <= s[c]) continue;
                c = st;
            }
            out[a] = 0.5f;
            out[c] = 0.5f;
        } else if (Builds.isHybrid(b)) {
            int[] pr = Builds.pair(b);
            out[pr[0]] = 0.7f;
            out[pr[1]] = 0.7f;
        }
        if (Relics.has(p, 31)) {
            int st = 0;
            while (st < Builds.COUNT) {
                int n = st++;
                out[n] = out[n] * 1.2f;
            }
        }
        return out;
    }

    private static NBTTagCompound pdata(EntityPlayer p) {
        return Stats.data(p);
    }

    public static long cooldownLeft(EntityPlayer p) {
        return Math.max(0L, Power.pdata(p).getLong("awk") - p.world.getTotalWorldTime());
    }

    public static void awaken(EntityPlayerMP p) {
        if (!Stats.on(p.world) || p.isDead || p.isSpectator()) {
            return;
        }
        if (Stats.level(p) < 60) {
            p.sendStatusMessage(new TextComponentString("\u00a77Awakening unlocks at level 60."), true);
            return;
        }
        float[] plan = Power.plan(p);
        boolean any = false;
        for (float v : plan) {
            any |= v > 0.0f;
        }
        if (!any) {
            p.sendStatusMessage(new TextComponentString("\u00a77You need a build to awaken (K)."), true);
            return;
        }
        long now = p.world.getTotalWorldTime();
        if (Power.awake(p)) {
            return;
        }
        long left = Power.cooldownLeft(p);
        if (left > 0L && !p.capabilities.isCreativeMode) {
            p.sendStatusMessage(new TextComponentString("\u00a77Awakening ready in " + (left / 20L + 1L) + "s"), true);
            return;
        }
        int dur = 240 + (Relics.has(p, 5) ? 60 : 0);
        float[] a = new float[Builds.COUNT];
        System.arraycopy(plan, 0, a, 0, Builds.COUNT);
        AWAKE.put(p.getUniqueID(), a);
        AWAKE_UNTIL.put(p.getUniqueID(), now + (long)dur);
        Power.pdata(p).setLong("awk", now + (long)Math.round(3600.0f * (Relics.has(p, 39) ? 0.8f : 1.0f)));
        StringBuilder name = new StringBuilder();
        for (int st = 0; st < Builds.COUNT; ++st) {
            if (!(plan[st] > 0.0f)) continue;
            name.append(name.length() > 0 ? " + " : "").append(Builds.STAT_COLOR[st]).append(AWAKENING[st]);
        }
        p.world.getMinecraftServer().getPlayerList().sendMessage(new TextComponentString("\u00a76\u2726 " + p.getName() + " awakens: " + name + "\u00a76!"));
        Fx.at(p.world, Fx.v(6, 3), 12, p.posX, p.posY, p.posZ, 2.0);
        Fx.at(p.world, Fx.v(3, 4), 8, p.posX, p.posY + 1.0, p.posZ, 2.0);
        Fx.shake(p.world, p.posX, p.posY, p.posZ, 16.0, 0.6f, 10);
        Fx.sound(p, "minecraft:entity.wither.spawn", 0.5f, 1.6f);
        float vit = plan[0];
        if (vit > 0.0f) {
            p.setAbsorptionAmount(p.getAbsorptionAmount() + 16.0f * vit);
            p.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, dur, vit >= 1.0f ? 1 : 0));
        }
        if (plan[7] > 0.0f) {
            Forms.primalRage(p, plan[7]);
        }
        if (plan[2] > 0.0f) {
            p.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, dur, 0));
        }
        if (plan[4] > 0.0f) {
            p.addPotionEffect(new PotionEffect(MobEffects.SPEED, dur, plan[4] >= 1.0f ? 1 : 0));
        }
        if (plan[3] > 0.0f) {
            for (int slot = 0; slot < 3; ++slot) {
                SkillServer.reduceCooldown(p, slot, Math.round(6000.0f * plan[3]));
            }
        }
        if (plan[1] > 0.0f) {
            Power.setMana(p, Power.maxMana(p));
        }
        Power.sync(p, true);
    }

    public static double cooldownMult(EntityPlayer p) {
        return 1.0 - 0.5 * (double)Math.max(Math.max(Power.strength(p, 1), Power.strength(p, 3)), Forms.form(p) >= 0 ? Power.strength(p, 7) : 0.0f);
    }

    public static float dodge(EntityPlayer p) {
        return 0.4f * Power.strength(p, 4);
    }

    public static float crit(EntityPlayer p) {
        return Power.strength(p, 6);
    }

    public static float coinMult(EntityPlayer p) {
        return (1.0f + Power.strength(p, 6)) * (Relics.has(p, 38) ? 1.1f : 1.0f);
    }

    public static void onSkill(SkillCtx c) {
        float s = Power.strength(c.p, 1);
        if (s > 0.0f && c.in != null && c.in.isWand()) {
            c.dmgMult *= 1.0f + 0.3f * s;
        }
        if (c.in != null && !c.in.isWand() && !c.magic && Relics.set(c.p, 2) >= 3) {
            c.dmgMult *= 1.1f;
        }
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        EntityPlayer p;
        float str;
        Entity src;
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote || !Stats.on(t.world)) {
            return;
        }
        DamageSource s = e.getSource();
        if (t instanceof EntityPlayer) {
            EntityPlayer p2 = (EntityPlayer)t;
            p2.getEntityData().setLong("ua_lasthurt", p2.world.getTotalWorldTime());
            float def = Power.strength(p2, 5);
            if (def > 0.0f) {
                e.setAmount(e.getAmount() * (1.0f - 0.5f * def));
                Entity src2 = s.getTrueSource();
                if (src2 instanceof EntityLivingBase && s.getImmediateSource() == src2 && src2 != p2) {
                    ((EntityLivingBase)src2).attackEntityFrom(DamageSource.causeThornsDamage((Entity)p2), e.getAmount() * 0.3f * def);
                }
            }
        }
        // plain hits no longer refund stamina: swings cost it now (Exertion)
        src = s.getTrueSource();
        if (src instanceof EntityPlayer && src != t && s.getImmediateSource() == src && (str = Power.strength(p = (EntityPlayer)src, 2)) > 0.0f && !Pierce.isMagic(s)) {
            e.setAmount(e.getAmount() * (1.0f + 0.4f * str));
            if (p.getRNG().nextFloat() < 0.5f) {
                for (EntityLivingBase o : t.world.getEntitiesWithinAABB(EntityLivingBase.class, t.getEntityBoundingBox().grow(3.0), x -> x != t && SkillShapes.isTarget(x))) {
                    o.knockBack(p, 0.8f * str, p.posX - o.posX, p.posZ - o.posZ);
                }
                Fx.at(t.world, 2, 5, t.posX, t.posY + 0.2, t.posZ, 1.2);
            }
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || !(p instanceof EntityPlayerMP)) {
            return;
        }
        if (!Stats.on(p.world)) {
            if (p.ticksExisted % 40 == 7) {
                Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE), KB_ID, "UA titan", 0.0, 0);
                Power.sync((EntityPlayerMP)p, false);
            }
            return;
        }
        long now = p.world.getTotalWorldTime();
        if (p.ticksExisted % 4 == 1) {
            Exertion.pulse((EntityPlayerMP)p);
            NBTTagCompound pd = p.getEntityData();
            double mx = p.posX - pd.getDouble("ua_lx"), mz = p.posZ - pd.getDouble("ua_lz");
            boolean still = mx * mx + mz * mz < 0.01;
            pd.setDouble("ua_lx", p.posX);
            pd.setDouble("ua_lz", p.posZ);
            long since = now - pd.getLong("ua_stam_spent");
            float sRate = 2.4f * Power.focusRegenMult(p) * (Econ.blessed(p.world, 2) ? 1.2f : 1.0f) * Food.staminaRegenMul(p) * RelicFx.mult(p, RelicFx.STAM_REGEN);
            if (CombatActive.isGuarding(p)) {
                sRate *= 0.35f;
            } else if (p.isSprinting()) {
                // running keeps you from catching your breath
                sRate = 0.0f;
            } else if (since <= 20L) {
                sRate *= 0.3f;
            } else if (still && since > 30L) {
                sRate *= 1.5f;
            }
            if (Power.focus(p) < (float)Power.maxFocus(p)) {
                Power.setFocus(p, Power.focus(p) + sRate);
            }
        }
        if (p.ticksExisted % 20 == 7) {
            Power.setMana(p, Power.mana(p) + Power.manaRegen(p, now - p.getEntityData().getLong("ua_lasthurt") > 100L));
            boolean on = Power.awake(p);
            Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE), KB_ID, "UA titan", on ? (double)Power.strength(p, 0) : 0.0, 0);
            if (on) {
                Fx.on(p, 19, Power.auraElement(p), 1.0, 0.0, 22);
                float agi = Power.strength(p, 4);
                float def = Power.strength(p, 5);
                if (agi > 0.0f || def > 0.0f) {
                    for (EntityLiving m : p.world.getEntitiesWithinAABB(EntityLiving.class, p.getEntityBoundingBox().grow(12.0), x -> x instanceof IMob && x.isEntityAlive())) {
                        if (def > 0.0f && p.getRNG().nextFloat() < def) {
                            m.setAttackTarget(p);
                            continue;
                        }
                        if (!(agi > 0.0f) || m.getAttackTarget() != p || !(p.getRNG().nextFloat() < agi * 0.6f)) continue;
                        m.setAttackTarget(null);
                    }
                }
            }
        }
        if (p.ticksExisted % 5 == 0) {
            Power.sync((EntityPlayerMP)p, false);
        }
    }

    private static int auraElement(EntityPlayer p) {
        int[] el = new int[]{7, 8, 1, 0, 11, 5, 12, 13};
        int best = 0;
        for (int st = 1; st < Builds.COUNT; ++st) {
            if (!(Power.strength(p, st) > Power.strength(p, best))) continue;
            best = st;
        }
        return el[best];
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!e.player.world.isRemote) {
            Power.setMana(e.player, Power.maxMana(e.player));
            Power.setFocus(e.player, Power.maxFocus(e.player));
            AWAKE.remove(e.player.getUniqueID());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        AWAKE.remove(e.player.getUniqueID());
        AWAKE_UNTIL.remove(e.player.getUniqueID());
        SENT.remove(e.player.getUniqueID());
        Magic.forget(e.player.getUniqueID());
    }

    public static void sync(EntityPlayerMP p, boolean force) {
        SkillNet.MsgPower m = new SkillNet.MsgPower();
        m.on = Stats.on(p.world);
        m.mana = (int)Power.mana(p);
        m.manaMax = Power.maxMana(p);
        m.stamina = (int)Power.focus(p);
        m.staminaMax = Power.maxFocus(p);
        CombatActive.fill(p, m);
        if (Exertion.winded(p)) {
            m.combatFlags = (byte)(m.combatFlags | 8);
        }
        Long until = AWAKE_UNTIL.get(p.getUniqueID());
        m.awakeLeft = Power.awake(p) && until != null ? (int)Math.max(0L, until - p.world.getTotalWorldTime()) : 0;
        m.awakeCd = (int)Math.min(32767L, Power.cooldownLeft(p));
        m.canAwaken = Stats.level(p) >= 60;
        float[] plan = Power.plan(p);
        for (int st = 0; st < Builds.COUNT; ++st) {
            m.plan[st] = (byte)Math.round(plan[st] * 100.0f);
        }
        int[] grim = Magic.hud(p, m);
        m.meleeCombo = (byte)MeleeCombat.combo(p);
        m.stance = (byte)MeleeCombat.stance(p);
        m.domainEl = (byte)SpellConstructs.domainFor(p);
        m.dom = SpellDomains.hud(p);
        m.form = Forms.hud(p);
        m.coins = Coins.balance(p);
        m.relicMask = Relics.openMask(p);
        m.ringTicks = Relics.ringTicks(p);
        m.variety = SpellHit.percent(p);
        m.adapt = Adaptation.state(p);
        for (int i = 0; i < 2; ++i) {
            m.relicCd[i] = (int)Relics.activeLeft(p, i);
            m.relicTotal[i] = Relics.activeTotal(p, i);
        }
        int hash = Objects.hash(m.on, m.mana, m.manaMax, m.stamina, m.staminaMax, m.combatFlags, m.parryCd, m.dodgeCd, m.meleeCombo, m.stance, m.domainEl, m.dom, m.form, m.awakeLeft / 20, m.awakeCd / 20, m.canAwaken, Arrays.hashCode(m.plan), Arrays.hashCode(grim), m.grimoire, Arrays.hashCode(m.spellCd), m.relicMask, m.ringTicks, m.variety, m.adapt, m.coins, m.relicCd[0] / 20, m.relicCd[1] / 20);
        Integer last = SENT.get(p.getUniqueID());
        if (force || last == null || last != hash) {
            SENT.put(p.getUniqueID(), hash);
            Magic.hudStrings(m, grim);
            SkillNet.NET.sendTo(m, p);
        }
    }

    public static class ItemManaPotion
    extends Item {
        public int getMaxItemUseDuration(ItemStack s) {
            return 24;
        }

        public EnumAction getItemUseAction(ItemStack s) {
            return EnumAction.DRINK;
        }

        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            p.setActiveHand(hand);
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, p.getHeldItem(hand));
        }

        public ItemStack onItemUseFinish(ItemStack s, World w, EntityLivingBase e) {
            if (!w.isRemote && e instanceof EntityPlayerMP) {
                EntityPlayerMP p = (EntityPlayerMP)e;
                float restore = 60.0f + 0.35f * (float)Power.maxMana(p);
                Power.setMana(p, Power.mana(p) + restore);
                Fx.at(w, 18, 8, p.posX, p.posY + 1.0, p.posZ, 0.8);
                Power.sync(p, true);
                if (!p.capabilities.isCreativeMode) {
                    s.shrink(1);
                    ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                    if (!p.inventory.addItemStackToInventory(bottle)) {
                        p.dropItem(bottle, false);
                    }
                }
            }
            return s;
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            tip.add("\u00a79Restores 60 + 35% of max mana.");
        }
    }
}

