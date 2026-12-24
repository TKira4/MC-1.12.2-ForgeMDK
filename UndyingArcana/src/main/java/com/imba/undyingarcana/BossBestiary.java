package com.imba.undyingarcana;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * Authoritative metadata and per-player kill tracking for all 12 Undying Arcana bosses.
 * Powers both GuiBestiary (in the Character Hub) and JEIPluginUA (Boss Summoning & Drops category).
 */
@Mod.EventBusSubscriber(modid = UndyingArcana.MODID)
public final class BossBestiary {
    private static final String TAG_KEY = "ua_bestiary";

    public static final class Entry {
        public final String id;
        public final String name;
        public final String title;
        public final String tier;
        public final int element;
        public final String elementName;
        public final int baseHp;
        public final int baseDmg;
        public final String sigilId;
        public final String summonWhere;
        public final String summonRecipe;
        public final String tip1;
        public final String tip2;
        public final String[] drops;

        Entry(String id, String name, String title, String tier, int element, String elementName,
              int baseHp, int baseDmg, String sigilId, String summonWhere, String summonRecipe,
              String tip1, String tip2, String... drops) {
            this.id = id;
            this.name = name;
            this.title = title;
            this.tier = tier;
            this.element = element;
            this.elementName = elementName;
            this.baseHp = baseHp;
            this.baseDmg = baseDmg;
            this.sigilId = sigilId;
            this.summonWhere = summonWhere;
            this.summonRecipe = summonRecipe;
            this.tip1 = tip1;
            this.tip2 = tip2;
            this.drops = drops;
        }
    }

    public static final List<Entry> ALL;

    static {
        List<Entry> list = new ArrayList<Entry>();
        list.add(new Entry(
                "plague_mother", "Plague Mother", "Blighted Broodmother", "Early Boss",
                Fx.POISON, "Poison", 380, 10, "undyingarcana:sigil_plague_mother",
                "Use Plague Sigil in a Swamp biome (or find naturally in Swamps).",
                "3 Relic Shards + 2 Slimeballs + Spider Eye + Rotten Flesh",
                "Clears swarms first — she heals from lingering toxic clouds.",
                "Parry her lunge swings (3 parries break posture for +45% dmg).",
                "undyingarcana:mythic_core", "undyingarcana:relic_shard", "undyingarcana:blueprint_venomstring", "minecraft:diamond"
        ));
        list.add(new Entry(
                "bone_colossus", "Bone Colossus", "Titan of the Dunes", "Early Boss",
                Fx.EARTH, "Earth", 450, 15, "undyingarcana:sigil_bone_colossus",
                "Use Bone Sigil in a Desert or Mesa biome.",
                "3 Relic Shards + 2 Bone Blocks + Bone + Sand",
                "Heavy slow cleaves are prime Parry targets; dodge red ground slams.",
                "Watch the 50% Phase II shockwave ring — jump or dash sideways.",
                "undyingarcana:mythic_core", "undyingarcana:relic_shard", "undyingarcana:blueprint_earthbreaker", "minecraft:diamond"
        ));
        list.add(new Entry(
                "frost_lich", "Frost Lich", "Sovereign of Permafrost", "Mid Boss",
                Fx.ICE, "Frost", 320, 11, "undyingarcana:sigil_frost_lich",
                "Use Frost Sigil in any Snowy / Cold biome.",
                "3 Relic Shards + 2 Packed Ice + Snowball + Iron Ingot",
                "Parry incoming frost bolts to deflect them back for burst damage.",
                "Stay mobile during blizzard rings; Fire weapons & spells excel.",
                "undyingarcana:mythic_core", "undyingarcana:relic_shard", "undyingarcana:blueprint_frostfang", "undyingarcana:blueprint_glacier"
        ));
        list.add(new Entry(
                "mirror_lich", "Mirror Lich", "Reflection of the Weaver", "Mid Boss",
                Fx.ARCANE, "Arcane", 340, 11, "undyingarcana:sigil_mirror_lich",
                "Use Mirror Sigil at night after casting one Grimoire spell 20+ times.",
                "3 Relic Shards + 2 Glass + Ender Pearl + Glowstone Dust",
                "Copies your most-cast woven spell — diversify your spells or deflect!",
                "Drops rare Arcane Scrolls to unlock higher Spell Art ranks.",
                "undyingarcana:mythic_core", "undyingarcana:relic_shard", "undyingarcana:arcane_scroll", "undyingarcana:blueprint_archon"
        ));
        list.add(new Entry(
                "crimson_matriarch", "Crimson Matriarch", "Mistress of the Blood Moon", "Mid Boss",
                Fx.BLOOD, "Blood", 380, 13, "undyingarcana:sigil_crimson_matriarch",
                "Use Crimson Sigil at night in a Forest biome.",
                "4 Relic Shards + Redstone Block + Nether Wart + Ghast Tear + Gold Ingot",
                "Avoid feeding her lifesteal combos — dodge red dashes cleanly.",
                "Interrupt her Phase II Blood Domain with your own Domain clash!",
                "undyingarcana:mythic_core", "undyingarcana:relic_shard", "undyingarcana:blueprint_bloodthirst", "minecraft:diamond"
        ));
        list.add(new Entry(
                "infernal_brute", "Infernal Brute", "Ashen Juggernaut", "High Boss",
                Fx.FIRE, "Fire", 400, 14, "undyingarcana:sigil_infernal_brute",
                "Use Infernal Sigil in The Nether.",
                "4 Relic Shards + 2 Blaze Rods + Magma Cream + Nether Wart",
                "Bring Fire Resistance or Frost counters; melee hits ignite you.",
                "Punish recovery frames after his magma leap and crimson slams.",
                "undyingarcana:mythic_core", "undyingarcana:relic_shard", "undyingarcana:blueprint_phoenix", "undyingarcana:blueprint_dragons_roar"
        ));
        list.add(new Entry(
                "gale_sovereign", "Gale Sovereign", "Emperor of the High Winds", "High Boss",
                Fx.WIND, "Wind", 400, 13, "undyingarcana:sigil_gale_sovereign",
                "Use Gale Sigil at high altitude (Y 90 or above).",
                "4 Relic Shards + 2 Feathers + Ender Pearl + Emerald",
                "Fight away from cliff edges — wind gusts launch you skyward.",
                "Ranged skills, bows, or gap-closers keep pressure during updrafts.",
                "undyingarcana:mythic_core", "undyingarcana:relic_shard", "undyingarcana:blueprint_windpiercer", "minecraft:diamond"
        ));
        list.add(new Entry(
                "thunder_warden", "Thunder Warden", "Sentinel of the Storm", "High Boss",
                Fx.LIGHTNING_E, "Lightning", 420, 14, "undyingarcana:sigil_thunder_warden",
                "Use Thunder Sigil in Mountains / Extreme Hills (or Y 100+).",
                "4 Relic Shards + Redstone Block + Glowstone + Gold Ingot + Iron Ingot",
                "Move out of crackling ground markers before lightning pillars drop.",
                "Parry his weapon strikes to build Stagger rapidly in Phase I.",
                "undyingarcana:mythic_core", "undyingarcana:relic_shard", "undyingarcana:blueprint_stormcaller", "undyingarcana:blueprint_thunderstring"
        ));
        list.add(new Entry(
                "fallen_seraph", "Fallen Seraph", "Herald of Broken Dawn", "High Boss",
                Fx.HOLY, "Holy", 440, 14, "undyingarcana:sigil_fallen_seraph",
                "Use Seraph Sigil under the open sky during daytime.",
                "4 Relic Shards + Gold Block + Glowstone + Feather + Golden Apple",
                "Golden beams track slowly — circle tightly and dodge red pillars.",
                "Save Weapon Ultimate or Domain Expansion for Phase II burst.",
                "undyingarcana:mythic_core", "undyingarcana:relic_shard", "undyingarcana:blueprint_seraph", "undyingarcana:blueprint_dawnbreaker"
        ));
        list.add(new Entry(
                "void_stalker", "Void Stalker", "Riftborn Executioner", "Endgame Boss",
                Fx.SHADOW, "Shadow", 360, 12, "undyingarcana:sigil_void_stalker",
                "Use Void Sigil in The End (or deep underground below Y 20).",
                "5 Relic Shards + 2 Ender Pearls + Obsidian + Eye of Ender",
                "Teleports behind you and inflicts Blindness — use Target Lock-On!",
                "Time your Parry on the blink strike to stagger him immediately.",
                "undyingarcana:mythic_core", "undyingarcana:relic_shard", "undyingarcana:blueprint_shadowfang", "undyingarcana:blueprint_starfall"
        ));
        list.add(new Entry(
                "undying_king", "Undying King", "Sovereign of the Undying Arcana", "Final Boss",
                Fx.NECRO, "Necro", 900, 16, "undyingarcana:sigil_undying_king",
                "Use Crown of the Undying at night anywhere in the Overworld.",
                "3x3 Grid: Mythic Cores + Gold Block + Relic Shards + Nether Star",
                "Multi-phase endurance fight with Domain Expansion & undead legions.",
                "Clash his Domain with yours to shatter it (+25% dmg & 3s stun)!",
                "undyingarcana:mythic_core", "minecraft:nether_star", "undyingarcana:relic_shard", "undyingarcana:blueprint_gravewarden"
        ));
        list.add(new Entry(
                "astral_calamity", "Astral Calamity", "Sovereign Beyond the Stars", "Superboss",
                Fx.ARCANE, "Astral", 1400, 20, "undyingarcana:sigil_astral_calamity",
                "Use Astral Calamity Sigil at night under the open Overworld sky.",
                "3x3 Grid: 4 Mythic Cores + End Crystal + 2 Relic Shards + Nether Star + Abyssal Key",
                "3-phase Superboss: dodge Gravity Singularity pulls, Triple Beams & Phase III Starstorm!",
                "Stack Alchemical Elixirs & Awakened Relics — drops Calamity Essence for Tier II Transcendence.",
                "undyingarcana:calamity_essence", "undyingarcana:mythic_core", "undyingarcana:abyssal_key", "minecraft:nether_star"
        ));
        list.add(new Entry(
                "zombie_warlord", "Zombie Warlord", "Blood Moon Commander", "Horde Boss",
                Fx.BLOOD, "Blood", 300, 10, "",
                "Spawns during Blood Moon nights and high-threat zombie sieges (Tiers I–IV).",
                "No Sigil — naturally leads Blood Moon assaults.",
                "Parry his heavy sword swings to trigger a massive slow/stagger window.",
                "Eliminating the Warlord breaks Blood Moon pressure & grants rich loot.",
                "undyingarcana:soul_coin", "undyingarcana:relic_shard", "minecraft:iron_sword", "minecraft:diamond"
        ));
        ALL = Collections.unmodifiableList(list);
    }

    private BossBestiary() {
    }

    public static Entry byId(String id) {
        if (id == null) return null;
        for (Entry e : ALL) {
            if (e.id.equals(id)) return e;
        }
        return null;
    }

    public static ItemStack stackOf(String id, int count) {
        if (id == null || id.isEmpty()) {
            return new ItemStack(Items.SKULL, 1, 2);
        }
        Item it = Item.getByNameOrId(id);
        return it == null ? new ItemStack(Items.SKULL, 1, 2) : new ItemStack(it, Math.max(1, count));
    }

    private static NBTTagCompound data(EntityPlayer p) {
        NBTTagCompound root = p.getEntityData();
        NBTTagCompound pers = root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        root.setTag(EntityPlayer.PERSISTED_NBT_TAG, pers);
        NBTTagCompound best = pers.getCompoundTag(TAG_KEY);
        pers.setTag(TAG_KEY, best);
        return best;
    }

    public static int kills(EntityPlayer p, String bossId) {
        return data(p).getInteger(bossId);
    }

    public static int uniqueDefeated(EntityPlayer p) {
        NBTTagCompound b = data(p);
        int n = 0;
        for (Entry e : ALL) {
            if (b.getInteger(e.id) > 0) n++;
        }
        return n;
    }

    public static int totalKills(EntityPlayer p) {
        if (p == null) return 0;
        NBTTagCompound b = data(p);
        int sum = 0;
        for (Entry e : ALL) {
            sum += Math.max(0, b.getInteger(e.id));
        }
        return sum;
    }

    public static void sync(EntityPlayerMP p) {
        if (p == null || p.world.isRemote) return;
        NBTTagCompound b = data(p);
        JsonObject o = new JsonObject();
        for (Entry e : ALL) {
            int k = b.getInteger(e.id);
            if (k > 0) {
                o.addProperty(e.id, k);
            }
        }
        String bound = BossEchoes.boundBoss(p);
        if (!bound.isEmpty()) {
            o.addProperty("_bound", bound);
        }
        SkillNet.NET.sendTo(new SkillNet.MsgBestiary(o.toString()), p);
    }

    static void credit(EntityPlayerMP p, String bossId) {
        Entry entry = byId(bossId);
        if (entry == null) return;
        NBTTagCompound b = data(p);
        int prev = b.getInteger(bossId);
        b.setInteger(bossId, prev + 1);
        sync(p);
        if (Story.KING.equals(bossId)) {
            Story.kingFell(p);
        } else if (Story.LENDER.equals(bossId)) {
            Story.lenderFell(p);
        }
        if (prev == 0) {
            Story.fell(p, bossId);
            int count = uniqueDefeated(p);
            p.sendMessage(new TextComponentString("\u00a76\u2726 Bestiary Unlocked: \u00a7e" + entry.name
                    + " \u00a77(" + count + "/" + ALL.size() + " Bosses Slain)"));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead == null || dead.world.isRemote) return;
        String bossId = null;
        if (dead instanceof EntityLSBoss) {
            EntityLSBoss b = (EntityLSBoss) dead;
            if (b.isLesser()) return;
            bossId = b.bossId();
        } else if (dead instanceof EntityZombieWarlord || dead.getTags().contains("ua_warlord")) {
            bossId = "zombie_warlord";
        }
        if (bossId == null) return;

        Entity killer = e.getSource() != null ? e.getSource().getTrueSource() : null;
        java.util.Set<java.util.UUID> credited = new java.util.HashSet<java.util.UUID>();
        if (killer instanceof EntityPlayerMP) {
            EntityPlayerMP kp = (EntityPlayerMP) killer;
            credited.add(kp.getUniqueID());
            credit(kp, bossId);
        }
        for (EntityPlayer p : dead.world.getEntitiesWithinAABB(EntityPlayer.class, dead.getEntityBoundingBox().grow(48.0))) {
            if (p instanceof EntityPlayerMP && credited.add(p.getUniqueID())) {
                credit((EntityPlayerMP) p, bossId);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP) {
            sync((EntityPlayerMP) e.player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.player instanceof EntityPlayerMP) {
            sync((EntityPlayerMP) e.player);
        }
    }
}
