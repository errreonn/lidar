package com.lidarhorror.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

public class LidarConfig {
   public static final ForgeConfigSpec SERVER_SPEC;
   public static final ForgeConfigSpec CLIENT_SPEC;
   public static final DoubleValue POINT_LIFETIME;
   public static final BooleanValue STARTER_SCANNER;
   public static final BooleanValue DARK_WORLD;
   public static final LidarConfig.ModeValues PRECISION;
   public static final LidarConfig.ModeValues SPREAD;
   public static final LidarConfig.ModeValues SWEEP;
   public static final IntValue SAMPLES_PER_FRAME;
   public static final DoubleValue POINT_SIZE;
   public static final DoubleValue POINT_HALO;
   public static final DoubleValue VISIBLE_DISTANCE;
   public static final DoubleValue SCAN_VOLUME;
   public static final BooleanValue VHS_ENABLED;
   public static final DoubleValue VHS_STRENGTH;
   public static final DoubleValue VHS_SOFTNESS;

   static {
      Builder server = new Builder();
      server.push("scanner");
      STARTER_SCANNER = server.comment("Give one scanner on the first login in this world.").define("starterScanner", true);
      DARK_WORLD = server.comment("Keep the world dark at all times, even without a scanner.").define("darkWorld", true);
      server.push("tuning");
      POINT_LIFETIME = server.comment("How long points last while scanning, in seconds.").defineInRange("pointLifetimeSeconds", 30.0, 1.0, 120.0);
      PRECISION = new LidarConfig.ModeValues(server, "precision", 25.0, 1250, 10.0, 1.0);
      SPREAD = new LidarConfig.ModeValues(server, "spread", 25.0, 1250, 50.0, 1.0);
      SWEEP = new LidarConfig.ModeValues(server, "sweep", 25.0, 37500, 95.0, 1.0);
      server.pop();
      server.pop();
      SERVER_SPEC = server.build();
      Builder client = new Builder();
      client.push("presentation");
      SAMPLES_PER_FRAME = client.comment("Samples taken per frame.").defineInRange("samplesPerFrame", 2048, 64, 4096);
      POINT_SIZE = client.comment("Point size in centimeters.").defineInRange("spriteSizeCentimeters", 2.0, 0.25, 10.0);
      POINT_HALO = client.comment("Extra glow around points (0 = none).").defineInRange("extraHalo", 0.0, 0.0, 0.4);
      VISIBLE_DISTANCE = client.comment("Max distance at which points are drawn.").defineInRange("pointViewDistance", 25.0, 2.0, 256.0);
      SCAN_VOLUME = client.defineInRange("scanVolume", 0.16, 0.0, 1.0);
      client.push("vhs");
      VHS_ENABLED = client.comment("VHS screen effect. F8 cycles off / soft / tape.").define("enabled", false);
      VHS_STRENGTH = client.comment("Strength of grain, scanlines and color bleed.").defineInRange("strength", 0.4, 0.0, 1.0);
      VHS_SOFTNESS = client.comment("Blur on the point image. 0 is sharp, 1 is softest.").defineInRange("softness", 0.65, 0.0, 1.0);
      client.pop();
      client.pop();
      CLIENT_SPEC = client.build();
   }

   public static final class ModeValues {
      public final DoubleValue range;
      public final IntValue samplesPerSecond;
      public final DoubleValue coneDegrees;
      public final DoubleValue sweepSeconds;

      private ModeValues(Builder builder, String name, double distance, int rate, double angle, double sweepDuration) {
         builder.push(name);
         this.range = builder.defineInRange("range", distance, 2.0, 128.0);
         this.samplesPerSecond = builder.comment("Samples per second while the scan button is held.").defineInRange("samplesPerSecond", rate, 100, 60000);
         this.coneDegrees = builder.comment("Full cone opening angle.").defineInRange("coneDegrees", angle, 1.0, 150.0);
         this.sweepSeconds = builder.comment("How long one full top-to-bottom sweep takes.").defineInRange("sweepSeconds", sweepDuration, 0.25, 10.0);
         builder.pop();
      }
   }
}
