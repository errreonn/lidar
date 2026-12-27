package com.lidarhorror.network;

import net.minecraft.network.FriendlyByteBuf;

public record DisarmScanHit(int source) {
   public DisarmScanHit(int source) {
      if (source >= 1 && source <= 1000000) {
         this.source = source;
      } else {
         throw new IllegalArgumentException("Invalid disarm source");
      }
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeVarInt(this.source);
   }

   public static DisarmScanHit decode(FriendlyByteBuf buffer) {
      return new DisarmScanHit(buffer.readVarInt());
   }
}
