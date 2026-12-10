package com.imba.undyingarcana;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Domain Expansion: a closed zone that rewrites the rules inside it. Any role can open one once a
 * mastery is maxed (element mastery 10, weapon level 10 or a martial style at full mastery).
 * Bosses expand their own domain at low health; touching domains clash and the stronger one swallows the other.
 */
@Mod.EventBusSubscriber(modid="undyingarcana")
public final class SpellDomains {
    public static final String[] LAW = {"Sure-Hit", "Inverted Gravity", "Orbit", "Chain Detonation", "Shared Pain"};
    public static final String[] LAW_DESC = {
        "your projectiles always find a target inside, +20% damage, +2 melee reach",
        "enemies float helplessly (+20% damage taken) and crash down when it ends",
        "enemy projectiles are caught in orbit and fade; your spells loop back",
        "enemies that die inside explode for 25% of their max HP, chaining",
        "you and allies take half damage; the other half is split among enemies inside"};
    public static final String[] SOURCE = {"Spell", "Weapon", "Martial", "Primal"};
    public static final int SURE_HIT = 0;
    public static final int GRAVITY = 1;
    public static final int ORBIT = 2;
    public static final int CHAIN = 3;
    public static final int PAIN = 4;
    /** ua_dom_law values WOVEN..WOVEN+2 pick a woven domain. */
    public static final int WOVEN = 5;
    static final UUID REACH_ID = UUID.fromString("6c1f43a2-8d1e-4b7a-9a55-2f0d0e9d7a11");
    private static final org.apache.logging.log4j.Logger LOG = org.apache.logging.log4j.LogManager.getLogger("UA-domains");
    static final List<Exp> LIVE = new ArrayList<Exp>();
    private static long nextId = 1L;
    /** Set while the domain itself deals damage, so its own hurt rules skip it. */
    private static boolean busy;
    /** Test hook: fake players that are not in the world's entity list. */
    static final List<EntityPlayerMP> EXTRA = new ArrayList<EntityPlayerMP>();
    /** Test hook: last refusal shown to a player. */
    static String lastRefusal = "";

    private SpellDomains() {
    }

    private static Balance.Config cfg() {
        return Balance.get();
    }

    // ------------------------------------------------------------------ unlock and opening

    /** Which source the player would expand with right now: 0 spell, 1 weapon, 2 martial, or -1. */
    public static int source(EntityPlayer p) {
        int f = Forms.form(p);
        if (f >= 0 && Forms.mastery(p, f) >= Forms.MASTERY.length - 1) {
            return 3;
        }
        ItemStack h = p.getHeldItemMainhand();
        if (WeaponLevel.levelable(h) && WeaponLevel.level(h) >= WeaponLevel.MAX && WeaponLevel.arch(h) >= 0) {
            return 1;
        }
        if (Martial.martialHands(p) && Martial.mastery(p, Martial.style(p)) >= Martial.MASTERY.length - 1) {
            return 2;
        }
        return SpellDomains.maxedElement(p) >= 0 ? 0 : -1;
    }

    /** Whether any path is unlocked at all (for the HUD), whatever is held. */
    public static boolean unlocked(EntityPlayer p) {
        if (SpellDomains.source(p) >= 0) {
            return true;
        }
        for (int st = 0; st < Martial.ID.length; ++st) {
            if (Martial.mastery(p, st) >= Martial.MASTERY.length - 1) {
                return true;
            }
        }
        for (int f = 0; f < Forms.ID.length; ++f) {
            if (Forms.mastery(p, f) >= Forms.MASTERY.length - 1) {
                return true;
            }
        }
        for (ItemStack s : p.inventory.mainInventory) {
            if (WeaponLevel.levelable(s) && WeaponLevel.level(s) >= WeaponLevel.MAX) {
                return true;
            }
        }
        return false;
    }

    /** The element with mastery 10 and the most XP, or -1. */
    static int maxedElement(EntityPlayer p) {
        int best = -1;
        for (int el = 0; el < 8; ++el) {
            if (ElementMastery.level(p, el) < ElementMastery.MAX_LEVEL) continue;
            if (best < 0 || ElementMastery.xp(p, el) > ElementMastery.xp(p, best)) {
                best = el;
            }
        }
        return best;
    }

    /** Law values 0-4 are the built-in laws, WOVEN + 0..2 the player's woven domains. */
    public static int law(EntityPlayer p) {
        int l = Stats.data(p).getInteger("ua_dom_law");
        if (SpellDomains.selectable(p, l)) {
            return l;
        }
        return l >= 0 && l < LAW.length ? l : 0;
    }

    static boolean selectable(EntityPlayer p, int l) {
        if (l >= 0 && l < LAW.length) {
            return true;
        }
        int s = l - WOVEN;
        return s >= 0 && s < 3 && s < SpellDomains.wovenSlots(p) && SpellDomains.woven(p, s) != null;
    }

    public static String lawName(EntityPlayer p, int l) {
        if (l >= WOVEN) {
            SpellGraph g = SpellDomains.woven(p, l - WOVEN);
            return g != null ? g.name : "Woven";
        }
        return LAW[Math.max(0, Math.min(LAW.length - 1, l))];
    }

    public static void cycleLaw(EntityPlayerMP p) {
        int l = SpellDomains.law(p);
        for (int k = 1; k <= WOVEN + 3; ++k) {
            int c = (l + k) % (WOVEN + 3);
            if (!SpellDomains.selectable(p, c)) continue;
            l = c;
            break;
        }
        SpellDomains.select(p, l);
    }

    static void select(EntityPlayerMP p, int l) {
        if (!SpellDomains.selectable(p, l)) {
            return;
        }
        Stats.data(p).setInteger("ua_dom_law", l);
        if (l >= WOVEN) {
            SpellGraph g = SpellDomains.woven(p, l - WOVEN);
            p.sendStatusMessage(new TextComponentString("§d✦ Domain: §f" + g.name + " §7- woven (" + DomainRules.of(g).summary() + ")"), true);
        } else {
            p.sendStatusMessage(new TextComponentString("§d✦ Domain Law: §f" + LAW[l] + " §7- " + LAW_DESC[l]), true);
        }
        Power.sync(p, true);
    }

    // ------------------------------------------------------------------ Domain Weave storage

    /** A saved woven domain (slot 0-2), or null. Personal: never printed, copied or traded. */
    public static SpellGraph woven(EntityPlayer p, int slot) {
        NBTTagCompound d = Stats.data(p);
        String k = "ua_dom_w" + slot;
        if (slot < 0 || slot > 2 || !d.hasKey(k, 10)) {
            return null;
        }
        SpellGraph g = SpellGraph.fromNBT(d.getCompoundTag(k));
        return g.shell() != null ? g : null;
    }

    /** One weave slot per maxed path (element, weapon, martial style, beast form), 1 to 3. */
    public static int wovenSlots(EntityPlayer p) {
        int n = 0;
        int[] best = SpellDomains.paths(p);
        for (int s : best) {
            if (s >= 0) {
                ++n;
            }
        }
        return Math.min(3, n);
    }

    /** For each source (spell, weapon, martial, primal): its main stat if that path is maxed, else -1. */
    static int[] paths(EntityPlayer p) {
        int[] out = {-1, -1, -1, -1};
        if (SpellDomains.maxedElement(p) >= 0) {
            out[0] = SpellDomains.mainStat(p, 0);
        }
        for (ItemStack s : p.inventory.mainInventory) {
            if (WeaponLevel.levelable(s) && WeaponLevel.level(s) >= WeaponLevel.MAX) {
                out[1] = SpellDomains.mainStat(p, 1);
                break;
            }
        }
        for (int st = 0; st < Martial.ID.length; ++st) {
            if (Martial.mastery(p, st) >= Martial.MASTERY.length - 1) {
                out[2] = SpellDomains.mainStat(p, 2);
                break;
            }
        }
        for (int f = 0; f < Forms.ID.length; ++f) {
            if (Forms.mastery(p, f) >= Forms.MASTERY.length - 1) {
                out[3] = SpellDomains.mainStat(p, 3);
                break;
            }
        }
        return out;
    }

    /** The stat that sizes a Domain Weave: the best main stat among the maxed paths. */
    public static int weaveStat(EntityPlayer p) {
        int best = 0;
        for (int s : SpellDomains.paths(p)) {
            best = Math.max(best, s);
        }
        return best;
    }

    static int powerCap(EntityPlayer p) {
        return Math.min(70, 20 + SpellDomains.weaveStat(p) / 2);
    }

    /** A cast context for a domain's own shapes: any element, scaled by the domain's main stat. */
    static SkillCtx prepare(EntityPlayerMP p, Magic.Spell sp, int el, int el2) {
        el = Math.max(0, Math.min(7, el));
        if (el2 < 0 || el2 > 7 || el2 == el) {
            el2 = -1;
        }
        int stat = SpellDomains.weaveStat(p);
        SkillCtx c = new SkillCtx(p, Magic.INFO, -1);
        c.name = Magic.ELEMENT_NAME[el] + " " + Magic.SHAPE[Math.max(0, Math.min(Magic.SHAPE.length - 1, sp.shape))];
        c.element = Magic.ELEMENT[el];
        c.status = Magic.ELEMENT[el];
        c.el = Magic.ELEMENT_FX[el];
        c.elId = el;
        if (el2 >= 0) {
            c.el = Fx.combo(el, el2);
            c.fusion = SpellArts.fusion(el, el2);
        }
        c.magic = true;
        c.tierDmg = 1.0f;
        c.level = Builds.skillLevel(stat);
        c.lvlK = 0.25f;
        c.dmgMult *= 1.0f + 0.012f * (float)stat;
        Stats.skillBonus(c);
        c.size *= sp.size();
        c.speed *= sp.speed();
        return c;
    }

    /** Saves a woven domain (empty graph = clear the slot); everything is checked here, not in the editor. */
    public static void saveWeave(EntityPlayerMP p, int slot, NBTTagCompound tag) {
        if (!Stats.on(p.world) || p.isDead || p.isSpectator() || tag == null || slot < 0 || slot > 2) {
            return;
        }
        if (!SpellDomains.unlocked(p)) {
            p.sendMessage(new TextComponentString("§7Master a path first: Domain Weave opens with Domain Expansion."));
            return;
        }
        if (slot >= SpellDomains.wovenSlots(p)) {
            p.sendMessage(new TextComponentString("§7Weave slot " + (slot + 1) + " opens with your " + (slot + 1) + (slot == 1 ? "nd" : "rd") + " maxed path (element, weapon, martial style, beast form)."));
            return;
        }
        SpellGraph g = SpellGraph.fromNBT(tag);
        String key = "ua_dom_w" + slot;
        if (g.nodes.isEmpty()) {
            Stats.data(p).removeTag(key);
            if (Stats.data(p).getInteger("ua_dom_law") == WOVEN + slot) {
                Stats.data(p).setInteger("ua_dom_law", 0);
            }
            p.sendStatusMessage(new TextComponentString("§7Weave slot " + (slot + 1) + " cleared."), true);
            SpellDomains.sendDomain(p);
            Power.sync(p, true);
            return;
        }
        String name = g.name.replace("§", "").trim();
        g.name = name.isEmpty() ? "Woven Domain" : name;
        g.blocks = null;
        int cap = SpellDomains.powerCap(p);
        for (SpellGraph.Node n : g.nodes) {
            if (n.type != 40) continue;
            n.p[3] = Math.min(n.p[3], cap);
            n.p[4] = Math.min(n.p[4], Magic.SIZE_CAP);
        }
        int stat = SpellDomains.weaveStat(p);
        String bad = g.checkDomain(stat);
        if (bad != null) {
            p.sendMessage(new TextComponentString("§c" + bad));
            return;
        }
        Stats.data(p).setTag(key, g.toNBT());
        p.sendStatusMessage(new TextComponentString("§dDomain saved: §f" + g.name + " §7(" + g.domainPoints() + "/" + SpellGraph.domainBudget(stat) + " law points)"), true);
        SpellDomains.sendDomain(p);
        Power.sync(p, true);
    }

    /** Everything the Domain screen and the weave editor need (MsgWeave mode 1). */
    public static void sendDomain(EntityPlayerMP p) {
        NBTTagCompound t = new NBTTagCompound();
        for (int s = 0; s < 3; ++s) {
            SpellGraph g = SpellDomains.woven(p, s);
            if (g != null) {
                t.setTag("w" + s, g.toNBT());
            }
        }
        int stat = SpellDomains.weaveStat(p);
        t.setBoolean("unlocked", SpellDomains.unlocked(p));
        t.setInteger("slots", SpellDomains.wovenSlots(p));
        t.setInteger("stat", stat);
        t.setInteger("budget", SpellGraph.domainBudget(stat));
        t.setInteger("maxNodes", SpellGraph.maxNodes(stat));
        t.setInteger("law", SpellDomains.law(p));
        t.setInteger("cap", SpellDomains.powerCap(p));
        t.setInteger("eventMana", SpellDomains.cfg().domainWeaveEventMana);
        t.setFloat("cm", Power.manaEffMult(p));
        SkillNet.NET.sendTo(new SkillNet.MsgWeave(1, 0, t), p);
    }

    public static long cooldownLeft(EntityPlayer p) {
        return Math.max(0L, Stats.data(p).getLong("ua_dom_cd") - p.world.getTotalWorldTime());
    }

    static void setCooldown(EntityPlayer p, long ticks) {
        Stats.data(p).setLong("ua_dom_cd", p.world.getTotalWorldTime() + ticks);
    }

    private static float weight() {
        return Math.max(0.0f, (float)SpellDomains.cfg().domainFocusWeight);
    }

    static float pool(EntityPlayer p) {
        return Power.mana(p) + SpellDomains.weight() * Power.focus(p);
    }

    static float poolMax(EntityPlayer p) {
        return (float)Power.maxMana(p) + SpellDomains.weight() * (float)Power.maxFocus(p);
    }

    static int mainStat(EntityPlayer p, int src) {
        int[] s = Stats.stats(p);
        return Math.max(0, src == 0 ? s[1] : (src == 1 ? s[3] : (src == 3 ? s[7] : s[2])));
    }

    static void refuse(EntityPlayerMP p, String why) {
        lastRefusal = why;
        p.sendStatusMessage(new TextComponentString("§c" + why), true);
    }

    /** Op 34: a = 0 expands (1 s channel), 1 cycles the law, 2 asks for the Domain screen data, 10 + law picks one. */
    public static void act(EntityPlayerMP p, int a) {
        if (a == 1) {
            SpellDomains.cycleLaw(p);
            return;
        }
        if (a == 2) {
            SpellDomains.sendDomain(p);
            return;
        }
        if (a >= 10 && a < 10 + WOVEN + 3) {
            SpellDomains.select(p, a - 10);
            SpellDomains.sendDomain(p);
            return;
        }
        if (a != 0) {
            return;
        }
        String why = SpellDomains.check(p);
        if (why != null) {
            SpellDomains.refuse(p, why);
            return;
        }
        long now = p.world.getTotalWorldTime();
        p.getEntityData().setLong("ua_dom_ch", now + 20L);
        p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 20, 3, false, false));
        int fx = SpellDomains.fxOf(SpellDomains.source(p), SpellDomains.maxedElement(p));
        Fx.send(p.world, 12, fx, p.posX, p.posY + 0.08, p.posZ, 0.0, 0.0, 0.0, 3.0, 0.0, 20, -1);
        Fx.send(p.world, 8, fx, p.posX, p.posY + 1.0, p.posZ, 0.0, 0.0, 0.0, 3.0, 0.0, 20, -1);
        Fx.sound(p, "minecraft:block.portal.trigger", 0.6f, 1.6f);
        p.sendStatusMessage(new TextComponentString("§d✦ Expanding domain..."), true);
        SkillServer.schedule(20, () -> {
            if (!p.isEntityAlive() || p.getEntityData().getLong("ua_dom_ch") != now + 20L) {
                return;
            }
            p.getEntityData().removeTag("ua_dom_ch");
            String late = SpellDomains.check(p);
            if (late != null) {
                SpellDomains.refuse(p, late);
                return;
            }
            SpellDomains.expandNow(p);
        });
    }

    /** Null when the player may expand now, else the reason. */
    static String check(EntityPlayer p) {
        if (SpellDomains.source(p) < 0) {
            return "Master a weapon (Lv 10), an element (Mastery 10), a martial style, or a beast form (Mastery V, while in that form) to unlock Domain Expansion.";
        }
        if (SpellDomains.ownedBy(p.getUniqueID()) != null) {
            return "Your domain is already open.";
        }
        long cd = SpellDomains.cooldownLeft(p);
        if (cd > 0L) {
            return "Domain Expansion recharging: " + (cd + 19L) / 20L + "s";
        }
        if (SpellDomains.pool(p) < SpellDomains.poolMax(p) * (float)SpellDomains.cfg().domainMinPoolPct / 100.0f) {
            return "Not enough Mana + Stamina to expand (need " + SpellDomains.cfg().domainMinPoolPct + "%).";
        }
        int l = SpellDomains.law(p);
        if (l >= WOVEN) {
            String bad = SpellDomains.woven(p, l - WOVEN).checkDomain(SpellDomains.weaveStat(p));
            if (bad != null) {
                return "Your woven domain no longer fits: " + bad;
            }
        }
        return null;
    }

    /** Pours all mana and stamina into a domain at the player's feet. */
    public static Exp expandNow(EntityPlayerMP p) {
        int src = SpellDomains.source(p);
        if (src < 0) {
            return null;
        }
        Balance.Config c = SpellDomains.cfg();
        int law = SpellDomains.law(p);
        SpellGraph g = law >= WOVEN ? SpellDomains.woven(p, law - WOVEN) : null;
        float strength = SpellDomains.pool(p) * (1.0f + (float)SpellDomains.mainStat(p, src) / 100.0f);
        float poured = Power.mana(p);
        double radius = c.domainRadius;
        int ticks = c.domainSeconds * 20;
        long cd = (long)c.domainCooldown * 20L;
        int weight = 0;
        if (g != null) {
            SpellGraph.Node sh = g.shell();
            radius = sh.p[1];
            ticks = sh.p[2] * 20;
            weight = g.domainPoints();
            strength *= Math.max(0.1f, 1.0f - (float)weight / (float)Math.max(1, c.domainWeaveWeight));
            cd += (long)weight * (long)c.domainWeaveCdTenths * 2L;
        }
        Power.setMana(p, 0.0f);
        Power.setFocus(p, 0.0f);
        Power.markStaminaSpent(p);
        SpellDomains.setCooldown(p, cd);
        int el = src == 0 ? SpellDomains.maxedElement(p) : -1;
        int arch = src == 1 ? WeaponLevel.arch(p.getHeldItemMainhand()) : (src == 2 ? Martial.style(p) : (src == 3 ? Forms.form(p) : -1));
        Exp d = SpellDomains.open(p.world, p.getUniqueID(), -1, src, law, el, arch, new Vec3d(p.posX, p.posY, p.posZ),
                radius, ticks, strength, g != null ? DomainRules.of(g) : null, g);
        if (g != null) {
            d.weight = weight;
            d.reserve = poured * (float)c.domainWeaveReservePct / 100.0f;
            SpellDomains.title(p.world, d);
            SpellDomains.runEvent(p.world, d, SpellGraph.D_EXPAND, true, d.at, p);
            p.sendStatusMessage(new TextComponentString("§d§l✦ DOMAIN EXPANSION: §f" + d.name() + " §7(woven, " + weight + " law points, strength " + Math.round(d.strength) + ")"), true);
        } else {
            p.sendStatusMessage(new TextComponentString("§d§l✦ DOMAIN EXPANSION: §f" + d.name() + " §7(" + LAW[d.law] + ", strength " + Math.round(d.strength) + ")"), true);
        }
        Power.sync(p, true);
        return d;
    }

    /** Creates a domain (players: owner set, bossId -1; bosses: owner null). */
    static Exp open(World w, UUID owner, int bossId, int src, int law, int el, int arch, Vec3d at, double radius, int ticks, float strength) {
        return SpellDomains.open(w, owner, bossId, src, law, el, arch, at, radius, ticks, strength, null, null);
    }

    /** Same, with the rules of a Domain Weave (null rules: the law's preset). */
    static Exp open(World w, UUID owner, int bossId, int src, int law, int el, int arch, Vec3d at, double radius, int ticks, float strength, DomainRules rules, SpellGraph g) {
        if (owner != null) {
            LIVE.removeIf(x -> owner.equals(x.owner));
        } else {
            LIVE.removeIf(x -> x.bossId == bossId);
        }
        long now = w.getTotalWorldTime();
        Exp d = new Exp();
        d.id = nextId++;
        d.owner = owner;
        d.bossId = bossId;
        d.src = src;
        d.law = g != null && law >= WOVEN ? law : Math.max(0, Math.min(LAW.length - 1, law));
        d.g = g;
        d.rules = rules != null ? rules : DomainRules.ofLaw(bossId >= 0 ? -1 : d.law);
        if (g != null) {
            d.title = g.name;
        }
        d.el = el;
        d.arch = arch;
        d.dim = w.provider.getDimension();
        d.at = at;
        d.radius = radius;
        d.until = now + (long)ticks;
        d.strength = strength;
        d.started = now;
        LIVE.add(d);
        int fx = d.fx();
        // the opening: the sphere swells out of the caster over 16 ticks, a ground ring rushes outwards with it
        Fx.sendFar(w, 34, fx, at.x, at.y, at.z, d.rules.shape, 0.0, 0.0, radius, 16.0, 44, -1, 96.0);
        Fx.sendFar(w, 12, fx, at.x, at.y + 0.08, at.z, d.rules.pattern, 77.0, 0.0, radius, 0.0, 42, -1, 96.0);
        Fx.sendFar(w, 2, fx, at.x, at.y + 0.12, at.z, 0.0, 0.0, 0.0, radius, 0.0, 16, -1, 96.0);
        Fx.sendFar(w, 25, fx, at.x, at.y, at.z, 0.0, 0.0, 0.0, Math.min(6.0, radius * 0.4), 0.0, 20, -1, 96.0);
        Fx.sendFar(w, Fx.CINE, fx, at.x, at.y, at.z, d.rules.shape, 0.0, 0.0, radius, 0.0, 30, -1, 96.0);
        Fx.shake(w, at.x, at.y, at.z, radius + 8.0, 0.7f, 14);
        Fx.sound(w, at.x, at.y, at.z, "minecraft:entity.wither.spawn", 0.9f, bossId >= 0 ? 0.6f : 1.25f);
        for (EntityPlayer pl : SpellDomains.players(w, SpellDomains.box(d, 0.0))) {
            if (!d.contains(pl)) continue;
            Fx.send(w, 50, fx, pl.posX, pl.posY, pl.posZ, 0.0, 0.0, 0.0, 0.55, 0.0, 10, -1);
            Fx.send(w, 51, fx, pl.posX, pl.posY, pl.posZ, 0.0, 0.0, 0.0, 0.6, 0.0, 40, -1);
        }
        for (EntityLivingBase t : SpellDomains.targets(w, d)) {
            t.getEntityData().setLong("ua_dom_in", d.id);
        }
        if (d.rules.terrain >= 0) {
            DomainTerrain.raise(w, d);
        }
        return d;
    }

    /** "Domain Expansion: <name>" on the screen of every player within 48 blocks. */
    static void title(World w, Exp d) {
        net.minecraft.util.text.ITextComponent big = new TextComponentString("§5§lDomain Expansion");
        net.minecraft.util.text.ITextComponent sub = new TextComponentString("§d" + d.name());
        for (EntityPlayer pl : SpellDomains.players(w, SpellDomains.box(d, 48.0))) {
            if (!(pl instanceof EntityPlayerMP) || ((EntityPlayerMP)pl).connection == null) continue;
            EntityPlayerMP mp = (EntityPlayerMP)pl;
            try {
                mp.connection.sendPacket(new net.minecraft.network.play.server.SPacketTitle(4, 40, 12));
                mp.connection.sendPacket(new net.minecraft.network.play.server.SPacketTitle(net.minecraft.network.play.server.SPacketTitle.Type.SUBTITLE, sub));
                mp.connection.sendPacket(new net.minecraft.network.play.server.SPacketTitle(net.minecraft.network.play.server.SPacketTitle.Type.TITLE, big));
            }
            catch (RuntimeException ex) {
                // a test player without a real connection
            }
        }
    }

    // ------------------------------------------------------------------ Domain Weave events

    /** Runs every event node of this type in a woven domain; outs are the event's outputs from port 1 on. */
    static void runEvent(World w, Exp d, int type, boolean free, Object... outs) {
        if (d.g == null) {
            return;
        }
        EntityPlayerMP owner = SpellDomains.ownerOf(w, d);
        if (owner == null) {
            return;
        }
        for (int i = 0; i < d.g.nodes.size(); ++i) {
            if (d.g.nodes.get(i).type != type) continue;
            if (!free && !SpellDomains.pay(owner, d, d.g.eventCost(i))) {
                ++d.skipped;
                continue;
            }
            ++d.ran;
            try {
                SpellVM.runDomain(owner, d, i, outs);
            }
            catch (RuntimeException ex) {
                LOG.warn("Domain event failed", ex);
            }
        }
    }

    /** The upkeep: part of an event's mana, from the domain's reserve first, then the owner's mana. */
    static boolean pay(EntityPlayerMP p, Exp d, int raw) {
        float cost = (float)raw * (float)SpellDomains.cfg().domainWeaveEventMana / 100.0f * Power.manaEffMult(p);
        if (cost <= 0.0f || p.capabilities.isCreativeMode) {
            return true;
        }
        float fromReserve = Math.min(d.reserve, cost);
        float rest = cost - fromReserve;
        if (rest > 0.0f && Power.mana(p) < rest) {
            return false;
        }
        d.reserve -= fromReserve;
        if (rest > 0.0f) {
            Power.setMana(p, Power.mana(p) - rest);
        }
        return true;
    }

    static int fxOf(int src, int el) {
        if (src == 1) {
            return 0;
        }
        if (src == 2) {
            return 9;
        }
        if (src == 3) {
            return 13;
        }
        return el >= 0 && el < Magic.ELEMENT_FX.length ? Magic.ELEMENT_FX[el] : 8;
    }

    private static void draw(World w, Exp d, int dur) {
        int fx = d.fx();
        Fx.sendFar(w, 34, fx, d.at.x, d.at.y, d.at.z, d.rules.shape, 0.0, 0.0, d.radius, 1.0, dur, -1, 96.0);
        Fx.sendFar(w, 12, fx, d.at.x, d.at.y + 0.08, d.at.z, d.rules.pattern, 77.0, 0.0, d.radius, 0.0, dur, -1, 96.0);
    }

    // ------------------------------------------------------------------ queries

    static boolean liveId(long id) {
        for (Exp d : LIVE) {
            if (d.id == id) {
                return true;
            }
        }
        return false;
    }

    public static Exp ownedBy(UUID id) {
        for (Exp d : LIVE) {
            if (id.equals(d.owner)) {
                return d;
            }
        }
        return null;
    }

    public static Exp ofBoss(Entity boss) {
        for (Exp d : LIVE) {
            if (d.bossId == boss.getEntityId() && d.dim == boss.world.provider.getDimension()) {
                return d;
            }
        }
        return null;
    }

    /** The first live domain containing the entity (player domains first), or null. */
    public static Exp at(Entity e) {
        Exp boss = null;
        for (Exp d : LIVE) {
            if (!d.contains(e)) continue;
            if (d.bossId < 0) {
                return d;
            }
            boss = d;
        }
        return boss;
    }

    private static Exp playerDomainAt(Entity e, java.util.function.Predicate<DomainRules> rule) {
        for (Exp d : LIVE) {
            if (d.bossId < 0 && rule.test(d.rules) && d.contains(e)) {
                return d;
            }
        }
        return null;
    }

    public static Exp bossDomainAt(Entity e) {
        for (Exp d : LIVE) {
            if (d.bossId >= 0 && d.contains(e)) {
                return d;
            }
        }
        return null;
    }

    /** Element of a spell-source player domain the player stands in (keeps the -40% mana / +1 ring), or -1. */
    public static int spellDomainEl(EntityPlayer p) {
        for (Exp d : LIVE) {
            if (d.bossId < 0 && d.src == 0 && d.el >= 0 && d.contains(p)) {
                return d.el;
            }
        }
        return -1;
    }

    static AxisAlignedBB box(Exp d, double pad) {
        double r = d.radius + pad;
        double up = d.rules != null && d.rules.shape == 2 ? 2.0 * d.radius + pad : r;
        return new AxisAlignedBB(d.at.x - r, d.at.y - r, d.at.z - r, d.at.x + r, d.at.y + up, d.at.z + r);
    }

    static List<EntityLivingBase> targets(World w, Exp d) {
        List<EntityLivingBase> out = new ArrayList<EntityLivingBase>();
        for (EntityLivingBase t : w.getEntitiesWithinAABB(EntityLivingBase.class, SpellDomains.box(d, 0.0))) {
            if (!SkillShapes.isTarget(t) || !d.contains(t) || t.getEntityId() == d.bossId) continue;
            out.add(t);
        }
        return out;
    }

    static List<EntityPlayer> players(World w, AxisAlignedBB bb) {
        List<EntityPlayer> out = w.getEntitiesWithinAABB(EntityPlayer.class, bb);
        for (EntityPlayerMP x : EXTRA) {
            if (x.world == w && x.isEntityAlive() && bb.contains(new Vec3d(x.posX, x.posY, x.posZ)) && !out.contains(x)) {
                out.add(x);
            }
        }
        return out;
    }

    static EntityPlayerMP ownerOf(World w, Exp d) {
        if (d.owner == null) {
            return null;
        }
        EntityPlayer p = w.getPlayerEntityByUUID(d.owner);
        if (p == null) {
            for (EntityPlayerMP x : EXTRA) {
                if (x.getUniqueID().equals(d.owner)) {
                    p = x;
                }
            }
        }
        return p instanceof EntityPlayerMP && p.isEntityAlive() ? (EntityPlayerMP)p : null;
    }

    private static EntityLSBoss bossOf(World w, Exp d) {
        Entity e = d.bossId >= 0 ? w.getEntityByID(d.bossId) : null;
        return e instanceof EntityLSBoss && e.isEntityAlive() ? (EntityLSBoss)e : null;
    }

    static DamageSource src(Entity by) {
        return new EntityDamageSourceIndirect("indirectMagic", null, by).setDamageBypassesArmor().setMagicDamage();
    }

    static void hurt(EntityLivingBase t, Entity by, float dmg) {
        boolean was = busy;
        busy = true;
        try {
            t.hurtResistantTime = 0;
            t.attackEntityFrom(SpellDomains.src(by), dmg);
        }
        finally {
            busy = was;
        }
    }

    // ------------------------------------------------------------------ boss domains

    /** Called from EntityLSBoss.updateAITasks while not stunned. */
    static void bossTick(EntityLSBoss b) {
        Balance.Config c = SpellDomains.cfg();
        if (!c.bossDomain || b.world.isRemote || b.getMaxHealth() <= 50.0f || b.getHealth() > b.getMaxHealth() * (float)c.bossDomainHpPct / 100.0f) {
            return;
        }
        long now = b.world.getTotalWorldTime();
        NBTTagCompound d = b.getEntityData();
        if (now < d.getLong("ua_dom_bcd") || SpellDomains.ofBoss(b) != null || SpellDomains.players(b.world, b.getEntityBoundingBox().grow(16.0)).isEmpty()) {
            return;
        }
        d.setLong("ua_dom_bcd", now + (long)c.bossDomainCooldown * 20L + 60L);
        int el = SpellDomains.bossElement(b);
        b.announce("☠ " + b.getName() + " begins to EXPAND ITS DOMAIN! Expand yours to clash, or survive it!", net.minecraft.util.text.TextFormatting.DARK_RED);
        b.telegraph(60, Magic.ELEMENT_FX[el], b.posX, b.posY, b.posZ, c.domainRadius, () -> SpellDomains.expandBoss(b));
    }

    public static Exp expandBoss(EntityLSBoss b) {
        Balance.Config c = SpellDomains.cfg();
        int el = SpellDomains.bossElement(b);
        Exp d = SpellDomains.open(b.world, null, b.getEntityId(), -1, -1, el, -1, new Vec3d(b.posX, b.posY, b.posZ), c.domainRadius, c.domainSeconds * 20, 400.0f + b.getHealth());
        d.law = 0;
        b.getEntityData().setLong("ua_dom_bcd", Math.max(b.getEntityData().getLong("ua_dom_bcd"), b.world.getTotalWorldTime() + (long)c.bossDomainCooldown * 20L));
        for (EntityPlayer p : SpellDomains.players(b.world, SpellDomains.box(d, 0.0))) {
            if (!d.contains(p)) continue;
            p.getEntityData().setLong("ua_dom_in", d.id);
        }
        return d;
    }

    static int bossElement(EntityLSBoss b) {
        if (b instanceof EntityGaleSovereign) {
            return 3;
        }
        if (b instanceof EntityFallenSeraph) {
            return 6;
        }
        if (b instanceof EntityFrostLich) {
            return 1;
        }
        if (b instanceof EntityThunderWarden) {
            return 2;
        }
        if (b instanceof EntityInfernalBrute) {
            return 0;
        }
        if (b instanceof EntityPlagueMother) {
            return 7;
        }
        if (b instanceof EntityBoneColossus) {
            return 4;
        }
        return 5;
    }

    // ------------------------------------------------------------------ ticking

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        World w = e.world;
        if (e.phase != TickEvent.Phase.END || w.isRemote || LIVE.isEmpty()) {
            return;
        }
        int dim = w.provider.getDimension();
        long now = w.getTotalWorldTime();
        for (Exp d : new ArrayList<Exp>(LIVE)) {
            if (d.dim != dim || !LIVE.contains(d)) continue;
            EntityPlayerMP owner = SpellDomains.ownerOf(w, d);
            EntityLSBoss boss = SpellDomains.bossOf(w, d);
            if (now > d.until || d.owner != null && owner == null || d.bossId >= 0 && boss == null) {
                SpellDomains.end(w, d, false);
                continue;
            }
            try {
                SpellDomains.tick(w, d, owner, boss, now);
            }
            catch (RuntimeException ex) {
                LOG.warn("Domain tick failed", ex);
                SpellDomains.end(w, d, false);
            }
        }
        SpellDomains.clashes(w, now);
    }

    static void tick(World w, Exp d, EntityPlayerMP owner, EntityLSBoss boss, long now) {
        long age = now - d.started;
        if (age % 40L == 0L && age > 0L) {
            SpellDomains.draw(w, d, 42);
        }
        if (now % 20L == 0L) {
            Fx.sendFar(w, 2, d.fx(), d.at.x, d.at.y + 0.12, d.at.z, 0.0, 0.0, 0.0, d.radius, 0.0, 20, -1, 96.0);
        }
        List<EntityLivingBase> in = SpellDomains.targets(w, d);
        DomainRules R = d.rules;
        if (R.barrier == 0 || d.bossId >= 0) {
            SpellDomains.barrier(w, d, now);
        } else if (R.barrier == 2) {
            // repel: enemies are thrown back out of the domain
            for (EntityLivingBase t : in) {
                Vec3d out = new Vec3d(t.posX - d.at.x, 0.0, t.posZ - d.at.z);
                out = out.lengthSquared() < 1.0E-4 ? new Vec3d(1.0, 0.0, 0.0) : out.normalize();
                t.motionX = out.x * 0.7;
                t.motionZ = out.z * 0.7;
                t.motionY = Math.max(t.motionY, 0.2);
                t.velocityChanged = true;
                if (now % 10L == 0L) {
                    Fx.send(w, 24, d.fx(), t.posX, t.posY + t.height * 0.5, t.posZ, 0.0, 0.0, 0.0, 0.8, 0.0, 6, -1);
                }
            }
        }
        if (d.bossId >= 0) {
            SpellDomains.tickBoss(w, d, boss, now);
            return;
        }
        if (R.steer > 0.0) {
            SpellDomains.sureHit(w, d, owner, in);
        }
        if (R.orbitOwn || R.catchShots || R.reflect) {
            SpellDomains.orbit(w, d, owner, in);
        }
        if (R.seal) {
            SpellDomains.seal(w, d);
        }
        if (R.gravity > 0) {
            for (EntityLivingBase t : in) {
                boolean big = t instanceof EntityLSBoss;
                double want = d.at.y + (big ? 1.2 : R.liftHeight);
                double dy = Math.max(-0.2, Math.min(0.35, (want - t.posY) * 0.3));
                t.move(MoverType.SELF, 0.0, dy, 0.0);
                t.motionY = 0.0;
                t.motionX *= 0.6;
                t.motionZ *= 0.6;
                t.fallDistance = 0.0f;
                t.velocityChanged = true;
                t.getEntityData().setLong("ua_dom_float", d.id);
            }
        } else if (R.gravity < 0) {
            for (EntityLivingBase t : in) {
                if (!t.onGround) {
                    t.motionY = Math.min(t.motionY, -0.4 * (double)(-R.gravity));
                    t.velocityChanged = true;
                }
                if (now % 10L == 0L) {
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 14, -R.gravity - 1, false, false));
                }
            }
        }
        if (now % 10L == 0L) {
            if (R.slowPct > 0) {
                int amp = Math.max(0, Math.round((float)R.slowPct / 15.0f) - 1);
                for (EntityLivingBase t : in) {
                    t.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 14, amp, false, false));
                    t.addPotionEffect(new PotionEffect(MobEffects.MINING_FATIGUE, 14, amp, false, false));
                }
            }
            if (R.hastePct > 0) {
                int amp = Math.max(0, Math.round((float)R.hastePct / 20.0f) - 1);
                for (EntityPlayer pl : SpellDomains.players(w, SpellDomains.box(d, 0.0))) {
                    if (!d.contains(pl)) continue;
                    pl.addPotionEffect(new PotionEffect(MobEffects.SPEED, 14, amp, false, false));
                    pl.addPotionEffect(new PotionEffect(MobEffects.HASTE, 14, amp, false, false));
                }
            }
        }
        if (now % 20L == 0L && (R.heal > 0.0f || R.mana > 0.0f || R.stamina > 0.0f)) {
            for (EntityPlayer pl : SpellDomains.players(w, SpellDomains.box(d, 0.0))) {
                if (!d.contains(pl)) continue;
                if (R.heal > 0.0f && pl.getHealth() < pl.getMaxHealth()) {
                    pl.heal(R.heal);
                    Fx.on(pl, 18, d.fx(), 0.8, 0.0, 8);
                }
                if (R.mana > 0.0f) {
                    Power.setMana(pl, Math.min((float)Power.maxMana(pl), Power.mana(pl) + R.mana));
                }
                if (R.stamina > 0.0f) {
                    Power.addFocus(pl, R.stamina);
                }
            }
        }
        if (owner != null && R.tickEl >= 0 && now % 40L == 20L) {
            for (EntityLivingBase t : in) {
                SkillStatus.applyElement(owner, t, R.tickEl, R.tickPow);
                Fx.send(w, 10, Magic.ELEMENT_FX[R.tickEl], t.posX, t.posY + t.height * 0.5, t.posZ, 0.0, 0.0, 0.0, 0.6, 0.0, 6, -1);
            }
        }
        if (R.sound > 0 && (now - d.started) % 40L == 1L) {
            String[] snd = {"", "minecraft:block.portal.ambient", "minecraft:ambient.cave", "minecraft:entity.elder_guardian.ambient", "minecraft:block.beacon.ambient", "minecraft:block.note.bell"};
            Fx.sound(w, d.at.x, d.at.y, d.at.z, snd[Math.min(snd.length - 1, R.sound)], 0.7f, R.sound == 5 ? 0.6f : 0.9f);
        }
        // source bonuses
        if (owner != null && d.contains(owner)) {
            if (d.src == 1 && now % 20L == 0L) {
                SkillServer.reduceCooldown(owner, -1, 20);
            }
            if (d.src == 0 && d.el >= 0 && now % 40L == 0L) {
                for (EntityLivingBase t : in) {
                    SkillStatus.applyElement(owner, t, d.el, 6.0f);
                }
            }
        }
        if (owner != null) {
            SpellDomains.reach(owner, R.reach > 0.0 && d.contains(owner), R.reach);
        }
        // Domain Weave events
        if (d.g != null && owner != null) {
            int fired = 0;
            for (EntityLivingBase t : in) {
                if (!d.seen.add(t.getEntityId()) || ++fired > 6) continue;
                SpellDomains.runEvent(w, d, SpellGraph.D_ENTER, false, t, SpellVM.center(t));
            }
            long life = now - d.started;
            for (SpellGraph.Node n : d.g.nodes) {
                if (n.type != SpellGraph.D_PULSE) continue;
                long every = Math.max(20L, (long)n.p[0] * 20L);
                if (life > 0L && life % every == 0L) {
                    d.pulse = (int)(life / every);
                    SpellDomains.runEvent(w, d, SpellGraph.D_PULSE, false, (double)d.pulse);
                }
                break;
            }
        }
    }

    /** The barrier: whatever was inside stays inside. */
    private static void barrier(World w, Exp d, long now) {
        List<EntityLivingBase> near = w.getEntitiesWithinAABB(EntityLivingBase.class, SpellDomains.box(d, 3.0));
        for (EntityPlayer x : SpellDomains.players(w, SpellDomains.box(d, 3.0))) {
            if (!near.contains(x)) {
                near.add(x);
            }
        }
        if (d.bossId >= 0) {
            // trapped players who got far out in one go (pearl, chorus, a dash, flying straight up)
            for (EntityPlayer x : w.playerEntities) {
                if (x.getEntityData().getLong("ua_dom_in") == d.id && !near.contains(x)) {
                    near.add(x);
                }
            }
        }
        for (EntityLivingBase t : near) {
            boolean player = t instanceof EntityPlayer;
            if (player ? d.bossId < 0 : !SkillShapes.isTarget(t) || t.getEntityId() == d.bossId) continue;
            if (player && (((EntityPlayer)t).isCreative() || ((EntityPlayer)t).isSpectator())) continue;
            NBTTagCompound td = t.getEntityData();
            if (d.rules.shape != 0) {
                SpellDomains.holdShaped(w, d, t, player, now);
                continue;
            }
            double dx = t.posX - d.at.x;
            double dz = t.posZ - d.at.z;
            double hd = Math.sqrt(dx * dx + dz * dz);
            if (hd < d.radius - 0.6 && Math.abs(t.posY - d.at.y) < d.radius) {
                td.setLong("ua_dom_in", d.id);
                continue;
            }
            if (td.getLong("ua_dom_in") != d.id) continue;
            double dy = t.posY - d.at.y;
            if (player) {
                EntityPlayerMP pl = (EntityPlayerMP)t;
                double ux = hd < 0.01 ? 0.0 : dx / hd;
                double uz = hd < 0.01 ? 0.0 : dz / hd;
                if (hd > d.radius + 3.0 || Math.abs(dy) > d.radius + 3.0) {
                    double keep = Math.min(hd, d.radius - 2.0);
                    double y = d.at.y + Math.max(-(d.radius - 2.0), Math.min(d.radius - 2.0, dy));
                    pl.connection.setPlayerLocation(d.at.x + ux * keep, y, d.at.z + uz * keep, pl.rotationYaw, pl.rotationPitch);
                } else {
                    double vx = hd >= d.radius - 0.6 ? -ux * 0.7 : 0.0;
                    double vz = hd >= d.radius - 0.6 ? -uz * 0.7 : 0.0;
                    double vy = dy >= d.radius - 1.0 ? -0.6 : (dy <= -(d.radius - 1.0) ? 0.6 : 0.1);
                    SkillShapes.launch(pl, vx, vy, vz);
                }
                if (now % 10L == 0L) {
                    ((EntityPlayer)t).sendStatusMessage(new TextComponentString("§c☠ The domain will not let you leave!"), true);
                }
            } else {
                if (hd < 0.01 || hd > d.radius + 3.0) continue;
                double back = hd - (d.radius - 0.9);
                t.move(MoverType.SELF, -dx / hd * back, 0.0, -dz / hd * back);
                t.motionX = -dx / hd * 0.2;
                t.motionZ = -dz / hd * 0.2;
                t.velocityChanged = true;
            }
            if (now % 10L == 0L) {
                Fx.send(w, 24, d.fx(), t.posX, t.posY + t.height * 0.5, t.posZ, 0.0, 0.0, 0.0, 0.8, 0.0, 6, -1);
            }
        }
    }

    /** The barrier of a woven shell that is not a sphere: pulled back toward the nearest point inside. */
    private static void holdShaped(World w, Exp d, EntityLivingBase t, boolean player, long now) {
        NBTTagCompound td = t.getEntityData();
        if (d.inside(t.posX, t.posY, t.posZ, 0.6)) {
            td.setLong("ua_dom_in", d.id);
            return;
        }
        if (td.getLong("ua_dom_in") != d.id) {
            return;
        }
        Vec3d home = d.home(t.posX, t.posY, t.posZ);
        Vec3d delta = home.subtract(t.posX, t.posY, t.posZ);
        double dist = delta.lengthVector();
        if (dist > 3.0) {
            if (player) {
                EntityPlayerMP pl = (EntityPlayerMP)t;
                pl.connection.setPlayerLocation(home.x, home.y, home.z, pl.rotationYaw, pl.rotationPitch);
            }
            return;
        }
        Vec3d u = dist < 0.01 ? Vec3d.ZERO : delta.scale(1.0 / dist);
        if (player) {
            SkillShapes.launch((EntityPlayerMP)t, u.x * 0.7, Math.max(0.1, u.y * 0.7), u.z * 0.7);
        } else {
            t.move(MoverType.SELF, delta.x, 0.0, delta.z);
            t.motionX = u.x * 0.2;
            t.motionZ = u.z * 0.2;
            t.velocityChanged = true;
        }
        if (now % 10L == 0L) {
            Fx.send(w, 24, d.fx(), t.posX, t.posY + t.height * 0.5, t.posZ, 0.0, 0.0, 0.0, 0.8, 0.0, 6, -1);
        }
    }

    /** Seal: enemy projectiles fade the moment an enemy inside looses them. */
    private static void seal(World w, Exp d) {
        for (Entity e : w.getEntitiesWithinAABB(Entity.class, SpellDomains.box(d, 2.0))) {
            if (e.ticksExisted > 2 || e.isDead || e instanceof EntitySkillBolt) continue;
            Entity shooter = e instanceof EntityArrow ? ((EntityArrow)e).shootingEntity : (e instanceof EntityThrowable ? ((EntityThrowable)e).getThrower() : (e instanceof EntityFireball ? ((EntityFireball)e).shootingEntity : null));
            if (!(shooter instanceof EntityLivingBase) || shooter instanceof EntityPlayer || !d.contains(shooter)) continue;
            Fx.send(w, Fx.v(10, 4), d.fx(), e.posX, e.posY, e.posZ, 0.0, 0.0, 0.0, 0.5, 0.0, 6, -1);
            e.setDead();
            ++d.caught;
        }
    }

    private static void tickBoss(World w, Exp d, EntityLSBoss boss, long now) {
        if ((now - d.started) % 40L != 39L) {
            return;
        }
        float pct = (float)SpellDomains.cfg().bossDomainTickPct / 100.0f;
        for (EntityPlayer p : SpellDomains.players(w, SpellDomains.box(d, 0.0))) {
            if (!d.contains(p) || p.isCreative() || p.isSpectator()) continue;
            Fx.send(w, 15, d.fx(), p.posX, p.posY + 6.0, p.posZ, p.posX, p.posY, p.posZ, 0.6, 0.0, 6, -1);
            d.struck++;
            SpellDomains.hurt(p, boss, Math.max(1.0f, p.getMaxHealth() * pct));
        }
    }

    private static EntityLivingBase nearest(List<EntityLivingBase> in, double x, double y, double z) {
        EntityLivingBase best = null;
        double bd = Double.MAX_VALUE;
        for (EntityLivingBase t : in) {
            double dd = t.getDistanceSq(x, y, z);
            if (dd >= bd) continue;
            bd = dd;
            best = t;
        }
        return best;
    }

    private static void sureHit(World w, Exp d, EntityPlayerMP owner, List<EntityLivingBase> in) {
        if (owner == null || in.isEmpty()) {
            return;
        }
        for (Entity e : w.getEntitiesWithinAABB(Entity.class, SpellDomains.box(d, 0.0))) {
            if (!d.contains(e)) continue;
            if (e instanceof EntitySkillBolt) {
                EntitySkillBolt b = (EntitySkillBolt)e;
                if (b.ctx == null || b.ctx.p != owner) continue;
                if (b.target == null || !b.target.isEntityAlive()) {
                    b.target = SpellDomains.nearest(in, b.posX, b.posY, b.posZ);
                }
                b.homing = Math.max(b.homing, d.rules.steer);
                if (d.rules.ghost) {
                    b.ghost = true;
                }
                continue;
            }
            Entity shooter = e instanceof EntityArrow ? ((EntityArrow)e).shootingEntity : (e instanceof EntityThrowable ? ((EntityThrowable)e).getThrower() : null);
            if (shooter != owner || e instanceof EntityArrow && e.ticksExisted > 0 && e.motionX * e.motionX + e.motionY * e.motionY + e.motionZ * e.motionZ < 0.01) continue;
            EntityLivingBase t = SpellDomains.nearest(in, e.posX, e.posY, e.posZ);
            if (t == null) continue;
            Vec3d v = new Vec3d(e.motionX, e.motionY, e.motionZ);
            double speed = Math.max(0.6, v.lengthVector());
            Vec3d want = new Vec3d(t.posX - e.posX, t.posY + t.height * 0.5 - e.posY, t.posZ - e.posZ).normalize().scale(speed);
            Vec3d nv = v.add(want.subtract(v).scale(0.6 * Math.min(1.0, d.rules.steer / 0.85)));
            e.motionX = nv.x;
            e.motionY = nv.y;
            e.motionZ = nv.z;
            e.velocityChanged = true;
        }
    }

    private static void orbit(World w, Exp d, EntityPlayerMP owner, List<EntityLivingBase> in) {
        for (Entity e : w.getEntitiesWithinAABB(Entity.class, SpellDomains.box(d, 1.0))) {
            if (!d.contains(e)) continue;
            if (e instanceof EntitySkillBolt) {
                EntitySkillBolt b = (EntitySkillBolt)e;
                if (!d.rules.orbitOwn || owner == null || b.ctx == null || b.ctx.p != owner || b.getTags().contains("ua_dorb")) continue;
                b.addTag("ua_dorb");
                b.maxLife += 60;
                b.pierce += 3;
                b.homing = Math.max(b.homing, 0.3);
                continue;
            }
            Entity shooter = null;
            boolean proj = false;
            if (e instanceof EntityArrow) {
                shooter = ((EntityArrow)e).shootingEntity;
                proj = true;
            } else if (e instanceof EntityThrowable) {
                shooter = ((EntityThrowable)e).getThrower();
                proj = true;
            } else if (e instanceof EntityFireball) {
                shooter = ((EntityFireball)e).shootingEntity;
                proj = true;
            }
            if (!proj || shooter instanceof EntityPlayer || e.isDead) continue;
            if (e instanceof EntityArrow && e.motionX * e.motionX + e.motionY * e.motionY + e.motionZ * e.motionZ < 0.01) continue;
            if (!d.rules.catchShots && !d.rules.reflect) continue;
            if (d.rules.reflect && !(e instanceof EntityThrowable)) {
                if (e.getTags().contains("ua_drefl")) continue;
                e.addTag("ua_drefl");
                e.motionX = -e.motionX * 1.2;
                e.motionY = -e.motionY * 1.2 + 0.05;
                e.motionZ = -e.motionZ * 1.2;
                if (e instanceof EntityArrow) {
                    ((EntityArrow)e).shootingEntity = owner;
                } else if (e instanceof EntityFireball) {
                    EntityFireball fb = (EntityFireball)e;
                    fb.shootingEntity = owner;
                    fb.accelerationX = -fb.accelerationX;
                    fb.accelerationY = -fb.accelerationY;
                    fb.accelerationZ = -fb.accelerationZ;
                }
                e.velocityChanged = true;
                Fx.sound(w, e.posX, e.posY, e.posZ, "minecraft:block.anvil.land", 0.4f, 1.8f);
                d.caught++;
                continue;
            }
            Fx.send(w, 9, d.fx(), e.posX, e.posY, e.posZ, d.at.x, d.at.y + 2.0, d.at.z, 0.4, 0.0, 10, -1);
            Fx.sound(w, e.posX, e.posY, e.posZ, "minecraft:block.note.chime", 0.5f, 1.6f);
            e.setDead();
            d.caught++;
        }
    }

    static void reach(EntityPlayer p, boolean on) {
        SpellDomains.reach(p, on, 2.0);
    }

    static void reach(EntityPlayer p, boolean on, double amount) {
        IAttributeInstance a = p.getEntityAttribute(EntityPlayer.REACH_DISTANCE);
        if (a == null) {
            return;
        }
        AttributeModifier m = a.getModifier(REACH_ID);
        if (m != null && (!on || m.getAmount() != amount)) {
            a.removeModifier(REACH_ID);
            m = null;
        }
        if (on && m == null) {
            a.applyModifier(new AttributeModifier(REACH_ID, "Domain reach", amount, 0).setSaved(false));
        }
    }

    // ------------------------------------------------------------------ clashes

    private static void clashes(World w, long now) {
        int dim = w.provider.getDimension();
        for (Exp b : new ArrayList<Exp>(LIVE)) {
            if (b.bossId < 0 || b.dim != dim || !LIVE.contains(b)) continue;
            if (b.clashWith != null) {
                Exp p = b.clashWith;
                if (!LIVE.contains(p)) {
                    b.clashWith = null;
                    continue;
                }
                Vec3d mid = b.at.add(p.at).scale(0.5);
                if ((now - b.clashStart) % 10L == 0L) {
                    Fx.sendFar(w, 32, b.fx(), mid.x, Math.max(b.at.y, p.at.y), mid.z, 0.0, 0.0, 0.0, 3.0 + 0.1 * (double)(now - b.clashStart), 0.0, 12, -1, 96.0);
                    Fx.sound(w, mid.x, mid.y, mid.z, "minecraft:block.glass.break", 1.2f, 0.5f + 0.02f * (float)(now - b.clashStart));
                    Fx.shake(w, mid.x, mid.y, mid.z, 30.0, 0.35f, 8);
                }
                if (now >= b.clashUntil) {
                    SpellDomains.resolve(w, b, p);
                }
                continue;
            }
            for (Exp p : LIVE) {
                if (p.bossId >= 0 || p.dim != dim || p.clashWith != null) continue;
                double reach = b.radius + p.radius;
                if (b.at.squareDistanceTo(p.at) >= reach * reach) continue;
                b.clashWith = p;
                p.clashWith = b;
                b.clashStart = now;
                b.clashUntil = now + (long)Math.max(1, SpellDomains.cfg().domainClashTicks);
                String msg = "§5§l⚔ DOMAIN CLASH! §f" + p.name() + " §e" + Math.round(p.strength) + " §7vs §c" + b.name() + " §e" + Math.round(b.strength);
                for (EntityPlayer pl : SpellDomains.players(w, SpellDomains.box(b, 32.0))) {
                    pl.sendMessage(new TextComponentString(msg));
                }
                break;
            }
        }
    }

    /** Decides a clash between boss domain b and player domain p. */
    static void resolve(World w, Exp b, Exp p) {
        b.clashWith = null;
        p.clashWith = null;
        float hi = Math.max(b.strength, p.strength);
        boolean tie = hi <= 0.0f || Math.abs(b.strength - p.strength) < hi * 0.05f;
        Exp win = tie ? null : (p.strength > b.strength ? p : b);
        Exp lose = win == p ? b : p;
        String msg;
        if (tie) {
            SpellDomains.breakDomain(w, b);
            SpellDomains.breakDomain(w, p);
            msg = "§5⚔ The domains annihilate each other!";
        } else {
            win.strength = Math.max(1.0f, win.strength - lose.strength);
            win.radius = Math.min(18.0, win.radius + 3.0);
            win.until += 100L;
            SpellDomains.breakDomain(w, lose);
            SpellDomains.draw(w, win, 42);
            msg = win == p ? "§a§l✦ " + p.name() + " SWALLOWS " + b.name() + "!" : "§c§l☠ " + b.name() + " SWALLOWS " + p.name() + "!";
        }
        for (EntityPlayer pl : SpellDomains.players(w, SpellDomains.box(b, 32.0))) {
            pl.sendMessage(new TextComponentString(msg));
        }
    }

    /** A domain shattered by a clash: removed with penalties for its owner. */
    static void breakDomain(World w, Exp d) {
        SpellDomains.end(w, d, true);
        Fx.sendFar(w, Fx.v(5, 2), d.fx(), d.at.x, d.at.y + 1.0, d.at.z, 0.0, 0.0, 0.0, 4.0, 0.0, 12, -1, 96.0);
        Fx.sound(w, d.at.x, d.at.y, d.at.z, "minecraft:entity.wither.break_block", 1.4f, 0.7f);
        EntityPlayerMP owner = SpellDomains.ownerOf(w, d);
        if (owner != null) {
            SpellDomains.setCooldown(owner, (long)SpellDomains.cfg().domainCooldown * 40L);
            owner.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 60, 1));
            owner.sendStatusMessage(new TextComponentString("§c☠ Domain Broken! §7(cooldown doubled)"), true);
            Power.sync(owner, true);
        }
        EntityLSBoss boss = SpellDomains.bossOf(w, d);
        if (boss != null) {
            boss.domainBroken(60);
            boss.getEntityData().setLong("ua_dom_vuln", w.getTotalWorldTime() + 160L);
        }
    }

    /** Removes a domain; gravity drops what floated. */
    static void end(World w, Exp d, boolean broken) {
        if (d.g != null && LIVE.contains(d)) {
            SpellDomains.runEvent(w, d, SpellGraph.D_COLLAPSE, false, d.at, (double)SpellDomains.targets(w, d).size());
        }
        if (LIVE.contains(d)) {
            // the shell comes apart: falling shards, thrown outwards when the domain was broken
            Fx.sendFar(w, Fx.CINE, d.fx(), d.at.x, d.at.y, d.at.z, d.rules.shape, 0.0, 0.0, d.radius, broken ? 2.0 : 1.0, 30, -1, 96.0);
        }
        LIVE.remove(d);
        DomainTerrain.lower(w, d.id);
        if (d.clashWith != null) {
            d.clashWith.clashWith = null;
            d.clashWith = null;
        }
        EntityPlayerMP owner = SpellDomains.ownerOf(w, d);
        if (owner == null && d.owner != null && w.getMinecraftServer() != null) {
            // the owner left the dimension: still take the Sure-Hit reach back
            EntityPlayerMP away = w.getMinecraftServer().getPlayerList().getPlayerByUUID(d.owner);
            if (away != null) {
                SpellDomains.reach(away, false);
            }
        }
        if (owner != null) {
            SpellDomains.reach(owner, false);
            if (!broken) {
                owner.sendStatusMessage(new TextComponentString("§7✦ Your domain fades."), true);
            }
            Power.sync(owner, true);
        }
        if (d.rules.crash && d.bossId < 0) {
            for (EntityLivingBase t : w.getEntitiesWithinAABB(EntityLivingBase.class, SpellDomains.box(d, 4.0))) {
                if (t.getEntityData().getLong("ua_dom_float") != d.id) continue;
                t.getEntityData().removeTag("ua_dom_float");
                t.motionY = -1.4;
                t.velocityChanged = true;
                Fx.send(w, 32, d.fx(), t.posX, t.posY, t.posZ, 0.0, 0.0, 0.0, 1.5, 0.0, 10, -1);
                SpellDomains.hurt(t, owner != null ? owner : t, 4.0f + t.getMaxHealth() * 0.1f);
            }
        }
    }

    // ------------------------------------------------------------------ damage rules

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        EntityLivingBase t = e.getEntityLiving();
        if (LIVE.isEmpty() || t.world.isRemote || e.getAmount() <= 0.0f) {
            return;
        }
        Entity by = e.getSource().getTrueSource();
        float amt = e.getAmount();
        // Shared Pain: players inside take half, the rest is split among enemies inside
        if (t instanceof EntityPlayer && !busy) {
            Exp d = SpellDomains.playerDomainAt(t, r -> r.pain > 0.0f);
            if (d != null) {
                float moved = amt * d.rules.pain;
                amt -= moved;
                List<EntityLivingBase> in = SpellDomains.targets(t.world, d);
                in.removeIf(x -> x == t);
                in.sort((a, b2) -> Double.compare(a.getDistanceSq(t), b2.getDistanceSq(t)));
                if (!in.isEmpty()) {
                    int n = Math.min(6, in.size());
                    float each = Math.min(30.0f, moved / (float)n);
                    EntityPlayerMP owner = SpellDomains.ownerOf(t.world, d);
                    for (int i = 0; i < n; ++i) {
                        EntityLivingBase o = in.get(i);
                        Fx.send(t.world, 4, d.fx(), t.posX, t.posY + 1.0, t.posZ, o.posX, o.posY + o.height * 0.5, o.posZ, 0.3, 0.0, 6, -1);
                        SpellDomains.hurt(o, owner != null ? owner : t, each);
                    }
                }
            }
        }
        if (!busy && by instanceof EntityPlayerMP && !(t instanceof EntityPlayer)) {
            EntityPlayerMP p = (EntityPlayerMP)by;
            Exp own = SpellDomains.ownedBy(p.getUniqueID());
            if (own != null && own.contains(t)) {
                amt *= own.rules.ampOwner;
                boolean melee = e.getSource().getImmediateSource() == p;
                if (own.src == 1 && (melee || e.getSource().getImmediateSource() instanceof EntityArrow)) {
                    amt *= 1.15f;
                }
                if (own.src == 3 && melee && Forms.form(p) >= 0) {
                    amt *= 1.15f;
                }
                if (own.src == 2 && melee && Martial.martialHands(p) && Forms.form(p) < 0 && own.contains(p)) {
                    amt *= 1.15f;
                    p.heal(p.getMaxHealth() * 0.02f);
                    Power.addFocus(p, 3.0f);
                }
            }
        }
        if (t.getEntityData().hasKey("ua_dom_float")) {
            Exp g = SpellDomains.playerDomainAt(t, r -> r.floatAmp > 1.0f);
            if (g != null && t.getEntityData().getLong("ua_dom_float") == g.id) {
                amt *= g.rules.floatAmp;
            }
        }
        if (!busy && !(t instanceof EntityPlayer) && SkillShapes.isTarget(t)) {
            Exp a = SpellDomains.playerDomainAt(t, r -> r.ampAll > 1.0f);
            if (a != null) {
                amt *= a.rules.ampAll;
            }
        }
        // Domain Weave: Ally Hurt Inside
        if (t instanceof EntityPlayer && !busy) {
            for (Exp d : new ArrayList<Exp>(LIVE)) {
                if (d.g == null || !d.contains(t) || t.world.getTotalWorldTime() < d.hurtGate) continue;
                d.hurtGate = t.world.getTotalWorldTime() + 10L;
                SpellDomains.runEvent(t.world, d, SpellGraph.D_HURT, false, by instanceof EntityLivingBase ? by : null, t);
            }
        }
        if (t instanceof EntityLSBoss && t.world.getTotalWorldTime() < t.getEntityData().getLong("ua_dom_vuln")) {
            amt *= 1.25f;
        }
        e.setAmount(amt);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (LIVE.isEmpty() || dead.world.isRemote || dead instanceof EntityPlayer) {
            return;
        }
        World w = dead.world;
        // at death its health is already 0, so isTarget() would refuse it: check the rest by hand
        if (!(dead instanceof net.minecraft.entity.item.EntityArmorStand) && !dead.getTags().contains(Forms.PET)) {
            for (Exp wd : new ArrayList<Exp>(LIVE)) {
                if (wd.g == null || wd.bossId >= 0 || !wd.contains(dead)) continue;
                SpellDomains.runEvent(w, wd, SpellGraph.D_DIES, false, dead, SpellVM.center(dead));
            }
        }
        Exp d = SpellDomains.playerDomainAt(dead, r -> r.chain > 0.0f);
        if (d == null) {
            return;
        }
        long sec = w.getTotalWorldTime() / 20L;
        if (d.chainSec != sec) {
            d.chainSec = sec;
            d.chainCount = 0;
        }
        if (++d.chainCount > 8) {
            return;
        }
        Vec3d at = new Vec3d(dead.posX, dead.posY + dead.height * 0.5, dead.posZ);
        float boom = dead.getMaxHealth() * d.rules.chain;
        double rad = d.rules.chainRadius;
        int fx = d.fx();
        SkillServer.schedule(4, () -> {
            if (!LIVE.contains(d)) {
                return;
            }
            EntityPlayerMP owner = SpellDomains.ownerOf(w, d);
            Fx.at(w, 5, fx, at.x, at.y, at.z, 2.5);
            Fx.sound(w, at.x, at.y, at.z, "minecraft:entity.generic.explode", 0.8f, 1.3f);
            for (EntityLivingBase o : SkillShapes.around(w, at.x, at.y, at.z, rad)) {
                if (!SkillShapes.isTarget(o) || !d.contains(o)) continue;
                SpellDomains.hurt(o, owner != null ? owner : o, boom);
                if (owner != null && d.el >= 0) {
                    SkillStatus.applyElement(owner, o, d.el, boom);
                }
            }
        });
    }

    // ------------------------------------------------------------------ HUD

    /** One HUD line, built on the server. */
    public static String hud(EntityPlayer p) {
        Exp boss = SpellDomains.bossDomainAt(p);
        Exp own = SpellDomains.ownedBy(p.getUniqueID());
        if (own != null) {
            long left = Math.max(0L, own.until - p.world.getTotalWorldTime());
            String what = own.g != null ? "W" + own.weight + (own.skipped > 0 ? " §c" + own.skipped + " skipped" : "") : LAW[own.law];
            return "§6✦ " + own.name() + " §7· §f" + what + " §7· §e" + Math.round(own.strength) + " §7(" + (left + 19L) / 20L + "s)" + (boss != null ? " §c☠" : "");
        }
        if (boss != null) {
            return "§c☠ Boss Domain! §7Expand yours ({Y}) to clash";
        }
        if (!SpellDomains.unlocked(p)) {
            return "";
        }
        long cd = SpellDomains.cooldownLeft(p);
        return (cd > 0L ? "§7Domain §8" + (cd + 19L) / 20L + "s" : "§aDomain ready ({Y})") + " §7· " + SpellDomains.lawName(p, SpellDomains.law(p));
    }

    // ------------------------------------------------------------------ cleanup

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID id = e.player.getUniqueID();
        for (Exp d : new ArrayList<Exp>(LIVE)) {
            if (!id.equals(d.owner)) continue;
            LIVE.remove(d);
            DomainTerrain.lower(e.player.world, d.id);
        }
        SpellDomains.reach(e.player, false);
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload e) {
        if (!e.getWorld().isRemote && e.getWorld().provider.getDimension() == 0) {
            LIVE.clear();
        }
    }

    public static final class Exp {
        long id;
        UUID owner;
        int bossId = -1;
        int src;
        int law;
        int el;
        int arch;
        int dim;
        Vec3d at;
        double radius;
        long until;
        long started;
        float strength;
        Exp clashWith;
        long clashStart;
        long clashUntil;
        long chainSec = -1L;
        int chainCount;
        int caught;
        int struck;
        DomainRules rules = new DomainRules();
        /** The Domain Weave this domain runs, or null for a built-in law. */
        SpellGraph g;
        String title = "";
        int weight;
        /** Mana set aside at expansion for the weave's events. */
        float reserve;
        int pulse;
        int ran;
        int skipped;
        long hurtGate;
        final java.util.Set<Integer> seen = new java.util.HashSet<Integer>();

        boolean contains(Entity e) {
            if (e == null || e.world == null || e.world.provider.getDimension() != this.dim) {
                return false;
            }
            return this.inside(e.posX, e.posY, e.posZ, 0.0);
        }

        /** Whether a point is inside the shell, at least margin from its sides (the sphere ignores margin). */
        boolean inside(double x, double y, double z, double margin) {
            double dx = x - this.at.x;
            double dy = y - this.at.y;
            double dz = z - this.at.z;
            double hd2 = dx * dx + dz * dz;
            double r = this.radius;
            switch (this.rules.shape) {
                case 1: {
                    double up = Math.max(0.0, dy);
                    double rr = r - margin;
                    return dy > -1.5 && hd2 + up * up < rr * rr;
                }
                case 2: {
                    double rr = r * 0.6 - margin;
                    return hd2 < rr * rr && dy > -2.0 && dy < 2.0 * r - margin;
                }
                case 3: {
                    double rr = r - margin;
                    return Math.abs(dx) < rr && Math.abs(dz) < rr && Math.abs(dy) < r * 0.75 - margin;
                }
                case 4: {
                    double hd = Math.sqrt(hd2);
                    return hd < r - margin && hd > r * 0.4 + margin && Math.abs(dy) < r * 0.6 - margin;
                }
            }
            return hd2 < r * r && Math.abs(dy) < r;
        }

        /** The nearest point well inside the shell (the barrier pulls toward it). */
        Vec3d home(double x, double y, double z) {
            double dx = x - this.at.x;
            double dy = y - this.at.y;
            double dz = z - this.at.z;
            double hd = Math.sqrt(dx * dx + dz * dz);
            double ux = hd < 0.01 ? 1.0 : dx / hd;
            double uz = hd < 0.01 ? 0.0 : dz / hd;
            double r = this.radius;
            switch (this.rules.shape) {
                case 1: {
                    double ny = Math.max(0.0, Math.min(r - 2.0, dy));
                    double maxH = Math.sqrt(Math.max(0.0, (r - 1.5) * (r - 1.5) - ny * ny));
                    double k = Math.min(hd, maxH);
                    return new Vec3d(this.at.x + ux * k, this.at.y + ny, this.at.z + uz * k);
                }
                case 2: {
                    double k = Math.min(hd, r * 0.6 - 1.2);
                    return new Vec3d(this.at.x + ux * k, this.at.y + Math.max(0.0, Math.min(2.0 * r - 2.0, dy)), this.at.z + uz * k);
                }
                case 3: {
                    double m = r - 1.2;
                    return new Vec3d(this.at.x + Math.max(-m, Math.min(m, dx)), this.at.y + Math.max(-(r * 0.75 - 1.5), Math.min(r * 0.75 - 1.5, dy)), this.at.z + Math.max(-m, Math.min(m, dz)));
                }
                case 4: {
                    double k = Math.max(r * 0.4 + 1.2, Math.min(r - 1.2, hd));
                    return new Vec3d(this.at.x + ux * k, this.at.y + Math.max(-(r * 0.6 - 1.5), Math.min(r * 0.6 - 1.5, dy)), this.at.z + uz * k);
                }
            }
            double k = Math.min(hd, r - 2.0);
            return new Vec3d(this.at.x + ux * k, this.at.y + Math.max(-(r - 2.0), Math.min(r - 2.0, dy)), this.at.z + uz * k);
        }

        int fx() {
            if (this.bossId < 0 && this.rules.color >= 0) {
                return this.rules.color;
            }
            return this.bossId >= 0 ? Magic.ELEMENT_FX[Math.max(0, Math.min(7, this.el))] : SpellDomains.fxOf(this.src, this.el);
        }

        public String lawName() {
            return this.g != null ? "Woven" : LAW[Math.max(0, Math.min(LAW.length - 1, this.law))];
        }

        String name() {
            if (this.g != null && !this.title.isEmpty()) {
                return this.title;
            }
            if (this.bossId >= 0) {
                return "Boss Domain";
            }
            if (this.src == 1) {
                return (this.arch >= 0 && this.arch < WeaponKit.NAME.length ? WeaponKit.NAME[this.arch] : "Weapon") + " Domain";
            }
            if (this.src == 3) {
                return (this.arch >= 0 && this.arch < Forms.NAME.length ? Forms.NAME[this.arch] : "Primal") + " Domain";
            }
            if (this.src == 2) {
                return (this.arch >= 0 && this.arch < Martial.NAME.length ? Martial.NAME[this.arch] : "Martial") + " Domain";
            }
            return (this.el >= 0 && this.el < 8 ? Magic.ELEMENT_NAME[this.el] : "Arcane") + " Domain";
        }
    }
}
