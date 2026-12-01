package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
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

/**
 * Dynamic daily Overworld events (migrated from zzz_wave16_events.zs):
 * 1) Meteor Shower (daytime 6000..9600): falling shards & undead every 10 s
 * 2) Caravan Ambush (daytime 3000..6600): defend 2 merchants across 3 waves for Emeralds, Relic Shards & Tomes
 * 3) Night of Shadows (nighttime 13000..23000): invisible fast zombies (+3 XP & 10% Relic Shard drop)
 * Never runs before day 2, nor on Blood Moon or Boss Night.
 */
@Mod.EventBusSubscriber(modid = UndyingArcana.MODID)
public final class WorldEvents {
    private static final int NONE = 0, METEOR = 1, CARAVAN = 2, SHADOWS = 3;

    private WorldEvents() {
    }

    public static final class EventData extends WorldSavedData {
        public long day = -1;
        public int kind;
        public boolean announced;
        public int waveStage;
        public boolean caravanPosSet;
        public int cx, cy, cz;

        public EventData(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            day = n.getLong("day");
            kind = n.getInteger("kind");
            announced = n.getBoolean("ann");
            waveStage = n.getInteger("wave");
            caravanPosSet = n.getBoolean("cset");
            cx = n.getInteger("cx");
            cy = n.getInteger("cy");
            cz = n.getInteger("cz");
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound n) {
            n.setLong("day", day);
            n.setInteger("kind", kind);
            n.setBoolean("ann", announced);
            n.setInteger("wave", waveStage);
            n.setBoolean("cset", caravanPosSet);
            n.setInteger("cx", cx);
            n.setInteger("cy", cy);
            n.setInteger("cz", cz);
            return n;
        }
    }

    private static EventData data(World w) {
        EventData d = (EventData) w.getPerWorldStorage().getOrLoadData(EventData.class, "ua_world_events");
        if (d == null) {
            d = new EventData("ua_world_events");
            w.getPerWorldStorage().setData("ua_world_events", d);
        }
        return d;
    }

    private static int rollEvent(World w, long day) {
        if (day < 2 || ZombieDirector.isBloodMoonDay(w) || BossNight.isBossDay(w)) {
            return NONE;
        }
        Random r = new Random(w.getSeed() ^ day * 0x9E3779B97F4A7C15L);
        int roll = r.nextInt(100);
        if (roll < 12) {
            return METEOR;
        }
        if (roll < 24) {
            return CARAVAN;
        }
        if (roll < 34) {
            return SHADOWS;
        }
        return NONE;
    }

    public static boolean isNightOfShadows(World w) {
        if (w.isRemote || w.provider.getDimension() != 0) {
            return false;
        }
        long tod = w.getWorldTime() % 24000L;
        EventData d = data(w);
        return d.day == w.getWorldTime() / 24000L && d.kind == SHADOWS && tod >= 13000 && tod < 23000;
    }

    private static void broadcast(World w, String msg) {
        for (EntityPlayer p : w.playerEntities) {
            p.sendMessage(new TextComponentString(msg));
        }
    }

    private static EntityPlayer pickPlayer(World w) {
        List<EntityPlayer> live = new ArrayList<>();
        for (EntityPlayer p : w.playerEntities) {
            if (p.isEntityAlive() && !p.isSpectator() && !p.capabilities.isCreativeMode) {
                live.add(p);
            }
        }
        if (live.isEmpty()) {
            return null;
        }
        return live.get(w.rand.nextInt(live.size()));
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        World w = e.world;
        if (e.phase != TickEvent.Phase.END || w.isRemote || w.provider.getDimension() != 0
                || w.getTotalWorldTime() % 20 != 13 || w.getDifficulty() == EnumDifficulty.PEACEFUL
                || !Stats.on(w) || w.playerEntities.isEmpty()) {
            return;
        }
        long wt = w.getWorldTime(), day = wt / 24000L, tod = wt % 24000L;
        EventData d = data(w);
        if (d.day != day) {
            d.day = day;
            d.kind = rollEvent(w, day);
            d.announced = false;
            d.waveStage = 0;
            d.caravanPosSet = false;
            d.markDirty();
        }
        if (d.kind == NONE) {
            return;
        }
        if (d.kind == METEOR) {
            tickMeteor(w, d, tod);
        } else if (d.kind == CARAVAN) {
            tickCaravan(w, d, tod);
        } else if (d.kind == SHADOWS) {
            tickShadows(w, d, tod);
        }
    }

    private static void tickMeteor(World w, EventData d, long tod) {
        if (tod < 6000 || tod > 9600) {
            return;
        }
        if (!d.announced) {
            d.announced = true;
            d.markDirty();
            broadcast(w, "\u00a76[World Event] \u00a7eA Meteor Shower streaks across the sky! Watch for falling Relic Shards!");
        }
        if (w.getTotalWorldTime() % 200 != 13) {
            return;
        }
        EntityPlayer p = pickPlayer(w);
        if (p == null) {
            return;
        }
        double a = w.rand.nextDouble() * Math.PI * 2;
        double dist = 12 + w.rand.nextDouble() * 16;
        int x = (int) Math.floor(p.posX + Math.cos(a) * dist);
        int z = (int) Math.floor(p.posZ + Math.sin(a) * dist);
        BlockPos top = w.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
        if (top.getY() < 4 || w.getBlockState(top.down()).getMaterial().isLiquid()) {
            return;
        }
        Fx.at(w, Fx.METEOR, Fx.FIRE, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, 2.5);
        Fx.sound(w, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, "minecraft:entity.generic.explode", 0.7F, 0.9F);
        EntityItem shard = new EntityItem(w, top.getX() + 0.5, top.getY() + 0.6, top.getZ() + 0.5, new ItemStack(ModItems.RELIC_SHARD));
        w.spawnEntity(shard);
        if (w.rand.nextBoolean()) {
            for (int i = 0; i < 2; i++) {
                EntityUAZombie zmb = new EntityUAZombie(w);
                zmb.setLocationAndAngles(top.getX() + 0.5 + (w.rand.nextDouble() - 0.5) * 3, top.getY(),
                        top.getZ() + 0.5 + (w.rand.nextDouble() - 0.5) * 3, w.rand.nextFloat() * 360F, 0);
                zmb.setup(ZType.values()[w.rand.nextInt(4)], 0, false, false);
                w.spawnEntity(zmb);
            }
        }
    }

    private static void tickCaravan(World w, EventData d, long tod) {
        if (tod < 3000 || tod > 7000) {
            return;
        }
        if (!d.announced) {
            EntityPlayer p = pickPlayer(w);
            if (p == null) {
                return;
            }
            double a = w.rand.nextDouble() * Math.PI * 2;
            int x = (int) Math.floor(p.posX + Math.cos(a) * 24);
            int z = (int) Math.floor(p.posZ + Math.sin(a) * 24);
            BlockPos top = w.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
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
            for (int i = 0; i < 2; i++) {
                EntityVillager v = new EntityVillager(w);
                v.setLocationAndAngles(d.cx + 0.5 + (i == 0 ? -1.5 : 1.5), d.cy, d.cz + 0.5, 0, 0);
                v.setCustomNameTag("\u00a7eCaravan Merchant");
                v.addTag("za_caravan");
                v.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 4200, 1));
                w.spawnEntity(v);
                EntityLlama ll = new EntityLlama(w);
                ll.setLocationAndAngles(d.cx + 0.5 + (i == 0 ? -2.5 : 2.5), d.cy, d.cz + 2.0, 0, 0);
                ll.addTag("za_caravan");
                w.spawnEntity(ll);
            }
            broadcast(w, "\u00a76[World Event] \u00a7eA Merchant Caravan is under ambush at \u00a7f" + d.cx + ", " + d.cy + ", " + d.cz + "\u00a7e! Defend them!");
            return;
        }
        if (!d.caravanPosSet) {
            return;
        }
        int wantWave = tod >= 5200 ? 3 : tod >= 4400 ? 2 : tod >= 3600 ? 1 : 0;
        if (wantWave > d.waveStage && d.waveStage < 3) {
            d.waveStage = wantWave;
            d.markDirty();
            for (int i = 0; i < 4; i++) {
                double a = w.rand.nextDouble() * Math.PI * 2;
                BlockPos sp = w.getTopSolidOrLiquidBlock(new BlockPos(d.cx + Math.cos(a) * 14, 0, d.cz + Math.sin(a) * 14));
                EntityUAZombie z = new EntityUAZombie(w);
                z.setLocationAndAngles(sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, w.rand.nextFloat() * 360F, 0);
                z.setup(ZType.values()[w.rand.nextInt(4)], 0, false, false);
                w.spawnEntity(z);
            }
            broadcast(w, "\u00a7c[Caravan] \u00a77Wave " + wantWave + "/3 of undead attacks the merchants!");
        }
        if (tod >= 6600 && d.waveStage < 4) {
            d.waveStage = 4;
            d.markDirty();
            boolean survived = false;
            for (Entity ent : new ArrayList<>(w.loadedEntityList)) {
                if (ent.getTags().contains("za_caravan")) {
                    if (ent instanceof EntityVillager && ent.isEntityAlive()) {
                        survived = true;
                    }
                    ent.setDead();
                }
            }
            if (survived) {
                List<EntityPlayer> defenders = new ArrayList<>();
                for (EntityPlayer p : w.playerEntities) {
                    if (p.isEntityAlive() && !p.isSpectator() && p.getDistanceSq(d.cx, d.cy, d.cz) <= 48 * 48) {
                        defenders.add(p);
                        give(p, new ItemStack(Items.EMERALD, 8));
                        give(p, new ItemStack(ModItems.RELIC_SHARD, 3));
                        Coins.add(p, 25);
                    }
                }
                if (!defenders.isEmpty() && !ModItems.TOMES.isEmpty()) {
                    EntityPlayer lucky = defenders.get(w.rand.nextInt(defenders.size()));
                    give(lucky, new ItemStack(ModItems.TOMES.get(w.rand.nextInt(ModItems.TOMES.size()))));
                }
                broadcast(w, "\u00a7a[Caravan] \u00a7eThe merchants survived! Defenders received Emeralds, Relic Shards and 25 Soul Coins.");
            } else {
                broadcast(w, "\u00a77[Caravan] The caravan was lost to the horde.");
            }
        }
    }

    private static void tickShadows(World w, EventData d, long tod) {
        if (tod < 13000 || tod >= 23000) {
            return;
        }
        if (!d.announced) {
            d.announced = true;
            d.markDirty();
            broadcast(w, "\u00a75[World Event] \u00a7dNight of Shadows! Fast, invisible undead stalk the dark (+XP & Relic Shards).");
        }
        if (w.getTotalWorldTime() % 200 != 13) {
            return;
        }
        for (Entity ent : w.loadedEntityList) {
            if (ent instanceof EntityUAZombie && ent.isEntityAlive() && ((EntityUAZombie) ent).owner == null) {
                EntityLivingBase z = (EntityLivingBase) ent;
                z.addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, 240, 0, true, false));
                z.addPotionEffect(new PotionEffect(MobEffects.SPEED, 240, 1, true, false));
            }
        }
    }

    @SubscribeEvent
    public static void onShadowKill(LivingDeathEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead.world.isRemote || !(dead instanceof EntityUAZombie) || ((EntityUAZombie) dead).owner != null) {
            return;
        }
        if (!isNightOfShadows(dead.world)) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        EntityPlayer p = src instanceof EntityPlayer ? (EntityPlayer) src : PackSystems.lastHitPlayer(dead);
        if (p != null) {
            Stats.addXp(p, 3);
            if (dead.world.rand.nextFloat() < 0.10F) {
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
}
