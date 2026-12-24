/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Armory;
import com.imba.undyingarcana.BossSigil;
import com.imba.undyingarcana.Econ;
import com.imba.undyingarcana.EntityAcidSpit;
import com.imba.undyingarcana.EntityArcanist;
import com.imba.undyingarcana.EntityBoneColossus;
import com.imba.undyingarcana.EntityFrostLich;
import com.imba.undyingarcana.EntityInfernalBrute;
import com.imba.undyingarcana.EntityPlagueMother;
import com.imba.undyingarcana.EntitySkillArrow;
import com.imba.undyingarcana.EntitySkillBolt;
import com.imba.undyingarcana.EntitySpecialArrow;
import com.imba.undyingarcana.EntityThunderWarden;
import com.imba.undyingarcana.EntityUAZombie;
import com.imba.undyingarcana.EntityUndyingKing;
import com.imba.undyingarcana.EntityVoidStalker;
import com.imba.undyingarcana.EntityZombieWarlord;
import com.imba.undyingarcana.Food;
import com.imba.undyingarcana.FoodBlocks;
import com.imba.undyingarcana.GlintItem;
import com.imba.undyingarcana.ItemGun;
import com.imba.undyingarcana.Jewelry;
import com.imba.undyingarcana.LegendBow;
import com.imba.undyingarcana.LegendSword;
import com.imba.undyingarcana.Martial;
import com.imba.undyingarcana.PathArmor;
import com.imba.undyingarcana.RelicAltar;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SpecialArrowItem;
import com.imba.undyingarcana.SurvivalItems;
import com.imba.undyingarcana.UABlock;
import com.imba.undyingarcana.UndyingArcana;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Biomes;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class ModItems {
    public static final String[] PATHS = new String[]{"berserker", "guardian", "assassin", "sharpshooter", "beastmaster", "skirmisher", "elementalist", "summoner", "cleric"};
    public static final String[] CLASSES = new String[]{"warrior", "ranger", "mage"};
    public static final String[] SKILLS = new String[]{"attack", "defense", "archery", "magic", "agility", "mining", "gathering", "farming", "building"};
    public static final List<Item> ALL = new ArrayList<Item>();
    public static Item TAB_ICON;
    public static Item BOSS_COMPASS;
    public static Block RELIC_ALTAR;
    public static Block JEWELER;
    public static Block EXCHANGE;
    public static Block SHRINE;
    public static Block ARCANE_TURRET;
    public static Block BOSS_TROPHY;
    public static Item FROST_ARROW;
    public static Item STORM_ARROW;
    public static Item BLAST_ARROW;
    public static Item MYTHIC_CORE;
    public static Item CALAMITY_ESSENCE;
    public static Item SIGIL_CALAMITY;
    public static Item RELIC_SHARD;
    public static Item SOUL_COIN;
    public static Item AMMO_BULLET;
    public static Item AMMO_SHELL;
    public static Item AMMO_BALL;
    private static final List<ItemArmor.ArmorMaterial> MYTHIC_MATS;
    public static final List<Item> BLUEPRINTS;
    public static final List<Item> TOMES;
    public static final String[] BOSSES;
    private static Item.ToolMaterial LEGEND_TOOL;

    private ModItems() {
    }

    private static Item simple(String name, boolean glint, int stack) {
        Item item = glint ? new GlintItem() : new Item();
        item.setRegistryName("undyingarcana", name);
        item.setUnlocalizedName("undyingarcana." + name);
        item.setCreativeTab(UndyingArcana.TAB);
        item.setMaxStackSize(stack);
        ALL.add(item);
        return item;
    }

    private static ItemArmor.ArmorMaterial material(String path, String mat) {
        ItemArmor.ArmorMaterial m;
        String enumName = "LASTSTAND_" + path.toUpperCase() + "_" + mat.toUpperCase();
        String texture = "undyingarcana:" + path + "_" + mat;
        if ("gold".equals(mat)) {
            m = EnumHelper.addArmorMaterial(enumName, texture, 10, new int[]{1, 3, 5, 2}, 25, SoundEvents.ITEM_ARMOR_EQUIP_GOLD, 0.0f);
            m.setRepairItem(new ItemStack(Items.GOLD_INGOT));
        } else if ("diamond".equals(mat)) {
            m = EnumHelper.addArmorMaterial(enumName, texture, 40, new int[]{3, 6, 8, 3}, 10, SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, 2.0f);
            m.setRepairItem(new ItemStack(Items.DIAMOND));
        } else {
            m = EnumHelper.addArmorMaterial(enumName, texture, 20, new int[]{2, 5, 6, 2}, 9, SoundEvents.ITEM_ARMOR_EQUIP_IRON, 0.0f);
            m.setRepairItem(new ItemStack(Items.IRON_INGOT));
        }
        return m;
    }

    private static void legend(String key, Item item) {
        item.setRegistryName("undyingarcana", "legend_" + key);
        item.setUnlocalizedName("undyingarcana.legend_" + key);
        item.setCreativeTab(UndyingArcana.TAB);
        ALL.add(item);
        BLUEPRINTS.add(ModItems.simple("blueprint_" + key, true, 1));
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        RELIC_ALTAR = new RelicAltar();
        RELIC_ALTAR.setRegistryName("undyingarcana", "relic_altar");
        RELIC_ALTAR.setUnlocalizedName("undyingarcana.relic_altar");
        RELIC_ALTAR.setCreativeTab(UndyingArcana.TAB);
        event.getRegistry().register(RELIC_ALTAR);
        JEWELER = new UABlock(0);
        JEWELER.setRegistryName("undyingarcana", "jeweler_bench");
        JEWELER.setUnlocalizedName("undyingarcana.jeweler_bench");
        JEWELER.setCreativeTab(UndyingArcana.TAB);
        event.getRegistry().register(JEWELER);
        EXCHANGE = new UABlock(1);
        EXCHANGE.setRegistryName("undyingarcana", "soul_exchange");
        EXCHANGE.setUnlocalizedName("undyingarcana.soul_exchange");
        EXCHANGE.setCreativeTab(UndyingArcana.TAB);
        event.getRegistry().register(EXCHANGE);
        SHRINE = new UABlock(3);
        SHRINE.setRegistryName("undyingarcana", "soul_shrine");
        SHRINE.setUnlocalizedName("undyingarcana.soul_shrine");
        SHRINE.setCreativeTab(UndyingArcana.TAB);
        event.getRegistry().register(SHRINE);
        ARCANE_TURRET = new ArcaneTurret();
        ARCANE_TURRET.setRegistryName("undyingarcana", "arcane_turret");
        ARCANE_TURRET.setUnlocalizedName("undyingarcana.arcane_turret");
        ARCANE_TURRET.setCreativeTab(UndyingArcana.TAB);
        event.getRegistry().register(ARCANE_TURRET);
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(ArcaneTurret.Tile.class, new ResourceLocation("undyingarcana", "arcane_turret"));
        BOSS_TROPHY = new BossTrophy();
        BOSS_TROPHY.setRegistryName("undyingarcana", "boss_trophy");
        BOSS_TROPHY.setUnlocalizedName("undyingarcana.boss_trophy");
        BOSS_TROPHY.setCreativeTab(UndyingArcana.TAB);
        event.getRegistry().register(BOSS_TROPHY);
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(BossTrophy.Tile.class, new ResourceLocation("undyingarcana", "boss_trophy"));
        NellLantern.BLOCK = new NellLantern();
        event.getRegistry().register(NellLantern.BLOCK);
        FoodBlocks.registerBlocks(event);
        Kitchen.registerBlocks(event);
        WaterBlocks.registerBlocks(event);
        SmithStation.registerBlocks(event);
        GateBlocks.registerBlocks(event);
    }

    private static void registerLegends() {
        LEGEND_TOOL = EnumHelper.addToolMaterial("LASTSTAND_LEGEND", 3, 3000, 8.0f, 4.0f, 18);
        ModItems.legend("stormcaller", new LegendSword(LEGEND_TOOL, 9.0, -2.2));
        ModItems.legend("earthbreaker", new LegendSword(LEGEND_TOOL, 12.0, -3.2));
        ModItems.legend("bloodthirst", new LegendSword(LEGEND_TOOL, 11.0, -3.0));
        ModItems.legend("frostfang", new LegendSword(LEGEND_TOOL, 8.0, -1.8));
        ModItems.legend("aegis_edge", new LegendSword(LEGEND_TOOL, 9.0, -2.6));
        ModItems.legend("dawnbreaker", new LegendSword(LEGEND_TOOL, 12.0, -3.0));
        ModItems.legend("gravewarden", new LegendSword(LEGEND_TOOL, 11.0, -3.0));
        ModItems.legend("shadowfang", new LegendSword(LEGEND_TOOL, 7.0, -1.5));
        ModItems.legend("windpiercer", new LegendBow());
        ModItems.legend("starfall", new LegendBow());
        ModItems.legend("thunderstring", new LegendBow());
        ModItems.legend("hydra", new LegendBow());
        ModItems.legend("venomstring", new LegendBow());
        ModItems.legend("phoenix", new LegendSword(LEGEND_TOOL, 6.0, -2.6));
        ModItems.legend("glacier", new LegendSword(LEGEND_TOOL, 6.0, -2.6));
        ModItems.legend("stormlord", new LegendSword(LEGEND_TOOL, 6.0, -2.6));
        ModItems.legend("lich", new LegendSword(LEGEND_TOOL, 6.0, -2.6));
        ModItems.legend("gaia", new LegendSword(LEGEND_TOOL, 6.0, -2.6));
        ModItems.legend("archon", new LegendSword(LEGEND_TOOL, 6.0, -2.6));
        ModItems.legend("seraph", new LegendSword(LEGEND_TOOL, 6.0, -2.6));
        ModItems.legend("peacemaker", new ItemGun("pistol", "peacemaker"));
        ModItems.legend("dragons_roar", new ItemGun("shotgun", "dragons_roar"));
        ModItems.legend("widowmaker", new ItemGun("rifle", "widowmaker"));
        ModItems.legend("thunderclap", new ItemGun("cannon", "thunderclap"));
        RELIC_SHARD = ModItems.simple("relic_shard", false, 64);
        SOUL_COIN = ModItems.simple("soul_coin", false, 64);
        ItemBlock altar = new ItemBlock(RELIC_ALTAR);
        altar.setRegistryName(RELIC_ALTAR.getRegistryName());
        ALL.add(altar);
        for (Block b : new Block[]{JEWELER, EXCHANGE, SHRINE, ARCANE_TURRET}) {
            ItemBlock ib = new ItemBlock(b);
            ib.setRegistryName(b.getRegistryName());
            ALL.add(ib);
        }
        ItemBlock trophyItem = new BossTrophy.ItemTrophy(BOSS_TROPHY);
        trophyItem.setRegistryName(BOSS_TROPHY.getRegistryName());
        ALL.add(trophyItem);
        ALL.add(new NellLantern.Held(NellLantern.BLOCK).setRegistryName(NellLantern.BLOCK.getRegistryName()));
        Jewelry.register(ALL);
        SpellScrolls.register(ALL);
    }

    private static Item arrow(String name, int kind) {
        SpecialArrowItem item = new SpecialArrowItem(kind);
        item.setRegistryName("undyingarcana", name);
        item.setUnlocalizedName("undyingarcana." + name);
        item.setCreativeTab(UndyingArcana.TAB);
        ALL.add(item);
        return item;
    }

    private static void registerGuns() {
        for (String g : SkillCatalog.GUNS) {
            ItemGun gun = new ItemGun(g, "");
            gun.setRegistryName("undyingarcana", "gun_" + g);
            gun.setUnlocalizedName("undyingarcana.gun_" + g);
            gun.setCreativeTab(UndyingArcana.TAB);
            ALL.add(gun);
        }
        AMMO_BULLET = ModItems.simple("ammo_bullet", false, 64);
        AMMO_SHELL = ModItems.simple("ammo_shell", false, 64);
        AMMO_BALL = ModItems.simple("ammo_cannonball", false, 16);
    }

    private static void registerBuild1() {
        MYTHIC_CORE = ModItems.simple("mythic_core", true, 16);
        CALAMITY_ESSENCE = ModItems.simple("calamity_essence", true, 16);
        FROST_ARROW = ModItems.arrow("frost_arrow", 0);
        STORM_ARROW = ModItems.arrow("storm_arrow", 1);
        BLAST_ARROW = ModItems.arrow("blast_arrow", 2);
        for (String b : BOSSES) {
            BossSigil sigil = new BossSigil(b);
            sigil.setRegistryName("undyingarcana", "sigil_" + b);
            sigil.setUnlocalizedName("undyingarcana.sigil_" + b);
            sigil.setCreativeTab(UndyingArcana.TAB);
            ALL.add(sigil);
        }
        BossSigil calSigil = new BossSigil("astral_calamity");
        calSigil.setRegistryName("undyingarcana", "sigil_astral_calamity");
        calSigil.setUnlocalizedName("undyingarcana.sigil_astral_calamity");
        calSigil.setCreativeTab(UndyingArcana.TAB);
        SIGIL_CALAMITY = calSigil;
        ALL.add(calSigil);
        EntityEquipmentSlot[] slots = new EntityEquipmentSlot[]{EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET};
        String[] slotNames = new String[]{"helmet", "chestplate", "leggings", "boots"};
        String[] mythicSets = new String[]{"warrior", "ranger", "mage", "assassin", "paladin"};
        for (String c : mythicSets) {
            String path = "mythic_" + c;
            int dur = "paladin".equals(c) ? 72 : 60;
            int[] prot = "paladin".equals(c) ? new int[]{4, 8, 9, 4} : new int[]{3, 7, 9, 3};
            float tough = "paladin".equals(c) ? 3.5f : 3.0f;
            ItemArmor.ArmorMaterial m = EnumHelper.addArmorMaterial("LASTSTAND_MYTHIC_" + c.toUpperCase(), "undyingarcana:" + path, dur, prot, 18, SoundEvents.ITEM_ARMOR_EQUIP_DIAMOND, tough);
            m.setRepairItem(new ItemStack(RELIC_SHARD));
            MYTHIC_MATS.add(m);
            for (int i = 0; i < 4; ++i) {
                String name = path + "_" + slotNames[i];
                PathArmor armor = new PathArmor(m, slots[i], path, "mythic");
                armor.setRegistryName("undyingarcana", name);
                armor.setUnlocalizedName("undyingarcana." + name);
                armor.setCreativeTab(UndyingArcana.TAB);
                ALL.add(armor);
            }
        }
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntitySpecialArrow.class).id(new ResourceLocation("undyingarcana", "special_arrow"), 0).name("undyingarcana.special_arrow").tracker(64, 20, true).build());
        Biome[] cold = new Biome[]{Biomes.ICE_PLAINS, Biomes.ICE_MOUNTAINS, Biomes.COLD_TAIGA, Biomes.COLD_TAIGA_HILLS, Biomes.MUTATED_ICE_FLATS, Biomes.MUTATED_TAIGA_COLD};
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityInfernalBrute.class).id(new ResourceLocation("undyingarcana", "infernal_brute"), 1).name("undyingarcana.infernal_brute").tracker(80, 3, true).egg(3808280, 16744992).spawn(EnumCreatureType.MONSTER, 1, 1, 1, Biomes.HELL).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityFrostLich.class).id(new ResourceLocation("undyingarcana", "frost_lich"), 2).name("undyingarcana.frost_lich").tracker(80, 3, true).egg(2503785, 11527935).spawn(EnumCreatureType.MONSTER, 1, 1, 1, cold).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityVoidStalker.class).id(new ResourceLocation("undyingarcana", "void_stalker"), 3).name("undyingarcana.void_stalker").tracker(80, 3, true).egg(1576994, 9848550).spawn(EnumCreatureType.MONSTER, 1, 1, 1, Biomes.SKY).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityPlagueMother.class).id(new ResourceLocation("undyingarcana", "plague_mother"), 4).name("undyingarcana.plague_mother").tracker(80, 3, true).egg(5934150, 12176710).spawn(EnumCreatureType.MONSTER, 1, 1, 1, Biomes.SWAMPLAND, Biomes.MUTATED_SWAMPLAND).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityBoneColossus.class).id(new ResourceLocation("undyingarcana", "bone_colossus"), 5).name("undyingarcana.bone_colossus").tracker(80, 3, true).egg(15129795, 3946290).spawn(EnumCreatureType.MONSTER, 1, 1, 1, Biomes.DESERT, Biomes.DESERT_HILLS, Biomes.MUTATED_DESERT).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityThunderWarden.class).id(new ResourceLocation("undyingarcana", "thunder_warden"), 6).name("undyingarcana.thunder_warden").tracker(80, 3, true).egg(0x6E6E76, 5957375).spawn(EnumCreatureType.MONSTER, 1, 1, 1, Biomes.EXTREME_HILLS, Biomes.EXTREME_HILLS_WITH_TREES, Biomes.MUTATED_EXTREME_HILLS).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityUndyingKing.class).id(new ResourceLocation("undyingarcana", "undying_king"), 7).name("undyingarcana.undying_king").tracker(80, 3, true).egg(3616070, 16107590).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityZombieWarlord.class).id(new ResourceLocation("undyingarcana", "zombie_warlord"), 8).name("undyingarcana.zombie_warlord").tracker(80, 3, true).egg(5934150, 11515070).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntitySkillBolt.class).id(new ResourceLocation("undyingarcana", "skill_bolt"), 9).name("undyingarcana.skill_bolt").tracker(80, 2, true).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntitySkillArrow.class).id(new ResourceLocation("undyingarcana", "skill_arrow"), 10).name("undyingarcana.skill_arrow").tracker(64, 20, true).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityUAZombie.class).id(new ResourceLocation("undyingarcana", "zombie"), 11).name("undyingarcana.zombie").tracker(80, 3, true).egg(6062154, 7213586).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityAcidSpit.class).id(new ResourceLocation("undyingarcana", "acid_spit"), 12).name("undyingarcana.acid_spit").tracker(64, 10, true).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityClanNPC.class).id(new ResourceLocation("undyingarcana", "clan_npc"), 14).name("undyingarcana.clan_npc").tracker(80, 3, true).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityBandit.class).id(new ResourceLocation("undyingarcana", "bandit"), 15).name("undyingarcana.bandit").tracker(80, 3, true).egg(0x5A3A22, 0xA02020).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityFaction.class).id(new ResourceLocation("undyingarcana", "faction_mob"), 17).name("undyingarcana.faction_mob").tracker(80, 3, true).egg(0x3A2050, 0x9A60C0).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityWraith.class).id(new ResourceLocation("undyingarcana", "wraith"), 18).name("undyingarcana.wraith").tracker(80, 3, true).egg(0x202838, 0x8090B0).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityMirrorLich.class).id(new ResourceLocation("undyingarcana", "mirror_lich"), 19).name("undyingarcana.mirror_lich").tracker(80, 3, true).egg(0x3A2458, 0xD8C8F0).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityCrimsonMatriarch.class).id(new ResourceLocation("undyingarcana", "crimson_matriarch"), 20).name("undyingarcana.crimson_matriarch").tracker(80, 3, true).egg(0x3A0A12, 0xC01830).spawn(EnumCreatureType.MONSTER, 1, 1, 1, Biomes.ROOFED_FOREST, Biomes.MUTATED_ROOFED_FOREST).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityGaleSovereign.class).id(new ResourceLocation("undyingarcana", "gale_sovereign"), 21).name("undyingarcana.gale_sovereign").tracker(80, 3, true).egg(0xD8E4E8, 0x6FB8A8).spawn(EnumCreatureType.MONSTER, 1, 1, 1, Biomes.EXTREME_HILLS, Biomes.EXTREME_HILLS_WITH_TREES, Biomes.MUTATED_EXTREME_HILLS, Biomes.EXTREME_HILLS_EDGE).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityFallenSeraph.class).id(new ResourceLocation("undyingarcana", "fallen_seraph"), 22).name("undyingarcana.fallen_seraph").tracker(80, 3, true).egg(0xF0E6C0, 0xE0B030).spawn(EnumCreatureType.MONSTER, 1, 1, 1, Biomes.PLAINS, Biomes.MUTATED_PLAINS, Biomes.DESERT).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityMercenary.class).id(new ResourceLocation("undyingarcana", "mercenary"), 16).name("undyingarcana.mercenary").tracker(80, 3, true).egg(0x6B4A2A, 0xC0C0C0).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityArcanist.class).id(new ResourceLocation("undyingarcana", "arcanist"), 13).name("undyingarcana.arcanist").tracker(80, 3, true).egg(4071016, 13469695).spawn(EnumCreatureType.MONSTER, 6, 1, 1, EntityArcanist.spawnBiomes()).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityBossEcho.class).id(new ResourceLocation("undyingarcana", "boss_echo"), 23).name("undyingarcana.boss_echo").tracker(80, 3, true).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityArcaneMerchant.class).id(new ResourceLocation("undyingarcana", "arcane_merchant"), 24).name("undyingarcana.arcane_merchant").tracker(80, 3, true).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityAstralCalamity.class).id(new ResourceLocation("undyingarcana", "astral_calamity"), 25).name("undyingarcana.astral_calamity").tracker(96, 3, true).egg(0x1C0E34, 0xF2C85B).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(ArcaneCompanions.EntitySpectralSteed.class).id(new ResourceLocation("undyingarcana", "spectral_steed"), 26).name("undyingarcana.spectral_steed").tracker(80, 3, true).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(ArcaneCompanions.EntityArcaneWisp.class).id(new ResourceLocation("undyingarcana", "arcane_wisp"), 27).name("undyingarcana.arcane_wisp").tracker(64, 2, true).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(ArcaneCompanions.EntityShadowHound.class).id(new ResourceLocation("undyingarcana", "shadow_hound"), 28).name("undyingarcana.shadow_hound").tracker(80, 3, true).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(TrainingDummy.EntityDummy.class).id(new ResourceLocation("undyingarcana", "training_dummy"), 29).name("undyingarcana.training_dummy").tracker(64, 2, true).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityNell.class).id(new ResourceLocation("undyingarcana", "nell"), 30).name("undyingarcana.nell").tracker(64, 3, true).build());
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (String c : CLASSES) {
            ModItems.simple("calling_" + c, false, 16);
        }
        for (String p : PATHS) {
            ModItems.simple("path_" + p, true, 16);
        }
        TAB_ICON = ModItems.simple("scroll_rebirth", true, 16);
        for (String s : SKILLS) {
            TOMES.add(ModItems.simple("tome_" + s, true, 16));
        }
        String[] mats = new String[]{"iron", "gold", "diamond"};
        EntityEquipmentSlot[] slots = new EntityEquipmentSlot[]{EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET};
        String[] slotNames = new String[]{"helmet", "chestplate", "leggings", "boots"};
        for (String p : PATHS) {
            for (String mat : mats) {
                ItemArmor.ArmorMaterial m = ModItems.material(p, mat);
                for (int i = 0; i < 4; ++i) {
                    String name = p + "_" + mat + "_" + slotNames[i];
                    PathArmor armor = new PathArmor(m, slots[i], p, mat);
                    armor.setRegistryName("undyingarcana", name);
                    armor.setUnlocalizedName("undyingarcana." + name);
                    armor.setCreativeTab(UndyingArcana.TAB);
                    ALL.add(armor);
                }
            }
        }
        ModItems.registerLegends();
        SurvivalItems.register(ALL);
        Relics.register(ALL);
        Martial.register(ALL);
        Forms.register(ALL);
        BOSS_COMPASS = new ItemBossCompass();
        BOSS_COMPASS.setRegistryName("undyingarcana", "boss_compass");
        BOSS_COMPASS.setUnlocalizedName("undyingarcana.boss_compass");
        BOSS_COMPASS.setCreativeTab(UndyingArcana.TAB);
        ALL.add(BOSS_COMPASS);
        Econ.register(ALL);
        Food.register(ALL);
        FoodBlocks.registerItems(ALL);
        Kitchen.registerItems(ALL);
        TrainingDummy.registerItems(ALL);
        WaterBlocks.registerItems(ALL);
        SmithStation.registerItems(ALL);
        GateBlocks.registerItems(ALL);
        BossEchoes.register(ALL);
        AbyssTower.register(ALL);
        ArcaneElixirs.register(ALL);
        MythicItems.register(ALL);
        BossPantheon.register(ALL);
        ArcaneCompanions.register(ALL);
        ModItems.registerBuild1();
        ModItems.registerGuns();
        Armory.register(ALL);
        for (Item item : ALL) {
            event.getRegistry().register(item);
        }
    }

    static {
        MYTHIC_MATS = new ArrayList<ItemArmor.ArmorMaterial>();
        BLUEPRINTS = new ArrayList<Item>();
        TOMES = new ArrayList<Item>();
        BOSSES = new String[]{"infernal_brute", "frost_lich", "void_stalker", "plague_mother", "bone_colossus", "thunder_warden", "mirror_lich", "crimson_matriarch", "gale_sovereign", "fallen_seraph", "undying_king"};
    }
}

