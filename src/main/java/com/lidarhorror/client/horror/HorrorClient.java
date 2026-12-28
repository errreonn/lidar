/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.debug.DebuggerClient;
import com.lidarhorror.client.horror.ActionSounds;
import com.lidarhorror.client.horror.CombatVisuals;
import com.lidarhorror.client.horror.DataLance;
import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.MemoryEchoes;
import com.lidarhorror.client.horror.MemoryEffects;
import com.lidarhorror.client.horror.MemoryTransitions;
import com.lidarhorror.client.horror.NegativeSpace;
import com.lidarhorror.client.horror.PresenceAudio;
import com.lidarhorror.client.horror.SharedPresence;
import com.lidarhorror.client.horror.StoryClient;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.horror.FacePlacement;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.network.ScanReport;
import com.lidarhorror.network.SharedManifestationMessage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class HorrorClient {
    public static final HorrorClient INSTANCE = new HorrorClient();
    public static final int RED = -16776961;
    public static final int SURFACE_CODE = 8000000;
    private final Map<Integer, Active> active = new LinkedHashMap<Integer, Active>();
    private final LinkedHashSet<Integer> seen = new LinkedHashSet();
    private final Map<Integer, Integer> pendingHits = new HashMap<Integer, Integer>();
    private final Map<Integer, Integer> hitModes = new HashMap<Integer, Integer>();
    private final HashSet<Integer> erasedSources = new HashSet();
    private final Set<Integer> negativeSources = new HashSet<Integer>();
    private final Set<Integer> curedNegative = new HashSet<Integer>();
    private final Map<Integer, Long> chases = new HashMap<Integer, Long>();
    private final Map<Integer, Integer> sourceColors = new HashMap<Integer, Integer>();
    private final Map<Integer, Manifestation> remembered = new LinkedHashMap<Integer, Manifestation>(){

        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, Manifestation> e) {
            return this.size() > 256;
        }
    };
    private ClientLevel level;
    private long tick;
    private int glitchTicks;
    private int glitchKind;
    private int glitchAge;
    private float glitchStrength;
    private long totalHits;
    private HorrorMessage armedFace;
    private int scanningFace;
    private int armedDisarm;
    private boolean faceSoundPlayed;
    private int lastEchoCopies;
    private int lastEchoPoints;

    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != this.level) {
            this.reset();
            this.level = mc.level;
        }
        if (this.level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        HitAftermath.tick();
        MemoryEffects.tick();
        MemoryTransitions.tick();
        PresenceAudio.tick();
        DataLance.tick();
        CombatVisuals.tick();
        ++this.tick;
        SharedPresence.tick();
        this.chases.values().removeIf(until -> until < this.tick);
        if (!LidarClient.INSTANCE.isActive() && !MemoryEffects.forceDark()) {
            this.active.clear();
            this.seen.clear();
            this.pendingHits.clear();
            this.hitModes.clear();
            this.armedFace = null;
            this.scanningFace = 0;
            this.glitchTicks = 0;
            return;
        }
        this.active.entrySet().removeIf(entry -> (Integer)entry.getKey() != this.scanningFace && ((Active)entry.getValue()).until < this.tick);
        if (this.glitchTicks > 0) {
            --this.glitchTicks;
            ++this.glitchAge;
        }
        if (this.tick % 10L == 0L && mc.getConnection() != null) {
            int id;
            int mode;
            LidarClient lidar = LidarClient.INSTANCE;
            int n = mode = lidar.isScanning() ? lidar.displayedMode().reportId() : 0;
            int n2 = this.seen.contains(StoryClient.bossSource) ? StoryClient.bossSource : (id = this.seen.isEmpty() ? 0 : (Integer)this.seen.iterator().next());
            if (id != 0) {
                this.seen.remove(id);
            }
            int hits = this.pendingHits.getOrDefault(id, 0);
            mode = Math.max(mode, this.hitModes.getOrDefault(id, 0));
            this.pendingHits.remove(id);
            this.hitModes.remove(id);
            HorrorNetwork.report(new ScanReport(mode, Math.min(100, (int)((long)lidar.displayedMemoryBytes() * 100L / (long)(lidar.upgrades().memoryKiB() * 1024))), id, hits));
        }
    }

    public void receive(HorrorMessage message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (this.level != mc.level) {
            this.reset();
            this.level = mc.level;
        }
        switch (message.action()) {
            case 18: {
                HitAftermath.receive(message);
                break;
            }
            case 0: {
                if (this.curedNegative.contains(message.id())) break;
                this.erasedSources.remove(message.id());
                LidarClient.INSTANCE.memory().sourceSeverity(message.id(), this.negative(message.id()) || message.form().form() == ManifestationForm.BARRIER ? 2 : 3);
                this.sourceColors.putIfAbsent(message.id(), message.kind() == ManifestationForm.BARRIER.ordinal() ? -522133249 : -16776961);
                this.remembered.put(message.id(), message.form());
                if (this.active.size() >= 8 && !this.active.containsKey(message.id())) break;
                this.active.put(message.id(), new Active(message.form(), this.tick + (long)message.duration()));
                break;
            }
            case 1: {
                this.chases.remove(message.id());
                this.negativeSources.remove(message.id());
                this.curedNegative.remove(message.id());
                if (this.armedDisarm == message.id()) {
                    this.armedDisarm = 0;
                }
                this.active.remove(message.id());
                if (this.armedFace != null && this.armedFace.id() == message.id()) {
                    this.armedFace = null;
                }
                MemoryEffects.remove(message.id());
                PresenceAudio.stopSource(message.id());
                if (this.scanningFace == message.id()) {
                    this.scanningFace = 0;
                }
                if (message.kind() == 0) break;
                this.erasedSources.add(message.id());
                MemoryTransitions.cancelSource(message.id());
                MemoryTransitions.hideSource(message.id());
                break;
            }
            case 6: {
                this.armedFace = message;
                break;
            }
            case 16: {
                this.armedDisarm = message.id();
                break;
            }
            case 17: {
                if (message.kind() == 0) {
                    this.chases.remove(message.id());
                    break;
                }
                this.chases.put(message.id(), this.tick + (long)message.duration());
                break;
            }
            case 3: 
            case 7: {
                boolean storm = message.action() == 7;
                int firstIndex = LidarClient.INSTANCE.memory().size();
                MemoryEchoes.Result result = MemoryEchoes.emit(LidarClient.INSTANCE.memory(), message.form(), mc.player.position(), storm ? 20 : 1);
                this.lastEchoCopies = result.copies();
                this.lastEchoPoints = result.points();
                for (PointMemory.Mask group : result.groups()) {
                    MemoryTransitions.revealUnseen(message.id(), group);
                }
                if (!result.placements().isEmpty()) {
                    this.remembered.put(message.id(), result.placements().get(0));
                }
                if (!storm || result.copies() <= 0) break;
                this.glitchTicks = 30;
                this.glitchAge = 0;
                this.glitchKind = 3;
                this.glitchStrength = 0.55f;
                break;
            }
            case 2: {
                this.glitchTicks = message.duration();
                this.glitchAge = 0;
                this.glitchKind = message.kind();
                this.glitchStrength = message.strength();
                break;
            }
            case 5: {
                this.resetPersonal();
                break;
            }
            case 4: {
                PresenceAudio.play(message);
                break;
            }
            case 8: {
                MemoryEffects.begin(message);
                break;
            }
            case 9: {
                if (message.kind() == 0) {
                    MemoryEffects.power(message.duration(), true);
                    break;
                }
                if (message.kind() == 2) {
                    MemoryEffects.disarmed(message.duration());
                    break;
                }
                if (message.kind() == 3) {
                    MemoryEffects.disarmed(0);
                    break;
                }
                MemoryEffects.darkness(message.duration());
                break;
            }
            case 10: {
                if (message.kind() == 2) {
                    this.negativeSources.add(message.id());
                    LidarClient.INSTANCE.memory().sourceSeverity(message.id(), 2);
                    break;
                }
                int color = message.kind() == 0 ? -522133249 : -16776961;
                this.sourceColors.put(message.id(), color);
                if (message.kind() == 0) {
                    LidarClient.INSTANCE.memory().recolorSource(message.id(), color);
                    break;
                }
                MemoryTransitions.colorSource(message.id(), color);
                break;
            }
            case 11: {
                PresenceAudio.stopSource(message.id());
                break;
            }
            case 12: {
                PresenceAudio.move(message);
                break;
            }
            case 13: {
                ActionSounds.replay(message);
                break;
            }
            case 14: {
                CombatVisuals.wave(message);
                break;
            }
            case 15: {
                MemoryEffects.blindSector(message.id(), message.duration());
                break;
            }
        }
    }

    public List<Manifestation> visible() {
        ArrayList<Manifestation> result = new ArrayList<Manifestation>(this.active.size());
        for (Active item : this.active.values()) {
            if (this.negative(item.form.id()) && !NegativeSpace.capturing(item.form.id())) continue;
            result.add(item.form);
        }
        result.addAll(SharedPresence.visible());
        return result;
    }

    public void receiveShared(SharedManifestationMessage message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (this.level != mc.level) {
            this.reset();
            this.level = mc.level;
        }
        SharedPresence.receive(message);
    }

    public void recordHit(int source) {
        if (source > 0) {
            if (this.sourceColor(source) == -16776961) {
                LidarClient.INSTANCE.audio().entityHit();
            }
            if (SharedPresence.knows(source)) {
                ++this.totalHits;
                return;
            }
            if (source == this.armedDisarm) {
                this.armedDisarm = 0;
                if (Minecraft.getInstance().getConnection() != null) {
                    HorrorNetwork.disarmHit(source);
                }
            }
            if (source == this.scanningFace && !this.faceSoundPlayed && this.sourceColor(source) == -16776961) {
                this.faceSoundPlayed = true;
                Manifestation form = this.remembered.get(source);
                PresenceAudio.faceDetected(source, form == null ? Minecraft.getInstance().player.getEyePosition() : new Vec3(form.x(), form.y() + 1.6, form.z()));
            }
            this.seen.add(source);
            ++this.totalHits;
            this.pendingHits.merge(source, 1, (a, b) -> Math.min(4096, a + b));
            this.hitModes.merge(source, LidarClient.INSTANCE.displayedMode().reportId(), Math::max);
        }
    }

    public boolean allowCaptured(int source) {
        return !this.erasedSources.contains(source);
    }

    public void discardCapturedSource(int source) {
        this.erasedSources.add(source);
        MemoryTransitions.cancelSource(source);
        LidarClient.INSTANCE.memory().hideSource(source);
    }

    public boolean negative(int source) {
        return this.negativeSources.contains(source);
    }

    public Set<Integer> negativeSources() {
        return Set.copyOf(this.negativeSources);
    }

    public boolean chasing() {
        return !this.chases.isEmpty();
    }

    public void cureNegative(int source) {
        if (this.negative(source)) {
            this.curedNegative.add(source);
            this.active.remove(source);
        }
    }

    public int sourceColor(int source) {
        return SharedPresence.knows(source) ? SharedPresence.color(source) : this.sourceColors.getOrDefault(source, -16776961);
    }

    public boolean hasManifestations() {
        return !this.active.isEmpty() || SharedPresence.hasManifestations();
    }

    public Manifestation remembered(int id) {
        return this.remembered.get(id);
    }

    public int activeCount() {
        return this.active.size();
    }

    public boolean faceArmed() {
        return this.armedFace != null;
    }

    public int lastEchoCopies() {
        return this.lastEchoCopies;
    }

    public int lastEchoPoints() {
        return this.lastEchoPoints;
    }

    public void fullScanStarted() {
        Minecraft mc = Minecraft.getInstance();
        MemoryEffects.scanStarted();
        NegativeSpace.scanStarted();
        if (mc.getConnection() != null) {
            HorrorNetwork.action(1);
        }
        if (this.armedFace == null || mc.player == null || mc.level == null) {
            return;
        }
        int duration = 2400;
        Manifestation form = FacePlacement.create((Level)mc.level, mc.player.getEyePosition(), mc.player.getLookAngle(), mc.player.getY(), this.armedFace.id(), this.armedFace.seed(), duration);
        if (form == null) {
            return;
        }
        this.armedFace = null;
        this.erasedSources.remove(form.id());
        this.sourceColors.put(form.id(), -16776961);
        this.active.put(form.id(), new Active(form, this.tick + (long)duration));
        this.remembered.put(form.id(), form);
        this.scanningFace = form.id();
        this.faceSoundPlayed = false;
        HorrorNetwork.faceStarted(form.id());
    }

    public void fullScanEnded() {
        NegativeSpace.scanEnded();
        if (this.scanningFace == 0) {
            return;
        }
        int source = this.scanningFace;
        this.scanningFace = 0;
        this.active.remove(source);
        if (Minecraft.getInstance().getConnection() != null) {
            HorrorNetwork.faceFinished(source);
        }
    }

    public long totalHits() {
        return this.totalHits;
    }

    public float interference() {
        DebuggerClient debugger = DebuggerClient.INSTANCE;
        if (debugger.suppressInterference()) {
            return 0.0f;
        }
        return Math.max(Math.max(debugger.interference(), HitAftermath.interference()), this.glitchTicks > 0 ? this.glitchStrength * Math.min(1.0f, (float)this.glitchTicks / 8.0f) * Math.min(1.0f, (float)this.glitchAge / 8.0f) : 0.0f);
    }

    public int glitchKind() {
        DebuggerClient debugger = DebuggerClient.INSTANCE;
        if (debugger.suppressInterference()) {
            return 0;
        }
        if (HitAftermath.interference() > 0.0f) {
            return 3;
        }
        return debugger.interference() > 0.0f ? Math.min(3, debugger.severity()) : (this.glitchTicks > 0 ? this.glitchKind : 0);
    }

    public void clearMemoryEffects() {
        HitAftermath.clear(false);
        this.glitchTicks = 0;
        this.seen.clear();
        this.pendingHits.clear();
        this.hitModes.clear();
        MemoryEffects.clear(true);
    }

    private void resetPersonal() {
        HitAftermath.reset();
        CombatVisuals.clear();
        DataLance.clear();
        MemoryEffects.clear(false);
        NegativeSpace.clear();
        this.active.clear();
        this.seen.clear();
        this.pendingHits.clear();
        this.hitModes.clear();
        this.erasedSources.clear();
        this.sourceColors.clear();
        this.remembered.clear();
        this.negativeSources.clear();
        this.curedNegative.clear();
        this.chases.clear();
        this.armedDisarm = 0;
        this.armedFace = null;
        this.scanningFace = 0;
        this.faceSoundPlayed = false;
        this.lastEchoPoints = 0;
        this.lastEchoCopies = 0;
        this.glitchTicks = 0;
        this.totalHits = 0L;
        PresenceAudio.stop();
    }

    public void reset() {
        this.resetPersonal();
        SharedPresence.clear();
        this.level = null;
        this.tick = 0L;
    }

    private record Active(Manifestation form, long until) {
    }
}

