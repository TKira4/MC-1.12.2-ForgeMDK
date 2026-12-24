package com.imba.undyingarcana;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.BlockWorkbench;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Clans and bases. A Soul Shrine claimed by a clan is its Base Core: a protected square around it,
 * stronger blocks, blocked zombie spawns. Members have roles, the clan has a coin treasury and allies.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class Clans {
    public static final int MAX_LEVEL = 5;
    public static final int[] RADIUS = {0, 16, 24, 32, 40, 48};
    public static final float[] DURABILITY = {1.0f, 1.5f, 2.0f, 3.0f, 4.0f, 5.0f};
    public static final int[] NPC_SLOTS = {0, 1, 2, 3, 4, 5};
    public static final int[] SHRINE_HP = {0, 1000, 1600, 2400, 3200, 4000};
    public static final int[] UP_COINS = {0, 0, 600, 1200, 2000, 3200};
    public static final int[] UP_OBSIDIAN = {0, 0, 8, 12, 16, 24};
    public static final int[] UP_DIAMOND = {0, 0, 1, 2, 4, 8};
    public static final int[] UP_SHARD = {0, 0, 0, 1, 1, 2};
    public static final int[] FORT_COST = {350, 750, 1400};
    public static final String[] FORT_NAMES = {"Aegis Ward", "Turret Conduit", "Garrison Armory", "Sanctuary Hearth"};
    public static final String[] FORT_DESC = {
            "Core Max HP +25/50/80%, siege dmg -15/28/40% & passive Core regen",
            "Base Arcane Turrets: +20/40/65% dmg, +3/6/9m range, faster fire",
            "Clan NPCs & Mercenaries: +25/50/80% HP, +20/40/65% dmg & Diamond gear",
            "In-base Aura: Regen I -> +Mana/Speed I -> Strength & Resist in sieges"
    };
    public static final int RALLY_COST = 100;
    public static final long RALLY_CD = 3600L; // 3 minutes
    public static final int FOUND_COST = 300;
    /** Bases must be this far apart (two level 5 squares never overlap). */
    public static final int BASE_GAP = 100;
    public static final int MAX_MEMBERS = 12;

    public static final int ROLE_MEMBER = 0;
    public static final int ROLE_OFFICER = 1;
    public static final int ROLE_LEADER = 2;
    public static final String[] ROLE_NAMES = {"Member", "Officer", "Leader"};

    // Member permissions (bits)
    public static final int P_BUILD = 1, P_CHESTS = 2, P_NPC = 4, P_UPGRADE = 8, P_WITHDRAW = 16, P_INVITE = 32, P_ALLY = 64;
    public static final int P_ALL = 127;
    public static final String[] PERM_NAMES = {"Build and break", "Open chests", "Hire, dismiss NPCs", "Upgrade core", "Withdraw treasury", "Invite, kick", "Alliances"};
    // Ally (guest) permissions in our base (bits)
    public static final int G_DOORS = 1, G_CRAFT = 2, G_CHESTS = 4, G_BUILD = 8;
    public static final String[] GUEST_NAMES = {"Open doors and gates", "Use crafting stations", "Open chests", "Build and break"};

    private static final Gson GSON = new Gson();
    /** Last shrine each player opened: "dim x y z". */
    private static final Map<UUID, int[]> OPENED = new HashMap<>();
    private static final Map<UUID, Long> LAST_WARN = new HashMap<>();

    private Clans() {
    }

    // ------------------------------------------------------------------ data

    public static final class Clan {
        public String id;
        public String name;
        public int level = 1;
        public boolean hasBase;
        public int dim, x, y, z;
        public final LinkedHashMap<String, Integer> members = new LinkedHashMap<>();
        public final Map<String, String> names = new HashMap<>();
        public final Map<String, Integer> contrib = new HashMap<>();
        public long treasury;
        public final Set<String> allies = new HashSet<>();
        public final Set<String> allyInvites = new HashSet<>();
        public final Set<String> playerInvites = new HashSet<>();
        public int permOfficer = P_ALL & ~P_ALLY;
        public int permMember = P_BUILD | P_CHESTS;
        public int guest = G_DOORS | G_CRAFT;
        public int shrineHp;
        /** Shrine at 0 HP during a Blood Moon: no spawn block, no block strength until dawn. */
        public boolean broken;
        public long lastPayDay = Long.MIN_VALUE;
        public int upWard, upTurret, upGarrison, upHearth;
        public long lastRallyTick = -10000L;
        public final List<Npc> npcs = new ArrayList<>();
        public final List<String[]> log = new ArrayList<>();
        /** Shared quest progress: quest id -> {p: int[], day: long}. Members see the best of their own and this. */
        public NBTTagCompound quests = new NBTTagCompound();

        Npc npc(String id) {
            for (Npc n : this.npcs) {
                if (n.id.equals(id)) {
                    return n;
                }
            }
            return null;
        }

        int wages() {
            int w = 0;
            for (Npc n : this.npcs) {
                w += EntityClanNPC.WAGE[n.type];
            }
            return w;
        }

        int perms(String uuid) {
            Integer r = this.members.get(uuid);
            if (r == null) {
                return 0;
            }
            return r == ROLE_LEADER ? P_ALL : (r == ROLE_OFFICER ? this.permOfficer : this.permMember);
        }

        public int radius() {
            return RADIUS[Math.max(1, Math.min(MAX_LEVEL, this.level))];
        }

        public int maxShrineHp() {
            float[] mult = {1.0f, 1.25f, 1.50f, 1.80f};
            int base = SHRINE_HP[Math.max(1, Math.min(MAX_LEVEL, this.level))];
            return Math.round(base * mult[Math.max(0, Math.min(3, this.upWard))]);
        }

        public int fortLevel(int idx) {
            return idx == 0 ? this.upWard : (idx == 1 ? this.upTurret : (idx == 2 ? this.upGarrison : this.upHearth));
        }

        public void setFortLevel(int idx, int val) {
            int v = Math.max(0, Math.min(3, val));
            if (idx == 0) this.upWard = v;
            else if (idx == 1) this.upTurret = v;
            else if (idx == 2) this.upGarrison = v;
            else this.upHearth = v;
        }

        public boolean contains(World w, BlockPos p) {
            if (!this.hasBase || w.provider.getDimension() != this.dim) {
                return false;
            }
            int r = this.radius();
            return Math.abs(p.getX() - this.x) <= r && Math.abs(p.getZ() - this.z) <= r;
        }

        public String leader() {
            for (Map.Entry<String, Integer> e : this.members.entrySet()) {
                if (e.getValue() == ROLE_LEADER) {
                    return e.getKey();
                }
            }
            return null;
        }

        void addLog(World w, String text, long amount) {
            long day = w.getMinecraftServer() != null ? w.getMinecraftServer().getWorld(0).getWorldTime() / 24000L : 0L;
            this.log.add(0, new String[]{"Day " + day, text, amount == 0 ? "" : (amount > 0 ? "+" : "") + String.format("%,d", amount)});
            while (this.log.size() > 30) {
                this.log.remove(this.log.size() - 1);
            }
        }

        NBTTagCompound write() {
            NBTTagCompound n = new NBTTagCompound();
            n.setString("id", this.id);
            n.setString("name", this.name);
            n.setInteger("lvl", this.level);
            n.setBoolean("base", this.hasBase);
            n.setIntArray("pos", new int[]{this.dim, this.x, this.y, this.z});
            NBTTagList ml = new NBTTagList();
            for (Map.Entry<String, Integer> e : this.members.entrySet()) {
                NBTTagCompound m = new NBTTagCompound();
                m.setString("u", e.getKey());
                m.setInteger("r", e.getValue());
                m.setString("n", this.names.getOrDefault(e.getKey(), "?"));
                m.setInteger("c", this.contrib.getOrDefault(e.getKey(), 0));
                ml.appendTag(m);
            }
            n.setTag("members", ml);
            n.setLong("bank", this.treasury);
            n.setTag("allies", strings(this.allies));
            n.setTag("allyInv", strings(this.allyInvites));
            n.setTag("plInv", strings(this.playerInvites));
            n.setInteger("pOff", this.permOfficer);
            n.setInteger("pMem", this.permMember);
            n.setInteger("guest", this.guest);
            n.setInteger("hp", this.shrineHp);
            n.setBoolean("broken", this.broken);
            n.setLong("payDay", this.lastPayDay);
            n.setInteger("uW", this.upWard);
            n.setInteger("uT", this.upTurret);
            n.setInteger("uG", this.upGarrison);
            n.setInteger("uH", this.upHearth);
            n.setLong("rally", this.lastRallyTick);
            NBTTagList nl = new NBTTagList();
            for (Npc x : this.npcs) {
                nl.appendTag(x.write());
            }
            n.setTag("npcs", nl);
            NBTTagList lg = new NBTTagList();
            for (String[] l : this.log) {
                NBTTagCompound e = new NBTTagCompound();
                e.setString("d", l[0]);
                e.setString("t", l[1]);
                e.setString("a", l[2]);
                lg.appendTag(e);
            }
            n.setTag("log", lg);
            n.setTag("quests", this.quests);
            return n;
        }

        static Clan read(NBTTagCompound n) {
            Clan c = new Clan();
            c.id = n.getString("id");
            c.name = n.getString("name");
            c.level = Math.max(1, Math.min(MAX_LEVEL, n.getInteger("lvl")));
            c.hasBase = n.getBoolean("base");
            int[] p = n.getIntArray("pos");
            if (p.length == 4) {
                c.dim = p[0];
                c.x = p[1];
                c.y = p[2];
                c.z = p[3];
            }
            NBTTagList ml = n.getTagList("members", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < ml.tagCount(); ++i) {
                NBTTagCompound m = ml.getCompoundTagAt(i);
                c.members.put(m.getString("u"), m.getInteger("r"));
                c.names.put(m.getString("u"), m.getString("n"));
                c.contrib.put(m.getString("u"), m.getInteger("c"));
            }
            c.treasury = n.getLong("bank");
            readStrings(n.getTagList("allies", Constants.NBT.TAG_STRING), c.allies);
            readStrings(n.getTagList("allyInv", Constants.NBT.TAG_STRING), c.allyInvites);
            readStrings(n.getTagList("plInv", Constants.NBT.TAG_STRING), c.playerInvites);
            c.permOfficer = n.getInteger("pOff");
            c.permMember = n.getInteger("pMem");
            c.guest = n.getInteger("guest");
            c.shrineHp = n.getInteger("hp");
            c.broken = n.getBoolean("broken");
            c.lastPayDay = n.hasKey("payDay") ? n.getLong("payDay") : Long.MIN_VALUE;
            c.upWard = Math.max(0, Math.min(3, n.getInteger("uW")));
            c.upTurret = Math.max(0, Math.min(3, n.getInteger("uT")));
            c.upGarrison = Math.max(0, Math.min(3, n.getInteger("uG")));
            c.upHearth = Math.max(0, Math.min(3, n.getInteger("uH")));
            c.lastRallyTick = n.hasKey("rally") ? n.getLong("rally") : -10000L;
            NBTTagList nl = n.getTagList("npcs", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < nl.tagCount(); ++i) {
                c.npcs.add(Npc.read(nl.getCompoundTagAt(i)));
            }
            NBTTagList lg = n.getTagList("log", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < lg.tagCount(); ++i) {
                NBTTagCompound e = lg.getCompoundTagAt(i);
                c.log.add(new String[]{e.getString("d"), e.getString("t"), e.getString("a")});
            }
            c.quests = n.getCompoundTag("quests");
            return c;
        }
    }

    /** A hired NPC. The entity's UUID changes each time it comes back. */
    public static final class Npc {
        public String id = "";
        public int type;
        public String name = "";
        public boolean dead;
        public long respawnDay;
        public int hp, hpMax;
        public int stance = EntityClanNPC.STANCE_GUARD;
        public String followUuid = "";

        NBTTagCompound write() {
            NBTTagCompound n = new NBTTagCompound();
            n.setString("id", this.id);
            n.setInteger("t", this.type);
            n.setString("n", this.name);
            n.setBoolean("dead", this.dead);
            n.setLong("back", this.respawnDay);
            n.setInteger("hp", this.hp);
            n.setInteger("hpMax", this.hpMax);
            n.setInteger("st", this.stance);
            n.setString("fu", this.followUuid == null ? "" : this.followUuid);
            return n;
        }

        static Npc read(NBTTagCompound n) {
            Npc x = new Npc();
            x.id = n.getString("id");
            x.type = Math.max(0, Math.min(EntityClanNPC.TYPES - 1, n.getInteger("t")));
            x.name = n.getString("n");
            x.dead = n.getBoolean("dead");
            x.respawnDay = n.getLong("back");
            x.hp = n.getInteger("hp");
            x.hpMax = n.getInteger("hpMax");
            x.stance = n.hasKey("st") ? Math.max(0, Math.min(2, n.getInteger("st"))) : EntityClanNPC.STANCE_GUARD;
            x.followUuid = n.getString("fu");
            return x;
        }
    }

    private static NBTTagList strings(Set<String> s) {
        NBTTagList l = new NBTTagList();
        for (String v : s) {
            l.appendTag(new NBTTagString(v));
        }
        return l;
    }

    private static void readStrings(NBTTagList l, Set<String> out) {
        for (int i = 0; i < l.tagCount(); ++i) {
            out.add(l.getStringTagAt(i));
        }
    }

    public static class Data extends WorldSavedData {
        public final Map<String, Clan> clans = new LinkedHashMap<>();
        public final Map<String, String> byPlayer = new HashMap<>();

        public Data(String name) {
            super(name);
        }

        void reindex() {
            this.byPlayer.clear();
            for (Clan c : this.clans.values()) {
                for (String u : c.members.keySet()) {
                    this.byPlayer.put(u, c.id);
                }
            }
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            this.clans.clear();
            NBTTagList l = n.getTagList("clans", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < l.tagCount(); ++i) {
                Clan c = Clan.read(l.getCompoundTagAt(i));
                if (!c.members.isEmpty()) {
                    this.clans.put(c.id, c);
                }
            }
            this.reindex();
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound n) {
            NBTTagList l = new NBTTagList();
            for (Clan c : this.clans.values()) {
                l.appendTag(c.write());
            }
            n.setTag("clans", l);
            return n;
        }
    }

    public static Data data(World w) {
        World ow = w.getMinecraftServer() != null ? w.getMinecraftServer().getWorld(0) : w;
        Data d = (Data) ow.getMapStorage().getOrLoadData(Data.class, "ua_clans");
        if (d == null) {
            d = new Data("ua_clans");
            ow.getMapStorage().setData("ua_clans", d);
        }
        return d;
    }

    public static Clan clanOf(EntityPlayer p) {
        if (p == null || p.world.isRemote) {
            return null;
        }
        Data d = data(p.world);
        String id = d.byPlayer.get(p.getUniqueID().toString());
        return id == null ? null : d.clans.get(id);
    }

    public static Clan byName(World w, String name) {
        for (Clan c : data(w).clans.values()) {
            if (c.name.equalsIgnoreCase(name)) {
                return c;
            }
        }
        return null;
    }

    public static Clan baseAt(World w, BlockPos pos) {
        if (w == null || w.isRemote || w.getMinecraftServer() == null) {
            return null;
        }
        for (Clan c : data(w).clans.values()) {
            if (c.contains(w, pos)) {
                return c;
            }
        }
        return null;
    }

    /** Clan whose base core is the shrine at this exact position. */
    public static Clan shrineOwner(World w, BlockPos pos) {
        for (Clan c : data(w).clans.values()) {
            if (c.hasBase && c.dim == w.provider.getDimension() && c.x == pos.getX() && c.y == pos.getY() && c.z == pos.getZ()) {
                return c;
            }
        }
        return null;
    }

    public static boolean friendly(EntityPlayer a, EntityPlayer b) {
        Clan ca = clanOf(a);
        Clan cb = clanOf(b);
        return ca != null && cb != null && (ca == cb || ca.allies.contains(cb.id));
    }

    /** Member of the clan, or of an allied clan. */
    public static boolean friendlyTo(EntityPlayer p, String clanId) {
        Clan mine = clanOf(p);
        if (mine == null) {
            return false;
        }
        if (mine.id.equals(clanId)) {
            return true;
        }
        Clan c = data(p.world).clans.get(clanId);
        return c != null && c.allies.contains(mine.id);
    }

    public static boolean alliedClans(World w, String a, String b) {
        if (a.equals(b)) {
            return true;
        }
        Clan c = data(w).clans.get(a);
        return c != null && c.allies.contains(b);
    }

    public static String clanName(World w, String id) {
        Clan c = data(w).clans.get(id);
        return c == null ? "nobody" : c.name;
    }

    // ------------------------------------------------------------------ rules used by other systems

    /** How many times longer mobs need to break a block at pos. */
    public static float durability(World w, BlockPos pos) {
        Clan c = baseAt(w, pos);
        return c == null || c.broken ? 1.0f : DURABILITY[c.level];
    }

    /** True if a hostile spawn at pos must be refused. */
    public static boolean blocksSpawn(World w, BlockPos pos, boolean bloodMoon) {
        Clan c = baseAt(w, pos);
        if (c == null || c.broken) {
            return false;
        }
        if (!bloodMoon) {
            return true;
        }
        if (c.level >= 5) {
            return true;
        }
        return c.level >= 3 && w.rand.nextBoolean();
    }

    private static boolean bypass(EntityPlayer p) {
        return p == null || p.capabilities.isCreativeMode || p.isSpectator();
    }

    private static boolean may(EntityPlayer p, Clan c, int memberPerm, int guestPerm) {
        String u = p.getUniqueID().toString();
        if (c.members.containsKey(u)) {
            return (c.perms(u) & memberPerm) != 0;
        }
        Clan mine = clanOf(p);
        return mine != null && c.allies.contains(mine.id) && (c.guest & guestPerm) != 0;
    }

    public static boolean canBuild(EntityPlayer p, BlockPos pos) {
        if (bypass(p)) {
            return true;
        }
        Clan c = baseAt(p.world, pos);
        return c == null || may(p, c, P_BUILD, G_BUILD);
    }

    private static void warn(EntityPlayer p, Clan c, String what) {
        long now = p.world.getTotalWorldTime();
        Long last = LAST_WARN.get(p.getUniqueID());
        if (last != null && now - last < 30L) {
            return;
        }
        LAST_WARN.put(p.getUniqueID(), now);
        p.sendStatusMessage(new TextComponentString("\u00a7c" + c.name + "'s base: you can't " + what + " here."), true);
    }

    // ------------------------------------------------------------------ protection events

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent e) {
        EntityPlayer p = e.getPlayer();
        World w = e.getWorld();
        if (w.isRemote || p == null) {
            return;
        }
        Clan c = baseAt(w, e.getPos());
        if (c == null) {
            return;
        }
        Clan owner = e.getState().getBlock() == ModItems.SHRINE ? shrineOwner(w, e.getPos()) : null;
        if (owner != null) {
            String u = p.getUniqueID().toString();
            Integer role = owner.members.get(u);
            if (!p.capabilities.isCreativeMode && (role == null || role != ROLE_LEADER)) {
                e.setCanceled(true);
                p.sendStatusMessage(new TextComponentString("\u00a7cOnly the leader can take down the Base Core."), true);
                return;
            }
            owner.hasBase = false;
            owner.addLog(w, p.getName() + " took down the Base Core", 0);
            data(w).markDirty();
            tell(w, owner, "\u00a76" + p.getName() + " took down the Base Core. The base is no longer protected (level " + owner.level + " is kept).");
            return;
        }
        if (!canBuild(p, e.getPos())) {
            e.setCanceled(true);
            warn(p, c, "break blocks");
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlace(BlockEvent.PlaceEvent e) {
        EntityPlayer p = e.getPlayer();
        if (e.getWorld().isRemote || p == null) {
            return;
        }
        if (!canBuild(p, e.getPos())) {
            e.setCanceled(true);
            Clan c = baseAt(e.getWorld(), e.getPos());
            if (c != null) {
                warn(p, c, "build");
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        EntityPlayer p = e.getEntityPlayer();
        World w = e.getWorld();
        if (w.isRemote || bypass(p)) {
            return;
        }
        Clan c = baseAt(w, e.getPos());
        if (c == null) {
            return;
        }
        IBlockState s = w.getBlockState(e.getPos());
        Block b = s.getBlock();
        if (b == ModItems.SHRINE) {
            return;
        }
        boolean door = b instanceof BlockDoor || b instanceof BlockTrapDoor || b instanceof BlockFenceGate || b instanceof BlockLever || b instanceof BlockButton;
        boolean craft = b instanceof BlockWorkbench || b instanceof UABlock || b == Blocks.ENCHANTING_TABLE || b == Blocks.ANVIL;
        boolean container = !door && !craft && b.hasTileEntity(s);
        boolean ok;
        if (door) {
            ok = c.members.containsKey(p.getUniqueID().toString()) || may(p, c, 0, G_DOORS);
        } else if (craft) {
            ok = c.members.containsKey(p.getUniqueID().toString()) || may(p, c, 0, G_CRAFT);
        } else if (container) {
            ok = may(p, c, P_CHESTS, G_CHESTS);
        } else {
            return;
        }
        if (!ok) {
            e.setUseBlock(Event.Result.DENY);
            warn(p, c, door ? "open doors" : (craft ? "use stations" : "open that"));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBucket(FillBucketEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        if (e.getWorld().isRemote || e.getTarget() == null || e.getTarget().getBlockPos() == null) {
            return;
        }
        BlockPos pos = e.getTarget().getBlockPos();
        if (!canBuild(p, pos) || !canBuild(p, pos.offset(e.getTarget().sideHit))) {
            e.setCanceled(true);
        }
    }

    private static boolean protectedEntity(Entity t) {
        return t instanceof EntityHanging || t instanceof EntityArmorStand || t instanceof EntityMinecart;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttackEntity(AttackEntityEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        Entity t = e.getTarget();
        if (p.world.isRemote || !protectedEntity(t)) {
            return;
        }
        if (!canBuild(p, t.getPosition())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteractEntity(PlayerInteractEvent.EntityInteract e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p.world.isRemote || !protectedEntity(e.getTarget())) {
            return;
        }
        if (!canBuild(p, e.getTarget().getPosition())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteractEntityAt(PlayerInteractEvent.EntityInteractSpecific e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p.world.isRemote || !protectedEntity(e.getTarget())) {
            return;
        }
        if (!canBuild(p, e.getTarget().getPosition())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplode(ExplosionEvent.Detonate e) {
        World w = e.getWorld();
        if (w.isRemote) {
            return;
        }
        e.getAffectedBlocks().removeIf(pos -> baseAt(w, pos) != null);
        e.getAffectedEntities().removeIf(t -> protectedEntity(t) && baseAt(w, t.getPosition()) != null);
    }

    /** No friendly fire between members of one clan or allied clans. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent e) {
        if (!(e.getEntityLiving() instanceof EntityPlayer) || e.getEntityLiving().world.isRemote) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        if (src instanceof EntityClanNPC) {
            e.setCanceled(true);
            return;
        }
        if (src instanceof EntityPlayer && src != e.getEntityLiving() && friendly((EntityPlayer) src, (EntityPlayer) e.getEntityLiving())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCheckSpawn(LivingSpawnEvent.CheckSpawn e) {
        if (e.isSpawner() || !(e.getEntityLiving() instanceof IMob) || e.getWorld().isRemote) {
            return;
        }
        World w = e.getWorld();
        BlockPos pos = new BlockPos(e.getX(), e.getY(), e.getZ());
        if (blocksSpawn(w, pos, ZombieDirector.isBloodMoon(w))) {
            e.setResult(Event.Result.DENY);
        }
    }

    // ------------------------------------------------------------------ shrine opening and state

    /** Called when a player opens a Soul Shrine. */
    public static void opened(EntityPlayerMP p, BlockPos pos) {
        OPENED.put(p.getUniqueID(), new int[]{p.world.provider.getDimension(), pos.getX(), pos.getY(), pos.getZ()});
        send(p);
    }

    private static BlockPos openedPos(EntityPlayerMP p) {
        int[] o = OPENED.get(p.getUniqueID());
        if (o == null || o[0] != p.world.provider.getDimension()) {
            return null;
        }
        BlockPos pos = new BlockPos(o[1], o[2], o[3]);
        if (p.world.getBlockState(pos).getBlock() != ModItems.SHRINE || p.getDistanceSqToCenter(pos) > 100.0) {
            return null;
        }
        return pos;
    }

    public static final class View {
        public boolean hasClan;
        public String name = "";
        public int level, radius, npcSlots, hp, hpMax, myRole;
        public float durability;
        public long treasury;
        public int myPerms, permOfficer, permMember, guest;
        public boolean bloodMoonNow;
        public List<Member> members = new ArrayList<>();
        public List<Other> allies = new ArrayList<>();
        public List<Other> invites = new ArrayList<>();
        public List<String[]> log = new ArrayList<>();
        public List<String> playerInvites = new ArrayList<>();
        // the shrine that was opened
        public int shrine; // 0 none/too far, 1 free, 2 ours, 3 another clan's
        public String shrineClan = "";
        public int shrineLevel;
        public boolean shrineAlly;
        public boolean hasBase;
        public String baseWhere = "";
        public String foundNote = "";
        public boolean canFound;
        public int foundCost = FOUND_COST;
        // next level
        public int nextLevel, nRadius, nSlots, nHp, nCoins, nObs, nDia, nShard, hObs, hDia, hShard;
        public float nDur;
        public String[] permNames = PERM_NAMES;
        public String[] guestNames = GUEST_NAMES;
        // NPCs, siege and Fortress upgrades
        public boolean broken;
        public int wages;
        public int upWard, upTurret, upGarrison, upHearth;
        public int turrets, turretCap, rallyLeftSec;
        public List<NpcView> npcs = new ArrayList<>();
    }

    public static final class NpcView {
        public String id, name;
        public int type, hp, hpMax, stance;
        public boolean dead;
    }

    public static final class Member {
        public String uuid, name;
        public int role, contrib;
        public boolean online;
    }

    public static final class Other {
        public String id, name;
        public int level, members;
        public String where = "";
    }

    public static String state(EntityPlayerMP p) {
        View v = new View();
        Data d = data(p.world);
        Clan c = clanOf(p);
        MinecraftServer srv = p.getServer();
        v.bloodMoonNow = ZombieDirector.isBloodMoon(srv.getWorld(0));
        if (c != null) {
            String me = p.getUniqueID().toString();
            v.hasClan = true;
            v.name = c.name;
            v.level = c.level;
            v.radius = c.radius();
            v.durability = DURABILITY[c.level];
            v.npcSlots = NPC_SLOTS[c.level];
            v.hp = c.shrineHp;
            v.hpMax = c.maxShrineHp();
            v.treasury = c.treasury;
            v.myRole = c.members.getOrDefault(me, 0);
            v.myPerms = c.perms(me);
            v.permOfficer = c.permOfficer;
            v.permMember = c.permMember;
            v.guest = c.guest;
            v.hasBase = c.hasBase;
            v.broken = c.broken;
            v.wages = c.wages();
            v.upWard = c.upWard;
            v.upTurret = c.upTurret;
            v.upGarrison = c.upGarrison;
            v.upHearth = c.upHearth;
            WorldServer cw = c.hasBase ? srv.getWorld(c.dim) : null;
            v.turrets = cw != null ? ArcaneTurret.countInBase(cw, c) : 0;
            v.turretCap = ArcaneTurret.maxTurretsFor(c);
            long rLeft = (c.lastRallyTick + RALLY_CD) - srv.getWorld(0).getTotalWorldTime();
            v.rallyLeftSec = rLeft > 0L ? (int) (rLeft / 20L) : 0;
            for (Npc n : c.npcs) {
                NpcView x = new NpcView();
                x.id = n.id;
                x.name = n.name;
                x.type = n.type;
                x.hp = n.hp;
                x.hpMax = n.hpMax;
                x.stance = n.stance;
                x.dead = n.dead;
                v.npcs.add(x);
            }
            if (c.hasBase) {
                v.baseWhere = c.x + ", " + c.y + ", " + c.z + (c.dim == 0 ? "" : " (dim " + c.dim + ")");
            }
            List<Member> ms = new ArrayList<>();
            for (Map.Entry<String, Integer> e : c.members.entrySet()) {
                Member m = new Member();
                m.uuid = e.getKey();
                m.role = e.getValue();
                m.name = c.names.getOrDefault(e.getKey(), "?");
                m.contrib = c.contrib.getOrDefault(e.getKey(), 0);
                m.online = srv.getPlayerList().getPlayerByUUID(UUID.fromString(e.getKey())) != null;
                ms.add(m);
            }
            ms.sort((a, b) -> b.role != a.role ? b.role - a.role : b.contrib - a.contrib);
            v.members = ms;
            for (String id : c.allies) {
                Clan o = d.clans.get(id);
                if (o != null) {
                    v.allies.add(other(o, c));
                }
            }
            for (String id : c.allyInvites) {
                Clan o = d.clans.get(id);
                if (o != null) {
                    v.invites.add(other(o, c));
                }
            }
            v.log = c.log;
            if (c.level < MAX_LEVEL) {
                int n = c.level + 1;
                v.nextLevel = n;
                v.nRadius = RADIUS[n];
                v.nSlots = NPC_SLOTS[n];
                v.nHp = SHRINE_HP[n];
                v.nDur = DURABILITY[n];
                v.nCoins = UP_COINS[n];
                v.nObs = UP_OBSIDIAN[n];
                v.nDia = UP_DIAMOND[n];
                v.nShard = UP_SHARD[n];
                v.hObs = countItem(p, Item.getItemFromBlock(Blocks.OBSIDIAN));
                v.hDia = countItem(p, Items.DIAMOND);
                v.hShard = countItem(p, ModItems.RELIC_SHARD);
            }
        } else {
            for (Clan o : d.clans.values()) {
                if (o.playerInvites.contains(p.getUniqueID().toString())) {
                    v.playerInvites.add(o.name);
                }
            }
        }
        BlockPos pos = openedPos(p);
        if (pos != null) {
            Clan owner = shrineOwner(p.world, pos);
            if (owner == null) {
                v.shrine = 1;
                Clan near = nearBase(p.world, pos, c);
                if (near != null) {
                    v.foundNote = "Too close to " + near.name + "'s base. Bases must be " + BASE_GAP + " blocks apart.";
                } else if (c == null) {
                    v.canFound = true;
                    v.foundNote = "Found a clan and claim this shrine as its Base Core.";
                } else if (c.members.getOrDefault(p.getUniqueID().toString(), 0) != ROLE_LEADER) {
                    v.foundNote = "Only your leader can claim a shrine for " + c.name + ".";
                } else {
                    v.canFound = true;
                    v.foundCost = 0;
                    v.foundNote = c.hasBase ? "Move " + c.name + "'s Base Core here. The old shrine stops protecting." : "Claim this shrine as " + c.name + "'s Base Core.";
                }
            } else if (owner == c) {
                v.shrine = 2;
            } else {
                v.shrine = 3;
                v.shrineClan = owner.name;
                v.shrineLevel = owner.level;
                v.shrineAlly = c != null && owner.allies.contains(c.id);
            }
        }
        return GSON.toJson(v);
    }

    private static Other other(Clan o, Clan from) {
        Other x = new Other();
        x.id = o.id;
        x.name = o.name;
        x.level = o.level;
        x.members = o.members.size();
        if (o.hasBase && from.hasBase && o.dim == from.dim) {
            int dist = (int) Math.sqrt((double) (o.x - from.x) * (o.x - from.x) + (double) (o.z - from.z) * (o.z - from.z));
            x.where = dist + " blocks " + dir(o.x - from.x, o.z - from.z);
        } else if (o.hasBase) {
            x.where = "base at " + o.x + ", " + o.z;
        } else {
            x.where = "no base";
        }
        return x;
    }

    private static String dir(int dx, int dz) {
        String ns = dz < -Math.abs(dx) / 2 ? "north" : (dz > Math.abs(dx) / 2 ? "south" : "");
        String ew = dx > Math.abs(dz) / 2 ? "east" : (dx < -Math.abs(dz) / 2 ? "west" : "");
        return ns.isEmpty() ? ew : (ew.isEmpty() ? ns : ns + "-" + ew);
    }

    private static Clan nearBase(World w, BlockPos pos, Clan except) {
        for (Clan o : data(w).clans.values()) {
            if (o == except || !o.hasBase || o.dim != w.provider.getDimension()) {
                continue;
            }
            if (Math.abs(o.x - pos.getX()) < BASE_GAP && Math.abs(o.z - pos.getZ()) < BASE_GAP) {
                return o;
            }
        }
        return null;
    }

    public static void send(EntityPlayerMP p) {
        SkillNet.NET.sendTo(new SkillNet.MsgClan(state(p)), p);
    }

    private static int countItem(EntityPlayer p, Item item) {
        int n = 0;
        for (ItemStack s : p.inventory.mainInventory) {
            if (!s.isEmpty() && s.getItem() == item) {
                n += s.getCount();
            }
        }
        return n;
    }

    private static void takeItem(EntityPlayer p, Item item, int n) {
        for (ItemStack s : p.inventory.mainInventory) {
            if (n <= 0) {
                return;
            }
            if (!s.isEmpty() && s.getItem() == item) {
                int k = Math.min(n, s.getCount());
                s.shrink(k);
                n -= k;
            }
        }
    }

    // ------------------------------------------------------------------ actions

    public static final int A_FOUND = 1, A_UPGRADE = 2, A_RENAME = 3, A_INVITE = 4, A_KICK = 5, A_PROMOTE = 6, A_DEMOTE = 7,
            A_LEAVE = 8, A_DEPOSIT = 9, A_WITHDRAW = 10, A_ALLY = 11, A_ALLY_ACCEPT = 12, A_ALLY_DECLINE = 13, A_ALLY_BREAK = 14,
            A_PERM = 15, A_GUEST = 16, A_JOIN = 17, A_TRANSFER = 18, A_BORDER = 19, A_REFRESH = 20, A_HIRE = 21, A_DISMISS = 22,
            A_FORT_UP = 23, A_RALLY = 24, A_NPC_STANCE = 25;

    public static void act(EntityPlayerMP p, int op, int a, String s) {
        if (p == null || p.isDead || !Stats.on(p.world)) {
            return;
        }
        String err = act0(p, op, a, s == null ? "" : s.trim());
        if (err != null) {
            p.sendStatusMessage(new TextComponentString("\u00a7c" + err), true);
        }
        send(p);
    }

    private static String act0(EntityPlayerMP p, int op, int a, String s) {
        World w = p.world;
        Data d = data(w);
        Clan c = clanOf(p);
        String me = p.getUniqueID().toString();
        int perms = c == null ? 0 : c.perms(me);
        int role = c == null ? -1 : c.members.getOrDefault(me, 0);
        switch (op) {
            case A_REFRESH:
                return null;
            case A_FOUND: {
                BlockPos pos = openedPos(p);
                if (pos == null) {
                    return "Stand at a Soul Shrine.";
                }
                if (shrineOwner(w, pos) != null) {
                    return "This shrine already belongs to a clan.";
                }
                if (nearBase(w, pos, c) != null) {
                    return "Too close to another base.";
                }
                if (c == null) {
                    String name = cleanName(s);
                    if (name == null) {
                        return "Clan name: 3-20 letters, digits or spaces.";
                    }
                    if (byName(w, name) != null) {
                        return "That name is taken.";
                    }
                    if (!Coins.spend(p, FOUND_COST)) {
                        return "Founding a base costs " + FOUND_COST + " Soul Coins.";
                    }
                    c = new Clan();
                    c.id = UUID.randomUUID().toString();
                    c.name = name;
                    c.members.put(me, ROLE_LEADER);
                    c.names.put(me, p.getName());
                    c.contrib.put(me, 0);
                    d.clans.put(c.id, c);
                    d.byPlayer.put(me, c.id);
                    c.addLog(w, p.getName() + " founded " + name, 0);
                } else if (role != ROLE_LEADER) {
                    return "Only the leader can claim a shrine.";
                } else {
                    c.addLog(w, c.hasBase ? "Base Core moved" : "Base Core claimed", 0);
                }
                c.hasBase = true;
                c.dim = w.provider.getDimension();
                c.x = pos.getX();
                c.y = pos.getY();
                c.z = pos.getZ();
                c.shrineHp = SHRINE_HP[c.level];
                d.markDirty();
                Fx.sound(w, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, "minecraft:block.end_portal_frame.fill", 1.0f, 0.8f);
                tell(w, c, "\u00a76" + c.name + "'s Base Core is set at " + c.x + ", " + c.y + ", " + c.z + ". Radius " + c.radius() + " blocks.");
                border(p, c);
                return null;
            }
            case A_UPGRADE: {
                if (c == null || (perms & P_UPGRADE) == 0) {
                    return "You can't upgrade the core.";
                }
                BlockPos pos = openedPos(p);
                if (pos == null || shrineOwner(w, pos) != c) {
                    return "Stand at your Base Core.";
                }
                if (c.level >= MAX_LEVEL) {
                    return "The core is at its highest level.";
                }
                int n = c.level + 1;
                if (c.treasury < UP_COINS[n]) {
                    return "The treasury needs " + UP_COINS[n] + " Soul Coins.";
                }
                Item obs = Item.getItemFromBlock(Blocks.OBSIDIAN);
                if (countItem(p, obs) < UP_OBSIDIAN[n] || countItem(p, Items.DIAMOND) < UP_DIAMOND[n] || countItem(p, ModItems.RELIC_SHARD) < UP_SHARD[n]) {
                    return "You don't carry all the materials.";
                }
                takeItem(p, obs, UP_OBSIDIAN[n]);
                takeItem(p, Items.DIAMOND, UP_DIAMOND[n]);
                takeItem(p, ModItems.RELIC_SHARD, UP_SHARD[n]);
                p.inventoryContainer.detectAndSendChanges();
                c.treasury -= UP_COINS[n];
                c.level = n;
                c.shrineHp = SHRINE_HP[n];
                c.addLog(w, "Upgrade to Level " + n + " (" + p.getName() + ")", -UP_COINS[n]);
                d.markDirty();
                Fx.sound(w, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, "minecraft:ui.toast.challenge_complete", 1.0f, 1.0f);
                tell(w, c, "\u00a76The Base Core reached level " + n + ": radius " + RADIUS[n] + ", blocks x" + DURABILITY[n] + " stronger.");
                return null;
            }
            case A_RENAME: {
                if (c == null || role != ROLE_LEADER) {
                    return "Only the leader can rename the clan.";
                }
                String name = cleanName(s);
                if (name == null) {
                    return "Clan name: 3-20 letters, digits or spaces.";
                }
                Clan other = byName(w, name);
                if (other != null && other != c) {
                    return "That name is taken.";
                }
                c.addLog(w, "Renamed from " + c.name, 0);
                c.name = name;
                d.markDirty();
                return null;
            }
            case A_INVITE: {
                if (c == null || (perms & P_INVITE) == 0) {
                    return "You can't invite players.";
                }
                EntityPlayerMP t = p.getServer().getPlayerList().getPlayerByUsername(s);
                if (t == null) {
                    return "No player named " + s + " is online.";
                }
                if (clanOf(t) != null) {
                    return t.getName() + " is already in a clan.";
                }
                if (c.members.size() >= MAX_MEMBERS) {
                    return "A clan has at most " + MAX_MEMBERS + " members.";
                }
                c.playerInvites.add(t.getUniqueID().toString());
                d.markDirty();
                t.sendMessage(new TextComponentString("\u00a76" + p.getName() + " invites you to the clan " + c.name + ". Type \u00a7e/clan join " + c.name + "\u00a76 to accept."));
                p.sendStatusMessage(new TextComponentString("\u00a7aInvited " + t.getName() + "."), true);
                return null;
            }
            case A_JOIN: {
                if (c != null) {
                    return "Leave your clan first.";
                }
                Clan t = byName(w, s);
                if (t == null || !t.playerInvites.contains(me)) {
                    return "You have no invite from that clan.";
                }
                if (t.members.size() >= MAX_MEMBERS) {
                    return "That clan is full.";
                }
                t.playerInvites.remove(me);
                t.members.put(me, ROLE_MEMBER);
                t.names.put(me, p.getName());
                t.contrib.putIfAbsent(me, 0);
                d.byPlayer.put(me, t.id);
                t.addLog(w, p.getName() + " joined", 0);
                d.markDirty();
                tell(w, t, "\u00a7a" + p.getName() + " joined " + t.name + ".");
                return null;
            }
            case A_KICK: {
                if (c == null || (perms & P_INVITE) == 0) {
                    return "You can't kick members.";
                }
                Integer tr = c.members.get(s);
                if (tr == null || s.equals(me)) {
                    return "Pick another member.";
                }
                if (tr >= role) {
                    return "You can only kick members below your rank.";
                }
                removeMember(w, d, c, s);
                c.addLog(w, c.names.getOrDefault(s, "?") + " was kicked by " + p.getName(), 0);
                tell(w, c, "\u00a7e" + c.names.getOrDefault(s, "?") + " was removed from the clan.");
                EntityPlayerMP t = p.getServer().getPlayerList().getPlayerByUUID(UUID.fromString(s));
                if (t != null) {
                    t.sendMessage(new TextComponentString("\u00a7eYou were removed from " + c.name + "."));
                }
                return null;
            }
            case A_PROMOTE:
            case A_DEMOTE: {
                if (c == null || role != ROLE_LEADER) {
                    return "Only the leader can change ranks.";
                }
                Integer tr = c.members.get(s);
                if (tr == null || tr == ROLE_LEADER) {
                    return "Pick a member or officer.";
                }
                int nr = op == A_PROMOTE ? ROLE_OFFICER : ROLE_MEMBER;
                c.members.put(s, nr);
                c.addLog(w, c.names.getOrDefault(s, "?") + " is now " + ROLE_NAMES[nr], 0);
                d.markDirty();
                return null;
            }
            case A_TRANSFER: {
                if (c == null || role != ROLE_LEADER) {
                    return "Only the leader can hand over the clan.";
                }
                if (!c.members.containsKey(s) || s.equals(me)) {
                    return "Pick another member.";
                }
                c.members.put(s, ROLE_LEADER);
                c.members.put(me, ROLE_OFFICER);
                c.addLog(w, c.names.getOrDefault(s, "?") + " is the new leader", 0);
                d.markDirty();
                tell(w, c, "\u00a76" + c.names.getOrDefault(s, "?") + " now leads " + c.name + ".");
                return null;
            }
            case A_LEAVE: {
                if (c == null) {
                    return "You are not in a clan.";
                }
                if (role == ROLE_LEADER && c.members.size() > 1) {
                    return "Make someone else leader first.";
                }
                if (c.members.size() == 1) {
                    if (c.treasury > 0) {
                        Coins.add(p, (int) Math.min(Integer.MAX_VALUE, c.treasury));
                    }
                    disband(w, d, c);
                    p.sendMessage(new TextComponentString("\u00a7e" + c.name + " is disbanded. The treasury was paid back to you."));
                    return null;
                }
                removeMember(w, d, c, me);
                c.addLog(w, p.getName() + " left", 0);
                tell(w, c, "\u00a7e" + p.getName() + " left the clan.");
                p.sendMessage(new TextComponentString("\u00a7eYou left " + c.name + "."));
                return null;
            }
            case A_DEPOSIT: {
                if (c == null) {
                    return "You are not in a clan.";
                }
                if (a <= 0 || a > 1000000) {
                    return null;
                }
                if (!Coins.spend(p, a)) {
                    return "Not enough Soul Coins.";
                }
                c.treasury += a;
                c.contrib.merge(me, a, Integer::sum);
                c.addLog(w, p.getName() + " deposited", a);
                d.markDirty();
                return null;
            }
            case A_WITHDRAW: {
                if (c == null || (perms & P_WITHDRAW) == 0) {
                    return "You can't withdraw from the treasury.";
                }
                if (a <= 0 || a > c.treasury) {
                    return "The treasury doesn't hold that much.";
                }
                c.treasury -= a;
                Coins.add(p, a);
                c.addLog(w, p.getName() + " withdrew", -a);
                d.markDirty();
                return null;
            }
            case A_ALLY: {
                if (c == null || (perms & P_ALLY) == 0) {
                    return "You can't manage alliances.";
                }
                Clan t = byName(w, s);
                if (t == null || t == c) {
                    return "No clan named " + s + ".";
                }
                if (c.allies.contains(t.id)) {
                    return "Already allied.";
                }
                if (c.allyInvites.contains(t.id)) {
                    return ally(w, d, c, t, p);
                }
                t.allyInvites.add(c.id);
                d.markDirty();
                tellRank(w, t, ROLE_OFFICER, "\u00a76" + c.name + " asks " + t.name + " for an alliance. Answer at your Soul Shrine (Alliance tab) or with \u00a7e/clan ally " + c.name);
                p.sendStatusMessage(new TextComponentString("\u00a7aAlliance request sent to " + t.name + "."), true);
                return null;
            }
            case A_ALLY_ACCEPT: {
                if (c == null || (perms & P_ALLY) == 0) {
                    return "You can't manage alliances.";
                }
                Clan t = d.clans.get(s);
                if (t == null || !c.allyInvites.contains(t.id)) {
                    return "That request is gone.";
                }
                return ally(w, d, c, t, p);
            }
            case A_ALLY_DECLINE: {
                if (c == null || (perms & P_ALLY) == 0) {
                    return "You can't manage alliances.";
                }
                c.allyInvites.remove(s);
                d.markDirty();
                return null;
            }
            case A_ALLY_BREAK: {
                if (c == null || (perms & P_ALLY) == 0) {
                    return "You can't manage alliances.";
                }
                Clan t = d.clans.get(s);
                if (t == null || !c.allies.contains(t.id)) {
                    return "Not allied.";
                }
                c.allies.remove(t.id);
                t.allies.remove(c.id);
                c.addLog(w, "Alliance with " + t.name + " ended", 0);
                t.addLog(w, c.name + " ended the alliance", 0);
                d.markDirty();
                tell(w, c, "\u00a7eThe alliance with " + t.name + " has ended.");
                tell(w, t, "\u00a7e" + c.name + " ended the alliance.");
                return null;
            }
            case A_PERM: {
                if (c == null || role != ROLE_LEADER) {
                    return "Only the leader sets permissions.";
                }
                int r = a / 100;
                int bit = 1 << Math.max(0, Math.min(6, a % 100));
                if (r == ROLE_OFFICER) {
                    c.permOfficer ^= bit;
                } else if (r == ROLE_MEMBER) {
                    c.permMember ^= bit;
                }
                d.markDirty();
                return null;
            }
            case A_GUEST: {
                if (c == null || (perms & P_ALLY) == 0) {
                    return "You can't change what allies may do.";
                }
                c.guest ^= 1 << Math.max(0, Math.min(3, a));
                d.markDirty();
                return null;
            }
            case A_BORDER: {
                if (c == null || !c.hasBase) {
                    return "Your clan has no base.";
                }
                border(p, c);
                return null;
            }
            case A_HIRE: {
                if (c == null || (perms & P_NPC) == 0) {
                    return "Your rank can't hire NPCs.";
                }
                BlockPos pos = openedPos(p);
                if (pos == null || shrineOwner(w, pos) != c) {
                    return "Hire at your Base Core.";
                }
                if (a < 0 || a >= EntityClanNPC.TYPES) {
                    return null;
                }
                if (c.npcs.size() >= NPC_SLOTS[c.level]) {
                    return "No free NPC slot. Upgrade the core for more.";
                }
                int cost = EntityClanNPC.HIRE[a];
                if (c.treasury < cost) {
                    return "The treasury needs " + cost + " Soul Coins.";
                }
                Npc n = new Npc();
                n.type = a;
                n.name = EntityClanNPC.randomName(w.rand);
                if (spawnNpc(w, c, n) == null) {
                    return "No room to stand next to the shrine.";
                }
                c.treasury -= cost;
                c.npcs.add(n);
                c.addLog(w, "Hired " + EntityClanNPC.TYPE_NAMES[a] + " " + n.name + " (" + p.getName() + ")", -cost);
                d.markDirty();
                tell(w, c, "\u00a7a" + p.getName() + " hired " + EntityClanNPC.TYPE_NAMES[a] + " " + n.name + " (" + EntityClanNPC.WAGE[a] + " coins a day).");
                return null;
            }
            case A_DISMISS: {
                if (c == null || (perms & P_NPC) == 0) {
                    return "Your rank can't dismiss NPCs.";
                }
                Npc n = c.npc(s);
                if (n == null) {
                    return null;
                }
                c.npcs.remove(n);
                removeNpcEntity(p.getServer(), c, n);
                c.addLog(w, "Dismissed " + EntityClanNPC.TYPE_NAMES[n.type] + " " + n.name, 0);
                d.markDirty();
                return null;
            }
            case A_FORT_UP: {
                if (c == null || (perms & P_UPGRADE) == 0) {
                    return "Your rank can't upgrade Fortress modules.";
                }
                if (!c.hasBase) {
                    return "Claim a Base Core first.";
                }
                if (a < 0 || a > 3) {
                    return null;
                }
                int cur = c.fortLevel(a);
                if (cur >= 3) {
                    return FORT_NAMES[a] + " is already Max Level (III).";
                }
                int cost = FORT_COST[cur];
                if (c.treasury < cost) {
                    return "Treasury needs " + cost + " Soul Coins.";
                }
                c.treasury -= cost;
                c.setFortLevel(a, cur + 1);
                if (a == 0 && !c.broken) {
                    c.shrineHp = Math.min(c.maxShrineHp(), c.shrineHp + Math.round(SHRINE_HP[c.level] * 0.25f));
                }
                c.addLog(w, FORT_NAMES[a] + " Lv " + (cur + 1) + " (" + p.getName() + ")", -cost);
                d.markDirty();
                Fx.sound(w, c.x + 0.5, c.y + 1.0, c.z + 0.5, ModSounds.id("wayshrine_bless"), 1.0f, 1.05f);
                Fx.at(w, Fx.TIERUP, Fx.HOLY, c.x + 0.5, c.y + 1.2, c.z + 0.5, 3.0);
                tell(w, c, "\u00a76\u2726 Fortress Upgrade! \u00a7e" + FORT_NAMES[a] + " \u00a76raised to \u00a7eLevel " + (cur + 1) + "/3\u00a76!");
                return null;
            }
            case A_RALLY: {
                if (c == null || ((perms & (P_NPC | P_UPGRADE)) == 0 && role < ROLE_OFFICER)) {
                    return "Only Leaders/Officers or NPC commanders can sound the Rally Horn.";
                }
                if (!c.hasBase) {
                    return "No Base Core to defend.";
                }
                long now = p.getServer().getWorld(0).getTotalWorldTime();
                if (now < c.lastRallyTick + RALLY_CD) {
                    long sec = (c.lastRallyTick + RALLY_CD - now) / 20L;
                    return "Rally Defenders recharging (" + sec + "s left).";
                }
                if (c.treasury < RALLY_COST) {
                    return "Treasury needs " + RALLY_COST + " Soul Coins.";
                }
                c.treasury -= RALLY_COST;
                c.lastRallyTick = now;
                if (!c.broken) {
                    c.shrineHp = Math.min(c.maxShrineHp(), c.shrineHp + c.maxShrineHp() / 4);
                }
                c.addLog(w, "Rally Defenders (" + p.getName() + ")", -RALLY_COST);
                d.markDirty();
                WorldServer bw = p.getServer().getWorld(c.dim);
                if (bw != null) {
                    BlockPos core = new BlockPos(c.x, c.y, c.z);
                    Fx.at(bw, Fx.M_DOME, Fx.HOLY, c.x + 0.5, c.y + 0.8, c.z + 0.5, 8.0);
                    Fx.sound(bw, c.x + 0.5, c.y + 1.0, c.z + 0.5, ModSounds.id("boss_awaken"), 1.05f, 1.15f);
                    for (Npc n : c.npcs) {
                        if (n.dead || n.id.isEmpty()) continue;
                        if (n.type != EntityClanNPC.GUARD && n.type != EntityClanNPC.ARCHER && n.type != EntityClanNPC.HEALER) continue;
                        Entity ent = bw.getEntityFromUuid(UUID.fromString(n.id));
                        if (ent instanceof EntityClanNPC && ent.isEntityAlive()) {
                            EntityClanNPC npc = (EntityClanNPC) ent;
                            npc.setLocationAndAngles(c.x + 0.5 + (bw.rand.nextDouble() - 0.5) * 4.0, c.y + 0.5, c.z + 0.5 + (bw.rand.nextDouble() - 0.5) * 4.0, npc.rotationYaw, 0.0f);
                            npc.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.STRENGTH, 600, 0));
                            npc.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.ABSORPTION, 600, 1));
                            npc.heal(npc.getMaxHealth() * 0.4f);
                        }
                    }
                    net.minecraft.util.math.AxisAlignedBB box = new net.minecraft.util.math.AxisAlignedBB(core).grow(18.0, 8.0, 18.0);
                    for (net.minecraft.entity.EntityLivingBase lb : bw.getEntitiesWithinAABB(net.minecraft.entity.EntityLivingBase.class, box)) {
                        if (lb instanceof EntityPlayer && friendlyTo((EntityPlayer) lb, c.id)) {
                            lb.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.STRENGTH, 600, 0));
                            lb.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.ABSORPTION, 600, 1));
                        } else if (lb instanceof IMob && lb.isEntityAlive()) {
                            double dx = lb.posX - (c.x + 0.5);
                            double dz = lb.posZ - (c.z + 0.5);
                            double len = Math.max(0.5, Math.sqrt(dx * dx + dz * dz));
                            lb.motionX += (dx / len) * 1.15;
                            lb.motionY = Math.max(lb.motionY, 0.42);
                            lb.motionZ += (dz / len) * 1.15;
                            lb.velocityChanged = true;
                        }
                    }
                }
                tell(w, c, "\u00a76\u00a7l\u2694 CALL TO ARMS! \u00a7e" + p.getName() + " rallied all defenders to the Base Core (+25% Core HP & Fortress Buff)!");
                return null;
            }
            case A_NPC_STANCE: {
                if (c == null) {
                    return "You are not in a clan.";
                }
                int st = Math.max(0, Math.min(2, a));
                int changed = setNpcStance(p.getServer(), d, c, s, st, p);
                if (changed > 0) {
                    p.sendStatusMessage(new TextComponentString("\u00a76Garrison Stance -> \u00a7e" + EntityClanNPC.STANCE_NAMES[st] + " \u00a77(" + changed + " NPC)"), true);
                }
                return null;
            }
            default:
                return null;
        }
    }

    // ------------------------------------------------------------------ NPCs

    static EntityClanNPC spawnNpc(World any, Clan c, Npc n) {
        MinecraftServer srv = any.getMinecraftServer();
        WorldServer w = srv == null ? null : srv.getWorld(c.dim);
        if (w == null) {
            return null;
        }
        BlockPos shrine = new BlockPos(c.x, c.y, c.z);
        BlockPos at = null;
        for (int tries = 0; tries < 40 && at == null; ++tries) {
            int r = tries < 20 ? 2 : 4;
            int dx = w.rand.nextInt(2 * r + 1) - r;
            int dz = w.rand.nextInt(2 * r + 1) - r;
            if (dx == 0 && dz == 0) {
                continue;
            }
            for (int dy = 1; dy >= -2; --dy) {
                BlockPos b = shrine.add(dx, dy, dz);
                if (!w.getBlockState(b).getMaterial().blocksMovement() && !w.getBlockState(b.up()).getMaterial().blocksMovement()
                        && w.getBlockState(b.down()).getMaterial().blocksMovement() && !w.getBlockState(b).getMaterial().isLiquid()) {
                    at = b;
                    break;
                }
            }
        }
        if (at == null) {
            return null;
        }
        EntityClanNPC e = new EntityClanNPC(w);
        e.setup(n.type, c.id, n.name);
        e.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, w.rand.nextFloat() * 360.0f, 0.0f);
        e.applyLevel(c.level, c.upGarrison);
        e.setStance(n.stance, n.followUuid);
        e.setHomePosAndDistance(shrine, c.radius());
        n.id = e.getUniqueID().toString();
        n.dead = false;
        n.hp = Math.round(e.getHealth());
        n.hpMax = Math.round(e.getMaxHealth());
        w.spawnEntity(e);
        w.spawnParticle(EnumParticleTypes.SPELL_WITCH, e.posX, e.posY + 1.0, e.posZ, 20, 0.3, 0.6, 0.3, 0.05);
        Fx.sound(w, e.posX, e.posY, e.posZ, "minecraft:entity.illusion_illager.mirror_move", 0.6f, 1.2f);
        return e;
    }

    private static void removeNpcEntity(MinecraftServer srv, Clan c, Npc n) {
        if (srv == null || n.id.isEmpty()) {
            return;
        }
        for (WorldServer w : srv.worlds) {
            Entity e = w.getEntityFromUuid(UUID.fromString(n.id));
            if (e instanceof EntityClanNPC) {
                ((EntityClanNPC) e).poof();
            }
        }
    }

    /** Called by each NPC every 2 s. Returns its clan, or null after removing an NPC that is no longer hired. */
    static Clan npcCheck(EntityClanNPC e) {
        Data d = data(e.world);
        Clan c = d.clans.get(e.clanId);
        Npc n = c == null ? null : c.npc(e.getUniqueID().toString());
        if (n == null || n.dead) {
            e.poof();
            return null;
        }
        int r = c.radius() + 24;
        if (!c.hasBase || c.dim != e.world.provider.getDimension() || Math.abs(e.posX - c.x) > r || Math.abs(e.posZ - c.z) > r) {
            // base moved or taken down, or the NPC wandered off: it walks back to the shrine (respawns there)
            n.dead = true;
            n.respawnDay = 0L;
            d.markDirty();
            e.poof();
            return null;
        }
        n.hp = Math.round(e.getHealth());
        n.hpMax = Math.round(e.getMaxHealth());
        return c;
    }

    static void npcDied(EntityClanNPC e) {
        Data d = data(e.world);
        Clan c = d.clans.get(e.clanId);
        Npc n = c == null ? null : c.npc(e.getUniqueID().toString());
        if (n == null) {
            return;
        }
        n.dead = true;
        n.hp = 0;
        n.respawnDay = e.world.getMinecraftServer().getWorld(0).getWorldTime() / 24000L + 1L;
        c.addLog(e.world, EntityClanNPC.TYPE_NAMES[n.type] + " " + n.name + " fell", 0);
        d.markDirty();
        tell(e.world, c, "\u00a7c" + EntityClanNPC.TYPE_NAMES[n.type] + " " + n.name + " fell. They come back at dawn.");
    }

    // ------------------------------------------------------------------ daily upkeep, siege, HUD

    private static final Map<String, BossInfoServer> BARS = new HashMap<>();
    private static final Map<String, Long> SIEGE_WARN = new HashMap<>();
    private static final Set<UUID> HUD_SENT = new HashSet<>();

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.world.isRemote || e.world.provider.getDimension() != 0 || e.world.getTotalWorldTime() % 20L != 0L) {
            return;
        }
        WorldServer w0 = (WorldServer) e.world;
        MinecraftServer srv = w0.getMinecraftServer();
        Data d = data(w0);
        long day = w0.getWorldTime() / 24000L;
        boolean bm = ZombieDirector.isBloodMoon(w0);
        long now = w0.getTotalWorldTime();
        for (Clan c : new ArrayList<>(d.clans.values())) {
            if (c.lastPayDay == Long.MIN_VALUE) {
                c.lastPayDay = day;
                d.markDirty();
            } else if (day > c.lastPayDay) {
                c.lastPayDay = day;
                newDay(w0, d, c);
            }
            if (now % 100L == 0L) {
                respawn(srv, d, c, day);
                if (c.hasBase && !c.broken && c.upWard > 0 && c.shrineHp < c.maxShrineHp()) {
                    Long lastHit = SIEGE_WARN.get(c.id);
                    if (lastHit == null || now - lastHit > 300L) {
                        c.shrineHp = Math.min(c.maxShrineHp(), c.shrineHp + c.upWard * 8);
                        d.markDirty();
                    }
                }
            }
            if (now % 40L == 0L && c.hasBase && !c.broken && c.upHearth > 0) {
                applyHearthAura(srv, c, bm);
            }
            if (now % 60L == 0L && c.hasBase) {
                ward(srv, c, bm);
            }
            bar(srv, c, bm);
        }
        allyHud(srv, d);
    }

    /** The ring that burns around a Base Core: wider with each level, red under a Blood Moon, out when the core is broken. */
    private static void ward(MinecraftServer srv, Clan c, boolean bm) {
        WorldServer w = srv.getWorld(c.dim);
        if (w == null || c.broken || w.getClosestPlayer(c.x + 0.5, c.y, c.z + 0.5, 48.0, false) == null) {
            return;
        }
        int el = bm ? Fx.BLOOD : Fx.HOLY;
        Fx.send(w, Fx.RUNES, el, c.x + 0.5, c.y + 0.06, c.z + 0.5, 0.0, 0.0, 0.0, 1.4 + 0.6 * c.level, 0.0, 64, -1);
    }

    private static void newDay(World w, Data d, Clan c) {
        int max = c.maxShrineHp();
        if (c.broken || c.shrineHp < max) {
            if (c.broken) {
                tell(w, c, "\u00a7aDawn: the Base Core is whole again.");
            }
            c.broken = false;
            c.shrineHp = max;
        }
        if (c.hasBase && !c.npcs.isEmpty()) {
            while (!c.npcs.isEmpty() && c.treasury < c.wages()) {
                Npc n = c.npcs.remove(c.npcs.size() - 1);
                removeNpcEntity(w.getMinecraftServer(), c, n);
                c.addLog(w, EntityClanNPC.TYPE_NAMES[n.type] + " " + n.name + " left: no wages", 0);
                tell(w, c, "\u00a7c" + EntityClanNPC.TYPE_NAMES[n.type] + " " + n.name + " left: the treasury couldn't pay the wages.");
            }
            int wg = c.wages();
            if (wg > 0) {
                c.treasury -= wg;
                c.addLog(w, "Wages for " + c.npcs.size() + " NPCs", -wg);
            }
        }
        d.markDirty();
    }

    private static void respawn(MinecraftServer srv, Data d, Clan c, long day) {
        if (!c.hasBase || c.npcs.isEmpty()) {
            return;
        }
        WorldServer w = srv.getWorld(c.dim);
        if (w == null || !w.isBlockLoaded(new BlockPos(c.x, c.y, c.z))) {
            return;
        }
        for (Npc n : c.npcs) {
            if (!n.dead || n.respawnDay > day) {
                continue;
            }
            boolean fell = n.respawnDay > 0L;
            if (spawnNpc(w, c, n) != null) {
                d.markDirty();
                if (fell) {
                    tell(w, c, "\u00a7a" + EntityClanNPC.TYPE_NAMES[n.type] + " " + n.name + " is back at the Base Core.");
                }
            }
        }
    }

    private static void bar(MinecraftServer srv, Clan c, boolean bm) {
        BossInfoServer b = BARS.get(c.id);
        int max = c.maxShrineHp();
        boolean show = c.hasBase && (bm && c.dim == 0 || c.shrineHp < max || c.broken);
        WorldServer w = show ? srv.getWorld(c.dim) : null;
        if (w == null) {
            if (b != null) {
                for (EntityPlayerMP pl : new ArrayList<>(b.getPlayers())) {
                    b.removePlayer(pl);
                }
                BARS.remove(c.id);
            }
            return;
        }
        if (b == null) {
            b = new BossInfoServer(new TextComponentString(""), BossInfo.Color.RED, BossInfo.Overlay.NOTCHED_10);
            BARS.put(c.id, b);
        }
        b.setName(new TextComponentString(c.name + " Base Core" + (c.broken ? " - broken until dawn" : "")));
        b.setPercent(max <= 0 ? 0.0f : MathHelper.clamp(c.shrineHp / (float) max, 0.0f, 1.0f));
        b.setColor(c.broken ? BossInfo.Color.WHITE : BossInfo.Color.RED);
        Set<EntityPlayerMP> want = new HashSet<>();
        int r = c.radius() + 32;
        for (EntityPlayer pl : w.playerEntities) {
            if (pl instanceof EntityPlayerMP && Math.abs(pl.posX - c.x) <= r && Math.abs(pl.posZ - c.z) <= r && friendlyTo(pl, c.id)) {
                want.add((EntityPlayerMP) pl);
            }
        }
        for (EntityPlayerMP pl : new ArrayList<>(b.getPlayers())) {
            if (!want.contains(pl)) {
                b.removePlayer(pl);
            }
        }
        for (EntityPlayerMP pl : want) {
            b.addPlayer(pl);
        }
    }

    /** Clan whose shrine zombies near (x, z) should besiege during a Blood Moon. */
    public static Clan siegeTarget(World w, double x, double z) {
        if (w.isRemote || w.getMinecraftServer() == null) {
            return null;
        }
        int dim = w.provider.getDimension();
        for (Clan c : data(w).clans.values()) {
            if (!c.hasBase || c.broken || c.dim != dim) {
                continue;
            }
            int r = c.radius() + 32;
            if (Math.abs(x - c.x) <= r && Math.abs(z - c.z) <= r) {
                return c;
            }
        }
        return null;
    }

    public static void hitShrine(World w, Clan c, float dmg) {
        hitShrine(w, c, dmg, false);
    }

    public static void hitShrine(World w, Clan c, float dmg, boolean bandits) {
        if (c.broken || !c.hasBase) {
            return;
        }
        int max = c.maxShrineHp();
        if (c.upWard > 0) {
            float[] cut = {1.0f, 0.85f, 0.72f, 0.60f};
            dmg *= cut[Math.max(0, Math.min(3, c.upWard))];
        }
        for (EntityPlayer guard : w.playerEntities) {
            // Clan Guard set (4): a guard near the core takes the edge off
            if (c.members.containsKey(guard.getUniqueID().toString()) && guard.getDistanceSq(c.x + 0.5, c.y + 0.5, c.z + 0.5) <= 1024.0 && Relics.set(guard, RelicFx.CLAN_GUARD) >= 4) {
                dmg *= 0.7f;
                break;
            }
        }
        c.shrineHp = Math.max(0, Math.min(max, c.shrineHp) - Math.max(1, Math.round(dmg)));
        data(w).markDirty();
        double x = c.x + 0.5, y = c.y + 0.5, z = c.z + 0.5;
        WorldServer ws = (WorldServer) w;
        ws.spawnParticle(EnumParticleTypes.CRIT_MAGIC, x, y + 0.5, z, 8, 0.4, 0.4, 0.4, 0.1);
        Fx.sound(w, x, y, z, "minecraft:block.glass.hit", 0.8f, 0.6f);
        if (c.shrineHp <= 0) {
            c.broken = true;
            c.addLog(w, bandits ? "Base Core broken by bandit raiders" : "Base Core broken in a Blood Moon", 0);
            tell(w, c, "\u00a74\u00a7lThe Base Core is broken! \u00a7cUntil dawn " + (bandits ? "raiders and " : "") + "zombies spawn inside and break blocks at normal speed.");
            ws.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, x, y + 0.5, z, 3, 0.5, 0.5, 0.5, 0.0);
            Fx.sound(w, x, y, z, ModSounds.id("explode"), 1.2f, 0.7f);
            return;
        }
        long now = w.getTotalWorldTime();
        Long last = SIEGE_WARN.get(c.id);
        if (last == null || now - last > 600L) {
            SIEGE_WARN.put(c.id, now);
            tell(w, c, "\u00a7c" + (bandits ? "Bandits are" : "Zombies are") + " attacking the Base Core! \u00a77" + c.shrineHp + " / " + max + " HP");
        }
    }

    public static final class HudEntry {
        public String name;
        public int x, y, z, hp, max;
        public boolean ally;
        /** 0 = Clanmate, 1 = Ally player, 2 = Mercenary, 3 = Clan NPC, 4 = Boss Echo. */
        public int kind;
        /** -1 = none, 0 = Follow, 1 = Guard, 2 = Aggressive. */
        public int stance = -1;
    }

    static int setNpcStance(MinecraftServer srv, Data d, Clan c, String npcId, int stance, EntityPlayer commander) {
        int changed = 0;
        String cmdUuid = commander == null ? "" : commander.getUniqueID().toString();
        for (Npc n : c.npcs) {
            if (n.type != EntityClanNPC.GUARD && n.type != EntityClanNPC.ARCHER && n.type != EntityClanNPC.HEALER) {
                continue;
            }
            if (!"all".equals(npcId) && !n.id.equals(npcId)) {
                continue;
            }
            n.stance = stance;
            n.followUuid = stance == EntityClanNPC.STANCE_FOLLOW ? cmdUuid : "";
            changed++;
            if (srv != null && !n.id.isEmpty()) {
                for (WorldServer ws : srv.worlds) {
                    Entity ent = ws.getEntityFromUuid(UUID.fromString(n.id));
                    if (ent instanceof EntityClanNPC) {
                        ((EntityClanNPC) ent).setStance(stance, n.followUuid);
                        break;
                    }
                }
            }
        }
        if (changed > 0) {
            d.markDirty();
        }
        return changed;
    }

    private static void applyHearthAura(MinecraftServer srv, Clan c, boolean bm) {
        WorldServer bw = srv.getWorld(c.dim);
        if (bw == null || !bw.isBlockLoaded(new BlockPos(c.x, c.y, c.z))) {
            return;
        }
        boolean siege = bm;
        if (!siege && c.upHearth >= 3) {
            net.minecraft.util.math.AxisAlignedBB rbox = new net.minecraft.util.math.AxisAlignedBB(c.x, c.y, c.z, c.x + 1, c.y + 1, c.z + 1).grow(c.radius() + 16.0);
            for (EntityBandit b : bw.getEntitiesWithinAABB(EntityBandit.class, rbox)) {
                if (!b.raid.isEmpty() && b.isEntityAlive()) {
                    siege = true;
                    break;
                }
            }
        }
        for (EntityPlayer pl : bw.playerEntities) {
            if (!pl.isEntityAlive() || pl.isSpectator() || !friendlyTo(pl, c.id) || !c.contains(bw, pl.getPosition())) {
                continue;
            }
            pl.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.REGENERATION, 65, 0, true, false));
            if (c.upHearth >= 2) {
                pl.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.SPEED, 65, 0, true, false));
                if (pl instanceof EntityPlayerMP) {
                    Power.setMana(pl, Math.min(Power.maxMana(pl), Power.mana(pl) + 12.0f));
                    Power.setFocus(pl, Math.min(Power.maxFocus(pl), Power.focus(pl) + 10.0f));
                }
            }
            if (c.upHearth >= 3 && siege) {
                pl.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.STRENGTH, 65, 0, true, false));
                pl.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.RESISTANCE, 65, 0, true, false));
            }
        }
    }

    private static void allyHud(MinecraftServer srv, Data d) {
        List<EntityPlayerMP> all = srv.getPlayerList().getPlayers();
        for (EntityPlayerMP p : all) {
            String myUuid = p.getUniqueID().toString();
            String cid = d.byPlayer.get(myUuid);
            Clan c = cid == null ? null : d.clans.get(cid);
            List<HudEntry> list = new ArrayList<>();
            if (c != null) {
                for (EntityPlayerMP o : all) {
                    if (o == p || o.dimension != p.dimension) {
                        continue;
                    }
                    String oid = d.byPlayer.get(o.getUniqueID().toString());
                    if (oid == null || !(oid.equals(c.id) || c.allies.contains(oid))) {
                        continue;
                    }
                    HudEntry h = new HudEntry();
                    h.name = o.getName();
                    h.x = MathHelper.floor(o.posX);
                    h.y = MathHelper.floor(o.posY);
                    h.z = MathHelper.floor(o.posZ);
                    h.hp = Math.round(o.getHealth());
                    h.max = Math.round(o.getMaxHealth());
                    h.ally = !oid.equals(c.id);
                    h.kind = h.ally ? 1 : 0;
                    list.add(h);
                }
            }
            net.minecraft.util.math.AxisAlignedBB cbox = p.getEntityBoundingBox().grow(48.0, 24.0, 48.0);
            for (EntityMercenary m : p.world.getEntitiesWithinAABB(EntityMercenary.class, cbox)) {
                if (m.isEntityAlive() && p.getUniqueID().equals(m.owner)) {
                    HudEntry h = new HudEntry();
                    h.name = "Mercenary";
                    h.x = MathHelper.floor(m.posX);
                    h.y = MathHelper.floor(m.posY);
                    h.z = MathHelper.floor(m.posZ);
                    h.hp = Math.round(m.getHealth());
                    h.max = Math.round(m.getMaxHealth());
                    h.kind = 2;
                    h.stance = m.stance;
                    list.add(h);
                }
            }
            for (EntityClanNPC n : p.world.getEntitiesWithinAABB(EntityClanNPC.class, cbox)) {
                if (n.isEntityAlive() && n.stance() == EntityClanNPC.STANCE_FOLLOW && myUuid.equals(n.followUuid)) {
                    HudEntry h = new HudEntry();
                    h.name = EntityClanNPC.TYPE_NAMES[n.type()];
                    h.x = MathHelper.floor(n.posX);
                    h.y = MathHelper.floor(n.posY);
                    h.z = MathHelper.floor(n.posZ);
                    h.hp = Math.round(n.getHealth());
                    h.max = Math.round(n.getMaxHealth());
                    h.kind = 3;
                    h.stance = n.stance();
                    list.add(h);
                }
            }
            for (EntityBossEcho echo : p.world.getEntitiesWithinAABB(EntityBossEcho.class, cbox)) {
                if (echo.isEntityAlive() && p.getUniqueID().equals(echo.owner)) {
                    HudEntry h = new HudEntry();
                    BossBestiary.Entry be = BossBestiary.byId(echo.bossId());
                    h.name = (be != null ? be.name : "Boss") + " Echo";
                    h.x = MathHelper.floor(echo.posX);
                    h.y = MathHelper.floor(echo.posY);
                    h.z = MathHelper.floor(echo.posZ);
                    h.hp = Math.round(echo.getHealth());
                    h.max = Math.round(echo.getMaxHealth());
                    h.kind = 4;
                    list.add(h);
                }
            }
            if (list.isEmpty()) {
                if (HUD_SENT.remove(p.getUniqueID())) {
                    SkillNet.NET.sendTo(new SkillNet.MsgAllyHud("[]"), p);
                }
                continue;
            }
            list.sort((a, b) -> a.kind != b.kind ? Integer.compare(a.kind, b.kind)
                    : Double.compare(p.getDistanceSq(a.x, a.y, a.z), p.getDistanceSq(b.x, b.y, b.z)));
            while (list.size() > 8) {
                list.remove(list.size() - 1);
            }
            HUD_SENT.add(p.getUniqueID());
            SkillNet.NET.sendTo(new SkillNet.MsgAllyHud(GSON.toJson(list)), p);
        }
    }

    private static String ally(World w, Data d, Clan c, Clan t, EntityPlayer p) {
        c.allyInvites.remove(t.id);
        t.allyInvites.remove(c.id);
        c.allies.add(t.id);
        t.allies.add(c.id);
        c.addLog(w, "Allied with " + t.name, 0);
        t.addLog(w, "Allied with " + c.name, 0);
        d.markDirty();
        tell(w, c, "\u00a7a" + c.name + " and " + t.name + " are now allies.");
        tell(w, t, "\u00a7a" + t.name + " and " + c.name + " are now allies.");
        return null;
    }

    private static void removeMember(World w, Data d, Clan c, String uuid) {
        c.members.remove(uuid);
        d.byPlayer.remove(uuid);
        d.markDirty();
    }

    private static void disband(World w, Data d, Clan c) {
        for (Clan o : d.clans.values()) {
            o.allies.remove(c.id);
            o.allyInvites.remove(c.id);
        }
        for (String u : c.members.keySet()) {
            d.byPlayer.remove(u);
        }
        d.clans.remove(c.id);
        d.markDirty();
    }

    static String cleanName(String s) {
        if (s == null) {
            return null;
        }
        String n = s.trim().replaceAll("\\s+", " ");
        if (n.length() < 3 || n.length() > 20 || !n.matches("[A-Za-z0-9 ]+")) {
            return null;
        }
        return n;
    }

    public static void tell(World w, Clan c, String msg) {
        tellRank(w, c, ROLE_MEMBER, msg);
    }

    private static void tellRank(World w, Clan c, int minRole, String msg) {
        MinecraftServer srv = w.getMinecraftServer();
        if (srv == null) {
            return;
        }
        for (Map.Entry<String, Integer> e : c.members.entrySet()) {
            if (e.getValue() < minRole) {
                continue;
            }
            EntityPlayerMP t = srv.getPlayerList().getPlayerByUUID(UUID.fromString(e.getKey()));
            if (t != null) {
                t.sendMessage(new TextComponentString(msg));
            }
        }
    }

    /** Clan or alliance chat. */
    public static void chat(EntityPlayerMP p, String msg, boolean alliance) {
        Clan c = clanOf(p);
        if (c == null) {
            p.sendMessage(new TextComponentString("\u00a7cYou are not in a clan."));
            return;
        }
        String line = (alliance ? "\u00a7b[" + c.name + "] " : "\u00a7a[Clan] ") + "\u00a7f" + p.getName() + ": " + msg;
        Data d = data(p.world);
        tell(p.world, c, line);
        if (alliance) {
            for (String id : c.allies) {
                Clan o = d.clans.get(id);
                if (o != null) {
                    tell(p.world, o, line);
                }
            }
        }
    }

    /** Shows the base border to one player with particles at their height. */
    private static void border(EntityPlayerMP p, Clan c) {
        if (!(p.world instanceof WorldServer) || p.world.provider.getDimension() != c.dim) {
            return;
        }
        WorldServer ws = (WorldServer) p.world;
        int r = c.radius();
        double y = p.posY + 1.0;
        for (int i = -r; i <= r; i += 2) {
            double[][] pts = {{c.x + i + 0.5, c.z - r}, {c.x + i + 0.5, c.z + r + 1}, {c.x - r, c.z + i + 0.5}, {c.x + r + 1, c.z + i + 0.5}};
            for (double[] q : pts) {
                ws.spawnParticle(p, EnumParticleTypes.END_ROD, true, q[0], y, q[1], 3, 0.0, 0.6, 0.0, 0.0);
            }
        }
    }

    public static String info(EntityPlayer p) {
        Clan c = clanOf(p);
        if (c == null) {
            return "\u00a77You are not in a clan. Found one at a Soul Shrine, or join with /clan join <clan> after an invite.";
        }
        StringBuilder sb = new StringBuilder("\u00a76" + c.name + "\u00a77 \u00b7 level " + c.level + " \u00b7 " + c.members.size() + " members \u00b7 treasury " + c.treasury);
        sb.append(c.hasBase ? " \u00b7 base at " + c.x + ", " + c.y + ", " + c.z : " \u00b7 no base");
        Iterator<String> it = c.allies.iterator();
        if (it.hasNext()) {
            sb.append("\n\u00a77Allies: ");
            Data d = data(p.world);
            while (it.hasNext()) {
                Clan o = d.clans.get(it.next());
                if (o != null) {
                    sb.append(o.name).append(it.hasNext() ? ", " : "");
                }
            }
        }
        return sb.toString();
    }
}
