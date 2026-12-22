package com.imba.undyingarcana;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * One-time chat tips when something new turns up: unspent stat points, the first gem, relic shard, Grimoire, Gate Key,
 * Echo Vessel or Abyssal Key, level 16, weapon mastery 3 and 10. The first steps of a new character are the Tutorial.
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public final class Onboarding {
    private static final String TAG_FLAGS = "ua_ob_flags";
    private static final int F_WELCOME = 1 << 0;
    private static final int F_STATS   = 1 << 1;
    private static final int F_GEM     = 1 << 2;
    private static final int F_SHARD   = 1 << 3;
    private static final int F_GRIM    = 1 << 4;
    private static final int F_BUILD16 = 1 << 5;
    private static final int F_WPN3    = 1 << 6;
    private static final int F_WPN10   = 1 << 7;
    private static final int F_ECHO    = 1 << 8;
    private static final int F_ABYSS   = 1 << 9;
    private static final int F_GATEKEY = 1 << 10;

    private Onboarding() {
    }

    private static NBTTagCompound pp(EntityPlayer p) {
        NBTTagCompound root = p.getEntityData();
        if (!root.hasKey("PlayerPersisted")) {
            root.setTag("PlayerPersisted", new NBTTagCompound());
        }
        return root.getCompoundTag("PlayerPersisted");
    }

    private static boolean trigger(EntityPlayerMP p, int bit) {
        NBTTagCompound d = pp(p);
        int flags = d.getInteger(TAG_FLAGS);
        if ((flags & bit) != 0) {
            return false;
        }
        d.setInteger(TAG_FLAGS, flags | bit);
        return true;
    }

    public static void onLogin(EntityPlayerMP p) {
        if (!Stats.on(p.world)) {
            return;
        }
        Tutorial.onLogin(p, trigger(p, F_WELCOME));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || !(e.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) e.player;
        if (p.ticksExisted % 50 != 23 || !Stats.on(p.world)) {
            return;
        }
        int lvl = Stats.level(p);
        int unspent = Stats.unspent(p);
        if (lvl >= 2 && unspent >= 2 && !Tutorial.active(p) && !Tutorial.done(p, Tutorial.STATS) && trigger(p, F_STATS)) {
            p.sendMessage(new TextComponentString("\u00a76[Tip] \u00a7fYou have \u00a7e" + unspent + " Stat Points\u00a7f! Press \u00a7b[K]\u00a7f to power up \u00a7a(free refunds until Lv 16)\u00a7f."));
        }
        if (lvl >= 16 && trigger(p, F_BUILD16)) {
            p.sendMessage(new TextComponentString("\u00a76\u00a7l[Milestone] \u00a7fLevel 16 reached! Open \u00a7b[K]\u00a7f to check your \u00a7eClass Build\u00a7f and Signature Passive."));
        }
        ItemStack held = p.getHeldItemMainhand();
        if (!held.isEmpty() && WeaponLevel.levelable(held)) {
            int wlv = WeaponLevel.level(held);
            if (wlv >= 3 && trigger(p, F_WPN3)) {
                p.sendMessage(new TextComponentString("\u00a76[Tip] \u00a7fYour weapon reached \u00a7eLv " + wlv + "\u00a7f! Hold it and press \u00a7b[J]\u00a7f to pick a permanent Weapon Talent."));
            }
            if (wlv >= 10 && trigger(p, F_WPN10)) {
                p.sendMessage(new TextComponentString("\u00a7d\u00a7l[Domain Unlocked!] \u00a7fHold your Lv 10 weapon and press \u00a7b[Y]\u00a7f for \u00a7dDomain Expansion\u00a7f — press \u00a7b[Y]\u00a7f again inside for its \u00a76Ultimate\u00a7f!"));
            }
        }
        // Lightweight inventory milestone checks (first Uncut Gem, Relic Shard, Grimoire, Gate Key, Echo Vessel, Abyssal Key)
        NBTTagCompound d = pp(p);
        int flags = d.getInteger(TAG_FLAGS);
        int invMask = F_GEM | F_SHARD | F_GRIM | F_ECHO | F_ABYSS | F_GATEKEY;
        if ((flags & invMask) != invMask) {
            for (int i = 0; i < p.inventory.mainInventory.size(); ++i) {
                ItemStack s = p.inventory.mainInventory.get(i);
                if (s.isEmpty() || s.getItem().getRegistryName() == null) continue;
                if (!"undyingarcana".equals(s.getItem().getRegistryName().getResourceDomain())) continue;
                String path = s.getItem().getRegistryName().getResourcePath();
                if (path.startsWith("gem_") && trigger(p, F_GEM)) {
                    p.sendMessage(new TextComponentString("\u00a76[Tip] \u00a7fFound an \u00a7dUncut Gem\u00a7f! Keep it for a \u00a7eJeweler's Bench \u00a77(Mid-game: Gold + Diamond + Table)\u00a7f to cut & socket into Rare+ gear."));
                } else if ("relic_shard".equals(path) && trigger(p, F_SHARD)) {
                    p.sendMessage(new TextComponentString("\u00a76[Tip] \u00a7fFound a \u00a7dRelic Shard\u00a7f! Save them for Boss Sigils, Weapon Breakthrough, and the \u00a7eRelic Altar\u00a7f."));
                } else if ("grimoire".equals(path) && trigger(p, F_GRIM)) {
                    p.sendMessage(new TextComponentString("\u00a76[Tip] \u00a7fHold your \u00a7dGrimoire\u00a7f once to bind it, then press \u00a7b[Shift+V]\u00a7f anywhere to weave spells! Tap \u00a7b[V]\u00a7f to cast."));
                } else if ("gate_key".equals(path) && trigger(p, F_GATEKEY)) {
                    p.sendMessage(new TextComponentString("\u00a7b[Tip] \u00a7fRight-click a \u00a7eGate Key\u00a7f on open flat ground to open a private Dimensional Gate (dying inside keeps your inventory!)."));
                } else if ("echo_vessel".equals(path) && trigger(p, F_ECHO)) {
                    p.sendMessage(new TextComponentString("\u00a7d[Tip] \u00a7fGot an \u00a7eEcho Vessel\u00a7f! Slay any Bestiary Boss to unlock its spectral Echo, then Right-Click to summon or Shift+Right-Click to swap."));
                } else if ("abyssal_key".equals(path) && trigger(p, F_ABYSS)) {
                    p.sendMessage(new TextComponentString("\u00a75[Tip] \u00a7fGot an \u00a7eAbyssal Key\u00a7f! Right-Click in the Overworld to climb the Endless Abyssal Tower (checkpoints every 5 floors!)."));
                }
            }
        }
    }
}
