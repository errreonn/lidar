package com.lidarhorror.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

public record BossBeamMessage(int source, Vec3 from, Vec3 to, boolean firing) {
   public BossBeamMessage(int source, Vec3 from, Vec3 to, boolean firing) {
      if (source > 0 && source < 1000000 && finite(from) && finite(to) && !(from.distanceToSqr(to) > 6400.0)) {
         this.source = source;
         this.from = from;
         this.to = to;
         this.firing = firing;
      } else {
         throw new IllegalArgumentException("Invalid data lance");
      }
   }

   private static boolean finite(Vec3 p) {
      return Double.isFinite(p.x)
         && Double.isFinite(p.y)
         && Double.isFinite(p.z)
         && Math.abs(p.x) < 3.0E7
         && Math.abs(p.z) < 3.0E7
         && Math.abs(p.y) < 4096.0;
   }

   public void encode(FriendlyByteBuf b) {
      b.writeVarInt(this.source);
      b.writeDouble(this.from.x);
      b.writeDouble(this.from.y);
      b.writeDouble(this.from.z);
      b.writeDouble(this.to.x);
      b.writeDouble(this.to.y);
      b.writeDouble(this.to.z);
      b.writeBoolean(this.firing);
   }

   public static BossBeamMessage decode(FriendlyByteBuf b) {
      return new BossBeamMessage(
         b.readVarInt(), new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), b.readBoolean()
      );
   }
}
