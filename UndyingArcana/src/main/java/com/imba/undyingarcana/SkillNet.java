/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  io.netty.buffer.ByteBuf
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.Bench;
import com.imba.undyingarcana.CombatActive;
import com.imba.undyingarcana.Econ;
import com.imba.undyingarcana.Food;
import com.imba.undyingarcana.Magic;
import com.imba.undyingarcana.MeleeCombat;
import com.imba.undyingarcana.Power;
import com.imba.undyingarcana.Quests;
import com.imba.undyingarcana.Relics;
import com.imba.undyingarcana.Shop;
import com.imba.undyingarcana.SkillServer;
import com.imba.undyingarcana.Stats;
import com.imba.undyingarcana.Survival;
import com.imba.undyingarcana.UndyingArcana;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class SkillNet {
    public static final SimpleNetworkWrapper NET = NetworkRegistry.INSTANCE.newSimpleChannel("undyingarcana");

    private SkillNet() {
    }

    public static void init() {
        NET.registerMessage(KeyHandler.class, MsgKey.class, 0, Side.SERVER);
        NET.registerMessage(HudHandler.class, MsgHud.class, 1, Side.CLIENT);
        NET.registerMessage(FxHandler.class, MsgFx.class, 2, Side.CLIENT);
        NET.registerMessage(ShakeHandler.class, MsgShake.class, 3, Side.CLIENT);
        NET.registerMessage(MoonHandler.class, MsgMoon.class, 4, Side.CLIENT);
        NET.registerMessage(StatsHandler.class, MsgStats.class, 5, Side.CLIENT);
        NET.registerMessage(StatActHandler.class, MsgStatAct.class, 6, Side.SERVER);
        NET.registerMessage(QuestDefsHandler.class, MsgQuestDefs.class, 7, Side.CLIENT);
        NET.registerMessage(QuestProgHandler.class, MsgQuestProg.class, 8, Side.CLIENT);
        NET.registerMessage(QuestActHandler.class, MsgQuestAct.class, 9, Side.SERVER);
        NET.registerMessage(OpenHandler.class, MsgOpen.class, 10, Side.CLIENT);
        NET.registerMessage(BenchHandler.class, MsgBench.class, 11, Side.SERVER);
        NET.registerMessage(BuyHandler.class, MsgBuy.class, 12, Side.SERVER);
        NET.registerMessage(PowerHandler.class, MsgPower.class, 13, Side.CLIENT);
        NET.registerMessage(ActHandler.class, MsgAct.class, 14, Side.SERVER);
        NET.registerMessage(SurvHandler.class, MsgSurv.class, 15, Side.CLIENT);
        NET.registerMessage(DrinkHandler.class, MsgDrink.class, 16, Side.SERVER);
        NET.registerMessage(WeaveHandler.class, MsgWeave.class, 17, Side.CLIENT);
        NET.registerMessage(WeaveSaveHandler.class, MsgWeaveSave.class, 18, Side.SERVER);
        NET.registerMessage(RelicHandler.class, MsgRelic.class, 19, Side.SERVER);
        NET.registerMessage(EconHandler.class, MsgEcon.class, 20, Side.CLIENT);
        NET.registerMessage(EconActHandler.class, MsgEconAct.class, 21, Side.SERVER);
        NET.registerMessage(PoseHandler.class, MsgPose.class, 22, Side.CLIENT);
        NET.registerMessage(ClanHandler.class, MsgClan.class, 23, Side.CLIENT);
        NET.registerMessage(ClanActHandler.class, MsgClanAct.class, 24, Side.SERVER);
        NET.registerMessage(AllyHudHandler.class, MsgAllyHud.class, 25, Side.CLIENT);
        NET.registerMessage(MartialHandler.class, MsgMartial.class, 26, Side.CLIENT);
        NET.registerMessage(FormHandler.class, MsgForm.class, 27, Side.CLIENT);
        NET.registerMessage(GateHudHandler.class, MsgGateHud.class, 28, Side.CLIENT);
        NET.registerMessage(UltCineHandler.class, MsgUltCine.class, 29, Side.CLIENT);
        NET.registerMessage(DomainSyncHandler.class, MsgDomainSync.class, 30, Side.CLIENT);
        NET.registerMessage(DamagePopHandler.class, MsgDamagePop.class, 31, Side.CLIENT);
        NET.registerMessage(BestiaryHandler.class, MsgBestiary.class, 32, Side.CLIENT);
        NET.registerMessage(GateBoonHandler.class, MsgGateBoon.class, 33, Side.CLIENT);
        NET.registerMessage(ClashSyncHandler.class, MsgClashSync.class, 34, Side.CLIENT);
        NET.registerMessage(EchoActHandler.class, MsgEchoAct.class, 35, Side.SERVER);
        NET.registerMessage(BossHudHandler.class, MsgBossHud.class, 36, Side.CLIENT);
        NET.registerMessage(SmithHandler.class, MsgSmith.class, 37, Side.SERVER);
        NET.registerMessage(TutorialHandler.class, MsgTutorial.class, 38, Side.CLIENT);
        NET.registerMessage(DrillHandler.class, MsgDrill.class, 39, Side.CLIENT);
        NET.registerMessage(StoryHandler.class, MsgStory.class, 40, Side.CLIENT);
    }

    public static class SmithHandler
    implements IMessageHandler<MsgSmith, IMessage> {
        @Override
        public IMessage onMessage(MsgSmith msg, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> {
                if (msg.product >= 0) {
                    Smithing.start(p, msg.pos, msg.product, msg.tier);
                } else if (!p.isDead && !p.isSpectator() && Stats.on(p.world) && p.getDistanceSqToCenter(msg.pos) <= 64.0 && p.world.isBlockLoaded(msg.pos)
                        && p.world.getTileEntity(msg.pos) instanceof SmithStation.Tile) {
                    ((SmithStation.Tile) p.world.getTileEntity(msg.pos)).act(p, msg.at);
                }
            });
            return null;
        }
    }

    /** Smithing: lay a new piece on the coals of this forge, or (product -1) a timed click on this station. */
    public static class MsgSmith
    implements IMessage {
        net.minecraft.util.math.BlockPos pos;
        int product = -1;
        int tier;
        float at;

        public MsgSmith() {
        }

        public MsgSmith(net.minecraft.util.math.BlockPos pos, int product, int tier) {
            this.pos = pos;
            this.product = product;
            this.tier = tier;
        }

        public MsgSmith(net.minecraft.util.math.BlockPos pos, float at) {
            this.pos = pos;
            this.at = at;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.pos = net.minecraft.util.math.BlockPos.fromLong(buf.readLong());
            this.product = buf.readByte();
            this.tier = buf.readByte();
            this.at = buf.readFloat();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeLong(this.pos.toLong());
            buf.writeByte(this.product);
            buf.writeByte(this.tier);
            buf.writeFloat(this.at);
        }
    }

    public static class EchoActHandler
    implements IMessageHandler<MsgEchoAct, IMessage> {
        @Override
        public IMessage onMessage(MsgEchoAct msg, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> BossEchoes.bind(p, msg.bossId));
            return null;
        }
    }

    public static class MsgEchoAct
    implements IMessage {
        public String bossId = "";

        public MsgEchoAct() {
        }

        public MsgEchoAct(String bossId) {
            this.bossId = bossId == null ? "" : bossId;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.bossId = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            ByteBufUtils.writeUTF8String(buf, this.bossId);
        }
    }

    public static class ClashSyncHandler
    implements IMessageHandler<MsgClashSync, IMessage> {
        @Override
        public IMessage onMessage(MsgClashSync msg, MessageContext ctx) {
            UndyingArcana.proxy.onClashSync(msg);
            return null;
        }
    }

    public static class MsgClashSync
    implements IMessage {
        public boolean active;
        public float balance = 0.5f;
        public int ticksLeft;
        public int totalTicks = 100;
        public int playerRealm;
        public int bossRealm;
        public String playerName = "";
        public String bossName = "";
        public float midX;
        public float midY;
        public float midZ;
        public float dirX = 1.0f;
        public float dirZ;
        public int surgeCd;

        public MsgClashSync() {
        }

        public MsgClashSync(boolean active, float balance, int ticksLeft, int totalTicks,
                int playerRealm, int bossRealm, String playerName, String bossName,
                float midX, float midY, float midZ, float dirX, float dirZ, int surgeCd) {
            this.active = active;
            this.balance = balance;
            this.ticksLeft = ticksLeft;
            this.totalTicks = Math.max(1, totalTicks);
            this.playerRealm = playerRealm;
            this.bossRealm = bossRealm;
            this.playerName = playerName == null ? "" : playerName;
            this.bossName = bossName == null ? "" : bossName;
            this.midX = midX;
            this.midY = midY;
            this.midZ = midZ;
            this.dirX = dirX;
            this.dirZ = dirZ;
            this.surgeCd = Math.max(-1, surgeCd);
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.active = buf.readBoolean();
            this.balance = buf.readFloat();
            this.ticksLeft = buf.readShort();
            this.totalTicks = Math.max(1, buf.readShort());
            this.playerRealm = buf.readByte();
            this.bossRealm = buf.readByte();
            this.playerName = ByteBufUtils.readUTF8String(buf);
            this.bossName = ByteBufUtils.readUTF8String(buf);
            this.midX = buf.readFloat();
            this.midY = buf.readFloat();
            this.midZ = buf.readFloat();
            this.dirX = buf.readFloat();
            this.dirZ = buf.readFloat();
            this.surgeCd = buf.readByte();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(this.active);
            buf.writeFloat(this.balance);
            buf.writeShort(this.ticksLeft);
            buf.writeShort(this.totalTicks);
            buf.writeByte(this.playerRealm);
            buf.writeByte(this.bossRealm);
            ByteBufUtils.writeUTF8String(buf, this.playerName);
            ByteBufUtils.writeUTF8String(buf, this.bossName);
            buf.writeFloat(this.midX);
            buf.writeFloat(this.midY);
            buf.writeFloat(this.midZ);
            buf.writeFloat(this.dirX);
            buf.writeFloat(this.dirZ);
            buf.writeByte(this.surgeCd);
        }
    }

    public static class DamagePopHandler
    implements IMessageHandler<MsgDamagePop, IMessage> {
        @Override
        public IMessage onMessage(MsgDamagePop msg, MessageContext ctx) {
            UndyingArcana.proxy.onDamagePop(msg);
            return null;
        }
    }

    public static class MsgDamagePop
    implements IMessage {
        public float x;
        public float y;
        public float z;
        public float amount;
        public int element;
        public int flags;

        public MsgDamagePop() {
        }

        public MsgDamagePop(float x, float y, float z, float amount, int element, int flags) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.amount = amount;
            this.element = element;
            this.flags = flags;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.x = buf.readFloat();
            this.y = buf.readFloat();
            this.z = buf.readFloat();
            this.amount = buf.readFloat();
            this.element = buf.readByte();
            this.flags = buf.readUnsignedByte();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeFloat(this.x);
            buf.writeFloat(this.y);
            buf.writeFloat(this.z);
            buf.writeFloat(this.amount);
            buf.writeByte(this.element);
            buf.writeByte(this.flags);
        }
    }

    public static class BestiaryHandler
    implements IMessageHandler<MsgBestiary, IMessage> {
        @Override
        public IMessage onMessage(MsgBestiary msg, MessageContext ctx) {
            UndyingArcana.proxy.onBestiary(msg.json);
            return null;
        }
    }

    public static class MsgBestiary
    implements IMessage {
        public String json = "";

        public MsgBestiary() {
        }

        public MsgBestiary(String json) {
            this.json = json == null ? "" : json;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.json = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            ByteBufUtils.writeUTF8String(buf, this.json);
        }
    }

    public static class GateBoonHandler
    implements IMessageHandler<MsgGateBoon, IMessage> {
        @Override
        public IMessage onMessage(MsgGateBoon msg, MessageContext ctx) {
            UndyingArcana.proxy.onGateBoon(msg.json);
            return null;
        }
    }

    public static class MsgGateBoon
    implements IMessage {
        public String json = "";

        public MsgGateBoon() {
        }

        public MsgGateBoon(String json) {
            this.json = json == null ? "" : json;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.json = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            ByteBufUtils.writeUTF8String(buf, this.json);
        }
    }

    public static class WeaveSaveHandler
    implements IMessageHandler<MsgWeaveSave, IMessage> {
        @Override
        public IMessage onMessage(MsgWeaveSave msg, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            if (msg.slot >= 100) {
                // a woven domain: slots 100-102
                p.getServerWorld().addScheduledTask(() -> SpellDomains.saveWeave(p, msg.slot - 100, msg.tag));
                return null;
            }
            p.getServerWorld().addScheduledTask(() -> Magic.saveGraph(p, msg.slot, msg.tag));
            return null;
        }
    }

    public static class MsgWeaveSave
    extends MsgWeave {
        public MsgWeaveSave() {
        }

        public MsgWeaveSave(int slot, NBTTagCompound tag) {
            super(1, slot, tag);
        }
    }

    public static class WeaveHandler
    implements IMessageHandler<MsgWeave, IMessage> {
        @Override
        public IMessage onMessage(MsgWeave msg, MessageContext ctx) {
            UndyingArcana.proxy.onWeave(msg);
            return null;
        }
    }

    public static class MsgWeave
    implements IMessage {
        public int mode;
        public int slot;
        public NBTTagCompound tag = new NBTTagCompound();

        public MsgWeave() {
        }

        public MsgWeave(int mode, int slot, NBTTagCompound tag) {
            this.mode = mode;
            this.slot = slot;
            this.tag = tag;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.mode = buf.readByte();
            this.slot = buf.readByte();
            this.tag = ByteBufUtils.readTag(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.mode);
            buf.writeByte(this.slot);
            ByteBufUtils.writeTag(buf, this.tag);
        }
    }

    public static class DrinkHandler
    implements IMessageHandler<MsgDrink, IMessage> {
        @Override
        public IMessage onMessage(MsgDrink msg, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> Survival.drinkRequest(p, msg.what));
            return null;
        }
    }

    public static class RelicHandler
    implements IMessageHandler<MsgRelic, IMessage> {
        @Override
        public IMessage onMessage(MsgRelic msg, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> Relics.onMessage(p, msg.op, msg.n));
            return null;
        }
    }

    public static class MsgRelic
    implements IMessage {
        public int op;
        public int n;

        public MsgRelic() {
        }

        public MsgRelic(int op, int n) {
            this.op = op;
            this.n = n;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.op = buf.readByte();
            this.n = buf.readShort();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.op);
            buf.writeShort(this.n);
        }
    }

    public static class EconActHandler
    implements IMessageHandler<MsgEconAct, IMessage> {
        @Override
        public IMessage onMessage(MsgEconAct msg, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> Econ.act(p, msg.op, msg.a, msg.b));
            return null;
        }
    }

    public static class ClanHandler
    implements IMessageHandler<MsgClan, IMessage> {
        @Override
        public IMessage onMessage(MsgClan msg, MessageContext ctx) {
            UndyingArcana.proxy.onClan(msg);
            return null;
        }
    }

    public static class MsgClan
    implements IMessage {
        public String json = "";

        public MsgClan() {
        }

        public MsgClan(String json) {
            this.json = json;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.json = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            ByteBufUtils.writeUTF8String(buf, this.json);
        }
    }

    public static class FormHandler
    implements IMessageHandler<MsgForm, IMessage> {
        @Override
        public IMessage onMessage(MsgForm msg, MessageContext ctx) {
            UndyingArcana.proxy.onForm(msg.entity, msg.form, msg.mat);
            return null;
        }
    }

    /** Which beast form a player wears (-1 none) and the golem material, for everyone who sees it. */
    public static class MsgForm
    implements IMessage {
        public int entity;
        public int form = -1;
        public int mat;

        public MsgForm() {
        }

        public MsgForm(int entity, int form, int mat) {
            this.entity = entity;
            this.form = form;
            this.mat = mat;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.entity = buf.readInt();
            this.form = buf.readByte();
            this.mat = buf.readByte();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.entity);
            buf.writeByte(this.form);
            buf.writeByte(this.mat);
        }
    }

    public static class MartialHandler
    implements IMessageHandler<MsgMartial, IMessage> {
        @Override
        public IMessage onMessage(MsgMartial msg, MessageContext ctx) {
            UndyingArcana.proxy.onMartial(msg.json);
            return null;
        }
    }

    public static class MsgMartial
    implements IMessage {
        public String json = "";

        public MsgMartial() {
        }

        public MsgMartial(String json) {
            this.json = json;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.json = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            ByteBufUtils.writeUTF8String(buf, this.json);
        }
    }

    public static class BossHudHandler
    implements IMessageHandler<MsgBossHud, IMessage> {
        @Override
        public IMessage onMessage(MsgBossHud msg, MessageContext ctx) {
            UndyingArcana.proxy.onBossHud(msg.json);
            return null;
        }
    }

    /** The nearest bosses (BossTracker.Mark list). */
    public static class MsgBossHud
    implements IMessage {
        public String json = "";

        public MsgBossHud() {
        }

        public MsgBossHud(String json) {
            this.json = json;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.json = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            ByteBufUtils.writeUTF8String(buf, this.json);
        }
    }

    public static class AllyHudHandler
    implements IMessageHandler<MsgAllyHud, IMessage> {
        @Override
        public IMessage onMessage(MsgAllyHud msg, MessageContext ctx) {
            UndyingArcana.proxy.onAllyHud(msg.json);
            return null;
        }
    }

    public static class GateHudHandler
    implements IMessageHandler<MsgGateHud, IMessage> {
        @Override
        public IMessage onMessage(MsgGateHud msg, MessageContext ctx) {
            UndyingArcana.proxy.onGateHud(msg.json);
            return null;
        }
    }

    public static class UltCineHandler
    implements IMessageHandler<MsgUltCine, IMessage> {
        @Override
        public IMessage onMessage(MsgUltCine msg, MessageContext ctx) {
            UndyingArcana.proxy.onUltCine(msg);
            return null;
        }
    }

    public static class DomainSyncHandler
    implements IMessageHandler<MsgDomainSync, IMessage> {
        @Override
        public IMessage onMessage(MsgDomainSync msg, MessageContext ctx) {
            UndyingArcana.proxy.onDomainSync(msg);
            return null;
        }
    }

    public static class MsgDomainSync
    implements IMessage {
        public long id;
        public boolean active;
        public boolean broken;
        public double x;
        public double y;
        public double z;
        public float radius;
        public int shape;
        public int pattern;
        public int fxEl;
        public int src;
        public int arch;
        public int law;
        public int ageTicks;
        public int totalTicks;
        public int realm;
        public String title = "";
        public String subtitle = "";
        /** Whoever is inside cannot leave. */
        public boolean hold;

        public MsgDomainSync() {
        }

        public MsgDomainSync(long id, boolean active, boolean broken, double x, double y, double z, float radius,
                int shape, int pattern, int fxEl, int src, int arch, int law, int ageTicks, int totalTicks,
                String title, String subtitle) {
            this(id, active, broken, x, y, z, radius, shape, pattern, fxEl, src, arch, law, ageTicks, totalTicks,
                    DomainCatalog.defaultRealm(src, -1, arch), title, subtitle);
        }

        public MsgDomainSync(long id, boolean active, boolean broken, double x, double y, double z, float radius,
                int shape, int pattern, int fxEl, int src, int arch, int law, int ageTicks, int totalTicks,
                int realm, String title, String subtitle) {
            this.id = id;
            this.active = active;
            this.broken = broken;
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = radius;
            this.shape = shape;
            this.pattern = pattern;
            this.fxEl = fxEl;
            this.src = src;
            this.arch = arch;
            this.law = law;
            this.ageTicks = ageTicks;
            this.totalTicks = totalTicks;
            this.realm = realm;
            this.title = title == null ? "" : title;
            this.subtitle = subtitle == null ? "" : subtitle;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.id = buf.readLong();
            this.active = buf.readBoolean();
            this.broken = buf.readBoolean();
            if (!this.active) {
                return;
            }
            this.x = buf.readDouble();
            this.y = buf.readDouble();
            this.z = buf.readDouble();
            this.radius = buf.readFloat();
            this.shape = buf.readByte();
            this.pattern = buf.readByte();
            this.fxEl = buf.readByte();
            this.src = buf.readByte();
            this.arch = buf.readByte();
            this.law = buf.readByte();
            this.ageTicks = buf.readInt();
            this.totalTicks = buf.readInt();
            this.realm = buf.readByte();
            this.title = ByteBufUtils.readUTF8String(buf);
            this.subtitle = ByteBufUtils.readUTF8String(buf);
            this.hold = buf.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeLong(this.id);
            buf.writeBoolean(this.active);
            buf.writeBoolean(this.broken);
            if (!this.active) {
                return;
            }
            buf.writeDouble(this.x);
            buf.writeDouble(this.y);
            buf.writeDouble(this.z);
            buf.writeFloat(this.radius);
            buf.writeByte(this.shape);
            buf.writeByte(this.pattern);
            buf.writeByte(this.fxEl);
            buf.writeByte(this.src);
            buf.writeByte(this.arch);
            buf.writeByte(this.law);
            buf.writeInt(this.ageTicks);
            buf.writeInt(this.totalTicks);
            buf.writeByte(this.realm);
            ByteBufUtils.writeUTF8String(buf, this.title);
            ByteBufUtils.writeUTF8String(buf, this.subtitle);
            buf.writeBoolean(this.hold);
        }
    }

    public static class MsgUltCine
    implements IMessage {
        public int entity;
        public int arch;
        public int element;
        public int dur;
        public String title = "";

        public MsgUltCine() {
        }

        public MsgUltCine(int entity, int arch, int element, int dur, String title) {
            this.entity = entity;
            this.arch = arch;
            this.element = element;
            this.dur = dur;
            this.title = title == null ? "" : title;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.entity = buf.readInt();
            this.arch = buf.readByte();
            this.element = buf.readByte();
            this.dur = buf.readShort();
            this.title = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.entity);
            buf.writeByte(this.arch);
            buf.writeByte(this.element);
            buf.writeShort(this.dur);
            ByteBufUtils.writeUTF8String(buf, this.title);
        }
    }

    public static class MsgGateHud
    implements IMessage {
        public String json = "";

        public MsgGateHud() {
        }

        public MsgGateHud(String json) {
            this.json = json;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.json = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            ByteBufUtils.writeUTF8String(buf, this.json);
        }
    }

    public static class MsgAllyHud
    implements IMessage {
        public String json = "";

        public MsgAllyHud() {
        }

        public MsgAllyHud(String json) {
            this.json = json;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.json = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            ByteBufUtils.writeUTF8String(buf, this.json);
        }
    }

    public static class ClanActHandler
    implements IMessageHandler<MsgClanAct, IMessage> {
        @Override
        public IMessage onMessage(MsgClanAct msg, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> Clans.act(p, msg.op, msg.a, msg.s));
            return null;
        }
    }

    public static class MsgClanAct
    implements IMessage {
        public int op;
        public int a;
        public String s = "";

        public MsgClanAct() {
        }

        public MsgClanAct(int op, int a, String s) {
            this.op = op;
            this.a = a;
            this.s = s == null ? "" : s;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.op = buf.readByte();
            this.a = buf.readInt();
            this.s = ByteBufUtils.readUTF8String(buf);
            if (this.s.length() > 64) {
                this.s = this.s.substring(0, 64);
            }
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.op);
            buf.writeInt(this.a);
            ByteBufUtils.writeUTF8String(buf, this.s);
        }
    }

    public static class MsgEconAct
    implements IMessage {
        public int op;
        public int a;
        public int b;

        public MsgEconAct() {
        }

        public MsgEconAct(int op, int a, int b) {
            this.op = op;
            this.a = a;
            this.b = b;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.op = buf.readByte();
            this.a = buf.readInt();
            this.b = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.op);
            buf.writeInt(this.a);
            buf.writeInt(this.b);
        }
    }

    public static class EconHandler
    implements IMessageHandler<MsgEcon, IMessage> {
        @Override
        public IMessage onMessage(MsgEcon msg, MessageContext ctx) {
            UndyingArcana.proxy.onEcon(msg);
            return null;
        }
    }

    public static class MsgEcon
    implements IMessage {
        public String json = "";

        public MsgEcon() {
        }

        public MsgEcon(String json) {
            this.json = json;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.json = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            ByteBufUtils.writeUTF8String(buf, this.json);
        }
    }

    public static class MsgDrink
    implements IMessage {
        public int what;

        public MsgDrink() {
        }

        public MsgDrink(int what) {
            this.what = what;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.what = buf.readByte();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.what);
        }
    }

    public static class SurvHandler
    implements IMessageHandler<MsgSurv, IMessage> {
        @Override
        public IMessage onMessage(MsgSurv msg, MessageContext ctx) {
            UndyingArcana.proxy.onSurv(msg);
            return null;
        }
    }

    public static class MsgSurv
    implements IMessage {
        public boolean on;
        public float thirst;
        public float hydration;
        public float temp;
        public float target;
        public int flags;
        public byte[] nutrition = new byte[Food.GROUP.length];
        /** Well Fed buff: meal id, tier and seconds left. */
        public byte meal, mealTier;
        public short mealSecs;

        @Override
        public void fromBytes(ByteBuf buf) {
            this.on = buf.readBoolean();
            this.thirst = buf.readFloat();
            this.hydration = buf.readFloat();
            this.temp = buf.readFloat();
            this.target = buf.readFloat();
            this.flags = buf.readByte();
            buf.readBytes(this.nutrition);
            this.meal = buf.readByte();
            this.mealTier = buf.readByte();
            this.mealSecs = buf.readShort();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(this.on);
            buf.writeFloat(this.thirst);
            buf.writeFloat(this.hydration);
            buf.writeFloat(this.temp);
            buf.writeFloat(this.target);
            buf.writeByte(this.flags);
            buf.writeBytes(this.nutrition);
            buf.writeByte(this.meal);
            buf.writeByte(this.mealTier);
            buf.writeShort(this.mealSecs);
        }
    }

    public static class ActHandler
    implements IMessageHandler<MsgAct, IMessage> {
        @Override
        public IMessage onMessage(MsgAct msg, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> SkillNet.dispatchAct(p, msg.op, msg.a, msg.s));
            return null;
        }
    }

    /** Runs one MsgAct on the server thread. Op 28 carries the target's entity id in s (ids outgrow a short). */
    public static void dispatchAct(EntityPlayerMP p, int op, int a, String s) {
        if (op == 1) {
            Power.awaken(p);
        } else if (op == 20) {
            CombatActive.setParryHeld(p, a != 0);
        } else if (op == 21) {
            CombatActive.dodge(p, a);
        } else if (op == 22) {
            MeleeCombat.execute(p, a);
        } else if (op == 23) {
            MeleeCombat.toggleStance(p);
        } else if (op == 28) {
            try {
                WeaponActions.reachAttack(p, Integer.parseInt(s.trim()));
            }
            catch (NumberFormatException e) {
                // ignore a bad packet
            }
        } else if (op == 26) {
            WeaponActions.cast(p);
        } else if (op == 27) {
            WeaponLevel.pick(p, a / 4, a % 4);
        } else if (op == 30 || op == 31) {
            ElementMastery.act(p, op, a);
        } else if (op == 29) {
            int code = 0;
            try {
                code = Integer.parseInt(s.trim());
            }
            catch (NumberFormatException e) {
                // ignore a bad packet
            }
            Engrave.onSwing(p, a, code);
        } else if (op == 34) {
            SpellDomains.act(p, a);
        } else if (op == 35) {
            Forms.act(p, a);
        } else if ((op == 4 || op == 24 || op == 7) && Forms.form(p) >= 0) {
            p.sendStatusMessage(new net.minecraft.util.text.TextComponentString("§7Beasts cannot cast spells (M to change back)."), true);
        } else if (op == 32) {
            Engrave.act(p, a);
        } else if (op == 33) {
            SpellScrolls.write(p, a);
        } else if (op == 38) {
            GateBoons.pick(p, a);
        } else if (op == 39) {
            BossBestiary.sync(p);
        } else if (op == 40) {
            Magic.sendWeave(p);
        } else {
            Magic.act(p, op, a, s);
        }
    }

    public static class MsgAct
    implements IMessage {
        public int op;
        public int a;
        public String s = "";

        public MsgAct() {
        }

        public MsgAct(int op, int a, String s) {
            this.op = op;
            this.a = a;
            this.s = s;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.op = buf.readByte();
            this.a = buf.readShort();
            this.s = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.op);
            buf.writeShort(this.a);
            ByteBufUtils.writeUTF8String(buf, this.s.length() > 64 ? this.s.substring(0, 64) : this.s);
        }
    }

    public static class PowerHandler
    implements IMessageHandler<MsgPower, IMessage> {
        @Override
        public IMessage onMessage(MsgPower msg, MessageContext ctx) {
            UndyingArcana.proxy.onPower(msg);
            return null;
        }
    }

    public static class MsgPower
    implements IMessage {
        public boolean on;
        public boolean canAwaken;
        public boolean grimoire;
        public int mana;
        public int manaMax;
        public int stamina;
        public int staminaMax;
        public int awakeLeft;
        public int awakeCd;
        public byte combatFlags;
        public byte parryCd;
        public byte dodgeCd;
        public byte meleeCombo;
        public byte stance;
        public byte domainEl = (byte)-1;
        /** Domain Expansion HUD line (empty when locked). */
        public String dom = "";
        /** Shapeshift HUD line (empty without a form). */
        public String form = "";
        public byte[] plan = new byte[Builds.COUNT];
        public String elements = "-1,-1,0";
        public String spells = "";
        public int[] spellCd = new int[6];
        public int relicMask;
        public int ringTicks = 12;
        /** Spell variety bonus in percent (negative while repeating one spell). */
        public int variety;
        /** Horde adaptation to this player: element * 4 + level, 0 = none. */
        public int adapt;
        public int coins;
        public int[] relicCd = new int[2];
        public int[] relicTotal = new int[2];

        @Override
        public void fromBytes(ByteBuf buf) {
            int i;
            this.coins = buf.readInt();
            this.relicMask = buf.readInt();
            this.ringTicks = buf.readByte();
            this.variety = buf.readByte();
            this.adapt = buf.readByte();
            for (i = 0; i < 2; ++i) {
                this.relicCd[i] = buf.readInt();
                this.relicTotal[i] = buf.readInt();
            }
            this.on = buf.readBoolean();
            this.canAwaken = buf.readBoolean();
            this.grimoire = buf.readBoolean();
            this.mana = buf.readInt();
            this.manaMax = buf.readInt();
            this.stamina = buf.readShort();
            this.staminaMax = buf.readShort();
            this.combatFlags = buf.readByte();
            this.parryCd = buf.readByte();
            this.dodgeCd = buf.readByte();
            this.meleeCombo = buf.readByte();
            this.stance = buf.readByte();
            this.domainEl = buf.readByte();
            this.awakeLeft = buf.readShort();
            this.awakeCd = buf.readShort();
            buf.readBytes(this.plan);
            this.elements = ByteBufUtils.readUTF8String(buf);
            this.spells = ByteBufUtils.readUTF8String(buf);
            for (i = 0; i < 6; ++i) {
                this.spellCd[i] = buf.readInt();
            }
            this.dom = ByteBufUtils.readUTF8String(buf);
            this.form = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            int i;
            buf.writeInt(this.coins);
            buf.writeInt(this.relicMask);
            buf.writeByte(this.ringTicks);
            buf.writeByte(this.variety);
            buf.writeByte(this.adapt);
            for (i = 0; i < 2; ++i) {
                buf.writeInt(this.relicCd[i]);
                buf.writeInt(this.relicTotal[i]);
            }
            buf.writeBoolean(this.on);
            buf.writeBoolean(this.canAwaken);
            buf.writeBoolean(this.grimoire);
            buf.writeInt(this.mana);
            buf.writeInt(this.manaMax);
            buf.writeShort(this.stamina);
            buf.writeShort(this.staminaMax);
            buf.writeByte((int)this.combatFlags);
            buf.writeByte((int)this.parryCd);
            buf.writeByte((int)this.dodgeCd);
            buf.writeByte((int)this.meleeCombo);
            buf.writeByte((int)this.stance);
            buf.writeByte((int)this.domainEl);
            buf.writeShort(this.awakeLeft);
            buf.writeShort(this.awakeCd);
            buf.writeBytes(this.plan);
            ByteBufUtils.writeUTF8String(buf, this.elements);
            ByteBufUtils.writeUTF8String(buf, this.spells);
            for (i = 0; i < 6; ++i) {
                buf.writeInt(this.spellCd[i]);
            }
            ByteBufUtils.writeUTF8String(buf, this.dom);
            ByteBufUtils.writeUTF8String(buf, this.form);
        }
    }

    public static class BuyHandler
    implements IMessageHandler<MsgBuy, IMessage> {
        @Override
        public IMessage onMessage(MsgBuy msg, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> Shop.buy(p, msg.index, msg.times));
            return null;
        }
    }

    public static class MsgBuy
    implements IMessage {
        public int index;
        public int times;

        public MsgBuy() {
        }

        public MsgBuy(int index, int times) {
            this.index = index;
            this.times = times;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.index = buf.readShort();
            this.times = buf.readByte();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeShort(this.index);
            buf.writeByte(this.times);
        }
    }

    public static class BenchHandler
    implements IMessageHandler<MsgBench, IMessage> {
        @Override
        public IMessage onMessage(MsgBench msg, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> Bench.act(p, msg.op, msg.a, msg.r));
            return null;
        }
    }

    public static class MsgBench
    implements IMessage {
        public int op;
        public int a;
        public int[] r = new int[9];

        public MsgBench() {
        }

        public MsgBench(int op, int a, int[] r) {
            this.op = op;
            this.a = a;
            this.r = r;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.op = buf.readByte();
            this.a = buf.readShort();
            for (int i = 0; i < 9; ++i) {
                this.r[i] = buf.readByte();
            }
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.op);
            buf.writeShort(this.a);
            for (int i = 0; i < 9; ++i) {
                buf.writeByte(this.r[i]);
            }
        }
    }

    public static class OpenHandler
    implements IMessageHandler<MsgOpen, IMessage> {
        @Override
        public IMessage onMessage(MsgOpen msg, MessageContext ctx) {
            UndyingArcana.proxy.onOpen(msg);
            return null;
        }
    }

    public static class MsgOpen
    implements IMessage {
        public int kind;
        public String json = "";

        public MsgOpen() {
        }

        public MsgOpen(int kind, String json) {
            this.kind = kind;
            this.json = json;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.kind = buf.readByte();
            this.json = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.kind);
            ByteBufUtils.writeUTF8String(buf, this.json);
        }
    }

    public static class QuestActHandler
    implements IMessageHandler<MsgQuestAct, IMessage> {
        @Override
        public IMessage onMessage(MsgQuestAct msg, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> Quests.act(p, msg.op, msg.id, msg.arg));
            return null;
        }
    }

    public static class MsgQuestAct
    implements IMessage {
        public int op;
        public String id = "";
        public int arg;

        public MsgQuestAct() {
        }

        public MsgQuestAct(int op, String id) {
            this(op, id, 0);
        }

        public MsgQuestAct(int op, String id, int arg) {
            this.op = op;
            this.id = id;
            this.arg = arg;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.op = buf.readByte();
            this.id = ByteBufUtils.readUTF8String(buf);
            this.arg = buf.readShort();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.op);
            ByteBufUtils.writeUTF8String(buf, this.id);
            buf.writeShort(this.arg);
        }
    }

    public static class QuestProgHandler
    implements IMessageHandler<MsgQuestProg, IMessage> {
        @Override
        public IMessage onMessage(MsgQuestProg msg, MessageContext ctx) {
            UndyingArcana.proxy.onQuestProg(msg);
            return null;
        }
    }

    public static class MsgQuestProg
    implements IMessage {
        public String json = "";

        public MsgQuestProg() {
        }

        public MsgQuestProg(String json) {
            this.json = json;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.json = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            ByteBufUtils.writeUTF8String(buf, this.json);
        }
    }

    public static class QuestDefsHandler
    implements IMessageHandler<MsgQuestDefs, IMessage> {
        @Override
        public IMessage onMessage(MsgQuestDefs msg, MessageContext ctx) {
            UndyingArcana.proxy.onQuestDefs(msg);
            return null;
        }
    }

    public static class MsgQuestDefs
    implements IMessage {
        public boolean on;
        public int index;
        public int total;
        public String part = "";

        public MsgQuestDefs() {
        }

        public MsgQuestDefs(boolean on, int index, int total, String part) {
            this.on = on;
            this.index = index;
            this.total = total;
            this.part = part;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.on = buf.readBoolean();
            this.index = buf.readShort();
            this.total = buf.readShort();
            this.part = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(this.on);
            buf.writeShort(this.index);
            buf.writeShort(this.total);
            ByteBufUtils.writeUTF8String(buf, this.part);
        }
    }

    public static class StatActHandler
    implements IMessageHandler<MsgStatAct, IMessage> {
        @Override
        public IMessage onMessage(MsgStatAct msg, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> Stats.act(p, msg.op, msg.stat, msg.amount));
            return null;
        }
    }

    public static class MsgStatAct
    implements IMessage {
        public int op;
        public int stat;
        public int amount;

        public MsgStatAct() {
        }

        public MsgStatAct(int op, int stat, int amount) {
            this.op = op;
            this.stat = stat;
            this.amount = amount;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.op = buf.readByte();
            this.stat = buf.readByte();
            this.amount = buf.readByte();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.op);
            buf.writeByte(this.stat);
            buf.writeByte(this.amount);
        }
    }

    public static class StatsHandler
    implements IMessageHandler<MsgStats, IMessage> {
        @Override
        public IMessage onMessage(MsgStats msg, MessageContext ctx) {
            UndyingArcana.proxy.onStats(msg);
            return null;
        }
    }

    public static class MsgStats
    implements IMessage {
        public boolean on;
        public int level;
        public int xp;
        public int build;
        public int[] s = new int[Builds.COUNT];

        public MsgStats() {
        }

        public MsgStats(boolean on, int level, int xp, int[] s, int build) {
            this.on = on;
            this.level = level;
            this.xp = xp;
            this.s = s;
            this.build = build;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.on = buf.readBoolean();
            this.level = buf.readShort();
            this.xp = buf.readInt();
            for (int i = 0; i < Builds.COUNT; ++i) {
                this.s[i] = buf.readShort();
            }
            this.build = buf.readByte();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(this.on);
            buf.writeShort(this.level);
            buf.writeInt(this.xp);
            for (int i = 0; i < Builds.COUNT; ++i) {
                buf.writeShort(this.s[i]);
            }
            buf.writeByte(this.build);
        }
    }

    public static class StoryHandler
    implements IMessageHandler<MsgStory, IMessage> {
        @Override
        public IMessage onMessage(MsgStory msg, MessageContext ctx) {
            UndyingArcana.proxy.onStory(msg);
            return null;
        }
    }

    /** The story: how far this player is, or something that is said right now. */
    public static class MsgStory
    implements IMessage {
        public static final int STATE = 0, OPEN = 1, CLOSE = 2, LINE = 3, NO = 4;
        public int kind;
        public boolean on;
        public boolean waiting;
        public int seen;
        /** For each scene, what its lines take up from what the player did, and how often they had died. */
        public int[] facts = new int[Story.COUNT];
        public int[] deaths = new int[Story.COUNT];
        public int breaths;
        public int mode;
        /** The scene that opens, or the next one to come. */
        public int scene;
        /** How the debt stands, see Story. */
        public int debt;
        public String line = "";

        public static MsgStory state(boolean on, int seen, int[] facts, int[] deaths, int breaths, int next, boolean waiting, int mode, int debt) {
            MsgStory m = new MsgStory();
            m.debt = debt;
            m.on = on;
            m.seen = seen;
            m.facts = facts;
            m.deaths = deaths;
            m.breaths = breaths;
            m.scene = next;
            m.waiting = waiting;
            m.mode = mode;
            return m;
        }

        public static MsgStory open(int scene, int facts, int deaths) {
            MsgStory m = new MsgStory();
            m.kind = OPEN;
            m.scene = scene;
            m.facts[scene] = facts;
            m.deaths[scene] = deaths;
            return m;
        }

        public static MsgStory close() {
            MsgStory m = new MsgStory();
            m.kind = CLOSE;
            return m;
        }

        /** Why the door to the Room of Ten Candles stays shut. */
        public static MsgStory no(String why) {
            MsgStory m = new MsgStory();
            m.kind = NO;
            m.line = why;
            return m;
        }

        public static MsgStory line(String key) {
            MsgStory m = new MsgStory();
            m.kind = LINE;
            m.line = key;
            return m;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.kind = buf.readByte();
            this.on = buf.readBoolean();
            this.waiting = buf.readBoolean();
            this.seen = buf.readShort();
            for (int i = 0; i < Story.COUNT; ++i) {
                this.facts[i] = buf.readShort();
                this.deaths[i] = buf.readInt();
            }
            this.breaths = buf.readShort();
            this.mode = buf.readByte();
            this.scene = buf.readByte();
            this.debt = buf.readByte();
            this.line = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.kind);
            buf.writeBoolean(this.on);
            buf.writeBoolean(this.waiting);
            buf.writeShort(this.seen);
            for (int i = 0; i < Story.COUNT; ++i) {
                buf.writeShort(this.facts[i]);
                buf.writeInt(this.deaths[i]);
            }
            buf.writeShort(this.breaths);
            buf.writeByte(this.mode);
            buf.writeByte(this.scene);
            buf.writeByte(this.debt);
            ByteBufUtils.writeUTF8String(buf, this.line);
        }
    }

    public static class DrillHandler
    implements IMessageHandler<MsgDrill, IMessage> {
        @Override
        public IMessage onMessage(MsgDrill msg, MessageContext ctx) {
            UndyingArcana.proxy.onDrill(msg);
            return null;
        }
    }

    /** What came of a training dummy's blow; delta = ticks from the blow to the key press, negative before it. */
    public static class MsgDrill
    implements IMessage {
        public int what;
        public boolean red;
        public int delta;
        public int streak;

        public MsgDrill() {
        }

        public MsgDrill(int what, boolean red, int delta, int streak) {
            this.what = what;
            this.red = red;
            this.delta = delta;
            this.streak = streak;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.what = buf.readByte();
            this.red = buf.readBoolean();
            this.delta = buf.readByte();
            this.streak = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.what);
            buf.writeBoolean(this.red);
            buf.writeByte(this.delta);
            buf.writeInt(this.streak);
        }
    }

    public static class TutorialHandler
    implements IMessageHandler<MsgTutorial, IMessage> {
        @Override
        public IMessage onMessage(MsgTutorial msg, MessageContext ctx) {
            UndyingArcana.proxy.onTutorial(msg);
            return null;
        }
    }

    public static class MsgTutorial
    implements IMessage {
        public boolean on;
        public int steps;
        public int done;
        /** Blows answered on the dummy so far. */
        public int good;

        public MsgTutorial() {
        }

        public MsgTutorial(boolean on, int steps, int done, int good) {
            this.on = on;
            this.steps = steps;
            this.done = done;
            this.good = good;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.on = buf.readBoolean();
            this.steps = buf.readShort();
            this.done = buf.readShort();
            this.good = buf.readByte();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(this.on);
            buf.writeShort(this.steps);
            buf.writeShort(this.done);
            buf.writeByte(this.good);
        }
    }

    public static class MoonHandler
    implements IMessageHandler<MsgMoon, IMessage> {
        @Override
        public IMessage onMessage(MsgMoon msg, MessageContext ctx) {
            UndyingArcana.proxy.onMoon(msg.on);
            return null;
        }
    }

    public static class MsgMoon
    implements IMessage {
        public boolean on;

        public MsgMoon() {
        }

        public MsgMoon(boolean on) {
            this.on = on;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.on = buf.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(this.on);
        }
    }

    public static class ShakeHandler
    implements IMessageHandler<MsgShake, IMessage> {
        @Override
        public IMessage onMessage(MsgShake msg, MessageContext ctx) {
            UndyingArcana.proxy.onShake(msg);
            return null;
        }
    }

    public static class PoseHandler
    implements IMessageHandler<MsgPose, IMessage> {
        @Override
        public IMessage onMessage(MsgPose msg, MessageContext ctx) {
            UndyingArcana.proxy.onPose(msg);
            return null;
        }
    }

    public static class MsgPose
    implements IMessage {
        public int entity;
        public int pose;
        public int dur;
        public int style;

        public MsgPose() {
        }

        public MsgPose(int entity, int pose, int dur, int style) {
            this.entity = entity;
            this.pose = pose;
            this.dur = dur;
            this.style = style;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.entity = buf.readInt();
            this.pose = buf.readShort();
            this.dur = buf.readByte();
            this.style = buf.readByte();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.entity);
            buf.writeShort(this.pose);
            buf.writeByte(this.dur);
            buf.writeByte(this.style);
        }
    }

    public static class MsgShake
    implements IMessage {
        public float power;
        public int ticks;

        public MsgShake() {
        }

        public MsgShake(float power, int ticks) {
            this.power = power;
            this.ticks = ticks;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.power = buf.readFloat();
            this.ticks = buf.readShort();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeFloat(this.power);
            buf.writeShort(this.ticks);
        }
    }

    public static class FxHandler
    implements IMessageHandler<MsgFx, IMessage> {
        @Override
        public IMessage onMessage(MsgFx msg, MessageContext ctx) {
            UndyingArcana.proxy.onFx(msg);
            return null;
        }
    }

    public static class MsgFx
    implements IMessage {
        public int kind;
        public int element;
        public float x;
        public float y;
        public float z;
        public float ax;
        public float ay;
        public float az;
        public float size;
        public float extra;
        public int seed;
        public int dur;
        public int entity = -1;
        /** Look of the kind (0 = the original one); see FxVariants. */
        public int variant;

        @Override
        public void fromBytes(ByteBuf buf) {
            this.kind = buf.readByte();
            this.element = buf.readByte();
            this.x = buf.readFloat();
            this.y = buf.readFloat();
            this.z = buf.readFloat();
            this.ax = buf.readFloat();
            this.ay = buf.readFloat();
            this.az = buf.readFloat();
            this.size = buf.readFloat();
            this.extra = buf.readFloat();
            this.seed = buf.readInt();
            this.dur = buf.readShort();
            this.entity = buf.readInt();
            this.variant = buf.readUnsignedByte();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.kind);
            buf.writeByte(this.element);
            buf.writeFloat(this.x);
            buf.writeFloat(this.y);
            buf.writeFloat(this.z);
            buf.writeFloat(this.ax);
            buf.writeFloat(this.ay);
            buf.writeFloat(this.az);
            buf.writeFloat(this.size);
            buf.writeFloat(this.extra);
            buf.writeInt(this.seed);
            buf.writeShort(this.dur);
            buf.writeInt(this.entity);
            buf.writeByte(this.variant);
        }
    }

    public static class HudHandler
    implements IMessageHandler<MsgHud, IMessage> {
        @Override
        public IMessage onMessage(MsgHud msg, MessageContext ctx) {
            UndyingArcana.proxy.onHud(msg);
            return null;
        }
    }

    public static class MsgHud
    implements IMessage {
        public boolean active;
        public String type = "";
        public String header = "";
        public String[] icon = new String[]{"", "", ""};
        public String[] name = new String[]{"", "", ""};
        public int[] cdLeft = new int[3];
        public int[] cdTotal = new int[3];
        public boolean[] unlocked = new boolean[3];
        public int[] need = new int[3];
        public int chargeEl = -1;
        public int chargeNeed = 0;
        public int focus;
        public int focusMax;
        public int combo;
        public int[] cost = new int[3];
        public boolean gun;
        public int mag;
        public int magMax;
        public int reserve;
        public int reloadLeft;
        public int reloadTotal;

        @Override
        public void fromBytes(ByteBuf buf) {
            int i;
            this.active = buf.readBoolean();
            if (!this.active) {
                return;
            }
            this.type = ByteBufUtils.readUTF8String(buf);
            this.header = ByteBufUtils.readUTF8String(buf);
            for (i = 0; i < 3; ++i) {
                this.icon[i] = ByteBufUtils.readUTF8String(buf);
                this.name[i] = ByteBufUtils.readUTF8String(buf);
                this.cdLeft[i] = buf.readInt();
                this.cdTotal[i] = buf.readInt();
                this.unlocked[i] = buf.readBoolean();
                this.need[i] = buf.readShort();
            }
            this.chargeEl = buf.readInt();
            this.chargeNeed = buf.readInt();
            this.focus = buf.readShort();
            this.focusMax = buf.readShort();
            this.combo = buf.readByte();
            for (i = 0; i < 3; ++i) {
                this.cost[i] = buf.readShort();
            }
            this.gun = buf.readBoolean();
            if (this.gun) {
                this.mag = buf.readShort();
                this.magMax = buf.readShort();
                this.reserve = buf.readShort();
                this.reloadLeft = buf.readShort();
                this.reloadTotal = buf.readShort();
            }
        }

        @Override
        public void toBytes(ByteBuf buf) {
            int i;
            buf.writeBoolean(this.active);
            if (!this.active) {
                return;
            }
            ByteBufUtils.writeUTF8String(buf, this.type);
            ByteBufUtils.writeUTF8String(buf, this.header);
            for (i = 0; i < 3; ++i) {
                ByteBufUtils.writeUTF8String(buf, this.icon[i]);
                ByteBufUtils.writeUTF8String(buf, this.name[i]);
                buf.writeInt(this.cdLeft[i]);
                buf.writeInt(this.cdTotal[i]);
                buf.writeBoolean(this.unlocked[i]);
                buf.writeShort(this.need[i]);
            }
            buf.writeInt(this.chargeEl);
            buf.writeInt(this.chargeNeed);
            buf.writeShort(this.focus);
            buf.writeShort(this.focusMax);
            buf.writeByte(this.combo);
            for (i = 0; i < 3; ++i) {
                buf.writeShort(this.cost[i]);
            }
            buf.writeBoolean(this.gun);
            if (this.gun) {
                buf.writeShort(this.mag);
                buf.writeShort(this.magMax);
                buf.writeShort(Math.min(32000, this.reserve));
                buf.writeShort(this.reloadLeft);
                buf.writeShort(this.reloadTotal);
            }
        }
    }

    public static class KeyHandler
    implements IMessageHandler<MsgKey, IMessage> {
        @Override
        public IMessage onMessage(MsgKey msg, MessageContext ctx) {
            EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> SkillServer.onKey(p, msg.slot, msg.down));
            return null;
        }
    }

    public static class MsgKey
    implements IMessage {
        public int slot;
        public boolean down;

        public MsgKey() {
        }

        public MsgKey(int slot, boolean down) {
            this.slot = slot;
            this.down = down;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.slot = buf.readByte();
            this.down = buf.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.slot);
            buf.writeBoolean(this.down);
        }
    }
}

