package com.imba.undyingarcana;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;

/**
 * Traveling Arcane Merchant: friendly invulnerable wanderer spawned by the Overworld World Event.
 * Carries 4 rotating rare discounted offers (per-player stock of 1 each) for 5 minutes before vanishing.
 */
public class EntityArcaneMerchant extends EntityCreature {
    private static final Gson GSON = new Gson();
    private static final String[] NAMES = {
            "Vespera the Astral Peddler",
            "Orin of the Rift Caravan",
            "Sable the Relic Collector",
            "Malrik the Star-Merchant",
            "Lyra the Veilbroker"
    };

    public static final class Offer {
        public String spec = "";
        public int price = 100;
        public int origPrice = 150;
        public int rarity = 0; // 0 = rare (blue), 1 = epic (purple), 2 = mythic (gold)
        public String badge = "-30%";
        public boolean bought = false;
    }

    public static final class Payload {
        public int entityId;
        public int coins;
        public int leftSec;
        public String merchantName = "Traveling Arcane Merchant";
        public List<Offer> offers = new ArrayList<Offer>();
        /** What is said beside the trade, as numbers of the merchant's lines in the story. */
        public int[] says = new int[0];
    }

    public long departTick = -1L;
    public final List<Offer> offers = new ArrayList<Offer>();
    private final Map<String, Integer> boughtMask = new HashMap<String, Integer>();

    public EntityArcaneMerchant(World w) {
        super(w);
        this.setSize(0.6f, 1.95f);
        this.enablePersistence();
        for (EntityEquipmentSlot s : EntityEquipmentSlot.values()) {
            this.setDropChance(s, 0.0f);
        }
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new EntityAIWatchClosest(this, EntityPlayer.class, 10.0f));
        this.tasks.addTask(2, new EntityAILookIdle(this));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(100.0);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.22);
    }

    public void setup(long departTick, Random r) {
        this.departTick = departTick;
        this.setCustomNameTag("\u00a76\u2726 " + NAMES[r.nextInt(NAMES.length)]);
        this.setAlwaysRenderNameTag(true);
        this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.ENCHANTED_BOOK));
        this.rollOffers(r);
    }

    private void rollOffers(Random r) {
        this.offers.clear();
        List<Integer> slots = new ArrayList<Integer>();
        for (int i = 0; i < 10; ++i) {
            slots.add(i);
        }
        Collections.shuffle(slots, r);
        Set<String> used = new HashSet<String>();
        for (int cat : slots) {
            if (this.offers.size() >= 4) {
                break;
            }
            Offer o = makeOffer(cat, r);
            if (o != null && used.add(o.spec)) {
                this.offers.add(o);
            }
        }
    }

    private static Offer makeOffer(int cat, Random r) {
        Offer o = new Offer();
        switch (cat) {
            case 0: {
                // High-rank Gate Key (C=2, B=3, A=4, rare S=5)
                int rank = r.nextInt(10) == 0 ? 5 : (2 + r.nextInt(3));
                int[] base = {60, 140, 280, 480, 760, 1200};
                o.spec = "gatekey:" + rank;
                o.origPrice = base[rank];
                o.price = Math.max(80, (int) Math.round(o.origPrice * 0.72));
                o.rarity = rank >= 5 ? 2 : (rank >= 3 ? 1 : 0);
                o.badge = rank >= 5 ? "S-RANK" : "-28%";
                return o;
            }
            case 1: {
                o.spec = "undyingarcana:abyssal_key";
                o.origPrice = 350;
                o.price = 245;
                o.rarity = 1;
                o.badge = "-30%";
                return o;
            }
            case 2: {
                o.spec = "undyingarcana:echo_vessel";
                o.origPrice = 120;
                o.price = 80;
                o.rarity = 0;
                o.badge = "-33%";
                return o;
            }
            case 3: {
                o.spec = "undyingarcana:mythic_core";
                o.origPrice = 750;
                o.price = 520;
                o.rarity = 2;
                o.badge = "MYTHIC";
                return o;
            }
            case 4: {
                o.spec = "undyingarcana:relic_shard*6";
                o.origPrice = 240;
                o.price = 160;
                o.rarity = 0;
                o.badge = "-33%";
                return o;
            }
            case 5: {
                // High-quality rolled Relic (Quality 3-4)
                int q = r.nextInt(3) == 0 ? 4 : 3;
                o.spec = "relic:" + Relics.shopDef(r).id + ":" + q;
                o.origPrice = q == 4 ? 1600 : 1000;
                o.price = q == 4 ? 980 : 620;
                o.rarity = q == 4 ? 2 : 1;
                o.badge = "-38%";
                return o;
            }
            case 6: {
                // Rare Gem
                int gi = 18 + r.nextInt(Math.max(1, Gear.GEM.length - 18));
                o.spec = "undyingarcana:gem_" + Gear.GEM[gi];
                o.origPrice = 800;
                o.price = 480;
                o.rarity = 2;
                o.badge = "-40%";
                return o;
            }
            case 7: {
                // Alchemical Elixir 2-Pack (15-min combat/fortune buffs)
                String eid = ArcaneElixirs.ID[r.nextInt(ArcaneElixirs.ID.length)];
                o.spec = "undyingarcana:" + eid + "*2";
                o.origPrice = 240;
                o.price = 155;
                o.rarity = 1;
                o.badge = "-35%";
                return o;
            }
            case 8: {
                // Custom Arcane Enchanted Book (12 custom enchantments!)
                int n = Math.max(1, ArcaneEnchants.ALL.size());
                int idx = r.nextInt(n);
                int maxLv = ArcaneEnchants.ALL.isEmpty() ? 1 : Math.max(1, ArcaneEnchants.ALL.get(idx).getMaxLevel());
                int lv = maxLv > 1 && r.nextInt(3) == 0 ? maxLv : (1 + r.nextInt(maxLv));
                o.spec = "enchbook:" + idx + ":" + lv;
                o.origPrice = 260 + lv * 90;
                o.price = (int) Math.round(o.origPrice * 0.65);
                o.rarity = (idx == 0 || lv == maxLv) ? 2 : 1;
                o.badge = idx == 0 ? "SOULBOUND" : "-35%";
                return o;
            }
            default: {
                // Arcane Art Scroll or Martial Manual
                if (r.nextBoolean() && SpellArts.ART.length > 0) {
                    o.spec = "arcane:" + r.nextInt(SpellArts.ART.length);
                    o.origPrice = 350;
                    o.price = 190;
                } else {
                    o.spec = "manual:" + (1 + r.nextInt(Math.max(1, Martial.ID.length - 1)));
                    o.origPrice = 300;
                    o.price = 165;
                }
                o.rarity = 1;
                o.badge = "-45%";
                return o;
            }
        }
    }

    public int maskOf(EntityPlayer p) {
        Integer m = this.boughtMask.get(p.getUniqueID().toString());
        return m == null ? 0 : m.intValue();
    }

    public String toClientJson(EntityPlayer p, int... says) {
        Payload pay = new Payload();
        pay.entityId = this.getEntityId();
        pay.coins = Coins.balance(p);
        pay.says = says;
        long now = this.world.getTotalWorldTime();
        pay.leftSec = this.departTick > now ? (int) ((this.departTick - now) / 20L) : 0;
        pay.merchantName = this.hasCustomName() ? this.getCustomNameTag() : "\u00a76\u2726 Traveling Arcane Merchant";
        int mask = this.maskOf(p);
        for (int i = 0; i < this.offers.size(); ++i) {
            Offer src = this.offers.get(i);
            Offer copy = new Offer();
            copy.spec = src.spec;
            copy.price = RelicFx.price(p, src.price);
            copy.origPrice = src.origPrice;
            copy.rarity = src.rarity;
            copy.badge = src.badge;
            copy.bought = (mask & (1 << i)) != 0;
            pay.offers.add(copy);
        }
        return GSON.toJson(pay);
    }

    public boolean buy(EntityPlayerMP p, int idx) {
        if (idx < 0 || idx >= this.offers.size() || this.isDead) {
            return false;
        }
        if (p.getDistanceSq(this) > 100.0) {
            p.sendStatusMessage(new TextComponentString("\u00a7cMove closer to the Traveling Merchant."), true);
            return false;
        }
        int mask = this.maskOf(p);
        if ((mask & (1 << idx)) != 0) {
            p.sendStatusMessage(new TextComponentString("\u00a77You already claimed this traveling deal."), true);
            return false;
        }
        Offer o = this.offers.get(idx);
        int cost = RelicFx.price(p, o.price);
        if (!Coins.spend(p, cost)) {
            p.sendStatusMessage(new TextComponentString("\u00a7cNeed " + cost + " Soul Coins."), true);
            return false;
        }
        ItemStack give = Shop.stack(o.spec);
        if (give.isEmpty()) {
            Coins.add(p, cost);
            return false;
        }
        Econ.give(p, give);
        this.boughtMask.put(p.getUniqueID().toString(), mask | (1 << idx));
        Quests.recordAction(p, "merchant_trade", 1);
        p.inventoryContainer.detectAndSendChanges();
        Fx.sound(p.world, this.posX, this.posY, this.posZ, ModSounds.id("merchant_bell"), 0.85f, 1.15f);
        Fx.at(p.world, Fx.TIERUP, Fx.HOLY, this.posX, this.posY + 1.1, this.posZ, 1.2);
        p.sendStatusMessage(new TextComponentString("\u00a76Purchased \u00a7e" + give.getDisplayName() + " \u00a76for " + cost + " Soul Coins!"), true);
        SkillNet.NET.sendTo(new SkillNet.MsgOpen(6, this.toClientJson(p)), p);
        return true;
    }

    @Override
    protected boolean processInteract(EntityPlayer p, EnumHand hand) {
        if (hand != EnumHand.MAIN_HAND) {
            return true;
        }
        if (!this.world.isRemote && p instanceof EntityPlayerMP) {
            if (this.offers.isEmpty()) {
                this.rollOffers(this.world.rand);
            }
            Fx.sound(this.world, this.posX, this.posY, this.posZ, ModSounds.id("merchant_bell"), 0.75f, 1.0f);
            SkillNet.NET.sendTo(new SkillNet.MsgOpen(6, this.toClientJson(p, Story.peddler((EntityPlayerMP) p))), (EntityPlayerMP) p);
        }
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (this.world.isRemote) {
            if (this.ticksExisted % 5 == 0) {
                double a = (this.ticksExisted * 0.18) % (Math.PI * 2.0);
                double px = this.posX + Math.cos(a) * 0.55;
                double pz = this.posZ + Math.sin(a) * 0.55;
                this.world.spawnParticle(EnumParticleTypes.END_ROD, px, this.posY + 0.3 + this.rand.nextDouble() * 1.4, pz, 0.0, 0.02, 0.0);
            }
            return;
        }
        // Fallback cleanup if WorldEvents data was reset or entity lingered past departTick
        if (this.departTick > 0L && this.world.getTotalWorldTime() > this.departTick + 40L) {
            Fx.at(this.world, Fx.NOVA, Fx.HOLY, this.posX, this.posY + 1.0, this.posZ, 1.5);
            this.setDead();
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return source == DamageSource.OUT_OF_WORLD && super.attackEntityFrom(source, amount);
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound n) {
        super.writeEntityToNBT(n);
        n.setLong("departTick", this.departTick);
        NBTTagList ol = new NBTTagList();
        for (Offer o : this.offers) {
            NBTTagCompound oc = new NBTTagCompound();
            oc.setString("spec", o.spec);
            oc.setInteger("price", o.price);
            oc.setInteger("orig", o.origPrice);
            oc.setInteger("rarity", o.rarity);
            oc.setString("badge", o.badge);
            ol.appendTag(oc);
        }
        n.setTag("offers", ol);
        NBTTagCompound bm = new NBTTagCompound();
        for (Map.Entry<String, Integer> e : this.boughtMask.entrySet()) {
            bm.setInteger(e.getKey(), e.getValue());
        }
        n.setTag("bought", bm);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound n) {
        super.readEntityFromNBT(n);
        this.departTick = n.hasKey("departTick") ? n.getLong("departTick") : -1L;
        this.offers.clear();
        NBTTagList ol = n.getTagList("offers", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < ol.tagCount(); ++i) {
            NBTTagCompound oc = ol.getCompoundTagAt(i);
            Offer o = new Offer();
            o.spec = oc.getString("spec");
            o.price = oc.getInteger("price");
            o.origPrice = oc.getInteger("orig");
            o.rarity = oc.getInteger("rarity");
            o.badge = oc.getString("badge");
            this.offers.add(o);
        }
        this.boughtMask.clear();
        NBTTagCompound bm = n.getCompoundTag("bought");
        for (String k : bm.getKeySet()) {
            this.boughtMask.put(k, bm.getInteger(k));
        }
    }
}
