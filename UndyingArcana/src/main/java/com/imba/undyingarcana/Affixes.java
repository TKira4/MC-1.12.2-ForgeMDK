package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BossInfo;
import net.minecraft.world.BossInfoServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * Elite affixes shared by zombies, faction mobs and bandits. A mob carries a bit mask: one bit per affix, plus
 * CHAMPION for the mini-boss tier (three affixes, a boss bar, twice the elite health).
 */
public final class Affixes {
    public static final int SHIELDED = 1, SWIFT = 2, VAMPIRIC = 4, SPLITTER = 8, BOMBER = 16, WARDED = 32;
    public static final int BLINKING = 64, THORNED = 128, SUMMONER = 256, FROZEN = 512, ENRAGED = 1024, MENDING = 2048;
    public static final int CHAMPION = 1 << 16;
    public static final String[] NAMES = {"Shielded", "Swift", "Vampiric", "Splitter", "Bomber", "Warded",
            "Blinking", "Thorned", "Summoner", "Frozen", "Enraged", "Mending"};
    public static final int ALL = (1 << NAMES.length) - 1;
    /** One-line effect of each affix, for the guide book and /uazombie. */
    public static final String[] INFO = {
            "starts with a shield of 40% of its health and raises it again once at half health",
            "moves 40% faster",
            "heals 40% of its damage on every hit",
            "splits into two lesser monsters of its kind when it dies",
            "explodes when it dies (no block damage)",
            "takes 40% less magic damage",
            "blinks behind a target more than 6 blocks away, every 6 s",
            "returns 25% of melee damage to the attacker",
            "calls two lesser monsters of its kind every 15 s (at most 4 alive)",
            "slows on every hit and leaves a freezing burst when it dies",
            "below 40% health it deals 40% more damage and moves 25% faster",
            "heals nearby allies of its kind by 5% of their health every 3 s"};
    private static final EnumParticleTypes[] AURA = {EnumParticleTypes.ENCHANTMENT_TABLE, EnumParticleTypes.CLOUD, EnumParticleTypes.REDSTONE,
            EnumParticleTypes.SLIME, EnumParticleTypes.FLAME, EnumParticleTypes.SPELL_INSTANT, EnumParticleTypes.PORTAL, EnumParticleTypes.CRIT,
            EnumParticleTypes.SPELL_WITCH, EnumParticleTypes.SNOW_SHOVEL, EnumParticleTypes.VILLAGER_ANGRY, EnumParticleTypes.HEART};
    private static final UUID ENRAGE_DMG = UUID.fromString("6f1d2b2e-5a0c-4c55-9f0e-3b7f1a1c0a01");
    private static final UUID ENRAGE_SPD = UUID.fromString("6f1d2b2e-5a0c-4c55-9f0e-3b7f1a1c0a02");
    static final Map<EntityLiving, BossInfoServer> BARS = new WeakHashMap<>();

    /** A mob that can carry affixes. */
    public interface Holder {
        int affixes();

        void setAffixes(int mask);

        /** A plain, unspawned monster of this mob's kind at its feet, for Splitter and Summoner. */
        EntityLiving minion();
    }

    private Affixes() {
    }

    public static int of(Entity e) {
        return e instanceof Holder ? ((Holder) e).affixes() : 0;
    }

    public static boolean isElite(Entity e) {
        return (of(e) & (ALL | CHAMPION)) != 0;
    }

    public static boolean isChampion(Entity e) {
        return (of(e) & CHAMPION) != 0;
    }

    public static boolean has(Entity e, int affix) {
        return (of(e) & affix) != 0;
    }

    /** This week's chance that a spawning monster is an elite. */
    public static float chance(long week) {
        Balance.Config bc = Balance.get();
        return Math.min(bc.eliteMax, bc.eliteBase + bc.elitePerWeek * (float) week);
    }

    /** Rolls an elite: 0 for a plain monster. A second affix from week 2 (1 in 3), a third from week 6 (1 in 4). */
    public static int roll(Random r, long week, float chanceMul) {
        if (r.nextFloat() >= chance(week) * chanceMul) {
            return 0;
        }
        int n = 1 + (week >= 2L && r.nextInt(3) == 0 ? 1 : 0) + (week >= 6L && r.nextInt(4) == 0 ? 1 : 0);
        return pick(r, n);
    }

    /** n different random affixes. */
    public static int pick(Random r, int n) {
        int m = 0;
        while (Integer.bitCount(m) < Math.min(n, NAMES.length)) {
            m |= 1 << r.nextInt(NAMES.length);
        }
        return m;
    }

    public static int champion(Random r) {
        return CHAMPION | pick(r, 3);
    }

    /** "§6Swift Vampiric " for an elite, "§cChampion Swift Vampiric Thorned " for a champion. */
    public static String prefix(int m) {
        StringBuilder sb = new StringBuilder((m & CHAMPION) != 0 ? "§cChampion " : "§6");
        for (int i = 0; i < NAMES.length; ++i) {
            if ((m & 1 << i) != 0) {
                sb.append(NAMES[i]).append(' ');
            }
        }
        return sb.toString();
    }

    /** Index of the lowest affix, for its aura colour. */
    static int main(int m) {
        int a = m & ALL;
        return a == 0 ? 0 : Integer.numberOfTrailingZeros(a);
    }

    /**
     * Makes the mob an elite (or champion) on top of its own stats: call once, after its setup. hpMul is the health
     * of a plain elite (a champion gets twice that); damage x1.3 (champion x1.5). base is the name after the affixes.
     * A mob that cannot carry affixes stays plain: this runs in the server tick, where a bad cast stops the server.
     */
    public static void apply(EntityLiving e, int m, double hpMul, String base) {
        if (!(e instanceof Holder)) {
            org.apache.logging.log4j.LogManager.getLogger("UndyingArcana").warn("{} cannot carry affixes: it stays a plain monster", e.getClass().getName());
            return;
        }
        ((Holder) e).setAffixes(m);
        if ((m & (ALL | CHAMPION)) == 0) {
            return;
        }
        boolean champ = (m & CHAMPION) != 0;
        IAttributeInstance hp = e.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH);
        hp.setBaseValue(hp.getBaseValue() * (champ ? hpMul * 2.0 : hpMul));
        IAttributeInstance dmg = e.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.setBaseValue(dmg.getBaseValue() * (champ ? 1.5 : 1.3));
        }
        if ((m & SWIFT) != 0) {
            IAttributeInstance sp = e.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
            sp.setBaseValue(sp.getBaseValue() * 1.4);
        }
        if (champ) {
            IAttributeInstance kb = e.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE);
            kb.setBaseValue(Math.max(kb.getBaseValue(), 0.6));
        }
        e.setHealth(e.getMaxHealth());
        if ((m & SHIELDED) != 0) {
            e.setAbsorptionAmount(e.getMaxHealth() * 0.4f);
        }
        e.setCustomNameTag(prefix(m) + base);
    }

    /** XP of an elite: x3, a champion x6. */
    public static int xp(int m, int xp) {
        return (m & CHAMPION) != 0 ? xp * 6 : ((m & ALL) != 0 ? xp * 3 : xp);
    }

    // ------------------------------------------------------------------ behaviour

    /** Every tick, server side. */
    public static void tick(EntityLiving e) {
        int m = of(e);
        if (m == 0 || e.world.isRemote || !e.isEntityAlive()) {
            return;
        }
        BossInfoServer bar = BARS.get(e);
        if (bar != null && e.ticksExisted % 5 == 0) {
            bar.setPercent(e.getHealth() / e.getMaxHealth());
        }
        WorldServer ws = (WorldServer) e.world;
        if (e.ticksExisted % 40 == 0) {
            ws.spawnParticle(AURA[main(m)], e.posX, e.posY + e.height * 0.6, e.posZ, 6, e.width * 0.4, e.height * 0.3, e.width * 0.4, 0.02);
            if ((m & CHAMPION) != 0) {
                ws.spawnParticle(EnumParticleTypes.FLAME, e.posX, e.posY + 0.1, e.posZ, 10, e.width * 0.6, 0.05, e.width * 0.6, 0.01);
            }
        }
        if (e.ticksExisted % 20 != 0) {
            return;
        }
        NBTTagCompound d = e.getEntityData();
        long now = e.world.getTotalWorldTime();
        EntityLivingBase t = e.getAttackTarget();
        boolean fighting = t != null && t.isEntityAlive();
        if ((m & SHIELDED) != 0 && !d.getBoolean("uaShieldRef") && e.getHealth() < e.getMaxHealth() * 0.5f) {
            d.setBoolean("uaShieldRef", true);
            e.setAbsorptionAmount(e.getMaxHealth() * 0.3f);
            Fx.at(e.world, Fx.M_DOME, Fx.HOLY, e.posX, e.posY + e.height * 0.5, e.posZ, e.width * 1.6);
        }
        if ((m & ENRAGED) != 0 && !d.getBoolean("uaEnraged") && e.getHealth() < e.getMaxHealth() * 0.4f) {
            d.setBoolean("uaEnraged", true);
            enrage(e);
            Fx.at(e.world, Fx.AURA, Fx.BLOOD, e.posX, e.posY + e.height * 0.5, e.posZ, e.width * 2.0);
            Fx.sound(e, "minecraft:entity.polar_bear.warning", 1.0f, 0.7f);
        }
        if ((m & BLINKING) != 0 && fighting && now >= d.getLong("uaBlinkAt")) {
            double dd = e.getDistanceSq(t);
            if (dd > 36.0 && dd < 900.0 && blink(e, t)) {
                d.setLong("uaBlinkAt", now + 120L);
            }
        }
        if ((m & SUMMONER) != 0 && fighting && now >= d.getLong("uaSumAt")) {
            d.setLong("uaSumAt", now + 300L);
            summon(e, t, 2, 4);
        }
        if ((m & MENDING) != 0 && e.ticksExisted % 60 == 0) {
            mend(e);
        }
    }

    /** Mending: heals hurt allies of the mob's kind within 8 blocks by 5%. Returns how many. */
    static int mend(EntityLiving e) {
        int n = 0;
        for (EntityLiving a : e.world.getEntitiesWithinAABB(e.getClass(), e.getEntityBoundingBox().grow(8.0), x -> x.isEntityAlive() && x.getHealth() < x.getMaxHealth())) {
            a.heal(a.getMaxHealth() * 0.05f);
            Fx.at(e.world, Fx.HEAL, Fx.HEALING, a.posX, a.posY + a.height * 0.6, a.posZ, 0.6);
            ++n;
        }
        return n;
    }

    /** Re-applies the enrage bonus after a reload. */
    static void enrage(EntityLiving e) {
        IAttributeInstance dmg = e.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
        if (dmg != null && dmg.getModifier(ENRAGE_DMG) == null) {
            dmg.applyModifier(new AttributeModifier(ENRAGE_DMG, "ua enraged", 0.4, 1));
        }
        IAttributeInstance sp = e.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        if (sp.getModifier(ENRAGE_SPD) == null) {
            sp.applyModifier(new AttributeModifier(ENRAGE_SPD, "ua enraged", 0.25, 1));
        }
    }

    /** Steps behind the target (open floor only). */
    static boolean blink(EntityLiving e, EntityLivingBase t) {
        Vec3d look = t.getLookVec();
        Vec3d back = new Vec3d(-look.x, 0.0, -look.z);
        if (back.lengthSquared() < 1.0E-4) {
            back = new Vec3d(1.0, 0.0, 0.0);
        }
        back = back.normalize();
        for (double dist : new double[]{1.8, 1.2, 2.6}) {
            BlockPos c = new BlockPos(t.posX + back.x * dist, t.posY, t.posZ + back.z * dist);
            for (int dy : new int[]{0, 1, -1}) {
                BlockPos p = c.up(dy);
                if (e.world.isAirBlock(p) && e.world.isAirBlock(p.up()) && e.world.getBlockState(p.down()).getMaterial().isSolid()) {
                    WorldServer ws = (WorldServer) e.world;
                    ws.spawnParticle(EnumParticleTypes.PORTAL, e.posX, e.posY + e.height * 0.5, e.posZ, 30, 0.3, 0.6, 0.3, 0.4);
                    e.setPositionAndUpdate(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                    e.faceEntity(t, 180.0f, 90.0f);
                    ws.spawnParticle(EnumParticleTypes.PORTAL, e.posX, e.posY + e.height * 0.5, e.posZ, 30, 0.3, 0.6, 0.3, 0.4);
                    e.playSound(SoundEvents.ENTITY_ENDERMEN_TELEPORT, 1.0f, 1.2f);
                    return true;
                }
            }
        }
        return false;
    }

    /** Calls up to n lesser monsters, keeping at most cap alive. Returns how many came. */
    static int summon(EntityLiving e, EntityLivingBase t, int n, int cap) {
        int id = e.getEntityId();
        int mine = e.world.getEntitiesWithinAABB(EntityLiving.class, e.getEntityBoundingBox().grow(24.0),
                x -> x.isEntityAlive() && x.getEntityData().getInteger("ua_summoner") == id).size();
        int made = 0;
        for (int i = 0; i < n && mine < cap; ++i) {
            EntityLiving mi = spot(e, ((Holder) e).minion());
            if (mi == null) {
                continue;
            }
            mi.getEntityData().setInteger("ua_summoner", id);
            if (mi instanceof EntityUAZombie) {
                ((EntityUAZombie) mi).owner = e.getUniqueID();
            } else if (mi instanceof EntityFaction) {
                ((EntityFaction) mi).summoner = id;
            } else {
                mi.addTag("ua_minion");
            }
            mi.setAttackTarget(t);
            e.world.spawnEntity(mi);
            Fx.at(e.world, Fx.v(Fx.PILLAR, 2), Fx.NECRO, mi.posX, mi.posY, mi.posZ, 1.0);
            ++mine;
            ++made;
        }
        return made;
    }

    /** Puts a minion on open floor next to the mob, or null. */
    private static EntityLiving spot(EntityLiving e, EntityLiving mi) {
        if (mi == null) {
            return null;
        }
        Random r = e.getRNG();
        for (int k = 0; k < 8; ++k) {
            BlockPos p = new BlockPos(e.posX + r.nextInt(5) - 2, e.posY, e.posZ + r.nextInt(5) - 2);
            for (int dy : new int[]{0, 1, -1}) {
                BlockPos q = p.up(dy);
                if (e.world.isAirBlock(q) && e.world.isAirBlock(q.up()) && e.world.getBlockState(q.down()).getMaterial().isSolid()) {
                    mi.setLocationAndAngles(q.getX() + 0.5, q.getY(), q.getZ() + 0.5, r.nextFloat() * 360.0f, 0.0f);
                    return mi;
                }
            }
        }
        return null;
    }

    /** After a hit landed. */
    public static void onAttack(EntityLiving e, EntityLivingBase t) {
        int m = of(e);
        if (m == 0 || e.world.isRemote) {
            return;
        }
        if ((m & VAMPIRIC) != 0) {
            IAttributeInstance dmg = e.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
            e.heal((float) (dmg == null ? 4.0 : dmg.getAttributeValue()) * 0.4f);
            Fx.at(e.world, Fx.HEAL, Fx.BLOOD, e.posX, e.posY + e.height * 0.6, e.posZ, 0.6);
        }
        if ((m & FROZEN) != 0) {
            t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
            ((WorldServer) e.world).spawnParticle(EnumParticleTypes.SNOW_SHOVEL, t.posX, t.posY + t.height * 0.5, t.posZ, 12, 0.3, 0.4, 0.3, 0.05);
        }
    }

    /** Before damage is taken: returns the damage to take (Warded on mobs that have no magic resist of their own, Thorned). */
    public static float onHurt(EntityLiving e, DamageSource s, float amount) {
        int m = of(e);
        if (m == 0 || e.world.isRemote || amount <= 0.0f) {
            return amount;
        }
        boolean magic = Pierce.isMagic(s);
        if ((m & WARDED) != 0 && magic && !(e instanceof EntityUAZombie)) {
            amount *= 0.6f;
        }
        Entity a = s.getTrueSource();
        if ((m & THORNED) != 0 && a instanceof EntityLivingBase && a != e && s.getImmediateSource() == a && !magic && !"thorns".equals(s.getDamageType())
                && e.hurtResistantTime <= e.maxHurtResistantTime / 2) {
            a.attackEntityFrom(DamageSource.causeThornsDamage(e), amount * 0.25f);
            ((WorldServer) e.world).spawnParticle(EnumParticleTypes.CRIT, a.posX, a.posY + a.height * 0.5, a.posZ, 8, 0.3, 0.3, 0.3, 0.1);
        }
        return amount;
    }

    /** On death: Bomber, Splitter, Frozen, and the champion bar goes away. */
    public static void onDeath(EntityLiving e, DamageSource s) {
        int m = of(e);
        BossInfoServer bar = BARS.remove(e);
        if (bar != null) {
            for (EntityPlayerMP p : new ArrayList<>(bar.getPlayers())) {
                bar.removePlayer(p);
            }
        }
        if (m == 0 || e.world.isRemote) {
            return;
        }
        if ((m & BOMBER) != 0) {
            e.world.newExplosion(e, e.posX, e.posY + 0.5, e.posZ, 2.5f, false, false);
        }
        if ((m & SPLITTER) != 0) {
            for (int i = 0; i < 2; ++i) {
                EntityLiving mi = ((Holder) e).minion();
                if (mi != null) {
                    mi.setLocationAndAngles(e.posX + e.getRNG().nextGaussian() * 0.5, e.posY, e.posZ + e.getRNG().nextGaussian() * 0.5, e.getRNG().nextFloat() * 360.0f, 0.0f);
                    mi.setAttackTarget(e.getAttackTarget());
                    e.world.spawnEntity(mi);
                }
            }
        }
        if ((m & FROZEN) != 0) {
            Fx.at(e.world, Fx.NOVA, Fx.ICE, e.posX, e.posY + 0.3, e.posZ, 4.0);
            for (EntityLivingBase v : e.world.getEntitiesWithinAABB(EntityLivingBase.class, e.getEntityBoundingBox().grow(4.0),
                    x -> x.isEntityAlive() && (x instanceof EntityPlayer || !(x.getClass() == e.getClass())))) {
                v.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 80, 2));
            }
        }
    }

    /** A champion shows a boss bar to players tracking it. */
    public static void track(EntityLiving e, EntityPlayerMP p, boolean add) {
        if (!add) {
            BossInfoServer bar = BARS.get(e);
            if (bar != null) {
                bar.removePlayer(p);
            }
            return;
        }
        if (!isChampion(e)) {
            return;
        }
        BossInfoServer bar = BARS.computeIfAbsent(e, k -> new BossInfoServer(k.getDisplayName(), BossInfo.Color.YELLOW, BossInfo.Overlay.NOTCHED_6));
        bar.addPlayer(p);
    }

    /** Scale for renderers: elites 1.1, champions 1.25. */
    public static float renderScale(int m) {
        return (m & CHAMPION) != 0 ? 1.25f : ((m & ALL) != 0 ? 1.1f : 1.0f);
    }

    static void readState(EntityLiving e) {
        if (e.getEntityData().getBoolean("uaEnraged")) {
            enrage(e);
        }
    }

    static World w(Entity e) {
        return e.world;
    }
}
