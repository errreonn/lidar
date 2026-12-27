package com.lidarhorror.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public record WorldSoundMessage(ResourceLocation sound, Vec3 at, float volume, float pitch) {
   public WorldSoundMessage(ResourceLocation sound, Vec3 at, float volume, float pitch) {
      if (sound != null
         && Double.isFinite(at.f_82479_ + at.f_82480_ + at.f_82481_)
         && Float.isFinite(volume + pitch)
         && !(volume < 0.0F)
         && !(volume > 4.0F)
         && !(pitch <= 0.0F)
         && !(pitch > 4.0F)) {
         this.sound = sound;
         this.at = at;
         this.volume = volume;
         this.pitch = pitch;
      } else {
         throw new IllegalArgumentException("Invalid world sound");
      }
   }

   public void encode(FriendlyByteBuf b) {
      b.m_130085_(this.sound);
      b.writeDouble(this.at.f_82479_);
      b.writeDouble(this.at.f_82480_);
      b.writeDouble(this.at.f_82481_);
      b.writeFloat(this.volume);
      b.writeFloat(this.pitch);
   }

   public static WorldSoundMessage decode(FriendlyByteBuf b) {
      return new WorldSoundMessage(b.m_130281_(), new Vec3(b.readDouble(), b.readDouble(), b.readDouble()), b.readFloat(), b.readFloat());
   }
}
