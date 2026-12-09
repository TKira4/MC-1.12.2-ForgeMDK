package com.imba.undyingarcana;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/** Self test for the 0.13.1 polish of the combat systems (weapons, spells, forms): exploits and fixes that a server can check. */
final class PolishSelfTest {
    static BlockPos P;
    static final boolean[] ran = new boolean[2];

    private PolishSelfTest() {
    }

    static void run(ClanSelfTest.Run r) {
        P = r.w.getTopSolidOrLiquidBlock(r.s.add(190, 0, -90));
        long now = r.w.getTotalWorldTime();

        // ---- cooldowns survive death (PlayerEvent.Clone copies za_cds)
        ClanSelfTest.TP a = DomainSelfTest.tp(r, "PlOld", P, ItemStack.EMPTY, 20, WeaponDps.WPN, WeaponDps.STR);
        ClanSelfTest.TP b = DomainSelfTest.tp(r, "PlNew", P.add(2, 0, 0), ItemStack.EMPTY, 20, WeaponDps.WPN, WeaponDps.STR);
        NBTTagCompound cds = new NBTTagCompound();
        cds.setLong("test", now + 400L);
        a.getEntityData().setTag("za_cds", cds);
        b.getEntityData().removeTag("za_cds");
        SkillServer.onClone(new PlayerEvent.Clone(b, a, true));
        r.check(b.getEntityData().getCompoundTag("za_cds").getLong("test") == now + 400L, "skill cooldowns carry over through death");

        // ---- the Breaker stance survives death, the combo does not
        MeleeCombat.toggleStance(a);
        int st0 = MeleeCombat.stance(a);
        MeleeCombat.onDeathCleanup(new LivingDeathEvent(a, DamageSource.GENERIC));
        r.check(st0 == 1 && MeleeCombat.stance(a) == 1, "Breaker stance is kept after death");

        // ---- Execution: small mobs die, big ones take a capped blow
        EntityUAZombie small = SpellSelfTest.zombie(r, a, 3.0, 0.0);
        float ks = MeleeCombat.execDamage(small);
        EntityThunderWarden boss = new EntityThunderWarden(r.w);
        float kb = MeleeCombat.execDamage(boss);
        r.check(ks >= small.getHealth() && kb < boss.getHealth() && Math.abs(kb - (30.0f + 0.08f * boss.getMaxHealth())) < 0.01f, "Execution kills a zombie, but a boss takes 30 + 8% max HP (" + kb + " of " + boss.getHealth() + ")");

        // ---- targets: form pets are never targets, villagers are not hostile
        EntityUAZombie pet = SpellSelfTest.zombie(r, a, -3.0, 0.0);
        pet.addTag(Forms.PET);
        r.check(SkillShapes.isTarget(small) && !SkillShapes.isTarget(pet), "beast form pets are not skill targets");
        r.check(Forms.hostile(small) && !Forms.hostile(new EntityVillager(r.w)), "auto-attacks (Storm Trail, magma aura) skip villagers");
        pet.setDead();

        // ---- a stray form pet (left by a crash or an unloaded chunk) is removed when it loads
        EntityWolf stray = new EntityWolf(r.w);
        stray.addTag(Forms.PET);
        EntityJoinWorldEvent join = new EntityJoinWorldEvent(stray, r.w);
        Forms.onJoin(join);
        r.check(join.isCanceled(), "a form pet with no owner does not come back");

        // ---- forms: no weapon bonuses, fall safety, flight, death cooldown
        ClanSelfTest.TP f = FormSelfTest.tp(r, "PlForm", P.add(6, 0, 0), 7, WeaponDps.VIT);
        Forms.shift(f, Forms.WOLF, true);
        EntityUAZombie zf = SpellSelfTest.zombie(r, f, 2.0, 0.0);
        LivingHurtEvent he = new LivingHurtEvent(zf, DamageSource.causePlayerDamage(f), 5.0f);
        MeleeCombat.onMeleeHurt(he);
        r.check(Forms.form(f) == Forms.WOLF && he.getAmount() == 5.0f, "weapon combat bonuses do not apply in beast form (" + he.getAmount() + ")");
        Forms.onDeath(new LivingDeathEvent(f, DamageSource.GENERIC));
        r.check(Forms.form(f) < 0 && Forms.cooldownLeft(f) > 0L, "dying in form still starts the form cooldown (" + Forms.cooldownLeft(f) + ")");

        ClanSelfTest.TP s = FormSelfTest.tp(r, "PlStorm", P.add(6, 0, 6), 7, WeaponDps.VIT);
        Stats.data(s).setInteger("fm_learn", (1 << Forms.ID.length) - 1);
        boolean shifted = Forms.shift(s, Forms.STORM, true);
        boolean flew = s.capabilities.allowFlying;
        Forms.revert(s, true, false);
        LivingAttackEvent fall = new LivingAttackEvent(s, DamageSource.FALL, 20.0f);
        Forms.onAttacked(fall);
        r.check(shifted && flew && !s.capabilities.allowFlying && fall.isCanceled(), "the Storm form runs out in the air: flight ends, the fall does not kill (" + shifted + flew + s.capabilities.allowFlying + fall.isCanceled() + ")");

        ClanSelfTest.TP fl = FormSelfTest.tp(r, "PlFly", P.add(6, 0, 12), 7, WeaponDps.VIT);
        Stats.data(fl).setInteger("fm_learn", (1 << Forms.ID.length) - 1);
        fl.capabilities.allowFlying = true;
        boolean bats = Forms.shift(fl, Forms.BATS, true);
        Forms.revert(fl, false, true);
        r.check(bats && fl.capabilities.allowFlying, "leaving a flying form keeps flight the player already had");
        fl.capabilities.allowFlying = false;
        fl.sendPlayerAbilities();

        // ---- the Ultimate crater digs only with the Breaker rune
        BlockPos hole = P.add(-6, 4, 0);
        r.w.setBlockState(hole, Blocks.STONE.getDefaultState());
        SkillCtx c = SkillServer.previewPrepare(a, Martial.heldInfo(a), 0);
        c.breaker = false;
        SpellTerrain.crater(c, new Vec3d(hole.getX() + 0.5, hole.getY() + 0.5, hole.getZ() + 0.5), 3.0);
        r.check(r.w.getBlockState(hole).getBlock() == Blocks.STONE, "an Ultimate without the Breaker rune leaves the ground alone");
        r.w.setBlockToAir(hole);

        // ---- small helpers
        r.check(Builds.pointsFor(4) == 9 && Builds.pointsFor(16) == 47, "skill unlock points: Quick 9, Art 47 (" + Builds.pointsFor(4) + ", " + Builds.pointsFor(16) + ")");
        ClanSelfTest.TP l1 = DomainSelfTest.tp(r, "PlL1", P.add(-2, 0, 4), ItemStack.EMPTY, 1, WeaponDps.WPN, WeaponDps.STR);
        r.check(Forms.levelScale(l1) == 1.0f && Math.abs(Forms.levelScale(f) - (1.0f + Balance.get().formLevelScale * Math.min(Balance.get().formLevelCap, Stats.level(f) - 1))) < 1.0E-4f, "form damage grows with level (" + Forms.levelScale(f) + " at Lv " + Stats.level(f) + ")");
        a.inventory.setInventorySlotContents(9, new ItemStack(Items.TIPPED_ARROW, 3));
        r.check(Armory.arrowIn(a).getItem() == Items.TIPPED_ARROW, "Recovery gives back the arrow that was shot");
        r.check(Magic.SIZE_CAP == 24, "spell size is capped at 24");

        // ---- scheduled skill tasks stop when their owner is gone
        ran[0] = false;
        ran[1] = false;
        ClanSelfTest.TP gone = DomainSelfTest.tp(r, "PlGone", P.add(-4, 0, 8), ItemStack.EMPTY, 20, WeaponDps.WPN, WeaponDps.STR);
        net.minecraft.entity.player.EntityPlayer prev = SkillServer.pushOwner(gone);
        SkillServer.schedule(4, () -> ran[0] = true);
        SkillServer.popOwner(prev);
        prev = SkillServer.pushOwner(a);
        SkillServer.schedule(4, () -> ran[1] = true);
        SkillServer.popOwner(prev);
        gone.setDead();
    }

    static void later(ClanSelfTest.Run r) {
        r.check(!ran[0] && ran[1], "a skill's scheduled hits stop when the caster is gone (" + ran[0] + ", " + ran[1] + ")");
    }
}
