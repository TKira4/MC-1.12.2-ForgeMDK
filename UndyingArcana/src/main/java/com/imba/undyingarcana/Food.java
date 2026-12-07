/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.FoodBlocks;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.Survival;
import com.imba.undyingarcana.UndyingArcana;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import net.minecraftforge.registries.IForgeRegistryEntry;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Food {
    public static final String[] GROUP = new String[]{"Protein", "Grain", "Vegetable", "Fruit", "Sweet"};
    public static final String[] GROUP_COLOR = new String[]{"\u00a7c", "\u00a76", "\u00a7a", "\u00a7d", "\u00a7e"};
    public static final int[] GROUP_RGB = new int[]{14703178, 14721088, 7129946, 0xD070D0, 15786080};
    public static final int PROTEIN = 0;
    public static final int GRAIN = 1;
    public static final int VEG = 2;
    public static final int FRUIT = 3;
    public static final int SWEET = 4;
    public static final String TAG = "ua_food";
    public static final String BB = "ua_bb";
    public static final String LIFE = "ua_lf";
    public static final String SALT = "ua_salt";
    public static final long DAY = 24000L;
    public static final long BUCKET = 6000L;
    static final UUID HP_ID = UUID.fromString("0b7c2f4e-1d3a-4c5b-9e8f-7a6b5c4d3e21");
    private static final UUID SPEED_ID = UUID.fromString("1c8d3f5a-2e4b-4d6c-8f9a-8b7c6d5e4f32");
    private static final Map<Item, Integer> GROUPS = new HashMap<Item, Integer>();
    public static Item SALT_ITEM;
    public static Item SPOILED;
    public static Item STEW;
    private static final String[][] WORDS;

    private Food() {
    }

    public static int groups(ItemStack s) {
        if (s.isEmpty()) {
            return 0;
        }
        if (s.getItem() == STEW && s.hasTagCompound()) {
            return s.getTagCompound().getInteger("g");
        }
        Item it = s.getItem();
        if (it == Items.FISH || it == Items.COOKED_FISH) {
            return 1;
        }
        Integer g = GROUPS.get(it);
        if (g == null) {
            g = Food.classify(it);
            GROUPS.put(it, g);
        }
        return g;
    }

    private static int classify(Item it) {
        if (it == Items.PUMPKIN_PIE) {
            return 22;
        }
        if (it == Items.MUSHROOM_STEW || it == Items.BEETROOT_SOUP) {
            return 4;
        }
        if (it == Items.RABBIT_STEW) {
            return 5;
        }
        if (it == Items.GOLDEN_APPLE || it == Items.CHORUS_FRUIT) {
            return 8;
        }
        if (it == Items.GOLDEN_CARROT) {
            return 4;
        }
        if (it == Items.SPIDER_EYE || it == Items.POISONOUS_POTATO) {
            return 0;
        }
        ResourceLocation rl = it.getRegistryName();
        String n = rl == null ? "" : rl.getResourcePath().toLowerCase();
        int g = 0;
        block0: for (int i = 0; i < WORDS.length; ++i) {
            for (String w : WORDS[i]) {
                if (!n.contains(w)) continue;
                g |= 1 << i;
                continue block0;
            }
        }
        if (g == 0 && it instanceof ItemFood && ((ItemFood)it).isWolfsFavoriteMeat()) {
            g = 1;
        }
        return g;
    }

    public static long life(ItemStack s) {
        Item it = s.getItem();
        if (!(it instanceof ItemFood) || it == SPOILED || it == Items.GOLDEN_APPLE || it == Items.GOLDEN_CARROT || it == Items.ROTTEN_FLESH || it == Items.SPIDER_EYE || it == Items.POISONOUS_POTATO || it == Items.CHORUS_FRUIT) {
            return 0L;
        }
        ResourceLocation rl = it.getRegistryName();
        String n = rl == null ? "" : rl.getResourcePath().toLowerCase();
        for (String w : new String[]{"jerky", "dried", "salted", "canned", "candy", "honey", "cracker", "hardtack", "golden"}) {
            if (!n.contains(w)) continue;
            return 0L;
        }
        if (it == STEW) {
            return 96000L;
        }
        if (it == Items.CARROT || it == Items.POTATO || it == Items.BEETROOT || it == Items.BAKED_POTATO) {
            return 288000L;
        }
        int g = Food.groups(s);
        boolean raw = n.contains("raw") || it == Items.BEEF || it == Items.PORKCHOP || it == Items.CHICKEN || it == Items.MUTTON || it == Items.RABBIT || it == Items.FISH;
        long l = 192000L;
        if ((g & 1) != 0) {
            l = Math.min(l, raw ? 72000L : 120000L);
        }
        if ((g & 2) != 0) {
            l = Math.min(l, 144000L);
        }
        if ((g & 0xC) == 0 && (g & 0x10) != 0) {
            l = 240000L;
        }
        if (s.hasTagCompound() && s.getTagCompound().getBoolean(SALT)) {
            l *= 3L;
        }
        return l;
    }

    public static float freshness(ItemStack s, long now) {
        if (!s.hasTagCompound() || !s.getTagCompound().hasKey(BB)) {
            return -1.0f;
        }
        NBTTagCompound t = s.getTagCompound();
        long lf = Math.max(1L, t.getLong(LIFE));
        return Math.max(0.0f, Math.min(1.0f, (float)(t.getLong(BB) - now) / (float)lf));
    }

    static void stamp(ItemStack s, long now, long life) {
        NBTTagCompound t = s.hasTagCompound() ? s.getTagCompound() : new NBTTagCompound();
        t.setLong(BB, (now + life + 6000L - 1L) / 6000L * 6000L);
        t.setLong(LIFE, life);
        s.setTagCompound(t);
    }

    static NBTTagCompound data(EntityPlayer p) {
        NBTTagCompound d = p.getEntityData();
        if (!d.hasKey(TAG)) {
            NBTTagCompound t = new NBTTagCompound();
            for (int i = 0; i < GROUP.length; ++i) {
                t.setFloat("n" + i, 50.0f);
            }
            d.setTag(TAG, t);
        }
        return d.getCompoundTag(TAG);
    }

    public static float group(EntityPlayer p, int g) {
        return Food.data(p).getFloat("n" + g);
    }

    public static byte[] nutrition(EntityPlayer p) {
        byte[] b = new byte[GROUP.length];
        for (int i = 0; i < b.length; ++i) {
            b[i] = (byte)Math.round(Food.group(p, i));
        }
        return b;
    }

    public static float thirstMul(EntityPlayer p) {
        return Survival.on(p.world) && Food.group(p, 2) >= 60.0f ? 0.85f : 1.0f;
    }

    public static float manaMul(EntityPlayer p) {
        return Survival.on(p.world) && Food.group(p, 4) >= 60.0f ? 1.2f : 1.0f;
    }

    private static void eat(EntityPlayer p, int mask, int foodPoints, float mul) {
        int n = Integer.bitCount(mask);
        if (n == 0) {
            return;
        }
        float each = (float)foodPoints * 7.0f * mul / (float)n;
        NBTTagCompound d = Food.data(p);
        for (int i = 0; i < GROUP.length; ++i) {
            if ((mask & 1 << i) == 0) continue;
            d.setFloat("n" + i, Math.min(100.0f, d.getFloat("n" + i) + each));
        }
    }

    @SubscribeEvent
    public static void onFinish(LivingEntityUseItemEvent.Finish e) {
        EntityLivingBase ent = e.getEntityLiving();
        if (!(ent instanceof EntityPlayerMP) || !Survival.on(ent.world)) {
            return;
        }
        EntityPlayer p = (EntityPlayer)ent;
        ItemStack s = e.getItem();
        if (!(s.getItem() instanceof ItemFood)) {
            return;
        }
        int pts = ((ItemFood)s.getItem()).getHealAmount(s);
        Food.eat(p, Food.groups(s), pts, s.getItem() == STEW ? 1.5f : 1.0f);
        float f = Food.freshness(s, p.world.getTotalWorldTime());
        if (f >= 0.0f && f < 0.5f && p.getRNG().nextFloat() < 0.3f) {
            p.addPotionEffect(new PotionEffect(MobEffects.HUNGER, 300, 0));
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        boolean act;
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || !(e.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP)e.player;
        if (p.ticksExisted % 40 != 11) {
            return;
        }
        boolean on = Survival.on(p.world);
        NBTTagCompound d = Food.data(p);
        boolean bl = act = on && !p.capabilities.isCreativeMode && !p.isSpectator();
        if (act && p.ticksExisted % 1200 == 11) {
            for (int i = 0; i < GROUP.length; ++i) {
                d.setFloat("n" + i, Math.max(0.0f, d.getFloat("n" + i) - 1.0f));
            }
        }
        int zero = 0;
        int balanced = 0;
        for (int i = 0; i < GROUP.length; ++i) {
            float v = d.getFloat("n" + i);
            if (v <= 0.0f) {
                ++zero;
            }
            if (!(v >= 40.0f)) continue;
            ++balanced;
        }
        float hp = !on ? 0.0f : (balanced == GROUP.length ? 4.0f : 0.0f) - 2.0f * (float)Math.min(3, zero);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), HP_ID, "UA diet", hp, 0);
        if (p.getHealth() > p.getMaxHealth()) {
            p.setHealth(p.getMaxHealth());
        }
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED), SPEED_ID, "UA fruit", on && d.getFloat("n3") >= 60.0f ? 0.05 : 0.0, 1);
        if (on) {
            Food.spoil(p);
        }
    }

    private static void spoil(EntityPlayerMP p) {
        ItemStack r;
        long now = p.world.getTotalWorldTime();
        NonNullList inv = p.inventory.mainInventory;
        boolean changed = false;
        for (int i = 0; i < inv.size(); ++i) {
            r = Food.check((ItemStack)inv.get(i), now);
            if (r == null) continue;
            inv.set(i, r);
            changed = true;
        }
        ItemStack off = (ItemStack)p.inventory.offHandInventory.get(0);
        r = Food.check(off, now);
        if (r != null) {
            p.inventory.offHandInventory.set(0, r);
            changed = true;
        }
        if (changed) {
            p.inventoryContainer.detectAndSendChanges();
        }
    }

    static ItemStack check(ItemStack s, long now) {
        if (s.isEmpty()) {
            return null;
        }
        long life = Food.life(s);
        if (life <= 0L) {
            return null;
        }
        if (!s.hasTagCompound() || !s.getTagCompound().hasKey(BB)) {
            ItemStack c = s.copy();
            Food.stamp(c, now, life);
            return c;
        }
        if (now >= s.getTagCompound().getLong(BB)) {
            return new ItemStack(SPOILED, s.getCount());
        }
        return null;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getSource().getTrueSource() instanceof EntityPlayerMP) {
            EntityPlayer p = (EntityPlayer)e.getSource().getTrueSource();
            if (Survival.on(p.world) && Food.group(p, 0) >= 60.0f) {
                e.setAmount(e.getAmount() * 1.08f);
            }
        }
    }

    public static void addGroup(EntityPlayer p, int g, float amount) {
        if (!Survival.on(p.world) || g < 0 || g >= GROUP.length) {
            return;
        }
        NBTTagCompound d = Food.data(p);
        d.setFloat("n" + g, Math.min(100.0f, d.getFloat("n" + g) + amount));
    }

    @SubscribeEvent
    public static void onRightClickCake(PlayerInteractEvent.RightClickBlock e) {
        EntityPlayer p = e.getEntityPlayer();
        if (!p.world.isRemote && e.getHand() == net.minecraft.util.EnumHand.MAIN_HAND && !(p.isSneaking() && !p.getHeldItemMainhand().isEmpty())
                && Survival.on(p.world) && p.canEat(false) && p.world.getBlockState(e.getPos()).getBlock() == Blocks.CAKE) {
            Food.addGroup(p, 4, 12.0f);
        }
    }

    @SubscribeEvent
    public static void onUseItemFinish(LivingEntityUseItemEvent.Finish e) {
        if (!e.getEntityLiving().world.isRemote && e.getEntityLiving() instanceof EntityPlayer && e.getItem().getItem() == Items.MILK_BUCKET) {
            Food.addGroup((EntityPlayer)e.getEntityLiving(), 4, 15.0f);
        }
    }

    @SubscribeEvent
    public static void onBreakSpeed(net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed e) {
        EntityPlayer p = e.getEntityPlayer();
        boolean boost = p.world.isRemote ? UndyingArcana.proxy.hasGrainBoost() : (Survival.on(p.world) && p.getEntityData().hasKey(TAG) && Food.group(p, 1) >= 60.0f);
        if (boost) {
            e.setNewSpeed(e.getNewSpeed() * 1.12f);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        e.player.getEntityData().removeTag(TAG);
    }

    @SubscribeEvent
    public static void onSmelted(PlayerEvent.ItemSmeltedEvent e) {
        if (!e.player.world.isRemote && e.smelting.getItem() == SALT_ITEM) {
            Food.saltTaken(e.player, e.smelting.getCount());
        }
    }

    /** One bucket back for every 2 salt taken out of a furnace, counted across takes so splitting a stack can't make extra buckets. Returns buckets given. */
    static int saltTaken(EntityPlayer p, int salt) {
        NBTTagCompound d = p.getEntityData();
        int n = d.getInteger("ua_salt_taken") + Math.max(0, salt);
        int buckets = n / 2;
        d.setInteger("ua_salt_taken", n % 2);
        int total = buckets;
        {
            int give;
            for (; buckets > 0; buckets -= give) {
                give = Math.min(16, buckets);
                ItemStack b = new ItemStack(Items.BUCKET, give);
                if (p.inventory.addItemStackToInventory(b)) continue;
                p.dropItem(b, false);
            }
        }
        return total;
    }

    public static void register(List<Item> all) {
        SALT_ITEM = Food.named(new Item(), "salt", all);
        SPOILED = Food.named(new ItemSpoiled(), "spoiled_food", all);
        STEW = Food.named(new FoodBlocks.ItemStew(), "stew", all);
        STEW.setMaxStackSize(1);
    }

    private static Item named(Item item, String name, List<Item> all) {
        item.setRegistryName("undyingarcana", name);
        item.setUnlocalizedName("undyingarcana." + name);
        item.setCreativeTab(UndyingArcana.TAB);
        all.add(item);
        return item;
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        Salting s = new Salting();
        s.setRegistryName(new ResourceLocation("undyingarcana", "fd_salting"));
        event.getRegistry().register(s);
        ResourceLocation g = new ResourceLocation("undyingarcana", "food");
        ShapelessOreRecipe bone = new ShapelessOreRecipe(g, new ItemStack(Items.DYE, 1, 15), SPOILED, SPOILED, SPOILED, SPOILED);
        bone.setRegistryName(new ResourceLocation("undyingarcana", "fd_spoiled_bonemeal"));
        event.getRegistry().register(bone);
        GameRegistry.addSmelting(Items.WATER_BUCKET, new ItemStack(SALT_ITEM, 2), 0.1f);
    }

    static {
        WORDS = new String[][]{{"beef", "pork", "chicken", "mutton", "rabbit", "fish", "cod", "salmon", "meat", "egg", "steak", "venison", "jerky", "flesh", "bacon", "crab", "squid", "tentacle", "fillet", "ham", "sausage", "turkey", "duck", "shrimp", "clam", "pheasant", "goose", "dodo", "frog", "leg", "wing", "claw", "piranha", "alligator"}, {"bread", "wheat", "cookie", "cake", "pie", "dough", "rice", "oat", "cereal", "pasta", "noodle", "toast", "cracker", "corn", "porridge", "biscuit", "bun", "flour"}, {"carrot", "potato", "beet", "cabbage", "lettuce", "tomato", "onion", "vegetable", "mushroom", "salad", "pumpkin", "kelp", "seaweed", "pepper", "bean", "peas", "cucumber", "garlic", "spinach"}, {"apple", "melon", "berry", "cherry", "fruit", "orange", "banana", "grape", "chorus", "peach", "pear", "lemon", "plum", "coconut", "mango", "fig", "kiwi", "pineapple"}, {"sugar", "honey", "candy", "chocolate", "cocoa", "cookie", "cake", "pie", "jam", "sweet", "milk", "cheese", "cream", "pudding", "syrup", "fudge"}};
    }

    public static class Salting
    extends IForgeRegistryEntry.Impl<IRecipe>
    implements IRecipe {
        private ItemStack scan(InventoryCrafting inv, int[] count) {
            ItemStack food = ItemStack.EMPTY;
            int salt = 0;
            for (int i = 0; i < inv.getSizeInventory(); ++i) {
                ItemStack s = inv.getStackInSlot(i);
                if (s.isEmpty()) continue;
                if (s.getItem() == SALT_ITEM) {
                    ++salt;
                    continue;
                }
                if (Food.life(s) > 0L && (!s.hasTagCompound() || !s.getTagCompound().getBoolean(Food.SALT)) && (food.isEmpty() || food.getMaxStackSize() > 1 && ItemStack.areItemsEqual((ItemStack)food, (ItemStack)s) && ItemStack.areItemStackTagsEqual((ItemStack)food, (ItemStack)s))) {
                    food = s;
                    count[0] = count[0] + 1;
                    continue;
                }
                return ItemStack.EMPTY;
            }
            return salt == 1 && count[0] <= Math.max(1, food.getMaxStackSize()) ? food : ItemStack.EMPTY;
        }

        public boolean matches(InventoryCrafting inv, World w) {
            return !this.scan(inv, new int[1]).isEmpty();
        }

        public ItemStack getCraftingResult(InventoryCrafting inv) {
            int[] n = new int[1];
            ItemStack f = this.scan(inv, n);
            if (f.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack out = f.copy();
            out.setCount(n[0]);
            NBTTagCompound t = out.hasTagCompound() ? out.getTagCompound() : new NBTTagCompound();
            long baseLife = Food.life(f);
            t.setBoolean(Food.SALT, true);
            long life = baseLife * 3L;
            if (t.hasKey(Food.BB)) {
                MinecraftServer srv = FMLCommonHandler.instance().getMinecraftServerInstance();
                if (srv != null && srv.worlds.length > 0 && srv.worlds[0] != null) {
                    long now = srv.worlds[0].getTotalWorldTime();
                    long left = Math.max(0L, t.getLong(Food.BB) - now);
                    t.setLong(Food.BB, now + left * 3L);
                }
                t.setLong(Food.LIFE, life);
            } else {
                t.setLong(Food.LIFE, life);
            }
            out.setTagCompound(t);
            return out;
        }

        public boolean canFit(int w, int h) {
            return w * h >= 2;
        }

        public ItemStack getRecipeOutput() {
            return ItemStack.EMPTY;
        }

        public boolean isDynamic() {
            return true;
        }
    }

    public static class ItemSpoiled
    extends ItemFood {
        public ItemSpoiled() {
            super(1, 0.0f, false);
            this.setAlwaysEdible();
        }

        protected void onFoodEaten(ItemStack s, World w, EntityPlayer p) {
            if (!w.isRemote) {
                p.addPotionEffect(new PotionEffect(MobEffects.HUNGER, 600, 1));
                p.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, 300, 0));
            }
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            tip.add("\u00a78Gone bad. 4 make a bone meal.");
        }
    }
}

