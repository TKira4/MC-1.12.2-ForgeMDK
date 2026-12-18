/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.Gson
 *  org.apache.logging.log4j.LogManager
 */
package com.imba.undyingarcana;

import com.google.gson.Gson;
import com.imba.undyingarcana.Armory;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.Econ;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.Jewelry;
import com.imba.undyingarcana.Martial;
import com.imba.undyingarcana.ModItems;
import com.imba.undyingarcana.QuestDefs;
import com.imba.undyingarcana.Quests;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.SpellArts;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.UABlock;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.Loader;
import org.apache.logging.log4j.LogManager;

public final class Shop {
    static Offers offers = new Offers();
    static String json = "{\"offers\":[]}";

    private Shop() {
    }

    private static Offer o(String item, int price) {
        Offer f = new Offer();
        f.item = item;
        f.price = price;
        return f;
    }

    static Offers defaults() {
        int k;
        Offers d = new Offers();
        for (int g = 0; g < 18; ++g) {
            d.offers.add(Shop.o("undyingarcana:gem_" + Gear.GEM[g], Gear.GEM_STAT[g] >= 0 ? 25 : 40));
        }
        for (k = 0; k < 22; ++k) {
            d.offers.add(Shop.o("scroll:" + k + ":1", 60));
            d.offers.add(Shop.o("scroll:" + k + ":2", 150));
        }
        for (k = 22; k < Gear.ENCHANT.length; ++k) {
            d.offers.add(Shop.o("scroll:" + k + ":1", 200));
        }
        d.offers.add(Shop.o("undyingarcana:scroll_cleansing", 40));
        d.offers.add(Shop.o("undyingarcana:blank_scroll", 15));
        d.offers.add(Shop.o("undyingarcana:scroll_reforge", 120));
        d.offers.add(Shop.o("undyingarcana:mana_potion", 15));
        d.offers.add(Shop.o("undyingarcana:grimoire", 150));
        d.offers.add(Shop.o("undyingarcana:relic_shard", 40));
        d.offers.add(Shop.o("undyingarcana:echo_vessel", 120));
        d.offers.add(Shop.o("undyingarcana:abyssal_key", 350));
        d.offers.add(Shop.o("undyingarcana:arcane_turret", 260));
        d.offers.add(Shop.o("undyingarcana:pantheon_chalice", 250));
        d.offers.add(Shop.o("undyingarcana:spectral_steed_whistle", 420));
        d.offers.add(Shop.o("undyingarcana:wisp_lantern", 380));
        d.offers.add(Shop.o("undyingarcana:shadow_hound_charm", 380));
        d.offers.add(Shop.o("undyingarcana:scroll_rebirth", 300));
        d.offers.add(Shop.o("undyingarcana:ammo_bullet*16", 10));
        d.offers.add(Shop.o("undyingarcana:ammo_shell*8", 12));
        d.offers.add(Shop.o("minecraft:golden_apple", 30));
        d.offers.add(Shop.o("undyingarcana:waterskin", 10));
        d.offers.add(Shop.o("undyingarcana:iron_canteen", 40));
        d.offers.add(Shop.o("undyingarcana:purified_water*4", 8));
        d.offers.add(Shop.o("undyingarcana:hot_cocoa*2", 10));
        d.offers.add(Shop.o("undyingarcana:chilled_water*2", 10));
        d.offers.add(Shop.o("undyingarcana:salt*8", 6));
        for (k = 0; k < SpellArts.ART.length; ++k) {
            d.offers.add(Shop.o("arcane:" + k, 350));
        }
        for (k = 1; k < Martial.ID.length; ++k) {
            d.offers.add(Shop.o("manual:" + k, 300));
        }
        for (Relics.Def r : Relics.DEFS) {
            if (r.legend) continue;
            d.offers.add(Shop.o("undyingarcana:" + r.id, r.kind == 12 ? 450 : (r.cursed ? 320 : (r.kind == 9 ? 180 : 260))));
        }
        d.offers.add(Shop.o("minecraft:experience_bottle*4", 20));
        int[] keys = Balance.get().gateKeyPrice;
        for (k = 0; k < 3; ++k) {
            d.offers.add(Shop.o("gatekey:" + k, keys != null && keys.length > k ? keys[k] : new int[]{60, 140, 280}[k]));
        }
        d.offers.add(Shop.o("undyingarcana:gate_compass", 80));
        ArrayList<String> specs = new ArrayList<String>();
        ArrayList<Integer> prices = new ArrayList<Integer>();
        Armory.shopOffers(specs, prices);
        for (int i = 0; i < specs.size(); ++i) {
            d.offers.add(Shop.o((String)specs.get(i), (Integer)prices.get(i)));
        }
        return d;
    }

    public static void load() {
        File f = new File(Loader.instance().getConfigDir(), "undyingarcana/shop.json");
        try {
            Throwable throwable;
            String cur;
            String string = cur = f.isFile() ? Files.readAllLines(f.toPath(), StandardCharsets.UTF_8).toString() : "";
            if (!(!f.isFile() || cur.contains(":arm_") && cur.contains(":waterskin") && cur.contains("arcane:") && cur.contains(":ring_power") && cur.contains(":relic_recall") && cur.contains(":blank_scroll") && cur.contains("gatekey:") && cur.contains(":pantheon_chalice"))) {
                Files.move(f.toPath(), new File(f.getParentFile(), "shop.json.old").toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            if (!f.isFile()) {
                f.getParentFile().mkdirs();
                throwable = null;
                try (BufferedWriter w = Files.newBufferedWriter(f.toPath(), StandardCharsets.UTF_8, new OpenOption[0]);){
                    QuestDefs.GSON.toJson((Object)Shop.defaults(), (Appendable)w);
                }
                catch (Throwable throwable2) {
                    throwable = throwable2;
                    throw throwable2;
                }
            }
            throwable = null;
            try (BufferedReader r = Files.newBufferedReader(f.toPath(), StandardCharsets.UTF_8);){
                offers = (Offers)QuestDefs.GSON.fromJson((Reader)r, Offers.class);
            }
            catch (Throwable throwable3) {
                throwable = throwable3;
                throw throwable3;
            }
            if (offers == null || Shop.offers.offers == null) {
                offers = Shop.defaults();
            }
        }
        catch (Exception e) {
            LogManager.getLogger((String)"UndyingArcana-Shop").error("Bad shop.json, using defaults: " + e.getMessage());
            offers = Shop.defaults();
        }
        json = new Gson().toJson((Object)offers);
    }

    public static ItemStack stack(String spec) {
        if (spec.startsWith("arcane:")) {
            return SpellArts.scroll(Integer.parseInt(spec.substring(7).trim()));
        }
        if (spec.startsWith("relic:")) {
            String[] p = spec.split(":");
            for (Relics.Def d : Relics.DEFS) {
                if (!d.id.equals(p[1])) continue;
                ItemStack s = new ItemStack(Relics.ITEMS[Arrays.asList(Relics.DEFS).indexOf(d)]);
                Gear.setQuality(s, p.length > 2 ? Integer.parseInt(p[2]) : 0);
                return s;
            }
            return ItemStack.EMPTY;
        }
        if (spec.startsWith("manual:")) {
            return Martial.manual(Integer.parseInt(spec.substring(7).trim()));
        }
        if (spec.startsWith("gatekey:")) {
            return GateBlocks.Key.of(Integer.parseInt(spec.substring(8).trim()));
        }
        if (spec.startsWith("scroll:")) {
            String[] p = spec.split(":");
            return Jewelry.ItemEnchantScroll.of(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
        }
        if (spec.startsWith("enchbook:")) {
            String[] p = spec.split(":");
            int idx = p.length > 1 ? Integer.parseInt(p[1].trim()) : 0;
            int lv = p.length > 2 ? Integer.parseInt(p[2].trim()) : 1;
            return ArcaneEnchants.bookOf(idx, lv);
        }
        return Quests.parseStack(spec);
    }

    public static void buy(EntityPlayerMP p, int index, int times) {
        if (!Stats.on(p.world) || p.isDead || p.isSpectator() || !UABlock.near(p, ModItems.EXCHANGE, 8) || index < 0 || index >= Shop.offers.offers.size()) {
            return;
        }
        Offer o = Shop.offers.offers.get(index);
        int cost = RelicFx.price(p, o.price * (times = Math.max(1, Math.min(16, times))));
        if (!Coins.spend(p, cost)) {
            p.sendMessage(new TextComponentString("\u00a7cYou need " + cost + " Soul Coins."));
            return;
        }
        for (int i = 0; i < times; ++i) {
            ItemStack s = Shop.stack(o.item);
            if (p.inventory.addItemStackToInventory(s) || s.isEmpty()) continue;
            p.dropItem(s, false);
        }
        p.inventoryContainer.detectAndSendChanges();
        Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:entity.villager.yes", 0.8f, 1.0f);
        Econ.sendState(p);
    }

    public static class Offers {
        public List<Offer> offers = new ArrayList<Offer>();
    }

    public static class Offer {
        public String item = "";
        public int price = 1;
    }
}

