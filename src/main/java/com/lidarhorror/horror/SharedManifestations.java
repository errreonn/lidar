package com.lidarhorror.horror;

import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.network.SharedManifestationMessage;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lidar"
)
public class SharedManifestations {
   public static final double RANGE = 96.0;
   private static final Map<Integer, SharedManifestations.Source> SOURCES = new LinkedHashMap<>();

   public static void observe(ServerPlayer owner, HorrorMessage message) {
      switch (message.action()) {
         case 0:
            publish(owner, message.form());
            break;
         case 1:
            SharedManifestations.Source source = SOURCES.get(message.id());
            if (source != null && source.owner.equals(owner.m_20148_())) {
               withdraw(owner.f_8924_, message.id(), source);
               source.visual = null;
               source.retireAt = owner.m_9236_().m_46467_() + 2400L;
            }
            break;
         case 5:
            clearOwner(owner);
            break;
         case 10:
            SharedManifestations.Source sourcex = source(owner, message.id());
            sourcex.style = message.kind();
            sourcex.retireAt = owner.m_9236_().m_46467_() + 2400L;
            if (sourcex.style == 2) {
               withdraw(owner.f_8924_, message.id(), sourcex);
            } else if (sourcex.visual != null) {
               reconcile(owner.f_8924_, message.id(), sourcex, true);
            }
      }
   }

   public static void publish(ServerPlayer owner, Manifestation form) {
      SharedManifestations.Source source = source(owner, form.id());
      source.visual = HorrorMessage.manifestation(form);
      source.expires = owner.m_9236_().m_46467_() + form.durationTicks();
      source.retireAt = source.expires + 2400L;
      reconcile(owner.f_8924_, form.id(), source, true);
   }

   private static SharedManifestations.Source source(ServerPlayer owner, int id) {
      SharedManifestations.Source source = SOURCES.get(id);
      if (source != null && (!source.owner.equals(owner.m_20148_()) || source.dimension != owner.m_9236_().m_46472_())) {
         withdraw(owner.f_8924_, id, source);
         SOURCES.remove(id);
         source = null;
      }

      if (source == null) {
         source = new SharedManifestations.Source(owner);
         SOURCES.put(id, source);
      }

      return source;
   }

   private static void reconcile(MinecraftServer server, int id, SharedManifestations.Source source, boolean refresh) {
      if (source.visual != null && source.style != 2) {
         ServerLevel level = server.m_129880_(source.dimension);
         if (level != null) {
            long remaining = source.expires - level.m_46467_();
            if (remaining > 0L) {
               HorrorMessage m = source.visual;
               HorrorMessage snapshot = new HorrorMessage(
                  m.action(), m.id(), m.kind(), m.x(), m.y(), m.z(), m.yaw(), m.height(), (int)remaining, m.seed(), m.strength()
               );
               int color = source.style != 0 && m.form().form() != ManifestationForm.BARRIER ? -16776961 : -522133249;
               HashSet<UUID> nearby = new HashSet<>();

               for (ServerPlayer viewer : server.m_6846_().m_11314_()) {
                  if (!viewer.m_20148_().equals(source.owner)
                     && viewer.m_6084_()
                     && viewer.m_9236_() == level
                     && !(viewer.m_20275_(m.x(), m.y() + m.height() * 0.5, m.z()) > 9216.0)) {
                     nearby.add(viewer.m_20148_());
                     if (refresh || !source.viewers.contains(viewer.m_20148_())) {
                        HorrorNetwork.shared(viewer, new SharedManifestationMessage(source.owner, source.dimension, snapshot, color));
                     }
                  }
               }

               for (UUID previous : source.viewers) {
                  if (!nearby.contains(previous)) {
                     remove(server.m_6846_().m_11259_(previous), source, id);
                  }
               }

               source.viewers.clear();
               source.viewers.addAll(nearby);
               if (refresh) {
                  source.lastBroadcast = level.m_46467_();
               }
            }
         }
      }
   }

   private static void remove(ServerPlayer viewer, SharedManifestations.Source source, int id) {
      if (viewer != null) {
         HorrorNetwork.shared(
            viewer,
            new SharedManifestationMessage(source.owner, source.dimension, new HorrorMessage(1, id, 0, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, 0L, 0.0F), -16776961)
         );
      }
   }

   private static void withdraw(MinecraftServer server, int id, SharedManifestations.Source source) {
      for (UUID viewer : source.viewers) {
         remove(server.m_6846_().m_11259_(viewer), source, id);
      }

      source.viewers.clear();
   }

   public static void clearOwner(ServerPlayer player) {
      Iterator<Entry<Integer, SharedManifestations.Source>> entries = SOURCES.entrySet().iterator();

      while (entries.hasNext()) {
         Entry<Integer, SharedManifestations.Source> entry = entries.next();
         if (entry.getValue().owner.equals(player.m_20148_())) {
            withdraw(player.f_8924_, entry.getKey(), entry.getValue());
            entries.remove();
         }
      }
   }

   private static void forgetViewer(ServerPlayer player) {
      for (SharedManifestations.Source source : SOURCES.values()) {
         source.viewers.remove(player.m_20148_());
      }
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         tick(event.getServer());
      }
   }

   public static void tick(MinecraftServer server) {
      Iterator<Entry<Integer, SharedManifestations.Source>> entries = SOURCES.entrySet().iterator();

      while (entries.hasNext()) {
         Entry<Integer, SharedManifestations.Source> entry = entries.next();
         SharedManifestations.Source source = entry.getValue();
         ServerPlayer owner = server.m_6846_().m_11259_(source.owner);
         ServerLevel level = server.m_129880_(source.dimension);
         if (owner != null && owner.m_6084_() && owner.m_9236_() == level && level.m_46467_() < source.retireAt) {
            long now = level.m_46467_();
            if (source.visual != null && now >= source.expires) {
               withdraw(server, entry.getKey(), source);
               source.visual = null;
            } else if (source.visual != null && now % 5L == 0L) {
               reconcile(server, entry.getKey(), source, now - source.lastBroadcast >= 20L);
            }
         } else {
            withdraw(server, entry.getKey(), source);
            entries.remove();
         }
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         clearOwner(player);
         forgetViewer(player);
      }
   }

   @SubscribeEvent
   public static void dimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         clearOwner(player);
         forgetViewer(player);
      }
   }

   @SubscribeEvent
   public static void respawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         clearOwner(player);
         forgetViewer(player);
      }
   }

   @SubscribeEvent
   public static void death(LivingDeathEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         clearOwner(player);
         forgetViewer(player);
      }
   }

   @SubscribeEvent
   public static void stopped(ServerStoppedEvent event) {
      SOURCES.clear();
   }

   private static final class Source {
      final UUID owner;
      final ResourceKey<Level> dimension;
      final Set<UUID> viewers = new HashSet<>();
      HorrorMessage visual;
      int style = 1;
      long expires;
      long retireAt;
      long lastBroadcast;

      Source(ServerPlayer player) {
         this.owner = player.m_20148_();
         this.dimension = player.m_9236_().m_46472_();
      }
   }
}
