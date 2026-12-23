package com.imba.undyingarcana;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** The Room of Ten Candles: who may go in and when, that nothing can be changed or left there, and that everybody gets back. */
final class StoryRoomSelfTest {
    private static final String T = "room of candles: ";

    private StoryRoomSelfTest() {
    }

    /** A test player is not on the player list, so the game would not take them to another world: they are carried there. */
    private static final class Guest extends ClanSelfTest.TP {
        Guest(WorldServer w, String name) {
            super(w, name);
        }

        @Override
        public Entity changeDimension(int dim, net.minecraftforge.common.util.ITeleporter how) {
            WorldServer to = this.world.getMinecraftServer().getWorld(dim);
            int from = this.dimension;
            this.world.removeEntityDangerously(this);
            this.isDead = false;
            this.dimension = dim;
            this.setWorld(to);
            this.interactionManager.setWorld(to);
            how.placeEntity(to, this, this.rotationYaw);
            this.setPosition(this.posX, this.posY, this.posZ);
            to.spawnEntity(this);
            StoryRoom.onChanged(new PlayerEvent.PlayerChangedDimensionEvent(this, from, dim));
            return this;
        }
    }

    private static Guest guest(WorldServer w, BlockPos o, String name) {
        Guest t = new Guest(w, name);
        t.getEntityData().removeTag("PlayerPersisted");
        t.setPosition(o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
        return t;
    }

    private static void home(EntityPlayerMP p) {
        StoryRoom.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
    }

    /** A test player says 0, 0, 0 when asked in the usual way. */
    private static Vec3d pos(EntityPlayerMP p) {
        return new Vec3d(p.posX, p.posY, p.posZ);
    }

    private static boolean back(EntityPlayerMP p, Vec3d at, float yaw) {
        return p.dimension == 0 && p.world.provider.getDimension() == 0 && pos(p).distanceTo(at) < 0.01 && Math.abs(p.rotationYaw - yaw) < 0.1f && !StoryRoom.awaited(p);
    }

    private static boolean in(EntityPlayerMP p) {
        return p.dimension == StoryRoom.ID && StoryRoom.is(p.world) && StoryRoom.inside(p.posX, p.posY, p.posZ);
    }

    private static String where(EntityPlayerMP p) {
        return " (" + p.dimension + ": " + p.posX + " " + p.posY + " " + p.posZ + ")";
    }

    /** A place 23 x 23 of stone around o is ready; it is an evening without a Blood Moon. */
    static void run(ClanSelfTest.Run r, WorldServer w, BlockPos o) {
        long clock = w.getWorldTime();
        BlockPos sh = o.add(3, 0, 3);
        IBlockState was = w.getBlockState(sh);
        Guest p = guest(w, o, "RoomA"), q = guest(w, o, "RoomB");
        Clans.Clan clan = null;
        try {
            r.check(StoryRoom.ID != GateDimension.ID && w.getMinecraftServer().getWorld(StoryRoom.ID) != null, T + "a dimension of its own is there (" + StoryRoom.ID + ")");
            r.check("early".equals(StoryRoom.refuse(p)), T + "not before scene 2");
            for (Guest t : new Guest[]{p, q}) {
                Story.data(t).setInteger("seen", 1 << Story.LANTERN | 1 << Story.MOON);
            }
            r.check("shrine".equals(StoryRoom.refuse(p)), T + "only from a Soul Shrine");
            w.setBlockState(sh, ModItems.SHRINE.getDefaultState(), 2);
            r.check(Clans.clanOf(p) == null && StoryRoom.refuse(p) == null, T + "any shrine opens it, without a clan (" + StoryRoom.refuse(p) + ")");

            // fights
            EntityZombie z = new EntityZombie(w);
            z.setPosition(o.getX() + 5.5, o.getY(), o.getZ() + 0.5);
            z.setNoAI(true);
            w.spawnEntity(z);
            MinecraftForge.EVENT_BUS.post(new LivingHurtEvent(p, DamageSource.causeMobDamage(z), 1.0f));
            r.check("fight".equals(StoryRoom.refuse(p)) && StoryRoom.refuse(q) == null, T + "not right after a blow, and only for who took it");
            StoryRoom.reset();
            MinecraftForge.EVENT_BUS.post(new LivingHurtEvent(z, DamageSource.causePlayerDamage(p), 1.0f));
            r.check("fight".equals(StoryRoom.refuse(p)), T + "nor right after giving one");
            StoryRoom.reset();
            z.setAttackTarget(p);
            r.check("fight".equals(StoryRoom.refuse(p)) && StoryRoom.refuse(q) == null, T + "nor with a monster after them");
            StoryRoom.enter(p);
            r.check(p.dimension == 0 && !StoryRoom.awaited(p), T + "whoever is refused stays where they are");
            z.setAttackTarget(null);
            z.setDead();
            w.removeEntityDangerously(z);
            r.check(StoryRoom.refuse(p) == null, T + "after the fight it opens again (" + StoryRoom.refuse(p) + ")");

            // the red moon and raids
            long day = clock / 24000L;
            while (!ZombieDirector.isBloodMoonDay(w)) {
                w.setWorldTime(++day * 24000L + 12000L);
            }
            boolean dusk = StoryRoom.refuse(p) == null;
            w.setWorldTime(day * 24000L + 14000L);
            r.check(dusk && "moon".equals(StoryRoom.refuse(p)), T + "not in a Blood Moon");
            w.setWorldTime(clock);
            clan = new Clans.Clan();
            clan.id = "ua-selftest-room";
            clan.name = "Room";
            clan.hasBase = true;
            clan.dim = 0;
            Clans.data(w).clans.put(clan.id, clan);
            Clans.data(w).byPlayer.put(p.getUniqueID().toString(), clan.id);
            boolean calm = StoryRoom.refuse(p) == null;
            EntityBandit b = new EntityBandit(w);
            b.raid = clan.id;
            b.setNoAI(true);
            b.setPosition(o.getX() - 5.5, o.getY(), o.getZ() + 0.5);
            w.spawnEntity(b);
            r.check(calm && "raid".equals(StoryRoom.refuse(p)) && StoryRoom.refuse(q) == null, T + "not while bandits raid the player's own base");
            b.setDead();
            w.removeEntityDangerously(b);
            r.check(StoryRoom.refuse(p) == null, T + "and open again once they are gone");

            // in, two at once
            p.inventory.clear();
            p.inventory.addItemStackToInventory(new ItemStack(Items.DIAMOND, 7));
            p.rotationYaw = 33.0f;
            q.setPosition(o.getX() + 2.25, o.getY(), o.getZ() - 1.75);
            q.rotationYaw = -71.0f;
            Vec3d hp = pos(p), hq = pos(q);
            StoryRoom.enter(p);
            StoryRoom.enter(q);
            r.check(in(p) && in(q) && p.world == q.world, T + "both are in the same room" + where(p) + where(q));
            WorldServer rw = (WorldServer) p.world;
            r.check(StoryRoom.build(rw) == 0, T + "it is built");
            rw.setBlockToAir(new BlockPos(0, StoryRoom.Y - 1, 3));
            r.check(StoryRoom.build(rw) == 1, T + "and is put right if something is wrong");
            r.check(rw.getCollisionBoxes(p, p.getEntityBoundingBox().grow(-0.01)).isEmpty() && !rw.getCollisionBoxes(p, p.getEntityBoundingBox().offset(0.0, -0.1, 0.0)).isEmpty(), T + "one stands on the floor, in nothing");
            int solid = 0, reach = 0;
            for (int i = 0; i < 10; ++i) {
                Vec3d c = StoryRoom.candle(i);
                solid += rw.getCollisionBoxes(p, new AxisAlignedBB(c.x - 0.1, c.y - 0.5, c.z - 0.1, c.x + 0.1, c.y - 0.3, c.z + 0.1)).isEmpty() ? 0 : 1;
                // the place marked before it is free to stand on
                double k = 3.6 / StoryRoom.CANDLES, x = 0.5 + (c.x - 0.5) * k, zz = 0.5 + (c.z - 0.5) * k;
                reach += rw.getCollisionBoxes(p, new AxisAlignedBB(x - 0.3, StoryRoom.Y + 0.01, zz - 0.3, x + 0.3, StoryRoom.Y + 1.8, zz + 0.3)).isEmpty() ? 1 : 0;
            }
            r.check(solid == 10 && reach == 10, T + "ten candles that stand in the way, each with room before it (" + solid + ", " + reach + ")");

            // each their own candles
            BossBestiary.credit(p, "plague_mother");
            BossBestiary.credit(p, "void_stalker");
            BossBestiary.credit(q, "frost_lich");
            r.check(Story.breaths(p) == 0x201 && Story.breaths(q) == 4, T + "each sees their own candles (" + Story.breaths(p) + ", " + Story.breaths(q) + ")");

            // Nell
            StoryRoom.watch(rw);
            StoryRoom.watch(rw);
            List<EntityNell> n = rw.getEntities(EntityNell.class, e -> !e.isDead);
            r.check(n.size() == 1 && n.get(0).isSpectatedByPlayer(p) && n.get(0).isSpectatedByPlayer(q) && EntityNell.of(p) == null, T + "Nell is there once, for both (" + n.size() + ")");
            r.check(!n.get(0).writeToNBTOptional(new NBTTagCompound()) && !n.get(0).attackEntityFrom(DamageSource.OUT_OF_WORLD, 0.0f), T + "she is not saved with the room");
            n.get(0).isDead = false;
            Quests.act(p, Story.OP_FINISH, "", Story.BREATH);
            r.check(!Story.seen(p, Story.BREATH), T + "an old talk told again ends no new scene");

            // nothing changes
            IBlockState wall = Blocks.BARRIER.getDefaultState();
            BlockPos at = new BlockPos(0, StoryRoom.Y, 4);
            BlockEvent.BreakEvent br = new BlockEvent.BreakEvent(rw, at.down(), wall, p);
            BlockEvent.PlaceEvent pl = new BlockEvent.PlaceEvent(new BlockSnapshot(rw, at, wall), wall, p, net.minecraft.util.EnumHand.MAIN_HAND);
            p.capabilities.isCreativeMode = true;
            boolean built = MinecraftForge.EVENT_BUS.post(br) & MinecraftForge.EVENT_BUS.post(pl);
            p.capabilities.isCreativeMode = false;
            r.check(built, T + "nothing is broken or built, not even in creative mode");
            rw.createExplosion(null, 0.5, StoryRoom.Y + 1.0, 4.5, 6.0f, true);
            r.check(StoryRoom.build(rw) == 0 && !SpellTerrain.on(rw), T + "nor blown up, nor changed by spells");
            r.check(MinecraftForge.EVENT_BUS.post(new PlayerSetSpawnEvent(p, at, true)), T + "it is no place to wake up in");
            EntityZombie in = new EntityZombie(rw);
            in.setPosition(0.5, StoryRoom.Y, 3.5);
            EntityBoat boat = new EntityBoat(rw, 0.5, StoryRoom.Y, 3.5);
            r.check(!rw.spawnEntity(in) && !rw.spawnEntity(boat), T + "no monster and no boat comes in");
            p.makeVulnerable(20.0f);
            float hp0 = p.getHealth();
            p.attackEntityFrom(DamageSource.causePlayerDamage(q), 5.0f);
            p.attackEntityFrom(DamageSource.STARVE, 5.0f);
            r.check(p.getHealth() == hp0, T + "nobody is hurt in there");

            // nothing stays
            p.inventory.setInventorySlotContents(0, ItemStack.EMPTY);
            p.dropItem(new ItemStack(Items.DIAMOND, 7), true);
            r.check(count(p) == 7 && rw.getEntities(EntityItem.class, e -> !e.isDead).isEmpty(), T + "what is thrown down is back in the bag (" + count(p) + ")");
            for (int i = 0; i < 36; ++i) {
                p.inventory.setInventorySlotContents(i, new ItemStack(Items.DIAMOND, 64));
            }
            p.dropItem(new ItemStack(Items.EMERALD, 3), true);
            AxisAlignedBB near = new AxisAlignedBB(new BlockPos(hp)).grow(2.0);
            List<EntityItem> left = w.getEntitiesWithinAABB(EntityItem.class, near, e -> e.getItem().getItem() == Items.EMERALD);
            r.check(left.size() == 1 && left.get(0).getItem().getCount() == 3 && rw.getEntities(EntityItem.class, e -> !e.isDead).isEmpty(), T + "with a full bag it lies outside, where they went in (" + left.size() + ")");
            for (EntityItem e : left) {
                e.setDead();
            }
            p.inventory.clear();
            p.inventory.addItemStackToInventory(new ItemStack(Items.DIAMOND, 7));

            // outside the walls
            p.setPosition(40.0, StoryRoom.Y, 0.0);
            StoryRoom.watch(rw);
            r.check(in(p), T + "whoever slips through a wall is back at the door" + where(p));

            // out by the door, even with the story turned off meanwhile
            String rule = w.getGameRules().getString(Quests.RULE);
            w.getGameRules().setOrCreateGameRule(Quests.RULE, "false");
            Quests.act(q, Story.OP_LEAVE, "", 0);
            w.getGameRules().setOrCreateGameRule(Quests.RULE, rule);
            r.check(back(q, hq, -71.0f), T + "the door leads back to the very spot" + where(q));
            Quests.act(q, Story.OP_LEAVE, "", 0);
            r.check(back(q, hq, -71.0f), T + "and only from inside");

            // dying
            p.setHealth(0.0f);
            boolean alive = MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingDeathEvent(p, DamageSource.OUT_OF_WORLD)) && p.isEntityAlive() && p.getHealth() == p.getMaxHealth();
            home(p);
            r.check(alive && back(p, hp, 33.0f) && count(p) == 7, T + "whoever dies is back where they went in, with their things" + where(p));

            // logging out, being cut off, a crash: what is saved is a player inside
            StoryRoom.enter(p);
            NBTTagCompound file = new NBTTagCompound();
            boolean was2 = in(p);
            p.writeToNBT(file);
            p.world.removeEntityDangerously(p);
            Guest p2 = new Guest((WorldServer) p.world, "RoomA");
            p2.readFromNBT(file);
            StoryRoom.onLogin(new PlayerEvent.PlayerLoggedInEvent(p2));
            home(p2);
            r.check(was2 && back(p2, hp, 33.0f) && count(p2) == 7, T + "whoever leaves the game inside comes back outside" + where(p2));
            // the same, when the room's dimension could not be loaded and the game put them in the Overworld
            StoryRoom.enter(p2);
            p2.writeToNBT(file);
            p2.world.removeEntityDangerously(p2);
            Guest p3 = new Guest(w, "RoomA");
            p3.readFromNBT(file);
            p3.dimension = 0;
            StoryRoom.onLogin(new PlayerEvent.PlayerLoggedInEvent(p3));
            home(p3);
            r.check(back(p3, hp, 33.0f), T + "even if the room is gone by then" + where(p3));
            home(p3);
            r.check(back(p3, hp, 33.0f), T + "and once only");

            // the way back is gone, or built up
            StoryRoom.enter(p3);
            Story.data(p3).getCompoundTag("room").setInteger("dim", 98765);
            StoryRoom.leave(p3);
            r.check(p3.dimension == 0 && !StoryRoom.awaited(p3), T + "from a world that is no more they come to the spawn" + where(p3));
            p3.setPosition(hp.x, hp.y, hp.z);
            StoryRoom.enter(p3);
            w.setBlockState(o, Blocks.STONE.getDefaultState(), 2);
            w.setBlockState(o.up(), Blocks.STONE.getDefaultState(), 2);
            StoryRoom.leave(p3);
            r.check(p3.dimension == 0 && Math.abs(p3.posY - hp.y - 2.0) < 0.01, T + "somebody built there: they stand on top of it" + where(p3));
            w.setBlockToAir(o);
            w.setBlockToAir(o.up());

            // the moon turns red while they are in
            p3.setPosition(hp.x, hp.y, hp.z);
            p3.rotationYaw = 33.0f;
            StoryRoom.enter(p3);
            boolean there = in(p3);
            w.setWorldTime(day * 24000L + 14000L);
            StoryRoom.watch(rw);
            r.check(there && back(p3, hp, 33.0f), T + "a Blood Moon sends everybody out" + where(p3));
            w.setWorldTime(clock);
            for (EntityPlayer e : new EntityPlayer[]{p, p2, p3, q}) {
                e.world.removeEntityDangerously(e);
            }
            r.check(rw.playerEntities.isEmpty(), T + "nobody is left inside");
        } finally {
            w.setWorldTime(clock);
            w.setBlockState(sh, was, 2);
            StoryRoom.reset();
            if (clan != null) {
                Clans.data(w).clans.remove(clan.id);
                Clans.data(w).byPlayer.remove(p.getUniqueID().toString());
            }
            for (WorldServer x : w.getMinecraftServer().worlds) {
                for (Entity e : new java.util.ArrayList<Entity>(x.playerEntities)) {
                    if (e instanceof Guest) {
                        x.removeEntityDangerously(e);
                    }
                }
            }
        }
    }

    private static int count(EntityPlayer p) {
        int n = 0;
        for (ItemStack s : p.inventory.mainInventory) {
            n += s.getItem() == Items.DIAMOND ? s.getCount() : 0;
        }
        return n;
    }
}
