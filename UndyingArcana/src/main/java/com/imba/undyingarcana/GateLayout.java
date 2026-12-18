package com.imba.undyingarcana;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The room graph of a gate dungeon: a spanning tree on a grid from the start room to the boss room,
 * plus side branches — with true 3D multi-level room elevations (room.dy / room.doorDy) and 4 distinct
 * multi-tier interior architectural styles so dungeons are never flat.
 * Pure deterministic data: the same seed and rank always give the exact same layout.
 */
final class GateLayout {
    static final int CELL = 34;
    static final int ROOM = 7;
    static final int COMBAT_HALF = 8;
    static final int MINIBOSS_HALF = 10;
    static final int BOSS_HALF = 13;
    static final int H = 10;
    static final int COMBAT_H = 11;
    static final int PUZZLE_H = 13;
    static final int MINIBOSS_H = 14;
    static final int SUSPENSION_H = 15;
    static final int BOSS_H = 17;
    static final int LIMIT = 8;

    static final int START = 0, COMBAT = 1, ELITE = 2, TRAP = 3, PUZZLE = 4, TREASURE = 5, REST = 6, MINIBOSS = 7, BOSS = 8, MERCHANT = 9;
    static final String[] TYPE = {"Entrance", "Combat", "Elite", "Trap", "Puzzle", "Treasure", "Rest", "Mini-boss", "Boss", "Peddler"};
    /** Rooms (boss room not counted) per rank E..S. */
    static final int[] ROOMS = {4, 5, 6, 7, 8, 10};

    /** 3 Distinct Non-Combat Trap Room Mechanics. */
    static final int TRAP_FLAME_GRID = 0;     // 3x3 rune floor eruptions + center disarm plate
    static final int TRAP_LASER_SWEEP = 1;    // Rotating arcane laser beams + cover pillars + 2 corner disarm levers
    static final int TRAP_COLLAPSE_RUN = 2;   // Crumbling abyssal bridge tiles + 2 opposite corner seals
    static final int TRAP_STYLE_COUNT = 3;

    /** 4 Distinct Puzzle Room Mechanics (100% solvable in survival without special spells). */
    static final int PUZ_SIMON_PILLARS = 0;   // 4 chiming obelisks (memory sequence)
    static final int PUZ_LIGHTS_OUT = 1;      // 3x3 runic grid alignment (guaranteed 2-3 click solution + reset)
    static final int PUZ_STEPPING_STONES = 2; // 3D spiral sky-step parkour to elevated Crown beacon
    static final int PUZ_RUNE_PAIRS = 3;      // 6 veiled elemental plinths (3 matching gem pairs)
    static final int PUZ_STYLE_COUNT = 4;

    /** 8 Distinct Non-Flat Architectural Archetypes for Combat / Elite / Mini-boss chambers (zero repeats per run!). */
    static final int STYLE_OCTAGONAL = 0;     // Terraced octagonal rotunda with sunken central battle ring
    static final int STYLE_AMPHITHEATER = 1;  // 3-tier sunken colosseum (door +2, middle terrace +1, arena 0)
    static final int STYLE_CHASM = 2;         // Deep 6-block themed abyss crossed by arched humpback bridges
    static final int STYLE_BALCONY = 3;       // 2-story gothic nave with +3 side balconies & +4 sky-bridge
    static final int STYLE_CANYON = 4;        // Asymmetric split-level ruined canyon & crumbling aqueduct
    static final int STYLE_ZIGGURAT = 5;      // Stepped temple ziggurat (enter low, climb +2 to summit plateau!)
    static final int STYLE_CLOISTER = 6;      // Vaulted 9-bay pillared cloister hall & sunken crypt channels
    static final int STYLE_SUSPENSION = 7;    // 15-block-tall cavern with iron-chained suspended platform over 8-block chasm
    static final int STYLE_COUNT = 8;

    static final class Room {
        final int gx, gz;
        int type;
        boolean main;
        /** Grid offsets of the connected neighbours: 0 +x, 1 -x, 2 +z, 3 -z. */
        final boolean[] door = new boolean[4];
        /** Center arena floor offset relative to GateBuilder.Y (varies per room: non-flat 3D dungeon!). */
        int dy;
        /** Doorway sill offset relative to GateBuilder.Y (>= dy; +2 for sunken amphitheater & Boss Cathedral). */
        int doorDy;
        /** Architectural / mechanic archetype (0..7 for Combat, 0..2 for Trap, 0..3 for Puzzle). */
        int style;
        /** Optional hidden Cracked Secret Alcove wall direction (0..3), or -1 if none. */
        int secretDir = -1;

        Room(int gx, int gz) {
            this.gx = gx;
            this.gz = gz;
        }

        int half() {
            if (this.type == BOSS) {
                return BOSS_HALF;
            }
            if (this.type == MINIBOSS) {
                return MINIBOSS_HALF;
            }
            if (this.type == COMBAT || this.type == ELITE) {
                return COMBAT_HALF;
            }
            return ROOM;
        }

        int height() {
            if (this.type == BOSS) {
                return BOSS_H;
            }
            if (this.type == MINIBOSS) {
                return MINIBOSS_H;
            }
            if (this.type == PUZZLE) {
                return PUZZLE_H;
            }
            if (this.type == COMBAT || this.type == ELITE) {
                return this.style == STYLE_SUSPENSION ? SUSPENSION_H : COMBAT_H;
            }
            return H;
        }

        /** Rooms that close their doors until something is done inside. */
        boolean locks() {
            return this.type != START && this.type != REST && this.type != MERCHANT;
        }
    }

    final List<Room> rooms = new ArrayList<Room>();
    final int rank;

    private GateLayout(int rank) {
        this.rank = rank;
    }

    Room at(int gx, int gz) {
        for (Room r : this.rooms) {
            if (r.gx == gx && r.gz == gz) {
                return r;
            }
        }
        return null;
    }

    Room boss() {
        for (Room r : this.rooms) {
            if (r.type == BOSS) {
                return r;
            }
        }
        return null;
    }

    /** Rooms that count for the "Rooms n/m" line: every room that must be cleared. */
    int lockable() {
        int n = 0;
        for (Room r : this.rooms) {
            if (r.locks()) {
                ++n;
            }
        }
        return n;
    }

    static final int[][] DIR = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    static int opposite(int d) {
        return d ^ 1;
    }

    static GateLayout forTower(long seed, int floor) {
        int rank = Math.max(0, Math.min(5, (floor - 1) / 3));
        GateLayout l = new GateLayout(rank);
        Room start = new Room(0, 0);
        start.type = START;
        start.main = true;
        start.door[2] = true; // +z into arena
        start.dy = 0;
        start.doorDy = 0;

        Room arena = new Room(0, 1);
        arena.main = true;
        arena.door[3] = true; // -z back to start
        if (floor % 5 == 0) {
            arena.type = BOSS;
            arena.dy = -2;
            arena.doorDy = 0;
        } else {
            arena.type = (floor % 5 >= 3) ? ELITE : COMBAT;
            arena.style = (int) ((Math.abs(seed % STYLE_COUNT) + floor - 1) % STYLE_COUNT);
            arena.doorDy = 0;
            arena.dy = (arena.style == STYLE_AMPHITHEATER) ? -2 : 0;
        }
        l.rooms.add(start);
        l.rooms.add(arena);
        return l;
    }

    static GateLayout generate(long seed, int rank) {
        rank = Math.max(0, Math.min(5, rank));
        for (int attempt = 0; attempt < 50; ++attempt) {
            GateLayout l = tryGenerate(new Random(seed * 31L + attempt), rank);
            if (l != null) {
                return l;
            }
        }
        // a straight line always fits
        GateLayout l = new GateLayout(rank);
        int n = ROOMS[rank];
        for (int i = 0; i <= n; ++i) {
            Room r = new Room(i, 0);
            r.main = true;
            r.type = i == 0 ? START : (i == n ? BOSS : COMBAT);
            l.rooms.add(r);
            if (i > 0) {
                link(l.rooms.get(i - 1), 0, r);
            }
        }
        l.assignVerticality(new Random(seed * 97L + 13L));
        return l;
    }

    private static void link(Room a, int d, Room b) {
        a.door[d] = true;
        b.door[opposite(d)] = true;
    }

    private boolean free(int gx, int gz) {
        return Math.abs(gx) <= LIMIT && Math.abs(gz) <= LIMIT && this.at(gx, gz) == null;
    }

    private static GateLayout tryGenerate(Random rand, int rank) {
        GateLayout l = new GateLayout(rank);
        int n = ROOMS[rank];
        int branches = Math.min(3, Math.max(1, n / 3));
        int mainRooms = n - 1 - branches;
        Room cur = new Room(0, 0);
        cur.main = true;
        cur.type = START;
        l.rooms.add(cur);
        // main path: start, mainRooms rooms, boss
        for (int i = 0; i <= mainRooms; ++i) {
            List<Integer> dirs = new ArrayList<Integer>();
            for (int d = 0; d < 4; ++d) {
                if (l.free(cur.gx + DIR[d][0], cur.gz + DIR[d][1])) {
                    dirs.add(d);
                }
            }
            if (dirs.isEmpty()) {
                return null;
            }
            int d = dirs.get(rand.nextInt(dirs.size()));
            Room next = new Room(cur.gx + DIR[d][0], cur.gz + DIR[d][1]);
            next.main = true;
            next.type = i == mainRooms ? BOSS : COMBAT;
            l.rooms.add(next);
            link(cur, d, next);
            cur = next;
        }
        // side rooms hang off a main room (never the boss room)
        List<Room> main = new ArrayList<Room>(l.rooms);
        main.remove(main.size() - 1);
        for (int b = 0; b < branches; ++b) {
            boolean placed = false;
            for (int tries = 0; tries < 20 && !placed; ++tries) {
                Room from = main.get(rand.nextInt(main.size()));
                int d = rand.nextInt(4);
                int gx = from.gx + DIR[d][0];
                int gz = from.gz + DIR[d][1];
                if (!l.free(gx, gz) || l.nextToBoss(gx, gz)) {
                    continue;
                }
                Room side = new Room(gx, gz);
                side.type = TREASURE;
                l.rooms.add(side);
                link(from, d, side);
                placed = true;
            }
            if (!placed) {
                return null;
            }
        }
        l.assign(rand);
        l.assignVerticality(rand);
        return l;
    }

    private boolean nextToBoss(int gx, int gz) {
        for (int[] d : DIR) {
            Room r = this.at(gx + d[0], gz + d[1]);
            if (r != null && r.type == BOSS) {
                return true;
            }
        }
        return false;
    }

    /** Room types: main rooms fight, trap or puzzle; the last one before the boss is an elite (a mini-boss at A/S); side rooms reward. */
    private void assign(Random rand) {
        List<Room> main = new ArrayList<Room>();
        List<Room> side = new ArrayList<Room>();
        for (Room r : this.rooms) {
            if (r.type == START || r.type == BOSS) {
                continue;
            }
            (r.main ? main : side).add(r);
        }
        if (!main.isEmpty()) {
            main.get(main.size() - 1).type = this.rank >= 4 ? MINIBOSS : ELITE;
            for (int i = 0; i < main.size() - 1; ++i) {
                int roll = rand.nextInt(10);
                main.get(i).type = roll < 5 ? COMBAT : (roll < 7 ? TRAP : (roll < 9 ? PUZZLE : ELITE));
            }
            if (main.size() > 1) {
                main.get(0).type = COMBAT;
            }
        }
        boolean rest = false;
        boolean merch = false;
        for (int i = 0; i < side.size(); ++i) {
            int roll = rand.nextInt(8);
            int t = roll < 3 ? TREASURE : (roll < 5 ? REST : (roll == 5 ? MERCHANT : PUZZLE));
            if (i == side.size() - 1 && !rest && this.rooms.size() >= 7) {
                t = REST;
            } else if (i == 0 && !merch && side.size() >= 2 && rand.nextBoolean()) {
                t = MERCHANT;
            }
            rest |= t == REST;
            merch |= t == MERCHANT;
            side.get(i).type = t;
        }
    }

    /**
     * Assigns true 3D room elevations (room.doorDy & room.dy) over the room spanning tree plus
     * varied multi-level room styles so corridors step up/down dramatically and no floor feels flat.
     */
    private void assignVerticality(Random rand) {
        if (this.rooms.isEmpty()) {
            return;
        }
        // Deal all 8 combat styles, 3 trap mechanics, and 4 puzzle mechanics from shuffled decks (no repeats!)
        int[] deck = shuffledDeck(STYLE_COUNT, rand);
        int[] trapDeck = shuffledDeck(TRAP_STYLE_COUNT, rand);
        int[] puzDeck = shuffledDeck(PUZ_STYLE_COUNT, rand);
        int deckIdx = 0, trapIdx = 0, puzIdx = 0;
        for (Room r : this.rooms) {
            if (r.type == COMBAT || r.type == ELITE || r.type == MINIBOSS) {
                r.style = deck[deckIdx++ % STYLE_COUNT];
            } else if (r.type == TRAP) {
                r.style = trapDeck[trapIdx++ % TRAP_STYLE_COUNT];
            } else if (r.type == PUZZLE) {
                r.style = puzDeck[puzIdx++ % PUZ_STYLE_COUNT];
            }
        }
        // Optional Hidden Cracked Secret Wall Alcove in 1 Combat/Rest room (65% of Gate runs)
        if (rand.nextInt(100) < 65) {
            List<Room> cands = new ArrayList<Room>();
            for (Room r : this.rooms) {
                if (r.type == COMBAT || r.type == REST || r.type == ELITE) {
                    cands.add(r);
                }
            }
            java.util.Collections.shuffle(cands, rand);
            for (Room r : cands) {
                List<Integer> walls = new ArrayList<Integer>();
                for (int d = 0; d < 4; ++d) {
                    if (!r.door[d]) walls.add(d);
                }
                if (!walls.isEmpty()) {
                    r.secretDir = walls.get(rand.nextInt(walls.size()));
                    break;
                }
            }
        }
        // BFS elevation assignment from Start (guaranteed acyclic tree -> zero corridor conflicts)
        Room start = this.rooms.get(0);
        start.doorDy = 0;
        start.dy = 0;
        List<Room> visited = new ArrayList<Room>();
        ArrayDeque<Room> q = new ArrayDeque<Room>();
        visited.add(start);
        q.add(start);
        while (!q.isEmpty()) {
            Room cur = q.poll();
            for (int d = 0; d < 4; ++d) {
                if (!cur.door[d]) {
                    continue;
                }
                Room nxt = this.at(cur.gx + DIR[d][0], cur.gz + DIR[d][1]);
                if (nxt == null || visited.contains(nxt)) {
                    continue;
                }
                visited.add(nxt);
                int step;
                if (nxt.type == BOSS) {
                    // Grand descent into the cavernous Boss Cathedral
                    step = -4;
                } else if (!nxt.main) {
                    // Side branches climb to elevated overlooks (+3) or dip into sunken vaults (-3)
                    step = nxt.type == REST ? 3 : (rand.nextBoolean() ? 3 : -3);
                } else {
                    // Main descent with occasional dramatic climb so the path winds vertically in 3D
                    step = (rand.nextInt(10) < 7) ? -(3 + rand.nextInt(2)) : 3;
                }
                int nextDoorDy = Math.max(-28, Math.min(24, cur.doorDy + step));
                // Avoid flat 0-step corridor when clamped
                if (nextDoorDy == cur.doorDy) {
                    nextDoorDy = cur.doorDy >= 0 ? cur.doorDy - 3 : cur.doorDy + 3;
                }
                nxt.doorDy = nextDoorDy;
                // Boss Cathedral & Amphitheater sink central arena (-2); Temple Ziggurat rises (+2) from doorway base to summit!
                if (nxt.type == BOSS || ((nxt.type == COMBAT || nxt.type == ELITE || nxt.type == MINIBOSS) && nxt.style == STYLE_AMPHITHEATER)) {
                    nxt.dy = nextDoorDy - 2;
                } else if ((nxt.type == COMBAT || nxt.type == ELITE || nxt.type == MINIBOSS) && nxt.style == STYLE_ZIGGURAT) {
                    nxt.dy = nextDoorDy + 2;
                } else {
                    nxt.dy = nextDoorDy;
                }
                q.add(nxt);
            }
        }
    }

    /** True when every room can be reached from the start room through doors. */
    boolean connected() {
        List<Room> seen = new ArrayList<Room>();
        List<Room> todo = new ArrayList<Room>();
        todo.add(this.rooms.get(0));
        while (!todo.isEmpty()) {
            Room r = todo.remove(todo.size() - 1);
            if (seen.contains(r)) {
                continue;
            }
            seen.add(r);
            for (int d = 0; d < 4; ++d) {
                if (!r.door[d]) {
                    continue;
                }
                Room o = this.at(r.gx + DIR[d][0], r.gz + DIR[d][1]);
                if (o != null && o.door[opposite(d)]) {
                    todo.add(o);
                }
            }
        }
        return seen.size() == this.rooms.size();
    }

    private static int[] shuffledDeck(int n, Random rand) {
        int[] deck = new int[n];
        for (int i = 0; i < n; ++i) deck[i] = i;
        for (int i = n - 1; i > 0; --i) {
            int j = rand.nextInt(i + 1);
            int tmp = deck[i];
            deck[i] = deck[j];
            deck[j] = tmp;
        }
        return deck;
    }

    /** A short signature for "same seed gives the same layout" checks. */
    String signature() {
        StringBuilder sb = new StringBuilder();
        for (Room r : this.rooms) {
            sb.append(r.gx).append(',').append(r.gz).append(':').append(r.type).append(';');
        }
        return sb.toString();
    }
}
