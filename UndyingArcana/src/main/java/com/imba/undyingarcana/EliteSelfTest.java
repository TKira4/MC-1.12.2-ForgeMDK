package com.imba.undyingarcana;

import java.util.List;
import java.util.Random;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

/** Selftest of the 0.16 elites: roll rates, the twelve affixes, faction and bandit elites, champions. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = UndyingArcana.MODID)
public class EliteSelfTest {
    /** Why the last hit on the test player was refused, for the failure message. */
    static String why = "";
    static boolean watch;

    @net.minecraftforge.fml.common.eventhandler.SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST, receiveCanceled = true)
    public static void onAttack(net.minecraftforge.event.entity.living.LivingAttackEvent e) {
        if (watch && e.getEntityLiving() instanceof ClanSelfTest.TP) {
            why = "attack event " + (e.isCanceled() ? "cancelled" : "passed") + " amount " + e.getAmount();
        }
    }

    /** The test floor: a stone platform high above the land, so the seed's terrain never matters. */
    static BlockPos P;

    static void floor(WorldServer w, BlockPos at, int rx, int rz) {
        for (int cx = (at.getX() - rx >> 4) - 2; cx <= (at.getX() + rx >> 4) + 2; ++cx) {
            for (int cz = (at.getZ() - rz >> 4) - 2; cz <= (at.getZ() + rz >> 4) + 2; ++cz) {
                w.getChunkProvider().provideChunk(cx, cz);
            }
        }
        for (int dx = -rx; dx <= rx; ++dx) {
            for (int dz = -rz; dz <= rz; ++dz) {
                w.setBlockState(at.add(dx, -1, dz), Blocks.STONE.getDefaultState(), 2);
                for (int dy = 0; dy < 8; ++dy) {
                    w.setBlockState(at.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
    }

    static EntityUAZombie zombie(WorldServer w, BlockPos at, ZType t, int affixes) {
        EntityUAZombie z = new EntityUAZombie(w);
        z.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0f, 0.0f);
        z.setup(t, affixes, false, false);
        z.setNoAI(true);
        w.spawnEntity(z);
        return z;
    }

    static void kill(EntityLiving e) {
        e.attackEntityFrom(DamageSource.OUT_OF_WORLD, 1.0E6f);
        if (e.isEntityAlive()) {
            e.setHealth(0.0f);
            e.onDeath(DamageSource.OUT_OF_WORLD);
        }
        e.setDead();
    }

    static void run(ClanSelfTest.Run r) {
        WorldServer w = r.w;
        P = new BlockPos(r.s.getX() + 300, 200, r.s.getZ());
        floor(w, P, 30, 20);
        // ---- roll rates
        Random rnd = new Random(11L);
        int[] weeks = {0, 8};
        for (long week : weeks) {
            int n = 4000, elites = 0, maxBits = 0, three = 0;
            for (int i = 0; i < n; ++i) {
                int m = Affixes.roll(rnd, week, 1.0f);
                if (m != 0) {
                    ++elites;
                }
                maxBits = Math.max(maxBits, Integer.bitCount(m));
                three += Integer.bitCount(m) == 3 ? 1 : 0;
            }
            float want = Affixes.chance(week), got = elites / (float) n;
            r.check(Math.abs(got - want) < want * 0.25f && maxBits <= (week >= 6 ? 3 : 1) && (week < 6 || three > 0),
                    String.format("elite rate week %d: %.1f%% (want %.1f%%), up to %d affixes", week, got * 100.0f, want * 100.0f, maxBits));
        }
        boolean distinct = true;
        for (int i = 0; i < 500; ++i) {
            distinct &= Integer.bitCount(Affixes.pick(rnd, 3)) == 3;
        }
        r.check(distinct && Integer.bitCount(Affixes.champion(rnd) & Affixes.ALL) == 3, "affix picks never repeat an affix; a champion has three");
        // ---- a zombie elite
        EntityUAZombie plain = zombie(w, P.add(-20, 0, -10), ZType.WALKER, 0);
        EntityUAZombie el = zombie(w, P.add(-18, 0, -10), ZType.WALKER, Affixes.SWIFT | Affixes.THORNED);
        r.check(el.getCustomNameTag().startsWith("§6Swift Thorned") && Math.abs(el.getMaxHealth() - plain.getMaxHealth() * 2.0f) < 0.5f
                        && Affixes.isElite(el) && !Affixes.isElite(plain),
                "elite zombie: named for its affixes, double health (" + el.getCustomNameTag() + ", " + el.getMaxHealth() + "/" + plain.getMaxHealth() + ")");
        NBTTagCompound tag = new NBTTagCompound();
        el.writeEntityToNBT(tag);
        tag.setByte("UAAffix", (byte) (Affixes.VAMPIRIC | Affixes.WARDED));
        EntityUAZombie old = new EntityUAZombie(w);
        old.readEntityFromNBT(tag);
        NBTTagCompound tag2 = new NBTTagCompound();
        el.writeEntityToNBT(tag2);
        EntityUAZombie now = new EntityUAZombie(w);
        now.readEntityFromNBT(tag2);
        r.check(old.affixes() == (Affixes.VAMPIRIC | Affixes.WARDED) && now.affixes() == (Affixes.SWIFT | Affixes.THORNED), "zombies saved before 0.16 keep their affixes");
        // ---- Thorned: a melee hit comes back
        ClanSelfTest.TP tp = WeaponSelfTest.fighter(r, "EliteTester", P.add(-16, -1, -10), ItemStack.EMPTY);
        tp.makeVulnerable(1000.0f);
        w.spawnEntity(tp);
        float hp0 = tp.getHealth();
        el.hurtResistantTime = 0;
        tp.readySwing();
        tp.attackTargetEntityWithCurrentItem(el);
        r.check(tp.getHealth() < hp0, "Thorned returns melee damage (" + hp0 + " -> " + tp.getHealth() + ")");
        // ---- Shielded, Vampiric, Frozen
        EntityUAZombie sh = zombie(w, P.add(-14, 0, -10), ZType.WALKER, Affixes.SHIELDED);
        r.check(sh.getAbsorptionAmount() > 0.0f, "Shielded starts with a shield (" + sh.getAbsorptionAmount() + ")");
        EntityUAZombie va = zombie(w, P.add(-15, 0, -9), ZType.WALKER, Affixes.VAMPIRIC | Affixes.FROZEN);
        va.setHealth(va.getMaxHealth() * 0.5f);
        float vh = va.getHealth(), th = tp.getHealth();
        tp.hurtResistantTime = 0;
        tp.clearActivePotions();
        why = "no attack event";
        watch = true;
        // a mob's melee on a player lands after a short windup (CombatActive): the same calls as that delayed strike
        boolean[] hit = {false};
        CombatActive.runRawHit(() -> hit[0] = tp.attackEntityFrom(DamageSource.causeMobDamage(va), 5.0f));
        if (hit[0]) {
            CombatActive.applyMobMeleeExtras(va, tp, 5.0f);
        }
        boolean landed = hit[0];
        watch = false;
        r.check(landed && va.getHealth() > vh, "Vampiric heals on a hit (" + vh + " -> " + va.getHealth() + "; landed " + landed + ", player " + th + " -> " + tp.getHealth()
                + ", " + why + ", hurt time " + tp.hurtResistantTime + ")");
        r.check(tp.isPotionActive(MobEffects.SLOWNESS), "Frozen slows on a hit");
        EntityUAZombie bog = zombie(w, P.add(-15, 0, -11), ZType.WALKER, 0);

        bog.setVariant(BiomeZombies.BOG);
        tp.clearActivePotions();
        tp.hurtResistantTime = 0;
        CombatActive.runRawHit(() -> tp.attackEntityFrom(DamageSource.causeMobDamage(bog), 2.0f));
        CombatActive.applyMobMeleeExtras(bog, tp, 2.0f);
        r.check(tp.isPotionActive(MobEffects.POISON), "a Bog zombie's hit poisons a player (the delayed melee strike applies biome effects)");
        // ---- Enraged
        EntityUAZombie en = zombie(w, P.add(-12, 0, -10), ZType.WALKER, Affixes.ENRAGED);
        double d0 = en.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
        en.setHealth(en.getMaxHealth() * 0.3f);
        en.ticksExisted = 20;
        Affixes.tick(en);
        double d1 = en.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
        r.check(Math.abs(d1 - d0 * 1.4) < 0.05, String.format("Enraged hits 40%% harder below 40%% health (%.1f -> %.1f)", d0, d1));
        // ---- Blinking: steps behind the target (which faces +X)
        EntityUAZombie bl = zombie(w, P.add(-6, 0, -10), ZType.WALKER, Affixes.BLINKING);
        boolean blinked = Affixes.blink(bl, tp);
        r.check(blinked && bl.getDistance(tp) < 3.0 && bl.posX < tp.posX, String.format("Blinking steps behind its target (%.1f blocks away)", bl.getDistance(tp)));
        // ---- Summoner: two at a time, at most four
        EntityUAZombie su = zombie(w, P.add(-20, 0, 6), ZType.WALKER, Affixes.SUMMONER);
        int s1 = Affixes.summon(su, tp, 2, 4), s2 = Affixes.summon(su, tp, 2, 4), s3 = Affixes.summon(su, tp, 2, 4);
        int id = su.getEntityId();
        List<EntityUAZombie> kin = w.getEntitiesWithinAABB(EntityUAZombie.class, su.getEntityBoundingBox().grow(24.0), x -> x.isEntityAlive() && x.getEntityData().getInteger("ua_summoner") == id);
        r.check(s1 == 2 && s2 == 2 && s3 == 0 && kin.size() == 4 && kin.get(0).owner != null, "Summoner calls two lesser kin at a time, four at most (" + s1 + "/" + s2 + "/" + s3 + ", " + kin.size() + " alive)");
        for (EntityUAZombie k : kin) {
            k.setDead();
        }
        // ---- Mending
        EntityUAZombie hurt = zombie(w, P.add(-16, 0, 6), ZType.WALKER, 0);
        hurt.setHealth(hurt.getMaxHealth() * 0.5f);
        float h0 = hurt.getHealth();
        EntityUAZombie me = zombie(w, P.add(-14, 0, 6), ZType.WALKER, Affixes.MENDING);
        int healed = Affixes.mend(me);
        r.check(healed >= 1 && hurt.getHealth() > h0, "Mending heals hurt kin nearby (" + h0 + " -> " + hurt.getHealth() + ")");
        // ---- Splitter
        EntityUAZombie sp = zombie(w, P.add(-10, 0, 6), ZType.WALKER, Affixes.SPLITTER);
        AxisAlignedBB box = sp.getEntityBoundingBox().grow(3.0);
        kill(sp);
        int split = w.getEntitiesWithinAABB(EntityUAZombie.class, box, EntityUAZombie::isEntityAlive).size();
        r.check(split == 2, "Splitter splits into two when it dies (" + split + ")");
        // ---- champion zombie
        EntityUAZombie ch = zombie(w, P.add(-4, 0, 6), ZType.WALKER, Affixes.champion(rnd));
        r.check(Affixes.isChampion(ch) && Integer.bitCount(ch.affixes() & Affixes.ALL) == 3 && Math.abs(ch.getMaxHealth() - plain.getMaxHealth() * 4.0f) < 0.5f
                        && ch.getCustomNameTag().startsWith("§cChampion"),
                "champion: three affixes, four times the health (" + ch.getCustomNameTag() + ", " + ch.getMaxHealth() + ")");
        Affixes.track(ch, tp, true);
        r.check(Affixes.BARS.containsKey(ch) && Affixes.BARS.get(ch).getPlayers().contains(tp), "a champion shows a boss bar");
        kill(ch);
        r.check(!Affixes.BARS.containsKey(ch), "the champion's bar goes when it dies");
        // ---- faction elites
        EntityFaction fp = EntityFaction.create(w, EntityFaction.CULTIST, false, P.getX() + 2.5, P.getY(), P.getZ() - 10.5);
        EntityFaction fe = EntityFaction.create(w, EntityFaction.CULTIST, false, P.getX() + 4.5, P.getY(), P.getZ() - 10.5).elite(Affixes.WARDED);
        w.spawnEntity(fp);
        w.spawnEntity(fe);
        float warded = Affixes.onHurt(fe, DamageSource.MAGIC, 10.0f);
        r.check(Math.abs(fe.getMaxHealth() - fp.getMaxHealth() * (float) EntityFaction.ELITE_HP) < 0.5f && fe.getCustomNameTag().startsWith("§6Warded")
                        && Affixes.isElite(fe) && Math.abs(warded - 6.0f) < 0.01f,
                "elite faction mob: x2.2 health, named, Warded takes 40% less magic (" + fe.getCustomNameTag() + ", " + fe.getMaxHealth() + ", " + warded + ")");
        EntityFaction pr = EntityFaction.create(w, EntityFaction.PRIEST, false, P.getX() + 8.5, P.getY(), P.getZ() - 10.5).elite(Affixes.SUMMONER);
        w.spawnEntity(pr);
        Affixes.summon(pr, tp, 2, 4);
        int pid = pr.getEntityId();
        List<EntityFaction> cult = w.getEntitiesWithinAABB(EntityFaction.class, pr.getEntityBoundingBox().grow(8.0), x -> x.summoner == pid);
        r.check(cult.size() == 2 && cult.get(0).kind() == EntityFaction.CULTIST && !Affixes.isElite(cult.get(0)), "a Summoner priest calls plain cultists (" + cult.size() + ")");
        // ---- bandit elites and a champion chief
        EntityBandit bp = new EntityBandit(w);
        bp.setup(EntityBandit.THUG);
        EntityBandit be = new EntityBandit(w);
        be.setup(EntityBandit.THUG);
        be.elite(Affixes.THORNED);
        r.check(Math.abs(be.getMaxHealth() - bp.getMaxHealth() * 2.0f) < 0.5f && be.getCustomNameTag().equals("§6Thorned Bandit"), "elite bandit: double health (" + be.getCustomNameTag() + ")");
        BanditCamps.Data d = BanditCamps.data(w);
        BanditCamps.Camp camp = BanditCamps.create(w, P.add(14, 0, 8), 3, rnd);
        int idx = d.camps.indexOf(camp);
        List<EntityBandit> gang = w.getEntities(EntityBandit.class, b -> b.isEntityAlive() && b.camp == idx);
        int champs = 0, elites = 0;
        for (EntityBandit b : gang) {
            champs += Affixes.isChampion(b) && b.type() == EntityBandit.CHIEF ? 1 : 0;
            elites += Affixes.isElite(b) && b.type() != EntityBandit.CHIEF ? 1 : 0;
        }
        r.check(champs == 1 && elites == 1, "a level 3 camp: a champion chief and an elite right hand (" + champs + "/" + elites + " of " + gang.size() + ")");
        for (EntityBandit b : gang) {
            b.setDead();
        }
        camp.cleared = true;
        if (idx == d.camps.size() - 1) {
            d.camps.remove(idx);
            d.markDirty();
        }
        // ---- clean up
        for (EntityLiving e : w.getEntitiesWithinAABB(EntityLiving.class, new AxisAlignedBB(P).grow(40.0, 12.0, 30.0))) {
            e.setDead();
        }
        tp.setDead();
        w.removeEntity(tp);
    }
}
