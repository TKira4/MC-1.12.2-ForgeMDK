package com.imba.undyingarcana;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Points at the nearest standing faction lair. Right-click: find it; sneak + right-click: choose which faction. */
public class ItemBossCompass extends Item {
    public static final String[] FILTER = {"any lair", "Undying Sanctum", "Legion Fort", "Mutant Den", "Renegade Tower"};

    public ItemBossCompass() {
        this.setMaxStackSize(1);
        this.addPropertyOverride(new ResourceLocation("undyingarcana", "angle"), new net.minecraft.item.IItemPropertyGetter() {
            private double rot, rota;
            private long last;

            @SideOnly(Side.CLIENT)
            @Override
            public float apply(ItemStack s, @Nullable World w, @Nullable EntityLivingBase holder) {
                Entity e = holder != null ? holder : s.getItemFrame();
                if (e == null) {
                    return 0.0f;
                }
                if (w == null) {
                    w = e.world;
                }
                NBTTagCompound t = s.getTagCompound();
                double target;
                if (t != null && t.hasKey("tx") && w.provider.getDimension() == 0) {
                    double yaw = holder != null ? e.rotationYaw : (double) s.getItemFrame().getHorizontalFacing().getHorizontalIndex() * 90.0;
                    yaw = MathHelper.positiveModulo(yaw / 360.0, 1.0);
                    double ang = Math.atan2(t.getInteger("tz") + 0.5 - e.posZ, t.getInteger("tx") + 0.5 - e.posX) / (Math.PI * 2.0);
                    target = 0.5 - (yaw - 0.25 - ang);
                } else {
                    target = Math.random();
                }
                if (holder != null && w.getTotalWorldTime() != this.last) {
                    this.last = w.getTotalWorldTime();
                    double d = target - this.rot;
                    d = MathHelper.positiveModulo(d + 0.5, 1.0) - 0.5;
                    this.rota += d * 0.1;
                    this.rota *= 0.8;
                    this.rot = MathHelper.positiveModulo(this.rot + this.rota, 1.0);
                    return (float) this.rot;
                }
                return (float) MathHelper.positiveModulo(target, 1.0);
            }
        });
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        return "\u00a75Boss Compass";
    }

    /** Points the compass at the nearest lair matching its filter. Returns the lair, or null. */
    public static FactionLairs.Lair aim(ItemStack s, EntityPlayer p) {
        NBTTagCompound t = s.hasTagCompound() ? s.getTagCompound() : new NBTTagCompound();
        int filter = t.getInteger("filter");
        FactionLairs.Lair l = FactionLairs.nearest(p.world, p.posX, p.posZ, filter - 1);
        if (l == null) {
            t.removeTag("tx");
            t.removeTag("tz");
            t.removeTag("tname");
        } else {
            t.setInteger("tx", l.x);
            t.setInteger("tz", l.z);
            t.setString("tname", FactionLairs.LAIR_NAME[l.type]);
        }
        s.setTagCompound(t);
        return l;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
        ItemStack s = p.getHeldItem(hand);
        if (!w.isRemote) {
            if (p.dimension != 0) {
                p.sendStatusMessage(new TextComponentString("\u00a77The needle drifts: lairs lie in the Overworld."), true);
                return new ActionResult<>(EnumActionResult.SUCCESS, s);
            }
            NBTTagCompound t = s.hasTagCompound() ? s.getTagCompound() : new NBTTagCompound();
            if (p.isSneaking()) {
                t.setInteger("filter", (t.getInteger("filter") + 1) % FILTER.length);
                s.setTagCompound(t);
            }
            FactionLairs.Lair l = aim(s, p);
            String f = FILTER[s.getTagCompound().getInteger("filter")];
            if (l == null) {
                p.sendStatusMessage(new TextComponentString("\u00a77Seeking " + f + ": \u00a7cno standing lair is known yet. Explore further out."), true);
            } else {
                int dist = (int) Math.sqrt((l.x - p.posX) * (l.x - p.posX) + (l.z - p.posZ) * (l.z - p.posZ));
                p.sendStatusMessage(new TextComponentString("\u00a75" + FactionLairs.LAIR_NAME[l.type] + " \u00a77" + dist + " blocks away"
                        + (p.isSneaking() ? " \u00a78(seeking " + f + ")" : "")), true);
            }
            Fx.sound(p, "minecraft:block.portal.trigger", 0.15f, 1.8f);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, s);
    }

    @Override
    public void onUpdate(ItemStack s, World w, Entity e, int slot, boolean held) {
        // re-aim now and then, so a cleared lair stops pulling the needle
        if (!w.isRemote && held && e instanceof EntityPlayer && w.getTotalWorldTime() % 100L == 0L && s.hasTagCompound() && s.getTagCompound().hasKey("tx")) {
            aim(s, (EntityPlayer) e);
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack s, @Nullable World w, List<String> tip, ITooltipFlag flag) {
        NBTTagCompound t = s.getTagCompound();
        int f = t == null ? 0 : t.getInteger("filter");
        tip.add("\u00a77Seeking: \u00a7d" + FILTER[f]);
        if (t != null && t.hasKey("tname")) {
            tip.add("\u00a77Target: \u00a7f" + t.getString("tname") + " \u00a78(" + t.getInteger("tx") + ", " + t.getInteger("tz") + ")");
        }
        tip.add("\u00a78Right-click: find the nearest lair");
        tip.add("\u00a78Sneak + right-click: change faction");
    }
}
