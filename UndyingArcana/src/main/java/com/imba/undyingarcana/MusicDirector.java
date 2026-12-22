package com.imba.undyingarcana;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Plays the mod's music (CC0 tracks, see CREDITS_AUDIO.md) for the scene the player is in. In order of
 * priority the scenes are: the Undying King nearby, any other boss nearby, a Blood Moon night in the
 * Overworld, and inside a gate.
 *
 * Each scene has three tracks. A new one is picked every time the scene starts, never the one heard last.
 * Tracks loop seamlessly (the files are cut for it) and fade in and out. A scene must hold for 2 s before
 * its music starts, so a boss stepping in and out of range does not flicker the music.
 *
 * When a boss the music was playing for dies, a short victory fanfare plays instead. Vanilla background
 * music is held back while mod music plays.
 *
 * Follows the vanilla Music volume slider and can be switched off in the mod's client settings (Battle Music).
 * Client only.
 */
@SideOnly(Side.CLIENT)
public final class MusicDirector {
    static final int NONE = 0;
    static final int GATE = 1;
    static final int BLOOD_MOON = 2;
    static final int BOSS = 3;
    static final int FINAL = 4;
    private static final String[] PREFIX = {null, "music_gate_", "music_bloodmoon_", "music_boss_", "music_final_"};
    private static final double BOSS_RANGE = 48.0;
    private static final double FINAL_RANGE = 64.0;
    /** Ticks a new scene must hold before it takes over, and ticks of silence before music stops. */
    private static final int ENTER_TICKS = 40;
    private static final int LEAVE_TICKS = 120;
    private static final int VICTORY_HOLD_TICKS = 300;

    private final Random rand = new Random();
    private final Map<Integer, Integer> lastTrack = new HashMap<>();
    private Track playing;
    /** The previous track while it fades out under the new one. */
    private Track fading;
    private int playingScene = NONE;
    private int candidate = NONE;
    private int candidateTicks;
    private int quietTicks;
    private int holdTicks;
    /** Ticks in a row the sound engine has not been playing our track. */
    private int silentTicks;
    /** Ticks since our track started. */
    private int trackTicks;
    /** The boss the current boss music is for, to notice when it dies. */
    private EntityLivingBase boss;

    /** A looping, fading music track. */
    private static final class Track extends MovingSound {
        private final SoundEvent event;
        private final float target;
        /** Started a second time, after the engine dropped it. */
        private boolean again;
        private float fadeStep;
        private boolean stopping;

        Track(SoundEvent ev, boolean loop, float volume) {
            super(ev, SoundCategory.MUSIC);
            this.event = ev;
            this.repeat = loop;
            this.repeatDelay = 0;
            this.attenuationType = ISound.AttenuationType.NONE;
            this.target = volume;
            this.volume = loop ? 0.001f : volume;
            this.fadeStep = volume / 40.0f;  // 2 s fade in
        }

        void fadeOut(int ticks) {
            this.stopping = true;
            this.fadeStep = Math.max(0.001f, this.volume / Math.max(1, ticks));
        }

        @Override
        public void update() {
            if (this.stopping) {
                this.volume -= this.fadeStep;
                if (this.volume <= 0.001f) {
                    this.volume = 0.0f;
                    this.donePlaying = true;
                }
            } else if (this.volume < this.target) {
                this.volume = Math.min(this.target, this.volume + this.fadeStep);
            }
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null) {
            this.stopNow(mc);
            return;
        }
        if (mc.isGamePaused()) {
            return;
        }
        if (!ClientSettings.modMusic) {
            this.fadeOut(20);
            this.playingScene = NONE;
            return;
        }
        if (this.holdTicks > 0) {
            this.holdTicks--;
        }
        // A fanfare that ran out, or a track the engine dropped (sounds reloaded, volume was at 0), never reports
        // itself as done: forget it once the engine has been silent for a second, or vanilla music stays blocked.
        this.trackTicks++;
        this.silentTicks = this.playing == null || mc.getSoundHandler().isSoundPlaying(this.playing) ? 0 : this.silentTicks + 1;
        if (this.playing != null && (this.playing.isDonePlaying() || this.silentTicks > 20)) {
            Track gone = this.playing;
            mc.getSoundHandler().stopSound(gone);
            this.playing = null;
            this.silentTicks = 0;
            // the engine drops a stream that stutters as it starts, as it may when a boss dies: give a fanfare one more try
            if (!gone.canRepeat() && !gone.stopping && !gone.again && this.trackTicks < 100) {
                this.playing = new Track(gone.event, false, gone.target);
                this.playing.again = true;
                this.trackTicks = 0;
                mc.getSoundHandler().playSound(this.playing);
            }
        }
        if (this.fading != null && this.fading.isDonePlaying()) {
            this.fading = null;
        }
        // victory: the boss we were playing for died in front of us
        if (this.boss != null && (this.playingScene == BOSS || this.playingScene == FINAL)) {
            if (this.boss.getHealth() <= 0.0f || this.boss.deathTime > 0) {
                this.boss = null;
                this.fadeOut(10);
                this.start(mc, "music_victory_", NONE, false, 1.0f);
                this.playingScene = NONE;
                this.holdTicks = VICTORY_HOLD_TICKS;
                return;
            }
        }
        if (mc.world.getTotalWorldTime() % 10 != 0) {
            return;
        }
        int scene = this.holdTicks > 0 ? NONE : this.scene(mc);
        if (scene == this.playingScene) {
            this.candidate = scene;
            this.candidateTicks = 0;
            this.quietTicks = 0;
            if (scene != NONE && this.playing == null) {
                this.start(mc, PREFIX[scene], scene, true, 1.0f);  // track ended or was stopped: start again
            }
            return;
        }
        if (scene == NONE) {
            this.quietTicks += 10;
            if (this.quietTicks >= LEAVE_TICKS && this.playingScene != NONE) {
                this.fadeOut(60);
                this.playingScene = NONE;
                this.boss = null;
            }
            return;
        }
        if (scene != this.candidate) {
            this.candidate = scene;
            this.candidateTicks = 0;
        }
        this.candidateTicks += 10;
        // a boss interrupts at once; a calmer scene must hold first
        if (scene > this.playingScene || this.candidateTicks >= ENTER_TICKS) {
            this.fadeOut(40);
            this.start(mc, PREFIX[scene], scene, true, 1.0f);
            this.playingScene = scene;
            this.quietTicks = 0;
        }
    }

    private int scene(Minecraft mc) {
        EntityPlayer p = mc.player;
        EntityLivingBase best = null;
        boolean king = false;
        double bestD = Double.MAX_VALUE;
        for (Entity en : mc.world.loadedEntityList) {
            if (!(en instanceof EntityLivingBase) || !BossTracker.isBoss(en)) {
                continue;
            }
            boolean isKing = en instanceof EntityUndyingKing;
            double r = isKing ? FINAL_RANGE : BOSS_RANGE;
            double d = en.getDistanceSq(p);
            if (d > r * r) {
                continue;
            }
            if (isKing && !king || isKing == king && d < bestD) {
                best = (EntityLivingBase) en;
                king = isKing;
                bestD = d;
            }
        }
        if (best != null) {
            this.boss = best;
            return king ? FINAL : BOSS;
        }
        int dim = mc.world.provider.getDimension();
        if (ZombieClient.bloodMoon && dim == 0) {
            return BLOOD_MOON;
        }
        if (dim == GateDimension.ID) {
            return GATE;
        }
        return NONE;
    }

    private void start(Minecraft mc, String prefix, int scene, boolean loop, float volume) {
        if (mc.gameSettings.getSoundLevel(SoundCategory.MUSIC) <= 0.0f || mc.gameSettings.getSoundLevel(SoundCategory.MASTER) <= 0.0f) {
            return;  // muted: the engine would not start it; tried again while the scene lasts
        }
        int last = this.lastTrack.getOrDefault(scene, 0);
        int pick = 1 + this.rand.nextInt(3);
        if (pick == last) {
            pick = 1 + (pick % 3);
        }
        this.lastTrack.put(scene, pick);
        SoundEvent ev = ModSounds.EVENTS.get(prefix + pick);
        if (ev == null) {
            return;
        }
        if (this.playing == null && this.fading == null) {
            // silence vanilla background music before ours starts (ours is not playing, so only vanilla stops)
            mc.getSoundHandler().stop("", SoundCategory.MUSIC);
        }
        if (this.playing != null) {
            // crossfade: the current track fades out under the new one
            this.fadeOut(40);
            if (this.fading != null) {
                mc.getSoundHandler().stopSound(this.fading);
            }
            this.fading = this.playing;
        }
        this.playing = new Track(ev, loop, volume);
        this.trackTicks = 0;
        mc.getSoundHandler().playSound(this.playing);
    }

    private void fadeOut(int ticks) {
        if (this.playing != null && !this.playing.stopping) {
            this.playing.fadeOut(ticks);
        }
    }

    private void stopNow(Minecraft mc) {
        if (this.playing != null) {
            mc.getSoundHandler().stopSound(this.playing);
            this.playing = null;
        }
        if (this.fading != null) {
            mc.getSoundHandler().stopSound(this.fading);
            this.fading = null;
        }
        this.playingScene = NONE;
        this.candidate = NONE;
        this.boss = null;
        this.holdTicks = 0;
    }

    /** Holds vanilla background music back while ours plays. */
    @SubscribeEvent
    public void onPlaySound(PlaySoundEvent e) {
        ISound s = e.getSound();
        if (s == null || s instanceof Track || (this.playing == null || this.playing.isDonePlaying()) && this.fading == null) {
            return;
        }
        if (s.getCategory() == SoundCategory.MUSIC) {
            e.setResultSound(null);
        }
    }
}
