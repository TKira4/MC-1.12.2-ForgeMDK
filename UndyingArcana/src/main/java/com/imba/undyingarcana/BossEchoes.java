package com.imba.undyingarcana;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Boss Echoes System:
 * Defeating any of the 12 Bestiary Bosses automatically unlocks their spectral Boss Echo
 * (1 kill = Tier I, 3 kills = Tier II, 6 kills = Tier III Sovereign).
 * Use the Echo Vessel item (Right-Click to summon for 60 Mana, Shift+Right-Click or Bestiary to switch).
 * Max 1 active Boss Echo per player at a time.
 */
public final class BossEchoes {
    public static Item ECHO_VESSEL;
    private static final String K_BOUND = "ua_echo_boss";
    private static final String K_CD = "ua_echo_cd";
    private static final float MANA_COST = 60.0f;

    /** Duration (ticks), HP ratio of boss baseHp, damage mult, cooldown (ticks) indexed by tier-1 (0..2). */
    public static final int[] DURATION_TICKS = {500, 640, 800};       // 25s, 32s, 40s
    public static final float[] HP_MULT = {0.45f, 0.65f, 0.85f};
    public static final float[] DMG_MULT = {1.00f, 1.30f, 1.55f};
    public static final int[] COOLDOWN_TICKS = {1500, 1360, 1200};    // 75s, 68s, 60s
    public static final String[] TIER_ROMAN = {"I", "II", "III"};

    private static final Map<UUID, EntityBossEcho> ACTIVE = new HashMap<UUID, EntityBossEcho>();

    private BossEchoes() {
    }

    public static void register(List<Item> all) {
        ECHO_VESSEL = new EchoVesselItem();
        ECHO_VESSEL.setRegistryName("undyingarcana", "echo_vessel");
        ECHO_VESSEL.setUnlocalizedName("undyingarcana.echo_vessel");
        ECHO_VESSEL.setCreativeTab(UndyingArcana.TAB);
        ECHO_VESSEL.setMaxStackSize(1);
        all.add(ECHO_VESSEL);
    }

    public static int tierForKills(int kills) {
        if (kills >= 6) return 3;
        if (kills >= 3) return 2;
        if (kills >= 1) return 1;
        return 0;
    }

    public static int tierOf(EntityPlayer p, String bossId) {
        if (p == null || bossId == null || bossId.isEmpty() || BossBestiary.byId(bossId) == null) {
            return 0;
        }
        int t = tierForKills(BossBestiary.kills(p, bossId));
        if (t == 0 && p.capabilities.isCreativeMode) {
            return 3;
        }
        return t;
    }

    public static String boundBoss(EntityPlayer p) {
        if (p == null) {
            return "";
        }
        String saved = Stats.data(p).getString(K_BOUND);
        if (!saved.isEmpty() && tierOf(p, saved) > 0) {
            return saved;
        }
        for (BossBestiary.Entry e : BossBestiary.ALL) {
            if (tierOf(p, e.id) > 0) {
                return e.id;
            }
        }
        return "";
    }

    private static void stampVessels(EntityPlayer p, String bossId, int tier) {
        for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
            ItemStack st = p.inventory.getStackInSlot(i);
            if (!st.isEmpty() && st.getItem() == ECHO_VESSEL) {
                NBTTagCompound tag = st.hasTagCompound() ? st.getTagCompound() : new NBTTagCompound();
                tag.setString("ua_echo_id", bossId);
                tag.setByte("ua_echo_tier", (byte) tier);
                st.setTagCompound(tag);
            }
        }
    }

    public static void bind(EntityPlayerMP p, String bossId) {
        if (p == null || bossId == null || bossId.isEmpty()) {
            return;
        }
        BossBestiary.Entry e = BossBestiary.byId(bossId);
        int tier = tierOf(p, bossId);
        if (e == null || tier <= 0) {
            p.sendStatusMessage(new TextComponentString("\u00a7cDefeat " + (e != null ? e.name : bossId) + " at least once to unlock its Echo!"), true);
            return;
        }
        Stats.data(p).setString(K_BOUND, e.id);
        stampVessels(p, e.id, tier);
        BossBestiary.sync(p);
        Fx.sound(p, "minecraft:block.enchantment_table.use", 0.7f, 1.35f);
        p.sendStatusMessage(new TextComponentString("\u00a7b\u2726 Echo Vessel bound to \u00a7f" + e.name + " \u00a77(Tier " + TIER_ROMAN[tier - 1] + ")"), true);
    }

    public static void cycle(EntityPlayerMP p) {
        if (p == null) {
            return;
        }
        String cur = boundBoss(p);
        int startIdx = -1;
        for (int i = 0; i < BossBestiary.ALL.size(); ++i) {
            if (BossBestiary.ALL.get(i).id.equals(cur)) {
                startIdx = i;
                break;
            }
        }
        for (int step = 1; step <= BossBestiary.ALL.size(); ++step) {
            BossBestiary.Entry cand = BossBestiary.ALL.get((startIdx + step + BossBestiary.ALL.size()) % BossBestiary.ALL.size());
            if (tierOf(p, cand.id) > 0) {
                bind(p, cand.id);
                return;
            }
        }
        p.sendStatusMessage(new TextComponentString("\u00a7cNo Boss Echoes unlocked yet! Defeat any Boss to record its Echo."), true);
    }

    public static void summon(EntityPlayerMP p) {
        if (p == null || p.world.isRemote || !Stats.on(p.world)) {
            return;
        }
        String bossId = boundBoss(p);
        BossBestiary.Entry entry = BossBestiary.byId(bossId);
        int tier = tierOf(p, bossId);
        if (entry == null || tier <= 0) {
            p.sendStatusMessage(new TextComponentString("\u00a7cNo Boss Echoes unlocked yet! Slay any Boss in the Bestiary first."), true);
            return;
        }
        boolean free = p.capabilities.isCreativeMode;
        long now = p.world.getTotalWorldTime();
        long cdUntil = Stats.data(p).getLong(K_CD);
        if (!free && now < cdUntil) {
            long sec = (cdUntil - now + 19L) / 20L;
            p.sendStatusMessage(new TextComponentString("\u00a77Echo Vessel recharging: \u00a7b" + sec + "s"), true);
            return;
        }
        if (!free && Power.mana(p) < MANA_COST) {
            p.sendStatusMessage(new TextComponentString("\u00a7cNeed " + (int) MANA_COST + " Mana to summon a Boss Echo!"), true);
            return;
        }

        // Enforce strictly 1 active Boss Echo per player
        EntityBossEcho prev = ACTIVE.get(p.getUniqueID());
        if (prev != null && !prev.isDead) {
            prev.vanish();
        }

        if (!free) {
            Power.setMana(p, Power.mana(p) - MANA_COST);
            Stats.data(p).setLong(K_CD, now + COOLDOWN_TICKS[tier - 1]);
            Power.sync(p, true);
        }
        stampVessels(p, entry.id, tier);

        Vec3d look = p.getLookVec();
        double sx = p.posX + look.x * 2.2;
        double sz = p.posZ + look.z * 2.2;
        double sy = p.posY + 0.2;
        EntityBossEcho echo = new EntityBossEcho(p.world);
        echo.configure(p, entry, tier);
        echo.setLocationAndAngles(sx, sy, sz, p.rotationYaw, 0.0f);
        p.world.spawnEntity(echo);
        ACTIVE.put(p.getUniqueID(), echo);

        Fx.sendFar(p.world, Fx.v(Fx.PILLAR, 1), entry.element, sx, sy, sz, 0.0, 1.0, 0.0, 2.2, 1.4, 14, -1, 56.0);
        Fx.sound(p.world, sx, sy, sz, "minecraft:entity.evocation_illager.cast_spell", 0.9f, 1.15f);
        int durSec = DURATION_TICKS[tier - 1] / 20;
        p.sendStatusMessage(new TextComponentString("\u00a7b\u2726 Boss Echo Summoned: \u00a7f" + entry.name
                + " \u00a77(Tier " + TIER_ROMAN[tier - 1] + " \u00b7 " + durSec + "s)"), true);
    }

    static void clearActive(UUID owner, EntityBossEcho echo) {
        if (owner != null && ACTIVE.get(owner) == echo) {
            ACTIVE.remove(owner);
        }
    }

    public static final class EchoVesselItem extends Item {
        @Override
        public boolean hasEffect(ItemStack stack) {
            return true;
        }

        @Override
        public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand) {
            ItemStack s = p.getHeldItem(hand);
            if (!w.isRemote && p instanceof EntityPlayerMP) {
                if (p.isSneaking()) {
                    BossEchoes.cycle((EntityPlayerMP) p);
                } else {
                    BossEchoes.summon((EntityPlayerMP) p);
                }
            }
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, s);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, @Nullable World w, List<String> tip, ITooltipFlag flag) {
            String bound = s.hasTagCompound() ? s.getTagCompound().getString("ua_echo_id") : "";
            if (bound.isEmpty()) {
                bound = GuiBestiary.boundEcho();
            }
            BossBestiary.Entry e = BossBestiary.byId(bound);
            if (e != null) {
                int kills = GuiBestiary.kills(e.id);
                int tier = Math.max(1, s.hasTagCompound() ? s.getTagCompound().getByte("ua_echo_tier") : BossEchoes.tierForKills(kills));
                tip.add("\u00a7bBound Echo: \u00a7f" + e.name + " \u00a76(Tier " + TIER_ROMAN[Math.min(2, tier - 1)] + ")");
                tip.add("\u00a77Duration: \u00a7e" + (DURATION_TICKS[Math.min(2, tier - 1)] / 20) + "s  \u00a77CD: \u00a7e" + (COOLDOWN_TICKS[Math.min(2, tier - 1)] / 20) + "s  \u00a7b60 Mana");
            } else {
                tip.add("\u00a77Bound Echo: \u00a78None (Defeat any Boss to unlock)");
            }
            tip.add("\u00a7eRight-Click: \u00a77Summon spectral Boss Echo (max 1 active)");
            tip.add("\u00a7eShift + Right-Click: \u00a77Cycle unlocked Bosses (or bind in Bestiary)");
            tip.add("\u00a78Tiers auto-upgrade at 1 / 3 / 6 Bestiary kills.");
        }
    }
}
