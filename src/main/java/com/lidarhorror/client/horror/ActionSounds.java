package com.lidarhorror.client.horror;

import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.WorldSoundMessage;
import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lidarhorror",
   value = {Dist.CLIENT}
)
public class ActionSounds {
   private static volatile ActionSounds.Recording step;
   private static volatile ActionSounds.Recording block;
   private static final ArrayDeque<ActionSounds.Recording> impacts = new ArrayDeque<>();
   private static List<ActionSounds.Recording> reply = List.of();

   public static boolean isReplay(SoundInstance sound) {
      return sound instanceof ActionSounds.Replay;
   }

   @SubscribeEvent
   public static void played(PlaySoundSourceEvent event) {
      Minecraft mc = Minecraft.getInstance();
      SoundInstance sound = event.getSound();
      if (mc.player != null && !(sound instanceof ActionSounds.Replay)) {
         String path = sound.getLocation().getPath();
         Vec3 at = new Vec3(sound.getX(), sound.getY(), sound.getZ());
         if (sound.getSound() != null) {
            if (sound.getSource() == SoundSource.PLAYERS && (path.endsWith(".step") || path.endsWith("_step")) && at.distanceToSqr(mc.player.position()) < 2.0) {
               step = new ActionSounds.Recording(sound.getLocation(), sound.getSound(), sound.getVolume(), sound.getPitch());
            }

            if (sound.getSource() == SoundSource.BLOCKS
               && (path.endsWith(".hit") || path.endsWith(".break") || path.endsWith("_step"))
               && at.distanceToSqr(mc.player.position()) < 40.0
               && mc.options.keyAttack.isDown()) {
               block = new ActionSounds.Recording(sound.getLocation(), sound.getSound(), sound.getVolume(), sound.getPitch());
               synchronized (impacts) {
                  impacts.addLast(block);

                  while (impacts.size() > 3) {
                     impacts.removeFirst();
                  }
               }
            }
         }
      }
   }

   public static void replay(HorrorMessage message) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.level != null && !StoryClient.won) {
         ActionSounds.Recording record = message.kind() == 0 ? step : block;
         if (message.kind() >= 2 && message.kind() <= 4) {
            synchronized (impacts) {
               if (message.kind() == 2) {
                  reply = List.copyOf(impacts);
               }

               if (!reply.isEmpty()) {
                  record = reply.get(Math.min(reply.size() - 1, message.kind() - 2));
               }
            }
         }

         if (record == null) {
            BlockPos pos = message.kind() == 0 ? mc.player.getOnPos() : BlockPos.containing(message.x(), message.y(), message.z());
            SoundType material = mc.level.getBlockState(pos).getSoundType(mc.level, pos, mc.player);
            SoundEvent sound = message.kind() == 0 ? material.getStepSound() : material.getHitSound();
            record = new ActionSounds.Recording(sound.getLocation(), null, message.kind() == 0 ? 0.15F : 0.25F, material.getPitch());
         }

         ActionSounds.Replay replay = new ActionSounds.Replay(
            record, new Vec3(message.x(), message.y(), message.z()), Math.max(0.3F, message.strength()) * 6.0F, SoundSource.AMBIENT
         );
         PresenceAudio.track(message.id(), replay);
         mc.getSoundManager().play(replay);
      }
   }

   public static void world(WorldSoundMessage message) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         mc.getSoundManager()
            .play(
               new ActionSounds.Replay(
                  new ActionSounds.Recording(message.sound(), null, message.volume(), message.pitch()), message.at(), 1.0F, SoundSource.BLOCKS
               )
            );
      }
   }

   public static void reset() {
      block = null;
      step = null;
      synchronized (impacts) {
         impacts.clear();
         reply = List.of();
      }
   }

   public static ResourceLocation lastStepSample() {
      return step != null && step.sample != null ? step.sample.getLocation() : null;
   }

   public static ResourceLocation lastBlockSample() {
      return block != null && block.sample != null ? block.sample.getLocation() : null;
   }

   private record Recording(ResourceLocation event, Sound sample, float volume, float pitch) {
   }

   private static final class Replay extends SimpleSoundInstance {
      private final Sound sample;

      Replay(ActionSounds.Recording record, Vec3 at, float strength, SoundSource category) {
         super(
            record.event,
            category,
            record.volume * strength,
            record.pitch,
            RandomSource.create(),
            false,
            0,
            Attenuation.LINEAR,
            at.x,
            at.y,
            at.z,
            false
         );
         this.sample = record.sample;
      }

      public WeighedSoundEvents resolve(SoundManager manager) {
         WeighedSoundEvents event = super.resolve(manager);
         if (this.sample != null) {
            this.sound = this.sample;
         }

         return event;
      }
   }
}
