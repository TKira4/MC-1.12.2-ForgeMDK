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
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;

@Mod(modid="undyingarcana", name="Undying Arcana", version="0.4.2", acceptedMinecraftVersions="[1.12.2]")
public class UndyingArcana {
    public static final String MODID = "undyingarcana";
    public static final String NAME = "Undying Arcana";
    public static final String VERSION = "0.4.2";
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
        Quests.load();
        Shop.load();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        SkillNet.init();
        proxy.init();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        ModCompat.postInit();
    }

    static {
        TAB = new CreativeTabs(MODID){

            public ItemStack getTabIconItem() {
                return new ItemStack(ModItems.TAB_ICON);
            }
        };
    }
}

