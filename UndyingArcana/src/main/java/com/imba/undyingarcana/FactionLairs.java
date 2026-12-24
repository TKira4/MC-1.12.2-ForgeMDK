package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockSkull;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Faction lairs: a small structure per faction with guards; the faction boss rises when a player comes close.
 * Killing it clears the lair for a week. The Boss Compass points to the nearest standing lair.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class FactionLairs implements IWorldGenerator {
    public static final int CULT = 0, LEGION = 1, MUTANT = 2, MAGE = 3;
    public static final String[] LAIR_NAME = {"Undying Sanctum", "Legion Fort", "Mutant Den", "Renegade Tower"};
    /** Boss kind per lair type, and its guards. */
    static final int[] BOSS = {EntityFaction.PRIEST, EntityFaction.BEARER, EntityFaction.BOAR, EntityFaction.MAGE};
    static final int[][] GUARDS = {{EntityFaction.CULTIST, EntityFaction.CULTIST, EntityFaction.PRIEST},
            {EntityFaction.LEGIONARY, EntityFaction.LEGIONARY, EntityFaction.BONE_ARCHER},
            {EntityFaction.BOAR, EntityFaction.SPIDER, EntityFaction.SPIDER},
            {EntityFaction.MAGE, EntityFaction.MAGE}};
    /** Martial style the faction teaches (M4), by EntityFaction faction id. */
    public static final int[] MANUAL = {Martial.ARCANE, Martial.STONE, Martial.TIGER, Martial.PALM, Martial.TIGER};
    public static final int RESPAWN_DAYS = 7;
    public static final double WAKE_RANGE = 24.0;

    public static final class Lair {
        public int type, x, y, z;
        public boolean cleared;
        public long clearedDay = -1L;
        public String boss = "";

        NBTTagCompound write() {
            NBTTagCompound n = new NBTTagCompound();
            n.setInteger("type", this.type);
            n.setInteger("x", this.x);
            n.setInteger("y", this.y);
            n.setInteger("z", this.z);
            n.setBoolean("cleared", this.cleared);
            n.setLong("clearedDay", this.clearedDay);
            n.setString("boss", this.boss);
            return n;
        }

        static Lair read(NBTTagCompound n) {
            Lair l = new Lair();
            l.type = Math.max(0, Math.min(3, n.getInteger("type")));
            l.x = n.getInteger("x");
            l.y = n.getInteger("y");
            l.z = n.getInteger("z");
            l.cleared = n.getBoolean("cleared");
            l.clearedDay = n.getLong("clearedDay");
            l.boss = n.getString("boss");
            return l;
        }

        public BlockPos pos() {
            return new BlockPos(this.x, this.y, this.z);
        }

        public BlockPos chest() {
            return new BlockPos(this.x, this.y, this.z - 3);
        }
    }

    public static class Data extends WorldSavedData {
        public final List<Lair> lairs = new ArrayList<>();

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            this.lairs.clear();
            NBTTagList l = n.getTagList("lairs", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < l.tagCount(); ++i) {
                this.lairs.add(Lair.read(l.getCompoundTagAt(i)));
            }
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound n) {
            NBTTagList l = new NBTTagList();
            for (Lair c : this.lairs) {
                l.appendTag(c.write());
            }
            n.setTag("lairs", l);
            return n;
        }
    }

    public static Data data(World w) {
        World ow = w.getMinecraftServer() != null ? w.getMinecraftServer().getWorld(0) : w;
        Data d = (Data) ow.getMapStorage().getOrLoadData(Data.class, "ua_lairs");
        if (d == null) {
            d = new Data("ua_lairs");
            ow.getMapStorage().setData("ua_lairs", d);
        }
        return d;
    }

    // ------------------------------------------------------------------ world generation

    @Override
    public void generate(Random r, int cx, int cz, World w, IChunkGenerator gen, IChunkProvider prov) {
        if (w.isRemote || w.provider.getDimension() != 0 || !Balance.get().factions || !w.getWorldInfo().isMapFeaturesEnabled()) {
            return;
        }
        if (r.nextFloat() >= Balance.get().lairChance) {
            return;
        }
        int x = cx * 16 + 16, z = cz * 16 + 16;
        BlockPos spawn = w.getSpawnPoint();
        if (Math.sqrt(sq(x - spawn.getX()) + sq(z - spawn.getZ())) < Balance.get().lairMinFromSpawn) {
            return;
        }
        int min = Balance.get().lairMinDistance;
        for (Lair l : data(w).lairs) {
            if (sq(l.x - x) + sq(l.z - z) < (double) min * min) {
                return;
            }
        }
        for (BanditCamps.Camp c : BanditCamps.data(w).camps) {
            if (sq(c.x - x) + sq(c.z - z) < 128.0 * 128.0) {
                return;
            }
        }
        for (Clans.Clan c : Clans.data(w).clans.values()) {
            if (c.hasBase && c.dim == 0 && Math.abs(c.x - x) < c.radius() + 96 && Math.abs(c.z - z) < c.radius() + 96) {
                return;
            }
        }
        BlockPos at = BanditCamps.site(w, x, z);
        if (at == null) {
            return;
        }
        create(w, at, typeFor(w.getBiome(at), r), r);
    }

    private static double sq(double v) {
        return v * v;
    }

    static int typeFor(Biome b, Random r) {
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.FOREST) || BiomeDictionary.hasType(b, BiomeDictionary.Type.CONIFEROUS)) {
            return r.nextInt(3) == 0 ? CULT : MUTANT;
        }
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.PLAINS) || BiomeDictionary.hasType(b, BiomeDictionary.Type.SANDY) || BiomeDictionary.hasType(b, BiomeDictionary.Type.SAVANNA)) {
            return r.nextBoolean() ? LEGION : CULT;
        }
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.SNOWY) || BiomeDictionary.hasType(b, BiomeDictionary.Type.HILLS)) {
            return MAGE;
        }
        return r.nextInt(4);
    }

    public static Lair create(World w, BlockPos at, int type, Random r) {
        Lair l = new Lair();
        l.type = type;
        l.x = at.getX();
        l.y = at.getY();
        l.z = at.getZ();
        Data d = data(w);
        d.lairs.add(l);
        d.markDirty();
        build(w, l, r);
        fill(w, l, r);
        guards(w, l, d.lairs.size() - 1);
        return l;
    }

    private static void set(World w, BlockPos p, IBlockState s) {
        w.setBlockState(p, s, 2);
    }

    private static void build(World w, Lair l, Random r) {
        BlockPos o = l.pos();
        int clearH = l.type == MAGE ? 17 : 11;
        // level a disc of radius 7
        for (int dx = -7; dx <= 7; ++dx) {
            for (int dz = -7; dz <= 7; ++dz) {
                if (dx * dx + dz * dz > 52) {
                    continue;
                }
                BlockPos col = o.add(dx, 0, dz);
                for (int dy = 0; dy <= clearH; ++dy) {
                    if (!w.isAirBlock(col.up(dy))) {
                        set(w, col.up(dy), Blocks.AIR.getDefaultState());
                    }
                }
                for (int dy = 1; dy <= 5; ++dy) {
                    Material m = w.getBlockState(col.down(dy)).getMaterial();
                    if (m == Material.AIR || m.isReplaceable() || m == Material.PLANTS || m == Material.LEAVES || m == Material.WOOD) {
                        set(w, col.down(dy), dy >= 3 ? Blocks.COBBLESTONE.getDefaultState() : Blocks.DIRT.getDefaultState());
                    } else if (dy > 1) {
                        break;
                    }
                }
            }
        }
        switch (l.type) {
            case CULT:
                buildCultSanctum(w, o, r);
                break;
            case LEGION:
                buildLegionFort(w, o, r);
                break;
            case MUTANT:
                buildMutantDen(w, o, r);
                break;
            default:
                buildRenegadeTower(w, o, r);
                break;
        }
        Grounds.lay(w, o, l.type, r);
        BlockPos ch = l.chest();
        if (l.type == MAGE) {
            ch = o.add(-2, 0, -2);
        }
        set(w, ch, Blocks.CHEST.getDefaultState().withProperty(BlockChest.FACING, EnumFacing.SOUTH));
    }

    /** Undying Sanctum: sunken crimson ritual amphitheater, 4 flaming bone/obsidian obelisks & gothic arch. */
    private static void buildCultSanctum(World w, BlockPos o, Random r) {
        IBlockState obs = Blocks.OBSIDIAN.getDefaultState();
        IBlockState nbrick = Blocks.NETHER_BRICK.getDefaultState();
        IBlockState redBrick = Blocks.RED_NETHER_BRICK.getDefaultState();
        IBlockState nfence = Blocks.NETHER_BRICK_FENCE.getDefaultState();
        IBlockState redGlass = Blocks.STAINED_GLASS.getStateFromMeta(EnumDyeColor.RED.getMetadata());

        // Stepped circular ritual floor with glowing crimson inlaid sigil ring
        for (int dx = -6; dx <= 6; ++dx) {
            for (int dz = -6; dz <= 6; ++dz) {
                int dd = dx * dx + dz * dz;
                if (dd > 37) {
                    continue;
                }
                if (dd >= 28) {
                    set(w, o.add(dx, -1, dz), obs);
                    if ((Math.abs(dx) + Math.abs(dz)) % 2 == 0 && !(dz >= 4 && Math.abs(dx) <= 2)) {
                        set(w, o.add(dx, 0, dz), nfence);
                    }
                } else if (dd >= 13 && dd <= 18) {
                    // Glowing crimson rune circle
                    set(w, o.add(dx, -2, dz), Blocks.GLOWSTONE.getDefaultState());
                    set(w, o.add(dx, -1, dz), (dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz)) ? redGlass : redBrick);
                } else {
                    set(w, o.add(dx, -1, dz), r.nextInt(5) == 0 ? Blocks.SOUL_SAND.getDefaultState() : nbrick);
                }
            }
        }
        // 4 diagonal towering rune obelisks with bone capitals & flaming braziers
        for (int[] p : new int[][]{{4, 4}, {-4, 4}, {4, -4}, {-4, -4}}) {
            BlockPos b = o.add(p[0], 0, p[1]);
            set(w, b, obs);
            set(w, b.up(), nbrick);
            set(w, b.up(2), redBrick);
            set(w, b.up(3), nbrick);
            set(w, b.up(4), Blocks.BONE_BLOCK.getDefaultState());
            set(w, b.up(5), Blocks.NETHERRACK.getDefaultState());
            set(w, b.up(6), Blocks.FIRE.getDefaultState());
        }
        // Gothic ruined ritual arch framing the north loot chest (z = -5)
        for (int sx : new int[]{-2, 2}) {
            for (int dy = 0; dy <= 4; ++dy) {
                set(w, o.add(sx, dy, -5), dy == 0 || dy == 4 ? obs : nbrick);
            }
            set(w, o.add(sx, 5, -5), nfence);
            set(w, o.add(sx, 0, -4), Blocks.REDSTONE_TORCH.getDefaultState());
        }
        for (int gx = -1; gx <= 1; ++gx) {
            set(w, o.add(gx, 4, -5), gx == 0 ? redBrick : nbrick);
            set(w, o.add(gx, 5, -5), gx == 0 ? obs : Blocks.NETHER_BRICK_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, gx < 0 ? EnumFacing.EAST : EnumFacing.WEST));
        }
        set(w, o.add(0, 6, -5), Blocks.SKULL.getDefaultState().withProperty(BlockSkull.FACING, EnumFacing.UP));

        // Central Blood Altar (leaves o.add(0,0,2) boss wake clear)
        set(w, o.down(), obs);
        set(w, o, Blocks.SOUL_SAND.getDefaultState());
        set(w, o.up(), Blocks.SKULL.getDefaultState().withProperty(BlockSkull.FACING, EnumFacing.UP));
        set(w, o.add(-1, 0, 0), Blocks.REDSTONE_TORCH.getDefaultState());
        set(w, o.add(1, 0, 0), Blocks.REDSTONE_TORCH.getDefaultState());
    }

    /** Legion Fort: crenellated 13x13 stone bastion, 4 flaming bone watch turrets & arched gatehouse. */
    private static void buildLegionFort(World w, BlockPos o, Random r) {
        IBlockState sb = Blocks.STONEBRICK.getDefaultState();
        IBlockState sbCracked = Blocks.STONEBRICK.getStateFromMeta(2);
        IBlockState sbMoss = Blocks.STONEBRICK.getStateFromMeta(1);
        IBlockState sbChisel = Blocks.STONEBRICK.getStateFromMeta(3);
        IBlockState bone = Blocks.BONE_BLOCK.getDefaultState();
        IBlockState redWool = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.RED);
        IBlockState redCarpet = Blocks.CARPET.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.RED);

        for (int dx = -6; dx <= 6; ++dx) {
            for (int dz = -6; dz <= 6; ++dz) {
                boolean road = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
                IBlockState fl = road ? (r.nextInt(4) == 0 ? sbCracked : sb)
                        : (r.nextInt(4) == 0 ? Blocks.GRAVEL.getDefaultState() : (r.nextInt(3) == 0 ? sbMoss : Blocks.COBBLESTONE.getDefaultState()));
                set(w, o.add(dx, -1, dz), fl);

                boolean edge = Math.abs(dx) == 6 || Math.abs(dz) == 6;
                boolean corner = Math.abs(dx) == 6 && Math.abs(dz) == 6;
                boolean southGate = dz == 6 && Math.abs(dx) <= 1;
                boolean sidePostern = (Math.abs(dx) == 6 && dz == 0);
                if (edge && !corner && !southGate && !sidePostern) {
                    set(w, o.add(dx, 0, dz), r.nextInt(5) == 0 ? sbCracked : sb);
                    set(w, o.add(dx, 1, dz), r.nextInt(4) == 0 ? sbMoss : sb);
                    if (((dx + dz) & 1) == 0) {
                        set(w, o.add(dx, 2, dz), sb);
                        set(w, o.add(dx, 3, dz), Blocks.STONE_SLAB.getStateFromMeta(5));
                    } else {
                        set(w, o.add(dx, 2, dz), Blocks.COBBLESTONE_WALL.getDefaultState());
                    }
                }
            }
        }
        // 4 corner bone-crested watch turrets with flaming braziers
        for (int sx : new int[]{-6, 6}) {
            for (int sz : new int[]{-6, 6}) {
                BlockPos c = o.add(sx, 0, sz);
                set(w, c, sbChisel);
                set(w, c.up(), sb);
                set(w, c.up(2), bone);
                set(w, c.up(3), sbChisel);
                set(w, c.up(4), Blocks.NETHERRACK.getDefaultState());
                set(w, c.up(5), Blocks.FIRE.getDefaultState());
            }
        }
        // Grand Arched Southern Gatehouse (+z)
        for (int sx : new int[]{-2, 2}) {
            for (int dy = 0; dy <= 4; ++dy) {
                set(w, o.add(sx, dy, 6), dy == 4 ? bone : sb);
            }
            set(w, o.add(sx, 5, 6), Blocks.TORCH.getDefaultState());
        }
        for (int gx = -1; gx <= 1; ++gx) {
            set(w, o.add(gx, 3, 6), sb);
            set(w, o.add(gx, 4, 6), gx == 0 ? redWool : sbChisel);
            set(w, o.add(gx, 2, 6), Blocks.IRON_BARS.getDefaultState());
        }
        // Northern Commander's Shrine & War Standards framing loot chest at (0,0,-3)
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -5; dz <= -3; ++dz) {
                set(w, o.add(dx, -1, dz), sbChisel);
                if (dz == -4 && Math.abs(dx) <= 1) {
                    set(w, o.add(dx, 0, dz), redCarpet);
                }
            }
        }
        for (int sx : new int[]{-2, 2}) {
            set(w, o.add(sx, 0, -4), bone);
            set(w, o.add(sx, 1, -4), Blocks.DARK_OAK_FENCE.getDefaultState());
            set(w, o.add(sx, 2, -4), redWool);
            set(w, o.add(sx, 3, -4), Blocks.TORCH.getDefaultState());
        }
        // Field armory props along east/west inner walls
        set(w, o.add(-4, 0, 0), Blocks.ANVIL.getDefaultState());
        set(w, o.add(4, 0, 0), Blocks.CAULDRON.getStateFromMeta(3));
        set(w, o.add(-4, 0, -1), Blocks.COBBLESTONE_WALL.getDefaultState());
        set(w, o.add(-4, 1, -1), Blocks.TORCH.getDefaultState());
        set(w, o.add(4, 0, -1), Blocks.COBBLESTONE_WALL.getDefaultState());
        set(w, o.add(4, 1, -1), Blocks.TORCH.getDefaultState());
    }

    /** Mutant Den: vaulted mossy cavern mound, giant ribcage entrance arch, roots & glowing toxic pits. */
    private static void buildMutantDen(World w, BlockPos o, Random r) {
        IBlockState moss = Blocks.MOSSY_COBBLESTONE.getDefaultState();
        IBlockState cobble = Blocks.COBBLESTONE.getDefaultState();
        IBlockState coarse = Blocks.DIRT.getStateFromMeta(1);
        IBlockState darkLog = Blocks.LOG2.getStateFromMeta(1);
        IBlockState bone = Blocks.BONE_BLOCK.getDefaultState();
        IBlockState limeGlass = Blocks.STAINED_GLASS.getStateFromMeta(EnumDyeColor.LIME.getMetadata());

        // Organic vaulted cavern dome (radius 6, height 5) with wide south cave mouth (+z)
        for (int dx = -6; dx <= 6; ++dx) {
            for (int dz = -6; dz <= 6; ++dz) {
                int dd = dx * dx + dz * dz;
                if (dd <= 36) {
                    set(w, o.add(dx, -1, dz), r.nextInt(3) == 0 ? moss : (r.nextInt(2) == 0 ? coarse : Blocks.MYCELIUM.getDefaultState()));
                }
                for (int dy = 0; dy <= 5; ++dy) {
                    double e = (dx * dx) / 36.0 + (dz * dz) / 36.0 + (dy * dy) / 25.0;
                    boolean mouth = dz >= 2 && Math.abs(dx) <= 2 && dy <= 3;
                    if (e <= 1.0 && e > 0.56 && !mouth) {
                        int roll = r.nextInt(6);
                        IBlockState shell = roll == 0 ? darkLog : (roll <= 2 ? moss : (roll == 3 ? cobble : coarse));
                        set(w, o.add(dx, dy, dz), shell);
                    }
                }
            }
        }
        // Giant Bone Ribcage Archway framing the southern cavern mouth (z = 4..5)
        for (int sx : new int[]{-3, 3}) {
            set(w, o.add(sx, 0, 4), bone);
            set(w, o.add(sx, 1, 4), bone);
            set(w, o.add(sx, 2, 4), bone);
        }
        set(w, o.add(-2, 3, 4), bone);
        set(w, o.add(2, 3, 4), bone);
        set(w, o.add(-1, 4, 4), bone);
        set(w, o.add(1, 4, 4), bone);
        set(w, o.add(0, 4, 4), bone);

        // Glowing toxic slime pools sunk into floor pits (safe walkable stained glass over glowstone)
        for (int[] pit : new int[][]{{-3, 0}, {3, 0}, {-2, -2}, {2, -2}}) {
            set(w, o.add(pit[0], -2, pit[1]), Blocks.GLOWSTONE.getDefaultState());
            set(w, o.add(pit[0], -1, pit[1]), limeGlass);
        }
        set(w, o.add(-3, 0, 1), Blocks.SLIME_BLOCK.getDefaultState());
        set(w, o.add(3, 0, 1), Blocks.SLIME_BLOCK.getDefaultState());

        // Gnarled roots & bone prey nest inside
        set(w, o.add(-2, 0, -3), bone);
        set(w, o.add(2, 0, -3), bone);
        set(w, o.add(2, 1, -3), Blocks.SKULL.getDefaultState().withProperty(BlockSkull.FACING, EnumFacing.UP));
        set(w, o.add(-2, 3, -1), Blocks.WEB.getDefaultState());
        set(w, o.add(2, 3, 1), Blocks.WEB.getDefaultState());
        set(w, o.add(0, 4, -2), Blocks.WEB.getDefaultState());
        set(w, o.add(-2, 0, 5), darkLog);
        set(w, o.add(-2, 1, 5), Blocks.TORCH.getDefaultState());
        set(w, o.add(2, 0, 5), darkLog);
        set(w, o.add(2, 1, 5), Blocks.TORCH.getDefaultState());
    }

    /** Renegade Tower: 3-story sculpted Gothic Wizard Spire with overhanging crown & floating astrarium. */
    private static void buildRenegadeTower(World w, BlockPos o, Random r) {
        IBlockState sb = Blocks.STONEBRICK.getDefaultState();
        IBlockState sbMoss = Blocks.STONEBRICK.getStateFromMeta(1);
        IBlockState sbCracked = Blocks.STONEBRICK.getStateFromMeta(2);
        IBlockState purpur = Blocks.PURPUR_BLOCK.getDefaultState();
        IBlockState purpurPillar = Blocks.PURPUR_PILLAR.getDefaultState();
        IBlockState obs = Blocks.OBSIDIAN.getDefaultState();
        IBlockState darkPlank = Blocks.PLANKS.getStateFromMeta(5);
        IBlockState purpleGlass = Blocks.STAINED_GLASS_PANE.getStateFromMeta(EnumDyeColor.PURPLE.getMetadata());
        IBlockState purpleCarpet = Blocks.CARPET.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.PURPLE);

        // Paved arcane courtyard apron around tower (r <= 6)
        for (int dx = -6; dx <= 6; ++dx) {
            for (int dz = -6; dz <= 6; ++dz) {
                int dd = dx * dx + dz * dz;
                if (dd <= 40 && (Math.abs(dx) > 3 || Math.abs(dz) > 3)) {
                    set(w, o.add(dx, -1, dz), r.nextInt(3) == 0 ? sbMoss : (r.nextInt(4) == 0 ? sbCracked : Blocks.COBBLESTONE.getDefaultState()));
                }
            }
        }
        // Entrance arcane bollards flanking southern walkway
        for (int sx : new int[]{-2, 2}) {
            set(w, o.add(sx, 0, 5), obs);
            set(w, o.add(sx, 1, 5), purpurPillar);
            set(w, o.add(sx, 2, 5), Blocks.END_ROD.getDefaultState());
        }

        // Main 7x7 Gothic Spire shaft (y = 0..8) + ground & mezzanine floors
        for (int dx = -3; dx <= 3; ++dx) {
            for (int dz = -3; dz <= 3; ++dz) {
                set(w, o.add(dx, -1, dz), (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) ? purpur : sb);
                boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                for (int dy = 0; dy < 9; ++dy) {
                    if (!wall) {
                        continue;
                    }
                    boolean door = dz == 3 && dx == 0 && dy <= 2;
                    boolean lowWin = dy == 2 && dz == 0 && Math.abs(dx) == 3;
                    boolean highWin = (dy == 6 || dy == 7) && ((dz == 0 && Math.abs(dx) == 3) || (dx == 0 && dz == 3));
                    if (door) {
                        continue;
                    }
                    if (lowWin || highWin) {
                        set(w, o.add(dx, dy, dz), purpleGlass);
                    } else if (corner) {
                        set(w, o.add(dx, dy, dz), dy % 3 == 0 ? obs : purpurPillar);
                    } else {
                        set(w, o.add(dx, dy, dz), r.nextInt(5) == 0 ? sbCracked : (r.nextInt(6) == 0 ? sbMoss : sb));
                    }
                }
                // Mezzanine 2nd floor at y = 5
                if (!wall) {
                    set(w, o.add(dx, 5, dz), darkPlank);
                }
            }
        }
        // Exterior corner stone buttresses at ground level (y = 0..2)
        for (int sx : new int[]{-3, 3}) {
            for (int sz : new int[]{-3, 3}) {
                int bx = sx + (sx > 0 ? 1 : -1);
                int bz = sz + (sz > 0 ? 1 : -1);
                set(w, o.add(bx, 0, sz), sb);
                set(w, o.add(bx, 1, sz), sb);
                set(w, o.add(bx, 2, sz), Blocks.STONE_BRICK_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, sx > 0 ? EnumFacing.WEST : EnumFacing.EAST));
                set(w, o.add(sx, 0, bz), sb);
                set(w, o.add(sx, 1, bz), sb);
                set(w, o.add(sx, 2, bz), Blocks.STONE_BRICK_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, sz > 0 ? EnumFacing.NORTH : EnumFacing.SOUTH));
            }
        }
        // Arched entrance lintel on +z
        set(w, o.add(0, 3, 3), purpur);
        set(w, o.add(-1, 3, 4), Blocks.PURPUR_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.EAST));
        set(w, o.add(1, 3, 4), Blocks.PURPUR_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.WEST));
        set(w, o.add(0, 4, 4), Blocks.END_ROD.getDefaultState());

        // Overhanging corbelled battlement deck (9x9 at y = 9, open center at y = 10 for boss wake!)
        for (int dx = -4; dx <= 4; ++dx) {
            for (int dz = -4; dz <= 4; ++dz) {
                boolean outer = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                boolean outerCorner = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                set(w, o.add(dx, 9, dz), outer ? sb : ((Math.abs(dx) <= 1 && Math.abs(dz) <= 1) ? purpur : sb));
                if (outer && !outerCorner) {
                    // Corbel support underneath overhang
                    if (Math.abs(dx) == 4 && Math.abs(dz) <= 3) {
                        set(w, o.add(dx, 8, dz), Blocks.STONE_BRICK_STAIRS.getDefaultState()
                                .withProperty(BlockStairs.FACING, dx > 0 ? EnumFacing.WEST : EnumFacing.EAST)
                                .withProperty(BlockStairs.HALF, BlockStairs.EnumHalf.TOP));
                    } else if (Math.abs(dz) == 4 && Math.abs(dx) <= 3) {
                        set(w, o.add(dx, 8, dz), Blocks.STONE_BRICK_STAIRS.getDefaultState()
                                .withProperty(BlockStairs.FACING, dz > 0 ? EnumFacing.NORTH : EnumFacing.SOUTH)
                                .withProperty(BlockStairs.HALF, BlockStairs.EnumHalf.TOP));
                    }
                    // Parapet crenellations at y = 10
                    if (((dx + dz) & 1) == 0) {
                        set(w, o.add(dx, 10, dz), purpur);
                        set(w, o.add(dx, 11, dz), Blocks.COBBLESTONE_WALL.getDefaultState());
                    } else {
                        set(w, o.add(dx, 10, dz), Blocks.COBBLESTONE_WALL.getDefaultState());
                    }
                }
            }
        }
        // 4 Tall Corner Arcane Spire Pinnacles on the roof (y = 10..14)
        for (int sx : new int[]{-4, 4}) {
            for (int sz : new int[]{-4, 4}) {
                set(w, o.add(sx, 10, sz), obs);
                set(w, o.add(sx, 11, sz), purpurPillar);
                set(w, o.add(sx, 12, sz), Blocks.SEA_LANTERN.getDefaultState());
                set(w, o.add(sx, 13, sz), Blocks.END_ROD.getDefaultState());
            }
        }
        // Floating Arcane Astrarium Halo high above roof (y = 15, leaves y=10..13 boss arena 100% clear!)
        set(w, o.add(0, 15, 0), Blocks.SEA_LANTERN.getDefaultState());
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            set(w, o.add(0, 15, 0).offset(f), Blocks.STAINED_GLASS.getStateFromMeta(EnumDyeColor.PURPLE.getMetadata()));
            set(w, o.add(0, 15, 0).offset(f, 2), Blocks.END_ROD.getDefaultState());
        }
        set(w, o.add(0, 16, 0), Blocks.END_ROD.getDefaultState());

        // Continuous interior ladder on solid north wall (z = -2 facing SOUTH) + hatch openings
        for (int dy = 0; dy < 9; ++dy) {
            set(w, o.add(0, dy, -2), Blocks.LADDER.getDefaultState().withProperty(BlockLadder.FACING, EnumFacing.SOUTH));
        }
        set(w, o.add(0, 5, -2), Blocks.LADDER.getDefaultState().withProperty(BlockLadder.FACING, EnumFacing.SOUTH));
        set(w, o.add(0, 9, -2), Blocks.AIR.getDefaultState());

        // Ground-floor Arcane Library (chest at (-2, 0, -2) placed after switch)
        set(w, o.add(-2, 0, 2), Blocks.BOOKSHELF.getDefaultState());
        set(w, o.add(-2, 1, 2), Blocks.BOOKSHELF.getDefaultState());
        set(w, o.add(2, 0, 2), Blocks.BOOKSHELF.getDefaultState());
        set(w, o.add(2, 1, 2), Blocks.BOOKSHELF.getDefaultState());
        set(w, o.add(2, 0, -2), Blocks.ENCHANTING_TABLE.getDefaultState());
        set(w, o.add(2, 0, 0), Blocks.BREWING_STAND.getDefaultState());
        set(w, o.add(0, 0, 0), purpleCarpet);
        set(w, o.add(0, 4, 0), Blocks.END_ROD.getDefaultState());

        // Second-floor Summoner Study (y = 6)
        set(w, o.add(-2, 6, -2), Blocks.BOOKSHELF.getDefaultState());
        set(w, o.add(2, 6, -2), Blocks.CAULDRON.getStateFromMeta(3));
        set(w, o.add(0, 8, 0), Blocks.END_ROD.getDefaultState());
    }

    static BlockPos chestOf(Lair l) {
        return l.type == MAGE ? l.pos().add(-2, 0, -2) : l.chest();
    }

    static void fill(World w, Lair l, Random r) {
        TileEntity te = w.getTileEntity(chestOf(l));
        if (!(te instanceof TileEntityChest)) {
            return;
        }
        TileEntityChest ch = (TileEntityChest) te;
        ch.clear();
        String table = new String[]{"cultist", "bone_legion", "mutant", "rogue_mage"}[l.type];
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < 4; ++i) {
            items.addAll(Loot.roll(table, r));
        }
        items.addAll(Loot.roll("bandit_camp_chest", r));
        for (ItemStack s : items) {
            for (int tries = 0; tries < 10; ++tries) {
                int slot = r.nextInt(ch.getSizeInventory());
                if (ch.getStackInSlot(slot).isEmpty()) {
                    ch.setInventorySlotContents(slot, s);
                    break;
                }
            }
        }
    }

    static List<EntityFaction> guards(World w, Lair l, int idx) {
        List<EntityFaction> out = new ArrayList<>();
        List<Integer> have = new ArrayList<>();
        boolean elite = false;
        for (EntityFaction f : w.getEntitiesWithinAABB(EntityFaction.class, new net.minecraft.util.math.AxisAlignedBB(l.pos()).grow(32.0), f -> f.isEntityAlive() && f.lair == idx && !f.isBoss())) {
            have.add(f.kind());
            elite |= Affixes.isElite(f);
        }
        int[] g = GUARDS[l.type];
        for (int i = 0; i < g.length; ++i) {
            if (have.remove((Integer) g[i])) {
                continue;
            }
            double a = i * Math.PI * 2.0 / g.length;
            double rr = l.type == MAGE ? 5.0 : 3.0;
            double gx = l.x + 0.5 + Math.cos(a) * rr, gz = l.z + 0.5 + Math.sin(a) * rr;
            BlockPos p = new BlockPos(gx, l.y, gz);
            for (int k = 0; k < 4 && !(w.isAirBlock(p) && w.isAirBlock(p.up())); ++k) {
                p = p.up();
            }
            EntityFaction f = EntityFaction.create(w, g[i], false, gx, p.getY(), gz);
            if (!elite) {
                // every lair keeps one elite guard
                elite = true;
                f.elite(Affixes.pick(w.rand, 1 + (int) Math.min(2L, EntityUAZombie.week(w) / 3L)));
            }
            f.lair = idx;
            f.enablePersistence();
            f.setHomePosAndDistance(l.pos(), 12);
            w.spawnEntity(f);
            out.add(f);
        }
        return out;
    }

    /** Raises the lair boss if a player is close and it isn't up already. Returns the boss, or null. */
    public static EntityFaction tryWake(WorldServer w, Data d, int idx, boolean force) {
        Lair l = d.lairs.get(idx);
        if (l.cleared || !w.isBlockLoaded(l.pos())) {
            return null;
        }
        if (!l.boss.isEmpty()) {
            Entity e = w.getEntityFromUuid(UUID.fromString(l.boss));
            if (e != null && e.isEntityAlive()) {
                return null;
            }
        }
        EntityPlayer near = null;
        for (EntityPlayer p : w.playerEntities) {
            if (p.isEntityAlive() && !p.isSpectator() && !p.isCreative() && p.getDistanceSq(l.x + 0.5, l.y, l.z + 0.5) < WAKE_RANGE * WAKE_RANGE) {
                near = p;
                break;
            }
        }
        if (near == null && !force) {
            return null;
        }
        // the tower roof, in front of the den, or next to the altar
        BlockPos at = l.type == MAGE ? l.pos().up(10) : (l.type == MUTANT ? l.pos().add(0, 0, 6) : l.pos().add(0, 0, 2));
        EntityFaction b = EntityFaction.create(w, BOSS[l.type], true, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        b.lair = idx;
        b.setHomePosAndDistance(l.pos(), 20);
        if (near != null) {
            b.setAttackTarget(near);
        }
        w.spawnEntity(b);
        l.boss = b.getUniqueID().toString();
        d.markDirty();
        guards(w, l, idx);
        Fx.sound(w, b.posX, b.posY, b.posZ, "minecraft:entity.wither.spawn", 0.8f, 0.8f);
        for (EntityPlayer p : w.playerEntities) {
            if (p.getDistanceSq(l.x, l.y, l.z) < 64.0 * 64.0) {
                p.sendMessage(new TextComponentString("\u00a75\u00a7l" + b.getName() + " \u00a7dawakens at the " + LAIR_NAME[l.type] + "!"));
            }
        }
        return b;
    }

    public static void bossDied(World w, int idx, Entity killer) {
        Data d = data(w);
        if (idx < 0 || idx >= d.lairs.size()) {
            return;
        }
        Lair l = d.lairs.get(idx);
        l.cleared = true;
        l.clearedDay = w.getWorldTime() / 24000L;
        l.boss = "";
        d.markDirty();
        for (EntityPlayer p : w.playerEntities) {
            if (p.getDistanceSq(l.x, l.y, l.z) < 64.0 * 64.0 || p == killer) {
                p.sendMessage(new TextComponentString("\u00a76The " + LAIR_NAME[l.type] + " falls silent. \u00a77It will stir again in " + RESPAWN_DAYS + " days."));
                Quests.recordAction(p, "lair_clear", 1);
            }
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.world.isRemote || e.world.provider.getDimension() != 0 || e.world.getTotalWorldTime() % 40L != 0L || !Balance.get().factions) {
            return;
        }
        WorldServer w = (WorldServer) e.world;
        Data d = data(w);
        long day = w.getWorldTime() / 24000L;
        for (int i = 0; i < d.lairs.size(); ++i) {
            Lair l = d.lairs.get(i);
            if (l.cleared) {
                if (day >= l.clearedDay + RESPAWN_DAYS && w.isBlockLoaded(l.pos()) && w.getClosestPlayer(l.x, l.y, l.z, 48.0, false) == null) {
                    l.cleared = false;
                    d.markDirty();
                    fill(w, l, w.rand);
                    guards(w, l, i);
                }
                continue;
            }
            tryWake(w, d, i, false);
        }
    }

    /** Nearest standing lair to (x, z), optionally of one type (-1 = any). */
    public static Lair nearest(World w, double x, double z, int type) {
        Lair best = null;
        double bd = Double.MAX_VALUE;
        for (Lair l : data(w).lairs) {
            if (l.cleared || type >= 0 && l.type != type) {
                continue;
            }
            double dd = sq(l.x - x) + sq(l.z - z);
            if (dd < bd) {
                bd = dd;
                best = l;
            }
        }
        return best;
    }

    /** /ualairs list | build <type> | wake <index> */
    public static class Command extends CommandBase {
        @Override
        public String getName() {
            return "ualairs";
        }

        @Override
        public String getUsage(ICommandSender s) {
            return "/ualairs list | build <cult|legion|mutant|mage> | wake <index>";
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
            switch (a[0]) {
                case "list":
                    s.sendMessage(new TextComponentString("\u00a75" + d.lairs.size() + " faction lairs"));
                    for (int i = 0; i < d.lairs.size(); ++i) {
                        Lair l = d.lairs.get(i);
                        s.sendMessage(new TextComponentString("\u00a77#" + i + " " + LAIR_NAME[l.type] + " at " + l.x + " " + l.y + " " + l.z + (l.cleared ? " \u00a7a(cleared day " + l.clearedDay + ")" : "")));
                    }
                    return;
                case "build": {
                    EntityPlayer p = getCommandSenderAsPlayer(s);
                    int type = a.length > 1 ? java.util.Arrays.asList("cult", "legion", "mutant", "mage").indexOf(a[1]) : -1;
                    if (type < 0 || p.world.provider.getDimension() != 0) {
                        throw new WrongUsageException(this.getUsage(s));
                    }
                    BlockPos at = p.world.getTopSolidOrLiquidBlock(new BlockPos(p.posX + 12, 0, p.posZ));
                    create(p.world, at, type, p.world.rand);
                    s.sendMessage(new TextComponentString("\u00a75" + LAIR_NAME[type] + " built at " + at.getX() + " " + at.getY() + " " + at.getZ()));
                    return;
                }
                case "wake": {
                    int i = a.length > 1 ? parseInt(a[1], 0, Math.max(0, d.lairs.size() - 1)) : -1;
                    if (i < 0 || i >= d.lairs.size()) {
                        throw new CommandException("No such lair.");
                    }
                    d.lairs.get(i).cleared = false;
                    EntityFaction b = tryWake(w, d, i, true);
                    s.sendMessage(new TextComponentString(b == null ? "\u00a7cThe boss is already up (or the lair isn't loaded)." : "\u00a75" + b.getName() + " is up."));
                    return;
                }
                default:
                    throw new WrongUsageException(this.getUsage(s));
            }
        }
    }
}
