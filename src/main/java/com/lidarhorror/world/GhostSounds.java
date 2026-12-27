package com.lidarhorror.world;

import com.lidarhorror.sound.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.common.util.ForgeSoundType;

public class GhostSounds {
   private static final SoundType FLESH = new ForgeSoundType(
      1.5F,
      0.85F,
      () -> (SoundEvent)ModSounds.FLESH_STEP.get(),
      () -> (SoundEvent)ModSounds.FLESH_STEP.get(),
      () -> (SoundEvent)ModSounds.FLESH_STEP.get(),
      () -> (SoundEvent)ModSounds.FLESH_STEP.get(),
      () -> (SoundEvent)ModSounds.FLESH_STEP.get()
   );
   private static final SoundType RED = new ForgeSoundType(
      1.2F,
      1.0F,
      () -> ModSounds.block("wart_block", "break"),
      () -> (SoundEvent)ModSounds.RED_STEP.get(),
      () -> ModSounds.block("wart_block", "place"),
      () -> ModSounds.block("wart_block", "hit"),
      () -> (SoundEvent)ModSounds.RED_STEP.get()
   );
   private static final SoundType BRITTLE = new ForgeSoundType(
      1.5F,
      1.0F,
      () -> (SoundEvent)ModSounds.BRITTLE_BREAK.get(),
      () -> (SoundEvent)ModSounds.BRITTLE_SOUND.get(),
      () -> (SoundEvent)ModSounds.FLESH_STEP.get(),
      () -> (SoundEvent)ModSounds.FLESH_STEP.get(),
      () -> (SoundEvent)ModSounds.BRITTLE_SOUND.get()
   );
   private static final SoundType QUIET = new ForgeSoundType(
      1.5F,
      1.0F,
      () -> (SoundEvent)ModSounds.QUIET_STONE_SOUND.get(),
      () -> (SoundEvent)ModSounds.QUIET_STONE_SOUND.get(),
      () -> (SoundEvent)ModSounds.FLESH_STEP.get(),
      () -> (SoundEvent)ModSounds.FLESH_STEP.get(),
      () -> (SoundEvent)ModSounds.QUIET_STONE_SOUND.get()
   );
   private static final SoundType BONE = owned("bone_block", SoundType.BONE_BLOCK);
   private static final SoundType HONEY = owned("honey_block", SoundType.HONEY_BLOCK);
   private static final SoundType AMETHYST = owned("amethyst_block", SoundType.AMETHYST);

   private static SoundType owned(String material, SoundType original) {
      return new ForgeSoundType(
         original.getVolume(),
         original.getPitch(),
         () -> ModSounds.block(material, "break"),
         () -> ModSounds.block(material, "step"),
         () -> ModSounds.block(material, "place"),
         () -> ModSounds.block(material, "hit"),
         () -> ModSounds.block(material, "fall")
      );
   }

   public static SoundType forMaterial(GhostMaterial material) {
      return switch (material) {
         case CORE -> FLESH;
         case ISLAND -> QUIET;
         case BRITTLE -> BRITTLE;
         case SOLID -> BONE;
         case RED -> RED;
         case PLATFORM -> HONEY;
         case PEDESTAL, EYE -> BONE;
         case GLASS, EXIT -> AMETHYST;
      };
   }
}
