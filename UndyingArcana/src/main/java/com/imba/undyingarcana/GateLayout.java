package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The room graph of a gate dungeon: a random walk on a grid from the start room to the boss room, plus side rooms.
 * Pure data; the same seed, rank and theme always give the same layout.
 */
final class GateLayout {
    static final int CELL = 28;
    static final int ROOM = 7;
    static final int BOSS_HALF = 12;
    static final int H = 6;
    static final int LIMIT = 8;

    static final int START = 0, COMBAT = 1, ELITE = 2, TRAP = 3, PUZZLE = 4, TREASURE = 5, REST = 6, MINIBOSS = 7, BOSS = 8;
    static final String[] TYPE = {"Entrance", "Combat", "Elite", "Trap", "Puzzle", "Treasure", "Rest", "Mini-boss", "Boss"};
    /** Rooms (boss room not counted) per rank E..S. */
    static final int[] ROOMS = {4, 5, 6, 7, 8, 10};

    static final class Room {
        final int gx, gz;
        int type;
        boolean main;
        /** Grid offsets of the connected neighbours: 0 +x, 1 -x, 2 +z, 3 -z. */
        final boolean[] door = new boolean[4];

        Room(int gx, int gz) {
            this.gx = gx;
            this.gz = gz;
        }

        int half() {
            return this.type == BOSS ? BOSS_HALF : ROOM;
        }

        /** Rooms that close their doors until something is done inside. */
        boolean locks() {
            return this.type != START && this.type != REST;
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
        for (int i = 0; i < side.size(); ++i) {
            int roll = rand.nextInt(6);
            int t = roll < 3 ? TREASURE : (roll < 5 ? REST : PUZZLE);
            if (i == side.size() - 1 && !rest && this.rooms.size() >= 7) {
                t = REST;
            }
            rest |= t == REST;
            side.get(i).type = t;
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

    /** A short signature for "same seed gives the same layout" checks. */
    String signature() {
        StringBuilder sb = new StringBuilder();
        for (Room r : this.rooms) {
            sb.append(r.gx).append(',').append(r.gz).append(':').append(r.type).append(';');
        }
        return sb.toString();
    }
}
