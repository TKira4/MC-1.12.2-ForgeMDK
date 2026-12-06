/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.apache.logging.log4j.LogManager
 *  org.apache.logging.log4j.Logger
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntityUAZombie;
import com.imba.undyingarcana.Pierce;
import com.imba.undyingarcana.Stats;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class DamageMeter {
    private static final Logger LOG = LogManager.getLogger((String)"undyingarcana-dps");
    private static final int MAX_TICKS = 2400;
    static String current;
    private static final Map<UUID, Session> SESSIONS;
    private static final Map<UUID, Long> INSPECT_CD;

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID id = e.player.getUniqueID();
        SESSIONS.remove(id);
        INSPECT_CD.remove(id);
    }

    private DamageMeter() {
    }

    private static String category(DamageSource s) {
        if (current != null) {
            return "Skill: " + current;
        }
        String type = s.getDamageType();
        if (type.contains("wizardry") || s.isMagicDamage()) {
            return "Spells";
        }
        if (s.isProjectile()) {
            return "Arrows / bullets";
        }
        if ("player".equals(type)) {
            return "Melee";
        }
        return "Other (" + type + ")";
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent e) {
        if (SESSIONS.isEmpty() || e.getEntityLiving().world.isRemote) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        if (!(src instanceof EntityPlayerMP) || e.getEntityLiving() == src) {
            return;
        }
        Session s = SESSIONS.get(src.getUniqueID());
        if (s == null) {
            return;
        }
        float amount = Math.min(e.getAmount(), e.getEntityLiving().getHealth() + e.getEntityLiving().getAbsorptionAmount());
        float[] v = s.parts.computeIfAbsent(DamageMeter.category(e.getSource()), k -> new float[2]);
        v[0] = v[0] + Math.max(0.0f, amount);
        v[1] = v[1] + 1.0f;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || SESSIONS.isEmpty()) {
            return;
        }
        Session s = SESSIONS.get(e.player.getUniqueID());
        if (s != null && e.player.world.getTotalWorldTime() - s.start >= 2400L) {
            DamageMeter.report((EntityPlayerMP)e.player);
        }
    }

    private static void report(EntityPlayerMP p) {
        Session s = SESSIONS.remove(p.getUniqueID());
        if (s == null) {
            return;
        }
        float secs = Math.max(1.0f, (float)(p.world.getTotalWorldTime() - s.start) / 20.0f);
        float total = 0.0f;
        for (float[] v : s.parts.values()) {
            total += v[0];
        }
        ArrayList<Map.Entry<String, float[]>> rows = new ArrayList<Map.Entry<String, float[]>>(s.parts.entrySet());
        rows.sort((a, b) -> Float.compare(((float[])b.getValue())[0], ((float[])a.getValue())[0]));
        String cls = Stats.className(p);
        String head = String.format("[DPS] %s (%s) %.0fs: total %.0f, %.1f/s", p.getName(), cls, Float.valueOf(secs), Float.valueOf(total), Float.valueOf(total / secs));
        p.sendMessage(new TextComponentString("\u00a76" + head));
        LOG.info(head);
        for (Map.Entry entry : rows) {
            float d = ((float[])entry.getValue())[0];
            String line = String.format("  %s: %.0f (%.1f/s, %d hits, %.0f%%)", entry.getKey(), Float.valueOf(d), Float.valueOf(d / secs), (int)((float[])entry.getValue())[1], Float.valueOf(total > 0.0f ? d * 100.0f / total : 0.0f));
            p.sendMessage(new TextComponentString("\u00a77" + line));
            LOG.info("[DPS] " + p.getName() + line);
        }
    }

    private static void inspect(EntityPlayerMP p) {
        boolean isOp = p.canUseCommand(2, "dps");
        long now = p.world.getTotalWorldTime();
        Long last = INSPECT_CD.get(p.getUniqueID());
        if (!isOp && last != null && now - last < 60L) {
            p.sendStatusMessage(new TextComponentString("\u00a77[Inspect] Wait a moment before inspecting again."), true);
            return;
        }
        INSPECT_CD.put(p.getUniqueID(), now);
        Vec3d eye = p.getPositionEyes(1.0f);
        Vec3d look = p.getLookVec();
        Vec3d end = eye.add(look.scale(32.0));
        EntityLivingBase best = null;
        double bd = 33.0;
        for (Entity e : p.world.getEntitiesWithinAABBExcludingEntity(p, p.getEntityBoundingBox().expand(look.x * 32.0, look.y * 32.0, look.z * 32.0).grow(1.0))) {
            Object r;
            if (!(e instanceof EntityLivingBase) || e instanceof EntityPlayer && !isOp || (r = e.getEntityBoundingBox().grow(0.3).calculateIntercept(eye, end)) == null || !(eye.distanceTo(((RayTraceResult)r).hitVec) < bd)) continue;
            bd = eye.distanceTo(((RayTraceResult)r).hitVec);
            best = (EntityLivingBase)e;
        }
        if (best == null) {
            p.sendMessage(new TextComponentString("\u00a77[Inspect] Look at a mob within 32 blocks."));
            return;
        }
        EntityLivingBase t = best;
        StringBuilder fx = new StringBuilder();
        for (PotionEffect pe : t.getActivePotionEffects()) {
            fx.append(String.valueOf(pe.getPotion().getRegistryName())).append(' ').append(pe.getAmplifier() + 1).append(", ");
        }
        NBTTagCompound nbt = new NBTTagCompound();
        t.writeToNBT(nbt);
        StringBuilder mods = new StringBuilder();
        for (String k : nbt.getKeySet()) {
            String lk = k.toLowerCase();
            if (!lk.contains("champion") && !lk.contains("infernal") && !lk.contains("rough") && !lk.contains("forgecaps")) continue;
            mods.append(k).append(' ');
        }
        String[] lines = new String[]{String.format("\u00a76[Inspect] %s \u00a77(%s)", t.getName(), EntityList.getKey((Entity)t)), String.format("  Health %.0f / %.0f, Armor %d, Toughness %.1f", Float.valueOf(t.getHealth()), Float.valueOf(t.getMaxHealth()), t.getTotalArmorValue(), t.getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS).getAttributeValue()), "  Effects: " + (fx.length() == 0 ? "none" : fx.toString()), "  Mod data: " + (mods.length() == 0 ? "none" : mods.toString()) + " | Tags: " + t.getTags(), String.format("  Sunder %d, Hex %d | your Armor Pierce %.0f%%, Spell Pierce %.0f%%", Pierce.sunder(t, now), Pierce.hex(t, now), Float.valueOf(Pierce.armorPierce(p) * 100.0f), Float.valueOf(Pierce.spellPierce(p) * 100.0f))};
        if (t instanceof EntityUAZombie) {
            EntityUAZombie z = (EntityUAZombie)t;
            lines = Arrays.copyOf(lines, lines.length + 1);
            lines[lines.length - 1] = String.format("  Zombie %s, week %d, magic resist %.0f%%%s", z.type().display(), EntityUAZombie.week(p.world), Float.valueOf(z.magicResist() * 100.0f), z.isElite() ? ", elite" : "");
        }
        for (String l : lines) {
            p.sendMessage(new TextComponentString(l));
            if (!isOp) continue;
            LOG.info(l.replaceAll("\u00a7.", ""));
        }
    }

    static {
        SESSIONS = new HashMap<UUID, Session>();
        INSPECT_CD = new HashMap<UUID, Long>();
    }

    public static final class Command
    extends CommandBase {
        public String getName() {
            return "dps";
        }

        public String getUsage(ICommandSender sender) {
            return "/dps - start, then /dps again to stop and show your damage per second; /dps inspect - what the mob you look at resists";
        }

        public int getRequiredPermissionLevel() {
            return 0;
        }

        public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
            return true;
        }

        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            if (!(sender instanceof EntityPlayerMP)) {
                return;
            }
            EntityPlayerMP p = (EntityPlayerMP)sender;
            if (args.length > 0 && "inspect".equalsIgnoreCase(args[0])) {
                DamageMeter.inspect(p);
                return;
            }
            if (SESSIONS.containsKey(p.getUniqueID())) {
                DamageMeter.report(p);
                return;
            }
            SESSIONS.put(p.getUniqueID(), new Session(p.world.getTotalWorldTime()));
            p.sendMessage(new TextComponentString("\u00a76[DPS] \u00a77Meter started. Fight for a minute, then type /dps again (stops by itself after 2 min)."));
        }
    }

    private static final class Session {
        final long start;
        final Map<String, float[]> parts = new LinkedHashMap<String, float[]>();

        Session(long start) {
            this.start = start;
        }
    }
}

