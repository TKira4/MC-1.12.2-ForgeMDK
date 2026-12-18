package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Overworld Exploration Structures (v0.25.0):
 * 0 = Ancient Wayshrine: interactive quartz & sea-lantern sanctuary that fully restores HP/Mana/Focus
 *     and grants a 10-minute Wayshrine Blessing (+50 Soul Coins on first discovery).
 * 1 = Sunken Arcane Ruin: half-buried surface ruins with descending stone stairs into a subterranean
 *     vault guarded by a live arcane floor trap and a treasure chest.
 * 2 = Astral Monolith: 12-block floating obsidian/purpur monolith with floating corner rune shards;
 *     right-clicking its core awakens an Astral Warden trial that unseals a Mythic Reliquary Chest.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class WorldStructures implements IWorldGenerator {
    public static final int WAYSHRINE = 0;
    public static final int SUNKEN_RUIN = 1;
    public static final int MONOLITH = 2;
    public static final String[] NAMES = {"Ancient Wayshrine", "Sunken Arcane Ruin", "Astral Monolith"};
    private static final String[] BLESS_NAMES = {"Windstrider Grace", "Bastion Aegis", "Arcane Flow", "Sunforged Might"};
    private static final String DATA_KEY = "ua_structures";

    public static final class Site {
        public int type, x, y, z, variant;
        public boolean conquered;
        public boolean trialActive;
        public String guardianUuid = "";
        public long trapCdTick;
        public final Set<String> discoveredBy = new HashSet<String>();
        public final Map<String, Long> blessDay = new HashMap<String, Long>();

        public BlockPos pos() {
            return new BlockPos(this.x, this.y, this.z);
        }

        NBTTagCompound write() {
            NBTTagCompound n = new NBTTagCompound();
            n.setInteger("t", this.type);
            n.setInteger("x", this.x);
            n.setInteger("y", this.y);
            n.setInteger("z", this.z);
            n.setInteger("v", this.variant);
            n.setBoolean("c", this.conquered);
            n.setBoolean("ta", this.trialActive);
            n.setString("gu", this.guardianUuid == null ? "" : this.guardianUuid);
            NBTTagList dl = new NBTTagList();
            for (String u : this.discoveredBy) {
                dl.appendTag(new NBTTagString(u));
            }
            n.setTag("d", dl);
            NBTTagCompound bd = new NBTTagCompound();
            for (Map.Entry<String, Long> e : this.blessDay.entrySet()) {
                bd.setLong(e.getKey(), e.getValue());
            }
            n.setTag("bd", bd);
            return n;
        }

        static Site read(NBTTagCompound n) {
            Site s = new Site();
            s.type = Math.max(0, Math.min(2, n.getInteger("t")));
            s.x = n.getInteger("x");
            s.y = n.getInteger("y");
            s.z = n.getInteger("z");
            s.variant = n.getInteger("v");
            s.conquered = n.getBoolean("c");
            s.trialActive = n.getBoolean("ta");
            s.guardianUuid = n.getString("gu");
            NBTTagList dl = n.getTagList("d", Constants.NBT.TAG_STRING);
            for (int i = 0; i < dl.tagCount(); ++i) {
                s.discoveredBy.add(dl.getStringTagAt(i));
            }
            NBTTagCompound bd = n.getCompoundTag("bd");
            for (String k : bd.getKeySet()) {
                s.blessDay.put(k, bd.getLong(k));
            }
            return s;
        }
    }

    public static class Data extends WorldSavedData {
        public final List<Site> sites = new ArrayList<Site>();

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            this.sites.clear();
            NBTTagList l = n.getTagList("sites", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < l.tagCount(); ++i) {
                this.sites.add(Site.read(l.getCompoundTagAt(i)));
            }
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound n) {
            NBTTagList l = new NBTTagList();
            for (Site s : this.sites) {
                l.appendTag(s.write());
            }
            n.setTag("sites", l);
            return n;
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

    // ------------------------------------------------------------------ world generation

    @Override
    public void generate(Random r, int cx, int cz, World w, IChunkGenerator gen, IChunkProvider prov) {
        if (w.isRemote || w.provider.getDimension() != 0 || !w.getWorldInfo().isMapFeaturesEnabled()) {
            return;
        }
        if (r.nextFloat() >= 0.011f) {
            return;
        }
        int x = cx * 16 + 16, z = cz * 16 + 16;
        BlockPos spawn = w.getSpawnPoint();
        if (sq(x - spawn.getX()) + sq(z - spawn.getZ()) < 140.0 * 140.0) {
            return;
        }
        Data d = data(w);
        for (Site s : d.sites) {
            if (sq(s.x - x) + sq(s.z - z) < 160.0 * 160.0) {
                return;
            }
        }
        for (BanditCamps.Camp c : BanditCamps.data(w).camps) {
            if (sq(c.x - x) + sq(c.z - z) < 96.0 * 96.0) {
                return;
            }
        }
        for (FactionLairs.Lair l : FactionLairs.data(w).lairs) {
            if (sq(l.x - x) + sq(l.z - z) < 96.0 * 96.0) {
                return;
            }
        }
        for (Clans.Clan c : Clans.data(w).clans.values()) {
            if (c.hasBase && c.dim == 0 && Math.abs(c.x - x) < c.radius() + 64 && Math.abs(c.z - z) < c.radius() + 64) {
                return;
            }
        }
        BlockPos at = BanditCamps.site(w, x, z);
        if (at == null || at.getY() < 16) {
            return;
        }
        int type = r.nextInt(3);
        create(w, at, type, r);
    }

    private static double sq(double v) {
        return v * v;
    }

    public static Site create(World w, BlockPos at, int type, Random r) {
        Site s = new Site();
        s.type = Math.max(0, Math.min(2, type));
        s.x = at.getX();
        s.y = at.getY();
        s.z = at.getZ();
        s.variant = r.nextInt(4);
        Data d = data(w);
        d.sites.add(s);
        d.markDirty();
        build(w, s, r);
        return s;
    }

    private static void set(World w, BlockPos p, IBlockState s) {
        w.setBlockState(p, s, 2);
    }

    private static void levelDisc(World w, BlockPos o, int rad, int clearH) {
        int r2 = rad * rad + 2;
        for (int dx = -rad; dx <= rad; ++dx) {
            for (int dz = -rad; dz <= rad; ++dz) {
                if (dx * dx + dz * dz > r2) {
                    continue;
                }
                BlockPos col = o.add(dx, 0, dz);
                for (int dy = 0; dy <= clearH; ++dy) {
                    if (!w.isAirBlock(col.up(dy))) {
                        set(w, col.up(dy), Blocks.AIR.getDefaultState());
                    }
                }
                for (int dy = 1; dy <= 4; ++dy) {
                    Material m = w.getBlockState(col.down(dy)).getMaterial();
                    if (m == Material.AIR || m.isReplaceable() || m == Material.PLANTS || m == Material.LEAVES || m == Material.WOOD) {
                        set(w, col.down(dy), dy >= 3 ? Blocks.COBBLESTONE.getDefaultState() : Blocks.DIRT.getDefaultState());
                    } else if (dy > 1) {
                        break;
                    }
                }
            }
        }
    }

    private static void build(World w, Site s, Random r) {
        BlockPos o = s.pos();
        if (s.type == WAYSHRINE) {
            buildWayshrine(w, o);
        } else if (s.type == SUNKEN_RUIN) {
            buildSunkenRuin(w, o, r);
        } else {
            buildAstralMonolith(w, o);
        }
    }

    /** 0: Ancient Wayshrine — sculpted quartz & stonebrick open sanctuary pavilion with glowing crystal core. */
    private static void buildWayshrine(World w, BlockPos o) {
        levelDisc(w, o, 6, 9);
        IBlockState quartz = Blocks.QUARTZ_BLOCK.getDefaultState();
        IBlockState qPillar = Blocks.QUARTZ_BLOCK.getStateFromMeta(2);
        IBlockState qChisel = Blocks.QUARTZ_BLOCK.getStateFromMeta(1);
        IBlockState sb = Blocks.STONEBRICK.getDefaultState();
        IBlockState sbMoss = Blocks.STONEBRICK.getStateFromMeta(1);
        IBlockState slab = Blocks.STONE_SLAB.getStateFromMeta(7); // quartz slab

        // Stepped circular sanctuary floor
        for (int dx = -5; dx <= 5; ++dx) {
            for (int dz = -5; dz <= 5; ++dz) {
                int dd = dx * dx + dz * dz;
                if (dd > 26) continue;
                set(w, o.add(dx, -1, dz), dd <= 9 ? quartz : (dd <= 18 ? sb : sbMoss));
                if (dd >= 19 && dd <= 26 && Math.abs(dx) > 1 && Math.abs(dz) > 1) {
                    set(w, o.add(dx, 0, dz), slab);
                }
            }
        }
        // 4 corner quartz pillars with gold capitals & vaulted skylight canopy
        for (int sx : new int[]{-3, 3}) {
            for (int sz : new int[]{-3, 3}) {
                set(w, o.add(sx, 0, sz), qChisel);
                set(w, o.add(sx, 1, sz), qPillar);
                set(w, o.add(sx, 2, sz), qPillar);
                set(w, o.add(sx, 3, sz), qPillar);
                set(w, o.add(sx, 4, sz), Blocks.GOLD_BLOCK.getDefaultState());
                set(w, o.add(sx, 5, sz), Blocks.QUARTZ_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, sx > 0 ? EnumFacing.WEST : EnumFacing.EAST));
            }
        }
        // Open star skylight roof beams at y = 5
        for (int i = -2; i <= 2; ++i) {
            set(w, o.add(i, 5, -3), i == 0 ? Blocks.SEA_LANTERN.getDefaultState() : quartz);
            set(w, o.add(i, 5, 3), i == 0 ? Blocks.SEA_LANTERN.getDefaultState() : quartz);
            set(w, o.add(-3, 5, i), i == 0 ? Blocks.SEA_LANTERN.getDefaultState() : quartz);
            set(w, o.add(3, 5, i), i == 0 ? Blocks.SEA_LANTERN.getDefaultState() : quartz);
        }
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                    set(w, o.add(dx, 6, dz), slab);
                }
            }
        }
        // Central Interactive Wayshrine Crystal Pedestal
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            set(w, o.offset(f), Blocks.QUARTZ_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, f.getOpposite()));
        }
        set(w, o, Blocks.GOLD_BLOCK.getDefaultState());
        set(w, o.up(1), Blocks.SEA_LANTERN.getDefaultState());
        set(w, o.up(2), Blocks.END_ROD.getDefaultState());
    }

    /** 1: Sunken Arcane Ruin — half-buried surface arches leading down stairs into a trapped subterranean vault. */
    private static void buildSunkenRuin(World w, BlockPos o, Random r) {
        levelDisc(w, o, 6, 7);
        IBlockState sb = Blocks.STONEBRICK.getDefaultState();
        IBlockState sbMoss = Blocks.STONEBRICK.getStateFromMeta(1);
        IBlockState sbCracked = Blocks.STONEBRICK.getStateFromMeta(2);
        IBlockState sbChisel = Blocks.STONEBRICK.getStateFromMeta(3);
        IBlockState air = Blocks.AIR.getDefaultState();

        // 1. Subterranean 9x9 Vault Chamber (y = -6..-2)
        for (int dx = -4; dx <= 4; ++dx) {
            for (int dz = -4; dz <= 4; ++dz) {
                boolean wall = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                set(w, o.add(dx, -6, dz), r.nextInt(4) == 0 ? sbCracked : (r.nextInt(3) == 0 ? sbMoss : sb));
                set(w, o.add(dx, -1, dz), r.nextInt(3) == 0 ? sbMoss : sb);
                for (int dy = -5; dy <= -2; ++dy) {
                    if (wall) {
                        set(w, o.add(dx, dy, dz), r.nextInt(4) == 0 ? sbMoss : (r.nextInt(5) == 0 ? sbCracked : sb));
                    } else {
                        set(w, o.add(dx, dy, dz), air);
                    }
                }
            }
        }
        // Corner pillars & glowing arcane floor inlay inside vault
        for (int sx : new int[]{-3, 3}) {
            for (int sz : new int[]{-3, 3}) {
                for (int dy = -5; dy <= -2; ++dy) {
                    set(w, o.add(sx, dy, sz), sbChisel);
                }
            }
        }
        set(w, o.add(-2, -3, -3), Blocks.TORCH.getDefaultState().withProperty(BlockTorch.FACING, EnumFacing.EAST));
        set(w, o.add(2, -3, -3), Blocks.TORCH.getDefaultState().withProperty(BlockTorch.FACING, EnumFacing.WEST));
        set(w, o.add(0, -7, 0), Blocks.GLOWSTONE.getDefaultState());
        set(w, o.add(0, -6, 0), Blocks.STAINED_GLASS.getStateFromMeta(EnumDyeColor.PURPLE.getMetadata()));
        // Live Arcane Floor Trap pressure plate at (0, -5, 0)
        set(w, o.add(0, -5, 0), Blocks.STONE_PRESSURE_PLATE.getDefaultState());
        // Subterranean Vault Chest at (0, -5, -3)
        BlockPos chestPos = o.add(0, -5, -3);
        set(w, chestPos.down(), sbChisel);
        set(w, chestPos, Blocks.CHEST.getDefaultState().withProperty(BlockChest.FACING, EnumFacing.SOUTH));
        fillRuinChest(w, chestPos, r);

        // 2. Sculpted Descending Stairway from surface (z = 6, y = -1) down into vault floor (z = 2, y = -5)
        for (int step = 0; step < 5; ++step) {
            int sz = 6 - step;
            int sy = -1 - step;
            int headTop = step <= 2 ? 2 : -2;
            for (int dx = -1; dx <= 1; ++dx) {
                for (int cy = sy + 1; cy <= headTop; ++cy) {
                    set(w, o.add(dx, cy, sz), air);
                }
                set(w, o.add(dx, sy, sz), Blocks.STONE_BRICK_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.SOUTH));
                set(w, o.add(dx, sy - 1, sz), sb);
            }
            // Staircase flanking stone walls above ground / through south vault wall
            if (step <= 2) {
                for (int wy = sy; wy <= 0; ++wy) {
                    set(w, o.add(-2, wy, sz), sbMoss);
                    set(w, o.add(2, wy, sz), sbMoss);
                }
            }
        }

        // 3. Weathered Surface Ruin Archways & Broken Pillars framing the stairwell
        for (int sx : new int[]{-3, 3}) {
            for (int sz : new int[]{-3, 2, 5}) {
                int h = 2 + r.nextInt(3);
                for (int dy = 0; dy < h; ++dy) {
                    set(w, o.add(sx, dy, sz), r.nextInt(2) == 0 ? sbMoss : sbCracked);
                }
            }
        }
        // Broken gothic arch over the descending entrance at z = 5
        set(w, o.add(-2, 0, 5), sbChisel);
        set(w, o.add(-2, 1, 5), sbMoss);
        set(w, o.add(-2, 2, 5), sb);
        set(w, o.add(-2, 3, 5), sbChisel);
        set(w, o.add(2, 0, 5), sbChisel);
        set(w, o.add(2, 1, 5), sbCracked);
        set(w, o.add(2, 2, 5), sb);
        set(w, o.add(2, 3, 5), sbChisel);
        set(w, o.add(-1, 3, 5), Blocks.STONE_BRICK_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.EAST));
        set(w, o.add(1, 3, 5), Blocks.STONE_BRICK_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.WEST));
        set(w, o.add(0, 4, 5), Blocks.SEA_LANTERN.getDefaultState());
    }

    private static void fillRuinChest(World w, BlockPos p, Random r) {
        TileEntity te = w.getTileEntity(p);
        if (!(te instanceof TileEntityChest)) {
            return;
        }
        TileEntityChest ch = (TileEntityChest) te;
        ch.clear();
        List<ItemStack> items = new ArrayList<ItemStack>();
        items.add(new ItemStack(ModItems.RELIC_SHARD, 3 + r.nextInt(3)));
        items.add(new ItemStack(ModItems.SOUL_COIN, 40 + r.nextInt(35)));
        items.add(Shop.stack("relic:" + Relics.shopDef(r).id + ":" + (2 + r.nextInt(2))));
        if (r.nextFloat() < 0.45f) {
            items.add(GateBlocks.Key.of(1 + r.nextInt(3)));
        }
        items.addAll(Loot.roll("rogue_mage", r));
        items.addAll(Loot.roll("bandit_camp_chest", r));
        for (ItemStack s : items) {
            if (s == null || s.isEmpty()) continue;
            for (int tries = 0; tries < 10; ++tries) {
                int slot = r.nextInt(ch.getSizeInventory());
                if (ch.getStackInSlot(slot).isEmpty()) {
                    ch.setInventorySlotContents(slot, s);
                    break;
                }
            }
        }
    }

    /** 2: Astral Monolith — towering 12-block floating obsidian/purpur obelisk & 4 hovering corner shards. */
    private static void buildAstralMonolith(World w, BlockPos o) {
        levelDisc(w, o, 6, 13);
        IBlockState obs = Blocks.OBSIDIAN.getDefaultState();
        IBlockState purpur = Blocks.PURPUR_BLOCK.getDefaultState();
        IBlockState pPillar = Blocks.PURPUR_PILLAR.getDefaultState();
        IBlockState pGlass = Blocks.STAINED_GLASS.getStateFromMeta(EnumDyeColor.PURPLE.getMetadata());

        // Circular inlaid astral plaza
        for (int dx = -5; dx <= 5; ++dx) {
            for (int dz = -5; dz <= 5; ++dz) {
                int dd = dx * dx + dz * dz;
                if (dd > 26) continue;
                boolean ring = dd >= 16 && dd <= 21;
                if (ring && (dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz))) {
                    set(w, o.add(dx, -2, dz), Blocks.GLOWSTONE.getDefaultState());
                    set(w, o.add(dx, -1, dz), pGlass);
                } else {
                    set(w, o.add(dx, -1, dz), dd <= 5 ? obs : (dd <= 16 ? purpur : Blocks.STONEBRICK.getDefaultState()));
                }
            }
        }
        // Central stepped plinth + glowing interactive core (y=2) + split floating monolith crown
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            set(w, o.offset(f), obs);
            set(w, o.offset(f).up(1), Blocks.PURPUR_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, f.getOpposite()));
        }
        set(w, o, obs);
        set(w, o.up(1), pPillar);
        set(w, o.up(2), Blocks.SEA_LANTERN.getDefaultState()); // interactive core
        set(w, o.up(3), pPillar);
        set(w, o.up(4), obs);
        set(w, o.up(5), obs);
        // Floating rift split at y = 6..7
        set(w, o.up(6), Blocks.END_ROD.getDefaultState());
        set(w, o.up(7), pGlass);
        // Hovering upper monolith spire (y = 8..11)
        set(w, o.up(8), obs);
        set(w, o.up(9), pPillar);
        set(w, o.up(10), obs);
        set(w, o.up(11), Blocks.END_ROD.getDefaultState());

        // 4 Hovering Corner Rune Shards
        for (int sx : new int[]{-4, 4}) {
            for (int sz : new int[]{-4, 4}) {
                set(w, o.add(sx, 3, sz), obs);
                set(w, o.add(sx, 4, sz), pGlass);
                set(w, o.add(sx, 5, sz), Blocks.END_ROD.getDefaultState());
            }
        }
    }

    // ------------------------------------------------------------------ Interactions & Ticks

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        if (e.getWorld().isRemote || e.getHand() != EnumHand.MAIN_HAND || !(e.getEntityPlayer() instanceof EntityPlayerMP)) {
            return;
        }
        if (e.getWorld().provider.getDimension() != 0) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) e.getEntityPlayer();
        WorldServer w = (WorldServer) e.getWorld();
        BlockPos clicked = e.getPos();
        Data d = data(w);
        for (Site s : d.sites) {
            if (Math.abs(clicked.getX() - s.x) > 3 || Math.abs(clicked.getZ() - s.z) > 3) {
                continue;
            }
            if (s.type == WAYSHRINE && clicked.getX() == s.x && clicked.getZ() == s.z
                    && clicked.getY() >= s.y && clicked.getY() <= s.y + 2) {
                activateWayshrine(w, d, s, p);
                e.setCanceled(true);
                return;
            }
            if (s.type == MONOLITH && clicked.getX() == s.x && clicked.getZ() == s.z
                    && clicked.getY() >= s.y && clicked.getY() <= s.y + 3) {
                activateMonolith(w, d, s, p);
                e.setCanceled(true);
                return;
            }
            if (s.type == SUNKEN_RUIN && clicked.getY() <= s.y - 2) {
                markRuinDiscovered(w, d, s, p);
            }
        }
    }

    private static void activateWayshrine(WorldServer w, Data d, Site s, EntityPlayerMP p) {
        String uid = p.getUniqueID().toString();
        long day = w.getWorldTime() / 24000L;
        boolean firstTime = s.discoveredBy.add(uid);
        Long lastDay = s.blessDay.get(uid);
        if (!firstTime && lastDay != null && lastDay.longValue() >= day) {
            p.sendStatusMessage(new TextComponentString("\u00a7bThis Wayshrine has already blessed you today. Return at dawn."), true);
            return;
        }
        s.blessDay.put(uid, day);
        d.markDirty();

        // Full restoration + 10-minute Overworld Wayshrine Blessing
        p.setHealth(p.getMaxHealth());
        Power.setMana(p, Power.maxMana(p));
        Power.setFocus(p, Power.maxFocus(p));
        p.getFoodStats().addStats(8, 0.8f);
        Power.sync(p, true);

        int dur = 12000; // 10 minutes
        switch (s.variant & 3) {
            case 0:
                p.addPotionEffect(new PotionEffect(MobEffects.SPEED, dur, 1, false, false));
                p.addPotionEffect(new PotionEffect(MobEffects.JUMP_BOOST, dur, 1, false, false));
                break;
            case 1:
                p.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, dur, 0, false, false));
                p.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 1200, 1, false, false));
                p.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, dur, 1, false, false));
                break;
            case 2:
                p.addPotionEffect(new PotionEffect(MobEffects.HASTE, dur, 1, false, false));
                p.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, dur, 0, false, false));
                p.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, dur, 0, false, false));
                break;
            default:
                p.addPotionEffect(new PotionEffect(MobEffects.FIRE_RESISTANCE, dur, 0, false, false));
                p.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, dur, 0, false, false));
                p.addPotionEffect(new PotionEffect(MobEffects.SATURATION, 400, 0, false, false));
                break;
        }
        Fx.at(w, Fx.TIERUP, Fx.HOLY, s.x + 0.5, s.y + 1.5, s.z + 0.5, 2.6);
        Fx.at(w, Fx.M_DOME, Fx.HOLY, s.x + 0.5, s.y + 0.5, s.z + 0.5, 4.5);
        Fx.sound(w, s.x + 0.5, s.y + 1.5, s.z + 0.5, ModSounds.id("wayshrine_bless"), 1.0f, 1.0f);

        String bName = BLESS_NAMES[s.variant & 3];
        if (firstTime) {
            Coins.add(p, 50);
            Quests.recordAction(p, "wayshrine", 1);
            p.sendMessage(new TextComponentString("\u00a7b\u2726 Ancient Wayshrine Discovered! \u00a7fRestored & blessed with \u00a7e" + bName + " (10m) \u00a76+50 Soul Coins!"));
        } else {
            p.sendStatusMessage(new TextComponentString("\u00a7b\u2726 Wayshrine restores you & grants " + bName + " (10m)."), true);
        }
    }

    static void activateMonolith(WorldServer w, Data d, Site s, EntityPlayerMP p) {
        if (s.conquered) {
            p.sendStatusMessage(new TextComponentString("\u00a77This Astral Monolith has already been conquered."), true);
            return;
        }
        if (s.trialActive) {
            p.sendStatusMessage(new TextComponentString("\u00a7dDefeat the Astral Warden to unseal the Monolith!"), true);
            return;
        }
        s.trialActive = true;
        w.addWeatherEffect(new EntityLightningBolt(w, s.x + 0.5, s.y + 6.0, s.z + 0.5, true));
        Fx.at(w, Fx.PILLAR, Fx.ARCANE, s.x + 0.5, s.y + 1.0, s.z + 0.5, 3.0);
        Fx.sound(w, s.x + 0.5, s.y + 2.0, s.z + 0.5, ModSounds.id("obelisk_chime"), 1.1f, 0.9f);

        // Spawn Astral Warden (Elite Arcanist) + 2 Wraiths
        EntityArcanist warden = new EntityArcanist(w);
        warden.setLocationAndAngles(s.x + 0.5, s.y + 0.5, s.z + 3.5, 0.0f, 0.0f);
        Affixes.apply(warden, Affixes.pick(w.rand, 2), 1.85, "Astral Warden");
        warden.enablePersistence();
        warden.setAttackTarget(p);
        w.spawnEntity(warden);
        s.guardianUuid = warden.getUniqueID().toString();
        d.markDirty();

        for (int i = 0; i < 2; ++i) {
            EntityWraith wr = new EntityWraith(w).scaled();
            wr.setLocationAndAngles(s.x + (i == 0 ? -3.0 : 3.0), s.y + 1.8, s.z + 2.5, 0.0f, 0.0f);
            wr.setAttackTarget(p);
            w.spawnEntity(wr);
        }
        p.sendMessage(new TextComponentString("\u00a75\u2726 The Astral Monolith awakens! \u00a7dSlay the \u00a7fAstral Warden \u00a7dto claim the Monolith Reliquary!"));
    }

    private static void markRuinDiscovered(WorldServer w, Data d, Site s, EntityPlayerMP p) {
        if (s.discoveredBy.add(p.getUniqueID().toString())) {
            d.markDirty();
            Quests.recordAction(p, "sunken_ruin", 1);
            Fx.sound(w, p.posX, p.posY, p.posZ, ModSounds.id("obelisk_chime"), 0.8f, 1.25f);
            p.sendMessage(new TextComponentString("\u00a76\u2726 Sunken Arcane Ruin Uncovered! \u00a77Watch for the floor pressure trap protecting the vault chest."));
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.world.isRemote || e.world.provider.getDimension() != 0) {
            return;
        }
        if (!(e.world instanceof WorldServer)) {
            return;
        }
        long now = e.world.getTotalWorldTime();
        if (now % 10L != 0L) {
            return;
        }
        WorldServer w = (WorldServer) e.world;
        Data d = data(w);
        if (d.sites.isEmpty()) {
            return;
        }
        for (Site s : d.sites) {
            if (!w.isBlockLoaded(s.pos())) {
                continue;
            }
            if (s.type == SUNKEN_RUIN) {
                tickSunkenRuin(w, d, s, now);
            } else if (s.type == MONOLITH && s.trialActive && !s.conquered && now % 20L == 0L) {
                tickMonolithTrial(w, d, s);
            }
        }
    }

    private static void tickSunkenRuin(WorldServer w, Data d, Site s, long now) {
        BlockPos trapPos = new BlockPos(s.x, s.y - 5, s.z);
        boolean plateIntact = w.getBlockState(trapPos).getBlock() == Blocks.STONE_PRESSURE_PLATE;
        for (EntityPlayer pl : w.playerEntities) {
            if (!(pl instanceof EntityPlayerMP) || pl.isSpectator()) continue;
            double dx = pl.posX - (s.x + 0.5);
            double dz = pl.posZ - (s.z + 0.5);
            if (dx * dx + dz * dz > 36.0) continue;
            if (pl.posY <= s.y - 2.0) {
                markRuinDiscovered(w, d, s, (EntityPlayerMP) pl);
            }
            // Live Floor Trap triggers if player steps onto the intact pressure plate
            if (plateIntact && now >= s.trapCdTick && !pl.capabilities.isCreativeMode
                    && Math.abs(pl.posX - (trapPos.getX() + 0.5)) < 1.05
                    && Math.abs(pl.posZ - (trapPos.getZ() + 0.5)) < 1.05
                    && Math.abs(pl.posY - trapPos.getY()) < 1.2) {
                s.trapCdTick = now + 60L;
                pl.attackEntityFrom(DamageSource.MAGIC, 4.5f);
                pl.addPotionEffect(new PotionEffect(MobEffects.POISON, 80, 0));
                Fx.at(w, Fx.PILLAR, Fx.POISON, trapPos.getX() + 0.5, trapPos.getY() + 0.2, trapPos.getZ() + 0.5, 1.5);
                Fx.sound(w, trapPos.getX() + 0.5, trapPos.getY() + 0.5, trapPos.getZ() + 0.5, ModSounds.id("magic_poison"), 0.9f, 1.1f);
                pl.sendStatusMessage(new TextComponentString("\u00a7c\u26a0 Ancient Venom Trap triggered!"), true);
            }
        }
    }

    private static void tickMonolithTrial(WorldServer w, Data d, Site s) {
        Entity guardian = null;
        if (s.guardianUuid != null && !s.guardianUuid.isEmpty()) {
            try {
                guardian = w.getEntityFromUuid(UUID.fromString(s.guardianUuid));
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (guardian != null && guardian.isEntityAlive()) {
            return;
        }
        // Guardian defeated -> Conquer Monolith & spawn Reliquary Chest!
        s.trialActive = false;
        s.conquered = true;
        s.guardianUuid = "";
        d.markDirty();

        BlockPos chestPos = s.pos().add(0, 0, 2);
        set(w, chestPos, Blocks.CHEST.getDefaultState().withProperty(BlockChest.FACING, EnumFacing.SOUTH));
        TileEntity te = w.getTileEntity(chestPos);
        if (te instanceof TileEntityChest) {
            TileEntityChest ch = (TileEntityChest) te;
            ch.clear();
            Random r = w.rand;
            List<ItemStack> loot = new ArrayList<ItemStack>();
            loot.add(new ItemStack(ModItems.MYTHIC_CORE, 1));
            loot.add(new ItemStack(ModItems.RELIC_SHARD, 4 + r.nextInt(3)));
            loot.add(r.nextBoolean() && SpellArts.ART.length > 0
                    ? SpellArts.scroll(r.nextInt(SpellArts.ART.length))
                    : Martial.manual(1 + r.nextInt(Math.max(1, Martial.ID.length - 1))));
            loot.add(Shop.stack("relic:" + Relics.shopDef(r).id + ":3"));
            for (ItemStack it : loot) {
                if (it == null || it.isEmpty()) continue;
                for (int t = 0; t < 10; ++t) {
                    int slot = r.nextInt(ch.getSizeInventory());
                    if (ch.getStackInSlot(slot).isEmpty()) {
                        ch.setInventorySlotContents(slot, it);
                        break;
                    }
                }
            }
        }
        Fx.at(w, Fx.ULTIMATE, Fx.ARCANE, s.x + 0.5, s.y + 2.5, s.z + 0.5, 4.0);
        Fx.sound(w, s.x + 0.5, s.y + 2.0, s.z + 0.5, ModSounds.id("wayshrine_bless"), 1.15f, 0.85f);
        for (EntityPlayer pl : w.playerEntities) {
            if (pl.getDistanceSq(s.x, s.y, s.z) < 64.0 * 64.0) {
                Coins.add(pl, 120);
                Quests.recordAction(pl, "monolith", 1);
                pl.sendMessage(new TextComponentString("\u00a76\u2726 Astral Monolith Conquered! \u00a7e+120 Soul Coins \u00a77& Monolith Reliquary Chest unsealed!"));
            }
        }
    }

    // ------------------------------------------------------------------ /uastruct command

    public static class Command extends CommandBase {
        @Override
        public String getName() {
            return "uastruct";
        }

        @Override
        public String getUsage(ICommandSender s) {
            return "/uastruct wayshrine | ruin | monolith | list";
        }

        @Override
        public int getRequiredPermissionLevel() {
            return 2;
        }

        @Override
        public void execute(MinecraftServer srv, ICommandSender s, String[] a) throws CommandException {
            if (a.length == 0) {
                throw new WrongUsageException(this.getUsage(s));
            }
            WorldServer w = srv.getWorld(0);
            Data d = data(w);
            String sub = a[0].toLowerCase();
            if ("list".equals(sub)) {
                s.sendMessage(new TextComponentString("\u00a76" + d.sites.size() + " Overworld exploration structures:"));
                for (int i = 0; i < d.sites.size(); ++i) {
                    Site st = d.sites.get(i);
                    s.sendMessage(new TextComponentString("\u00a77#" + i + " " + NAMES[st.type] + " at (" + st.x + ", " + st.y + ", " + st.z + ")"
                            + (st.conquered ? " \u00a7a[Conquered]" : "")));
                }
                return;
            }
            int type = "wayshrine".equals(sub) ? WAYSHRINE : ("ruin".equals(sub) ? SUNKEN_RUIN : ("monolith".equals(sub) ? MONOLITH : -1));
            if (type < 0) {
                throw new WrongUsageException(this.getUsage(s));
            }
            EntityPlayerMP p = getCommandSenderAsPlayer(s);
            if (p.world.provider.getDimension() != 0) {
                throw new CommandException("Exploration structures can only be built in the Overworld.");
            }
            BlockPos at = p.world.getHeight(p.getPosition().add(10, 0, 0));
            if (at.getY() < 16) {
                throw new CommandException("Not enough vertical space below to place this structure.");
            }
            create(p.world, at, type, p.world.rand);
            s.sendMessage(new TextComponentString("\u00a76Built \u00a7e" + NAMES[type] + " \u00a76at (" + at.getX() + ", " + at.getY() + ", " + at.getZ() + ")."));
        }

        @Override
        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
            return args.length == 1
                    ? getListOfStringsMatchingLastWord(args, Arrays.asList("wayshrine", "ruin", "monolith", "list"))
                    : Collections.emptyList();
        }
    }
}
