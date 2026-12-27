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
      return DATA.computeIfAbsent(player.getUUID(), ignored -> {
         InteractionHistory.Observation o = new InteractionHistory.Observation();
         CompoundTag saved = player.getPersistentData().getCompound("PlayerPersisted").getCompound("lidar.habits");
         o.resets = saved.getInt("Resets");
         o.placed = saved.getInt("Placed");
         o.doors = saved.getInt("Doors");
         return o;
      });
   }

   public static void action(ServerPlayer player, PlayerActionReport report) {
      InteractionHistory.Observation o = get(player);
      long now = player.level().getGameTime();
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
         if (o.dimension != player.level().dimension()) {
            o.dimension = player.level().dimension();
            o.previous = player.position();
            o.turnAnchor = player.getYRot();
            o.trail.clear();
            o.door = o.work = o.broken = null;
         }

         boolean moving = player.position().subtract(o.previous).horizontalDistanceSqr() > 4.0E-4;
         o.moving = moving ? o.moving + 1 : 0;
         o.idle = moving ? 0 : o.idle + 1;
         o.working = player.containerMenu != player.inventoryMenu ? o.working + 1 : Math.max(0, o.working - 1);
         if (Math.abs(Mth.wrapDegrees(player.getYRot() - o.turnAnchor)) >= 25.0F) {
            o.turns++;
            o.turnAnchor = player.getYRot();
         }

         o.previous = player.position();
         o.previousYaw = player.getYRot();
         o.trail.addLast(new InteractionHistory.Moment(player.position(), player.getYRot(), player.level().getGameTime()));

         while (o.trail.size() > 240) {
            o.trail.removeFirst();
         }
      }
   }

   @SubscribeEvent
   public static void use(RightClickBlock event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         InteractionHistory.Observation var4 = get(player);
         BlockState state = player.level().getBlockState(event.getPos());
         var4.work = event.getPos().immutable();
         var4.workedAt = player.level().getGameTime();
         if (state.getBlock() instanceof DoorBlock) {
            var4.door = (state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? event.getPos().below() : event.getPos()).immutable();
            var4.doors++;
         }
      }
   }

   @SubscribeEvent
   public static void tap(LeftClickBlock event) {
      if (event.getEntity() instanceof ServerPlayer player && event.getAction() == Action.START) {
         InteractionHistory.Observation o = get(player);
         long now = player.level().getGameTime();
         if (now - o.lastTap >= 3L) {
            o.lastTap = now;
            o.tapped = event.getPos().immutable();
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
         o.broken = event.getPos().immutable();
         o.brokenState = event.getState();
         o.brokenAt = player.level().getGameTime();
      }
   }

   @SubscribeEvent
   public static void placed(EntityPlaceEvent event) {
      if (!WorldEditJournal.applying() && event.getEntity() instanceof ServerPlayer player) {
         InteractionHistory.Observation o = get(player);
         o.placed++;
         o.work = event.getPos().immutable();
         o.workedAt = player.level().getGameTime();
      }
   }

   @SubscribeEvent
   public static void tossed(ItemTossEvent event) {
      if (event.getPlayer() instanceof ServerPlayer player) {
         get(player).dropped = event.getEntity().getUUID();
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent event) {
      InteractionHistory.Observation o = DATA.remove(event.getEntity().getUUID());
      if (o != null) {
         CompoundTag root = event.getEntity().getPersistentData().getCompound("PlayerPersisted");
         CompoundTag saved = new CompoundTag();
         saved.putInt("Resets", o.resets);
         saved.putInt("Placed", o.placed);
         saved.putInt("Doors", o.doors);
         root.put("lidar.habits", saved);
         event.getEntity().getPersistentData().put("PlayerPersisted", root);
      }
   }

   public record Moment(Vec3 feet, float yaw, long tick) {
   }

   public static final class Observation {
      public Vec3 previous = Vec3.ZERO;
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
