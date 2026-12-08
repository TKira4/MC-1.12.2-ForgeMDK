/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.BossNight;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.EntityUAZombie;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.PackSystems;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.ZType;
import com.imba.undyingarcana.ZombieDirector;
import java.util.ArrayList;
import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityLlama;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class WorldEvents {
    private static final int NONE = 0;
    private static final int METEOR = 1;
    private static final int CARAVAN = 2;
    private static final int SHADOWS = 3;

    private WorldEvents() {
    }

    private static EventData data(World w) {
        EventData d = (EventData)w.getPerWorldStorage().getOrLoadData(EventData.class, "ua_world_events");
        if (d == null) {
            d = new EventData("ua_world_events");
            w.getPerWorldStorage().setData("ua_world_events", d);
        }
        return d;
    }

    private static int rollEvent(World w, long day) {
        if (day < 2L || ZombieDirector.isBloodMoonDay(w) || BossNight.isBossDay(w)) {
            return 0;
        }
        Random r = new Random(w.getSeed() ^ day * -7046029254386353131L);
        int roll = r.nextInt(100);
        if (roll < 12) {
            return 1;
        }
        if (roll < 24) {
            return 2;
        }
        if (roll < 34) {
            return 3;
        }
        return 0;
    }

    public static boolean isNightOfShadows(World w) {
        if (w.isRemote || w.provider.getDimension() != 0) {
            return false;
        }
        long tod = w.getWorldTime() % 24000L;
        EventData d = WorldEvents.data(w);
        return d.day == w.getWorldTime() / 24000L && d.kind == 3 && tod >= 13000L && tod < 23000L;
    }

    private static void broadcast(World w, String msg) {
        for (EntityPlayer p : w.playerEntities) {
            p.sendMessage(new TextComponentString(msg));
        }
    }

    private static EntityPlayer pickPlayer(World w) {
        ArrayList<EntityPlayer> live = new ArrayList<EntityPlayer>();
        for (EntityPlayer p : w.playerEntities) {
            if (!p.isEntityAlive() || p.isSpectator() || p.capabilities.isCreativeMode) continue;
            live.add(p);
        }
        if (live.isEmpty()) {
            return null;
        }
        return (EntityPlayer)live.get(w.rand.nextInt(live.size()));
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        World w = e.world;
        if (e.phase != TickEvent.Phase.END || w.isRemote || w.provider.getDimension() != 0 || w.getTotalWorldTime() % 20L != 13L || w.getDifficulty() == EnumDifficulty.PEACEFUL || !Stats.on(w) || w.playerEntities.isEmpty()) {
            return;
        }
        long wt = w.getWorldTime();
        long day = wt / 24000L;
        long tod = wt % 24000L;
        EventData d = WorldEvents.data(w);
        if (d.day != day) {
            d.day = day;
            d.kind = WorldEvents.rollEvent(w, day);
            d.announced = false;
            d.waveStage = 0;
            d.caravanPosSet = false;
            d.markDirty();
        }
        if (d.kind == 0) {
            return;
        }
        if (d.kind == 1) {
            WorldEvents.tickMeteor(w, d, tod);
        } else if (d.kind == 2) {
            WorldEvents.tickCaravan(w, d, tod);
        } else if (d.kind == 3) {
            WorldEvents.tickShadows(w, d, tod);
        }
    }

    private static void tickMeteor(World w, EventData d, long tod) {
        int z;
        if (tod < 6000L || tod > 9600L) {
            return;
        }
        if (!d.announced) {
            d.announced = true;
            d.markDirty();
            WorldEvents.broadcast(w, "\u00a76[World Event] \u00a7eA Meteor Shower streaks across the sky! Watch for falling Relic Shards!");
        }
        if (w.getTotalWorldTime() % 200L != 13L) {
            return;
        }
        EntityPlayer p = WorldEvents.pickPlayer(w);
        if (p == null) {
            return;
        }
        double a = w.rand.nextDouble() * Math.PI * 2.0;
        double dist = 12.0 + w.rand.nextDouble() * 16.0;
        int x = (int)Math.floor(p.posX + Math.cos(a) * dist);
        BlockPos top = w.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z = (int)Math.floor(p.posZ + Math.sin(a) * dist)));
        if (top.getY() < 4 || w.getBlockState(top.down()).getMaterial().isLiquid()) {
            return;
        }
        Fx.send(w, 11, 1, (double)top.getX() + 0.5, top.getY(), (double)top.getZ() + 0.5, 0.0, 0.0, 0.0, 2.5, 0.0, 30, -1);
        SkillServer.schedule(30, () -> WorldEvents.landMeteor(w, top));
    }

    private static void landMeteor(World w, BlockPos top) {
        Fx.sound(w, (double)top.getX() + 0.5, top.getY(), (double)top.getZ() + 0.5, "minecraft:entity.generic.explode", 0.7f, 0.9f);
        EntityItem shard = new EntityItem(w, (double)top.getX() + 0.5, (double)top.getY() + 0.6, (double)top.getZ() + 0.5, new ItemStack(ModItems.RELIC_SHARD));
        w.spawnEntity(shard);
        if (w.rand.nextBoolean()) {
            for (int i = 0; i < 2; ++i) {
                EntityUAZombie zmb = new EntityUAZombie(w);
                zmb.setLocationAndAngles((double)top.getX() + 0.5 + (w.rand.nextDouble() - 0.5) * 3.0, top.getY(), (double)top.getZ() + 0.5 + (w.rand.nextDouble() - 0.5) * 3.0, w.rand.nextFloat() * 360.0f, 0.0f);
                zmb.setup(ZType.values()[w.rand.nextInt(4)], 0, false, false);
                w.spawnEntity(zmb);
            }
        }
    }

    private static void tickCaravan(World w, EventData d, long tod) {
        if (tod < 3000L || tod > 7000L) {
            return;
        }
        if (!d.announced) {
            int z;
            EntityPlayer p = WorldEvents.pickPlayer(w);
            if (p == null) {
                return;
            }
            double a = w.rand.nextDouble() * Math.PI * 2.0;
            int x = (int)Math.floor(p.posX + Math.cos(a) * 24.0);
            BlockPos top = w.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z = (int)Math.floor(p.posZ + Math.sin(a) * 24.0)));
            if (top.getY() < 4 || w.getBlockState(top.down()).getMaterial().isLiquid()) {
                return;
            }
            d.announced = true;
            d.caravanPosSet = true;
            d.cx = top.getX();
            d.cy = top.getY();
            d.cz = top.getZ();
            d.waveStage = 0;
            d.markDirty();
            for (int i = 0; i < 2; ++i) {
                EntityVillager v = new EntityVillager(w);
                v.setLocationAndAngles((double)d.cx + 0.5 + (i == 0 ? -1.5 : 1.5), d.cy, (double)d.cz + 0.5, 0.0f, 0.0f);
                v.setCustomNameTag("\u00a7eCaravan Merchant");
                v.addTag("za_caravan");
                v.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 4200, 1));
                w.spawnEntity(v);
                EntityLlama ll = new EntityLlama(w);
                ll.setLocationAndAngles((double)d.cx + 0.5 + (i == 0 ? -2.5 : 2.5), d.cy, (double)d.cz + 2.0, 0.0f, 0.0f);
                ll.addTag("za_caravan");
                w.spawnEntity(ll);
            }
            WorldEvents.broadcast(w, "\u00a76[World Event] \u00a7eA Merchant Caravan is under ambush at \u00a7f" + d.cx + ", " + d.cy + ", " + d.cz + "\u00a7e! Defend them!");
            return;
        }
        if (!d.caravanPosSet) {
            return;
        }
        int wantWave = tod >= 5200L ? 3 : (tod >= 4400L ? 2 : (tod >= 3600L ? 1 : 0));
        if (wantWave > d.waveStage && d.waveStage < 3) {
            d.waveStage = wantWave;
            d.markDirty();
            for (int i = 0; i < 4; ++i) {
                double a = w.rand.nextDouble() * Math.PI * 2.0;
                BlockPos sp = w.getTopSolidOrLiquidBlock(new BlockPos((double)d.cx + Math.cos(a) * 14.0, 0.0, (double)d.cz + Math.sin(a) * 14.0));
                EntityUAZombie z = new EntityUAZombie(w);
                z.setLocationAndAngles((double)sp.getX() + 0.5, sp.getY(), (double)sp.getZ() + 0.5, w.rand.nextFloat() * 360.0f, 0.0f);
                z.setup(ZType.values()[w.rand.nextInt(4)], 0, false, false);
                w.spawnEntity(z);
            }
            WorldEvents.broadcast(w, "\u00a7c[Caravan] \u00a77Wave " + wantWave + "/3 of undead attacks the merchants!");
        }
        if (tod >= 6600L && d.waveStage < 4) {
            d.waveStage = 4;
            d.markDirty();
            boolean survived = false;
            for (Entity ent : new ArrayList<Entity>(w.loadedEntityList)) {
                if (!ent.getTags().contains("za_caravan")) continue;
                if (ent instanceof EntityVillager && ent.isEntityAlive()) {
                    survived = true;
                }
                ent.setDead();
            }
            if (survived) {
                ArrayList<EntityPlayer> defenders = new ArrayList<EntityPlayer>();
                for (EntityPlayer p : w.playerEntities) {
                    if (!p.isEntityAlive() || p.isSpectator() || !(p.getDistanceSq(d.cx, d.cy, d.cz) <= 2304.0)) continue;
                    defenders.add(p);
                    WorldEvents.give(p, new ItemStack(Items.EMERALD, 8));
                    WorldEvents.give(p, new ItemStack(ModItems.RELIC_SHARD, 3));
                    Coins.add(p, Balance.get().eventCoins);
                }
                if (!defenders.isEmpty() && !ModItems.TOMES.isEmpty()) {
                    EntityPlayer lucky = (EntityPlayer)defenders.get(w.rand.nextInt(defenders.size()));
                    WorldEvents.give(lucky, new ItemStack(ModItems.TOMES.get(w.rand.nextInt(ModItems.TOMES.size()))));
                }
                WorldEvents.broadcast(w, "\u00a7a[Caravan] \u00a7eThe merchants survived! Defenders received Emeralds, Relic Shards and " + Balance.get().eventCoins + " Soul Coins.");
            } else {
                WorldEvents.broadcast(w, "\u00a77[Caravan] The caravan was lost to the horde.");
            }
        }
    }

    private static void tickShadows(World w, EventData d, long tod) {
        if (tod < 13000L || tod >= 23000L) {
            return;
        }
        if (!d.announced) {
            d.announced = true;
            d.markDirty();
            WorldEvents.broadcast(w, "\u00a75[World Event] \u00a7dNight of Shadows! Fast, invisible undead stalk the dark (+XP & Relic Shards).");
        }
        if (w.getTotalWorldTime() % 200L != 13L) {
            return;
        }
        for (Entity ent : w.loadedEntityList) {
            if (!(ent instanceof EntityUAZombie) || !ent.isEntityAlive() || ((EntityUAZombie)ent).owner != null) continue;
            EntityLivingBase z = (EntityLivingBase)ent;
            z.addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, 240, 0, true, false));
            z.addPotionEffect(new PotionEffect(MobEffects.SPEED, 240, 1, true, false));
        }
    }

    @SubscribeEvent
    public static void onShadowKill(LivingDeathEvent e) {
        EntityPlayer p;
        EntityLivingBase dead = e.getEntityLiving();
        if (dead.world.isRemote || !(dead instanceof EntityUAZombie) || ((EntityUAZombie)dead).owner != null) {
            return;
        }
        if (!WorldEvents.isNightOfShadows(dead.world)) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        EntityPlayer entityPlayer = p = src instanceof EntityPlayer ? (EntityPlayer)src : PackSystems.lastHitPlayer(dead);
        if (p != null) {
            Stats.addXp(p, 3);
            if (dead.world.rand.nextFloat() < 0.1f) {
                dead.world.spawnEntity(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, new ItemStack(ModItems.RELIC_SHARD)));
            }
        }
    }

    private static void give(EntityPlayer p, ItemStack s) {
        if (!s.isEmpty() && !p.inventory.addItemStackToInventory(s)) {
            p.dropItem(s, false);
        }
        p.inventoryContainer.detectAndSendChanges();
    }

    public static final class EventData
    extends WorldSavedData {
        public long day = -1L;
        public int kind;
        public boolean announced;
        public int waveStage;
        public boolean caravanPosSet;
        public int cx;
        public int cy;
        public int cz;

        public EventData(String name) {
            super(name);
        }

        public void readFromNBT(NBTTagCompound n) {
            this.day = n.getLong("day");
            this.kind = n.getInteger("kind");
            this.announced = n.getBoolean("ann");
            this.waveStage = n.getInteger("wave");
            this.caravanPosSet = n.getBoolean("cset");
            this.cx = n.getInteger("cx");
            this.cy = n.getInteger("cy");
            this.cz = n.getInteger("cz");
        }

        public NBTTagCompound writeToNBT(NBTTagCompound n) {
            n.setLong("day", this.day);
            n.setInteger("kind", this.kind);
            n.setBoolean("ann", this.announced);
            n.setInteger("wave", this.waveStage);
            n.setBoolean("cset", this.caravanPosSet);
            n.setInteger("cx", this.cx);
            n.setInteger("cy", this.cy);
            n.setInteger("cz", this.cz);
            return n;
        }
    }
}

