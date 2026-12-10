/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Builds;
import com.imba.undyingarcana.Coins;
import com.imba.undyingarcana.DamageMeter;
import com.imba.undyingarcana.Econ;
import com.imba.undyingarcana.EntityLSBoss;
import com.imba.undyingarcana.EntityUAZombie;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Gear;
import com.imba.undyingarcana.Martial;
import com.imba.undyingarcana.PackSystems;
import com.imba.undyingarcana.Pierce;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.Signatures;
import com.imba.undyingarcana.SkillCatalog;
import com.imba.undyingarcana.SkillCtx;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SpellArts;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class Stats {
    public static final String RULE = "uaBuilds";
    public static final String RULE_XP = "uaXpRate";
    private static final UUID HEALTH_ID = UUID.fromString("6f1d2c0e-6a8b-4b4e-9d61-5a0c1f3b7e21");
    private static final UUID KB_ID = UUID.fromString("0b7e5a34-1c9d-4f2a-8e63-2d4c9b1a6f58");
    private static final UUID SPEED_ID = UUID.fromString("3c51e0a2-7d4b-4c19-b8e2-91f0d6a4c7b3");
    private static final UUID ARMOR_ID = UUID.fromString("a7e2c4d1-5b38-4f6a-9c0e-2b1d8f4e6a95");
    private static final UUID TOUGH_ID = UUID.fromString("e4b9d0c3-2a71-4e58-8f16-7c3a5d9b0e24");
    private static final UUID LUCK_ID = UUID.fromString("5f0a8c6e-9d23-4b17-a4e5-0c8b2f7d1e36");
    private static final Set<UUID> DIRTY = new HashSet<UUID>();
    private static final String[] STAT_KEY = new String[Builds.COUNT];

    private Stats() {
    }

    public static boolean on(World w) {
        GameRules r = w.getGameRules();
        return r.hasRule(RULE) && r.getBoolean(RULE);
    }

    static NBTTagCompound data(EntityPlayer p) {
        NBTTagCompound pp;
        NBTTagCompound root = p.getEntityData();
        if (!root.hasKey("PlayerPersisted")) {
            root.setTag("PlayerPersisted", new NBTTagCompound());
        }
        if (!(pp = root.getCompoundTag("PlayerPersisted")).hasKey("ua_stats")) {
            NBTTagCompound s = new NBTTagCompound();
            s.setInteger("lvl", 1);
            pp.setTag("ua_stats", s);
        }
        return pp.getCompoundTag("ua_stats");
    }

    public static int level(EntityPlayer p) {
        return Math.max(1, Stats.data(p).getInteger("lvl"));
    }

    public static int xp(EntityPlayer p) {
        return Stats.data(p).getInteger("xp");
    }

    public static int[] stats(EntityPlayer p) {
        NBTTagCompound d = Stats.data(p);
        int[] s = new int[Builds.COUNT];
        for (int i = 0; i < s.length; ++i) {
            s[i] = d.getInteger(STAT_KEY[i]);
        }
        return s;
    }

    public static int unspent(EntityPlayer p) {
        int used = 0;
        for (int v : Stats.stats(p)) {
            used += v;
        }
        return Builds.points(Stats.level(p)) - used;
    }

    public static int build(EntityPlayer p) {
        return Builds.build(Stats.level(p), Stats.stats(p));
    }

    public static boolean isMage(EntityPlayer p) {
        return Stats.on(p.world) ? Builds.uses(Stats.build(p), 1) : "mage".equals(p.getEntityData().getString("za_class"));
    }

    public static boolean isWarrior(EntityPlayer p) {
        return Stats.on(p.world) ? Builds.uses(Stats.build(p), 3) : "warrior".equals(p.getEntityData().getString("za_class"));
    }

    public static boolean isRanger(EntityPlayer p) {
        return Stats.on(p.world) ? Builds.uses(Stats.build(p), 3) || Builds.uses(Stats.build(p), 4) : "ranger".equals(p.getEntityData().getString("za_class"));
    }

    public static boolean isClass(EntityPlayer p, String cls) {
        switch (cls) {
            case "mage": {
                return Stats.isMage(p);
            }
            case "warrior": {
                return Stats.isWarrior(p);
            }
            case "ranger": {
                return Stats.isRanger(p);
            }
        }
        return cls.equals(p.getEntityData().getString("za_class"));
    }

    public static String className(EntityPlayer p) {
        if (Stats.on(p.world)) {
            return Builds.NAME[Stats.build(p)];
        }
        String c = p.getEntityData().getString("za_class");
        return c.isEmpty() ? "no class" : c;
    }

    public static int rank(EntityPlayer p, char kind) {
        if (!Stats.on(p.world)) {
            NBTTagCompound d = p.getEntityData();
            return kind == 'r' ? d.getInteger("za_rrank") : (kind == 'm' ? d.getInteger("za_mrank") : d.getInteger("za_wrank"));
        }
        return Builds.rank(Stats.stats(p)[kind == 'm' ? 1 : 3]);
    }

    public static int skillLevel(EntityPlayer p, SkillCatalog.Info in) {
        if (!Stats.on(p.world)) {
            NBTTagCompound d = p.getEntityData();
            String k = in.isRanged() ? "za_lv_arc" : (in.isWand() ? "za_lv_mag" : "za_lv_atk");
            return Math.max(1, d.getInteger(k));
        }
        return Builds.skillLevel(Stats.stats(p)[in.type.startsWith("form_") ? 7 : (in.isWand() ? 1 : ("fist".equals(in.family) ? 2 : 3))]);
    }

    public static void skillBonus(SkillCtx c) {
        Signatures.onSkill(c);
        Gear.onSkill(c);
        Power.onSkill(c);
        Forms.onSkill(c);
    }

    public static boolean imbues(EntityPlayer p) {
        int b = Stats.build(p);
        return b == 15;
    }

    public static void addXp(EntityPlayer p, int amount) {
        if (amount <= 0 || !Stats.on(p.world)) {
            return;
        }
        NBTTagCompound d = Stats.data(p);
        amount = Math.round((float)amount * (1.0f + 0.01f * (float)Stats.stats(p)[6]) * (Econ.blessed(p.world, 0) ? 1.25f : 1.0f) * RelicFx.mult(p, RelicFx.XP));
        int lvl = Stats.level(p);
        int xp = d.getInteger("xp") + amount;
        int gained = 0;
        while (lvl < 100 && xp >= Builds.need(lvl)) {
            xp -= Builds.need(lvl);
            ++lvl;
            ++gained;
        }
        if (lvl >= 100) {
            xp = 0;
        }
        d.setInteger("lvl", lvl);
        d.setInteger("xp", xp);
        if (gained > 0) {
            p.sendMessage(new TextComponentString("\u00a7e\u00a7lLevel " + lvl + "! \u00a77+" + 2 * gained + " stat points. Press \u00a7fK\u00a77 to spend them."));
            Fx.sound(p.world, p.posX, p.posY, p.posZ, "minecraft:entity.player.levelup", 1.0f, 0.8f);
            Fx.at(p.world, 20, 12, p.posX, p.posY + 1.0, p.posZ, 1.2);
            if (lvl == 16) {
                p.sendMessage(new TextComponentString("\u00a76Your build now counts. Changing it from here needs a Scroll of Rebirth."));
            }
        }
        DIRTY.add(p.getUniqueID());
    }

    public static int respecCost(int level) {
        return 5 * level;
    }

    public static boolean hasRebirthScroll(EntityPlayer p) {
        return !Stats.findScroll(p).isEmpty();
    }

    public static void act(EntityPlayerMP p, int op, int stat, int amount) {
        if (!Stats.on(p.world)) {
            return;
        }
        if (op == 3 || op == 4) {
            if (op == 4) {
                Martial.quickSwitch(p, stat);
            }
            SkillNet.NET.sendTo(new SkillNet.MsgMartial(Martial.view(p)), p);
            return;
        }
        NBTTagCompound d = Stats.data(p);
        if (op == 2) {
            int spent = 0;
            for (int i = 0; i < Builds.COUNT; ++i) {
                spent += d.getInteger("s" + i);
            }
            if (spent <= 0) {
                p.sendMessage(new TextComponentString("\u00a77You have no stat points to refund."));
                return;
            }
            ItemStack scroll = Stats.findScroll(p);
            if (Stats.level(p) >= 16) {
                if (!scroll.isEmpty()) {
                    if (!p.capabilities.isCreativeMode) {
                        scroll.shrink(1);
                    }
                } else if (!p.capabilities.isCreativeMode && !Coins.spend(p, Stats.respecCost(Stats.level(p)))) {
                    p.sendMessage(new TextComponentString("\u00a7cRespec needs a Scroll of Rebirth or " + Stats.respecCost(Stats.level(p)) + " Soul Coins."));
                    return;
                }
            }
            for (int i = 0; i < Builds.COUNT; ++i) {
                d.setInteger("s" + i, 0);
            }
            p.sendMessage(new TextComponentString("\u00a7dYour stat points are free to spend again."));
            Fx.at(p.world, 18, 8, p.posX, p.posY + 1.0, p.posZ, 1.0);
        } else if (stat >= 0 && stat < Builds.COUNT) {
            int n = Math.max(1, Math.min(10, amount));
            if (op == 0) {
                if ((n = Math.max(0, Math.min(n, Stats.unspent(p)))) > 0) {
                    d.setInteger("s" + stat, d.getInteger("s" + stat) + n);
                }
            } else if (op == 1 && Stats.level(p) < 16) {
                d.setInteger("s" + stat, Math.max(0, d.getInteger("s" + stat) - n));
            }
        }
        Stats.apply(p);
        Stats.sync(p);
    }

    private static ItemStack findScroll(EntityPlayer p) {
        for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
            ItemStack s = p.inventory.getStackInSlot(i);
            if (s.isEmpty() || s.getItem().getRegistryName() == null || !"scroll_rebirth".equals(s.getItem().getRegistryName().getResourcePath())) continue;
            return s;
        }
        return ItemStack.EMPTY;
    }

    public static void apply(EntityPlayerMP p) {
        boolean on = Stats.on(p.world);
        int[] s = Stats.stats(p);
        int b = Stats.build(p);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH), HEALTH_ID, "UA Vitality", on ? 0.5 * (double)s[0] : 0.0);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE), KB_ID, "UA build", !on ? 0.0 : (b == 9 ? 1.0 : (b == 6 ? 0.5 : 0.0)));
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED), SPEED_ID, "UA Agility", on ? 0.004 * (double)s[4] : 0.0, 1);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.ARMOR), ARMOR_ID, "UA Defense", on ? 0.15 * (double)s[5] : 0.0);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.ARMOR_TOUGHNESS), TOUGH_ID, "UA Defense", on ? 0.05 * (double)s[5] : 0.0);
        Stats.setModifier(p.getEntityAttribute(SharedMonsterAttributes.LUCK), LUCK_ID, "UA Luck", on ? 0.05 * (double)s[6] : 0.0);
        if (p.getHealth() > p.getMaxHealth()) {
            p.setHealth(p.getMaxHealth());
        }
        if (on) {
            int[][] map;
            Stats.team(p, b);
            String cls = "";
            int best = 0;
            for (int[] m : map = new int[][]{{3, 0}, {4, 1}, {1, 2}}) {
                if (!Builds.uses(b, m[0]) || s[m[0]] <= best) continue;
                best = s[m[0]];
                cls = (new String[]{"warrior", "ranger", "mage"})[m[1]];
            }
            if (cls.isEmpty()) {
                p.getEntityData().removeTag("za_class");
            } else {
                p.getEntityData().setString("za_class", cls);
            }
        }
    }

    private static void setModifier(IAttributeInstance a, UUID id, String name, double v) {
        Stats.setModifier(a, id, name, v, 0);
    }

    static void setModifier(IAttributeInstance a, UUID id, String name, double v, int op) {
        if (a == null) {
            return;
        }
        AttributeModifier m = a.getModifier(id);
        if (m != null && m.getAmount() == v) {
            return;
        }
        if (m != null) {
            a.removeModifier(m);
        }
        if (v != 0.0) {
            a.applyModifier(new AttributeModifier(id, name, v, op));
        }
    }

    private static TextFormatting teamColor(int b) {
        char c = Builds.COLOR[b].charAt(1);
        for (TextFormatting f : TextFormatting.values()) {
            if (!f.isColor() || f.toString().charAt(1) != c) continue;
            return f;
        }
        return TextFormatting.WHITE;
    }

    private static void team(EntityPlayerMP p, int b) {
        Scoreboard sb = p.getServerWorld().getScoreboard();
        ScorePlayerTeam cur = sb.getPlayersTeam(p.getName());
        if (b == 0) {
            if (cur != null && cur.getName().startsWith("ua_b")) {
                sb.removePlayerFromTeam(p.getName(), cur);
            }
            return;
        }
        String name = "ua_b" + b;
        if (cur != null && cur.getName().equals(name)) {
            return;
        }
        if (cur != null && !cur.getName().startsWith("ua_b")) {
            return;
        }
        ScorePlayerTeam t = sb.getTeam(name);
        String prefix = Builds.COLOR[b] + "[" + Builds.NAME[b] + "] ";
        if (prefix.length() > 16) {
            prefix = Builds.COLOR[b] + "[" + Builds.NAME[b].substring(0, Math.min(Builds.NAME[b].length(), 11)) + "] ";
        }
        if (t == null) {
            t = sb.createTeam(name);
            t.setPrefix(prefix);
            t.setColor(Stats.teamColor(b));
        } else if (t.getPrefix().length() > 16) {
            t.setPrefix(prefix);
        }
        sb.addPlayerToTeam(p.getName(), name);
    }

    public static void sync(EntityPlayerMP p) {
        int[] s = Stats.stats(p);
        SkillNet.NET.sendTo(new SkillNet.MsgStats(Stats.on(p.world), Stats.level(p), Stats.xp(p), s, Stats.build(p)), p);
    }

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load e) {
        World w = e.getWorld();
        if (w.isRemote || w.provider.getDimension() != 0) {
            return;
        }
        GameRules r = w.getGameRules();
        if (!r.hasRule(RULE)) {
            r.addGameRule(RULE, "true", GameRules.ValueType.BOOLEAN_VALUE);
        }
        if (!r.hasRule(RULE_XP)) {
            r.addGameRule(RULE_XP, "100", GameRules.ValueType.NUMERICAL_VALUE);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP) {
            EntityPlayerMP p = (EntityPlayerMP)e.player;
            Stats.apply(p);
            Stats.sync(p);
            NBTTagCompound d = Stats.data(p);
            if (!d.getBoolean("guide_tip")) {
                d.setBoolean("guide_tip", true);
                p.sendMessage(new TextComponentString("\u00a76[Undying Arcana] \u00a77Press \u00a7eU\u00a77 for Quests & the full \u00a7bGuide\u00a77, \u00a7eK\u00a77 for Stats, \u00a7eLeft Alt\u00a77 to Parry, \u00a7eDouble-Tap WASD\u00a77 to Dodge!"));
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.player instanceof EntityPlayerMP) {
            Stats.apply((EntityPlayerMP)e.player);
            e.player.setHealth(e.player.getMaxHealth());
            Stats.sync((EntityPlayerMP)e.player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        DIRTY.remove(e.player.getUniqueID());
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.player instanceof EntityPlayerMP) {
            Stats.sync((EntityPlayerMP)e.player);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.world.isRemote || e.player.ticksExisted % 20 != 0 || !(e.player instanceof EntityPlayerMP)) {
            return;
        }
        if (DIRTY.remove(e.player.getUniqueID())) {
            Stats.apply((EntityPlayerMP)e.player);
            Stats.sync((EntityPlayerMP)e.player);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        int xp;
        EntityPlayerMP killer;
        EntityLivingBase dead = e.getEntityLiving();
        if (dead.world.isRemote || dead instanceof EntityPlayer || !Stats.on(dead.world)) {
            return;
        }
        Entity src = e.getSource().getTrueSource();
        EntityPlayerMP entityPlayerMP = killer = src instanceof EntityPlayerMP ? (EntityPlayerMP)src : PackSystems.lastHitPlayer(dead);
        if (killer == null) {
            return;
        }
        if (dead instanceof EntityUAZombie) {
            EntityUAZombie z = (EntityUAZombie)dead;
            if (z.owner != null) {
                return;
            }
            xp = Affixes.xp(z.affixes(), z.type().xp * 2);
        } else if (dead instanceof EntityLSBoss) {
            xp = 400;
        } else if (dead instanceof IMob) {
            xp = Math.max(2, (int)(dead.getMaxHealth() / 5.0f));
        } else {
            return;
        }
        xp = xp * Math.max(0, dead.world.getGameRules().getInt(RULE_XP)) / 100;
        Stats.addXp(killer, xp);
        for (EntityPlayer other : dead.world.playerEntities) {
            if (other == killer || !(other.getDistanceSq(dead) < 1024.0) || !other.isEntityAlive()) continue;
            Stats.addXp(other, xp / 2);
        }
    }

    public static void bloodMoonSurvived(World w) {
        if (!Stats.on(w)) {
            return;
        }
        int xp = 150 * Math.max(0, w.getGameRules().getInt(RULE_XP)) / 100;
        for (EntityPlayer p : w.playerEntities) {
            if (!p.isEntityAlive()) continue;
            p.sendMessage(new TextComponentString("\u00a76You survived the Blood Moon. \u00a77+" + xp + " XP, +15 Soul Coins"));
            Stats.addXp(p, xp);
            Coins.give(p, 15);
            ArrayList<ItemStack> gifts = new ArrayList<ItemStack>();
            gifts.add(Coins.randomGem(p.getRNG()));
            if (p.getRNG().nextFloat() < 0.3f) {
                gifts.add(Coins.rareScroll(p.getRNG()));
            }
            if (p.getRNG().nextFloat() < 0.1f) {
                gifts.add(SpellArts.randomScroll(p.getRNG()));
            }
            if (p.getRNG().nextFloat() < 0.1f) {
                gifts.add(Relics.random(p.getRNG()));
            }
            if (p.getRNG().nextFloat() < 0.08f) {
                gifts.add(Martial.randomManual(p.getRNG()));
            }
            if (p.getRNG().nextFloat() < 0.1f) {
                gifts.add(Coins.legendGem(p.getRNG()));
            }
            for (ItemStack gift : gifts) {
                if (p.inventory.addItemStackToInventory(gift)) continue;
                p.dropItem(gift, false);
            }
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        Entity src;
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote || !Stats.on(t.world)) {
            return;
        }
        DamageSource s = e.getSource();
        if (t instanceof EntityPlayer && !s.canHarmInCreative()) {
            int[] st = Stats.stats((EntityPlayer)t);
            float m = Builds.damageTaken(st[0]);
            if (s == DamageSource.FALL) {
                m *= 1.0f - Math.min(0.5f, 0.01f * (float)st[4]);
            }
            e.setAmount(e.getAmount() * m);
        }
        if (!((src = s.getTrueSource()) instanceof EntityPlayer) || src == t || DamageMeter.current != null) {
            return;
        }
        EntityPlayer p = (EntityPlayer)src;
        if (Forms.form(p) >= 0) {
            return;
        }
        int[] st = Stats.stats(p);
        float m = Pierce.isMagic(s) ? 1.0f + 0.006f * (float)st[1] : (s.getImmediateSource() == p && Martial.isPassiveBareHand(p.getHeldItemMainhand()) ? 1.0f + 0.02f * (float)st[2] : (s.getImmediateSource() == p && Martial.isMartial(p.getHeldItemMainhand()) ? 1.0f + 0.007f * (float)st[2] : 1.0f + 0.006f * (float)st[3] + (s.getImmediateSource() == p ? 0.003f * (float)st[2] : 0.0f)));
        e.setAmount(e.getAmount() * m);
    }

    static {
        for (int i = 0; i < STAT_KEY.length; ++i) {
            Stats.STAT_KEY[i] = "s" + i;
        }
    }

    public static class Command
    extends CommandBase {
        public String getName() {
            return "uastats";
        }

        public String getUsage(ICommandSender sender) {
            return "/uastats [player] | /uastats xp <amount> [player] | /uastats level <1-100> [player] | /uastats reset [player]";
        }

        public int getRequiredPermissionLevel() {
            return 0;
        }

        public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
            return true;
        }

        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            boolean admin = sender.canUseCommand(2, "uastats");
            if (args.length == 0 || args.length == 1 && !Command.isOp(args[0])) {
                EntityPlayerMP p = args.length == 1 ? Command.getPlayer((MinecraftServer)server, (ICommandSender)sender, (String)args[0]) : Command.getCommandSenderAsPlayer((ICommandSender)sender);
                int[] s = Stats.stats(p);
                int b = Stats.build(p);
                sender.sendMessage(new TextComponentString(String.format("\u00a76%s: level %d (%d/%d XP), %s%s\u00a77, unspent %d", p.getName(), Stats.level(p), Stats.xp(p), Builds.need(Stats.level(p)), Builds.COLOR[b], Builds.NAME[b], Stats.unspent(p))));
                StringBuilder sb = new StringBuilder("\u00a77");
                for (int i = 0; i < Builds.COUNT; ++i) {
                    sb.append(Builds.STAT[i]).append(' ').append(s[i]).append(i < Builds.COUNT - 1 ? ", " : "");
                }
                sender.sendMessage(new TextComponentString(sb + (Stats.on(p.world) ? "" : " \u00a78(system off: /gamerule uaBuilds true)")));
                return;
            }
            if (!admin) {
                throw new CommandException("commands.generic.permission", new Object[0]);
            }
            EntityPlayerMP p = args.length > 2 || "reset".equalsIgnoreCase(args[0]) && args.length > 1 ? Command.getPlayer((MinecraftServer)server, (ICommandSender)sender, (String)args[args.length - 1]) : Command.getCommandSenderAsPlayer((ICommandSender)sender);
            NBTTagCompound d = Stats.data(p);
            switch (args[0].toLowerCase()) {
                case "xp": {
                    Stats.addXp(p, Command.parseInt((String)args[1], (int)1, (int)1000000));
                    break;
                }
                case "level": {
                    d.setInteger("lvl", Command.parseInt((String)args[1], (int)1, (int)100));
                    d.setInteger("xp", 0);
                    break;
                }
                case "reset": {
                    d.setInteger("lvl", 1);
                    d.setInteger("xp", 0);
                    for (int i = 0; i < Builds.COUNT; ++i) {
                        d.setInteger("s" + i, 0);
                    }
                    break;
                }
                default: {
                    throw new WrongUsageException(this.getUsage(sender), new Object[0]);
                }
            }
            Stats.apply(p);
            Stats.sync(p);
            Command.notifyCommandListener((ICommandSender)sender, (ICommand)this, (String)("Stats of " + p.getName() + " updated"), (Object[])new Object[0]);
        }

        private static boolean isOp(String a) {
            return "xp".equalsIgnoreCase(a) || "level".equalsIgnoreCase(a) || "reset".equalsIgnoreCase(a);
        }
    }
}

