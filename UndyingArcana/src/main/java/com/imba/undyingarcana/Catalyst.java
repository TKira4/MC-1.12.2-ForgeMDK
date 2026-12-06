/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Armory;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.SpellForge;
import com.imba.undyingarcana.Stats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Catalyst {
    public static final int NONE = 0;
    public static final int WAND = 1;
    public static final int STAFF = 2;
    public static final int ORB = 3;
    public static final int SCEPTER = 4;
    public static final int RUNE = 5;
    public static final String[] KIND_NAME = new String[]{"", "Wand", "Staff", "Orb", "Scepter", "Rune Focus"};
    public static final String[] KIND_BONUS = new String[]{"", "Rings form 30% faster; instant spells cost 20% less mana", "+1 magic ring; +30% damage per ring", "+90-280 max mana; mana regenerates 40% faster", "Spells are 25% larger", "+1 rune slot; +4 spell blocks"};
    private static final float[] TIER_MULT = new float[]{1.0f, 1.15f, 1.3f, 1.5f};

    private Catalyst() {
    }

    public static int kind(ItemStack s) {
        SkillCatalog.Info in = SkillCatalog.identify(s);
        if (in == null) {
            return 0;
        }
        switch (in.type) {
            case "m_wand": {
                return 1;
            }
            case "m_staff": {
                return 2;
            }
            case "m_orb": {
                return 3;
            }
            case "m_scepter": {
                return 4;
            }
            case "m_rune": {
                return 5;
            }
        }
        return in.type.startsWith("wand_") ? 1 : 0;
    }

    public static ItemStack held(EntityPlayer p) {
        ItemStack m = p.getHeldItemMainhand();
        if (Catalyst.kind(m) != 0) {
            return m;
        }
        ItemStack o = p.getHeldItemOffhand();
        return Catalyst.kind(o) != 0 ? o : ItemStack.EMPTY;
    }

    public static int heldKind(EntityPlayer p) {
        return Catalyst.kind(Catalyst.held(p));
    }

    public static int element(ItemStack s) {
        SkillCatalog.Info in = SkillCatalog.identify(s);
        if (in != null && in.type.startsWith("wand_")) {
            switch (in.type.substring(5)) {
                case "fire": {
                    return 0;
                }
                case "ice": {
                    return 1;
                }
                case "lightning": {
                    return 2;
                }
                case "earth": {
                    return 4;
                }
                case "necromancy": {
                    return 5;
                }
                case "healing": {
                    return 6;
                }
            }
            return -1;
        }
        return s.hasTagCompound() && s.getTagCompound().hasKey("ua_el") ? s.getTagCompound().getInteger("ua_el") : -1;
    }

    private static float tierMult(ItemStack s) {
        SkillCatalog.Info in = SkillCatalog.identify(s);
        if (in == null) {
            return 1.0f;
        }
        if (!in.legend.isEmpty()) {
            return 1.6f;
        }
        int[] arm = s.getItem().getRegistryName() == null ? null : Armory.parse(s.getItem().getRegistryName().toString());
        return arm == null ? 1.0f : TIER_MULT[Math.max(0, Math.min(3, arm[1]))];
    }

    public static float spellMult(EntityPlayer p, int el) {
        ItemStack c = Catalyst.held(p);
        if (c.isEmpty()) {
            return 0.7f;
        }
        float m = Catalyst.tierMult(c) * (1.0f + 0.04f * (float)Gear.quality(c));
        int a = Catalyst.element(c);
        if (a >= 0 && a == el) {
            m *= 1.15f;
        }
        return m;
    }

    public static int extraRings(EntityPlayer p) {
        return Catalyst.heldKind(p) == 2 ? 1 : 0;
    }

    public static float ringTickMult(EntityPlayer p) {
        return Catalyst.heldKind(p) == 1 ? 0.7f : 1.0f;
    }

    public static float perRing(EntityPlayer p) {
        return Catalyst.heldKind(p) == 2 ? 0.3f : 0.25f;
    }

    public static float sizeMult(EntityPlayer p) {
        return Catalyst.heldKind(p) == 4 ? 1.25f : 1.0f;
    }

    public static int extraMana(EntityPlayer p) {
        ItemStack c = Catalyst.held(p);
        int k = Catalyst.kind(c);
        if (k == 0) {
            return 0;
        }
        int[] arm = c.getItem().getRegistryName() == null ? null : Armory.parse(c.getItem().getRegistryName().toString());
        int tier = arm != null ? Math.max(0, Math.min(3, arm[1])) : 3;
        int[] orbMana = new int[]{90, 140, 200, 280};
        int[] catMana = new int[]{25, 45, 70, 110};
        return k == 3 ? orbMana[tier] : catMana[tier];
    }

    public static float regenMult(EntityPlayer p) {
        return Catalyst.heldKind(p) == 3 ? 1.4f : 1.0f;
    }

    public static int blockMagic(EntityPlayer p) {
        return Stats.stats(p)[1] + (Catalyst.heldKind(p) == 5 ? 32 : 0);
    }

    public static int extraRunes(EntityPlayer p) {
        return Catalyst.heldKind(p) == 5 ? 1 : 0;
    }

    public static int attuned(ItemStack s, EntityPlayer p) {
        int el = Catalyst.element(s);
        if (el >= 0 && Magic.slotOf(p, el) >= 0) {
            return el;
        }
        return Magic.element(p, 0);
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickItem e) {
        if (Catalyst.tryAttune(e.getEntityPlayer(), e.getItemStack())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        if (Catalyst.tryAttune(e.getEntityPlayer(), e.getItemStack())) {
            e.setCanceled(true);
        }
    }

    private static boolean tryAttune(EntityPlayer p, ItemStack s) {
        if (!p.isSneaking() || Catalyst.kind(s) == 0 || !Stats.on(p.world)) {
            return false;
        }
        SkillCatalog.Info in = SkillCatalog.identify(s);
        if (in != null && in.type.startsWith("wand_")) {
            return false;
        }
        if (p.world.isRemote) {
            return true;
        }
        int cur = Catalyst.element(s);
        int next = -1;
        boolean passed = cur < 0;
        int open = Magic.slots(p);
        for (int i = 0; i < 8 && i < open; ++i) {
            int el = Magic.element(p, i);
            if (el < 0) continue;
            if (passed) {
                next = el;
                break;
            }
            if (el != cur) continue;
            passed = true;
        }
        if (!s.hasTagCompound()) {
            s.setTagCompound(new NBTTagCompound());
        }
        s.getTagCompound().setInteger("ua_el", next);
        p.sendStatusMessage(new TextComponentString(next < 0 ? "\u00a77Catalyst attuned to nothing" : "\u00a7dCatalyst attuned to " + Magic.ELEMENT_NAME[next] + " \u00a77(+15% " + Magic.ELEMENT_NAME[next] + " spells)"), true);
        Fx.sound(p, "minecraft:block.enchantment_table.use", 0.6f, 1.5f);
        return true;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void basicBolt(EntityPlayerMP p) {
        SkillCtx c;
        if (!Stats.on(p.world) || p.isDead || p.isSpectator() || Catalyst.kind(p.getHeldItemMainhand()) == 0) {
            return;
        }
        NBTTagCompound d = Stats.data(p);
        long now = p.world.getTotalWorldTime();
        if (now < d.getLong("cat_bolt")) {
            return;
        }
        d.setLong("cat_bolt", now + 10L);
        ItemStack held = p.getHeldItemMainhand();
        SkillCatalog.Info in = SkillCatalog.identify(held);
        boolean innateLegend = in != null && in.type.startsWith("wand_");
        int el = Catalyst.element(held);
        if (!(innateLegend || el >= 0 && Magic.slotOf(p, el) >= 0)) {
            el = Magic.element(p, 0);
        }
        if (el < 0) {
            p.sendStatusMessage(new TextComponentString("\u00a77Learn an element in the Grimoire (Shift+V) to fire bolts."), true);
            return;
        }
        Magic.Spell sp = new Magic.Spell();
        sp.shape = 0;
        SkillServer.preview = true;
        try {
            c = innateLegend ? Magic.prepareRawEl(p, 0, sp, el) : Magic.prepareEl(p, 0, sp, el, -1);
        }
        finally {
            SkillServer.preview = false;
        }
        if (c == null) {
            return;
        }
        c.dmgMult *= 0.35f;
        c.size *= 0.6f;
        Fx.swing(p, EnumHand.MAIN_HAND);
        SpellForge.castShape(c, sp, "", null, null, null);
    }
}

