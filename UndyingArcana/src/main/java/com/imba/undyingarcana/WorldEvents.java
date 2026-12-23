package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockColored;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.network.play.server.SPacketTitle;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Living Overworld World Events (v0.25.0 — 5 Dynamic Events, Lively 1-2 Day Cadence):
 * 1) Rift Storm: 3 sculpted Rift Spires with converging sky beams; shatter all 3 within 3m for Rift Vault Chest.
 * 2) Traveling Arcane Merchant: friendly wanderer with temporary glowing awning & 4 discounted rare wares (5m).
 * 3) Meteor Fall: blazing Astral Meteorite crashes with 4 Guardians; slay guardians & claim the Starfall Core (4m).
 * 4) Abyssal Eclipse: dread eclipse summons a Roaming Eclipse Sovereign boss; defeat for mythic rewards (4m).
 * 5) Arcane Obelisk Trial: interactive glowing trial obelisk launching a 3-wave escalating gauntlet (5m).
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class WorldEvents {
    public static final int RIFT_DURATION = 3600;       // 3 minutes
    public static final int MERCHANT_DURATION = 6000;   // 5 minutes
    public static final int METEOR_DURATION = 4800;     // 4 minutes
    public static final int ECLIPSE_DURATION = 4800;    // 4 minutes
    public static final int OBELISK_DURATION = 6000;    // 5 minutes

    private static final int KIND_RIFT = 0, KIND_MERCHANT = 1, KIND_METEOR = 2, KIND_ECLIPSE = 3, KIND_OBELISK = 4;
    private static final String DATA_KEY = "ua_events";
    private static BossInfoServer eventBar;

    private WorldEvents() {
    }

    private static void clearBar() {
        if (eventBar != null) {
            for (EntityPlayerMP p : new ArrayList<EntityPlayerMP>(eventBar.getPlayers())) {
                eventBar.removePlayer(p);
            }
            eventBar.setVisible(false);
        }
    }

    public static void reset() {
        clearBar();
        eventBar = null;
    }

    public static class Data extends WorldSavedData {
        public long lastEventDay = -5L;
        public long lastDayRoll = -1L;
        public long lastEveningRoll = -1L;
        public int lastKind = -1;

        // 1. Rift Storm
        public boolean riftActive;
        public long riftEndTick;
        public int riftCx, riftCy, riftCz;
        public int[] spireX = new int[3];
        public int[] spireY = new int[3];
        public int[] spireZ = new int[3];
        public boolean[] spireAlive = new boolean[3];
        public String[] spireUuid = {"", "", ""};
        public final List<BlockPos> riftBlocks = new ArrayList<BlockPos>();

        // 2. Traveling Arcane Merchant
        public boolean merchantActive;
        public long merchantEndTick;
        public int merchantX, merchantY, merchantZ;
        public String merchantUuid = "";
        public final List<BlockPos> merchantBlocks = new ArrayList<BlockPos>();

        // 3. Meteor Fall
        public boolean meteorActive;
        public long meteorEndTick;
        public int meteorX, meteorY, meteorZ;
        public boolean meteorUnsealed;
        public final List<String> meteorMobs = new ArrayList<String>();
        public final List<BlockPos> meteorBlocks = new ArrayList<BlockPos>();

        // 4. Abyssal Eclipse
        public boolean eclipseActive;
        public long eclipseEndTick;
        public int eclipseX, eclipseY, eclipseZ;
        public String eclipseBossUuid = "";
        public String eclipseBossName = "Eclipse Sovereign";

        // 5. Arcane Obelisk Trial
        public boolean obeliskActive;
        public long obeliskEndTick;
        public int obeliskX, obeliskY, obeliskZ;
        public int obeliskWave; // 0 = waiting for click, 1..3 = active wave
        public final List<String> obeliskMobs = new ArrayList<String>();
        public final List<BlockPos> obeliskBlocks = new ArrayList<BlockPos>();

        public Data(String name) {
            super(name);
        }

        public boolean anyActive() {
            return this.riftActive || this.merchantActive || this.meteorActive || this.eclipseActive || this.obeliskActive;
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            this.lastEventDay = n.hasKey("led") ? n.getLong("led") : -5L;
            this.lastDayRoll = n.hasKey("ldr") ? n.getLong("ldr") : -1L;
            this.lastEveningRoll = n.hasKey("ler") ? n.getLong("ler") : -1L;
            this.lastKind = n.hasKey("lk") ? n.getInteger("lk") : -1;

            this.riftActive = n.getBoolean("ra");
            this.riftEndTick = n.getLong("re");
            this.riftCx = n.getInteger("rcx");
            this.riftCy = n.getInteger("rcy");
            this.riftCz = n.getInteger("rcz");
            for (int i = 0; i < 3; ++i) {
                this.spireX[i] = n.getInteger("sx" + i);
                this.spireY[i] = n.getInteger("sy" + i);
                this.spireZ[i] = n.getInteger("sz" + i);
                this.spireAlive[i] = n.getBoolean("sa" + i);
                this.spireUuid[i] = n.getString("su" + i);
            }
            readPosList(n.getTagList("rb", Constants.NBT.TAG_COMPOUND), this.riftBlocks);

            this.merchantActive = n.getBoolean("ma");
            this.merchantEndTick = n.getLong("me");
            this.merchantX = n.getInteger("mx");
            this.merchantY = n.getInteger("my");
            this.merchantZ = n.getInteger("mz");
            this.merchantUuid = n.getString("mu");
            readPosList(n.getTagList("mb", Constants.NBT.TAG_COMPOUND), this.merchantBlocks);

            this.meteorActive = n.getBoolean("mta");
            this.meteorEndTick = n.getLong("mte");
            this.meteorX = n.getInteger("mtx");
            this.meteorY = n.getInteger("mty");
            this.meteorZ = n.getInteger("mtz");
            this.meteorUnsealed = n.getBoolean("mtu");
            readStrList(n.getTagList("mtm", Constants.NBT.TAG_STRING), this.meteorMobs);
            readPosList(n.getTagList("mtb", Constants.NBT.TAG_COMPOUND), this.meteorBlocks);

            this.eclipseActive = n.getBoolean("ea");
            this.eclipseEndTick = n.getLong("ee");
            this.eclipseX = n.getInteger("ex");
            this.eclipseY = n.getInteger("ey");
            this.eclipseZ = n.getInteger("ez");
            this.eclipseBossUuid = n.getString("eu");
            this.eclipseBossName = n.hasKey("en") ? n.getString("en") : "Eclipse Sovereign";

            this.obeliskActive = n.getBoolean("oa");
            this.obeliskEndTick = n.getLong("oe");
            this.obeliskX = n.getInteger("ox");
            this.obeliskY = n.getInteger("oy");
            this.obeliskZ = n.getInteger("oz");
            this.obeliskWave = n.getInteger("ow");
            readStrList(n.getTagList("om", Constants.NBT.TAG_STRING), this.obeliskMobs);
            readPosList(n.getTagList("ob", Constants.NBT.TAG_COMPOUND), this.obeliskBlocks);
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound n) {
            n.setLong("led", this.lastEventDay);
            n.setLong("ldr", this.lastDayRoll);
            n.setLong("ler", this.lastEveningRoll);
            n.setInteger("lk", this.lastKind);

            n.setBoolean("ra", this.riftActive);
            n.setLong("re", this.riftEndTick);
            n.setInteger("rcx", this.riftCx);
            n.setInteger("rcy", this.riftCy);
            n.setInteger("rcz", this.riftCz);
            for (int i = 0; i < 3; ++i) {
                n.setInteger("sx" + i, this.spireX[i]);
                n.setInteger("sy" + i, this.spireY[i]);
                n.setInteger("sz" + i, this.spireZ[i]);
                n.setBoolean("sa" + i, this.spireAlive[i]);
                n.setString("su" + i, this.spireUuid[i] == null ? "" : this.spireUuid[i]);
            }
            n.setTag("rb", writePosList(this.riftBlocks));

            n.setBoolean("ma", this.merchantActive);
            n.setLong("me", this.merchantEndTick);
            n.setInteger("mx", this.merchantX);
            n.setInteger("my", this.merchantY);
            n.setInteger("mz", this.merchantZ);
            n.setString("mu", this.merchantUuid == null ? "" : this.merchantUuid);
            n.setTag("mb", writePosList(this.merchantBlocks));

            n.setBoolean("mta", this.meteorActive);
            n.setLong("mte", this.meteorEndTick);
            n.setInteger("mtx", this.meteorX);
            n.setInteger("mty", this.meteorY);
            n.setInteger("mtz", this.meteorZ);
            n.setBoolean("mtu", this.meteorUnsealed);
            n.setTag("mtm", writeStrList(this.meteorMobs));
            n.setTag("mtb", writePosList(this.meteorBlocks));

            n.setBoolean("ea", this.eclipseActive);
            n.setLong("ee", this.eclipseEndTick);
            n.setInteger("ex", this.eclipseX);
            n.setInteger("ey", this.eclipseY);
            n.setInteger("ez", this.eclipseZ);
            n.setString("eu", this.eclipseBossUuid == null ? "" : this.eclipseBossUuid);
            n.setString("en", this.eclipseBossName == null ? "Eclipse Sovereign" : this.eclipseBossName);

            n.setBoolean("oa", this.obeliskActive);
            n.setLong("oe", this.obeliskEndTick);
            n.setInteger("ox", this.obeliskX);
            n.setInteger("oy", this.obeliskY);
            n.setInteger("oz", this.obeliskZ);
            n.setInteger("ow", this.obeliskWave);
            n.setTag("om", writeStrList(this.obeliskMobs));
            n.setTag("ob", writePosList(this.obeliskBlocks));
            return n;
        }

        private static void readPosList(NBTTagList list, List<BlockPos> out) {
            out.clear();
            for (int i = 0; i < list.tagCount(); ++i) {
                NBTTagCompound c = list.getCompoundTagAt(i);
                out.add(new BlockPos(c.getInteger("x"), c.getInteger("y"), c.getInteger("z")));
            }
        }

        private static NBTTagList writePosList(List<BlockPos> list) {
            NBTTagList out = new NBTTagList();
            for (BlockPos p : list) {
                NBTTagCompound c = new NBTTagCompound();
                c.setInteger("x", p.getX());
                c.setInteger("y", p.getY());
                c.setInteger("z", p.getZ());
                out.appendTag(c);
            }
            return out;
        }

        private static void readStrList(NBTTagList list, List<String> out) {
            out.clear();
            for (int i = 0; i < list.tagCount(); ++i) {
                out.add(list.getStringTagAt(i));
            }
        }

        private static NBTTagList writeStrList(List<String> list) {
            NBTTagList out = new NBTTagList();
            for (String s : list) {
                out.appendTag(new NBTTagString(s));
            }
            return out;
        }
    }

    public static Data data(World w) {
        World ow = w.getMinecraftServer() != null ? w.getMinecraftServer().getWorld(0) : w;
        Data d = (Data) ow.getMapStorage().getOrLoadData(Data.class, DATA_KEY);
        if (d == null) {
            d = new Data(DATA_KEY);
            ow.getMapStorage().setData(DATA_KEY, d);
        }
        return d;
    }

    // ------------------------------------------------------------------ main tick & lively 1-2 day scheduler

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.world.isRemote || e.world.provider.getDimension() != 0) {
            return;
        }
        if (!(e.world instanceof WorldServer) || !Stats.on(e.world)) {
            return;
        }
        WorldServer w = (WorldServer) e.world;
        long now = w.getTotalWorldTime();
        if (now % 10L != 0L) {
            return;
        }
        Data d = data(w);
        boolean barUsed = false;
        if (d.riftActive) {
            tickRiftStorm(w, d, now);
            barUsed |= d.riftActive;
        }
        if (d.merchantActive) {
            tickMerchant(w, d, now);
        }
        if (d.meteorActive) {
            tickMeteor(w, d, now);
            barUsed |= d.meteorActive;
        }
        if (d.eclipseActive) {
            tickEclipse(w, d, now);
            barUsed |= d.eclipseActive;
        }
        if (d.obeliskActive) {
            tickObelisk(w, d, now);
            barUsed |= d.obeliskActive;
        }
        if (!barUsed && eventBar != null) {
            clearBar();
        }
        if (now % 200L == 0L && !d.anyActive()) {
            maybeTriggerNaturalEvent(w, d);
        }
    }

    private static void maybeTriggerNaturalEvent(WorldServer w, Data d) {
        if (ZombieDirector.isBloodMoon(w)) {
            return;
        }
        List<EntityPlayerMP> candidates = new ArrayList<EntityPlayerMP>();
        for (EntityPlayer p : w.playerEntities) {
            if (p instanceof EntityPlayerMP && p.isEntityAlive() && !p.isSpectator()) {
                candidates.add((EntityPlayerMP) p);
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        long day = w.getWorldTime() / 24000L;
        long tod = w.getWorldTime() % 24000L;
        // Lively 1-2 day rhythm: at least 1 day gap between natural events
        if (day < 1L || day < d.lastEventDay + 1L) {
            return;
        }

        // Daytime window (1400..8500): Merchant, Arcane Obelisk Trial, or Meteor Fall
        if (tod >= 1400L && tod < 8500L && day > d.lastDayRoll) {
            d.lastDayRoll = day;
            d.markDirty();
            if (w.rand.nextFloat() < 0.65f) {
                List<Integer> pool = new ArrayList<Integer>();
                pool.add(KIND_MERCHANT);
                pool.add(KIND_OBELISK);
                if (day >= 2L) pool.add(KIND_METEOR);
                pool.remove((Integer) d.lastKind);
                int pick = pool.get(w.rand.nextInt(pool.size()));
                EntityPlayerMP anchor = candidates.get(w.rand.nextInt(candidates.size()));
                boolean ok = pick == KIND_MERCHANT ? startMerchant(w, anchor)
                        : (pick == KIND_OBELISK ? startObelisk(w, anchor) : startMeteorFall(w, anchor));
                if (ok) {
                    d.lastEventDay = day;
                    d.lastKind = pick;
                    d.markDirty();
                }
                return;
            }
        }

        // Dusk/Evening window (11500..15500, skipping Blood Moon nights): Rift Storm or Abyssal Eclipse
        if (day >= 2L && tod >= 11500L && tod < 15500L && day > d.lastEveningRoll && !ZombieDirector.isBloodMoonDay(w) && !Story.holdsEvening(w)) {
            d.lastEveningRoll = day;
            d.markDirty();
            if (w.rand.nextFloat() < 0.60f) {
                List<Integer> pool = new ArrayList<Integer>();
                pool.add(KIND_RIFT);
                if (day >= 4L) pool.add(KIND_ECLIPSE);
                if (pool.size() > 1) pool.remove((Integer) d.lastKind);
                int pick = pool.get(w.rand.nextInt(pool.size()));
                EntityPlayerMP anchor = candidates.get(w.rand.nextInt(candidates.size()));
                boolean ok = pick == KIND_ECLIPSE ? startEclipse(w, anchor) : startRiftStorm(w, anchor);
                if (ok) {
                    d.lastEventDay = day;
                    d.lastKind = pick;
                    d.markDirty();
                }
            }
        }
    }

    private static void syncBar(WorldServer w, String title, BossInfo.Color color, float pct, int cx, int cy, int cz) {
        if (eventBar == null) {
            eventBar = new BossInfoServer(new TextComponentString(title), color, BossInfo.Overlay.PROGRESS);
        }
        eventBar.setName(new TextComponentString(title));
        eventBar.setColor(color);
        eventBar.setPercent(Math.max(0.0f, Math.min(1.0f, pct)));
        eventBar.setVisible(true);

        for (EntityPlayerMP p : new ArrayList<EntityPlayerMP>(eventBar.getPlayers())) {
            if (p.world != w || p.isDead || p.getDistanceSq(cx, cy, cz) > 136.0 * 136.0) {
                eventBar.removePlayer(p);
            }
        }
        for (EntityPlayer pl : w.playerEntities) {
            if (pl instanceof EntityPlayerMP && pl.getDistanceSq(cx, cy, cz) <= 120.0 * 120.0) {
                eventBar.addPlayer((EntityPlayerMP) pl);
            }
        }
    }

    private static void stopAll(WorldServer w, Data d) {
        if (d.riftActive) endRiftStorm(w, d, false);
        if (d.merchantActive) endMerchant(w, d, false);
        if (d.meteorActive) endMeteor(w, d, false, null);
        if (d.eclipseActive) endEclipse(w, d, false);
        if (d.obeliskActive) endObelisk(w, d, false);
    }

    // ------------------------------------------------------------------ 1. RIFT STORM (3 Spires / 3 Minutes)

    public static boolean startRiftStorm(WorldServer w, EntityPlayerMP target) {
        Data d = data(w);
        if (d.riftActive) endRiftStorm(w, d, false);
        BlockPos center = findOpenSurface(w, target.getPosition(), 26, 40, w.rand);
        if (center == null) center = findOpenSurface(w, target.getPosition(), 14, 25, w.rand);
        if (center == null) return false;

        BlockPos[] spires = new BlockPos[3];
        double baseAngle = w.rand.nextDouble() * Math.PI * 2.0;
        for (int i = 0; i < 3; ++i) {
            double ang = baseAngle + i * (Math.PI * 2.0 / 3.0);
            BlockPos sp = null;
            for (int rDist : new int[]{18, 14, 22, 10}) {
                sp = surfaceAt(w, center.getX() + (int) Math.round(Math.cos(ang) * rDist),
                        center.getZ() + (int) Math.round(Math.sin(ang) * rDist));
                if (sp != null) break;
            }
            if (sp == null) sp = surfaceAt(w, center.getX() + (i - 1) * 8, center.getZ() + (i == 1 ? 8 : -6));
            if (sp == null) return false;
            spires[i] = sp;
        }

        d.riftActive = true;
        d.riftEndTick = w.getTotalWorldTime() + RIFT_DURATION;
        d.riftCx = center.getX();
        d.riftCy = center.getY();
        d.riftCz = center.getZ();
        d.riftBlocks.clear();

        BlockPos skyFocus = center.up(18);
        for (int i = 0; i < 3; ++i) {
            BlockPos sp = spires[i];
            d.spireX[i] = sp.getX();
            d.spireY[i] = sp.getY();
            d.spireZ[i] = sp.getZ();
            d.spireAlive[i] = true;
            buildSpire(w, sp, d.riftBlocks);

            EntityEnderCrystal crystal = new EntityEnderCrystal(w, sp.getX() + 0.5, sp.getY() + 4.0, sp.getZ() + 0.5);
            crystal.setShowBottom(false);
            crystal.setBeamTarget(skyFocus);
            crystal.addTag("ua_rift_spire");
            crystal.getEntityData().setInteger("ua_spire_idx", i);
            w.spawnEntity(crystal);
            d.spireUuid[i] = crystal.getUniqueID().toString();

            w.addWeatherEffect(new EntityLightningBolt(w, sp.getX() + 0.5, sp.getY() + 4.0, sp.getZ() + 0.5, true));
            Fx.at(w, Fx.PILLAR, Fx.ARCANE, sp.getX() + 0.5, sp.getY() + 0.5, sp.getZ() + 0.5, 2.2);
            spawnRiftDefenders(w, sp, 2);
        }
        d.markDirty();

        String msg = "\u00a75\u00a7l\u26a1 A RIFT STORM ERUPTS! \u00a7dDestroy all 3 Rift Spires near \u00a7f("
                + center.getX() + ", " + center.getZ() + ") \u00a7dwithin 3 minutes to claim the Rift Vault!";
        for (EntityPlayer p : w.playerEntities) {
            p.sendMessage(new TextComponentString(msg));
            if (p instanceof EntityPlayerMP && p.getDistanceSq(center) < 160.0 * 160.0) {
                sendTitle((EntityPlayerMP) p, "\u00a75\u26a1 RIFT STORM", "\u00a7dShatter 3 Rift Spires before time expires!");
                Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("rift_storm_start"), 0.85f, 1.0f);
            }
        }
        updateRiftBar(w, d, w.getTotalWorldTime());
        return true;
    }

    private static void buildSpire(World w, BlockPos base, List<BlockPos> placed) {
        placeTemp(w, base, Blocks.OBSIDIAN.getDefaultState(), placed);
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            placeTemp(w, base.offset(f), Blocks.OBSIDIAN.getDefaultState(), placed);
            placeTemp(w, base.offset(f).up(), Blocks.NETHER_BRICK_FENCE.getDefaultState(), placed);
        }
        placeTemp(w, base.up(1), Blocks.PURPUR_PILLAR.getDefaultState(), placed);
        placeTemp(w, base.up(2), Blocks.OBSIDIAN.getDefaultState(), placed);
        placeTemp(w, base.up(3), Blocks.SEA_LANTERN.getDefaultState(), placed);
    }

    private static void tickRiftStorm(WorldServer w, Data d, long now) {
        if (now >= d.riftEndTick) {
            endRiftStorm(w, d, false);
            return;
        }
        int alive = 0;
        for (int i = 0; i < 3; ++i) {
            if (!d.spireAlive[i]) continue;
            BlockPos sp = new BlockPos(d.spireX[i], d.spireY[i], d.spireZ[i]);
            if (w.isBlockLoaded(sp)) {
                Entity crystal = findCrystal(w, d.spireUuid[i], sp);
                if (crystal == null || !crystal.isEntityAlive()) {
                    onSpireDestroyed(w, d, i, w.getClosestPlayer(sp.getX() + 0.5, sp.getY() + 2.0, sp.getZ() + 0.5, 48.0, false));
                    continue;
                }
            }
            alive++;
        }
        if (alive == 0) {
            endRiftStorm(w, d, true);
            return;
        }
        if (now % 20L == 0L) {
            Fx.at(w, Fx.M_VORTEX, Fx.ARCANE, d.riftCx + 0.5, d.riftCy + 17.5, d.riftCz + 0.5, 3.8);
            for (int i = 0; i < 3; ++i) {
                if (d.spireAlive[i]) {
                    Fx.at(w, Fx.RUNES, Fx.ARCANE, d.spireX[i] + 0.5, d.spireY[i] + 4.0, d.spireZ[i] + 0.5, 1.8);
                }
            }
        }
        if (now % 160L == 0L) {
            List<Integer> living = new ArrayList<Integer>();
            for (int i = 0; i < 3; ++i) if (d.spireAlive[i]) living.add(i);
            if (!living.isEmpty()) {
                int pick = living.get(w.rand.nextInt(living.size()));
                BlockPos sp = new BlockPos(d.spireX[pick], d.spireY[pick], d.spireZ[pick]);
                if (w.isBlockLoaded(sp) && w.getClosestPlayer(sp.getX(), sp.getY(), sp.getZ(), 96.0, false) != null) {
                    w.addWeatherEffect(new EntityLightningBolt(w, sp.getX() + 0.5, sp.getY() + 4.2, sp.getZ() + 0.5, true));
                    AxisAlignedBB box = new AxisAlignedBB(d.riftCx, d.riftCy, d.riftCz, d.riftCx + 1, d.riftCy + 1, d.riftCz + 1).grow(44.0);
                    int nearby = w.getEntitiesWithinAABB(EntityWraith.class, box).size()
                            + w.getEntitiesWithinAABB(EntityArcanist.class, box).size();
                    if (nearby < 9) spawnRiftDefenders(w, sp, 2);
                }
            }
        }
        updateRiftBar(w, d, now);
    }

    private static Entity findCrystal(WorldServer w, String uuidStr, BlockPos sp) {
        Entity byId = byUuid(w, uuidStr);
        if (byId != null) return byId;
        for (EntityEnderCrystal c : w.getEntitiesWithinAABB(EntityEnderCrystal.class, new AxisAlignedBB(sp).grow(3.0, 6.0, 3.0))) {
            if (c.getTags().contains("ua_rift_spire")) return c;
        }
        return null;
    }

    private static void spawnRiftDefenders(WorldServer w, BlockPos sp, int count) {
        long week = EntityUAZombie.week(w);
        for (int i = 0; i < count; ++i) {
            double ang = w.rand.nextDouble() * Math.PI * 2.0;
            double rad = 3.5 + w.rand.nextDouble() * 3.0;
            double mx = sp.getX() + 0.5 + Math.cos(ang) * rad;
            double mz = sp.getZ() + 0.5 + Math.sin(ang) * rad;
            BlockPos g = surfaceAt(w, (int) Math.floor(mx), (int) Math.floor(mz));
            double my = g != null ? g.getY() : sp.getY() + 1.0;

            EntityLiving mob;
            if (w.rand.nextInt(3) == 0) {
                EntityArcanist arc = new EntityArcanist(w);
                arc.setLocationAndAngles(mx, my, mz, w.rand.nextFloat() * 360.0f, 0.0f);
                mob = arc;
            } else {
                EntityWraith wr = new EntityWraith(w).scaled();
                wr.setLocationAndAngles(mx, my + 1.2, mz, w.rand.nextFloat() * 360.0f, 0.0f);
                mob = wr;
            }
            if (i == 0 && w.rand.nextFloat() < 0.45f) {
                Affixes.apply(mob, Affixes.pick(w.rand, 1 + (int) Math.min(2L, week / 3L)), 1.35, "Rift Defender");
            }
            w.spawnEntity(mob);
            Fx.at(w, Fx.NOVA, Fx.ARCANE, mx, my + 0.8, mz, 1.1);
        }
    }

    @SubscribeEvent
    public static void onAttackSpire(AttackEntityEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p == null || p.world.isRemote || !(p.world instanceof WorldServer)) return;
        if (!(e.getTarget() instanceof EntityEnderCrystal)) return;
        EntityEnderCrystal c = (EntityEnderCrystal) e.getTarget();
        if (!c.getTags().contains("ua_rift_spire")) return;
        e.setCanceled(true);
        int idx = c.getEntityData().getInteger("ua_spire_idx");
        WorldServer w = (WorldServer) p.world;
        c.setDead();
        Data d = data(w);
        if (d.riftActive && idx >= 0 && idx < 3 && d.spireAlive[idx]) {
            onSpireDestroyed(w, d, idx, p);
        }
    }

    @SubscribeEvent
    public static void onSpireExplosion(ExplosionEvent.Start e) {
        World w = e.getWorld();
        if (w.isRemote || w.provider.getDimension() != 0) return;
        Data d = data(w);
        if (!d.riftActive) return;
        Vec3d pos = e.getExplosion().getPosition();
        for (int i = 0; i < 3; ++i) {
            if (!d.spireAlive[i]) continue;
            double dx = pos.x - (d.spireX[i] + 0.5);
            double dy = pos.y - (d.spireY[i] + 4.0);
            double dz = pos.z - (d.spireZ[i] + 0.5);
            if (dx * dx + dy * dy + dz * dz <= 16.0) {
                e.setCanceled(true);
                Fx.at(w, Fx.EXPLOSION, Fx.ARCANE, pos.x, pos.y, pos.z, 3.2);
                Fx.sound(w, pos.x, pos.y, pos.z, ModSounds.id("rift_spire_break"), 1.1f, 0.95f);
                return;
            }
        }
    }

    private static void onSpireDestroyed(WorldServer w, Data d, int idx, EntityPlayer breaker) {
        d.spireAlive[idx] = false;
        d.spireUuid[idx] = "";
        d.markDirty();

        double sx = d.spireX[idx] + 0.5, sy = d.spireY[idx] + 4.0, sz = d.spireZ[idx] + 0.5;
        Fx.at(w, Fx.EXPLOSION, Fx.ARCANE, sx, sy, sz, 3.5);
        Fx.at(w, Fx.M_DOME, Fx.ARCANE, sx, sy - 2.0, sz, 4.5);
        Fx.shake(w, sx, sy, sz, 28.0, 0.35f, 10);
        Fx.sound(w, sx, sy, sz, ModSounds.id("rift_spire_break"), 1.2f, 1.0f);

        int left = (d.spireAlive[0] ? 1 : 0) + (d.spireAlive[1] ? 1 : 0) + (d.spireAlive[2] ? 1 : 0);
        String who = breaker != null ? breaker.getName() : "An adventurer";
        if (left > 0) {
            String msg = "\u00a7d\u2726 " + who + " shattered a Rift Spire! \u00a7f(" + (3 - left) + "/3 destroyed)";
            for (EntityPlayer p : w.playerEntities) {
                if (p.getDistanceSq(d.riftCx, d.riftCy, d.riftCz) < 160.0 * 160.0) {
                    p.sendMessage(new TextComponentString(msg));
                }
            }
            updateRiftBar(w, d, w.getTotalWorldTime());
        } else {
            endRiftStorm(w, d, true);
        }
    }

    private static void endRiftStorm(WorldServer w, Data d, boolean victory) {
        for (int i = 0; i < 3; ++i) {
            Entity c = findCrystal(w, d.spireUuid[i], new BlockPos(d.spireX[i], d.spireY[i], d.spireZ[i]));
            if (c != null) c.setDead();
            d.spireAlive[i] = false;
            d.spireUuid[i] = "";
        }
        clearTemp(w, d.riftBlocks);
        d.riftActive = false;
        d.markDirty();
        clearBar();

        BlockPos center = new BlockPos(d.riftCx, d.riftCy, d.riftCz);
        if (victory) {
            List<ItemStack> loot = new ArrayList<ItemStack>();
            loot.add(new ItemStack(ModItems.MYTHIC_CORE, 1 + (w.rand.nextInt(3) == 0 ? 1 : 0)));
            loot.add(new ItemStack(ModItems.RELIC_SHARD, 6 + w.rand.nextInt(5)));
            loot.add(GateBlocks.Key.of(2 + w.rand.nextInt(3)));
            loot.addAll(Loot.roll("rogue_mage", w.rand));
            loot.addAll(Loot.roll("cultist", w.rand));
            spawnVaultChest(w, center, loot);
            Fx.at(w, Fx.ULTIMATE, Fx.HOLY, center.getX() + 0.5, center.getY() + 1.5, center.getZ() + 0.5, 4.5);
            for (EntityPlayer p : w.playerEntities) {
                if (p.getDistanceSq(center) < 110.0 * 110.0) {
                    Coins.add(p, 180);
                    Quests.recordAction(p, "rift_storm", 1);
                    p.sendMessage(new TextComponentString(
                            "\u00a76\u00a7l\u2726 RIFT STORM QUELLED! \u00a7e+180 Soul Coins! \u00a77Rift Vault Chest at \u00a7f("
                                    + center.getX() + ", " + center.getY() + ", " + center.getZ() + ")\u00a77."));
                    if (p instanceof EntityPlayerMP) {
                        sendTitle((EntityPlayerMP) p, "\u00a76\u2726 RIFT STORM QUELLED", "\u00a7eRift Vault unlocked at (" + center.getX() + ", " + center.getZ() + ")");
                    }
                    Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("wayshrine_bless"), 0.95f, 1.0f);
                }
            }
        } else {
            for (EntityPlayer p : w.playerEntities) {
                if (p.getDistanceSq(center) < 160.0 * 160.0) {
                    p.sendMessage(new TextComponentString("\u00a75The Rift Storm collapses back into the Astral Veil..."));
                }
            }
        }
    }

    private static void updateRiftBar(WorldServer w, Data d, long now) {
        int alive = (d.spireAlive[0] ? 1 : 0) + (d.spireAlive[1] ? 1 : 0) + (d.spireAlive[2] ? 1 : 0);
        long leftTicks = Math.max(0L, d.riftEndTick - now);
        syncBar(w, "\u00a7d\u26a1 Rift Storm \u2014 \u00a7f" + alive + "/3 Spires \u00a77\u00b7 \u00a7e" + fmtTime(leftTicks),
                BossInfo.Color.PURPLE, (float) leftTicks / (float) RIFT_DURATION, d.riftCx, d.riftCy, d.riftCz);
    }

    // ------------------------------------------------------------------ 2. TRAVELING ARCANE MERCHANT

    public static boolean startMerchant(WorldServer w, EntityPlayerMP target) {
        Data d = data(w);
        if (d.merchantActive) endMerchant(w, d, false);
        BlockPos spot = findOpenSurface(w, target.getPosition(), 16, 28, w.rand);
        if (spot == null) spot = findOpenSurface(w, target.getPosition(), 8, 16, w.rand);
        if (spot == null) return false;

        long endTick = w.getTotalWorldTime() + MERCHANT_DURATION;
        d.merchantActive = true;
        d.merchantEndTick = endTick;
        d.merchantX = spot.getX();
        d.merchantY = spot.getY();
        d.merchantZ = spot.getZ();
        d.merchantBlocks.clear();
        buildMerchantCamp(w, spot, d.merchantBlocks);

        EntityArcaneMerchant m = new EntityArcaneMerchant(w);
        m.setLocationAndAngles(spot.getX() + 0.5, spot.getY() + 0.1, spot.getZ() + 0.5, w.rand.nextFloat() * 360.0f, 0.0f);
        m.setup(endTick, w.rand);
        w.spawnEntity(m);
        d.merchantUuid = m.getUniqueID().toString();
        d.markDirty();

        Fx.at(w, Fx.TIERUP, Fx.HOLY, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, 2.5);
        String msg = "\u00a76\u2726 A Traveling Arcane Merchant has pitched his lantern camp near \u00a7e("
                + spot.getX() + ", " + spot.getZ() + ") \u00a76for 5 minutes! Right-click him for limited rare deals.";
        for (EntityPlayer p : w.playerEntities) {
            p.sendMessage(new TextComponentString(msg));
            if (p.getDistanceSq(spot) < 120.0 * 120.0) {
                Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("merchant_bell"), 0.9f, 1.0f);
            }
        }
        return true;
    }

    private static void buildMerchantCamp(World w, BlockPos o, List<BlockPos> placed) {
        IBlockState purpleCarpet = Blocks.CARPET.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.PURPLE);
        IBlockState goldWool = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.YELLOW);
        IBlockState purpleWool = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.PURPLE);
        IBlockState fence = Blocks.DARK_OAK_FENCE.getDefaultState();

        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                if (dz == -1 && Math.abs(dx) == 1) continue;
                if (!w.isAirBlock(o.add(dx, -1, dz))) {
                    placeTemp(w, o.add(dx, 0, dz), purpleCarpet, placed);
                }
            }
        }
        for (int sx : new int[]{-1, 1}) {
            placeTemp(w, o.add(sx, 0, -1), fence, placed);
            placeTemp(w, o.add(sx, 1, -1), fence, placed);
            placeTemp(w, o.add(sx, 2, -1), fence, placed);
            placeTemp(w, o.add(sx, 3, -1), purpleWool, placed);
            placeTemp(w, o.add(sx, 3, 0), goldWool, placed);
        }
        placeTemp(w, o.add(0, 3, -1), goldWool, placed);
        placeTemp(w, o.add(0, 3, 0), Blocks.SEA_LANTERN.getDefaultState(), placed);
        placeTemp(w, o.add(0, 4, 0), Blocks.END_ROD.getDefaultState(), placed);
    }

    private static void tickMerchant(WorldServer w, Data d, long now) {
        if (now >= d.merchantEndTick) {
            endMerchant(w, d, true);
            return;
        }
        if (now % 40L == 0L && w.isBlockLoaded(new BlockPos(d.merchantX, d.merchantY, d.merchantZ))) {
            Fx.at(w, Fx.RUNES, Fx.HOLY, d.merchantX + 0.5, d.merchantY + 3.6, d.merchantZ + 0.5, 1.3);
        }
    }

    private static void endMerchant(WorldServer w, Data d, boolean announce) {
        Entity m = byUuid(w, d.merchantUuid);
        if (m != null) {
            Fx.at(w, Fx.NOVA, Fx.HOLY, m.posX, m.posY + 1.0, m.posZ, 2.0);
            m.setDead();
        }
        clearTemp(w, d.merchantBlocks);
        d.merchantActive = false;
        d.merchantUuid = "";
        d.markDirty();
        if (announce) {
            for (EntityPlayer p : w.playerEntities) {
                if (p.getDistanceSq(d.merchantX, d.merchantY, d.merchantZ) < 140.0 * 140.0) {
                    p.sendMessage(new TextComponentString("\u00a77The Traveling Arcane Merchant packs up his lantern and vanishes into the mist."));
                }
            }
        }
    }

    public static void buyMerchant(EntityPlayerMP p, int offerIdx, int entityId) {
        Entity e = p.world.getEntityByID(entityId);
        if (e instanceof EntityArcaneMerchant) {
            ((EntityArcaneMerchant) e).buy(p, offerIdx);
        }
    }

    // ------------------------------------------------------------------ 3. METEOR FALL (Starfall Core + Guardians)

    public static boolean startMeteorFall(WorldServer w, EntityPlayerMP target) {
        Data d = data(w);
        if (d.meteorActive) endMeteor(w, d, false, null);
        BlockPos spot = findOpenSurface(w, target.getPosition(), 24, 40, w.rand);
        if (spot == null) spot = findOpenSurface(w, target.getPosition(), 12, 22, w.rand);
        if (spot == null) return false;

        d.meteorActive = true;
        d.meteorEndTick = w.getTotalWorldTime() + METEOR_DURATION;
        d.meteorX = spot.getX();
        d.meteorY = spot.getY();
        d.meteorZ = spot.getZ();
        d.meteorUnsealed = false;
        d.meteorMobs.clear();
        d.meteorBlocks.clear();

        // Sculpted non-griefing Fallen Meteorite boulder + glowing Starfall Core on top
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                placeTemp(w, spot.add(dx, 0, dz), corner ? Blocks.NETHERRACK.getDefaultState() : Blocks.OBSIDIAN.getDefaultState(), d.meteorBlocks);
            }
        }
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            placeTemp(w, spot.offset(f).up(1), Blocks.MAGMA.getDefaultState(), d.meteorBlocks);
        }
        placeTemp(w, spot.up(1), Blocks.GLOWSTONE.getDefaultState(), d.meteorBlocks); // interactive Starfall Core!
        placeTemp(w, spot.up(2), Blocks.END_ROD.getDefaultState(), d.meteorBlocks);

        // Spawn 4 Astral Guardians
        long week = EntityUAZombie.week(w);
        for (int i = 0; i < 4; ++i) {
            double ang = i * Math.PI * 0.5 + 0.4;
            double gx = spot.getX() + 0.5 + Math.cos(ang) * 4.5;
            double gz = spot.getZ() + 0.5 + Math.sin(ang) * 4.5;
            BlockPos g = surfaceAt(w, (int) Math.floor(gx), (int) Math.floor(gz));
            double gy = g != null ? g.getY() : spot.getY() + 1.0;

            EntityLiving mob;
            if (i < 2) {
                EntityArcanist arc = new EntityArcanist(w);
                arc.setLocationAndAngles(gx, gy, gz, w.rand.nextFloat() * 360.0f, 0.0f);
                if (i == 0) {
                    Affixes.apply(arc, Affixes.pick(w.rand, 1 + (int) Math.min(2L, week / 3L)), 1.55, "Starfall Guardian");
                }
                mob = arc;
            } else {
                EntityWraith wr = new EntityWraith(w).scaled();
                wr.setLocationAndAngles(gx, gy + 1.2, gz, w.rand.nextFloat() * 360.0f, 0.0f);
                wr.setBoundOrigin(spot.up(2)); // it drifts around the meteor, not away through the ground
                mob = wr;
            }
            mob.enablePersistence();
            w.spawnEntity(mob);
            d.meteorMobs.add(mob.getUniqueID().toString());
        }
        d.markDirty();

        w.addWeatherEffect(new EntityLightningBolt(w, spot.getX() + 0.5, spot.getY() + 2.0, spot.getZ() + 0.5, true));
        Fx.at(w, Fx.METEOR, Fx.FIRE, spot.getX() + 0.5, spot.getY() + 2.0, spot.getZ() + 0.5, 4.5);
        Fx.at(w, Fx.EXPLOSION, Fx.FIRE, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, 4.0);
        Fx.shake(w, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, 48.0, 0.45f, 16);

        String msg = "\u00a76\u00a7l\u2604 AN ASTRAL METEORITE CRASHED! \u00a7eSlay its Guardians near \u00a7f("
                + spot.getX() + ", " + spot.getZ() + ") \u00a7eand right-click the Starfall Core within 4 minutes!";
        for (EntityPlayer p : w.playerEntities) {
            p.sendMessage(new TextComponentString(msg));
            if (p instanceof EntityPlayerMP && p.getDistanceSq(spot) < 160.0 * 160.0) {
                sendTitle((EntityPlayerMP) p, "\u00a76\u2604 METEOR FALL", "\u00a7eSlay Guardians & claim the Starfall Core!");
                Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("meteor_impact"), 0.95f, 1.0f);
            }
        }
        return true;
    }

    private static void tickMeteor(WorldServer w, Data d, long now) {
        if (now >= d.meteorEndTick) {
            endMeteor(w, d, false, null);
            return;
        }
        int alive = countAlive(w, d.meteorMobs);
        if (!d.meteorUnsealed && alive == 0 && w.isBlockLoaded(new BlockPos(d.meteorX, d.meteorY, d.meteorZ))) {
            d.meteorUnsealed = true;
            d.markDirty();
            Fx.at(w, Fx.TIERUP, Fx.HOLY, d.meteorX + 0.5, d.meteorY + 1.5, d.meteorZ + 0.5, 3.0);
            Fx.sound(w, d.meteorX + 0.5, d.meteorY + 1.5, d.meteorZ + 0.5, ModSounds.id("wayshrine_bless"), 1.0f, 1.1f);
            for (EntityPlayer p : w.playerEntities) {
                if (p.getDistanceSq(d.meteorX, d.meteorY, d.meteorZ) < 120.0 * 120.0) {
                    p.sendMessage(new TextComponentString("\u00a7e\u2726 The Starfall Core is unsealed! Right-click the glowing core at ("
                            + d.meteorX + ", " + d.meteorZ + ") to claim its riches!"));
                }
            }
        }
        if (now % 20L == 0L) {
            Fx.at(w, d.meteorUnsealed ? Fx.PILLAR : Fx.RUNES, d.meteorUnsealed ? Fx.HOLY : Fx.FIRE,
                    d.meteorX + 0.5, d.meteorY + 1.8, d.meteorZ + 0.5, d.meteorUnsealed ? 2.4 : 2.0);
        }
        long left = Math.max(0L, d.meteorEndTick - now);
        String label = d.meteorUnsealed
                ? "\u00a7e\u2604 Meteor Core Unsealed! Right-Click Core \u00b7 \u00a7f" + fmtTime(left)
                : "\u00a76\u2604 Meteor Fall \u2014 \u00a7f" + alive + " Guardians \u00a77\u00b7 \u00a7e" + fmtTime(left);
        syncBar(w, label, BossInfo.Color.YELLOW, (float) left / (float) METEOR_DURATION, d.meteorX, d.meteorY, d.meteorZ);
    }

    private static void endMeteor(WorldServer w, Data d, boolean claimed, EntityPlayerMP claimer) {
        if (!claimed) {
            killTracked(w, d.meteorMobs);
        }
        d.meteorMobs.clear();
        clearTemp(w, d.meteorBlocks);
        d.meteorActive = false;
        d.meteorUnsealed = false;
        d.markDirty();
        clearBar();

        BlockPos pos = new BlockPos(d.meteorX, d.meteorY, d.meteorZ);
        if (claimed) {
            List<ItemStack> loot = new ArrayList<ItemStack>();
            loot.add(new ItemStack(ModItems.MYTHIC_CORE, 1 + (w.rand.nextInt(3) == 0 ? 1 : 0)));
            loot.add(new ItemStack(ModItems.RELIC_SHARD, 5 + w.rand.nextInt(5)));
            loot.add(new ItemStack(Items.DIAMOND, 4 + w.rand.nextInt(5)));
            int gi = 18 + w.rand.nextInt(Math.max(1, Gear.GEM.length - 18));
            loot.add(Shop.stack("undyingarcana:gem_" + Gear.GEM[gi]));
            spawnVaultChest(w, pos, loot);

            Fx.at(w, Fx.ULTIMATE, Fx.FIRE, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 4.2);
            for (EntityPlayer p : w.playerEntities) {
                if (p.getDistanceSq(pos) < 100.0 * 100.0 || p == claimer) {
                    Coins.add(p, 160);
                    Quests.recordAction(p, "meteor_fall", 1);
                    p.sendMessage(new TextComponentString("\u00a76\u00a7l\u2604 STARFALL CORE CLAIMED! \u00a7e+160 Soul Coins \u00a77& Meteorite Vault opened!"));
                    Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("wayshrine_bless"), 0.95f, 1.15f);
                }
            }
        } else {
            for (EntityPlayer p : w.playerEntities) {
                if (p.getDistanceSq(pos) < 150.0 * 150.0) {
                    p.sendMessage(new TextComponentString("\u00a77The Fallen Meteorite cools and crumbles into stardust."));
                }
            }
        }
    }

    // ------------------------------------------------------------------ 4. ABYSSAL ECLIPSE (Roaming World Boss)

    public static boolean startEclipse(WorldServer w, EntityPlayerMP target) {
        Data d = data(w);
        if (d.eclipseActive) endEclipse(w, d, false);
        BlockPos spot = findOpenSurface(w, target.getPosition(), 24, 36, w.rand);
        if (spot == null) spot = findOpenSurface(w, target.getPosition(), 14, 24, w.rand);
        if (spot == null) return false;

        EntityLSBoss boss = createEclipseBoss(w, w.rand);
        boss.setLocationAndAngles(spot.getX() + 0.5, spot.getY() + 0.5, spot.getZ() + 0.5, w.rand.nextFloat() * 360.0f, 0.0f);
        String bName = "Eclipse " + boss.getName();
        boss.setCustomNameTag("\u00a74\u2726 " + bName);
        boss.addTag("ua_eclipse_boss");
        boss.enablePersistence();
        boss.setAttackTarget(target);
        w.spawnEntity(boss);

        for (int i = 0; i < 2; ++i) {
            EntityWraith wr = new EntityWraith(w).scaled();
            wr.setLocationAndAngles(spot.getX() + (i == 0 ? -3.0 : 3.0), spot.getY() + 1.5, spot.getZ() + 0.5, 0.0f, 0.0f);
            wr.setAttackTarget(target);
            w.spawnEntity(wr);
        }

        d.eclipseActive = true;
        d.eclipseEndTick = w.getTotalWorldTime() + ECLIPSE_DURATION;
        d.eclipseX = spot.getX();
        d.eclipseY = spot.getY();
        d.eclipseZ = spot.getZ();
        d.eclipseBossUuid = boss.getUniqueID().toString();
        d.eclipseBossName = bName;
        d.markDirty();

        w.addWeatherEffect(new EntityLightningBolt(w, spot.getX() + 0.5, spot.getY() + 2.0, spot.getZ() + 0.5, true));
        Fx.at(w, Fx.M_DOME, Fx.BLOOD, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, 5.5);

        String msg = "\u00a74\u00a7l\u263d ABYSSAL ECLIPSE! \u00a7c" + bName + " has descended near \u00a7f("
                + spot.getX() + ", " + spot.getZ() + ")\u00a7c! Defeat it within 4 minutes for Mythic spoils!";
        for (EntityPlayer p : w.playerEntities) {
            p.sendMessage(new TextComponentString(msg));
            if (p instanceof EntityPlayerMP && p.getDistanceSq(spot) < 180.0 * 180.0) {
                sendTitle((EntityPlayerMP) p, "\u00a74\u263d ABYSSAL ECLIPSE", "\u00a7c" + bName + " stalks the Overworld!");
                Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("eclipse_horn"), 0.95f, 1.0f);
            }
        }
        return true;
    }

    private static EntityLSBoss createEclipseBoss(World w, Random r) {
        switch (r.nextInt(6)) {
            case 0: return new EntityCrimsonMatriarch(w);
            case 1: return new EntityGaleSovereign(w);
            case 2: return new EntityFallenSeraph(w);
            case 3: return new EntityMirrorLich(w);
            case 4: return new EntityVoidStalker(w);
            default: return new EntityThunderWarden(w);
        }
    }

    private static void tickEclipse(WorldServer w, Data d, long now) {
        if (now >= d.eclipseEndTick) {
            endEclipse(w, d, false);
            return;
        }
        Entity boss = byUuid(w, d.eclipseBossUuid);
        BlockPos anchor = new BlockPos(d.eclipseX, d.eclipseY, d.eclipseZ);
        if (boss != null) {
            d.eclipseX = (int) boss.posX;
            d.eclipseY = (int) boss.posY;
            d.eclipseZ = (int) boss.posZ;
            if (!boss.isEntityAlive()) {
                endEclipse(w, d, true);
                return;
            }
            if (now % 20L == 0L) {
                Fx.at(w, Fx.M_VORTEX, Fx.BLOOD, boss.posX, boss.posY + 3.8, boss.posZ, 2.8);
            }
        } else if (w.isBlockLoaded(anchor)) {
            endEclipse(w, d, true);
            return;
        }
        long left = Math.max(0L, d.eclipseEndTick - now);
        syncBar(w, "\u00a74\u263d Abyssal Eclipse \u2014 \u00a7c" + d.eclipseBossName + " \u00a77\u00b7 \u00a7e" + fmtTime(left),
                BossInfo.Color.RED, (float) left / (float) ECLIPSE_DURATION, d.eclipseX, d.eclipseY, d.eclipseZ);
    }

    private static void endEclipse(WorldServer w, Data d, boolean victory) {
        if (!victory) {
            Entity boss = byUuid(w, d.eclipseBossUuid);
            if (boss != null && boss.isEntityAlive()) {
                Fx.at(w, Fx.NOVA, Fx.SHADOW, boss.posX, boss.posY + 1.5, boss.posZ, 3.0);
                boss.setDead();
            }
        }
        d.eclipseActive = false;
        d.eclipseBossUuid = "";
        d.markDirty();
        clearBar();

        BlockPos pos = new BlockPos(d.eclipseX, d.eclipseY, d.eclipseZ);
        if (victory) {
            Fx.at(w, Fx.ULTIMATE, Fx.HOLY, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 5.0);
            for (EntityPlayer p : w.playerEntities) {
                if (p.getDistanceSq(pos) < 120.0 * 120.0) {
                    Coins.add(p, 300);
                    Econ.give(p, new ItemStack(ModItems.MYTHIC_CORE, 2));
                    Econ.give(p, GateBlocks.Key.of(3 + w.rand.nextInt(3))); // Rank B..S Gate Key!
                    Econ.give(p, Shop.stack("relic:" + Relics.shopDef(w.rand).id + ":" + (3 + w.rand.nextInt(2))));
                    if (w.rand.nextFloat() < 0.35f) {
                        ItemStack mbp = MythicItems.randomMythicBlueprint(w.rand);
                        if (!mbp.isEmpty()) {
                            Econ.give(p, mbp);
                        }
                    }
                    Quests.recordAction(p, "eclipse_boss", 1);
                    p.sendMessage(new TextComponentString("\u00a76\u00a7l\u2726 ECLIPSE SOVEREIGN VANQUISHED! \u00a7e+300 Soul Coins, 2 Mythic Cores, High-Rank Gate Key & Epic Relic!"));
                    if (p instanceof EntityPlayerMP) {
                        sendTitle((EntityPlayerMP) p, "\u00a76\u2726 ECLIPSE BROKEN", "\u00a7eMythic Spoils Claimed!");
                    }
                    Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("wayshrine_bless"), 1.0f, 0.95f);
                }
            }
        } else {
            for (EntityPlayer p : w.playerEntities) {
                if (p.getDistanceSq(pos) < 160.0 * 160.0) {
                    p.sendMessage(new TextComponentString("\u00a77The Abyssal Eclipse fades and the Sovereign retreats into shadow..."));
                }
            }
        }
    }

    // ------------------------------------------------------------------ 5. ARCANE OBELISK TRIAL (3-Wave Gauntlet)

    public static boolean startObelisk(WorldServer w, EntityPlayerMP target) {
        Data d = data(w);
        if (d.obeliskActive) endObelisk(w, d, false);
        BlockPos spot = findOpenSurface(w, target.getPosition(), 18, 30, w.rand);
        if (spot == null) spot = findOpenSurface(w, target.getPosition(), 10, 18, w.rand);
        if (spot == null) return false;

        d.obeliskActive = true;
        d.obeliskEndTick = w.getTotalWorldTime() + OBELISK_DURATION;
        d.obeliskX = spot.getX();
        d.obeliskY = spot.getY();
        d.obeliskZ = spot.getZ();
        d.obeliskWave = 0;
        d.obeliskMobs.clear();
        d.obeliskBlocks.clear();

        // Sculpted non-griefing glowing cyan/quartz Runic Trial Obelisk
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            placeTemp(w, spot.offset(f), Blocks.QUARTZ_BLOCK.getStateFromMeta(1), d.obeliskBlocks);
        }
        placeTemp(w, spot, Blocks.QUARTZ_BLOCK.getDefaultState(), d.obeliskBlocks);
        placeTemp(w, spot.up(1), Blocks.PURPUR_PILLAR.getDefaultState(), d.obeliskBlocks);
        placeTemp(w, spot.up(2), Blocks.SEA_LANTERN.getDefaultState(), d.obeliskBlocks); // interactive trigger
        placeTemp(w, spot.up(3), Blocks.PURPUR_PILLAR.getDefaultState(), d.obeliskBlocks);
        placeTemp(w, spot.up(4), Blocks.END_ROD.getDefaultState(), d.obeliskBlocks);
        d.markDirty();

        Fx.at(w, Fx.PILLAR, Fx.ICE, spot.getX() + 0.5, spot.getY() + 0.5, spot.getZ() + 0.5, 3.0);
        String msg = "\u00a7b\u00a7l\u25c6 AN ARCANE OBELISK HAS RISEN! \u00a7fRight-click its glowing core near \u00a7e("
                + spot.getX() + ", " + spot.getZ() + ") \u00a7fto start a 3-Wave Combat Trial!";
        for (EntityPlayer p : w.playerEntities) {
            p.sendMessage(new TextComponentString(msg));
            if (p.getDistanceSq(spot) < 140.0 * 140.0) {
                Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("obelisk_chime"), 0.95f, 1.0f);
            }
        }
        return true;
    }

    private static void spawnObeliskWave(WorldServer w, Data d, int wave) {
        d.obeliskWave = wave;
        d.obeliskMobs.clear();
        BlockPos o = new BlockPos(d.obeliskX, d.obeliskY, d.obeliskZ);
        long week = EntityUAZombie.week(w);
        int count = wave == 1 ? 4 : (wave == 2 ? 5 : 3);
        for (int i = 0; i < count; ++i) {
            double ang = i * (Math.PI * 2.0 / count) + w.rand.nextDouble() * 0.4;
            double rad = 5.0 + w.rand.nextDouble() * 3.0;
            double mx = o.getX() + 0.5 + Math.cos(ang) * rad;
            double mz = o.getZ() + 0.5 + Math.sin(ang) * rad;
            BlockPos g = surfaceAt(w, (int) Math.floor(mx), (int) Math.floor(mz));
            double my = g != null ? g.getY() : o.getY() + 1.0;

            EntityLiving mob;
            if (wave == 1) {
                EntityBandit b = new EntityBandit(w);
                b.setLocationAndAngles(mx, my, mz, w.rand.nextFloat() * 360.0f, 0.0f);
                b.setup(i == 0 ? EntityBandit.BRUTE : (i % 2 == 0 ? EntityBandit.ARCHER : EntityBandit.THUG));
                if (i == 0) Affixes.apply(b, Affixes.pick(w.rand, 1), 1.4, "Trial Vanguard");
                mob = b;
            } else if (wave == 2) {
                if (i < 2) {
                    EntityArcanist arc = new EntityArcanist(w);
                    arc.setLocationAndAngles(mx, my, mz, w.rand.nextFloat() * 360.0f, 0.0f);
                    if (i == 0) Affixes.apply(arc, Affixes.pick(w.rand, 1 + (int) Math.min(2L, week / 3L)), 1.5, "Trial Evoker");
                    mob = arc;
                } else {
                    EntityWraith wr = new EntityWraith(w).scaled();
                    wr.setLocationAndAngles(mx, my + 1.2, mz, w.rand.nextFloat() * 360.0f, 0.0f);
                    wr.setBoundOrigin(o.up(2)); // it drifts around the obelisk, not away through the ground
                    mob = wr;
                }
            } else {
                // Wave 3 Champion finale!
                if (i == 0) {
                    EntityArcanist champ = new EntityArcanist(w);
                    champ.setLocationAndAngles(mx, my, mz, w.rand.nextFloat() * 360.0f, 0.0f);
                    Affixes.apply(champ, Affixes.champion(w.rand), 2.1, "Obelisk Champion");
                    mob = champ;
                } else {
                    EntityBandit guard = new EntityBandit(w);
                    guard.setLocationAndAngles(mx, my, mz, w.rand.nextFloat() * 360.0f, 0.0f);
                    guard.setup(EntityBandit.CHIEF);
                    Affixes.apply(guard, Affixes.pick(w.rand, 2), 1.6, "Trial Sentinel");
                    mob = guard;
                }
            }
            mob.enablePersistence();
            w.spawnEntity(mob);
            d.obeliskMobs.add(mob.getUniqueID().toString());
            Fx.at(w, Fx.NOVA, Fx.ICE, mx, my + 0.8, mz, 1.3);
        }
        d.markDirty();
        Fx.at(w, Fx.PILLAR, Fx.ICE, o.getX() + 0.5, o.getY() + 1.0, o.getZ() + 0.5, 3.2);
        Fx.sound(w, o.getX() + 0.5, o.getY() + 2.0, o.getZ() + 0.5, ModSounds.id("obelisk_chime"), 1.15f, 0.85f + wave * 0.15f);
        for (EntityPlayer p : w.playerEntities) {
            if (p.getDistanceSq(o) < 96.0 * 96.0) {
                p.sendMessage(new TextComponentString("\u00a7b\u25c6 Obelisk Trial \u2014 \u00a7fWave " + wave + "/3 Begins!"));
            }
        }
    }

    private static void tickObelisk(WorldServer w, Data d, long now) {
        if (now >= d.obeliskEndTick) {
            endObelisk(w, d, false);
            return;
        }
        long left = Math.max(0L, d.obeliskEndTick - now);
        if (now % 20L == 0L) {
            Fx.at(w, Fx.RUNES, Fx.ICE, d.obeliskX + 0.5, d.obeliskY + 2.5, d.obeliskZ + 0.5, 1.9);
        }
        if (d.obeliskWave == 0) {
            syncBar(w, "\u00a7b\u25c6 Arcane Obelisk \u2014 Right-Click Core at (" + d.obeliskX + ", " + d.obeliskZ + ") \u00b7 \u00a7e" + fmtTime(left),
                    BossInfo.Color.BLUE, (float) left / (float) OBELISK_DURATION, d.obeliskX, d.obeliskY, d.obeliskZ);
            return;
        }
        int alive = countAlive(w, d.obeliskMobs);
        // foes in an unloaded chunk cannot be found by UUID: nobody is there, so the trial waits instead of running on
        if (alive == 0 && w.isBlockLoaded(new BlockPos(d.obeliskX, d.obeliskY, d.obeliskZ))) {
            if (d.obeliskWave < 3) {
                spawnObeliskWave(w, d, d.obeliskWave + 1);
            } else {
                endObelisk(w, d, true);
                return;
            }
        }
        syncBar(w, "\u00a7b\u25c6 Arcane Obelisk \u2014 \u00a7fWave " + d.obeliskWave + "/3 (" + alive + " left) \u00a77\u00b7 \u00a7e" + fmtTime(left),
                BossInfo.Color.BLUE, (float) left / (float) OBELISK_DURATION, d.obeliskX, d.obeliskY, d.obeliskZ);
    }

    private static void endObelisk(WorldServer w, Data d, boolean victory) {
        if (!victory) {
            killTracked(w, d.obeliskMobs);
        }
        d.obeliskMobs.clear();
        clearTemp(w, d.obeliskBlocks);
        d.obeliskActive = false;
        d.obeliskWave = 0;
        d.markDirty();
        clearBar();

        BlockPos pos = new BlockPos(d.obeliskX, d.obeliskY, d.obeliskZ);
        if (victory) {
            List<ItemStack> loot = new ArrayList<ItemStack>();
            loot.add(new ItemStack(ModItems.MYTHIC_CORE, 1));
            loot.add(new ItemStack(ModItems.RELIC_SHARD, 6));
            loot.add(Shop.stack("relic:" + Relics.shopDef(w.rand).id + ":" + (3 + w.rand.nextInt(2))));
            loot.add(w.rand.nextBoolean() && SpellArts.ART.length > 0
                    ? SpellArts.scroll(w.rand.nextInt(SpellArts.ART.length))
                    : Martial.manual(1 + w.rand.nextInt(Math.max(1, Martial.ID.length - 1))));
            spawnVaultChest(w, pos, loot);

            Fx.at(w, Fx.ULTIMATE, Fx.ICE, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 4.5);
            for (EntityPlayer p : w.playerEntities) {
                if (p.getDistanceSq(pos) < 100.0 * 100.0) {
                    Coins.add(p, 200);
                    Quests.recordAction(p, "obelisk_trial", 1);
                    p.sendMessage(new TextComponentString("\u00a76\u00a7l\u25c6 OBELISK TRIAL CONQUERED! \u00a7e+200 Soul Coins \u00a77& Obelisk Reliquary Chest unlocked!"));
                    if (p instanceof EntityPlayerMP) {
                        sendTitle((EntityPlayerMP) p, "\u00a7b\u25c6 TRIAL CONQUERED", "\u00a7eObelisk Reliquary Chest Unlocked!");
                    }
                    Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("wayshrine_bless"), 1.0f, 1.05f);
                }
            }
        } else {
            for (EntityPlayer p : w.playerEntities) {
                if (p.getDistanceSq(pos) < 140.0 * 140.0) {
                    p.sendMessage(new TextComponentString("\u00a77The Arcane Obelisk sinks silently back into the earth..."));
                }
            }
        }
    }

    // ------------------------------------------------------------------ Interactive Right-Click Hooks (Meteor Core & Obelisk)

    @SubscribeEvent
    public static void onRightClickEventCore(PlayerInteractEvent.RightClickBlock e) {
        if (e.getWorld().isRemote || e.getHand() != EnumHand.MAIN_HAND || !(e.getEntityPlayer() instanceof EntityPlayerMP)) {
            return;
        }
        if (e.getWorld().provider.getDimension() != 0) {
            return;
        }
        WorldServer w = (WorldServer) e.getWorld();
        EntityPlayerMP p = (EntityPlayerMP) e.getEntityPlayer();
        BlockPos clicked = e.getPos();
        Data d = data(w);

        // Meteor Starfall Core interaction
        if (d.meteorActive && Math.abs(clicked.getX() - d.meteorX) <= 1 && Math.abs(clicked.getZ() - d.meteorZ) <= 1
                && clicked.getY() >= d.meteorY && clicked.getY() <= d.meteorY + 2) {
            e.setCanceled(true);
            int alive = countAlive(w, d.meteorMobs);
            if (alive > 0 && !d.meteorUnsealed) {
                p.sendStatusMessage(new TextComponentString("\u00a7cDefeat the remaining " + alive + " Starfall Guardians first!"), true);
            } else {
                endMeteor(w, d, true, p);
            }
            return;
        }

        // Arcane Obelisk Trial start interaction
        if (d.obeliskActive && clicked.getX() == d.obeliskX && clicked.getZ() == d.obeliskZ
                && clicked.getY() >= d.obeliskY && clicked.getY() <= d.obeliskY + 4) {
            e.setCanceled(true);
            if (d.obeliskWave == 0) {
                spawnObeliskWave(w, d, 1);
            } else {
                p.sendStatusMessage(new TextComponentString("\u00a7bWave " + d.obeliskWave + "/3 is underway \u2014 defeat all trial foes!"), true);
            }
        }
    }

    // ------------------------------------------------------------------ shared helpers

    private static Entity byUuid(WorldServer w, String uuidStr) {
        if (uuidStr == null || uuidStr.isEmpty()) return null;
        try {
            return w.getEntityFromUuid(UUID.fromString(uuidStr));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static int countAlive(WorldServer w, List<String> uuids) {
        int n = 0;
        for (String id : uuids) {
            Entity e = byUuid(w, id);
            if (e != null && e.isEntityAlive()) n++;
        }
        return n;
    }

    private static void killTracked(WorldServer w, List<String> uuids) {
        for (String id : uuids) {
            Entity e = byUuid(w, id);
            if (e != null && e.isEntityAlive()) e.setDead();
        }
    }

    private static String fmtTime(long ticks) {
        int sec = (int) (Math.max(0L, ticks) / 20L);
        return String.format("%d:%02d", sec / 60, sec % 60);
    }

    private static void spawnVaultChest(WorldServer w, BlockPos center, List<ItemStack> loot) {
        BlockPos p = surfaceAt(w, center.getX(), center.getZ());
        if (p == null) p = center;
        w.setBlockState(p.down(), Blocks.OBSIDIAN.getDefaultState(), 2);
        for (int[] off : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
            BlockPos cp = p.add(off[0], 0, off[1]);
            if (isReplaceableForTemp(w, cp)) {
                w.setBlockState(cp, Blocks.PURPUR_BLOCK.getDefaultState(), 2);
                if (isReplaceableForTemp(w, cp.up())) {
                    w.setBlockState(cp.up(), Blocks.END_ROD.getDefaultState(), 2);
                }
            }
        }
        w.setBlockState(p, Blocks.CHEST.getDefaultState().withProperty(BlockChest.FACING, EnumFacing.SOUTH), 2);
        TileEntity te = w.getTileEntity(p);
        if (te instanceof TileEntityChest) {
            TileEntityChest ch = (TileEntityChest) te;
            ch.clear();
            Random r = w.rand;
            for (ItemStack s : loot) {
                if (s == null || s.isEmpty()) continue;
                for (int tries = 0; tries < 12; ++tries) {
                    int slot = r.nextInt(ch.getSizeInventory());
                    if (ch.getStackInSlot(slot).isEmpty()) {
                        ch.setInventorySlotContents(slot, s);
                        break;
                    }
                }
            }
        }
    }

    private static boolean isReplaceableForTemp(World w, BlockPos p) {
        IBlockState s = w.getBlockState(p);
        Material m = s.getMaterial();
        return w.isAirBlock(p) || m.isReplaceable() || m == Material.PLANTS || m == Material.VINE || m == Material.LEAVES;
    }

    private static void placeTemp(World w, BlockPos p, IBlockState s, List<BlockPos> placed) {
        if (isReplaceableForTemp(w, p)) {
            w.setBlockState(p, s, 2);
            placed.add(p.toImmutable());
        }
    }

    private static void clearTemp(World w, List<BlockPos> placed) {
        for (int i = placed.size() - 1; i >= 0; --i) {
            BlockPos p = placed.get(i);
            if (w.isBlockLoaded(p) && !w.isAirBlock(p)) {
                w.setBlockState(p, Blocks.AIR.getDefaultState(), 2);
            }
        }
        placed.clear();
    }

    private static BlockPos findOpenSurface(World w, BlockPos origin, int minR, int maxR, Random r) {
        for (int tries = 0; tries < 28; ++tries) {
            double ang = r.nextDouble() * Math.PI * 2.0;
            double dist = minR + r.nextDouble() * Math.max(1, maxR - minR);
            BlockPos p = surfaceAt(w, origin.getX() + (int) Math.round(Math.cos(ang) * dist),
                    origin.getZ() + (int) Math.round(Math.sin(ang) * dist));
            if (p != null) return p;
        }
        return null;
    }

    private static BlockPos surfaceAt(World w, int x, int z) {
        BlockPos p = w.getHeight(new BlockPos(x, 0, z));
        for (int i = 0; i < 20 && p.getY() > 2; ++i) {
            Material m = w.getBlockState(p.down()).getMaterial();
            if (m.isLiquid() || m == Material.ICE) return null;
            if (m == Material.GRASS || m == Material.GROUND || m == Material.SAND || m == Material.ROCK || m == Material.CLAY) {
                return (w.isAirBlock(p) && w.isAirBlock(p.up())) ? p : null;
            }
            p = p.down();
        }
        return null;
    }

    private static void sendTitle(EntityPlayerMP p, String title, String sub) {
        if (p.connection == null) return;
        p.connection.sendPacket(new SPacketTitle(10, 50, 15));
        p.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.SUBTITLE, new TextComponentString(sub)));
        p.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.TITLE, new TextComponentString(title)));
    }

    // ------------------------------------------------------------------ /uaevent admin command

    public static class Command extends CommandBase {
        @Override
        public String getName() {
            return "uaevent";
        }

        @Override
        public String getUsage(ICommandSender s) {
            return "/uaevent rift | merchant | meteor | eclipse | obelisk | status | stop";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 2;
        }

        @Override
        public void execute(MinecraftServer srv, ICommandSender s, String[] a) throws CommandException {
            if (a.length == 0) throw new WrongUsageException(this.getUsage(s));
            WorldServer w = srv.getWorld(0);
            Data d = data(w);
            String sub = a[0].toLowerCase();
            if ("status".equals(sub)) {
                long now = w.getTotalWorldTime();
                if (!d.anyActive()) {
                    s.sendMessage(new TextComponentString("\u00a77No Overworld World Event is currently active."));
                    return;
                }
                if (d.riftActive) {
                    int alive = (d.spireAlive[0] ? 1 : 0) + (d.spireAlive[1] ? 1 : 0) + (d.spireAlive[2] ? 1 : 0);
                    s.sendMessage(new TextComponentString("\u00a7dRift Storm at (" + d.riftCx + ", " + d.riftCz + "): " + alive + "/3 Spires, " + fmtTime(d.riftEndTick - now)));
                }
                if (d.merchantActive) {
                    s.sendMessage(new TextComponentString("\u00a76Traveling Merchant at (" + d.merchantX + ", " + d.merchantZ + "): " + fmtTime(d.merchantEndTick - now)));
                }
                if (d.meteorActive) {
                    s.sendMessage(new TextComponentString("\u00a7eMeteor Fall at (" + d.meteorX + ", " + d.meteorZ + "): " + (d.meteorUnsealed ? "Core Unsealed" : countAlive(w, d.meteorMobs) + " Guardians") + ", " + fmtTime(d.meteorEndTick - now)));
                }
                if (d.eclipseActive) {
                    s.sendMessage(new TextComponentString("\u00a7cAbyssal Eclipse (" + d.eclipseBossName + ") at (" + d.eclipseX + ", " + d.eclipseZ + "): " + fmtTime(d.eclipseEndTick - now)));
                }
                if (d.obeliskActive) {
                    s.sendMessage(new TextComponentString("\u00a7bArcane Obelisk at (" + d.obeliskX + ", " + d.obeliskZ + "): Wave " + d.obeliskWave + "/3, " + fmtTime(d.obeliskEndTick - now)));
                }
                return;
            }
            if ("stop".equals(sub)) {
                stopAll(w, d);
                s.sendMessage(new TextComponentString("\u00a76Stopped and cleaned up all active Overworld World Events."));
                return;
            }
            EntityPlayerMP p = getCommandSenderAsPlayer(s);
            if (p.world.provider.getDimension() != 0) {
                throw new CommandException("Overworld World Events only occur in the Overworld.");
            }
            boolean ok;
            switch (sub) {
                case "rift": ok = startRiftStorm(w, p); break;
                case "merchant": ok = startMerchant(w, p); break;
                case "meteor": ok = startMeteorFall(w, p); break;
                case "eclipse": ok = startEclipse(w, p); break;
                case "obelisk": ok = startObelisk(w, p); break;
                default: throw new WrongUsageException(this.getUsage(s));
            }
            if (!ok) {
                throw new CommandException("Could not find suitable open terrain nearby for this World Event.");
            }
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
            return args.length == 1
                    ? getListOfStringsMatchingLastWord(args, Arrays.asList("rift", "merchant", "meteor", "eclipse", "obelisk", "status", "stop"))
                    : Collections.emptyList();
        }
    }
}
