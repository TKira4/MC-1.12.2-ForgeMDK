package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.BlockTorch;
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
 * Bandit camps: small (fits inside the chunk being populated), three levels by distance from spawn.
 * Killing the chief clears the camp and frees a mercenary; the camp is back after a week.
 * At nightfall a camp within 160 blocks of a clan base may send a raid at its Base Core.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class BanditCamps implements IWorldGenerator {
    public static final int RAID_RANGE = 160;
    public static final int RESPAWN_DAYS = 7;

    public static final class Camp {
        public int x, y, z, level = 1;
        public boolean cleared;
        public long clearedDay = -1L, lastRaidDay = -1L;

        NBTTagCompound write() {
            NBTTagCompound n = new NBTTagCompound();
            n.setInteger("x", this.x);
            n.setInteger("y", this.y);
            n.setInteger("z", this.z);
            n.setInteger("level", this.level);
            n.setBoolean("cleared", this.cleared);
            n.setLong("clearedDay", this.clearedDay);
            n.setLong("lastRaidDay", this.lastRaidDay);
            return n;
        }

        static Camp read(NBTTagCompound n) {
            Camp c = new Camp();
            c.x = n.getInteger("x");
            c.y = n.getInteger("y");
            c.z = n.getInteger("z");
            c.level = Math.max(1, Math.min(3, n.getInteger("level")));
            c.cleared = n.getBoolean("cleared");
            c.clearedDay = n.getLong("clearedDay");
            c.lastRaidDay = n.getLong("lastRaidDay");
            return c;
        }

        public BlockPos pos() {
            return new BlockPos(this.x, this.y, this.z);
        }
    }

    public static class Data extends WorldSavedData {
        public final List<Camp> camps = new ArrayList<>();

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            this.camps.clear();
            NBTTagList l = n.getTagList("camps", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < l.tagCount(); ++i) {
                this.camps.add(Camp.read(l.getCompoundTagAt(i)));
            }
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound n) {
            NBTTagList l = new NBTTagList();
            for (Camp c : this.camps) {
                l.appendTag(c.write());
            }
            n.setTag("camps", l);
            return n;
        }
    }

    public static Data data(World w) {
        World ow = w.getMinecraftServer() != null ? w.getMinecraftServer().getWorld(0) : w;
        Data d = (Data) ow.getMapStorage().getOrLoadData(Data.class, "ua_bandits");
        if (d == null) {
            d = new Data("ua_bandits");
            ow.getMapStorage().setData("ua_bandits", d);
        }
        return d;
    }

    // ------------------------------------------------------------------ world generation

    @Override
    public void generate(Random r, int cx, int cz, World w, IChunkGenerator gen, IChunkProvider prov) {
        if (w.isRemote || w.provider.getDimension() != 0 || !Balance.get().bandits || !w.getWorldInfo().isMapFeaturesEnabled()) {
            return;
        }
        if (r.nextFloat() >= Balance.get().banditCampChance) {
            return;
        }
        int x = cx * 16 + 16, z = cz * 16 + 16;
        BlockPos spawn = w.getSpawnPoint();
        double fromSpawn = Math.sqrt(sq(x - spawn.getX()) + sq(z - spawn.getZ()));
        if (fromSpawn < 250.0) {
            return;
        }
        int min = Balance.get().banditCampMinDistance;
        for (Camp c : data(w).camps) {
            if (sq(c.x - x) + sq(c.z - z) < (double) min * min) {
                return;
            }
        }
        BlockPos at = site(w, x, z);
        if (at == null) {
            return;
        }
        for (Clans.Clan c : Clans.data(w).clans.values()) {
            if (c.hasBase && c.dim == 0 && Math.abs(c.x - x) < c.radius() + 64 && Math.abs(c.z - z) < c.radius() + 64) {
                return;
            }
        }
        int level = fromSpawn < 700.0 ? 1 : (fromSpawn < 1600.0 ? 2 : 3);
        create(w, at, level, r);
    }

    private static double sq(double v) {
        return v * v;
    }

    /** Ground position near (x, z) that is dry, open and flat enough, or null. */
    static BlockPos site(World w, int x, int z) {
        Biome b = w.getBiome(new BlockPos(x, 64, z));
        if (BiomeDictionary.hasType(b, BiomeDictionary.Type.OCEAN) || BiomeDictionary.hasType(b, BiomeDictionary.Type.RIVER)
                || BiomeDictionary.hasType(b, BiomeDictionary.Type.BEACH) || BiomeDictionary.hasType(b, BiomeDictionary.Type.SWAMP)
                || BiomeDictionary.hasType(b, BiomeDictionary.Type.MOUNTAIN) || BiomeDictionary.hasType(b, BiomeDictionary.Type.JUNGLE)
                || BiomeDictionary.hasType(b, BiomeDictionary.Type.DENSE) || BiomeDictionary.hasType(b, BiomeDictionary.Type.SPOOKY)) {
            return null;
        }
        int lo = 999, hi = -1;
        for (int dx = -5; dx <= 5; dx += 5) {
            for (int dz = -5; dz <= 5; dz += 5) {
                BlockPos top = ground(w, x + dx, z + dz);
                if (top == null) {
                    return null;
                }
                lo = Math.min(lo, top.getY());
                hi = Math.max(hi, top.getY());
            }
        }
        if (hi - lo > 3 || lo < w.getSeaLevel()) {
            return null;
        }
        BlockPos c = ground(w, x, z);
        return c == null ? null : new BlockPos(x, lo + (hi - lo + 1) / 2, z);
    }

    /** First air block above solid, non-liquid, non-leaf ground, or null. */
    private static BlockPos ground(World w, int x, int z) {
        BlockPos p = w.getHeight(new BlockPos(x, 0, z));
        for (int i = 0; i < 24 && p.getY() > 1; ++i) {
            IBlockState s = w.getBlockState(p.down());
            Material m = s.getMaterial();
            if (m.isLiquid() || m == Material.ICE || m == Material.PACKED_ICE) {
                return null;
            }
            if (m == Material.GRASS || m == Material.GROUND || m == Material.SAND || m == Material.ROCK || m == Material.CLAY) {
                return p;
            }
            p = p.down();
        }
        return null;
    }

    /** Builds the camp, fills its chest, spawns its gang and records it. Returns the camp. */
    public static Camp create(World w, BlockPos at, int level, Random r) {
        Camp c = new Camp();
        c.x = at.getX();
        c.y = at.getY();
        c.z = at.getZ();
        c.level = Math.max(1, Math.min(3, level));
        Data d = data(w);
        d.camps.add(c);
        d.markDirty();
        build(w, c, r);
        gang(w, c, d.camps.size() - 1, r);
        return c;
    }

    private static void set(World w, BlockPos p, IBlockState s) {
        w.setBlockState(p, s, 2);
    }

    private static void build(World w, Camp c, Random r) {
        BlockPos o = c.pos();
        IBlockState air = Blocks.AIR.getDefaultState();
        IBlockState spruceLog = Blocks.LOG.getStateFromMeta(1);
        IBlockState sprucePlank = Blocks.PLANKS.getStateFromMeta(1);
        IBlockState darkPlank = Blocks.PLANKS.getStateFromMeta(5);
        IBlockState spruceFence = Blocks.SPRUCE_FENCE.getDefaultState();
        IBlockState darkFence = Blocks.DARK_OAK_FENCE.getDefaultState();
        IBlockState cobbleSlab = Blocks.STONE_SLAB.getStateFromMeta(3);

        // 1. Level terrain: radius 7 disc, clear 10 blocks above, reinforce foundation below
        for (int dx = -7; dx <= 7; ++dx) {
            for (int dz = -7; dz <= 7; ++dz) {
                int dd = dx * dx + dz * dz;
                if (dd > 52) {
                    continue;
                }
                BlockPos col = o.add(dx, 0, dz);
                for (int dy = 0; dy <= 10; ++dy) {
                    if (!w.isAirBlock(col.up(dy))) {
                        set(w, col.up(dy), air);
                    }
                }
                for (int dy = 1; dy <= 5; ++dy) {
                    BlockPos b = col.down(dy);
                    Material m = w.getBlockState(b).getMaterial();
                    if (m == Material.AIR || m.isReplaceable() || m == Material.PLANTS || m == Material.LEAVES || m == Material.WOOD) {
                        set(w, b, dy >= 3 ? Blocks.COBBLESTONE.getDefaultState() : Blocks.DIRT.getDefaultState());
                    } else if (dy > 1) {
                        break;
                    }
                }
                IBlockState floor;
                if (dd <= 5) {
                    floor = r.nextInt(3) == 0 ? Blocks.COBBLESTONE.getDefaultState() : Blocks.GRAVEL.getDefaultState();
                } else if (dd <= 34) {
                    int roll = r.nextInt(6);
                    floor = roll == 0 ? Blocks.COBBLESTONE.getDefaultState()
                            : (roll <= 2 ? Blocks.DIRT.getStateFromMeta(1) : Blocks.GRASS_PATH.getDefaultState());
                } else {
                    floor = Blocks.DIRT.getStateFromMeta(1);
                }
                set(w, col.down(), floor);
            }
        }

        // 2. Spiked timber palisade perimeter with fortified southern gateway
        int wallH = c.level >= 2 ? 3 : 2;
        for (int dx = -7; dx <= 7; ++dx) {
            for (int dz = -7; dz <= 7; ++dz) {
                int dd = dx * dx + dz * dz;
                if (dd < 38 || dd > 52) {
                    continue;
                }
                // Main southern entrance (+z) always open; L1 also has a small north trail gap
                boolean southGate = dz >= 5 && Math.abs(dx) <= 1;
                boolean northGap = c.level == 1 && dz <= -5 && Math.abs(dx) <= 1;
                if (southGate || northGap) {
                    continue;
                }
                BlockPos p = o.add(dx, 0, dz);
                boolean post = ((dx + dz) & 1) == 0;
                if (post) {
                    for (int dy = 0; dy < wallH; ++dy) {
                        set(w, p.up(dy), spruceLog);
                    }
                    if (c.level >= 2) {
                        set(w, p.up(wallH), darkFence);
                    }
                } else {
                    set(w, p, c.level >= 2 ? spruceLog : sprucePlank);
                    set(w, p.up(), spruceFence);
                    if (c.level >= 3) {
                        set(w, p.up(2), darkFence);
                    }
                }
            }
        }

        // Fortified southern gate arch (+z)
        for (int sx : new int[]{-2, 2}) {
            BlockPos gp = o.add(sx, 0, 6);
            for (int dy = 0; dy <= 3; ++dy) {
                set(w, gp.up(dy), spruceLog);
            }
            set(w, gp.up(4), darkFence);
            set(w, gp.up(5), Blocks.TORCH.getDefaultState());
        }
        for (int gx = -1; gx <= 1; ++gx) {
            set(w, o.add(gx, 3, 6), darkPlank);
            set(w, o.add(gx, 4, 6), gx == 0
                    ? Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, c.level == 3 ? EnumDyeColor.RED : EnumDyeColor.BROWN)
                    : Blocks.SPRUCE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, gx < 0 ? EnumFacing.EAST : EnumFacing.WEST));
        }

        // 3. Central campfire hearth + seating + field camp gear
        set(w, o.down(), Blocks.NETHERRACK.getDefaultState());
        set(w, o, Blocks.FIRE.getDefaultState());
        for (EnumFacing f : EnumFacing.HORIZONTALS) {
            set(w, o.offset(f), cobbleSlab);
        }
        // Seating logs & field forge
        set(w, o.add(0, 0, 2), Blocks.SPRUCE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.SOUTH));
        set(w, o.add(0, 0, -2), Blocks.SPRUCE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.NORTH));
        set(w, o.add(-1, 0, -2), Blocks.CAULDRON.getStateFromMeta(2));
        if (c.level >= 2) {
            set(w, o.add(1, 0, -2), Blocks.ANVIL.getDefaultState());
        } else {
            set(w, o.add(1, 0, -2), Blocks.CRAFTING_TABLE.getDefaultState());
        }

        // 4. Sculpted Command Pavilion on the west side (holds main chest at o.add(-4, 0, 0))
        commandPavilion(w, o, c.level, r);
        BlockPos chest = o.add(-4, 0, 0);
        set(w, chest, Blocks.CHEST.getDefaultState().withProperty(BlockChest.FACING, EnumFacing.EAST));
        fillChest(w, chest, c.level, r);

        // 5. Secondary raider tent on the north-east
        raiderTent(w, o.add(1, 0, -5), c.level == 3 ? EnumDyeColor.RED : EnumDyeColor.GRAY);

        // 6. Captive Mercenary iron-bar cage on the north-west across from the gate
        captiveCage(w, o.add(-2, 0, -4));

        // 7. East watchtower (L2-L3) or supply depot (L1)
        if (c.level >= 2) {
            watchtower(w, o.add(3, 0, 1), c.level, r);
        } else {
            set(w, o.add(4, 0, 1), Blocks.HAY_BLOCK.getDefaultState());
            set(w, o.add(4, 0, 2), Blocks.HAY_BLOCK.getDefaultState());
            set(w, o.add(4, 1, 1), Blocks.HAY_BLOCK.getDefaultState());
            set(w, o.add(3, 0, 2), sprucePlank);
            set(w, o.add(3, 0, 3), spruceFence);
            set(w, o.add(3, 1, 3), Blocks.TORCH.getDefaultState());
        }

        // Courtyard torch braziers
        for (int[] t : new int[][]{{2, 4}, {-3, 4}, {4, -2}}) {
            BlockPos p = o.add(t[0], 0, t[1]);
            set(w, p, darkFence);
            set(w, p.up(), Blocks.TORCH.getDefaultState());
        }
        Grounds.lay(w, o, Grounds.CAMP, r);
    }

    private static BlockPos cage(Camp c) {
        return c.pos().add(-2, 0, -4);
    }

    /** The prisoner everyone can see behind the bars until the chief falls. */
    private static void captive(World w, Camp c) {
        BlockPos at = cage(c);
        if (w.getBlockState(at.west()).getBlock() != Blocks.IRON_BARS || !captives(w, c).isEmpty()) {
            return;
        }
        set(w, at.east().up(), Blocks.IRON_BARS.getDefaultState());
        net.minecraft.entity.item.EntityArmorStand s = new net.minecraft.entity.item.EntityArmorStand(w, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        NBTTagCompound n = s.writeToNBT(new NBTTagCompound());
        n.setBoolean("ShowArms", true);
        n.setBoolean("NoBasePlate", true);
        n.setBoolean("Invulnerable", true);
        n.setInteger("DisabledSlots", 0x1F1F1F);
        NBTTagCompound pose = new NBTTagCompound();
        pose.setTag("Head", turn(34.0f, 8.0f, 0.0f));
        pose.setTag("Body", turn(6.0f, 0.0f, 0.0f));
        pose.setTag("LeftArm", turn(-38.0f, 0.0f, 24.0f));
        pose.setTag("RightArm", turn(-38.0f, 0.0f, -24.0f));
        pose.setTag("LeftLeg", turn(-4.0f, 0.0f, -3.0f));
        pose.setTag("RightLeg", turn(5.0f, 0.0f, 3.0f));
        n.setTag("Pose", pose);
        s.readFromNBT(n);
        s.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -60.0f, 0.0f);
        s.setItemStackToSlot(net.minecraft.inventory.EntityEquipmentSlot.HEAD, new ItemStack(net.minecraft.init.Items.SKULL, 1, 3));
        s.setItemStackToSlot(net.minecraft.inventory.EntityEquipmentSlot.CHEST, rags(net.minecraft.init.Items.LEATHER_CHESTPLATE));
        s.setItemStackToSlot(net.minecraft.inventory.EntityEquipmentSlot.LEGS, rags(net.minecraft.init.Items.LEATHER_LEGGINGS));
        s.addTag("ua_captive");
        w.spawnEntity(s);
    }

    private static ItemStack rags(net.minecraft.item.Item it) {
        ItemStack s = new ItemStack(it);
        ((net.minecraft.item.ItemArmor) it).setColor(s, 0x7A6A50);
        return s;
    }

    private static NBTTagList turn(float x, float y, float z) {
        NBTTagList l = new NBTTagList();
        l.appendTag(new net.minecraft.nbt.NBTTagFloat(x));
        l.appendTag(new net.minecraft.nbt.NBTTagFloat(y));
        l.appendTag(new net.minecraft.nbt.NBTTagFloat(z));
        return l;
    }

    private static List<net.minecraft.entity.item.EntityArmorStand> captives(World w, Camp c) {
        return w.getEntitiesWithinAABB(net.minecraft.entity.item.EntityArmorStand.class, new net.minecraft.util.math.AxisAlignedBB(cage(c)).grow(2.0), s -> s.getTags().contains("ua_captive"));
    }

    /** Sculpted 3x5 Command Pavilion on the west side (x=-5..-3, z=-2..2), open east toward campfire. */
    private static void commandPavilion(World w, BlockPos o, int level, Random r) {
        IBlockState primary = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR,
                level == 3 ? EnumDyeColor.RED : (level == 2 ? EnumDyeColor.BROWN : EnumDyeColor.SILVER));
        IBlockState trim = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR,
                level == 3 ? EnumDyeColor.BLACK : EnumDyeColor.RED);
        IBlockState plank = Blocks.PLANKS.getStateFromMeta(1);
        IBlockState log = Blocks.LOG.getStateFromMeta(1);
        IBlockState carpet = Blocks.CARPET.getDefaultState().withProperty(BlockColored.COLOR,
                level == 3 ? EnumDyeColor.RED : EnumDyeColor.BROWN);

        // Timber deck & carpet
        for (int dx = -5; dx <= -3; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                set(w, o.add(dx, -1, dz), plank);
                if (dx == -4 && Math.abs(dz) <= 1) {
                    set(w, o.add(dx, 0, dz), carpet);
                }
            }
        }
        // Corner timber posts
        for (int dx : new int[]{-5, -3}) {
            for (int dz : new int[]{-2, 2}) {
                set(w, o.add(dx, 0, dz), log);
                set(w, o.add(dx, 1, dz), log);
                set(w, o.add(dx, 2, dz), Blocks.SPRUCE_FENCE.getDefaultState());
            }
        }
        // Back wall (-5) & side walls (z=±2)
        for (int dz = -1; dz <= 1; ++dz) {
            set(w, o.add(-5, 0, dz), primary);
            set(w, o.add(-5, 1, dz), dz == 0 ? trim : primary);
        }
        set(w, o.add(-4, 0, -2), primary);
        set(w, o.add(-4, 1, -2), primary);
        set(w, o.add(-4, 0, 2), primary);
        set(w, o.add(-4, 1, 2), primary);

        // Pitched canopy roof peaking along x=-4 (y=3)
        for (int dz = -2; dz <= 2; ++dz) {
            boolean end = Math.abs(dz) == 2;
            set(w, o.add(-5, 2, dz), end ? trim : primary);
            set(w, o.add(-3, 2, dz), end ? trim : primary);
            set(w, o.add(-4, 3, dz), end ? trim : primary);
        }
        set(w, o.add(-4, 4, -2), Blocks.SPRUCE_FENCE.getDefaultState());
        set(w, o.add(-4, 4, 2), Blocks.SPRUCE_FENCE.getDefaultState());
        set(w, o.add(-2, 1, -2), Blocks.TORCH.getDefaultState().withProperty(BlockTorch.FACING, EnumFacing.EAST));
        set(w, o.add(-2, 1, 2), Blocks.TORCH.getDefaultState().withProperty(BlockTorch.FACING, EnumFacing.EAST));
        // Supply crate & war table inside pavilion
        set(w, o.add(-4, 0, -1), Blocks.CRAFTING_TABLE.getDefaultState());
        set(w, o.add(-4, 0, 1), Blocks.LOG.getStateFromMeta(1));
    }

    /** A 3 wide, 4 deep peaked raider tent facing +z, with corner at p. */
    private static void raiderTent(World w, BlockPos p, EnumDyeColor color) {
        IBlockState wool = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, color);
        IBlockState dark = Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, EnumDyeColor.GRAY);
        IBlockState plank = Blocks.PLANKS.getStateFromMeta(1);
        for (int dz = 0; dz < 4; ++dz) {
            set(w, p.add(1, -1, dz), plank);
            set(w, p.add(0, 0, dz), dz == 0 ? dark : wool);
            set(w, p.add(2, 0, dz), dz == 0 ? dark : wool);
            set(w, p.add(1, 2, dz), dz == 0 || dz == 3 ? dark : wool);
            set(w, p.add(0, 1, dz), Blocks.SPRUCE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.EAST));
            set(w, p.add(2, 1, dz), Blocks.SPRUCE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.WEST));
        }
        set(w, p.add(1, 0, 0), wool);
        set(w, p.add(1, 1, 0), wool);
        set(w, p.add(1, 3, 0), Blocks.SPRUCE_FENCE.getDefaultState());
        set(w, p.add(1, 3, 3), Blocks.SPRUCE_FENCE.getDefaultState());
    }

    /** Iron-bar captive cage hinting at the mercenary freed when the Bandit Chief falls. */
    private static void captiveCage(World w, BlockPos c) {
        IBlockState cobble = Blocks.COBBLESTONE.getDefaultState();
        IBlockState bars = Blocks.IRON_BARS.getDefaultState();
        IBlockState slab = Blocks.WOODEN_SLAB.getStateFromMeta(1);
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                set(w, c.add(dx, -1, dz), cobble);
                boolean edge = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                boolean door = dx == 1 && dz == 0;
                if (edge && !door) {
                    set(w, c.add(dx, 0, dz), bars);
                    set(w, c.add(dx, 1, dz), bars);
                } else if (door) {
                    set(w, c.add(dx, 1, dz), bars);
                }
                set(w, c.add(dx, 2, dz), slab);
            }
        }
        set(w, c.add(0, 3, 0), Blocks.TORCH.getDefaultState());
    }

    /** Fortified 3x3 timber lookout tower at SW corner p (x..x+2, z..z+2). */
    private static void watchtower(World w, BlockPos p, int level, Random r) {
        IBlockState log = Blocks.LOG.getStateFromMeta(1);
        IBlockState plank = Blocks.PLANKS.getStateFromMeta(1);
        IBlockState darkPlank = Blocks.PLANKS.getStateFromMeta(5);
        IBlockState fence = Blocks.SPRUCE_FENCE.getDefaultState();

        // Floor & 4 corner stilts
        for (int dx = 0; dx <= 2; ++dx) {
            for (int dz = 0; dz <= 2; ++dz) {
                set(w, p.add(dx, -1, dz), Blocks.COBBLESTONE.getDefaultState());
                set(w, p.add(dx, 3, dz), plank);
            }
        }
        for (int dx : new int[]{0, 2}) {
            for (int dz : new int[]{0, 2}) {
                for (int dy = 0; dy <= 4; ++dy) {
                    set(w, p.add(dx, dy, dz), log);
                }
                set(w, p.add(dx, 5, dz), fence);
            }
        }
        // Battlement rails at y=4
        for (int i = 0; i <= 2; ++i) {
            if (i == 1) {
                set(w, p.add(i, 4, 0), fence);
                set(w, p.add(i, 4, 2), fence);
                set(w, p.add(2, 4, i), fence);
                set(w, p.add(0, 4, i), fence);
            }
        }
        // Solid ladder spine on west face + climbable ladder at p.add(-1, dy, 1) facing WEST
        for (int dy = 0; dy <= 3; ++dy) {
            set(w, p.add(0, dy, 1), plank);
            set(w, p.add(-1, dy, 1), Blocks.LADDER.getDefaultState().withProperty(BlockLadder.FACING, EnumFacing.WEST));
        }
        set(w, p.add(0, 4, 1), Blocks.AIR.getDefaultState());

        // Level 3 champion tower: roofed lookout canopy + flaming signal brazier + bonus supply chest under stilts
        if (level >= 3) {
            for (int dx = 0; dx <= 2; ++dx) {
                for (int dz = 0; dz <= 2; ++dz) {
                    set(w, p.add(dx, 6, dz), (dx == 1 && dz == 1) ? Blocks.NETHERRACK.getDefaultState() : darkPlank);
                }
            }
            set(w, p.add(1, 7, 1), Blocks.FIRE.getDefaultState());
            BlockPos bonus = p.add(1, 0, 1);
            set(w, bonus, Blocks.CHEST.getDefaultState().withProperty(BlockChest.FACING, EnumFacing.WEST));
            fillBonusChest(w, bonus, r);
        } else {
            set(w, p.add(2, 6, 0), Blocks.TORCH.getDefaultState());
            set(w, p.add(2, 6, 2), Blocks.TORCH.getDefaultState());
            set(w, p.add(1, 0, 1), Blocks.HAY_BLOCK.getDefaultState());
        }
    }

    private static void fillBonusChest(World w, BlockPos p, Random r) {
        TileEntity te = w.getTileEntity(p);
        if (!(te instanceof TileEntityChest)) {
            return;
        }
        TileEntityChest ch = (TileEntityChest) te;
        ch.clear();
        List<ItemStack> items = new ArrayList<>();
        items.addAll(Loot.roll("bandit_camp_chest", r));
        items.add(new ItemStack(ModItems.RELIC_SHARD, 2 + r.nextInt(3)));
        items.add(new ItemStack(ModItems.SOUL_COIN, 25 + r.nextInt(26)));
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

    private static void fillChest(World w, BlockPos p, int level, Random r) {
        TileEntity te = w.getTileEntity(p);
        if (!(te instanceof TileEntityChest)) {
            return;
        }
        TileEntityChest ch = (TileEntityChest) te;
        for (int i = 0; i < ch.getSizeInventory(); ++i) {
            ch.setInventorySlotContents(i, ItemStack.EMPTY);
        }
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < level; ++i) {
            items.addAll(Loot.roll("bandit_camp_chest", r));
        }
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

    /** Spawns the camp's missing bandits: a chief plus 2 + level more. Bandits still alive at the camp count. */
    /** Selftest notes: the last gang (re)spawn, raid refusal and camp bandit death. */
    static String gangWhy = "", raidWhy = "", lastCampDeath = "";

    static List<EntityBandit> gang(World w, Camp c, int idx, Random r) {
        captive(w, c);
        List<EntityBandit> out = new ArrayList<>();
        int n = 3 + c.level;
        List<Integer> have = new ArrayList<>();
        for (EntityBandit b : w.getEntitiesWithinAABB(EntityBandit.class, new net.minecraft.util.math.AxisAlignedBB(c.pos()).grow(48.0), b -> b.isEntityAlive() && b.camp == idx)) {
            have.add(b.type());
        }
        int had = have.size();
        for (int i = 0; i < n; ++i) {
            int type = i == 0 ? EntityBandit.CHIEF : (i <= c.level - 1 ? EntityBandit.BRUTE : (i % 2 == 0 ? EntityBandit.ARCHER : EntityBandit.THUG));
            if (have.remove((Integer) type)) {
                continue;
            }
            EntityBandit b = new EntityBandit(w);
            // a spot where the whole body is clear: a bandit put with its head in a tent wall suffocates
            for (int tries = 0; tries < 8; ++tries) {
                double a = r.nextDouble() * Math.PI * 2.0;
                double rad = i == 0 ? 2.5 : 3.0 + r.nextDouble() * 2.0;
                double bx = c.x + 0.5 + Math.cos(a) * rad, bz = c.z + 0.5 + Math.sin(a) * rad;
                BlockPos at = new BlockPos(bx, c.y, bz);
                for (int k = 0; k < 4 && !(w.isAirBlock(at) && w.isAirBlock(at.up())); ++k) {
                    at = at.up();
                }
                b.setLocationAndAngles(bx, at.getY(), bz, r.nextFloat() * 360.0f, 0.0f);
                if (w.getCollisionBoxes(b, b.getEntityBoundingBox()).isEmpty() && !w.containsAnyLiquid(b.getEntityBoundingBox())) {
                    break;
                }
            }
            b.setup(type);
            if (type == EntityBandit.CHIEF) {
                b.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.MAX_HEALTH)
                        .setBaseValue(b.getMaxHealth() * (1.0 + 0.35 * (c.level - 1)));
                b.setHealth(b.getMaxHealth());
                // a level 3 camp is led by a champion
                if (c.level >= 3) {
                    b.elite(Affixes.champion(r));
                }
            } else if (i == 1 && c.level >= 2) {
                // the chief's right hand is an elite
                b.elite(Affixes.pick(r, c.level - 1));
            }
            b.camp = idx;
            b.enablePersistence();
            b.setHomePosAndDistance(c.pos(), 10);
            w.spawnEntity(b);
            out.add(b);
        }
        StringBuilder sb = new StringBuilder("had " + had + ", spawned " + out.size() + ":");
        for (EntityBandit b : out) {
            sb.append(' ').append(b.type()).append('@').append(b.getPosition().getY() - c.y).append(w.isAirBlock(b.getPosition()) ? "" : "(in block)");
        }
        gangWhy = sb.toString();
        return out;
    }

    public static void chiefDied(World w, int idx, Entity killer) {
        Data d = data(w);
        if (idx < 0 || idx >= d.camps.size()) {
            return;
        }
        Camp c = d.camps.get(idx);
        if (c.cleared) {
            return;
        }
        c.cleared = true;
        c.clearedDay = w.getWorldTime() / 24000L;
        d.markDirty();
        EntityMercenary m = new EntityMercenary(w);
        m.setLocationAndAngles(c.x + 1.5, c.y, c.z + 1.5, 0.0f, 0.0f);
        for (net.minecraft.entity.item.EntityArmorStand s : captives(w, c)) {
            // out of the cage the prisoner was seen in, with its door broken open
            m.setLocationAndAngles(s.posX, s.posY, s.posZ, -90.0f, 0.0f);
            s.setDead();
            w.setBlockState(cage(c).east().up(), Blocks.AIR.getDefaultState());
            Fx.blow(w, s.posX, s.posY + 1.0, s.posZ, "minecraft:block.anvil.land", 0.8f, 1.2f);
        }
        m.setHomePosAndDistance(c.pos(), 6);
        w.spawnEntity(m);
        String msg = "\u00a76The bandit chief has fallen and the camp scatters. \u00a77A captive mercenary offers their sword: right-click them to hire ("
                + Balance.get().mercenaryHire + " Soul Coins, " + Balance.get().mercenaryDays + " days).";
        for (EntityPlayer p : w.playerEntities) {
            if (p.getDistanceSq(c.x, c.y, c.z) < 64.0 * 64.0 || p == killer) {
                p.sendMessage(new TextComponentString(msg));
            }
        }
    }

    // ------------------------------------------------------------------ respawn and raids

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.world.isRemote || e.world.provider.getDimension() != 0 || e.world.getTotalWorldTime() % 200L != 0L) {
            return;
        }
        if (!Balance.get().bandits) {
            return;
        }
        WorldServer w = (WorldServer) e.world;
        Data d = data(w);
        long day = w.getWorldTime() / 24000L;
        long tod = w.getWorldTime() % 24000L;
        for (int i = 0; i < d.camps.size(); ++i) {
            Camp c = d.camps.get(i);
            if (c.cleared && day >= c.clearedDay + RESPAWN_DAYS && w.isBlockLoaded(c.pos()) && w.getClosestPlayer(c.x, c.y, c.z, 48.0, false) == null) {
                c.cleared = false;
                d.markDirty();
                fillChest(w, new BlockPos(c.x - 4, c.y, c.z), c.level, w.rand);
                if (c.level >= 3) {
                    fillBonusChest(w, new BlockPos(c.x + 4, c.y, c.z + 2), w.rand);
                }
                gang(w, c, i, w.rand);
            }
        }
        if (tod >= 13000L && tod < 13200L) {
            for (Clans.Clan cl : new ArrayList<>(Clans.data(w).clans.values())) {
                tryRaid(w, d, cl, day, false);
            }
        }
    }

    /** Nearest standing camp within RAID_RANGE of the clan's base, or -1. */
    static int campNear(Data d, Clans.Clan cl) {
        int best = -1;
        double bd = (double) RAID_RANGE * RAID_RANGE;
        for (int i = 0; i < d.camps.size(); ++i) {
            Camp c = d.camps.get(i);
            double dd = sq(c.x - cl.x) + sq(c.z - cl.z);
            if (!c.cleared && dd <= bd) {
                bd = dd;
                best = i;
            }
        }
        return best;
    }

    /** Rolls (or with force, always starts) tonight's raid on the clan. Returns the raiders, or an empty list. */
    public static List<EntityBandit> tryRaid(WorldServer w, Data d, Clans.Clan cl, long day, boolean force) {
        List<EntityBandit> out = new ArrayList<>();
        raidWhy = "";
        if (!cl.hasBase || cl.dim != 0 || cl.broken) {
            raidWhy = "base " + cl.hasBase + ", dim " + cl.dim + ", broken " + cl.broken;
            return out;
        }
        int idx = campNear(d, cl);
        if (idx < 0) {
            raidWhy = "no standing camp in range";
            return out;
        }
        Camp camp = d.camps.get(idx);
        if (!force && camp.lastRaidDay >= day) {
            return out;
        }
        EntityPlayer near = null;
        int r = cl.radius() + 64;
        for (EntityPlayer p : w.playerEntities) {
            if (Clans.friendlyTo(p, cl.id) && Math.abs(p.posX - cl.x) <= r && Math.abs(p.posZ - cl.z) <= r) {
                near = p;
                break;
            }
        }
        if (near == null && !force) {
            return out;
        }
        camp.lastRaidDay = day;
        d.markDirty();
        if (!force && w.rand.nextFloat() >= Balance.get().banditRaidChance) {
            return out;
        }
        double dx = camp.x - cl.x, dz = camp.z - cl.z;
        BlockPos at = null;
        double a0 = Math.atan2(dz, dx);
        // dry land just outside the border, starting on the camp's side and turning away from it
        search:
        for (int k = 0; k < 16; ++k) {
            double a = a0 + (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2) * (Math.PI / 8.0);
            // the border is a square: scale the ring so every point is outside it
            double sq = Math.max(Math.abs(Math.cos(a)), Math.abs(Math.sin(a)));
            for (int dist = cl.radius() + 8; dist <= cl.radius() + 24; dist += 8) {
                int sx = cl.x + (int) Math.round(Math.cos(a) * dist / sq), sz = cl.z + (int) Math.round(Math.sin(a) * dist / sq);
                if (!w.isBlockLoaded(new BlockPos(sx, 64, sz))) {
                    continue;
                }
                BlockPos g = ground(w, sx, sz);
                if (g != null && w.isAirBlock(g.up())) {
                    at = g;
                    break search;
                }
            }
        }
        if (at == null) {
            raidWhy = "no dry ground outside the border";
            return out;
        }
        int n = 2 + camp.level + (int) Math.min(3L, EntityUAZombie.week(w) / 2L);
        for (int i = 0; i < n; ++i) {
            EntityBandit b = new EntityBandit(w);
            int type = i == 0 && camp.level >= 2 ? EntityBandit.BRUTE : (i % 3 == 2 ? EntityBandit.ARCHER : EntityBandit.THUG);
            b.setLocationAndAngles(at.getX() + 0.5 + w.rand.nextGaussian(), at.getY(), at.getZ() + 0.5 + w.rand.nextGaussian(), 0.0f, 0.0f);
            b.setup(type);
            b.setCustomNameTag("Bandit Raider");
            if (w.rand.nextFloat() < Balance.get().banditRaidElite) {
                b.elite(Affixes.pick(w.rand, 1 + w.rand.nextInt(2)));
            }
            b.raid = cl.id;
            b.enablePersistence();
            w.spawnEntity(b);
            out.add(b);
        }
        String dir = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? "east" : "west") : (dz > 0 ? "south" : "north");
        Clans.tell(w, cl, "\u00a7c\u00a7lBandit raid! \u00a7c" + n + " raiders from the camp to the " + dir + " are coming for the Base Core.");
        return out;
    }

    // ------------------------------------------------------------------ admin command

    /** /uabandits list | camp [level] | raid [clan] */
    public static class Command extends CommandBase {
        @Override
        public String getName() {
            return "uabandits";
        }

        @Override
        public String getUsage(ICommandSender s) {
            return "/uabandits list | camp [1-3] | raid <clan>";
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
                case "list": {
                    s.sendMessage(new TextComponentString("\u00a76" + d.camps.size() + " bandit camps"));
                    for (int i = 0; i < d.camps.size(); ++i) {
                        Camp c = d.camps.get(i);
                        s.sendMessage(new TextComponentString("\u00a77#" + i + " L" + c.level + " at " + c.x + " " + c.y + " " + c.z
                                + (c.cleared ? " \u00a7a(cleared day " + c.clearedDay + ")" : "")));
                    }
                    return;
                }
                case "camp": {
                    EntityPlayer p = getCommandSenderAsPlayer(s);
                    int level = a.length > 1 ? parseInt(a[1], 1, 3) : 1;
                    BlockPos at = ground(p.world, (int) Math.floor(p.posX) + 8, (int) Math.floor(p.posZ));
                    if (at == null || p.world.provider.getDimension() != 0) {
                        throw new CommandException("No ground here for a camp.");
                    }
                    create(p.world, at, level, p.world.rand);
                    s.sendMessage(new TextComponentString("\u00a76Bandit camp L" + level + " built at " + at.getX() + " " + at.getY() + " " + at.getZ()));
                    return;
                }
                case "raid": {
                    if (a.length < 2) {
                        throw new WrongUsageException(this.getUsage(s));
                    }
                    Clans.Clan cl = Clans.byName(w, buildString(a, 1));
                    if (cl == null) {
                        throw new CommandException("No clan named " + buildString(a, 1));
                    }
                    List<EntityBandit> l = tryRaid(w, d, cl, w.getWorldTime() / 24000L, true);
                    s.sendMessage(new TextComponentString(l.isEmpty() ? "\u00a7cNo raid: the clan needs a base with a standing camp within "
                            + RAID_RANGE + " blocks." : "\u00a76Raid sent: " + l.size() + " bandits."));
                    return;
                }
                default:
                    throw new WrongUsageException(this.getUsage(s));
            }
        }
    }
}
