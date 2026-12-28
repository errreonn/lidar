/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.logging.LogUtils
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.Options
 *  net.minecraft.client.gui.Font
 *  net.minecraft.client.gui.GuiGraphics
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.client.resources.sounds.AbstractTickableSoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance$Attenuation
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.FormattedText
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.util.FormattedCharSequence
 *  net.minecraft.util.RandomSource
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.client.event.RenderLevelStageEvent
 *  net.minecraftforge.client.event.ViewportEvent$ComputeCameraAngles
 *  org.joml.Matrix4f
 */
package com.lidarhorror.client.debug;

import com.lidarhorror.Edition;
import com.lidarhorror.client.ClientSetup;
import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.debug.DebugAnalysis;
import com.lidarhorror.client.debug.DebugView;
import com.lidarhorror.client.debug.DebuggerConfirmationScreen;
import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.MemoryEffects;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.config.LidarConfig;
import com.lidarhorror.scanner.DebuggerTiming;
import com.lidarhorror.scanner.ScanFeature;
import com.lidarhorror.scanner.UpgradeLevels;
import com.lidarhorror.sound.ModSounds;
import com.mojang.logging.LogUtils;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

public class DebuggerClient {
    public static final DebuggerClient INSTANCE = new DebuggerClient();
    private Phase phase = Phase.IDLE;
    private DebugAnalysis analysis;
    private ClientLevel level;
    private UpgradeLevels upgrades;
    private PointMemory memory;
    private long generation;
    private long startedAt;
    private long alertUntil;
    private float yaw;
    private float pitch;
    private float cameraYaw;
    private float cameraPitch;
    private float lastCameraYaw;
    private float lastCameraPitch;
    private Vec3 scanPosition;
    private float scanEyeHeight;
    private boolean pending;
    private boolean previousDown;
    private boolean excluded;
    private int severity;
    private int repaired;
    private int scans;
    private String notice = "";
    private ProtocolSound sound;
    private double duration;

    public Phase phase() {
        return this.phase;
    }

    public boolean exclusive() {
        return this.phase == Phase.SCAN || this.phase == Phase.PROMPT || this.phase == Phase.REPAIR;
    }

    public int severity() {
        return this.severity;
    }

    public int repaired() {
        return this.repaired;
    }

    public int scans() {
        return this.scans;
    }

    public boolean visible() {
        return this.phase != Phase.IDLE;
    }

    public double progress() {
        return this.phase == Phase.SCAN || this.phase == Phase.REPAIR ? Math.min(1.0, (double)(System.nanoTime() - this.startedAt) / 1.0E9 / this.duration) : 0.0;
    }

    public void request() {
        this.pending = true;
    }

    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        LidarClient lidar = LidarClient.INSTANCE;
        while (ClientSetup.DEBUG_SCAN.consumeClick()) {
        }
        boolean down = ClientSetup.DEBUG_SCAN.isDown();
        boolean edge = down && !this.previousDown;
        this.previousDown = down;
        if ((edge || this.pending) && !this.exclusive() && lidar.isActive() && mc.screen == null && mc.isWindowActive() && !mc.isPaused()) {
            if (lidar.upgrades().debugger()) {
                this.start();
            } else {
                lidar.missingCard(ScanFeature.DEBUGGER);
            }
        }
        this.pending = false;
        if (this.phase == Phase.IDLE) {
            return;
        }
        if (mc.level != this.level || mc.player == null || !lidar.isActive() || lidar.memory() != this.memory || this.memory.generation() != this.generation || !lidar.upgrades().equals(this.upgrades)) {
            this.cancel(false);
            return;
        }
        if (this.exclusive() && (mc.isPaused() || !mc.isWindowActive() || MemoryEffects.powerCut() || HitAftermath.powerCut() || mc.getOverlay() != null || mc.screen != null && (this.phase != Phase.PROMPT || !(mc.screen instanceof DebuggerConfirmationScreen)))) {
            this.cancel(true);
            return;
        }
        if (this.phase == Phase.REPAIR) {
            this.lockPlayer();
        }
        if (this.phase == Phase.SCAN && this.moved()) {
            this.cancel(true);
        }
        if (this.phase == Phase.ALERT && System.nanoTime() >= this.alertUntil) {
            this.phase = Phase.IDLE;
            this.notice = "";
            this.closeSound();
        }
    }

    private void start() {
        Minecraft mc = Minecraft.getInstance();
        LidarClient lidar = LidarClient.INSTANCE;
        lidar.cancelForDebugger();
        this.closeSound();
        this.level = mc.level;
        this.memory = lidar.memory();
        this.generation = this.memory.generation();
        this.upgrades = lidar.upgrades();
        this.yaw = mc.player.getYRot();
        this.pitch = mc.player.getXRot();
        this.cameraYaw = this.lastCameraYaw;
        this.cameraPitch = this.lastCameraPitch;
        this.scanPosition = mc.player.position();
        this.scanEyeHeight = mc.player.getEyeHeight();
        this.excluded = Edition.ENTITY && (this.level.dimension() == Level.END || this.level.dimension().lambda$create$1().validPathChar().equals("lidar"));
        this.phase = Phase.SCAN;
        this.severity = 0;
        this.repaired = 0;
        this.analysis = null;
        this.notice = "scanning";
        this.duration = 1.8166666666666667;
        this.startedAt = System.nanoTime();
        this.play((SoundEvent)ModSounds.DEBUG_SCAN.get());
    }

    private boolean moved() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) {
            return true;
        }
        Options keys = mc.options;
        return keys.keyUp.isDown() || keys.keyDown.isDown() || keys.keyLeft.isDown() || keys.keyRight.isDown() || keys.keyJump.isDown() || keys.keyShift.isDown() || p.position().lengthSqr(this.scanPosition) > 1.0E-10 || (double)Math.abs(p.getEyeHeight() - this.scanEyeHeight) > 1.0E-5 || (double)Math.abs(p.getYRot() - this.yaw) > 1.0E-4 || (double)Math.abs(p.getXRot() - this.pitch) > 1.0E-4;
    }

    private void lockPlayer() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null) {
            p.setYRot(this.yaw);
            p.yRotO = this.yaw;
            p.setXRot(this.pitch);
            p.xRotO = this.pitch;
        }
    }

    public void camera(ViewportEvent.ComputeCameraAngles event) {
        if (this.phase == Phase.REPAIR) {
            this.lockPlayer();
            event.setYaw(this.cameraYaw);
            event.setPitch(this.cameraPitch);
        } else {
            this.lastCameraYaw = event.getYaw();
            this.lastCameraPitch = event.getPitch();
            if (this.phase == Phase.SCAN && this.moved()) {
                this.cancel(true);
            }
        }
    }

    public void frame(RenderLevelStageEvent event, Matrix4f view) {
        if (this.phase == Phase.SCAN) {
            if (this.moved()) {
                this.cancel(true);
                return;
            }
            if (!this.excluded) {
                if (this.analysis == null) {
                    this.analysis = new DebugAnalysis(this.memory, new DebugView(event.getCamera().getPosition(), view, event.getProjectionMatrix(), LidarClient.INSTANCE.range()));
                }
                this.analysis.step(250000);
            }
            if (this.progress() >= 1.0) {
                this.finishScan();
            }
        } else if (this.phase == Phase.REPAIR && this.progress() >= 1.0) {
            int live;
            this.closeSound();
            int n = live = this.analysis == null ? 0 : this.analysis.liveDanger();
            if (live >= 4) {
                this.alert(live);
                return;
            }
            this.repaired = this.analysis == null ? 0 : this.analysis.repair(this.severity);
            this.phase = Phase.ALERT;
            this.notice = "repaired";
            this.severity = 0;
            this.alertUntil = System.nanoTime() + 2000000000L;
        }
    }

    private void finishScan() {
        this.closeSound();
        ++this.scans;
        if (this.excluded) {
            this.phase = Phase.IDLE;
            this.notice = "";
            return;
        }
        if (this.analysis == null || !this.analysis.current()) {
            this.cancel(false);
            return;
        }
        this.analysis.finish();
        this.severity = this.analysis.severity();
        LogUtils.getLogger().info("LIDAR_DEBUGGER result level={} inspected={} staleWorld={} sources={} eye={}", new Object[]{this.severity, this.analysis.checked(), this.analysis.stalePoints(), this.analysis.foundSources(), this.analysis.view.eye});
        if (this.severity >= 4) {
            this.alert(this.severity);
            return;
        }
        if (this.severity == 0) {
            this.play((SoundEvent)ModSounds.DEBUG_UNFOUND.get());
            this.phase = Phase.ALERT;
            this.notice = "clear";
            this.alertUntil = System.nanoTime() + 2000000000L;
            return;
        }
        this.phase = Phase.PROMPT;
        this.notice = "level_" + this.severity;
        this.play((SoundEvent)ModSounds.DEBUG_CONFIRM.get());
        Minecraft.getInstance().lambda$new$2((Screen)new DebuggerConfirmationScreen(this.severity));
    }

    public void accept() {
        if (this.phase != Phase.PROMPT || this.analysis == null) {
            return;
        }
        int live = this.analysis.liveDanger();
        if (live >= 4) {
            this.alert(live);
            Minecraft.getInstance().lambda$new$2(null);
            return;
        }
        this.phase = Phase.REPAIR;
        this.notice = "repairing";
        this.duration = DebuggerTiming.repairSeconds(this.severity);
        this.startedAt = System.nanoTime();
        this.cameraYaw = this.lastCameraYaw;
        this.cameraPitch = this.lastCameraPitch;
        this.play(switch (this.severity) {
            case 1 -> (SoundEvent)ModSounds.DEBUG_REPAIR_1.get();
            case 2 -> (SoundEvent)ModSounds.DEBUG_REPAIR_2.get();
            default -> (SoundEvent)ModSounds.DEBUG_REPAIR_3.get();
        });
        Minecraft.getInstance().lambda$new$2(null);
        this.lockPlayer();
    }

    public void reject() {
        if (this.phase == Phase.PROMPT) {
            this.cancel(false);
        }
    }

    private void alert(int level) {
        this.phase = Phase.ALERT;
        this.severity = level;
        this.notice = level == 5 ? "run" : "error";
        this.alertUntil = System.nanoTime() + (level == 5 ? 5000000000L : 3000000000L);
        this.play(level == 5 ? (SoundEvent)ModSounds.DEBUG_RUN.get() : (SoundEvent)ModSounds.DEBUG_ERROR.get());
    }

    public void cancel(boolean feedback) {
        this.closeSound();
        this.phase = feedback ? Phase.ALERT : Phase.IDLE;
        this.severity = 0;
        this.notice = feedback ? "cancelled" : "";
        this.analysis = null;
        this.pending = false;
        if (feedback) {
            this.alertUntil = System.nanoTime() + 1500000000L;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof DebuggerConfirmationScreen) {
            mc.lambda$new$2(null);
        }
    }

    public void reset() {
        this.cancel(false);
        this.previousDown = false;
        this.level = null;
        this.memory = null;
        this.repaired = 0;
        this.scans = 0;
    }

    public float interference() {
        if (this.phase == Phase.REPAIR) {
            return this.severity == 1 ? 0.15f : (this.severity == 2 ? 0.4f : 0.7f);
        }
        return this.phase == Phase.ALERT && this.severity == 4 ? 0.95f : 0.0f;
    }

    public boolean suppressInterference() {
        return this.phase == Phase.ALERT && this.severity == 5;
    }

    public Component status() {
        return Component.translatable((String)("debugger.lidar." + (this.notice.isEmpty() ? "ready" : this.notice)));
    }

    public Component hudStatus() {
        return this.phase == Phase.ALERT && this.severity >= 4 ? Component.translatable((String)("debugger.lidar.level_" + this.severity)) : this.status();
    }

    public void render(GuiGraphics graphics, int width, int height) {
        if (!this.visible()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float noise = this.interference();
        long frame = System.nanoTime() / 45000000L;
        if (noise > 0.0f) {
            int bands = Math.max(1, (int)(noise * 15.0f));
            for (int i = 0; i < bands; ++i) {
                int y = Math.floorMod(frame * 37L + (long)(i * 137), height);
                int alpha = (int)(noise * 45.0f);
                int x = Math.floorMod(frame * 19L + (long)(i * 73), Math.max(1, width / 3));
                graphics.lambda$renderItem$3(x, y, Math.min(width, x + width / 3 + (int)(frame % 91L)), Math.min(height, y + 1 + (int)(noise * 5.0f)), alpha << 24 | 0x9FADA8);
            }
        }
        if (this.phase == Phase.SCAN || this.phase == Phase.REPAIR) {
            int x = width / 4;
            int barWidth = width / 2;
            graphics.lambda$renderItem$3(x, height - 54, x + barWidth, height - 51, -1441587175);
            graphics.lambda$renderItem$3(x, height - 54, x + (int)((double)barWidth * this.progress()), height - 51, -9188684);
            graphics.lambda$renderItem$3(mc.font, this.status(), width / 2, height - 68, -4400431);
        } else if (this.phase == Phase.ALERT && this.severity == 5) {
            float remaining = Math.max(0.0f, Math.min(1.0f, (float)(this.alertUntil - System.nanoTime()) / 5.0E9f));
            float alpha = remaining * remaining * (3.0f - 2.0f * remaining);
            int a = (int)(255.0f * alpha);
            if (a >= 4) {
                float scale = Math.min(7.0f, (float)width * 0.8f / (float)Math.max(1, mc.font.lambda$new$0((FormattedText)this.status())));
                graphics.lambda$renderItem$1().lambda$new$0();
                graphics.lambda$renderItem$1().lambda$new$0((float)width / 2.0f, (float)height / 2.0f, 400.0f);
                graphics.lambda$renderItem$1().popPose(scale, scale, 1.0f);
                Font font = mc.font;
                Component component = this.status();
                Objects.requireNonNull(mc.font);
                graphics.lambda$renderItem$3(font, component, 0, -9 / 2, a << 24 | 0xFF3333);
                graphics.lambda$renderItem$1().popPose();
            }
        } else if (this.phase == Phase.ALERT && this.severity >= 4) {
            int y = height / 3;
            for (FormattedCharSequence line : mc.font.split((FormattedText)this.status(), Math.max(120, width - 40))) {
                graphics.lambda$renderItem$3(mc.font, line, width / 2, y, -52429);
                y += 12;
            }
        }
    }

    private void play(SoundEvent event) {
        boolean normal;
        this.closeSound();
        float volume = ((Double)LidarConfig.SCAN_VOLUME.get()).floatValue() * 0.8f;
        boolean bl = normal = event == ModSounds.DEBUG_SCAN.get() || event == ModSounds.DEBUG_REPAIR_1.get() || event == ModSounds.DEBUG_REPAIR_2.get() || event == ModSounds.DEBUG_REPAIR_3.get();
        if (!normal) {
            volume *= 4.0f;
        }
        this.sound = new ProtocolSound(event, volume);
        Minecraft.getInstance().getSoundManager().apply((SoundInstance)this.sound);
    }

    private void closeSound() {
        if (this.sound != null) {
            this.sound.finish();
            Minecraft.getInstance().getSoundManager().prepare((SoundInstance)this.sound);
            this.sound = null;
        }
    }

    public static enum Phase {
        IDLE,
        SCAN,
        PROMPT,
        REPAIR,
        ALERT;

    }

    private static final class ProtocolSound
    extends AbstractTickableSoundInstance {
        ProtocolSound(SoundEvent event, float gain) {
            super(event, SoundSource.PLAYERS, RandomSource.triangle());
            this.volume = gain;
            this.pitch = 1.0f;
            this.relative = true;
            this.looping = false;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        public void tick() {
        }

        void finish() {
            this.stop();
        }
    }
}

