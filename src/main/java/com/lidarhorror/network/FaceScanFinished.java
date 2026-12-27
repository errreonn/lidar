package com.lidarhorror.network;

import net.minecraft.network.FriendlyByteBuf;

public record FaceScanFinished(int source) {
   public FaceScanFinished(int source) {
      if (source >= 1 && source <= 1000000) {
         this.source = source;
      } else {
         throw new IllegalArgumentException("Invalid face token");
      }
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeVarInt(this.source);
   }

   public static FaceScanFinished decode(FriendlyByteBuf buffer) {
      return new FaceScanFinished(buffer.readVarInt());
   }
}
