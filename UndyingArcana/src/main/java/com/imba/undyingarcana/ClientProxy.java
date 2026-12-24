/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.CatalystClient;
import com.imba.undyingarcana.CombatClient;
import com.imba.undyingarcana.CommonProxy;
import com.imba.undyingarcana.DebugToggles;
import com.imba.undyingarcana.FxClient;
import com.imba.undyingarcana.FxMesh;
import com.imba.undyingarcana.GearTooltips;
import com.imba.undyingarcana.GuiBlocks;
import com.imba.undyingarcana.GuiForge;
import com.imba.undyingarcana.GuiGrimoire;
import com.imba.undyingarcana.GuiJeweler;
import com.imba.undyingarcana.GuiJournal;
import com.imba.undyingarcana.GuiShop;
import com.imba.undyingarcana.GuiShrine;
import com.imba.undyingarcana.GuiStats;
import com.imba.undyingarcana.GuiWeave;
import com.imba.undyingarcana.LockOnClient;
import com.imba.undyingarcana.MartialAnim;
import com.imba.undyingarcana.PackSystems;
import com.imba.undyingarcana.PairRender;
import com.imba.undyingarcana.ParryAnim;
import com.imba.undyingarcana.PowerHud;
import com.imba.undyingarcana.RelicClient;
import com.imba.undyingarcana.SkillHud;
import com.imba.undyingarcana.SkillKeys;
import com.imba.undyingarcana.SkillNet;
import com.imba.undyingarcana.SkillTooltips;
import com.imba.undyingarcana.SpellAnim;
import com.imba.undyingarcana.SpellKeys;
import com.imba.undyingarcana.SpellWheel;
import com.imba.undyingarcana.SurvivalClient;
import com.imba.undyingarcana.ZombieClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;

public class ClientProxy
extends CommonProxy {
    @Override
    public void init() {
        SkillKeys.register();
        MinecraftForge.EVENT_BUS.register(new SkillKeys());
        MinecraftForge.EVENT_BUS.register(new SkillHud());
        MinecraftForge.EVENT_BUS.register(new FxClient());
        MinecraftForge.EVENT_BUS.register(new FxMesh());
        MinecraftForge.EVENT_BUS.register(new FxSprite());
        MinecraftForge.EVENT_BUS.register(new FxHits());
        MinecraftForge.EVENT_BUS.register(new FxCine());
        MinecraftForge.EVENT_BUS.register(new FxPerf());
        MinecraftForge.EVENT_BUS.register(new ArcaneShaders());
        MinecraftForge.EVENT_BUS.register(new WeaponUltCine());
        MinecraftForge.EVENT_BUS.register(new MusicDirector());
        MinecraftForge.EVENT_BUS.register(new DomainClient());
        MinecraftForge.EVENT_BUS.register(new WeaponTrail());
        MinecraftForge.EVENT_BUS.register(new SkillTooltips());
        MinecraftForge.EVENT_BUS.register(new ZombieClient());
        GuiStats.registerKey();
        MinecraftForge.EVENT_BUS.register(new GuiStats.Keys());
        GuiJournal.registerKey();
        MinecraftForge.EVENT_BUS.register(new GuiJournal.Client());
        MinecraftForge.EVENT_BUS.register(new Tutorial.Client());
        MinecraftForge.EVENT_BUS.register(new DummyClient());
        MinecraftForge.EVENT_BUS.register(new GearTooltips());
        PowerHud.registerKey();
        CombatClient.registerKey();
        WeaponClient.registerKey();
        LockOnClient.registerKey();
        SpellKeys.register();
        MinecraftForge.EVENT_BUS.register(new SpellKeys());
        MinecraftForge.EVENT_BUS.register(new SpellWheel());
        MinecraftForge.EVENT_BUS.register(new PowerHud());
        MinecraftForge.EVENT_BUS.register(new AllyHud());
        MinecraftForge.EVENT_BUS.register(new BossHud());
        GateHud.registerKey();
        MinecraftForge.EVENT_BUS.register(new GateHud());
        MinecraftForge.EVENT_BUS.register(new GateAtmosphereClient());
        MinecraftForge.EVENT_BUS.register(new DamageNumbers.Client());
        MinecraftForge.EVENT_BUS.register(new BossBarClient());
        MinecraftForge.EVENT_BUS.register(new TopCard());
        GateBlocks.initClient();
        SmithClient.init();
        CookClient.init();
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(BossTrophy.Tile.class, new RenderBossTrophy());
        GuiMartial.registerKey();
        MinecraftForge.EVENT_BUS.register(new GuiMartial.Keys());
        MinecraftForge.EVENT_BUS.register(new FormClient());
        MinecraftForge.EVENT_BUS.register(new CombatClient());
        MinecraftForge.EVENT_BUS.register(new WeaponClient());
        MinecraftForge.EVENT_BUS.register(new LockOnClient());
        MinecraftForge.EVENT_BUS.register(new SurvivalClient());
        SurvivalClient.init();
        RelicClient.init();
        MinecraftForge.EVENT_BUS.register(new RelicClient());
        MinecraftForge.EVENT_BUS.register(new CatalystClient());
        PairRender.init();
        MinecraftForge.EVENT_BUS.register(new MartialAnim());
        MinecraftForge.EVENT_BUS.register(new SpellAnim());
        MinecraftForge.EVENT_BUS.register(new ParryAnim());
        MinecraftForge.EVENT_BUS.register(new WeaponAnim());
        MinecraftForge.EVENT_BUS.register(new PlayerMotion());
        MinecraftForge.EVENT_BUS.register(new PackSystems.ClientTooltips());
        MinecraftForge.EVENT_BUS.register(new StoryClient());
        MinecraftForge.EVENT_BUS.register(new StoryStage());
        MinecraftForge.EVENT_BUS.register(new StoryRoomClient());
        DebugToggles.init();
        ClientSettings.load();
    }

    @Override
    public void onHud(SkillNet.MsgHud msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> SkillHud.receive(msg));
    }

    @Override
    public void onFx(SkillNet.MsgFx msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> FxClient.play(msg));
    }

    @Override
    public void weaponPose(int pose, int dur) {
        WeaponAnim.local(pose, dur);
    }

    @Override
    public void onPose(SkillNet.MsgPose msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> MartialAnim.receive(msg));
    }

    @Override
    public void onShake(SkillNet.MsgShake msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> FxClient.shake(msg.power, msg.ticks));
    }

    @Override
    public void onStory(SkillNet.MsgStory msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> StoryClient.receive(msg));
    }

    @Override
    public void onDrill(SkillNet.MsgDrill msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> DummyClient.receive(msg));
    }

    @Override
    public void onTutorial(SkillNet.MsgTutorial msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> Tutorial.Client.receive(msg.on, msg.steps, msg.done, msg.good));
    }

    @Override
    public void onMoon(boolean on) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            ZombieClient.bloodMoon = on;
            return ZombieClient.bloodMoon;
        });
    }

    @Override
    public void onStats(SkillNet.MsgStats msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            GuiStats.data = msg;
            return GuiStats.data;
        });
    }

    @Override
    public void onQuestDefs(SkillNet.MsgQuestDefs msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> GuiJournal.receiveDefs(msg));
    }

    @Override
    public void onQuestProg(SkillNet.MsgQuestProg msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> GuiJournal.receiveProgress(msg.json));
    }

    @Override
    public void onOpen(SkillNet.MsgOpen msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            if (msg.kind == 6) {
                GuiScreen cur = Minecraft.getMinecraft().currentScreen;
                if (cur instanceof GuiTravelMerchant) {
                    ((GuiTravelMerchant) cur).update(msg.json);
                } else {
                    Minecraft.getMinecraft().displayGuiScreen(new GuiTravelMerchant(msg.json));
                }
                return;
            }
            Minecraft.getMinecraft().displayGuiScreen(msg.kind == 7 ? new GuiSmith(msg.json) : msg.kind == 5 ? new GuiWeaponTalent() : msg.kind == 2 ? new GuiGrimoire() : (msg.kind == 0 ? new GuiJeweler() : (msg.kind == 3 ? new GuiShrine(msg.json) : (msg.kind == 4 ? new GuiForge() : new GuiShop(msg.json)))));
        });
    }

    @Override
    public void onAllyHud(String json) {
        Minecraft.getMinecraft().addScheduledTask(() -> AllyHud.set(json));
    }

    @Override
    public void onBossHud(String json) {
        Minecraft.getMinecraft().addScheduledTask(() -> BossHud.set(json));
    }

    @Override
    public void onGateHud(String json) {
        Minecraft.getMinecraft().addScheduledTask(() -> GateHud.set(json));
    }

    @Override
    public void onUltCine(SkillNet.MsgUltCine msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> WeaponUltCine.start(msg));
    }

    @Override
    public void onDomainSync(SkillNet.MsgDomainSync msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> DomainClient.receive(msg));
    }

    @Override
    public void onClashSync(SkillNet.MsgClashSync msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> DomainClient.receiveClash(msg));
    }

    @Override
    public void onDamagePop(SkillNet.MsgDamagePop msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> DamageNumbers.Client.add(msg));
    }

    @Override
    public void onBestiary(String json) {
        Minecraft.getMinecraft().addScheduledTask(() -> GuiBestiary.receive(json));
    }

    @Override
    public void onGateBoon(String json) {
        Minecraft.getMinecraft().addScheduledTask(() -> GuiGateBoon.open(json));
    }

    @Override
    public void onMartial(String json) {
        if (json.startsWith("F")) {
            Minecraft.getMinecraft().addScheduledTask(() -> GuiForms.set(json.substring(1)));
            return;
        }
        Minecraft.getMinecraft().addScheduledTask(() -> GuiMartial.set(json));
    }

    @Override
    public void onForm(int entity, int form, int mat) {
        Minecraft.getMinecraft().addScheduledTask(() -> FormClient.receive(entity, form, mat));
    }

    @Override
    public void onClan(SkillNet.MsgClan msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            GuiScreen s = Minecraft.getMinecraft().currentScreen;
            if (s instanceof GuiShrine) {
                ((GuiShrine)s).clan(msg.json);
            } else {
                GuiShrine.pendingClan = msg.json;
            }
        });
    }

    @Override
    public void onEcon(SkillNet.MsgEcon msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            GuiScreen s = Minecraft.getMinecraft().currentScreen;
            if (s instanceof GuiShop) {
                ((GuiShop)s).econ(msg.json);
            } else if (s instanceof GuiShrine) {
                ((GuiShrine)s).econ(msg.json);
            }
        });
    }

    @Override
    public void onWeave(SkillNet.MsgWeave msg) {
        if (msg.mode == 1) {
            Minecraft.getMinecraft().addScheduledTask(() -> GuiWeave.receiveDomain(msg.tag));
            return;
        }
        Minecraft.getMinecraft().addScheduledTask(() -> GuiWeave.receive(msg.tag));
    }

    @Override
    public void openPage(NBTTagCompound page) {
        Minecraft.getMinecraft().displayGuiScreen(GuiBlocks.forPage(page));
    }

    @Override
    public void onSurv(SkillNet.MsgSurv msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> SurvivalClient.onMsg(msg));
    }

    @Override
    public void onPower(SkillNet.MsgPower msg) {
        Minecraft.getMinecraft().addScheduledTask(() -> PowerHud.receive(msg));
    }

    @Override
    public void boltTrail(Entity bolt, int element, float size, int kind) {
        FxClient.boltTrail(bolt, element, size, kind);
    }

    @Override
    public boolean hasGrainBoost() {
        return SurvivalClient.on && SurvivalClient.nutrition != null && SurvivalClient.nutrition.length > 1 && SurvivalClient.nutrition[1] >= 60;
    }

    @Override
    public boolean isWinded() {
        SkillNet.MsgPower d = PowerHud.data;
        return d != null && d.on && (d.combatFlags & 8) != 0;
    }
}

