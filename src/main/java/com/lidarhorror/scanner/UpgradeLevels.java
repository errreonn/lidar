package com.lidarhorror.scanner;

public record UpgradeLevels(int memory, int perception, int speed, int size, boolean fullScan, boolean debugger, boolean sphereScan) {
   public static final UpgradeLevels NONE = new UpgradeLevels(0, 0, 0, 0);

   public UpgradeLevels(int memory, int perception, int speed, int size) {
      this(memory, perception, speed, size, false, false, false);
   }

   public UpgradeLevels(int memory, int perception, int speed, int size, boolean fullScan, boolean debugger, boolean sphereScan) {
      if (memory >= 0 && memory <= 3 && perception >= 0 && perception <= 3 && speed >= 0 && speed <= 3 && size >= 0 && size <= 3) {
         this.memory = memory;
         this.perception = perception;
         this.speed = speed;
         this.size = size;
         this.fullScan = fullScan;
         this.debugger = debugger;
         this.sphereScan = sphereScan;
      } else {
         throw new IllegalArgumentException("Upgrade tier outside 0..3");
      }
   }

   public int memoryKiB() {
      return 16 * (this.memory + 1);
   }

   public double lifetimeMultiplier() {
      return this.memory + 1;
   }

   public double speedMultiplier() {
      return this.speed + 1;
   }

   public double maxConeDegrees() {
      return 50 + 20 * this.size;
   }

   public boolean entityCategories() {
      return this.perception == 1;
   }

   public String perceptionTranslationKey() {
      return "perception.lidar." + this.perception;
   }

   public int displayedBytes(double shutterSeconds, double baseLifetime) {
      double progress = Math.max(0.0, Math.min(1.0, shutterSeconds / (baseLifetime * this.lifetimeMultiplier())));
      return (int)(this.memoryKiB() * 1024 * progress);
   }
}
