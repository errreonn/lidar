package com.lidarhorror.network;

import net.minecraft.network.FriendlyByteBuf;

public record ScanReport(int mode, int memoryPercent, int seenId, int hits) {
   public ScanReport(int mode, int memoryPercent, int seenId) {
      this(mode, memoryPercent, seenId, seenId == 0 ? 0 : 1);
   }

   public ScanReport(int mode, int memoryPercent, int seenId, int hits) {
      if (mode >= 0 && mode <= 3 && memoryPercent >= 0 && memoryPercent <= 100 && seenId >= 0 && seenId <= 1000000 && hits >= 0 && hits <= 4096) {
         this.mode = mode;
         this.memoryPercent = memoryPercent;
         this.seenId = seenId;
         this.hits = hits;
      } else {
         throw new IllegalArgumentException("Invalid scanner telemetry");
      }
   }

   public void encode(FriendlyByteBuf b) {
      b.writeByte(this.mode);
      b.writeByte(this.memoryPercent);
      b.writeVarInt(this.seenId);
      b.writeVarInt(this.hits);
   }

   public static ScanReport decode(FriendlyByteBuf b) {
      int mode = b.readUnsignedByte();
      int memory = b.readUnsignedByte();
      int seen = b.readVarInt();
      if (mode <= 3 && memory <= 100 && seen >= 0 && seen <= 1000000) {
         return new ScanReport(mode, memory, seen, b.readVarInt());
      } else {
         throw new IllegalArgumentException("Invalid scanner telemetry");
      }
   }
}
