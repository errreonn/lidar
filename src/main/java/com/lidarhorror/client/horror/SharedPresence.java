package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.SharedManifestationMessage;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

public class SharedPresence {
   private static final Map<Integer, SharedPresence.Observed> ACTIVE = new LinkedHashMap<>();
   private static final Set<Integer> KNOWN = new HashSet<>();
   private static final Map<Integer, Integer> COLORS = new HashMap<>();

   public static void receive(SharedManifestationMessage message) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null && message.dimension() == mc.level.dimension() && !message.owner().equals(mc.player.getUUID())) {
         HorrorMessage visual = message.visual();
         if (visual.action() == 1) {
            SharedPresence.Observed old = ACTIVE.get(visual.id());
            if (old != null && old.owner.equals(message.owner())) {
               ACTIVE.remove(visual.id());
            }
         } else {
            Manifestation form = visual.form();
            KNOWN.add(form.id());
            COLORS.put(form.id(), message.color());
            LidarClient.INSTANCE.memory().sourceSeverity(form.id(), form.form() == ManifestationForm.BARRIER ? 2 : 3);
            ACTIVE.put(form.id(), new SharedPresence.Observed(message.owner(), form, message.color(), mc.level.getGameTime() + form.durationTicks()));
         }
      }
   }

   public static void tick() {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         ACTIVE.values().removeIf(entry -> entry.until <= level.getGameTime());
      }
   }

   public static List<Manifestation> visible() {
      return ACTIVE.values().stream().map(SharedPresence.Observed::form).toList();
   }

   public static boolean hasManifestations() {
      return !ACTIVE.isEmpty();
   }

   public static boolean knows(int source) {
      return KNOWN.contains(source);
   }

   public static int color(int source) {
      return COLORS.getOrDefault(source, -16776961);
   }

   public static void clear() {
      ACTIVE.clear();
      KNOWN.clear();
      COLORS.clear();
   }

   private record Observed(UUID owner, Manifestation form, int color, long until) {
   }
}
