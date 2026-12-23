package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBoat;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.world.GetCollisionBoxesEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The Room of Ten Candles: one small place for the whole server, in a dimension of its own, reached from any Soul Shrine
 * once Nell has told of the red moon. The world only holds its shape, in barriers; each client draws the vault over it with
 * the candles of its own player ({@link StoryRoomClient}). Nothing can be built, broken, hurt or left there, and whoever
 * goes, dies, logs out or is cut off comes back to where they went in.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class StoryRoom {
    public static int ID = 78;
    public static DimensionType TYPE;
    /** The height of the floor one stands on. The middle is at 0.5, 0.5; forward, to the door, is south, right is west. */
    static final int Y = 64;
    /** Nell's chair beside the bier: right, forward, and the way it looks (0 = to the door). */
    static final double[] CHAIR = {1.75, 0.75};
    static final float CHAIR_YAW = 14.0f;
    static final double CANDLES = 5.0, ENTRY = 6.9, WALL = 8.3, OUTSIDE = 9.5;
    /** Ticks without a blow given or taken before somebody counts as out of a fight. */
    static final int REST = 200;
    private static final int LID = 9;
    private static final String HOME = "room";
    private static final Map<UUID, Integer> FOUGHT = new HashMap<UUID, Integer>();
    /** Players to be sent back on their next tick. */
    private static final Set<UUID> BACK = new HashSet<UUID>();
    private static final List<AxisAlignedBB> SOLID = new ArrayList<AxisAlignedBB>();

    static {
        for (int i = 0; i < 10; ++i) {
            double a = Math.PI * 2.0 * (i + 1) / 10.0, b = a + Math.PI / 10.0;
            solid(Math.sin(a) * CANDLES, Math.cos(a) * CANDLES, 0.33, 0.33, 0.98);
            solid(Math.sin(b) * 7.1, Math.cos(b) * 7.1, 0.45, 0.45, 5.0);
        }
        solid(0.0, 0.0, 0.5, 1.02, 0.42);
        solid(CHAIR[0], CHAIR[1], 0.24, 0.24, 0.48);
    }

    private StoryRoom() {
    }

    private static void solid(double right, double fwd, double halfR, double halfF, double high) {
        Vec3d c = at(right, 0.0, fwd);
        SOLID.add(new AxisAlignedBB(c.x - halfR, c.y, c.z - halfF, c.x + halfR, c.y + high, c.z + halfF));
    }

    /** A point of the room, as a place in its world. */
    static Vec3d at(double right, double up, double fwd) {
        return new Vec3d(0.5 - right, Y + up, 0.5 + fwd);
    }

    static Vec3d candle(int i) {
        double a = Math.PI * 2.0 * (i + 1) / 10.0;
        return at(Math.sin(a) * CANDLES, 1.0, Math.cos(a) * CANDLES);
    }

    public static void register() {
        ID = GateDimension.freeId("roomDimension", 78, "the Room of Ten Candles");
        TYPE = DimensionType.register("ua_room", "_ua_room", ID, Provider.class, false);
        DimensionManager.registerDimension(ID, TYPE);
    }

    public static boolean is(World w) {
        return w != null && w.provider.getDimension() == ID;
    }

    static void reset() {
        FOUGHT.clear();
        BACK.clear();
    }

    // ------------------------------------------------------------------------------------------ in and out

    private static MinecraftServer server(EntityPlayerMP p) {
        return p.world.getMinecraftServer();
    }

    /** What keeps the door shut for this player right now, or null. Whoever is inside is sent back when it happens. */
    static String shut(EntityPlayerMP p) {
        WorldServer ow = server(p).getWorld(0);
        return ZombieDirector.isBloodMoon(ow) ? "moon" : raided(p) ? "raid" : null;
    }

    /** Bandits on their way to the base of this player's clan. */
    private static boolean raided(EntityPlayerMP p) {
        Clans.Clan c = Clans.clanOf(p);
        WorldServer w = c == null || !c.hasBase ? null : DimensionManager.getWorld(c.dim);
        if (w == null) {
            return false;
        }
        for (Entity e : w.loadedEntityList) {
            if (e instanceof EntityBandit && e.isEntityAlive() && ((EntityBandit) e).raid.equals(c.id)) {
                return true;
            }
        }
        return false;
    }

    static boolean fighting(EntityPlayerMP p) {
        Integer at = FOUGHT.get(p.getUniqueID());
        int t = at == null ? -1 : server(p).getTickCounter() - at;
        return t >= 0 && t < REST || !p.world.getEntitiesWithinAABB(EntityLiving.class, p.getEntityBoundingBox().grow(48.0, 24.0, 48.0),
                e -> e instanceof IMob && e.isEntityAlive() && e.getAttackTarget() == p).isEmpty();
    }

    /** Why this player may not go in now, or null. */
    static String refuse(EntityPlayerMP p) {
        if (!Story.on(p.world) || !Story.seen(p, Story.MOON)) {
            return "early";
        }
        if (GateDimension.is(p.world) || !UABlock.near(p, ModItems.SHRINE, 7)) {
            return "shrine";
        }
        return fighting(p) ? "fight" : shut(p);
    }

    static void enter(EntityPlayerMP p) {
        if (is(p.world) || !p.isEntityAlive() || p.isSpectator()) {
            return;
        }
        String no = refuse(p);
        if (no != null) {
            SkillNet.NET.sendTo(SkillNet.MsgStory.no(no), p);
            return;
        }
        WorldServer w = server(p).getWorld(ID);
        if (w == null) {
            return;
        }
        build(w);
        NBTTagCompound o = new NBTTagCompound();
        o.setInteger("dim", p.dimension);
        o.setDouble("x", p.posX);
        o.setDouble("y", p.posY);
        o.setDouble("z", p.posZ);
        o.setFloat("yaw", p.rotationYaw);
        o.setFloat("pitch", p.rotationPitch);
        Story.data(p).setTag(HOME, o);
        p.closeScreen();
        p.rotationPitch = 0.0f;
        place(p);
        Fx.sound(p, "minecraft:block.wooden_door.close", 0.5f, 0.6f);
    }

    /** Just inside the door, looking at the candles. */
    private static void place(EntityPlayerMP p) {
        Vec3d v = at(0.75, 0.0, ENTRY);
        GateDimension.send(p, ID, v.x, v.y, v.z, 172.0f);
    }

    static boolean awaited(EntityPlayer p) {
        return Story.data(p).hasKey(HOME);
    }

    /** Back to the very spot they went in from; to the world spawn if that world is no more. */
    static void leave(EntityPlayerMP p) {
        NBTTagCompound d = Story.data(p), o = d.getCompoundTag(HOME);
        BACK.remove(p.getUniqueID());
        if (!is(p.world) && !d.hasKey(HOME)) {
            return;
        }
        d.removeTag(HOME);
        int dim = o.getInteger("dim");
        if (!o.hasKey("x") || dim == ID || !DimensionManager.isDimensionRegistered(dim) || server(p).getWorld(dim) == null) {
            WorldServer ow = server(p).getWorld(0);
            BlockPos s = ow.getTopSolidOrLiquidBlock(ow.getSpawnPoint());
            GateDimension.send(p, 0, s.getX() + 0.5, s.getY(), s.getZ() + 0.5, p.rotationYaw);
            return;
        }
        p.rotationPitch = o.getFloat("pitch");
        WorldServer w = server(p).getWorld(dim);
        double x = o.getDouble("x"), y = o.getDouble("y"), z = o.getDouble("z");
        // somebody may have built there meanwhile
        w.getChunkFromBlockCoords(new BlockPos(x, y, z));
        for (int i = 0; i < 24 && !w.getCollisionBoxes(null, new AxisAlignedBB(x - 0.2, y + 0.1, z - 0.2, x + 0.2, y + 1.7, z + 0.2)).isEmpty(); ++i) {
            y = Math.floor(y) + 1.0;
        }
        GateDimension.send(p, dim, x, y, z, o.getFloat("yaw"));
        Fx.sound(p, "minecraft:block.wooden_door.close", 0.5f, 0.6f);
    }

    /** Puts the shape of the room there, or back as it was. Returns how many blocks were wrong. */
    static int build(WorldServer w) {
        int n = 0;
        for (int x = -10; x <= 10; ++x) {
            for (int z = -10; z <= 10; ++z) {
                double d = Math.hypot(x, z);
                for (int u = -1; u <= LID; ++u) {
                    IBlockState s = (d < OUTSIDE && (u < 0 || u == LID || d >= WALL) ? Blocks.BARRIER : Blocks.AIR).getDefaultState();
                    BlockPos b = new BlockPos(x, Y + u, z);
                    if (w.getBlockState(b) != s) {
                        w.setBlockState(b, s, 2);
                        ++n;
                    }
                }
            }
        }
        return n;
    }

    static boolean inside(double x, double y, double z) {
        return Math.hypot(x - 0.5, z - 0.5) < WALL + 0.8 && y > Y - 1.0 && y < Y + LID;
    }

    /** The only one who is always there. */
    static EntityNell nell(World w) {
        for (Entity e : w.loadedEntityList) {
            if (e instanceof EntityNell && !e.isDead) {
                return (EntityNell) e;
            }
        }
        return null;
    }

    /** Looks after the room: Nell in her chair, nobody outside the walls, nobody left when the door must be shut. */
    static void watch(WorldServer w) {
        if (w.playerEntities.isEmpty()) {
            return;
        }
        if (nell(w) == null) {
            EntityNell n = new EntityNell(w);
            Vec3d v = at(CHAIR[0], 0.0, CHAIR[1]);
            n.setLocationAndAngles(v.x, v.y, v.z, CHAIR_YAW, 0.0f);
            n.rotationYawHead = n.renderYawOffset = CHAIR_YAW;
            w.spawnEntity(n);
        }
        for (EntityPlayer e : new ArrayList<EntityPlayer>(w.playerEntities)) {
            if (!(e instanceof EntityPlayerMP)) {
                continue;
            }
            EntityPlayerMP p = (EntityPlayerMP) e;
            String no = shut(p);
            if (no != null) {
                p.sendMessage(new TextComponentTranslation("story.undyingarcana.room.out." + no));
                leave(p);
            } else if (!inside(p.posX, p.posY, p.posZ)) {
                place(p);
            }
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        if (e.phase == TickEvent.Phase.END && !e.world.isRemote && is(e.world) && e.world.getTotalWorldTime() % 10L == 0L) {
            watch((WorldServer) e.world);
        }
    }

    /** Nobody stays there while they are away: whoever left the game inside, in whatever way, comes back outside. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP && (e.player.dimension == ID || awaited(e.player))) {
            BACK.add(e.player.getUniqueID());
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && !BACK.isEmpty() && e.player instanceof EntityPlayerMP && BACK.contains(e.player.getUniqueID())) {
            leave((EntityPlayerMP) e.player);
        }
    }

    /** Moved out by something else, a command for one: then that is where they are now. */
    @SubscribeEvent
    public static void onChanged(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.fromDim == ID && e.toDim != ID) {
            Story.data(e.player).removeTag(HOME);
        }
    }

    // ------------------------------------------------------------------------------------------ peace

    /** Remembers who gave or took a blow, anywhere. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase v = e.getEntityLiving();
        Entity by = e.getSource().getTrueSource();
        if (v.world.isRemote || e.getAmount() <= 0.0f || by == v || !(by instanceof EntityLivingBase)) {
            return;
        }
        if (v instanceof EntityPlayerMP) {
            FOUGHT.put(v.getUniqueID(), server((EntityPlayerMP) v).getTickCounter());
        }
        if (by instanceof EntityPlayerMP && (v instanceof IMob || v instanceof EntityPlayer)) {
            FOUGHT.put(by.getUniqueID(), server((EntityPlayerMP) by).getTickCounter());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent e) {
        if (is(e.getEntity().world) && e.getSource() != DamageSource.OUT_OF_WORLD) {
            e.setCanceled(true);
        }
    }

    /** Nobody dies in there, not even by a command: they are back outside, whole and with their things. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntityLiving() instanceof EntityPlayerMP && is(e.getEntity().world)) {
            e.setCanceled(true);
            e.getEntityLiving().setHealth(e.getEntityLiving().getMaxHealth());
            BACK.add(e.getEntityLiving().getUniqueID());
        }
    }

    // ------------------------------------------------------------------------------------------ nothing changes, nothing stays

    @SubscribeEvent
    public static void onBoxes(GetCollisionBoxesEvent e) {
        if (is(e.getWorld())) {
            for (AxisAlignedBB b : SOLID) {
                if (b.intersects(e.getAabb())) {
                    e.getCollisionBoxesList().add(b);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (is(e.getWorld())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlace(BlockEvent.PlaceEvent e) {
        if (is(e.getWorld())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBucket(FillBucketEvent e) {
        if (is(e.getWorld())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        if (is(e.getWorld())) {
            e.setUseBlock(Event.Result.DENY);
            e.setUseItem(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem e) {
        Item i = e.getItemStack().getItem();
        if (is(e.getWorld()) && (i instanceof ItemBoat || i instanceof ItemBucket || i instanceof ItemMonsterPlacer || i == net.minecraft.init.Items.ENDER_PEARL)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplode(ExplosionEvent.Detonate e) {
        if (is(e.getWorld())) {
            e.getAffectedBlocks().clear();
            e.getAffectedEntities().clear();
        }
    }

    @SubscribeEvent
    public static void onSpawnPoint(PlayerSetSpawnEvent e) {
        if (is(e.getEntityPlayer().world)) {
            e.setCanceled(true);
        }
    }

    /** What is thrown down goes back into the bag, or to where its owner went in from. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onToss(ItemTossEvent e) {
        if (!is(e.getPlayer().world) || e.getPlayer().world.isRemote) {
            return;
        }
        e.setCanceled(true);
        ItemStack s = e.getEntityItem().getItem();
        if (!e.getPlayer().inventory.addItemStackToInventory(s) && !s.isEmpty()) {
            NBTTagCompound o = Story.data(e.getPlayer()).getCompoundTag(HOME);
            WorldServer w = e.getPlayer().world.getMinecraftServer().getWorld(o.getInteger("dim"));
            if (w == null || !o.hasKey("x")) {
                e.setCanceled(false);
                return;
            }
            w.getChunkFromBlockCoords(new BlockPos(o.getDouble("x"), o.getDouble("y"), o.getDouble("z")));
            w.spawnEntity(new EntityItem(w, o.getDouble("x"), o.getDouble("y") + 0.5, o.getDouble("z"), s));
        }
        if (e.getPlayer() instanceof EntityPlayerMP) {
            ((EntityPlayerMP) e.getPlayer()).sendContainerToPlayer(e.getPlayer().inventoryContainer);
        }
    }

    /** Only people come in here, and Nell. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onJoin(EntityJoinWorldEvent e) {
        Entity n = e.getEntity();
        if (!e.getWorld().isRemote && is(e.getWorld()) && (n instanceof EntityLivingBase && !(n instanceof EntityPlayer) && !(n instanceof EntityNell)
                || n instanceof EntityHanging || n instanceof EntityBoat || n instanceof EntityMinecart || n instanceof EntityTNTPrimed || n instanceof EntityEnderCrystal)) {
            n.setDead();
            e.setCanceled(true);
        }
    }

    /** Like the world of the gates, but with a glow in the air: what stands there is lit by candles the world does not know of. */
    public static class Provider extends GateDimension.Provider {
        @Override
        public DimensionType getDimensionType() {
            return TYPE;
        }

        @Override
        public boolean canDropChunk(int x, int z) {
            return true;
        }

        @Override
        protected void generateLightBrightnessTable() {
            for (int i = 0; i <= 15; ++i) {
                float f = 1.0f - i / 15.0f;
                this.lightBrightnessTable[i] = (1.0f - f) / (f * 3.0f + 1.0f) * 0.55f + 0.45f;
            }
        }

        @Override
        public BlockPos getSpawnPoint() {
            return new BlockPos(0, Y, 6);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public Vec3d getFogColor(float angle, float pt) {
            return new Vec3d(0.11, 0.04, 0.05);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public Vec3d getSkyColor(Entity camera, float pt) {
            return new Vec3d(0.11, 0.04, 0.11);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean doesXZShowFog(int x, int z) {
            return false;
        }
    }
}
