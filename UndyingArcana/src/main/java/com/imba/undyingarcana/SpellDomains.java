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
    static final String NO_WAY_OUT = "\u00a7c\u2620 The domain will not let you leave!";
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
        int me = SpellDomains.maxedElement(p);
        if (me >= 0) {
            return 0;
        }
        if (p.capabilities.isCreativeMode) {
            if (WeaponLevel.levelable(h) && WeaponLevel.arch(h) >= 0) {
                return 1;
            }
            return 0;
        }
        return -1;
    }

    /** Whether any path is unlocked at all (for the HUD), whatever is held. */
    public static boolean unlocked(EntityPlayer p) {
        if (p.capabilities.isCreativeMode) {
            return true;
        }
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
        t.setInteger("realm", DomainCatalog.chosenRealm(p));
        t.setInteger("realmMask", DomainCatalog.unlockedMask(p));
        t.setIntArray("tiers", DomainCatalog.allRealmTiers(p));
        int src = SpellDomains.source(p);
        int el = src == 0 ? SpellDomains.maxedElement(p) : -1;
        if (src == 0 && el < 0 && p.capabilities.isCreativeMode) {
            el = Math.max(0, Magic.element(p, 0));
        }
        int arch = src == 1 ? WeaponLevel.arch(p.getHeldItemMainhand()) : (src == 2 ? Martial.style(p) : (src == 3 ? Forms.form(p) : -1));
        t.setInteger("autoRealm", src >= 0 ? DomainCatalog.defaultRealm(src, el, arch) : 0);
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
        if (a == 30) {
            Stats.data(p).setInteger("ua_dom_law", 0);
            DomainCatalog.setChosenRealm(p, -1);
            p.sendStatusMessage(new TextComponentString("§d✦ Innate Realm: §fAuto §7(matches your active Mastery)"), true);
            SpellDomains.sendDomain(p);
            Power.sync(p, true);
            return;
        }
        if (a >= 31 && a < 31 + DomainCatalog.COUNT) {
            int rm = a - 31;
            if (!DomainCatalog.isRealmUnlocked(p, rm)) {
                p.sendStatusMessage(new TextComponentString("§cLocked Realm! §7Master: " + DomainCatalog.UNLOCK_HINT[rm]), true);
                return;
            }
            Stats.data(p).setInteger("ua_dom_law", 0);
            DomainCatalog.setChosenRealm(p, rm);
            p.sendStatusMessage(new TextComponentString("§d✦ Innate Realm: §f" + DomainCatalog.NAME[rm] + " §7(" + DomainCatalog.AUTHORITY[rm] + ")"), true);
            SpellDomains.sendDomain(p);
            Power.sync(p, true);
            return;
        }
        if (a != 0) {
            return;
        }
        Exp own = SpellDomains.ownedBy(p.getUniqueID());
        if (own != null && own.clashWith != null) {
            SpellDomains.onClashSurge(p, own);
            return;
        }
        if (own != null && (WeaponUltimate.archReady(p) >= 0 || own.ultUsed)) {
            WeaponUltimate.tryCast(p, own);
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
        int src = SpellDomains.source(p);
        int arch = src == 1 ? WeaponLevel.arch(p.getHeldItemMainhand()) : -1;
        int fx = SpellDomains.fxOf(src, SpellDomains.maxedElement(p), arch);
        WeaponKit.sendSkillPose(p, WeaponKit.SKX_DOMAIN_SEAL, 22, 0);
        boolean casterDomain = src == 0 || (src == 1 && arch == WeaponKit.CASTER);
        if (casterDomain) {
            Fx.send(p.world, 12, fx, p.posX, p.posY + 0.08, p.posZ, 0.0, 0.0, 0.0, 3.5, 0.0, 20, -1);
        } else {
            Fx.send(p.world, 2, fx, p.posX, p.posY + 0.12, p.posZ, 0.0, 0.0, 0.0, 4.4, 0.0, 14, -1);
        }
        Fx.send(p.world, 8, fx, p.posX, p.posY + 1.0, p.posZ, 0.0, 0.0, 0.0, 3.4, 0.0, 20, -1);
        Fx.sound(p, ModSounds.id("skill_art"), 0.75f, 1.05f);
        Fx.sound(p, ModSounds.id("ult_riser"), 0.85f, 1.0f);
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
        int el = src == 0 ? SpellDomains.maxedElement(p) : -1;
        if (src == 0 && el < 0 && p.capabilities.isCreativeMode) {
            el = Math.max(0, Magic.element(p, 0));
        }
        int arch = src == 1 ? WeaponLevel.arch(p.getHeldItemMainhand()) : (src == 2 ? Martial.style(p) : (src == 3 ? Forms.form(p) : -1));
        int chosen = DomainCatalog.chosenRealm(p);
        int realm = chosen >= 0 ? chosen : DomainCatalog.defaultRealm(src, el, arch);
        int tier = DomainCatalog.realmTier(p, realm);
        float strength = SpellDomains.pool(p) * (1.0f + (float)SpellDomains.mainStat(p, src) / 100.0f);
        float poured = Power.mana(p);
        double radius = DomainCatalog.radiusForTier(tier);
        int ticks = DomainCatalog.durationForTier(tier) * 20;
        long cd = (long) DomainCatalog.cooldownForTier(tier) * 20L;
        int weight = 0;
        if (g != null) {
            SpellGraph.Node sh = g.shell();
            radius = sh.p[1];
            ticks = sh.p[2] * 20;
            weight = g.domainPoints();
            strength *= Math.max(0.1f, 1.0f - (float)weight / (float)Math.max(1, c.domainWeaveWeight));
            cd = (long) c.domainCooldown * 20L + (long)weight * (long)c.domainWeaveCdTenths * 2L;
        } else {
            strength *= DomainCatalog.tierClashPct(tier) / 100.0f;
        }
        Power.setMana(p, 0.0f);
        Power.setFocus(p, 0.0f);
        Power.markStaminaSpent(p);
        SpellDomains.setCooldown(p, cd);
        DomainRules rules = g != null ? DomainRules.of(g) : DomainCatalog.rulesForRealm(realm, tier);
        Exp d = SpellDomains.open(p.world, p.getUniqueID(), -1, src, law, el, arch, new Vec3d(p.posX, p.posY, p.posZ),
                radius, ticks, strength, rules, g);
        d.tier = tier;
        if (g != null) {
            d.weight = weight;
            d.reserve = poured * (float)c.domainWeaveReservePct / 100.0f;
            SpellDomains.title(p.world, d);
            SpellDomains.runEvent(p.world, d, SpellGraph.D_EXPAND, true, d.at, p);
            p.sendStatusMessage(new TextComponentString("§d§l✦ DOMAIN EXPANSION: §f" + d.name() + " §7(woven, " + weight + " law points, strength " + Math.round(d.strength) + ")"), true);
        } else {
            String tierBadge = tier > 1 ? " · Tier " + WeaponLevel.BT_ROMAN[tier - 1] : "";
            p.sendStatusMessage(new TextComponentString("§d§l✦ DOMAIN EXPANSION: §f" + d.displayTitle() + " §7(" + DomainCatalog.AUTHORITY[d.realm] + tierBadge + ", strength " + Math.round(d.strength) + ")"), true);
        }
        Power.sync(p, true);
        Quests.recordAction(p, "domain_expand", 1);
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
        if (bossId >= 0 && w != null) {
            Entity be = w.getEntityByID(bossId);
            if (be instanceof EntityLSBoss) {
                EntityLSBoss lb = (EntityLSBoss) be;
                d.realm = DomainCatalog.bossRealm(lb);
                d.title = DomainCatalog.bossTitle(lb);
            } else {
                d.realm = DomainCatalog.defaultRealm(src, el, arch);
            }
        } else {
            int chosen = -1;
            if (owner != null && w != null) {
                EntityPlayer ownPl = w.getPlayerEntityByUUID(owner);
                if (ownPl != null) {
                    chosen = DomainCatalog.chosenRealm(ownPl);
                }
            }
            d.realm = chosen >= 0 ? chosen : DomainCatalog.defaultRealm(src, el, arch);
        }
        d.dim = w.provider.getDimension();
        d.at = at;
        d.radius = radius;
        d.until = now + (long)ticks;
        d.strength = strength;
        d.started = now;
        LIVE.add(d);
        int fx = d.fx();
        // Send continuous client domain state for Jujutsu-style enclosed dome, sky/fog, props & title banner
        SpellDomains.syncDomain(w, d, true, false);
        Fx.sendFar(w, 2, fx, at.x, at.y + 0.12, at.z, 0.0, 0.0, 0.0, radius, 0.0, 18, -1, 96.0);
        Fx.sendFar(w, Fx.CINE, fx, at.x, at.y, at.z, d.rules.shape, 0.0, 0.0, radius, 0.0, 30, -1, 96.0);
        Fx.shake(w, at.x, at.y, at.z, radius + 8.0, 0.85f, 16);
        Fx.sound(w, at.x, at.y, at.z, ModSounds.id("domain_open"), 1.05f, bossId >= 0 ? 0.75f : 1.0f);
        for (EntityPlayer pl : SpellDomains.players(w, SpellDomains.box(d, 0.0))) {
            if (!d.contains(pl)) continue;
            Fx.send(w, 50, fx, pl.posX, pl.posY, pl.posZ, 0.0, 0.0, 0.0, 0.55, 0.0, 10, -1);
            Fx.send(w, 51, fx, pl.posX, pl.posY, pl.posZ, 0.0, 0.0, 0.0, 0.6, 0.0, 40, -1);
        }
        if (d.traps()) {
            SpellDomains.barrier(w, d, now);
        }
        if (d.rules.terrain >= 0) {
            DomainTerrain.raise(w, d);
        } else if (d.g == null && d.radius >= 8.0) {
            DomainTerrain.raiseSignature(w, d);
        }
        return d;
    }

    /** "Domain Expansion: <name>" on the screen of every player within 48 blocks. */
    static void title(World w, Exp d) {
        for (EntityPlayer pl : SpellDomains.players(w, SpellDomains.box(d, 48.0))) {
            if (!(pl instanceof EntityPlayerMP) || ((EntityPlayerMP)pl).connection == null) continue;
            EntityPlayerMP mp = (EntityPlayerMP)pl;
            try {
                Titles.send(mp, "§d" + d.name(), "§7Domain Expansion", 4, 40, 12);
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
        return SpellDomains.fxOf(src, el, -1);
    }

    static int fxOf(int src, int el, int arch) {
        if (src == 1) {
            switch (arch) {
                case WeaponKit.BLADE: return Fx.ICE;
                case WeaponKit.IAI: return Fx.BLOOD;
                case WeaponKit.FENCER: return Fx.WIND;
                case WeaponKit.DUAL: return Fx.SHADOW;
                case WeaponKit.HEAVY: return Fx.FIRE;
                case WeaponKit.CRUSHER: return Fx.EARTH;
                case WeaponKit.REACH: return Fx.LIGHTNING_E;
                case WeaponKit.LANCE: return Fx.HOLY;
                case WeaponKit.CHAIN: return Fx.ARCANE;
                case WeaponKit.FIST: return Fx.BLOOD;
                case WeaponKit.THROWN: return Fx.WIND;
                case WeaponKit.CASTER: return Fx.ARCANE;
                case WeaponKit.BOW: return Fx.HOLY;
                case WeaponKit.GUN: return Fx.FIRE;
                default: return Fx.ICE;
            }
        }
        if (src == 2) {
            return Fx.BLOOD;
        }
        if (src == 3) {
            return Fx.HOLY;
        }
        return el >= 0 && el < Magic.ELEMENT_FX.length ? Magic.ELEMENT_FX[el] : 8;
    }

    private static void syncDomain(World w, Exp d, boolean active, boolean broken) {
        if (w == null || w.isRemote || d == null) {
            return;
        }
        long now = w.getTotalWorldTime();
        int age = (int) Math.max(0L, now - d.started);
        int total = (int) Math.max(40L, d.until - d.started);
        SkillNet.MsgDomainSync pkt = new SkillNet.MsgDomainSync(
                d.id, active, broken, d.at.x, d.at.y, d.at.z, (float) d.radius,
                d.rules != null ? d.rules.shape : 0,
                d.rules != null ? d.rules.pattern : 0,
                d.fx(), d.src, d.arch, d.law, age, total, d.realm,
                d.displayTitle(), d.bossId >= 0
                        ? "Boss Authority · " + DomainCatalog.AUTHORITY[Math.max(0, Math.min(DomainCatalog.COUNT - 1, d.realm))]
                        : DomainCatalog.AUTHORITY[Math.max(0, Math.min(DomainCatalog.COUNT - 1, d.realm))] + " · " + d.lawName());
        pkt.hold = d.traps();
        for (EntityPlayer pl : w.playerEntities) {
            if (pl instanceof EntityPlayerMP && ((EntityPlayerMP) pl).connection != null) {
                if (!active || pl.getDistanceSq(d.at.x, d.at.y, d.at.z) <= 120.0 * 120.0) {
                    SkillNet.NET.sendTo(pkt, (EntityPlayerMP) pl);
                }
            }
        }
    }

    private static void draw(World w, Exp d, int dur) {
        SpellDomains.syncDomain(w, d, true, false);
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

    public static Exp activeDomainOf(EntityPlayer p) {
        if (p == null) {
            return null;
        }
        Exp d = SpellDomains.ownedBy(p.getUniqueID());
        return d != null && d.contains(p) ? d : null;
    }

    public static void extendForCutscene(Exp d, int ticks) {
        if (d != null && ticks > 0) {
            d.until += (long)ticks;
            if (d.owner != null && net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance() != null) {
                EntityPlayerMP pl = net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance().getPlayerList().getPlayerByUUID(d.owner);
                if (pl != null && pl.world != null) {
                    SpellDomains.syncDomain(pl.world, d, true, false);
                }
            }
        }
    }

    static void collapseAfterUltimate(World w, Exp d) {
        if (w != null && d != null && LIVE.contains(d)) {
            SpellDomains.end(w, d, false);
        }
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

    /**
     * The barrier's wall, from the middle of the domain: what one sees overhead, and straight down below the middle (so a slope
     * or a pit inside is no way out, and nobody hangs in the air over a drop). Used by the server and by the player's own game.
     */
    static boolean walled(int shape, double radius, double dx, double dy, double dz, double margin) {
        double up = Math.max(0.0, dy);
        double hd = Math.sqrt(dx * dx + dz * dz);
        double r = radius - margin;
        switch (shape) {
            case 2:
                return hd < radius * 0.6 - margin && up < 2.0 * radius - margin;
            case 3:
                return Math.abs(dx) < r && Math.abs(dz) < r && up < radius * 0.75 - margin;
            case 4:
                return hd < r && hd > radius * 0.4 + margin && up < radius * 0.6 - margin;
            default:
                return hd * hd + up * up < r * r;
        }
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
        int realm = DomainCatalog.bossRealm(b);
        b.announce("☠ " + b.getName() + " invokes " + DomainCatalog.bossTitle(b) + "! Expand yours to clash, or survive it!", net.minecraft.util.text.TextFormatting.RED);
        b.telegraphDomain(60, DomainCatalog.REALM_FX[realm], b.posX, b.posY, b.posZ, c.domainRadius, () -> SpellDomains.expandBoss(b));
    }

    public static Exp expandBoss(EntityLSBoss b) {
        Balance.Config c = SpellDomains.cfg();
        int el = SpellDomains.bossElement(b);
        Exp d = SpellDomains.open(b.world, null, b.getEntityId(), -1, -1, el, -1, new Vec3d(b.posX, b.posY, b.posZ), c.domainRadius, c.domainSeconds * 20, 400.0f + b.getHealth());
        d.law = 0;
        b.getEntityData().setLong("ua_dom_bcd", Math.max(b.getEntityData().getLong("ua_dom_bcd"), b.world.getTotalWorldTime() + (long)c.bossDomainCooldown * 20L));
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
            SpellDomains.syncDomain(w, d, true, false);
        }
        List<EntityLivingBase> in = SpellDomains.targets(w, d);
        DomainRules R = d.rules;
        if (d.traps()) {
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
        // source bonuses & Domain Surge + Innate Sure-Hit strikes (from age >= 25 ticks so initial pool checks stay exact)
        if (owner != null && d.contains(owner)) {
            if (d.src == 1 && now % 20L == 0L) {
                SkillServer.reduceCooldown(owner, -1, 20);
            }
            if (d.src == 0 && d.el >= 0 && now % 40L == 0L) {
                for (EntityLivingBase t : in) {
                    SkillStatus.applyElement(owner, t, d.el, 6.0f);
                }
            }
            // Domain Surge: rapid Focus/Mana replenishment & combat agility inside own Domain
            if (age >= 25L && age % 10L == 0L) {
                Power.addFocus(owner, Math.max(4.0f, (float) Power.maxFocus(owner) * 0.12f));
                Power.setMana(owner, Math.min((float) Power.maxMana(owner), Power.mana(owner) + Math.max(12.0f, (float) Power.maxMana(owner) * 0.08f)));
                owner.addPotionEffect(new PotionEffect(MobEffects.SPEED, 25, 0, false, false));
                owner.addPotionEffect(new PotionEffect(MobEffects.HASTE, 25, 0, false, false));
            }
        }
        // Domain Expansion 2.0: Per-Realm Signature Sure-Hit Authority & Mastery Aura!
        DomainCatalog.tickAuthority(w, d, owner, in, now, age);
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

    /** Monsters and players the barrier holds; creative players, spectators and a boss in its own domain pass. */
    private static boolean caught(Exp d, EntityLivingBase t) {
        if (t instanceof EntityPlayer) {
            return t.isEntityAlive() && !((EntityPlayer)t).isCreative() && !((EntityPlayer)t).isSpectator();
        }
        return SkillShapes.isTarget(t) && t.getEntityId() != d.bossId;
    }

    /**
     * The barrier: whatever is inside stays inside until the domain ends, its owner included. Anyone may walk in. A player's
     * own game already stops them at the wall (DomainClient); this catches the rest: pearls, dashes, knockback, monsters.
     */
    static void barrier(World w, Exp d, long now) {
        List<EntityLivingBase> near = w.getEntitiesWithinAABB(EntityLivingBase.class, SpellDomains.box(d, 0.0));
        for (EntityPlayer x : SpellDomains.players(w, SpellDomains.box(d, 0.0))) {
            if (!near.contains(x)) {
                near.add(x);
            }
        }
        for (EntityLivingBase t : near) {
            if (d.holds(t.posX, t.posY, t.posZ, 0.6) && SpellDomains.caught(d, t)) {
                d.held.put(t, new Vec3d(t.posX, t.posY, t.posZ));
            }
        }
        for (Iterator<java.util.Map.Entry<EntityLivingBase, Vec3d>> it = d.held.entrySet().iterator(); it.hasNext(); ) {
            java.util.Map.Entry<EntityLivingBase, Vec3d> en = it.next();
            EntityLivingBase t = en.getKey();
            if (t.isDead || t.world != w || !SpellDomains.caught(d, t)) {
                it.remove();
                continue;
            }
            if (d.holds(t.posX, t.posY, t.posZ, 0.0)) {
                continue;
            }
            // fell out of the bottom: back to the heart; anything else: back to where it last stood inside
            Vec3d back = t.posY <= d.at.y - d.radius ? d.at : en.getValue();
            if (t.isRiding()) {
                t.dismountRidingEntity();
            }
            t.motionX = t.motionY = t.motionZ = 0.0;
            t.fallDistance = 0.0f;
            if (t instanceof EntityPlayerMP && ((EntityPlayerMP)t).connection != null) {
                ((EntityPlayerMP)t).connection.setPlayerLocation(back.x, back.y, back.z, t.rotationYaw, t.rotationPitch);
                SpellDomains.deny((EntityPlayerMP)t);
            } else {
                t.setPositionAndUpdate(back.x, back.y, back.z);
            }
            if (now % 10L == 0L) {
                // on the wall that holds them, not in their face
                double ox = back.x - d.at.x, oz = back.z - d.at.z, ol = Math.max(0.1, Math.sqrt(ox * ox + oz * oz));
                Fx.send(w, 24, d.fx(), d.at.x + ox / ol * d.radius, t.posY + t.height * 0.5, d.at.z + oz / ol * d.radius, 0.0, 0.0, 0.0, 0.8, 0.0, 6, -1);
            }
        }
    }

    private static void deny(EntityPlayer p) {
        p.sendStatusMessage(new TextComponentString(NO_WAY_OUT), true);
    }

    /** Lets go of something that other code moves on purpose (a gate's rooms), so the barrier does not drag it back. */
    static void release(Entity e) {
        for (Exp d : LIVE) {
            d.held.remove(e);
        }
    }

    private static boolean heldIn(Entity e, double x, double y, double z) {
        for (Exp d : LIVE) {
            if (d.held.containsKey(e) && !d.holds(x, y, z, 0.0)) {
                return true;
            }
        }
        return false;
    }

    /** Pearls, chorus fruit and endermen do not get out of a domain. */
    @SubscribeEvent
    public static void onEnderTeleport(net.minecraftforge.event.entity.living.EnderTeleportEvent e) {
        if (!e.getEntity().world.isRemote && SpellDomains.heldIn(e.getEntity(), e.getTargetX(), e.getTargetY(), e.getTargetZ())) {
            e.setCanceled(true);
            if (e.getEntity() instanceof EntityPlayer) {
                SpellDomains.deny((EntityPlayer)e.getEntity());
            }
        }
    }

    /** Nor do portals; the gates' own dimension stays open both ways, or a finished run could not send its party home. */
    @SubscribeEvent
    public static void onTravel(net.minecraftforge.event.entity.EntityTravelToDimensionEvent e) {
        Entity t = e.getEntity();
        if (t.world.isRemote || e.getDimension() == GateDimension.ID || GateDimension.is(t.world)) {
            return;
        }
        for (Exp d : LIVE) {
            if (d.held.containsKey(t) && d.holds(t.posX, t.posY, t.posZ, 0.0)) {
                e.setCanceled(true);
                if (t instanceof EntityPlayer) {
                    SpellDomains.deny((EntityPlayer)t);
                }
                return;
            }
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
        DomainCatalog.tickBossAuthority(w, d, boss, now);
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

    // ------------------------------------------------------------------ clashes (Domain Clash 2.0: Interactive Combat + Surge, High Stakes)

    private static void sendClashSync(World w, Exp b, Exp p, boolean active) {
        if (w == null || w.isRemote || b == null || p == null) {
            return;
        }
        long now = w.getTotalWorldTime();
        Vec3d mid = b.at.add(p.at).scale(0.5);
        double dx = b.at.x - p.at.x;
        double dz = b.at.z - p.at.z;
        double len = Math.sqrt(dx * dx + dz * dz);
        float nx = len > 0.01 ? (float) (dx / len) : 1.0f;
        float nz = len > 0.01 ? (float) (dz / len) : 0.0f;
        int left = active ? (int) Math.max(0L, b.clashUntil - now) : 0;
        int surgeCd = active ? (int) Math.max(0L, (p.lastSurgeTick + 10L) - now) : 0;
        SkillNet.MsgClashSync pkt = new SkillNet.MsgClashSync(
                active, b.clashBalance, left, Math.max(1, b.clashTotal),
                p.realm, b.realm, p.displayTitle(), b.displayTitle(),
                (float) mid.x, (float) Math.max(b.at.y, p.at.y), (float) mid.z,
                nx, nz, surgeCd);
        EntityPlayerMP owner = SpellDomains.ownerOf(w, p);
        // only the one whose domain it is can push: everyone else sees who that is (surgeCd -1) instead of the keys
        SkillNet.MsgClashSync watch = new SkillNet.MsgClashSync(
                active, b.clashBalance, left, Math.max(1, b.clashTotal),
                p.realm, b.realm, owner != null ? owner.getName() : p.displayTitle(), b.displayTitle(),
                (float) mid.x, (float) Math.max(b.at.y, p.at.y), (float) mid.z,
                nx, nz, -1);
        for (EntityPlayer pl : SpellDomains.players(w, SpellDomains.box(b, 48.0))) {
            if (pl instanceof EntityPlayerMP && ((EntityPlayerMP) pl).connection != null) {
                SkillNet.NET.sendTo(pl == owner ? pkt : watch, (EntityPlayerMP) pl);
            }
        }
        if (owner != null && owner.connection != null && owner.getDistanceSq(mid.x, mid.y, mid.z) > 48.0 * 48.0) {
            SkillNet.NET.sendTo(pkt, owner);
        }
    }

    /** Called when player presses [Y] during an active Domain Clash: spend 20 Mana + 15 Stamina for +10% push! */
    public static void onClashSurge(EntityPlayerMP p, Exp own) {
        if (p == null || own == null || own.clashWith == null || p.world.isRemote) {
            return;
        }
        long now = p.world.getTotalWorldTime();
        if (now < own.lastSurgeTick + 10L) {
            return;
        }
        boolean free = p.capabilities.isCreativeMode;
        if (!free) {
            if (Power.mana(p) < 20.0f || Power.focus(p) < 15.0f) {
                p.sendStatusMessage(new TextComponentString("\u00a7cNeed 20 Mana & 15 Stamina to Clash Surge!"), true);
                return;
            }
            Power.setMana(p, Power.mana(p) - 20.0f);
            Power.setFocus(p, Power.focus(p) - 15.0f);
            Power.markStaminaSpent(p);
        }
        own.lastSurgeTick = now;
        Exp b = own.clashWith;
        b.clashBalance = Math.min(1.0f, b.clashBalance + 0.10f);
        Vec3d mid = b.at.add(own.at).scale(0.5);
        Fx.sendFar(p.world, 2, own.fx(), p.posX, p.posY + 1.0, p.posZ, 0.0, 0.0, 0.0, 4.5, 0.0, 10, -1, 64.0);
        Fx.sendFar(p.world, 4, own.fx(), p.posX, p.posY + 1.2, p.posZ, mid.x, mid.y + 1.5, mid.z, 0.7, 0.0, 8, -1, 72.0);
        Fx.sound(p.world, mid.x, mid.y, mid.z, ModSounds.id("domain_clash"), 0.95f, 1.35f);
        Fx.shake(p.world, mid.x, mid.y, mid.z, 28.0, 0.4f, 6);
        p.sendStatusMessage(new TextComponentString("\u00a7b\u26a1 CLASH SURGE! \u00a7a+10% \u00a77(" + Math.round(b.clashBalance * 100.0f) + "%)"), true);
        Power.sync(p, true);
        sendClashSync(p.world, b, own, true);
        if (b.clashBalance >= 0.99f) {
            SpellDomains.resolve(p.world, b, own);
        }
    }

    /** Interactive combat / Perfect Parry clash push (+delta favors player, -delta favors boss). */
    public static void onClashPush(EntityPlayerMP p, float delta, String callout) {
        if (p == null || p.world.isRemote) {
            return;
        }
        Exp own = SpellDomains.ownedBy(p.getUniqueID());
        if (own == null || own.clashWith == null) {
            return;
        }
        Exp b = own.clashWith;
        b.clashBalance = Math.max(0.0f, Math.min(1.0f, b.clashBalance + delta));
        if (callout != null && !callout.isEmpty()) {
            p.sendStatusMessage(new TextComponentString(callout), true);
        }
        sendClashSync(p.world, b, own, true);
        if (b.clashBalance >= 0.99f || b.clashBalance <= 0.01f) {
            SpellDomains.resolve(p.world, b, own);
        }
    }

    private static void clashes(World w, long now) {
        int dim = w.provider.getDimension();
        for (Exp b : new ArrayList<Exp>(LIVE)) {
            if (b.bossId < 0 || b.dim != dim || !LIVE.contains(b)) continue;
            if (b.clashWith != null) {
                Exp p = b.clashWith;
                if (!LIVE.contains(p)) {
                    sendClashSync(w, b, p, false);
                    b.clashWith = null;
                    continue;
                }
                Vec3d mid = b.at.add(p.at).scale(0.5);
                if ((now - b.clashStart) % 4L == 0L) {
                    // Passive pressure drift from raw Domain Strength difference
                    float drift = (p.strength - b.strength) / Math.max(80.0f, p.strength + b.strength) * 0.012f;
                    b.clashBalance = Math.max(0.0f, Math.min(1.0f, b.clashBalance + drift));
                    sendClashSync(w, b, p, true);
                }
                if ((now - b.clashStart) % 10L == 0L) {
                    Fx.sendFar(w, 32, b.fx(), mid.x, Math.max(b.at.y, p.at.y), mid.z, 0.0, 0.0, 0.0, 3.0 + 0.06 * (double)(now - b.clashStart), 0.0, 12, -1, 96.0);
                    Fx.sound(w, mid.x, mid.y, mid.z, ModSounds.id("domain_clash"), 1.0f, 0.9f + 0.008f * (float)(now - b.clashStart));
                    Fx.shake(w, mid.x, mid.y, mid.z, 30.0, 0.35f, 8);
                }
                if (now >= b.clashUntil || b.clashBalance >= 0.99f || b.clashBalance <= 0.01f) {
                    SpellDomains.resolve(w, b, p);
                }
                continue;
            }
            for (Exp p : LIVE) {
                if (p.bossId >= 0 || p.dim != dim || p.clashWith != null) continue;
                double reach = b.radius + p.radius;
                if (b.at.squareDistanceTo(p.at) >= reach * reach) continue;
                int dur = Math.max(100, SpellDomains.cfg().domainClashTicks);
                b.clashWith = p;
                p.clashWith = b;
                b.clashStart = now;
                b.clashTotal = dur;
                b.clashUntil = now + (long) dur;
                float ratio = p.strength / Math.max(1.0f, p.strength + b.strength);
                b.clashBalance = Math.max(0.28f, Math.min(0.72f, ratio));
                sendClashSync(w, b, p, true);
                String msg = "§5§l⚔ DOMAIN CLASH! §b" + p.displayTitle() + " §7vs §c" + b.displayTitle() + "";
                for (EntityPlayer pl : SpellDomains.players(w, SpellDomains.box(b, 40.0))) {
                    pl.sendMessage(new TextComponentString(p.owner != null && p.owner.equals(pl.getUniqueID()) ? msg + " §e([Y] Surge · Attack · Parry!)" : msg));
                }
                break;
            }
        }
    }

    /** High-Stakes Clash 2.0 Resolution: Win = -10% Boss Max HP + 5s Stun; Lose = -20% HP Backlash + 6s Spell Silence. */
    static void resolve(World w, Exp b, Exp p) {
        sendClashSync(w, b, p, false);
        b.clashWith = null;
        p.clashWith = null;
        long now = w.getTotalWorldTime();
        boolean playerWon = b.clashBalance >= 0.50f;
        EntityPlayerMP owner = SpellDomains.ownerOf(w, p);
        EntityLSBoss boss = SpellDomains.bossOf(w, b);
        String msg;
        if (playerWon) {
            p.radius = Math.max(p.radius, Math.min(44.0, p.radius + 3.0));
            p.until += 120L;
            SpellDomains.breakDomain(w, b);
            if (boss != null && boss.isEntityAlive()) {
                float backlash = Math.max(20.0f, boss.getMaxHealth() * 0.10f);
                busy = true;
                try {
                    DamageSource ds = owner != null
                            ? DamageSource.causeIndirectMagicDamage(owner, owner).setDamageBypassesArmor()
                            : DamageSource.MAGIC.setDamageBypassesArmor();
                    boss.hurtResistantTime = 0;
                    boss.attackEntityFrom(ds, backlash);
                } finally {
                    busy = false;
                }
                boss.domainBroken(100); // 5 full seconds Stun! (the line below tells everyone)
                boss.getEntityData().setLong("ua_dom_vuln", now + 200L);
                Fx.sendFar(w, Fx.v(5, 2), p.fx(), boss.posX, boss.posY + boss.height * 0.5, boss.posZ, 0.0, 0.0, 0.0, 5.0, 0.0, 14, -1, 80.0);
            }
            SpellDomains.draw(w, p, 42);
            msg = "§a§l✦ DOMAIN DOMINATED! §f" + p.displayTitle() + " §aSHATTERS §c" + b.displayTitle() + " §7(-10% Boss HP · 5s Stun)";
        } else {
            b.radius = Math.max(b.radius, Math.min(44.0, b.radius + 3.0));
            b.until += 100L;
            SpellDomains.breakDomain(w, p);
            if (owner != null && owner.isEntityAlive() && !owner.capabilities.isCreativeMode) {
                float newHp = Math.max(2.0f, owner.getHealth() - owner.getMaxHealth() * 0.20f);
                owner.setHealth(newHp);
                owner.hurtTime = 10;
                owner.getEntityData().setLong("ua_silence_until", now + 120L); // 6s Spell Silence
                owner.sendMessage(new TextComponentString("§c§l☠ ARCANE BACKLASH! §4-20% HP & 6s Spell Silence (Cooldown Doubled)"));
                Power.sync(owner, true);
            }
            SpellDomains.draw(w, b, 42);
            msg = "§c§l☠ DOMAIN SHATTERED! §4" + b.displayTitle() + " §cOVERWHELMS §f" + p.displayTitle() + "!";
        }
        for (EntityPlayer pl : SpellDomains.players(w, SpellDomains.box(b, 40.0))) {
            pl.sendMessage(new TextComponentString(msg));
        }
    }

    /** A domain shattered by a clash: removed with penalties for its owner. */
    static void breakDomain(World w, Exp d) {
        SpellDomains.end(w, d, true);
        Fx.sendFar(w, Fx.v(5, 2), d.fx(), d.at.x, d.at.y + 1.0, d.at.z, 0.0, 0.0, 0.0, 4.0, 0.0, 12, -1, 96.0);
        Fx.sound(w, d.at.x, d.at.y, d.at.z, ModSounds.id("domain_break"), 1.1f, 0.95f);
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
            SpellDomains.syncDomain(w, d, false, broken);
            // the shell comes apart: falling shards, thrown outwards when the domain was broken
            Fx.sendFar(w, Fx.CINE, d.fx(), d.at.x, d.at.y, d.at.z, d.rules.shape, 0.0, 0.0, d.radius, broken ? 2.0 : 1.0, 30, -1, 96.0);
        }
        LIVE.remove(d);
        DomainTerrain.lower(w, d.id);
        if (d.clashWith != null) {
            if (d.bossId >= 0) {
                sendClashSync(w, d, d.clashWith, false);
            } else {
                sendClashSync(w, d.clashWith, d, false);
            }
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
            if (own != null && own.clashWith != null && t.getEntityId() == own.clashWith.bossId) {
                long nowC = t.world.getTotalWorldTime();
                if (nowC >= own.lastHitPushTick + 8L) {
                    own.lastHitPushTick = nowC;
                    SpellDomains.onClashPush(p, amt >= 18.0f ? 0.07f : 0.04f, null);
                }
            }
            if (own != null && own.contains(t)) {
                amt *= own.rules.ampOwner;
                long nowH = t.world.getTotalWorldTime();
                // Frost Domain Shatter Burst when striking frozen/permafrost enemies
                if (own.realm == DomainCatalog.FROZEN && nowH < t.getEntityData().getLong("ua_dom_frozen")
                        && nowH >= t.getEntityData().getLong("ua_dom_shatter_cd")) {
                    t.getEntityData().setLong("ua_dom_shatter_cd", nowH + 24L);
                    t.getEntityData().removeTag("ua_dom_frozen");
                    float burst = Math.min(18.0f, Math.max(5.0f, amt * 0.45f));
                    Fx.sendFar(t.world, 5, Fx.ICE, t.posX, t.posY + t.height * 0.5, t.posZ, 0.0, 0.0, 0.0, 3.0, 0.0, 10, -1, 56.0);
                    Fx.sound(t.world, t.posX, t.posY, t.posZ, "minecraft:block.glass.break", 0.85f, 1.35f);
                    for (EntityLivingBase near : SpellDomains.targets(t.world, own)) {
                        if (near.getDistanceSq(t) <= 12.25) {
                            SpellDomains.hurt(near, p, burst);
                        }
                    }
                }
                // Bloodmoon Marked Prey bonus (+20% dmg + Stamina refund)
                if (own.realm == DomainCatalog.BLOODMOON && (nowH < t.getEntityData().getLong("ua_dom_mark") || t.isPotionActive(MobEffects.GLOWING))) {
                    amt *= 1.20f;
                    Power.addFocus(p, 6.0f);
                }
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
        // Domain Weave: Ally Hurt Inside + Clash Boss Hit Pressure
        if (t instanceof EntityPlayer && !busy) {
            if (t instanceof EntityPlayerMP && by != null) {
                EntityPlayerMP plHit = (EntityPlayerMP) t;
                Exp ownH = SpellDomains.ownedBy(plHit.getUniqueID());
                if (ownH != null && ownH.clashWith != null && by.getEntityId() == ownH.clashWith.bossId) {
                    long nowC = t.world.getTotalWorldTime();
                    if (nowC >= ownH.lastBossHitTick + 10L) {
                        ownH.lastBossHitTick = nowC;
                        SpellDomains.onClashPush(plHit, -0.08f, null);
                    }
                }
            }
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
        // Phantom Echo: delayed resonance follow-up slash when fighting inside your own Domain
        if (!busy && by instanceof EntityPlayerMP && !(t instanceof EntityPlayer) && t.isEntityAlive() && amt >= 1.0f) {
            EntityPlayerMP ownerP = (EntityPlayerMP) by;
            Exp ownD = SpellDomains.ownedBy(ownerP.getUniqueID());
            long now = t.world.getTotalWorldTime();
            if (ownD != null && ownD.contains(t) && ownD.contains(ownerP) && now >= ownerP.getEntityData().getLong("ua_dom_echo")) {
                ownerP.getEntityData().setLong("ua_dom_echo", now + 14L);
                float echoDmg = Math.max(2.5f, Math.min(18.0f, amt * 0.30f));
                int echoFx = ownD.fx();
                SkillServer.schedule(5, () -> {
                    if (t.isEntityAlive() && !t.isDead && LIVE.contains(ownD) && ownD.contains(t)) {
                        Fx.sendFar(t.world, Fx.v(Fx.SLASH, 1), echoFx, t.posX, t.posY + t.height * 0.55, t.posZ, 0.7, 0.35, -0.7, 2.2, 0.0, 6, -1, 48.0);
                        Fx.sound(t.world, t.posX, t.posY, t.posZ, ModSounds.id("slash_light"), 0.5f, 1.35f);
                        SpellDomains.hurt(t, ownerP, echoDmg);
                    }
                });
            }
        }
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
            Fx.sound(w, at.x, at.y, at.z, ModSounds.id("explode"), 0.8f, 1.3f);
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
            String ult = "";
            if (WeaponUltimate.ready(p, own)) {
                ult = " §7· §6⚔ [{Y}] " + WeaponUltimate.titleOf(p) + " READY";
            } else if (own.ultUsed) {
                ult = " §8(Ult used)";
            }
            return "§6✦ " + own.name() + " §7· §f" + what + " §7· §e" + Math.round(own.strength) + " §7(" + (left + 19L) / 20L + "s)" + (boss != null ? " §c☠" : "") + ult;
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
            SpellDomains.syncDomain(e.player.world, d, false, false); // or its wall would stand on for the others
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
        int realm;
        int tier = 1;
        int dim;
        Vec3d at;
        double radius;
        long until;
        long started;
        float strength;
        Exp clashWith;
        long clashStart;
        long clashUntil;
        int clashTotal = 100;
        float clashBalance = 0.5f;
        long lastSurgeTick = -100L;
        long lastHitPushTick = -100L;
        long lastBossHitTick = -100L;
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
        boolean ultUsed;
        final java.util.Set<Integer> seen = new java.util.HashSet<Integer>();
        /** Who the barrier holds, and where they last stood inside. */
        final java.util.Map<EntityLivingBase, Vec3d> held = new java.util.HashMap<EntityLivingBase, Vec3d>();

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

        boolean traps() {
            return this.bossId >= 0 || this.rules.barrier == 0;
        }

        /** Whether this point is within the barrier, at least margin from its wall. */
        boolean holds(double x, double y, double z, double margin) {
            return y > this.at.y - this.radius && SpellDomains.walled(this.rules.shape, this.radius, x - this.at.x, y - this.at.y, z - this.at.z, margin);
        }

        int fx() {
            if (this.bossId < 0 && this.rules.color >= 0) {
                return this.rules.color;
            }
            if (this.bossId >= 0) {
                if (this.realm >= 0 && this.realm < DomainCatalog.COUNT) {
                    return DomainCatalog.REALM_FX[this.realm];
                }
                return Magic.ELEMENT_FX[Math.max(0, Math.min(7, this.el))];
            }
            if (this.realm >= 0 && this.realm < DomainCatalog.COUNT
                    && this.realm != DomainCatalog.defaultRealm(this.src, this.el, this.arch)) {
                return DomainCatalog.REALM_FX[this.realm];
            }
            return SpellDomains.fxOf(this.src, this.el, this.arch);
        }

        public String lawName() {
            if (this.g != null) return "Woven";
            return this.tier > 1 ? "Tier " + WeaponLevel.BT_ROMAN[Math.min(2, this.tier - 1)] : "Innate";
        }

        String displayTitle() {
            if (this.g != null && !this.title.isEmpty()) {
                return this.title;
            }
            if (this.bossId >= 0) {
                if (!this.title.isEmpty()) {
                    return this.title;
                }
                return (this.el >= 0 && this.el < Magic.ELEMENT_NAME.length ? Magic.ELEMENT_NAME[this.el] : "Sovereign") + " Abyss";
            }
            return DomainCatalog.signatureTitle(this.src, this.el, this.arch, this.realm);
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
