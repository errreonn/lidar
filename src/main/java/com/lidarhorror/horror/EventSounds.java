package com.lidarhorror.horror;

import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.sound.PresenceCue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public class EventSounds {
   public static PresenceCue pick(EncounterType type, long seed) {
      PresenceCue[] cues = switch (type) {
         case MEMORY_ECHO, FUTURE_RECORD, DOUBLE_ROOM, REPEATED_RECORD -> new PresenceCue[]{
            PresenceCue.NEW_SOFT_ARRIVAL, PresenceCue.NEW_DREAD_ARRIVAL_1, PresenceCue.NEW_DREAD_ARRIVAL_2, PresenceCue.NEW_DREAD_ARRIVAL_3
         };
         case VANISHING_TRACE, STRAIGHT_TRACE -> new PresenceCue[]{
            PresenceCue.NEW_DECAY_1, PresenceCue.NEW_DECAY_2, PresenceCue.NEW_DECAY_3, PresenceCue.NEW_DECAY_4, PresenceCue.NEW_DECAY_5
         };
         case SENSOR_DRIFT, AFTER_PULSE, MISSING_MIDDLE -> new PresenceCue[]{PresenceCue.NEW_SHARP_A, PresenceCue.NEW_SHARP_B, PresenceCue.NEW_WHISPER};
         case FACE, DOOR_SEAL, HEAVY_SHOULDERS -> new PresenceCue[]{
            PresenceCue.NEW_CONTACT, PresenceCue.NEW_CONTACT_A, PresenceCue.NEW_CONTACT_B, PresenceCue.NEW_CLOSE_DREAD, PresenceCue.NEW_STAB
         };
         case PURSUIT, PASSAGE_CLAIM, RECORD_STRIKE -> new PresenceCue[]{PresenceCue.NEW_MOVE_A, PresenceCue.NEW_MOVE_B, PresenceCue.NEW_GLITCH_ARRIVAL};
         case ANSWERING_BREATH, LOCKED_ROOM, LEARNED_TRICK -> new PresenceCue[]{
            PresenceCue.NEW_CLOSE_ALERT, PresenceCue.NEW_WARNING_SHORT, PresenceCue.NEW_WARNING, PresenceCue.NEW_WARNING_LONG
         };
         case POWER_CUT, DISARM -> new PresenceCue[]{PresenceCue.NEW_DISTANT_NEAR, PresenceCue.NEW_DISTANT, PresenceCue.NEW_MOVE_A};
         case MEMORY_STORM -> new PresenceCue[]{PresenceCue.NEW_TERROR, PresenceCue.NEW_GLITCH_ARRIVAL, PresenceCue.NEW_DREAD_A};
         case ANGRY_RETURN -> new PresenceCue[]{PresenceCue.NEW_TERROR, PresenceCue.NEW_ANGER_A, PresenceCue.NEW_ANGER_B, PresenceCue.NEW_GLITCH_ARRIVAL};
         case BASE_SIEGE, CONTACT, NEGATIVE_SHAPE -> new PresenceCue[]{
            PresenceCue.NEW_DESPAIR_A, PresenceCue.NEW_DESPAIR_B, PresenceCue.NEW_DREAD_A, PresenceCue.NEW_DREAD_B, PresenceCue.NEW_ANXIOUS
         };
         default -> new PresenceCue[]{PresenceCue.NEW_WHISPER};
      };
      return cues[Math.floorMod(seed, cues.length)];
   }

   public static void play(ServerPlayer player, int source, EncounterType type, Vec3 at, long seed, float strength) {
      HorrorNetwork.send(player, new HorrorMessage(4, source, pick(type, seed).code(), at.f_82479_, at.f_82480_, at.f_82481_, 0.0F, 1.0F, 0, seed, strength));
   }

   public static void move(ServerPlayer player, int source, Vec3 at, float strength) {
      HorrorNetwork.send(player, new HorrorMessage(12, source, 0, at.f_82479_, at.f_82480_, at.f_82481_, 0.0F, 1.0F, 0, 0L, strength));
   }

   public static void replay(ServerPlayer player, int source, int kind, Vec3 at, float strength) {
      HorrorNetwork.send(player, new HorrorMessage(13, source, kind, at.f_82479_, at.f_82480_, at.f_82481_, 0.0F, 1.0F, 0, 0L, strength));
   }
}
