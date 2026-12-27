package com.lidarhorror.horror;

import com.lidarhorror.network.PlayerActionReport;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lidar"
)
public class InteractionHistory {
   private static final Map<UUID, InteractionHistory.Observation> DATA = new HashMap<>();

   public static InteractionHistory.Observation get(ServerPlayer player) {
      return DATA.computeIfAbsent(player.m_20148_(), ignored -> {
         InteractionHistory.Observation o = new InteractionHistory.Observation();
         CompoundTag saved = player.getPersistentData().m_128469_("PlayerPersisted").m_128469_("lidar.habits");
         o.resets = saved.m_128451_("Resets");
         o.placed = saved.m_128451_("Placed");
         o.doors = saved.m_128451_("Doors");
         return o;
      });
   }

   public static void action(ServerPlayer player, PlayerActionReport report) {
      InteractionHistory.Observation o = get(player);
      long now = player.m_9236_().m_46467_();
      if (now - o.actionTimes[report.action()] >= 4L) {
         o.actionTimes[report.action()] = now;
         switch (report.action()) {
            case 0:
               o.resets++;
               break;
            case 1:
               o.fullScans++;
               o.lastFull = now;
               break;
            case 2:
               o.localStopped = now;
         }
      }
   }

   @SubscribeEvent
   public static void tick(PlayerTickEvent event) {
      if (event.phase == Phase.END && event.player instanceof ServerPlayer player) {
         InteractionHistory.Observation o = get(player);
         if (o.dimension != player.m_9236_().m_46472_()) {
            o.dimension = player.m_9236_().m_46472_();
            o.previous = player.m_20182_();
            o.turnAnchor = player.m_146908_();
            o.trail.clear();
            o.door = o.work = o.broken = null;
         }

         boolean moving = player.m_20182_().m_82546_(o.previous).m_165925_() > 4.0E-4;
         o.moving = moving ? o.moving + 1 : 0;
         o.idle = moving ? 0 : o.idle + 1;
         o.working = player.f_36096_ != player.f_36095_ ? o.working + 1 : Math.max(0, o.working - 1);
         if (Math.abs(Mth.m_14177_(player.m_146908_() - o.turnAnchor)) >= 25.0F) {
            o.turns++;
            o.turnAnchor = player.m_146908_();
         }

         o.previous = player.m_20182_();
         o.previousYaw = player.m_146908_();
         o.trail.addLast(new InteractionHistory.Moment(player.m_20182_(), player.m_146908_(), player.m_9236_().m_46467_()));

         while (o.trail.size() > 240) {
            o.trail.removeFirst();
         }
      }
   }

   @SubscribeEvent
   public static void use(RightClickBlock event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         InteractionHistory.Observation var4 = get(player);
         BlockState state = player.m_9236_().m_8055_(event.getPos());
         var4.work = event.getPos().m_7949_();
         var4.workedAt = player.m_9236_().m_46467_();
         if (state.m_60734_() instanceof DoorBlock) {
            var4.door = (state.m_61143_(DoorBlock.f_52730_) == DoubleBlockHalf.UPPER ? event.getPos().m_7495_() : event.getPos()).m_7949_();
            var4.doors++;
         }
      }
   }

   @SubscribeEvent
   public static void tap(LeftClickBlock event) {
      if (event.getEntity() instanceof ServerPlayer player && event.getAction() == Action.START) {
         InteractionHistory.Observation o = get(player);
         long now = player.m_9236_().m_46467_();
         if (now - o.lastTap >= 3L) {
            o.lastTap = now;
            o.tapped = event.getPos().m_7949_();
            o.taps.addLast(now);

            while (o.taps.size() > 3) {
               o.taps.removeFirst();
            }
         }
      }
   }

   @SubscribeEvent
   public static void broken(BreakEvent event) {
      if (!WorldEditJournal.applying() && event.getPlayer() instanceof ServerPlayer player) {
         InteractionHistory.Observation o = get(player);
         o.broken = event.getPos().m_7949_();
         o.brokenState = event.getState();
         o.brokenAt = player.m_9236_().m_46467_();
      }
   }

   @SubscribeEvent
   public static void placed(EntityPlaceEvent event) {
      if (!WorldEditJournal.applying() && event.getEntity() instanceof ServerPlayer player) {
         InteractionHistory.Observation o = get(player);
         o.placed++;
         o.work = event.getPos().m_7949_();
         o.workedAt = player.m_9236_().m_46467_();
      }
   }

   @SubscribeEvent
   public static void tossed(ItemTossEvent event) {
      if (event.getPlayer() instanceof ServerPlayer player) {
         get(player).dropped = event.getEntity().m_20148_();
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent event) {
      InteractionHistory.Observation o = DATA.remove(event.getEntity().m_20148_());
      if (o != null) {
         CompoundTag root = event.getEntity().getPersistentData().m_128469_("PlayerPersisted");
         CompoundTag saved = new CompoundTag();
         saved.m_128405_("Resets", o.resets);
         saved.m_128405_("Placed", o.placed);
         saved.m_128405_("Doors", o.doors);
         root.m_128365_("lidar.habits", saved);
         event.getEntity().getPersistentData().m_128365_("PlayerPersisted", root);
      }
   }

   public record Moment(Vec3 feet, float yaw, long tick) {
   }

   public static final class Observation {
      public Vec3 previous = Vec3.f_82478_;
      public float previousYaw;
      private float turnAnchor;
      public int moving;
      public int idle;
      public int working;
      public int turns;
      public int fullScans;
      public int resets;
      public int placed;
      public int doors;
      public long localStopped = -10000L;
      public long lastFull = -10000L;
      public long brokenAt = -10000L;
      public long lastTap = -10000L;
      public long workedAt = -10000L;
      public BlockPos broken;
      public BlockPos door;
      public BlockPos work;
      public BlockPos tapped;
      public BlockState brokenState;
      public UUID dropped;
      public final ArrayDeque<Long> taps = new ArrayDeque<>();
      public final ArrayDeque<InteractionHistory.Moment> trail = new ArrayDeque<>();
      public final long[] actionTimes = new long[]{-1000L, -1000L, -1000L};
      private ResourceKey<Level> dimension;

      public InteractionHistory.Moment past(int ticks) {
         if (this.trail.isEmpty()) {
            return null;
         } else {
            long target = this.trail.getLast().tick - ticks;

            for (InteractionHistory.Moment m : this.trail) {
               if (m.tick >= target) {
                  return m;
               }
            }

            return this.trail.getFirst();
         }
      }
   }
}
