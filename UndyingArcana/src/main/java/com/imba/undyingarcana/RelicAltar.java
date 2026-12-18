/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.BossBestiary;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.DomainCatalog;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.Jewelry;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.ModSounds;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SpellDomains;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.UABlock;
import com.imba.undyingarcana.WeaponLevel;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

public class RelicAltar
extends Block {
    public static final int SHARDS_PER_RELIC = 8;
    public static final int[] COMBINE_COST = new int[]{0, 50, 120, 300, 700, 1500};
    /** Mythic Cores for the last step, Legendary to Mythic. */
    public static final int COMBINE_MYTHIC_CORES = 1;
    /** Weapon Breakthrough ritual costs (index 0 = Tier I->II Ascended, index 1 = Tier II->III Sovereign). */
    public static final int[] BT_CORES = new int[]{2, 4};
    public static final int[] BT_SHARDS = new int[]{6, 12};
    public static final int[] BT_COINS = new int[]{200, 500};
    public static final int[] BT_BOSS_KILLS = new int[]{0, 3};
    /** Mythic Relic Awakening costs (index 0 = Tier 0->I Awakened, index 1 = Tier I->II Transcendent). */
    public static final int MAX_RELIC_AWAKEN = 2;
    public static final int[] R_AWAKEN_CORES = new int[]{1, 2};
    public static final int[] R_AWAKEN_SHARDS = new int[]{5, 10};
    public static final int[] R_AWAKEN_COINS = new int[]{150, 350};
    public static final int[] R_AWAKEN_ESSENCE = new int[]{0, 1};
    public static final String[] R_AWAKEN_NAME = new String[]{"Dormant", "Awakened", "Transcendent"};
    public static final String[] R_AWAKEN_ROMAN = new String[]{"0", "I", "II"};

    public static int rerollCost(int quality) {
        return 60 + 40 * quality;
    }

    public static final int[] REFORGE_COST = new int[]{40, 80, 160, 300};

    /** Material tier of a weapon for reforging: Armory tier, gun tier, legends count as top tier. */
    public static int weaponTier(ItemStack s) {
        if (s.getItem() instanceof ItemGun) {
            return ((ItemGun)s.getItem()).legend.isEmpty() ? GunLogic.tier(s) : 3;
        }
        int[] arm = s.getItem().getRegistryName() == null ? null : Armory.parse(s.getItem().getRegistryName().toString());
        if (arm != null) {
            return Math.max(0, Math.min(3, arm[1]));
        }
        SkillCatalog.Info in = SkillCatalog.identify(s);
        return in != null && !in.legend.isEmpty() ? 3 : 0;
    }

    public static int reforgeCost(ItemStack s) {
        return Relics.isRelic(s) ? RelicAltar.rerollCost(Gear.quality(s)) : REFORGE_COST[RelicAltar.weaponTier(s)];
    }

    /** Chance in percent that a reforge raises Common / Uncommon / Rare by one; each miss on an item adds REFORGE_PITY to its next try. */
    static final int[] REFORGE_UP = new int[]{40, 25, 12};
    public static final int REFORGE_PITY = 5;

    public static int reforgeChance(ItemStack s) {
        int q = Gear.quality(s);
        return q >= REFORGE_UP.length ? 0 : Math.min(100, REFORGE_UP[q] + REFORGE_PITY * Gear.tag(s).getInteger("rf"));
    }

    /** Rolled weapons and relics. A relic has no affix lines, so reforging only tries to raise its quality. */
    public static boolean reforgeable(ItemStack s) {
        return Gear.rolled(s) && (Gear.affixable(s) || Relics.isRelic(s));
    }

    /** Rerolls a weapon's affixes, and may raise a weapon or relic by one quality, up to Exotic. Level and talents stay. */
    public static void reforge(EntityPlayerMP p, int slot) {
        if (!Stats.on(p.world) || !UABlock.near(p, ModItems.RELIC_ALTAR, 8)) {
            return;
        }
        ItemStack s = RelicAltar.at(p, slot);
        if (!RelicAltar.reforgeable(s)) {
            return;
        }
        boolean relic = Relics.isRelic(s);
        int chance = RelicAltar.reforgeChance(s);
        if (relic && chance == 0) {
            p.sendMessage(new TextComponentString("\u00a7cReforging raises relics up to Exotic. Combine three of them to go further."));
            return;
        }
        boolean free = p.capabilities.isCreativeMode;
        int cost = RelicAltar.reforgeCost(s);
        int shard = -1;
        for (int i = 0; i < p.inventory.getSizeInventory() && !free; ++i) {
            if (p.inventory.getStackInSlot(i).getItem() != ModItems.RELIC_SHARD) continue;
            shard = i;
            break;
        }
        if (!free && shard < 0) {
            p.sendMessage(new TextComponentString("\u00a7cReforging needs 1 Relic Shard."));
            return;
        }
        if (!free && !Coins.spend(p, cost)) {
            p.sendMessage(new TextComponentString("\u00a7cReforging costs " + cost + " Soul Coins."));
            return;
        }
        if (!free) {
            p.inventory.decrStackSize(shard, 1);
        }
        int q = Gear.quality(s);
        boolean up = p.getRNG().nextInt(100) < chance;
        if (up) {
            Gear.setQuality(s, q + 1);
        } else if (chance > 0) {
            Gear.tag(s).setInteger("rf", Gear.tag(s).getInteger("rf") + 1);
        }
        Gear.rollAffixes(s, p.getRNG());
        Fx.at(p.world, Fx.v(6, 1), 8, p.posX, p.posY + 1.0, p.posZ, 1.0);
        Fx.sound(p, "minecraft:block.anvil.use", 0.8f, up ? 1.5f : 1.0f);
        StringBuilder sb = new StringBuilder();
        int[] ax = Gear.affixes(s);
        for (int i = 0; i + 1 < ax.length; i += 2) {
            sb.append(i == 0 ? "" : ", ").append("+").append(ax[i + 1]).append(" ").append(Gear.STAT[ax[i]]);
        }
        p.sendMessage(new TextComponentString("\u00a7dReforged " + s.getDisplayName() + "\u00a7d" + (up ? " and raised it to " + Gear.QUALITY[q + 1] + "!" : ".") + (sb.length() > 0 ? " \u00a79" + sb : "")
                + (up || chance == 0 ? "" : " \u00a77(" + chance + "% missed, next try " + RelicAltar.reforgeChance(s) + "%)")));
    }

    public boolean onBlockActivated(World w, BlockPos pos, IBlockState state, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        if (hand != EnumHand.MAIN_HAND || !Stats.on(w)) {
            return false;
        }
        ItemStack held = p.getHeldItem(hand);
        if (p.isSneaking() && held.getItem() == ModItems.RELIC_SHARD) {
            if (!w.isRemote) {
                if (held.getCount() < 8 && !p.capabilities.isCreativeMode) {
                    p.sendStatusMessage(new TextComponentString("\u00a778 Relic Shards forge a relic (you hold " + held.getCount() + ")."), true);
                    return true;
                }
                if (!p.capabilities.isCreativeMode) {
                    held.shrink(8);
                }
                ItemStack r = Relics.random(p.getRNG());
                Gear.roll(r, p.getRNG(), Stats.stats(p)[6]);
                if (!p.inventory.addItemStackToInventory(r)) {
                    p.dropItem(r, false);
                }
                Fx.at(w, Fx.v(6, 3), 8, (double)pos.getX() + 0.5, pos.getY() + 1, (double)pos.getZ() + 0.5, 1.0);
                Fx.sound(p, "minecraft:block.enchantment_table.use", 1.0f, 0.8f);
                p.sendStatusMessage(new TextComponentString("\u00a7dThe altar forges " + r.getDisplayName() + "\u00a7d!"), true);
            }
            return true;
        }
        if (!w.isRemote) {
            SkillNet.NET.sendTo(new SkillNet.MsgOpen(4, ""), (EntityPlayerMP)p);
        }
        return true;
    }

    public static void forgeFromShards(EntityPlayerMP p) {
        if (!Stats.on(p.world) || !UABlock.near(p, ModItems.RELIC_ALTAR, 8)) {
            return;
        }
        if (!p.capabilities.isCreativeMode) {
            int have = 0;
            for (int i = 0; i < p.inventory.mainInventory.size(); ++i) {
                ItemStack s = p.inventory.getStackInSlot(i);
                if (s.getItem() == ModItems.RELIC_SHARD) {
                    have += s.getCount();
                }
            }
            if (have < 8) {
                p.sendMessage(new TextComponentString("\u00a7cYou need 8 Relic Shards to forge a relic."));
                return;
            }
            int need = 8;
            for (int i = 0; i < p.inventory.mainInventory.size() && need > 0; ++i) {
                ItemStack s = p.inventory.getStackInSlot(i);
                if (s.getItem() == ModItems.RELIC_SHARD) {
                    int take = Math.min(need, s.getCount());
                    s.shrink(take);
                    need -= take;
                }
            }
        }
        ItemStack r = Relics.random(p.getRNG());
        Gear.roll(r, p.getRNG(), Stats.stats(p)[6]);
        if (!p.inventory.addItemStackToInventory(r)) {
            p.dropItem(r, false);
        }
        Fx.at(p.world, Fx.v(6, 3), 8, p.posX, p.posY + 1.0, p.posZ, 1.0);
        Fx.sound(p, "minecraft:block.enchantment_table.use", 1.0f, 0.8f);
        p.sendMessage(new TextComponentString("\u00a7dThe altar forges " + r.getDisplayName() + "\u00a7d!"));
        Quests.recordAction(p, "forge_relic", 1);
    }

    public RelicAltar() {
        super(Material.ROCK);
        this.setHardness(5.0f);
        this.setResistance(1200.0f);
        this.setLightLevel(0.6f);
        this.setHarvestLevel("pickaxe", 2);
    }

    private static ItemStack at(EntityPlayer p, int slot) {
        return slot < 0 || slot >= p.inventory.mainInventory.size() ? ItemStack.EMPTY : p.inventory.getStackInSlot(slot);
    }

    /** Relics, or rolled weapons, can be combined three of a kind into the next quality. */
    public static boolean combinable(ItemStack s) {
        return Gear.rolled(s) && (Relics.isRelic(s) || Gear.affixable(s));
    }

    /** Relics combine with relics, weapons with weapons. */
    public static boolean sameKind(ItemStack a, ItemStack b) {
        return Relics.isRelic(a) == Relics.isRelic(b);
    }

    public static void combine(EntityPlayerMP p, int keep, int a, int b) {
        if (!Stats.on(p.world) || !UABlock.near(p, ModItems.RELIC_ALTAR, 8)) {
            return;
        }
        ItemStack k = RelicAltar.at(p, keep);
        ItemStack x = RelicAltar.at(p, a);
        ItemStack y = RelicAltar.at(p, b);
        if (!(keep != a && keep != b && a != b && RelicAltar.combinable(k) && RelicAltar.combinable(x) && RelicAltar.combinable(y))) {
            return;
        }
        boolean weapon = !Relics.isRelic(k);
        if (!RelicAltar.sameKind(k, x) || !RelicAltar.sameKind(k, y)) {
            p.sendMessage(new TextComponentString("\u00a7cCombine three relics or three weapons, not both."));
            return;
        }
        int q = Gear.quality(k);
        if (q >= Gear.MYTHIC || Gear.quality(x) != q || Gear.quality(y) != q) {
            p.sendMessage(new TextComponentString("\u00a7cThe three " + (weapon ? "weapons" : "relics") + " must have the same quality, below Mythic."));
            return;
        }
        int cost = COMBINE_COST[q + 1];
        boolean core = q == Gear.LEGENDARY && !p.capabilities.isCreativeMode;
        if (core && RelicAltar.countItem(p, ModItems.MYTHIC_CORE) < COMBINE_MYTHIC_CORES) {
            p.sendMessage(new TextComponentString("\u00a7cRaising a Legendary to Mythic needs " + COMBINE_MYTHIC_CORES + " Mythic Core."));
            return;
        }
        if (!p.capabilities.isCreativeMode && !Coins.spend(p, cost)) {
            p.sendMessage(new TextComponentString("\u00a7cCombining costs " + cost + " Soul Coins."));
            return;
        }
        if (core) {
            RelicAltar.consumeItem(p, ModItems.MYTHIC_CORE, COMBINE_MYTHIC_CORES);
        }
        for (ItemStack used : new ItemStack[]{x, y}) {
            NBTTagList js = Gear.jewels(used);
            for (int i = 0; i < js.tagCount(); ++i) {
                ItemStack jw = Jewelry.jewel(js.getCompoundTagAt(i));
                if (p.inventory.addItemStackToInventory(jw)) continue;
                p.dropItem(jw, false);
            }
            used.shrink(1);
        }
        Gear.setQuality(k, q + 1);
        if (weapon) {
            Gear.topUpAffixes(k, p.getRNG());
        }
        Fx.at(p.world, Fx.v(6, 1), 8, p.posX, p.posY + 1.0, p.posZ, 1.0);
        Fx.sound(p, "minecraft:block.anvil.use", 0.8f, 1.2f);
        p.sendMessage(new TextComponentString("\u00a7dThe forge raises " + k.getDisplayName() + "\u00a7d to " + Gear.QUALITY[q + 1] + "!"));
    }

    public static void reroll(EntityPlayerMP p, int slot) {
        if (!Stats.on(p.world) || !UABlock.near(p, ModItems.RELIC_ALTAR, 8)) {
            return;
        }
        ItemStack s = RelicAltar.at(p, slot);
        int def = Relics.defOf(s);
        if (def < 0 || !Gear.rolled(s)) {
            return;
        }
        List<Integer> same = Relics.sameKind(def);
        if (same.isEmpty()) {
            p.sendMessage(new TextComponentString("\u00a7cThere is no other relic of this kind."));
            return;
        }
        int cost = RelicAltar.rerollCost(Gear.quality(s));
        if (!p.capabilities.isCreativeMode && !Coins.spend(p, cost)) {
            p.sendMessage(new TextComponentString("\u00a7cRerolling costs " + cost + " Soul Coins."));
            return;
        }
        ItemStack out = new ItemStack(Relics.ITEMS[same.get(p.getRNG().nextInt(same.size()))]);
        out.setTagCompound(s.getTagCompound() == null ? null : s.getTagCompound().copy());
        p.inventory.setInventorySlotContents(slot, out);
        Fx.sound(p, "minecraft:block.enchantment_table.use", 0.8f, 1.0f);
        p.sendMessage(new TextComponentString("\u00a7dThe forge reshapes it into " + out.getDisplayName() + "\u00a7d."));
    }

    public static int relicAwakenTier(ItemStack s) {
        if (s == null || s.isEmpty() || !Relics.isRelic(s) || !s.hasTagCompound()) {
            return 0;
        }
        return Math.max(0, Math.min(MAX_RELIC_AWAKEN, s.getTagCompound().getInteger("ua_relic_awaken")));
    }

    public static void setRelicAwakenTier(ItemStack s, int tier) {
        if (s == null || s.isEmpty() || !Relics.isRelic(s)) return;
        net.minecraft.nbt.NBTTagCompound tag = s.hasTagCompound() ? s.getTagCompound() : new net.minecraft.nbt.NBTTagCompound();
        tag.setInteger("ua_relic_awaken", Math.max(0, Math.min(MAX_RELIC_AWAKEN, tier)));
        s.setTagCompound(tag);
    }

    public static boolean breakthroughEligible(ItemStack s) {
        return (WeaponLevel.levelable(s) && WeaponLevel.level(s) >= WeaponLevel.MAX) || Relics.isRelic(s);
    }

    public static int linkedRealm(ItemStack s) {
        int a = WeaponLevel.arch(s);
        return a < 0 ? DomainCatalog.SHRINE : DomainCatalog.defaultRealm(1, -1, a);
    }

    public static int countItem(EntityPlayer p, Item item) {
        if (p == null || item == null) return 0;
        int n = 0;
        for (int i = 0; i < p.inventory.mainInventory.size(); ++i) {
            ItemStack st = p.inventory.getStackInSlot(i);
            if (!st.isEmpty() && st.getItem() == item) {
                n += st.getCount();
            }
        }
        return n;
    }

    private static void consumeItem(EntityPlayer p, Item item, int need) {
        for (int i = 0; i < p.inventory.mainInventory.size() && need > 0; ++i) {
            ItemStack st = p.inventory.getStackInSlot(i);
            if (!st.isEmpty() && st.getItem() == item) {
                int take = Math.min(need, st.getCount());
                st.shrink(take);
                need -= take;
            }
        }
    }

    private static BlockPos nearestAltar(EntityPlayer p) {
        BlockPos base = p.getPosition();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (int dx = -8; dx <= 8; ++dx) {
            for (int dy = -4; dy <= 4; ++dy) {
                for (int dz = -8; dz <= 8; ++dz) {
                    BlockPos pos = base.add(dx, dy, dz);
                    if (p.world.getBlockState(pos).getBlock() == ModItems.RELIC_ALTAR) {
                        double d = pos.distanceSq(p.posX, p.posY, p.posZ);
                        if (d < bestD) {
                            bestD = d;
                            best = pos;
                        }
                    }
                }
            }
        }
        return best;
    }

    /** Performs Weapon Breakthrough (Tier I->II/III) OR Mythic Relic Awakening (Tier I Awakened / Tier II Transcendent). */
    public static void breakthrough(EntityPlayerMP p, int slot) {
        if (!Stats.on(p.world) || !UABlock.near(p, ModItems.RELIC_ALTAR, 8)) {
            return;
        }
        ItemStack s = RelicAltar.at(p, slot);
        if (Relics.isRelic(s)) {
            awakenRelic(p, s);
            return;
        }
        if (!breakthroughEligible(s)) {
            p.sendMessage(new TextComponentString("\u00a7cOnly Lv 10 weapons or Relics can undergo Breakthrough / Awakening at the Relic Altar."));
            return;
        }
        int bt = WeaponLevel.breakthrough(s);
        if (bt >= WeaponLevel.MAX_BT) {
            p.sendMessage(new TextComponentString("\u00a76" + s.getDisplayName() + " \u00a7ehas already reached Sovereign Breakthrough (Tier III)."));
            return;
        }
        boolean free = p.capabilities.isCreativeMode;
        int cores = BT_CORES[bt];
        int shards = BT_SHARDS[bt];
        int coins = BT_COINS[bt];
        int killsReq = BT_BOSS_KILLS[bt];
        if (!free) {
            int kills = BossBestiary.totalKills(p);
            if (kills < killsReq) {
                p.sendMessage(new TextComponentString("\u00a7cSovereign Breakthrough requires " + killsReq + " total Boss kills in your Bestiary (you have " + kills + ")."));
                return;
            }
            if (countItem(p, ModItems.MYTHIC_CORE) < cores) {
                p.sendMessage(new TextComponentString("\u00a7cBreakthrough requires " + cores + " Mythic Cores."));
                return;
            }
            if (countItem(p, ModItems.RELIC_SHARD) < shards) {
                p.sendMessage(new TextComponentString("\u00a7cBreakthrough requires " + shards + " Relic Shards."));
                return;
            }
            if (Coins.balance(p) < coins) {
                p.sendMessage(new TextComponentString("\u00a7cBreakthrough requires " + coins + " Soul Coins."));
                return;
            }
            Coins.spend(p, coins);
            consumeItem(p, ModItems.MYTHIC_CORE, cores);
            consumeItem(p, ModItems.RELIC_SHARD, shards);
        }
        int nextBt = bt + 1;
        WeaponLevel.setBreakthrough(s, nextBt);
        int realm = linkedRealm(s);
        DomainCatalog.setRealmTier(p, realm, nextBt + 1);
        BlockPos altar = nearestAltar(p);
        double vx = altar != null ? altar.getX() + 0.5 : p.posX;
        double vy = altar != null ? altar.getY() + 1.0 : p.posY + 0.5;
        double vz = altar != null ? altar.getZ() + 0.5 : p.posZ;
        Fx.sendFar(p.world, Fx.v(Fx.PILLAR, 1), Fx.HOLY, vx, vy, vz, 0.0, 1.0, 0.0, 2.4, 1.6, 18, -1, 48.0);
        Fx.at(p.world, Fx.v(6, 3), Fx.HOLY, vx, vy + 0.8, vz, 1.4);
        Fx.sound(p, ModSounds.id("level_up"), 1.0f, nextBt == 1 ? 1.15f : 1.35f);
        String tierTitle = WeaponLevel.BT_NAME[nextBt] + " (Tier " + WeaponLevel.BT_ROMAN[nextBt] + ")";
        p.sendMessage(new TextComponentString("\u00a76\u2726 Breakthrough Complete! \u00a7f" + s.getDisplayName()
                + " \u00a7eascended to \u00a76" + tierTitle + " \u00a77(+" + (nextBt * 10) + "% permanent weapon dmg)"));
        p.sendMessage(new TextComponentString("\u00a7b\u00bb Linked Domain \u00a7f" + DomainCatalog.NAME[realm]
                + " \u00a7bupgraded to Tier " + WeaponLevel.BT_ROMAN[nextBt] + "!"));
        SpellDomains.sendDomain(p);
        Power.sync(p, true);
    }

    private static void awakenRelic(EntityPlayerMP p, ItemStack s) {
        int cur = relicAwakenTier(s);
        if (cur >= MAX_RELIC_AWAKEN) {
            p.sendMessage(new TextComponentString("\u00a76" + s.getDisplayName() + " \u00a7ehas already reached Transcendent Awakening (Tier II)."));
            return;
        }
        if (!Gear.rolled(s)) {
            Gear.roll(s, p.getRNG(), Stats.stats(p)[6]);
        }
        boolean free = p.capabilities.isCreativeMode;
        int cores = R_AWAKEN_CORES[cur];
        int shards = R_AWAKEN_SHARDS[cur];
        int coins = R_AWAKEN_COINS[cur];
        int ess = R_AWAKEN_ESSENCE[cur];
        if (!free) {
            if (countItem(p, ModItems.MYTHIC_CORE) < cores) {
                p.sendMessage(new TextComponentString("\u00a7cRelic Awakening requires " + cores + " Mythic Core(s)."));
                return;
            }
            if (countItem(p, ModItems.RELIC_SHARD) < shards) {
                p.sendMessage(new TextComponentString("\u00a7cRelic Awakening requires " + shards + " Relic Shards."));
                return;
            }
            if (ess > 0 && countItem(p, ModItems.CALAMITY_ESSENCE) < ess) {
                p.sendMessage(new TextComponentString("\u00a7cTranscendent Awakening requires " + ess + " Calamity Essence (from Astral Calamity or Abyssal Tower Floor 10+)."));
                return;
            }
            if (Coins.balance(p) < coins) {
                p.sendMessage(new TextComponentString("\u00a7cRelic Awakening requires " + coins + " Soul Coins."));
                return;
            }
            Coins.spend(p, coins);
            consumeItem(p, ModItems.MYTHIC_CORE, cores);
            consumeItem(p, ModItems.RELIC_SHARD, shards);
            if (ess > 0) {
                consumeItem(p, ModItems.CALAMITY_ESSENCE, ess);
            }
        }
        int next = cur + 1;
        setRelicAwakenTier(s, next);
        BlockPos altar = nearestAltar(p);
        double vx = altar != null ? altar.getX() + 0.5 : p.posX;
        double vy = altar != null ? altar.getY() + 1.0 : p.posY + 0.5;
        double vz = altar != null ? altar.getZ() + 0.5 : p.posZ;
        Fx.sendFar(p.world, Fx.v(Fx.PILLAR, 1), next >= 2 ? Fx.ARCANE : Fx.HOLY, vx, vy, vz, 0.0, 1.0, 0.0, 2.4, 1.8, 18, -1, 48.0);
        Fx.at(p.world, Fx.v(6, 3), next >= 2 ? Fx.HOLY : Fx.ARCANE, vx, vy + 0.8, vz, 1.5);
        Fx.sound(p, ModSounds.id("level_up"), 1.0f, next >= 2 ? 1.4f : 1.15f);
        String bonus = next >= 2
                ? "+55% Relic stats, +8 HP, +60 Mana, +7% All Dmg, +5% Crit"
                : "+25% Relic stats, +4 HP, +25 Mana, +3% All Dmg";
        p.sendMessage(new TextComponentString((next >= 2 ? "\u00a76\u2726 Transcendent Relic Awakening! " : "\u00a7b\u2726 Relic Awakened! ")
                + "\u00a7f" + s.getDisplayName() + " \u00a77(" + bonus + ")"));
        Quests.recordAction(p, "relic_awaken", 1);
        Gear.recompute(p);
        Power.sync(p, true);
    }
}

