package com.imba.undyingarcana;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;

/**
 * Spell engraving (0.10.0): a grimoire spell is copied onto a melee weapon. Every full swing then releases the spell's
 * element along the swing (slash arc + crescent wave, thrust ray, slam blast, spin nova, dash line) and the combo
 * finisher casts the whole engraved spell at the point of the strike. Two-element spells alternate element per
 * swing, so a combo reacts with itself. The wielder pays the mana and brings their own Magic, mastery and power cap.
 * Weapon data: Gear tag "eng" = {g: graph, n: name, by: engraver, sh/el/el2: main shape}.
 */
final class Engrave {
    static final int SLASH = 0, BACKSLASH = 1, WIDE = 2, THRUST = 3, SLAM = 4, SPIN = 5, DASH = 6;
    static final String[] KIND = new String[]{"Slash", "Backslash", "Wide slash", "Thrust", "Slam", "Spin", "Dash"};
    /** Swing kinds of the normal combo steps per archetype (cycled), Blade..Fist. */
    static final int[][] STEPS = new int[][]{
            {SLASH, BACKSLASH, THRUST}, {SLASH, SLASH}, {THRUST}, {SLASH, BACKSLASH}, {WIDE, SLAM},
            {SLAM}, {THRUST, WIDE, THRUST}, {THRUST}, {WIDE}, {THRUST}};
    /** Extra swing shape of the finisher before the spell is released (-1 = none). */
    static final int[] FINISH = new int[]{-1, DASH, -1, SPIN, -1, -1, -1, -1, SPIN, SLAM};
    static final String[] SPIN_TYPES = new String[]{"scythe", "glaive", "halberd", "staff"};
    static final Map<UUID, long[]> STATE = new HashMap<>();

    private Engrave() {
    }

    static Balance.Config cfg() {
        return Balance.get();
    }

    // ------------------------------------------------------------ data

    /** The engraving on a stack, or null. Never creates tags. */
    static NBTTagCompound data(ItemStack s) {
        if (s == null || s.isEmpty() || !s.hasTagCompound() || !s.getTagCompound().hasKey("ua")) {
            return null;
        }
        NBTTagCompound ua = s.getTagCompound().getCompoundTag("ua");
        return ua.hasKey("eng") ? ua.getCompoundTag("eng") : null;
    }

    /** Melee archetype of the held weapon (0..9), or -1 when it cannot carry an engraving. */
    static int arch(EntityPlayer p) {
        ItemStack w = p.getHeldItemMainhand();
        if (w.isEmpty() || !Gear.isWeapon(w)) {
            return -1;
        }
        int a = WeaponKit.archOf(p);
        return a >= 0 && a <= WeaponKit.FIST ? a : -1;
    }

    static boolean spinFinisher(ItemStack w) {
        String t = WeaponKit.typeOf(w);
        for (String s : SPIN_TYPES) {
            if (s.equals(t)) {
                return true;
            }
        }
        return false;
    }

    /** Why a graph cannot be engraved, or "" when it can. */
    static String refusal(SpellGraph g) {
        if (g == null || g.mainShape() == null) {
            return "That spell has no shape to engrave.";
        }
        for (SpellGraph.Node n : g.nodes) {
            if (n.type == 49) {
                return "Restore Mana cannot be engraved.";
            }
            if (n.type == 16) {
                return "Cast Spell cannot be engraved.";
            }
            if (n.type >= 1 && n.type <= 6) {
                return "Only On Cast spells can be engraved (no On Hit, On Kill, Every X s or When Hurt triggers).";
            }
        }
        return "";
    }

    /** Op 32: a = grimoire slot to engrave on the held weapon, -1 erases it. */
    static void act(EntityPlayerMP p, int slot) {
        ItemStack w = p.getHeldItemMainhand();
        if (Engrave.arch(p) < 0) {
            Engrave.status(p, "§7Hold a melee weapon to engrave a spell on it.");
            return;
        }
        if (slot < 0) {
            if (Engrave.data(w) != null) {
                Gear.tag(w).removeTag("eng");
                Engrave.status(p, "§7The engraving fades from your " + w.getDisplayName() + ".");
                Fx.sound(p, "minecraft:block.enchantment_table.use", 0.8f, 0.6f);
            }
            return;
        }
        if (slot >= Math.min(6, Magic.spellSlots(p)) || !Magic.hasGrimoire(p)) {
            Engrave.status(p, "§7That spell slot is not open.");
            return;
        }
        SpellGraph g = Magic.graph(p, slot);
        String why = Engrave.refusal(g);
        if (why.isEmpty() && Magic.check(p, slot, g) != null) {
            why = "That spell is not valid for you right now.";
        }
        if (!why.isEmpty()) {
            Engrave.status(p, "§c" + why);
            return;
        }
        int cost = Engrave.cfg().engraveCost;
        if (!Coins.spend(p, cost)) {
            Engrave.status(p, "§cEngraving costs " + cost + " Soul Coins.");
            return;
        }
        SpellGraph.Node m = g.mainShape();
        NBTTagCompound e = new NBTTagCompound();
        e.setTag("g", g.toNBT());
        e.setString("n", g.name);
        e.setString("by", p.getName());
        e.setInteger("sh", m.p[0]);
        e.setInteger("el", m.p[1]);
        e.setInteger("el2", m.p[2]);
        Gear.tag(w).setTag("eng", e);
        p.sendMessage(new TextComponentString("§6⚒ Engraved §e" + g.name + "§6 (" + Engrave.describe(e) + ") on your " + w.getDisplayName() + "."));
        Fx.sound(p, "minecraft:block.anvil.use", 0.8f, 1.3f);
        Fx.send(p.world, 12, Engrave.fx(m.p[1], m.p[2]), p.posX, p.posY + 0.05, p.posZ, 0.0, 0.0, 0.0, 1.6, 0.0, 30, -1);
        Power.sync(p, true);
    }

    static int fx(int el, int el2) {
        el = Math.max(0, Math.min(7, el));
        return el2 >= 0 && el2 < 8 && el2 != el ? Fx.combo(el, el2) : Magic.ELEMENT_FX[el];
    }

    /** "Meteor · Fire + Ice" */
    static String describe(NBTTagCompound e) {
        int sh = Math.max(0, Math.min(Magic.SHAPE.length - 1, e.getInteger("sh")));
        int el = Math.max(0, Math.min(7, e.getInteger("el")));
        int el2 = e.getInteger("el2");
        return Magic.SHAPE[sh] + " · " + Magic.ELEMENT_NAME[el] + (el2 >= 0 && el2 < 8 && el2 != el ? " + " + Magic.ELEMENT_NAME[el2] : "");
    }

    static void status(EntityPlayerMP p, String s) {
        p.sendStatusMessage(new TextComponentString(s), true);
    }

    // ------------------------------------------------------------ swings

    /** [last proc tick, swing counter, last no-mana note] */
    static long[] st(EntityPlayer p) {
        return STATE.computeIfAbsent(p.getUniqueID(), k -> new long[]{-1000L, 0L, -1000L});
    }

    /** Op 29: a = combo step the client played, code = charge*100 (+1000 for a finisher). Returns true when the swing cast. */
    static boolean onSwing(EntityPlayerMP p, int step, int code) {
        ItemStack w = p.getHeldItemMainhand();
        NBTTagCompound e = Engrave.data(w);
        int arch = Engrave.arch(p);
        if (e == null || arch < 0 || !p.isEntityAlive() || Forms.form(p) >= 0 || p.isHandActive()) {
            return false;
        }
        boolean finisher = code >= 1000;
        float charge = (float)(code % 1000) / 100.0f;
        if (charge < 0.9f) {
            return false;
        }
        long now = p.world.getTotalWorldTime();
        long[] s = Engrave.st(p);
        int gap = Math.max(8, Math.round(p.getCooldownPeriod() * 0.8f));
        if (now - s[0] < (long)gap) {
            return false;
        }
        SpellGraph g = SpellGraph.fromNBT(e.getCompoundTag("g"));
        SpellGraph.Node main = g.mainShape();
        if (main == null || !Engrave.refusal(g).isEmpty()) {
            return false;
        }
        NBTTagCompound m = Magic.magicData(p);
        boolean release = finisher && now >= m.getLong("eng_cd");
        int full = Magic.graphCost(p, -1, g);
        int cost = Math.max(3, Math.round((float)full * (float)(release ? Engrave.cfg().engraveFinisherMana : Engrave.cfg().engraveSwingMana) / 100.0f));
        if (Power.mana(p) < (float)cost) {
            if (now - s[2] > 40L) {
                s[2] = now;
                Engrave.status(p, "§7⚒ Not enough mana for the engraving.");
            }
            return false;
        }
        Power.setMana(p, Power.mana(p) - (float)cost);
        s[0] = now;
        ++s[1];
        Magic.Spell sp = SpellGraph.shapeSpell(main);
        sp.pw = Math.min(sp.pw, Magic.powerCap(p));
        int el = main.p[1];
        int el2 = main.p[2];
        int swingEl = el2 >= 0 && el2 < 8 && el2 != el && s[1] % 2L == 0L ? el2 : el;
        int[] kinds = STEPS[arch];
        int kind = finisher ? (spinFinisher(w) ? SPIN : FINISH[arch]) : kinds[Math.floorMod(step, kinds.length)];
        if (kind >= 0) {
            Engrave.swing(p, sp, swingEl, kind, arch == WeaponKit.FIST);
        }
        if (release) {
            Engrave.release(p, g);
            m.setLong("eng_cd", now + (long)Engrave.cfg().engraveFinisherCd);
        }
        return true;
    }

    /** One swing shape: the spell's element, power and size; the shape is the swing's. */
    static int swing(EntityPlayerMP p, Magic.Spell sp, int el, int kind, boolean fist) {
        SkillCtx c = Magic.prepareEl(p, -1, sp, el, -1);
        if (c == null) {
            return 0;
        }
        c.castId = ++SpellVM.nextCastId;
        c.perkChild = true;
        c.name = "Engraved " + KIND[kind];
        float dmg = c.dmg(sp.damage(), false) * Engrave.cfg().engraveSwingMult;
        double k = Math.max(1.0, Math.min(1.6, (double)c.size));
        Vec3d look = p.getLookVec();
        Vec3d dir = new Vec3d(c.lx, 0.0, c.lz);
        double px = p.posX;
        double py = p.posY;
        double pz = p.posZ;
        double cy = py + 1.1;
        int f = c.el;
        Set<Integer> once = new HashSet<>();
        int n = 0;
        switch (kind) {
            case SLASH:
            case BACKSLASH:
            case WIDE: {
                boolean wide = kind == WIDE;
                double r = (wide ? 4.0 : 3.5) * k;
                double half = Math.toRadians(wide ? 110.0 : 70.0);
                double side = kind == BACKSLASH ? -1.0 : 1.0;
                for (EntityLivingBase t : SkillShapes.coneTargets(c, r, half)) {
                    if (once.add(t.getEntityId()) && SkillShapes.damage(c, t, dmg, SkillShapes.hit().push(0.3))) {
                        ++n;
                    }
                }
                Fx.send(p.world, 0, f, px + dir.x * 1.2, cy, pz + dir.z * 1.2, dir.x * side, 0.15 * side, dir.z * side, r * (wide ? 0.75 : 0.6), wide ? 3.6 : 2.4, 6, -1);
                if (!wide) {
                    // the crescent wave flies on from the edge of the arc
                    Vec3d from = new Vec3d(px + dir.x * r * 0.6, cy - 0.2, pz + dir.z * r * 0.6);
                    double len = 6.0 * k;
                    for (EntityLivingBase t : SkillShapes.lineTargets(p.world, from, dir, len, 1.2)) {
                        if (once.add(t.getEntityId()) && SkillShapes.damage(c, t, dmg * 0.6f, SkillShapes.hit().push(0.2))) {
                            ++n;
                        }
                    }
                    Fx.send(p.world, 14, f, from.x, from.y, from.z, dir.x, 0.0, dir.z, 1.4, 0.8, 8, -1);
                }
                Fx.sound(p.world, px, cy, pz, "minecraft:entity.player.attack.sweep", 0.8f, 1.3f);
                break;
            }
            case THRUST:
            case DASH: {
                boolean dash = kind == DASH;
                Vec3d d = dash ? dir : look;
                double len = (dash ? 6.0 : (fist ? 4.0 : 8.0)) * k;
                Vec3d from = new Vec3d(px, py + (double)p.getEyeHeight() - 0.3, pz);
                Vec3d to = from.add(d.scale(len));
                for (EntityLivingBase t : SkillShapes.lineTargets(p.world, from, d, len, dash ? 1.0 : 0.9)) {
                    if (once.add(t.getEntityId()) && SkillShapes.damage(c, t, dmg, SkillShapes.hit().push(0.25))) {
                        ++n;
                    }
                }
                Fx.send(p.world, dash ? 9 : 31, f, from.x, from.y, from.z, to.x, to.y, to.z, dash ? 1.0 : 0.6, 0.0, 6, -1);
                Fx.send(p.world, 4, f, from.x, from.y, from.z, to.x, to.y, to.z, 0.35, 0.0, 6, -1);
                Fx.sound(p.world, px, cy, pz, "minecraft:entity.blaze.shoot", 0.6f, 1.6f);
                break;
            }
            case SLAM: {
                double r = 2.5 * k;
                Vec3d at = new Vec3d(px + dir.x * 2.0, py, pz + dir.z * 2.0);
                for (EntityLivingBase t : SkillShapes.around(p.world, at.x, at.y, at.z, r)) {
                    if (once.add(t.getEntityId()) && SkillShapes.damage(c, t, dmg * 1.1f, SkillShapes.hit().lift(0.45).push(0.3))) {
                        ++n;
                    }
                }
                Fx.send(p.world, 32, f, at.x, at.y + 0.05, at.z, dir.x, 0.0, dir.z, r, 0.0, 30, -1);
                Fx.send(p.world, Fx.v(2, 4), f, at.x, at.y + 0.12, at.z, 0.0, 0.0, 0.0, r, 0.0, 10, -1);
                Fx.sound(p.world, at.x, at.y, at.z, "minecraft:entity.generic.explode", 0.6f, 1.4f);
                break;
            }
            default: {
                double r = 3.5 * k;
                for (EntityLivingBase t : SkillShapes.around(p.world, px, py, pz, r)) {
                    if (once.add(t.getEntityId()) && SkillShapes.damage(c, t, dmg, SkillShapes.hit().push(0.6))) {
                        ++n;
                    }
                }
                Fx.send(p.world, 3, f, px, py + 1.0, pz, 0.0, 0.0, 0.0, r, 0.0, 10, -1);
                Fx.sound(p.world, px, cy, pz, "minecraft:entity.player.attack.sweep", 1.0f, 0.8f);
            }
        }
        return n;
    }

    /** Finisher: the whole engraved spell, cast from the chest at the point of the strike. */
    static void release(EntityPlayerMP p, SpellGraph g) {
        Vec3d look = p.getLookVec();
        Vec3d eye = new Vec3d(p.posX, p.posY + (double)p.getEyeHeight(), p.posZ);
        EntityLivingBase best = null;
        double bd = 0.0;
        for (EntityLivingBase t : SkillShapes.around(p.world, p.posX, p.posY, p.posZ, 4.5)) {
            Vec3d to = new Vec3d(t.posX - p.posX, 0.0, t.posZ - p.posZ);
            double d = to.lengthVector();
            if (d > 0.01 && to.scale(1.0 / d).dotProduct(new Vec3d(look.x, 0.0, look.z).normalize()) < 0.3) continue;
            if (best != null && d >= bd) continue;
            best = t;
            bd = d;
        }
        Vec3d aim = best != null ? new Vec3d(best.posX, best.posY + (double)best.height * 0.5, best.posZ) : eye.add(look.scale(5.0));
        Vec3d origin = new Vec3d(p.posX + look.x * 0.8, p.posY + 1.2, p.posZ + look.z * 0.8);
        SpellVM.cast(p, -1, g, Engrave.cfg().engraveFinisherMult, origin, aim, null);
        Fx.send(p.world, 12, Magic.ELEMENT_FX[Math.max(0, Math.min(7, g.mainShape().p[1]))], p.posX, p.posY + 0.05, p.posZ, 0.0, 0.0, 0.0, 1.8, 0.0, 14, -1);
        Fx.sound(p.world, p.posX, p.posY + 1.0, p.posZ, "minecraft:entity.evocation_illager.cast_spell", 1.0f, 1.2f);
    }

    /** Client: tells the server about a full swing (hit or miss) of an engraved weapon. */
    static void clientSwing(EntityPlayer p, int step, float charge, boolean finisher) {
        if (Engrave.data(p.getHeldItemMainhand()) == null || Engrave.arch(p) < 0 || charge < 0.9f) {
            return;
        }
        int code = Math.round(Math.min(1.0f, charge) * 100.0f) + (finisher ? 1000 : 0);
        SkillNet.NET.sendToServer(new SkillNet.MsgAct(29, step, String.valueOf(code)));
    }

    static void forget(EntityPlayer p) {
        STATE.remove(p.getUniqueID());
    }

    static List<String> hint(int arch, ItemStack w) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        if (arch < 0 || arch > WeaponKit.FIST) {
            return out;
        }
        StringBuilder b = new StringBuilder();
        for (int k : STEPS[arch]) {
            if (b.length() > 0) {
                b.append(" > ");
            }
            b.append(KIND[k]);
        }
        int fin = spinFinisher(w) ? SPIN : FINISH[arch];
        b.append(" > ").append(fin >= 0 ? KIND[fin] + " + " : "").append("spell");
        out.add(b.toString());
        return out;
    }
}
