package com.imba.undyingarcana;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Nell, the girl with the lantern. She comes for one player, and only that player's client is told about her. Nothing can
 * hurt or block her, and she is never saved: whoever leaves before the talk gets it another evening.
 */
public class EntityNell extends EntityCreature {
    private static final Map<UUID, EntityNell> HERE = new HashMap<UUID, EntityNell>();
    private static final byte GOES = 71;
    private UUID forPlayer;
    int scene;
    private int left = Story.STAY;
    /** Ticks since she turned to go, 0 = she stays. The client fades her with it. */
    int going;
    private boolean talking;

    public EntityNell(World w) {
        super(w);
        this.setSize(0.6f, 1.8f);
        this.setEntityInvulnerable(true);
        this.enablePersistence();
        this.preventEntitySpawning = false;
    }

    /** The one that waits for this player, or null. */
    static EntityNell of(EntityPlayer p) {
        EntityNell n = HERE.get(p.getUniqueID());
        if (n != null && (n.isDead || n.world != p.world || n.going > 0)) {
            HERE.remove(p.getUniqueID());
            return null;
        }
        return n;
    }

    /** She stood there when the King fell: a light at the edge of it for a few breaths, no talk. */
    static void watches(EntityPlayerMP p) {
        if (of(p) != null) {
            return;
        }
        // beside him, not where he lies
        java.util.List<EntityUndyingKing> k = p.world.getEntitiesWithinAABB(EntityUndyingKing.class, p.getEntityBoundingBox().grow(48.0));
        for (int i = 0; i < 5; ++i) {
            BlockPos at = Story.spot(p, i, k.isEmpty() ? null : k.get(0));
            if (at != null) {
                appear(p, -1, at).left = 170;
                return;
            }
        }
    }

    static EntityNell come(EntityPlayerMP p, int scene, BlockPos at) {
        EntityNell n = appear(p, scene, at);
        Fx.sound(p, ModSounds.id("merchant_bell"), 0.45f, 1.5f);
        p.sendStatusMessage(new TextComponentTranslation("story.undyingarcana.near"), true);
        return n;
    }

    private static EntityNell appear(EntityPlayerMP p, int scene, BlockPos at) {
        EntityNell n = new EntityNell(p.world);
        n.forPlayer = p.getUniqueID();
        n.scene = scene;
        float yaw = (float) Math.toDegrees(Math.atan2(-(p.posX - at.getX() - 0.5), p.posZ - at.getZ() - 0.5));
        n.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0.0f);
        n.rotationYawHead = n.renderYawOffset = yaw;
        HERE.put(n.forPlayer, n);
        p.world.spawnEntity(n);
        return n;
    }

    void leave() {
        if (this.going == 0) {
            this.going = 1;
            this.world.setEntityState(this, GOES);
        }
    }

    @Override
    public void handleStatusUpdate(byte id) {
        if (id == GOES) {
            this.going = 1;
        } else {
            super.handleStatusUpdate(id);
        }
    }

    @Override
    protected void initEntityAI() {
    }

    /** In the Room of Ten Candles she has a chair, and is there for everybody she has not said goodbye to. */
    boolean atHome() {
        return StoryRoom.is(this.world);
    }

    @Override
    public boolean isSpectatedByPlayer(EntityPlayerMP p) {
        return this.atHome() ? !Story.seen(p, Story.DAWN) : p.getUniqueID().equals(this.forPlayer);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (this.going > 0 && ++this.going > 40 && !this.world.isRemote) {
            this.setDead();
        }
        if (this.world.isRemote) {
            if (this.going > 0 && this.going % 3 == 0) {
                this.world.spawnParticle(EnumParticleTypes.END_ROD, this.posX + this.rand.nextGaussian() * 0.25, this.posY + this.rand.nextDouble() * 1.7, this.posZ + this.rand.nextGaussian() * 0.25, 0.0, 0.03, 0.0);
            }
            return;
        }
        if (this.atHome()) {
            return;
        }
        EntityPlayer p = this.forPlayer == null ? null : this.world.getPlayerEntityByUUID(this.forPlayer);
        if (p == null || p.getDistanceSq(this) > 48.0 * 48.0) {
            this.setDead();
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-(p.posX - this.posX), p.posZ - this.posZ));
        this.rotationYaw += MathHelper.clamp(MathHelper.wrapDegrees(yaw - this.rotationYaw), -8.0f, 8.0f);
        this.rotationYawHead = this.renderYawOffset = this.rotationYaw;
        this.watch((EntityPlayerMP) p);
    }

    /** Ends the visit when her time is over, or when a monster comes for someone who talks to her: they see neither it nor their hearts. */
    void watch(EntityPlayerMP p) {
        if (this.going == 0 && (--this.left <= 0 || this.talking && this.left % 5 == 0 && hunted(p))) {
            if (this.scene >= 0) {
                SkillNet.NET.sendTo(SkillNet.MsgStory.close(), p);
            }
            this.leave();
        }
    }

    /** Something that is after the player is close and sees them. */
    private static boolean hunted(EntityPlayer p) {
        return !p.world.getEntitiesWithinAABB(EntityLiving.class, p.getEntityBoundingBox().grow(9.0),
                e -> e instanceof IMob && e.isEntityAlive() && e.getAttackTarget() == p && e.canEntityBeSeen(p)).isEmpty();
    }

    @Override
    protected boolean processInteract(EntityPlayer p, EnumHand hand) {
        if (this.scene >= 0 && !this.atHome() && hand == EnumHand.MAIN_HAND && p instanceof EntityPlayerMP && this.going == 0 && this.isSpectatedByPlayer((EntityPlayerMP) p)) {
            if (hunted(p)) {
                p.sendStatusMessage(new TextComponentTranslation("story.undyingarcana.danger"), true);
                return true;
            }
            // the talk may take its time
            this.left = Math.max(this.left, 2400);
            this.talking = true;
            SkillNet.NET.sendTo(SkillNet.MsgStory.open(this.scene, Story.facts(p, this.scene), Story.deaths(p, this.scene)), (EntityPlayerMP) p);
        }
        return true;
    }

    /** Her own lantern lights her. */
    @Override
    @SideOnly(Side.CLIENT)
    public int getBrightnessForRender() {
        return super.getBrightnessForRender() & 0xF00000 | 0xD0;
    }

    /** Clickable for the player she came for; on the server arrows and blades go through her. */
    @Override
    public boolean canBeCollidedWith() {
        return this.world.isRemote && this.going == 0 && !this.atHome();
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    protected void collideWithEntity(Entity e) {
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        if (src == DamageSource.OUT_OF_WORLD) {
            this.setDead();
        }
        return false;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    public boolean writeToNBTAtomically(NBTTagCompound tag) {
        return false;
    }
}
