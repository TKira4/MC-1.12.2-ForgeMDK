package com.imba.undyingarcana;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.ShapedOreRecipe;

/**
 * A straw dummy that swings at whoever starts it, slowly and without hurting. The glint, the parry window and the dodge
 * are the real ones of CombatActive; after every blow the player is told how far off the key press was.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class TrainingDummy {
    /** What came of a blow. */
    static final int PARRIED = 0, DODGED = 1, CLEAR = 2, EARLY = 3, LATE = 4, NOTHING = 5, WRONG = 6, LOCKED = 7;
    static final int OFF = 0, PARRY = 1, DODGE = 2, MIXED = 3;
    /** From the start of a swing to its blow, until the player gets the hang of it: then it varies, so it cannot be counted. */
    static final int WINDUP = 34, VARIES_AFTER = 3;
    /** A key pressed this long after the blow is a late answer. */
    static final int LATE_FOR = 10;
    static final int PAUSE = 26;
    static final double REACH = 3.2, LEAVE = 14.0;
    public static Item ITEM;

    private TrainingDummy() {
    }

    static void registerItems(List<Item> all) {
        ITEM = new ItemDummy().setMaxStackSize(1).setCreativeTab(UndyingArcana.TAB);
        ITEM.setRegistryName("undyingarcana", "training_dummy").setUnlocalizedName("undyingarcana.training_dummy");
        all.add(ITEM);
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        ShapedOreRecipe r = new ShapedOreRecipe(new ResourceLocation("undyingarcana", "training"), new ItemStack(ITEM),
                " W ", "SWS", " L ", 'W', new ItemStack(Blocks.WOOL, 1, 32767), 'S', "stickWood", 'L', "slabWood");
        r.setRegistryName(new ResourceLocation("undyingarcana", "training_dummy"));
        event.getRegistry().register(r);
    }

    /** Neither parried nor dodged: the blow is noted and does nothing else. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlow(LivingAttackEvent e) {
        if (e.getSource().getTrueSource() instanceof EntityDummy) {
            e.setCanceled(true);
        }
    }

    public static final class ItemDummy extends Item {
        @Override
        public EnumActionResult onItemUse(EntityPlayer p, World w, BlockPos pos, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
            if (side == EnumFacing.DOWN) {
                return EnumActionResult.FAIL;
            }
            IBlockState s = w.getBlockState(pos);
            BlockPos at = s.getBlock().isReplaceable(w, pos) ? pos : pos.offset(side);
            ItemStack held = p.getHeldItem(hand);
            EntityDummy d = new EntityDummy(w);
            d.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, MathHelper.wrapDegrees(p.rotationYaw + 180.0f), 0.0f);
            if (!p.canPlayerEdit(at, side, held) || !w.getCollisionBoxes(d, d.getEntityBoundingBox()).isEmpty() || !w.getEntitiesWithinAABB(EntityDummy.class, d.getEntityBoundingBox()).isEmpty()) {
                return EnumActionResult.FAIL;
            }
            if (!w.isRemote) {
                w.spawnEntity(d);
                Fx.sound(w, d.posX, d.posY, d.posZ, "minecraft:entity.armorstand.place", 0.75f, 0.8f);
                p.sendStatusMessage(new TextComponentTranslation("drill.undyingarcana.placed"), true);
                if (!p.capabilities.isCreativeMode) {
                    held.shrink(1);
                }
            }
            return EnumActionResult.SUCCESS;
        }
    }

    /** An armor stand to the rest of the game: nothing targets it, no skill hits it, it never despawns. */
    public static final class EntityDummy extends EntityArmorStand {
        private static final DataParameter<Integer> DRILL = EntityDataManager.createKey(EntityDummy.class, DataSerializers.VARINT);
        /** Swing number * 256 + (128 if red) + ticks to the blow: a new value starts the clip on the client. */
        private static final DataParameter<Integer> SWING = EntityDataManager.createKey(EntityDummy.class, DataSerializers.VARINT);
        private static final byte WOBBLE = 70;
        EntityPlayerMP pupil;
        /** World time the next swing starts, and of the blow of the running one (0 = none). */
        private long nextAt;
        long blowAt;
        private long swingAt;
        boolean red;
        /** The blow has landed and nothing was pressed so far: a key now is late. */
        private boolean waiting;
        private boolean toldFar;
        int streak;
        int lastResult = -1, lastDelta;
        /** Client: age when the clip and the wobble started. */
        int clipFrom = -1000, wobbleFrom = -1000;

        public EntityDummy(World w) {
            super(w);
            this.setSize(0.6f, 1.95f);
        }

        @Override
        protected void entityInit() {
            super.entityInit();
            this.dataManager.register(DRILL, OFF);
            this.dataManager.register(SWING, 0);
        }

        int drill() {
            return this.dataManager.get(DRILL);
        }

        int windup() {
            return this.dataManager.get(SWING) & 127;
        }

        boolean redSwing() {
            return (this.dataManager.get(SWING) & 128) != 0;
        }

        @Override
        public void notifyDataManagerChange(DataParameter<?> key) {
            super.notifyDataManagerChange(key);
            if (this.world.isRemote && SWING.equals(key) && this.windup() > 0) {
                this.clipFrom = this.ticksExisted;
            }
        }

        @Override
        public void handleStatusUpdate(byte id) {
            if (id == WOBBLE) {
                this.wobbleFrom = this.ticksExisted;
            } else {
                super.handleStatusUpdate(id);
            }
        }

        private void wobble() {
            this.world.setEntityState(this, WOBBLE);
        }

        @Override
        public EnumActionResult applyPlayerInteraction(EntityPlayer p, Vec3d at, EnumHand hand) {
            if (hand != EnumHand.MAIN_HAND || p.isSpectator()) {
                return EnumActionResult.PASS;
            }
            if (this.world.isRemote) {
                return EnumActionResult.SUCCESS;
            }
            if (p.isSneaking()) {
                if (p.getHeldItemMainhand().isEmpty() && !this.isDead) {
                    this.setDead();
                    this.playSound(net.minecraft.init.SoundEvents.ENTITY_ARMORSTAND_BREAK, 0.75f, 0.9f);
                    ItemStack s = new ItemStack(ITEM);
                    if (!p.inventory.addItemStackToInventory(s)) {
                        p.dropItem(s, false);
                    }
                }
                return EnumActionResult.SUCCESS;
            }
            if (p instanceof EntityPlayerMP) {
                this.start((EntityPlayerMP) p, p == this.pupil ? (this.drill() + 1) % 4 : PARRY);
            }
            return EnumActionResult.SUCCESS;
        }

        void start(EntityPlayerMP p, int drill) {
            if (!Stats.on(this.world)) {
                p.sendStatusMessage(new TextComponentTranslation("drill.undyingarcana.rule"), true);
                return;
            }
            this.stop();
            if (drill != OFF) {
                this.pupil = p;
                this.dataManager.set(DRILL, drill);
                this.nextAt = this.world.getTotalWorldTime() + PAUSE;
            }
            p.sendStatusMessage(new TextComponentTranslation("drill.undyingarcana.mode." + drill), true);
        }

        private void stop() {
            this.pupil = null;
            this.blowAt = 0L;
            this.waiting = this.toldFar = false;
            this.streak = 0;
            this.dataManager.set(DRILL, OFF);
            this.dataManager.set(SWING, this.dataManager.get(SWING) & ~255);
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            if (!this.world.isRemote && this.pupil != null) {
                this.train(this.world.getTotalWorldTime());
            }
        }

        /** One tick of the drill. */
        void train(long now) {
            EntityPlayerMP p = this.pupil;
            double dist = p.getDistance(this);
            if (p.isDead || p.world != this.world || p.hasDisconnected() || dist > LEAVE) {
                this.stop();
                return;
            }
            boolean committed = this.blowAt != 0L && now >= this.blowAt - MobAnim.GLINT_LEAD;
            if (!committed) {
                float yaw = (float) Math.toDegrees(Math.atan2(-(p.posX - this.posX), p.posZ - this.posZ));
                this.rotationYaw += MathHelper.clamp(MathHelper.wrapDegrees(yaw - this.rotationYaw), -12.0f, 12.0f);
            }
            if (this.blowAt == 0L) {
                if (now < this.nextAt) {
                    return;
                }
                if (dist > REACH) {
                    if (!this.toldFar) {
                        this.toldFar = true;
                        p.sendStatusMessage(new TextComponentTranslation("drill.undyingarcana.far"), true);
                    }
                    return;
                }
                this.toldFar = false;
                this.swing(p, now);
            } else if (!this.waiting) {
                if (now == this.blowAt - MobAnim.GLINT_LEAD) {
                    MobAnim.glint(this, this.red, false);
                }
                if (now >= this.blowAt) {
                    this.blow(p, dist);
                }
            } else {
                long key = CombatActive.pressed(p, this.red);
                // keys are read before the clock moves on: one stamped with the blow's own tick came after it
                boolean late = key >= this.blowAt;
                if (late || now >= this.blowAt + LATE_FOR) {
                    this.result(p, late ? LATE : NOTHING, (int) (key - this.blowAt) + 1);
                }
            }
        }

        private void swing(EntityPlayerMP p, long now) {
            int d = this.drill();
            this.red = d == DODGE || d == MIXED && this.rand.nextBoolean();
            int wind = this.streak < VARIES_AFTER ? WINDUP : WINDUP - 10 + this.rand.nextInt(29);
            this.swingAt = now;
            this.blowAt = now + wind;
            this.dataManager.set(SWING, (this.dataManager.get(SWING) & ~255) + 256 | (this.red ? 128 : 0) | wind);
            // practice should not end in an empty bar
            if (Power.focus(p) < 30.0f) {
                Power.setFocus(p, 30.0f);
                Power.sync(p, true);
            }
        }

        private void blow(EntityPlayerMP p, double dist) {
            long key = CombatActive.pressed(p, this.red);
            boolean tried = key >= this.swingAt;
            Fx.sound(this.world, this.posX, this.posY + 1.2, this.posZ, "minecraft:entity.player.attack.sweep", 0.6f, 0.8f);
            if (dist > REACH + 0.6) {
                // rolled or walked away: only a roll is an answer
                long roll = CombatActive.pressed(p, true);
                if (roll >= this.swingAt) {
                    this.result(p, CLEAR, (int) (roll - this.blowAt));
                } else {
                    this.rest();
                }
                return;
            }
            int answer = CombatActive.trainingBlow(this, p, this.red);
            if (answer >= 0) {
                if (answer == PARRIED) {
                    this.wobble();
                }
                this.result(p, answer, (int) (CombatActive.pressed(p, answer == DODGED) - this.blowAt));
                return;
            }
            Fx.sound(this.world, this.posX, this.posY + 1.2, this.posZ, "minecraft:block.cloth.hit", 0.9f, 0.7f);
            if (this.red && CombatActive.pressed(p, false) >= this.swingAt && !tried) {
                this.result(p, WRONG, 0);
            } else if (tried) {
                // in time, but the key was still locked by the press before it
                int delta = (int) (key - this.blowAt);
                this.result(p, delta >= -CombatActive.PARRY_WINDOW ? LOCKED : EARLY, delta);
            } else {
                this.waiting = true;
            }
        }

        private void result(EntityPlayerMP p, int what, int delta) {
            boolean good = what <= CLEAR;
            this.streak = good ? this.streak + 1 : 0;
            this.lastResult = what;
            this.lastDelta = delta;
            SkillNet.NET.sendTo(new SkillNet.MsgDrill(what, this.red, MathHelper.clamp(delta, -120, 120), this.streak), p);
            Tutorial.practised(p, good);
            this.rest();
        }

        private void rest() {
            this.waiting = false;
            this.blowAt = 0L;
            this.nextAt = this.world.getTotalWorldTime() + PAUSE;
        }

        @Override
        public boolean attackEntityFrom(DamageSource src, float amount) {
            if (this.world.isRemote || this.isDead) {
                return false;
            }
            if (src == DamageSource.OUT_OF_WORLD) {
                this.setDead();
            } else if (src.getImmediateSource() instanceof EntityPlayer) {
                this.wobble();
                this.playSound(net.minecraft.init.SoundEvents.ENTITY_ARMORSTAND_HIT, 0.5f, 0.8f);
            }
            return false;
        }

        @Override
        public void knockBack(Entity by, float strength, double x, double z) {
        }

        @Override
        public ItemStack getPickedResult(RayTraceResult target) {
            return new ItemStack(ITEM);
        }
    }
}
