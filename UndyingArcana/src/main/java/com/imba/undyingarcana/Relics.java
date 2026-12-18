/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Catalyst;
import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.EntityUAZombie;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.Martial;
import com.imba.undyingarcana.Pierce;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.RelicClient;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.UndyingArcana;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Relics {
    public static final int CIRCLET = 0;
    public static final int EARRING = 1;
    public static final int AMULET = 2;
    public static final int CLOAK = 3;
    public static final int BELT = 4;
    public static final int BRACERS = 5;
    public static final int GLOVES = 6;
    public static final int ANKLET = 7;
    public static final int SIGIL = 8;
    public static final int RING = 9;
    public static final int TRINKET = 10;
    public static final int CHARM = 11;
    public static final int RELIC = 12;
    public static final int LOCK = 13;
    public static final String[] KIND = new String[]{"circlet", "earring", "amulet", "cloak", "belt", "bracers", "gloves", "anklet", "sigil", "ring", "trinket", "charm", "relic", "lock"};
    public static final String[] KIND_NAME = new String[]{"Circlet", "Earring", "Amulet", "Cloak", "Belt", "Bracers", "Gloves", "Anklet", "Sigil", "Ring", "Trinket", "Charm", "Active Relic"};
    public static final int SLOTS = 18;
    public static final int FIRST = 46;
    public static final int[] SLOT_KIND = new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 9, 10, 11, 11, 11, 12, 12, 10};
    public static final int[] SLOT_LEVEL = new int[]{0, 15, 0, 0, 0, 30, 0, 0, 40, 0, 20, 0, 0, 25, 50, 0, 60, 35};
    public static final int ACTIVE_1 = 15;
    public static final int ACTIVE_2 = 16;
    public static final int PYRO = 0;
    public static final int WARDEN = 1;
    public static final int DUELIST = 2;
    public static final String[] SET = new String[]{"Pyromancer", "Warden", "Duelist", "Bounty Hunter", "Clan Guard", "Legend of the Dead", "Stormbringer", "Nightstalker", "Frostborn", "Ranger", "Berserker", "Tidecaller", "Delver", "Sunforged", "Wanderer", "Archmage", "Pact of Ruin"};
    /** Set bonuses at 2, 3 and (where present) 4 pieces. */
    public static final String[][] SET_BONUS = new String[][]{
        {"Fire spells +10%", "Immune to fire", "Inferno Relic recharges 40% faster"},
        {"+6 Defense", "+14 more Defense", "Bulwark Relic lasts 10 s"},
        {"Stamina regenerates 50% faster", "Weapon skills +10% damage", "Critical hits cut weapon skill cooldowns by 1 s"},
        {"+10% Soul Coins", "+20% damage to bandits and factions", "+25% coins from bosses, who drop an extra Relic Shard"},
        {"You and allies within 12 blocks regenerate", "In your base: no knockback, +4 armor", "Your Shrine takes 30% less damage while you are near it"},
        {"+15% damage to undead", "Common undead back off while you are above half health"},
        {"Lightning spells +15%", "Hits: +10% chance to call lightning", "Immune to lightning, Speed I in the rain, Stormcaller recharges 30% faster"},
        {"+10% damage at night", "Invisible while sneaking at night", "Kills at night restore 20 stamina, Smoke Bomb recharges 50% faster"},
        {"Your slows last 50% longer", "+20% damage to slowed enemies", "Immune to cold, Frost Nova lasts twice as long"},
        {"Ranged attacks +10% damage", "+15% ranged damage beyond 12 blocks", "30% chance to save ammo, ranged hits grant Speed I"},
        {"Below half health: 5% lifesteal", "Kills cut Blood Pact's cooldown by 10 s", "Below 35% health: +20% attack speed, immune to Slowness"},
        {"+30% speed in water", "Heal 2 every 10 s in water or rain", "+20% damage in water or rain"},
        {"+20% mining speed", "25% of ores drop already smelted"},
        {"+10% damage and heal 1 every 10 s by day", "Hits set undead on fire by day", "Sanctuary Relic heals 50%"},
        {"Thirst drains 20% slower", "Step up full blocks, sprinting is free out of combat", "Windstep Relic recharges 50% faster"},
        {"+60 max mana", "Spell hits restore 5 mana", "Hourglass Relic recharges 40% faster"},
        {"Curse downsides 25% weaker", "+4% damage per cursed relic worn", "+20% damage, but healing -30%"}};
    public static final int CIRCLET_RINGS = 0;
    public static final int SAGE_DIADEM = 1;
    public static final int CROWN_EMBERS = 2;
    public static final int WHISPER_EARRING = 3;
    public static final int HUNTER_EARRING = 4;
    public static final int AMULET_AWAKENED = 5;
    public static final int AMULET_FUSION = 6;
    public static final int PHOENIX = 7;
    public static final int UNDYING = 8;
    public static final int HEARTH_CLOAK = 9;
    public static final int FROST_CLOAK = 10;
    public static final int SHADOW_CLOAK = 11;
    public static final int WIND_CLOAK = 12;
    public static final int WATERSKIN_BELT = 13;
    public static final int PROVISIONER_BELT = 14;
    public static final int CHAMPION_BELT = 15;
    public static final int DUELIST_BRACERS = 16;
    public static final int IRON_BRACERS = 17;
    public static final int SWIFT_GLOVES = 18;
    public static final int MIGHT_GLOVES = 19;
    public static final int SPELLWEAVER_GLOVES = 20;
    public static final int STEP_ANKLET = 21;
    public static final int LEAPER_ANKLET = 22;
    public static final int SIGIL_FIRST = 23;
    public static final int SIGIL_AWAKENING = 31;
    public static final int RING_FIRST = 32;
    public static final int LUCKY_COIN = 38;
    public static final int POCKET_WATCH = 39;
    public static final int MINER_LANTERN = 40;
    public static final int MAGNET_STONE = 41;
    public static final int CHARM_FIREPROOF = 42;
    public static final int CHARM_ANTIDOTE = 43;
    public static final int CHARM_ANCHOR = 44;
    public static final int CHARM_CLARITY = 45;
    public static final int CHARM_LIFELINE = 46;
    public static final int ACTIVE_FIRST = 47;
    public static final int STORM = 47;
    public static final int SANCTUARY = 48;
    public static final int HOURGLASS = 49;
    public static final int VOID = 50;
    public static final int WINDSTEP = 51;
    public static final int WELLSPRING = 52;
    public static final Def[] DEFS;
    public static final Item[] ITEMS;
    private static final float[] QMUL;
    private static final Set<UUID> DIRTY;
    public static int clientMask;
    private static final Map<UUID, boolean[]> HAS;
    private static final Map<UUID, int[]> SETS;
    private static final UUID KB_ID;

    private static Def d(String id, String name, int kind, int stat, float scale, String desc) {
        return new Def(id, name, kind, stat, -1, scale, -1, -1, 0, desc);
    }

    private static Def set(Def x, int set) {
        x.set = set;
        return x;
    }

    private static Def two(Def x, int stat2) {
        x.stat2 = stat2;
        return x;
    }

    /** Adds effect triples (type, condition, value), see RelicFx. */
    private static Def fx(Def x, int... t) {
        int[] f = java.util.Arrays.copyOf(x.fx, x.fx.length + t.length);
        System.arraycopy(t, 0, f, x.fx.length, t.length);
        x.fx = f;
        return x;
    }

    private static Def cursed(Def x) {
        x.cursed = true;
        return x;
    }

    /** Legendary: never sold or rolled at random, drops only from its source (RelicFx.dropKey). */
    private static Def legend(Def x, String from, float chance) {
        x.legend = true;
        x.dropFrom = from;
        x.dropChance = chance;
        return x;
    }

    /** Where a legendary relic comes from, for tooltips and the guide. */
    public static String sourceName(String key) {
        switch (key) {
            case "e:bone_colossus": return "dropped by the Bone Colossus";
            case "e:frost_lich": return "dropped by the Frost Lich";
            case "e:infernal_brute": return "dropped by the Infernal Brute";
            case "e:plague_mother": return "dropped by the Plague Mother";
            case "e:thunder_warden": return "dropped by the Thunder Warden";
            case "e:void_stalker": return "dropped by the Void Stalker";
            case "king": return "dropped by the Undying King";
            case "e:astral_calamity": return "dropped by the Astral Calamity or crafted with Calamity Essence";
            case "e:mirror_lich": return "dropped by the Mirror Lich";
            case "e:crimson_matriarch": return "dropped by the Crimson Matriarch";
            case "e:gale_sovereign": return "dropped by the Gale Sovereign";
            case "e:fallen_seraph": return "dropped by the Fallen Seraph";
            case "fb:0": return "dropped by the High Priest of the Undying";
            case "fb:1": return "dropped by the Bone Legate";
            case "fb:2": return "dropped by the Alpha Ravager";
            case "fb:3": return "dropped by the Archmage Renegade";
            case "wraith": return "rarely dropped by Wraiths";
            case "deep": return "rarely dropped by Deep Burrowers";
            case "wl:low": return "dropped by Warlords (tier 1-3)";
            case "wl:high": return "dropped by Warlords (tier 4+)";
            case "chief": return "dropped by Bandit Chiefs";
            case "bloodmoon": return "dropped by elites during a Blood Moon";
            case "adept": return "dropped by Arcanist Adepts";
            default: return "dropped by a rare foe";
        }
    }

    /** A random relic that may be sold or found (no legendaries). */
    public static Def shopDef(Random r) {
        for (int tries = 0; tries < 64; ++tries) {
            Def x = DEFS[r.nextInt(DEFS.length)];
            if (!x.legend) {
                return x;
            }
        }
        return DEFS[0];
    }

    private static Def active(String id, String name, int cdSeconds, String desc) {
        return new Def(id, name, 12, -1, -1, 0.0f, -1, -1, cdSeconds * 20, desc);
    }

    private Relics() {
    }

    public static void register(List<Item> all) {
        for (int i = 0; i < DEFS.length; ++i) {
            ItemRelic it = new ItemRelic(i);
            it.setRegistryName("undyingarcana", Relics.DEFS[i].id);
            it.setUnlocalizedName("undyingarcana.relic");
            it.setCreativeTab(UndyingArcana.TAB);
            it.setMaxStackSize(1);
            Relics.ITEMS[i] = it;
            all.add(it);
        }
    }

    public static int defOf(ItemStack s) {
        return !s.isEmpty() && s.getItem() instanceof ItemRelic ? ((ItemRelic)s.getItem()).def : -1;
    }

    public static boolean isRelic(ItemStack s) {
        return Relics.defOf(s) >= 0;
    }

    public static String kindName(int def) {
        return KIND_NAME[Relics.DEFS[def].kind];
    }

    public static List<Integer> sameKind(int def) {
        ArrayList<Integer> out = new ArrayList<Integer>();
        for (int i = 0; i < DEFS.length; ++i) {
            if (i == def || Relics.DEFS[i].kind != Relics.DEFS[def].kind) continue;
            out.add(i);
        }
        return out;
    }

    public static ItemStack random(Random r) {
        Def x = Relics.shopDef(r);
        return new ItemStack(ITEMS[java.util.Arrays.asList(DEFS).indexOf(x)]);
    }

    public static void baseStats(ItemStack s, float[] out) {
        int i = Relics.defOf(s);
        if (i < 0) {
            return;
        }
        Def x = DEFS[i];
        int aw = RelicAltar.relicAwakenTier(s);
        float awMul = aw >= 2 ? 1.55f : (aw == 1 ? 1.25f : 1.0f);
        float v = Math.round(x.scale * QMUL[Gear.quality(s)] * awMul);
        if (x.stat >= 0) {
            int n = x.stat;
            out[n] = out[n] + v;
        }
        if (x.stat2 >= 0) {
            int n = x.stat2;
            out[n] = out[n] + v;
        }
    }

    public static boolean open(EntityPlayer p, int slot) {
        return !Stats.on(p.world) || Stats.level(p) >= SLOT_LEVEL[slot];
    }

    public static int openMask(EntityPlayer p) {
        int m = 0;
        for (int i = 0; i < 18; ++i) {
            if (!Relics.open(p, i)) continue;
            m |= 1 << i;
        }
        return m;
    }

    public static Inv inv(EntityPlayer p) {
        Container c = p.inventoryContainer;
        if (c != null && c.inventorySlots.size() > 46 && c.inventorySlots.get(46) instanceof RelicSlot) {
            return (Inv)((Slot)c.inventorySlots.get((int)46)).inventory;
        }
        return Relics.fresh(p);
    }

    private static Inv fresh(EntityPlayer p) {
        Inv v = new Inv(p);
        if (!p.world.isRemote) {
            Relics.load(p, v);
        }
        return v;
    }

    private static void load(EntityPlayer p, Inv v) {
        v.loading = true;
        NBTTagList l = Stats.data(p).getTagList("relics", 10);
        for (int i = 0; i < l.tagCount(); ++i) {
            NBTTagCompound c = l.getCompoundTagAt(i);
            int s = c.getInteger("s");
            if (s < 0 || s >= 18) continue;
            v.setInventorySlotContents(s, new ItemStack(c.getCompoundTag("i")));
        }
        v.loading = false;
    }

    private static void save(EntityPlayer p, Inv v) {
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < 18; ++i) {
            ItemStack s = v.getStackInSlot(i);
            if (s.isEmpty()) continue;
            NBTTagCompound c = new NBTTagCompound();
            c.setInteger("s", i);
            c.setTag("i", s.writeToNBT(new NBTTagCompound()));
            l.appendTag(c);
        }
        Stats.data(p).setTag("relics", l);
    }

    public static List<ItemStack> equipped(EntityPlayer p) {
        ArrayList<ItemStack> out = new ArrayList<ItemStack>();
        Inv v = Relics.inv(p);
        for (int i = 0; i < 18; ++i) {
            ItemStack s = v.getStackInSlot(i);
            if (s.isEmpty()) continue;
            out.add(s);
        }
        return out;
    }

    static void inject(EntityPlayer p) {
        Container c = p.inventoryContainer;
        if (c == null || c.inventorySlots.size() != 46) {
            return;
        }
        Inv v = Relics.fresh(p);
        for (int i = 0; i < 18; ++i) {
            RelicSlot s = new RelicSlot(v, i, p);
            s.slotNumber = c.inventorySlots.size();
            c.inventorySlots.add(s);
            c.inventoryItemStacks.add(ItemStack.EMPTY);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onJoin(EntityJoinWorldEvent e) {
        if (e.getEntity() instanceof EntityPlayer) {
            Relics.inject((EntityPlayer)e.getEntity());
        }
    }

    public static boolean equip(EntityPlayer p, ItemStack s) {
        int d = Relics.defOf(s);
        if (d < 0) {
            return false;
        }
        Inv v = Relics.inv(p);
        boolean anyKind = false;
        for (int i = 0; i < 18; ++i) {
            if (SLOT_KIND[i] != Relics.DEFS[d].kind) continue;
            anyKind = true;
            if (!Relics.open(p, i) || !v.getStackInSlot(i).isEmpty()) continue;
            v.setInventorySlotContents(i, s.splitStack(1));
            return true;
        }
        if (anyKind) {
            p.sendStatusMessage(new TextComponentString("\u00a77No free " + KIND_NAME[Relics.DEFS[d].kind] + " slot (E)."), true);
        }
        return false;
    }

    @SubscribeEvent
    public static void onDrops(PlayerDropsEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p.world.isRemote || p.world.getGameRules().getBoolean("keepInventory") || Stats.data(p).getBoolean("ward_now")) {
            return;
        }
        Inv v = Relics.inv(p);
        for (int i = 0; i < 18; ++i) {
            ItemStack s = v.removeStackFromSlot(i);
            if (s.isEmpty()) continue;
            EntityItem it = new EntityItem(p.world, p.posX, p.posY + (double)p.getEyeHeight(), p.posZ, s);
            it.setPickupDelay(40);
            e.getDrops().add(it);
        }
        Relics.save(p, v);
    }

    static void recompute(EntityPlayer p, float[] gear) {
        boolean[] h = new boolean[DEFS.length];
        int[] sets = new int[SET.length];
        HashSet<Integer> seen = new HashSet<Integer>();
        int awHp = 0;
        int awMana = 0;
        int awDmg = 0;
        int awCritPts = 0;
        for (ItemStack s : Relics.equipped(p)) {
            int d = Relics.defOf(s);
            if (d < 0) continue;
            h[d] = true;
            int aw = RelicAltar.relicAwakenTier(s);
            if (aw == 1) {
                awHp += 4;
                awMana += 25;
                awDmg += 3;
            } else if (aw >= 2) {
                awHp += 8;
                awMana += 60;
                awDmg += 7;
                awCritPts += 10; // 10 crit stat pts = +5% crit chance (0.005f * stat[8])
            }
            if (Relics.DEFS[d].set < 0 || !seen.add(d)) continue;
            int n = Relics.DEFS[d].set;
            sets[n] = sets[n] + 1;
        }
        awHp = Math.min(24, awHp);
        awMana = Math.min(180, awMana);
        awDmg = Math.min(25, awDmg);
        awCritPts = Math.min(30, awCritPts); // cap +15% crit chance across all awakened relics
        if (awCritPts > 0) {
            gear[8] = gear[8] + (float) awCritPts;
        }
        if (sets[1] >= 2) {
            gear[1] = gear[1] + 6.0f;
        }
        if (sets[1] >= 3) {
            gear[1] = gear[1] + 14.0f;
        }
        HAS.put(p.getUniqueID(), h);
        SETS.put(p.getUniqueID(), sets);
        RelicFx.rebuild(p, h, sets, awHp, awMana, awDmg);
    }

    public static boolean has(EntityPlayer p, int def) {
        boolean[] h = HAS.get(p.getUniqueID());
        if (h == null) {
            Gear.recompute(p);
            h = HAS.get(p.getUniqueID());
        }
        return h != null && h[def];
    }

    public static int set(EntityPlayer p, int set) {
        int[] s = SETS.get(p.getUniqueID());
        return s == null ? 0 : s[set];
    }

    public static float elementMult(EntityPlayer p, int el) {
        if (el < 0 || el >= 8) {
            return 1.0f;
        }
        float m = 1.0f;
        if (Relics.has(p, 23 + el)) {
            m *= 1.15f;
        }
        if (el == 2 && Relics.set(p, RelicFx.STORM) >= 2) {
            m *= 1.15f;
        }
        if (el == 0) {
            if (Relics.has(p, 2)) {
                m *= 1.15f;
            }
            if (Relics.set(p, 0) >= 2) {
                m *= 1.1f;
            }
        }
        return m;
    }

    public static int maxRings(EntityPlayer p, int graphRings) {
        if (graphRings <= 0) {
            return 0;
        }
        if (graphRings >= 10) {
            return 10;
        }
        return Math.min(6, graphRings + (Relics.has(p, 0) ? 1 : 0) + Catalyst.extraRings(p));
    }

    public static int ringTicks(EntityPlayer p) {
        return Math.max(5, Math.round((float)(Relics.has(p, 20) ? 9 : 12) * Catalyst.ringTickMult(p)));
    }

    public static float temperature(EntityPlayer p, float t, float neutral) {
        if (t < neutral && (Relics.has(p, 9) || RelicFx.coldProof(p))) {
            t = Math.min(neutral, t + 4.0f);
        }
        if (t > neutral && Relics.has(p, 10)) {
            t = Math.max(neutral, t - 4.0f);
        }
        return t;
    }

    private static boolean elite(Entity t) {
        return t instanceof EntityLSBoss || t.getTags().contains("ua_warlord") || Affixes.isElite(t);
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        if (src instanceof EntityPlayer && src != t) {
            boolean melee;
            EntityPlayer p = (EntityPlayer)src;
            boolean bl = melee = e.getSource().getImmediateSource() == p && !Pierce.isMagic(e.getSource());
            if (Relics.has(p, 4) && Relics.elite(t)) {
                e.setAmount(e.getAmount() * 1.2f);
            }
            if (melee && Relics.has(p, 19)) {
                e.setAmount(e.getAmount() * 1.08f);
            }
            if (melee && Relics.has(p, 17) && (p.getHeldItemMainhand().isEmpty() || Martial.isMartial(p.getHeldItemMainhand()))) {
                e.setAmount(e.getAmount() * 1.12f);
            }
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent e) {
        if (e.getEntityLiving() instanceof EntityPlayer && !e.getEntityLiving().world.isRemote) {
            EntityPlayer p = (EntityPlayer)e.getEntityLiving();
            if (Relics.has(p, 12)) {
                e.setDamageMultiplier(e.getDamageMultiplier() * 0.5f);
            }
            if (Relics.has(p, 22)) {
                e.setDamageMultiplier(e.getDamageMultiplier() * 0.5f);
            }
        }
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish e) {
        EntityPlayer p;
        if (e.getEntityLiving() instanceof EntityPlayer && !e.getEntityLiving().world.isRemote && e.getItem().getItem() instanceof ItemFood && Relics.has(p = (EntityPlayer)e.getEntityLiving(), 14)) {
            p.getFoodStats().addStats(2, 0.5f);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent e) {
        Entity src;
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote || !Stats.on(t.world)) {
            return;
        }
        if (t instanceof EntityPlayer && !e.getSource().canHarmInCreative() && Relics.has((EntityPlayer)t, 7)) {
            EntityPlayer p = (EntityPlayer)t;
            NBTTagCompound d = Stats.data(p);
            long now = p.world.getTotalWorldTime();
            if (now >= d.getLong("phoenix")) {
                e.setCanceled(true);
                d.setLong("phoenix", now + 6000L);
                p.setHealth(p.getMaxHealth() * 0.3f);
                p.extinguish();
                for (EntityLivingBase o : SkillShapes.around(p.world, p.posX, p.posY, p.posZ, 5.0)) {
                    if (o == p || !SkillShapes.isTarget(o)) continue;
                    o.setFire(5);
                    o.knockBack(p, 1.2f, p.posX - o.posX, p.posZ - o.posZ);
                }
                Fx.at(p.world, Fx.v(3, 1), 1, p.posX, p.posY + 1.0, p.posZ, 2.0);
                Fx.sound(p, "minecraft:entity.blaze.shoot", 1.0f, 0.7f);
                p.sendStatusMessage(new TextComponentString("\u00a76The Phoenix Amulet saves you!"), true);
                return;
            }
        }
        if ((src = e.getSource().getTrueSource()) instanceof EntityPlayer && src != t && Relics.has((EntityPlayer)src, 8)) {
            ((EntityPlayer)src).heal(2.0f);
        }
    }

    static void keep(EntityPlayer p, Potion potion, int amp) {
        PotionEffect cur = p.getActivePotionEffect(potion);
        if (cur == null || cur.getDuration() < 220) {
            p.addPotionEffect(new PotionEffect(potion, 400, amp, true, false));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        HAS.remove(e.player.getUniqueID());
        SETS.remove(e.player.getUniqueID());
        DIRTY.remove(e.player.getUniqueID());
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload e) {
        if (!e.getWorld().isRemote && e.getWorld().provider.getDimension() == 0) {
            HAS.clear();
            SETS.clear();
            DIRTY.clear();
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || !(p instanceof EntityPlayerMP)) {
            return;
        }
        if (!Stats.on(p.world)) {
            HAS.remove(p.getUniqueID());
            SETS.remove(p.getUniqueID());
            if (p.stepHeight == 1.0f) {
                p.stepHeight = 0.6f;
            }
            Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE), KB_ID, "UA relics", 0.0, 0);
            return;
        }
        if (DIRTY.remove(p.getUniqueID())) {
            Gear.recompute(p);
        }
        if (Relics.has(p, 21) || RelicFx.sum(p, RelicFx.STEP, null) > 0.0f) {
            p.stepHeight = Math.max(p.stepHeight, 1.0f);
        } else if (p.stepHeight == 1.0f) {
            p.stepHeight = 0.6f;
        }
        if (Relics.has(p, 41) && p.ticksExisted % 4 == 0 && !p.isSneaking()) {
            for (EntityItem it : p.world.getEntitiesWithinAABB(EntityItem.class, p.getEntityBoundingBox().grow(6.0))) {
                if (it.isDead || it.cannotPickup()) continue;
                Vec3d d = new Vec3d(p.posX - it.posX, p.posY + 0.5 - it.posY, p.posZ - it.posZ).normalize().scale(0.35);
                it.motionX = d.x;
                it.motionY = d.y;
                it.motionZ = d.z;
            }
        }
        if (p.ticksExisted % 10 != 5) {
            return;
        }
        double kb = (Relics.has(p, 15) ? 0.5 : 0.0) + (Relics.has(p, 44) ? 1.0 : 0.0) + RelicFx.sum(p, RelicFx.KB_RES, null) / 100.0 + (RelicFx.bulwark(p) ? 1.0 : 0.0);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE), KB_ID, "UA relics", Math.min(1.0, kb), 0);
        if (Relics.has(p, 22)) {
            Relics.keep(p, MobEffects.JUMP_BOOST, 0);
        }
        if (Relics.has(p, 40)) {
            Relics.keep(p, MobEffects.NIGHT_VISION, 0);
        }
        if (Relics.has(p, 42) || Relics.set(p, 0) >= 3) {
            Relics.keep(p, MobEffects.FIRE_RESISTANCE, 0);
        }
        if (Relics.has(p, 46)) {
            Relics.keep(p, MobEffects.WATER_BREATHING, 0);
        }
        if (Relics.has(p, 43)) {
            p.removePotionEffect(MobEffects.POISON);
            p.removePotionEffect(MobEffects.WITHER);
        }
        if (Relics.has(p, 45)) {
            p.removePotionEffect(MobEffects.BLINDNESS);
            p.removePotionEffect(MobEffects.NAUSEA);
            p.removePotionEffect(MobEffects.MINING_FATIGUE);
        }
        if (Relics.has(p, 11) && p.isSneaking()) {
            for (EntityLiving m : p.world.getEntitiesWithinAABB(EntityLiving.class, p.getEntityBoundingBox().grow(16.0), x -> x instanceof IMob && x.getAttackTarget() == p)) {
                if (!(p.getRNG().nextFloat() < 0.35f)) continue;
                m.setAttackTarget(null);
            }
        }
    }

    public static long activeLeft(EntityPlayer p, int which) {
        return Math.max(0L, Stats.data(p).getLong("rcd" + which) - p.world.getTotalWorldTime());
    }

    public static int activeTotal(EntityPlayer p, int which) {
        return Math.max(1, Stats.data(p).getInteger("rcdt" + which));
    }

    static void onMessage(EntityPlayerMP p, int op, int n) {
        Slot s;
        ItemStack st;
        if (!Stats.on(p.world) || p.isDead || p.isSpectator()) {
            return;
        }
        if (op == 1) {
            Relics.activate(p, n);
        } else if (op == 0 && p.openContainer == p.inventoryContainer && n >= 9 && n < 46 && Relics.isRelic(st = (s = p.inventoryContainer.getSlot(n)).getStack())) {
            if (!Gear.rolled(st)) {
                Gear.roll(st, p.getRNG(), Stats.stats(p)[6]);
            }
            if (Relics.equip(p, st)) {
                s.onSlotChanged();
                p.inventoryContainer.detectAndSendChanges();
            }
        }
    }

    public static void activate(EntityPlayerMP p, int which) {
        int slot;
        if (which < 0 || which > 1 || p.isDead || p.isSpectator() || !Stats.on(p.world)) {
            return;
        }
        int n = slot = which == 0 ? 15 : 16;
        if (!Relics.open(p, slot)) {
            p.sendStatusMessage(new TextComponentString("\u00a77The second relic slot opens at level " + SLOT_LEVEL[slot] + "."), true);
            return;
        }
        ItemStack s = Relics.inv(p).getStackInSlot(slot);
        int d = Relics.defOf(s);
        if (d < 0 || Relics.DEFS[d].kind != 12) {
            p.sendStatusMessage(new TextComponentString("\u00a77No active relic in that slot (E)."), true);
            return;
        }
        long left = Relics.activeLeft(p, which);
        if (left > 0L && !p.capabilities.isCreativeMode) {
            p.sendStatusMessage(new TextComponentString("\u00a77" + Relics.DEFS[d].name + " ready in " + (left / 20L + 1L) + "s"), true);
            return;
        }
        if (!Relics.fire(p, d)) {
            return;
        }
        int cd = (int)Math.round((double)Relics.DEFS[d].cooldown * Gear.cooldownMult(p) * (double)RelicFx.activeCd(p, d));
        Stats.data(p).setLong("rcd" + which, p.world.getTotalWorldTime() + (long)cd);
        Stats.data(p).setInteger("rcdt" + which, cd);
        Power.sync(p, true);
    }

    private static boolean fire(EntityPlayerMP p, int d) {
        World w = p.world;
        switch (d) {
            case 47: {
                List<EntityLivingBase> l = SkillShapes.around(w, p.posX, p.posY, p.posZ, 16.0);
                l.removeIf(x -> x == p || !SkillShapes.isTarget(x));
                l.sort((a, b) -> Double.compare(a.getDistanceSq(p), b.getDistanceSq(p)));
                if (l.isEmpty()) {
                    p.sendStatusMessage(new TextComponentString("\u00a77No enemies nearby."), true);
                    return false;
                }
                float dmg = 8.0f + 0.15f * (float)Stats.stats(p)[1];
                for (int i = 0; i < Math.min(5, l.size()); ++i) {
                    EntityLivingBase t = l.get(i);
                    w.addWeatherEffect(new EntityLightningBolt(w, t.posX, t.posY, t.posZ, true));
                    t.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)p, (Entity)p), dmg);
                    Fx.at(w, Fx.v(10, 1), 3, t.posX, t.posY + 1.0, t.posZ, 1.2);
                }
                Fx.sound(p, "minecraft:entity.lightning.thunder", 0.8f, 1.2f);
                return true;
            }
            case 48: {
                float share = Relics.set(p, RelicFx.SUN) >= 4 ? 0.5f : 0.3f;
                for (EntityPlayer o : w.getEntitiesWithinAABB(EntityPlayer.class, p.getEntityBoundingBox().grow(8.0, 4.0, 8.0))) {
                    o.heal(o.getMaxHealth() * share);
                    Fx.at(w, Fx.v(6, 3), 12, o.posX, o.posY, o.posZ, 1.0);
                }
                Fx.sound(p, "minecraft:entity.player.levelup", 0.7f, 1.4f);
                return true;
            }
            case 49: {
                SkillServer.reduceCooldown(p, -1, 72000);
                Magic.resetCooldowns(p);
                Fx.at(w, Fx.v(3, 3), 8, p.posX, p.posY + 1.0, p.posZ, 1.5);
                Fx.sound(p, "minecraft:block.portal.trigger", 0.4f, 1.8f);
                return true;
            }
            case 50: {
                int n = 0;
                for (EntityLivingBase t : SkillShapes.around(w, p.posX, p.posY, p.posZ, 10.0)) {
                    if (t == p || !SkillShapes.isTarget(t)) continue;
                    SkillShapes.pull(t, p.posX, p.posZ, 1.4);
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 80, 1));
                    ++n;
                }
                if (n == 0) {
                    p.sendStatusMessage(new TextComponentString("\u00a77No enemies nearby."), true);
                    return false;
                }
                Fx.at(w, Fx.v(3, 2), 10, p.posX, p.posY + 1.0, p.posZ, 2.0);
                Fx.sound(p, "minecraft:entity.endermen.teleport", 0.8f, 0.6f);
                return true;
            }
            case 51: {
                Vec3d look = p.getLookVec();
                Vec3d dir = new Vec3d(look.x, 0.0, look.z).normalize();
                p.motionX = dir.x * 2.2;
                p.motionZ = dir.z * 2.2;
                p.motionY = 0.25;
                p.velocityChanged = true;
                p.fallDistance = 0.0f;
                p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 100, 1));
                Fx.at(w, Fx.v(2, 1), 11, p.posX, p.posY + 0.2, p.posZ, 1.2);
                Fx.sound(p, "minecraft:entity.enderdragon.flap", 0.6f, 1.5f);
                return true;
            }
            case 52: {
                Power.setMana(p, Power.maxMana(p));
                Power.setFocus(p, Power.maxFocus(p));
                Fx.at(w, Fx.v(6, 4), 2, p.posX, p.posY, p.posZ, 1.2);
                Fx.sound(p, "minecraft:item.bucket.fill", 0.8f, 1.3f);
                return true;
            }
        }
        return RelicFx.fire(p, d);
    }

    static {
        ArrayList<Def> l = new ArrayList<Def>();
        l.add(Relics.d("circlet_rings", "Circlet of Rings", 0, 5, 1.0f, "+1 magic ring on spells that charge"));
        l.add(Relics.d("sage_diadem", "Sage's Diadem", 0, 7, 1.0f, "+120 max mana (+15% total), mana regenerates 35% faster"));
        l.add(Relics.set(Relics.d("crown_embers", "Crown of Embers", 0, 5, 1.0f, "Fire spells +15% damage"), 0));
        l.add(Relics.d("whisper_earring", "Whisper Earring", 1, 4, 1.0f, "Spell cooldowns -10%"));
        l.add(Relics.set(Relics.d("hunter_earring", "Hunter's Earring", 1, 8, 2.0f, "+20% damage to elites and bosses"), 2));
        l.add(Relics.d("amulet_awakened", "Amulet of the Awakened", 2, 0, 1.0f, "Awakening lasts 3 s longer"));
        l.add(Relics.d("amulet_fusion", "Amulet of Fusion", 2, 5, 1.0f, "Fusion spells +20% damage"));
        l.add(Relics.d("phoenix_amulet", "Phoenix Amulet", 2, 11, 2.0f, "Once every 5 min a killing blow leaves you at 30% health and bursts into flame"));
        l.add(Relics.d("undying_amulet", "Amulet of the Undying", 2, 10, 1.0f, "Every kill heals 2 health"));
        l.add(Relics.set(Relics.d("hearth_cloak", "Hearth Cloak", 3, 1, 1.0f, "Keeps you warm in the cold"), 0));
        l.add(Relics.d("frost_cloak", "Frostweave Cloak", 3, 1, 1.0f, "Keeps you cool in the heat"));
        l.add(Relics.d("shadow_cloak", "Shadow Cloak", 3, 2, 2.0f, "While sneaking, zombies lose track of you"));
        l.add(Relics.d("wind_cloak", "Wind Cloak", 3, 2, 2.0f, "-50% fall damage"));
        l.add(Relics.d("waterskin_belt", "Waterskin Belt", 4, 11, 1.0f, "Thirst drains 30% slower"));
        l.add(Relics.d("provisioner_belt", "Provisioner's Belt", 4, 13, 1.0f, "Food gives +2 hunger and +2 saturation"));
        l.add(Relics.set(Relics.d("champion_belt", "Champion's Belt", 4, 11, 2.0f, "+50% knockback resistance"), 1));
        l.add(Relics.set(Relics.d("duelist_bracers", "Duelist Bracers", 5, 4, 1.0f, "Weapon skills cost 15% less stamina"), 2));
        l.add(Relics.set(Relics.d("iron_bracers", "Iron Bracers", 5, 1, 2.0f, "Unarmed and martial hits +12% damage"), 1));
        l.add(Relics.set(Relics.d("swift_gloves", "Gloves of Swiftness", 6, 4, 1.0f, "Quick skill cooldown -20%"), 2));
        l.add(Relics.d("might_gloves", "Gloves of Might", 6, 0, 2.0f, "Melee and martial hits +8% damage"));
        l.add(Relics.d("spellweaver_gloves", "Spellweaver Gloves", 6, 5, 1.0f, "Magic rings form 25% faster"));
        l.add(Relics.d("step_anklet", "Anklet of Stepping", 7, 2, 1.0f, "Walk up full blocks"));
        l.add(Relics.d("leaper_anklet", "Leaper's Anklet", 7, 2, 1.0f, "Jump Boost I, -50% fall damage"));
        for (int e = 0; e < 8; ++e) {
            Def x = new Def("sigil_" + Magic.ELEMENT[e], "Sigil of " + Magic.ELEMENT_NAME[e], 8, 5, -1, 1.0f, e == 0 ? 0 : -1, e, 0, Magic.ELEMENT_NAME[e] + " spells +15% damage");
            l.add(x);
        }
        l.add(Relics.d("sigil_awakening", "Sigil of Awakening", 8, 0, 1.0f, "Awakening effects +20%"));
        l.add(Relics.d("ring_power", "Ring of Power", 9, 0, 3.0f, ""));
        l.add(Relics.two(Relics.d("ring_precision", "Ring of Precision", 9, 8, 2.0f, ""), 9));
        l.add(Relics.d("ring_vigor", "Ring of Vigor", 9, 11, 3.0f, ""));
        l.add(Relics.d("ring_leech", "Ring of the Leech", 9, 10, 2.0f, ""));
        l.add(Relics.d("ring_haste", "Ring of Haste", 9, 4, 2.0f, ""));
        l.add(Relics.two(Relics.d("ring_piercing", "Ring of Piercing", 9, 6, 2.0f, ""), 7));
        l.add(Relics.d("lucky_coin", "Lucky Coin", 10, 13, 3.0f, "+10% Soul Coins"));
        l.add(Relics.d("pocket_watch", "Pocket Watch", 10, 4, 1.0f, "Awakening cooldown -20%"));
        l.add(Relics.d("miner_lantern", "Miner's Lantern", 10, 1, 1.0f, "Night vision"));
        l.add(Relics.d("magnet_stone", "Magnet Stone", 10, 13, 1.0f, "Pulls dropped items within 6 blocks"));
        l.add(Relics.d("charm_fireproof", "Fireproof Charm", 11, 1, 1.0f, "Immune to fire and lava"));
        l.add(Relics.d("charm_antidote", "Antidote Charm", 11, 11, 1.0f, "Immune to poison and wither"));
        l.add(Relics.set(Relics.d("charm_anchor", "Anchor Charm", 11, 1, 1.0f, "Immune to knockback"), 1));
        l.add(Relics.d("charm_clarity", "Clarity Charm", 11, 7, 1.0f, "Immune to blindness, nausea and mining fatigue"));
        l.add(Relics.d("charm_lifeline", "Lifeline Charm", 11, 11, 1.0f, "Breathe underwater"));
        l.add(Relics.active("relic_storm", "Stormcaller Relic", 30, "Lightning strikes up to 5 enemies within 16 blocks"));
        l.add(Relics.active("relic_sanctuary", "Sanctuary Relic", 60, "Heals you and allies within 8 blocks for 30% health"));
        l.add(Relics.active("relic_hourglass", "Hourglass Relic", 120, "Resets your weapon skill and spell cooldowns"));
        l.add(Relics.active("relic_void", "Void Relic", 40, "Pulls enemies within 10 blocks to you and slows them"));
        l.add(Relics.active("relic_windstep", "Windstep Relic", 20, "Dash 8 blocks forward, then Speed II for 5 s"));
        l.add(Relics.active("relic_wellspring", "Wellspring Relic", 90, "Restores all your mana and stamina"));
        // ---- 0.6.0: effect relics (53-97)
        l.add(fx(set(d("stormcrown", "Stormcrown", 0, 5, 2.0f, "Hits: 10% chance to call down lightning (8 s cooldown)"), 6), RelicFx.HIT_BOLT, 0, 10));
        l.add(fx(set(d("moonlit_circlet", "Moonlit Circlet", 0, 5, 2.0f, "+20% spell damage at night"), 7), RelicFx.DMG_MAGIC, RelicFx.NIGHT, 20));
        l.add(fx(set(d("miner_circlet", "Miner's Circlet", 0, 2, 1.0f, "+40% mining speed, night vision underground"), 12), RelicFx.MINE, 0, 40, RelicFx.KEEP, RelicFx.UNDERGROUND, 160));
        l.add(fx(set(d("scholar_circlet", "Scholar's Circlet", 0, 7, 2.0f, "+15% experience"), 15), RelicFx.XP, 0, 15));
        l.add(fx(set(d("berserker_earring", "Berserker's Earring", 1, 9, 2.0f, "Below 35% health: +25% damage"), 10), RelicFx.DMG, RelicFx.LOW_HP, 25));
        l.add(fx(set(d("sunstone_earring", "Sunstone Earring", 1, 0, 2.0f, "+12% damage by day"), 13), RelicFx.DMG, RelicFx.DAY, 12));
        l.add(fx(set(d("storm_earring", "Storm Earring", 1, 4, 2.0f, "In the rain: +15% attack speed"), 6), RelicFx.ATK_SPEED, RelicFx.RAIN, 15));
        l.add(fx(d("bane_earring", "Undead Bane Earring", 1, 8, 2.0f, "+20% damage to undead"), RelicFx.DMG, RelicFx.VS_UNDEAD, 20));
        l.add(fx(d("thornheart_amulet", "Thornheart Amulet", 2, 12, 2.0f, "Reflects 25% of melee damage taken (max 6)"), RelicFx.THORNS, 0, 25));
        l.add(fx(d("vampire_amulet", "Vampire Amulet", 2, 10, 2.0f, "Every kill heals 3 health"), RelicFx.KILL_HEAL, 0, 3));
        l.add(fx(set(d("sea_amulet", "Sea Amulet", 2, 11, 2.0f, "In water: +30% speed and water breathing"), 11), RelicFx.SPEED, RelicFx.WATER, 30, RelicFx.KEEP, RelicFx.WATER, 130));
        l.add(fx(d("bloodmoon_amulet", "Bloodmoon Amulet", 2, 1, 2.0f, "During a Blood Moon: -20% damage taken"), RelicFx.DR, RelicFx.BLOODMOON, 20));
        l.add(fx(set(d("nightstalker_cloak", "Nightstalker Cloak", 3, 10, 2.0f, "At night, hits heal 5% of the damage dealt"), 7), RelicFx.LIFESTEAL, RelicFx.NIGHT, 5));
        l.add(fx(set(d("rain_cloak", "Rain Cloak", 3, 2, 2.0f, "In the rain: +20% speed"), 11), RelicFx.SPEED, RelicFx.RAIN, 20));
        l.add(fx(set(d("ember_cloak", "Ember Cloak", 3, 1, 2.0f, "-50% fire and explosion damage"), 13), RelicFx.DR_FIRE, 0, 50, RelicFx.DR_BLAST, 0, 50));
        l.add(fx(d("arrowward_cloak", "Arrowward Cloak", 3, 1, 2.0f, "-30% damage from arrows and projectiles"), RelicFx.DR_PROJ, 0, 30));
        l.add(fx(set(d("merchant_belt", "Merchant's Belt", 4, 13, 2.0f, "Shop, market and shrine prices -10%"), 3), RelicFx.PRICE, 0, 10));
        l.add(fx(set(d("forager_belt", "Forager's Belt", 4, 11, 2.0f, "Hunger drains 25% slower"), 14), RelicFx.HUNGER, 0, -25));
        l.add(fx(set(d("bandolier", "Bandolier", 4, 6, 2.0f, "20% chance not to use up an arrow or bullet"), 9), RelicFx.AMMO_SAVE, 0, 20));
        l.add(fx(set(d("titan_belt", "Titan Belt", 4, 11, 3.0f, "+6 max health"), 13), RelicFx.MAX_HP, 0, 6));
        l.add(fx(set(d("ranger_bracers", "Ranger's Bracers", 5, 2, 2.0f, "Ranged attacks +15% damage"), 9), RelicFx.DMG_RANGED, 0, 15));
        l.add(fx(d("riposte_bracers", "Riposte Bracers", 5, 1, 2.0f, "Blocking a hit with a shield restores 10 stamina"), RelicFx.BLOCK_STAM, 0, 10));
        l.add(fx(d("brawler_bracers", "Brawler's Bracers", 5, 0, 2.0f, "Unarmed hits: 15% chance to Weaken"), RelicFx.HIT_WEAK, RelicFx.UNARMED, 15));
        l.add(fx(d("venom_bracers", "Venom Bracers", 5, 8, 2.0f, "Hits: 15% chance to poison"), RelicFx.HIT_POISON, 0, 15));
        l.add(fx(set(d("pickpocket_gloves", "Pickpocket Gloves", 6, 13, 2.0f, "Hits: 8% chance to steal a Soul Coin (once per monster)"), 3), RelicFx.STEAL, 0, 8));
        l.add(fx(set(d("frost_gloves", "Frost Gloves", 6, 4, 2.0f, "Hits: 15% chance to slow"), 8), RelicFx.HIT_SLOW, 0, 15));
        l.add(fx(d("lumberjack_gloves", "Lumberjack Gloves", 6, 0, 1.0f, "+50% wood chopping speed"), RelicFx.CHOP, 0, 50));
        l.add(fx(set(d("executioner_gloves", "Executioner's Gloves", 6, 9, 2.0f, "+30% damage to enemies below 25% health"), 10), RelicFx.DMG, RelicFx.VS_LOW, 30));
        l.add(fx(set(d("frostwalker_anklet", "Frostwalker Anklet", 7, 2, 1.0f, "Freezes water you walk on, immune to Slowness"), 8), RelicFx.IMMUNE, 0, 2));
        l.add(fx(set(d("sprinter_anklet", "Sprinter's Anklet", 7, 2, 2.0f, "Sprinting costs 30% less stamina"), 9), RelicFx.SPRINT_COST, 0, -30));
        l.add(fx(set(d("shadowstep_anklet", "Shadowstep Anklet", 7, 2, 2.0f, "+20% speed while sneaking"), 7), RelicFx.SPEED, RelicFx.SNEAKING, 20));
        l.add(fx(set(d("sigil_hunt", "Sigil of the Hunt", 8, 8, 2.0f, "+25% damage to bandits and faction warriors"), 3), RelicFx.DMG, RelicFx.VS_HUNTED, 25));
        l.add(fx(set(d("sigil_tides", "Sigil of Tides", 8, 7, 2.0f, "Mana regenerates 40% faster in rain or water"), 11), RelicFx.MANA_REGEN, RelicFx.RAIN, 40, RelicFx.MANA_REGEN, RelicFx.WATER, 40));
        l.add(fx(set(d("sigil_deep", "Sigil of the Deep", 8, 0, 2.0f, "+20% damage underground"), 12), RelicFx.DMG, RelicFx.UNDERGROUND, 20));
        l.add(d("ring_thorns", "Ring of Thorns", 9, 12, 3.0f, ""));
        l.add(d("ring_fortune", "Ring of Fortune", 9, 13, 3.0f, ""));
        l.add(set(two(d("ring_arcana", "Ring of Arcana", 9, 7, 2.0f, ""), 5), 6));
        l.add(set(two(d("ring_swiftness", "Ring of Swiftness", 9, 2, 2.0f, ""), 4), 2));
        l.add(two(d("ring_bulwark", "Ring of the Bulwark", 9, 1, 2.0f, ""), 11));
        l.add(fx(set(d("wanderer_compass", "Wanderer's Compass", 10, -1, 1.0f, "+10% speed, sprinting costs 25% less stamina"), 14), RelicFx.SPEED, 0, 10, RelicFx.SPRINT_COST, 0, -25));
        l.add(fx(set(d("bounty_ledger", "Bounty Ledger", 10, 13, 2.0f, "+50% Soul Coins from bandits, factions and bosses"), 3), RelicFx.COIN, RelicFx.VS_BOUNTY, 50));
        l.add(fx(d("tome_insight", "Tome of Insight", 10, 7, 1.0f, "+25% experience, -5% damage"), RelicFx.XP, 0, 25, RelicFx.DMG, 0, -5));
        l.add(fx(d("charm_second_wind", "Second Wind Charm", 11, -1, 1.0f, "Out of breath ends at 15% stamina (not 30%), jumps cost half"), RelicFx.JUMP_COST, 0, -50));
        l.add(fx(d("charm_resolve", "Charm of Resolve", 11, -1, 1.0f, "Immune to Slowness and Weakness"), RelicFx.IMMUNE, 0, 2, RelicFx.IMMUNE, 0, 18));
        l.add(set(d("charm_gourmand", "Gourmand's Charm", 11, -1, 1.0f, "Well Fed lasts 50% longer"), 14));
        // ---- clan relics (98-109)
        l.add(fx(set(d("clan_banner", "Clan Banner Amulet", 2, 1, 2.0f, "You and allies within 12 blocks get Resistance I"), 4), RelicFx.AURA, 0, 110));
        l.add(fx(set(d("sigil_warden", "Warden's Sigil", 8, 1, 2.0f, "In your clan base: +25% damage, -20% damage taken"), 4), RelicFx.DMG, RelicFx.IN_BASE, 25, RelicFx.DR, RelicFx.IN_BASE, 20));
        l.add(fx(d("ring_oath", "Oathbound Ring", 9, 0, 2.0f, "With a clan mate within 16 blocks: +8% damage"), RelicFx.DMG, RelicFx.NEAR_CLAN, 8));
        l.add(fx(set(d("rallying_horn", "Rallying Horn", 10, -1, 1.0f, "You and allies within 12 blocks get Speed I"), 4), RelicFx.AURA, 0, 10));
        l.add(fx(d("hearth_belt", "Hearthkeeper Belt", 4, 11, 2.0f, "In your clan base: heal 2 health every 10 s"), RelicFx.REGEN, RelicFx.IN_BASE, 2));
        l.add(fx(set(d("shield_bracers", "Shieldbearer Bracers", 5, 1, 2.0f, "Allies within 12 blocks take 10% less damage"), 4), RelicFx.AURA_DR, 0, 10));
        l.add(fx(d("charm_quartermaster", "Quartermaster Charm", 11, -1, 1.0f, "In your clan base: hunger and thirst drain 50% slower"), RelicFx.HUNGER, RelicFx.IN_BASE, -50, RelicFx.THIRST, RelicFx.IN_BASE, -50));
        l.add(fx(d("brotherhood_cloak", "Brotherhood Cloak", 3, 11, 2.0f, "With a clan mate near, your kills heal the nearest hurt ally for 3"), RelicFx.KILL_HEAL_ALLY, RelicFx.NEAR_CLAN, 3));
        l.add(fx(d("lonewolf_earring", "Lone Wolf Earring", 1, 2, 2.0f, "No player within 24 blocks: +15% damage, +10% speed"), RelicFx.DMG, RelicFx.ALONE, 15, RelicFx.SPEED, RelicFx.ALONE, 10));
        l.add(fx(d("siege_gloves", "Siege Gloves", 6, 0, 2.0f, "+30% damage to enemies inside your clan base"), RelicFx.DMG, RelicFx.VS_IN_BASE, 30));
        l.add(fx(d("clan_signet", "Clan Signet Ring", 9, 13, 2.0f, "You and clan mates within 24 blocks get +5% Soul Coins"), RelicFx.AURA_COIN, 0, 5));
        l.add(fx(d("beacon_circlet", "Beacon Circlet", 0, 1, 1.0f, "You and allies within 12 blocks get Night Vision and Haste I"), RelicFx.AURA, 0, 160, RelicFx.AURA, 0, 30));
        // ---- cursed relics (110-124)
        l.add(cursed(fx(set(d("ring_bloodthirst", "Bloodthirst Ring", 9, 0, 3.0f, "+40% damage, but -30% max health"), 10), RelicFx.DMG, 0, 40, RelicFx.MAX_HP_PCT, 0, -30)));
        l.add(cursed(fx(set(d("glass_circlet", "Glass Circlet", 0, 5, 3.0f, "+50% spell damage, but you take 25% more damage"), 16), RelicFx.DMG_MAGIC, 0, 50, RelicFx.DR, 0, -25)));
        l.add(cursed(fx(d("miser_coin", "Miser's Coin", 10, 13, 3.0f, "+60% Soul Coins, but -15% damage"), RelicFx.COIN, 0, 60, RelicFx.DMG, 0, -15)));
        l.add(cursed(fx(d("gluttony_belt", "Gluttony Belt", 4, 0, 3.0f, "+25% damage, but hunger drains twice as fast"), RelicFx.DMG, 0, 25, RelicFx.HUNGER, 0, 100)));
        l.add(cursed(fx(d("hollow_amulet", "Hollow Amulet", 2, 11, 3.0f, "You never get hungry, but healing is halved"), RelicFx.HUNGER, 0, -100, RelicFx.HEAL, 0, -50)));
        l.add(cursed(fx(d("reckless_anklet", "Reckless Anklet", 7, 2, 3.0f, "+30% speed, but double fall damage"), RelicFx.SPEED, 0, 30, RelicFx.DR_FALL, 0, -100)));
        l.add(cursed(fx(d("vampire_fang", "Vampire Fang", 1, 10, 3.0f, "Hits heal 12% of the damage, but sunlight burns 1 health every 10 s"), RelicFx.LIFESTEAL, 0, 12, RelicFx.REGEN, RelicFx.SUNLIT, -1)));
        l.add(cursed(fx(d("berserk_bracers", "Berserk Bracers", 5, 4, 3.0f, "+35% attack speed, but you cannot block with a shield"), RelicFx.ATK_SPEED, 0, 35)));
        l.add(cursed(fx(set(d("doomed_cloak", "Doomed Cloak", 3, 2, 3.0f, "20% chance to dodge, but hits that land deal 50% more"), 16), RelicFx.DODGE, 0, 20, RelicFx.DR, 0, -50)));
        l.add(cursed(fx(set(d("wild_gloves", "Wild Magic Gloves", 6, 5, 3.0f, "Spells +30% damage, but 10% of spell hits fizzle to half"), 16), RelicFx.DMG_MAGIC, 0, 30)));
        l.add(cursed(fx(d("charm_leaden", "Leaden Charm", 11, -1, 1.0f, "Immune to knockback, -40% fall damage, but -15% speed"), RelicFx.KB_RES, 0, 100, RelicFx.DR_FALL, 0, 40, RelicFx.SPEED, 0, -15)));
        l.add(cursed(fx(d("sigil_blind_faith", "Sigil of Blind Faith", 8, 11, 3.0f, "+25% healing, but darkness blinds you"), RelicFx.HEAL, 0, 25, RelicFx.AFFLICT, RelicFx.DARK, 150)));
        l.add(cursed(fx(set(d("cursed_hourglass", "Cursed Hourglass", 10, 4, 3.0f, "Skill and spell cooldowns -25%, but -30% max mana"), 16), RelicFx.COOLDOWN, 0, 25, RelicFx.MAX_MANA_PCT, 0, -30)));
        l.add(cursed(fx(d("charm_thief", "Thief's Charm", 11, 13, 2.0f, "Hits: 15% chance to steal a Soul Coin, but bandits spot you from 32 blocks"), RelicFx.STEAL, 0, 15)));
        l.add(cursed(fx(d("ring_sinner", "Sinner's Ring", 9, 13, 3.0f, "+20% experience and Soul Coins, but killing undead withers you"), RelicFx.XP, 0, 20, RelicFx.COIN, 0, 20, RelicFx.KILL_AFFLICT, RelicFx.VS_UNDEAD, 200)));
        // ---- legendary boss relics (125-142): never sold, only dropped
        l.add(legend(fx(set(d("colossus_spine", "Colossus Spine", 2, 11, 4.0f, "+8 max health; your first hit every 5 s stuns"), 5), RelicFx.MAX_HP, 0, 8), "e:bone_colossus", 0.2f));
        l.add(legend(set(d("lich_phylactery", "Lich's Phylactery", 11, -1, 1.0f, "Once every 10 min a killing blow leaves you at 50% health and freezes enemies around you"), 5), "e:frost_lich", 0.2f));
        l.add(legend(d("brute_crown", "Brute's Crown", 0, 0, 4.0f, "Melee hits burst for 30% damage on enemies around the target"), "e:infernal_brute", 0.2f));
        l.add(legend(d("mother_embrace", "Mother's Embrace", 3, 11, 4.0f, "Immune to all harmful effects; hits inflict Poison II"), "e:plague_mother", 0.2f));
        l.add(legend(d("warden_coil", "Warden's Coil", 9, 5, 4.0f, "Every 4th hit calls down lightning"), "e:thunder_warden", 0.2f));
        l.add(legend(fx(d("void_heart", "Void Heart", 10, 2, 3.0f, "15% chance to dodge; after a dodge you blink behind the attacker"), RelicFx.DODGE, 0, 15), "e:void_stalker", 0.2f));
        l.add(legend(fx(set(two(d("undying_crown", "Crown of the Undying King", 0, 0, 4.0f, "+20% damage, -20% damage taken; common zombies ignore you until you strike"), 1), 5), RelicFx.DMG, 0, 20, RelicFx.DR, 0, 20), "king", 0.3f));
        l.add(legend(fx(d("heretic_grimoire", "Heretic's Grimoire", 8, 5, 4.0f, "Spell hits heal you for 5% of the damage"), RelicFx.LIFESTEAL_MAGIC, 0, 5), "fb:0", 0.15f));
        l.add(legend(fx(d("legate_aquila", "Legate's Aquila", 10, 0, 3.0f, "You and allies within 12 blocks get Strength I"), RelicFx.AURA, 0, 50), "fb:1", 0.15f));
        l.add(legend(fx(d("mutagen_gland", "Mutagen Gland", 11, 11, 3.0f, "Heal 3 health every 10 s, but hunger drains 50% faster"), RelicFx.REGEN, 0, 3, RelicFx.HUNGER, 0, 50), "fb:2", 0.15f));
        l.add(legend(fx(d("archmage_focus", "Archmage's Focus", 6, 7, 4.0f, "Spells +20% damage; spell hits restore 2 mana"), RelicFx.DMG_MAGIC, 0, 20, RelicFx.MANA_ON_MAGIC, 0, 2), "fb:3", 0.15f));
        l.add(legend(fx(d("wraith_shroud", "Wraith Shroud", 3, 2, 4.0f, "Invisible while sneaking; your first melee hit from invisibility deals double damage"), RelicFx.KEEP, RelicFx.SNEAKING, 140), "wraith", 0.01f));
        l.add(legend(fx(d("abyssal_lantern", "Abyssal Lantern", 10, 0, 3.0f, "Underground: +30% damage and monsters within 16 blocks glow"), RelicFx.DMG, RelicFx.UNDERGROUND, 30), "deep", 0.01f));
        l.add(legend(d("warlord_banner", "Warlord's Banner", 4, 0, 4.0f, "Each kill: +2% damage (max 20%), lost when you are hit"), "wl:low", 0.1f));
        l.add(legend(fx(d("conqueror_gauntlets", "Conqueror's Gauntlets", 5, 9, 4.0f, "Melee hits: 20% chance to slam the enemy back and slow it"), RelicFx.HIT_SLAM, 0, 20), "wl:high", 0.15f));
        l.add(legend(fx(d("chief_signet", "Chief's Signet", 9, 13, 4.0f, "+25% Soul Coins; bandits leave you alone until you strike"), RelicFx.COIN, 0, 25), "chief", 0.08f));
        l.add(legend(fx(d("bloodmoon_chalice", "Bloodmoon Chalice", 11, -1, 1.0f, "During a Blood Moon: +30% damage and every kill heals 1"), RelicFx.DMG, RelicFx.BLOODMOON, 30, RelicFx.KILL_HEAL, RelicFx.BLOODMOON, 1), "bloodmoon", 0.02f));
        l.add(legend(fx(two(d("adept_prism", "Adept's Prism", 1, 5, 4.0f, "Spells +15% damage"), 7), RelicFx.DMG_MAGIC, 0, 15), "adept", 0.05f));
        // ---- active relics (143-157)
        l.add(set(Relics.active("relic_bulwark", "Bulwark Relic", 60, "Resistance III and no knockback for 6 s"), 1));
        l.add(set(Relics.active("relic_inferno", "Inferno Relic", 35, "Burns and blasts back enemies within 6 blocks"), 0));
        l.add(set(Relics.active("relic_frostnova", "Frost Nova Relic", 40, "Slowness IV and Weakness on enemies within 8 blocks for 5 s"), 8));
        l.add(Relics.active("relic_harvest", "Harvest Relic", 300, "Crops and saplings within 6 blocks grow at once"));
        l.add(Relics.active("relic_recall", "Recall Relic", 600, "Teleports you to your clan base (or bed, or spawn); not within 10 s of being hurt"));
        l.add(set(Relics.active("relic_bloodpact", "Blood Pact Relic", 45, "Spend 30% of your health for Strength II (8 s)"), 10));
        l.add(Relics.active("relic_earthshatter", "Earthshatter Relic", 30, "Slams the ground, hurling enemies within 5 blocks"));
        l.add(set(Relics.active("relic_smokebomb", "Smoke Bomb Relic", 40, "Invisible for 5 s, monsters lose track of you"), 7));
        l.add(Relics.active("relic_warhorn", "War Horn Relic", 90, "You and allies within 16 blocks get Strength I and Speed I for 15 s"));
        l.add(Relics.active("relic_soullantern", "Soul Lantern Relic", 120, "Pulls every item and experience orb within 24 blocks to you"));
        l.add(Relics.active("relic_grapple", "Grappling Relic", 15, "Pulls you toward the block you look at (up to 20 blocks)"));
        l.add(Relics.active("relic_mirror", "Mirror Relic", 50, "For 4 s, melee attackers take back all the damage they deal"));
        l.add(Relics.active("relic_plaguejar", "Plague Jar Relic", 35, "Throws a cloud of Poison II where you look"));
        l.add(Relics.active("relic_gravity", "Gravity Well Relic", 45, "Hurls enemies within 8 blocks into the air"));
        l.add(Relics.active("relic_phoenix_feather", "Phoenix Feather Relic", 900, "Full heal, cleanses bad effects, lifts nearby allies below 20% to half health"));
        // ---- mythic endgame relics (158-161): dropped by Astral Calamity or crafted with Calamity Essence
        l.add(legend(fx(two(d("mythic_astral_crown", "Crown of the Astral Sovereign", 0, 5, 5.0f, "+15% all damage, +80 max mana"), 7), RelicFx.DMG, 0, 15, RelicFx.MAX_MANA, 0, 80), "e:astral_calamity", 0.35f));
        l.add(legend(fx(d("mythic_eclipse_mantle", "Mantle of the Eclipse", 3, 2, 4.0f, "12% dodge, +20% speed, immune to fall damage & Slowness"), RelicFx.DODGE, 0, 12, RelicFx.SPEED, 0, 20, RelicFx.DR_FALL, 0, 100, RelicFx.IMMUNE, 0, 2), "e:astral_calamity", 0.35f));
        l.add(legend(fx(two(d("mythic_infinity_signet", "Signet of Infinity", 9, 8, 5.0f, "-15% all skill & spell cooldowns, high Crit & Crit Dmg"), 9), RelicFx.COOLDOWN, 0, 15), "e:astral_calamity", 0.35f));
        l.add(legend(Relics.active("mythic_calamity_core", "Calamity Core Relic", 45, "Unleashes an Astral Nova: 6 orbital beams strike foes within 14 blocks"), "e:astral_calamity", 0.35f));
        // ---- 4 remaining regional boss legendary relics (162-165): completes all 13 Bosses!
        l.add(legend(fx(d("mirror_shard", "Mirror of Reflections", 10, 5, 4.0f, "+15% spell damage; 20% magic damage reduction"), RelicFx.DMG_MAGIC, 0, 15, RelicFx.DR_MAGIC, 0, 20), "e:mirror_lich", 0.2f));
        l.add(legend(fx(d("crimson_chalice", "Crimson Matriarch's Heart", 2, 10, 4.0f, "8% universal lifesteal; +12% damage while above half health"), RelicFx.LIFESTEAL, 0, 8, RelicFx.DMG, RelicFx.FULL_HP, 12), "e:crimson_matriarch", 0.2f));
        l.add(legend(fx(d("gale_crest", "Crest of the Gale Sovereign", 0, 2, 4.0f, "+25% speed, +15% attack speed, immune to fall damage"), RelicFx.SPEED, 0, 25, RelicFx.ATK_SPEED, 0, 15, RelicFx.DR_FALL, 0, 100), "e:gale_sovereign", 0.2f));
        l.add(legend(fx(d("seraph_halo", "Fallen Seraph's Halo", 8, 11, 4.0f, "+15% damage by day, heal 2 health every 10 s, hits smite undead"), RelicFx.DMG, RelicFx.DAY, 15, RelicFx.REGEN, 0, 2, RelicFx.HIT_FIRE, RelicFx.VS_UNDEAD, 100), "e:fallen_seraph", 0.2f));
        // ---- old relics joining the new sets
        for (Def x : l) {
            switch (x.id) {
                case "frost_cloak": x.set = 8; break;
                case "ring_precision": x.set = 9; break;
                case "charm_lifeline": x.set = 11; break;
                case "miner_lantern": x.set = 12; break;
                case "spellweaver_gloves":
                case "whisper_earring":
                case "relic_hourglass": x.set = 15; break;
                case "relic_storm": x.set = 6; break;
                case "relic_sanctuary": x.set = 13; break;
                case "relic_windstep": x.set = 14; break;
                default: break;
            }
        }
        DEFS = l.toArray(new Def[0]);
        ITEMS = new Item[DEFS.length];
        QMUL = new float[]{1.0f, 1.5f, 2.0f, 2.75f, 3.5f, 4.5f};
        DIRTY = new HashSet<UUID>();
        clientMask = 262143;
        HAS = new HashMap<UUID, boolean[]>();
        SETS = new HashMap<UUID, int[]>();
        KB_ID = UUID.fromString("7c1e2f50-3b4a-4d6e-9f80-a1b2c3d4e5f6");
    }

    public static class ItemRelic
    extends Item {
        public final int def;

        ItemRelic(int def) {
            this.def = def;
        }

        @Override
        public boolean hasEffect(ItemStack s) {
            return RelicAltar.relicAwakenTier(s) > 0 || super.hasEffect(s);
        }

        public String getItemStackDisplayName(ItemStack s) {
            int q = Gear.quality(s);
            int aw = RelicAltar.relicAwakenTier(s);
            String prefix = aw >= 2 ? "\u00a76\u2726 " : (aw == 1 ? "\u00a7b\u2726 " : "");
            return prefix + (Gear.rolled(s) ? Gear.QUALITY_COLOR[q] : "\u00a7f") + Relics.DEFS[this.def].name;
        }

        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack s = p.getHeldItem(hand);
            if (!w.isRemote) {
                if (!Gear.rolled(s)) {
                    Gear.roll(s, p.getRNG(), Stats.stats(p)[6]);
                }
                if (Relics.equip(p, s)) {
                    Fx.sound(p, "minecraft:item.armor.equip_chain", 0.8f, 1.2f);
                    return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
                }
            }
            return new ActionResult<ItemStack>(EnumActionResult.PASS, s);
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            Def x = DEFS[this.def];
            int aw = RelicAltar.relicAwakenTier(s);
            if (aw == 1) {
                tip.add("\u00a7b\u2726 AWAKENED RELIC (Tier I) \u00a77[+25% Stats]");
                tip.add("\u00a73  +4 Max HP \u00b7 +25 Max Mana \u00b7 +3% All Dmg");
            } else if (aw >= 2) {
                tip.add("\u00a76\u00a7l\u2726 TRANSCENDENT RELIC (Tier II) \u00a7r\u00a7e[+55% Stats]");
                tip.add("\u00a7e  +8 Max HP \u00b7 +60 Max Mana \u00b7 +7% All Dmg \u00b7 +5% Crit");
            }
            tip.add("\u00a78" + KIND_NAME[x.kind] + (x.kind == 12 ? " - active, " + x.cooldown / 20 + " s cooldown" : ""));
            if (!x.desc.isEmpty()) {
                tip.add("\u00a7b" + x.desc);
            }
            if (x.stat >= 0 && !Gear.rolled(s)) {
                float[] st = new float[14];
                Relics.baseStats(s, st);
                tip.add("\u00a77+" + (int)st[x.stat] + " " + Gear.STAT[x.stat] + (x.stat2 >= 0 ? ", +" + (int)st[x.stat2] + " " + Gear.STAT[x.stat2] : ""));
            }
            if (x.cursed) {
                tip.add("\u00a7cCursed: \u00a77strong, with a price");
            }
            if (x.legend) {
                tip.add("\u00a76\u00a7lLegendary \u00a7r\u00a77- " + Relics.sourceName(x.dropFrom));
            }
            if (x.set >= 0) {
                int worn = 0;
                StringBuilder names = new StringBuilder();
                List<ItemStack> eq = net.minecraft.client.Minecraft.getMinecraft().player == null ? new ArrayList<ItemStack>() : Relics.equipped(net.minecraft.client.Minecraft.getMinecraft().player);
                HashSet<Integer> on = new HashSet<Integer>();
                for (ItemStack e : eq) {
                    on.add(Relics.defOf(e));
                }
                for (int i = 0; i < DEFS.length; ++i) {
                    if (DEFS[i].set != x.set) continue;
                    boolean has = on.contains(i);
                    if (has) {
                        ++worn;
                    }
                    names.append(names.length() > 0 ? "\u00a78, " : "").append(has ? "\u00a7a\u2714" : "\u00a78").append(DEFS[i].name);
                }
                tip.add("\u00a76" + SET[x.set] + " set \u00a77(" + worn + " worn)");
                tip.add("\u00a78  " + names);
                for (int t = 0; t < SET_BONUS[x.set].length; ++t) {
                    tip.add((worn >= t + 2 ? "\u00a7a" : "\u00a77") + "  " + (t + 2) + ": " + SET_BONUS[x.set][t]);
                }
            }
            tip.add("\u00a78Right-click or shift-click to wear (E).");
        }
    }

    public static final class RelicSlot
    extends Slot {
        public final int index;
        final EntityPlayer player;

        RelicSlot(Inv inv, int index, EntityPlayer player) {
            super(inv, index, -62 + index % 3 * 18, 19 + index / 3 * 18);
            this.index = index;
            this.player = player;
        }

        public boolean open() {
            return this.player.world.isRemote ? (clientMask & 1 << this.index) != 0 : Relics.open(this.player, this.index);
        }

        public boolean isItemValid(ItemStack s) {
            int d = Relics.defOf(s);
            return d >= 0 && Relics.DEFS[d].kind == SLOT_KIND[this.index] && this.open();
        }

        public int getSlotStackLimit() {
            return 1;
        }

        @SideOnly(value=Side.CLIENT)
        public String getSlotTexture() {
            return "undyingarcana:gui/relic_slot/" + (this.open() ? KIND[SLOT_KIND[this.index]] : "lock");
        }

        @SideOnly(value=Side.CLIENT)
        public boolean isEnabled() {
            return RelicClient.slotsShown();
        }
    }

    public static final class Inv
    extends InventoryBasic {
        final EntityPlayer owner;
        boolean loading;

        Inv(EntityPlayer owner) {
            super("Relics", false, 18);
            this.owner = owner;
        }

        public void markDirty() {
            super.markDirty();
            if (!this.loading && this.owner != null && !this.owner.world.isRemote) {
                Relics.save(this.owner, this);
                DIRTY.add(this.owner.getUniqueID());
            }
        }

        public int getInventoryStackLimit() {
            return 1;
        }
    }

    public static final class Def {
        public final String id;
        public final String name;
        public final String desc;
        final int kind;
        final int stat;
        int stat2;
        final int element;
        int set;
        /** Effect triples (type, condition, value), see RelicFx. */
        int[] fx = new int[0];
        public boolean cursed;
        public boolean legend;
        public String dropFrom = "";
        public float dropChance;
        final int cooldown;
        final float scale;

        Def(String id, String name, int kind, int stat, int stat2, float scale, int set, int element, int cooldown, String desc) {
            this.id = id;
            this.name = name;
            this.kind = kind;
            this.stat = stat;
            this.stat2 = stat2;
            this.scale = scale;
            this.set = set;
            this.element = element;
            this.cooldown = cooldown;
            this.desc = desc;
        }
    }
}

