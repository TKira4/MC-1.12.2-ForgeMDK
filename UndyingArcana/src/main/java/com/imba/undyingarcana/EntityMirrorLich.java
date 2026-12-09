package com.imba.undyingarcana;

import java.util.ArrayList;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.ai.EntityAIAttackRanged;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.BossInfo;
import net.minecraft.world.World;

/**
 * The Mirror Lich. Phase 1 casts its own shadow and ice spells; phase 2 copies the most-cast spell of a nearby player
 * and casts it back; phase 3 copies a second one, turns a copied 10-ring spell into that player's Ultimate and
 * reflects 30% of spell damage of a copied element back at the caster.
 */
public class EntityMirrorLich
extends EntityLSBoss
implements IRangedAttackMob {
    static final int SHARDS = 0, RING = 1, STEP = 2, MIRROR = 3, MIRROR2 = 4, SHIFT = 5;
    static final MirrorCast.Spell OWN_SHARDS = new MirrorCast.Spell("Mirror Shards", MirrorCast.SHARDS, 5, -1, 25, 10, 1);
    static final MirrorCast.Spell OWN_RING = new MirrorCast.Spell("Frost Ring", MirrorCast.BLAST, 1, -1, 25, 30, 1);
    static final MirrorCast.Spell OWN_STEP = new MirrorCast.Spell("Mirror Step", MirrorCast.BLINK, 5, -1, 20, 10, 0);
    /** Share of a copied element's spell damage sent back to its caster in phase 3. */
    static final float REFLECT = 0.3f;
    static final int ULT_COOLDOWN = 600;
    MirrorCast.Spell copy;
    MirrorCast.Spell copy2;
    int shieldUntil = -1;
    int ultReady;
    private int invulnUntil = -1;
    private int busy;

    public EntityMirrorLich(World world) {
        super(world, BossInfo.Color.PURPLE);
        this.setSize(0.9f, 2.9f);
    }

    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
    }

    @Override
    protected String bossId() {
        return "mirror_lich";
    }

    @Override
    protected double baseHealth() {
        return 340.0;
    }

    @Override
    protected double baseDamage() {
        return 11.0;
    }

    @Override
    protected double baseSpeed() {
        return 0.25;
    }

    @Override
    protected void addAttackTask() {
        this.tasks.addTask(2, new EntityAIAttackRanged(this, 1.0, 30, 16.0f));
    }

    public void attackEntityWithRangedAttack(EntityLivingBase target, float distanceFactor) {
        if (this.move != -1) {
            return;
        }
        double sx = this.posX;
        double sy = this.posY + 2.4;
        double sz = this.posZ;
        EntityAcidSpit bolt = EntityAcidSpit.frost(this.world, this, this.dmg(0.6f));
        bolt.setPosition(sx, sy, sz);
        bolt.shoot(target.posX - sx, target.posY + (double)target.height * 0.5 - sy, target.posZ - sz, 1.35f, 1.0f);
        this.world.spawnEntity(bolt);
        this.sound(SoundEvents.BLOCK_GLASS_BREAK, 0.8f, 1.8f);
    }

    public void setSwingingArms(boolean swinging) {
    }

    // ------------------------------------------------------------ copying

    /** The most-cast spell among nearby (non-creative) players, skipping one already copied. */
    MirrorCast.Spell pickSpell(MirrorCast.Spell skip) {
        MirrorCast.Spell best = null;
        int bestN = 0;
        for (EntityPlayer p : this.playersNear(32.0)) {
            NBTTagCompound m = Magic.magicData(p);
            int open = Math.min(6, Magic.spellSlots(p));
            for (int slot = 0; slot < open; ++slot) {
                int n = m.getInteger("mx" + slot);
                if (n <= bestN || skip != null && skip.slot == slot && skip.owner.equals(p.getName())) continue;
                MirrorCast.Spell s = MirrorCast.Spell.of(Magic.graph(p, slot), p.getName(), slot);
                if (s == null) continue;
                best = s;
                bestN = n;
            }
        }
        return best;
    }

    void copyNow() {
        MirrorCast.Spell s = this.pickSpell(this.phase >= 3 ? this.copy : null);
        if (s == null) {
            this.announce("The Mirror Lich finds nothing to copy and hungers...", TextFormatting.DARK_PURPLE);
            return;
        }
        if (this.phase >= 3 && this.copy != null) {
            this.copy2 = s;
        } else {
            this.copy = s;
        }
        this.announce("The Mirror Lich copied " + s.owner + "'s " + s.name + " - " + s.describe() + "!", TextFormatting.LIGHT_PURPLE);
        this.fx(12, Magic.ELEMENT_FX[s.el], new Vec3d(this.posX, this.posY + 3.3, this.posZ), Vec3d.ZERO, 1.6, 0.0, 40);
        this.snd("minecraft:block.end_portal_frame.fill", 1.4f, 0.6f);
    }

    boolean copied(int el) {
        return this.copy != null && (this.copy.el == el || this.copy.el2 == el) || this.copy2 != null && (this.copy2.el == el || this.copy2.el2 == el);
    }

    /** Casts a copy; a 10-ring copy becomes the Ultimate in phase 3 when it is ready. */
    int castCopy(MirrorCast.Spell s, EntityLivingBase t) {
        boolean ult = s.ultimate() && this.phase >= 3 && this.age >= this.ultReady;
        if (ult) {
            this.ultReady = this.age + ULT_COOLDOWN;
        }
        return MirrorCast.cast(this, s, t, ult);
    }

    // ------------------------------------------------------------ fight

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (this.age < this.invulnUntil && source != DamageSource.OUT_OF_WORLD) {
            if (!this.world.isRemote && amount > 0.0f && this.ticksExisted % 4 == 0) {
                Fx.at(this.world, 23, 5, this.posX, this.posY + 1.6, this.posZ, 1.3);
            }
            return false;
        }
        if (!this.world.isRemote && this.ticksExisted < this.shieldUntil && source != DamageSource.OUT_OF_WORLD) {
            amount *= 0.6f;
        }
        if (!this.world.isRemote && amount > 0.0f) {
            this.reflect(source, amount);
        }
        return super.attackEntityFrom(source, amount);
    }

    /** Phase 3: spell damage of a copied element is partly sent back to the caster. */
    void reflect(DamageSource source, float amount) {
        SkillCtx c = SpellHit.current;
        if (this.phase < 3 || c == null || c.p == null || !c.magic || c.elId < 0 || source.getTrueSource() != c.p || !this.copied(c.elId)) {
            return;
        }
        EntityPlayer p = c.p;
        float back = amount * REFLECT;
        CombatActive.runRawHit(() -> p.attackEntityFrom(DamageSource.causeIndirectMagicDamage((Entity)this, (Entity)this), back));
        p.sendStatusMessage(new TextComponentString("§dReflected! §7The Mirror Lich returns your " + Magic.ELEMENT_NAME[c.elId] + " - switch elements."), true);
        Fx.at(this.world, 34, Magic.ELEMENT_FX[c.elId], this.posX, this.posY + 1.5, this.posZ, 1.4);
        this.fx(36, Magic.ELEMENT_FX[c.elId], new Vec3d(this.posX, this.posY + 1.6, this.posZ), new Vec3d(p.posX, p.posY + 1.0, p.posZ), 0.4, 0.0, 6);
    }

    @Override
    protected void updateAITasks() {
        super.updateAITasks();
        if (this.age % 5 == 0) {
            this.particles(EnumParticleTypes.PORTAL, this.posX, this.posY + 1.8, this.posZ, this.phase + 2, 0.6, 0.2);
        }
        if (this.age % 40 == 0 && this.copy != null) {
            this.fx(12, Magic.ELEMENT_FX[this.copy.el], new Vec3d(this.posX, this.posY + 3.3, this.posZ), Vec3d.ZERO, 0.9, 0.0, 40);
        }
    }

    @Override
    protected void abilities(EntityLivingBase target) {
        float hp = this.getHealth() / this.getMaxHealth();
        int want = hp < 0.3f ? 3 : (hp < 0.6f ? 2 : 1);
        if (want > this.phase && this.move != SHIFT) {
            this.phase = want;
            this.start(SHIFT, target);
        }
        this.tickMoves(target);
    }

    @Override
    protected boolean remembered(int m) {
        return m != SHIFT;
    }

    @Override
    protected int gapAfter() {
        return (this.phase == 1 ? 34 : (this.phase == 2 ? 26 : 20)) + this.rand.nextInt(12);
    }

    @Override
    protected int pickMove(EntityLivingBase t) {
        double d = this.getDistance(t);
        ArrayList<Integer> pool = new ArrayList<Integer>();
        EntityMirrorLich.weigh(pool, SHARDS, d > 6.0 ? 3 : 2);
        EntityMirrorLich.weigh(pool, RING, 2);
        if (d < 4.0) {
            EntityMirrorLich.weigh(pool, STEP, 2);
        }
        if (this.phase >= 2 && this.copy != null) {
            EntityMirrorLich.weigh(pool, MIRROR, 5);
        }
        if (this.phase >= 3 && this.copy2 != null) {
            EntityMirrorLich.weigh(pool, MIRROR2, 4);
        }
        return this.choose(pool);
    }

    @Override
    protected void runMove(int m, EntityLivingBase t) {
        if (m == SHIFT) {
            this.shift(t);
            return;
        }
        if (this.moveT == 1) {
            this.playAnim(3, 14);
            MirrorCast.Spell s = m == SHARDS ? OWN_SHARDS : (m == RING ? OWN_RING : (m == STEP ? OWN_STEP : (m == MIRROR ? this.copy : this.copy2)));
            this.busy = s == null ? 10 : (m == MIRROR || m == MIRROR2 ? this.castCopy(s, t) : MirrorCast.cast(this, s, t, false));
        }
        if (this.moveT >= this.busy) {
            this.playAnim(4, 8);
            this.end();
        }
    }

    private void shift(EntityLivingBase t) {
        if (this.moveT == 1) {
            this.invulnUntil = this.age + 40;
            this.playAnim(9, 28);
            this.fx(34, 5, this.getPositionVector(), Vec3d.ZERO, 2.6, 0.0, 40);
            this.fx(33, 5, this.getPositionVector().addVector(0.0, 0.2, 0.0), Vec3d.ZERO, 6.0, 3.0, 40);
            this.snd("minecraft:entity.wither.ambient", 1.4f, 1.6f);
            this.announce(this.phase == 2 ? "The Mirror Lich studies your spells..." : "The Mirror Lich shatters into a hall of mirrors!", TextFormatting.LIGHT_PURPLE);
        }
        if (this.moveT == 30) {
            this.copyNow();
        }
        if (this.moveT == 40) {
            this.playAnim(4, 12);
            Fx.at(this.world, Fx.v(3, 2), 5, this.posX, this.posY + 1.0, this.posZ, 5.0);
            this.snd("minecraft:block.glass.break", 1.8f, 0.6f);
            this.strike(p -> p.getDistance(this) < 6.0f, 0.5f, 1.6, 0.5, true);
            if (this.phase == 3) {
                this.announce("Spells of a copied element are now reflected - switch elements!", TextFormatting.LIGHT_PURPLE);
            }
        }
        if (this.moveT >= 52) {
            this.end();
            this.gap = 12;
        }
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int looting) {
        super.dropFewItems(wasRecentlyHit, looting);
        if (this.isLesser() || SpellArts.SCROLL == null) {
            return;
        }
        int n = 1 + (this.rand.nextInt(4) == 0 ? 1 : 0);
        for (int i = 0; i < n; ++i) {
            this.entityDropItem(SpellArts.scroll(this.rand.nextInt(SpellArts.ART.length)), 1.0f);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("MirrorInvuln", this.invulnUntil);
        tag.setInteger("MirrorUlt", this.ultReady);
        if (this.copy != null) {
            tag.setTag("MirrorCopy", this.copy.toNBT());
        }
        if (this.copy2 != null) {
            tag.setTag("MirrorCopy2", this.copy2.toNBT());
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.invulnUntil = tag.hasKey("MirrorInvuln") ? tag.getInteger("MirrorInvuln") : -1;
        this.ultReady = tag.getInteger("MirrorUlt");
        this.copy = tag.hasKey("MirrorCopy") ? MirrorCast.Spell.fromNBT(tag.getCompoundTag("MirrorCopy")) : null;
        this.copy2 = tag.hasKey("MirrorCopy2") ? MirrorCast.Spell.fromNBT(tag.getCompoundTag("MirrorCopy2")) : null;
    }
}
