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
    public static final String[] SET = new String[]{"Pyromancer", "Warden", "Duelist"};
    public static final String[][] SET_BONUS = new String[][]{{"Fire spells +10%", "Immune to fire"}, {"+6 Defense", "+14 more Defense"}, {"Stamina regenerates 50% faster", "Weapon skills +10% damage"}};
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
        return new Def(x.id, x.name, x.kind, x.stat, x.stat2, x.scale, set, x.element, x.cooldown, x.desc);
    }

    private static Def two(Def x, int stat2) {
        return new Def(x.id, x.name, x.kind, x.stat, stat2, x.scale, x.set, x.element, x.cooldown, x.desc);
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
        return new ItemStack(ITEMS[r.nextInt(ITEMS.length)]);
    }

    public static void baseStats(ItemStack s, float[] out) {
        int i = Relics.defOf(s);
        if (i < 0) {
            return;
        }
        Def x = DEFS[i];
        float v = Math.round(x.scale * QMUL[Gear.quality(s)]);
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
        for (ItemStack s : Relics.equipped(p)) {
            int d = Relics.defOf(s);
            if (d < 0) continue;
            h[d] = true;
            if (Relics.DEFS[d].set < 0 || !seen.add(d)) continue;
            int n = Relics.DEFS[d].set;
            sets[n] = sets[n] + 1;
        }
        if (sets[1] >= 2) {
            gear[1] = gear[1] + 6.0f;
        }
        if (sets[1] >= 3) {
            gear[1] = gear[1] + 14.0f;
        }
        HAS.put(p.getUniqueID(), h);
        SETS.put(p.getUniqueID(), sets);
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
        if (t < neutral && Relics.has(p, 9)) {
            t = Math.min(neutral, t + 4.0f);
        }
        if (t > neutral && Relics.has(p, 10)) {
            t = Math.max(neutral, t - 4.0f);
        }
        return t;
    }

    private static boolean elite(Entity t) {
        return t instanceof EntityLSBoss || t.getTags().contains("ua_warlord") || t instanceof EntityUAZombie && ((EntityUAZombie)t).isElite();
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
                Fx.at(p.world, 3, 1, p.posX, p.posY + 1.0, p.posZ, 2.0);
                Fx.sound(p, "minecraft:entity.blaze.shoot", 1.0f, 0.7f);
                p.sendStatusMessage(new TextComponentString("\u00a76The Phoenix Amulet saves you!"), true);
                return;
            }
        }
        if ((src = e.getSource().getTrueSource()) instanceof EntityPlayer && src != t && Relics.has((EntityPlayer)src, 8)) {
            ((EntityPlayer)src).heal(2.0f);
        }
    }

    private static void keep(EntityPlayer p, Potion potion, int amp) {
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
        if (Relics.has(p, 21)) {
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
        double kb = (Relics.has(p, 15) ? 0.5 : 0.0) + (Relics.has(p, 44) ? 1.0 : 0.0);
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
        int cd = (int)Math.round((double)Relics.DEFS[d].cooldown * Gear.cooldownMult(p));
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
                    Fx.at(w, 10, 3, t.posX, t.posY + 1.0, t.posZ, 1.2);
                }
                Fx.sound(p, "minecraft:entity.lightning.thunder", 0.8f, 1.2f);
                return true;
            }
            case 48: {
                for (EntityPlayer o : w.getEntitiesWithinAABB(EntityPlayer.class, p.getEntityBoundingBox().grow(8.0, 4.0, 8.0))) {
                    o.heal(o.getMaxHealth() * 0.3f);
                    Fx.at(w, 6, 12, o.posX, o.posY, o.posZ, 1.0);
                }
                Fx.sound(p, "minecraft:entity.player.levelup", 0.7f, 1.4f);
                return true;
            }
            case 49: {
                SkillServer.reduceCooldown(p, -1, 72000);
                Magic.resetCooldowns(p);
                Fx.at(w, 3, 8, p.posX, p.posY + 1.0, p.posZ, 1.5);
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
                Fx.at(w, 3, 10, p.posX, p.posY + 1.0, p.posZ, 2.0);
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
                Fx.at(w, 2, 11, p.posX, p.posY + 0.2, p.posZ, 1.2);
                Fx.sound(p, "minecraft:entity.enderdragon.flap", 0.6f, 1.5f);
                return true;
            }
            case 52: {
                Power.setMana(p, Power.maxMana(p));
                Power.setFocus(p, Power.maxFocus(p));
                Fx.at(w, 6, 2, p.posX, p.posY, p.posZ, 1.2);
                Fx.sound(p, "minecraft:item.bucket.fill", 0.8f, 1.3f);
                return true;
            }
        }
        return false;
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
        DEFS = l.toArray(new Def[0]);
        ITEMS = new Item[DEFS.length];
        QMUL = new float[]{1.0f, 1.5f, 2.0f, 2.75f, 3.5f};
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

        public String getItemStackDisplayName(ItemStack s) {
            int q = Gear.quality(s);
            return (Gear.rolled(s) ? Gear.QUALITY_COLOR[q] : "\u00a7f") + Relics.DEFS[this.def].name;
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
            tip.add("\u00a78" + KIND_NAME[x.kind] + (x.kind == 12 ? " - active, " + x.cooldown / 20 + " s cooldown" : ""));
            if (!x.desc.isEmpty()) {
                tip.add("\u00a7b" + x.desc);
            }
            if (x.stat >= 0 && !Gear.rolled(s)) {
                float[] st = new float[14];
                Relics.baseStats(s, st);
                tip.add("\u00a77+" + (int)st[x.stat] + " " + Gear.STAT[x.stat] + (x.stat2 >= 0 ? ", +" + (int)st[x.stat2] + " " + Gear.STAT[x.stat2] : ""));
            }
            if (x.set >= 0) {
                tip.add("\u00a76" + SET[x.set] + " set: \u00a772: " + SET_BONUS[x.set][0] + "; 3: " + SET_BONUS[x.set][1]);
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
        final int stat2;
        final int element;
        final int set;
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

