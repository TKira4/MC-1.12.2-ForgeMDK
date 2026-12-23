package com.imba.undyingarcana;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.block.material.Material;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAITarget;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Arcane Mounts & Familiar Companions (v0.30.0):
 * 1. Spectral Steed (spectral_steed_whistle) - fast spectral horse, water-gliding, fall/fire immune.
 * 2. Arcane Wisp Familiar (wisp_lantern) - orbiting celestial orb, pulls items/XP, Night Vision, +Mana, Starlight Bolts.
 * 3. Shadow Hound (shadow_hound_charm) - combat direwolf companion, zero friendly-fire, Wither + 15% Hunter's Mark.
 * All 3 summon items are reusable and never permanently lost!
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class ArcaneCompanions {
    public static Item SPECTRAL_STEED_WHISTLE;
    public static Item WISP_LANTERN;
    public static Item SHADOW_HOUND_CHARM;

    private static final Map<UUID, EntitySpectralSteed> ACTIVE_STEED = new HashMap<UUID, EntitySpectralSteed>();
    private static final Map<UUID, EntityArcaneWisp> ACTIVE_WISP = new HashMap<UUID, EntityArcaneWisp>();
    private static final Map<UUID, EntityShadowHound> ACTIVE_HOUND = new HashMap<UUID, EntityShadowHound>();

    private ArcaneCompanions() {
    }

    public static void register(List<Item> all) {
        SPECTRAL_STEED_WHISTLE = make(new ItemCompanionSummon(0), "spectral_steed_whistle", all);
        WISP_LANTERN           = make(new ItemCompanionSummon(1), "wisp_lantern", all);
        SHADOW_HOUND_CHARM     = make(new ItemCompanionSummon(2), "shadow_hound_charm", all);
    }

    private static Item make(Item item, String id, List<Item> all) {
        item.setRegistryName("undyingarcana", id);
        item.setUnlocalizedName("undyingarcana." + id);
        item.setCreativeTab(UndyingArcana.TAB);
        item.setMaxStackSize(1);
        all.add(item);
        return item;
    }

    public static void reset() {
        ACTIVE_STEED.clear();
        ACTIVE_WISP.clear();
        ACTIVE_HOUND.clear();
    }

    static boolean isValidFoe(EntityLivingBase t) {
        if (t == null || !t.isEntityAlive()) return false;
        if (t instanceof EntityPlayer || t instanceof EntityBossEcho || t instanceof EntityMercenary
                || t instanceof EntityClanNPC || t instanceof EntityArcaneMerchant || t instanceof EntityNell
                || t instanceof EntitySpectralSteed || t instanceof EntityArcaneWisp || t instanceof EntityShadowHound) {
            return false;
        }
        if (t instanceof EntityTameable && ((EntityTameable) t).isTamed()) {
            return false;
        }
        return t instanceof IMob || t instanceof EntityLSBoss || t instanceof EntityZombieWarlord || t instanceof EntityFaction;
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent e) {
        EntityLivingBase target = e.getEntityLiving();
        if (target == null || target.world.isRemote || e.getAmount() <= 0.0f) return;
        NBTTagCompound data = target.getEntityData();
        long until = data.getLong("ua_hound_mark");
        if (until < target.world.getTotalWorldTime()) return;
        Entity src = e.getSource().getTrueSource();
        if (!(src instanceof EntityPlayer)) return;
        String markOwner = data.getString("ua_hound_owner");
        if (markOwner.equals(src.getUniqueID().toString())) {
            e.setAmount(e.getAmount() * 1.15f);
        }
    }

    private static NBTTagCompound persist(EntityPlayer p) {
        NBTTagCompound root = p.getEntityData();
        if (!root.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) {
            root.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        return root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    // ==================== Reusable Summon Item ====================
    public static final class ItemCompanionSummon extends Item {
        private final int kind; // 0 = Steed, 1 = Wisp, 2 = Hound

        public ItemCompanionSummon(int kind) {
            this.kind = kind;
        }

        @Override
        public boolean hasEffect(ItemStack stack) {
            return true;
        }

        @Override
        public EnumRarity getRarity(ItemStack stack) {
            return kind == 2 ? EnumRarity.EPIC : EnumRarity.RARE;
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack st = p.getHeldItem(hand);
            if (w.isRemote) {
                return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, st);
            }
            UUID uid = p.getUniqueID();
            if (kind == 0) {
                EntitySpectralSteed prev = ACTIVE_STEED.get(uid);
                if (prev != null && prev.isEntityAlive() && !prev.isDead) {
                    prev.vanish();
                    p.sendStatusMessage(new TextComponentString("\u00a7b\u2726 Spectral Steed dismissed."), true);
                    p.getCooldownTracker().setCooldown(this, 15);
                    return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, st);
                }
                EntitySpectralSteed steed = new EntitySpectralSteed(w);
                steed.setLocationAndAngles(p.posX, p.posY + 0.1, p.posZ, p.rotationYaw, 0.0f);
                steed.setupOwner(p);
                w.spawnEntity(steed);
                ACTIVE_STEED.put(uid, steed);
                p.startRiding(steed, true);
                Fx.at(w, Fx.NOVA, Fx.ARCANE, p.posX, p.posY + 0.6, p.posZ, 2.2);
                Fx.sound(w, p.posX, p.posY, p.posZ, "minecraft:entity.horse.armor", 0.85f, 1.35f);
                p.sendStatusMessage(new TextComponentString("\u00a7b\u2726 Summoned \u00a7dSpectral Steed\u00a7b! (Glides over water, fire/fall immune)"), true);
                p.getCooldownTracker().setCooldown(this, 20);
                return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, st);
            }
            if (kind == 1) {
                EntityArcaneWisp prev = ACTIVE_WISP.get(uid);
                if (prev != null && prev.isEntityAlive() && !prev.isDead) {
                    prev.vanish();
                    p.sendStatusMessage(new TextComponentString("\u00a7e\u2726 Arcane Wisp tucked into its lantern."), true);
                    p.getCooldownTracker().setCooldown(this, 15);
                    return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, st);
                }
                EntityArcaneWisp wisp = new EntityArcaneWisp(w);
                wisp.setLocationAndAngles(p.posX, p.posY + 1.8, p.posZ, p.rotationYaw, 0.0f);
                wisp.setupOwner(p);
                w.spawnEntity(wisp);
                ACTIVE_WISP.put(uid, wisp);
                Fx.at(w, Fx.TIERUP, Fx.HOLY, p.posX, p.posY + 1.8, p.posZ, 1.6);
                Fx.sound(w, p.posX, p.posY, p.posZ, "minecraft:block.note.chime", 0.85f, 1.45f);
                p.sendStatusMessage(new TextComponentString("\u00a7e\u2726 Summoned \u00a7bArcane Wisp Familiar\u00a7e! (Loot Magnet, Night Vision, +Mana & Starlight Bolts)"), true);
                p.getCooldownTracker().setCooldown(this, 20);
                return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, st);
            }
            // kind == 2: Shadow Hound
            EntityShadowHound prev = ACTIVE_HOUND.get(uid);
            if (prev != null && prev.isEntityAlive() && !prev.isDead) {
                prev.vanish();
                p.sendStatusMessage(new TextComponentString("\u00a75\u2726 Shadow Hound recalled to the Umbral Veil."), true);
                p.getCooldownTracker().setCooldown(this, 15);
                return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, st);
            }
            long now = w.getTotalWorldTime();
            long cd = persist(p).getLong("ua_hound_cd");
            if (cd > now && !p.capabilities.isCreativeMode) {
                int sec = (int) Math.max(1L, (cd - now + 19L) / 20L);
                p.sendStatusMessage(new TextComponentString("\u00a7cShadow Hound is recovering in the Veil (" + sec + "s left)."), true);
                return new ActionResult<ItemStack>(EnumActionResult.FAIL, st);
            }
            EntityShadowHound hound = new EntityShadowHound(w);
            double fx = p.posX + p.getLookVec().x * 1.6;
            double fz = p.posZ + p.getLookVec().z * 1.6;
            hound.setLocationAndAngles(fx, p.posY + 0.1, fz, p.rotationYaw, 0.0f);
            hound.setupOwner(p);
            w.spawnEntity(hound);
            ACTIVE_HOUND.put(uid, hound);
            Fx.at(w, Fx.NOVA, Fx.SHADOW, fx, p.posY + 0.5, fz, 2.0);
            Fx.sound(w, fx, p.posY, fz, "minecraft:entity.wolf.growl", 0.85f, 0.85f);
            p.sendStatusMessage(new TextComponentString("\u00a75\u2726 Summoned \u00a7dShadow Hound\u00a75! (Wither + 15% Hunter's Mark)"), true);
            p.getCooldownTracker().setCooldown(this, 20);
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, st);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack stack, @Nullable World worldIn, List<String> tip, ITooltipFlag flag) {
            if (kind == 0) {
                tip.add("\u00a7bArcane Mount \u00a78| \u00a77Reusable Summon");
                tip.add("\u00a77Right-click to summon & mount a \u00a7dSpectral Steed\u00a77.");
                tip.add("\u00a7a\u2726 High speed & jump, glides across water");
                tip.add("\u00a7a\u2726 Immune to fire & fall damage (vanishes 6s after dismount)");
            } else if (kind == 1) {
                tip.add("\u00a7eCelestial Familiar \u00a78| \u00a77Reusable Toggle");
                tip.add("\u00a77Right-click to summon an invulnerable \u00a7bArcane Wisp\u00a77.");
                tip.add("\u00a7a\u2726 Pulls dropped items & XP orbs within 8 blocks");
                tip.add("\u00a7a\u2726 Night Vision in dark areas & +4 Mana / 2s");
                tip.add("\u00a7a\u2726 Fires Starlight Bolts (6 dmg) at nearby hostiles");
            } else {
                tip.add("\u00a75Combat Companion \u00a78| \u00a77Reusable Summon");
                tip.add("\u00a77Right-click to summon or recall a \u00a7dShadow Hound\u00a77 (400 HP).");
                tip.add("\u00a7a\u2726 Zero friendly-fire; assists owner targets automatically");
                tip.add("\u00a7a\u2726 Bites inflict Wither & Hunter's Mark (+15% owner dmg)");
                tip.add("\u00a78No permadeath: 30s cooldown if defeated in battle");
            }
        }
    }

    // ==================== 1. Spectral Steed (ID 26) ====================
    public static class EntitySpectralSteed extends EntityHorse {
        public UUID ownerUuid;
        private int dismountTicks = 0;

        public EntitySpectralSteed(World w) {
            super(w);
            this.isImmuneToFire = true;
            this.experienceValue = 0;
            this.setHorseTamed(true);
            this.setGrowingAge(0);
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(60.0);
            this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.36);
            this.getEntityAttribute(JUMP_STRENGTH).setBaseValue(0.92);
        }

        public void setupOwner(EntityPlayer p) {
            this.ownerUuid = p.getUniqueID();
            this.setOwnerUniqueId(this.ownerUuid);
            this.setHorseTamed(true);
            this.setHealth(this.getMaxHealth());
            this.setCustomNameTag("\u00a7b\u2726 Spectral Steed");
            this.setAlwaysRenderNameTag(false);
        }

        @Override
        public boolean isTame() {
            return true;
        }

        @Override
        public boolean isHorseSaddled() {
            return true;
        }

        @Override
        public boolean canBeSteered() {
            return this.getControllingPassenger() instanceof EntityLivingBase;
        }

        @Override
        public void openGUI(EntityPlayer playerEntity) {
            // Spectral steed has no saddlebag GUI
        }

        @Override
        protected boolean canDespawn() {
            return false;
        }

        @Override
        protected boolean canDropLoot() {
            return false;
        }

        @Override
        public void fall(float distance, float damageMultiplier) {
            // Immune to fall damage
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            Entity src = source.getTrueSource();
            if (src instanceof EntityPlayer && !((EntityPlayer) src).capabilities.isCreativeMode) {
                return false;
            }
            if (source == DamageSource.IN_FIRE || source == DamageSource.ON_FIRE || source == DamageSource.LAVA
                    || source == DamageSource.FALL || source == DamageSource.DROWN) {
                return false;
            }
            return super.attackEntityFrom(source, amount * 0.5f);
        }

        public void vanish() {
            if (!this.world.isRemote && !this.isDead) {
                Fx.at(this.world, Fx.NOVA, Fx.ARCANE, this.posX, this.posY + 0.8, this.posZ, 1.8);
                Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:entity.endermen.teleport", 0.5f, 1.4f);
            }
            if (this.ownerUuid != null && ACTIVE_STEED.get(this.ownerUuid) == this) {
                ACTIVE_STEED.remove(this.ownerUuid);
            }
            this.setDead();
        }

        @Override
        public void setDead() {
            if (this.ownerUuid != null && ACTIVE_STEED.get(this.ownerUuid) == this) {
                ACTIVE_STEED.remove(this.ownerUuid);
            }
            super.setDead();
        }

        private boolean isFluidAt(double x, double y, double z) {
            Material m = this.world.getBlockState(new BlockPos(x, y, z)).getMaterial();
            return m == Material.WATER || m == Material.LAVA;
        }

        @Override
        public void onLivingUpdate() {
            super.onLivingUpdate();
            // Smooth water & lava surface gliding on both client & server
            if (isFluidAt(this.posX, this.posY - 0.15, this.posZ) || isFluidAt(this.posX, this.posY + 0.1, this.posZ)) {
                if (!isFluidAt(this.posX, this.posY + 0.85, this.posZ)) {
                    if (this.motionY < 0.04) {
                        this.motionY = 0.06;
                    }
                    this.onGround = true;
                    this.fallDistance = 0.0f;
                } else {
                    this.motionY = 0.14;
                }
            }
            if (this.world.isRemote) {
                double spdSq = this.motionX * this.motionX + this.motionZ * this.motionZ;
                if (this.ticksExisted % (spdSq > 0.008 ? 2 : 8) == 0) {
                    this.world.spawnParticle(EnumParticleTypes.END_ROD,
                            this.posX + (this.rand.nextDouble() - 0.5) * 0.9,
                            this.posY + 0.15 + this.rand.nextDouble() * 0.4,
                            this.posZ + (this.rand.nextDouble() - 0.5) * 0.9,
                            0.0, 0.02, 0.0);
                }
                return;
            }
            EntityPlayer own = this.ownerUuid == null ? null : this.world.getPlayerEntityByUUID(this.ownerUuid);
            if (own == null || !own.isEntityAlive() || own.dimension != this.dimension) {
                this.vanish();
                return;
            }
            if (this.getPassengers().isEmpty()) {
                if (++this.dismountTicks >= 120) {
                    this.vanish();
                }
            } else {
                this.dismountTicks = 0;
            }
        }

        @Override
        public void writeEntityToNBT(NBTTagCompound n) {
            super.writeEntityToNBT(n);
            if (this.ownerUuid != null) n.setUniqueId("ua_owner", this.ownerUuid);
        }

        @Override
        public void readEntityFromNBT(NBTTagCompound n) {
            super.readEntityFromNBT(n);
            if (n.hasUniqueId("ua_owner")) this.ownerUuid = n.getUniqueId("ua_owner");
        }
    }

    // ==================== 2. Arcane Wisp Familiar (ID 27) ====================
    public static class EntityArcaneWisp extends EntityCreature {
        public UUID ownerUuid;
        private int boltCd = 30;

        public EntityArcaneWisp(World w) {
            super(w);
            this.setSize(0.45f, 0.45f);
            this.setNoGravity(true);
            this.isImmuneToFire = true;
            this.experienceValue = 0;
        }

        public void setupOwner(EntityPlayer p) {
            this.ownerUuid = p.getUniqueID();
            this.setCustomNameTag("\u00a7e\u2726 Arcane Wisp");
            this.setAlwaysRenderNameTag(false);
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(20.0);
        }

        @Override
        public boolean attackEntityFrom(DamageSource source, float amount) {
            return source == DamageSource.OUT_OF_WORLD && super.attackEntityFrom(source, amount);
        }

        @Override
        public boolean canBePushed() {
            return false;
        }

        @Override
        public boolean canBeCollidedWith() {
            return false;
        }

        @Override
        protected boolean canDespawn() {
            return false;
        }

        @Override
        protected boolean canDropLoot() {
            return false;
        }

        @Override
        public void fall(float distance, float damageMultiplier) {
        }

        public void vanish() {
            if (!this.world.isRemote && !this.isDead) {
                Fx.at(this.world, Fx.TIERUP, Fx.HOLY, this.posX, this.posY + 0.2, this.posZ, 1.2);
            }
            if (this.ownerUuid != null && ACTIVE_WISP.get(this.ownerUuid) == this) {
                ACTIVE_WISP.remove(this.ownerUuid);
            }
            this.setDead();
        }

        @Override
        public void setDead() {
            if (this.ownerUuid != null && ACTIVE_WISP.get(this.ownerUuid) == this) {
                ACTIVE_WISP.remove(this.ownerUuid);
            }
            super.setDead();
        }

        @Override
        public void onLivingUpdate() {
            this.setNoGravity(true);
            super.onLivingUpdate();
            if (this.world.isRemote) {
                if (this.ticksExisted % 4 == 0) {
                    this.world.spawnParticle(EnumParticleTypes.END_ROD,
                            this.posX + (this.rand.nextDouble() - 0.5) * 0.3,
                            this.posY + 0.2 + (this.rand.nextDouble() - 0.5) * 0.3,
                            this.posZ + (this.rand.nextDouble() - 0.5) * 0.3,
                            0.0, 0.015, 0.0);
                }
                return;
            }
            EntityPlayer own = this.ownerUuid == null ? null : this.world.getPlayerEntityByUUID(this.ownerUuid);
            if (own == null || !own.isEntityAlive() || own.dimension != this.dimension) {
                this.vanish();
                return;
            }
            // Smooth orbital hover around owner
            double ang = this.ticksExisted * 0.085;
            double tx = own.posX + Math.cos(ang) * 1.35;
            double ty = own.posY + 1.85 + Math.sin(ang * 1.7) * 0.22;
            double tz = own.posZ + Math.sin(ang) * 1.35;
            double dSq = this.getDistanceSq(tx, ty, tz);
            if (dSq > 576.0) {
                this.setLocationAndAngles(tx, ty, tz, own.rotationYaw, 0.0f);
                this.motionX = this.motionY = this.motionZ = 0.0;
            } else {
                this.motionX = Math.max(-0.55, Math.min(0.55, (tx - this.posX) * 0.22));
                this.motionY = Math.max(-0.45, Math.min(0.45, (ty - this.posY) * 0.22));
                this.motionZ = Math.max(-0.55, Math.min(0.55, (tz - this.posZ) * 0.22));
                this.velocityChanged = true;
            }

            // Pull nearby dropped items & XP orbs within 8 blocks every 4 ticks
            if (this.ticksExisted % 4 == 0) {
                AxisAlignedBB box = own.getEntityBoundingBox().grow(8.0);
                for (EntityItem ei : this.world.getEntitiesWithinAABB(EntityItem.class, box)) {
                    if (!ei.isEntityAlive() || ei.cannotPickup()) continue;
                    double dx = own.posX - ei.posX;
                    double dy = own.posY + 0.6 - ei.posY;
                    double dz = own.posZ - ei.posZ;
                    double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (len > 0.35) {
                        ei.motionX = dx / len * 0.36;
                        ei.motionY = dy / len * 0.32 + 0.04;
                        ei.motionZ = dz / len * 0.36;
                        ei.velocityChanged = true;
                    }
                }
                for (EntityXPOrb xp : this.world.getEntitiesWithinAABB(EntityXPOrb.class, box)) {
                    if (!xp.isEntityAlive()) continue;
                    double dx = own.posX - xp.posX;
                    double dy = own.posY + 0.6 - xp.posY;
                    double dz = own.posZ - xp.posZ;
                    double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (len > 0.35) {
                        xp.motionX = dx / len * 0.42;
                        xp.motionY = dy / len * 0.35 + 0.04;
                        xp.motionZ = dz / len * 0.42;
                    }
                }
            }

            // Passive Mana Regen (+4 Mana / 2s) + Night Vision in dark places
            if (this.ticksExisted % 40 == 0) {
                Power.setMana(own, Math.min((float) Power.maxMana(own), Power.mana(own) + 4.0f));
                if (this.world.getLightFromNeighbors(own.getPosition()) < 6) {
                    own.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, 260, 0, true, false));
                }
            }

            // Starlight Bolt auto-zap at closest hostile within 12 blocks every 50 ticks
            if (--this.boltCd <= 0) {
                this.boltCd = 50;
                AxisAlignedBB scan = this.getEntityBoundingBox().grow(12.0);
                EntityLivingBase best = null;
                double bestD = Double.MAX_VALUE;
                for (EntityLivingBase cand : this.world.getEntitiesWithinAABB(EntityLivingBase.class, scan)) {
                    if (!isValidFoe(cand) || !this.canEntityBeSeen(cand)) continue;
                    double dd = this.getDistanceSq(cand);
                    if (dd < bestD) {
                        bestD = dd;
                        best = cand;
                    }
                }
                if (best != null) {
                    DamageSource ds = DamageSource.causeIndirectMagicDamage(this, own);
                    best.attackEntityFrom(ds, 6.0f);
                    Fx.sendFar(this.world, Fx.BEAM, Fx.HOLY,
                            this.posX, this.posY + 0.25, this.posZ,
                            best.posX, best.posY + best.height * 0.5, best.posZ,
                            0.35, 0.0, 7, -1, 48.0);
                    Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:block.note.chime", 0.45f, 1.65f);
                }
            }
        }

        @Override
        public void writeEntityToNBT(NBTTagCompound n) {
            super.writeEntityToNBT(n);
            if (this.ownerUuid != null) n.setUniqueId("ua_owner", this.ownerUuid);
        }

        @Override
        public void readEntityFromNBT(NBTTagCompound n) {
            super.readEntityFromNBT(n);
            if (n.hasUniqueId("ua_owner")) this.ownerUuid = n.getUniqueId("ua_owner");
        }
    }

    // ==================== 3. Shadow Hound Combat Companion (ID 28) ====================
    public static class EntityShadowHound extends EntityCreature {
        public UUID ownerUuid;

        public EntityShadowHound(World w) {
            super(w);
            this.setSize(0.75f, 0.95f);
            this.isImmuneToFire = true;
            this.experienceValue = 0;
        }

        public void setupOwner(EntityPlayer p) {
            this.ownerUuid = p.getUniqueID();
            this.setHealth(this.getMaxHealth());
            this.setCustomNameTag("\u00a75\u2726 Shadow Hound");
            this.setAlwaysRenderNameTag(true);
        }

        public EntityPlayer ownerEntity() {
            return this.ownerUuid == null ? null : this.world.getPlayerEntityByUUID(this.ownerUuid);
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            this.getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE);
            this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(400.0);
            this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(12.0);
            this.getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(12.0);
            this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.38);
            this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(26.0);
            this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(0.5);
        }

        @Override
        protected void initEntityAI() {
            this.tasks.addTask(0, new EntityAISwimming(this));
            this.tasks.addTask(2, new EntityAIAttackMelee(this, 1.38, true));
            this.tasks.addTask(4, new AIFollowHoundOwner(this));
            this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 10.0f));
            this.tasks.addTask(8, new EntityAILookIdle(this));
            this.targetTasks.addTask(1, new AIAssistHoundOwner(this));
            this.targetTasks.addTask(2, new EntityAINearestAttackableTarget<EntityLiving>(this, EntityLiving.class, 8, true, false,
                    e -> isValidFoe(e)));
        }

        @Override
        public boolean attackEntityAsMob(Entity t) {
            if (!(t instanceof EntityLivingBase) || !isValidFoe((EntityLivingBase) t)) return false;
            EntityLivingBase foe = (EntityLivingBase) t;
            EntityPlayer own = ownerEntity();
            float dmg = (float) this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
            DamageSource ds = own != null ? DamageSource.causeIndirectMagicDamage(this, own) : DamageSource.causeMobDamage(this);
            boolean hit = foe.attackEntityFrom(ds, dmg);
            if (hit && !this.world.isRemote) {
                foe.addPotionEffect(new PotionEffect(MobEffects.WITHER, 60, 0, false, false));
                if (own != null) {
                    foe.getEntityData().setLong("ua_hound_mark", this.world.getTotalWorldTime() + 100L);
                    foe.getEntityData().setString("ua_hound_owner", own.getUniqueID().toString());
                }
                Fx.sendFar(this.world, Fx.v(Fx.SLASH, 0), Fx.SHADOW, foe.posX, foe.posY + foe.height * 0.5, foe.posZ,
                        this.getLookVec().x, 0.25, this.getLookVec().z, 1.8, 0.0, 6, -1, 48.0);
                Fx.sound(this.world, foe.posX, foe.posY, foe.posZ, "minecraft:entity.wolf.growl", 0.55f, 1.25f);
            }
            return hit;
        }

        @Override
        public boolean attackEntityFrom(DamageSource src, float amount) {
            Entity a = src.getTrueSource();
            if (a instanceof EntityPlayer && !((EntityPlayer) a).capabilities.isCreativeMode) {
                return false;
            }
            if (a instanceof EntityBossEcho || a instanceof EntityMercenary || a instanceof EntityShadowHound || a instanceof EntityArcaneWisp) {
                return false;
            }
            return super.attackEntityFrom(src, amount);
        }

        @Override
        public void onDeath(DamageSource cause) {
            super.onDeath(cause);
            if (!this.world.isRemote) {
                EntityPlayer own = ownerEntity();
                if (own != null) {
                    persist(own).setLong("ua_hound_cd", this.world.getTotalWorldTime() + 600L);
                    own.sendStatusMessage(new TextComponentString("\u00a75Shadow Hound retreated to the Umbral Veil (re-summon in 30s)."), true);
                }
                if (this.ownerUuid != null && ACTIVE_HOUND.get(this.ownerUuid) == this) {
                    ACTIVE_HOUND.remove(this.ownerUuid);
                }
            }
        }

        @Override
        protected boolean canDespawn() {
            return false;
        }

        @Override
        protected boolean canDropLoot() {
            return false;
        }

        @Override
        public void fall(float distance, float damageMultiplier) {
        }

        public void vanish() {
            if (!this.world.isRemote && !this.isDead) {
                Fx.at(this.world, Fx.NOVA, Fx.SHADOW, this.posX, this.posY + 0.5, this.posZ, 1.6);
                Fx.sound(this.world, this.posX, this.posY, this.posZ, "minecraft:entity.endermen.teleport", 0.5f, 1.15f);
            }
            if (this.ownerUuid != null && ACTIVE_HOUND.get(this.ownerUuid) == this) {
                ACTIVE_HOUND.remove(this.ownerUuid);
            }
            this.setDead();
        }

        @Override
        public void setDead() {
            if (this.ownerUuid != null && ACTIVE_HOUND.get(this.ownerUuid) == this) {
                ACTIVE_HOUND.remove(this.ownerUuid);
            }
            super.setDead();
        }

        @Override
        public void onLivingUpdate() {
            super.onLivingUpdate();
            if (this.world.isRemote) {
                if (this.ticksExisted % 4 == 0) {
                    this.world.spawnParticle(EnumParticleTypes.PORTAL,
                            this.posX + (this.rand.nextDouble() - 0.5) * 0.65,
                            this.posY + 0.25 + this.rand.nextDouble() * 0.5,
                            this.posZ + (this.rand.nextDouble() - 0.5) * 0.65,
                            0.0, 0.04, 0.0);
                }
                return;
            }
            EntityPlayer own = ownerEntity();
            if (own == null || !own.isEntityAlive() || own.dimension != this.dimension) {
                this.vanish();
                return;
            }
            if (this.ticksExisted % 40 == 0 && this.getHealth() < this.getMaxHealth()) {
                this.heal(2.5f);
            }
            EntityLivingBase t = this.getAttackTarget();
            if (t != null && !isValidFoe(t)) {
                this.setAttackTarget(null);
            }
        }

        @Override
        public void writeEntityToNBT(NBTTagCompound n) {
            super.writeEntityToNBT(n);
            if (this.ownerUuid != null) n.setUniqueId("ua_owner", this.ownerUuid);
        }

        @Override
        public void readEntityFromNBT(NBTTagCompound n) {
            super.readEntityFromNBT(n);
            if (n.hasUniqueId("ua_owner")) this.ownerUuid = n.getUniqueId("ua_owner");
        }
    }

    private static final class AIFollowHoundOwner extends EntityAIBase {
        private final EntityShadowHound hound;
        private int repath;

        AIFollowHoundOwner(EntityShadowHound hound) {
            this.hound = hound;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityPlayer o = hound.ownerEntity();
            return o != null && hound.getAttackTarget() == null && hound.getDistanceSq(o) > 20.0;
        }

        @Override
        public boolean shouldContinueExecuting() {
            EntityPlayer o = hound.ownerEntity();
            return o != null && hound.getAttackTarget() == null && hound.getDistanceSq(o) > 9.0;
        }

        @Override
        public void updateTask() {
            EntityPlayer o = hound.ownerEntity();
            if (o == null) return;
            if (hound.getDistanceSq(o) > 400.0) {
                hound.setLocationAndAngles(o.posX + (hound.getRNG().nextDouble() - 0.5) * 2.5, o.posY + 0.15,
                        o.posZ + (hound.getRNG().nextDouble() - 0.5) * 2.5, o.rotationYaw, 0.0f);
                hound.getNavigator().clearPath();
                return;
            }
            if (--this.repath <= 0) {
                this.repath = 8;
                hound.getNavigator().tryMoveToEntityLiving(o, 1.38);
            }
        }
    }

    private static final class AIAssistHoundOwner extends EntityAITarget {
        private final EntityShadowHound hound;
        private EntityLivingBase pick;

        AIAssistHoundOwner(EntityShadowHound hound) {
            super(hound, false);
            this.hound = hound;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            EntityPlayer o = hound.ownerEntity();
            if (o == null) return false;
            EntityLivingBase hit = o.getLastAttackedEntity();
            if (hit != null && isValidFoe(hit) && hound.getDistanceSq(hit) <= 576.0) {
                this.pick = hit;
                return true;
            }
            EntityLivingBase rev = o.getRevengeTarget();
            if (rev != null && isValidFoe(rev) && hound.getDistanceSq(rev) <= 576.0) {
                this.pick = rev;
                return true;
            }
            return false;
        }

        @Override
        public void startExecuting() {
            this.taskOwner.setAttackTarget(this.pick);
            super.startExecuting();
        }
    }
}
