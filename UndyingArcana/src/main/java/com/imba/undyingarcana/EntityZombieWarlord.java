/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializer;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

public class EntityZombieWarlord
extends EntityZombie implements MobAnim.Animated {
    private static final DataParameter<Integer> CLIP = EntityDataManager.createKey(EntityZombieWarlord.class, (DataSerializer)DataSerializers.VARINT);
    private static final DataParameter<Byte> ANIM_STATE = EntityDataManager.createKey(EntityZombieWarlord.class, (DataSerializer)DataSerializers.BYTE);
    private static final DataParameter<Integer> ANIM_START = EntityDataManager.createKey(EntityZombieWarlord.class, (DataSerializer)DataSerializers.VARINT);
    private static final DataParameter<Byte> ANIM_DUR = EntityDataManager.createKey(EntityZombieWarlord.class, (DataSerializer)DataSerializers.BYTE);

    public EntityZombieWarlord(World world) {
        super(world);
        this.setSize(0.8f, 2.6f);
    }

    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(ANIM_STATE, (byte)0);
        this.dataManager.register(ANIM_START, 0);
        this.dataManager.register(ANIM_DUR, (byte)10);
        this.dataManager.register(CLIP, 0);
    }

    @Override
    public DataParameter<Integer> clipKey() {
        return CLIP;
    }

    public void playAnim(int state, int durationTicks) {
        if (this.world.isRemote) {
            return;
        }
        this.dataManager.set(ANIM_STATE, (byte)state);
        this.dataManager.set(ANIM_START, this.ticksExisted);
        this.dataManager.set(ANIM_DUR, (byte)Math.max(1, Math.min(120, durationTicks)));
    }

    private int dying;

    void voice(String kind, float vol) {
        net.minecraft.util.SoundEvent s = ModSounds.EVENTS.get(ModSounds.voice("zombie_warlord", kind));
        if (!this.world.isRemote && s != null) {
            this.world.playSound(null, this.posX, this.posY, this.posZ, s, this.getSoundCategory(), vol, 1.0f);
        }
    }

    @Override
    protected net.minecraft.util.SoundEvent getAmbientSound() {
        return ModSounds.EVENTS.get(ModSounds.voice("zombie_warlord", "voice"));
    }

    @Override
    protected void playHurtSound(net.minecraft.util.DamageSource source) {
        if (this.rand.nextInt(4) == 0) {
            this.voice("voice", 1.0f);
        }
    }

    @Override
    protected net.minecraft.util.SoundEvent getDeathSound() {
        return null;
    }

    @Override
    public void onDeath(net.minecraft.util.DamageSource cause) {
        super.onDeath(cause);
        this.playAnim(EntityLSBoss.ANIM_DEATH, EntityLSBoss.DYING);
        this.voice("die", 2.0f);
    }

    /** A death of its own instead of tipping over, as the bosses. */
    @Override
    protected void onDeathUpdate() {
        if (++this.dying < EntityLSBoss.DYING) {
            this.deathTime = Math.min(this.dying, 19);
            if (!this.world.isRemote && this.dying == 32) {
                Fx.at(this.world, Fx.RING, Fx.BLOOD, this.posX, this.posY + 0.12, this.posZ, 2.6);
                Fx.at(this.world, Fx.DEBRIS, Fx.BLOOD, this.posX, this.posY + 0.1, this.posZ, 1.8);
                Fx.sound(this, ModSounds.id("blunt_slam"), 1.1f, 0.85f);
            }
            return;
        }
        this.deathTime = 19;
        if (this.world.isRemote) {
            this.setDead();
        } else {
            super.onDeathUpdate();
        }
    }

    @Override
    public boolean canBeCollidedWith() {
        return super.canBeCollidedWith() && this.isEntityAlive();
    }

    public int animState() {
        return ((Byte)this.dataManager.get(ANIM_STATE)).byteValue();
    }

    /** When the running animation began, by this side's own clock: a client that met it later counts fewer ticks than the server. */
    public int animStart() {
        return this.world.isRemote ? this.animFrom : (Integer)this.dataManager.get(ANIM_START);
    }

    private int animFrom;

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (this.world.isRemote && ANIM_START.equals(key)) {
            this.animFrom = this.ticksExisted;
        }
    }

    public int animDur() {
        return Math.max(1, ((Byte)this.dataManager.get(ANIM_DUR)).byteValue());
    }

    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!this.world.isRemote && this.animState() != 0 && this.ticksExisted - this.animStart() >= this.animDur()) {
            this.dataManager.set(ANIM_STATE, (byte)0);
        }
    }

    /** Its shape stays readable at night and in a dark arena: never darker than under a torch some blocks away. */
    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public int getBrightnessForRender() {
        int b = super.getBrightnessForRender();
        return b & 0xF00000 | Math.max(b & 0xFFFF, 0xA0);
    }

    protected boolean shouldBurnInDay() {
        return false;
    }

    public static String tierName(int tier) {
        return tier >= 4 ? "Warlord Eternal" : (tier == 3 ? "Warlord Tyrant" : (tier == 2 ? "Warlord Ascendant" : "Zombie Warlord"));
    }

    public void setup(int tier) {
        double hp = 300.0 + 150.0 * (double)(tier - 1);
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(hp);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(10.0 + 2.0 * (double)(tier - 1));
        this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(0.8);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.25);
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(48.0);
        this.setHealth((float)hp);
        this.setCustomNameTag("\u00a74\u00a7l" + EntityZombieWarlord.tierName(tier));
        this.setAlwaysRenderNameTag(true);
        this.setGlowing(true);
        this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        this.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        this.setItemStackToSlot(EntityEquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        this.setItemStackToSlot(EntityEquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        for (EntityEquipmentSlot s : EntityEquipmentSlot.values()) {
            this.setDropChance(s, 0.0f);
        }
        this.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 1000000, 0, false, false));
        this.enablePersistence();
        this.addTag("ua_warlord");
        this.addTag("ua_wl_t" + tier);
    }
}

