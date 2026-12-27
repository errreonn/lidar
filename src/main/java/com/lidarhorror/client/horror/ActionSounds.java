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
      Minecraft mc = Minecraft.m_91087_();
      SoundInstance sound = event.getSound();
      if (mc.f_91074_ != null && !(sound instanceof ActionSounds.Replay)) {
         String path = sound.m_7904_().m_135815_();
         Vec3 at = new Vec3(sound.m_7772_(), sound.m_7780_(), sound.m_7778_());
         if (sound.m_5891_() != null) {
            if (sound.m_8070_() == SoundSource.PLAYERS && (path.endsWith(".step") || path.endsWith("_step")) && at.m_82557_(mc.f_91074_.m_20182_()) < 2.0) {
               step = new ActionSounds.Recording(sound.m_7904_(), sound.m_5891_(), sound.m_7769_(), sound.m_7783_());
            }

            if (sound.m_8070_() == SoundSource.BLOCKS
               && (path.endsWith(".hit") || path.endsWith(".break") || path.endsWith("_step"))
               && at.m_82557_(mc.f_91074_.m_20182_()) < 40.0
               && mc.f_91066_.f_92096_.m_90857_()) {
               block = new ActionSounds.Recording(sound.m_7904_(), sound.m_5891_(), sound.m_7769_(), sound.m_7783_());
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
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91074_ != null && mc.f_91073_ != null && !StoryClient.won) {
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
            BlockPos pos = message.kind() == 0 ? mc.f_91074_.m_20097_() : BlockPos.m_274561_(message.x(), message.y(), message.z());
            SoundType material = mc.f_91073_.m_8055_(pos).getSoundType(mc.f_91073_, pos, mc.f_91074_);
            SoundEvent sound = message.kind() == 0 ? material.m_56776_() : material.m_56778_();
            record = new ActionSounds.Recording(sound.m_11660_(), null, message.kind() == 0 ? 0.15F : 0.25F, material.m_56774_());
         }

         ActionSounds.Replay replay = new ActionSounds.Replay(
            record, new Vec3(message.x(), message.y(), message.z()), Math.max(0.3F, message.strength()) * 6.0F, SoundSource.AMBIENT
         );
         PresenceAudio.track(message.id(), replay);
         mc.m_91106_().m_120367_(replay);
      }
   }

   public static void world(WorldSoundMessage message) {
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91073_ != null) {
         mc.m_91106_()
            .m_120367_(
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
      return step != null && step.sample != null ? step.sample.m_119787_() : null;
   }

   public static ResourceLocation lastBlockSample() {
      return block != null && block.sample != null ? block.sample.m_119787_() : null;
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
            RandomSource.m_216327_(),
            false,
            0,
            Attenuation.LINEAR,
            at.f_82479_,
            at.f_82480_,
            at.f_82481_,
            false
         );
         this.sample = record.sample;
      }

      public WeighedSoundEvents m_6775_(SoundManager manager) {
         WeighedSoundEvents event = super.m_6775_(manager);
         if (this.sample != null) {
            this.f_119570_ = this.sample;
         }

         return event;
      }
   }
}
