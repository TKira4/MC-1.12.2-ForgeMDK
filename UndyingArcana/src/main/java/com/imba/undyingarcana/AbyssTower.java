package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.IScoreCriteria;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Endless Abyssal Tower:
 * - Entered via Abyssal Key (craftable, 350 Soul Coins in Shop, or 25% S-Rank Gate chest drop).
 * - Cycles all 8 non-flat multi-level room architectures and a 23-block Boss Cathedral every 5th floor.
 * - Permanent Checkpoints every 5 Boss Floors (1, 6, 11, 16...) selectable via Shift+Right-Click on Abyssal Key,
 *   granting Starter Roguelike Boons (1 per 5 floors skipped, max 3).
 * - Risk/Reward banking: Extract between floors for 100% banked loot; dying keeps all player gear & pays 50% banked loot.
 */
public final class AbyssTower {
    public static Item ABYSSAL_KEY;
    private static final String K_CP = "ua_tower_cp";
    private static final String K_SEL = "ua_tower_sel";
    private static final String K_BEST = "ua_tower_best";

    private AbyssTower() {
    }

    public static void register(List<Item> all) {
        ABYSSAL_KEY = new AbyssalKeyItem();
        ABYSSAL_KEY.setRegistryName("undyingarcana", "abyssal_key");
        ABYSSAL_KEY.setUnlocalizedName("undyingarcana.abyssal_key");
        ABYSSAL_KEY.setCreativeTab(UndyingArcana.TAB);
        ABYSSAL_KEY.setMaxStackSize(16);
        all.add(ABYSSAL_KEY);
    }

    /** Highest unlocked permanent starting floor (1, 6, 11, 16...). */
    public static int maxCheckpoint(EntityPlayer p) {
        if (p == null) return 1;
        int cp = Stats.data(p).getInteger(K_CP);
        if (cp < 1) return 1;
        return 1 + ((cp - 1) / 5) * 5;
    }

    public static int selectedCheckpoint(EntityPlayer p) {
        if (p == null) return 1;
        int max = maxCheckpoint(p);
        int sel = Stats.data(p).getInteger(K_SEL);
        if (sel < 1 || sel > max || (sel - 1) % 5 != 0) {
            return max;
        }
        return sel;
    }

    public static int bestFloor(EntityPlayer p) {
        return p == null ? 0 : Stats.data(p).getInteger(K_BEST);
    }

    private static void stampKey(ItemStack s, int sel, int max) {
        if (s == null || s.isEmpty() || s.getItem() != ABYSSAL_KEY) return;
        NBTTagCompound tag = s.hasTagCompound() ? s.getTagCompound() : new NBTTagCompound();
        tag.setInteger("ua_tw_sel", sel);
        tag.setInteger("ua_tw_max", max);
        s.setTagCompound(tag);
    }

    public static void cycleCheckpoint(EntityPlayerMP p, ItemStack held) {
        int max = maxCheckpoint(p);
        int cur = selectedCheckpoint(p);
        int next = cur + 5;
        if (next > max) {
            next = 1;
        }
        Stats.data(p).setInteger(K_SEL, next);
        stampKey(held, next, max);
        int starterBoons = Math.min(3, (next - 1) / 5);
        Fx.sound(p, "minecraft:block.note.chime", 0.7f, 1.15f);
        p.sendStatusMessage(new TextComponentString("\u00a75\u2726 Abyssal Tower Start: \u00a76Floor " + next
                + (starterBoons > 0 ? " \u00a7b(+" + starterBoons + " Starter Boon" + (starterBoons > 1 ? "s" : "") + ")" : "")
                + " \u00a77[Max Checkpoint: F" + max + "]"), true);
    }

    private static void unlockCheckpoint(EntityPlayerMP p, int clearedBossFloor) {
        int nextCp = clearedBossFloor + 1; // 6, 11, 16...
        NBTTagCompound d = Stats.data(p);
        int prev = maxCheckpoint(p);
        if (nextCp > prev) {
            d.setInteger(K_CP, nextCp);
            d.setInteger(K_SEL, nextCp);
            p.sendMessage(new TextComponentString("\u00a76\u2726 Permanent Tower Checkpoint Unlocked: \u00a7eFloor " + nextCp
                    + "\u00a77! Shift+Right-Click your Abyssal Key to start here next run."));
            Fx.sound(p, "minecraft:ui.toast.challenge_complete", 0.9f, 1.15f);
        }
    }

    private static void recordBest(WorldServer w, EntityPlayerMP p, int floor) {
        NBTTagCompound d = Stats.data(p);
        int best = Math.max(d.getInteger(K_BEST), floor);
        d.setInteger(K_BEST, best);
        Scoreboard sb = w.getScoreboard();
        if (sb.getObjective("za_lb_tower") == null) {
            sb.addScoreObjective("za_lb_tower", IScoreCriteria.DUMMY).setDisplayName("Abyssal Tower Floor");
        }
        sb.getOrCreateScore(p.getName(), sb.getObjective("za_lb_tower")).setScorePoints(best);
    }

    private static int[] rollTowerMutators(long seed, int floor) {
        int count = floor >= 10 ? 3 : (floor >= 5 ? 2 : 1);
        Random r = new Random(seed ^ (floor * 0x9E3779B97F4A7C15L));
        List<Integer> pool = new ArrayList<Integer>();
        for (int i = 0; i < GateBoons.MUT_NAME.length; ++i) {
            pool.add(i);
        }
        Collections.shuffle(pool, r);
        int[] out = new int[Math.min(count, pool.size())];
        for (int i = 0; i < out.length; ++i) {
            out[i] = pool.get(i);
        }
        return out;
    }

    /** Opens a fresh Endless Abyssal Tower run starting at startFloor (1, 6, 11... or custom via /uagate tower). */
    public static String enter(EntityPlayerMP p, int startFloor, boolean consumeKey, ItemStack heldKey) {
        if (p == null || p.world.isRemote) return "Unavailable.";
        if (!Stats.on(p.world)) return "Undying Arcana is not enabled in this world.";
        if (p.dimension == GateDimension.ID || Gates.runOfMember(p.getUniqueID()) != null) {
            return "You are already inside a Gate or Abyssal Tower run.";
        }
        int floor = Math.max(1, Math.min(200, startFloor));
        Gates.Data data = Gates.data();
        int slot = -1;
        for (int i = 0; i < GateBuilder.SLOTS; ++i) {
            int s = (data.nextSlot + i) % GateBuilder.SLOTS;
            if (Gates.slotFree(s)) {
                slot = s;
                break;
            }
        }
        if (slot < 0) {
            return "All dungeon instances are currently full. Try again shortly.";
        }
        if (consumeKey && !p.capabilities.isCreativeMode && heldKey != null && !heldKey.isEmpty()) {
            heldKey.shrink(1);
        }
        data.nextSlot = (slot + 1) % GateBuilder.SLOTS;
        long now = Gates.now();
        long seed = p.world.rand.nextLong();
        int rank = Math.min(5, (floor - 1) / 3);
        int theme = (floor - 1 + Math.abs((int) (seed % GateBuilder.THEME.length))) % GateBuilder.THEME.length;

        Gates.Gate g = new Gates.Gate();
        g.id = -(Gates.nextRun + 1000);
        g.rank = rank;
        g.theme = theme;
        g.seed = seed;
        g.key = true;
        g.owner = p.getUniqueID().toString();

        Gates.Run r = new Gates.Run();
        r.id = Gates.nextRun++;
        r.slot = slot;
        r.gate = g;
        r.tower = true;
        r.towerFloor = floor;
        r.origin = GateBuilder.origin(slot);
        r.layout = GateLayout.forTower(seed, floor);
        r.mutators = rollTowerMutators(seed, floor);
        r.rooms = new Gates.RoomRun[r.layout.rooms.size()];
        for (int i = 0; i < r.rooms.length; ++i) {
            r.rooms[i] = new Gates.RoomRun();
        }
        r.state = Gates.BUILDING;
        r.started = now;
        r.lastInside = now;
        r.members.add(p.getUniqueID());
        r.waiting.add(p.getUniqueID());

        // Grant Starter Roguelike Boons for checkpoint starts (1 per 5 floors skipped, max 3)
        int starterBoons = Math.min(3, (floor - 1) / 5);
        if (starterBoons > 0) {
            List<Integer> pool = new ArrayList<Integer>();
            for (int i = 0; i < GateBoons.BOON_NAME.length; ++i) {
                pool.add(i);
            }
            Collections.shuffle(pool, p.getRNG());
            List<Integer> owned = new ArrayList<Integer>();
            StringBuilder names = new StringBuilder();
            for (int i = 0; i < starterBoons; ++i) {
                int bid = pool.get(i);
                owned.add(bid);
                if (i > 0) names.append(", ");
                names.append(GateBoons.BOON_NAME[bid]);
            }
            r.boons.put(p.getUniqueID(), owned);
            p.sendMessage(new TextComponentString("\u00a7b\u2726 Checkpoint Starter Boons: \u00a7e" + names));
        }

        // Save Overworld return coordinates cleanly using Gates.saveOrigin
        Gates.saveOrigin(p, null);

        queueFloorBuild(data, r, slot, seed, theme);
        Gates.RUNS.put(r.id, r);
        Gates.ensureGateWorld();
        Fx.sound(p, "minecraft:block.portal.travel", 0.7f, 1.15f);
        p.sendStatusMessage(new TextComponentString("\u00a75\u2726 Opening Abyssal Tower \u00a76Floor " + floor + "\u00a77..."), true);
        return null;
    }

    private static void queueFloorBuild(Gates.Data data, Gates.Run r, int slot, long seed, int theme) {
        List<int[]> old = data.slotBoxes.get(slot);
        if (old != null) {
            r.queue.addAll(GateBuilder.clear(old));
        }
        List<int[]> boxes = GateBuilder.boxes(r.origin, r.layout);
        data.slotBoxes.put(slot, boxes);
        data.markDirty();
        r.queue.addAll(GateBuilder.build(r.origin, r.layout, theme, seed));
        List<GateBuilder.Put> late = new ArrayList<GateBuilder.Put>();
        for (java.util.Iterator<GateBuilder.Put> it = r.queue.iterator(); it.hasNext(); ) {
            GateBuilder.Put put = it.next();
            if (put.state.getLightValue() > 0 || put.state.getBlock() == Blocks.CHEST || put.state.getBlock() == GateBlocks.SHRINE_CORE) {
                late.add(put);
                it.remove();
            }
        }
        r.queue.addAll(late);
    }

    /** Called by GateRooms.clear when the combat/boss arena (Room 1) of a Tower floor is cleared! */
    public static void onFloorCleared(WorldServer w, Gates.Run r, BlockPos center, long now) {
        if (r == null || !r.tower || r.state == Gates.CLEARED) return;
        r.state = Gates.CLEARED;
        r.endAt = now + 3600L; // 3 minutes to rest, pick boon, and ascend or extract

        int floor = r.towerFloor;
        boolean bossFloor = (floor % 5 == 0);
        float mult = 1.0f + 0.15f * floor + GateBoons.lootBonusPct(r) / 100.0f;
        int addCoins = Math.round((35 + floor * 18) * mult);
        int addShards = 1 + (floor >= 4 ? 1 : 0) + (bossFloor ? 3 : 0);
        int addCores = bossFloor ? (1 + floor / 10) : 0;
        int addEssence = (bossFloor && floor >= 10) ? 1 : 0;

        r.bankedCoins += addCoins;
        r.bankedShards += addShards;
        r.bankedCores += addCores;
        r.bankedEssence += addEssence;
        r.bankedFloors++;

        // Place Intermission Sanctuary Fountain (center) + Gold Ascend Pad (North) + Emerald Extract Pad (South)
        r.towerShrinePos = center;
        r.ascendPad = center.add(0, 0, -4);
        r.extractPad = center.add(0, 0, 4);

        w.setBlockState(center, GateBlocks.shrine(0), 3);
        w.setBlockState(r.ascendPad.down(), Blocks.GOLD_BLOCK.getDefaultState(), 3);
        w.setBlockState(r.ascendPad, GateBlocks.EXIT.getDefaultState(), 3);
        w.setBlockState(r.extractPad.down(), Blocks.EMERALD_BLOCK.getDefaultState(), 3);
        w.setBlockState(r.extractPad, GateBlocks.EXIT.getDefaultState(), 3);

        Fx.sendFar(w, Fx.CINE, GateBuilder.THEME_EL[r.gate.theme], center.getX() + 0.5, center.getY(), center.getZ() + 0.5, 0.0, 0.0, 0.0, 2.0, 4.0, 32, -1, 72.0);
        for (EntityPlayerMP p : r.inside()) {
            recordBest(w, p, floor);
            if (bossFloor) {
                unlockCheckpoint(p, floor);
            }
            p.heal(p.getMaxHealth() * 0.45f);
            Power.setMana(p, Power.maxMana(p));
            Power.setFocus(p, Power.maxFocus(p));
            Power.sync(p, true);
            GateBoons.offer(r, p, "FLOOR " + floor + " CLEARED", "Choose a Roguelike Boon before ascending");
            Gates.title(p, "\u00a76Floor " + floor + " Cleared!", "\u00a7eBanked: " + r.bankedCoins + "c \u00b7 " + r.bankedShards + " Shards" + (r.bankedCores > 0 ? " \u00b7 " + r.bankedCores + " Cores" : ""));
            Fx.sound(p, "minecraft:ui.toast.challenge_complete", 0.85f, 1.15f);
            p.sendMessage(new TextComponentString("\u00a7a\u2714 Floor " + floor + " cleared! \u00a7e+" + addCoins + "c, +" + addShards + " Shards"
                    + (addCores > 0 ? ", +" + addCores + " Mythic Core" : "")
                    + (addEssence > 0 ? ", \u00a7d+" + addEssence + " Calamity Essence" : "")
                    + " \u00a77(Banked: \u00a7e" + r.bankedCoins + "c \u00a7d" + r.bankedShards + "s \u00a76" + r.bankedCores + "m"
                    + (r.bankedEssence > 0 ? " \u00a75" + r.bankedEssence + "e" : "") + "\u00a77)"));
            p.sendMessage(new TextComponentString("\u00a76\u00bb North Gold Pad \u00a77(sneak or \u00a7e/uagate ascend\u00a77): Ascend to Floor " + (floor + 1)
                    + "  \u00a78|  \u00a7aSouth Emerald Pad \u00a77(sneak or \u00a7a/uagate leave\u00a77): Extract 100% Loot!"));
            Gates.hud(p, r, now);
        }
    }

    /** Transitions an active cleared Tower Run up to Floor + 1 while keeping all Boons & Banked Loot! */
    public static void ascend(EntityPlayerMP p, Gates.Run r) {
        if (p == null || r == null || !r.tower || r.state != Gates.CLEARED) {
            return;
        }
        WorldServer gw = Gates.gateWorld();
        if (gw == null) return;
        Gates.killMobs(gw, r);
        r.towerFloor++;
        int floor = r.towerFloor;
        long seed = gw.rand.nextLong();
        int rank = Math.min(5, (floor - 1) / 3);
        int theme = (r.gate.theme + 1 + gw.rand.nextInt(GateBuilder.THEME.length - 1)) % GateBuilder.THEME.length;
        r.gate.rank = rank;
        r.gate.theme = theme;
        r.gate.seed = seed;
        r.layout = GateLayout.forTower(seed, floor);
        r.mutators = rollTowerMutators(seed, floor);
        r.rooms = new Gates.RoomRun[r.layout.rooms.size()];
        for (int i = 0; i < r.rooms.length; ++i) {
            r.rooms[i] = new Gates.RoomRun();
        }
        r.cleared = 0;
        r.ascendPad = null;
        r.extractPad = null;
        r.towerShrinePos = null;
        r.state = Gates.BUILDING;
        r.started = Gates.now();
        r.waiting.clear();
        for (EntityPlayerMP pl : r.inside()) {
            r.waiting.add(pl.getUniqueID());
            pl.sendStatusMessage(new TextComponentString("\u00a75\u2726 Ascending to \u00a76Floor " + floor + " \u00a77(" + GateBuilder.THEME[theme] + ")..."), true);
        }
        queueFloorBuild(Gates.data(), r, r.slot, seed, theme);
        Fx.sound(p, "minecraft:block.portal.travel", 0.7f, 1.25f);
    }

    /** Safe Intermission Extraction: delivers 100% of banked Coins, Shards, Cores + bonus Gate Loot rolls! */
    public static void extract(EntityPlayerMP p, Gates.Run r) {
        if (p == null || r == null || !r.tower) return;
        int c = r.bankedCoins;
        int s = r.bankedShards;
        int m = r.bankedCores;
        int e = r.bankedEssence;
        int rolls = Math.min(8, Math.max(1, r.bankedFloors));
        r.bankedCoins = 0;
        r.bankedShards = 0;
        r.bankedCores = 0;
        r.bankedEssence = 0;

        if (c > 0) Coins.add(p, c);
        if (s > 0) giveItem(p, new ItemStack(ModItems.RELIC_SHARD, s));
        if (m > 0) giveItem(p, new ItemStack(ModItems.MYTHIC_CORE, m));
        if (e > 0) giveItem(p, new ItemStack(ModItems.CALAMITY_ESSENCE, e));
        if (r.towerFloor >= 10 && p.getRNG().nextFloat() < 0.50f) {
            ItemStack mbp = MythicItems.randomMythicBlueprint(p.getRNG());
            if (!mbp.isEmpty()) giveItem(p, mbp);
        }
        int rank = Math.min(5, Math.max(0, r.gate.rank));
        for (int i = 0; i < rolls; ++i) {
            for (ItemStack st : Loot.roll("gate_" + GateBlocks.RANK[rank].toLowerCase(), p.getRNG())) {
                giveItem(p, st);
            }
        }
        Fx.sound(p, "minecraft:ui.toast.challenge_complete", 0.9f, 1.0f);
        p.sendMessage(new TextComponentString("\u00a7a\u2726 Extracted from Abyssal Tower (Floor " + r.towerFloor
                + ")! \u00a7eReceived 100% Banked Loot: " + c + " Soul Coins, " + s + " Relic Shards"
                + (m > 0 ? ", " + m + " Mythic Core" + (m > 1 ? "s" : "") : "")
                + (e > 0 ? ", \u00a7d" + e + " Calamity Essence" + (e > 1 ? "s" : "") + "\u00a7e" : "")
                + " + " + rolls + " Vault Rolls!"));
        Gates.end(r, false);
    }

    /** Called by Gates.onDeath when a player falls in an Abyssal Tower run: gear stays 100% safe & 50% banked loot pays out! */
    public static void onTowerDeath(EntityPlayerMP p, Gates.Run r) {
        if (p == null || r == null || !r.tower) return;
        int c50 = r.bankedCoins / 2;
        int s50 = r.bankedShards / 2;
        int m50 = r.bankedCores / 2;
        int e50 = r.bankedEssence / 2;
        r.bankedCoins = 0;
        r.bankedShards = 0;
        r.bankedCores = 0;
        r.bankedEssence = 0;

        if (c50 > 0) Coins.add(p, c50);
        List<ItemStack> extra = Gates.KEEP_EXTRA.computeIfAbsent(p.getUniqueID(), k -> new ArrayList<ItemStack>());
        if (s50 > 0) extra.add(new ItemStack(ModItems.RELIC_SHARD, s50));
        if (m50 > 0) extra.add(new ItemStack(ModItems.MYTHIC_CORE, m50));
        if (e50 > 0) extra.add(new ItemStack(ModItems.CALAMITY_ESSENCE, e50));

        p.sendMessage(new TextComponentString("\u00a7c\u2620 You fell on Abyssal Tower Floor " + r.towerFloor
                + "! \u00a77Your gear is 100% safe & you salvaged \u00a7e50% \u00a77of banked loot: "
                + c50 + " Coins, " + s50 + " Shards"
                + (m50 > 0 ? ", " + m50 + " Cores" : "")
                + (e50 > 0 ? ", " + e50 + " Essences" : "") + "."));
        Gates.end(r, false);
    }

    /** Handles clicking the Tower Intermission Sanctuary Fountain to heal up or re-open pending Boon pick. */
    public static boolean onIntermissionShrine(WorldServer w, EntityPlayerMP p, Gates.Run r, BlockPos pos) {
        if (r == null || !r.tower || r.state != Gates.CLEARED || r.towerShrinePos == null) return false;
        if (!r.towerShrinePos.equals(pos)) return false;
        p.setHealth(p.getMaxHealth());
        Power.setMana(p, Power.maxMana(p));
        Power.setFocus(p, Power.maxFocus(p));
        Power.sync(p, true);
        Fx.send(w, 18, Fx.HOLY, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0.0, 0.0, 0.0, 1.5, 0.0, 12, -1);
        Fx.sound(p, "minecraft:block.beacon.activate", 0.7f, 1.3f);
        p.sendStatusMessage(new TextComponentString("\u00a7a\u2726 Sanctuary Fountain restored full Health, Mana & Stamina!"), true);
        return true;
    }

    /** Handles stepping on the North Gold Ascend Pad or South Emerald Extract Pad in Tower Intermission. */
    public static boolean onPad(EntityPlayerMP p, Gates.Run r) {
        if (r == null || !r.tower || r.state != Gates.CLEARED) return false;
        BlockPos feet = p.getPosition();
        if (r.ascendPad != null && feet.distanceSq(r.ascendPad) <= 4.0) {
            if (!p.isSneaking()) {
                p.sendStatusMessage(new TextComponentString("\u00a76Sneak on Gold Pad \u00a77(or \u00a7e/uagate ascend\u00a77) to climb to Floor " + (r.towerFloor + 1) + "!"), true);
                return true;
            }
            ascend(p, r);
            return true;
        }
        if (r.extractPad != null && feet.distanceSq(r.extractPad) <= 4.0) {
            if (!p.isSneaking()) {
                p.sendStatusMessage(new TextComponentString("\u00a7aSneak on Emerald Pad \u00a77(or \u00a7a/uagate leave\u00a77) to Extract with 100% Banked Loot!"), true);
                return true;
            }
            extract(p, r);
            return true;
        }
        return false;
    }

    private static void giveItem(EntityPlayer p, ItemStack st) {
        if (st == null || st.isEmpty()) return;
        if (!p.inventory.addItemStackToInventory(st)) {
            p.dropItem(st, false);
        }
    }

    public static final class AbyssalKeyItem extends Item {
        @Override
        public boolean hasEffect(ItemStack stack) {
            return true;
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack s = p.getHeldItem(hand);
            if (!w.isRemote && p instanceof EntityPlayerMP) {
                EntityPlayerMP mp = (EntityPlayerMP) p;
                if (p.isSneaking()) {
                    AbyssTower.cycleCheckpoint(mp, s);
                } else {
                    int startFloor = AbyssTower.selectedCheckpoint(mp);
                    AbyssTower.stampKey(s, startFloor, AbyssTower.maxCheckpoint(mp));
                    String err = AbyssTower.enter(mp, startFloor, true, s);
                    if (err != null) {
                        mp.sendStatusMessage(new TextComponentString("\u00a7c" + err), true);
                    }
                }
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, @Nullable World w, List<String> tip, ITooltipFlag flag) {
            int sel = s.hasTagCompound() && s.getTagCompound().hasKey("ua_tw_sel") ? Math.max(1, s.getTagCompound().getInteger("ua_tw_sel")) : 1;
            int max = s.hasTagCompound() && s.getTagCompound().hasKey("ua_tw_max") ? Math.max(1, s.getTagCompound().getInteger("ua_tw_max")) : 1;
            int boons = Math.min(3, (sel - 1) / 5);
            tip.add("\u00a75Endless Abyssal Tower Key");
            tip.add("\u00a76Selected Checkpoint: \u00a7eFloor " + sel + " \u00a78(Unlocked: F" + max + ")"
                    + (boons > 0 ? " \u00a7b[+" + boons + " Starter Boons]" : ""));
            tip.add("\u00a7eRight-Click: \u00a77Enter Endless Tower at selected Checkpoint");
            tip.add("\u00a7eShift + Right-Click: \u00a77Cycle permanent 5-Floor Checkpoints (1, 6, 11...)");
            tip.add("\u00a78Boss Cathedral every 5th floor \u00b7 Extract for 100% / Die safely with 50% loot.");
        }
    }
}
