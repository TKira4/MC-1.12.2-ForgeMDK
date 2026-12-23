package com.imba.undyingarcana;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.block.BlockCrops;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** /uaselftest: plays through clans, protection, NPCs, wages and the Blood Moon siege next to the operator. Test worlds only. */
public class ClanSelfTest extends CommandBase {
    private static final Logger LOG = LogManager.getLogger("UA-selftest");

    @Override
    public String getName() {
        return "uaselftest";
    }

    @Override
    public String getUsage(ICommandSender s) {
        return "/uaselftest (test worlds only: builds a base next to you and runs the clan checks)";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 4;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        EntityPlayerMP r = getCommandSenderAsPlayer(sender);
        MinecraftForge.EVENT_BUS.register(new Run(r, false));
    }

    /** -Dua.selftest=true: run once the server is up, at world spawn, with a fake creative operator; then stop the server. */
    static void auto(MinecraftServer srv) {
        MinecraftForge.EVENT_BUS.register(new Object() {
            int t;

            @SubscribeEvent
            public void onTick(TickEvent.ServerTickEvent e) {
                if (e.phase != TickEvent.Phase.END || ++this.t < 100) {
                    return;
                }
                MinecraftForge.EVENT_BUS.unregister(this);
                WorldServer w = srv.getWorld(0);
                TP op = new TP(w, "TestOperator");
                op.interactionManager.setGameType(net.minecraft.world.GameType.CREATIVE);
                BlockPos sp = w.getTopSolidOrLiquidBlock(w.getSpawnPoint());
                op.setPosition(sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5);
                w.spawnEntity(op);
                LOG.info("selftest: starting at " + sp);
                MinecraftForge.EVENT_BUS.register(new Run(op, true));
            }
        });
    }

    static final class TP extends FakePlayer {
        TP(WorldServer w, String name) {
            super(w, new GameProfile(UUID.nameUUIDFromBytes(("ua-selftest-" + name).getBytes()), name));
            NetworkManager nm = new NetworkManager(EnumPacketDirection.SERVERBOUND);
            new EmbeddedChannel(nm);
            new NetHandlerPlayServer(w.getMinecraftServer(), nm, this);
        }

        String lastStatus = "";
        /** FakePlayers ignore all damage; a vulnerable one can be hit by bosses in tests. */
        boolean vulnerable;

        /** A FakePlayer never ticks, so its attack cooldown never fills: fill it before a swing. */
        void readySwing() {
            this.ticksSinceLastSwing = 100;
        }

        /** Takes damage from now on, with a large health pool (a FakePlayer never ticks, so hurt and respawn timers never run out). */
        void makeVulnerable(float hp) {
            this.vulnerable = true;
            net.minecraftforge.fml.common.ObfuscationReflectionHelper.setPrivateValue(net.minecraft.entity.player.EntityPlayerMP.class, this, 0, "respawnInvulnerabilityTicks", "field_147101_bU");
            this.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.MAX_HEALTH).setBaseValue(hp);
            this.setHealth(hp);
            this.hurtResistantTime = 0;
        }

        @Override
        public boolean isEntityInvulnerable(net.minecraft.util.DamageSource source) {
            return !this.vulnerable && super.isEntityInvulnerable(source);
        }

        /** A fully charged attack, as if the player had waited before swinging. */
        void charged() {
            this.ticksSinceLastSwing = 200;
        }

        @Override
        public void sendStatusMessage(ITextComponent c, boolean bar) {
            this.lastStatus = c.getUnformattedText();
            LOG.info("  [" + this.getName() + "] " + c.getUnformattedText());
        }

        @Override
        public void sendMessage(ITextComponent c) {
        }
    }

    static final class Run {
        final EntityPlayerMP r;
        final WorldServer w;
        final List<Object[]> steps = new ArrayList<>();
        int tick, next, pass, fail;
        TP a, b, c;
        BlockPos s, s2, chest, crop;
        Clans.Clan clan;
        int maxSieging;
        int hpBeforeSiege;
        long day;

        final boolean console;

        Run(EntityPlayerMP r, boolean console) {
            this.console = console;
            this.r = r;
            this.w = (WorldServer) r.world;
            this.plan();
        }

        void at(int delay, Runnable step) {
            this.steps.add(new Object[]{delay, step});
        }

        void say(String m) {
            LOG.info(m);
            this.r.sendMessage(new TextComponentString(m));
        }

        void check(boolean ok, String what) {
            if (ok) {
                ++this.pass;
                LOG.info("PASS " + what);
            } else {
                ++this.fail;
                this.say("\u00a7cFAIL\u00a7r " + what);
            }
        }

        EntityClanNPC npc(Clans.Npc n) {
            Entity e = n == null || n.id.isEmpty() ? null : this.w.getEntityFromUuid(UUID.fromString(n.id));
            return e instanceof EntityClanNPC && e.isEntityAlive() ? (EntityClanNPC) e : null;
        }

        Clans.Npc ofType(int t) {
            for (Clans.Npc n : this.clan.npcs) {
                if (n.type == t) {
                    return n;
                }
            }
            return null;
        }

        void place(TP p, BlockPos at) {
            p.setPosition(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5);
        }

        void give(TP p, net.minecraft.item.Item item, int n) {
            p.inventory.addItemStackToInventory(new ItemStack(item, n));
        }

        void plan() {
            this.at(1, () -> {
                this.day = Math.max(3L, this.w.getWorldTime() / 24000L);
                this.w.setWorldTime(this.day * 24000L + 1000L);
                BlockPos base = this.r.getPosition().add(6, 0, 0);
                this.s = this.w.getTopSolidOrLiquidBlock(base);
                // flat stone ground for the base, the siege and the bandit raid, whatever the seed made here
                for (int dx = -28; dx <= 28; ++dx) {
                    for (int dz = -28; dz <= 28; ++dz) {
                        this.w.setBlockState(this.s.add(dx, -2, dz), Blocks.STONE.getDefaultState(), 2);
                        this.w.setBlockState(this.s.add(dx, -1, dz), Blocks.STONE.getDefaultState(), 2);
                        for (int dy = 0; dy < 6; ++dy) {
                            this.w.setBlockState(this.s.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                        }
                    }
                }
                this.w.setBlockState(this.s, ModItems.SHRINE.getDefaultState());
                this.a = new TP(this.w, "TestLeader");
                this.b = new TP(this.w, "TestMember");
                this.c = new TP(this.w, "TestOutsider");
                for (TP p : new TP[]{this.a, this.b, this.c}) {
                    this.place(p, this.s.add(1, 0, 1));
                }
                Coins.add(this.a, 1000);
                Clans.opened(this.a, this.s);
                Clans.act(this.a, Clans.A_FOUND, 0, "Self Test");
                this.clan = Clans.clanOf(this.a);
                this.check(this.clan != null && this.clan.hasBase && this.clan.level == 1, "found a clan base at the shrine");
                if (this.clan == null) {
                    return;
                }
                this.check(Coins.balance(this.a) == 1000 - Clans.FOUND_COST, "founding cost " + Clans.FOUND_COST + " coins (left " + Coins.balance(this.a) + ")");
                Clans.Data d = Clans.data(this.w);
                this.clan.playerInvites.add(this.b.getUniqueID().toString());
                Clans.act(this.b, Clans.A_JOIN, 0, "Self Test");
                this.check(Clans.clanOf(this.b) == this.clan, "invited player joins");
                BlockPos in = this.s.add(5, 0, 5);
                BlockPos out = this.s.add(30, 0, 0);
                this.check(!Clans.canBuild(this.c, in), "outsider can't build inside");
                this.check(Clans.canBuild(this.c, out), "outsider can build outside the radius");
                this.check(Clans.canBuild(this.b, in), "member can build inside");
                this.check(Clans.blocksSpawn(this.w, in, false), "night spawns blocked inside");
                this.check(Clans.durability(this.w, in) == 1.5f, "block durability x1.5 at level 1");
                LivingAttackEvent ff = new LivingAttackEvent(this.b, DamageSource.causePlayerDamage(this.a), 4.0f);
                Clans.onAttack(ff);
                this.check(ff.isCanceled(), "no friendly fire between clanmates");
                Clans.act(this.a, Clans.A_DEPOSIT, 400, "");
                this.check(this.clan.treasury == 400 && Coins.balance(this.a) == 600 - Clans.FOUND_COST, "deposit 400 into the treasury");
                Clans.act(this.a, Clans.A_UPGRADE, 0, "");
                this.check(this.clan.level == 1, "upgrade refused without enough treasury");
                this.clan.treasury = 20000;
                for (int i = 2; i <= 5; ++i) {
                    this.give(this.a, net.minecraft.item.Item.getItemFromBlock(Blocks.OBSIDIAN), Clans.UP_OBSIDIAN[i]);
                    this.give(this.a, Items.DIAMOND, Clans.UP_DIAMOND[i]);
                    this.give(this.a, ModItems.RELIC_SHARD, Clans.UP_SHARD[i]);
                    Clans.act(this.a, Clans.A_UPGRADE, 0, "");
                }
                this.check(this.clan.level == 5 && this.clan.radius() == 48 && this.clan.shrineHp == 4000, "upgrade to level 5 (radius 48, 4000 HP)");
                this.check(this.clan.treasury == 20000 - Clans.UP_COINS[2] - Clans.UP_COINS[3] - Clans.UP_COINS[4] - Clans.UP_COINS[5], "upgrades paid from the treasury (" + this.clan.treasury + ")");
                // farm and chest for the workers
                this.chest = this.s.add(-3, 0, 3);
                this.w.setBlockState(this.chest, Blocks.CHEST.getDefaultState());
                this.crop = this.s.add(-3, 0, -3);
                this.w.setBlockState(this.crop.down(), Blocks.FARMLAND.getDefaultState());
                this.w.setBlockState(this.crop.down().east(), Blocks.WATER.getDefaultState());
                this.w.setBlockState(this.crop, ((BlockCrops) Blocks.WHEAT).withAge(7));
                for (int t : new int[]{EntityClanNPC.GUARD, EntityClanNPC.ARCHER, EntityClanNPC.HEALER, EntityClanNPC.FARMER, EntityClanNPC.MINER}) {
                    Clans.act(this.a, Clans.A_HIRE, t, "");
                }
                this.check(this.clan.npcs.size() == 5, "hired 5 NPCs (" + this.clan.npcs.size() + ")");
                Clans.act(this.a, Clans.A_HIRE, EntityClanNPC.SMITH, "");
                this.check(this.clan.npcs.size() == 5, "6th hire refused (5 slots at level 5)");
                int alive = 0;
                for (Clans.Npc n : this.clan.npcs) {
                    alive += this.npc(n) != null ? 1 : 0;
                }
                this.check(alive == 5, "5 NPC entities in the world (" + alive + ")");
                Clans.act(this.b, Clans.A_HIRE, EntityClanNPC.SMITH, "");
                this.check(this.clan.npcs.size() == 5, "member without the NPC permission can't hire");
                EntityClanNPC miner = this.npc(this.ofType(EntityClanNPC.MINER));
                if (miner != null) {
                    miner.workTimer = 2380;
                }
                EntityClanNPC guard = this.npc(this.ofType(EntityClanNPC.GUARD));
                if (guard != null) {
                    guard.attackEntityFrom(DamageSource.GENERIC, 20.0f);
                }
                this.check(guard != null && !guard.attackEntityFrom(DamageSource.causePlayerDamage(this.c), 5.0f), "players can't hurt NPCs");
            });
            this.at(200, () -> {
                IBlockStateCheck();
                TileEntity te = this.w.getTileEntity(this.chest);
                int wheat = 0, cobble = 0;
                if (te instanceof TileEntityChest) {
                    for (int i = 0; i < ((TileEntityChest) te).getSizeInventory(); ++i) {
                        ItemStack st = ((TileEntityChest) te).getStackInSlot(i);
                        if (st.getItem() == Items.WHEAT) {
                            wheat += st.getCount();
                        }
                        if (st.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.COBBLESTONE)) {
                            cobble += st.getCount();
                        }
                    }
                }
                this.check(wheat > 0, "farmer put wheat in the chest");
                this.check(cobble > 0, "miner put stone in the chest");
                EntityClanNPC guard = this.npc(this.ofType(EntityClanNPC.GUARD));
                this.check(guard != null && guard.getHealth() > guard.getMaxHealth() - 20.0f, "healer healed the hurt guard (" + (guard == null ? "-" : guard.getHealth() + "/" + guard.getMaxHealth()) + ")");
                Clans.Npc mr = this.ofType(EntityClanNPC.MINER);
                EntityClanNPC me = this.npc(mr);
                Clans.act(this.a, Clans.A_DISMISS, 0, mr == null ? "" : mr.id);
                this.check(this.ofType(EntityClanNPC.MINER) == null && (me == null || !me.isEntityAlive()), "dismissed miner leaves");
                Clans.act(this.a, Clans.A_HIRE, EntityClanNPC.MERCHANT, "");
                this.check(this.ofType(EntityClanNPC.MERCHANT) != null, "hire a merchant in the freed slot");
                this.place(this.a, this.s.add(2, 0, 0));
                this.check(UABlock.near(this.a, ModItems.EXCHANGE, 8), "merchant counts as a Soul Exchange for clanmates");
                this.check(!UABlock.near(this.c, ModItems.EXCHANGE, 8), "merchant doesn't serve outsiders");
                EntityClanNPC archer = this.npc(this.ofType(EntityClanNPC.ARCHER));
                if (archer != null) {
                    archer.attackEntityFrom(DamageSource.OUT_OF_WORLD, 1000.0f);
                }
                Clans.Npc ar = this.ofType(EntityClanNPC.ARCHER);
                this.check(ar != null && ar.dead, "fallen archer is marked dead");
                if (ar != null) {
                    ar.respawnDay = this.w.getWorldTime() / 24000L;
                }
                long before = this.clan.treasury;
                int wages = 0;
                for (Clans.Npc n : this.clan.npcs) {
                    wages += EntityClanNPC.WAGE[n.type];
                }
                this.hpBeforeSiege = wages;
                this.clan.lastPayDay = this.w.getWorldTime() / 24000L - 1L;
                this.treasuryBefore = before;
            });
            this.at(140, () -> {
                Clans.Npc ar = this.ofType(EntityClanNPC.ARCHER);
                this.check(ar != null && !ar.dead && this.npc(ar) != null, "fallen archer comes back at dawn");
                this.check(this.clan.treasury == this.treasuryBefore - this.hpBeforeSiege, "daily wages paid (" + this.treasuryBefore + " -> " + this.clan.treasury + ", wages " + this.hpBeforeSiege + ")");
                Clans.hitShrine(this.w, this.clan, 500.0f);
                this.check(this.clan.shrineHp == 3500 && !this.clan.broken, "shrine takes damage");
                Clans.hitShrine(this.w, this.clan, 5000.0f);
                BlockPos in = this.s.add(5, 0, 5);
                this.check(this.clan.broken && !Clans.blocksSpawn(this.w, in, false) && Clans.durability(this.w, in) == 1.0f, "broken shrine: no spawn block, normal block strength");
                this.clan.lastPayDay = this.w.getWorldTime() / 24000L - 1L;
            });
            this.at(40, () -> {
                this.check(!this.clan.broken && this.clan.shrineHp == 4000, "shrine whole again at dawn");
                // ally
                this.s2 = this.w.getTopSolidOrLiquidBlock(this.s.add(130, 0, 0));
                this.w.setBlockState(this.s2, ModItems.SHRINE.getDefaultState());
                this.place(this.c, this.s2.add(1, 0, 1));
                Coins.add(this.c, 600);
                Clans.opened(this.c, this.s2);
                Clans.act(this.c, Clans.A_FOUND, 0, "Ally Test");
                Clans.Clan other = Clans.clanOf(this.c);
                this.check(other != null && other.hasBase, "second clan founds a base 130 blocks away");
                if (other == null) {
                    return;
                }
                this.place(this.c, this.s.add(1, 0, 1));
                Clans.act(this.a, Clans.A_ALLY, 0, "Ally Test");
                Clans.act(this.c, Clans.A_ALLY_ACCEPT, 0, this.clan.id);
                this.check(this.clan.allies.contains(other.id) && other.allies.contains(this.clan.id), "alliance accepted");
                BlockPos in = this.s.add(5, 0, 5);
                this.check(!Clans.canBuild(this.c, in), "ally can't build by default");
                Clans.act(this.a, Clans.A_GUEST, 3, "");
                this.check(Clans.canBuild(this.c, in), "ally can build after the leader allows it");
                LivingAttackEvent ff = new LivingAttackEvent(this.c, DamageSource.causePlayerDamage(this.a), 4.0f);
                Clans.onAttack(ff);
                this.check(ff.isCanceled(), "no friendly fire between allies");
                this.check(this.npc(this.ofType(EntityClanNPC.HEALER)) != null && Clans.friendlyTo(this.c, this.clan.id), "allies count as friends for NPCs");
                // siege: send fighters away, then a Blood Moon
                for (int t : new int[]{EntityClanNPC.GUARD, EntityClanNPC.ARCHER}) {
                    Clans.Npc n = this.ofType(t);
                    if (n != null) {
                        Clans.act(this.a, Clans.A_DISMISS, 0, n.id);
                    }
                }
                ZombieDirector.state(this.w).forcedBloodMoonDay = this.w.getWorldTime() / 24000L;
                this.w.setWorldTime(this.w.getWorldTime() / 24000L * 24000L + 14000L);
                for (int i = 0; i < 6; ++i) {
                    EntityUAZombie z = new EntityUAZombie(this.w);
                    BlockPos zp = this.w.getTopSolidOrLiquidBlock(this.s.add(8 + i % 3, 0, -3 + i));
                    z.setLocationAndAngles(zp.getX() + 0.5, zp.getY(), zp.getZ() + 0.5, 0.0f, 0.0f);
                    z.setup(ZType.WALKER, 0, true, true);
                    this.w.spawnEntity(z);
                }
                this.say("\u00a77[selftest] Blood Moon siege running for 40 s...");
            });
            for (int i = 0; i < 40; ++i) {
                this.at(20, () -> {
                    int n = 0;
                    for (EntityUAZombie z : this.w.getEntities(EntityUAZombie.class, z -> z.isEntityAlive() && z.getDistanceSq(this.s) < 4096.0)) {
                        n += z.sieging ? 1 : 0;
                        if (this.tick == 0 && this.next % 5 == 0) {
                            LOG.info(String.format("  zombie %d at %s dist %.1f sieging=%s target=%s noPath=%s blocked=%s stuck=%d", z.getEntityId(), z.getPosition(), Math.sqrt(z.getDistanceSq(this.s)), z.sieging,
                                z.getAttackTarget() == null ? "-" : z.getAttackTarget().getName(), z.getNavigator().noPath(), z.isMovementBlockedPublic(), z.stuck));
                        }
                    }
                    this.maxSieging = Math.max(this.maxSieging, n);
                });
            }
            this.at(1, () -> {
                this.check(this.maxSieging > 0, "zombies go for the shrine in a Blood Moon (" + this.maxSieging + " at once)");
                this.check(this.clan.shrineHp < 4000, "zombies damaged the shrine (" + this.clan.shrineHp + "/4000)");
                for (EntityUAZombie z : this.w.getEntities(EntityUAZombie.class, z -> z.getDistanceSq(this.s) < 4096.0)) {
                    z.setDead();
                }
                ZombieDirector.state(this.w).forcedBloodMoonDay = -1L;
                this.w.setWorldTime(this.w.getWorldTime() / 24000L * 24000L + 24000L + 1000L);
                // unpaid wages
                this.clan.treasury = 0L;
                this.clan.lastPayDay = this.w.getWorldTime() / 24000L - 1L;
            });
            this.at(40, () -> {
                this.check(this.clan.npcs.isEmpty(), "unpaid NPCs leave at dawn (" + this.clan.npcs.size() + " left)");
                // hand the clan to the operator for a look at the GUI
                Clans.Data d = Clans.data(this.w);
                Clans.Clan other = Clans.clanOf(this.c);
                if (other != null) {
                    Clans.act(this.c, Clans.A_LEAVE, 0, "");
                }
                this.check(Clans.clanOf(this.c) == null && !d.clans.containsKey(other == null ? "" : other.id), "last member leaving disbands a clan");
                String ru = this.r.getUniqueID().toString();
                if (Clans.clanOf(this.r) == null) {
                    this.clan.members.put(ru, Clans.ROLE_MEMBER);
                    this.clan.names.put(ru, this.r.getName());
                    d.byPlayer.put(ru, this.clan.id);
                    Clans.act(this.a, Clans.A_TRANSFER, 0, ru);
                }
                Clans.act(this.a, Clans.A_LEAVE, 0, "");
                Clans.act(this.b, Clans.A_LEAVE, 0, "");
                this.check(this.clan.members.size() == 1 && this.clan.leader().equals(ru), "leadership handed to " + this.r.getName());
                this.clan.treasury = 3000L;
                d.markDirty();
            });
            this.phase2();
            this.at(1, this::martial);
            this.at(1, this::food);
            this.at(1, () -> WeaponSelfTest.run(this));
            this.at(1, () -> WeaponDps.start(this));
            this.at(460, () -> WeaponDps.report(this));
            this.at(1, this::factions);
            // the High Priest raises zombies every 10 s: give the fight 14 s
            this.at(280, this::factionsLater);
            this.at(1, () -> SpellSelfTest.run(this));
            for (int i = 0; i < 8; ++i) {
                int k = i;
                this.at(i == 0 ? 220 : 130, () -> SpellSelfTest.ult(this, k));
            }
            this.at(130, () -> SpellSelfTest.later(this));
            this.at(1, () -> AdaptSelfTest.run(this));
            for (int i = 1; i < AdaptSelfTest.SEQ.length; ++i) {
                int k = i;
                this.at(45, () -> AdaptSelfTest.seq(this, k));
            }
            this.at(75, () -> AdaptSelfTest.end(this));
            this.at(140, () -> AdaptSelfTest.cleanup(this));
            this.at(1, () -> EngraveSelfTest.run(this));
            this.at(60, () -> EngraveSelfTest.later(this));
            this.at(1, () -> ScrollSelfTest.run(this));
            this.at(60, () -> ScrollSelfTest.later(this));
            this.at(1, () -> DomainSelfTest.run(this));
            this.at(30, () -> DomainSelfTest.mid(this));
            this.at(60, () -> DomainSelfTest.later(this));
            this.at(115, () -> DomainSelfTest.clash(this)); // a clash takes 100 ticks
            this.at(1, () -> FormSelfTest.run(this));
            this.at(30, () -> FormSelfTest.mid(this));
            this.at(20, () -> FormSelfTest.later(this));
            this.at(1, () -> PolishSelfTest.run(this));
            this.at(12, () -> PolishSelfTest.later(this));
            this.at(1, () -> DomainWeaveSelfTest.run(this));
            this.at(30, () -> DomainWeaveSelfTest.mid(this));
            this.at(10, () -> DomainWeaveSelfTest.later(this));
            this.at(1, () -> GateSelfTest.run(this));
            this.at(60, () -> GateSelfTest.inside(this));
            this.at(5, () -> GateSelfTest.fail(this));
            this.at(45, () -> GateSelfTest.later(this));
            this.at(30, () -> GateSelfTest.boss(this));
            this.at(1, () -> EliteSelfTest.run(this));
            this.at(1, () -> WaterSelfTest.run(this));
            this.at(1, () -> SmithSelfTest.run(this));
            this.at(1, () -> EventSelfTest.run(this));
            for (int k = 1; k <= 3; ++k) {
                int kk = k;
                // events tick every 10 ticks
                this.at(k == 1 ? 1 : 24, () -> EventSelfTest.wave(this, kk));
            }
            this.at(24, () -> EventSelfTest.won(this));
            this.at(24, () -> EventSelfTest.unloaded(this));
            this.at(1, () -> BossSelfTest.start(this));
            for (int k = 0; k <= BossSelfTest.MOVES; ++k) {
                int kk = k;
                this.at(k == 0 ? 20 : BossSelfTest.STEP, () -> BossSelfTest.step(this, kk));
            }
            this.at(5, () -> BossSelfTest.end(this));
            this.at(1, () -> AnimSelfTest.start(this));
            for (int k = 1; k < 40; ++k) {
                int kk = k;
                this.at(1, () -> AnimSelfTest.at(this, kk));
            }
            this.at(1, () -> AnimSelfTest.end(this));
            this.at(1, () -> WeaponUltSelfTest.start(this));
            for (int k = 0; k < WeaponKit.COUNT; ++k) {
                int kk = k;
                this.at(k == 0 ? 24 : 46, () -> WeaponUltSelfTest.stepUlt(this, kk));
            }
            this.at(48, () -> WeaponUltSelfTest.finish(this));
            this.at(1, () -> PerfSelfTest.start(this));
            this.at(PerfSelfTest.TOTAL + 5, () -> PerfSelfTest.end(this));
            this.at(1, () -> {
                this.say((this.fail == 0 ? "\u00a7a" : "\u00a7c") + "[selftest] done: " + this.pass + " passed, " + this.fail + " failed. " + this.r.getName() + " now leads Self Test.");
                LOG.info("SELFTEST RESULT: " + this.pass + " passed, " + this.fail + " failed");
                if (this.console) {
                    this.w.getMinecraftServer().initiateShutdown();
                }
            });
        }

        long treasuryBefore;
        BanditCamps.Camp camp;
        List<EntityBandit> raiders = new ArrayList<>();
        EntityMercenary merc;
        int raidHp;

        int countItems(BlockPos p) {
            TileEntity te = this.w.getTileEntity(p);
            int n = 0;
            if (te instanceof TileEntityChest) {
                for (int i = 0; i < ((TileEntityChest) te).getSizeInventory(); ++i) {
                    n += ((TileEntityChest) te).getStackInSlot(i).isEmpty() ? 0 : 1;
                }
            }
            return n;
        }

        List<EntityBandit> campBandits(int idx) {
            return this.w.getEntities(EntityBandit.class, b -> b.isEntityAlive() && b.camp == idx);
        }

        /** Food lost with one relic worn: over six bursts of 6 exhaustion, or while healing from 4 health for 40 s. */
        private int foodLost(TP t, Relics.Inv inv, int slot, String relic, boolean heal) {
            for (int i = 0; i < Relics.DEFS.length; ++i) {
                if (Relics.DEFS[i].id.equals(relic)) {
                    inv.setInventorySlotContents(slot, new ItemStack(Relics.ITEMS[i]));
                }
            }
            Gear.recompute(t);
            RelicFx.refresh(t);
            net.minecraft.util.FoodStats fs = t.getFoodStats();
            net.minecraft.nbt.NBTTagCompound full = new net.minecraft.nbt.NBTTagCompound();
            full.setInteger("foodLevel", 20);
            fs.readNBT(full);
            t.getEntityData().removeTag("ua_lexh");
            t.setHealth(heal ? 4.0f : t.getMaxHealth());
            for (int k = 0; k < (heal ? 800 : 100); ++k) {
                if (!heal && k % 10 == 1 && k < 60) {
                    fs.addExhaustion(6.0f);
                }
                RelicFx.onTick(new net.minecraftforge.fml.common.gameevent.TickEvent.PlayerTickEvent(net.minecraftforge.fml.common.gameevent.TickEvent.Phase.START, t));
                fs.onUpdate(t);
            }
            int lost = 20 - fs.getFoodLevel();
            inv.setInventorySlotContents(slot, ItemStack.EMPTY);
            fs.readNBT(full);
            t.setHealth(t.getMaxHealth());
            Gear.recompute(t);
            return lost;
        }

        float hit(TP p, EntityUAZombie t, float amount) {
            net.minecraftforge.event.entity.living.LivingHurtEvent ev = new net.minecraftforge.event.entity.living.LivingHurtEvent(t, DamageSource.causePlayerDamage(p), amount);
            Martial.onHurt(ev);
            return ev.getAmount();
        }

        List<EntityFaction> fighters = new ArrayList<>();
        EntityMercenary bait;

        /** Phases 4-5: faction mobs, bosses, lairs, Boss Compass, natural spawns, faction manuals, wraiths. */
        void factions() {
            long week = EntityUAZombie.week(this.w);
            double hpMul = 1.0 + Balance.get().weeklyHealth * Math.min(10, week);
            int okKinds = 0;
            for (int k = 0; k < EntityFaction.KINDS; ++k) {
                EntityFaction f = EntityFaction.create(this.w, k, false, this.s.getX() - 15.5, this.s.getY(), this.s.getZ() + 10.5);
                okKinds += Math.abs(f.getMaxHealth() - EntityFaction.HP[k] * hpMul) < 0.5 && Math.abs(f.width - EntityFaction.WIDTH[k]) < 0.01 && !f.isBoss() ? 1 : 0;
            }
            this.check(okKinds == EntityFaction.KINDS, "all " + EntityFaction.KINDS + " faction kinds set up (" + okKinds + ")");
            int okBoss = 0;
            for (int k : FactionLairs.BOSS) {
                EntityFaction b = EntityFaction.create(this.w, k, true, this.s.getX() - 15.5, this.s.getY(), this.s.getZ() + 10.5);
                okBoss += b.isBoss() && b.getMaxHealth() >= EntityFaction.BOSS_HP[k] && b.width > EntityFaction.WIDTH[k] && b.getName().equals(EntityFaction.BOSS_NAME[k]) ? 1 : 0;
            }
            this.check(okBoss == 4, "4 faction bosses set up (" + okBoss + ")");
            EntityFaction l1 = EntityFaction.create(this.w, EntityFaction.LEGIONARY, false, this.s.getX() + 0.5, this.s.getY(), this.s.getZ() + 0.5);
            EntityFaction l2 = EntityFaction.create(this.w, EntityFaction.BONE_ARCHER, false, this.s.getX() + 0.5, this.s.getY(), this.s.getZ() + 0.5);
            this.check(!l1.attackEntityFrom(DamageSource.causeMobDamage(l2), 5.0f), "no friendly fire inside a faction");
            // faction manuals in loot.json
            Loot.cfg.tables.put("ua_selftest", new ArrayList<>(java.util.Arrays.asList(Loot.Entry.special("manual_palm", 1, 1, 100))));
            List<ItemStack> got = Loot.roll("ua_selftest", new java.util.Random(1L));
            Loot.cfg.tables.remove("ua_selftest");
            this.check(got.size() == 1 && got.get(0).getItem() == Martial.MANUAL && Martial.manualStyle(got.get(0)) == Martial.PALM, "loot special manual_palm gives a Flowing Palm manual");
            // lair: build, guards, wake the boss, kill it
            BlockPos lp = this.w.getTopSolidOrLiquidBlock(this.s.add(10, 0, -75));
            FactionLairs.Lair lair = FactionLairs.create(this.w, lp, FactionLairs.LEGION, this.w.rand);
            FactionLairs.Data ld = FactionLairs.data(this.w);
            int idx = ld.lairs.indexOf(lair);
            this.check(this.countItems(FactionLairs.chestOf(lair)) > 0, "Legion Fort built with a filled chest");
            int guards = this.w.getEntities(EntityFaction.class, f -> f.isEntityAlive() && f.lair == idx).size();
            this.check(guards == 3, "lair guards posted (" + guards + ")");
            EntityFaction boss = FactionLairs.tryWake(this.w, ld, idx, true);
            this.check(boss != null && boss.isBoss() && boss.kind() == EntityFaction.BEARER && !lair.boss.isEmpty(), "the Bone Legate wakes at the fort");
            this.check(FactionLairs.tryWake(this.w, ld, idx, true) == null, "only one boss at a time");
            if (boss != null) {
                boss.attackEntityFrom(DamageSource.causePlayerDamage(this.c), 1.0e6f);
                int manuals = 0;
                for (net.minecraft.entity.item.EntityItem it : this.w.getEntities(net.minecraft.entity.item.EntityItem.class, e -> e.getDistanceSq(boss) < 16.0)) {
                    if (it.getItem().getItem() == Martial.MANUAL && Martial.manualStyle(it.getItem()) == Martial.STONE) {
                        ++manuals;
                    }
                    it.setDead();
                }
                // the Legate always drops one; its normal loot can roll another
                this.check(lair.cleared && manuals >= 1, "Legate down: lair cleared, Stone Fist manual dropped (" + manuals + ")");
            }
            // Boss Compass
            BlockPos cp = this.w.getTopSolidOrLiquidBlock(this.s.add(-30, 0, -75));
            FactionLairs.Lair cult = FactionLairs.create(this.w, cp, FactionLairs.CULT, this.w.rand);
            ItemStack comp = new ItemStack(ModItems.BOSS_COMPASS);
            this.place(this.c, this.s);
            FactionLairs.Lair aimed = ItemBossCompass.aim(comp, this.c);
            this.check(aimed == cult && comp.getTagCompound().getInteger("tx") == cult.x, "Boss Compass points at the standing Sanctum, not the cleared fort");
            comp.getTagCompound().setInteger("filter", 1 + FactionLairs.MUTANT);
            this.check(ItemBossCompass.aim(comp, this.c) == null && !comp.getTagCompound().hasKey("tx"), "compass set to Mutant Dens finds none");
            // natural spawns around a player: none inside the base, groups out in the wild
            int inBase = 0;
            for (int g = 0; g < FactionSpawner.GROUP.length; ++g) {
                for (net.minecraft.entity.EntityLiving e : FactionSpawner.spawn(this.w, this.c, g)) {
                    ++inBase;
                    e.setDead();
                }
            }
            this.check(inBase == 0, "no faction groups spawn inside a clan base (" + inBase + ")");
            // a flat clearing 38 blocks around the test spot, so every group finds solid ground whatever the seed put here
            BlockPos clear = this.w.getTopSolidOrLiquidBlock(this.s.add(-120, 0, 30));
            for (int dx = -38; dx <= 38; ++dx) {
                for (int dz = -38; dz <= 38; ++dz) {
                    this.w.setBlockState(clear.add(dx, -1, dz), Blocks.STONE.getDefaultState(), 2);
                    for (int dy = 0; dy < 14; ++dy) {
                        this.w.setBlockState(clear.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
            this.place(this.c, clear);
            // dead mobs stay counted until the next tick: lift the cap so every group gets its try
            int cap = Balance.get().factionCap;
            Balance.get().factionCap = 1000;
            int groups = 0;
            StringBuilder sb = new StringBuilder();
            for (int g = 0; g < FactionSpawner.GROUP.length; ++g) {
                List<net.minecraft.entity.EntityLiving> l = FactionSpawner.spawn(this.w, this.c, g);
                groups += l.isEmpty() ? 0 : 1;
                sb.append(FactionSpawner.GROUP[g]).append('=').append(l.size()).append(' ');
                for (net.minecraft.entity.EntityLiving e : l) {
                    e.setDead();
                }
            }
            Balance.get().factionCap = cap;
            this.check(groups >= 4, "faction groups spawn near a player (" + sb.toString().trim() + ")");
            // bosses in a fight: give them a mercenary to fight for 11 s
            this.bait = new EntityMercenary(this.w);
            BlockPos bp = this.s.add(-14, 0, -14);
            // a flat stone floor with open air for the fight, so a random hill, tree or pond can not stop the
            // bosses' moves (the High Priest raises zombies only onto open ground)
            for (int dx = -7; dx <= 15; ++dx) {
                for (int dz = -7; dz <= 11; ++dz) {
                    this.w.setBlockState(bp.add(dx, -1, dz), Blocks.STONE.getDefaultState(), 2);
                    for (int dy = 0; dy < 8; ++dy) {
                        this.w.setBlockState(bp.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
            this.bait.setLocationAndAngles(bp.getX() + 0.5, bp.getY(), bp.getZ() + 0.5, 0.0f, 0.0f);
            this.bait.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.MAX_HEALTH).setBaseValue(2000.0);
            this.bait.setHealth(2000.0f);
            this.w.spawnEntity(this.bait);
            for (int i = 0; i < 4; ++i) {
                EntityFaction b = EntityFaction.create(this.w, FactionLairs.BOSS[i], true, bp.getX() + 4.5 + i * 2, bp.getY(), bp.getZ() + 4.5);
                b.setAttackTarget(this.bait);
                this.w.spawnEntity(b);
                this.fighters.add(b);
            }
            EntityWraith wr = new EntityWraith(this.w);
            wr.setLocationAndAngles(bp.getX() + 0.5, bp.getY() + 2, bp.getZ() - 3.5, 0.0f, 0.0f);
            wr.scaled();
            wr.setAttackTarget(this.bait);
            this.w.spawnEntity(wr);
            this.check(wr.getMaxHealth() >= 30.0f, "a Wraith rises (" + wr.getMaxHealth() + " HP)");
            this.say("\u00a77[selftest] faction bosses fighting for 14 s...");
        }

        void factionsLater() {
            int alive = 0;
            for (EntityFaction b : this.fighters) {
                alive += b.isEntityAlive() ? 1 : 0;
            }
            float lost = this.bait.getMaxHealth() - this.bait.getHealth();
            this.check(alive == 4 && (lost > 0.0f || !this.bait.isEntityAlive()), "bosses fought without errors (bait lost " + lost + " HP)");
            EntityFaction priest = this.fighters.get(0);
            int raised = this.w.getEntities(EntityUAZombie.class, z -> z.isEntityAlive() && z.getEntityData().getInteger("ua_summoner") == priest.getEntityId()).size();
            // count every raise: the mercenary bait may already have killed them
            int ever = priest.getEntityData().getInteger("ua_raised");
            this.check(raised > 0 || ever > 0, "High Priest raised zombies (" + raised + " alive, " + ever + " raised" + (ever > 0 ? "" : String.format("; priest alive=%s at %s onGround=%s, %d ticks old", priest.isEntityAlive(), priest.getPosition(), priest.onGround, priest.ticksExisted)) + ")");
            for (EntityFaction b : this.w.getEntities(EntityFaction.class, e -> true)) {
                b.setDead();
            }
            for (EntityWraith b : this.w.getEntities(EntityWraith.class, e -> true)) {
                b.setDead();
            }
            for (EntityUAZombie z : this.w.getEntities(EntityUAZombie.class, z -> z.getEntityData().hasKey("ua_summoner"))) {
                z.setDead();
            }
            this.bait.setDead();
        }

        /** Food: food groups, eating, diet health, spoilage, salt, salting, Icebox, Cooking Pot. */
        void food() {
            TP p = new TP(this.w, "TestCook");
            this.place(p, this.s.add(18, 0, 18));
            long now = this.w.getTotalWorldTime();
            // food groups by name
            net.minecraft.item.Item pheasant = new net.minecraft.item.ItemFood(6, 0.6f, true).setRegistryName("undyingarcana", "selftest_pheasant_cooked");
            net.minecraft.item.Item peach = new net.minecraft.item.ItemFood(4, 0.3f, false).setRegistryName("undyingarcana", "selftest_peach");
            int gp = Food.groups(new ItemStack(pheasant)), gf = Food.groups(new ItemStack(peach));
            this.check(gp == 1 << Food.PROTEIN && gf == 1 << Food.FRUIT, "food groups: pheasant is Protein, peach is Fruit (" + gp + ", " + gf + ")");
            this.check(Food.groups(new ItemStack(Items.COOKIE)) == (1 << Food.GRAIN | 1 << Food.SWEET) && Food.groups(new ItemStack(Items.BAKED_POTATO)) == 1 << Food.VEG,
                    "vanilla foods: cookie Grain+Sweet, baked potato Vegetable");
            // eating
            p.getEntityData().removeTag(Food.TAG);
            Food.onFinish(new net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish(p, new ItemStack(Items.BREAD), 0, ItemStack.EMPTY));
            this.check(Math.abs(Food.group(p, Food.GRAIN) - 85.0f) < 0.01f && Food.group(p, Food.PROTEIN) == 50.0f, "eating bread fills Grain (50 -> " + Food.group(p, Food.GRAIN) + ")");
            ItemStack stew = new ItemStack(Food.STEW);
            net.minecraft.nbt.NBTTagCompound st = new net.minecraft.nbt.NBTTagCompound();
            st.setInteger("food", 10);
            st.setInteger("g", 1 << Food.PROTEIN | 1 << Food.VEG);
            stew.setTagCompound(st);
            Food.data(p).setFloat("n" + Food.VEG, 0.0f);
            Food.onFinish(new net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish(p, stew, 0, ItemStack.EMPTY));
            this.check(Math.abs(Food.group(p, Food.VEG) - 52.5f) < 0.01f, "stew counts x1.5 (Vegetable 0 -> " + Food.group(p, Food.VEG) + ")");
            // diet health
            for (int i = 0; i < Food.GROUP.length; ++i) {
                Food.data(p).setFloat("n" + i, 50.0f);
            }
            p.ticksExisted = 51;
            Food.onTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
            net.minecraft.entity.ai.attributes.AttributeModifier hm = p.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.MAX_HEALTH).getModifier(Food.HP_ID);
            this.check(hm != null && hm.getAmount() == 4.0, "balanced diet: +4 max health");
            Food.data(p).setFloat("n" + Food.FRUIT, 0.0f);
            p.ticksExisted = 91;
            Food.onTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
            hm = p.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.MAX_HEALTH).getModifier(Food.HP_ID);
            this.check(hm != null && hm.getAmount() == -2.0, "an empty group: -2 max health (" + (hm == null ? "-" : hm.getAmount()) + ")");
            // spoilage
            ItemStack beef = new ItemStack(Items.COOKED_BEEF, 5);
            ItemStack stamped = Food.check(beef, now);
            this.check(stamped != null && Food.freshness(stamped, now) > 0.99f && Food.life(beef) == 120000L, "new food gets a best-before date (cooked meat keeps 5 days)");
            ItemStack old = stamped == null ? null : Food.check(stamped, now + 130000L);
            this.check(old != null && old.getItem() == Food.SPOILED && old.getCount() == 5, "past the date it turns into Spoiled Food");
            // salt: one bucket back per 2 salt, also when taken one at a time
            p.getEntityData().removeTag("ua_salt_taken");
            int b1 = Food.saltTaken(p, 1), b2 = Food.saltTaken(p, 1), b3 = Food.saltTaken(p, 2), b4 = Food.saltTaken(p, 5);
            this.check(b1 == 0 && b2 == 1 && b3 == 1 && b4 == 2, "salt gives one bucket back per 2 salt, no extra from split stacks (" + b1 + b2 + b3 + b4 + ")");
            // salting
            net.minecraft.inventory.InventoryCrafting grid = new net.minecraft.inventory.InventoryCrafting(new net.minecraft.inventory.Container() {
                @Override
                public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer pl) {
                    return true;
                }
            }, 3, 3);
            grid.setInventorySlotContents(0, new ItemStack(Food.SALT_ITEM));
            grid.setInventorySlotContents(1, new ItemStack(Items.COOKED_BEEF));
            grid.setInventorySlotContents(2, new ItemStack(Items.COOKED_BEEF));
            Food.Salting rec = new Food.Salting();
            ItemStack salted = rec.matches(grid, this.w) ? rec.getCraftingResult(grid) : ItemStack.EMPTY;
            this.check(salted.getCount() == 2 && salted.getTagCompound() != null && salted.getTagCompound().getBoolean(Food.SALT) && Food.life(salted) == 360000L,
                    "salting 2 steaks: keeps 3x as long (" + (salted.isEmpty() ? "-" : Food.life(salted) / 24000L + " days") + ")");
            // Icebox, also while its chunk was unloaded
            BlockPos ib = this.s.add(20, 0, 16);
            this.w.setBlockState(ib, FoodBlocks.ICEBOX.getDefaultState());
            FoodBlocks.TileIcebox box = (FoodBlocks.TileIcebox) this.w.getTileEntity(ib);
            if (box != null && stamped != null) {
                box.setInventorySlotContents(0, stamped.copy());
                long bb = stamped.getTagCompound().getLong(Food.BB);
                box.preserve(now);
                box.preserve(now + 48000L);
                long bb2 = box.getStackInSlot(0).getTagCompound().getLong(Food.BB);
                this.check(bb2 - bb == 36000L, "Icebox: 2 days away cost the food only half a day (" + (bb2 - bb) + " ticks back)");
            } else {
                this.check(false, "Icebox placed");
            }
            this.w.setBlockToAir(ib);
            // Cooking Pot
            BlockPos pp = this.s.add(16, 1, 20);
            this.w.setBlockState(pp.down(), Blocks.MAGMA.getDefaultState());
            this.w.setBlockState(pp, FoodBlocks.POT.getDefaultState());
            FoodBlocks.TilePot pot = (FoodBlocks.TilePot) this.w.getTileEntity(pp);
            if (pot == null) {
                this.check(false, "Cooking Pot placed");
                return;
            }
            p.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
            pot.use(p);
            for (net.minecraft.item.Item it : new net.minecraft.item.Item[]{Items.COOKED_BEEF, Items.CARROT, Items.APPLE, Items.BREAD}) {
                p.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, new ItemStack(it));
                pot.use(p);
            }
            for (int i = 0; i < 400; ++i) {
                pot.update();
            }
            if (pot.ready()) {
                pot.finish(); // the first bowl does this
            }
            this.check(pot.result != null && "Hunter's Feast".equals(pot.result.getString("name")) && pot.servings == 2 && pot.result.getInteger("buff") == 2
                    && pot.result.getInteger("food") == 13 && pot.result.getInteger("meal") == Food.M_FEAST && pot.result.getInteger("tier") == 3, "Cooking Pot: 4 groups make 2 Hunter's Feasts (" + (pot.result == null ? "-" : pot.result.getString("name") + ", food " + pot.result.getInteger("food")) + ")");
            p.inventory.clear();
            p.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, new ItemStack(Items.BOWL, 2));
            pot.use(p);
            pot.use(p);
            int stews = 0;
            for (int i = 0; i < p.inventory.getSizeInventory(); ++i) {
                stews += p.inventory.getStackInSlot(i).getItem() == Food.STEW ? p.inventory.getStackInSlot(i).getCount() : 0;
            }
            this.check(stews == 2 && pot.result == null, "both servings taken with bowls, the pot is empty again (" + stews + ")");
            this.w.setBlockToAir(pp);
            this.w.setBlockToAir(pp.down());
            CookSelfTest.run(this, p, pp);
            TutorialSelfTest.run(this);
            TrainingSelfTest.run(this);
            StorySelfTest.run(this);
            this.stamina(now);
            this.economy(now);
        }

        /** 0.6.0: Soul Coin balance, clan-shared quests, the new relics and sets. */
        void economy(long now) {
            java.util.Random rng = new java.util.Random(7L);
            // ---- coins
            int low = 99;
            for (int i = 0; i < 40; ++i) {
                low = Math.min(low, Coins.zombieCoins(ZType.WALKER, rng));
            }
            this.check(low >= 1 && Coins.zombieCoins(ZType.NECROMANCER, rng) >= 4, "every common zombie pays at least 1 coin, necromancers 4+");
            long week = EntityUAZombie.week(this.w);
            int sc = Coins.scaled(this.w, 100, rng);
            int want = Math.round(100.0f * (1.0f + Math.min(Balance.get().coinWeekMax, Balance.get().coinPerWeek * week)) * (ZombieDirector.isBloodMoon(this.w) ? Balance.get().bloodMoonCoinMult : 1.0f));
            this.check(Math.abs(sc - want) <= 1, "kill coins grow with the week (" + sc + " for week " + week + ")");
            this.check(Clans.FOUND_COST == 300 && Clans.UP_COINS[5] == 3200 && EntityClanNPC.WAGE[0] == 12, "cheaper base: found 300, level 5 costs 3200, guard wage 12");
            TP hunter = new TP(this.w, "TestBountyHunter");
            this.place(hunter, this.s.add(-18, 0, 14));
            EntityBandit chief = new EntityBandit(this.w);
            chief.setup(EntityBandit.CHIEF);
            chief.setPosition(hunter.posX + 2, hunter.posY, hunter.posZ);
            int before = Coins.balance(hunter);
            Coins.onDrops(new net.minecraftforge.event.entity.living.LivingDropsEvent(chief, DamageSource.causePlayerDamage(hunter), new ArrayList<>(), 0, true));
            int got = Coins.balance(hunter) - before;
            this.check(got >= 15, "a bandit chief pays 15-25 coins (" + got + ")");
            EntityWraith wr = new EntityWraith(this.w);
            wr.setPosition(hunter.posX + 2, hunter.posY, hunter.posZ);
            before = Coins.balance(hunter);
            Coins.onDrops(new net.minecraftforge.event.entity.living.LivingDropsEvent(wr, DamageSource.causePlayerDamage(hunter), new ArrayList<>(), 0, true));
            this.check(Coins.balance(hunter) - before >= 3, "a wraith pays 3-5 coins (" + (Coins.balance(hunter) - before) + ")");
            this.check("chief".equals(RelicFx.dropKey(chief)) && "wraith".equals(RelicFx.dropKey(wr)), "legendary drop sources: chief, wraith");

            // ---- clan-shared quests (a and b left the test clan earlier: a fresh clan of two)
            Clans.Data cd = Clans.data(this.w);
            Clans.Clan qc = new Clans.Clan();
            qc.id = "selftest-quests";
            qc.name = "Quest Test";
            for (TP m : new TP[]{this.a, this.b}) {
                String u = m.getUniqueID().toString();
                qc.members.put(u, m == this.a ? Clans.ROLE_LEADER : Clans.ROLE_MEMBER);
                qc.names.put(u, m.getName());
                cd.byPlayer.put(u, qc.id);
            }
            cd.clans.put(qc.id, qc);
            QuestDefs.Quest q = new QuestDefs.Quest();
            q.id = "ua_selftest_shared";
            q.title = "Shared Test";
            QuestDefs.Goal g1 = new QuestDefs.Goal();
            g1.type = "kill";
            g1.target = "minecraft:zombie";
            g1.count = 5;
            QuestDefs.Goal g2 = new QuestDefs.Goal();
            g2.type = "craft";
            g2.target = "minecraft:stick";
            g2.count = 4;
            q.goals.add(g1);
            q.goals.add(g2);
            q.xp = 10;
            java.util.LinkedHashMap<String, QuestDefs.Quest> all = new java.util.LinkedHashMap<>(QuestDefs.ALL);
            all.put(q.id, q);
            Map<String, QuestDefs.Quest> old = QuestDefs.ALL;
            QuestDefs.ALL = all;
            try {
                this.place(this.a, this.s.add(2, 0, 2));
                for (int i = 0; i < 3; ++i) {
                    net.minecraft.entity.monster.EntityZombie z = new net.minecraft.entity.monster.EntityZombie(this.w);
                    z.setPosition(this.a.posX, this.a.posY, this.a.posZ);
                    Quests.onKill(new net.minecraftforge.event.entity.living.LivingDeathEvent(z, DamageSource.causePlayerDamage(this.a)));
                }
                int[] pb = Quests.progress(this.b, q);
                int[] pc = Quests.progress(this.c, q);
                this.check(pb[0] == 3 && pc[0] == 0, "3 kills by the leader count for a clan mate (" + pb[0] + "/5), not for outsiders (" + pc[0] + ")");
                for (int i = 0; i < 2; ++i) {
                    net.minecraft.entity.monster.EntityZombie z = new net.minecraft.entity.monster.EntityZombie(this.w);
                    z.setPosition(this.b.posX, this.b.posY, this.b.posZ);
                    Quests.onKill(new net.minecraftforge.event.entity.living.LivingDeathEvent(z, DamageSource.causePlayerDamage(this.b)));
                }
                Quests.onCraft(new net.minecraftforge.fml.common.gameevent.PlayerEvent.ItemCraftedEvent(this.b, new ItemStack(Items.STICK, 4), new net.minecraft.inventory.InventoryBasic("t", false, 1)));
                this.check(Quests.complete(this.a, q) && Quests.complete(this.b, q) && !Quests.complete(this.c, q), "kills and crafting add up: the quest is complete for the whole clan");
                Quests.act(this.a, 0, q.id);
                Quests.act(this.b, 0, q.id);
                this.check(Quests.claimed(this.a, q) && Quests.claimed(this.b, q), "each member claims the reward for themselves");
            } finally {
                QuestDefs.ALL = old;
            }

            // ---- relics
            this.check(Relics.DEFS.length == 166 && "stormcrown".equals(Relics.DEFS[RelicFx.STORMCROWN].id) && "relic_phoenix_feather".equals(Relics.DEFS[RelicFx.PHOENIX_FEATHER].id)
                    && "bloodmoon_chalice".equals(Relics.DEFS[RelicFx.CHALICE].id) && "ring_sinner".equals(Relics.DEFS[RelicFx.SINNER_RING].id)
                    && "clan_banner".equals(Relics.DEFS[RelicFx.CLAN_BANNER].id) && "relic_bulwark".equals(Relics.DEFS[RelicFx.BULWARK].id), "166 relics with the expected ids (" + Relics.DEFS.length + ")");
            int missing = 0;
            int legends = 0;
            String lost = "";
            java.util.Set<String> ids = new java.util.HashSet<>();
            for (Relics.Def x : Relics.DEFS) {
                ids.add(x.id);
                if (x.legend && x.dropFrom.startsWith("e:") && !net.minecraftforge.fml.common.registry.ForgeRegistries.ENTITIES.containsKey(new net.minecraft.util.ResourceLocation("undyingarcana", x.dropFrom.substring(2)))
                        || x.legend && (x.dropChance <= 0.0f || Relics.sourceName(x.dropFrom).equals(Relics.sourceName("?")))) {
                    lost += " " + x.id;
                }
                if (ClanSelfTest.class.getResource("/assets/undyingarcana/models/item/" + x.id + ".json") == null
                        || ClanSelfTest.class.getResource("/assets/undyingarcana/textures/items/" + x.id + ".png") == null) {
                    ++missing;
                    LOG.info("  no art for " + x.id);
                }
                if (x.legend) ++legends;
            }
            this.check(missing == 0 && legends == 26 && ids.size() == Relics.DEFS.length, "every relic has its own id, a model and a texture (" + missing + " missing), 26 legendaries (" + legends + ")");
            this.check(lost.isEmpty(), "every legendary relic drops from a foe that exists, and its tooltip says which" + lost);
            boolean legendSold = false;
            boolean recallSold = false;
            for (Shop.Offer o : Shop.offers.offers) {
                for (Relics.Def x : Relics.DEFS) {
                    if (o.item.equals("undyingarcana:" + x.id) && x.legend) legendSold = true;
                }
                recallSold |= o.item.equals("undyingarcana:relic_recall");
            }
            boolean legendRolled = false;
            for (int i = 0; i < 400; ++i) {
                legendRolled |= Relics.DEFS[Relics.defOf(Relics.random(rng))].legend;
            }
            this.check(recallSold && !legendSold && !legendRolled, "new relics are in the shop, legendaries are never sold or rolled");
            int[] slots = new int[13];
            for (int k : Relics.SLOT_KIND) {
                slots[k]++;
            }
            int badSets = 0;
            for (int st = 0; st < Relics.SET.length; ++st) {
                int[] per = new int[13];
                int n = 0;
                for (Relics.Def x : Relics.DEFS) {
                    if (x.set != st) continue;
                    per[x.kind]++;
                    ++n;
                }
                boolean ok = n >= Relics.SET_BONUS[st].length + 1;
                for (int k = 0; k < 13; ++k) {
                    ok &= per[k] <= slots[k];
                }
                if (!ok) {
                    ++badSets;
                    LOG.info("  set " + Relics.SET[st] + " cannot be worn in full (" + n + " pieces)");
                }
            }
            this.check(Relics.SET.length == 17 && badSets == 0, "17 sets, each wearable in full with enough pieces for every tier");

            TP t = new TP(this.w, "TestRelics");
            this.place(t, this.s.add(-18, 0, -14));
            Relics.Inv inv = Relics.inv(t);
            net.minecraft.entity.monster.EntityZombie dummy = new net.minecraft.entity.monster.EntityZombie(this.w);
            dummy.setPosition(t.posX + 2, t.posY, t.posZ);
            inv.setInventorySlotContents(1, new ItemStack(Relics.ITEMS[RelicFx.BERSERKER_EARRING]));
            Gear.recompute(t);
            RelicFx.refresh(t);
            float full = this.hit(t, dummy, 10.0f);
            t.setHealth(5.0f);
            RelicFx.refresh(t);
            float lowHp = this.hit(t, dummy, 10.0f);
            this.check(full == 10.0f && Math.abs(lowHp - 12.5f) < 0.01f, "Berserker's Earring: +25% only below 35% health (" + full + " / " + lowHp + ")");
            t.setHealth(20.0f);
            inv.setInventorySlotContents(9, new ItemStack(Relics.ITEMS[RelicFx.BLOODTHIRST]));
            Gear.recompute(t);
            RelicFx.attributes(t);
            t.setHealth(t.getMaxHealth());
            RelicFx.refresh(t);
            float thirst = this.hit(t, dummy, 10.0f);
            this.check(Math.abs(t.getMaxHealth() - 14.0f) < 0.01f && Math.abs(thirst - 14.0f) < 0.01f, "cursed Bloodthirst Ring: +40% damage, -30% max health (" + t.getMaxHealth() + " hp, " + thirst + " dmg)");
            inv.setInventorySlotContents(9, ItemStack.EMPTY);
            inv.setInventorySlotContents(1, ItemStack.EMPTY);
            Gear.recompute(t);
            RelicFx.attributes(t);
            this.check(t.getMaxHealth() == 20.0f, "taking the ring off restores max health");
            // a set: Frostborn 3 pieces
            inv.setInventorySlotContents(3, new ItemStack(Relics.ITEMS[Relics.FROST_CLOAK]));
            inv.setInventorySlotContents(6, new ItemStack(Relics.ITEMS[RelicFx.FROST_GLOVES]));
            inv.setInventorySlotContents(7, new ItemStack(Relics.ITEMS[RelicFx.FROSTWALKER]));
            Gear.recompute(t);
            dummy.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.SLOWNESS, 100, 0));
            float slowed = RelicFx.sum(t, RelicFx.DMG, dummy);
            dummy.clearActivePotions();
            this.check(Relics.set(t, RelicFx.FROST) == 3 && slowed == 20.0f && RelicFx.sum(t, RelicFx.DMG, dummy) == 0.0f, "Frostborn 3 pieces: +20% damage to slowed enemies only");
            for (int i = 0; i < 18; ++i) {
                inv.setInventorySlotContents(i, ItemStack.EMPTY);
            }
            // Pact of Ruin softens curses
            inv.setInventorySlotContents(0, new ItemStack(Relics.ITEMS[RelicFx.GLASS_CIRCLET]));
            inv.setInventorySlotContents(3, new ItemStack(Relics.ITEMS[RelicFx.DOOMED_CLOAK]));
            Gear.recompute(t);
            float drRuin = RelicFx.sum(t, RelicFx.DR, null);
            this.check(Relics.set(t, RelicFx.RUIN) == 2 && drRuin > -75.0f && drRuin < -50.0f, "Pact of Ruin 2 pieces: curse downsides 25% weaker (" + drRuin + "% instead of -75%)");
            for (int i = 0; i < 18; ++i) {
                inv.setInventorySlotContents(i, ItemStack.EMPTY);
            }
            inv.setInventorySlotContents(4, new ItemStack(Relics.ITEMS[RelicFx.MERCHANT_BELT]));
            inv.setInventorySlotContents(11, new ItemStack(Relics.ITEMS[RelicFx.BOUNTY_LEDGER]));
            inv.setInventorySlotContents(12, new ItemStack(Relics.ITEMS[RelicFx.SECOND_WIND]));
            Gear.recompute(t);
            this.check(RelicFx.price(t, 100) == 90 && Math.abs(RelicFx.coinMult(t, chief) - 1.6f) < 0.01f && Math.abs(RelicFx.coinMult(t, dummy) - 1.1f) < 0.01f,
                    "Merchant's Belt -10% prices; Bounty Ledger +50% from a chief; Bounty Hunter 2 pieces +10% coins");
            this.check(RelicFx.recover(t) == 0.15f, "Second Wind Charm: breath back at 15% stamina");
            for (int i = 0; i < 18; ++i) {
                inv.setInventorySlotContents(i, ItemStack.EMPTY);
            }
            // hunger: bursts of 6 exhaustion (one natural heal each), then real healing
            int plain = this.foodLost(t, inv, 4, "", false), slow = this.foodLost(t, inv, 4, "forager_belt", false);
            int fast = this.foodLost(t, inv, 4, "gluttony_belt", false), none = this.foodLost(t, inv, 2, "hollow_amulet", false);
            this.check(plain == 8 && slow == 6 && fast == 17 && none == 0, "hunger relics count every burst: plain -" + plain + " food, Forager's Belt -" + slow + ", Gluttony Belt -" + fast + ", Hollow Amulet -" + none);
            int healing = this.foodLost(t, inv, 2, "", true), hollow = this.foodLost(t, inv, 2, "hollow_amulet", true);
            this.check(healing > 0 && hollow == 0, "Hollow Amulet: healing up costs no food (-" + hollow + " instead of -" + healing + ")");
            inv.setInventorySlotContents(12, new ItemStack(Relics.ITEMS[RelicFx.PHYLACTERY]));
            Gear.recompute(t);
            net.minecraftforge.event.entity.living.LivingDeathEvent de = new net.minecraftforge.event.entity.living.LivingDeathEvent(t, DamageSource.GENERIC);
            RelicFx.onDeath(de);
            this.check(de.isCanceled() && Math.abs(t.getHealth() - 10.0f) < 0.01f, "Lich's Phylactery cheats death at 50% health");
            inv.setInventorySlotContents(12, ItemStack.EMPTY);
            Gear.recompute(t);
            // actives
            t.setHealth(20.0f);
            this.check(RelicFx.fire(t, RelicFx.BLOOD_PACT) && Math.abs(t.getHealth() - 14.0f) < 0.01f && t.isPotionActive(net.minecraft.init.MobEffects.STRENGTH), "Blood Pact: 30% health for Strength II");
            this.w.spawnEntity(dummy);
            boolean nova = RelicFx.fire(t, RelicFx.FROST_NOVA);
            net.minecraft.potion.PotionEffect sl = dummy.getActivePotionEffect(net.minecraft.init.MobEffects.SLOWNESS);
            this.check(nova && sl != null && sl.getAmplifier() == 3, "Frost Nova slows enemies nearby (Slowness IV)");
            dummy.setDead();
            double x0 = t.posX;
            double z0 = t.posZ;
            boolean rec = RelicFx.fire(t, RelicFx.RECALL);
            this.check(rec && (Math.abs(t.posX - x0) > 1.0 || Math.abs(t.posZ - z0) > 1.0), "Recall without a clan or bed takes you to spawn (" + t.lastStatus + ")");
            // clan relic: Oathbound Ring needs a clan mate near
            Relics.Inv ia = Relics.inv(this.a);
            ia.setInventorySlotContents(9, new ItemStack(Relics.ITEMS[RelicFx.OATH_RING]));
            Gear.recompute(this.a);
            this.place(this.a, this.s.add(10, 0, 10));
            this.place(this.b, this.s.add(12, 0, 10));
            this.w.playerEntities.add(this.b);
            RelicFx.refresh(this.a);
            float near = RelicFx.sum(this.a, RelicFx.DMG, null);
            this.place(this.b, this.s.add(40, 0, 10));
            RelicFx.refresh(this.a);
            float far = RelicFx.sum(this.a, RelicFx.DMG, null);
            this.w.playerEntities.remove(this.b);
            ia.setInventorySlotContents(9, ItemStack.EMPTY);
            Gear.recompute(this.a);
            this.check(near == 8.0f && far == 0.0f, "Oathbound Ring: +8% damage only with a clan mate within 16 blocks (" + near + " / " + far + ")");
            cd.clans.remove(qc.id);
            cd.byPlayer.remove(this.a.getUniqueID().toString());
            cd.byPlayer.remove(this.b.getUniqueID().toString());
            cd.markDirty();
        }

        float hit(EntityPlayer p, EntityLivingBase t, float amount) {
            net.minecraftforge.event.entity.living.LivingHurtEvent ev = new net.minecraftforge.event.entity.living.LivingHurtEvent(t, DamageSource.causePlayerDamage(p), amount);
            RelicFx.onHurt(ev);
            return ev.getAmount();
        }

        int[] dish(net.minecraft.item.Item... items) {
            List<ItemStack> in = new ArrayList<>();
            int mask = 0;
            for (net.minecraft.item.Item it : items) {
                ItemStack s = new ItemStack(it);
                in.add(s);
                mask |= Food.groups(s);
            }
            return FoodBlocks.recipe(in, mask);
        }

        /** Stamina for everyday moves, winded state, food and stamina, Well Fed meals, stacking, pot recipes. */
        void stamina(long now) {
            TP q = new TP(this.w, "TestRunner");
            this.place(q, this.s.add(18, 0, 14));
            q.getEntityData().removeTag(Food.TAG);
            Power.setFocus(q, 100.0f);
            q.setSprinting(true);
            Exertion.pulse(q);
            this.check(Math.abs(Power.focus(q) - 99.0f) < 0.01f && !Exertion.winded(q), "sprinting costs stamina (5 a second): 100 -> " + Power.focus(q));
            this.check(Exertion.swingCost(4.0) == 4 && Exertion.swingCost(1.6) == 6 && Exertion.swingCost(0.9) == 10, "swing cost by weapon speed: fist 4, sword 6, axe 10");
            Power.setFocus(q, 3.0f);
            Exertion.spend(q, Exertion.JUMP);
            net.minecraft.entity.ai.attributes.IAttributeInstance as = q.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.ATTACK_SPEED);
            this.check(Exertion.winded(q) && Power.focus(q) == 0.0f && as.getModifier(Exertion.SLOW_ID) != null, "running dry leaves you winded, swings slow down");
            net.minecraft.entity.monster.EntityZombie dummy = new net.minecraft.entity.monster.EntityZombie(this.w);
            net.minecraftforge.event.entity.living.LivingHurtEvent hev = new net.minecraftforge.event.entity.living.LivingHurtEvent(dummy, DamageSource.causePlayerDamage(q), 10.0f);
            Exertion.onHurt(hev);
            this.check(hev.getAmount() == 5.0f, "winded hits do half damage (" + hev.getAmount() + ")");
            q.setSprinting(true);
            Exertion.pulse(q);
            this.check(!q.isSprinting(), "winded: no sprinting");
            Power.setFocus(q, Power.maxFocus(q) * 0.31f);
            Exertion.pulse(q);
            this.check(!Exertion.winded(q) && as.getModifier(Exertion.SLOW_ID) == null, "back to 30% stamina: breath caught");
            // food and stamina
            for (int i = 0; i < Food.GROUP.length; ++i) {
                Food.data(q).setFloat("n" + i, 50.0f);
            }
            q.getFoodStats().setFoodLevel(20);
            int full = Power.maxFocus(q);
            this.check(Math.abs(Food.staminaRegenMul(q) - 1.15f) < 0.001f && Food.staminaBonus(q) == 20, "balanced diet: +20 max stamina, regen x1.15");
            q.getFoodStats().setFoodLevel(5);
            int hungry = Power.maxFocus(q);
            this.check(hungry < full && Math.abs(Food.staminaRegenMul(q) - 0.575f) < 0.001f, "hungry: less max stamina (" + full + " -> " + hungry + "), regen halved");
            q.getFoodStats().setFoodLevel(20);
            // Well Fed
            this.check(Food.mealOf(new ItemStack(Items.COOKED_BEEF)) == Food.M_MIGHT * 10 + 1 && Food.mealOf(new ItemStack(Items.BEEF)) == 0
                    && Food.mealOf(new ItemStack(Items.BREAD)) == Food.M_ENDURANCE * 10 + 1 && Food.mealOf(new ItemStack(Items.COOKIE)) == Food.M_FOCUS * 10 + 1
                    && Food.mealOf(new ItemStack(Items.BAKED_POTATO)) == Food.M_FRESH * 10 + 1 && Food.mealOf(new ItemStack(Items.MUSHROOM_STEW)) == Food.M_FRESH * 10 + 2,
                    "meal buffs: cooked meat Might, bread Endurance, cookie Focus, baked potato Freshness, raw meat none");
            Food.onFinish(new net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish(q, new ItemStack(Items.COOKED_BEEF), 0, ItemStack.EMPTY));
            this.check(Food.meal(q) == Food.M_MIGHT && Food.staminaBonus(q) == 35 && Food.mealLeft(q) == 6000, "steak: Well Fed Might, +15 max stamina for 5 min (" + Food.staminaBonus(q) + ")");
            Food.applyMeal(q, Food.M_FEAST, 3);
            Food.onFinish(new net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish(q, new ItemStack(Items.COOKIE), 0, ItemStack.EMPTY));
            this.check(Food.meal(q) == Food.M_FEAST, "a cookie doesn't replace a Hunter's Feast");
            ItemStack dishStew = new ItemStack(Food.STEW);
            net.minecraft.nbt.NBTTagCompound dt = new net.minecraft.nbt.NBTTagCompound();
            dt.setInteger("food", 10);
            dt.setInteger("g", 0);
            dt.setInteger("meal", Food.M_FRESH);
            dt.setInteger("tier", 3);
            dishStew.setTagCompound(dt);
            q.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.init.MobEffects.HUNGER, 600, 0));
            Food.onFinish(new net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish(q, dishStew, 0, ItemStack.EMPTY));
            this.check(Food.meal(q) == Food.M_FRESH && Math.abs(Food.thirstMul(q) - 0.55f) < 0.001f && q.getActivePotionEffect(net.minecraft.init.MobEffects.HUNGER) == null,
                    "Chicken Soup: Freshness x1.5 (thirst x" + Food.thirstMul(q) + "), cures Hunger");
            // stacking
            q.inventory.clear();
            q.inventory.currentItem = 0;
            long bucket = Food.BUCKET;
            long ba = (now / bucket + 20L) * bucket, bb = (now / bucket + 10L) * bucket;
            ItemStack a = new ItemStack(Items.COOKED_BEEF, 10), b = new ItemStack(Items.COOKED_BEEF, 20), c = new ItemStack(Items.COOKED_BEEF, 5);
            for (Object[] o : new Object[][]{{a, ba}, {b, bb}, {c, ba}}) {
                ItemStack st = (ItemStack) o[0];
                net.minecraft.nbt.NBTTagCompound t = new net.minecraft.nbt.NBTTagCompound();
                t.setLong(Food.BB, (Long) o[1]);
                t.setLong(Food.LIFE, 120000L);
                st.setTagCompound(t);
            }
            c.getTagCompound().setBoolean(Food.SALT, true);
            q.inventory.mainInventory.set(0, a);
            q.inventory.mainInventory.set(5, b);
            q.inventory.mainInventory.set(7, c);
            Food.spoil(q);
            long avg = (ba * 10L + bb * 20L) / 30L;
            long want = (avg + bucket / 2L) / bucket * bucket;
            ItemStack m0 = q.inventory.mainInventory.get(0);
            this.check(m0.getCount() == 30 && q.inventory.mainInventory.get(5).isEmpty() && m0.getTagCompound().getLong(Food.BB) == want
                    && q.inventory.mainInventory.get(7).getCount() == 5, "same food joins one stack, date averaged; salted food stays apart (" + m0.getCount() + ")");
            // pot recipes
            int[] r1 = this.dish(Items.BEEF, Items.POTATO), r2 = this.dish(Items.CHICKEN, Items.CARROT), r3 = this.dish(Items.FISH, Items.CARROT),
                    r4 = this.dish(Items.APPLE, Items.APPLE, Items.SUGAR), r5 = this.dish(Items.WHEAT, Items.SUGAR), r6 = this.dish(Items.COOKED_BEEF, Items.CARROT, Items.APPLE, Items.BREAD);
            this.check(r1 != null && r1[0] == 0 && r1[1] == Food.M_MIGHT && r2 != null && r2[0] == 1 && r3 != null && r3[0] == 2 && r3[1] == Food.M_ENDURANCE
                    && r4 != null && r4[0] == 3 && r4[1] == Food.M_SWIFT && r5 != null && r5[0] == 4 && r5[1] == Food.M_FOCUS && r6 != null && r6[0] == 5 && r6[2] == 3,
                    "pot recipes: Steak & Potatoes, Chicken Soup, Fisherman's Stew, Fruit Compote, Sweet Porridge, Hunter's Feast");
            this.check(FoodBlocks.ingredient(new ItemStack(Items.SUGAR)) && FoodBlocks.ingredient(new ItemStack(Items.DYE, 1, 3)) && !FoodBlocks.ingredient(new ItemStack(Items.DYE, 1, 1))
                    && Food.groups(new ItemStack(Items.DYE, 1, 3)) == 1 << Food.SWEET, "sugar and cocoa go in the pot, other dyes don't");
        }

        /** Phase 3: quick switch and Flow, mastery rewards, Insight, Iron Greaves, stance finishers. */
        void martial() {
            TP m = new TP(this.w, "TestMonk");
            this.place(m, this.s.add(-10, 0, -10));
            net.minecraft.nbt.NBTTagCompound d = Stats.data(m);
            d.setInteger("ma_learn", 63);
            d.setInteger("ma_style", 0);
            Martial.quickSwitch(m, -1);
            this.check(Martial.style(m) == 1 && Martial.inFlow(m), "quick switch to the next style starts Flow (" + m.lastStatus + ")");
            Martial.quickSwitch(m, 0);
            this.check(Martial.style(m) == 0, "switch straight to a chosen style");
            d.setInteger("ma_mx0", 600);
            this.check(Martial.mastery(m, 0) == 2 && Martial.comboWindow(m) == 45 && Martial.finisherHit(m) == 4, "mastery II widens the combo window");
            d.setInteger("ma_mx0", 1500);
            this.check(Martial.finisherHit(m) == 3, "mastery III: finisher on the 3rd hit");
            ItemStack man = Martial.manual(0);
            m.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, man);
            m.setSneaking(true);
            Martial.MANUAL.onItemRightClick(this.w, m, net.minecraft.util.EnumHand.MAIN_HAND);
            m.setSneaking(false);
            this.check(d.getInteger("ma_mx0") == 1500 + Martial.INSIGHT && man.isEmpty(), "a known manual turns into Insight (+" + Martial.INSIGHT + ")");
            m.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, ItemStack.EMPTY);
            // greaves: Iron Leg hits
            EntityUAZombie dummy = new EntityUAZombie(this.w);
            dummy.setLocationAndAngles(m.posX + 1.5, m.posY, m.posZ, 0.0f, 0.0f);
            dummy.setup(ZType.BRUTE, 0, false, false);
            d.setInteger("ma_style", 1);
            d.setInteger("ma_mx1", 0);
            float plain = this.hit(m, dummy, 10.0f);
            m.setItemStackToSlot(net.minecraft.inventory.EntityEquipmentSlot.FEET, new ItemStack(Martial.GREAVES));
            float boots = this.hit(m, dummy, 10.0f);
            this.check(Martial.wearsGreaves(m) && Math.abs(boots - (plain + 2.0f) * 1.2f) < 0.01f, "Iron Greaves power up Iron Leg hits (" + plain + " -> " + boots + ")");
            // stance finisher: fresh fighter, Brawler mastery III, sprinting
            TP f = new TP(this.w, "TestBrawler");
            this.place(f, this.s.add(-10, 0, -10));
            net.minecraft.nbt.NBTTagCompound fd = Stats.data(f);
            fd.setInteger("ma_style", 0);
            fd.setInteger("ma_mx0", 1500);
            f.setSprinting(true);
            float h1 = this.hit(f, dummy, 10.0f);
            float h2 = this.hit(f, dummy, 10.0f);
            float h3 = this.hit(f, dummy, 10.0f);
            this.check(f.lastStatus.contains(Martial.STANCE_NAME[0]) && h3 > h2 * 1.9f, "sprint finisher on the 3rd hit: Rushing Strike (" + h1 + ", " + h2 + ", " + h3 + ")");
            f.setSprinting(false);
            f.setSneaking(true);
            this.hit(f, dummy, 10.0f);
            this.hit(f, dummy, 10.0f);
            this.hit(f, dummy, 10.0f);
            this.check(f.lastStatus.contains(Martial.STANCE_NAME[2]) && dummy.isPotionActive(net.minecraft.init.MobEffects.SLOWNESS), "sneak finisher: Low Sweep slows (" + f.lastStatus + ")");
            f.setSneaking(false);
            fd.setInteger("ma_mx0", Martial.MASTERY[5]);
            f.getEntityData().setLong("ua_flow_until", 0L);
            this.hit(f, dummy, 10.0f);
            this.hit(f, dummy, 10.0f);
            this.hit(f, dummy, 10.0f);
            this.check(Martial.inFlow(f), "mastery V: finishers start Flow");
            String v = Martial.view(m);
            this.check(v.contains("\"learned\":63") && v.contains("\"greaves\":true"), "Martial screen data (" + v + ")");
        }

        /** Phase 0 configs, bandit camps, raids, mercenaries, biome zombies. */
        void phase2() {
            this.at(1, () -> {
                this.check(!Loot.load().contains("\u00a7c") && Loot.file().exists(), "loot.json written and loaded");
                this.check(!Balance.load().contains("\u00a7c") && Balance.file().exists(), "balance.json written and loaded");
                java.util.Random rnd = new java.util.Random(7L);
                int got = 0;
                for (int i = 0; i < 10; ++i) {
                    got += Loot.roll("bandit_camp_chest", rnd).size();
                }
                this.check(got > 0, "bandit_camp_chest table gives items (" + got + " in 10 rolls)");
                // biome zombies
                this.check(BiomeZombies.forBiome(this.w.getMinecraftServer().getWorld(-1), BlockPos.ORIGIN) == BiomeZombies.CINDER, "Nether zombies take the Cinder form");
                TP victim = new TP(this.w, "TestVictim");
                this.place(victim, this.s.add(-20, 0, 0));
                String[] want = {"", "slowness", "hunger", "poison", ""};
                for (int v = 1; v <= 4; ++v) {
                    EntityUAZombie z = new EntityUAZombie(this.w);
                    z.setLocationAndAngles(victim.posX + 1.0, victim.posY, victim.posZ, 0.0f, 0.0f);
                    z.setVariant(v);
                    z.setup(ZType.WALKER, 0, true, false);
                    this.w.spawnEntity(z);
                    victim.clearActivePotions();
                    victim.extinguish();
                    victim.setHealth(victim.getMaxHealth());
                    BiomeZombies.onHit(z, victim);
                    boolean ok = v == BiomeZombies.FROST ? victim.isPotionActive(net.minecraft.init.MobEffects.SLOWNESS)
                            : v == BiomeZombies.HUSK ? victim.isPotionActive(net.minecraft.init.MobEffects.HUNGER)
                            : v == BiomeZombies.BOG ? victim.isPotionActive(net.minecraft.init.MobEffects.POISON) : victim.isBurning();
                    this.check(ok && z.getName().startsWith(BiomeZombies.NAMES[v]), BiomeZombies.NAMES[v] + " zombie on-hit effect (" + z.getName() + ")");
                    if (v == BiomeZombies.CINDER) {
                        this.check(z.isImmuneToFire(), "Cinder zombie is fire immune");
                    }
                    z.setDead();
                }
                // camp
                // the camp sits inside the spawn chunks so it keeps ticking in the test
                BlockPos cg = this.w.getTopSolidOrLiquidBlock(this.s.add(-75, 0, 0));
                this.camp = BanditCamps.create(this.w, cg, 2, this.w.rand);
                int idx = BanditCamps.data(this.w).camps.indexOf(this.camp);
                this.check(idx >= 0 && this.w.getBlockState(new BlockPos(this.camp.x - 4, this.camp.y, this.camp.z)).getBlock() == Blocks.CHEST, "level 2 bandit camp built with a chest");
                this.check(this.countItems(new BlockPos(this.camp.x - 4, this.camp.y, this.camp.z)) > 0, "camp chest holds loot (" + this.countItems(new BlockPos(this.camp.x - 4, this.camp.y, this.camp.z)) + " stacks)");
                List<EntityBandit> g = this.campBandits(idx);
                int chiefs = 0, brutes = 0;
                for (EntityBandit b : g) {
                    chiefs += b.type() == EntityBandit.CHIEF ? 1 : 0;
                    brutes += b.type() == EntityBandit.BRUTE ? 1 : 0;
                }
                this.check(g.size() == 5 && chiefs == 1 && brutes == 1, "camp gang: 5 bandits, 1 chief, 1 brute (" + g.size() + "/" + chiefs + "/" + brutes + ")");
                // raid at night on the Self Test base (90 blocks away)
                this.w.setWorldTime(this.w.getWorldTime() / 24000L * 24000L + 14000L);
                this.raidHp = this.clan.shrineHp;
                this.raiders = BanditCamps.tryRaid(this.w, BanditCamps.data(this.w), this.clan, this.w.getWorldTime() / 24000L, true);
                boolean outside = true;
                for (EntityBandit b : this.raiders) {
                    outside &= Math.max(Math.abs(b.posX - this.clan.x), Math.abs(b.posZ - this.clan.z)) > this.clan.radius();
                }
                this.check(this.raiders.size() >= 4 && outside, "raid sent from the camp, gathering outside the border (" + this.raiders.size() + " raiders" + (this.raiders.isEmpty() ? ": " + BanditCamps.raidWhy : "") + ")");
                // the seed decides the land out there: start them on the test's flat ground, 26 blocks out, to check the AI itself
                for (int i = 0; i < this.raiders.size(); ++i) {
                    BlockPos rp = this.s.add(-26, 0, -2 + i);
                    this.raiders.get(i).setLocationAndAngles(rp.getX() + 0.5, rp.getY(), rp.getZ() + 0.5, 0.0f, 0.0f);
                }
                this.say("\u00a77[selftest] bandit raid running for 40 s...");
            });
            for (int i = 0; i < 40; ++i) {
                this.at(20, () -> {
                    if (this.next % 8 == 0) {
                        for (EntityBandit b : this.raiders) {
                            LOG.info(String.format("  raider %d at %s dist %.1f alive=%s target=%s noPath=%s", b.getEntityId(), b.getPosition(), Math.sqrt(b.getDistanceSq(this.s)), b.isEntityAlive(),
                                    b.getAttackTarget() == null ? "-" : b.getAttackTarget().getName(), b.getNavigator().noPath()));
                        }
                    }
                });
            }
            this.at(1, () -> {
                this.check(this.clan.shrineHp < this.raidHp, "raiders hit the Base Core (" + this.clan.shrineHp + "/" + this.raidHp + ")");
                this.w.setWorldTime(this.w.getWorldTime() / 24000L * 24000L + 24000L + 2000L);
                int idx = BanditCamps.data(this.w).camps.indexOf(this.camp);
                EntityBandit chief = null;
                for (EntityBandit b : this.campBandits(idx)) {
                    if (b.type() == EntityBandit.CHIEF) {
                        chief = b;
                    }
                }
                this.check(chief != null && chief.getMaxHealth() > 120.0f, "camp chief alive with level bonus health (" + (chief == null ? "-" : chief.getMaxHealth()) + ")");
                if (chief != null) {
                    chief.attackEntityFrom(DamageSource.causePlayerDamage(this.c), 100000.0f);
                }
                this.check(this.camp.cleared, "killing the chief clears the camp");
                List<EntityMercenary> ms = this.w.getEntities(EntityMercenary.class, m -> m.isEntityAlive() && m.getDistanceSq(this.camp.x, this.camp.y, this.camp.z) < 100.0);
                this.check(ms.size() == 1, "a mercenary waits at the cleared camp (" + ms.size() + ")");
                if (!ms.isEmpty()) {
                    this.merc = ms.get(0);
                    this.place(this.c, this.camp.pos().add(2, 0, 2));
                    Coins.add(this.c, 500 - Coins.balance(this.c));
                    this.merc.processInteract(this.c, net.minecraft.util.EnumHand.MAIN_HAND);
                    this.check(this.c.getUniqueID().equals(this.merc.owner) && Coins.balance(this.c) == 500 - Balance.get().mercenaryHire
                            && this.merc.until - this.w.getTotalWorldTime() == Balance.get().mercenaryDays * 24000L, "hire the mercenary for " + Balance.get().mercenaryHire + " coins, " + Balance.get().mercenaryDays + " days");
                    this.check(!this.merc.attackEntityFrom(DamageSource.causePlayerDamage(this.c), 5.0f), "players can't hurt a mercenary");
                    this.merc.until = this.w.getTotalWorldTime() + 10L;
                }
                // respawn a week later: a camp only refills with no player within 48 blocks, checked every 200
                // ticks, so walk the test player home (75 blocks away) instead of leaving them at the camp
                this.place(this.c, this.s);
                this.camp.clearedDay = this.w.getWorldTime() / 24000L - BanditCamps.RESPAWN_DAYS;
                BanditCamps.lastCampDeath = "";
                TileEntity te = this.w.getTileEntity(new BlockPos(this.camp.x - 4, this.camp.y, this.camp.z));
                if (te instanceof TileEntityChest) {
                    ((TileEntityChest) te).clear();
                }
            });
            this.at(220, () -> {
                int alive = 0;
                for (EntityBandit b : this.raiders) {
                    alive += b.isEntityAlive() ? 1 : 0;
                }
                this.check(alive == 0, "raiders leave at dawn (" + alive + " left)");
                this.check(this.merc == null || !this.merc.isEntityAlive(), "mercenary leaves when the contract ends");
                int idx = BanditCamps.data(this.w).camps.indexOf(this.camp);
                this.check(!this.camp.cleared && this.campBandits(idx).size() == 5, "camp re-populated after a week (" + this.campBandits(idx).size() + " bandits; " + BanditCamps.gangWhy + (BanditCamps.lastCampDeath.isEmpty() ? "" : "; last death: " + BanditCamps.lastCampDeath) + ")");
                this.check(this.countItems(new BlockPos(this.camp.x - 4, this.camp.y, this.camp.z)) > 0, "camp chest refilled");
                for (EntityBandit b : this.campBandits(idx)) {
                    b.setDead();
                }
            });
        }

        void IBlockStateCheck() {
            net.minecraft.block.state.IBlockState st = this.w.getBlockState(this.crop);
            EntityClanNPC f = this.npc(this.ofType(EntityClanNPC.FARMER));
            this.check(st.getBlock() == Blocks.WHEAT && !((BlockCrops) Blocks.WHEAT).isMaxAge(st), "farmer harvested and replanted the wheat (crop " + st
                    + ", below " + this.w.getBlockState(this.crop.down()) + ", farmer " + (f == null ? "missing" : f.getPosition() + " home " + f.getHomePosition() + " r " + f.getMaximumHomeDistance()) + ", crop at " + this.crop + ")");
        }

        @SubscribeEvent
        public void onTick(TickEvent.ServerTickEvent e) {
            if (e.phase != TickEvent.Phase.END) {
                return;
            }
            ++this.tick;
            if (this.next >= this.steps.size()) {
                MinecraftForge.EVENT_BUS.unregister(this);
                return;
            }
            Object[] st = this.steps.get(this.next);
            if (this.tick < (Integer) st[0]) {
                return;
            }
            this.tick = 0;
            ++this.next;
            try {
                ((Runnable) st[1]).run();
            } catch (Throwable t) {
                ++this.fail;
                LOG.error("selftest step " + this.next + " crashed", t);
                this.say("\u00a7cFAIL\u00a7r step " + this.next + " crashed: " + t);
            }
        }
    }
}
