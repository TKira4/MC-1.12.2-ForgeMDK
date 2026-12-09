package com.imba.undyingarcana;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.block.BlockStainedGlass;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * The Terrain rule of a Domain Weave: walls, ice, pillars, magma or webs that exist only while the
 * domain is open. Only air, plants, snow, water and plain ground are ever replaced (never a block with
 * a tile entity, an unbreakable block, a clan base or spawn), nothing drops, the blocks cannot be
 * broken, and every change is written to world data at once, so a crash puts everything back on load.
 */
@Mod.EventBusSubscriber(modid="undyingarcana")
public final class DomainTerrain {
    static final String KEY = "ua_domain_terrain";
    static final int PER_TICK = 60;
    /** Changes not placed yet, per domain id. */
    static final Map<Long, ArrayDeque<Change>> PENDING = new HashMap<Long, ArrayDeque<Change>>();
    /** "dim:pos" of every temporary block, for the break guard. */
    static final Set<String> TEMP = new HashSet<String>();

    private DomainTerrain() {
    }

    static final class Change {
        long dom;
        int dim;
        BlockPos pos;
        IBlockState old;
        IBlockState put;
    }

    // ------------------------------------------------------------------ planning

    /** Plans the terrain of a woven domain; the blocks then appear PER_TICK at a time. */
    static void raise(World w, SpellDomains.Exp d) {
        if (w.isRemote) {
            return;
        }
        DomainRules R = d.rules;
        EntityPlayer owner = d.owner != null ? w.getPlayerEntityByUUID(d.owner) : null;
        int max = Math.max(0, Balance.get().domainWeaveTerrainMax);
        List<Change> plan = new ArrayList<Change>();
        Random rng = new Random(d.id * 31L + w.getTotalWorldTime());
        double r = d.radius;
        int cx = (int)Math.floor(d.at.x);
        int cz = (int)Math.floor(d.at.z);
        int gy = (int)Math.floor(d.at.y + 0.01) - 1;
        int dens = Math.max(1, Math.min(3, R.density));
        switch (R.terrain) {
            case 0: {
                // a wall along the shell's edge
                IBlockState wall = Blocks.STAINED_GLASS.getDefaultState().withProperty(BlockStainedGlass.COLOR, DomainTerrain.dye(d.fx()));
                int h = 2 + dens;
                int steps = (int)Math.ceil(2.0 * Math.PI * r / 0.8);
                Set<Long> cols = new HashSet<Long>();
                for (int i = 0; i < steps; ++i) {
                    double a = 2.0 * Math.PI * i / steps;
                    double rr = d.rules.shape == 2 ? r * 0.6 - 0.5 : r - 0.5;
                    int x = (int)Math.floor(d.at.x + Math.cos(a) * rr);
                    int z = (int)Math.floor(d.at.z + Math.sin(a) * rr);
                    if (d.rules.shape == 3) {
                        double m = Math.max(Math.abs(Math.cos(a)), Math.abs(Math.sin(a)));
                        x = (int)Math.floor(d.at.x + Math.cos(a) / m * (r - 0.5));
                        z = (int)Math.floor(d.at.z + Math.sin(a) / m * (r - 0.5));
                    }
                    if (!cols.add(((long)x << 32) ^ (z & 0xFFFFFFFFL))) continue;
                    int s = DomainTerrain.surface(w, x, gy, z);
                    for (int y = 1; y <= h; ++y) {
                        DomainTerrain.plan(w, d, owner, plan, new BlockPos(x, s + y, z), wall, false);
                    }
                }
                break;
            }
            case 1: {
                // an ice floor: slick for everyone, sturdy over water
                IBlockState ice = Blocks.PACKED_ICE.getDefaultState();
                float keep = dens == 1 ? 0.5f : (dens == 2 ? 0.75f : 1.0f);
                int ri = (int)Math.ceil(r);
                for (int x = -ri; x <= ri; ++x) {
                    for (int z = -ri; z <= ri; ++z) {
                        if (x * x + z * z > r * r || rng.nextFloat() > keep) continue;
                        int s = DomainTerrain.surface(w, cx + x, gy, cz + z);
                        DomainTerrain.plan(w, d, owner, plan, new BlockPos(cx + x, s, cz + z), ice, true);
                    }
                }
                break;
            }
            case 2: {
                // stone pillars to hide behind
                IBlockState st = Blocks.STONEBRICK.getDefaultState();
                int n = 2 + 4 * dens;
                for (int i = 0; i < n; ++i) {
                    double a = rng.nextDouble() * Math.PI * 2.0;
                    double rr = r * (0.3 + 0.6 * rng.nextDouble());
                    int x = (int)Math.floor(d.at.x + Math.cos(a) * rr);
                    int z = (int)Math.floor(d.at.z + Math.sin(a) * rr);
                    int s = DomainTerrain.surface(w, x, gy, z);
                    int h = 3 + rng.nextInt(3);
                    for (int y = 1; y <= h; ++y) {
                        DomainTerrain.plan(w, d, owner, plan, new BlockPos(x, s + y, z), st, false);
                        if (dens >= 3) {
                            DomainTerrain.plan(w, d, owner, plan, new BlockPos(x + 1, s + y, z), st, false);
                        }
                    }
                }
                break;
            }
            case 3: {
                // a ring of magma under the edge: it burns whoever stands on it
                IBlockState mag = Blocks.MAGMA.getDefaultState();
                int ri = (int)Math.ceil(r);
                double inner = r - 1.0 - dens;
                for (int x = -ri; x <= ri; ++x) {
                    for (int z = -ri; z <= ri; ++z) {
                        double hd2 = x * x + z * z;
                        if (hd2 > r * r || hd2 < inner * inner) continue;
                        int s = DomainTerrain.surface(w, cx + x, gy, cz + z);
                        DomainTerrain.plan(w, d, owner, plan, new BlockPos(cx + x, s, cz + z), mag, true);
                    }
                }
                break;
            }
            case 4: {
                // cobwebs: enemies stick, so do you
                IBlockState web = Blocks.WEB.getDefaultState();
                int n = 8 * dens;
                for (int i = 0; i < n; ++i) {
                    double a = rng.nextDouble() * Math.PI * 2.0;
                    double rr = r * (0.25 + 0.7 * rng.nextDouble());
                    int x = (int)Math.floor(d.at.x + Math.cos(a) * rr);
                    int z = (int)Math.floor(d.at.z + Math.sin(a) * rr);
                    int s = DomainTerrain.surface(w, x, gy, z);
                    DomainTerrain.plan(w, d, owner, plan, new BlockPos(x, s + 1, z), web, false);
                }
                break;
            }
        }
        if (plan.size() > max) {
            plan = plan.subList(0, max);
        }
        ArrayDeque<Change> q = PENDING.computeIfAbsent(d.id, k -> new ArrayDeque<Change>());
        q.addAll(plan);
    }

    /** The top solid block of a column near the floor height. */
    static int surface(World w, int x, int gy, int z) {
        for (int y = gy + 3; y >= gy - 4; --y) {
            BlockPos p = new BlockPos(x, y, z);
            IBlockState s = w.getBlockState(p);
            if (s.getMaterial().blocksMovement() || s.getMaterial().isLiquid()) {
                return y;
            }
        }
        return gy;
    }

    private static void plan(World w, SpellDomains.Exp d, EntityPlayer owner, List<Change> plan, BlockPos pos, IBlockState put, boolean ground) {
        if (!DomainTerrain.replaceable(w, pos, owner, ground)) {
            return;
        }
        Change c = new Change();
        c.dom = d.id;
        c.dim = d.dim;
        c.pos = pos;
        c.put = put;
        plan.add(c);
    }

    /** Air, plants, snow and water anywhere; plain ground (grass, dirt, sand, snow) only for a floor. */
    static boolean replaceable(World w, BlockPos pos, EntityPlayer owner, boolean ground) {
        if (pos.getY() < 1 || pos.getY() > 250 || !w.isBlockLoaded(pos)) {
            return false;
        }
        if (TEMP.contains(DomainTerrain.key(w.provider.getDimension(), pos)) || w.getTileEntity(pos) != null) {
            return false;
        }
        IBlockState s = w.getBlockState(pos);
        Block b = s.getBlock();
        if (b.hasTileEntity(s) || s.getBlockHardness(w, pos) < 0.0f) {
            return false;
        }
        if (Clans.baseAt(w, pos) != null) {
            return false;
        }
        if (owner != null && w.getMinecraftServer() != null && w.getMinecraftServer().isBlockProtected(w, pos, owner)) {
            return false;
        }
        boolean soft = s.getMaterial() == Material.AIR || b instanceof BlockBush || b instanceof BlockSnow || b == Blocks.SNOW_LAYER
                || (b instanceof BlockLiquid && s.getMaterial() == Material.WATER) || s.getMaterial() == Material.VINE;
        if (soft) {
            return true;
        }
        return ground && (b == Blocks.GRASS || b == Blocks.DIRT || b == Blocks.SAND || b == Blocks.SNOW || b == Blocks.GRAVEL || b == Blocks.MYCELIUM);
    }

    static EnumDyeColor dye(int fx) {
        EnumDyeColor[] map = {EnumDyeColor.SILVER, EnumDyeColor.ORANGE, EnumDyeColor.LIGHT_BLUE, EnumDyeColor.YELLOW, EnumDyeColor.GREEN, EnumDyeColor.BROWN,
            EnumDyeColor.MAGENTA, EnumDyeColor.LIME, EnumDyeColor.PURPLE, EnumDyeColor.RED, EnumDyeColor.BLACK, EnumDyeColor.WHITE, EnumDyeColor.YELLOW, EnumDyeColor.GREEN};
        return fx >= 0 && fx < map.length ? map[fx] : EnumDyeColor.PURPLE;
    }

    static String key(int dim, BlockPos pos) {
        return dim + ":" + pos.toLong();
    }

    // ------------------------------------------------------------------ placing and restoring

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        World w = e.world;
        if (e.phase != TickEvent.Phase.END || w.isRemote || PENDING.isEmpty()) {
            return;
        }
        int dim = w.provider.getDimension();
        Data data = null;
        int budget = PER_TICK;
        Iterator<Map.Entry<Long, ArrayDeque<Change>>> it = PENDING.entrySet().iterator();
        while (it.hasNext() && budget > 0) {
            ArrayDeque<Change> q = it.next().getValue();
            if (!q.isEmpty() && q.peek().dim != dim) continue;
            while (!q.isEmpty() && budget > 0) {
                Change c = q.poll();
                --budget;
                if (!DomainTerrain.replaceable(w, c.pos, null, c.put.getBlock() == Blocks.PACKED_ICE || c.put.getBlock() == Blocks.MAGMA)) continue;
                c.old = w.getBlockState(c.pos);
                if (data == null) {
                    data = DomainTerrain.data(w);
                }
                data.list.add(c);
                data.markDirty();
                TEMP.add(DomainTerrain.key(dim, c.pos));
                w.setBlockState(c.pos, c.put, 2);
            }
            if (q.isEmpty()) {
                it.remove();
            }
        }
    }

    /** Puts back every block a domain changed (and drops the ones not placed yet). */
    static int lower(World w, long dom) {
        PENDING.remove(dom);
        if (w == null || w.isRemote || w.getMinecraftServer() == null) {
            return 0;
        }
        Data data = DomainTerrain.data(w);
        int n = 0;
        Iterator<Change> it = data.list.iterator();
        while (it.hasNext()) {
            Change c = it.next();
            if (c.dom != dom) continue;
            World cw = w.getMinecraftServer().getWorld(c.dim);
            if (cw == null) continue;
            DomainTerrain.restore(cw, c);
            it.remove();
            ++n;
        }
        if (n > 0) {
            data.markDirty();
        }
        return n;
    }

    private static void restore(World w, Change c) {
        TEMP.remove(DomainTerrain.key(c.dim, c.pos));
        IBlockState now = w.getBlockState(c.pos);
        // only undo our own block: if something else replaced it since, leave that alone
        if (now.getBlock() == c.put.getBlock()) {
            w.setBlockState(c.pos, c.old, 2);
        }
    }

    /** After a crash no domain is open any more: everything left in the data goes back. */
    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load e) {
        World w = e.getWorld();
        if (w.isRemote || w.getMinecraftServer() == null) {
            return;
        }
        try {
            DomainTerrain.restoreDim(w);
        }
        catch (RuntimeException ex) {
            org.apache.logging.log4j.LogManager.getLogger("UA-domains").warn("Could not restore domain terrain", ex);
        }
    }

    static int restoreDim(World w) {
        int dim = w.provider.getDimension();
        Data data = DomainTerrain.data(w);
        int n = 0;
        Iterator<Change> it = data.list.iterator();
        while (it.hasNext()) {
            Change c = it.next();
            if (c.dim != dim || SpellDomains.liveId(c.dom)) continue;
            DomainTerrain.restore(w, c);
            it.remove();
            ++n;
        }
        if (n > 0) {
            data.markDirty();
        }
        return n;
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (!TEMP.isEmpty() && TEMP.contains(DomainTerrain.key(e.getWorld().provider.getDimension(), e.getPos()))) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplode(ExplosionEvent.Detonate e) {
        if (TEMP.isEmpty()) {
            return;
        }
        int dim = e.getWorld().provider.getDimension();
        e.getAffectedBlocks().removeIf(p -> TEMP.contains(DomainTerrain.key(dim, p)));
    }

    // ------------------------------------------------------------------ world data

    public static class Data extends WorldSavedData {
        final List<Change> list = new ArrayList<Change>();

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            this.list.clear();
            NBTTagList l = n.getTagList("c", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < l.tagCount(); ++i) {
                NBTTagCompound t = l.getCompoundTagAt(i);
                Change c = new Change();
                c.dom = t.getLong("d");
                c.dim = t.getInteger("m");
                c.pos = BlockPos.fromLong(t.getLong("p"));
                c.old = Block.getStateById(t.getInteger("o"));
                c.put = Block.getStateById(t.getInteger("n"));
                this.list.add(c);
            }
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound n) {
            NBTTagList l = new NBTTagList();
            for (Change c : this.list) {
                NBTTagCompound t = new NBTTagCompound();
                t.setLong("d", c.dom);
                t.setInteger("m", c.dim);
                t.setLong("p", c.pos.toLong());
                t.setInteger("o", Block.getStateId(c.old));
                t.setInteger("n", Block.getStateId(c.put));
                l.appendTag(t);
            }
            n.setTag("c", l);
            return n;
        }
    }

    static Data data(World w) {
        World ow = w.getMinecraftServer() != null ? w.getMinecraftServer().getWorld(0) : w;
        if (ow == null) {
            ow = w;
        }
        Data d = (Data)ow.getMapStorage().getOrLoadData(Data.class, KEY);
        if (d == null) {
            d = new Data(KEY);
            ow.getMapStorage().setData(KEY, d);
        }
        return d;
    }
}
