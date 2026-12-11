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

    public int animState() {
        return ((Byte)this.dataManager.get(ANIM_STATE)).byteValue();
    }

    public int animStart() {
        return (Integer)this.dataManager.get(ANIM_START);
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

