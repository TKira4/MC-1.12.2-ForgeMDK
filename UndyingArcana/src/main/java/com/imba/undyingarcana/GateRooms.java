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
    /** How long a wraith may rest inside a wall, out of its room or out of everyone's sight before it must come back. */
    static final int HIDE_TICKS = 60;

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
            } else if (room.type == GateLayout.MERCHANT && rr.rested.add(p.getUniqueID())) {
                p.sendMessage(new TextComponentString("\u00a76\u2726 Mysterious Peddler Alcove: \u00a77Right-click pedestals to spend Soul Coins \u2014 \u00a7cRed: Elixir (40c) \u00a78| \u00a7bCyan: Boon (90c) \u00a78| \u00a7eGold: Relic (150c)"));
            }
            if (room.secretDir >= 0 && !rr.secretOpened && now % 20L < 5L) {
                BlockPos seal = GateBuilder.secretSeal(r.origin, room);
                if (seal != null && p.getDistanceSq(seal) <= 25.0) {
                    Fx.send(w, Fx.v(Fx.RUNES, 0), Fx.HOLY, seal.getX() + 0.5, seal.getY() + 0.5, seal.getZ() + 0.5, 0.0, 0.2, 0.0, 0.8, 0.0, 12, -1);
                }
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
        int dy = GateBuilder.doorY(r.origin, room);
        int h = room.half();
        int minY = Math.min(c.getY(), dy) - 5;
        int maxY = Math.max(c.getY(), dy) + room.height() + 1;
        return new AxisAlignedBB(c.getX() - h + 1, minY, c.getZ() - h + 1, c.getX() + h, maxY, c.getZ() + h);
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
                rr.laserLevers = 0;
                rr.laserAngle = 0.0f;
                rr.collapseSeals = 0;
                rr.crumbling.clear();
                rr.collapsed.clear();
                break;
            case GateLayout.PUZZLE:
                if (room.style == GateLayout.PUZ_LIGHTS_OUT) {
                    int mask = 0x1FF;
                    int clicks = rank >= 3 ? 3 : 2;
                    List<Integer> idxs = new ArrayList<Integer>();
                    for (int k = 0; k < 9; ++k) idxs.add(k);
                    Collections.shuffle(idxs, w.rand);
                    for (int k = 0; k < clicks; ++k) {
                        mask = toggleLightsMask(mask, idxs.get(k));
                    }
                    if (mask == 0x1FF) {
                        mask = toggleLightsMask(mask, 4);
                    }
                    rr.lightsMask = mask;
                    rr.lightsInitial = mask;
                    syncLightsGrid(w, r.origin, room, mask);
                } else if (room.style == GateLayout.PUZ_RUNE_PAIRS) {
                    List<Integer> cols = new ArrayList<Integer>();
                    for (int k = 0; k < 3; ++k) {
                        cols.add(k);
                        cols.add(k);
                    }
                    Collections.shuffle(cols, w.rand);
                    rr.pairColors = new int[6];
                    for (int k = 0; k < 6; ++k) {
                        rr.pairColors[k] = cols.get(k);
                        w.setBlockState(GateBuilder.pairPlinth(r.origin, room, k), Blocks.OBSIDIAN.getDefaultState(), 3);
                    }
                    rr.pairMatched = 0;
                    rr.pairPickA = -1;
                    rr.pairPickB = -1;
                    rr.pairMisses = 0;
                } else if (room.style == GateLayout.PUZ_SIMON_PILLARS) {
                    List<Integer> o = new ArrayList<Integer>();
                    for (int k = 0; k < 4; ++k) {
                        o.add(k);
                    }
                    Collections.shuffle(o, w.rand);
                    rr.order = new int[]{o.get(0), o.get(1), o.get(2), o.get(3)};
                    rr.step = 0;
                    rr.shown = 0;
                    rr.showAt = now + 30L;
                }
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
                what = room.style == GateLayout.TRAP_LASER_SWEEP
                        ? "\u00a7dArcane Laser Gauntlet \u00a77- dodge beams behind pillars & pull both corner levers!"
                        : (room.style == GateLayout.TRAP_COLLAPSE_RUN
                        ? "\u00a7eCrumbling Abyss \u00a77- sprint across cracked tiles & activate both corner Gold Seals!"
                        : "\u00a76Flame Rune Gauntlet \u00a77- reach the center Gold Plate to disarm!");
                break;
            case GateLayout.PUZZLE:
                what = room.style == GateLayout.PUZ_LIGHTS_OUT
                        ? "\u00a7bRunic Alignment \u00a77- right-click floor pads (toggles + neighbors) until all 9 glow!"
                        : (room.style == GateLayout.PUZ_STEPPING_STONES
                        ? "\u00a7eSky-Step Ascent \u00a77- climb the floating spiral stones to the Golden Crown!"
                        : (room.style == GateLayout.PUZ_RUNE_PAIRS
                        ? "\u00a7dMemory Rune Pairs \u00a77- right-click plinths to match all 3 Elemental Gem pairs!"
                        : "\u00a7bAstral Chime Pillars \u00a77- watch the pillars, then pull the levers in that order."));
                break;
            case GateLayout.BOSS:
                what = "§cThe boss chamber seals...";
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
        Fx.sound(w, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, ModSounds.id("gate_door_close"), 1.05f, 0.95f);
    }

    /** The room whose doors are shut right now, or -1. */
    static int sealed(Gates.Run r) {
        for (int i = 0; i < r.rooms.length; ++i) {
            if (r.rooms[i].state == 1) {
                return i;
            }
        }
        return -1;
    }

    private static boolean plays(EntityPlayerMP p) {
        return p.isEntityAlive() && !p.isSpectator();
    }

    /** Where somebody joins a sealed room: beside a player already in it, else on firm ground just inside a doorway. */
    static net.minecraft.util.math.Vec3d entry(WorldServer w, Gates.Run r, int i, EntityPlayerMP who) {
        for (EntityPlayerMP p : inRoom(r, i, r.inside())) {
            if (p != who && plays(p)) {
                return new net.minecraft.util.math.Vec3d(p.posX, p.posY, p.posZ);
            }
        }
        GateLayout.Room room = r.layout.rooms.get(i);
        for (int in : new int[]{2, 1, 3}) {
            for (int d = 0; d < 4; ++d) {
                if (!room.door[d]) {
                    continue;
                }
                int[] dir = GateLayout.DIR[d];
                BlockPos door = GateBuilder.center(r.origin, room).add(dir[0] * (room.half() - in), 0, dir[1] * (room.half() - in));
                for (int dy : new int[]{0, 1, -1, 2, -2}) {
                    BlockPos at = new BlockPos(door.getX(), GateBuilder.doorY(r.origin, room) + dy, door.getZ());
                    net.minecraft.block.material.Material floor = w.getBlockState(at.down()).getMaterial();
                    if (floor.blocksMovement() && !floor.isLiquid() && w.isAirBlock(at) && w.isAirBlock(at.up())) {
                        return new net.minecraft.util.math.Vec3d(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                    }
                }
            }
        }
        BlockPos c = GateBuilder.center(r.origin, room);
        return new net.minecraft.util.math.Vec3d(c.getX() + 0.5, c.getY(), c.getZ() + 0.5);
    }

    /** Draws the whole party into a room that seals, so nobody is left outside its doors. */
    private static void pull(WorldServer w, Gates.Run r, int i) {
        for (EntityPlayerMP p : r.inside()) {
            int at = r.roomAt(p.posX, p.posY, p.posZ);
            if (!plays(p) || at == i || at >= 0 && r.rooms[at].state == 1) {
                continue;
            }
            net.minecraft.util.math.Vec3d to = entry(w, r, i, p);
            GateDimension.send(p, GateDimension.ID, to.x, to.y, to.z, p.rotationYaw);
            Fx.sound(p, "minecraft:entity.endermen.teleport", 0.6f, 1.2f);
        }
    }

    /** Fills the room's doorways with rune doors, nudging anyone standing in one into the room, and draws the party in. */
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
                        p.connection.setPlayerLocation(c.getX() + 0.5 - dir[0] * 2, GateBuilder.doorY(r.origin, room), c.getZ() + 0.5 - dir[1] * 2, p.rotationYaw, p.rotationPitch);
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
        pull(w, r, i);
        Gates.pushHud(r);
    }

    static void open(WorldServer w, Gates.Run r, int i) {
        GateLayout.Room room = r.layout.rooms.get(i);
        for (BlockPos c : GateBuilder.allDoorCells(r.origin, room)) {
            if (w.getBlockState(c).getBlock() == GateBlocks.RUNE_DOOR) {
                w.setBlockState(c, Blocks.AIR.getDefaultState(), 2);
            }
        }
        BlockPos c = GateBuilder.center(r.origin, room);
        Fx.sound(w, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, ModSounds.id("gate_door_open"), 1.05f, 1.0f);
        Gates.pushHud(r);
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
                rr.leader = e;
                if (rank >= 2) {
                    spawnRiftCrystals(w, r, i, room, rr, rank >= 4 ? 3 : 2);
                }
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
                rr.leader = b;
                if (rank >= 2) {
                    spawnRiftCrystals(w, r, i, room, rr, 3);
                }
                count = 2;
                break;
            }
            case GateLayout.BOSS: {
                EntityLiving b = Gates.boss(w, r.gate, party, c.add(0, 0, 4), false);
                b.addTag(Gates.TAG + "_boss");
                if (b instanceof EntityLSBoss) {
                    ((EntityLSBoss) b).arrive();
                }
                Gates.spawn(w, b, r, i, 0.0, 0.0);
                rr.boss = b;
                if (!(b instanceof EntityLSBoss)) {
                    Fx.sendFar(w, Fx.CINE, GateBuilder.THEME_EL[theme], b.posX, b.posY, b.posZ, 0.0, 0.0, 0.0, b.height, 4.0, 30, -1, 96.0);
                }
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

    /** Monsters still fighting in the room: the ones it spawned plus anything they summoned (or reloaded copies), which join them. */
    static int alive(WorldServer w, Gates.Run r, int i) {
        Gates.RoomRun rr = r.rooms[i];
        rr.mobs.removeIf(GateRooms::gone);
        for (EntityLiving m : w.getEntitiesWithinAABB(EntityLiving.class, box(r, i), e -> e instanceof IMob && e.isEntityAlive())) {
            if (!rr.mobs.contains(m) && m != rr.boss) {
                rr.mobs.add(m);
            }
        }
        return rr.mobs.size();
    }

    /**
     * Keeps every monster the doors wait for within the party's reach: one outside the room comes back at once. A wraith
     * may pass through walls, but where no player can see it none can hit it either, so after HIDE_TICKS it comes back too.
     */
    static void keepIn(WorldServer w, Gates.Run r, GateLayout.Room room, Gates.RoomRun rr, long now, List<EntityPlayerMP> here) {
        for (EntityLiving m : rr.mobs) {
            boolean out = !GateBuilder.inside(r.origin, room, m.posX, m.posY, m.posZ);
            if (m instanceof EntityWraith) {
                boolean seen = here.isEmpty();
                for (EntityPlayerMP p : here) {
                    seen |= p.canEntityBeSeen(m);
                }
                net.minecraft.nbt.NBTTagCompound d = m.getEntityData();
                if (!out && seen) {
                    d.removeTag("ua_hidden");
                    continue;
                }
                if (!d.hasKey("ua_hidden")) {
                    d.setLong("ua_hidden", now);
                }
                if (now - d.getLong("ua_hidden") < HIDE_TICKS) {
                    continue;
                }
                d.removeTag("ua_hidden");
                BlockPos at = GateBuilder.spawnSpots(w, r.origin, room, 1, w.rand).get(0);
                ((EntityWraith) m).setBoundOrigin(at.up());
                m.motionX = m.motionY = m.motionZ = 0.0;
                SpellDomains.release(m);
                m.setPositionAndUpdate(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5);
                m.getMoveHelper().setMoveTo(m.posX, m.posY, m.posZ, 1.0); // forget the spot behind the wall it was heading for
            } else if (out) {
                BlockPos c = GateBuilder.center(r.origin, room);
                SpellDomains.release(m);
                m.setPositionAndUpdate(c.getX() + 0.5, c.getY(), c.getZ() + 0.5);
            }
        }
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
                if (room.style == GateLayout.PUZ_SIMON_PILLARS) {
                    if (rr.shown < 4 && now >= rr.showAt) {
                        BlockPos top = GateBuilder.puzzlePillar(r.origin, room, rr.order[rr.shown]).up(3);
                        Fx.send(w, Fx.v(Fx.PILLAR, 3), Fx.HOLY, top.getX() + 0.5, top.getY() - 3, top.getZ() + 0.5, 0.0, 1.0, 0.0, 5.0, 1.6, 14, -1);
                        Fx.sound(w, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, "minecraft:block.note.chime", 1.2f, 0.7f + rr.shown * 0.25f);
                        ++rr.shown;
                        rr.showAt = now + 16L;
                    }
                } else if (room.style == GateLayout.PUZ_STEPPING_STONES) {
                    BlockPos crown = GateBuilder.parkourCrown(r.origin, room);
                    for (EntityPlayerMP p : inRoom(r, i, in)) {
                        if (p.posY < c.getY() - 2.0) {
                            BlockPos safe = safeEntryPos(r.origin, room);
                            SpellDomains.release(p);
                            p.connection.setPlayerLocation(safe.getX() + 0.5, safe.getY() + 0.2, safe.getZ() + 0.5, p.rotationYaw, p.rotationPitch);
                            p.fallDistance = 0.0f;
                            Fx.sound(p, "minecraft:entity.enderdragon.flap", 0.6f, 1.5f);
                            p.sendStatusMessage(new TextComponentString("\u00a7bUpdraft lifts you back to the rim!"), true);
                            continue;
                        }
                        if (p.getDistanceSq(crown.getX() + 0.5, crown.getY(), crown.getZ() + 0.5) <= 1.8) {
                            clear(w, r, i, now);
                            return;
                        }
                    }
                } else if (room.style == GateLayout.PUZ_RUNE_PAIRS) {
                    if (rr.pairPickB >= 0 && now >= rr.pairHideAt) {
                        w.setBlockState(GateBuilder.pairPlinth(r.origin, room, rr.pairPickA), Blocks.OBSIDIAN.getDefaultState(), 3);
                        w.setBlockState(GateBuilder.pairPlinth(r.origin, room, rr.pairPickB), Blocks.OBSIDIAN.getDefaultState(), 3);
                        rr.pairPickA = -1;
                        rr.pairPickB = -1;
                    }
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
                    SpellDomains.release(rr.boss);
                    rr.boss.setPositionAndUpdate(c.getX() + 0.5, c.getY(), c.getZ() + 0.5);
                }
                return;
            default:
        }
        if (rr.hadCrystals && !rr.crystals.isEmpty()) {
            rr.crystals.removeIf(cr -> cr == null || cr.isDead);
            if (rr.crystals.isEmpty()) {
                rr.hadCrystals = false;
                if (rr.leader != null && rr.leader.isEntityAlive()) {
                    DamageNumbers.callout(rr.leader, DamageNumbers.FLAG_SHIELD_BREAK);
                    if (rr.leader instanceof EntityLSBoss) {
                        ((EntityLSBoss) rr.leader).domainBroken(60);
                    } else {
                        rr.leader.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 5));
                        rr.leader.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 1));
                    }
                    Fx.send(w, Fx.NOVA, Fx.ARCANE, rr.leader.posX, rr.leader.posY + 1.0, rr.leader.posZ, 0.0, 1.0, 0.0, 3.2, 0.0, 16, -1);
                    Fx.sound(w, rr.leader.posX, rr.leader.posY + 1.0, rr.leader.posZ, ModSounds.id("posture_break"), 1.1f, 1.15f);
                }
                say(inRoom(r, i, in), "\u00a7d\u2726 SHIELD BREAK! \u00a7fThe guardian is staggered for 3s!");
            }
        }
        if (alive(w, r, i) > 0) {
            keepIn(w, r, room, rr, now, inRoom(r, i, in));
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
        for (net.minecraft.entity.item.EntityEnderCrystal cr : rr.crystals) {
            if (cr != null && !cr.isDead) cr.setDead();
        }
        rr.crystals.clear();
        rr.hadCrystals = false;
        open(w, r, i);
        BlockPos c = GateBuilder.center(r.origin, room);
        int rank = r.gate.rank;
        if (rr.cursedActive) {
            rr.cursedActive = false;
            BlockPos vaultAt = GateBuilder.cursedAltar(r.origin, room).up();
            Gates.fillChest(w, vaultAt, rank, 2, w.rand);
            net.minecraft.tileentity.TileEntity te = w.getTileEntity(vaultAt);
            if (te instanceof net.minecraft.tileentity.TileEntityChest) {
                net.minecraft.tileentity.TileEntityChest ch = (net.minecraft.tileentity.TileEntityChest) te;
                Gates.put(ch, new net.minecraft.item.ItemStack(ModItems.RELIC_SHARD, 3 + w.rand.nextInt(4)), w.rand);
                int gIdx = w.rand.nextInt(Gear.NORMAL_GEMS);
                if (Jewelry.GEMS[gIdx] != null) {
                    Gates.put(ch, new net.minecraft.item.ItemStack(Jewelry.GEMS[gIdx], 1 + w.rand.nextInt(2)), w.rand);
                }
                if (w.rand.nextInt(100) < 35) {
                    net.minecraft.item.ItemStack bonus = w.rand.nextBoolean()
                            ? new net.minecraft.item.ItemStack(ModItems.MYTHIC_CORE, 1)
                            : Relics.random(w.rand);
                    Gates.put(ch, bonus, w.rand);
                }
            }
            Fx.send(w, Fx.NOVA, Fx.BLOOD, vaultAt.getX() + 0.5, vaultAt.getY() + 0.5, vaultAt.getZ() + 0.5, 0.0, 1.0, 0.0, 3.0, 0.0, 22, -1);
            Fx.sound(w, vaultAt.getX() + 0.5, vaultAt.getY() + 1, vaultAt.getZ() + 0.5, "minecraft:ui.toast.challenge_complete", 0.9f, 1.15f);
            say(r.inside(), "\u00a76\u2726 Cursed Ambush defeated! \u00a7eA Cursed Vault appears on the altar!");
            return;
        }
        ++r.cleared;
        if (r.tower) {
            AbyssTower.onFloorCleared(w, r, c, now);
            return;
        }
        int rolls = 0;
        switch (room.type) {
            case GateLayout.COMBAT:
                rolls = w.rand.nextInt(100) < 30 ? 1 : 0;
                break;
            case GateLayout.ELITE:
                rolls = w.rand.nextInt(100) < 60 ? 1 : 0;
                break;
            case GateLayout.TRAP:
                rolls = (room.style != GateLayout.TRAP_FLAME_GRID || w.rand.nextInt(100) < 50) ? 1 : 0;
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
            BlockPos at = room.type == GateLayout.TRAP ? c.add(0, 0, 2)
                    : (room.type == GateLayout.PUZZLE && room.style == GateLayout.PUZ_STEPPING_STONES
                    ? GateBuilder.parkourCrown(r.origin, room).add(1, 0, 0) : c);
            if (room.type == GateLayout.TRAP && room.style == GateLayout.TRAP_LASER_SWEEP) {
                at = c.add(0, 0, 2);
            } else if (room.type == GateLayout.PUZZLE && room.style == GateLayout.PUZ_LIGHTS_OUT) {
                at = c.add(0, 0, 4);
            }
            Gates.fillChest(w, at, rank, rolls, w.rand);
        }
        Fx.send(w, Fx.v(Fx.RING, 1), GateBuilder.THEME_EL[r.gate.theme], c.getX() + 0.5, c.getY() + 0.1, c.getZ() + 0.5, 0.0, 1.0, 0.0, room.half(), 0.0, 20, -1);
        Fx.sound(w, c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5, "minecraft:entity.player.levelup", 0.8f, 1.2f);
        say(r.inside(), "§aRoom cleared §7(" + r.cleared + "/" + r.layout.lockable() + ")" + (rolls > 0 ? " §e- a chest appears" : ""));
        if (room.type == GateLayout.ELITE || room.type == GateLayout.MINIBOSS) {
            for (EntityPlayerMP p : r.inside()) {
                GateBoons.offer(r, p, "VICTORY BOON", "Choose a blessing for this Gate run");
            }
        } else if (room.type == GateLayout.TREASURE && !rr.cursedTriggered) {
            for (EntityPlayerMP p : inRoom(r, i, r.inside())) {
                p.sendMessage(new TextComponentString("\u00a74\u2620 Cursed Altar: \u00a77Right-click the glowing red altar in the corner to summon an ambush for a bonus \u00a76Cursed Vault\u00a77!"));
            }
        }
    }

    private static void spawnRiftCrystals(WorldServer w, Gates.Run r, int roomIdx, GateLayout.Room room, Gates.RoomRun rr, int count) {
        BlockPos c = GateBuilder.center(r.origin, room);
        int[][] offsets = {{-4, 0}, {4, 0}, {0, -4}};
        for (int k = 0; k < Math.min(count, offsets.length); ++k) {
            BlockPos p = c.add(offsets[k][0], 1, offsets[k][1]);
            net.minecraft.entity.item.EntityEnderCrystal cr = new net.minecraft.entity.item.EntityEnderCrystal(w, p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            cr.setShowBottom(false);
            cr.setBeamTarget(c.up());
            cr.addTag(Gates.TAG + "_crystal");
            w.spawnEntity(cr);
            rr.crystals.add(cr);
        }
        if (!rr.crystals.isEmpty()) {
            rr.hadCrystals = true;
            say(inRoom(r, roomIdx, r.inside()), "\u00a7d\u2726 Rift Crystals shield the guardian! Shatter all " + rr.crystals.size() + " crystals!");
        }
    }

    /** Rest Room Sanctuary Boon Pedestal: heals and grants a 1-time Roguelike Boon per player. */
    static boolean onRestShrine(WorldServer w, EntityPlayerMP p, BlockPos pos) {
        Gates.Run r = Gates.runAt(pos.getX(), pos.getZ());
        if (r == null) return false;
        if (r.tower && AbyssTower.onIntermissionShrine(w, p, r, pos)) {
            return true;
        }
        int i = r.roomAt(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        if (i < 0) return false;
        GateLayout.Room room = r.layout.rooms.get(i);
        if (room.type != GateLayout.REST || !GateBuilder.restShrine(r.origin, room).equals(pos)) {
            return false;
        }
        Gates.RoomRun rr = r.rooms[i];
        if (!rr.rested.contains(p.getUniqueID())) {
            rest(w, p, rr);
        }
        if (rr.boonClaimed.add(p.getUniqueID())) {
            GateBoons.offer(r, p, "SANCTUARY BOON", "The sanctuary offers its blessing");
        } else {
            p.sendStatusMessage(new TextComponentString("\u00a77You have already claimed this sanctuary's blessing."), true);
        }
        return true;
    }

    /** Treasure Room Cursed Altar: optional gamble that spawns an ambush for a bonus Cursed Vault! */
    static boolean onCursedAltar(WorldServer w, EntityPlayerMP p, BlockPos pos) {
        Gates.Run r = Gates.runAt(pos.getX(), pos.getZ());
        if (r == null || !r.live()) return false;
        int i = r.roomAt(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        if (i < 0) return false;
        GateLayout.Room room = r.layout.rooms.get(i);
        if (room.type != GateLayout.TREASURE) return false;
        BlockPos altar = GateBuilder.cursedAltar(r.origin, room);
        if (!altar.equals(pos) && !altar.up().equals(pos)) return false;
        Gates.RoomRun rr = r.rooms[i];
        if (rr.state != 2) {
            p.sendStatusMessage(new TextComponentString("\u00a77Clear the room's guardians first before awakening the Cursed Altar."), true);
            return true;
        }
        if (rr.cursedTriggered) {
            p.sendStatusMessage(new TextComponentString("\u00a78The Cursed Altar has already been claimed."), true);
            return true;
        }
        rr.cursedTriggered = true;
        rr.cursedActive = true;
        rr.state = 1;
        rr.wave = 1;
        rr.waves = 1;
        rr.next = 0L;
        w.setBlockState(altar.up(), Blocks.AIR.getDefaultState(), 2);
        close(w, r, i);
        int rank = r.gate.rank;
        int theme = r.gate.theme;
        int party = party(r);
        double hp = Gates.rankHp(rank) * Gates.partyHp(party);
        double dmg = 0.15 * rank + 0.2;
        BlockPos c = GateBuilder.center(r.origin, room);
        EntityLiving champ = Gates.elite(w, theme, rank, c.add(0, 0, -2), w.rand);
        Gates.spawn(w, champ, r, i, hp * 2.4, dmg);
        rr.mobs.add(champ);
        for (BlockPos sp : GateBuilder.spawnSpots(w, r.origin, room, 3 + rank / 2, w.rand)) {
            EntityLiving m = Gates.minion(w, theme, rank, sp, w.rand);
            Gates.spawn(w, m, r, i, hp * 1.15, dmg);
            rr.mobs.add(m);
        }
        Fx.send(w, Fx.NOVA, Fx.BLOOD, altar.getX() + 0.5, altar.getY() + 0.5, altar.getZ() + 0.5, 0.0, 1.0, 0.0, 4.0, 0.0, 22, -1);
        Fx.sound(w, altar.getX() + 0.5, altar.getY() + 1, altar.getZ() + 0.5, "minecraft:entity.wither.spawn", 0.85f, 1.1f);
        say(inRoom(r, i, r.inside()), "\u00a74\u2620 CURSED ALTAR AWAKENED! \u00a7cDefeat the ambush for a Cursed Vault!");
        return true;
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
        if (room.style == GateLayout.TRAP_LASER_SWEEP) {
            trapLaserSweep(w, r, i, room, rr, c, now, in);
            return;
        }
        if (room.style == GateLayout.TRAP_COLLAPSE_RUN) {
            trapCollapseRun(w, r, i, room, rr, c, now, in);
            return;
        }
        for (EntityPlayerMP p : inRoom(r, i, in)) {
            double dx = p.posX - (c.getX() + 0.5);
            double dz = p.posZ - (c.getZ() + 0.5);
            if (dx * dx + dz * dz <= 1.0 && Math.abs(p.posY - c.getY()) < 1.5) {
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
                if (Math.abs(p.posX - (tc.getX() + 0.5)) <= 1.6 && Math.abs(p.posZ - (tc.getZ() + 0.5)) <= 1.6 && Math.abs(p.posY - tc.getY()) < 2.0) {
                    p.attackEntityFrom(DamageSource.MAGIC, dmg);
                    p.motionY = 0.7;
                    p.velocityChanged = true;
                }
            }
        }
        Fx.sound(w, c.getX() + 0.5, c.getY(), c.getZ() + 0.5, ModSounds.id("explode"), 0.7f, 1.4f);
        rr.armed = null;
        rr.trapAt = now + Math.max(20L, 45L - rank * 4L);
    }

    /** Trap Style 1: Rotating twin arcane laser beams from central obelisk (jump or duck behind cover pillars). */
    private static void trapLaserSweep(WorldServer w, Gates.Run r, int i, GateLayout.Room room, Gates.RoomRun rr, BlockPos c, long now, List<EntityPlayerMP> in) {
        int rank = r.gate.rank;
        rr.laserAngle += 0.14f + 0.022f * rank;
        double ox = c.getX() + 0.5;
        double oy = c.getY() + 0.9;
        double oz = c.getZ() + 0.5;
        List<EntityPlayerMP> here = inRoom(r, i, in);
        float dmg = 3.5f + 1.0f * rank;
        for (int arm = 0; arm < 2; ++arm) {
            double ang = rr.laserAngle + arm * Math.PI;
            double dx = Math.cos(ang), dz = Math.sin(ang);
            double maxDist = 5.8;
            // Real cover pillar ray occlusion!
            for (double d = 1.0; d <= 5.8; d += 0.4) {
                BlockPos bp = new BlockPos(ox + dx * d, c.getY() + 1, oz + dz * d);
                if (w.getBlockState(bp).getMaterial().blocksMovement() && !(bp.getX() == c.getX() && bp.getZ() == c.getZ())) {
                    maxDist = d;
                    break;
                }
            }
            Fx.sendFar(w, 4, Fx.ARCANE, ox, oy, oz, ox + dx * maxDist, oy, oz + dz * maxDist, 0.55, 0.0, 6, -1, 48.0);
            for (EntityPlayerMP p : here) {
                if (p.posY >= c.getY() + 1.25) continue; // Jumped cleanly over the low beam!
                double px = p.posX - ox, pz = p.posZ - oz;
                double proj = px * dx + pz * dz;
                if (proj < 0.7 || proj > maxDist) continue;
                double perp = Math.abs(px * dz - pz * dx);
                if (perp < 0.72) {
                    p.attackEntityFrom(DamageSource.MAGIC, dmg);
                    p.motionX += -dz * 0.35;
                    p.motionZ += dx * 0.35;
                    p.motionY = Math.max(p.motionY, 0.25);
                    p.velocityChanged = true;
                }
            }
        }
        if (now % 20L < 5L) {
            Fx.sound(w, ox, oy, oz, "minecraft:block.beacon.ambient", 0.45f, 1.5f);
        }
    }

    /** Trap Style 2: Crumbling cracked stone floor over glowing abyss with 2 opposite corner seals. */
    private static void trapCollapseRun(WorldServer w, Gates.Run r, int i, GateLayout.Room room, Gates.RoomRun rr, BlockPos c, long now, List<EntityPlayerMP> in) {
        List<EntityPlayerMP> here = inRoom(r, i, in);
        BlockPos s0 = GateBuilder.collapseSeal(r.origin, room, 0);
        BlockPos s1 = GateBuilder.collapseSeal(r.origin, room, 1);
        for (EntityPlayerMP p : here) {
            // Safe updraft rescue if player falls below the platform
            if (p.posY < c.getY() - 2.0) {
                BlockPos safe = safeEntryPos(r.origin, room);
                SpellDomains.release(p);
                p.connection.setPlayerLocation(safe.getX() + 0.5, safe.getY() + 0.2, safe.getZ() + 0.5, p.rotationYaw, p.rotationPitch);
                p.fallDistance = 0.0f;
                float pen = Math.min(Math.max(0.0f, p.getHealth() - 1.0f), p.getMaxHealth() * 0.12f);
                if (pen > 0.5f && !p.capabilities.isCreativeMode) {
                    p.attackEntityFrom(DamageSource.MAGIC, pen);
                }
                Fx.sound(p, "minecraft:entity.enderdragon.flap", 0.65f, 1.4f);
                p.sendStatusMessage(new TextComponentString("\u00a7bWind updraft catches you from the abyss!"), true);
                continue;
            }
            // Check corner seal activation
            for (int k = 0; k < 2; ++k) {
                if ((rr.collapseSeals & (1 << k)) != 0) continue;
                BlockPos sp = k == 0 ? s0 : s1;
                if (p.getDistanceSq(sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5) <= 1.5) {
                    rr.collapseSeals |= (1 << k);
                    w.setBlockState(sp.down(), Blocks.GOLD_BLOCK.getDefaultState(), 3);
                    Fx.send(w, Fx.v(Fx.PILLAR, 1), Fx.HOLY, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, 0.0, 1.0, 0.0, 2.0, 1.2, 12, -1);
                    Fx.sound(w, sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, "minecraft:block.note.chime", 1.0f, 1.3f);
                    say(here, "\u00a7a\u2726 Seal " + Integer.bitCount(rr.collapseSeals) + "/2 activated!");
                    if (rr.collapseSeals == 3) {
                        for (BlockPos bp : rr.collapsed.keySet()) {
                            w.setBlockState(bp, GateBuilder.brick(net.minecraft.block.BlockStoneBrick.EnumType.DEFAULT), 3);
                        }
                        rr.crumbling.clear();
                        rr.collapsed.clear();
                        clear(w, r, i, now);
                        return;
                    }
                }
            }
            // Mark cracked tile directly under player to collapse in 0.9s
            if (Math.abs(p.posY - c.getY()) < 0.75) {
                BlockPos under = new BlockPos(Math.floor(p.posX), c.getY() - 1, Math.floor(p.posZ));
                net.minecraft.block.state.IBlockState st = w.getBlockState(under);
                if (st.getBlock() == Blocks.STONEBRICK
                        && st.getValue(net.minecraft.block.BlockStoneBrick.VARIANT) == net.minecraft.block.BlockStoneBrick.EnumType.CRACKED
                        && !rr.crumbling.containsKey(under)) {
                    rr.crumbling.put(under, now + 18L);
                    Fx.send(w, Fx.v(Fx.RUNES, 0), Fx.FIRE, under.getX() + 0.5, under.getY() + 1.05, under.getZ() + 0.5, 0.0, 0.2, 0.0, 0.9, 0.0, 14, -1);
                }
            }
        }
        // Collapse expired crumbling tiles
        List<BlockPos> drop = new ArrayList<BlockPos>();
        for (java.util.Map.Entry<BlockPos, Long> en : rr.crumbling.entrySet()) {
            if (now >= en.getValue()) drop.add(en.getKey());
        }
        for (BlockPos bp : drop) {
            rr.crumbling.remove(bp);
            w.setBlockState(bp, Blocks.AIR.getDefaultState(), 3);
            Fx.sound(w, bp.getX() + 0.5, bp.getY(), bp.getZ() + 0.5, "minecraft:block.stone.break", 0.55f, 0.85f);
            rr.collapsed.put(bp, now + 100L);
        }
        // Reform tiles after 5s
        List<BlockPos> reform = new ArrayList<BlockPos>();
        for (java.util.Map.Entry<BlockPos, Long> en : rr.collapsed.entrySet()) {
            if (now >= en.getValue()) reform.add(en.getKey());
        }
        for (BlockPos bp : reform) {
            rr.collapsed.remove(bp);
            w.setBlockState(bp, GateBuilder.brick(net.minecraft.block.BlockStoneBrick.EnumType.CRACKED), 3);
        }
    }

    private static BlockPos safeEntryPos(BlockPos origin, GateLayout.Room room) {
        BlockPos c = GateBuilder.center(origin, room);
        for (int d = 0; d < 4; ++d) {
            if (room.door[d]) {
                return c.add(GateLayout.DIR[d][0] * 5, 0, GateLayout.DIR[d][1] * 5);
            }
        }
        return c.add(5, 0, 0);
    }

    private static int toggleLightsMask(int mask, int idx) {
        int gx = idx % 3, gz = idx / 3;
        mask ^= (1 << idx);
        if (gx > 0) mask ^= (1 << (idx - 1));
        if (gx < 2) mask ^= (1 << (idx + 1));
        if (gz > 0) mask ^= (1 << (idx - 3));
        if (gz < 2) mask ^= (1 << (idx + 3));
        return mask;
    }

    private static void syncLightsGrid(WorldServer w, BlockPos origin, GateLayout.Room room, int mask) {
        for (int k = 0; k < 9; ++k) {
            boolean lit = (mask & (1 << k)) != 0;
            w.setBlockState(GateBuilder.lightsPad(origin, room, k),
                    lit ? Blocks.SEA_LANTERN.getDefaultState() : Blocks.OBSIDIAN.getDefaultState(), 3);
        }
    }

    private static net.minecraft.block.state.IBlockState pairBlock(int col) {
        if (col == 0) return Blocks.EMERALD_BLOCK.getDefaultState();
        if (col == 1) return Blocks.LAPIS_BLOCK.getDefaultState();
        return Blocks.GOLD_BLOCK.getDefaultState();
    }

    /** Handles clicking Lights-Out floor pads, Memory Pair plinths, Peddler pedestals, and Hidden Secret Seals. */
    static boolean onBlockClick(WorldServer w, EntityPlayerMP p, BlockPos pos) {
        Gates.Run r = Gates.runAt(pos.getX(), pos.getZ());
        if (r == null) return false;
        int i = r.roomAt(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        if (i < 0) {
            // Secret seal sits directly on outer wall edge (h), so check all rooms for secretSeal match!
            for (int ri = 0; ri < r.layout.rooms.size(); ++ri) {
                GateLayout.Room rm = r.layout.rooms.get(ri);
                if (rm.secretDir >= 0 && !r.rooms[ri].secretOpened) {
                    BlockPos seal = GateBuilder.secretSeal(r.origin, rm);
                    if (seal != null && (seal.equals(pos) || seal.down().equals(pos))) {
                        openSecretAlcove(w, r, ri, rm, r.rooms[ri], p, seal);
                        return true;
                    }
                }
            }
            return false;
        }
        GateLayout.Room room = r.layout.rooms.get(i);
        Gates.RoomRun rr = r.rooms[i];
        long now = Gates.now();

        // 1. Secret Alcove Wall check
        if (room.secretDir >= 0 && !rr.secretOpened) {
            BlockPos seal = GateBuilder.secretSeal(r.origin, room);
            if (seal != null && (seal.equals(pos) || seal.down().equals(pos))) {
                openSecretAlcove(w, r, i, room, rr, p, seal);
                return true;
            }
        }

        // 2. PUZ_LIGHTS_OUT pad click
        if (room.type == GateLayout.PUZZLE && room.style == GateLayout.PUZ_LIGHTS_OUT && rr.state == 1) {
            for (int k = 0; k < 9; ++k) {
                if (GateBuilder.lightsPad(r.origin, room, k).equals(pos)) {
                    rr.lightsMask = toggleLightsMask(rr.lightsMask, k);
                    syncLightsGrid(w, r.origin, room, rr.lightsMask);
                    int lit = Integer.bitCount(rr.lightsMask);
                    Fx.send(w, Fx.v(Fx.RUNES, 0), Fx.ARCANE, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 0.0, 0.2, 0.0, 1.2, 0.0, 10, -1);
                    Fx.sound(w, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, "minecraft:block.note.chime", 0.9f, 0.65f + lit * 0.1f);
                    if (rr.lightsMask == 0x1FF) {
                        clear(w, r, i, now);
                    }
                    return true;
                }
            }
        }

        // 3. PUZ_RUNE_PAIRS plinth click
        if (room.type == GateLayout.PUZZLE && room.style == GateLayout.PUZ_RUNE_PAIRS && rr.state == 1 && rr.pairColors != null) {
            if (rr.pairPickB >= 0) return true; // Brief pause while mismatched pair hides
            for (int k = 0; k < 6; ++k) {
                if (!GateBuilder.pairPlinth(r.origin, room, k).equals(pos)) continue;
                if ((rr.pairMatched & (1 << k)) != 0 || rr.pairPickA == k) return true;
                int col = rr.pairColors[k];
                w.setBlockState(pos, pairBlock(col), 3);
                int fxEl = col == 0 ? Fx.POISON : (col == 1 ? Fx.ICE : Fx.HOLY);
                Fx.send(w, Fx.v(Fx.RUNES, 1), fxEl, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0.0, 0.3, 0.0, 1.0, 0.0, 10, -1);
                Fx.sound(w, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, "minecraft:block.note.chime", 0.95f, 0.9f + col * 0.25f);
                if (rr.pairPickA < 0) {
                    rr.pairPickA = k;
                } else if (rr.pairColors[rr.pairPickA] == col) {
                    rr.pairMatched |= (1 << rr.pairPickA) | (1 << k);
                    rr.pairPickA = -1;
                    Fx.sound(w, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, "minecraft:entity.player.levelup", 0.7f, 1.35f);
                    if (rr.pairMatched == 0x3F) {
                        clear(w, r, i, now);
                    }
                } else {
                    rr.pairPickB = k;
                    rr.pairHideAt = now + 24L;
                    rr.pairMisses++;
                    Fx.sound(w, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, "minecraft:block.note.bass", 0.9f, 0.6f);
                    if (rr.pairMisses % 3 == 0) {
                        say(inRoom(r, i, r.inside()), "\u00a7c3rd mismatch! Guardians emerge!");
                        spawnWave(w, r, i, true);
                    }
                }
                return true;
            }
        }

        // 4. MERCHANT Mysterious Peddler pedestals
        if (room.type == GateLayout.MERCHANT) {
            for (int k = 0; k < 3; ++k) {
                BlockPos ped = GateBuilder.peddlerPedestal(r.origin, room, k);
                if (ped.equals(pos) || ped.up().equals(pos)) {
                    handlePeddlerTrade(w, r, rr, p, k, ped, now);
                    return true;
                }
            }
        }
        return false;
    }

    private static void openSecretAlcove(WorldServer w, Gates.Run r, int roomIdx, GateLayout.Room room, Gates.RoomRun rr, EntityPlayerMP p, BlockPos seal) {
        rr.secretOpened = true;
        int[] dir = GateLayout.DIR[room.secretDir];
        w.setBlockState(seal, Blocks.AIR.getDefaultState(), 3);
        w.setBlockState(seal.down(), Blocks.AIR.getDefaultState(), 3);
        BlockPos chestPos = seal.down().add(dir[0], 0, dir[1]);
        Gates.fillChest(w, chestPos, Math.min(5, r.gate.rank + 1), 2, w.rand);
        net.minecraft.tileentity.TileEntity te = w.getTileEntity(chestPos);
        if (te instanceof net.minecraft.tileentity.TileEntityChest) {
            Gates.put((net.minecraft.tileentity.TileEntityChest) te, new net.minecraft.item.ItemStack(ModItems.RELIC_SHARD, 1 + w.rand.nextInt(2)), w.rand);
        }
        Coins.add(p, 50 + r.gate.rank * 15);
        Fx.send(w, Fx.NOVA, Fx.HOLY, seal.getX() + 0.5, seal.getY(), seal.getZ() + 0.5, 0.0, 1.0, 0.0, 2.4, 0.0, 16, -1);
        Fx.sound(w, seal.getX() + 0.5, seal.getY(), seal.getZ() + 0.5, "minecraft:ui.toast.challenge_complete", 0.85f, 1.25f);
        p.sendMessage(new TextComponentString("\u00a76\u2726 SECRET VAULT DISCOVERED! \u00a7e+Soul Coins & a Hidden Chest revealed behind the cracked wall!"));
    }

    private static void handlePeddlerTrade(WorldServer w, Gates.Run r, Gates.RoomRun rr, EntityPlayerMP p, int k, BlockPos ped, long now) {
        int bought = rr.peddlerBought.getOrDefault(p.getUniqueID(), 0);
        if ((bought & (1 << k)) != 0) {
            p.sendStatusMessage(new TextComponentString("\u00a77You have already claimed this Peddler offering."), true);
            return;
        }
        int[] costs = {40, 90, 150};
        String[] labels = {
            "Crimson Elixir (Full Heal + Absorption II & Strength I)",
            "Arcane Boon (Choose 1 extra Roguelike Boon)",
            "Mystery Relic Cache (High-Quality Relic or 4 Relic Shards)"
        };
        long prev = rr.peddlerConfirm.getOrDefault(p.getUniqueID(), -1L);
        int prevK = prev < 0 ? -1 : (int) (prev >> 48);
        long prevT = prev & 0xFFFFFFFFFFFFL;
        if (!p.isSneaking() && (prevK != k || now - prevT > 100L)) {
            rr.peddlerConfirm.put(p.getUniqueID(), (((long) k) << 48) | now);
            p.sendStatusMessage(new TextComponentString("\u00a76[Peddler] \u00a7e" + labels[k] + " \u00a77\u2014 \u00a76" + costs[k] + " Soul Coins \u00a78(Click again to buy)"), true);
            Fx.sound(p, "minecraft:entity.villager.ambient", 0.7f, 1.15f);
            return;
        }
        if (!p.capabilities.isCreativeMode && !Coins.spend(p, costs[k])) {
            p.sendStatusMessage(new TextComponentString("\u00a7cNeed " + costs[k] + " Soul Coins for " + labels[k] + "."), true);
            return;
        }
        rr.peddlerBought.put(p.getUniqueID(), bought | (1 << k));
        rr.peddlerConfirm.remove(p.getUniqueID());
        if (k == 0) {
            p.setHealth(p.getMaxHealth());
            Power.setMana(p, Power.maxMana(p));
            Power.setFocus(p, Power.maxFocus(p));
            p.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 3600, 1, false, false));
            p.addPotionEffect(new PotionEffect(MobEffects.STRENGTH, 3600, 0, false, false));
            Power.sync(p, true);
            p.sendMessage(new TextComponentString("\u00a7c\u2726 Peddler's Crimson Elixir restores you & grants Strength + Absorption!"));
        } else if (k == 1) {
            GateBoons.offer(r, p, "PEDDLER'S BOON", "A rare blessing purchased inside the Gate");
        } else {
            net.minecraft.item.ItemStack reward = w.rand.nextInt(100) < 65
                    ? Relics.random(w.rand)
                    : new net.minecraft.item.ItemStack(ModItems.RELIC_SHARD, 4);
            if (Relics.isRelic(reward)) {
                Gear.roll(reward, w.rand, Math.max(2, Stats.stats(p)[6]));
            }
            if (!p.inventory.addItemStackToInventory(reward)) {
                p.dropItem(reward, false);
            }
            p.sendMessage(new TextComponentString("\u00a76\u2726 Mystery Relic Cache yielded \u00a7f" + reward.getDisplayName() + "\u00a76!"));
        }
        Fx.send(w, Fx.TIERUP, k == 0 ? Fx.BLOOD : (k == 1 ? Fx.ARCANE : Fx.HOLY), ped.getX() + 0.5, ped.getY() + 1.2, ped.getZ() + 0.5, 0.0, 1.0, 0.0, 1.4, 0.0, 14, -1);
        Fx.sound(p, "minecraft:entity.villager.yes", 0.85f, 1.15f);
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
        long now = Gates.now();
        // 1. Laser Sweep Trap disarm levers
        if (room.type == GateLayout.TRAP && room.style == GateLayout.TRAP_LASER_SWEEP && rr.state == 1) {
            for (int k = 0; k < 2; ++k) {
                if (!GateBuilder.laserLever(r.origin, room, k).equals(pos)) continue;
                if ((rr.laserLevers & (1 << k)) != 0) return true;
                rr.laserLevers |= (1 << k);
                Fx.sound(w, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, "minecraft:block.note.chime", 1.0f, 1.2f + k * 0.25f);
                say(inRoom(r, i, r.inside()), "\u00a7a\u2726 Laser Disarm Lever " + Integer.bitCount(rr.laserLevers) + "/2 pulled!");
                if (rr.laserLevers == 3) {
                    clear(w, r, i, now);
                }
                return false;
            }
            return true;
        }
        // 2. Lights-Out Puzzle Reset Lever
        if (room.type == GateLayout.PUZZLE && room.style == GateLayout.PUZ_LIGHTS_OUT && rr.state == 1) {
            if (GateBuilder.lightsResetLever(r.origin, room).equals(pos)) {
                rr.lightsMask = rr.lightsInitial;
                syncLightsGrid(w, r.origin, room, rr.lightsMask);
                Fx.sound(w, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, "minecraft:block.lever.click", 0.9f, 0.9f);
                p.sendStatusMessage(new TextComponentString("\u00a7bRunic Grid reset to initial pattern."), true);
                return true;
            }
            return true;
        }
        if (room.type != GateLayout.PUZZLE || room.style != GateLayout.PUZ_SIMON_PILLARS || rr.state != 1) {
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
