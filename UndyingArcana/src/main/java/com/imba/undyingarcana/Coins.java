/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Armory;
import com.imba.undyingarcana.Econ;
import com.imba.undyingarcana.EntityArcanist;
import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.EntityUAZombie;
import com.imba.undyingarcana.EntityUndyingKing;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.Jewelry;
import com.imba.undyingarcana.Martial;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.PackSystems;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SpellArts;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.ZType;
import java.util.ArrayList;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockOre;
import net.minecraft.block.BlockRedstoneOre;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityElderGuardian;
import net.minecraft.entity.monster.EntityEvoker;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityVindicator;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.monster.EntityWitherSkeleton;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Coins {
    public static int clientBalance;

    private Coins() {
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        boolean adept;
        EntityPlayer killer;
        EntityLivingBase dead = e.getEntityLiving();
        if (dead.world.isRemote || dead instanceof EntityPlayer || !Stats.on(dead.world)) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        EntityPlayer entityPlayer = killer = src instanceof EntityPlayer ? (EntityPlayer)src : PackSystems.lastHitPlayer(dead);
        if (killer == null) {
            return;
        }
        Random r = dead.world.rand;
        int n = 0;
        boolean share = false;
        boolean boss = dead instanceof EntityLSBoss && !((EntityLSBoss)dead).isLesser();
        boolean king = dead instanceof EntityUndyingKing;
        boolean calamity = dead instanceof EntityAstralCalamity;
        boolean bl = adept = dead instanceof EntityArcanist && ((EntityArcanist)dead).adept();
        if (dead instanceof EntityLSBoss) {
            if (!boss) {
                return;
            }
            n = calamity ? 240 + r.nextInt(61) : (king ? 120 + r.nextInt(41) : 40 + r.nextInt(21));
        } else if (dead instanceof EntityArcanist) {
            n = adept ? 5 + r.nextInt(4) : 2 + r.nextInt(2);
        } else if (dead instanceof EntityBandit) {
            int t = ((EntityBandit)dead).type();
            n = t == EntityBandit.CHIEF ? 15 + r.nextInt(11) : (t == EntityBandit.BRUTE ? 3 + r.nextInt(3) : 2 + r.nextInt(2));
        } else if (dead instanceof EntityFaction) {
            if (((EntityFaction)dead).isBoss()) {
                n = 35 + r.nextInt(16);
                share = true;
            } else {
                n = 2 + r.nextInt(3);
            }
        } else if (dead instanceof EntityWraith) {
            n = 3 + r.nextInt(3);
        } else if (dead instanceof EntityUAZombie) {
            EntityUAZombie z = (EntityUAZombie)dead;
            if (z.owner != null) {
                return;
            }
            n = z.isElite() ? 5 + r.nextInt(4) + Coins.zombieCoins(z.type(), r) : Coins.zombieCoins(z.type(), r);
        } else if (dead instanceof IMob) {
            n = Coins.mobCoins(dead, r);
        }
        // elite faction mobs and bandits pay like elite zombies; champions pay a small boss's purse
        if (Affixes.isElite(dead) && !(dead instanceof EntityUAZombie)) {
            n += 5 + r.nextInt(4);
        }
        if (Affixes.isChampion(dead)) {
            n += 20 + r.nextInt(11);
        }
        float fortune = Gear.fortune(killer);
        int gems = boss ? (calamity ? 6 : (king ? 4 : 2 + r.nextInt(2))) : (Affixes.isChampion(dead) ? 1 : (Affixes.isElite(dead) && r.nextFloat() < 0.12f * fortune || adept && r.nextFloat() < 0.1f * fortune ? 1 : 0));
        for (int i = 0; i < gems; ++i) {
            e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, Coins.randomGem(r)));
        }
        if (dead.getTags().contains("ua_warlord")) {
            int tier = 1;
            for (Object tg : dead.getTags()) {
                if (!((String)tg).startsWith("ua_wl_t")) continue;
                tier = Integer.parseInt(((String)tg).substring(7));
            }
            n = Math.max(n, 25 + 15 * tier);
            ArrayList<ItemStack> loot = new ArrayList<ItemStack>();
            loot.add(new ItemStack(ModItems.RELIC_SHARD, 1 + tier + r.nextInt(2)));
            if (r.nextFloat() < 0.5f + 0.1f * (float)tier && !ModItems.BLUEPRINTS.isEmpty()) {
                loot.add(new ItemStack(ModItems.BLUEPRINTS.get(r.nextInt(ModItems.BLUEPRINTS.size()))));
            }
            loot.add(Coins.rareScroll(r));
            if (r.nextFloat() < 0.25f + 0.05f * (float)tier) {
                loot.add(SpellArts.randomScroll(r));
            }
            if (r.nextFloat() < 0.2f + 0.05f * (float)tier) {
                loot.add(Relics.random(r));
            }
            if (r.nextFloat() < 0.15f + 0.03f * (float)tier) {
                loot.add(Martial.randomManual(r));
            }
            loot.add(Coins.randomGem(r));
            if (r.nextFloat() < 0.15f * (float)tier) {
                loot.add(Coins.legendGem(r));
            }
            if (r.nextFloat() < 0.4f + 0.1f * (float)tier) {
                loot.add(Armory.random(r, tier >= 3 && r.nextFloat() < 0.35f ? 3 : 2));
            }
            for (ItemStack s : loot) {
                e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, s));
            }
        }
        if (boss) {
            float w;
            e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, Coins.rareScroll(r)));
            if (r.nextFloat() < 0.35f) {
                e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, SpellArts.randomScroll(r)));
            }
            ArrayList<ItemStack> ancient = new ArrayList<ItemStack>();
            SpellScrolls.bossDrop(ancient, r);
            for (ItemStack s : ancient) {
                e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, s));
            }
            if (r.nextFloat() < 0.3f) {
                e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, Relics.random(r)));
            }
            if (r.nextFloat() < 0.2f) {
                e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, Martial.randomManual(r)));
            }
            if (king || calamity || r.nextFloat() < 0.25f) {
                e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, Coins.legendGem(r)));
            }
            float f = w = king ? r.nextFloat() * 0.35f : r.nextFloat();
            if (w < 0.5f) {
                e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, Armory.random(r, w < 0.12f ? 3 : 2)));
            }
        }
        n = Coins.scaled(dead.world, n, r);
        if (n <= 0) {
            return;
        }
        ArrayList<EntityPlayer> payees = new ArrayList<EntityPlayer>();
        if (boss || share) {
            payees.addAll(dead.world.getEntitiesWithinAABB(EntityPlayer.class, dead.getEntityBoundingBox().grow(48.0), x -> x.isEntityAlive() && !x.isSpectator()));
        }
        if (!payees.contains(killer)) {
            payees.add(killer);
        }
        for (EntityPlayer p : payees) {
            float luck = (1.0f + 0.01f * (float)Stats.stats(p)[6] + (Gear.fortune(p) - 1.0f)) * Power.coinMult(p) * (Econ.blessed(p.world, 1) ? 1.1f : 1.0f) * RelicFx.coinMult(p, dead) * ArcaneElixirs.coinMult(p) * ArcaneEnchants.coinMult(p);
            int got = (int)((float)n * luck) + (r.nextFloat() < (float)n * luck % 1.0f ? 1 : 0);
            Coins.add(p, got);
        }
    }

    /** Kill coins after the balance.json knobs: global multiplier, weekly growth and the Blood Moon bonus. */
    static int scaled(net.minecraft.world.World w, int n, Random r) {
        if (n <= 0) {
            return 0;
        }
        Balance.Config c = Balance.get();
        float m = c.coinMult * (1.0f + Math.min(c.coinWeekMax, c.coinPerWeek * (float)EntityUAZombie.week(w)));
        if (ZombieDirector.isBloodMoon(w)) {
            m *= c.bloodMoonCoinMult;
        }
        float v = (float)n * Math.max(0.0f, m);
        return (int)v + (r.nextFloat() < v % 1.0f ? 1 : 0);
    }

    static int zombieCoins(ZType t, Random r) {
        switch (t) {
            case BRUTE: 
            case ARMORED: {
                return 2 + r.nextInt(2);
            }
            case NECROMANCER: {
                return 4 + r.nextInt(3);
            }
            case SCREAMER: 
            case SPITTER: 
            case BLOATER: {
                return 1 + r.nextInt(2);
            }
        }
        return 1 + (r.nextFloat() < 0.3f ? 1 : 0);
    }

    private static int mobCoins(EntityLivingBase dead, Random r) {
        float hp = dead.getMaxHealth();
        if (dead instanceof EntityWitherSkeleton || dead instanceof EntityEvoker || dead instanceof EntityElderGuardian || hp >= 80.0f) {
            return 3 + r.nextInt(3);
        }
        if (hp > 20.0f || dead instanceof EntityBlaze || dead instanceof EntityWitch || dead instanceof EntityGhast || dead instanceof EntityVindicator) {
            return 1 + r.nextInt(2);
        }
        return r.nextFloat() < 0.4f ? 1 : 0;
    }

    public static int balance(EntityPlayer p) {
        return Stats.data(p).getInteger("coins");
    }

    public static void add(EntityPlayer p, int n) {
        if (n <= 0 || p.world.isRemote) {
            return;
        }
        NBTTagCompound d = Stats.data(p);
        d.setInteger("coins", (int)Math.min(Integer.MAX_VALUE, (long)d.getInteger("coins") + (long)n));
        if (p instanceof EntityPlayerMP) {
            Power.sync((EntityPlayerMP)p, true);
        }
    }

    public static boolean spend(EntityPlayer p, int n) {
        if (n <= 0 || p.capabilities.isCreativeMode) {
            return true;
        }
        NBTTagCompound d = Stats.data(p);
        if (d.getInteger("coins") < n) {
            return false;
        }
        d.setInteger("coins", d.getInteger("coins") - n);
        if (p instanceof EntityPlayerMP) {
            Power.sync((EntityPlayerMP)p, true);
        }
        return true;
    }

    public static void give(EntityPlayer p, int n) {
        Coins.add(p, n);
    }

    public static int count(EntityPlayer p) {
        return p.world.isRemote ? clientBalance : Coins.balance(p);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || p.ticksExisted % 20 != 11 || !Stats.on(p.world)) {
            return;
        }
        int n = 0;
        for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (s.getItem() != ModItems.SOUL_COIN) continue;
            n += s.getCount();
            p.inventory.setInventorySlotContents(i, ItemStack.EMPTY);
        }
        if (n > 0) {
            Coins.add(p, n);
        }
    }

    @SubscribeEvent
    public static void onHarvest(BlockEvent.HarvestDropsEvent e) {
        float chance;
        EntityPlayer p = e.getHarvester();
        if (p == null || e.getWorld().isRemote || e.isSilkTouching() || !Stats.on(e.getWorld())) {
            return;
        }
        Block b = e.getState().getBlock();
        if (b == Blocks.DIAMOND_ORE || b == Blocks.EMERALD_ORE) {
            chance = 0.15f;
        } else if (e.getPos().getY() < 32 && (b == Blocks.STONE || b instanceof BlockOre || b instanceof BlockRedstoneOre)) {
            chance = 0.004f;
        } else {
            return;
        }
        chance *= (1.0f + 0.02f * (float)Stats.stats(p)[6]) * Gear.fortune(p);
        if (e.getWorld().rand.nextFloat() < chance) {
            e.getDrops().add(Coins.randomGem(e.getWorld().rand));
        }
    }

    public static ItemStack randomGem(Random r) {
        return new ItemStack(Jewelry.GEMS[r.nextInt(18)]);
    }

    public static ItemStack legendGem(Random r) {
        return new ItemStack(Jewelry.GEMS[18 + r.nextInt(Gear.GEM.length - 18)]);
    }

    public static ItemStack rareScroll(Random r) {
        if (r.nextFloat() < 0.25f) {
            return Jewelry.ItemEnchantScroll.of(22 + r.nextInt(Gear.ENCHANT.length - 22), 1);
        }
        return Jewelry.ItemEnchantScroll.of(r.nextInt(22), 3);
    }
}

