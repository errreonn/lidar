package com.lidarhorror.network;

import net.minecraft.network.FriendlyByteBuf;

public record StoryStateMessage(int day, boolean won, int bossSource, boolean introduced) {
   public StoryStateMessage(int day, boolean won, int bossSource) {
      this(day, won, bossSource, false);
   }

   public StoryStateMessage(int day, boolean won, int bossSource, boolean introduced) {
      if (day >= 1 && day <= 1000000 && bossSource >= 0 && bossSource <= 1000000) {
         this.day = day;
         this.won = won;
         this.bossSource = bossSource;
         this.introduced = introduced;
      } else {
         throw new IllegalArgumentException("Invalid story state");
      }
   }

   public void encode(FriendlyByteBuf b) {
      b.writeVarInt(this.day);
      b.writeBoolean(this.won);
      b.writeVarInt(this.bossSource);
      b.writeBoolean(this.introduced);
   }

   public static StoryStateMessage decode(FriendlyByteBuf b) {
      return new StoryStateMessage(b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readBoolean());
   }
}
