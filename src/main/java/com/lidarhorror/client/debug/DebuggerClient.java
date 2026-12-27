package com.lidarhorror.client.debug;

import com.lidarhorror.Edition;
import com.lidarhorror.client.ClientSetup;
import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.horror.MemoryEffects;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.config.LidarConfig;
import com.lidarhorror.scanner.DebuggerTiming;
import com.lidarhorror.scanner.ScanFeature;
import com.lidarhorror.scanner.UpgradeLevels;
import com.lidarhorror.sound.ModSounds;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import org.joml.Matrix4f;

public class DebuggerClient {
   public static final DebuggerClient INSTANCE = new DebuggerClient();
   private DebuggerClient.Phase phase = DebuggerClient.Phase.IDLE;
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
   private DebuggerClient.ProtocolSound sound;
   private double duration;

   public DebuggerClient.Phase phase() {
      return this.phase;
   }

   public boolean exclusive() {
      return this.phase == DebuggerClient.Phase.SCAN || this.phase == DebuggerClient.Phase.PROMPT || this.phase == DebuggerClient.Phase.REPAIR;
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
      return this.phase != DebuggerClient.Phase.IDLE;
   }

   public double progress() {
      return this.phase != DebuggerClient.Phase.SCAN && this.phase != DebuggerClient.Phase.REPAIR
         ? 0.0
         : Math.min(1.0, (System.nanoTime() - this.startedAt) / 1.0E9 / this.duration);
   }

   public void request() {
      this.pending = true;
   }

   public void tick() {
      Minecraft mc = Minecraft.m_91087_();
      LidarClient lidar = LidarClient.INSTANCE;

      while (ClientSetup.DEBUG_SCAN.m_90859_()) {
      }

      boolean down = ClientSetup.DEBUG_SCAN.m_90857_();
      boolean edge = down && !this.previousDown;
      this.previousDown = down;
      if ((edge || this.pending) && !this.exclusive() && lidar.isActive() && mc.f_91080_ == null && mc.m_91302_() && !mc.m_91104_()) {
         if (lidar.upgrades().debugger()) {
            this.start();
         } else {
            lidar.missingCard(ScanFeature.DEBUGGER);
         }
      }

      this.pending = false;
      if (this.phase != DebuggerClient.Phase.IDLE) {
         if (mc.f_91073_ == this.level
            && mc.f_91074_ != null
            && lidar.isActive()
            && lidar.memory() == this.memory
            && this.memory.generation() == this.generation
            && lidar.upgrades().equals(this.upgrades)) {
            if (!this.exclusive()
               || !mc.m_91104_()
                  && mc.m_91302_()
                  && !MemoryEffects.powerCut()
                  && !HitAftermath.powerCut()
                  && mc.m_91265_() == null
                  && (mc.f_91080_ == null || this.phase == DebuggerClient.Phase.PROMPT && mc.f_91080_ instanceof DebuggerConfirmationScreen)) {
               if (this.phase == DebuggerClient.Phase.REPAIR) {
                  this.lockPlayer();
               }

               if (this.phase == DebuggerClient.Phase.SCAN && this.moved()) {
                  this.cancel(true);
               }

               if (this.phase == DebuggerClient.Phase.ALERT && System.nanoTime() >= this.alertUntil) {
                  this.phase = DebuggerClient.Phase.IDLE;
                  this.notice = "";
                  this.closeSound();
               }
            } else {
               this.cancel(true);
            }
         } else {
            this.cancel(false);
         }
      }
   }

   private void start() {
      Minecraft mc = Minecraft.m_91087_();
      LidarClient lidar = LidarClient.INSTANCE;
      lidar.cancelForDebugger();
      this.closeSound();
      this.level = mc.f_91073_;
      this.memory = lidar.memory();
      this.generation = this.memory.generation();
      this.upgrades = lidar.upgrades();
      this.yaw = mc.f_91074_.m_146908_();
      this.pitch = mc.f_91074_.m_146909_();
      this.cameraYaw = this.lastCameraYaw;
      this.cameraPitch = this.lastCameraPitch;
      this.scanPosition = mc.f_91074_.m_20182_();
      this.scanEyeHeight = mc.f_91074_.m_20192_();
      this.excluded = Edition.ENTITY && (this.level.m_46472_() == Level.f_46430_ || this.level.m_46472_().m_135782_().m_135827_().equals("lidar"));
      this.phase = DebuggerClient.Phase.SCAN;
      this.severity = 0;
      this.repaired = 0;
      this.analysis = null;
      this.notice = "scanning";
      this.duration = 1.8166666666666667;
      this.startedAt = System.nanoTime();
      this.play((SoundEvent)ModSounds.DEBUG_SCAN.get());
   }

   private boolean moved() {
      Minecraft mc = Minecraft.m_91087_();
      LocalPlayer p = mc.f_91074_;
      if (p == null) {
         return true;
      } else {
         Options keys = mc.f_91066_;
         return keys.f_92085_.m_90857_()
            || keys.f_92087_.m_90857_()
            || keys.f_92086_.m_90857_()
            || keys.f_92088_.m_90857_()
            || keys.f_92089_.m_90857_()
            || keys.f_92090_.m_90857_()
            || p.m_20182_().m_82557_(this.scanPosition) > 1.0E-10
            || Math.abs(p.m_20192_() - this.scanEyeHeight) > 1.0E-5
            || Math.abs(p.m_146908_() - this.yaw) > 1.0E-4
            || Math.abs(p.m_146909_() - this.pitch) > 1.0E-4;
      }
   }

   private void lockPlayer() {
      LocalPlayer p = Minecraft.m_91087_().f_91074_;
      if (p != null) {
         p.m_146922_(this.yaw);
         p.f_19859_ = this.yaw;
         p.m_146926_(this.pitch);
         p.f_19860_ = this.pitch;
      }
   }

   public void camera(ComputeCameraAngles event) {
      if (this.phase == DebuggerClient.Phase.REPAIR) {
         this.lockPlayer();
         event.setYaw(this.cameraYaw);
         event.setPitch(this.cameraPitch);
      } else {
         this.lastCameraYaw = event.getYaw();
         this.lastCameraPitch = event.getPitch();
         if (this.phase == DebuggerClient.Phase.SCAN && this.moved()) {
            this.cancel(true);
         }
      }
   }

   public void frame(RenderLevelStageEvent event, Matrix4f view) {
      if (this.phase == DebuggerClient.Phase.SCAN) {
         if (this.moved()) {
            this.cancel(true);
            return;
         }

         if (!this.excluded) {
            if (this.analysis == null) {
               this.analysis = new DebugAnalysis(
                  this.memory, new DebugView(event.getCamera().m_90583_(), view, event.getProjectionMatrix(), LidarClient.INSTANCE.range())
               );
            }

            this.analysis.step(250000);
         }

         if (this.progress() >= 1.0) {
            this.finishScan();
         }
      } else if (this.phase == DebuggerClient.Phase.REPAIR && this.progress() >= 1.0) {
         this.closeSound();
         int live = this.analysis == null ? 0 : this.analysis.liveDanger();
         if (live >= 4) {
            this.alert(live);
            return;
         }

         this.repaired = this.analysis == null ? 0 : this.analysis.repair(this.severity);
         this.phase = DebuggerClient.Phase.ALERT;
         this.notice = "repaired";
         this.severity = 0;
         this.alertUntil = System.nanoTime() + 2000000000L;
      }
   }

   private void finishScan() {
      this.closeSound();
      this.scans++;
      if (this.excluded) {
         this.phase = DebuggerClient.Phase.IDLE;
         this.notice = "";
      } else if (this.analysis != null && this.analysis.current()) {
         this.analysis.finish();
         this.severity = this.analysis.severity();
         LogUtils.getLogger()
            .info(
               "LIDAR_DEBUGGER result level={} inspected={} staleWorld={} sources={} eye={}",
               new Object[]{this.severity, this.analysis.checked(), this.analysis.stalePoints(), this.analysis.foundSources(), this.analysis.view.eye}
            );
         if (this.severity >= 4) {
            this.alert(this.severity);
         } else if (this.severity == 0) {
            this.play((SoundEvent)ModSounds.DEBUG_UNFOUND.get());
            this.phase = DebuggerClient.Phase.ALERT;
            this.notice = "clear";
            this.alertUntil = System.nanoTime() + 2000000000L;
         } else {
            this.phase = DebuggerClient.Phase.PROMPT;
            this.notice = "level_" + this.severity;
            this.play((SoundEvent)ModSounds.DEBUG_CONFIRM.get());
            Minecraft.m_91087_().m_91152_(new DebuggerConfirmationScreen(this.severity));
         }
      } else {
         this.cancel(false);
      }
   }

   public void accept() {
      if (this.phase == DebuggerClient.Phase.PROMPT && this.analysis != null) {
         int live = this.analysis.liveDanger();
         if (live >= 4) {
            this.alert(live);
            Minecraft.m_91087_().m_91152_(null);
         } else {
            this.phase = DebuggerClient.Phase.REPAIR;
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
            Minecraft.m_91087_().m_91152_(null);
            this.lockPlayer();
         }
      }
   }

   public void reject() {
      if (this.phase == DebuggerClient.Phase.PROMPT) {
         this.cancel(false);
      }
   }

   private void alert(int level) {
      this.phase = DebuggerClient.Phase.ALERT;
      this.severity = level;
      this.notice = level == 5 ? "run" : "error";
      this.alertUntil = System.nanoTime() + (level == 5 ? 5000000000L : 3000000000L);
      this.play(level == 5 ? (SoundEvent)ModSounds.DEBUG_RUN.get() : (SoundEvent)ModSounds.DEBUG_ERROR.get());
   }

   public void cancel(boolean feedback) {
      this.closeSound();
      this.phase = feedback ? DebuggerClient.Phase.ALERT : DebuggerClient.Phase.IDLE;
      this.severity = 0;
      this.notice = feedback ? "cancelled" : "";
      this.analysis = null;
      this.pending = false;
      if (feedback) {
         this.alertUntil = System.nanoTime() + 1500000000L;
      }

      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91080_ instanceof DebuggerConfirmationScreen) {
         mc.m_91152_(null);
      }
   }

   public void reset() {
      this.cancel(false);
      this.previousDown = false;
      this.level = null;
      this.memory = null;
      this.scans = this.repaired = 0;
   }

   public float interference() {
      if (this.phase == DebuggerClient.Phase.REPAIR) {
         return this.severity == 1 ? 0.15F : (this.severity == 2 ? 0.4F : 0.7F);
      } else {
         return this.phase == DebuggerClient.Phase.ALERT && this.severity == 4 ? 0.95F : 0.0F;
      }
   }

   public boolean suppressInterference() {
      return this.phase == DebuggerClient.Phase.ALERT && this.severity == 5;
   }

   public Component status() {
      return Component.m_237115_("debugger.lidar." + (this.notice.isEmpty() ? "ready" : this.notice));
   }

   public Component hudStatus() {
      return (Component)(this.phase == DebuggerClient.Phase.ALERT && this.severity >= 4
         ? Component.m_237115_("debugger.lidar.level_" + this.severity)
         : this.status());
   }

   public void render(GuiGraphics graphics, int width, int height) {
      if (this.visible()) {
         Minecraft mc = Minecraft.m_91087_();
         float noise = this.interference();
         long frame = System.nanoTime() / 45000000L;
         if (noise > 0.0F) {
            int bands = Math.max(1, (int)(noise * 15.0F));

            for (int i = 0; i < bands; i++) {
               int y = Math.floorMod(frame * 37L + i * 137, height);
               int alpha = (int)(noise * 45.0F);
               int x = Math.floorMod(frame * 19L + i * 73, Math.max(1, width / 3));
               graphics.m_280509_(
                  x, y, Math.min(width, x + width / 3 + (int)(frame % 91L)), Math.min(height, y + 1 + (int)(noise * 5.0F)), alpha << 24 | 10464680
               );
            }
         }

         if (this.phase == DebuggerClient.Phase.SCAN || this.phase == DebuggerClient.Phase.REPAIR) {
            int x = width / 4;
            int barWidth = width / 2;
            graphics.m_280509_(x, height - 54, x + barWidth, height - 51, -1441587175);
            graphics.m_280509_(x, height - 54, x + (int)(barWidth * this.progress()), height - 51, -9188684);
            graphics.m_280653_(mc.f_91062_, this.status(), width / 2, height - 68, -4400431);
         } else if (this.phase == DebuggerClient.Phase.ALERT && this.severity == 5) {
            float remaining = Math.max(0.0F, Math.min(1.0F, (float)(this.alertUntil - System.nanoTime()) / 5.0E9F));
            float alpha = remaining * remaining * (3.0F - 2.0F * remaining);
            int a = (int)(255.0F * alpha);
            if (a >= 4) {
               float scale = Math.min(7.0F, width * 0.8F / Math.max(1, mc.f_91062_.m_92852_(this.status())));
               graphics.m_280168_().m_85836_();
               graphics.m_280168_().m_252880_(width / 2.0F, height / 2.0F, 400.0F);
               graphics.m_280168_().m_85841_(scale, scale, 1.0F);
               graphics.m_280653_(mc.f_91062_, this.status(), 0, -9 / 2, a << 24 | 16724787);
               graphics.m_280168_().m_85849_();
            }
         } else if (this.phase == DebuggerClient.Phase.ALERT && this.severity >= 4) {
            int y = height / 3;

            for (FormattedCharSequence line : mc.f_91062_.m_92923_(this.status(), Math.max(120, width - 40))) {
               graphics.m_280364_(mc.f_91062_, line, width / 2, y, -52429);
               y += 12;
            }
         }
      }
   }

   private void play(SoundEvent event) {
      this.closeSound();
      float volume = ((Double)LidarConfig.SCAN_VOLUME.get()).floatValue() * 0.8F;
      boolean normal = event == ModSounds.DEBUG_SCAN.get()
         || event == ModSounds.DEBUG_REPAIR_1.get()
         || event == ModSounds.DEBUG_REPAIR_2.get()
         || event == ModSounds.DEBUG_REPAIR_3.get();
      if (!normal) {
         volume *= 4.0F;
      }

      this.sound = new DebuggerClient.ProtocolSound(event, volume);
      Minecraft.m_91087_().m_91106_().m_120367_(this.sound);
   }

   private void closeSound() {
      if (this.sound != null) {
         this.sound.finish();
         Minecraft.m_91087_().m_91106_().m_120399_(this.sound);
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

   private static final class ProtocolSound extends AbstractTickableSoundInstance {
      ProtocolSound(SoundEvent event, float gain) {
         super(event, SoundSource.PLAYERS, RandomSource.m_216327_());
         this.f_119573_ = gain;
         this.f_119574_ = 1.0F;
         this.f_119582_ = true;
         this.f_119578_ = false;
         this.f_119580_ = Attenuation.NONE;
      }

      public void m_7788_() {
      }

      void finish() {
         this.m_119609_();
      }
   }
}
