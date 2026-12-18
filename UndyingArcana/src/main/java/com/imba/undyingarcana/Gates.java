package com.imba.undyingarcana;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemFireball;
import net.minecraft.item.ItemFlintAndSteel;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.play.server.SPacketTitle;
import net.minecraft.scoreboard.IScoreCriteria;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Gate dungeons: gates open in the Overworld (wild ones on their own, private ones from a Gate Key). Walking in takes
 * the party to a dungeon built for that run in the gate dimension: rooms that seal until cleared, a boss, a reward.
 * Wild gates left alone break open and spill their monsters, then their boss, into the Overworld.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class Gates {
    static final Logger LOG = LogManager.getLogger("UndyingArcana-Gates");
    static final int BUILDING = 0, OPEN = 1, SEALED = 2, CLEARED = 3, FAILED = 4;
    static final String[] STATE = {"opening", "open", "sealed", "cleared", "failed"};
    /** Time the dungeon builder may take each tick (block light is worked out per block, so count time, not blocks). */
    static final long BUILD_NANOS = 8000000L;
    /** Longest build tick so far, for the selftest. */
    static long buildPeakNanos;
    /** Build ticks over 20 ms so far, for the selftest. */
    static int buildSlowTicks;
    static final int ENTRY_TICKS = 600;
    static final int CLEARED_TICKS = 3600;
    static final int EMPTY_TICKS = 2400;
    static final String TAG = "ua_gate";
    static final String[] LS_BOSS = {"undying_king", "bone_colossus", "plague_mother", "mirror_lich", "frost_lich", "infernal_brute", "thunder_warden", "void_stalker"};
    static final int[] F_BOSS = {EntityFaction.PRIEST, EntityFaction.BEARER, EntityFaction.BOAR, EntityFaction.MAGE, -1, -1, -1, -1};
    static final double[] LS_HP = {0.3, 0.4, 0.55, 0.75, 1.0, 1.5};
    static final double[] LS_DMG = {-0.5, -0.4, -0.25, -0.1, 0.0, 0.25};
    static final double[] F_HP = {0.5, 0.7, 1.0, 1.4, 2.0, 3.0};
    static final UUID HP_ID = UUID.fromString("7c1f5f9e-4b0a-4c55-9a43-2f0d4b6c6a11");
    static final UUID DMG_ID = UUID.fromString("7c1f5f9e-4b0a-4c55-9a43-2f0d4b6c6a12");

    static final Map<Integer, Run> RUNS = new LinkedHashMap<Integer, Run>();
    static final ArrayDeque<GateBuilder.Put> CLEARING = new ArrayDeque<GateBuilder.Put>();
    static final List<Integer> CLEARING_SLOTS = new ArrayList<Integer>();
    static final Map<UUID, Long> ENTER_CD = new HashMap<UUID, Long>();
    static final Map<UUID, NBTTagCompound> KEEP = new HashMap<UUID, NBTTagCompound>();
    static final Map<UUID, List<ItemStack>> KEEP_EXTRA = new HashMap<UUID, List<ItemStack>>();
    static final Set<UUID> SEND_HOME = new HashSet<UUID>();
    static final Map<Integer, List<EntityLiving>> BREAK_MOBS = new HashMap<Integer, List<EntityLiving>>();
    static final Map<Integer, Integer> BREAK_BOSS_MISSING = new HashMap<Integer, Integer>();
    /** Self-test players (FakePlayers are not in the player list): they count as online when their UUID is a member. */
    static final List<EntityPlayerMP> TESTERS = new ArrayList<EntityPlayerMP>();
    static int nextRun = 1;
    static final Random RAND = new Random();

    private Gates() {
    }

    // ------------------------------------------------------------------ balance helpers

    static int cap(int rank) {
        int[] a = Balance.get().gateParty;
        return a != null && a.length > rank ? a[rank] : new int[]{3, 4, 4, 5, 6, 6}[rank];
    }

    static int minutes(int rank) {
        int[] a = Balance.get().gateMinutes;
        return a != null && a.length > rank ? a[rank] : new int[]{10, 12, 15, 18, 22, 30}[rank];
    }

    static int breakDays(int rank) {
        int[] a = Balance.get().gateBreakDays;
        return a != null && a.length > rank ? a[rank] : new int[]{5, 4, 3, 3, 2, 2}[rank];
    }

    static double rankHp(int rank) {
        float[] a = Balance.get().gateHealth;
        return a != null && a.length > rank ? a[rank] : new double[]{1.0, 1.4, 2.0, 2.8, 4.0, 6.0}[rank];
    }

    static int coins(int rank) {
        int[] a = Balance.get().gateCoins;
        return a != null && a.length > rank ? a[rank] : new int[]{20, 40, 70, 110, 170, 260}[rank];
    }

    static MinecraftServer server() {
        return FMLCommonHandler.instance().getMinecraftServerInstance();
    }

    static long now() {
        MinecraftServer s = server();
        return s == null ? 0L : s.getWorld(0).getTotalWorldTime();
    }

    static WorldServer gateWorld() {
        MinecraftServer s = server();
        return s == null ? null : s.getWorld(GateDimension.ID);
    }

    /** Marks the gate dimension keep-loaded and loads it immediately if Forge already unloaded it. */
    static WorldServer ensureGateWorld() {
        DimensionManager.keepDimensionLoaded(GateDimension.ID, true);
        return gateWorld();
    }

    // ------------------------------------------------------------------ saved data

    /** A gate standing in the Overworld. */
    static final class Gate {
        int id, rank, theme;
        long seed;
        int x, y, z, axis;
        boolean key;
        String owner = "";
        long createdDay, createdTime, cooldownUntil, nextWave;
        boolean broken;
        int breakWave;
        String bossUuid = "";
        NBTTagList under = new NBTTagList();

        NBTTagCompound write() {
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("id", this.id);
            t.setInteger("rank", this.rank);
            t.setInteger("theme", this.theme);
            t.setLong("seed", this.seed);
            t.setInteger("x", this.x);
            t.setInteger("y", this.y);
            t.setInteger("z", this.z);
            t.setInteger("axis", this.axis);
            t.setBoolean("key", this.key);
            t.setString("owner", this.owner);
            t.setLong("day", this.createdDay);
            t.setLong("time", this.createdTime);
            t.setLong("cd", this.cooldownUntil);
            t.setLong("wave", this.nextWave);
            t.setBoolean("broken", this.broken);
            t.setInteger("bw", this.breakWave);
            t.setString("boss", this.bossUuid);
            t.setTag("under", this.under);
            return t;
        }

        static Gate read(NBTTagCompound t) {
            Gate g = new Gate();
            g.id = t.getInteger("id");
            g.rank = t.getInteger("rank");
            g.theme = t.getInteger("theme");
            g.seed = t.getLong("seed");
            g.x = t.getInteger("x");
            g.y = t.getInteger("y");
            g.z = t.getInteger("z");
            g.axis = t.getInteger("axis");
            g.key = t.getBoolean("key");
            g.owner = t.getString("owner");
            g.createdDay = t.getLong("day");
            g.createdTime = t.getLong("time");
            g.cooldownUntil = t.getLong("cd");
            g.nextWave = t.getLong("wave");
            g.broken = t.getBoolean("broken");
            g.breakWave = t.getInteger("bw");
            g.bossUuid = t.getString("boss");
            g.under = t.getTagList("under", Constants.NBT.TAG_INT);
            return g;
        }

        BlockPos pos() {
            return new BlockPos(this.x, this.y, this.z);
        }

        /** Frame cells (5 wide, 6 high ring) and portal cells (3 wide, 4 high) of the standing gate. */
        List<BlockPos> frame() {
            List<BlockPos> out = new ArrayList<BlockPos>();
            for (int a = -2; a <= 2; ++a) {
                for (int dy = -1; dy <= 4; ++dy) {
                    if (Math.abs(a) == 2 || dy == -1 || dy == 4) {
                        out.add(this.axis == 0 ? new BlockPos(this.x + a, this.y + dy, this.z) : new BlockPos(this.x, this.y + dy, this.z + a));
                    }
                }
            }
            return out;
        }

        List<BlockPos> face() {
            List<BlockPos> out = new ArrayList<BlockPos>();
            for (int a = -1; a <= 1; ++a) {
                for (int dy = 0; dy <= 3; ++dy) {
                    out.add(this.axis == 0 ? new BlockPos(this.x + a, this.y + dy, this.z) : new BlockPos(this.x, this.y + dy, this.z + a));
                }
            }
            return out;
        }
    }

    public static class Data extends WorldSavedData {
        final Map<Integer, Gate> gates = new LinkedHashMap<Integer, Gate>();
        final Map<Integer, List<int[]>> slotBoxes = new HashMap<Integer, List<int[]>>();
        int nextId = 1;
        int nextSlot;
        long lastWild;

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound t) {
            this.gates.clear();
            this.slotBoxes.clear();
            this.nextId = Math.max(1, t.getInteger("next"));
            this.nextSlot = t.getInteger("slot");
            this.lastWild = t.getLong("wild");
            NBTTagList l = t.getTagList("gates", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < l.tagCount(); ++i) {
                Gate g = Gate.read(l.getCompoundTagAt(i));
                this.gates.put(g.id, g);
            }
            NBTTagList s = t.getTagList("slots", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < s.tagCount(); ++i) {
                NBTTagCompound c = s.getCompoundTagAt(i);
                List<int[]> boxes = new ArrayList<int[]>();
                NBTTagList bl = c.getTagList("b", Constants.NBT.TAG_INT_ARRAY);
                for (int j = 0; j < bl.tagCount(); ++j) {
                    boxes.add(bl.getIntArrayAt(j));
                }
                this.slotBoxes.put(c.getInteger("s"), boxes);
            }
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound t) {
            t.setInteger("next", this.nextId);
            t.setInteger("slot", this.nextSlot);
            t.setLong("wild", this.lastWild);
            NBTTagList l = new NBTTagList();
            for (Gate g : this.gates.values()) {
                l.appendTag(g.write());
            }
            t.setTag("gates", l);
            NBTTagList s = new NBTTagList();
            for (Map.Entry<Integer, List<int[]>> e : this.slotBoxes.entrySet()) {
                NBTTagCompound c = new NBTTagCompound();
                c.setInteger("s", e.getKey());
                NBTTagList bl = new NBTTagList();
                for (int[] b : e.getValue()) {
                    bl.appendTag(new net.minecraft.nbt.NBTTagIntArray(b));
                }
                c.setTag("b", bl);
                s.appendTag(c);
            }
            t.setTag("slots", s);
            return t;
        }
    }

    static Data data() {
        World w = server().getWorld(0);
        Data d = (Data) w.getMapStorage().getOrLoadData(Data.class, "ua_gates");
        if (d == null) {
            d = new Data("ua_gates");
            w.getMapStorage().setData("ua_gates", d);
        }
        return d;
    }

    // ------------------------------------------------------------------ runs (kept in memory: a restart fails every run)

    static final class RoomRun {
        int state;
        int wave, waves;
        long next;
        final List<EntityLiving> mobs = new ArrayList<EntityLiving>();
        EntityLiving boss;
        EntityLiving leader;
        final List<net.minecraft.entity.item.EntityEnderCrystal> crystals = new ArrayList<net.minecraft.entity.item.EntityEnderCrystal>();
        boolean hadCrystals;
        int[] order;
        int step;
        long showAt;
        int shown = 4;
        final Set<UUID> rested = new HashSet<UUID>();
        final Set<UUID> boonClaimed = new HashSet<UUID>();
        int[] armed;
        long trapAt;
        boolean mimic;
        boolean cursedTriggered;
        boolean cursedActive;
        boolean secretOpened;
        // New Trap & Puzzle & Peddler state
        int laserLevers;
        float laserAngle;
        int collapseSeals;
        final Map<BlockPos, Long> crumbling = new HashMap<BlockPos, Long>();
        final Map<BlockPos, Long> collapsed = new HashMap<BlockPos, Long>();
        int lightsMask;
        int lightsInitial;
        int[] pairColors;
        int pairMatched;
        int pairPickA = -1;
        int pairPickB = -1;
        long pairHideAt;
        int pairMisses;
        final Map<UUID, Integer> peddlerBought = new HashMap<UUID, Integer>();
        final Map<UUID, Long> peddlerConfirm = new HashMap<UUID, Long>();
    }

    static final class Run {
        int id, slot;
        Gate gate;
        BlockPos origin;
        GateLayout layout;
        RoomRun[] rooms;
        int[] mutators = new int[0];
        final Map<UUID, List<Integer>> boons = new HashMap<UUID, List<Integer>>();
        /** Boons offered and not picked yet, oldest first. */
        final Map<UUID, ArrayDeque<GateBoons.Offer>> pendingBoon = new HashMap<UUID, ArrayDeque<GateBoons.Offer>>();
        final Set<UUID> phoenixUsed = new HashSet<UUID>();
        int state;
        final Set<UUID> members = new LinkedHashSet<UUID>();
        final List<UUID> waiting = new ArrayList<UUID>();
        long started, openUntil, deadline, endAt, lastInside;
        int party = 1, cleared;
        boolean tower;
        int towerFloor;
        int bankedCoins, bankedShards, bankedCores, bankedEssence, bankedFloors;
        BlockPos ascendPad, extractPad, towerShrinePos;
        final ArrayDeque<GateBuilder.Put> queue = new ArrayDeque<GateBuilder.Put>();

        String theme() {
            return GateBuilder.THEME[this.gate.theme];
        }

        int roomAt(double x, double y, double z) {
            for (int i = 0; i < this.layout.rooms.size(); ++i) {
                if (GateBuilder.inside(this.origin, this.layout.rooms.get(i), x, y, z)) {
                    return i;
                }
            }
            return -1;
        }

        /** True when the point lies in this run's slot. */
        boolean inSlot(double x, double z) {
            int lo = this.slot * GateBuilder.SLOT_W;
            return x >= lo && x < lo + GateBuilder.SLOT_W && Math.abs(z) < GateBuilder.SLOT_W / 2;
        }

        List<EntityPlayerMP> inside() {
            List<EntityPlayerMP> out = new ArrayList<EntityPlayerMP>();
            for (EntityPlayerMP p : this.online()) {
                if (p.dimension == GateDimension.ID && GateDimension.is(p.world) && this.inSlot(p.posX, p.posZ)) {
                    out.add(p);
                }
            }
            return out;
        }

        /** Members who are online (self-test players included). */
        List<EntityPlayerMP> online() {
            List<EntityPlayerMP> out = new ArrayList<EntityPlayerMP>();
            MinecraftServer s = server();
            if (s == null) {
                return out;
            }
            for (UUID u : this.members) {
                EntityPlayerMP p = s.getPlayerList().getPlayerByUUID(u);
                if (p == null) {
                    for (EntityPlayerMP t : TESTERS) {
                        if (t.getUniqueID().equals(u) && !t.isDead && t.world == s.getWorld(t.dimension)) {
                            p = t;
                        }
                    }
                }
                if (p != null) {
                    out.add(p);
                }
            }
            return out;
        }

        boolean live() {
            return this.state == OPEN || this.state == SEALED;
        }
    }

    static Run runOf(Gate g) {
        for (Run r : RUNS.values()) {
            if (r.gate.id == g.id) {
                return r;
            }
        }
        return null;
    }

    /** The run a player belongs to (any state but failed). */
    static Run runOfMember(UUID u) {
        for (Run r : RUNS.values()) {
            if (r.members.contains(u) && r.state != FAILED) {
                return r;
            }
        }
        return null;
    }

    static Run runAt(double x, double z) {
        for (Run r : RUNS.values()) {
            if (r.inSlot(x, z)) {
                return r;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ gates in the Overworld

    static Gate gateAt(World w, BlockPos pos) {
        if (w.provider.getDimension() != 0) {
            return null;
        }
        for (Gate g : data().gates.values()) {
            if (Math.abs(g.x - pos.getX()) <= 2 && Math.abs(g.z - pos.getZ()) <= 2 && Math.abs(g.y - pos.getY()) <= 5) {
                return g;
            }
        }
        return null;
    }

    static Gate nearest(World w, double x, double z) {
        if (w.isRemote || w.provider.getDimension() != 0) {
            return null;
        }
        Gate best = null;
        double bd = Double.MAX_VALUE;
        for (Gate g : data().gates.values()) {
            double d = (g.x - x) * (g.x - x) + (g.z - z) * (g.z - z);
            if (d < bd) {
                bd = d;
                best = g;
            }
        }
        return best;
    }

    static int wildCount() {
        int n = 0;
        for (Gate g : data().gates.values()) {
            if (!g.key) {
                ++n;
            }
        }
        return n;
    }

    /** Builds the gate's frame and face in the Overworld, remembering what was there. */
    static void raise(World w, Gate g) {
        g.under = new NBTTagList();
        List<BlockPos> all = new ArrayList<BlockPos>(g.frame());
        all.addAll(g.face());
        for (BlockPos p : all) {
            g.under.appendTag(new net.minecraft.nbt.NBTTagInt(net.minecraft.block.Block.getStateId(w.getBlockState(p))));
        }
        for (BlockPos p : g.frame()) {
            w.setBlockState(p, GateBlocks.FRAME.getDefaultState(), 2);
        }
        IBlockState face = GateBlocks.PORTAL.getDefaultState().withProperty(GateBlocks.Portal.RANK, g.rank);
        for (BlockPos p : g.face()) {
            w.setBlockState(p, face, 2);
        }
    }

    /** Takes the gate down and puts back what stood there (portal cells become air). */
    static void lower(World w, Gate g) {
        List<BlockPos> all = new ArrayList<BlockPos>(g.frame());
        all.addAll(g.face());
        for (int i = 0; i < all.size(); ++i) {
            BlockPos p = all.get(i);
            IBlockState old = i < g.under.tagCount() ? net.minecraft.block.Block.getStateById(((net.minecraft.nbt.NBTTagInt) g.under.get(i)).getInt()) : Blocks.AIR.getDefaultState();
            if (old.getBlock() == GateBlocks.PORTAL || old.getBlock() == GateBlocks.FRAME || old.getBlock().hasTileEntity(old)) {
                old = Blocks.AIR.getDefaultState();
            }
            w.setBlockState(p, old, 3);
        }
    }

    static void removeGate(Gate g, String why) {
        World w = server().getWorld(0);
        lower(w, g);
        Data d = data();
        d.gates.remove(g.id);
        d.markDirty();
        BREAK_MOBS.remove(g.id);
        if (w instanceof WorldServer) {
            syncOverworldGates((WorldServer) w);
        }
        if (why != null) {
            near(w, g.pos(), 64.0, why);
        }
    }

    static void near(World w, BlockPos at, double r, String msg) {
        for (EntityPlayer p : w.playerEntities) {
            if (p.getDistanceSq(at) <= r * r) {
                p.sendMessage(new TextComponentString(msg));
            }
        }
    }

    static void all(String msg) {
        MinecraftServer s = server();
        if (s != null) {
            for (EntityPlayerMP p : s.getPlayerList().getPlayers()) {
                p.sendMessage(new TextComponentString(msg));
            }
        }
    }

    /** Can a gate stand with its base here? Fills in y. Null when the ground is not right. */
    /** Why the last site() call said no (for the selftest). */
    static String siteWhy = "";

    static Gate site(World w, int x, int z, int axis, boolean wild) {
        BlockPos top = w.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
        siteWhy = "";
        if (top.getY() < 3 || top.getY() > 240) {
            siteWhy = "height " + top.getY();
            return null;
        }
        if (w.getBlockState(top).getMaterial().isLiquid() || w.getBlockState(top.down()).getMaterial().isLiquid()) {
            siteWhy = "liquid at " + top;
            return null;
        }
        Biome b = w.getBiome(top);
        if (wild && (BiomeDictionary.hasType(b, BiomeDictionary.Type.OCEAN) || BiomeDictionary.hasType(b, BiomeDictionary.Type.RIVER))) {
            siteWhy = "water biome";
            return null;
        }
        Gate g = new Gate();
        g.x = x;
        g.y = top.getY();
        g.z = z;
        g.axis = axis;
        for (int a = -2; a <= 2; ++a) {
            BlockPos col = axis == 0 ? new BlockPos(x + a, 0, z) : new BlockPos(x, 0, z + a);
            int h = w.getTopSolidOrLiquidBlock(col).getY();
            if (Math.abs(h - g.y) > 1) {
                siteWhy = "uneven: " + h + " vs " + g.y + " at " + col.getX() + "," + col.getZ();
                return null;
            }
        }
        for (BlockPos p : g.face()) {
            IBlockState s = w.getBlockState(p);
            if (!s.getBlock().isReplaceable(w, p) && !s.getBlock().isAir(s, w, p)) {
                siteWhy = "blocked by " + s + " at " + p;
                return null;
            }
        }
        for (BlockPos p : g.frame()) {
            if (w.getTileEntity(p) != null) {
                siteWhy = "tile entity at " + p;
                return null;
            }
        }
        return g;
    }

    static Gate create(World w, Gate site, int rank, int theme, boolean key, String owner) {
        Data d = data();
        site.id = d.nextId++;
        site.rank = Math.max(0, Math.min(5, rank));
        site.theme = Math.max(0, Math.min(GateBuilder.THEME.length - 1, theme));
        site.seed = w.rand.nextLong();
        site.key = key;
        site.owner = owner == null ? "" : owner;
        site.createdDay = w.getWorldTime() / 24000L;
        site.createdTime = w.getTotalWorldTime();
        raise(w, site);
        d.gates.put(site.id, site);
        d.markDirty();
        Fx.sendFar(w, Fx.v(Fx.PILLAR, 3), GateBlocks.RANK_EL[site.rank], site.x + 0.5, site.y, site.z + 0.5, 0.0, 1.0, 0.0, 40.0, 5.0, 60, -1, 160.0);
        Fx.sound(w, site.x + 0.5, site.y + 1, site.z + 0.5, ModSounds.id("gate_open"), 1.1f, 1.15f - site.rank * 0.07f);
        if (w instanceof WorldServer) {
            syncOverworldGates((WorldServer) w);
        }
        return site;
    }

    /** Rank of a new wild gate: early weeks give E and D, later weeks C to S. */
    static int rollRank(World w, Random r) {
        long wk = EntityUAZombie.week(w);
        int[] weight = {
            (int) Math.max(1, 10 - 2 * wk), 6, (int) (2 * wk), (int) Math.max(0, 3 * wk - 6), (int) Math.max(0, 2 * wk - 8), (int) Math.max(0, wk - 6)};
        int total = 0;
        for (int x : weight) {
            total += x;
        }
        int roll = r.nextInt(total);
        for (int i = 0; i < weight.length; ++i) {
            roll -= weight[i];
            if (roll < 0) {
                return i;
            }
        }
        return 0;
    }

    static Gate spawnWild(World w, EntityPlayer near, int rank, int theme) {
        for (int tries = 0; tries < 16; ++tries) {
            double ang = w.rand.nextDouble() * Math.PI * 2.0;
            double dist = 60.0 + w.rand.nextDouble() * 90.0;
            int x = MathHelper.floor(near.posX + Math.cos(ang) * dist);
            int z = MathHelper.floor(near.posZ + Math.sin(ang) * dist);
            BlockPos p = new BlockPos(x, 64, z);
            if (!w.isAreaLoaded(p, 8) || Clans.baseAt(w, p) != null) {
                continue;
            }
            boolean crowded = false;
            for (Gate o : data().gates.values()) {
                if ((o.x - x) * (o.x - x) + (o.z - z) * (o.z - z) < 48 * 48) {
                    crowded = true;
                }
            }
            if (crowded) {
                continue;
            }
            Gate s = site(w, x, z, w.rand.nextInt(2), true);
            if (s == null) {
                continue;
            }
            Gate g = create(w, s, rank, theme, false, "");
            for (EntityPlayer o : w.playerEntities) {
                double dx = g.x - o.posX;
                double dz = g.z - o.posZ;
                if (dx * dx + dz * dz > 256 * 256) {
                    continue;
                }
                o.sendMessage(new TextComponentString("§b✦ A rank " + GateBlocks.rank(g.rank) + "§b gate tears open "
                        + (int) Math.sqrt(dx * dx + dz * dz) + " blocks " + compass(dx, dz) + " §7(" + GateBuilder.THEME[g.theme] + ")"));
            }
            return g;
        }
        return null;
    }

    static String compass(double dx, double dz) {
        String[] n = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
        double ang = Math.toDegrees(Math.atan2(-dx, dz));
        return n[Math.floorMod(Math.round((float) (ang / 45.0)), 8)];
    }

    /** Opens a private gate in front of the player. Returns an error, or null when it opened. */
    static String openKeyGate(EntityPlayerMP p, int rank) {
        World w = p.world;
        if (!Balance.get().gates) {
            return "Gates are turned off on this server.";
        }
        if (w.provider.getDimension() != 0) {
            return "A gate can only be torn open in the Overworld.";
        }
        for (Gate g : data().gates.values()) {
            if (g.key && g.owner.equals(p.getUniqueID().toString())) {
                return "You already hold a gate open (at " + g.x + ", " + g.z + ").";
            }
        }
        EnumFacing f = p.getHorizontalFacing();
        BlockPos at = new BlockPos(p).offset(f, 3);
        Clans.Clan base = Clans.baseAt(w, at);
        if (base != null && !Clans.friendlyTo(p, base.id)) {
            return "You cannot open a gate inside another clan's base.";
        }
        for (Gate o : data().gates.values()) {
            if ((o.x - at.getX()) * (o.x - at.getX()) + (o.z - at.getZ()) * (o.z - at.getZ()) < 16 * 16) {
                return "Another gate stands too close.";
            }
        }
        Gate s = site(w, at.getX(), at.getZ(), f.getAxis() == EnumFacing.Axis.Z ? 0 : 1, false);
        if (s == null || Math.abs(s.y - at.getY()) > 3) {
            return "Find open, level ground (5 wide, 5 high) in front of you.";
        }
        Gate g = create(w, s, rank, w.rand.nextInt(GateBuilder.THEME.length), true, p.getUniqueID().toString());
        p.sendMessage(new TextComponentString("§bThe key turns: a rank " + GateBlocks.rank(g.rank) + "§b gate opens §7(" + GateBuilder.THEME[g.theme]
                + "). Up to " + cap(g.rank) + " may enter in the first 30 s; your clan and allies may always follow."));
        return null;
    }

    // ------------------------------------------------------------------ entering and leaving

    public static void tryEnter(EntityPlayerMP p, BlockPos pos) {
        if (!Balance.get().gates || p.dimension == GateDimension.ID || p.isSpectator() || p.isDead) {
            return;
        }
        long now = now();
        Long cd = ENTER_CD.get(p.getUniqueID());
        if (cd != null && now < cd) {
            return;
        }
        ENTER_CD.put(p.getUniqueID(), now + 40L);
        Gate g = gateAt(p.world, pos);
        if (g == null) {
            return;
        }
        String err = join(p, g, now);
        if (err != null) {
            p.sendStatusMessage(new TextComponentString("§c" + err), true);
        }
    }

    /** Adds the player to the gate's run (starting one if needed) and sends them in. Returns an error or null. */
    static String join(EntityPlayerMP p, Gate g, long now) {
        if (g.broken) {
            return "This gate has broken open - its monsters are spilling out!";
        }
        Run r = runOf(g);
        if (r != null && (r.state == CLEARED || r.state == FAILED)) {
            return "The gate is collapsing.";
        }
        if (r == null) {
            if (now < g.cooldownUntil) {
                return "The gate is still settling (" + (g.cooldownUntil - now) / 20L + " s).";
            }
            r = startRun(g, now);
            if (r == null) {
                return "The gate resists: every gate slot is in use. Try again soon.";
            }
        }
        UUID u = p.getUniqueID();
        if (!r.members.contains(u)) {
            String no = refuse(r, p, now);
            if (no != null) {
                return no;
            }
            r.members.add(u);
            r.party = Math.max(r.party, r.members.size());
        }
        saveOrigin(p, g);
        if (r.state == BUILDING) {
            if (!r.waiting.contains(u)) {
                r.waiting.add(u);
            }
            p.sendStatusMessage(new TextComponentString("§dThe gate stirs... hold on."), true);
            return null;
        }
        admit(r, p);
        return null;
    }

    /** Why a newcomer may not join the run, or null. Clanmates and allies of anybody in it may always come in. */
    static String refuse(Run r, EntityPlayer p, long now) {
        if (ally(r, p)) {
            return null;
        }
        if (r.state == SEALED || (r.state == OPEN && now >= r.openUntil)) {
            return "The gate has sealed behind the party inside. Only their clan and allies may follow.";
        }
        if (r.members.size() >= cap(r.gate.rank)) {
            return "The gate is full (" + cap(r.gate.rank) + " for rank " + GateBlocks.RANK[r.gate.rank] + ").";
        }
        return null;
    }

    private static boolean ally(Run r, EntityPlayer p) {
        Clans.Clan mine = Clans.clanOf(p);
        if (mine == null) {
            return false;
        }
        Map<String, String> clans = Clans.data(p.world).byPlayer;
        for (UUID u : r.members) {
            String id = clans.get(u.toString());
            if (id != null && Clans.alliedClans(p.world, id, mine.id)) {
                return true;
            }
        }
        return false;
    }

    /** Where a player goes home to: in front of the gate on the side they walked in from. */
    static void saveOrigin(EntityPlayerMP p, Gate g) {
        if (p.dimension == GateDimension.ID) {
            return;
        }
        NBTTagCompound o = new NBTTagCompound();
        o.setInteger("dim", p.dimension);
        double x = p.posX, y = p.posY, z = p.posZ;
        if (g != null && p.dimension == 0) {
            double side = g.axis == 0 ? Math.signum(p.posZ - (g.z + 0.5)) : Math.signum(p.posX - (g.x + 0.5));
            if (side == 0.0) {
                side = 1.0;
            }
            x = g.axis == 0 ? p.posX : g.x + 0.5 + side * 3.0;
            z = g.axis == 0 ? g.z + 0.5 + side * 3.0 : p.posZ;
            y = g.y;
        }
        o.setDouble("x", x);
        o.setDouble("y", y);
        o.setDouble("z", z);
        o.setFloat("yaw", p.rotationYaw);
        Stats.data(p).setTag("ua_gate_origin", o);
    }

    static void admit(Run r, EntityPlayerMP p) {
        GateLayout.Room start = r.layout.rooms.get(0);
        BlockPos c = GateBuilder.center(r.origin, start);
        double a = RAND.nextDouble() * Math.PI * 2.0;
        double x = c.getX() + 0.5 + Math.cos(a) * 3.0;
        double z = c.getZ() + 0.5 + Math.sin(a) * 3.0;
        double y = c.getY();
        int fight = GateRooms.sealed(r);
        if (fight >= 0) {
            // the doors are shut for latecomers and for those who died: they join the party inside
            net.minecraft.util.math.Vec3d at = GateRooms.entry(gateWorld(), r, fight, p);
            x = at.x;
            y = at.y;
            z = at.z;
        }
        GateDimension.send(p, GateDimension.ID, x, y, z, p.rotationYaw);
        r.lastInside = now();
        if (r.tower) {
            boolean bossF = r.towerFloor % 5 == 0;
            title(p, "\u00a75\u00a7lABYSSAL TOWER", (bossF ? "\u00a7c\u2620 BOSS " : "\u00a76") + "Floor " + r.towerFloor + " \u00a78\u2022 \u00a77" + r.theme());
        } else {
            title(p, GateBlocks.COL[r.gate.rank] + "Gate " + GateBlocks.RANK[r.gate.rank], "§7" + r.theme() + " §8• §7" + minutes(r.gate.rank) + " min");
        }
        Fx.sound(p, "minecraft:block.portal.travel", 0.4f, 1.4f);
        Quests.recordAction(p, "gate_enter", 1);
        if (r.mutators != null && r.mutators.length > 0) {
            StringBuilder mb = new StringBuilder("\u00a76\u2726 Gate Mutators \u00a77(+" + GateBoons.lootBonusPct(r) + "% Loot): ");
            for (int mi = 0; mi < r.mutators.length; ++mi) {
                int m = r.mutators[mi];
                if (mi > 0) mb.append(" \u00a78| ");
                mb.append("\u00a7e").append(GateBoons.MUT_NAME[m]).append(" \u00a77(").append(GateBoons.MUT_DESC[m]).append(")");
            }
            p.sendMessage(new TextComponentString(mb.toString()));
        }
        hud(p, r, now());
        GateBoons.resend(r, p);
    }

    /** Back to where the player came from (or the world spawn). */
    static void sendHome(EntityPlayerMP p) {
        NBTTagCompound d = Stats.data(p);
        NBTTagCompound o = d.getCompoundTag("ua_gate_origin");
        d.removeTag("ua_gate_origin");
        ENTER_CD.put(p.getUniqueID(), now() + 100L);
        if (o.hasKey("dim") && DimensionManager.isDimensionRegistered(o.getInteger("dim")) && o.getInteger("dim") != GateDimension.ID) {
            int toDim = o.getInteger("dim");
            GateDimension.send(p, toDim, o.getDouble("x"), o.getDouble("y"), o.getDouble("z"), o.getFloat("yaw"));
            if (toDim == 0) {
                syncOverworldGates(server().getWorld(0));
            }
            return;
        }
        WorldServer ow = server().getWorld(0);
        BlockPos s = ow.getTopSolidOrLiquidBlock(ow.getSpawnPoint());
        GateDimension.send(p, 0, s.getX() + 0.5, s.getY(), s.getZ() + 0.5, p.rotationYaw);
        syncOverworldGates(ow);
    }

    /** Stepping on an exit pad: after a clear it takes you home; before, only a sneaking player leaves (and forfeits). */
    static void onExitPad(EntityPlayerMP p) {
        if (p.dimension != GateDimension.ID) {
            return;
        }
        Run r = runAt(p.posX, p.posZ);
        if (r != null && r.tower && AbyssTower.onPad(p, r)) {
            return;
        }
        if (r != null && r.state == CLEARED) {
            sendHome(p);
            return;
        }
        if (!p.isSneaking()) {
            p.sendStatusMessage(new TextComponentString("§eSneak on the exit to leave the gate. §7You lose this run's rewards."), true);
            return;
        }
        leave(p);
    }

    /** Leaves a gate early: back home, out of the party, no rewards. */
    static void leave(EntityPlayerMP p) {
        Run r = runOfMember(p.getUniqueID());
        if (r != null && r.tower && r.state == CLEARED) {
            AbyssTower.extract(p, r);
            return;
        }
        if (r != null && r.state != CLEARED) {
            r.members.remove(p.getUniqueID());
            r.waiting.remove(p.getUniqueID());
            p.sendMessage(new TextComponentString("§7You left the gate. Its rewards are lost to you."));
        }
        if (p.dimension == GateDimension.ID) {
            sendHome(p);
        }
    }

    static void title(EntityPlayerMP p, String main, String sub) {
        p.connection.sendPacket(new SPacketTitle(8, 50, 15));
        p.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.SUBTITLE, new TextComponentString(sub)));
        p.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.TITLE, new TextComponentString(main)));
    }

    // ------------------------------------------------------------------ starting, building and ending runs

    static Run startRun(Gate g, long now) {
        Data d = data();
        int slot = -1;
        for (int i = 0; i < GateBuilder.SLOTS; ++i) {
            int s = (d.nextSlot + i) % GateBuilder.SLOTS;
            if (slotFree(s)) {
                slot = s;
                break;
            }
        }
        if (slot < 0) {
            return null;
        }
        d.nextSlot = (slot + 1) % GateBuilder.SLOTS;
        Run r = new Run();
        r.id = nextRun++;
        r.slot = slot;
        r.gate = g;
        r.origin = GateBuilder.origin(slot);
        r.layout = GateLayout.generate(g.seed, g.rank);
        r.mutators = GateBoons.rollMutators(g.seed, g.rank);
        r.rooms = new RoomRun[r.layout.rooms.size()];
        for (int i = 0; i < r.rooms.length; ++i) {
            r.rooms[i] = new RoomRun();
        }
        r.state = BUILDING;
        r.started = now;
        r.lastInside = now;
        List<int[]> old = d.slotBoxes.get(slot);
        if (old != null) {
            r.queue.addAll(GateBuilder.clear(old));
        }
        List<int[]> boxes = GateBuilder.boxes(r.origin, r.layout);
        d.slotBoxes.put(slot, boxes);
        d.markDirty();
        r.queue.addAll(GateBuilder.build(r.origin, r.layout, g.theme, g.seed));
        // light sources and chests last, once the walls around them stand
        List<GateBuilder.Put> late = new ArrayList<GateBuilder.Put>();
        for (java.util.Iterator<GateBuilder.Put> it = r.queue.iterator(); it.hasNext(); ) {
            GateBuilder.Put p = it.next();
            if (slow(p.state)) {
                late.add(p);
                it.remove();
            }
        }
        r.queue.addAll(late);
        RUNS.put(r.id, r);
        ensureGateWorld();
        LOG.info("Gate " + g.id + " (rank " + GateBlocks.RANK[g.rank] + ", " + GateBuilder.THEME[g.theme] + ") run " + r.id + " building in slot " + slot + ": " + r.queue.size() + " blocks");
        return r;
    }

    static boolean slotFree(int s) {
        if (CLEARING_SLOTS.contains(s)) {
            return false;
        }
        for (Run r : RUNS.values()) {
            if (r.slot == s) {
                return false;
            }
        }
        return true;
    }

    /** Places queued blocks; true when the queue is empty. */
    static boolean place(WorldServer w, ArrayDeque<GateBuilder.Put> q, long until) {
        long lastChunk = Long.MIN_VALUE;
        int n = 0;
        while (!q.isEmpty()) {
            if (++n > 1 && System.nanoTime() > until) {
                break;
            }
            GateBuilder.Put put = q.poll();
            int cx = put.pos.getX() >> 4;
            int cz = put.pos.getZ() >> 4;
            long key = (long) cx << 32 ^ (cz & 0xFFFFFFFFL);
            if (key != lastChunk) {
                // light is only worked out where the 3x3 chunks around a block are loaded
                lastChunk = key;
                for (int dx = -1; dx <= 1; ++dx) {
                    for (int dz = -1; dz <= 1; ++dz) {
                        w.getChunkProvider().provideChunk(cx + dx, cz + dz);
                    }
                }
            }
            net.minecraft.world.chunk.Chunk ch = w.getChunkProvider().provideChunk(cx, cz);
            if (HEIGHTS_SET.add(key)) {
                HEIGHTS.add(key);
            }
            IBlockState cur = ch.getBlockState(put.pos);
            if (cur == put.state) {
                continue;
            }
            if (slow(cur) || slow(put.state)) {
                // light sources and tile entities take the full path, so light spreads and chests are made
                TileEntity te = w.getTileEntity(put.pos);
                if (te instanceof IInventory) {
                    ((IInventory) te).clear();
                }
                w.setBlockState(put.pos, put.state, 2);
                continue;
            }
            // plain blocks are written straight into the chunk, like world generation (no light update per block)
            int y = put.pos.getY();
            net.minecraft.world.chunk.storage.ExtendedBlockStorage[] arr = ch.getBlockStorageArray();
            net.minecraft.world.chunk.storage.ExtendedBlockStorage s = arr[y >> 4];
            if (s == net.minecraft.world.chunk.Chunk.NULL_BLOCK_STORAGE) {
                if (put.state.getBlock() == Blocks.AIR) {
                    continue;
                }
                s = new net.minecraft.world.chunk.storage.ExtendedBlockStorage(y >> 4 << 4, w.provider.hasSkyLight());
                arr[y >> 4] = s;
            }
            s.set(put.pos.getX() & 15, y & 15, put.pos.getZ() & 15, put.state);
            ch.markDirty();
        }
        return q.isEmpty();
    }

    /** Blocks that must be placed the normal way: they give light or hold a tile entity. */
    static boolean slow(IBlockState s) {
        return s.getLightValue() > 0 || s.getBlock().hasTileEntity(s);
    }

    /** Chunks written straight into: their height map is worked out again, and watching clients get the chunk. */
    static final ArrayDeque<Long> HEIGHTS = new ArrayDeque<Long>();
    static final java.util.Set<Long> HEIGHTS_SET = new java.util.HashSet<Long>();

    static boolean heights(WorldServer w, long until) {
        while (!HEIGHTS.isEmpty()) {
            if (System.nanoTime() > until) {
                return false;
            }
            long key = HEIGHTS.poll();
            HEIGHTS_SET.remove(key);
            int cx = (int) (key >> 32);
            int cz = (int) key;
            net.minecraft.world.chunk.Chunk ch = w.getChunkProvider().getLoadedChunk(cx, cz);
            if (ch == null) {
                continue;
            }
            ch.generateSkylightMap();
            net.minecraft.server.management.PlayerChunkMapEntry e = w.getPlayerChunkMap().getEntry(cx, cz);
            if (e != null && e.isSentToPlayers()) {
                e.sendPacket(new net.minecraft.network.play.server.SPacketChunkData(ch, 65535));
            }
        }
        return true;
    }

    /** A gate dimension chunk inside a slot that is being built or cleared. */
    static boolean busyChunk(int cx, int cz) {
        if (HEIGHTS_SET.contains((long) cx << 32 ^ (cz & 0xFFFFFFFFL))) {
            return true;
        }
        int slot = Math.floorDiv(cx << 4, GateBuilder.SLOT_W);
        if (CLEARING_SLOTS.contains(slot)) {
            return true;
        }
        for (Run r : RUNS.values()) {
            if (r.slot == slot && r.state == BUILDING) {
                return true;
            }
        }
        return false;
    }

    /** Selftest: finish every queued build and clearing now. */
    static void finishBuilds() {
        WorldServer w = gateWorld();
        if (w == null) {
            return;
        }
        long now = now();
        for (Run r : new ArrayList<Run>(RUNS.values())) {
            if (r.state == BUILDING && place(w, r.queue, Long.MAX_VALUE)) {
                built(r, now);
            }
        }
        if (!CLEARING.isEmpty() && place(w, CLEARING, Long.MAX_VALUE)) {
            slotsCleared();
        }
        heights(w, Long.MAX_VALUE);
    }

    static void slotsCleared() {
        Data d = data();
        for (int s : CLEARING_SLOTS) {
            d.slotBoxes.remove(s);
        }
        d.markDirty();
        CLEARING_SLOTS.clear();
    }

    static void built(Run r, long now) {
        WorldServer gw = gateWorld();
        if (gw != null) {
            // anything left from an older run in this slot (saved with its chunk) goes
            killMobs(gw, r);
        }
        r.state = OPEN;
        r.openUntil = now + ENTRY_TICKS;
        long durTicks = minutes(r.gate.rank) * 1200L;
        if (GateBoons.hasMutator(r, GateBoons.MUT_SWIFT_HUNT)) {
            durTicks = Math.round(durTicks * 0.8);
        }
        r.deadline = now + durTicks;
        r.lastInside = now;
        MinecraftServer s = server();
        for (UUID u : new ArrayList<UUID>(r.waiting)) {
            EntityPlayerMP p = s.getPlayerList().getPlayerByUUID(u);
            if (p != null && p.isEntityAlive() && (r.tower || p.dimension != GateDimension.ID) && !(p instanceof net.minecraftforge.common.util.FakePlayer)) {
                admit(r, p);
            }
        }
        r.waiting.clear();
    }

    /** Ends a run: everyone inside goes home, monsters vanish, the slot is cleared. */
    static void end(Run r, boolean failed) {
        r.state = failed ? FAILED : r.state;
        for (EntityPlayerMP p : r.inside()) {
            if (failed) {
                p.sendMessage(new TextComponentString("§cThe gate collapses - you are thrown back out."));
            }
            sendHome(p);
        }
        WorldServer w = gateWorld();
        if (w != null) {
            killMobs(w, r);
        }
        Data d = data();
        List<int[]> boxes = d.slotBoxes.get(r.slot);
        if (boxes != null && w != null) {
            CLEARING.addAll(GateBuilder.clear(boxes));
            CLEARING_SLOTS.add(r.slot);
        }
        RUNS.remove(r.id);
        Gate g = d.gates.get(r.gate.id);
        if (g != null) {
            if (g.key) {
                removeGate(g, failed ? "§7The key gate at " + g.x + ", " + g.z + " fades." : null);
            } else if (failed) {
                g.cooldownUntil = now() + 2400L;
                d.markDirty();
            }
        }
    }

    static void killMobs(WorldServer w, Run r) {
        AxisAlignedBB box = new AxisAlignedBB(r.slot * GateBuilder.SLOT_W, 0, -GateBuilder.SLOT_W / 2, (r.slot + 1) * GateBuilder.SLOT_W, 256, GateBuilder.SLOT_W / 2);
        for (Entity e : w.getEntitiesWithinAABB(Entity.class, box, e -> !(e instanceof EntityPlayer))) {
            e.setDead();
        }
        for (RoomRun rr : r.rooms) {
            for (EntityLiving m : rr.mobs) {
                m.setDead();
            }
            rr.mobs.clear();
            if (rr.boss != null) {
                rr.boss.setDead();
            }
        }
    }

    // ------------------------------------------------------------------ ticking

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.world.isRemote) {
            return;
        }
        int dim = e.world.provider.getDimension();
        if (dim == GateDimension.ID) {
            gateTick((WorldServer) e.world);
        } else if (dim == 0) {
            overworldTick((WorldServer) e.world);
        }
    }

    static void gateTick(WorldServer w) {
        long now = now();
        long start = System.nanoTime();
        long until = start + BUILD_NANOS;
        boolean worked = false;
        for (Run r : RUNS.values()) {
            if (r.state == BUILDING) {
                worked = true;
                if (place(w, r.queue, until)) {
                    built(r, now);
                }
                break;
            }
        }
        if (System.nanoTime() < until && !CLEARING.isEmpty()) {
            worked = true;
            if (place(w, CLEARING, until)) {
                slotsCleared();
            }
        }
        if (!HEIGHTS.isEmpty() && System.nanoTime() < until) {
            worked = true;
            heights(w, until);
        }
        if (worked) {
            long spent = System.nanoTime() - start;
            buildPeakNanos = Math.max(buildPeakNanos, spent);
            if (spent > 20000000L) {
                ++buildSlowTicks;
                org.apache.logging.log4j.LogManager.getLogger("UA-gates").info("Gate build tick took {} ms", spent / 1000000L);
            }
        }
        if (RUNS.isEmpty() && CLEARING.isEmpty()) {
            DimensionManager.keepDimensionLoaded(GateDimension.ID, false);
        }
        if (w.getTotalWorldTime() % 5L != 0L) {
            return;
        }
        for (Run r : new ArrayList<Run>(RUNS.values())) {
            if (r.state == BUILDING || r.state == FAILED) {
                continue;
            }
            GateRooms.tick(w, r, now);
        }
    }

    static void overworldTick(WorldServer w) {
        if (w.getTotalWorldTime() % 20L != 0L) {
            return;
        }
        MinecraftServer s = w.getMinecraftServer();
        if (!SEND_HOME.isEmpty()) {
            for (UUID u : new ArrayList<UUID>(SEND_HOME)) {
                EntityPlayerMP p = s.getPlayerList().getPlayerByUUID(u);
                SEND_HOME.remove(u);
                if (p != null && p.dimension == GateDimension.ID) {
                    p.sendMessage(new TextComponentString("§7The gate you were in is gone. You find yourself back outside."));
                    sendHome(p);
                }
            }
        }
        long now = w.getTotalWorldTime();
        if ((!RUNS.isEmpty() || !CLEARING.isEmpty()) && DimensionManager.getWorld(GateDimension.ID) == null) {
            ensureGateWorld();
        }
        for (Run r : new ArrayList<Run>(RUNS.values())) {
            List<EntityPlayerMP> in = r.inside();
            if (!in.isEmpty()) {
                r.lastInside = now;
            }
            if (r.state == BUILDING && now - r.started > 1200L) {
                LOG.warn("Gate run " + r.id + " took over a minute to build");
            }
            if (r.state == OPEN && now >= r.openUntil) {
                r.state = SEALED;
                for (EntityPlayerMP p : in) {
                    p.sendStatusMessage(new TextComponentString("§5The gate seals behind you."), true);
                }
            }
            if (r.live() && now >= r.deadline) {
                end(r, true);
                continue;
            }
            if (r.live() && now - r.lastInside > EMPTY_TICKS) {
                end(r, true);
                continue;
            }
            if (r.state == CLEARED && (now >= r.endAt || in.isEmpty() && now - r.lastInside > 600L)) {
                end(r, false);
                continue;
            }
            for (EntityPlayerMP p : in) {
                hud(p, r, now);
            }
        }
        if (!Balance.get().gates) {
            syncOverworldGates(w);
            return;
        }
        Data d = data();
        long day = w.getWorldTime() / 24000L;
        for (Gate g : new ArrayList<Gate>(d.gates.values())) {
            Run r = runOf(g);
            if (now % 40L == 0L && w.isBlockLoaded(g.pos())) {
                Fx.sendFar(w, Fx.v(Fx.PILLAR, 3), g.broken ? Fx.BLOOD : GateBlocks.RANK_EL[g.rank], g.x + 0.5, g.y, g.z + 0.5, 0.0, 1.0, 0.0,
                        40.0 + g.rank * 6.0, 2.0 + g.rank * 0.3, 44, -1, 160.0);
            }
            if (g.key) {
                if (r == null && now - g.createdTime > 24000L) {
                    removeGate(g, "§7An unused key gate fades away.");
                }
                continue;
            }
            if (!g.broken && r == null && day - g.createdDay >= breakDays(g.rank)) {
                g.broken = true;
                g.nextWave = now;
                d.markDirty();
                all("§4☠ Gate Break! §cThe rank " + GateBlocks.rank(g.rank) + "§c gate at " + g.x + ", " + g.z + " has broken open - its monsters are pouring out!");
            }
            if (g.broken) {
                GateBreak.tick(w, g, now);
            }
        }
        syncOverworldGates(w);
        int minutes = Math.max(1, Balance.get().wildGateMinutes);
        if (now - d.lastWild >= minutes * 1200L) {
            d.lastWild = now;
            d.markDirty();
            for (EntityPlayer p : new ArrayList<EntityPlayer>(w.playerEntities)) {
                if (p instanceof net.minecraftforge.common.util.FakePlayer || p.isSpectator() || wildCount() >= Balance.get().wildGateMax) {
                    continue;
                }
                if (w.rand.nextInt(100) < Balance.get().wildGateChance) {
                    spawnWild(w, p, rollRank(w, w.rand), w.rand.nextInt(GateBuilder.THEME.length));
                }
            }
        }
    }

    static void pushHud(Run r) {
        if (r == null) return;
        long now = now();
        for (EntityPlayerMP p : r.inside()) {
            hud(p, r, now);
        }
    }

    /** Sends nearby Overworld Gate descriptors (pos, axis, rank, theme, broken, id) to each Overworld player for 3D Archway & Rift rendering. */
    static void syncOverworldGates(WorldServer w) {
        if (w == null || w.provider.getDimension() != 0 || w.playerEntities.isEmpty()) {
            return;
        }
        Data d = data();
        for (EntityPlayer ep : w.playerEntities) {
            if (!(ep instanceof EntityPlayerMP) || ep instanceof net.minecraftforge.common.util.FakePlayer) {
                continue;
            }
            EntityPlayerMP mp = (EntityPlayerMP) ep;
            StringBuilder sb = new StringBuilder(160);
            sb.append("{\"ow\":[");
            boolean first = true;
            for (Gate g : d.gates.values()) {
                double dx = mp.posX - (g.x + 0.5);
                double dz = mp.posZ - (g.z + 0.5);
                if (dx * dx + dz * dz > 144.0 * 144.0) {
                    continue;
                }
                if (!first) sb.append(',');
                first = false;
                sb.append('[').append(g.x).append(',').append(g.y).append(',').append(g.z)
                        .append(',').append(g.axis).append(',').append(g.rank).append(',').append(g.theme)
                        .append(',').append(g.broken ? 1 : 0).append(',').append(g.id).append(']');
            }
            sb.append("]}");
            SkillNet.NET.sendTo(new SkillNet.MsgGateHud(sb.toString()), mp);
        }
    }

    static void hud(EntityPlayerMP p, Run r, long now) {
        long left = r.state == CLEARED ? r.endAt - now : r.deadline - now;
        int curIdx = r.roomAt(p.posX, p.posY, p.posZ);
        StringBuilder sb = new StringBuilder(512);
        sb.append("{\"r\":").append(r.gate.rank)
                .append(",\"t\":\"").append(r.theme()).append("\"")
                .append(",\"ti\":").append(r.gate.theme)
                .append(",\"ox\":").append(r.origin.getX())
                .append(",\"oy\":").append(r.origin.getY())
                .append(",\"oz\":").append(r.origin.getZ())
                .append(",\"c\":").append(r.cleared)
                .append(",\"n\":").append(r.layout.lockable())
                .append(",\"s\":").append(Math.max(0L, left / 20L))
                .append(",\"m\":").append(r.inside().size())
                .append(",\"cap\":").append(cap(r.gate.rank))
                .append(",\"st\":").append(r.state)
                .append(",\"o\":").append(r.state == OPEN ? Math.max(0L, (r.openUntil - now) / 20L) : 0)
                .append(",\"cur\":").append(curIdx)
                .append(",\"pb\":").append(GateBoons.waiting(r, p))
                .append(",\"loot\":").append(GateBoons.lootBonusPct(r));
        if (r.tower) {
            sb.append(",\"tw\":").append(r.towerFloor)
                    .append(",\"bc\":").append(r.bankedCoins)
                    .append(",\"bs\":").append(r.bankedShards)
                    .append(",\"bk\":").append(r.bankedCores);
        }
        sb.append(",\"muts\":[");
        if (r.mutators != null) {
            for (int i = 0; i < r.mutators.length; ++i) {
                if (i > 0) sb.append(',');
                sb.append(r.mutators[i]);
            }
        }
        sb.append("],\"boons\":[");
        List<Integer> bl = r.boons.get(p.getUniqueID());
        if (bl != null) {
            for (int i = 0; i < bl.size(); ++i) {
                if (i > 0) sb.append(',');
                sb.append(bl.get(i));
            }
        }
        sb.append("],\"rooms\":[");
        for (int i = 0; i < r.layout.rooms.size(); ++i) {
            if (i > 0) sb.append(',');
            GateLayout.Room rm = r.layout.rooms.get(i);
            RoomRun rr = r.rooms[i];
            int dm = 0;
            for (int d = 0; d < 4; ++d) {
                if (rm.door[d]) dm |= (1 << d);
            }
            int cursedSt = rr.cursedActive ? 1 : (rr.cursedTriggered ? 2 : 0);
            sb.append('[').append(rm.gx).append(',').append(rm.gz).append(',').append(rm.type)
                    .append(',').append(rr.state).append(',').append(dm)
                    .append(',').append(rm.dy).append(',').append(rm.doorDy)
                    .append(',').append(rm.style).append(',').append(cursedSt).append(']');
        }
        sb.append("]}");
        SkillNet.NET.sendTo(new SkillNet.MsgGateHud(sb.toString()), p);
    }

    // ------------------------------------------------------------------ monsters

    static void tagMob(EntityLiving e, Run r, int room) {
        e.addTag(TAG);
        e.getEntityData().setInteger("ua_gate_run", r == null ? 0 : r.id);
        e.getEntityData().setInteger("ua_gate_room", room);
        e.enablePersistence();
    }

    /** Applies the gate's health and damage multipliers on top of the normal weekly scaling. */
    static void scale(EntityLivingBase e, double hpMult, double dmgAdd) {
        IAttributeInstance hp = e.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH);
        hp.removeModifier(HP_ID);
        if (hpMult != 1.0) {
            hp.applyModifier(new AttributeModifier(HP_ID, "Gate rank", hpMult - 1.0, 2));
        }
        IAttributeInstance dmg = e.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.removeModifier(DMG_ID);
            if (dmgAdd != 0.0) {
                dmg.applyModifier(new AttributeModifier(DMG_ID, "Gate rank", dmgAdd, 2));
            }
        }
        e.setHealth(e.getMaxHealth());
    }

    static double partyHp(int party) {
        return 1.0 + 0.35 * Math.max(0, party - 1);
    }

    static EntityUAZombie zombie(World w, ZType t, int variant, int affixes, BlockPos at) {
        EntityUAZombie z = new EntityUAZombie(w);
        z.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, w.rand.nextFloat() * 360.0f, 0.0f);
        z.setVariant(variant);
        z.setup(t, affixes, false, false);
        return z;
    }

    static ZType zombieType(Random r, int rank) {
        int roll = r.nextInt(100);
        if (roll < 40) {
            return ZType.WALKER;
        }
        if (roll < 65) {
            return ZType.RUNNER;
        }
        if (roll < 75) {
            return ZType.CRAWLER;
        }
        if (roll < 85) {
            return ZType.SPITTER;
        }
        if (roll < 95 || rank < 3) {
            return rank >= 2 ? ZType.ARMORED : ZType.WALKER;
        }
        return ZType.BRUTE;
    }

    static int affix(Random r, int rank, int chance) {
        return rank >= 2 && r.nextInt(100) < chance ? Affixes.pick(r, 1) : 0;
    }

    /** One rank-and-file monster of the theme. */
    static EntityLiving minion(World w, int theme, int rank, BlockPos at, Random r) {
        int aff = affix(r, rank, 15 + rank * 5);
        switch (theme) {
            case 0:
                return r.nextBoolean() ? zombie(w, zombieType(r, rank), BiomeZombies.NONE, aff, at)
                        : EntityFaction.create(w, r.nextInt(100) < 15 ? EntityFaction.PRIEST : EntityFaction.CULTIST, false, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            case 1:
                return EntityFaction.create(w, r.nextInt(100) < 60 ? EntityFaction.LEGIONARY : EntityFaction.BONE_ARCHER, false, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            case 2:
                return r.nextInt(100) < 15 ? zombie(w, ZType.BLOATER, BiomeZombies.BOG, aff, at)
                        : EntityFaction.create(w, r.nextBoolean() ? EntityFaction.BOAR : EntityFaction.SPIDER, false, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            case 3:
                if (r.nextInt(100) < 60) {
                    return EntityFaction.create(w, EntityFaction.MAGE, false, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                }
                return wraith(w, at);
            case 4:
                return zombie(w, zombieType(r, rank), BiomeZombies.FROST, aff, at);
            case 5:
                return zombie(w, zombieType(r, rank), BiomeZombies.CINDER, aff, at);
            case 6:
                return zombie(w, new ZType[]{ZType.RUNNER, ZType.SPITTER, ZType.RUNNER, ZType.ARMORED}[r.nextInt(4)], BiomeZombies.NONE, aff | (rank >= 2 ? 2 : 0), at);
            default:
                return r.nextInt(100) < 60 ? wraith(w, at) : zombie(w, r.nextBoolean() ? ZType.CRAWLER : ZType.RUNNER, BiomeZombies.NONE, aff, at);
        }
    }

    static EntityWraith wraith(World w, BlockPos at) {
        EntityWraith x = new EntityWraith(w);
        x.setLocationAndAngles(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, w.rand.nextFloat() * 360.0f, 0.0f);
        x.setBoundOrigin(at.up()); // it drifts around its spawn spot instead of ever farther away
        return x.scaled();
    }

    /** A tougher monster: a brute with affixes, or a faction captain. */
    static EntityLiving elite(World w, int theme, int rank, BlockPos at, Random r) {
        EntityLiving e;
        if (theme < 4 && theme != 2) {
            int kind = new int[]{EntityFaction.PRIEST, EntityFaction.BEARER, EntityFaction.BOAR, EntityFaction.MAGE}[theme];
            EntityFaction f = EntityFaction.create(w, kind, false, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            // rank B and up: a champion captain
            Affixes.apply(f, rank >= 3 ? Affixes.champion(r) : Affixes.pick(r, 2), EntityFaction.ELITE_HP, "Captain " + EntityFaction.NAME[kind]);
            f.eliteXp();
            e = f;
        } else {
            int v = theme == 4 ? BiomeZombies.FROST : (theme == 5 ? BiomeZombies.CINDER : (theme == 2 ? BiomeZombies.BOG : BiomeZombies.NONE));
            int aff = rank >= 3 ? Affixes.champion(r) : Affixes.pick(r, 2);
            e = zombie(w, rank >= 2 ? ZType.BRUTE : ZType.ARMORED, v, aff, at);
        }
        return e;
    }

    /** The boss of a gate: a faction boss for the faction themes below rank A, else the theme's LS boss. */
    static EntityLiving boss(World w, Gate g, int party, BlockPos at, boolean mini) {
        int rank = g.rank;
        int fb = F_BOSS[g.theme];
        if (mini || (fb >= 0 && rank < 4)) {
            if (fb < 0) {
                int v = g.theme == 4 ? BiomeZombies.FROST : (g.theme == 5 ? BiomeZombies.CINDER : BiomeZombies.NONE);
                EntityUAZombie z = zombie(w, ZType.BRUTE, v, 63, at);
                z.setCustomNameTag("§cGatekeeper");
                scale(z, rankHp(rank) * partyHp(party) * 3.0, 0.15 * rank + 0.3);
                return z;
            }
            EntityFaction f = EntityFaction.create(w, fb, true, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            scale(f, F_HP[rank] * partyHp(party), 0.15 * rank);
            return f;
        }
        EntityLSBoss b = BossSigil.create(w, LS_BOSS[g.theme]);
        b.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, w.rand.nextFloat() * 360.0f, 0.0f);
        b.onInitialSpawn(w.getDifficultyForLocation(at), null);
        scale(b, LS_HP[rank], LS_DMG[rank]);
        return b;
    }

    /** Tags (when in a run), scales (hpMult above 0; bosses come pre-scaled with 0) and spawns a gate monster. */
    static void spawn(World w, EntityLiving e, Run r, int room, double hpMult, double dmgAdd) {
        if (r != null) {
            tagMob(e, r, room);
        }
        double effHp = hpMult;
        double effDmg = dmgAdd;
        if (r != null && r.tower && r.towerFloor > 1) {
            double tHp = 1.0 + 0.14 * (r.towerFloor - 1);
            double tDmg = 0.08 * (r.towerFloor - 1);
            effHp = effHp > 0.0 ? effHp * tHp : tHp;
            effDmg += tDmg;
        }
        if (effHp > 0.0) {
            scale(e, effHp, effDmg);
        }
        w.spawnEntity(e);
        Fx.send(w, Fx.v(Fx.RUNES, 1), r == null ? Fx.SHADOW : GateBuilder.THEME_EL[r.gate.theme], e.posX, e.posY + 0.1, e.posZ, 0.0, 1.0, 0.0, 0.9, 0.0, 16, -1);
    }

    // ------------------------------------------------------------------ rewards

    static void fillChest(World w, BlockPos at, int rank, int rolls, Random r) {
        w.setBlockState(at, Blocks.CHEST.getDefaultState(), 3);
        TileEntity te = w.getTileEntity(at);
        if (!(te instanceof TileEntityChest)) {
            return;
        }
        TileEntityChest ch = (TileEntityChest) te;
        List<ItemStack> items = new ArrayList<ItemStack>();
        for (int i = 0; i < rolls; ++i) {
            items.addAll(Loot.roll("gate_" + GateBlocks.RANK[rank].toLowerCase(), r));
        }
        for (ItemStack s : items) {
            put(ch, s, r);
        }
    }

    static void put(TileEntityChest ch, ItemStack s, Random r) {
        for (int tries = 0; tries < 20; ++tries) {
            int slot = r.nextInt(ch.getSizeInventory());
            if (ch.getStackInSlot(slot).isEmpty()) {
                ch.setInventorySlotContents(slot, s);
                return;
            }
        }
        for (int slot = 0; slot < ch.getSizeInventory(); ++slot) {
            if (ch.getStackInSlot(slot).isEmpty()) {
                ch.setInventorySlotContents(slot, s);
                return;
            }
        }
    }

    /** The boss fell: reward chest, coins, the exit, and the Overworld gate closes. */
    static void cleared(WorldServer w, Run r, long now) {
        if (r.state == CLEARED) {
            return;
        }
        if (r.tower) {
            GateLayout.Room arena = r.layout.rooms.size() > 1 ? r.layout.rooms.get(1) : r.layout.rooms.get(0);
            AbyssTower.onFloorCleared(w, r, GateBuilder.center(r.origin, arena), now);
            return;
        }
        r.state = CLEARED;
        r.endAt = now + CLEARED_TICKS;
        GateLayout.Room bossRoom = r.layout.boss();
        BlockPos c = GateBuilder.center(r.origin, bossRoom);
        int rank = r.gate.rank;
        int mutPct = GateBoons.lootBonusPct(r);
        int extraRolls = mutPct >= 50 ? 2 : (mutPct >= 20 ? 1 : 0);
        for (EntityPlayerMP p : r.online()) {
            if (GateBoons.hasBoon(r, p.getUniqueID(), GateBoons.B_FORTUNE)) {
                extraRolls++;
                break;
            }
        }
        fillChest(w, c.add(0, 0, 3), rank, 3 + rank / 2 + extraRolls, w.rand);
        TileEntity te = w.getTileEntity(c.add(0, 0, 3));
        if (te instanceof TileEntityChest && w.rand.nextInt(100) < Balance.get().gateKeyUpChance && rank < 5) {
            put((TileEntityChest) te, GateBlocks.Key.of(rank + 1), w.rand);
        }
        if (te instanceof TileEntityChest && rank == 5 && AbyssTower.ABYSSAL_KEY != null && w.rand.nextInt(100) < 25) {
            put((TileEntityChest) te, new ItemStack(AbyssTower.ABYSSAL_KEY), w.rand);
        }
        w.setBlockState(c, GateBlocks.EXIT.getDefaultState(), 3);
        for (EntityLiving m : w.getEntitiesWithinAABB(EntityLiving.class, new AxisAlignedBB(c).grow(GateLayout.BOSS_HALF, GateLayout.BOSS_H, GateLayout.BOSS_HALF), e -> e instanceof IMob)) {
            m.setDead();
        }
        GateRooms.open(w, r, r.layout.rooms.indexOf(bossRoom));
        int coins = coins(rank);
        ensureBoard(w.getScoreboard());
        for (EntityPlayerMP p : r.online()) {
            NBTTagCompound d = Stats.data(p);
            int first = d.getInteger("ua_gate_first");
            boolean isFirst = (first & (1 << rank)) == 0;
            int bonusPct = mutPct + (GateBoons.hasBoon(r, p.getUniqueID(), GateBoons.B_FORTUNE) ? 35 : 0);
            int pay = Math.round((isFirst ? coins * 2 : coins) * (1.0f + bonusPct / 100.0f));
            if (isFirst) {
                d.setInteger("ua_gate_first", first | (1 << rank));
            }
            Coins.add(p, pay);
            SkillServer.score(p, "za_lb_gate", 1 + rank);
            Quests.recordAction(p, "gate_clear", 1);
            Quests.recordAction(p, "gate_rank_" + rank, 1);
            p.sendMessage(new TextComponentString("§a✔ Gate " + GateBlocks.rank(rank) + "§a cleared! §e+" + pay + " Soul Coins"
                    + (bonusPct > 0 ? " §6(+" + bonusPct + "% bonus)" : "")
                    + (isFirst ? " §6(first rank " + GateBlocks.RANK[rank] + " clear: double)" : "") + "§7. The way out glows in the boss room - the gate collapses in 3 minutes."));
            if (p.dimension == GateDimension.ID) {
                title(p, "§6Gate Cleared", GateBlocks.COL[rank] + "Rank " + GateBlocks.RANK[rank] + " §7" + r.theme());
                Fx.sound(p, "minecraft:ui.toast.challenge_complete", 0.9f, 1.0f);
            }
        }
        Gate g = data().gates.get(r.gate.id);
        if (g != null) {
            removeGate(g, null);
        }
        Fx.sendFar(w, Fx.CINE, GateBuilder.THEME_EL[r.gate.theme], c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 0.0, 0.0, 0.0, 2.0, 5.0, 40, -1, 96.0);
    }

    static void ensureBoard(Scoreboard sb) {
        if (sb.getObjective("za_lb_gate") == null) {
            sb.addScoreObjective("za_lb_gate", IScoreCriteria.DUMMY).setDisplayName("Gates Cleared");
        }
    }

    // ------------------------------------------------------------------ rules inside the gate dimension

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (GateDimension.is(e.getWorld()) && (e.getPlayer() == null || !e.getPlayer().capabilities.isCreativeMode)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlace(BlockEvent.PlaceEvent e) {
        if (GateDimension.is(e.getWorld()) && (e.getPlayer() == null || !e.getPlayer().capabilities.isCreativeMode)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBucket(FillBucketEvent e) {
        if (GateDimension.is(e.getWorld()) && !e.getEntityPlayer().capabilities.isCreativeMode) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        if (!GateDimension.is(e.getWorld())) {
            return;
        }
        if (!e.getEntityPlayer().capabilities.isCreativeMode) {
            ItemStack held = e.getItemStack();
            if (held.getItem() instanceof ItemBlock || held.getItem() instanceof ItemBucket || held.getItem() instanceof ItemFlintAndSteel || held.getItem() instanceof ItemFireball) {
                e.setUseItem(Event.Result.DENY);
            }
        }
        if (!e.getWorld().isRemote && e.getEntityPlayer() instanceof EntityPlayerMP) {
            IBlockState st = e.getWorld().getBlockState(e.getPos());
            net.minecraft.block.Block blk = st.getBlock();
            EntityPlayerMP mp = (EntityPlayerMP) e.getEntityPlayer();
            WorldServer ws = (WorldServer) e.getWorld();
            if (blk == Blocks.LEVER && GateRooms.onLever(ws, mp, e.getPos())) {
                e.setCanceled(true);
            } else if ((blk == Blocks.ENCHANTING_TABLE || (blk == GateBlocks.SHRINE_CORE && st.getValue(GateBlocks.ShrineCore.KIND) == 0))
                    && GateRooms.onRestShrine(ws, mp, e.getPos())) {
                e.setCanceled(true);
            } else if ((blk == Blocks.REDSTONE_BLOCK || blk == Blocks.REDSTONE_TORCH || (blk == GateBlocks.SHRINE_CORE && st.getValue(GateBlocks.ShrineCore.KIND) == 1))
                    && GateRooms.onCursedAltar(ws, mp, e.getPos())) {
                e.setCanceled(true);
            } else if (e.getHand() == net.minecraft.util.EnumHand.MAIN_HAND && GateRooms.onBlockClick(ws, mp, e.getPos())) {
                e.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onExplode(ExplosionEvent.Detonate e) {
        if (GateDimension.is(e.getWorld())) {
            e.getAffectedBlocks().clear();
            // Shattered Rift Crystals (EntityEnderCrystal) should burst cleanly without nuking players
            if (e.getExplosion().getExplosivePlacedBy() == null) {
                e.getAffectedEntities().clear();
            }
        }
    }

    /** In the gate dimension only monsters of a live run may exist; leftovers (an old run's, reloaded with their chunk) vanish. */
    @SubscribeEvent
    public static void onJoin(net.minecraftforge.event.entity.EntityJoinWorldEvent e) {
        Entity en = e.getEntity();
        if (e.getWorld().isRemote || !GateDimension.is(e.getWorld()) || !(en instanceof EntityLiving)) {
            return;
        }
        Run r = runAt(en.posX, en.posZ);
        boolean ok = r != null && r.state != FAILED && (!en.getTags().contains(TAG) || en.getEntityData().getInteger("ua_gate_run") == r.id);
        if (!ok) {
            en.setDead();
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onGrief(net.minecraftforge.event.entity.EntityMobGriefingEvent e) {
        if (e.getEntity() != null && GateDimension.is(e.getEntity().world)) {
            e.setResult(Event.Result.DENY);
        }
    }

    // ------------------------------------------------------------------ dying inside keeps your things

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead.world.isRemote) {
            return;
        }
        if (dead instanceof EntityPlayerMP && GateDimension.is(dead.world) && (!(dead instanceof net.minecraftforge.common.util.FakePlayer) || TESTERS.contains(dead))
                && !dead.world.getGameRules().getBoolean("keepInventory")) {
            EntityPlayerMP p = (EntityPlayerMP) dead;
            NBTTagCompound t = new NBTTagCompound();
            t.setTag("inv", p.inventory.writeToNBT(new NBTTagList()));
            t.setInteger("lvl", p.experienceLevel);
            t.setInteger("total", p.experienceTotal);
            t.setFloat("xp", p.experience);
            KEEP.put(p.getUniqueID(), t);
            p.inventory.clear();
            Run r = runOfMember(p.getUniqueID());
            if (r != null) {
                if (r.tower) {
                    AbyssTower.onTowerDeath(p, r);
                } else {
                    p.sendMessage(new TextComponentString("§7You fall in the gate, but keep your things. Walk back into the gate to rejoin your party while the run lasts."));
                }
            }
            return;
        }
        if (dead instanceof EntityLiving && dead.getTags().contains(TAG + "_break")) {
            GateBreak.onBossDeath((EntityLiving) dead);
        }
    }

    @SubscribeEvent
    public static void onDrops(PlayerDropsEvent e) {
        if (KEEP.containsKey(e.getEntityPlayer().getUniqueID())) {
            List<ItemStack> extra = new ArrayList<ItemStack>();
            for (EntityItem it : e.getDrops()) {
                extra.add(it.getItem());
            }
            KEEP_EXTRA.put(e.getEntityPlayer().getUniqueID(), extra);
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onXp(LivingExperienceDropEvent e) {
        if (e.getEntityLiving() instanceof EntityPlayer && KEEP.containsKey(e.getEntityLiving().getUniqueID())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        if (!e.isWasDeath()) {
            return;
        }
        UUID u = e.getEntityPlayer().getUniqueID();
        NBTTagCompound t = KEEP.remove(u);
        if (t == null) {
            return;
        }
        EntityPlayer p = e.getEntityPlayer();
        p.inventory.readFromNBT(t.getTagList("inv", Constants.NBT.TAG_COMPOUND));
        p.experienceLevel = t.getInteger("lvl");
        p.experienceTotal = t.getInteger("total");
        p.experience = t.getFloat("xp");
        List<ItemStack> extra = KEEP_EXTRA.remove(u);
        if (extra != null) {
            for (ItemStack s : extra) {
                if (!p.inventory.addItemStackToInventory(s)) {
                    p.dropItem(s, false);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.player instanceof EntityPlayerMP) || e.player.dimension != GateDimension.ID) {
            return;
        }
        Run r = runOfMember(e.player.getUniqueID());
        if (r == null || r.state == FAILED || !r.inSlot(e.player.posX, e.player.posZ)) {
            SEND_HOME.add(e.player.getUniqueID());
        }
    }

    @SubscribeEvent
    public static void onRespawn(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent e) {
        Run r = runOfMember(e.player.getUniqueID());
        if (r != null && r.live() && !e.isEndConquered()) {
            e.player.sendMessage(new TextComponentString("§dYour gate run is still going (" + Math.max(0L, (r.deadline - now()) / 20L) / 60L + " min left). Return to the gate at "
                    + r.gate.x + ", " + r.gate.z + " to rejoin."));
        }
    }

    /** Key drops from bosses fought in the Overworld. */
    @SubscribeEvent
    public static void onBossDrops(LivingDropsEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead.world.isRemote || GateDimension.is(dead.world) || !Balance.get().gates) {
            return;
        }
        Random r = dead.getRNG();
        int rank = -1;
        if (dead instanceof EntityFaction && ((EntityFaction) dead).isBoss() && r.nextInt(100) < 15) {
            rank = r.nextInt(100) < 60 ? 1 : 2;
        } else if (dead instanceof EntityLSBoss && !((EntityLSBoss) dead).isLesser() && r.nextInt(100) < 20) {
            rank = r.nextInt(100) < 70 ? 4 : 5;
        }
        if (rank >= 0) {
            e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.5, dead.posZ, GateBlocks.Key.of(rank)));
        }
    }

    /** Called when the server stops: runs are not saved, so anyone inside comes home on their next login. */
    static void reset() {
        RUNS.clear();
        HEIGHTS.clear();
        HEIGHTS_SET.clear();
        CLEARING.clear();
        CLEARING_SLOTS.clear();
        ENTER_CD.clear();
        SEND_HOME.clear();
        BREAK_MOBS.clear();
        BREAK_BOSS_MISSING.clear();
        TESTERS.clear();
    }

    static List<String> info() {
        List<String> out = new ArrayList<String>();
        for (Gate g : data().gates.values()) {
            Run r = runOf(g);
            out.add("#" + g.id + " " + GateBlocks.rank(g.rank) + "§r " + GateBuilder.THEME[g.theme] + " at " + g.x + " " + g.y + " " + g.z + (g.key ? " (key)" : "")
                    + (g.broken ? " §cBROKEN wave " + g.breakWave : "") + (r != null ? " §arun " + r.id + " " + STATE[r.state] + " " + r.members.size() + "/" + cap(g.rank) : ""));
        }
        for (Iterator<Run> it = RUNS.values().iterator(); it.hasNext(); ) {
            Run r = it.next();
            if (data().gates.get(r.gate.id) == null) {
                out.add("run " + r.id + " (gate gone) " + STATE[r.state] + " slot " + r.slot);
            }
        }
        return out;
    }
}
