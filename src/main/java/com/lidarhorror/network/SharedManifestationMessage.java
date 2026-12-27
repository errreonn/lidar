package com.lidarhorror.network;

import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record SharedManifestationMessage(UUID owner, ResourceKey<Level> dimension, HorrorMessage visual, int color) {
   public static final int RED = -16776961;
   public static final int PALE = -522133249;

   public SharedManifestationMessage(UUID owner, ResourceKey<Level> dimension, HorrorMessage visual, int color) {
      if (owner != null
         && dimension != null
         && visual != null
         && visual.id() != 0
         && (visual.action() == 0 || visual.action() == 1)
         && (visual.action() != 1 || visual.kind() == 0)
         && (color == -16776961 || color == -522133249)) {
         if (visual.action() == 0) {
            visual.form();
         }

         this.owner = owner;
         this.dimension = dimension;
         this.visual = visual;
         this.color = color;
      } else {
         throw new IllegalArgumentException("Invalid shared manifestation");
      }
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeUUID(this.owner);
      buffer.writeResourceLocation(this.dimension.location());
      this.visual.encode(buffer);
      buffer.writeInt(this.color);
   }

   public static SharedManifestationMessage decode(FriendlyByteBuf buffer) {
      return new SharedManifestationMessage(
         buffer.readUUID(), ResourceKey.create(Registries.DIMENSION, buffer.readResourceLocation()), HorrorMessage.decode(buffer), buffer.readInt()
      );
   }
}
