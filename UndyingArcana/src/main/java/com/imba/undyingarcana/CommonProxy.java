/*
 * Decompiled with CFR 0.152.
 */
package com.imba.undyingarcana;

import com.imba.undyingarcana.SkillNet;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;

public class CommonProxy {
    public void init() {
    }

    public void onHud(SkillNet.MsgHud msg) {
    }

    public void onFx(SkillNet.MsgFx msg) {
    }

    /** Client: play a weapon clip on the local player right away (no server round trip). */
    public void weaponPose(int pose, int dur) {
    }

    public void onPose(SkillNet.MsgPose msg) {
    }

    public void onShake(SkillNet.MsgShake msg) {
    }

    public void onMoon(boolean on) {
    }

    public void onStory(SkillNet.MsgStory msg) {
    }

    public void onDrill(SkillNet.MsgDrill msg) {
    }

    public void onTutorial(SkillNet.MsgTutorial msg) {
    }

    public void onStats(SkillNet.MsgStats msg) {
    }

    public void onQuestDefs(SkillNet.MsgQuestDefs msg) {
    }

    public void onQuestProg(SkillNet.MsgQuestProg msg) {
    }

    public void onClan(SkillNet.MsgClan msg) {
    }

    public void onAllyHud(String json) {
    }

    public void onBossHud(String json) {
    }

    public void onGateHud(String json) {
    }

    public void onUltCine(SkillNet.MsgUltCine msg) {
    }

    public void onDomainSync(SkillNet.MsgDomainSync msg) {
    }

    public void onClashSync(SkillNet.MsgClashSync msg) {
    }

    public void onDamagePop(SkillNet.MsgDamagePop msg) {
    }

    public void onBestiary(String json) {
    }

    public void onGateBoon(String json) {
    }

    public void onMartial(String json) {
    }

    public void onForm(int entity, int form, int mat) {
    }

    public void onEcon(SkillNet.MsgEcon msg) {
    }

    public void onOpen(SkillNet.MsgOpen msg) {
    }

    public void onPower(SkillNet.MsgPower msg) {
    }

    public void onSurv(SkillNet.MsgSurv msg) {
    }

    public void onWeave(SkillNet.MsgWeave msg) {
    }

    public void openPage(NBTTagCompound page) {
    }

    public void boltTrail(Entity bolt, int element, float size, int kind) {
    }

    public boolean hasGrainBoost() {
        return false;
    }

    /** Client: is the local player winded (out of stamina)? */
    public boolean isWinded() {
        return false;
    }
}

