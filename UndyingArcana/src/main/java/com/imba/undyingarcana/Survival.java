/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Food;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.Stats;
import java.util.Arrays;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.PotionTypes;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Survival {
    public static final String RULE = "uaSurvival";
    public static final String TAG = "ua_sv";
    public static final float MAX = 20.0f;
    public static final float NEUTRAL = 12.5f;
    public static final float TMAX = 25.0f;
    public static final DamageSource THIRST = new DamageSource("ua_thirst").setDamageBypassesArmor().setDamageIsAbsolute();
    public static final DamageSource COLD = new DamageSource("ua_cold").setDamageBypassesArmor();
    public static final DamageSource HEAT = new DamageSource("ua_heat").setDamageBypassesArmor();
    public static final int CLEAN = 0;
    public static final int DIRTY = 1;
    public static final int SALTY = 2;

    private Survival() {
    }

    public static boolean on(World w) {
        GameRules r = w.getGameRules();
        return !r.hasRule(RULE) || r.getBoolean(RULE);
    }

    static NBTTagCompound data(EntityPlayer p) {
        NBTTagCompound d = p.getEntityData();
        if (!d.hasKey(TAG)) {
            NBTTagCompound t = new NBTTagCompound();
            t.setFloat("th", 20.0f);
            t.setFloat("hy", 5.0f);
            t.setFloat("t", 12.5f);
            t.setFloat("tt", 12.5f);
            d.setTag(TAG, t);
        }
        return d.getCompoundTag(TAG);
    }

    public static float thirst(EntityPlayer p) {
        return Survival.data(p).getFloat("th");
    }

    public static float temp(EntityPlayer p) {
        return Survival.data(p).getFloat("t");
    }

    private static boolean active(EntityPlayer p) {
        return !p.capabilities.isCreativeMode && !p.isSpectator() && p.world.getDifficulty() != EnumDifficulty.PEACEFUL;
    }

    public static void exhaust(EntityPlayer p, float v) {
        if (!Survival.active(p)) {
            return;
        }
        NBTTagCompound d = Survival.data(p);
        d.setFloat("tx", d.getFloat("tx") + v);
    }

    public static void drink(EntityPlayer p, float amount, float hydration, int quality) {
        NBTTagCompound d = Survival.data(p);
        float th = Math.min(20.0f, d.getFloat("th") + amount);
        d.setFloat("th", th);
        d.setFloat("hy", Math.min(th, d.getFloat("hy") + hydration));
        float risk = quality == 2 ? 0.7f : (quality == 1 ? 0.3f : 0.0f);
        if (risk > 0.0f && p.getRNG().nextFloat() < risk && !p.capabilities.isCreativeMode) {
            d.setInteger("sick", 600);
            p.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, 160, 0));
            p.addPotionEffect(new PotionEffect(MobEffects.HUNGER, 300, 0));
            p.sendStatusMessage(new TextComponentString("\u00a72The water made you sick. \u00a77Filter it with charcoal or boil it."), true);
        }
        if (p instanceof EntityPlayerMP) {
            Survival.sync((EntityPlayerMP)p, true);
        }
    }

    public static void warm(EntityPlayer p, int ticks) {
        Survival.data(p).setInteger("warm", ticks);
        Survival.data(p).setInteger("cool", 0);
    }

    public static void cool(EntityPlayer p, int ticks) {
        Survival.data(p).setInteger("cool", ticks);
        Survival.data(p).setInteger("warm", 0);
    }

    public static int waterAt(EntityPlayer p, double reach) {
        Vec3d end;
        Vec3d eye = p.getPositionEyes(1.0f);
        RayTraceResult r = p.world.rayTraceBlocks(eye, end = eye.add(p.getLook(1.0f).scale(reach)), true, false, false);
        if (r == null || r.typeOfHit != RayTraceResult.Type.BLOCK) {
            return -1;
        }
        IBlockState s = p.world.getBlockState(r.getBlockPos());
        if (s.getMaterial() != Material.WATER) {
            return -1;
        }
        Biome b = p.world.getBiome(r.getBlockPos());
        return BiomeDictionary.hasType(b, BiomeDictionary.Type.OCEAN) || BiomeDictionary.hasType(b, BiomeDictionary.Type.BEACH) ? 2 : 1;
    }

    public static void drinkRequest(EntityPlayerMP p, int what) {
        if (!Survival.on(p.world) || p.isSpectator()) {
            return;
        }
        NBTTagCompound d = Survival.data(p);
        long now = p.world.getTotalWorldTime();
        if (now - d.getLong("sip") < 12L) {
            return;
        }
        if (d.getFloat("th") >= 20.0f) {
            p.sendStatusMessage(new TextComponentString("\u00a77You are not thirsty."), true);
            return;
        }
        if (what == 0) {
            int q = Survival.waterAt(p, 5.0);
            if (q < 0) {
                return;
            }
            d.setLong("sip", now);
            Survival.drink(p, q == 2 ? 0.5f : 2.0f, q == 2 ? 0.0f : 0.5f, q);
        } else {
            BlockPos head = new BlockPos(p.posX, p.posY + (double)p.getEyeHeight(), p.posZ);
            if (!p.world.isRainingAt(head.up()) || p.rotationPitch > -50.0f) {
                return;
            }
            d.setLong("sip", now);
            Survival.drink(p, 1.0f, 0.5f, 0);
        }
        p.world.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_GENERIC_DRINK, SoundCategory.PLAYERS, 0.5f, p.world.rand.nextFloat() * 0.1f + 0.9f);
        if (p.world instanceof WorldServer) {
            Vec3d at = p.getPositionEyes(1.0f).add(p.getLook(1.0f).scale(1.2));
            ((WorldServer)p.world).spawnParticle(EnumParticleTypes.WATER_SPLASH, at.x, at.y - 0.3, at.z, 6, 0.15, 0.05, 0.15, 0.0, new int[0]);
        }
    }

    public static float target(EntityPlayer p) {
        World w = p.world;
        BlockPos pos = new BlockPos(p.posX, p.posY + 0.5, p.posZ);
        Biome b = w.getBiome(pos);
        float bt = b.getTemperature(pos);
        float t = 12.5f + (bt - 0.8f) * 7.0f;
        if (pos.getY() > 90) {
            t -= (float)(pos.getY() - 90) / 15.0f;
        }
        boolean sky = w.canSeeSky(pos.up());
        boolean nether = w.provider.isNether();
        if (!sky && pos.getY() < 56 && !nether) {
            t += (12.5f - t) * 0.7f;
        }
        if (sky && w.provider.isSurfaceWorld()) {
            if (!w.isDaytime()) {
                t -= bt >= 1.5f ? 6.0f : 2.5f;
            } else if (bt >= 1.5f) {
                t += 1.0f;
            }
        }
        if (w.isRainingAt(pos.up(2))) {
            t -= b.getEnableSnow() || bt < 0.15f ? 4.0f : 2.0f;
        }
        NBTTagCompound d = Survival.data(p);
        if (p.isInWater()) {
            t -= 4.0f;
        }
        if (d.getInteger("wet") > 0) {
            t -= 1.5f;
        }
        t += d.getFloat("near");
        int warmPieces = 0;
        float armor = 0.0f;
        boolean sun = sky && w.isDaytime() && bt >= 1.5f;
        for (ItemStack a : p.inventory.armorInventory) {
            int lining;
            if (a.isEmpty()) continue;
            int n = lining = a.hasTagCompound() ? a.getTagCompound().getInteger("ua_lining") : 0;
            if (lining == 1) {
                armor += 1.5f;
            } else if (lining == 2) {
                armor -= 1.5f;
            }
            if (!(a.getItem() instanceof ItemArmor)) continue;
            ItemArmor.ArmorMaterial m = ((ItemArmor)a.getItem()).getArmorMaterial();
            if (m == ItemArmor.ArmorMaterial.LEATHER) {
                ++warmPieces;
                continue;
            }
            if (sun) {
                armor += 0.5f;
                continue;
            }
            armor += 0.3f;
        }
        t += armor + (float)warmPieces * 1.0f;
        if (p.isSprinting()) {
            t += 1.5f;
        }
        if (p.isBurning()) {
            t += 8.0f;
        }
        if (d.getInteger("warm") > 0 && t < 12.5f) {
            t = Math.min(12.5f, t + 6.0f);
        }
        if (d.getInteger("cool") > 0 && t > 12.5f) {
            t = Math.max(12.5f, t - 6.0f);
        }
        t = Relics.temperature(p, t, 12.5f);
        if (p.isPotionActive(MobEffects.FIRE_RESISTANCE) && t > 12.5f) {
            t = 12.5f + (t - 12.5f) * 0.2f;
        }
        return Math.max(0.0f, Math.min(25.0f, t));
    }

    private static float nearBlocks(EntityPlayer p) {
        World w = p.world;
        BlockPos c = new BlockPos(p.posX, p.posY + 0.5, p.posZ);
        float heat = 0.0f;
        float cold = 0.0f;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -3; dx <= 3; ++dx) {
            for (int dy = -2; dy <= 2; ++dy) {
                for (int dz = -3; dz <= 3; ++dz) {
                    m.setPos(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    IBlockState s = w.getBlockState(m);
                    float v = Survival.blockHeat(s);
                    if (v == 0.0f) continue;
                    float f = Math.max(0.2f, 1.0f - (float)Math.sqrt(dx * dx + dy * dy + dz * dz) / 5.0f);
                    if (v > 0.0f) {
                        heat += v * f;
                        continue;
                    }
                    cold += v * f;
                }
            }
        }
        return Math.min(10.0f, heat) + Math.max(-6.0f, cold);
    }

    private static float blockHeat(IBlockState s) {
        Block b = s.getBlock();
        if (b == Blocks.LAVA || b == Blocks.FLOWING_LAVA) {
            return 3.0f;
        }
        if (b == Blocks.FIRE || b == Blocks.LIT_FURNACE) {
            return 2.5f;
        }
        if (b == Blocks.MAGMA) {
            return 1.5f;
        }
        if (b == Blocks.TORCH || b == Blocks.LIT_PUMPKIN || b == Blocks.GLOWSTONE) {
            return 0.4f;
        }
        if (b == Blocks.ICE || b == Blocks.PACKED_ICE) {
            return -0.8f;
        }
        if (b == Blocks.SNOW) {
            return -0.5f;
        }
        return 0.0f;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || !(e.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)e.player;
        if (p.isDead) {
            return;
        }
        if (!Survival.on(p.world)) {
            if (p.ticksExisted % 200 == 0) {
                Survival.sync(p, true);
            }
            return;
        }
        NBTTagCompound d = Survival.data(p);
        boolean act = Survival.active(p);
        float t = d.getFloat("t");
        if (act) {
            float tx;
            float x = 0.0033f;
            if (p.isSprinting()) {
                x += 0.011f;
            }
            if (p.isInWater()) {
                x += 0.004f;
            }
            if (t >= 22.0f) {
                x *= 2.0f;
            } else if (t >= 19.5f) {
                x *= 1.5f;
            }
            if (d.getInteger("sick") > 0) {
                x *= 2.0f;
            }
            for (tx = d.getFloat("tx") + (x *= (1.0f - Math.min(0.3f, (float)Stats.stats(p)[0] * 0.006f)) * Food.thirstMul(p) * (Relics.has(p, 13) ? 0.7f : 1.0f)); tx >= 4.0f; tx -= 4.0f) {
                float hy = d.getFloat("hy");
                if (hy > 0.0f) {
                    d.setFloat("hy", Math.max(0.0f, hy - 1.0f));
                    continue;
                }
                d.setFloat("th", Math.max(0.0f, d.getFloat("th") - 1.0f));
            }
            d.setFloat("tx", tx);
        }
        for (String k : new String[]{"sick", "warm", "cool"}) {
            int v = d.getInteger(k);
            if (v <= 0) continue;
            d.setInteger(k, v - 1);
        }
        int wet = d.getInteger("wet");
        if (p.isWet()) {
            d.setInteger("wet", 200);
        } else if (wet > 0) {
            d.setInteger("wet", Math.max(0, wet - (d.getFloat("near") > 1.0f ? 4 : 1)));
        }
        if (p.ticksExisted % 20 != 0) {
            return;
        }
        if (p.ticksExisted % 40 == 0) {
            d.setFloat("near", Survival.nearBlocks(p));
        }
        float tt = Survival.target(p);
        d.setFloat("tt", tt);
        float diff = tt - t;
        float rate = (0.04f + 0.02f * Math.abs(diff)) * (p.isInWater() ? 2.0f : 1.0f);
        t = Math.abs(diff) <= rate ? tt : t + Math.signum(diff) * rate;
        d.setFloat("t", t);
        if (act) {
            Survival.effects(p, d, t);
        }
        Survival.sync(p, false);
    }

    private static void effects(EntityPlayerMP p, NBTTagCompound d, float t) {
        float th = d.getFloat("th");
        if (th <= 3.0f) {
            Survival.effect(p, MobEffects.SLOWNESS, 0);
        }
        if (th <= 0.0f && p.ticksExisted % 80 == 0) {
            p.attackEntityFrom(THIRST, 1.0f);
        }
        if (t <= 5.0f) {
            Survival.effect(p, MobEffects.SLOWNESS, t <= 3.0f ? 1 : 0);
            if (t <= 3.0f) {
                Survival.effect(p, MobEffects.MINING_FATIGUE, 0);
            }
            if (t <= 1.0f && p.ticksExisted % 60 == 0) {
                p.attackEntityFrom(COLD, 1.0f);
            }
        }
        if (t >= 22.0f) {
            Survival.effect(p, MobEffects.WEAKNESS, 0);
            if (t >= 24.0f && p.ticksExisted % 60 == 0) {
                p.attackEntityFrom(HEAT, 1.0f);
            }
        }
    }

    private static void effect(EntityPlayer p, Potion pot, int amp) {
        PotionEffect cur = p.getActivePotionEffect(pot);
        if (cur == null || cur.getDuration() < 30 || cur.getAmplifier() < amp) {
            p.addPotionEffect(new PotionEffect(pot, 50, amp, true, false));
        }
    }

    public static void sync(EntityPlayerMP p, boolean force) {
        NBTTagCompound d = Survival.data(p);
        SkillNet.MsgSurv m = new SkillNet.MsgSurv();
        m.on = Survival.on(p.world);
        m.thirst = d.getFloat("th");
        m.hydration = d.getFloat("hy");
        m.temp = d.getFloat("t");
        m.target = d.getFloat("tt");
        m.nutrition = Food.nutrition(p);
        m.meal = (byte)Food.meal(p);
        m.mealTier = (byte)(m.meal == 0 ? 0 : Food.data(p).getInteger("mealTier"));
        m.mealSecs = (short)Math.min(32767, Food.mealLeft(p) / 20);
        m.flags = (d.getInteger("sick") > 0 ? 1 : 0) | (d.getInteger("warm") > 0 ? 2 : 0) | (d.getInteger("cool") > 0 ? 4 : 0) | (d.getInteger("wet") > 0 ? 8 : 0)
                // the server says so: a change of difficulty never reaches a player who joined over the network
                | (p.world.getDifficulty() == net.minecraft.world.EnumDifficulty.PEACEFUL ? 16 : 0);
        int hash = (m.on ? 1 : 0) + Math.round(m.thirst * 4.0f) * 3 + Math.round(m.hydration) * 211 + Math.round(m.temp * 10.0f) * 4093 + Math.round(m.target) * 131071 + m.flags * 7 + Arrays.hashCode(m.nutrition) * 31 + m.meal * 524287 + m.mealSecs / 15 * 8191;
        if (force || d.getInteger("sent") != hash || p.ticksExisted % 100 == 0) {
            d.setInteger("sent", hash);
            SkillNet.NET.sendTo(m, p);
        }
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent e) {
        if (e.getEntityLiving() instanceof EntityPlayerMP) {
            Survival.exhaust((EntityPlayer)e.getEntityLiving(), e.getEntityLiving().isSprinting() ? 0.1f : 0.08f);
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent e) {
        if (!e.getEntityPlayer().world.isRemote) {
            Survival.exhaust(e.getEntityPlayer(), 0.08f);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (e.getPlayer() != null && !e.getWorld().isRemote) {
            Survival.exhaust(e.getPlayer(), 0.02f);
        }
    }

    @SubscribeEvent
    public static void onFinish(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntityLiving() instanceof EntityPlayerMP) || !Survival.on(e.getEntityLiving().world)) {
            return;
        }
        EntityPlayer p = (EntityPlayer)e.getEntityLiving();
        ItemStack s = e.getItem();
        Item it = s.getItem();
        if (it == Items.POTIONITEM) {
            boolean water = PotionUtils.getPotionFromItem((ItemStack)s) == PotionTypes.WATER;
            Survival.drink(p, water ? 3.0f : 2.0f, 1.0f, water ? 1 : 0);
        } else if (it == Items.MILK_BUCKET) {
            Survival.drink(p, 4.0f, 2.0f, 0);
        } else if (it == Items.MELON) {
            Survival.drink(p, 2.0f, 0.5f, 0);
        } else if (it == Items.APPLE || it == Items.CHORUS_FRUIT) {
            Survival.drink(p, 1.0f, 0.0f, 0);
        } else if (it == Items.MUSHROOM_STEW || it == Items.RABBIT_STEW || it == Items.BEETROOT_SOUP) {
            Survival.drink(p, 3.0f, 1.0f, 0);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.player instanceof EntityPlayerMP) {
            e.player.getEntityData().removeTag(TAG);
            Survival.sync((EntityPlayerMP)e.player, true);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP) {
            Survival.sync((EntityPlayerMP)e.player, true);
        }
    }

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load e) {
        World w = e.getWorld();
        if (!w.isRemote && w.provider.getDimension() == 0 && !w.getGameRules().hasRule(RULE)) {
            w.getGameRules().addGameRule(RULE, "true", GameRules.ValueType.BOOLEAN_VALUE);
        }
    }
}

