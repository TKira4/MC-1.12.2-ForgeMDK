/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillMoves;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SkillShapes;
import com.imba.undyingarcana.SpellForge;
import com.imba.undyingarcana.SpellTerrain;
import com.imba.undyingarcana.SpellVM;
import com.imba.undyingarcana.Stats;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class SpellArts {
    public static final String[] ART = new String[]{"Meteor", "Phoenix Dash", "Blizzard", "Glacial Prison", "Thunderstorm", "Chain Storm", "Tornado", "Gale Burst", "Earthquake", "Stone Fortress", "Black Hole", "Shadow Clones", "Judgment", "Sanctuary", "Plague Cloud", "Venom Nova"};
    public static final String[] ART_DESC = new String[]{"A burning meteor falls where you aim.", "Dash through enemies in flames, healing per hit.", "A freezing storm on an area for 6s.", "Freezes every enemy in an area solid.", "Lightning strikes enemies around the aim point.", "Lightning jumps between up to 8 enemies.", "A moving tornado lifts and pulls enemies.", "A wind blast that throws everything away.", "Three shockwaves ripple out from you.", "Stone walls ring you; you and allies gain stone skin.", "Pulls everything in, then collapses.", "Three shadow spirits fight with you for 10s.", "A pillar of light smites the target.", "A holy zone heals allies and burns enemies for 6s.", "A drifting poison cloud.", "A ring of venom: poison and weakness."};
    public static final int[] ART_EL = new int[]{0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7};
    public static final int[] ART_COST = new int[]{60, 45, 55, 50, 60, 45, 55, 40, 55, 50, 70, 65, 55, 60, 50, 45};
    public static final int[] ART_CD = new int[]{400, 240, 400, 360, 400, 260, 360, 200, 360, 500, 480, 600, 360, 600, 360, 300};
    public static Item SCROLL;
    public static final String[] FUSION;
    public static final String[] FUSION_DESC;
    private static final int[][] FUSION_PAIR;
    public static final String[] CAST_SOUND;

    private SpellArts() {
    }

    private static int elIndex(SkillCtx c) {
        for (int i = 0; i < Magic.ELEMENT.length; ++i) {
            if (!Magic.ELEMENT[i].equals(c.status)) continue;
            return i;
        }
        return -1;
    }

    public static double speed(SkillCtx c) {
        switch (SpellArts.elIndex(c)) {
            case 2: {
                return 1.5;
            }
            case 3: {
                return 1.25;
            }
            case 4: {
                return 0.85;
            }
        }
        return 1.0;
    }

    public static void onHit(SkillCtx c, EntityLivingBase t, float dmg) {
        if (!c.magic) {
            return;
        }
        EntityPlayerMP p = c.p;
        block0 : switch (SpellArts.elIndex(c)) {
            case 0: {
                t.setFire(3);
                if (!(p.getRNG().nextFloat() < 0.25f)) break;
                for (EntityLivingBase o : SkillShapes.around(c.w, t.posX, t.posY, t.posZ, 3.0)) {
                    if (o == t || o.isBurning()) continue;
                    o.setFire(2);
                    Fx.at(c.w, 10, 1, o.posX, o.posY + 1.0, o.posZ, 0.5);
                    break block0;
                }
                break;
            }
            case 1: {
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 1));
                break;
            }
            case 2: {
                if (!(p.getRNG().nextFloat() < 0.3f)) break;
                for (EntityLivingBase o : SkillShapes.around(c.w, t.posX, t.posY, t.posZ, 5.0)) {
                    if (o == t) continue;
                    Fx.send(c.w, 15, 3, t.posX, t.posY + 1.0, t.posZ, o.posX, o.posY + 1.0, o.posZ, 0.5, 0.0, 4, -1);
                    SkillShapes.damage(c, o, dmg * 0.4f, SkillShapes.hit());
                    break block0;
                }
                break;
            }
            case 3: {
                double dx = t.posX - p.posX;
                double dz = t.posZ - p.posZ;
                double l = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
                t.motionX += dx / l * 0.35;
                t.motionZ += dz / l * 0.35;
                t.velocityChanged = true;
                break;
            }
            case 5: {
                p.heal(dmg * 0.1f);
                break;
            }
            case 6: {
                p.heal(dmg * 0.05f);
                t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 60, 0));
                break;
            }
            case 7: {
                PotionEffect cur = t.getActivePotionEffect(MobEffects.POISON);
                t.addPotionEffect(new PotionEffect(MobEffects.POISON, 80, cur != null ? 1 : 0));
                break;
            }
        }
    }

    public static void onImpact(SkillCtx c, Vec3d at, double r) {
        if (!c.magic) {
            return;
        }
        if (SpellArts.elIndex(c) == 4) {
            long now = c.w.getTotalWorldTime();
            if (now - c.p.getEntityData().getLong("ua_stoneskin") > 200L) {
                c.p.getEntityData().setLong("ua_stoneskin", now);
                c.p.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 200, 0, false, true));
            }
        } else if (SpellArts.elIndex(c) == 1) {
            Vec3d a = at;
            SkillServer.repeat(10, 10, 4, k -> {
                for (EntityLivingBase t : SkillShapes.around(c.w, a.x, a.y, a.z, r)) {
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 25, 1));
                }
            });
        }
    }

    public static void onCast(EntityPlayerMP p, int element) {
        if (element == 3) {
            p.addPotionEffect(new PotionEffect(MobEffects.SPEED, 60, 0, false, false));
        }
    }

    public static int fusion(int a, int b) {
        for (int i = 0; i < FUSION_PAIR.length; ++i) {
            if ((FUSION_PAIR[i][0] != a || FUSION_PAIR[i][1] != b) && (FUSION_PAIR[i][0] != b || FUSION_PAIR[i][1] != a)) continue;
            return i;
        }
        return -1;
    }

    public static void fusionHit(SkillCtx c, EntityLivingBase t, float dmg) {
        if (c.fusion < 0) {
            return;
        }
        EntityPlayerMP p = c.p;
        switch (c.fusion) {
            case 0: {
                Fx.at(c.w, Fx.v(10, 1), c.el, t.posX, t.posY + 1.0, t.posZ, 1.4);
                for (EntityLivingBase o : SkillShapes.around(c.w, t.posX, t.posY, t.posZ, 2.5)) {
                    if (o == t) continue;
                    SkillShapes.damage(c, o, dmg * 0.35f, SkillShapes.hit());
                }
                break;
            }
            case 3: {
                for (EntityLivingBase o : SkillShapes.around(c.w, t.posX, t.posY, t.posZ, 3.0)) {
                    o.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 50, 2));
                    SkillShapes.pull(o, t.posX, t.posZ, -0.4);
                }
                break;
            }
            case 4: {
                long now = c.w.getTotalWorldTime();
                if (t.getEntityData().getLong("za_st_frozen") > now) {
                    SkillShapes.damage(c, t, dmg * 0.5f, SkillShapes.hit());
                    Fx.at(c.w, Fx.v(10, 3), 2, t.posX, t.posY + 1.0, t.posZ, 1.0);
                    break;
                }
                if (!(p.getRNG().nextFloat() < 0.25f)) break;
                t.getEntityData().setLong("za_st_frozen", now + 40L);
                Fx.on(t, 19, 2, 1.0, 0.0, 40);
                break;
            }
            case 5: {
                double dx = t.posX - p.posX;
                double dz = t.posZ - p.posZ;
                double l = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
                t.motionX += dx / l * 0.5;
                t.motionZ += dz / l * 0.5;
                t.velocityChanged = true;
                break;
            }
            case 7: {
                t.addPotionEffect(new PotionEffect(MobEffects.WITHER, 80, 1));
                break;
            }
            case 8: {
                p.heal(dmg * 0.1f);
                for (EntityPlayer o : c.w.getEntitiesWithinAABB(EntityPlayer.class, p.getEntityBoundingBox().grow(8.0, 3.0, 8.0))) {
                    if (o == p) continue;
                    o.heal(dmg * 0.1f);
                }
                break;
            }
        }
    }

    public static void fusionImpact(SkillCtx c, Vec3d at, double r) {
        if (c.fusion != 1 && c.fusion != 2 && c.fusion != 6) {
            return;
        }
        float d = c.dmg(1.2, true);
        int kind = c.fusion;
        Fx.send(c.w, 13, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, r, 0.0, 60, -1);
        SkillServer.repeat(10, 10, 6, k -> {
            for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, r)) {
                if (kind == 1) {
                    t.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 30, 0));
                    SkillShapes.damage(c, t, d, SkillShapes.hit());
                    continue;
                }
                if (kind == 2) {
                    t.setFire(2);
                    SkillShapes.damage(c, t, d * 1.2f, SkillShapes.hit());
                    continue;
                }
                t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 30, 2));
                t.addPotionEffect(new PotionEffect(MobEffects.POISON, 40, 0));
            }
        });
    }

    public static int rank(EntityPlayer p, int art) {
        return art < 0 || art >= ART.length ? 0 : Magic.magicData(p).getInteger("art" + art);
    }

    public static int[] ranks(EntityPlayer p) {
        int[] r = new int[ART.length];
        for (int i = 0; i < r.length; ++i) {
            r[i] = SpellArts.rank(p, i);
        }
        return r;
    }

    static void learn(EntityPlayerMP p, int art) {
        NBTTagCompound mg = Magic.magicData(p);
        int r = mg.getInteger("art" + art);
        if (r >= 3) {
            p.sendMessage(new TextComponentString("\u00a77" + ART[art] + " is already rank III."));
            return;
        }
        mg.setInteger("art" + art, r + 1);
        String[] rn = new String[]{"I", "II", "III"};
        p.sendMessage(new TextComponentString("\u00a7dArcane Art: \u00a7f" + ART[art] + " " + rn[r] + "\u00a7d. Use it in the Spell Weave (Arcane Art node)."));
        Fx.at(p.world, 20, Magic.ELEMENT_FX[ART_EL[art]], p.posX, p.posY + 1.0, p.posZ, 1.4);
        Fx.sound(p, "minecraft:ui.toast.challenge_complete", 0.8f, 1.2f);
        Magic.sendWeave(p);
    }

    public static boolean cast(EntityPlayerMP p, int art, int slot, float mult, Vec3d aim, SpellVM.Hooks hooks) {
        int rank = SpellArts.rank(p, art);
        if (rank <= 0) {
            p.sendStatusMessage(new TextComponentString("\u00a77You have not learned " + ART[Math.max(0, art)] + " (Arcane Scroll)."), true);
            return false;
        }
        int el = ART_EL[art];
        Magic.Spell s = new Magic.Spell();
        s.shape = 0;
        s.which = 0;
        SkillCtx c = Magic.prepareEl(p, slot, s, el, -1);
        if (c == null) {
            return false;
        }
        c.name = ART[art];
        c.dmgMult *= mult * (1.0f + 0.3f * (float)(rank - 1));
        float R = 1.0f + 0.15f * (float)(rank - 1);
        Vec3d at = aim != null ? aim : SkillShapes.aim(p, 24.0);
        Vec3d ground = new Vec3d(at.x, SkillShapes.ground(c.w, at.x, at.y + 0.5, at.z), at.z);
        Vec3d me = new Vec3d(p.posX, p.posY, p.posZ);
        switch (art) {
            case 0: {
                Fx.send(c.w, 11, c.el, ground.x, ground.y, ground.z, 0.0, 0.0, 0.0, 3.0f * R, 0.0, 30, -1);
                SkillServer.schedule(30, () -> {
                    SpellArts.boom(c, ground, 4.0f * R, c.dmg(16.0, false), 1.2, hooks);
                    Fx.shake(c.w, ground.x, ground.y, ground.z, 16.0, 0.6f, 10);
                    SpellArts.zone(c, ground, 3.0f * R, 6, 0.8f, hooks);
                });
                break;
            }
            case 1: {
                SkillShapes.blink(p, c.lx, c.lz, 10.0f * R);
                Fx.send(c.w, 9, c.el, me.x, me.y, me.z, p.posX, p.posY, p.posZ, 0.0, 0.0, 6, -1);
                Vec3d dir = new Vec3d(p.posX - me.x, 0.0, p.posZ - me.z);
                double len = Math.max(1.0, dir.lengthVector());
                int hit = 0;
                for (EntityLivingBase t : SkillShapes.lineTargets(c.w, me.addVector(0.0, 1.0, 0.0), dir.normalize(), len, 1.6)) {
                    if (!SpellArts.hitOne(c, t, c.dmg(9.0, false), me, hooks)) continue;
                    ++hit;
                }
                p.heal((float)(4 * hit) * R);
                break;
            }
            case 2: {
                Fx.send(c.w, 13, c.el, ground.x, ground.y, ground.z, 0.0, 0.0, 0.0, 5.0f * R, 0.0, 120, -1);
                float d = c.dmg(2.2, true);
                SkillServer.repeat(0, 10, 12, k -> {
                    Fx.at(c.w, 22, c.el, ground.x, ground.y + 6.0, ground.z, 4.0f * R);
                    if (k % 2 == 0) {
                        ElementalWorld.pulseWorld(c, ground, 4.5f * R, ElementalWorld.ICE);
                    }
                    for (EntityLivingBase t : SkillShapes.around(c.w, ground.x, ground.y, ground.z, 5.0f * R)) {
                        t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 30, 2));
                        SpellArts.hitOne(c, t, d, ground, hooks);
                    }
                });
                break;
            }
            case 3: {
                Fx.at(c.w, Fx.v(3, 4), c.el, ground.x, ground.y + 0.5, ground.z, 4.0f * R);
                ElementalWorld.impact(c, ground, 4.0f * R, c.dmg(5.0, false), true);
                for (EntityLivingBase t : SkillShapes.around(c.w, ground.x, ground.y, ground.z, 4.0f * R)) {
                    t.getEntityData().setLong("za_st_frozen", c.w.getTotalWorldTime() + (long)(60.0f * R));
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, (int)(60.0f * R), 6));
                    Fx.on(t, 19, c.el, 1.2, 0.0, (int)(60.0f * R));
                    SpellArts.hitOne(c, t, c.dmg(5.0, false), ground, hooks);
                }
                ElementalWorld.sustainExplosion(c, ground, 4.0f * R, c.dmg(4.5, false), 12, (int)(56.0f * R), 14, false);
                break;
            }
            case 4: {
                float d = c.dmg(9.0, false);
                SkillServer.repeat(0, 8, (int)(6.0f * R), k -> {
                    List<EntityLivingBase> l = SkillShapes.around(c.w, ground.x, ground.y, ground.z, 7.0f * R);
                    Vec3d strike = l.isEmpty() ? ground.addVector((p.getRNG().nextDouble() - 0.5) * 8.0, 0.0, (p.getRNG().nextDouble() - 0.5) * 8.0) : SpellVM.center(l.get(p.getRNG().nextInt(l.size())));
                    Fx.send(c.w, 15, c.el, strike.x, strike.y + 12.0, strike.z, strike.x, strike.y, strike.z, 1.0, 0.0, 5, -1);
                    Fx.sound(c.w, strike.x, strike.y, strike.z, "minecraft:entity.lightning.thunder", 0.6f, 1.4f);
                    SpellArts.boom(c, strike, 2.2, d, 0.3, hooks);
                });
                break;
            }
            case 5: {
                Set<Integer> done = SkillShapes.set();
                List<EntityLivingBase> first = SkillMoves.aimTargets(c, 20.0, 0.8);
                EntityLivingBase cur = first.isEmpty() ? null : first.get(0);
                Vec3d from = new Vec3d(p.posX, p.posY + 1.5, p.posZ);
                float d = c.dmg(8.0, false);
                int j = 0;
                while ((float)j < 8.0f * R && cur != null) {
                    done.add(cur.getEntityId());
                    Vec3d to = SpellVM.center(cur);
                    Fx.send(c.w, 15, c.el, from.x, from.y, from.z, to.x, to.y, to.z, 0.8, 0.0, 5, -1);
                    SpellArts.hitOne(c, cur, d, from, hooks);
                    from = to;
                    d *= 0.9f;
                    EntityLivingBase next = null;
                    double nd = 81.0;
                    for (EntityLivingBase o : SkillShapes.around(c.w, cur.posX, cur.posY, cur.posZ, 9.0)) {
                        double q = o.getDistanceSq(cur);
                        if (done.contains(o.getEntityId()) || !(q < nd)) continue;
                        nd = q;
                        next = o;
                    }
                    cur = next;
                    ++j;
                }
                break;
            }
            case 6: {
                Vec3d look = p.getLookVec();
                Vec3d dir = new Vec3d(look.x, 0.0, look.z).normalize();
                float d = c.dmg(2.5, true);
                SkillServer.repeat(0, 5, (int)(24.0f * R), k -> {
                    Vec3d pos = me.add(dir.scale(2.0 + (double)k * 0.5)).addVector(0.0, 0.2, 0.0);
                    if (k % 4 == 0) {
                        Fx.send(c.w, 33, c.el, pos.x, pos.y, pos.z, 0.0, 0.0, 0.0, 1.5 * (double)R, 5.0, 24, -1);
                        ElementalWorld.pulseWorld(c, pos, 3.0f * R, ElementalWorld.WIND);
                    }
                    for (EntityLivingBase t : SkillShapes.around(c.w, pos.x, pos.y, pos.z, 3.0f * R)) {
                        SkillShapes.pull(t, pos.x, pos.z, 0.25);
                        t.motionY = Math.max(t.motionY, 0.25);
                        t.velocityChanged = true;
                        SpellArts.hitOne(c, t, d, pos, hooks);
                    }
                });
                break;
            }
            case 7: {
                Fx.at(c.w, Fx.v(3, 1), c.el, me.x, me.y + 1.0, me.z, 7.0f * R);
                ElementalWorld.impact(c, me, 7.0f * R, c.dmg(6.0, false), true);
                for (EntityLivingBase t : SkillShapes.around(c.w, me.x, me.y, me.z, 7.0f * R)) {
                    double dx = t.posX - me.x;
                    double dz = t.posZ - me.z;
                    double l = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
                    t.motionX = dx / l * 1.6;
                    t.motionZ = dz / l * 1.6;
                    t.motionY = 0.5;
                    t.velocityChanged = true;
                    SpellArts.hitOne(c, t, c.dmg(6.0, false), me, hooks);
                }
                break;
            }
            case 8: {
                float d = c.dmg(7.0, false);
                SkillServer.repeat(0, 12, 3, k -> {
                    if (p.isDead || p.world != c.w) {
                        return;
                    }
                    double r = 4.0f + (float)(k * 3) * R;
                    Fx.at(c.w, Fx.v(2, 4), 5, p.posX, p.posY + 0.1, p.posZ, r);
                    Fx.shake(c.w, p.posX, p.posY, p.posZ, 14.0, 0.4f, 6);
                    ElementalWorld.impact(c, new Vec3d(p.posX, p.posY, p.posZ), Math.min(7.5, r * 0.75), d, true);
                    for (EntityLivingBase t : SkillShapes.around(c.w, p.posX, p.posY, p.posZ, r)) {
                        if (!((double)t.getDistance(p) > r - 3.5)) continue;
                        t.motionY = 0.55;
                        t.velocityChanged = true;
                        SpellArts.hitOne(c, t, d, new Vec3d(p.posX, p.posY, p.posZ), hooks);
                    }
                });
                break;
            }
            case 9: {
                for (int k2 = 0; k2 < 4; ++k2) {
                    double a = (double)k2 * Math.PI / 2.0;
                    Fx.send(c.w, 35, 5, me.x + Math.cos(a) * 4.0, me.y, me.z + Math.sin(a) * 4.0, -Math.sin(a), 0.0, Math.cos(a), 6.0, 0.0, 160, -1);
                }
                for (EntityPlayer o : c.w.getEntitiesWithinAABB(EntityPlayer.class, p.getEntityBoundingBox().grow(6.0, 3.0, 6.0))) {
                    o.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 300, (int)(1.0f + R), false, true));
                    o.addPotionEffect(new PotionEffect(MobEffects.RESISTANCE, 160, 0, false, true));
                }
                float d = c.dmg(2.0, true);
                SkillServer.repeat(0, 10, 16, k -> {
                    for (EntityLivingBase t : SkillShapes.around(c.w, me.x, me.y, me.z, 5.0)) {
                        if (!(t.getDistance(me.x, t.posY, me.z) > 3.0)) continue;
                        SkillShapes.pull(t, me.x, me.z, -0.6);
                        SpellArts.hitOne(c, t, d, me, hooks);
                    }
                });
                break;
            }
            case 10: {
                Fx.send(c.w, 33, c.el, ground.x, ground.y + 1.2, ground.z, 0.0, 0.0, 0.0, 2.5 * (double)R, 8.0, 60, -1);
                SkillServer.repeat(0, 5, 12, k -> {
                    if (k % 4 == 0) {
                        ElementalWorld.pulseWorld(c, ground, 5.0f * R, ElementalWorld.SHADOW);
                    }
                    for (EntityLivingBase t : SkillShapes.around(c.w, ground.x, ground.y, ground.z, 9.0f * R)) {
                        SkillShapes.pull(t, ground.x, ground.z, 0.45);
                    }
                });
                SkillServer.schedule(62, () -> {
                    Vec3d center = ground.addVector(0.0, 1.0, 0.0);
                    float bd = c.dmg(14.0, false);
                    SpellArts.boom(c, center, 5.0f * R, bd, 0.2, hooks);
                    Fx.shake(c.w, ground.x, ground.y, ground.z, 14.0, 0.5f, 8);
                    Fx.send(c.w, 13, c.el, ground.x, ground.y + 0.1, ground.z, 0.0, 0.0, 0.0, 4.0f * R, 0.0, 60, -1);
                    ElementalWorld.sustainExplosion(c, ground, 4.2f * R, bd * 0.45f, 10, 52, 12, true);
                });
                break;
            }
            case 11: {
                Magic.Spell sm = new Magic.Spell();
                sm.shape = 12;
                sm.which = 0;
                sm.pw = (int)(3.0f * R);
                sm.sz = (int)(4.0f * R);
                for (int k3 = 0; k3 < 3; ++k3) {
                    SpellForge.castShape(c, sm, "", null, null, hooks);
                }
                break;
            }
            case 12: {
                List<EntityLivingBase> l = SkillMoves.aimTargets(c, 24.0, 1.0);
                Vec3d spot = l.isEmpty() ? ground : SpellVM.center(l.get(0));
                Fx.send(c.w, Fx.v(6, 3), 12, spot.x, spot.y - 1.0, spot.z, 0.0, 0.0, 0.0, 2.2 * (double)R, 1.0, 14, -1);
                Vec3d sp2 = spot;
                SkillServer.schedule(8, () -> {
                    SpellArts.boom(c, sp2, 2.5 * (double)R, c.dmg(18.0, false), 0.3, hooks);
                    for (EntityPlayer o : c.w.getEntitiesWithinAABB(EntityPlayer.class, p.getEntityBoundingBox().grow(8.0, 4.0, 8.0))) {
                        o.heal(4.0f * R);
                        Fx.on(o, 18, 12, 1.0, 0.0, 10);
                    }
                });
                break;
            }
            case 13: {
                Fx.send(c.w, 13, 12, me.x, me.y, me.z, 0.0, 0.0, 0.0, 5.0f * R, 0.0, 120, -1);
                float d = c.dmg(2.0, true);
                SkillServer.repeat(0, 20, 6, k -> {
                    for (EntityPlayer o : c.w.getEntitiesWithinAABB(EntityPlayer.class, new AxisAlignedBB(me.x - (double)(5.0f * R), me.y - 2.0, me.z - (double)(5.0f * R), me.x + (double)(5.0f * R), me.y + 3.0, me.z + (double)(5.0f * R)))) {
                        o.heal(1.5f * R);
                        if (o.isBurning()) {
                            o.extinguish();
                        }
                        o.removePotionEffect(MobEffects.POISON);
                        o.removePotionEffect(MobEffects.WITHER);
                        o.removePotionEffect(MobEffects.BLINDNESS);
                    }
                    for (EntityLivingBase t : SkillShapes.around(c.w, me.x, me.y, me.z, 5.0f * R)) {
                        if (t.isEntityUndead()) {
                            t.setFire(4);
                        }
                        SpellArts.hitOne(c, t, t.isEntityUndead() ? d * 2.0f : d, me, hooks);
                    }
                });
                break;
            }
            case 14: {
                Vec3d look = p.getLookVec();
                Vec3d dir = new Vec3d(look.x, 0.0, look.z).normalize();
                SkillServer.repeat(0, 10, (int)(10.0f * R), k -> {
                    Vec3d pos = ground.add(dir.scale((double)k * 0.4));
                    Fx.at(c.w, 13, 13, pos.x, pos.y, pos.z, 3.0f * R);
                    if (k % 2 == 0) {
                        ElementalWorld.pulseWorld(c, pos, 3.2 * (double)R, ElementalWorld.POISON);
                    }
                    for (EntityLivingBase t : SkillShapes.around(c.w, pos.x, pos.y, pos.z, 3.5 * (double)R)) {
                        t.addPotionEffect(new PotionEffect(MobEffects.POISON, 60, 1));
                        SpellArts.hitOne(c, t, c.dmg(1.2, true), pos, hooks);
                    }
                });
                break;
            }
            default: {
                Fx.at(c.w, Fx.v(3, 2), 13, me.x, me.y + 0.5, me.z, 6.0f * R);
                ElementalWorld.impact(c, me, 6.0f * R, c.dmg(5.0, false), true);
                for (EntityLivingBase t : SkillShapes.around(c.w, me.x, me.y, me.z, 6.0f * R)) {
                    t.addPotionEffect(new PotionEffect(MobEffects.POISON, (int)(120.0f * R), 1));
                    t.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, (int)(120.0f * R), 0));
                    SpellArts.hitOne(c, t, c.dmg(5.0, false), me, hooks);
                }
                Fx.send(c.w, 13, 13, me.x, me.y + 0.08, me.z, 0.0, 0.0, 0.0, 4.5f * R, 0.0, 60, -1);
                ElementalWorld.sustainExplosion(c, me, 4.8f * R, c.dmg(4.5, false), 12, 52, 12, true);
            }
        }
        Fx.sound(p, CAST_SOUND[el], 0.9f, 0.9f);
        return true;
    }

    private static boolean hitOne(SkillCtx c, EntityLivingBase t, float dmg, Vec3d from, SpellVM.Hooks hooks) {
        SkillShapes.Hit h = SkillShapes.hit();
        h.from = from;
        if (!SkillShapes.damage(c, t, dmg, h)) {
            return false;
        }
        SpellArts.onHit(c, t, dmg);
        if (hooks != null) {
            hooks.onHit(t, SpellVM.center(t));
        }
        return true;
    }

    private static void boom(SkillCtx c, Vec3d at, double r, float dmg, double push, SpellVM.Hooks hooks) {
        Fx.at(c.w, 5, c.el, at.x, at.y, at.z, r);
        SpellTerrain.blast(c, at, r);
        ElementalWorld.impact(c, at, r, dmg, r >= 3.0);
        for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, r)) {
            SkillShapes.Hit h = SkillShapes.hit();
            h.from = at;
            h.push = push;
            if (!SkillShapes.damage(c, t, dmg, h)) continue;
            SpellArts.onHit(c, t, dmg);
            if (hooks == null) continue;
            hooks.onHit(t, SpellVM.center(t));
        }
        if (hooks != null) {
            hooks.onEnd(at);
        }
    }

    private static void zone(SkillCtx c, Vec3d at, double r, int halfSeconds, float dmgBase, SpellVM.Hooks hooks) {
        Fx.send(c.w, 13, c.el, at.x, at.y, at.z, 0.0, 0.0, 0.0, r, 0.0, halfSeconds * 10, -1);
        float d = c.dmg(dmgBase, true);
        int el = ElementalWorld.resolveElement(c);
        SkillServer.repeat(10, 10, halfSeconds, k -> {
            if (el >= 0 && k % 2 == 0) {
                ElementalWorld.pulseWorld(c, at, r * 0.85, el);
            }
            for (EntityLivingBase t : SkillShapes.around(c.w, at.x, at.y, at.z, r)) {
                SpellArts.hitOne(c, t, d, at, null);
            }
        });
    }

    public static ItemStack scroll(int art) {
        ItemStack s = new ItemStack(SCROLL);
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("art", Math.max(0, Math.min(ART.length - 1, art)));
        s.setTagCompound(t);
        return s;
    }

    public static ItemStack randomScroll(Random r) {
        return SpellArts.scroll(r.nextInt(ART.length));
    }

    static {
        FUSION = new String[]{"Plasma", "Steam", "Magma", "Frostgale", "Glacial Shock", "Tempest", "Mire", "Blight", "Twilight"};
        FUSION_DESC = new String[]{"Fire + Lightning: every hit bursts in a small chain explosion.", "Fire + Ice: impacts leave a scalding cloud that blinds and burns.", "Fire + Earth: impacts leave molten ground for 3 s.", "Ice + Wind: hits slow and push everything around the target.", "Ice + Lightning: hits may freeze solid; frozen enemies take +50%.", "Wind + Lightning: bolts fly much faster and pierce 2 more; hits throw back.", "Earth + Poison: impacts leave a mire (slow, poison).", "Shadow + Poison: hits wither (Wither II).", "Shadow + Light: lifesteal, and allies near you heal 10% of the damage."};
        FUSION_PAIR = new int[][]{{0, 2}, {0, 1}, {0, 4}, {1, 3}, {1, 2}, {3, 2}, {4, 7}, {5, 7}, {5, 6}};
        CAST_SOUND = new String[]{"minecraft:item.firecharge.use", "minecraft:block.glass.break", "minecraft:entity.lightning.impact", "minecraft:entity.enderdragon.flap", "minecraft:block.gravel.break", "minecraft:entity.endermen.teleport", "minecraft:block.note.chime", "minecraft:entity.witch.drink"};
    }

    public static class ItemArcaneScroll
    extends Item {
        public ItemArcaneScroll() {
            this.setMaxStackSize(16);
        }

        static int art(ItemStack s) {
            return s.hasTagCompound() ? Math.max(0, Math.min(ART.length - 1, s.getTagCompound().getInteger("art"))) : 0;
        }

        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack s = p.getHeldItem(hand);
            if (!w.isRemote && p instanceof EntityPlayerMP) {
                if (!Stats.on(w)) {
                    return new ActionResult<ItemStack>(EnumActionResult.PASS, s);
                }
                int a = ItemArcaneScroll.art(s);
                if (SpellArts.rank(p, a) >= 3) {
                    p.sendMessage(new TextComponentString("\u00a77" + ART[a] + " is already rank III."));
                    return new ActionResult<ItemStack>(EnumActionResult.FAIL, s);
                }
                SpellArts.learn((EntityPlayerMP)p, a);
                if (!p.capabilities.isCreativeMode) {
                    s.shrink(1);
                }
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
        }

        public String getItemStackDisplayName(ItemStack s) {
            return "Arcane Scroll: " + ART[ItemArcaneScroll.art(s)];
        }

        public boolean hasEffect(ItemStack s) {
            return true;
        }

        @SideOnly(value=Side.CLIENT)
        public void addInformation(ItemStack s, World w, List<String> tip, ITooltipFlag flag) {
            int a = ItemArcaneScroll.art(s);
            tip.add("\u00a7d" + Magic.ELEMENT_NAME[ART_EL[a]] + " Arcane Art");
            tip.add("\u00a77" + ART_DESC[a]);
            tip.add("\u00a78" + ART_COST[a] + " mana, " + ART_CD[a] / 20 + "s cooldown. Right-click to learn (a copy raises the rank).");
        }

        public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
            if (this.isInCreativeTab(tab)) {
                for (int i = 0; i < ART.length; ++i) {
                    items.add(SpellArts.scroll(i));
                }
            }
        }
    }
}

