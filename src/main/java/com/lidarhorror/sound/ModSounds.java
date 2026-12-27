package com.lidarhorror.sound;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
   public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "lidar");
   public static final RegistryObject<SoundEvent> LOCAL_LOOP = sound("scan_local_loop");
   public static final RegistryObject<SoundEvent> SWEEP_LOOP = sound("scan_sweep_loop");
   public static final RegistryObject<SoundEvent> SPHERE_SCAN = sound("scan_360");
   public static final RegistryObject<SoundEvent> INVERSE_LOCAL = sound("scan_local_inverse");
   public static final RegistryObject<SoundEvent> INVERSE_SWEEP = sound("scan_sweep_inverse");
   public static final RegistryObject<SoundEvent> INVERSE_SPHERE = sound("scan_360_inverse");
   public static final List<RegistryObject<SoundEvent>> HITS = IntStream.rangeClosed(1, 5).mapToObj(i -> sound("entity_hit_" + i)).toList();
   public static final RegistryObject<SoundEvent> HIT_CRACK = sound("hit_crack");
   public static final RegistryObject<SoundEvent> HIT_STAMP = sound("hit_stamp");
   public static final RegistryObject<SoundEvent> HIT_FAILURE = sound("hit_failure");
   public static final RegistryObject<SoundEvent> HIT_RECOVERY = sound("hit_recovery");
   public static final RegistryObject<SoundEvent> HIT_FACE = sound("hit_face");
   public static final RegistryObject<SoundEvent> HIT_FRAME = sound("hit_frame");
   public static final RegistryObject<SoundEvent> HIT_END = sound("hit_end");
   public static final RegistryObject<SoundEvent> HIT_VOID = sound("hit_void");
   public static final RegistryObject<SoundEvent> FACE_DETECTED = sound("face_detected");
   public static final RegistryObject<SoundEvent> DEBUG_SCAN = sound("debug_scan");
   public static final RegistryObject<SoundEvent> DEBUG_UNFOUND = sound("debug_unfound");
   public static final RegistryObject<SoundEvent> DEBUG_CONFIRM = sound("debug_confirm");
   public static final RegistryObject<SoundEvent> DEBUG_REPAIR_1 = sound("debug_repair_1");
   public static final RegistryObject<SoundEvent> DEBUG_REPAIR_2 = sound("debug_repair_2");
   public static final RegistryObject<SoundEvent> DEBUG_REPAIR_3 = sound("debug_repair_3");
   public static final RegistryObject<SoundEvent> DEBUG_ERROR = sound("debug_error");
   public static final RegistryObject<SoundEvent> DEBUG_RUN = sound("debug_run");
   public static final RegistryObject<SoundEvent> START = sound("scan_start");
   public static final RegistryObject<SoundEvent> SWEEP_START = sound("sweep_start");
   public static final RegistryObject<SoundEvent> COMPLETE = sound("scan_complete");
   public static final RegistryObject<SoundEvent> MODE = sound("mode_switch");
   public static final RegistryObject<SoundEvent> PRESENCE_STEP = sound("presence_step");
   public static final RegistryObject<SoundEvent> PRESENCE_KNOCK = sound("presence_knock");
   public static final RegistryObject<SoundEvent> PRESENCE_SCRAPE = sound("presence_scrape");
   public static final RegistryObject<SoundEvent> PRESENCE_SIGNAL = sound("presence_signal");
   public static final RegistryObject<SoundEvent> PRESENCE_BREATH = sound("presence_breath");
   public static final RegistryObject<SoundEvent> PRESENCE_OVERLOAD = sound("presence_overload");
   public static final RegistryObject<SoundEvent> FLESH_STEP = sound("flesh_step");
   public static final RegistryObject<SoundEvent> BRITTLE_BREAK = sound("brittle_break");
   public static final RegistryObject<SoundEvent> RED_STEP = sound("red_step");
   public static final RegistryObject<SoundEvent> BRITTLE_SOUND = sound("brittle_sound");
   public static final RegistryObject<SoundEvent> QUIET_STONE_SOUND = sound("quiet_stone_sound");
   public static final Map<PresenceCue, RegistryObject<SoundEvent>> CUES = new EnumMap<>(PresenceCue.class);
   public static final Map<String, RegistryObject<SoundEvent>> BLOCK_AUDIO;

   public static SoundEvent block(String material, String action) {
      return (SoundEvent)BLOCK_AUDIO.get(material + "." + action).get();
   }

   private static RegistryObject<SoundEvent> sound(String name) {
      return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("lidar", name)));
   }

   static {
      for (PresenceCue cue : PresenceCue.values()) {
         CUES.put(cue, sound(cue.path));
      }

      BLOCK_AUDIO = new LinkedHashMap<>();

      for (String material : List.of("bone_block", "honey_block", "amethyst_block", "wart_block")) {
         for (String action : List.of("break", "step", "place", "hit", "fall")) {
            BLOCK_AUDIO.put(material + "." + action, sound("block_" + material + "_" + action));
         }
      }
   }
}
