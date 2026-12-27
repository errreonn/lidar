package com.lidarhorror.network;

import net.minecraft.network.FriendlyByteBuf;

public record FaceScanStarted(int source) {
   public FaceScanStarted(int source) {
      if (source >= 1 && source <= 1000000) {
         this.source = source;
      } else {
         throw new IllegalArgumentException("Invalid face token");
      }
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeVarInt(this.source);
   }

   public static FaceScanStarted decode(FriendlyByteBuf buffer) {
      return new FaceScanStarted(buffer.readVarInt());
   }
}
