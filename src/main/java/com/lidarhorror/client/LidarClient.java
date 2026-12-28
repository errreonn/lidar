/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.network.chat.Component
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.world.entity.EquipmentSlot
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.Level
 *  org.joml.Matrix4f
 */
package com.lidarhorror.client;

import com.lidarhorror.client.ClientSetup;
import com.lidarhorror.client.VhsControls;
import com.lidarhorror.client.debug.DebuggerClient;
import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.HorrorClient;
import com.lidarhorror.client.horror.MemoryEffects;
import com.lidarhorror.client.horror.MemoryTransitions;
import com.lidarhorror.client.horror.WorldImprints;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.client.render.LidarRenderer;
import com.lidarhorror.client.scan.ScanControl;
import com.lidarhorror.client.scan.ScanPattern;
import com.lidarhorror.client.scan.SpherePattern;
import com.lidarhorror.client.scan.SurfaceDistribution;
import com.lidarhorror.client.sound.ScannerAudio;
import com.lidarhorror.config.LidarConfig;
import com.lidarhorror.item.ScannerItem;
import com.lidarhorror.item.ScannerUpgrades;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.scanner.ScanFeature;
import com.lidarhorror.scanner.ScanMode;
import com.lidarhorror.scanner.ScanProfile;
import com.lidarhorror.scanner.UpgradeLevels;
import com.lidarhorror.story.PocketRealms;
import java.nio.FloatBuffer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

public class LidarClient {
    private static final double FULL_SWEEP_ACCELERATION = 1.5;
    public static final LidarClient INSTANCE = new LidarClient();
    private PointMemory memory = new PointMemory();
    private final Map<ResourceKey<Level>, PointMemory> memories = new HashMap<ResourceKey<Level>, PointMemory>();
    private ResourceKey<Level> memoryDimension;
    private final LidarRenderer renderer = new LidarRenderer();
    private final ScanPattern pattern = new ScanPattern();
    private final SpherePattern spherePattern = new SpherePattern();
    private final ScanControl control = new ScanControl();
    private final ScannerAudio audio = new ScannerAudio();
    private ClientLevel level;
    private LocalPlayer player;
    private ScanMode mode = ScanMode.SPREAD;
    private ScanMode activeMode;
    private ScanProfile profile;
    private boolean equipped;
    private boolean emissionAllowed;
    private boolean sphereReady;
    private double visibleSphereStripe = -1.0;
    private double coneScale = 1.0;
    private long epoch;
    private long lastFrame;
    private double seconds;
    private int completedSweeps;
    private UpgradeLevels upgrades = UpgradeLevels.NONE;
    private boolean sensorPreparing;

    public void tick() {
        boolean controlsUsable;
        UpgradeLevels installed;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != this.level || mc.player != this.player) {
            this.stopScanning();
            this.control.reset();
            HorrorClient.INSTANCE.reset();
            MemoryTransitions.settle();
            if (this.memoryDimension != null) {
                if (this.memoryDimension.equals(PocketRealms.LEVEL) && (mc.level == null || !mc.level.dimension().equals(this.memoryDimension))) {
                    WorldImprints.forget(this.memory);
                    this.memory.clear();
                    this.memories.remove(this.memoryDimension);
                    MemoryEffects.forgetDimension(this.memoryDimension);
                } else {
                    this.memories.put(this.memoryDimension, this.memory);
                }
            }
            if (mc.level != null) {
                this.memoryDimension = mc.level.dimension();
                this.memory = this.memories.computeIfAbsent(this.memoryDimension, key -> new PointMemory());
                MemoryEffects.dimension(this.memoryDimension);
                this.memory.markAllDirty();
            }
            ++this.epoch;
            this.renderer.close();
            this.level = mc.level;
            this.player = mc.player;
        }
        if (this.player == null || this.level == null || !LidarConfig.SERVER_SPEC.isLoaded()) {
            return;
        }
        this.equipped = false;
        ItemStack selected = ItemStack.EMPTY;
        if (LidarClient.isScanner(this.player.getMainHandItem())) {
            selected = this.player.getMainHandItem();
            this.equipped = true;
        } else if (LidarClient.isScanner(this.player.getOffhandItem())) {
            selected = this.player.getOffhandItem();
            this.equipped = true;
        }
        UpgradeLevels upgradeLevels = installed = selected.lambda$expandBlockState$5() ? this.upgrades : ScannerUpgrades.read(selected);
        if (!installed.equals(this.upgrades)) {
            this.stopScanning();
            this.control.cancel();
            this.upgrades = installed;
            this.memory.advance(0.0, this.lifetimeSeconds());
        }
        if (!this.isActive()) {
            this.stopScanning();
            this.control.reset();
        }
        while (ClientSetup.SCAN.consumeClick()) {
        }
        boolean bl = controlsUsable = mc.screen == null && mc.isWindowActive() && !mc.isPaused();
        while (ClientSetup.FULL_SCAN.consumeClick()) {
        }
        while (ClientSetup.SPHERE_SCAN.consumeClick()) {
        }
        while (ClientSetup.CONE_UP.consumeClick()) {
            if (!controlsUsable || !this.isActive()) continue;
            this.changeConeDegrees(5.0);
        }
        while (ClientSetup.CONE_DOWN.consumeClick()) {
            if (!controlsUsable || !this.isActive()) continue;
            this.changeConeDegrees(-5.0);
        }
        if (mc.screen == null && mc.isWindowActive() && !mc.isPaused()) {
            while (ClientSetup.CLEAR.consumeClick()) {
                this.clearMemory();
            }
            while (ClientSetup.VHS.consumeClick()) {
                VhsControls.cycle();
            }
        }
        if (mc.screen != null || !mc.isWindowActive() || mc.isPaused()) {
            this.audio.close();
        }
    }

    public void sensorPreparing(boolean value) {
        this.sensorPreparing = value;
    }

    public void holdAcquisition() {
        this.seconds = 0.0;
        this.lastFrame = System.nanoTime();
        this.audio.close();
    }

    public boolean updateScanInput() {
        boolean menuGesture;
        Minecraft mc = Minecraft.getInstance();
        if (!this.isActive() || mc.getCameraEntity() != this.player) {
            this.stopScanning();
            this.control.reset();
            return false;
        }
        long now = System.nanoTime();
        boolean usable = !mc.isPaused() && mc.screen == null && mc.getOverlay() == null && mc.isWindowActive() && !MemoryEffects.powerCut() && !HitAftermath.powerCut() && !DebuggerClient.INSTANCE.exclusive();
        boolean fullDown = this.holdingScanner() && mc.options.keyUse.isDown() || ClientSetup.FULL_SCAN.isDown() || this.mode == ScanMode.SWEEP && ClientSetup.SCAN.isDown();
        boolean bl = menuGesture = this.holdingScanner() && this.player.isShiftKeyDown() && mc.options.keyUse.isDown();
        if (this.isSphereScan() && !usable) {
            this.stopScanning();
            this.control.cancel();
        }
        if (this.control.update(fullDown, ClientSetup.SPHERE_SCAN.isDown(), usable && !menuGesture, this.upgrades.fullScan(), this.upgrades.sphereScan())) {
            this.stopScanning();
            this.activeMode = this.control.isSphere() ? ScanMode.SPHERE : ScanMode.SWEEP;
            this.profile = this.activeMode == ScanMode.SPHERE ? this.activeMode.profile() : this.activeMode.profile().acceleratedSweep(1.5);
            HitAftermath.scanStarted(this.activeMode);
            HorrorClient.INSTANCE.fullScanStarted();
        }
        if (!this.control.isSweeping()) {
            ScanMode requested = null;
            if (usable && !HitAftermath.reversing()) {
                if (this.holdingScanner() && mc.options.keyAttack.isDown()) {
                    requested = this.mode == ScanMode.SWEEP ? ScanMode.SPREAD : this.mode;
                } else if (this.mode != ScanMode.SWEEP && ClientSetup.SCAN.isDown()) {
                    requested = this.mode;
                }
            }
            if (requested != this.activeMode) {
                this.stopScanning();
                this.activeMode = requested;
                if (requested != null) {
                    HitAftermath.scanStarted(requested);
                }
            }
            if (requested != null) {
                this.profile = requested.profile();
            }
        }
        boolean bl2 = this.emissionAllowed = usable && this.activeMode != null && !this.sweepEmissionComplete();
        if (this.emissionAllowed) {
            double d = this.seconds = this.lastFrame == 0L ? 0.016666666666666666 : Math.min(0.25, (double)(now - this.lastFrame) / 1.0E9);
            if (this.activeMode.isSweep()) {
                this.seconds = Math.min(this.seconds, (1.0 - this.sweepProgress()) * this.profile.sweepSeconds());
            }
            this.lastFrame = now;
            if (!this.sensorPreparing && !HitAftermath.reversing()) {
                this.memory.advance(this.seconds, this.lifetimeSeconds());
            }
        } else {
            this.seconds = 0.0;
            this.lastFrame = 0L;
        }
        if (this.sensorPreparing) {
            this.seconds = 0.0;
            this.audio.close();
        } else if (!this.isSphereScan() || this.sphereReady) {
            this.audio.update(this.activeMode, this.emissionAllowed, this.sweepProgress());
        }
        return this.activeMode != null;
    }

    public void requestFullScan() {
        if (this.isActive() && Minecraft.getInstance().screen == null) {
            if (this.upgrades.fullScan()) {
                this.control.requestFullScan();
            } else {
                this.missingCard(ScanFeature.FULL);
            }
        }
    }

    public void requestSphereScan() {
        if (this.isActive() && Minecraft.getInstance().screen == null) {
            if (this.upgrades.sphereScan()) {
                this.control.requestSphereScan();
            } else {
                this.missingCard(ScanFeature.SPHERE);
            }
        }
    }

    public void missingCard(ScanFeature feature) {
        if (this.player != null) {
            this.player.lambda$updateAutoJump$0((Component)Component.lambda$getString$0((String)"hud.lidar.card_required", (Object[])new Object[]{Component.translatable((String)("item.lidar." + feature.id + "_card"))}), true);
        }
    }

    public void cancelForDebugger() {
        this.stopScanning();
        this.control.cancel();
    }

    public void interruptScan() {
        this.stopScanning();
        this.control.cancel();
    }

    public boolean isSphereScan() {
        return this.activeMode == ScanMode.SPHERE;
    }

    public int sphereFaceMask() {
        return this.spherePattern.faceMask();
    }

    public double sphereStripeY() {
        return this.spherePattern.stripeY();
    }

    public double visibleSphereStripeY() {
        return this.visibleSphereStripe;
    }

    public void sphereStripeRead(double y) {
        this.visibleSphereStripe = y;
    }

    public void sphereSurfaces(SurfaceDistribution surfaces) {
        this.spherePattern.surfaces(surfaces);
    }

    public void spherePrepared() {
        this.lastFrame = System.nanoTime();
        this.sphereReady = true;
        this.audio.update(this.activeMode, this.emissionAllowed, this.sweepProgress());
    }

    public int writeSamples(FloatBuffer target, Matrix4f projection, int width, int height) {
        if (!this.emissionAllowed) {
            return 0;
        }
        double rate = this.profile.samplesPerSecond() * (!this.activeMode.isSweep() && this.completedSweeps > 0 ? 1.25 : 1.0) * this.upgrades.speedMultiplier();
        double acceleration = this.activeMode == ScanMode.SPHERE ? this.profile.samplesPerSecond() / ScanMode.SWEEP.profile().samplesPerSecond() : (this.activeMode == ScanMode.SWEEP ? 1.5 : 1.0);
        int frameBudget = Math.min(65536, Math.max((int)Math.round((double)((Integer)LidarConfig.SAMPLES_PER_FRAME.get()).intValue() * this.upgrades.speedMultiplier() * acceleration), (int)Math.ceil(this.seconds * rate) + 1));
        if (this.isSphereScan()) {
            return this.spherePattern.write(target, this.seconds, rate, this.profile.sweepSeconds(), frameBudget, 512);
        }
        return this.pattern.write(target, this.seconds, rate, frameBudget, this.activeMode == ScanMode.SWEEP, this.profile.sweepSeconds(), this.activeMode == ScanMode.SWEEP ? this.profile.coneDegrees() : this.coneDegrees(), projection.m00(), projection.m11(), width, height, this.upgrades.size());
    }

    public boolean sweepEmissionComplete() {
        return this.isSphereScan() ? this.spherePattern.complete() : this.activeMode == ScanMode.SWEEP && this.pattern.sweepComplete();
    }

    public void finishSweep() {
        if (!this.sweepEmissionComplete()) {
            return;
        }
        MemoryEffects.scanCompleted();
        this.control.finish();
        ++this.completedSweeps;
        this.stopScanning();
        this.audio.complete();
    }

    public void resizeCone(double scroll) {
        ScanMode local = this.mode == ScanMode.PRECISION ? ScanMode.PRECISION : ScanMode.SPREAD;
        double degrees = Math.max(10.0, Math.min(this.upgrades.maxConeDegrees(), this.coneDegrees() * Math.pow(0.86, scroll)));
        this.coneScale = degrees / local.profile().coneDegrees();
    }

    public void changeConeDegrees(double delta) {
        ScanMode local = this.mode == ScanMode.PRECISION ? ScanMode.PRECISION : ScanMode.SPREAD;
        this.coneScale = Math.max(10.0, Math.min(this.upgrades.maxConeDegrees(), this.coneDegrees() + delta)) / local.profile().coneDegrees();
    }

    public void clearMemory() {
        if (Minecraft.getInstance().getConnection() != null) {
            HorrorNetwork.action(0);
        }
        HorrorClient.INSTANCE.clearMemoryEffects();
        MemoryTransitions.settle();
        this.stopScanning();
        this.control.cancel();
        ++this.epoch;
        WorldImprints.clearScanFrames();
        this.memory.clear();
    }

    private void stopScanning() {
        if (this.activeMode != null && !this.activeMode.isSweep() && Minecraft.getInstance().player != null) {
            MemoryEffects.scanCompleted();
        }
        if (this.activeMode != null) {
            HitAftermath.scanEnded();
        }
        if (this.activeMode != null && this.activeMode.isSweep()) {
            HorrorClient.INSTANCE.fullScanEnded();
        } else if (this.activeMode != null && !Minecraft.getInstance().options.keyAttack.isDown() && !ClientSetup.SCAN.isDown() && Minecraft.getInstance().getConnection() != null) {
            HorrorNetwork.action(2);
        }
        if (this.activeMode != null) {
            ++this.epoch;
        }
        this.activeMode = null;
        this.emissionAllowed = false;
        this.pattern.reset();
        this.spherePattern.reset();
        this.sphereReady = false;
        this.visibleSphereStripe = -1.0;
        this.lastFrame = 0L;
        this.audio.close();
    }

    public void reset() {
        WorldImprints.clearAll();
        DebuggerClient.INSTANCE.reset();
        MemoryEffects.clear(true);
        HorrorClient.INSTANCE.reset();
        this.stopScanning();
        this.control.reset();
        MemoryTransitions.settle();
        MemoryEffects.clearDimensions();
        this.memories.clear();
        this.memoryDimension = null;
        ++this.epoch;
        this.equipped = false;
        this.level = null;
        this.player = null;
        this.mode = ScanMode.SPREAD;
        this.coneScale = 1.0;
        this.completedSweeps = 0;
        this.upgrades = UpgradeLevels.NONE;
        this.memory.clear();
        this.memory = new PointMemory();
        this.renderer.close();
    }

    public static boolean isScanner(ItemStack stack) {
        return stack.setRepairCost() instanceof ScannerItem;
    }

    public boolean holdingScanner() {
        return this.player != null && (LidarClient.isScanner(this.player.getMainHandItem()) || LidarClient.isScanner(this.player.getOffhandItem()));
    }

    public boolean isActive() {
        return this.equipped && this.player != null && this.player.isAlive() && !this.player.isSpectator() && !MemoryEffects.disarmed();
    }

    public boolean isDark() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.player != null && (!LidarConfig.SERVER_SPEC.isLoaded() || (Boolean)LidarConfig.DARK_WORLD.get() != false);
    }

    public boolean isScanning() {
        return this.activeMode != null;
    }

    public boolean canEmit() {
        return this.emissionAllowed;
    }

    public PointMemory memory() {
        return this.memory;
    }

    public LidarRenderer renderer() {
        return this.renderer;
    }

    public ScannerAudio audio() {
        return this.audio;
    }

    public ScanMode mode() {
        return this.mode;
    }

    public ScanMode displayedMode() {
        return this.activeMode == null ? this.mode : this.activeMode;
    }

    public long epoch() {
        return this.epoch;
    }

    public double range() {
        return this.profile == null ? this.mode.profile().range() : this.profile.range();
    }

    public double coneDegrees() {
        ScanMode localMode = this.mode == ScanMode.PRECISION ? ScanMode.PRECISION : ScanMode.SPREAD;
        return Math.max(10.0, Math.min(this.upgrades.maxConeDegrees(), localMode.profile().coneDegrees() * this.coneScale));
    }

    public double sweepProgress() {
        return this.isSphereScan() ? this.spherePattern.progress() : this.pattern.progress();
    }

    public int completedSweeps() {
        return this.completedSweeps;
    }

    public UpgradeLevels upgrades() {
        return this.upgrades;
    }

    public double lifetimeSeconds() {
        return (Double)LidarConfig.POINT_LIFETIME.get() * this.upgrades.lifetimeMultiplier();
    }

    public int displayedMemoryBytes() {
        return this.upgrades.displayedBytes(this.memory.recordedSeconds(), (Double)LidarConfig.POINT_LIFETIME.get());
    }
}

