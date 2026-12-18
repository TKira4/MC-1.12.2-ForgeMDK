package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.network.play.server.SPacketSetSlot;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.oredict.ShapedOreRecipe;

/**
 * Smithing: weapons, guns and armor made by hand, in the world (see SmithStation). Heat the metal, strike it six times, quench
 * it; how well each step was timed sets the odds of every quality up to Legendary. It costs exactly what the crafting recipe
 * costs. The same things from a crafting grid are rough work: Uncommon at best.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class Smithing {
    static final int STRIKES = 6, REACH = 8;

    /** What a score is called, the least it takes, and its odds of Common .. Legendary in percent. */
    static final String[] GRADE = {"Crude", "Fair", "Good", "Fine", "Masterful"};
    static final float[] GRADE_AT = {0.0f, 0.4f, 0.65f, 0.82f, 0.94f};
    static final int[][] ODDS = {{60, 40, 0, 0, 0}, {20, 55, 25, 0, 0}, {0, 45, 45, 10, 0}, {0, 15, 55, 27, 3}, {0, 0, 52, 40, 8}};

    /** Quenching: the two stats the first affix line is drawn from (weapons), and what armor gets instead. */
    static final String[] QUENCH = {"Air", "Water", "Oil", "Brine", "Lapis"};
    static final int[][] QUENCH_STAT = {{}, {2, 4}, {0, 6}, {8, 9}, {5, 7}};
    static final String[] QUENCH_NEED = {"", "1 bucket or bottle of water", "4 seeds", "2 salt", "3 lapis lazuli"};
    static final int[] QUENCH_COUNT = {0, 1, 4, 2, 3};
    static final String[] QUENCH_ARMOR = {"", "Fire Protection", "Unbreaking", "Projectile Protection", "Blast Protection"};

    /** Forged at one tier only, after the 40 weapon types. */
    private static final String[] OTHER = {
            "minecraft:iron_helmet", "minecraft:iron_chestplate", "minecraft:iron_leggings", "minecraft:iron_boots",
            "minecraft:golden_helmet", "minecraft:golden_chestplate", "minecraft:golden_leggings", "minecraft:golden_boots",
            "minecraft:diamond_helmet", "minecraft:diamond_chestplate", "minecraft:diamond_leggings", "minecraft:diamond_boots",
            "minecraft:iron_sword", "minecraft:golden_sword", "minecraft:diamond_sword",
            "undyingarcana:gun_pistol", "undyingarcana:gun_shotgun", "undyingarcana:gun_rifle", "undyingarcana:gun_cannon"};

    private static final Set<UUID> RESYNC = new HashSet<UUID>();
    private static Set<Item> forgeable;

    private Smithing() {
    }

    // ================================================================ what can be forged

    static int weapons() {
        return Armory.TYPE.length;
    }

    static int products() {
        return Armory.TYPE.length + OTHER.length;
    }

    static boolean tiered(int product) {
        return product < Armory.TYPE.length;
    }

    /** The item of a product, or null. */
    static Item item(int product, int tier) {
        if (product < 0 || product >= products() || tier < 0 || tier >= Armory.TIER.length || tier > 0 && !tiered(product)) {
            return null;
        }
        return tiered(product) ? Armory.ITEMS[product][tier] : Item.getByNameOrId(OTHER[product - Armory.TYPE.length]);
    }

    static boolean canForge(Item it) {
        if (forgeable == null) {
            Set<Item> s = new HashSet<Item>();
            for (int i = 0; i < products(); ++i) {
                for (int t = 0; t < (tiered(i) ? Armory.TIER.length : 1); ++t) {
                    if (!needs(item(i, t)).isEmpty()) {
                        s.add(item(i, t));
                    }
                }
            }
            forgeable = s;
        }
        return forgeable.contains(it);
    }

    static final class Need {
        final Ingredient in;
        final ItemStack show;
        int count = 1;

        Need(Ingredient in) {
            this.in = in;
            this.show = first(in);
        }
    }

    /** "Any kind of this item" is not an item that can be shown: take its plain kind. */
    private static ItemStack first(Ingredient in) {
        ItemStack s = in.getMatchingStacks()[0].copy();
        if (s.getMetadata() == 32767) {
            s.setItemDamage(0);
        }
        return s;
    }

    /** The materials of an item: its crafting recipe, with the lower-tier weapon in it replaced by that weapon's own materials. */
    static List<Need> needs(Item it) {
        List<Need> out = new ArrayList<Need>();
        return it != null && collect(it, out, 0) ? out : new ArrayList<Need>();
    }

    private static boolean collect(Item it, List<Need> out, int depth) {
        IRecipe r = it.getRegistryName() == null || depth > 4 ? null : CraftingManager.getRecipe(it.getRegistryName());
        if (r == null || r.getRecipeOutput().getItem() != it) {
            return false;
        }
        for (Ingredient in : r.getIngredients()) {
            if (in == Ingredient.EMPTY) {
                continue;
            }
            if (in.getMatchingStacks().length == 0) {
                return false;
            }
            Item part = first(in).getItem();
            if (part.getRegistryName() != null && Armory.parse(part.getRegistryName().toString()) != null) {
                if (!collect(part, out, depth + 1)) {
                    return false;
                }
                continue;
            }
            Need same = null;
            for (Need n : out) {
                if (ItemStack.areItemsEqual(n.show, first(in)) && n.in.getMatchingStacks().length == in.getMatchingStacks().length) {
                    same = n;
                }
            }
            if (same == null) {
                out.add(new Need(in));
            } else {
                ++same.count;
            }
        }
        return !out.isEmpty();
    }

    static boolean quenches(int kind, ItemStack s) {
        if (s.isEmpty()) {
            return false;
        }
        Item it = s.getItem();
        switch (kind) {
            case 1:
                return it == Items.WATER_BUCKET || it == SurvivalItems.DRINKS[0] || SurvivalItems.isWaterBottle(s);
            case 2:
                return it == Items.WHEAT_SEEDS || it == Items.BEETROOT_SEEDS || it == Items.MELON_SEEDS || it == Items.PUMPKIN_SEEDS;
            case 3:
                return it == Food.SALT_ITEM;
            case 4:
                return it == Items.DYE && s.getMetadata() == 4;
            default:
                return false;
        }
    }

    /** How many to take from each slot of the main inventory for this work, or null when something is missing. */
    static int[] plan(EntityPlayer p, List<Need> needs, int quench) {
        List<ItemStack> inv = p.inventory.mainInventory;
        int[] take = new int[inv.size()];
        for (int n = 0; n <= needs.size(); ++n) {
            int left = n < needs.size() ? needs.get(n).count : QUENCH_COUNT[quench];
            for (int i = 0; i < take.length && left > 0; ++i) {
                ItemStack s = inv.get(i);
                if (s.isEmpty() || !(n < needs.size() ? needs.get(n).in.apply(s) : quenches(quench, s))) {
                    continue;
                }
                int k = Math.min(left, s.getCount() - take[i]);
                take[i] += k;
                left -= k;
            }
            if (left > 0) {
                return null;
            }
        }
        return take;
    }

    // ================================================================ timing

    /** Where each step wants to be stopped, on a 0..1 scale; the same seed gives the same work on both sides. */
    static final class Work {
        final float heat, quench, half;
        final float[] strike = new float[STRIKES];

        Work(long seed, int tier) {
            Random r = new Random(seed);
            this.half = 0.1f - 0.012f * tier;
            this.heat = 0.66f + r.nextFloat() * 0.16f;
            for (int i = 0; i < STRIKES; ++i) {
                this.strike[i] = 0.18f + r.nextFloat() * 0.64f;
            }
            this.quench = 0.55f + r.nextFloat() * 0.27f;
        }
    }

    /** 1 in the inner half of the zone, 0.6 at its edge, 0 from three zones away. NaN (never done) is 0. */
    static float accuracy(float at, float target, float half) {
        float d = Math.abs(at - target) / half;
        return !(d < 3.0f) ? 0.0f : d <= 0.5f ? 1.0f : d <= 1.0f ? 1.0f - 0.8f * (d - 0.5f) : 0.3f * (3.0f - d);
    }

    /** From how well each step went: the fire is a quarter, the six blows 60%, the quench the rest. Blows in thousandths. */
    static float score(float fire, int[] blows, float quench) {
        float s = 0.25f * fire + 0.15f * quench;
        for (int i = 0; i < Math.min(STRIKES, blows.length); ++i) {
            s += 0.0006f / STRIKES * blows[i];
        }
        return s;
    }

    static int grade(float score) {
        int g = 0;
        for (int i = 1; i < GRADE_AT.length; ++i) {
            g = score >= GRADE_AT[i] - 1.0e-4f ? i : g;
        }
        return g;
    }

    /** Luck nudges the roll towards the better qualities the work can reach, never past them. */
    static int quality(float score, Random r, int luck) {
        int[] odds = ODDS[grade(score)];
        float v = r.nextFloat() * 100.0f - 0.1f * Math.max(0, Math.min(50, luck)), sum = 0.0f;
        for (int q = Gear.LEGENDARY; q > 0; --q) {
            sum += odds[q];
            if (odds[q] > 0 && v < sum) {
                return q;
            }
        }
        return 0;
    }

    // ================================================================ the work

    private static void say(EntityPlayer p, String s) {
        p.sendMessage(new TextComponentString(s));
    }

    static void give(EntityPlayer p, ItemStack s) {
        if (!s.isEmpty() && !p.inventory.addItemStackToInventory(s)) {
            p.dropItem(s, false);
        }
    }

    /** Takes the materials and lays the blank on the coals. From here on it can always be finished, so nothing is ever lost. */
    static boolean start(EntityPlayerMP p, BlockPos pos, int product, int tier) {
        List<Need> needs = needs(item(product, tier));
        if (!Stats.on(p.world) || p.isDead || p.isSpectator() || needs.isEmpty() || p.getDistanceSqToCenter(pos) > REACH * REACH || !p.world.isBlockLoaded(pos)) {
            return false;
        }
        TileEntity t = p.world.getTileEntity(pos);
        if (!(t instanceof SmithStation.Tile) || ((SmithStation.Tile) t).kind() != SmithStation.FORGE) {
            return false;
        }
        if (!((SmithStation.Tile) t).piece.isEmpty()) {
            say(p, "\u00a7cThere is already something in the fire.");
            return false;
        }
        if (!p.capabilities.isCreativeMode) {
            int[] take = plan(p, needs, 0);
            if (take == null) {
                say(p, "\u00a7cYou are missing materials for that.");
                return false;
            }
            for (int i = 0; i < take.length; ++i) {
                p.inventory.mainInventory.get(i).shrink(take[i]);
            }
            p.inventoryContainer.detectAndSendChanges();
        }
        ((SmithStation.Tile) t).lay(SmithStation.piece(product, tier, p.getRNG().nextLong()));
        return true;
    }

    /** Out of the barrel: the finished item, in the player's hand. */
    static ItemStack finish(EntityPlayerMP p, ItemStack piece, float dip, int quench) {
        float score = score(SmithStation.data(piece).getFloat("a"), SmithStation.blows(piece), dip);
        ItemStack out = make(SmithStation.product(piece), score, quench, dip, p.getRNG(), Stats.stats(p)[6]);
        Gear.tag(out).setString("by", p.getName());
        int q = Gear.quality(out);
        StringBuilder sb = new StringBuilder();
        int[] ax = Gear.affixes(out);
        for (int i = 0; i + 1 < ax.length; i += 2) {
            sb.append(i == 0 ? " \u00a79" : ", ").append("+").append(ax[i + 1]).append(" ").append(Gear.STAT[ax[i]]);
        }
        say(p, "\u00a7e" + GRADE[grade(score)] + " work \u00a77(" + Math.round(score * 100.0f) + "%): " + Gear.QUALITY_COLOR[q] + Gear.QUALITY[q] + " " + out.getDisplayName() + sb);
        if (p.getHeldItemMainhand().isEmpty()) {
            p.setHeldItem(EnumHand.MAIN_HAND, out);
        } else {
            give(p, out);
        }
        InventoryCrafting none = new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(EntityPlayer who) {
                return true;
            }
        }, 3, 3);
        Quests.onCraft(new PlayerEvent.ItemCraftedEvent(p, out.copy(), none)); // "craft this weapon" quests count it
        return out;
    }

    static ItemStack make(Item it, float score, int quench, float dip, Random r, int luck) {
        ItemStack out = new ItemStack(it);
        Gear.setQuality(out, quality(score, r, luck));
        Gear.rollAffixes(out, r);
        Gear.tag(out).setInteger("fs", Math.round(score * 100.0f));
        if (quench > 0 && Gear.isArmor(out)) {
            out.addEnchantment(quench == 1 ? Enchantments.FIRE_PROTECTION : quench == 2 ? Enchantments.UNBREAKING
                    : quench == 3 ? Enchantments.PROJECTILE_PROTECTION : Enchantments.BLAST_PROTECTION, dip >= 0.9f ? 2 : 1);
        } else if (quench > 0) {
            Gear.temper(out, QUENCH_STAT[quench][r.nextInt(2)], dip);
        }
        return out;
    }

    // ================================================================ crafting grid: rough work

    /** Gear the forge can make comes out of a crafting grid Uncommon at best. Drops, chests and shops are untouched. */
    static void rough(ItemStack s, Random r, int luck) {
        if (s.isEmpty() || Gear.rolled(s) || !canForge(s.getItem())) {
            return;
        }
        Gear.roll(s, r, luck);
        int[] arm = Armory.parse(String.valueOf(s.getItem().getRegistryName()));
        int cap = Math.max(1, arm == null ? 0 : Armory.QUALITY_FLOOR[arm[1]]);
        if (Gear.quality(s) > cap) {
            Gear.setQuality(s, cap);
            Gear.rollAffixes(s, r);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCraft(PlayerEvent.ItemCraftedEvent e) {
        if (!(e.player instanceof EntityPlayerMP) || e.player.world.isRemote || !Stats.on(e.player.world) || !canForge(e.crafting.getItem())) {
            return;
        }
        int luck = Stats.stats(e.player)[6];
        rough(e.crafting, e.player.getRNG(), luck);
        for (ItemStack s : e.player.inventory.mainInventory) { // a shift-click reports a copy: the real one is already here
            if (s.getItem() == e.crafting.getItem()) {
                rough(s, e.player.getRNG(), luck);
            }
        }
        RESYNC.add(e.player.getUniqueID());
    }

    /** The click that crafted it does not send the item's new data by itself. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof EntityPlayerMP && !RESYNC.isEmpty() && RESYNC.remove(e.player.getUniqueID())) {
            EntityPlayerMP p = (EntityPlayerMP) e.player;
            if (p.connection != null) {
                p.sendContainerToPlayer(p.openContainer);
                p.connection.sendPacket(new SPacketSetSlot(-1, -1, p.inventory.getItemStack()));
            }
        }
    }

    /** The hammer strikes the piece, it does not mine the anvil (both sides: each has its own say in digging). */
    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock e) {
        if (e.getItemStack().getItem() == SmithStation.HAMMER && e.getWorld().getBlockState(e.getPos()).getBlock() instanceof SmithStation.BlockStation) {
            e.setCanceled(true);
        }
    }

    private static void recipe(RegistryEvent.Register<IRecipe> event, ItemStack out, Object... in) {
        ShapedOreRecipe r = new ShapedOreRecipe(new ResourceLocation("undyingarcana", "smithing"), out, in);
        r.setRegistryName(out.getItem().getRegistryName());
        event.getRegistry().register(r);
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        recipe(event, new ItemStack(SmithStation.BLOCKS[0]), "C C", "CFC", "CCC", 'C', "cobblestone", 'F', Blocks.FURNACE);
        recipe(event, new ItemStack(SmithStation.BLOCKS[1]), "III", " I ", "WWW", 'I', "ingotIron", 'W', "logWood");
        recipe(event, new ItemStack(SmithStation.BLOCKS[2]), "P P", "PIP", "PPP", 'I', "ingotIron", 'P', "plankWood");
        recipe(event, new ItemStack(SmithStation.HAMMER), "NIN", "NSN", " S ", 'I', "ingotIron", 'N', "nuggetIron", 'S', "stickWood");
    }
}
