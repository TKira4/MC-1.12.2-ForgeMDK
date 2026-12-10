package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;

/** What happens in each room of a gate dungeon: sealing, waves, traps, puzzles, rest and the boss. */
final class GateRooms {
    private GateRooms() {
    }

    static void tick(WorldServer w, Gates.Run r, long now) {
        List<EntityPlayerMP> in = r.inside();
        for (EntityPlayerMP p : in) {
            if (!p.isEntityAlive() || p.isSpectator()) {
                continue;
            }
            int i = r.roomAt(p.posX, p.posY, p.posZ);
            if (i < 0) {
                continue;
            }
            GateLayout.Room room = r.layout.rooms.get(i);
            Gates.RoomRun rr = r.rooms[i];
            if (room.type == GateLayout.REST && !rr.rested.contains(p.getUniqueID())) {
                rest(w, p, rr);
            }
            if (rr.state == 0 && room.locks() && r.live()) {
                activate(w, r, i, now);
            }
        }
        for (int i = 0; i < r.rooms.length; ++i) {
            if (r.rooms[i].state == 1) {
                update(w, r, i, now, in);
            }
        }
    }

    static AxisAlignedBB box(Gates.Run r, int i) {
        GateLayout.Room room = r.layout.rooms.get(i);
        BlockPos c = GateBuilder.center(r.origin, room);
        int h = room.half();
        return new AxisAlignedBB(c.getX() - h + 1, GateBuilder.Y - 1, c.getZ() - h + 1, c.getX() + h, GateBuilder.Y + GateLayout.H, c.getZ() + h);
    }

    static List<EntityPlayerMP> inRoom(Gates.Run r, int i, List<EntityPlayerMP> in) {
        List<EntityPlayerMP> out = new ArrayList<EntityPlayerMP>();
        for (EntityPlayerMP p : in) {
            if (r.roomAt(p.posX, p.posY, p.posZ) == i) {
                out.add(p);
            }
        }
        return out;
    }

    static void say(List<EntityPlayerMP> ps, String msg) {
        for (EntityPlayerMP p : ps) {
            p.sendStatusMessage(new TextComponentString(msg), true);
        }
    }

    static void activate(WorldServer w, Gates.Run r, int i, long now) {
        GateLayout.Room room = r.layout.rooms.get(i);
        Gates.RoomRun rr = r.rooms[i];
        rr.state = 1;
        rr.wave = 0;
        rr.next = now + 10L;
        int rank = r.gate.rank;
        switch (room.type) {
            case GateLayout.COMBAT:
                rr.waves = 2 + (rank >= 3 ? 1 : 0);
                break;
            case GateLayout.TREASURE:
                rr.mimic = w.rand.nextInt(100) < 20;
                rr.waves = 1;
                break;
            case GateLayout.TRAP:
                rr.trapAt = now + 40L;
                rr.armed = null;
                break;
            case GateLayout.PUZZLE:
                List<Integer> o = new ArrayList<Integer>();
                for (int k = 0; k < 4; ++k) {
                    o.add(k);
                }
                Collections.shuffle(o, w.rand);
                rr.order = new int[]{o.get(0), o.get(1), o.get(2), o.get(3)};
                rr.step = 0;
                rr.shown = 0;
                rr.showAt = now + 30L;
                break;
            case GateLayout.BOSS:
                rr.next = now + 50L;
                rr.waves = 1;
                break;
            default:
                rr.waves = 1;
        }
        close(w, r, i);
        List<EntityPlayerMP> here = inRoom(r, i, r.inside());
        String what;
        switch (room.type) {
            case GateLayout.TRAP:
                what = "§6Trap room §7- reach the plate in the middle!";
                break;
            case GateLayout.PUZZLE:
                what = "§bPuzzle room §7- watch the pillars, then pull the levers in that order.";
                break;
            case GateLayout.BOSS:
                what = "§4The boss chamber seals...";
                break;
            case GateLayout.TREASURE:
                what = "§eTreasure room §7- the hoard has guardians.";
                break;
            case GateLayout.ELITE:
                what = "§6Elite room §7- the doors seal!";
                break;
            case GateLayout.MINIBOSS:
                what = "§cA gatekeeper bars the way!";
                break;
            default:
                what = "§cThe doors seal!";
        }
        say(here, what);
        BlockPos c = GateBuilder.center(r.origin, room);
        Fx.sound(w, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, "minecraft:block.iron_door.close", 1.0f, 0.6f);
    }

    /** Fills the room's doorways with rune doors, nudging anyone standing in one into the room. */
    static void close(WorldServer w, Gates.Run r, int i) {
        GateLayout.Room room = r.layout.rooms.get(i);
        for (int d = 0; d < 4; ++d) {
            if (!room.door[d]) {
                continue;
            }
            List<BlockPos> cells = GateBuilder.doorCells(r.origin, room, d);
            for (EntityPlayerMP p : r.inside()) {
                for (BlockPos c : cells) {
                    if (p.getEntityBoundingBox().intersects(new AxisAlignedBB(c))) {
                        int[] dir = GateLayout.DIR[d];
                        p.connection.setPlayerLocation(c.getX() + 0.5 - dir[0] * 2, GateBuilder.Y, c.getZ() + 0.5 - dir[1] * 2, p.rotationYaw, p.rotationPitch);
                        break;
                    }
                }
            }
            for (BlockPos c : cells) {
                w.setBlockState(c, GateBlocks.RUNE_DOOR.getDefaultState(), 2);
            }
            BlockPos mid = cells.get(cells.size() / 2);
            Fx.send(w, Fx.v(Fx.RUNES, 2), GateBuilder.THEME_EL[r.gate.theme], mid.getX() + 0.5, mid.getY(), mid.getZ() + 0.5, 0.0, 1.0, 0.0, 1.6, 0.0, 20, -1);
        }
    }

    static void open(WorldServer w, Gates.Run r, int i) {
        GateLayout.Room room = r.layout.rooms.get(i);
        for (BlockPos c : GateBuilder.allDoorCells(r.origin, room)) {
            if (w.getBlockState(c).getBlock() == GateBlocks.RUNE_DOOR) {
                w.setBlockState(c, Blocks.AIR.getDefaultState(), 2);
            }
        }
        BlockPos c = GateBuilder.center(r.origin, room);
        Fx.sound(w, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, "minecraft:block.iron_door.open", 1.0f, 0.8f);
    }

    static int party(Gates.Run r) {
        return Math.max(1, r.inside().size());
    }

    static void spawnWave(WorldServer w, Gates.Run r, int i, boolean small) {
        GateLayout.Room room = r.layout.rooms.get(i);
        Gates.RoomRun rr = r.rooms[i];
        Random rand = w.rand;
        int rank = r.gate.rank;
        int theme = r.gate.theme;
        int party = party(r);
        double hp = Gates.rankHp(rank) * Gates.partyHp(party);
        double dmg = 0.15 * rank;
        int count = 3 + rank + rand.nextInt(2) + (party - 1);
        BlockPos c = GateBuilder.center(r.origin, room);
        switch (room.type) {
            case GateLayout.ELITE: {
                EntityLiving e = Gates.elite(w, theme, rank, c.add(0, 0, 2), rand);
                Gates.spawn(w, e, r, i, hp * 2.5, dmg + 0.2);
                rr.mobs.add(e);
                count = 2 + rank / 2;
                break;
            }
            case GateLayout.TREASURE: {
                if (rr.mimic) {
                    EntityUAZombie m = Gates.zombie(w, ZType.BRUTE, BiomeZombies.NONE, 1, c);
                    m.setCustomNameTag("§6Mimic");
                    Gates.spawn(w, m, r, i, hp * 2.0, dmg + 0.2);
                    rr.mobs.add(m);
                    Fx.send(w, Fx.EXPLOSION, Fx.STEEL, c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5, 0.0, 1.0, 0.0, 1.2, 0.0, 14, -1);
                    say(inRoom(r, i, r.inside()), "§6The chest was a Mimic!");
                }
                count = 2 + rank / 2;
                break;
            }
            case GateLayout.MINIBOSS: {
                EntityLiving b = Gates.boss(w, r.gate, party, c.add(0, 0, 2), true);
                Gates.spawn(w, b, r, i, 0.0, 0.0);
                rr.mobs.add(b);
                count = 2;
                break;
            }
            case GateLayout.BOSS: {
                EntityLiving b = Gates.boss(w, r.gate, party, c.add(0, 0, 4), false);
                b.addTag(Gates.TAG + "_boss");
                Gates.spawn(w, b, r, i, 0.0, 0.0);
                rr.boss = b;
                Fx.sendFar(w, Fx.CINE, GateBuilder.THEME_EL[theme], b.posX, b.posY, b.posZ, 0.0, 0.0, 0.0, b.height, 4.0, 30, -1, 96.0);
                count = b instanceof EntityLSBoss ? 0 : 2 + rank / 2;
                break;
            }
            default:
        }
        if (small) {
            count = Math.max(2, count / 2);
        }
        for (BlockPos p : GateBuilder.spawnSpots(w, r.origin, room, count, rand)) {
            EntityLiving e = Gates.minion(w, theme, rank, p, rand);
            Gates.spawn(w, e, r, i, hp, dmg);
            rr.mobs.add(e);
        }
    }

    /** Dead, or no longer this object in the world (its chunk unloaded; a reloaded copy is a new object). */
    static boolean gone(EntityLiving m) {
        return m == null || !m.isEntityAlive() || m.world.getEntityByID(m.getEntityId()) != m;
    }

    /** Monsters still fighting in the room: the ones it spawned plus anything they summoned (or reloaded copies). */
    static int alive(WorldServer w, Gates.Run r, int i) {
        Gates.RoomRun rr = r.rooms[i];
        rr.mobs.removeIf(GateRooms::gone);
        int extra = 0;
        for (EntityLiving m : w.getEntitiesWithinAABB(EntityLiving.class, box(r, i), e -> e instanceof IMob && e.isEntityAlive())) {
            if (!rr.mobs.contains(m) && m != rr.boss) {
                ++extra;
            }
        }
        return rr.mobs.size() + extra;
    }

    static void update(WorldServer w, Gates.Run r, int i, long now, List<EntityPlayerMP> in) {
        GateLayout.Room room = r.layout.rooms.get(i);
        Gates.RoomRun rr = r.rooms[i];
        BlockPos c = GateBuilder.center(r.origin, room);
        switch (room.type) {
            case GateLayout.TRAP:
                trap(w, r, i, now, in);
                return;
            case GateLayout.PUZZLE:
                if (rr.shown < 4 && now >= rr.showAt) {
                    BlockPos top = GateBuilder.puzzlePillar(r.origin, room, rr.order[rr.shown]).up(3);
                    Fx.send(w, Fx.v(Fx.PILLAR, 3), Fx.HOLY, top.getX() + 0.5, top.getY() - 3, top.getZ() + 0.5, 0.0, 1.0, 0.0, 5.0, 1.6, 14, -1);
                    Fx.sound(w, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, "minecraft:block.note.chime", 1.2f, 0.7f + rr.shown * 0.25f);
                    ++rr.shown;
                    rr.showAt = now + 16L;
                }
                return;
            case GateLayout.BOSS:
                if (rr.boss == null) {
                    if (now >= rr.next) {
                        spawnWave(w, r, i, false);
                    }
                    return;
                }
                if (rr.boss.getHealth() <= 0.0f) {
                    Gates.cleared(w, r, now);
                    return;
                }
                if (gone(rr.boss)) {
                    // unloaded with its chunk: find the reloaded boss, or call a new one
                    EntityLiving found = null;
                    for (EntityLiving e : w.getEntitiesWithinAABB(EntityLiving.class, box(r, i).grow(4.0), e -> e.getTags().contains(Gates.TAG + "_boss") && e.isEntityAlive())) {
                        found = e;
                    }
                    rr.boss = found;
                    if (found == null) {
                        rr.next = now + 40L;
                    }
                    return;
                }
                if (!GateBuilder.inside(r.origin, room, rr.boss.posX, rr.boss.posY, rr.boss.posZ)) {
                    rr.boss.setPositionAndUpdate(c.getX() + 0.5, c.getY(), c.getZ() + 0.5);
                }
                return;
            default:
        }
        if (alive(w, r, i) > 0) {
            for (EntityLiving m : rr.mobs) {
                if (!GateBuilder.inside(r.origin, room, m.posX, m.posY, m.posZ) && !(m instanceof EntityWraith)) {
                    m.setPositionAndUpdate(c.getX() + 0.5, c.getY(), c.getZ() + 0.5);
                }
            }
            return;
        }
        if (rr.wave < rr.waves) {
            if (rr.next == 0L) {
                rr.next = now + 30L;
            }
            if (now >= rr.next) {
                spawnWave(w, r, i, false);
                ++rr.wave;
                rr.next = 0L;
                if (rr.waves > 1) {
                    say(inRoom(r, i, in), "§cWave " + rr.wave + "/" + rr.waves);
                }
            }
            return;
        }
        clear(w, r, i, now);
    }

    static void clear(WorldServer w, Gates.Run r, int i, long now) {
        GateLayout.Room room = r.layout.rooms.get(i);
        Gates.RoomRun rr = r.rooms[i];
        if (rr.state == 2) {
            return;
        }
        rr.state = 2;
        ++r.cleared;
        open(w, r, i);
        BlockPos c = GateBuilder.center(r.origin, room);
        int rank = r.gate.rank;
        int rolls = 0;
        switch (room.type) {
            case GateLayout.COMBAT:
                rolls = w.rand.nextInt(100) < 30 ? 1 : 0;
                break;
            case GateLayout.ELITE:
                rolls = w.rand.nextInt(100) < 60 ? 1 : 0;
                break;
            case GateLayout.TRAP:
                rolls = w.rand.nextInt(100) < 50 ? 1 : 0;
                break;
            case GateLayout.TREASURE:
                rolls = 2 + (rr.mimic ? 1 : 0);
                break;
            case GateLayout.PUZZLE:
            case GateLayout.MINIBOSS:
                rolls = 2;
                break;
            default:
        }
        if (rolls > 0) {
            BlockPos at = room.type == GateLayout.TRAP ? c.add(0, 0, 2) : c;
            Gates.fillChest(w, at, rank, rolls, w.rand);
        }
        Fx.send(w, Fx.v(Fx.RING, 1), GateBuilder.THEME_EL[r.gate.theme], c.getX() + 0.5, c.getY() + 0.1, c.getZ() + 0.5, 0.0, 1.0, 0.0, room.half(), 0.0, 20, -1);
        Fx.sound(w, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, "minecraft:entity.player.levelup", 0.8f, 1.2f);
        say(r.inside(), "§aRoom cleared §7(" + r.cleared + "/" + r.layout.lockable() + ")" + (rolls > 0 ? " §e- a chest appears" : ""));
    }

    static void rest(WorldServer w, EntityPlayerMP p, Gates.RoomRun rr) {
        rr.rested.add(p.getUniqueID());
        p.setHealth(p.getMaxHealth());
        Power.setMana(p, Power.maxMana(p));
        p.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 200, 1));
        p.getFoodStats().addStats(6, 0.6f);
        Fx.send(w, Fx.HEAL, Fx.HEALING, p.posX, p.posY, p.posZ, 0.0, 1.0, 0.0, 1.2, 0.0, 20, p.getEntityId());
        Fx.sound(p, "minecraft:block.enchantment_table.use", 0.8f, 1.3f);
        p.sendStatusMessage(new TextComponentString("§aThe shrine restores you."), true);
    }

    static void trap(WorldServer w, Gates.Run r, int i, long now, List<EntityPlayerMP> in) {
        GateLayout.Room room = r.layout.rooms.get(i);
        Gates.RoomRun rr = r.rooms[i];
        BlockPos c = GateBuilder.center(r.origin, room);
        for (EntityPlayerMP p : inRoom(r, i, in)) {
            double dx = p.posX - (c.getX() + 0.5);
            double dz = p.posZ - (c.getZ() + 0.5);
            if (dx * dx + dz * dz <= 1.0 && Math.abs(p.posY - GateBuilder.Y) < 1.5) {
                w.setBlockState(c, Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.getDefaultState(), 2);
                clear(w, r, i, now);
                return;
            }
        }
        int rank = r.gate.rank;
        if (rr.armed == null) {
            if (now < rr.trapAt) {
                return;
            }
            List<Integer> tiles = new ArrayList<Integer>();
            for (int t = 0; t < 9; ++t) {
                if (t != 4) {
                    tiles.add(t);
                }
            }
            Collections.shuffle(tiles, w.rand);
            int n = Math.min(6, 3 + rank / 2);
            rr.armed = new int[n];
            for (int k = 0; k < n; ++k) {
                rr.armed[k] = tiles.get(k);
                BlockPos t = GateBuilder.trapTile(r.origin, room, rr.armed[k]);
                Fx.send(w, Fx.v(Fx.RUNES, 1), Fx.FIRE, t.getX() + 0.5, t.getY() + 0.05, t.getZ() + 0.5, 0.0, 1.0, 0.0, 1.6, 0.0, 24, -1);
            }
            rr.trapAt = now + 25L;
            return;
        }
        if (now < rr.trapAt) {
            return;
        }
        float dmg = 3.0f + 1.5f * rank;
        for (int t : rr.armed) {
            BlockPos tc = GateBuilder.trapTile(r.origin, room, t);
            Fx.send(w, Fx.v(Fx.PILLAR, 2), Fx.FIRE, tc.getX() + 0.5, tc.getY(), tc.getZ() + 0.5, 0.0, 1.0, 0.0, 3.0, 2.5, 12, -1);
            for (EntityPlayerMP p : in) {
                if (Math.abs(p.posX - (tc.getX() + 0.5)) <= 1.6 && Math.abs(p.posZ - (tc.getZ() + 0.5)) <= 1.6 && Math.abs(p.posY - GateBuilder.Y) < 2.0) {
                    p.attackEntityFrom(DamageSource.MAGIC, dmg);
                    p.motionY = 0.7;
                    p.velocityChanged = true;
                }
            }
        }
        Fx.sound(w, c.getX() + 0.5, c.getY(), c.getZ() + 0.5, "minecraft:entity.generic.explode", 0.7f, 1.4f);
        rr.armed = null;
        rr.trapAt = now + Math.max(20L, 45L - rank * 4L);
    }

    /** A lever pulled in a gate. Returns true to stop the lever from flipping. */
    static boolean onLever(WorldServer w, EntityPlayerMP p, BlockPos pos) {
        Gates.Run r = Gates.runAt(pos.getX(), pos.getZ());
        if (r == null) {
            return false;
        }
        int i = r.roomAt(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        if (i < 0) {
            return true;
        }
        GateLayout.Room room = r.layout.rooms.get(i);
        Gates.RoomRun rr = r.rooms[i];
        if (room.type != GateLayout.PUZZLE || rr.state != 1) {
            return true;
        }
        if (rr.shown < 4) {
            p.sendStatusMessage(new TextComponentString("§7Watch the pillars first."), true);
            return true;
        }
        int pillar = -1;
        for (int k = 0; k < 4; ++k) {
            if (GateBuilder.puzzleLever(r.origin, room, k).equals(pos)) {
                pillar = k;
            }
        }
        if (pillar < 0 || w.getBlockState(pos).getValue(net.minecraft.block.BlockLever.POWERED)) {
            return true;
        }
        long now = Gates.now();
        if (rr.order[rr.step] == pillar) {
            ++rr.step;
            Fx.sound(w, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, "minecraft:block.note.chime", 1.0f, 0.7f + rr.step * 0.25f);
            if (rr.step >= 4) {
                clear(w, r, i, now);
            }
            return false;
        }
        Fx.sound(w, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, "minecraft:block.note.bass", 1.2f, 0.5f);
        say(inRoom(r, i, r.inside()), "§cWrong order! The room fights back...");
        for (int k = 0; k < 4; ++k) {
            w.setBlockState(GateBuilder.puzzleLever(r.origin, room, k), GateBuilder.leverState(r.origin, room, k, false), 3);
        }
        rr.step = 0;
        rr.shown = 0;
        rr.showAt = now + 60L;
        spawnWave(w, r, i, true);
        return true;
    }
}
