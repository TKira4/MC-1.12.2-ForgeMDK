package com.imba.undyingarcana;

import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Long-duration (15-minute) Alchemical Elixirs for boss raids, Abyssal Tower pushes, and Superboss fights.
 * All 4 distinct Elixirs can run concurrently with persistent NBT expiry timers.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class ArcaneElixirs {
    public static final int TITAN = 0;
    public static final int ASTRAL = 1;
    public static final int FURY = 2;
    public static final int FORTUNE = 3;
    public static final int DURATION_TICKS = 18000; // 15 minutes

    public static final String[] ID = {
            "elixir_titan",
            "elixir_astral",
            "elixir_fury",
            "elixir_fortune"
    };
    public static final String[] NAME = {
            "Elixir of Titan's Blood",
            "Elixir of Astral Mind",
            "Elixir of the Berserker",
            "Elixir of Starlight Fortune"
    };
    private static final String[] COLOR = {"\u00a7c", "\u00a7b", "\u00a76", "\u00a7a"};
    private static final int[] FX_EL = {Fx.BLOOD, Fx.ARCANE, Fx.FIRE, Fx.HOLY};
    private static final String[] DESC_1 = {
            "-15% Damage Taken  \u00b7  +6 Max Health",
            "+25% Magic Damage  \u00b7  -10% Cooldowns",
            "+20% Weapon/Melee Damage  \u00b7  +10% Crit Chance",
            "+30% Soul Coins & XP  \u00b7  Luck II & Night Vision"
    };
    private static final String[] DESC_2 = {
            "Steady Regeneration I & +8 Stamina every 2s.",
            "Restores +14 Mana every 2s during combat.",
            "Grants continuous Speed I & Haste I.",
            "Ideal for Boss Hunts, Gates, and World Events."
    };

    public static final Item[] ITEMS = new Item[ID.length];
    private static final UUID TITAN_HP_ID = UUID.fromString("9e8b4f12-71a0-4c93-b5d4-1e2f3a4b5c6d");

    private ArcaneElixirs() {
    }

    public static void register(List<Item> all) {
        for (int i = 0; i < ID.length; ++i) {
            ItemElixir it = new ItemElixir(i);
            it.setRegistryName("undyingarcana", ID[i]);
            it.setUnlocalizedName("undyingarcana." + ID[i]);
            it.setCreativeTab(UndyingArcana.TAB);
            it.setMaxStackSize(8);
            ITEMS[i] = it;
            all.add(it);
        }
    }

    public static boolean active(EntityPlayer p, int kind) {
        if (p == null || kind < 0 || kind >= ID.length || p.world == null) return false;
        long until = Stats.data(p).getLong("ua_elix_" + kind);
        return until > p.world.getTotalWorldTime();
    }

    public static int leftSec(EntityPlayer p, int kind) {
        if (p == null || kind < 0 || kind >= ID.length || p.world == null) return 0;
        long left = Stats.data(p).getLong("ua_elix_" + kind) - p.world.getTotalWorldTime();
        return left > 0L ? (int) (left / 20L) : 0;
    }

    public static float coinMult(EntityPlayer p) {
        return active(p, FORTUNE) ? 1.30f : 1.0f;
    }

    public static float xpMult(EntityPlayer p) {
        return active(p, FORTUNE) ? 1.30f : 1.0f;
    }

    public static double cooldownMult(EntityPlayer p) {
        return active(p, ASTRAL) ? 0.90 : 1.0;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        EntityPlayer p = e.player;
        if (e.phase != TickEvent.Phase.END || p.world.isRemote || !(p instanceof EntityPlayerMP)) {
            return;
        }
        if (p.ticksExisted % 40 != 17) {
            return;
        }
        if (!Stats.on(p.world)) {
            Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), TITAN_HP_ID, "UA Titan Elixir", 0.0, 0);
            return;
        }
        boolean titan = active(p, TITAN);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), TITAN_HP_ID, "UA Titan Elixir", titan ? 6.0 : 0.0, 0);
        if (titan) {
            Relics.keep(p, MobEffects.REGENERATION, 0);
            Power.addFocus(p, 8.0f);
        }
        if (active(p, ASTRAL)) {
            Power.addMana(p, 14.0f);
        }
        if (active(p, FURY)) {
            Relics.keep(p, MobEffects.SPEED, 0);
            Relics.keep(p, MobEffects.HASTE, 0);
        }
        if (active(p, FORTUNE)) {
            Relics.keep(p, MobEffects.LUCK, 1);
            Relics.keep(p, MobEffects.NIGHT_VISION, 0);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase target = e.getEntityLiving();
        if (target == null || target.world.isRemote || !Stats.on(target.world) || e.getAmount() <= 0.0f) {
            return;
        }
        DamageSource src = e.getSource();
        if (target instanceof EntityPlayer && !src.canHarmInCreative()) {
            EntityPlayer victim = (EntityPlayer) target;
            if (active(victim, TITAN)) {
                e.setAmount(e.getAmount() * 0.85f);
            }
        }
        Entity attacker = src.getTrueSource();
        if (attacker instanceof EntityPlayer && attacker != target) {
            EntityPlayer p = (EntityPlayer) attacker;
            boolean magic = Pierce.isMagic(src);
            if (magic && active(p, ASTRAL)) {
                e.setAmount(e.getAmount() * 1.25f);
            }
            if (!magic && active(p, FURY)) {
                float amt = e.getAmount() * 1.20f;
                if (p.getRNG().nextFloat() < 0.10f) {
                    amt *= 1.50f;
                    Fx.at(target.world, Fx.v(Fx.FLASH, 1), Fx.FIRE, target.posX, target.posY + target.height * 0.6, target.posZ, 1.0);
                }
                e.setAmount(amt);
            }
        }
    }

    public static final class ItemElixir extends Item {
        public final int kind;

        public ItemElixir(int kind) {
            this.kind = kind;
        }

        @Override
        public boolean hasEffect(ItemStack stack) {
            return true;
        }

        @Override
        public EnumAction getItemUseAction(ItemStack stack) {
            return EnumAction.DRINK;
        }

        @Override
        public int getMaxItemUseDuration(ItemStack stack) {
            return 24;
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            p.setActiveHand(hand);
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, p.getHeldItem(hand));
        }

        @Override
        public ItemStack onItemUseFinish(ItemStack stack, World w, EntityLivingBase entity) {
            if (entity instanceof EntityPlayer) {
                EntityPlayer p = (EntityPlayer) entity;
                if (!w.isRemote) {
                    NBTTagCompound d = Stats.data(p);
                    d.setLong("ua_elix_" + this.kind, w.getTotalWorldTime() + DURATION_TICKS);
                    Fx.at(w, Fx.v(6, 3), FX_EL[this.kind], p.posX, p.posY + 0.6, p.posZ, 1.2);
                    Fx.sound(p, ModSounds.id("wayshrine_bless"), 0.85f, 1.15f);
                    p.sendStatusMessage(new TextComponentString(COLOR[this.kind] + "\u2726 " + NAME[this.kind]
                            + " active for 15 minutes! \u00a77(" + DESC_1[this.kind] + ")"), true);
                    if (this.kind == TITAN) {
                        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), TITAN_HP_ID, "UA Titan Elixir", 6.0, 0);
                        p.heal(6.0f);
                    } else if (this.kind == ASTRAL) {
                        Power.addMana(p, 50.0f);
                    }
                    if (p instanceof EntityPlayerMP) {
                        Quests.recordAction((EntityPlayerMP) p, "drink_elixir", 1);
                        Power.sync((EntityPlayerMP) p, true);
                    }
                }
                if (!p.capabilities.isCreativeMode) {
                    stack.shrink(1);
                    if (stack.isEmpty()) {
                        return new ItemStack(Items.GLASS_BOTTLE);
                    }
                    p.inventory.addItemStackToInventory(new ItemStack(Items.GLASS_BOTTLE));
                }
            }
            return stack;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack stack, @Nullable World w, List<String> tip, ITooltipFlag flag) {
            tip.add(COLOR[this.kind] + "Alchemical Elixir \u00a77(15 min duration)");
            tip.add("\u00a7f" + DESC_1[this.kind]);
            tip.add("\u00a77" + DESC_2[this.kind]);
            tip.add("\u00a78Stacks with all other Arcane Elixirs.");
        }
    }
}
