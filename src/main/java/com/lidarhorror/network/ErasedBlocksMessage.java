package com.lidarhorror.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record ErasedBlocksMessage(int source, List<BlockPos> blocks, int duration) {
   public ErasedBlocksMessage(int source, List<BlockPos> blocks, int duration) {
      if (source >= 1 && blocks.size() <= 64 && duration >= 1 && duration <= 2400) {
         blocks = List.copyOf(blocks);
         this.source = source;
         this.blocks = blocks;
         this.duration = duration;
      } else {
         throw new IllegalArgumentException("Invalid removed block region");
      }
   }

   public void encode(FriendlyByteBuf b) {
      b.m_130130_(this.source);
      b.m_130130_(this.duration);
      b.m_130130_(this.blocks.size());
      this.blocks.forEach(b::m_130064_);
   }

   public static ErasedBlocksMessage decode(FriendlyByteBuf b) {
      int source = b.m_130242_();
      int duration = b.m_130242_();
      int count = b.m_130242_();
      if (count >= 0 && count <= 64) {
         ArrayList<BlockPos> blocks = new ArrayList<>();

         for (int i = 0; i < count; i++) {
            blocks.add(b.m_130135_());
         }

         return new ErasedBlocksMessage(source, blocks, duration);
      } else {
         throw new IllegalArgumentException("Too many blocks");
      }
   }
}
