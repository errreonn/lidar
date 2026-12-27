package com.lidarhorror.horror;

import java.util.Arrays;
import java.util.Random;
import java.util.function.Predicate;

public class TensionState {
   private final Random random;
   private final long[] lastEvent = new long[EncounterType.values().length];
   private final int[] recent = new int[]{-1, -1, -1};
   private long seconds;
   private long joinedAt = -1L;
   private long nextDecision;
   private long intenseUntil;
   private int joinAt;
   private int events;
   private double tension;
   private double activity;

   public TensionState(long seed, TensionState.Tuning tuning) {
      this.random = new Random(seed);
      Arrays.fill(this.lastEvent, -100000L);
      this.joinAt = this.between(tuning.joinMinimum, tuning.joinMaximum);
   }

   public boolean tick(TensionState.Tuning tuning, double scanDisturbance, boolean underground) {
      this.seconds++;
      double bounded = Double.isFinite(scanDisturbance) ? Math.max(0.0, Math.min(3.0, scanDisturbance)) : 0.0;
      this.activity = this.activity * 0.965 + bounded * 0.035;
      if (this.joinedAt < 0L) {
         if (this.seconds < this.joinAt) {
            return false;
         } else {
            this.joinedAt = this.seconds;
            this.nextDecision = this.seconds + this.between(90, 180);
            this.intenseUntil = this.seconds + 900L;
            this.tension = 8.0;
            return true;
         }
      } else {
         this.tension = clamp(
            this.tension + 0.025 + (underground ? 0.01 : 0.0) + this.activity * 0.14 * tuning.activityGain - (this.activity < 0.04 ? 0.018 : 0.0)
         );
         return false;
      }
   }

   public EncounterType choose(TensionState.Tuning tuning, TensionState.Context context) {
      return this.choose(tuning, context, type -> true);
   }

   public EncounterType choose(TensionState.Tuning tuning, TensionState.Context context, Predicate<EncounterType> allowed) {
      if (this.joinedAt >= 0L && this.seconds >= this.nextDecision) {
         this.nextDecision = this.seconds + this.between(tuning.quietMinimum, tuning.quietMaximum);
         if (this.random.nextDouble() < 0.23) {
            return null;
         } else {
            double total = 0.0;
            double[] weights = new double[EncounterType.values().length];

            for (EncounterType type : EncounterType.values()) {
               if (type.enabled()
                  && allowed.test(type)
                  && (!type.changesWorld() || context.canAlterWorld)
                  && (!type.chases() || context.canChase)
                  && !(this.tension < type.minimumTension)
                  && this.seconds - this.lastEvent[type.ordinal()] >= type.cooldownSeconds
                  && (!type.intense() || this.seconds >= this.intenseUntil && this.events >= 4)
                  && (type != EncounterType.TUNNEL_PROBE || context.cramped)
                  && (type != EncounterType.CEILING_CRAWL || context.underground)
                  && (type != EncounterType.MEMORY_ECHO && type != EncounterType.MEMORY_STORM && type != EncounterType.VANISHING_TRACE || context.hasMemory)
                  && (type != EncounterType.DOOR_SEAL || context.canAlterWorld)
                  && (type != EncounterType.PURSUIT || context.canChase)
                  && type.ordinal() != this.recent[0]
                  && type.ordinal() != this.recent[1]
                  && type.ordinal() != this.recent[2]) {
                  double weight = type.weight;
                  if (this.recent[0] >= 0 && EncounterType.byId(this.recent[0]).family == type.family) {
                     weight *= 0.35;
                  }

                  if (type == EncounterType.TUNNEL_PROBE) {
                     weight *= 1.5;
                  }

                  weights[type.ordinal()] = weight;
                  total += weight;
               }
            }

            if (total == 0.0) {
               return null;
            } else {
               double selection = this.random.nextDouble() * total;

               for (EncounterType typex : EncounterType.values()) {
                  selection -= weights[typex.ordinal()];
                  if (selection < 0.0) {
                     return typex;
                  }
               }

               return null;
            }
         }
      } else {
         return null;
      }
   }

   public void occurred(EncounterType type, TensionState.Tuning tuning) {
      this.lastEvent[type.ordinal()] = this.seconds;
      this.events++;
      this.recent[2] = this.recent[1];
      this.recent[1] = this.recent[0];
      this.recent[0] = type.ordinal();
      if (type.intense()) {
         this.tension = Math.max(12.0, this.tension - 35.0);
         this.intenseUntil = this.seconds + this.between(900, 1500);
      } else {
         this.tension = Math.max(8.0, this.tension - (type.soundOnly() ? 2 : 7));
      }

      this.nextDecision = Math.max(this.nextDecision, this.seconds + this.between(tuning.quietMinimum, tuning.quietMaximum));
   }

   public void failedPlacement() {
      this.nextDecision = Math.max(this.nextDecision, this.seconds + 35L);
   }

   public void activated(EncounterType type) {
      this.lastEvent[type.ordinal()] = this.seconds;
      if (type.intense()) {
         this.intenseUntil = Math.max(this.intenseUntil, this.seconds + this.between(900, 1500));
      }
   }

   public void grace(int duration) {
      this.nextDecision = Math.max(this.nextDecision, this.seconds + duration);
      this.intenseUntil = Math.max(this.intenseUntil, this.seconds + duration);
   }

   public boolean joined() {
      return this.joinedAt >= 0L;
   }

   public double tension() {
      return this.tension;
   }

   public long seconds() {
      return this.seconds;
   }

   public long joinedAt() {
      return this.joinedAt;
   }

   public long nextDecision() {
      return this.nextDecision;
   }

   public int events() {
      return this.events;
   }

   public int joinAt() {
      return this.joinAt;
   }

   public long intenseUntil() {
      return this.intenseUntil;
   }

   public long[] lastEvents() {
      return (long[])this.lastEvent.clone();
   }

   public int[] recent() {
      return (int[])this.recent.clone();
   }

   public void restore(long seconds, long joinedAt, long nextDecision, long intenseUntil, int joinAt, int events, double tension, long[] last, int[] history) {
      this.seconds = Math.max(0L, seconds);
      this.joinedAt = joinedAt < 0L ? -1L : Math.min(this.seconds, joinedAt);
      this.nextDecision = Math.max(this.seconds + 30L, Math.min(this.seconds + 3600L, nextDecision));
      this.intenseUntil = Math.max(this.seconds + 60L, Math.min(this.seconds + 3600L, intenseUntil));
      this.joinAt = Math.max(0, Math.min(7200, joinAt));
      this.events = Math.max(0, events);
      this.tension = clamp(tension);

      for (int i = 0; i < Math.min(last.length, this.lastEvent.length); i++) {
         this.lastEvent[i] = Math.min(this.seconds, Math.max(-100000L, last[i]));
      }

      for (int i = 0; i < Math.min(history.length, 3); i++) {
         this.recent[i] = history[i] >= 0 && history[i] < this.lastEvent.length ? history[i] : -1;
      }
   }

   public void introduceNow() {
      this.joinAt = (int)Math.min(2147483647L, this.seconds);
   }

   public void setTensionForCommand(double value) {
      this.tension = clamp(value);
   }

   private int between(int min, int max) {
      return min + this.random.nextInt(max - min + 1);
   }

   private static double clamp(double value) {
      return Double.isFinite(value) ? Math.max(0.0, Math.min(100.0, value)) : 0.0;
   }

   public record Context(boolean underground, boolean cramped, boolean hasMemory, boolean canAlterWorld, boolean canChase) {
   }

   public record Tuning(int joinMinimum, int joinMaximum, int quietMinimum, int quietMaximum, double activityGain) {
      public static final TensionState.Tuning DEFAULT = new TensionState.Tuning(300, 600, 100, 240, 1.0);

      public Tuning(int joinMinimum, int joinMaximum, int quietMinimum, int quietMaximum, double activityGain) {
         if (joinMinimum >= 0
            && joinMaximum >= joinMinimum
            && quietMinimum >= 15
            && quietMaximum >= quietMinimum
            && Double.isFinite(activityGain)
            && !(activityGain < 0.0)
            && !(activityGain > 10.0)) {
            this.joinMinimum = joinMinimum;
            this.joinMaximum = joinMaximum;
            this.quietMinimum = quietMinimum;
            this.quietMaximum = quietMaximum;
            this.activityGain = activityGain;
         } else {
            throw new IllegalArgumentException("Invalid director tuning");
         }
      }
   }
}
