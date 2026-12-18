package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;

/** Self test for 0.15.0 gate dungeons: the dimension, layouts, building, a full run with every room type, failing, keys, breaks and the safety rules. */
final class GateSelfTest {
    static BlockPos P;
    static Gates.Gate g1, g2, g3;
    static Gates.Run run1, run2;
    static long seed;
    static long T;
    static ClanSelfTest.TP a2, b2, solo2, breaker;
    static int run1Slot;

    private GateSelfTest() {
    }

    static ClanSelfTest.TP tp(WorldServer w, String name, BlockPos at) {
        ClanSelfTest.TP p = new ClanSelfTest.TP(w, name);
        p.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180.0f, 0.0f);
        return p;
    }

    static void at(ClanSelfTest.TP p, BlockPos b) {
        p.setPosition(b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
    }

    static int idx(GateLayout l, int type) {
        for (int i = 0; i < l.rooms.size(); ++i) {
            if (l.rooms.get(i).type == type) {
                return i;
            }
        }
        return -1;
    }

    static BlockPos c(Gates.Run r, int i) {
        return GateBuilder.center(r.origin, r.layout.rooms.get(i));
    }

    static void tick(WorldServer gw, Gates.Run r, long step) {
        T += step;
        GateRooms.tick(gw, r, T);
    }

    static void killRoom(WorldServer gw, Gates.Run r, int i) {
        for (EntityLiving m : r.rooms[i].mobs) {
            m.setDead();
        }
        for (EntityLiving m : gw.getEntitiesWithinAABB(EntityLiving.class, GateRooms.box(r, i).grow(3.0), e -> e instanceof IMob)) {
            m.setDead();
        }
    }

    /** A wraith of the room, held still at a spot. */
    static EntityWraith hidden(WorldServer gw, Gates.Run r, int i, BlockPos at) {
        EntityWraith x = Gates.wraith(gw, at);
        x.setNoAI(true);
        Gates.spawn(gw, x, r, i, 1.0, 0.0);
        r.rooms[i].mobs.add(x);
        return x;
    }

    /** In the room, above its floor and clear of its blocks. */
    static boolean reachable(WorldServer gw, Gates.Run r, int i, EntityLiving m) {
        return m.isEntityAlive() && GateBuilder.inside(r.origin, r.layout.rooms.get(i), m.posX, m.posY, m.posZ)
                && gw.getCollisionBoxes(null, m.getEntityBoundingBox()).isEmpty() && gw.getBlockState(new BlockPos(m).down(2)).getMaterial().blocksMovement();
    }

    static boolean doorsAre(WorldServer gw, Gates.Run r, int i, net.minecraft.block.Block b) {
        List<BlockPos> cells = GateBuilder.allDoorCells(r.origin, r.layout.rooms.get(i));
        for (BlockPos p : cells) {
            if (gw.getBlockState(p).getBlock() != b) {
                return false;
            }
        }
        return !cells.isEmpty();
    }

    /** Kills for real (death event, drops), whatever damage caps the monster has. */
    static void kill(EntityLivingBase e) {
        e.attackEntityFrom(DamageSource.OUT_OF_WORLD, 1.0e6f);
        if (e.getHealth() > 0.0f) {
            e.setHealth(0.0f);
            e.onDeath(DamageSource.OUT_OF_WORLD);
        }
    }

    static double hpMod(EntityLivingBase e) {
        AttributeModifier m = e.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).getModifier(Gates.HP_ID);
        return m == null ? 0.0 : m.getAmount();
    }

    static boolean chestWithItems(WorldServer w, BlockPos p) {
        TileEntity te = w.getTileEntity(p);
        if (!(te instanceof TileEntityChest)) {
            return false;
        }
        TileEntityChest ch = (TileEntityChest) te;
        for (int s = 0; s < ch.getSizeInventory(); ++s) {
            if (!ch.getStackInSlot(s).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    static Gates.Gate make(ClanSelfTest.Run r, BlockPos at, int rank, int theme) {
        Gates.Gate s = Gates.site(r.w, at.getX(), at.getZ(), 0, false);
        if (s == null) {
            return null;
        }
        return Gates.create(r.w, s, rank, theme, false, "");
    }

    private static Clans.Clan clan(WorldServer w, String id, EntityPlayer... ps) {
        Clans.Clan c = new Clans.Clan();
        c.id = c.name = id;
        for (EntityPlayer p : ps) {
            c.members.put(p.getUniqueID().toString(), 0);
        }
        Clans.data(w).clans.put(id, c);
        return c;
    }

    /** Standing room for a player: inside the room, clear of blocks, with a floor. */
    static boolean stands(WorldServer gw, Gates.Run r, int i, net.minecraft.util.math.Vec3d v) {
        return GateBuilder.inside(r.origin, r.layout.rooms.get(i), v.x, v.y, v.z)
                && gw.getCollisionBoxes(null, new AxisAlignedBB(v.x - 0.3, v.y, v.z - 0.3, v.x + 0.3, v.y + 1.8, v.z + 0.3)).isEmpty()
                && gw.getBlockState(new BlockPos(v).down()).getMaterial().blocksMovement();
    }

    static void run(ClanSelfTest.Run r) {
        Gates.TESTERS.clear();
        Gates.buildPeakNanos = 0L;
        Gates.buildSlowTicks = 0;
        WorldServer gw = Gates.gateWorld();
        // ---- the dimension
        r.check(DimensionManager.isDimensionRegistered(GateDimension.ID) && gw != null && gw.provider instanceof GateDimension.Provider,
                "the gate dimension (" + GateDimension.ID + ") is registered and loads");
        BlockPos far = new BlockPos(-3000, 64, -3000);
        r.check(gw != null && !gw.provider.hasSkyLight() && !gw.provider.canRespawnHere() && gw.isAirBlock(far) && gw.getBiome(far) == Biomes.VOID,
                "gate chunks are empty void, dark, and nobody respawns there");
        // ---- layouts
        StringBuilder bad = new StringBuilder();
        Set<String> sigs = new HashSet<String>();
        for (int rank = 0; rank < 6; ++rank) {
            for (long sd = 1; sd <= 40; ++sd) {
                GateLayout l = GateLayout.generate(sd, rank);
                int nonBoss = 0;
                Set<String> cells = new HashSet<String>();
                boolean mini = false;
                for (GateLayout.Room room : l.rooms) {
                    if (room.type != GateLayout.BOSS) {
                        ++nonBoss;
                    }
                    mini |= room.type == GateLayout.MINIBOSS;
                    cells.add(room.gx + "," + room.gz);
                }
                if (nonBoss != GateLayout.ROOMS[rank] || l.boss() == null || !l.connected() || l.rooms.get(0).type != GateLayout.START
                        || cells.size() != l.rooms.size() || mini != (rank >= 4)) {
                    bad.append(" r").append(rank).append("s").append(sd);
                }
                if (!GateLayout.generate(sd, rank).signature().equals(l.signature())) {
                    bad.append(" nondet").append(sd);
                }
                if (rank == 2) {
                    sigs.add(l.signature());
                }
            }
        }
        r.check(bad.length() == 0, "layouts: room count per rank, a boss, all reachable, no overlap, mini-boss only at A/S, same seed same layout" + bad);
        r.check(sigs.size() > 30, "different seeds give different layouts (" + sigs.size() + "/40)");
        seed = -1;
        for (long sd = 1; sd < 3000 && seed < 0; ++sd) {
            GateLayout l = GateLayout.generate(sd, 3);
            if (idx(l, GateLayout.COMBAT) > 0 && idx(l, GateLayout.TRAP) > 0 && idx(l, GateLayout.PUZZLE) > 0 && idx(l, GateLayout.REST) > 0 && idx(l, GateLayout.TREASURE) > 0
                    // the trap and puzzle steps below play these two styles
                    && l.rooms.get(idx(l, GateLayout.TRAP)).style == GateLayout.TRAP_FLAME_GRID && l.rooms.get(idx(l, GateLayout.PUZZLE)).style == GateLayout.PUZ_SIMON_PILLARS) {
                seed = sd;
            }
        }
        r.check(seed > 0, "a rank B layout with combat, trap, puzzle, rest and treasure rooms exists (seed " + seed + ")");
        int[] ranks = new int[6];
        java.util.Random rr = new java.util.Random(5);
        for (int i = 0; i < 300; ++i) {
            ++ranks[Gates.rollRank(r.w, rr)];
        }
        r.check(EntityUAZombie.week(r.w) > 0 || ranks[2] + ranks[3] + ranks[4] + ranks[5] == 0 && ranks[0] > 0 && ranks[1] > 0,
                "week 1 wild gates are rank E or D only (" + ranks[0] + " E, " + ranks[1] + " D)");
        // ---- ground for the gates
        // a floating platform high above the terrain: no water, trees or cliffs of the random world can reach it
        P = new BlockPos(r.s.getX() - 40, 200, r.s.getZ() + 200);
        // no real player stands here, so the autosave (every 900 ticks) would unload the gates in the middle of the test
        r.w.disableLevelSaving = true;
        for (int dx = -12; dx <= 60; ++dx) {
            for (int dz = -24; dz <= 24; ++dz) {
                r.w.setBlockState(P.add(dx, -1, dz), Blocks.STONE.getDefaultState(), 2);
                r.w.setBlockState(P.add(dx, -2, dz), Blocks.STONE.getDefaultState(), 2);
                for (int dy = 0; dy <= 9; ++dy) {
                    r.w.setBlockState(P.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
        for (Entity e : r.w.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(P.add(-14, -3, -26), P.add(62, 12, 26)), e -> !(e instanceof EntityPlayer))) {
            e.setDead();
        }
        for (int dy = 0; dy < 3; ++dy) {
            r.w.setBlockState(P.add(1, dy, 18), Blocks.STONE.getDefaultState(), 2);
        }
        r.check(Gates.site(r.w, P.getX(), P.getZ() + 18, 0, false) == null, "a gate will not stand on uneven ground");
        String why = "";
        g1 = make(r, P, 3, 0);
        why += g1 == null ? " g1: " + Gates.siteWhy : "";
        g2 = make(r, P.add(20, 0, 0), 0, 1);
        why += g2 == null ? " g2: " + Gates.siteWhy : "";
        g3 = make(r, P.add(40, 0, 0), 0, 1);
        why += g3 == null ? " g3: " + Gates.siteWhy : "";
        r.check(g1 != null && g2 != null && g3 != null, "gates fit on level ground" + why);
        if (g1 == null || g2 == null || g3 == null) {
            return;
        }
        g1.seed = seed;
        Gates.data().markDirty();
        r.check(r.w.getBlockState(g1.pos()).getBlock() == GateBlocks.PORTAL && r.w.getBlockState(g1.pos()).getValue(GateBlocks.Portal.RANK) == 3
                && r.w.getBlockState(g1.pos().add(-2, 0, 0)).getBlock() == GateBlocks.FRAME && r.w.getBlockState(g1.pos().add(0, 4, 0)).getBlock() == GateBlocks.FRAME,
                "a gate stands: frame ring and a portal face tinted by rank");
        // ---- joining: the party cap
        long now = Gates.now();
        String[] names = {"GateA", "GateB", "GateC", "GateD", "GateE", "GateF"};
        String last = null;
        int ok = 0;
        ClanSelfTest.TP first = null;
        for (String n : names) {
            ClanSelfTest.TP p = tp(r.w, n, P.add(0, 0, 2));
            if (first == null) {
                first = p;
            }
            last = Gates.join(p, g1, now);
            if (last == null) {
                ++ok;
            }
        }
        run1 = Gates.runOf(g1);
        r.check(ok == 5 && last != null && last.startsWith("The gate is full"), "rank B takes 5 players, the 6th is turned away (" + last + ")");
        r.check(run1 != null && run1.state == Gates.BUILDING && !run1.queue.isEmpty() && run1.waiting.size() == 5, "the first player starts a run that builds its dungeon");
        // ---- clan and allies of anybody inside come in freely: past the player limit, and after the gate sealed
        ClanSelfTest.TP mate = tp(r.w, "GateMate", P.add(0, 0, 2)), ally = tp(r.w, "GateAlly", P.add(0, 0, 2)), rival = tp(r.w, "GateRival", P.add(0, 0, 2));
        Clans.Clan ca = clan(r.w, "ua_gate_a", first, mate), cb = clan(r.w, "ua_gate_b", ally);
        clan(r.w, "ua_gate_c", rival);
        ca.allies.add(cb.id);
        cb.allies.add(ca.id);
        Clans.data(r.w).reindex();
        String full = Gates.join(rival, g1, now);
        boolean free = Gates.join(mate, g1, now) == null && Gates.join(ally, g1, now) == null && run1.members.size() == 7;
        for (ClanSelfTest.TP p : new ClanSelfTest.TP[]{mate, ally}) {
            run1.members.remove(p.getUniqueID());
            run1.waiting.remove(p.getUniqueID());
        }
        run1.party = 5;
        run1.state = Gates.SEALED;
        boolean late = Gates.refuse(run1, mate, now) == null && Gates.refuse(run1, ally, now) == null;
        String shut = Gates.refuse(run1, rival, now);
        run1.state = Gates.BUILDING;
        for (String id : new String[]{"ua_gate_a", "ua_gate_b", "ua_gate_c"}) {
            Clans.data(r.w).clans.remove(id);
        }
        Clans.data(r.w).reindex();
        r.check(free && full != null && full.startsWith("The gate is full"), "a clanmate and an ally join a full gate, another clan does not (" + full + ")");
        r.check(late && shut != null && shut.startsWith("The gate has sealed"), "a clanmate and an ally follow into a sealed gate, another clan does not (" + shut + ")");
        net.minecraft.nbt.NBTTagCompound o = Stats.data(first).getCompoundTag("ua_gate_origin");
        r.check(o.getInteger("dim") == 0 && Math.abs(o.getDouble("z") - (g1.z + 0.5 + 3.0)) < 0.01, "entering saves where to come home: in front of the gate, on your side");
        ClanSelfTest.TP solo = tp(r.w, "GateSolo", P.add(20, 0, 2));
        r.check(Gates.join(solo, g2, now) == null && Gates.runOf(g2) != null, "a second gate gets its own run and slot");
        run2 = Gates.runOf(g2);
        r.check(run2 != null && run2.slot != run1.slot, "runs use different slots (" + (run2 == null ? -1 : run2.slot) + " vs " + run1.slot + ")");
    }

    static void inside(ClanSelfTest.Run r) {
        if (run1 == null) {
            return;
        }
        WorldServer gw = Gates.gateWorld();
        // building is spread over ticks by time; check the tick cost, then finish it here
        double peak = Gates.buildPeakNanos / 1.0e6;
        int left = run1.queue.size() + (run2 == null ? 0 : run2.queue.size());
        // the builder takes 8 ms a tick; no build tick may reach the server's 50 ms budget
        r.check(Gates.buildPeakNanos > 0L && peak < 50.0,
                String.format("building two dungeons never lags the server (longest build tick %.1f ms, %d ticks over 20 ms, %d blocks left after 3 s)", peak, Gates.buildSlowTicks, left));
        Gates.finishBuilds();
        long now = Gates.now();
        T = now;
        r.check(run1.state == Gates.OPEN && run1.openUntil > now && run1.deadline > run1.openUntil, "the dungeon finished building and opened (" + Gates.STATE[run1.state] + ")");
        BlockPos c0 = c(run1, 0);
        GateLayout.Room start = run1.layout.rooms.get(0);
        boolean door = false;
        for (int d = 0; d < 4; ++d) {
            if (start.door[d]) {
                door = gw.isAirBlock(GateBuilder.doorCells(run1.origin, start, d).get(0));
            }
        }
        r.check(gw.getBlockState(c0).getBlock() == GateBlocks.EXIT && !gw.isAirBlock(c0.down()) && gw.getBlockState(c0.add(7, 1, 5)).getBlock() == Blocks.STONEBRICK
                && !gw.isAirBlock(c0.up(GateLayout.H)) && door, "the entrance room is built: floor, Crypt walls, ceiling, an open doorway and the exit pad");
        r.check(gw.getLightFor(EnumSkyBlock.BLOCK, c0.add(2, 1, 2)) >= 6, "rooms are lit (" + gw.getLightFor(EnumSkyBlock.BLOCK, c0.add(2, 1, 2)) + ")");
        a2 = tp(gw, "GateA", c0.add(3, 0, 0));
        b2 = tp(gw, "GateB", c0.add(-3, 0, 0));
        a2.makeVulnerable(400.0f);
        Gates.TESTERS.add(a2);
        Gates.TESTERS.add(b2);
        r.check(run1.inside().size() == 2, "members in the dungeon count as inside (" + run1.inside().size() + ")");
        // ---- combat room
        int ic = idx(run1.layout, GateLayout.COMBAT);
        at(a2, c(run1, ic).add(2, 0, 0));
        r.check(GateRooms.sealed(run1) < 0 && run1.roomAt(b2.posX, b2.posY, b2.posZ) == 0, "no room is sealed yet, and one player still stands in the entrance room");
        tick(gw, run1, 1);
        Gates.RoomRun rc = run1.rooms[ic];
        r.check(run1.roomAt(b2.posX, b2.posY, b2.posZ) == ic && b2.getDistance(a2) < 0.1 && GateRooms.sealed(run1) == ic, "one player walks into a room: the other is drawn in beside them");
        at(b2, c0.add(-3, 0, 0));
        boolean back = run1.roomAt(b2.posX, b2.posY, b2.posZ) == 0;
        Gates.admit(run1, b2);
        r.check(back && run1.roomAt(b2.posX, b2.posY, b2.posZ) == ic && b2.getDistance(a2) < 0.1, "whoever enters the gate while a room is sealed joins the party inside it (" + b2.getPosition() + ")");
        // everybody died: whoever returns must land inside the sealed room, whatever its floor looks like
        List<net.minecraft.entity.player.EntityPlayerMP> living = new ArrayList<net.minecraft.entity.player.EntityPlayerMP>(Gates.TESTERS);
        Gates.TESTERS.clear();
        StringBuilder noEntry = new StringBuilder();
        int entries = 0;
        for (Gates.Run q : new Gates.Run[]{run1, run2}) {
            for (int i = 0; i < q.rooms.length; ++i) {
                if (q.layout.rooms.get(i).locks()) {
                    ++entries;
                    if (!stands(gw, q, i, GateRooms.entry(gw, q, i, null))) {
                        noEntry.append(" type ").append(q.layout.rooms.get(i).type).append(" style ").append(q.layout.rooms.get(i).style).append(" at ").append(GateRooms.entry(gw, q, i, null));
                    }
                }
            }
        }
        Gates.TESTERS.addAll(living);
        r.check(entries > 5 && noEntry.length() == 0, "with nobody left inside, every sealed room has a safe spot to return to (" + entries + " rooms)" + noEntry);
        at(b2, c(run1, ic).add(-2, 0, 0));
        r.check(rc.state == 1 && doorsAre(gw, run1, ic, GateBlocks.RUNE_DOOR), "walking into a combat room seals its doors with runes");
        tick(gw, run1, 15);
        double want = Gates.rankHp(3) * Gates.partyHp(2) - 1.0;
        r.check(!rc.mobs.isEmpty() && Math.abs(hpMod(rc.mobs.get(0)) - want) < 0.01, "the first wave spawns, scaled for rank B and 2 players (x" + String.format("%.2f", hpMod(rc.mobs.isEmpty() ? null : rc.mobs.get(0)) + 1.0) + ")");
        // ---- wraiths pass through walls: one behind a wall, and one resting under the floor, must come back within reach
        EntityWraith away = hidden(gw, run1, ic, c(run1, ic).add(0, 1, run1.layout.rooms.get(ic).half() + 5));
        EntityWraith under = hidden(gw, run1, ic, c(run1, ic).add(3, 0, 0));
        // rooms have sunken floors and pits: look for a spot that counts as inside but that neither player can see
        boolean unseen = false;
        for (int k = 0; k < 3 * 121 && !unseen; ++k) {
            BlockPos u = c(run1, ic).add(k % 11 - 5, k / 121 - 2, k / 11 % 11 - 5);
            under.setPosition(u.getX() + 0.5, u.getY() + 0.1, u.getZ() + 0.5);
            unseen = !a2.canEntityBeSeen(under) && !b2.canEntityBeSeen(under) && !gw.getCollisionBoxes(null, under.getEntityBoundingBox()).isEmpty();
        }
        boolean wasIn = GateBuilder.inside(run1.origin, run1.layout.rooms.get(ic), under.posX, under.posY, under.posZ);
        BlockPos was = new BlockPos(under);
        tick(gw, run1, 5);
        boolean phasing = !GateBuilder.inside(run1.origin, run1.layout.rooms.get(ic), away.posX, away.posY, away.posZ);
        tick(gw, run1, GateRooms.HIDE_TICKS);
        r.check(phasing && reachable(gw, run1, ic, away), "a wraith may slip through the wall, but is called back into the sealed room (" + away.getPosition() + ")");
        r.check(wasIn && unseen && reachable(gw, run1, ic, under), "a wraith resting in the floor, out of sight, is called back too (" + was + " -> " + new BlockPos(under) + ", inside " + wasIn + ", unseen " + unseen + ")");
        // ---- something a monster summoned into the room counts as the room's and comes back as well
        EntityUAZombie kin = Gates.zombie(gw, ZType.WALKER, BiomeZombies.NONE, 0, c(run1, ic).add(2, 0, 2));
        Gates.spawn(gw, kin, run1, ic, 0.0, 0.0);
        tick(gw, run1, 5);
        kin.setPosition(kin.posX, kin.posY, kin.posZ + 40.0);
        tick(gw, run1, 5);
        r.check(rc.mobs.contains(kin) && GateBuilder.inside(run1.origin, run1.layout.rooms.get(ic), kin.posX, kin.posY, kin.posZ), "a summoned monster that leaves the sealed room is brought back");
        int waves = 0;
        for (int k = 0; k < 12 && rc.state == 1; ++k) {
            if (!rc.mobs.isEmpty()) {
                ++waves;
            }
            killRoom(gw, run1, ic);
            tick(gw, run1, 40);
        }
        r.check(rc.state == 2 && waves == rc.waves && doorsAre(gw, run1, ic, Blocks.AIR) && run1.cleared == 1, "clearing every wave (" + waves + ") opens the doors and counts the room");
        // ---- trap room
        int it = idx(run1.layout, GateLayout.TRAP);
        BlockPos ct = c(run1, it);
        at(a2, ct.add(6, 0, 0));
        at(b2, ct.add(6, 0, 1));
        tick(gw, run1, 1);
        Gates.RoomRun rt = run1.rooms[it];
        tick(gw, run1, 45);
        boolean armed = rt.armed != null && rt.armed.length >= 3;
        float hp = a2.getHealth();
        if (armed) {
            at(a2, GateBuilder.trapTile(run1.origin, run1.layout.rooms.get(it), rt.armed[0]));
            a2.hurtResistantTime = 0;
        }
        tick(gw, run1, 30);
        r.check(armed && a2.getHealth() < hp, "trap tiles light up, then blast whoever stands on them (" + hp + " -> " + a2.getHealth() + ")");
        at(a2, ct);
        tick(gw, run1, 1);
        r.check(rt.state == 2 && doorsAre(gw, run1, it, Blocks.AIR), "reaching the plate in the middle clears the trap room");
        // ---- puzzle room
        int ip = idx(run1.layout, GateLayout.PUZZLE);
        GateLayout.Room pr = run1.layout.rooms.get(ip);
        at(a2, c(run1, ip).add(0, 0, 6));
        at(b2, c(run1, ip).add(1, 0, 6));
        tick(gw, run1, 1);
        Gates.RoomRun rp = run1.rooms[ip];
        r.check(rp.state == 1 && GateRooms.onLever(gw, a2, GateBuilder.puzzleLever(run1.origin, pr, 0)), "levers do nothing until the pillars have shown their order");
        tick(gw, run1, 30);
        for (int k = 0; k < 4; ++k) {
            tick(gw, run1, 16);
        }
        int wrong = rp.order[1];
        int shownBefore = rp.shown;
        boolean blocked = GateRooms.onLever(gw, a2, GateBuilder.puzzleLever(run1.origin, pr, wrong));
        r.check(shownBefore == 4 && blocked && rp.step == 0 && rp.shown == 0 && !rp.mobs.isEmpty(), "a lever out of order resets the puzzle and the room fights back (" + rp.mobs.size() + " monsters)");
        killRoom(gw, run1, ip);
        tick(gw, run1, 60);
        for (int k = 0; k < 4; ++k) {
            tick(gw, run1, 16);
        }
        boolean flips = true;
        for (int k = 0; k < 4; ++k) {
            BlockPos lv = GateBuilder.puzzleLever(run1.origin, pr, rp.order[k]);
            flips &= !GateRooms.onLever(gw, a2, lv);
            gw.setBlockState(lv, GateBuilder.leverState(run1.origin, pr, rp.order[k], true), 3);
        }
        r.check(flips && rp.state == 2 && chestWithItems(gw, c(run1, ip)), "the right order opens the puzzle room and leaves a chest");
        // ---- rest room
        int ir = idx(run1.layout, GateLayout.REST);
        a2.setHealth(40.0f);
        at(a2, c(run1, ir).add(2, 0, 2));
        tick(gw, run1, 1);
        r.check(a2.getHealth() >= a2.getMaxHealth() - 0.01f && run1.rooms[ir].rested.contains(a2.getUniqueID()), "a rest room's shrine heals each player once");
        // ---- treasure room
        int itr = idx(run1.layout, GateLayout.TREASURE);
        at(a2, c(run1, itr).add(2, 0, 3));
        at(b2, c(run1, itr).add(-2, 0, 3));
        tick(gw, run1, 1);
        Gates.RoomRun rtr = run1.rooms[itr];
        for (int k = 0; k < 6 && rtr.state == 1; ++k) {
            tick(gw, run1, 20);
            killRoom(gw, run1, itr);
            tick(gw, run1, 40);
        }
        r.check(rtr.state == 2 && chestWithItems(gw, c(run1, itr)), "killing the hoard's guardians" + (rtr.mimic ? " (and its Mimic)" : "") + " leaves a full chest");
        // ---- the boss
        int ib = run1.layout.rooms.indexOf(run1.layout.boss());
        BlockPos cb = c(run1, ib);
        at(a2, cb.add(0, 0, -7));
        at(b2, cb.add(2, 0, -7));
        tick(gw, run1, 1);
        tick(gw, run1, 60);
        Gates.RoomRun rb = run1.rooms[ib];
        boolean right = rb.boss instanceof EntityFaction && ((EntityFaction) rb.boss).isBoss() && ((EntityFaction) rb.boss).kind() == EntityFaction.PRIEST;
        double bw = Gates.F_HP[3] * Gates.partyHp(2) - 1.0;
        r.check(right && Math.abs(hpMod(rb.boss) - bw) < 0.01, "a rank B Crypt gate's boss is the High Priest, scaled for 2 (x" + String.format("%.2f", rb.boss == null ? 0.0 : hpMod(rb.boss) + 1.0) + ")");
        int coinsA = Coins.balance(a2);
        int pay = Math.round(Gates.coins(3) * 2 * (1.0f + GateBoons.lootBonusPct(run1) / 100.0f));
        if (rb.boss != null) {
            kill(rb.boss);
        }
        tick(gw, run1, 5);
        r.check(run1.state == Gates.CLEARED && chestWithItems(gw, cb.add(0, 0, 3)) && gw.getBlockState(cb).getBlock() == GateBlocks.EXIT && doorsAre(gw, run1, ib, Blocks.AIR),
                "the boss falls: gate cleared, reward chest, exit pad, doors open");
        r.check(Coins.balance(a2) - coinsA == pay && (Stats.data(a2).getInteger("ua_gate_first") & 8) != 0,
                "each member gets Soul Coins, doubled for a first rank B clear, plus the mutators' bonus (+" + (Coins.balance(a2) - coinsA) + ")");
        r.check(!Gates.data().gates.containsKey(g1.id) && r.w.getBlockState(g1.pos()).getBlock() != GateBlocks.PORTAL && r.w.getScoreboard().getObjective("za_lb_gate") != null,
                "the Overworld gate closes once cleared, and the gate leaderboard exists");
        // ---- leave the cleared run alone (FakePlayers cannot change dimension): end it directly
        Gates.TESTERS.remove(a2);
        Gates.TESTERS.remove(b2);
        run1Slot = run1.slot;
        Gates.end(run1, false);
        r.check(!Gates.RUNS.containsKey(run1.id) && Gates.CLEARING_SLOTS.contains(run1Slot), "a finished run frees its slot and queues it for clearing");
    }

    static void fail(ClanSelfTest.Run r) {
        if (run2 == null) {
            return;
        }
        WorldServer gw = Gates.gateWorld();
        long now = Gates.now();
        T = now;
        r.check(run2.state == Gates.OPEN, "the second gate's dungeon opened too (" + Gates.STATE[run2.state] + ")");
        run2.openUntil = now - 1L;
        String sealed = Gates.join(tp(r.w, "GateLate", P.add(20, 0, 2)), g2, now);
        r.check(sealed != null && sealed.contains("sealed"), "after the 30 s window newcomers are refused (" + sealed + ")");
        solo2 = tp(gw, "GateSolo", c(run2, 0).add(3, 0, 0));
        Gates.TESTERS.add(solo2);
        // ---- block rules inside
        BlockPos wall = c(run2, 0).add(7, 1, 5);
        BlockEvent.BreakEvent br = new BlockEvent.BreakEvent(gw, wall, gw.getBlockState(wall), solo2);
        MinecraftForge.EVENT_BUS.post(br);
        BlockEvent.PlaceEvent pl = new BlockEvent.PlaceEvent(BlockSnapshot.getBlockSnapshot(gw, c(run2, 0).add(3, 0, 3)), Blocks.STONE.getDefaultState(), solo2, EnumHand.MAIN_HAND);
        MinecraftForge.EVENT_BUS.post(pl);
        r.check(br.isCanceled() && pl.isCanceled(), "players cannot break or place blocks inside a gate");
        // ---- dying inside keeps your things
        solo2.inventory.setInventorySlotContents(0, new ItemStack(Items.DIAMOND, 3));
        solo2.experienceLevel = 5;
        Gates.onDeath(new LivingDeathEvent(solo2, DamageSource.GENERIC));
        boolean emptied = solo2.inventory.getStackInSlot(0).isEmpty();
        ClanSelfTest.TP reborn = tp(r.w, "GateSolo", P.add(20, 0, 3));
        Gates.onClone(new PlayerEvent.Clone(reborn, solo2, true));
        r.check(emptied && reborn.inventory.getStackInSlot(0).getItem() == Items.DIAMOND && reborn.inventory.getStackInSlot(0).getCount() == 3 && reborn.experienceLevel == 5,
                "dying in a gate drops nothing: items and levels come back on respawn");
        // ---- logging in to a gate that is gone sends you home
        ClanSelfTest.TP lost = tp(gw, "GateLost", new BlockPos(-3000, 65, -3000));
        Gates.onLogin(new net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent(lost));
        r.check(Gates.SEND_HOME.remove(lost.getUniqueID()), "logging in inside a gate you are not running sends you home");
        // ---- a combat room, then the time runs out
        int ic = idx(run2.layout, GateLayout.COMBAT);
        if (ic < 0) {
            ic = idx(run2.layout, GateLayout.ELITE);
        }
        at(solo2, c(run2, ic).add(2, 0, 0));
        tick(gw, run2, 1);
        tick(gw, run2, 15);
        r.check(!run2.rooms[ic].mobs.isEmpty(), "monsters spawn in the second gate's first fighting room");
        Gates.TESTERS.remove(solo2);
        run2.deadline = now - 1L;
        // ---- Gate Key: opens a private gate in front of you, one at a time
        ClanSelfTest.TP holder = tp(r.w, "GateKeyHolder", P.add(0, 0, -6));
        holder.rotationYaw = 180.0f;
        ItemStack key = GateBlocks.Key.of(0);
        key.setCount(2);
        holder.setHeldItem(EnumHand.MAIN_HAND, key);
        GateBlocks.KEY.onItemRightClick(r.w, holder, EnumHand.MAIN_HAND);
        Gates.Gate kg = null;
        for (Gates.Gate g : Gates.data().gates.values()) {
            if (g.key && g.owner.equals(holder.getUniqueID().toString())) {
                kg = g;
            }
        }
        r.check(kg != null && holder.getHeldItem(EnumHand.MAIN_HAND).getCount() == 1 && kg.rank == 0, "a Gate Key opens a key gate in front of you and is used up");
        GateBlocks.KEY.onItemRightClick(r.w, holder, EnumHand.MAIN_HAND);
        r.check(holder.getHeldItem(EnumHand.MAIN_HAND).getCount() == 1, "a second key does nothing while your key gate stands");
        if (kg != null) {
            Gates.removeGate(kg, null);
        }
        ClanSelfTest.TP outsider = tp(r.w, "GateOutsider", r.s.add(0, 0, 3));
        String inBase = Gates.openKeyGate(outsider, 0);
        r.check(inBase != null && inBase.contains("another clan"), "a key gate cannot be opened inside another clan's base (" + inBase + ")");
        r.check(Shop.stack("gatekey:2").getItem() == GateBlocks.KEY && GateBlocks.Key.rankOf(Shop.stack("gatekey:2")) == 2, "the Shop sells Gate Keys by rank");
        boolean tables = true;
        for (String rk : GateBlocks.RANK) {
            tables &= Loot.cfg.tables.containsKey("gate_" + rk.toLowerCase());
        }
        r.check(tables, "loot tables gate_e .. gate_s exist");
        // ---- bosses by theme and rank
        Gates.Gate fake = new Gates.Gate();
        fake.theme = 4;
        fake.rank = 0;
        EntityLiving low = Gates.boss(gw, fake, 1, new BlockPos(-3000, 64, -3000), false);
        fake.rank = 5;
        fake.theme = 0;
        EntityLiving high = Gates.boss(gw, fake, 1, new BlockPos(-3000, 64, -3000), false);
        r.check(low instanceof EntityFrostLich && Math.abs(hpMod(low) - (Gates.LS_HP[0] - 1.0)) < 0.01 && high instanceof EntityUndyingKing,
                "Frost Vault always brings the Frost Lich (weakened at E); an S Crypt brings the Undying King");
        // ---- Gate Break: an old wild gate breaks and spills monsters
        breaker = tp(r.w, "GateBreaker", g3.pos().add(0, 0, 10));
        Gates.TESTERS.add(breaker);
        g3.createdDay -= Gates.breakDays(0) + 1;
        Gates.data().markDirty();
    }

    static void later(ClanSelfTest.Run r) {
        if (g3 == null || run2 == null) {
            return;
        }
        long now = Gates.now();
        r.check(!Gates.RUNS.containsKey(run2.id) && Gates.data().gates.get(g2.id) != null && Gates.data().gates.get(g2.id).cooldownUntil > now,
                "when time runs out the run fails; the wild gate stays, settling for 2 minutes");
        WorldServer gw = Gates.gateWorld();
        AxisAlignedBB slot = new AxisAlignedBB(run2.slot * GateBuilder.SLOT_W, 0, -GateBuilder.SLOT_W / 2, (run2.slot + 1) * GateBuilder.SLOT_W, 256, GateBuilder.SLOT_W / 2);
        int left = gw.getEntitiesWithinAABB(EntityLiving.class, slot).size();
        r.check(left == 0, "a failed run's monsters are gone (" + left + ")");
        Gates.finishBuilds();
        Gates.Data d = Gates.data();
        BlockPos c0 = GateBuilder.origin(run1Slot);
        r.check(!Gates.CLEARING_SLOTS.contains(run1Slot) && !d.slotBoxes.containsKey(run1Slot) && gw.isAirBlock(c0.down()), "a finished run's slot is cleared back to void");
        Gates.Gate g = d.gates.get(g3.id);
        List<EntityLiving> mobs = Gates.BREAK_MOBS.get(g3.id);
        r.check(g != null && g.broken && g.breakWave >= 1 && mobs != null && !mobs.isEmpty() && mobs.get(0).getTags().contains(Gates.TAG + "_bm"),
                "an old wild gate breaks and its first wave pours out (" + (mobs == null ? 0 : mobs.size()) + ")");
        String refused = Gates.join(tp(r.w, "GateLate2", g3.pos().add(0, 0, 2)), g3, now);
        r.check(refused != null && refused.contains("broken"), "a broken gate cannot be entered");
        if (g != null) {
            g.breakWave = GateBreak.WAVES;
            g.nextWave = 0L;
        }
    }

    static void boss(ClanSelfTest.Run r) {
        r.w.disableLevelSaving = false;
        r.say("gate break boss checked at server tick " + r.w.getMinecraftServer().getTickCounter() + " (an autosave falls on every 900th)");
        if (g3 == null) {
            return;
        }
        Gates.Gate g = Gates.data().gates.get(g3.id);
        Entity b = null;
        if (g != null && !g.bossUuid.isEmpty()) {
            b = r.w.getEntityFromUuid(java.util.UUID.fromString(g.bossUuid));
        }
        r.check(b instanceof EntityFaction && ((EntityFaction) b).isBoss() && b.getTags().contains(Gates.TAG + "_break"), "after the waves the gate's boss steps into the Overworld");
        if (b instanceof EntityLivingBase) {
            kill((EntityLivingBase) b);
        }
        r.check(!Gates.data().gates.containsKey(g3.id) && chestWithItems(r.w, g3.pos()), "slaying it seals the broken gate and leaves its spoils");
        List<EntityLiving> mobs = Gates.BREAK_MOBS.remove(g3.id);
        if (mobs != null) {
            for (EntityLiving m : mobs) {
                m.setDead();
            }
        }
        for (Entity e : r.w.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(P.add(-14, -3, -26), P.add(62, 12, 26)), e -> !(e instanceof EntityPlayer))) {
            e.setDead();
        }
        Gates.Gate left = Gates.data().gates.get(g2.id);
        if (left != null) {
            Gates.removeGate(left, null);
        }
        Gates.TESTERS.clear();
    }
}
