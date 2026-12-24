/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.CommonProxy;
import com.imba.undyingarcana.DamageMeter;
import com.imba.undyingarcana.Econ;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.Quests;
import com.imba.undyingarcana.Shop;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.ZombieDirector;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;

@Mod(modid=UndyingArcana.MODID, name=UndyingArcana.NAME, version=UndyingArcana.VERSION, acceptedMinecraftVersions="[1.12.2]")
public class UndyingArcana {
    public static final String MODID = "undyingarcana";
    public static final String NAME = "Undying Arcana";
    public static final String VERSION = "0.31.0";
    @SidedProxy(clientSide="com.imba.undyingarcana.ClientProxy", serverSide="com.imba.undyingarcana.CommonProxy")
    public static CommonProxy proxy;
    public static final CreativeTabs TAB;

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new DamageMeter.Command());
        event.registerServerCommand(new ZombieDirector.Command());
        event.registerServerCommand(new Stats.Command());
        event.registerServerCommand(new Quests.Command());
        event.registerServerCommand(new Econ.PayCommand());
        event.registerServerCommand(new ClanCommand());
        event.registerServerCommand(new ClanCommand.Chat(false));
        event.registerServerCommand(new ClanCommand.Chat(true));
        // the selftest builds on the world and spawns fake players: only on test servers started with -Dua.selftest=true or -Dua.selftestcmd=true
        if (Boolean.getBoolean("ua.selftest") || Boolean.getBoolean("ua.selftestcmd")) {
            event.registerServerCommand(new ClanSelfTest());
        }
        event.registerServerCommand(new WeaponCommand());
        if (Boolean.getBoolean("ua.selftest")) {
            ClanSelfTest.auto(event.getServer());
        }
        Quests.load();
        Balance.load();
        Shop.load();
        Loot.load();
        event.registerServerCommand(new ReloadCommand());
        event.registerServerCommand(new BanditCamps.Command());
        event.registerServerCommand(new FactionLairs.Command());
        event.registerServerCommand(new GateCommand());
        event.registerServerCommand(new WorldEvents.Command());
        event.registerServerCommand(new WorldStructures.Command());
        event.registerServerCommand(new BossPantheon.Command());
    }

    @Mod.EventHandler
    public void serverStopped(net.minecraftforge.fml.common.event.FMLServerStoppedEvent event) {
        Gates.reset();
        StoryRoom.reset();
        WorldEvents.reset();
        BossPantheon.reset();
        ArcaneCompanions.reset();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        UndyingArcana.liftHealthCap();
        SkillNet.init();
        GateDimension.register();
        StoryRoom.register();
        proxy.init();
        net.minecraftforge.fml.common.registry.GameRegistry.registerWorldGenerator(new BanditCamps(), 50);
        net.minecraftforge.fml.common.registry.GameRegistry.registerWorldGenerator(new FactionLairs(), 51);
        net.minecraftforge.fml.common.registry.GameRegistry.registerWorldGenerator(new WorldStructures(), 52);
    }

    /** The game stops every creature at 1024 health: the last bosses, high gates and deep tower floors lost what they were given above that. */
    private static void liftHealthCap() {
        net.minecraft.entity.ai.attributes.IAttribute hp = net.minecraft.entity.SharedMonsterAttributes.MAX_HEALTH;
        try {
            java.lang.reflect.Field f = net.minecraftforge.fml.relauncher.ReflectionHelper.findField(
                    net.minecraft.entity.ai.attributes.RangedAttribute.class, "maximumValue", "field_111118_b");
            if (hp instanceof net.minecraft.entity.ai.attributes.RangedAttribute && f.getDouble(hp) < 100000.0) {
                f.setDouble(hp, 100000.0);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            net.minecraftforge.fml.common.FMLLog.log.warn("Undying Arcana: the 1024 health cap stays", e);
        }
    }

    static {
        TAB = new CreativeTabs(MODID){

            public ItemStack getTabIconItem() {
                return new ItemStack(ModItems.TAB_ICON);
            }
        };
    }
}

