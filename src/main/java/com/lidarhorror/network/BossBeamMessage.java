package com.lidarhorror.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

public record BossBeamMessage(int source, Vec3 from, Vec3 to, boolean firing) {
   public BossBeamMessage(int source, Vec3 from, Vec3 to, boolean firing) {
      if (source > 0 && source < 1000000 && finite(from) && finite(to) && !(from.m_82557_(to) > 6400.0)) {
         this.source = source;
         this.from = from;
         this.to = to;
         this.firing = firing;
      } else {
         throw new IllegalArgumentException("Invalid data lance");
      }
   }

   private static boolean finite(Vec3 p) {
      return Double.isFinite(p.f_82479_)
         && Double.isFinite(p.f_82480_)
         && Double.isFinite(p.f_82481_)
         && Math.abs(p.f_82479_) < 3.0E7
         && Math.abs(p.f_82481_) < 3.0E7
         && Math.abs(p.f_82480_) < 4096.0;
   }

   public void encode(FriendlyByteBuf b) {
      b.m_130130_(this.source);
      b.writeDouble(this.from.f_82479_);
      b.writeDouble(this.from.f_82480_);
      b.writeDouble(this.from.f_82481_);
      b.writeDouble(this.to.f_82479_);
      b.writeDouble(this.to.f_82480_);
      b.writeDouble(this.to.f_82481_);
      b.writeBoolean(this.firing);
   }

   public static BossBeamMessage decode(FriendlyByteBuf b) {
      return new BossBeamMessage(
         b.m_130242_(), new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), b.readBoolean()
      );
   }
}
