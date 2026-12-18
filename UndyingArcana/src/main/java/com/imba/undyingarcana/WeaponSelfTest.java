package com.imba.undyingarcana;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/** Self test section for the 0.7.0 weapon systems (archetypes, reach, throws, casters, crossbows, levels, affixes, guns, animations). */
final class WeaponSelfTest {
    private WeaponSelfTest() {
    }

    static ItemStack arm(String type, String tier) {
        Item it = Item.getByNameOrId("undyingarcana:arm_" + type + "_" + tier);
        return it == null ? ItemStack.EMPTY : new ItemStack(it);
    }

    static ClanSelfTest.TP fighter(ClanSelfTest.Run r, String name, BlockPos at, ItemStack held) {
        ClanSelfTest.TP p = new ClanSelfTest.TP(r.w, name);
        p.setLocationAndAngles(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, -90.0f, 0.0f);
        p.rotationYawHead = -90.0f;
        p.inventory.currentItem = 0;
        p.setHeldItem(EnumHand.MAIN_HAND, held);
        p.charged();
        return p;
    }

    static EntityUAZombie dummy(ClanSelfTest.Run r, ClanSelfTest.TP p, double dx) {
        EntityUAZombie z = new EntityUAZombie(r.w);
        z.setup(ZType.BRUTE, 0, false, false);
        z.setLocationAndAngles(p.posX + dx, p.posY, p.posZ, 90.0f, 0.0f);
        z.setNoAI(true);
        r.w.spawnEntity(z);
        return z;
    }

    static int bolts(ClanSelfTest.Run r) {
        return r.w.getEntities(EntitySkillBolt.class, b -> b != null && !b.isDead).size();
    }

    static float hurt(ClanSelfTest.TP p, EntityUAZombie z) {
        LivingHurtEvent ev = new LivingHurtEvent(z, DamageSource.causePlayerDamage(p), 4.0f);
        MeleeCombat.onMeleeHurt(ev);
        return ev.getAmount();
    }

    static void run(ClanSelfTest.Run r) {
        BlockPos base = r.s.add(10, 0, -20);
        // ---- archetype table
        int unknown = 0;
        for (String t : Armory.MOVE) {
            if (WeaponKit.arch(t, SkillCatalog.familyOf(t)) < 0) {
                ++unknown;
            }
        }
        r.check(unknown == 0 && WeaponKit.arch("katana", "blade") == WeaponKit.IAI && WeaponKit.arch("dagger", "blade") == WeaponKit.FENCER
                && WeaponKit.arch("greatsword", "heavy") == WeaponKit.HEAVY && WeaponKit.arch("spear", "polearm") == WeaponKit.REACH
                && WeaponKit.arch("m_wand", "wand") == WeaponKit.CASTER && WeaponKit.arch("knives", "bow") == WeaponKit.THROWN
                && WeaponKit.arch("crossbow", "bow") == WeaponKit.BOW && WeaponKit.arch("pistol", "gun") == WeaponKit.GUN,
                "all " + Armory.MOVE.length + " weapon types have an archetype");
        r.check(WeaponKit.hits(WeaponKit.FENCER, "dagger", MeleeCombat.STANCE_AGILE, 0) == 6 && WeaponKit.hits(WeaponKit.HEAVY, "greatsword", MeleeCombat.STANCE_BREAKER, 0) == 2
                && WeaponKit.hits(WeaponKit.CHAIN, "nunchaku", MeleeCombat.STANCE_AGILE, 0) == 7, "combo length by weapon and stance: dagger 6 (Agile), greatsword 2 (Breaker), nunchaku 7");
        // ---- combo counting through the real melee hook
        ClanSelfTest.TP f = fighter(r, "TestFencer", base, arm("dagger", "iron"));
        EntityUAZombie z = dummy(r, f, 1.5);
        int len = WeaponKit.hits(WeaponKit.FENCER, "dagger", MeleeCombat.stance(f), 0);
        for (int i = 0; i < len - 1; ++i) {
            hurt(f, z);
        }
        int before = MeleeCombat.combo(f);
        hurt(f, z);
        r.check(before == len - 1 && MeleeCombat.combo(f) == len, "dagger combo: finisher on hit " + len + " (" + before + " -> " + MeleeCombat.combo(f) + ")");
        ClanSelfTest.TP h = fighter(r, "TestHeavy", base.add(0, 0, 3), arm("claymore", "iron"));
        EntityUAZombie zh = dummy(r, h, 1.5);
        int lenH = WeaponKit.hits(WeaponKit.HEAVY, "greatsword", MeleeCombat.stance(h), 0);
        float first = hurt(h, zh);
        float fin = first;
        for (int i = 1; i < lenH; ++i) {
            fin = hurt(h, zh);
        }
        r.check(MeleeCombat.combo(h) == lenH && fin > first * 1.3f, "greatsword finisher on hit " + lenH + " hits harder (" + first + " -> " + fin + ")");
        // ---- passives
        ClanSelfTest.TP l = fighter(r, "TestLancer", base.add(0, 0, 6), arm("lance", "iron"));
        EntityUAZombie zl = dummy(r, l, 1.5);
        Vec3d dir = new Vec3d(1, 0, 0);
        float still = WeaponKit.passive(l, zl, WeaponKit.LANCE, "lance", 10.0f, 0L, 0, 0, dir);
        l.setSprinting(true);
        l.motionX = 0.3;
        float charge = WeaponKit.passive(l, zl, WeaponKit.LANCE, "lance", 10.0f, 0L, 0, 0, dir);
        l.setSprinting(false);
        r.check(charge > still * 1.3f, "lance hits harder at a sprint (" + still + " -> " + charge + ")");
        // ---- reach
        ClanSelfTest.TP sp = fighter(r, "TestSpear", base.add(0, 0, 9), arm("spear", "iron"));
        EntityUAZombie near = dummy(r, sp, 4.2);
        float hpN = near.getHealth();
        boolean hitNear = WeaponActions.reachAttack(sp, near.getEntityId());
        r.check(hitNear && near.getHealth() < hpN, "spear reaches a target 4.2 blocks away (" + hpN + " -> " + near.getHealth() + ")");
        sp.charged();
        EntityUAZombie far = dummy(r, sp, 7.5);
        r.check(!WeaponActions.reachAttack(sp, far.getEntityId()), "spear can't reach 7.5 blocks");
        ClanSelfTest.TP sw = fighter(r, "TestSword", base.add(0, 0, 12), arm("longsword", "iron"));
        EntityUAZombie zs = dummy(r, sw, 4.2);
        r.check(!WeaponActions.reachAttack(sw, zs.getEntityId()), "a longsword has no extra reach");
        sp.charged();
        sp.resetCooldown();
        EntityUAZombie near2 = dummy(r, sp, 4.0);
        r.check(!WeaponActions.reachAttack(sp, near2.getEntityId()), "reach attacks need a charged swing");
        // ---- thrown
        ClanSelfTest.TP th = fighter(r, "TestThrower", base.add(0, 0, 15), arm("javelin", "iron"));
        int b0 = bolts(r);
        boolean threw = WeaponActions.toss(th);
        r.check(threw && bolts(r) > b0 && th.getCooldownTracker().hasCooldown(th.getHeldItemMainhand().getItem()) && !th.getHeldItemMainhand().isEmpty(),
                "javelin throw: a projectile flies, the javelin stays in hand on cooldown");
        r.check(!WeaponActions.toss(th), "no second throw during the cooldown");
        th.setHeldItem(EnumHand.OFF_HAND, new ItemStack(Items.SHIELD));
        th.setHeldItem(EnumHand.MAIN_HAND, arm("knives", "iron"));
        r.check(!WeaponActions.toss(th), "no throwing with a shield in the off hand");
        th.setHeldItem(EnumHand.OFF_HAND, ItemStack.EMPTY);
        int k0 = bolts(r);
        WeaponActions.toss(th);
        r.check(bolts(r) - k0 == 3, "knives fan out 3 blades (" + (bolts(r) - k0) + ")");
        // ---- casters
        ClanSelfTest.TP mage = fighter(r, "TestMage", base.add(0, 0, 18), arm("wand", "iron"));
        Power.setMana(mage, 50.0f);
        int c0 = bolts(r);
        EntitySkillBolt bolt = WeaponActions.cast(mage);
        r.check(bolt != null && bolts(r) > c0 && Power.mana(mage) < 50.0f, "wand left click fires a bolt for mana (" + Power.mana(mage) + " left)");
        r.check(WeaponActions.cast(mage) == null, "bolts wait for the cast interval");
        ClanSelfTest.TP dry = fighter(r, "TestDryMage", base.add(0, 0, 21), arm("wand", "iron"));
        Power.setMana(dry, 0.0f);
        r.check(WeaponActions.cast(dry) == null, "no mana, no bolt");
        // ---- crossbow and repeater
        ClanSelfTest.TP xb = fighter(r, "TestCrossbow", base.add(3, 0, 0), arm("crossbow", "iron"));
        ItemStack cb = xb.getHeldItemMainhand();
        int x0 = bolts(r);
        WeaponActions.fireLoaded(xb, cb, false);
        boolean emptyNoShot = bolts(r) == x0;
        xb.inventory.addItemStackToInventory(new ItemStack(Items.ARROW, 8));
        WeaponActions.load(xb, cb, false);
        int loaded = WeaponActions.loaded(cb);
        WeaponActions.fireLoaded(xb, cb, false);
        r.check(emptyNoShot && loaded == 1 && WeaponActions.loaded(cb) == 0 && bolts(r) == x0 + 1, "crossbow: no shot until loaded, one bolt per load");
        ItemStack rp = arm("repeater", "iron");
        xb.setHeldItem(EnumHand.MAIN_HAND, rp);
        WeaponActions.load(xb, rp, true);
        r.check(WeaponActions.loaded(rp) == 3, "repeater loads 3 shots (" + WeaponActions.loaded(rp) + ")");
        // ---- weapon level and talents
        ClanSelfTest.TP lv = fighter(r, "TestLevel", base.add(3, 0, 3), arm("longsword", "iron"));
        ItemStack ls = lv.getHeldItemMainhand();
        net.minecraft.entity.monster.EntityZombie victim = new net.minecraft.entity.monster.EntityZombie(r.w);
        victim.setLocationAndAngles(lv.posX + 1.5, lv.posY, lv.posZ, 0.0f, 0.0f);
        // a real kill through the damage code: at the death event the victim's health is already 0
        victim.attackEntityFrom(DamageSource.causePlayerDamage(lv), 1000.0f);
        r.check(victim.getHealth() <= 0.0f, "the weapon XP victim is dead");
        r.check(WeaponLevel.xp(ls) == 10, "a kill gives the weapon 1 XP (" + WeaponLevel.xp(ls) / 10.0 + ")");
        EntityZombieWarlord bigV = new EntityZombieWarlord(r.w);
        EntityBoneColossus bossV = new EntityBoneColossus(r.w);
        int xb0 = WeaponLevel.xp(ls);
        bigV.setHealth(0.0f);
        WeaponLevel.onDeath(new net.minecraftforge.event.entity.living.LivingDeathEvent(bigV, DamageSource.causePlayerDamage(lv)));
        int xb1 = WeaponLevel.xp(ls);
        bossV.setHealth(0.0f);
        WeaponLevel.onDeath(new net.minecraftforge.event.entity.living.LivingDeathEvent(bossV, DamageSource.causePlayerDamage(lv)));
        int xb2 = WeaponLevel.xp(ls);
        r.check(xb1 - xb0 == 50 && xb2 - xb1 == 250, "a dead Warlord gives 5 weapon XP, a dead boss 25 (" + (xb1 - xb0) / 10.0 + ", " + (xb2 - xb1) / 10.0 + ")");
        r.check(!WeaponLevel.pick(lv, 0, 1), "no talent before weapon level 3");
        WeaponLevel.addXp(lv, ls, WeaponLevel.XP[2]);
        int tier = -1, choice = -1;
        for (int t = 0; t < 3 && tier < 0; ++t) {
            for (int c = 0; c < 3; ++c) {
                WeaponLevel.Talent tl = WeaponLevel.TALENTS[WeaponKit.BLADE][t][c];
                if (tl.type == WeaponLevel.T_COMBO && tl.val > 0 && t == 0) {
                    tier = t;
                    choice = c + 1;
                    break;
                }
            }
        }
        if (tier < 0) {
            tier = 0;
            choice = 1;
        }
        int lenBefore = WeaponKit.hits(WeaponKit.BLADE, "longsword", 0, (int) WeaponLevel.talent(lv, WeaponLevel.T_COMBO));
        boolean picked = WeaponLevel.pick(lv, tier, choice);
        int lenAfter = WeaponKit.hits(WeaponKit.BLADE, "longsword", 0, (int) WeaponLevel.talent(lv, WeaponLevel.T_COMBO));
        r.check(WeaponLevel.level(ls) >= 3 && picked && WeaponLevel.picked(ls, tier) == choice && !WeaponLevel.pick(lv, tier, 2),
                "level 3 unlocks one talent pick (level " + WeaponLevel.level(ls) + ", " + WeaponLevel.TALENTS[WeaponKit.BLADE][tier][choice - 1].name + ")");
        r.check(WeaponLevel.TALENTS[WeaponKit.BLADE][tier][choice - 1].type != WeaponLevel.T_COMBO || lenAfter == lenBefore + 1, "Flowing Strikes adds a combo hit (" + lenBefore + " -> " + lenAfter + ")");
        r.check(Math.abs(WeaponLevel.damageMult(ls) - (1.0f + 0.02f * (WeaponLevel.level(ls) - 1) + WeaponLevel.talent(ls, WeaponLevel.T_DMG))) < 1.0E-4f, "+2% damage per weapon level (x" + WeaponLevel.damageMult(ls) + ")");
        ItemStack steel = upgrade(ls, "longsword", "steel");
        r.check(!steel.isEmpty() && WeaponLevel.xp(steel) == WeaponLevel.xp(ls) && WeaponLevel.picked(steel, tier) == choice, "upgrading to steel keeps weapon XP and talents");
        // ---- quality rolls and affixes
        Set<Integer> qs = new HashSet<>();
        boolean affixOk = true;
        Random rnd = new Random(7L);
        for (int i = 0; i < 40; ++i) {
            ItemStack s = arm("claymore", "soulforged");
            Gear.roll(s, rnd, 0);
            qs.add(Gear.quality(s));
            affixOk &= Gear.affixes(s).length == 2 * Gear.AFFIX_SLOTS[Gear.quality(s)];
        }
        r.check(qs.size() > 1 && affixOk, "upgraded/new weapons roll random quality " + qs + " with affix lines by quality");
        float[] st = new float[14];
        ItemStack ex = arm("katana", "steel");
        Gear.setQuality(ex, 3);
        Gear.rollAffixes(ex, rnd);
        Gear.addStats(ex, st);
        int[] ax = Gear.affixes(ex);
        r.check(ax.length == 4 && st[ax[0]] >= ax[1], "Exotic weapon: 2 affixes counted in its stats");
        // ---- reforge
        ClanSelfTest.TP rf = fighter(r, "TestReforge", base.add(6, 0, 0), arm("katana", "steel"));
        r.w.setBlockState(new BlockPos(rf.posX, rf.posY, rf.posZ).add(2, 0, 0), ModItems.RELIC_ALTAR.getDefaultState());
        ItemStack kat = rf.getHeldItemMainhand();
        Gear.setQuality(kat, 1);
        Gear.rollAffixes(kat, rnd);
        Coins.add(rf, 500);
        rf.inventory.addItemStackToInventory(new ItemStack(ModItems.RELIC_SHARD, 2));
        long coins = Coins.balance(rf);
        RelicAltar.reforge(rf, 0);
        int shards = 0;
        for (int i = 0; i < rf.inventory.getSizeInventory(); ++i) {
            ItemStack s = rf.inventory.getStackInSlot(i);
            shards += s.getItem() == ModItems.RELIC_SHARD ? s.getCount() : 0;
        }
        r.check(Coins.balance(rf) == coins - RelicAltar.REFORGE_COST[1] && shards == 1 && Gear.affixes(kat).length == 2 * Gear.AFFIX_SLOTS[Gear.quality(kat)],
                "reforge at the altar: " + RelicAltar.REFORGE_COST[1] + " coins + 1 shard, affixes rerolled (" + Gear.QUALITY[Gear.quality(kat)] + ")");
        rf.inventory.clear();
        rf.setHeldItem(EnumHand.MAIN_HAND, kat);
        Coins.add(rf, 500);
        long c2 = Coins.balance(rf);
        RelicAltar.reforge(rf, 0);
        r.check(c2 >= 500 && Coins.balance(rf) == c2, "no reforge without a relic shard");
        // ---- combine three weapons of a quality into the next one
        rf.inventory.clear();
        ItemStack[] three = new ItemStack[3];
        for (int i = 0; i < 3; ++i) {
            three[i] = arm(i == 0 ? "katana" : "dagger", "iron");
            Gear.setQuality(three[i], 2);
            Gear.rollAffixes(three[i], rnd);
            rf.inventory.setInventorySlotContents(i, three[i]);
        }
        int[] keptAx = Gear.affixes(three[0]).clone();
        Coins.add(rf, 1000);
        long c3 = Coins.balance(rf);
        RelicAltar.combine(rf, 0, 1, 2);
        ItemStack kept = rf.inventory.getStackInSlot(0);
        int[] newAx = Gear.affixes(kept);
        r.check(Gear.quality(kept) == 3 && rf.inventory.getStackInSlot(1).isEmpty() && rf.inventory.getStackInSlot(2).isEmpty()
                && Coins.balance(rf) == c3 - RelicAltar.COMBINE_COST[3] && newAx.length == 4 && newAx[0] == keptAx[0] && newAx[1] == keptAx[1],
                "combine 3 Rare weapons: the first becomes Exotic, keeps its affix and gains a second (" + Coins.balance(rf) + " coins left)");
        // ---- crafting-grid repair keeps the better item's data and returns the other's jewels
        {
            ItemStack worse = arm("longsword", "steel");
            Gear.setQuality(worse, 1);
            net.minecraft.nbt.NBTTagList js = new net.minecraft.nbt.NBTTagList();
            net.minecraft.nbt.NBTTagCompound jw = new net.minecraft.nbt.NBTTagCompound();
            jw.setInteger("g", 0);
            js.appendTag(jw);
            Gear.tag(worse).setTag("j", js);
            worse.setItemDamage(worse.getMaxDamage() - 20);
            ItemStack leg = arm("longsword", "steel");
            Gear.setQuality(leg, 4);
            Gear.rollAffixes(leg, rnd);
            WeaponLevel.tag(leg).setInteger("ua_wxp", 500);
            leg.setItemDamage(leg.getMaxDamage() - 10);
            int[] legAx = Gear.affixes(leg).clone();
            InventoryCrafting grid = new InventoryCrafting(new Container() {
                @Override
                public boolean canInteractWith(EntityPlayer p) {
                    return true;
                }
            }, 3, 3);
            grid.setInventorySlotContents(0, worse);
            grid.setInventorySlotContents(4, leg);
            IRecipe rec = net.minecraft.item.crafting.CraftingManager.findMatchingRecipe(grid, r.w);
            ItemStack fixed = rec == null ? ItemStack.EMPTY : rec.getCraftingResult(grid);
            ItemStack keep0 = rf.inventory.getStackInSlot(0);
            rf.inventory.clear();
            int back = GridRepair.refund(grid, rf);
            boolean jewelBack = false;
            for (int i = 0; i < rf.inventory.getSizeInventory(); ++i) {
                jewelBack |= Jewelry.jewelData(rf.inventory.getStackInSlot(i)) != null;
            }
            r.check(rec instanceof GridRepair && Gear.quality(fixed) == 4 && WeaponLevel.xp(fixed) == 500
                    && java.util.Arrays.equals(Gear.affixes(fixed), legAx) && fixed.getMaxDamage() - fixed.getItemDamage() > 30
                    && Gear.jewels(fixed).tagCount() == 0 && back == 1 && jewelBack,
                    "grid repair of a Legendary and an Uncommon sword keeps the Legendary's data, repairs it ("
                    + (fixed.getMaxDamage() - fixed.getItemDamage()) + " left) and returns the other's jewel");
            rf.inventory.clear();
            rf.inventory.setInventorySlotContents(0, keep0);
            ItemStack plainA = new ItemStack(Items.IRON_SWORD, 1, 200);
            ItemStack plainB = new ItemStack(Items.IRON_SWORD, 1, 200);
            grid.clear();
            grid.setInventorySlotContents(0, plainA);
            grid.setInventorySlotContents(1, plainB);
            ItemStack plain = rec == null ? ItemStack.EMPTY : rec.getCraftingResult(grid);
            r.check(plain.getItem() == Items.IRON_SWORD && !plain.hasTagCompound() && plain.getItemDamage() < 200,
                    "grid repair of two plain vanilla swords still works like vanilla (" + plain.getItemDamage() + " damage)");
        }
        ItemStack relic = Relics.random(rnd);
        Gear.setQuality(relic, 3);
        ItemStack w2 = arm("rapier", "iron");
        Gear.setQuality(w2, 3);
        Gear.rollAffixes(w2, rnd);
        rf.inventory.setInventorySlotContents(1, relic);
        rf.inventory.setInventorySlotContents(2, w2);
        RelicAltar.combine(rf, 0, 1, 2);
        r.check(Gear.quality(rf.inventory.getStackInSlot(0)) == 3 && !rf.inventory.getStackInSlot(1).isEmpty() && !rf.inventory.getStackInSlot(2).isEmpty(),
                "relics and weapons can't be combined together");
        // ---- reforging relics, the odds after a miss, and Mythic
        rf.inventory.clear();
        rf.inventory.setInventorySlotContents(5, new ItemStack(ModItems.RELIC_SHARD, 64));
        Coins.add(rf, 20000);
        ItemStack rel = ItemStack.EMPTY;
        for (int i = 0; i < 40 && (rel.isEmpty() || Gear.quality(rel) != 2); ++i) {
            rel = Relics.random(rnd);
            Gear.setQuality(rel, 2);
            rf.inventory.setInventorySlotContents(0, rel);
            RelicAltar.reforge(rf, 0);
        }
        r.check(Gear.quality(rel) == 2 && RelicAltar.reforgeChance(rel) == 17 && Gear.affixes(rel).length == 0, "a Rare relic that misses its 12% has 17% on the next reforge");
        Gear.tag(rel).setInteger("rf", 20);
        long c4 = Coins.balance(rf);
        RelicAltar.reforge(rf, 0);
        boolean rose = Gear.quality(rel) == 3 && Coins.balance(rf) == c4 - RelicAltar.rerollCost(2) && !Gear.tag(rel).hasKey("rf");
        c4 = Coins.balance(rf);
        RelicAltar.reforge(rf, 0);
        r.check(rose && Gear.quality(rel) == 3 && Coins.balance(rf) == c4, "reforging raises a relic up to Exotic, and takes nothing past that");
        ItemStack com = arm("katana", "iron");
        Gear.setQuality(com, 0);
        int oddsCommon = RelicAltar.reforgeChance(com);
        Gear.setQuality(com, 1);
        int oddsUncommon = RelicAltar.reforgeChance(com);
        r.check(oddsCommon == 40 && oddsUncommon == 25 && java.util.Collections.max(qs) <= Gear.LEGENDARY, "reforge odds: Common 40%, Uncommon 25%; fresh gear never rolls Mythic");
        for (boolean relics : new boolean[]{false, true}) {
            rf.inventory.clear();
            for (int i = 0; i < 3; ++i) {
                ItemStack s = relics ? Relics.random(rnd) : arm("katana", "iron");
                Gear.setQuality(s, Gear.LEGENDARY);
                Gear.rollAffixes(s, rnd);
                rf.inventory.setInventorySlotContents(i, s);
            }
            float[] legend = new float[14], mythic = new float[14];
            Gear.addStats(rf.inventory.getStackInSlot(0), legend);
            c4 = Coins.balance(rf);
            RelicAltar.combine(rf, 0, 1, 2);
            boolean refused = Gear.quality(rf.inventory.getStackInSlot(0)) == Gear.LEGENDARY && Coins.balance(rf) == c4 && !rf.inventory.getStackInSlot(2).isEmpty();
            rf.inventory.setInventorySlotContents(5, new ItemStack(ModItems.MYTHIC_CORE, 2));
            RelicAltar.combine(rf, 0, 1, 2);
            ItemStack m = rf.inventory.getStackInSlot(0);
            Gear.addStats(m, mythic);
            float gain = 0.0f;
            for (int i = 0; i < 14; ++i) {
                gain += Math.abs(mythic[i]) - Math.abs(legend[i]);
            }
            r.check(refused && Gear.quality(m) == Gear.MYTHIC && rf.inventory.getStackInSlot(1).isEmpty() && rf.inventory.getStackInSlot(2).isEmpty()
                    && RelicAltar.countItem(rf, ModItems.MYTHIC_CORE) == 1 && Coins.balance(rf) == c4 - RelicAltar.COMBINE_COST[5]
                    && Gear.affixes(m).length == (relics ? 0 : 6) && gain >= (relics ? 0.0f : 7.0f),
                    "three Legendary " + (relics ? "relics" : "weapons") + " and a Mythic Core make a Mythic (+" + gain + " stats); without the core nothing is taken");
        }
        rf.inventory.clear();
        // ---- gun tiers
        Item pistol = Item.getByNameOrId("undyingarcana:gun_pistol");
        ItemStack g0 = new ItemStack(pistol);
        ItemStack g2 = new ItemStack(pistol);
        WeaponLevel.tag(g2).setInteger("ua_tier", 2);
        SkillCatalog.Info gi = SkillCatalog.identify(g2);
        r.check(gi != null && Armory.TIER[2].equals(gi.mat) && GunLogic.magSize(g2, "pistol") == GunLogic.magSize(g0, "pistol") + 2,
                "gun tier from NBT: " + (gi == null ? "?" : gi.mat) + ", magazine +2");
        // ---- animation data and packets
        ByteBuf buf = Unpooled.buffer();
        new SkillNet.MsgPose(7, WeaponKit.pose(WeaponKit.GUN, WeaponKit.P_FINISH), 60, 0).toBytes(buf);
        SkillNet.MsgPose back = new SkillNet.MsgPose();
        back.fromBytes(buf);
        r.check(back.pose == 423 && back.dur == 60, "weapon pose ids up to 423 survive the pose packet (" + back.pose + ")");
        animData(r);
    }

    static ItemStack upgrade(ItemStack from, String type, String tier) {
        ItemStack want = arm(type, tier);
        for (IRecipe rc : ForgeRegistries.RECIPES.getValuesCollection()) {
            if (!(rc instanceof Armory.Upgrade) || rc.getRecipeOutput().getItem() != want.getItem()) {
                continue;
            }
            InventoryCrafting inv = new InventoryCrafting(new Container() {
                @Override
                public boolean canInteractWith(EntityPlayer p) {
                    return true;
                }
            }, 3, 3);
            inv.setInventorySlotContents(0, from.copy());
            return rc.getCraftingResult(inv);
        }
        return ItemStack.EMPTY;
    }

    static void animData(ClanSelfTest.Run r) {
        InputStream in = WeaponSelfTest.class.getResourceAsStream("/assets/undyingarcana/anim/weapons.json");
        if (in == null) {
            r.check(false, "anim/weapons.json is packaged");
            return;
        }
        int clips = 0, bad = 0;
        Set<Integer> poses = new HashSet<>();
        try (InputStreamReader rd = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            JsonObject root = new JsonParser().parse(rd).getAsJsonObject();
            for (JsonElement ce : root.getAsJsonArray("clips")) {
                JsonObject c = ce.getAsJsonObject();
                JsonArray t = c.getAsJsonArray("t");
                JsonArray k = c.getAsJsonArray("k");
                ++clips;
                poses.add(c.get("pose").getAsInt());
                boolean ok = t.size() == k.size() && t.size() >= 2 && t.get(0).getAsFloat() == 0.0f && t.get(t.size() - 1).getAsFloat() == 1.0f;
                for (int i = 1; i < t.size(); ++i) {
                    ok &= t.get(i).getAsFloat() > t.get(i - 1).getAsFloat();
                }
                for (JsonElement ke : k) {
                    ok &= ke.getAsJsonArray().size() == 20;
                }
                bad += ok ? 0 : 1;
            }
            r.check(root.getAsJsonArray("hold").size() >= 10, "holding poses for the archetypes (" + root.getAsJsonArray("hold").size() + ")");
        } catch (Exception ex) {
            r.check(false, "anim/weapons.json parses (" + ex + ")");
            return;
        }
        int missing = 0;
        for (int a : new int[]{WeaponKit.BLADE, WeaponKit.IAI, WeaponKit.FENCER, WeaponKit.DUAL, WeaponKit.HEAVY, WeaponKit.CRUSHER, WeaponKit.REACH, WeaponKit.LANCE, WeaponKit.CHAIN, WeaponKit.THROWN}) {
            for (int step = 0; step < Math.min(4, WeaponKit.HITS[a]); ++step) {
                missing += poses.contains(WeaponKit.pose(a, step)) || step >= WeaponKit.HITS[a] - 1 ? 0 : 1;
            }
            missing += poses.contains(WeaponKit.pose(a, WeaponKit.P_FINISH)) ? 0 : 1;
        }
        for (int[] p : new int[][]{{WeaponKit.THROWN, WeaponKit.P_THROW}, {WeaponKit.CASTER, WeaponKit.P_CAST}, {WeaponKit.CASTER, WeaponKit.P_FINISH},
                {WeaponKit.BOW, WeaponKit.P_FIRE}, {WeaponKit.GUN, WeaponKit.P_FIRE}, {WeaponKit.GUN, WeaponKit.P_RELOAD}}) {
            missing += poses.contains(WeaponKit.pose(p[0], p[1])) ? 0 : 1;
        }
        r.check(clips >= 80 && bad == 0 && missing == 0, "weapon clips: " + clips + " clips, 20 channels, times 0..1 (" + bad + " malformed), every archetype covered (" + missing + " missing)");
    }
}
