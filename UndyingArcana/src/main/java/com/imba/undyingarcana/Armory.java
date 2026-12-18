/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.common.collect.HashMultimap
 *  com.google.common.collect.Multimap
 */
package com.imba.undyingarcana;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.UndyingArcana;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.IItemPropertyGetter;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Armory {
    /** The arrow a bow would shoot next (off hand, main hand, then the inventory), or EMPTY. */
    static ItemStack arrowIn(EntityPlayer p) {
        if (p.getHeldItemOffhand().getItem() instanceof net.minecraft.item.ItemArrow) {
            return p.getHeldItemOffhand();
        }
        if (p.getHeldItemMainhand().getItem() instanceof net.minecraft.item.ItemArrow) {
            return p.getHeldItemMainhand();
        }
        for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (s.getItem() instanceof net.minecraft.item.ItemArrow) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    public static final String[] TIER = new String[]{"iron", "steel", "arcane", "soulforged"};
    public static final String[] TIER_NAME = new String[]{"Iron", "Steel", "Arcane", "Soulforged"};
    public static final String[] TYPE = new String[]{"longsword", "claymore", "katana", "rapier", "scimitar", "dagger", "twinblades", "cleaver", "spear", "glaive", "halberd", "scythe", "lance", "trident", "battleaxe", "greataxe", "handaxe", "warhammer", "mace", "flail", "whip", "sickles", "gauntlets", "claws", "nunchaku", "bostaff", "shortbow", "longbow", "crossbow", "repeater", "knives", "chakram", "boomerang", "javelin", "wand", "staff", "orb", "scepter", "runefocus", "wraps"};
    public static final String[] NAME = new String[]{"Longsword", "Claymore", "Katana", "Rapier", "Scimitar", "Dagger", "Twin Blades", "Cleaver", "Spear", "Glaive", "Halberd", "Scythe", "Lance", "Trident", "Battleaxe", "Greataxe", "Hand Axe", "Warhammer", "Mace", "Flail", "Whip", "Twin Sickles", "Gauntlets", "Claws", "Nunchaku", "Bo Staff", "Shortbow", "Longbow", "Crossbow", "Repeater", "Throwing Knives", "Chakram", "Boomerang", "Javelin", "Wand", "Staff", "Orb", "Scepter", "Rune Focus", "Hand Wraps"};
    public static final String[] MOVE = new String[]{"longsword", "greatsword", "katana", "rapier", "saber", "dagger", "twinblades", "cleaver", "spear", "glaive", "halberd", "scythe", "lance", "trident", "battleaxe", "greataxe", "handaxe", "warhammer", "mace", "flail", "whip", "sickles", "gauntlets", "claws", "nunchaku", "staff", "bow", "longbow", "crossbow", "repeater", "knives", "chakram", "boomerang", "javelin", "m_wand", "m_staff", "m_orb", "m_scepter", "m_rune", "wraps"};
    private static final float[] DMG = new float[]{6.0f, 8.0f, 5.5f, 4.5f, 5.5f, 4.0f, 4.5f, 7.0f, 6.0f, 7.0f, 7.5f, 7.5f, 6.5f, 6.5f, 8.0f, 9.5f, 6.0f, 9.0f, 6.0f, 7.5f, 5.0f, 4.5f, 4.0f, 3.25f, 4.5f, 5.0f, 0.0f, 0.0f, 0.0f, 0.0f, 3.5f, 5.0f, 5.0f, 6.0f, 3.0f, 4.0f, 3.0f, 3.5f, 3.0f, 2.5f};
    private static final float[] SPD = new float[]{-2.4f, -3.0f, -2.1f, -1.8f, -2.2f, -1.5f, -1.8f, -2.8f, -2.6f, -2.8f, -3.0f, -2.8f, -2.9f, -2.7f, -3.0f, -3.2f, -2.6f, -3.1f, -2.7f, -2.9f, -2.2f, -1.8f, -1.6f, -1.4f, -1.7f, -2.2f, 0.0f, 0.0f, 0.0f, 0.0f, -1.4f, -2.2f, -2.4f, -2.6f, -2.0f, -2.6f, -2.2f, -2.2f, -2.2f, -1.0f};
    private static final float[] BOW_DMG = new float[]{0.9f, 1.75f, 1.4f, 1.05f};
    /** Weapon damage multiplier per tier (Iron..Soulforged); matches the old flat +0/+1.5/+3/+5 on a 6-damage weapon. */
    private static final float[] TIER_MULT = new float[]{1.0f, 1.25f, 1.5f, 1.83f};
    private static final float[] TIER_ARROW = new float[]{1.0f, 1.15f, 1.3f, 1.45f};
    private static final int[] TIER_DUR = new int[]{300, 700, 1300, 2200};
    private static final int FIRST_BOW = 26;
    public static final boolean[] PAIRED = new boolean[TYPE.length];
    private static final String[][] RECIPE;
    public static final Item[][] ITEMS;
    private static final Item.ToolMaterial[] MATS;
    public static final int[] QUALITY_FLOOR;

    private Armory() {
    }

    public static boolean isBow(int type) {
        return type >= 26 && type < 30;
    }

    public static int typeIndex(String t) {
        for (int i = 0; i < TYPE.length; ++i) {
            if (!TYPE[i].equals(t)) continue;
            return i;
        }
        return -1;
    }

    public static int[] parse(String id) {
        int[] nArray;
        String pre = "undyingarcana:arm_";
        if (!id.startsWith(pre)) {
            return null;
        }
        String rest = id.substring(pre.length());
        int u = rest.lastIndexOf(95);
        if (u < 0) {
            return null;
        }
        int t = Armory.typeIndex(rest.substring(0, u));
        int r = -1;
        for (int i = 0; i < TIER.length; ++i) {
            if (!TIER[i].equals(rest.substring(u + 1))) continue;
            r = i;
        }
        if (t < 0 || r < 0) {
            nArray = null;
        } else {
            int[] nArray2 = new int[2];
            nArray2[0] = t;
            nArray = nArray2;
            nArray2[1] = r;
        }
        return nArray;
    }

    private static EnumRarity rarity(int tier) {
        return tier == 0 ? EnumRarity.COMMON : (tier == 1 ? EnumRarity.UNCOMMON : (tier == 2 ? EnumRarity.RARE : EnumRarity.EPIC));
    }

    public static void register(List<Item> all) {
        int[] ench = new int[]{10, 14, 18, 22};
        for (int r = 0; r < TIER.length; ++r) {
            Armory.MATS[r] = EnumHelper.addToolMaterial("UA_ARMORY_" + TIER[r].toUpperCase(), 2, TIER_DUR[r], 6.0f, 2.0f, ench[r]);
            MATS[r].setRepairItem(r < 2 ? new ItemStack(Items.IRON_INGOT) : new ItemStack(ModItems.RELIC_SHARD));
        }
        for (int t = 0; t < TYPE.length; ++t) {
            for (int r = 0; r < TIER.length; ++r) {
                Item it = Armory.isBow(t) ? new Bow(t, r) : new Weapon(t, r);
                String name = "arm_" + TYPE[t] + "_" + TIER[r];
                it.setRegistryName("undyingarcana", name);
                it.setUnlocalizedName("undyingarcana." + name);
                it.setCreativeTab(UndyingArcana.TAB);
                Armory.ITEMS[t][r] = it;
                all.add(it);
            }
        }
    }

    private static Object key(char c) {
        switch (c) {
            case 'I': {
                return "ingotIron";
            }
            case 'N': {
                return "nuggetIron";
            }
            case 'S': {
                return "stickWood";
            }
            case 'L': {
                return "leather";
            }
            case 'T': {
                return "string";
            }
            case 'F': {
                return Items.FLINT;
            }
            case 'B': {
                return "blockIron";
            }
            case 'E': {
                return "feather";
            }
            case 'P': {
                return "gemLapis";
            }
            case 'G': {
                return "ingotGold";
            }
            case 'X': {
                return "stone";
            }
            case 'C': {
                return "chestWood";
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        ResourceLocation group = new ResourceLocation("undyingarcana", "armory");
        for (int t = 0; t < TYPE.length; ++t) {
            String[] rows = RECIPE[t];
            StringBuilder keys = new StringBuilder();
            ArrayList<Object> args = new ArrayList<Object>();
            Collections.addAll(args, (Object[])rows);
            for (String row : rows) {
                for (char c : row.toCharArray()) {
                    if (c == ' ' || keys.indexOf(String.valueOf(c)) >= 0) continue;
                    keys.append(c);
                    args.add(Character.valueOf(c));
                    args.add(Armory.key(c));
                }
            }
            ShapedOreRecipe craft = new ShapedOreRecipe(group, new ItemStack(ITEMS[t][0]), args.toArray());
            craft.setRegistryName("undyingarcana", "arm_" + TYPE[t] + "_iron");
            event.getRegistry().register(craft);
            Object[][] extra = new Object[][]{{"blockIron", Items.COAL, Items.COAL}, {ModItems.RELIC_SHARD, ModItems.RELIC_SHARD, "blockLapis"}, {ModItems.MYTHIC_CORE, ModItems.RELIC_SHARD, ModItems.RELIC_SHARD}};
            for (int r = 1; r < TIER.length; ++r) {
                Object[] in = new Object[1 + extra[r - 1].length];
                in[0] = ITEMS[t][r - 1];
                System.arraycopy(extra[r - 1], 0, in, 1, extra[r - 1].length);
                Upgrade up = new Upgrade(group, new ItemStack(ITEMS[t][r]), in);
                up.setRegistryName("undyingarcana", "arm_" + TYPE[t] + "_" + TIER[r]);
                event.getRegistry().register(up);
            }
        }
        // guns climb the same tiers, kept in NBT (same item, same texture)
        Object[][] gunExtra = new Object[][]{{"blockIron", "ingotIron", "ingotIron"}, {ModItems.RELIC_SHARD, ModItems.RELIC_SHARD, "blockLapis"}, {ModItems.MYTHIC_CORE, ModItems.RELIC_SHARD, ModItems.RELIC_SHARD}};
        for (String g : SkillCatalog.GUNS) {
            Item gun = Item.getByNameOrId("undyingarcana:gun_" + g);
            if (gun == null) {
                continue;
            }
            for (int r = 1; r < TIER.length; ++r) {
                Object[] in = new Object[1 + gunExtra[r - 1].length];
                in[0] = gun;
                System.arraycopy(gunExtra[r - 1], 0, in, 1, gunExtra[r - 1].length);
                GunUpgrade up = new GunUpgrade(group, new ItemStack(gun), r, in);
                up.setRegistryName("undyingarcana", "gun_" + g + "_" + TIER[r]);
                event.getRegistry().register(up);
            }
        }
    }

    /** Gun + materials: the same gun one tier higher (needs the gun at the tier below). */
    public static class GunUpgrade
    extends ShapelessOreRecipe {
        final int tier;

        public GunUpgrade(ResourceLocation group, ItemStack out, int tier, Object ... in) {
            super(group, out, in);
            this.tier = tier;
        }

        private static ItemStack gun(InventoryCrafting inv) {
            for (int i = 0; i < inv.getSizeInventory(); ++i) {
                ItemStack s = inv.getStackInSlot(i);
                if (!s.isEmpty() && s.getItem() instanceof ItemGun) {
                    return s;
                }
            }
            return ItemStack.EMPTY;
        }

        @Override
        public boolean matches(InventoryCrafting inv, World w) {
            ItemStack g = GunUpgrade.gun(inv);
            return super.matches(inv, w) && !g.isEmpty() && ((ItemGun)g.getItem()).legend.isEmpty() && GunLogic.tier(g) == this.tier - 1;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack g = GunUpgrade.gun(inv);
            if (g.isEmpty()) {
                return this.output.copy();
            }
            ItemStack out = g.copy();
            out.setCount(1);
            WeaponLevel.tag(out).setInteger("ua_tier", this.tier);
            out.setItemDamage(0);
            return out;
        }
    }

    public static ItemStack random(Random r, int tier) {
        return new ItemStack(ITEMS[r.nextInt(TYPE.length)][Math.max(0, Math.min(TIER.length - 1, tier))]);
    }

    public static void shopOffers(List<String> specs, List<Integer> prices) {
        for (int t = 0; t < TYPE.length; ++t) {
            specs.add("undyingarcana:arm_" + TYPE[t] + "_iron");
            prices.add(30);
            specs.add("undyingarcana:arm_" + TYPE[t] + "_steel");
            prices.add(90);
        }
    }

    static {
        for (String t : new String[]{"twinblades", "sickles", "gauntlets", "claws", "wraps"}) {
            Armory.PAIRED[Armory.typeIndex((String)t)] = true;
        }
        RECIPE = new String[][]{{" I ", " I ", " L "}, {"II", "II", "L "}, {"  I", " I ", "L  "}, {"  N", " N ", "IL "}, {" II", " I ", "L  "}, {"I", "L"}, {"I I", "L L"}, {"III", "IL "}, {"  I", " S ", "S  "}, {" II", " S ", "S  "}, {"FI ", " SI", "S  "}, {"III", " S ", "S  "}, {" I ", "III", " S "}, {"I I", "ISI", " S "}, {"III", "ISI", " S "}, {"BI ", "BS ", " S "}, {"II", "IS"}, {"BBB", " S ", " S "}, {" N ", "NIN", " S "}, {"SN ", "  N", "  I"}, {"  L", " L ", "S  "}, {"II ", "I I", "S S"}, {"I I", "ILI"}, {"NNN", "ILI"}, {"SNS"}, {"  N", " S ", "S  "}, {" ST", "L T", " ST"}, {"IST", "S T", "IST"}, {"ITI", " S ", " S "}, {"ICI", "ITI", " S "}, {"III", "LLL"}, {"NIN", "I I", "NIN"}, {"SSI", "S  ", "I  "}, {"  I", " S ", "E  "}, {" P", "S "}, {"  P", " S ", "S  "}, {" P ", "IPI", " S "}, {"GPG", " S ", " S "}, {"XPX", "XLX"}, {"L L", "T T"}};
        ITEMS = new Item[TYPE.length][TIER.length];
        MATS = new Item.ToolMaterial[TIER.length];
        QUALITY_FLOOR = new int[]{0, 0, 0, 0};
    }

    public static class Upgrade
    extends ShapelessOreRecipe {
        public Upgrade(ResourceLocation group, ItemStack out, Object ... in) {
            super(group, out, in);
        }

        public ItemStack getCraftingResult(InventoryCrafting inv) {
            ItemStack out = this.output.copy();
            for (int i = 0; i < inv.getSizeInventory(); ++i) {
                ItemStack s = inv.getStackInSlot(i);
                if (s.isEmpty() || s.getItem().getRegistryName() == null || Armory.parse(s.getItem().getRegistryName().toString()) == null || !s.hasTagCompound()) continue;
                out.setTagCompound(s.getTagCompound().copy());
            }
            // quality, affixes, weapon level and talents carry over with the NBT copy above;
            // an unrolled weapon is rolled (randomly, with the crafter's luck) once it reaches an inventory
            return out;
        }
    }

    public static class Bow
    extends ItemBow {
        private final int type;
        private final int tier;

        public Bow(int type, int tier) {
            this.type = type;
            this.tier = tier;
            this.setMaxDamage(TIER_DUR[tier]);
            this.addPropertyOverride(new ResourceLocation("pull"), new IItemPropertyGetter(){

                public float apply(ItemStack stack, World world, EntityLivingBase e) {
                    if (Bow.this.loader() && WeaponActions.loaded(stack) > 0) {
                        return 0.0f;
                    }
                    if (e == null || !e.isHandActive() || e.getActiveItemStack() != stack) {
                        return 0.0f;
                    }
                    float used = stack.getMaxItemUseDuration() - e.getItemInUseCount();
                    if (Bow.this.loader()) {
                        return Math.min(1.0f, used / (float)WeaponActions.loadTicks(stack, Bow.this.type == 29));
                    }
                    return used * Bow.this.drawFactor(stack) / 20.0f;
                }
            });
            this.addPropertyOverride(new ResourceLocation("pulling"), new IItemPropertyGetter(){

                public float apply(ItemStack stack, World world, EntityLivingBase e) {
                    if (Bow.this.loader() && WeaponActions.loaded(stack) > 0) {
                        return 0.0f;
                    }
                    return e != null && e.isHandActive() && e.getActiveItemStack() == stack ? 1.0f : 0.0f;
                }
            });
            this.addPropertyOverride(new ResourceLocation("charged"), new IItemPropertyGetter(){

                public float apply(ItemStack stack, World world, EntityLivingBase e) {
                    return Bow.this.loader() && WeaponActions.loaded(stack) > 0 ? 1.0f : 0.0f;
                }
            });
        }

        /** Crossbow and repeater load first, then fire on the next right-click. */
        public boolean loader() {
            return this.type == 28 || this.type == 29;
        }

        /** Armory type index: 26 shortbow, 27 longbow, 28 crossbow, 29 repeater. */
        public int kind() {
            return this.type;
        }

        @Override
        public net.minecraft.item.EnumAction getItemUseAction(ItemStack stack) {
            return this.loader() ? net.minecraft.item.EnumAction.NONE : super.getItemUseAction(stack);
        }

        @Override
        public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
            if (this.loader()) {
                return slotChanged || oldStack.getItem() != newStack.getItem();
            }
            return super.shouldCauseReequipAnimation(oldStack, newStack, slotChanged);
        }

        /** Draw speed: shortbow full in 0.6s, longbow 1.4s (vanilla 1s), faster with talents. */
        float drawFactor(ItemStack s) {
            float f = this.type == 26 ? 20.0f / 12.0f : (this.type == 27 ? 20.0f / 28.0f : 1.0f);
            return f * (1.0f + WeaponLevel.talent(s, WeaponLevel.T_DRAW_SPEED));
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack s = p.getHeldItem(hand);
            if (!this.loader()) {
                return super.onItemRightClick(w, p, hand);
            }
            if (WeaponActions.loaded(s) > 0) {
                if (p.getCooldownTracker().hasCooldown(this)) {
                    return new ActionResult<ItemStack>(EnumActionResult.FAIL, s);
                }
                if (!w.isRemote) {
                    WeaponActions.fireLoaded((EntityPlayerMP)p, s, this.type == 29);
                } else {
                    UndyingArcana.proxy.weaponPose(WeaponKit.pose(WeaponKit.BOW, WeaponKit.P_FIRE), 6);
                }
                return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
            }
            if (!WeaponActions.freeAmmo(p, s) && WeaponActions.ammo(p).isEmpty()) {
                if (!w.isRemote) {
                    p.sendStatusMessage(new net.minecraft.util.text.TextComponentString("\u00a77No arrows to load."), true);
                }
                return new ActionResult<ItemStack>(EnumActionResult.FAIL, s);
            }
            p.setActiveHand(hand);
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
        }

        @Override
        public void onUsingTick(ItemStack s, EntityLivingBase e, int count) {
            if (!this.loader() || !(e instanceof EntityPlayer)) {
                return;
            }
            if (WeaponActions.loaded(s) > 0) {
                // Stay in active-use while RMB is still held so releasing RMB transitions cleanly into State 2 without auto-firing
                return;
            }
            int need = WeaponActions.loadTicks(s, this.type == 29);
            int used = this.getMaxItemUseDuration(s) - count;
            if (!e.world.isRemote) {
                if (used == Math.max(2, need / 3)) {
                    Fx.sound(e, "minecraft:block.wood_button.click_on", 0.55f, this.type == 29 ? 1.35f : 1.05f);
                } else if (used == Math.max(4, need * 3 / 4)) {
                    Fx.sound(e, "minecraft:block.wood_button.click_on", 0.65f, this.type == 29 ? 1.55f : 1.25f);
                } else if (used >= need) {
                    WeaponActions.load((EntityPlayer)e, s, this.type == 29);
                    ((EntityPlayer)e).getCooldownTracker().setCooldown(this, 5);
                }
            }
        }

        @Override
        public void onPlayerStoppedUsing(ItemStack s, World w, EntityLivingBase e, int timeLeft) {
            int max = this.getMaxItemUseDuration(s);
            int used = max - timeLeft;
            if (this.loader()) {
                if (!w.isRemote && e instanceof EntityPlayer && WeaponActions.loaded(s) <= 0 && used >= WeaponActions.loadTicks(s, this.type == 29) - 2) {
                    WeaponActions.load((EntityPlayer)e, s, this.type == 29);
                    ((EntityPlayer)e).getCooldownTracker().setCooldown(this, 4);
                }
                return;
            }
            int scaled = Math.round(used * this.drawFactor(s));
            super.onPlayerStoppedUsing(s, w, e, max - scaled);
            if (!w.isRemote && e instanceof EntityPlayer && scaled >= 4 && !WeaponActions.freeAmmo((EntityPlayer)e, s)) {
                float save = WeaponLevel.talent(s, WeaponLevel.T_AMMO_SAVE);
                if (save > 0.0f && e.getRNG().nextFloat() < save) {
                    // give back the kind of arrow that was shot; drop it if the inventory is full
                    EntityPlayer pl = (EntityPlayer)e;
                    ItemStack shot = Armory.arrowIn(pl);
                    ItemStack back = shot.isEmpty() ? new ItemStack(Items.ARROW) : shot.copy();
                    back.setCount(1);
                    if (!pl.inventory.addItemStackToInventory(back)) {
                        pl.dropItem(back, false);
                    }
                }
            }
        }

        @Override
        public EntityArrow customizeArrow(EntityArrow arrow) {
            arrow.setDamage(arrow.getDamage() * (double)BOW_DMG[this.type - 26] * (double)TIER_ARROW[this.tier]);
            Entity shooter = arrow.shootingEntity;
            ItemStack held = shooter instanceof EntityLivingBase ? ((EntityLivingBase)shooter).getHeldItemMainhand() : ItemStack.EMPTY;
            arrow.setDamage(arrow.getDamage() * (1.0 + (double)WeaponLevel.talent(held, WeaponLevel.T_PROJ_DMG)));
            // arrows grow with the archer's level and damage bonuses like the other ranged weapons
            if (shooter instanceof EntityPlayerMP && !shooter.world.isRemote) {
                SkillCatalog.Info in = SkillCatalog.identify(held);
                if (in != null) {
                    SkillCtx c = SkillServer.previewPrepare((EntityPlayerMP)shooter, in, 0);
                    arrow.setDamage(arrow.getDamage() * c.basicMult());
                }
            }
            int pierce = (this.type == 27 ? 1 : 0) + (int)WeaponLevel.talent(held, WeaponLevel.T_PROJ_PIERCE);
            if (pierce > 0) {
                arrow.getEntityData().setInteger("ua_pierce", pierce);
            }
            if (WeaponLevel.talent(held, WeaponLevel.T_EXTRA_SHOT) > 0.0f) {
                arrow.getEntityData().setBoolean("ua_twin", true);
            }
            return arrow;
        }

        public EnumRarity getRarity(ItemStack stack) {
            return Armory.rarity(this.tier);
        }

        public int getItemEnchantability() {
            return 10 + 4 * this.tier;
        }

        public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
            return repair.getItem() == (this.tier < 2 ? Items.IRON_INGOT : ModItems.RELIC_SHARD);
        }
    }

    public static class Weapon
    extends ItemSword {
        private final int type;
        private final int tier;

        public Weapon(int type, int tier) {
            super(MATS[tier]);
            this.type = type;
            this.tier = tier;
            String n = TYPE[type];
            if (n.equals("nunchaku") || n.equals("flail") || n.equals("whip")) {
                this.addPropertyOverride(new ResourceLocation("undyingarcana", "swing"), new IItemPropertyGetter(){

                    public float apply(ItemStack stack, World world, EntityLivingBase e) {
                        if (e == null || !e.isSwingInProgress) {
                            return 0.0f;
                        }
                        if (e.swingingHand == null || e.getHeldItem(e.swingingHand) != stack) {
                            return 0.0f;
                        }
                        return e.swingProgress + 0.01f;
                    }
                });
            }
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack s = p.getHeldItem(hand);
            if (hand == EnumHand.MAIN_HAND && WeaponKit.arch(MOVE[this.type], null) == WeaponKit.THROWN && WeaponActions.canThrow(p) && !p.getCooldownTracker().hasCooldown(this)) {
                if (!w.isRemote) {
                    WeaponActions.toss((EntityPlayerMP)p);
                } else {
                    UndyingArcana.proxy.weaponPose(WeaponKit.pose(WeaponKit.THROWN, WeaponKit.P_THROW), 10);
                }
                return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
            }
            return super.onItemRightClick(w, p, hand);
        }

        public Multimap<String, AttributeModifier> getItemAttributeModifiers(EntityEquipmentSlot slot) {
            HashMultimap map = HashMultimap.create();
            if (slot == EntityEquipmentSlot.MAINHAND) {
                map.put((Object)SharedMonsterAttributes.ATTACK_DAMAGE.getName(), (Object)new AttributeModifier(ATTACK_DAMAGE_MODIFIER, "Weapon modifier", (double)(DMG[this.type] * TIER_MULT[this.tier]) - 1.0, 0));
                map.put((Object)SharedMonsterAttributes.ATTACK_SPEED.getName(), (Object)new AttributeModifier(ATTACK_SPEED_MODIFIER, "Weapon modifier", SPD[this.type], 0));
            }
            return map;
        }

        public EnumRarity getRarity(ItemStack stack) {
            return Armory.rarity(this.tier);
        }
    }
}

