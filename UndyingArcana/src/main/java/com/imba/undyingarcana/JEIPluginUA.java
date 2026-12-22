package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Optional JEI soft-dependency plugin for Undying Arcana.
 * Never imported by any core class — Forge/JEI discovers @JEIPlugin dynamically when JEI is installed.
 * Registers 7 custom categories:
 *   1. Cooking Pot, Frying Pan and Cutting Board
 *   2. Jeweler's Bench (Gem Cutting, Socketing & Fusion)
 *   3. Relic Altar (Relic Forging, Combining & Weapon Reforging)
 *   4. Soul Exchange (All Soul Coin shop offers)
 *   5. Boss Summoning & Drops (All 11 Summonable Bosses + Zombie Warlord)
 */
@JEIPlugin
public final class JEIPluginUA implements IModPlugin {
    public static final String CAT_POT = UndyingArcana.MODID + ".cooking_pot";
    public static final String CAT_PAN = UndyingArcana.MODID + ".frying_pan";
    public static final String CAT_BOARD = UndyingArcana.MODID + ".cutting_board";
    public static final String CAT_JEWELER = UndyingArcana.MODID + ".jeweler_bench";
    public static final String CAT_ALTAR = UndyingArcana.MODID + ".relic_altar";
    public static final String CAT_SHOP = UndyingArcana.MODID + ".soul_exchange";
    public static final String CAT_BOSSES = UndyingArcana.MODID + ".bosses";

    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        IGuiHelper gui = reg.getJeiHelpers().getGuiHelper();
        reg.addRecipeCategories(
                new InfoCategory(gui, CAT_POT, "Cooking Pot", new ItemStack(FoodBlocks.POT), 160, 62),
                new InfoCategory(gui, CAT_PAN, "Frying Pan", new ItemStack(Kitchen.PAN), 160, 62),
                new InfoCategory(gui, CAT_BOARD, "Cutting Board", new ItemStack(Kitchen.BOARD), 160, 62),
                new InfoCategory(gui, CAT_JEWELER, "Jeweler's Bench", new ItemStack(ModItems.JEWELER), 160, 62),
                new InfoCategory(gui, CAT_ALTAR, "Relic Altar", new ItemStack(ModItems.RELIC_ALTAR), 160, 62),
                new InfoCategory(gui, CAT_SHOP, "Soul Exchange", new ItemStack(ModItems.EXCHANGE), 160, 52),
                new BossCategory(gui)
        );
    }

    @Override
    public void register(IModRegistry reg) {
        // Catalysts (pressing U on these blocks opens the corresponding JEI category)
        reg.addRecipeCatalyst(new ItemStack(FoodBlocks.POT), CAT_POT);
        reg.addRecipeCatalyst(new ItemStack(Kitchen.PAN), CAT_PAN);
        reg.addRecipeCatalyst(new ItemStack(Kitchen.BOARD), CAT_BOARD);
        reg.addRecipeCatalyst(new ItemStack(Kitchen.KNIFE), CAT_BOARD);
        reg.addRecipeCatalyst(new ItemStack(ModItems.JEWELER), CAT_JEWELER);
        reg.addRecipeCatalyst(new ItemStack(ModItems.RELIC_ALTAR), CAT_ALTAR);
        reg.addRecipeCatalyst(new ItemStack(ModItems.EXCHANGE), CAT_SHOP);
        reg.addRecipeCatalyst(new ItemStack(ModItems.SOUL_COIN), CAT_SHOP);
        reg.addRecipeCatalyst(new ItemStack(ModItems.BOSS_COMPASS), CAT_BOSSES);

        // 1. Cooking Pot recipes
        List<InfoRecipe> potRecipes = new ArrayList<InfoRecipe>();
        ItemStack bowl = new ItemStack(Items.BOWL);
        ItemStack[][] potIn = {
                {new ItemStack(Items.BEEF), new ItemStack(Items.POTATO)},
                {new ItemStack(Items.CHICKEN), new ItemStack(Items.CARROT)},
                {new ItemStack(Items.FISH), new ItemStack(Items.POTATO)},
                {new ItemStack(Items.APPLE), new ItemStack(Items.MELON), new ItemStack(Items.SUGAR)},
                {new ItemStack(Items.WHEAT), new ItemStack(Items.SUGAR)},
                {new ItemStack(Items.COOKED_RABBIT), new ItemStack(Items.CARROT), new ItemStack(Items.APPLE), new ItemStack(Items.BREAD)},
                {new ItemStack(Items.COOKED_RABBIT), new ItemStack(Items.CARROT), new ItemStack(Items.BREAD)}
        };
        for (int i = 0; i < potIn.length; ++i) {
            int mask = 0;
            for (ItemStack in : potIn[i]) {
                mask |= Food.groups(in);
            }
            int[] dish = FoodBlocks.recipe(Arrays.asList(potIn[i]), mask);
            if (dish == null) continue;
            List<ItemStack> in = new ArrayList<ItemStack>(Arrays.asList(potIn[i]));
            in.add(bowl);
            potRecipes.add(new InfoRecipe(in, Collections.singletonList(makeDish(Food.STEW, FoodBlocks.RECIPE_NAME[dish[0]], mask)),
                    FoodBlocks.RECIPE_NAME[dish[0]] + " (" + Food.MEAL[dish[1]] + ")", FoodBlocks.RECIPE_HINT[dish[0]]));
        }
        reg.addRecipes(potRecipes, CAT_POT);

        List<InfoRecipe> panRecipes = new ArrayList<InfoRecipe>(), boardRecipes = new ArrayList<InfoRecipe>();
        ItemStack[][] panIn = {
                {new ItemStack(Items.PORKCHOP), new ItemStack(Items.EGG)},
                {new ItemStack(Items.EGG), new ItemStack(net.minecraft.init.Blocks.BROWN_MUSHROOM)},
                {new ItemStack(Items.WHEAT), new ItemStack(Items.EGG)},
                {new ItemStack(Items.FISH), new ItemStack(Items.POTATO)},
                {new ItemStack(Items.APPLE), new ItemStack(Items.SUGAR)},
                {chopped(Items.BEEF), chopped(Items.CARROT), chopped(Items.POTATO)}
        };
        for (ItemStack[] in : panIn) {
            int mask = 0, dish = Kitchen.recipe(Arrays.asList(in));
            for (ItemStack s : in) {
                mask |= Food.groups(s);
            }
            if (dish < 0) continue;
            panRecipes.add(new InfoRecipe(Arrays.asList(in), Collections.singletonList(makeDish(Food.DISH, Kitchen.FRY_NAME[dish], mask)),
                    Kitchen.FRY_NAME[dish] + " (" + Food.MEAL[Kitchen.FRY_MEAL[dish]] + ")", Kitchen.FRY_HINT[dish]));
        }
        reg.addRecipes(panRecipes, CAT_PAN);
        for (Item it : new Item[]{Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.FISH, Items.POTATO, Items.CARROT, Items.BEETROOT, Items.APPLE}) {
            ItemStack out = chopped(it);
            boardRecipes.add(new InfoRecipe(Arrays.asList(new ItemStack(it), new ItemStack(Kitchen.KNIFE)), Collections.singletonList(out),
                    "Chopped " + out.getDisplayName(), "4 cuts, up to 8 at once"));
        }
        reg.addRecipes(boardRecipes, CAT_BOARD);

        // 2. Jeweler's Bench recipes
        List<InfoRecipe> jewRecipes = new ArrayList<InfoRecipe>();
        for (int g = 0; g < Gear.GEM.length; ++g) {
            if (Jewelry.GEMS[g] == null || Jewelry.JEWELS[g] == null) continue;
            String statLabel = Gear.gemMain(g);
            // Rough Cut (0 shards, 10c) -> Fine Cut (1 shard, 30c) -> Perfect Cut (3 shards, 80c)
            NBTTagCompound jFine = new NBTTagCompound();
            jFine.setInteger("g", g);
            jFine.setInteger("gr", 1);
            ItemStack outFine = Jewelry.jewel(jFine);
            jewRecipes.add(new InfoRecipe(
                    Arrays.asList(new ItemStack(Jewelry.GEMS[g]), new ItemStack(ModItems.RELIC_SHARD, 1)),
                    Collections.singletonList(outFine),
                    "Cut " + Gear.GEM_NAME[g] + " (" + statLabel + ")",
                    "0 Shards=Rough(10c) | 1=Fine(30c) | 3=Perfect(80c)"
            ));
        }
        // Socketing & Fusion overview cards
        if (Jewelry.JEWELS[0] != null) {
            NBTTagCompound jr = new NBTTagCompound();
            jr.setInteger("g", 0);
            jr.setInteger("gr", 0);
            NBTTagCompound jf = new NBTTagCompound();
            jf.setInteger("g", 0);
            jf.setInteger("gr", 1);
            jewRecipes.add(new InfoRecipe(
                    Arrays.asList(Jewelry.jewel(jr), Jewelry.jewel(jr), Jewelry.jewel(jr)),
                    Collections.singletonList(Jewelry.jewel(jf)),
                    "Fuse 3 Identical Jewels",
                    "Upgrades Rough->Fine (40c) or Fine->Perfect (120c)"
            ));
            jewRecipes.add(new InfoRecipe(
                    Arrays.asList(new ItemStack(Items.DIAMOND_SWORD), Jewelry.jewel(jf)),
                    Collections.singletonList(new ItemStack(Items.DIAMOND_SWORD)),
                    "Socket Jewel into Gear",
                    "Costs 5 / 15 / 40 Coins (Uncommon+ has sockets)"
            ));
        }
        reg.addRecipes(jewRecipes, CAT_JEWELER);

        // 3. Relic Altar recipes
        List<InfoRecipe> altarRecipes = new ArrayList<InfoRecipe>();
        ItemStack sampleRelic = (Relics.ITEMS != null && Relics.ITEMS.length > 0 && Relics.ITEMS[0] != null)
                ? new ItemStack(Relics.ITEMS[0])
                : new ItemStack(ModItems.RELIC_SHARD);
        altarRecipes.add(new InfoRecipe(
                Collections.singletonList(new ItemStack(ModItems.RELIC_SHARD, RelicAltar.SHARDS_PER_RELIC)),
                Collections.singletonList(sampleRelic),
                "Forge Random Relic",
                "Right-click Relic Altar with 8 Relic Shards"
        ));
        altarRecipes.add(new InfoRecipe(
                Arrays.asList(sampleRelic.copy(), sampleRelic.copy(), new ItemStack(ModItems.SOUL_COIN, 50)),
                Collections.singletonList(sampleRelic.copy()),
                "Combine 2 Matching Relics",
                "Upgrades quality tier (50 / 120 / 300 / 700 Coins)"
        ));
        altarRecipes.add(new InfoRecipe(
                Arrays.asList(new ItemStack(Items.DIAMOND_SWORD), new ItemStack(ModItems.RELIC_SHARD, 1), new ItemStack(ModItems.SOUL_COIN, 40)),
                Collections.singletonList(new ItemStack(Items.DIAMOND_SWORD)),
                "Reforge Weapon Affixes",
                "Rerolls affixes + 10% tier up (40-300 Coins)"
        ));
        reg.addRecipes(altarRecipes, CAT_ALTAR);

        // 4. Soul Exchange Shop offers
        List<InfoRecipe> shopRecipes = new ArrayList<InfoRecipe>();
        Shop.Offers src = (Shop.offers != null && Shop.offers.offers != null && !Shop.offers.offers.isEmpty())
                ? Shop.offers : Shop.defaults();
        for (Shop.Offer o : src.offers) {
            try {
                ItemStack out = Shop.stack(o.item);
                if (out.isEmpty()) continue;
                int stackCount = Math.min(64, Math.max(1, o.price));
                ItemStack coins = new ItemStack(ModItems.SOUL_COIN, stackCount);
                shopRecipes.add(new InfoRecipe(
                        Collections.singletonList(coins),
                        Collections.singletonList(out),
                        out.getDisplayName(),
                        "Cost: " + o.price + " Soul Coins at Soul Exchange"
                ));
            } catch (RuntimeException ignored) {
            }
        }
        reg.addRecipes(shopRecipes, CAT_SHOP);

        // 5. Boss Summoning & Drops
        List<BossRecipe> bossRecipes = new ArrayList<BossRecipe>();
        for (BossBestiary.Entry e : BossBestiary.ALL) {
            bossRecipes.add(new BossRecipe(e));
        }
        reg.addRecipes(bossRecipes, CAT_BOSSES);
    }

    private static ItemStack chopped(Item it) {
        ItemStack s = new ItemStack(it);
        s.setTagInfo(Food.CUT, new net.minecraft.nbt.NBTTagByte((byte) 1));
        return s;
    }

    private static ItemStack makeDish(Item item, String name, int groupMask) {
        ItemStack s = new ItemStack(item);
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("g", groupMask);
        s.setTagCompound(t);
        s.setStackDisplayName("\u00a76" + name);
        return s;
    }

    // ---- Shared Info Category (Pot, Jeweler, Altar, Shop) ----

    private static final class InfoRecipe implements IRecipeWrapper {
        final List<ItemStack> inputs;
        final List<ItemStack> outputs;
        final String title;
        final String subtitle;

        InfoRecipe(List<ItemStack> inputs, List<ItemStack> outputs, String title, String subtitle) {
            this.inputs = inputs;
            this.outputs = outputs;
            this.title = title;
            this.subtitle = subtitle;
        }

        @Override
        public void getIngredients(IIngredients ing) {
            ing.setInputs(VanillaTypes.ITEM, this.inputs);
            ing.setOutputs(VanillaTypes.ITEM, this.outputs);
        }

        @Override
        public void drawInfo(Minecraft mc, int recipeWidth, int recipeHeight, int mouseX, int mouseY) {
            FontRenderer fr = mc.fontRenderer;
            UiKit.rect(0, 0, recipeWidth, recipeHeight, 0x22181410);
            UiKit.rect(0, 0, recipeWidth, 1, 0xAA8A6C38);
            fr.drawStringWithShadow(UiKit.fit(fr, "\u00a76", this.title, recipeWidth - 8), 4, 4, 0xFFFFFF);
            fr.drawString("\u2192", 104, 24, 0xC8A24A);
            String sub = UiKit.fit(fr, "", this.subtitle, recipeWidth - 8);
            fr.drawString(sub, 4, recipeHeight - 12, 0x555555);
        }
    }

    private static final class InfoCategory implements IRecipeCategory<InfoRecipe> {
        private final String uid;
        private final String title;
        private final IDrawable bg;
        private final IDrawable icon;
        private final IDrawable slot;

        InfoCategory(IGuiHelper gui, String uid, String title, ItemStack catalyst, int w, int h) {
            this.uid = uid;
            this.title = title;
            this.bg = gui.createBlankDrawable(w, h);
            this.icon = gui.createDrawableIngredient(catalyst);
            this.slot = gui.getSlotDrawable();
        }

        @Override
        public String getUid() {
            return this.uid;
        }

        @Override
        public String getTitle() {
            return this.title;
        }

        @Override
        public String getModName() {
            return UndyingArcana.NAME;
        }

        @Override
        public IDrawable getBackground() {
            return this.bg;
        }

        @Override
        public IDrawable getIcon() {
            return this.icon;
        }

        @Override
        public void setRecipe(IRecipeLayout layout, InfoRecipe recipe, IIngredients ing) {
            IGuiItemStackGroup g = layout.getItemStacks();
            int idx = 0;
            for (int i = 0; i < recipe.inputs.size() && i < 4; ++i) {
                g.init(idx, true, 6 + i * 22, 18);
                g.setBackground(idx, this.slot);
                g.set(idx, recipe.inputs.get(i));
                idx++;
            }
            for (int i = 0; i < recipe.outputs.size() && i < 2; ++i) {
                g.init(idx, false, 122 + i * 20, 18);
                g.setBackground(idx, this.slot);
                g.set(idx, recipe.outputs.get(i));
                idx++;
            }
        }
    }

    // ---- Boss Summoning & Drops Category ----

    private static final class BossRecipe implements IRecipeWrapper {
        final BossBestiary.Entry entry;
        final ItemStack sigil;
        final List<ItemStack> drops;

        BossRecipe(BossBestiary.Entry e) {
            this.entry = e;
            this.sigil = BossBestiary.stackOf(e.sigilId, 1);
            this.drops = new ArrayList<ItemStack>();
            for (String d : e.drops) {
                ItemStack s = BossBestiary.stackOf(d, 1);
                if (!s.isEmpty()) this.drops.add(s);
            }
        }

        @Override
        public void getIngredients(IIngredients ing) {
            ing.setInput(VanillaTypes.ITEM, this.sigil);
            ing.setOutputs(VanillaTypes.ITEM, this.drops);
        }

        @Override
        public void drawInfo(Minecraft mc, int recipeWidth, int recipeHeight, int mouseX, int mouseY) {
            FontRenderer fr = mc.fontRenderer;
            UiKit.rect(0, 0, recipeWidth, recipeHeight, 0x22181410);
            UiKit.rect(0, 0, recipeWidth, 1, 0xAA8A6C38);
            fr.drawStringWithShadow("\u00a76\u00a7l" + this.entry.name + " \u00a77(" + this.entry.elementName + ")", 4, 4, 0xFFFFFF);
            fr.drawString("HP " + this.entry.baseHp + "+  |  " + this.entry.tier, 4, 15, 0x555555);
            fr.drawString("\u2192", 30, 32, 0xC8A24A);
            List<String> where = fr.listFormattedStringToWidth(this.entry.summonWhere, recipeWidth - 8);
            for (int i = 0; i < Math.min(2, where.size()); ++i) {
                fr.drawString(where.get(i), 4, 52 + i * 10, 0x3A3A3A);
            }
        }
    }

    private static final class BossCategory implements IRecipeCategory<BossRecipe> {
        private final IDrawable bg;
        private final IDrawable icon;
        private final IDrawable slot;

        BossCategory(IGuiHelper gui) {
            this.bg = gui.createBlankDrawable(164, 74);
            this.icon = gui.createDrawableIngredient(new ItemStack(ModItems.BOSS_COMPASS));
            this.slot = gui.getSlotDrawable();
        }

        @Override
        public String getUid() {
            return CAT_BOSSES;
        }

        @Override
        public String getTitle() {
            return "Boss Summoning & Drops";
        }

        @Override
        public String getModName() {
            return UndyingArcana.NAME;
        }

        @Override
        public IDrawable getBackground() {
            return this.bg;
        }

        @Override
        public IDrawable getIcon() {
            return this.icon;
        }

        @Override
        public void setRecipe(IRecipeLayout layout, BossRecipe recipe, IIngredients ing) {
            IGuiItemStackGroup g = layout.getItemStacks();
            g.init(0, true, 6, 26);
            g.setBackground(0, this.slot);
            g.set(0, recipe.sigil);
            for (int i = 0; i < recipe.drops.size() && i < 5; ++i) {
                g.init(1 + i, false, 44 + i * 22, 26);
                g.setBackground(1 + i, this.slot);
                g.set(1 + i, recipe.drops.get(i));
            }
        }
    }
}
