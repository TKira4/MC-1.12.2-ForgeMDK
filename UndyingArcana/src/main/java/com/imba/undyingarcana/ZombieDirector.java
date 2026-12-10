/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.EntitySkillBolt;
import com.imba.undyingarcana.EntityUAZombie;
import com.imba.undyingarcana.EntityZombieWarlord;
import com.imba.undyingarcana.Fx;
import com.imba.undyingarcana.Pierce;
import com.imba.undyingarcana.Quests;
import com.imba.undyingarcana.Signatures;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.ZType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid="undyingarcana")
public final class ZombieDirector {
    public static final String RULE_ON = "uaDirector";
    public static final String RULE_BM = "uaBloodMoon";
    public static final String RULE_BM_EVERY = "uaBloodMoonEvery";
    public static final String RULE_GRIEF = "uaZombieGrief";
    public static final int CAP_PLAYER = 60;
    public static final int CAP_WORLD = 250;
    private static boolean suppressNextReward;

    public static StateData state(World w) {
        MapStorage store = w.getMapStorage();
        if (store == null) {
            return new StateData();
        }
        StateData d = (StateData)store.getOrLoadData(StateData.class, "ua_director_state");
        if (d == null) {
            d = new StateData();
            store.setData("ua_director_state", d);
        }
        return d;
    }

    private ZombieDirector() {
    }

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load e) {
        World w = e.getWorld();
        if (w.isRemote || w.provider.getDimension() != 0) {
            return;
        }
        GameRules r = w.getGameRules();
        String def = "true";
        if (!r.hasRule(RULE_ON)) {
            r.addGameRule(RULE_ON, def, GameRules.ValueType.BOOLEAN_VALUE);
        }
        if (!r.hasRule(RULE_BM)) {
            r.addGameRule(RULE_BM, def, GameRules.ValueType.BOOLEAN_VALUE);
        }
        if (!r.hasRule(RULE_BM_EVERY)) {
            r.addGameRule(RULE_BM_EVERY, "8", GameRules.ValueType.NUMERICAL_VALUE);
        }
        if (!r.hasRule(RULE_GRIEF)) {
            r.addGameRule(RULE_GRIEF, "true", GameRules.ValueType.BOOLEAN_VALUE);
        }
    }

    public static boolean isNight(World w) {
        long t = w.getWorldTime() % 24000L;
        return t >= 13000L && t < 23000L;
    }

    public static boolean isBloodMoonDay(World w) {
        long day = w.getWorldTime() / 24000L;
        if (day == ZombieDirector.state((World)w).forcedBloodMoonDay) {
            return true;
        }
        int every = Math.max(2, w.getGameRules().getInt(RULE_BM_EVERY));
        return w.getGameRules().getBoolean(RULE_BM) && day % (long)every == (long)(every - 1);
    }

    public static boolean isBloodMoon(World w) {
        return ZombieDirector.isNight(w) && ZombieDirector.isBloodMoonDay(w);
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent e) {
        List<EntityUAZombie> all;
        if (e.phase != TickEvent.Phase.END || e.world.isRemote || e.world.provider.getDimension() != 0 || e.world.getTotalWorldTime() % 20L != 0L) {
            return;
        }
        WorldServer w = (WorldServer)e.world;
        StateData st = ZombieDirector.state(w);
        boolean bm = ZombieDirector.isBloodMoon(w);
        if (bm != st.bloodMoonActive) {
            st.bloodMoonActive = bm;
            st.markDirty();
            ZombieDirector.announce(w, bm);
        }
        if (!w.getGameRules().getBoolean(RULE_ON) && st.forcedBloodMoonDay < 0L) {
            return;
        }
        long day = w.getWorldTime() / 24000L;
        long tod = w.getWorldTime() % 24000L;
        if (bm && tod >= 18000L && tod < 18400L && st.warlordDay != day && ZombieDirector.spawnWarlord(w, day)) {
            st.warlordDay = day;
            st.markDirty();
        }
        Balance.Config bc = Balance.get();
        if ((all = w.getEntities(EntityUAZombie.class, z -> z != null && z.isEntityAlive())).size() >= bc.zombieCap) {
            return;
        }
        boolean night = ZombieDirector.isNight(w);
        long week = EntityUAZombie.week(w);
        int budget = bc.zombieCap - all.size();
        for (EntityPlayer p : w.playerEntities) {
            if (p.isCreative() || p.isSpectator() || !p.isEntityAlive() || budget <= 0) continue;
            int near = 0;
            for (EntityUAZombie z2 : all) {
                double dx = z2.posX - p.posX;
                double dz = z2.posZ - p.posZ;
                if (!(dx * dx + dz * dz < 4096.0)) continue;
                ++near;
            }
            int target = bm ? bc.bloodMoon.at(week) : (night ? bc.night.at(week) : bc.day.at(week));
            if (near >= (target = Math.min(target, bc.perPlayerCap))) continue;
            if (w.rand.nextFloat() > (bm ? 1.0f : 0.5f)) continue;
            budget -= ZombieDirector.spawnGroup(w, p, Math.min(Math.min(target - near, budget), bm ? 6 : 4), night, bm, week);
        }
    }

    private static void announce(WorldServer w, boolean rising) {
        String msg = rising ? "\u00a74\u00a7lThe Blood Moon rises. \u00a7cThe dead are coming." : "\u00a77The Blood Moon sets.";
        for (EntityPlayer p : w.playerEntities) {
            p.sendMessage(new TextComponentString(msg));
            if (rising) {
                Fx.sound(w, p.posX, p.posY, p.posZ, "minecraft:entity.wither.spawn", 0.6f, 0.5f);
            }
            if (!(p instanceof EntityPlayerMP)) continue;
            SkillNet.NET.sendTo(new SkillNet.MsgMoon(rising), (EntityPlayerMP)p);
        }
        if (!rising) {
            StateData st = ZombieDirector.state(w);
            st.forcedBloodMoonDay = -1L;
            st.markDirty();
            boolean skip = suppressNextReward;
            suppressNextReward = false;
            if (!skip) {
                Stats.bloodMoonSurvived(w);
                for (EntityPlayer p : w.playerEntities) {
                    if (!p.isEntityAlive()) continue;
                    Quests.bloodMoonSurvived(p);
                    SkillServer.score(p, "za_lb_bm", 1);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP && !e.player.world.isRemote) {
            boolean bm = e.player.world.provider.getDimension() == 0 && ZombieDirector.state((World)e.player.world).bloodMoonActive;
            SkillNet.NET.sendTo(new SkillNet.MsgMoon(bm), (EntityPlayerMP)e.player);
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.player instanceof EntityPlayerMP && !e.player.world.isRemote) {
            boolean bm = e.toDim == 0 && ZombieDirector.state((World)e.player.world).bloodMoonActive;
            SkillNet.NET.sendTo(new SkillNet.MsgMoon(bm), (EntityPlayerMP)e.player);
        }
    }

    static int warlordTier(World w, long day) {
        int every = Math.max(2, w.getGameRules().getInt(RULE_BM_EVERY));
        return (int)Math.min(4L, 1L + day / (long)every / 3L);
    }

    static boolean spawnWarlord(WorldServer w, long day) {
        ArrayList<EntityPlayer> alive = new ArrayList<EntityPlayer>();
        for (EntityPlayer p : w.playerEntities) {
            if (!p.isEntityAlive() || p.isCreative() || p.isSpectator()) continue;
            alive.add(p);
        }
        if (alive.isEmpty()) {
            return false;
        }
        EntityPlayer p = (EntityPlayer)alive.get(w.rand.nextInt(alive.size()));
        int tier = ZombieDirector.warlordTier(w, day);
        for (int tries = 0; tries < 10; ++tries) {
            BlockPos pos;
            int z;
            double a = w.rand.nextDouble() * Math.PI * 2.0;
            double d = 20.0 + w.rand.nextDouble() * 10.0;
            int x = MathHelper.floor((double)(p.posX + Math.cos(a) * d));
            if (!w.isBlockLoaded(new BlockPos(x, 64, z = MathHelper.floor((double)(p.posZ + Math.sin(a) * d)))) || !ZombieDirector.open(w, pos = w.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z)), 3, true, true)) continue;
            EntityZombieWarlord wl = new EntityZombieWarlord(w);
            wl.setLocationAndAngles((double)pos.getX() + 0.5, pos.getY(), (double)pos.getZ() + 0.5, w.rand.nextFloat() * 360.0f, 0.0f);
            wl.setup(tier);
            wl.setAttackTarget(p);
            w.spawnEntity(wl);
            String name = EntityZombieWarlord.tierName(tier);
            for (EntityPlayer o : w.playerEntities) {
                o.sendMessage(new TextComponentString("\u00a74\u00a7l" + name + " \u00a7chas come for " + p.getName() + "!"));
            }
            Fx.at(w, Fx.v(6, 2), 9, wl.posX, wl.posY, wl.posZ, 2.5);
            Fx.sound(w, wl.posX, wl.posY, wl.posZ, "minecraft:entity.wither.spawn", 1.0f, 0.6f);
            return true;
        }
        return false;
    }

    static int spawnGroup(WorldServer w, EntityPlayer p, int n, boolean night, boolean bm, long week) {
        int pz;
        int py;
        int px = MathHelper.floor((double)p.posX);
        boolean surface = w.canSeeSky(new BlockPos(px, (py = MathHelper.floor((double)p.posY)) + 1, pz = MathHelper.floor((double)p.posZ))) || py >= w.getHeight(px, pz) - 6;
        for (int tries = 0; tries < 6; ++tries) {
            BlockPos base;
            int z;
            double a = w.rand.nextDouble() * Math.PI * 2.0;
            double d = 24.0 + w.rand.nextDouble() * 20.0;
            int x = MathHelper.floor((double)(p.posX + Math.cos(a) * d));
            if (!w.isBlockLoaded(new BlockPos(x, 64, z = MathHelper.floor((double)(p.posZ + Math.sin(a) * d))))) continue;
            BlockPos blockPos = base = surface ? w.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z)) : ZombieDirector.findCaveFloor(w, x, py, z);
            if (base == null || !ZombieDirector.open(w, base, 2, night, bm)) continue;
            int made = 0;
            boolean special = false;
            for (int i = 0; i < n; ++i) {
                BlockPos pos;
                ZType t = ZType.pick(w.rand, week);
                if (t == ZType.SCREAMER || t == ZType.NECROMANCER) {
                    if (special) {
                        t = ZType.WALKER;
                    }
                    special = true;
                }
                BlockPos blockPos2 = pos = i == 0 ? base : base.add(w.rand.nextInt(5) - 2, 0, w.rand.nextInt(5) - 2);
                if (i > 0 && !ZombieDirector.open(w, pos, 2, night, bm)) continue;
                if (!(!(t.height > 2.5f) || w.isAirBlock(pos.up(2)) && w.isAirBlock(pos.up(3)))) {
                    t = ZType.WALKER;
                }
                if (ZombieDirector.spawn(w, t, pos, bm ? ZombieDirector.bloodMoonAffixes(w, week) : ZombieDirector.eliteAffixes(w, week), night, bm, p) == null) continue;
                ++made;
            }
            return made;
        }
        return 0;
    }

    private static BlockPos findCaveFloor(World w, int x, int py, int z) {
        for (int y = py + 6; y >= Math.max(2, py - 8); --y) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!w.isAirBlock(pos) || !w.isAirBlock(pos.up()) || w.isAirBlock(pos.down())) continue;
            return pos;
        }
        return null;
    }

    private static boolean open(World w, BlockPos pos, int h, boolean night, boolean bm) {
        if (Clans.blocksSpawn(w, pos, bm)) {
            return false;
        }
        IBlockState below = w.getBlockState(pos.down());
        if (!below.isSideSolid(w, pos.down(), EnumFacing.UP) || below.getMaterial().isLiquid()) {
            return false;
        }
        for (int i = 0; i < h; ++i) {
            if (w.isAirBlock(pos.up(i))) continue;
            return false;
        }
        for (EntityPlayer p : w.playerEntities) {
            if (!(p.getDistanceSq(pos) < 400.0)) continue;
            return false;
        }
        if (bm) {
            return true;
        }
        if (w.getLightFromNeighbors(pos) > 7) {
            return false;
        }
        return night || !w.canSeeSky(pos);
    }

    static int eliteAffixes(World w, long week) {
        return Affixes.roll(w.rand, week, 1.0f);
    }

    /** A Blood Moon spawn: now and then a champion instead of a rolled elite. */
    static int bloodMoonAffixes(World w, long week) {
        return w.rand.nextFloat() < Balance.get().championBloodMoon ? Affixes.champion(w.rand) : Affixes.roll(w.rand, week, 1.0f);
    }

    public static EntityUAZombie spawn(World w, ZType t, BlockPos pos, int affixes, boolean night, boolean bm, EntityLivingBase target) {
        EntityUAZombie z = new EntityUAZombie(w);
        z.setLocationAndAngles((double)pos.getX() + 0.5, pos.getY(), (double)pos.getZ() + 0.5, w.rand.nextFloat() * 360.0f, 0.0f);
        z.setVariant(BiomeZombies.roll(w, pos));
        z.setup(t, affixes, night, bm);
        if (bm && target != null) {
            z.setAttackTarget(target);
        }
        return w.spawnEntity(z) ? z : null;
    }

    public static void noise(World w, double x, double y, double z, double radius, EntityLivingBase source, boolean aggro) {
        if (w.isRemote) {
            return;
        }
        BlockPos pos = new BlockPos(x, y, z);
        for (EntityUAZombie zb : w.getEntitiesWithinAABB(EntityUAZombie.class, new AxisAlignedBB(x - radius, y - 16.0, z - radius, x + radius, y + 16.0, z + radius))) {
            if (zb.getAttackTarget() != null) continue;
            if (aggro && source != null && zb.getDistanceSq(x, y, z) < radius * radius * 0.25 && !(source instanceof EntityUAZombie)) {
                zb.setAttackTarget(source);
                continue;
            }
            zb.investigate(pos, 300);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate e) {
        Vec3d p = e.getExplosion().getPosition();
        ZombieDirector.noise(e.getWorld(), p.x, p.y, p.z, 48.0, null, false);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && !e.player.world.isRemote && e.player.ticksExisted % 20 == 0 && e.player.isSprinting()) {
            ZombieDirector.noise(e.player.world, e.player.posX, e.player.posY, e.player.posZ, 12.0, e.player, false);
        }
    }

    /**
     * One orb per kill instead of vanilla's 2-4: a Blood Moon leaves hundreds of orbs that each tick their own
     * collisions, and a player only absorbs one orb every 2 ticks. Same total XP.
     */
    @SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST)
    public static void onXpDrop(net.minecraftforge.event.entity.living.LivingExperienceDropEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        int xp = e.getDroppedExperience();
        if (e.isCanceled() || dead.world.isRemote || dead instanceof EntityPlayer || xp <= 1) {
            return;
        }
        e.setDroppedExperience(0);
        dead.world.spawnEntity(new net.minecraft.entity.item.EntityXPOrb(dead.world, dead.posX, dead.posY, dead.posZ, xp));
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        float mr;
        EntityLivingBase t = e.getEntityLiving();
        if (t.world.isRemote) {
            return;
        }
        DamageSource s = e.getSource();
        if (t instanceof EntityPlayer) {
            if (t.getEntityData().getLong("ua_corrodeT") > t.world.getTotalWorldTime()) {
                e.setAmount(e.getAmount() * 1.2f);
            }
            return;
        }
        float adapt = Adaptation.onHurt(t, s);
        if (adapt != 1.0f) {
            e.setAmount(e.getAmount() * adapt);
        }
        if (!(t instanceof EntityUAZombie)) {
            return;
        }
        EntityUAZombie z = (EntityUAZombie)t;
        float amount = e.getAmount();
        if (Pierce.isMagic(s) && !s.isDamageAbsolute() && (mr = z.magicResist()) > 0.0f) {
            Entity src = s.getTrueSource();
            long now = t.world.getTotalWorldTime();
            float pierce = src instanceof EntityPlayerMP ? Pierce.spellPierce((EntityPlayerMP)src) : 0.0f;
            pierce = Math.min(0.9f, pierce + 0.1f * (float)Pierce.hex(t, now));
            mr *= ElementPerks.resistKept(SpellHit.current);
            amount *= 1.0f - mr * (1.0f - pierce);
            if (now - z.resistFxAt >= 15L) {
                z.resistFxAt = now;
                Fx.at(t.world, 34, 8, t.posX, t.posY + (double)t.height * 0.5, t.posZ, (double)t.width * 1.5);
            }
        }
        Entity direct = s.getImmediateSource();
        if (z.type() == ZType.ARMORED && direct != null && direct != s.getTrueSource() && !Signatures.ignoresShields(s.getTrueSource()) && (s.isProjectile() || direct instanceof EntityThrowable || direct instanceof EntitySkillBolt)) {
            Vec3d look3 = z.getLookVec();
            Vec3d look = new Vec3d(look3.x, 0.0, look3.z).normalize();
            Vec3d to = new Vec3d(direct.posX - z.posX, 0.0, direct.posZ - z.posZ).normalize();
            if (look.x * to.x + look.z * to.z > 0.35) {
                amount *= 0.4f;
                Fx.sound(t.world, t.posX, t.posY, t.posZ, "minecraft:item.shield.block", 1.0f, 0.9f);
            }
        }
        e.setAmount(amount);
    }

    public static class Command
    extends CommandBase {
        public String getName() {
            return "uazombie";
        }

        public String getUsage(ICommandSender sender) {
            return "/uazombie spawn <type> [count] [affix...] | /uazombie bloodmoon <start|stop> | /uazombie info";
        }

        public int getRequiredPermissionLevel() {
            return 2;
        }

        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            if (args.length == 0) {
                throw new WrongUsageException(this.getUsage(sender), new Object[0]);
            }
            World w = sender.getEntityWorld();
            switch (args[0].toLowerCase()) {
                case "spawn": {
                    if (args.length < 2) {
                        throw new WrongUsageException(this.getUsage(sender), new Object[0]);
                    }
                    ZType t = ZType.byId(args[1]);
                    if (t == null) {
                        throw new CommandException("Unknown type " + args[1] + ". Types: " + Command.types(), new Object[0]);
                    }
                    int count = args.length > 2 ? Command.parseInt((String)args[2], (int)1, (int)20) : 1;
                    int affix = 0;
                    for (int i = 3; i < args.length; ++i) {
                        if ("champion".equalsIgnoreCase(args[i])) {
                            affix |= Affixes.CHAMPION;
                        }
                        for (int k = 0; k < EntityUAZombie.AFFIX_NAMES.length; ++k) {
                            if (!EntityUAZombie.AFFIX_NAMES[k].equalsIgnoreCase(args[i])) continue;
                            affix |= 1 << k;
                        }
                    }
                    Vec3d look = sender.getCommandSenderEntity() != null ? sender.getCommandSenderEntity().getLookVec() : new Vec3d(1.0, 0.0, 0.0);
                    BlockPos at = new BlockPos(sender.getPositionVector().addVector(look.x * 4.0, 0.0, look.z * 4.0));
                    for (int i = 0; i < count; ++i) {
                        ZombieDirector.spawn(w, t, at.add(i % 3 - 1, 0, i / 3), affix, false, false, null);
                    }
                    Command.notifyCommandListener((ICommandSender)sender, (ICommand)this, (String)("Spawned " + count + " " + t.display()), (Object[])new Object[0]);
                    return;
                }
                case "bloodmoon": {
                    WorldServer ow = server.getWorld(0);
                    StateData st = ZombieDirector.state(ow);
                    if (args.length > 1 && "start".equalsIgnoreCase(args[1])) {
                        ow.setWorldTime(ow.getWorldTime() - ow.getWorldTime() % 24000L + 13000L);
                        st.forcedBloodMoonDay = ow.getWorldTime() / 24000L;
                        st.markDirty();
                        Command.notifyCommandListener((ICommandSender)sender, (ICommand)this, (String)"Blood Moon started", (Object[])new Object[0]);
                    } else {
                        suppressNextReward = true;
                        st.forcedBloodMoonDay = -1L;
                        st.markDirty();
                        ow.setWorldTime(ow.getWorldTime() - ow.getWorldTime() % 24000L + 24000L);
                        Command.notifyCommandListener((ICommandSender)sender, (ICommand)this, (String)"Blood Moon stopped (skipped to morning)", (Object[])new Object[0]);
                    }
                    return;
                }
                case "info": {
                    List<EntityUAZombie> all = w.getEntities(EntityUAZombie.class, z -> z != null && z.isEntityAlive());
                    int[] by = new int[ZType.values().length];
                    int elites = 0;
                    for (EntityUAZombie z2 : all) {
                        int n = z2.type().ordinal();
                        by[n] = by[n] + 1;
                        elites += z2.isElite() ? 1 : 0;
                    }
                    StringBuilder sb = new StringBuilder("\u00a7eZombies: " + all.size() + "/" + Balance.get().zombieCap + " (elites " + elites + ")\u00a77 ");
                    for (ZType t : ZType.values()) {
                        if (by[t.ordinal()] <= 0) continue;
                        sb.append(t.display()).append(' ').append(by[t.ordinal()]).append("  ");
                    }
                    sender.sendMessage(new TextComponentString(sb.toString()));
                    sender.sendMessage(new TextComponentString("\u00a77Week " + EntityUAZombie.week(w) + ", director " + w.getGameRules().getBoolean(ZombieDirector.RULE_ON) + ", Blood Moon " + (ZombieDirector.isBloodMoon(w) ? "now" : "every " + w.getGameRules().getInt(ZombieDirector.RULE_BM_EVERY) + " days (" + w.getGameRules().getBoolean(ZombieDirector.RULE_BM) + ")")));
                    if (sender.getCommandSenderEntity() instanceof EntityPlayer) {
                        sender.sendMessage(new TextComponentString(Adaptation.describe(Adaptation.state((EntityPlayer)sender.getCommandSenderEntity()))));
                    }
                    return;
                }
            }
            throw new WrongUsageException(this.getUsage(sender), new Object[0]);
        }

        private static String types() {
            ArrayList<String> l = new ArrayList<String>();
            for (ZType t : ZType.values()) {
                l.add(t.id());
            }
            return String.join((CharSequence)", ", l);
        }

        public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
            if (args.length == 1) {
                return Command.getListOfStringsMatchingLastWord((String[])args, (String[])new String[]{"spawn", "bloodmoon", "info"});
            }
            if (args.length == 2 && "spawn".equalsIgnoreCase(args[0])) {
                ArrayList<String> l = new ArrayList<String>();
                for (ZType t : ZType.values()) {
                    l.add(t.id());
                }
                return Command.getListOfStringsMatchingLastWord((String[])args, l);
            }
            if (args.length == 2 && "bloodmoon".equalsIgnoreCase(args[0])) {
                return Command.getListOfStringsMatchingLastWord((String[])args, (String[])new String[]{"start", "stop"});
            }
            if (args.length > 3 && "spawn".equalsIgnoreCase(args[0])) {
                return Command.getListOfStringsMatchingLastWord((String[])args, (String[])EntityUAZombie.AFFIX_NAMES);
            }
            return new ArrayList<String>();
        }
    }

    public static class StateData
    extends WorldSavedData {
        public static final String KEY = "ua_director_state";
        public boolean bloodMoonActive;
        public long forcedBloodMoonDay = -1L;
        public long warlordDay = -1L;
        public long bossWarnedDay = -1L;
        public long bossRisenDay = -1L;
        /** Last night the roaming boss was rolled. */
        public long roamDay = -1L;

        public StateData() {
            super(KEY);
        }

        public StateData(String name) {
            super(name);
        }

        public void readFromNBT(NBTTagCompound nbt) {
            this.bloodMoonActive = nbt.getBoolean("bm");
            this.forcedBloodMoonDay = nbt.hasKey("fbm") ? nbt.getLong("fbm") : -1L;
            this.warlordDay = nbt.hasKey("wld") ? nbt.getLong("wld") : -1L;
            this.bossWarnedDay = nbt.hasKey("bwd") ? nbt.getLong("bwd") : -1L;
            this.bossRisenDay = nbt.hasKey("brd") ? nbt.getLong("brd") : -1L;
            this.roamDay = nbt.hasKey("roam") ? nbt.getLong("roam") : -1L;
        }

        public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
            nbt.setBoolean("bm", this.bloodMoonActive);
            nbt.setLong("fbm", this.forcedBloodMoonDay);
            nbt.setLong("wld", this.warlordDay);
            nbt.setLong("bwd", this.bossWarnedDay);
            nbt.setLong("brd", this.bossRisenDay);
            nbt.setLong("roam", this.roamDay);
            return nbt;
        }
    }
}

