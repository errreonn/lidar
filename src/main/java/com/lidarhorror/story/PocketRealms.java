package com.lidarhorror.story;

import com.lidarhorror.horror.EntityDirector;
import com.lidarhorror.horror.InteractionHistory;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.ModGhostBlocks;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.RegistryObject;

@EventBusSubscriber(
   modid = "lidar"
)
public class PocketRealms {
   public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, new ResourceLocation("lidar", "interstice"));
   private static final String ITEM_OWNER = "lidar.pocketOwner";

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player && active(player)) {
         CampaignData data = CampaignData.get(player.server);
         CompoundTag tag = data.player(player.getUUID()).pocket;
         tag.putInt("Full", InteractionHistory.get(player).fullScans);
         tag.putInt("Source", EntityDirector.nextSource());
         tag.putBoolean("Overlay", false);
         data.setDirty();
      }
   }

   private static BlockPos base(int slot) {
      return new BlockPos(100000 + slot % 1024 * 256, 80, 100000 + slot / 1024 * 512);
   }

   public static boolean active(ServerPlayer player) {
      return CampaignData.get(player.server).player(player.getUUID()).pocket.getBoolean("Active");
   }

   public static boolean begin(ServerPlayer player, boolean rooms) {
      ServerLevel realm = player.server.getLevel(LEVEL);
      if (realm != null && !active(player)) {
         CampaignData data = CampaignData.get(player.server);
         CampaignData.Journey story = data.player(player.getUUID());
         int slot = data.reserve(player.getUUID());
         CompoundTag tag = new CompoundTag();
         tag.putBoolean("Active", true);
         tag.putBoolean("Rooms", rooms);
         tag.putString("Home", player.level().dimension().location().toString());
         tag.putDouble("X", player.getX());
         tag.putDouble("Y", player.getY());
         tag.putDouble("Z", player.getZ());
         tag.putFloat("Yaw", player.getYRot());
         tag.putFloat("Pitch", player.getXRot());
         tag.putInt("Room", 0);
         tag.putInt("Correct", Math.floorMod(player.getUUID().hashCode(), 3));
         tag.putInt("Segments", 12);
         tag.putInt("Mark", 3 + Math.floorMod(player.getUUID().hashCode(), 4));
         tag.putInt("Full", InteractionHistory.get(player).fullScans);
         tag.putInt("Source", EntityDirector.nextSource());
         story.pocket = tag;
         data.setDirty();
         player.server.overworld().getDataStorage().save();
         if (rooms) {
            rooms(player, realm, slot);
         } else {
            corridor(realm, slot, 0, 12);
            walkingExit(realm, slot, tag.getInt("Mark"));
            tag.putBoolean("WalkingExit", true);
         }

         BlockPos at = base(slot);
         EndArena.direct(player, realm, Vec3.atBottomCenterOf(at), 0.0F, 0.0F);
         return true;
      } else {
         return false;
      }
   }

   private static void rooms(ServerPlayer player, ServerLevel realm, int slot) {
      BlockPos original = player.blockPosition();
      boolean[] template = new boolean[196];

      for (int x = -3; x <= 3; x++) {
         for (int z = -3; z <= 3; z++) {
            for (int y = 0; y < 4; y++) {
               BlockState s = player.level().getBlockState(original.offset(x, y, z));
               template[((x + 3) * 7 + z + 3) * 4 + y] = !s.isAir() && s.getFluidState().isEmpty() && !s.hasBlockEntity() && !(s.getBlock() instanceof DoorBlock);
            }
         }
      }

      BlockPos origin = base(slot);

      for (int room = 0; room < 3; room++) {
         BlockPos center = origin.offset(0, 0, room * 14);

         for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
               for (int y = -1; y <= 5; y++) {
                  boolean boundary = y == -1 || y == 5 || Math.abs(x) == 4 || Math.abs(z) == 4;
                  BlockState state = boundary
                     ? ((GhostBlock)(y == -1 ? ModGhostBlocks.ISLAND : ModGhostBlocks.SOLID).get()).defaultBlockState()
                     : Blocks.AIR.defaultBlockState();
                  if (!boundary && y >= 0 && y < 4 && Math.abs(x) > 1 && Math.abs(z) > 1 && template[((x + 3) * 7 + z + 3) * 4 + y]) {
                     state = ((GhostBlock)ModGhostBlocks.SOLID.get()).defaultBlockState();
                  }

                  realm.setBlock(center.offset(x, y, z), state, 2);
               }
            }
         }

         for (int exit = 0; exit < 3; exit++) {
            BlockPos pos = door(slot, room, exit);
            realm.setBlock(pos, ((GhostBlock)ModGhostBlocks.EXIT.get()).defaultBlockState(), 2);
            realm.setBlock(pos.above(), ((GhostBlock)ModGhostBlocks.GLASS.get()).defaultBlockState(), 2);
         }
      }
   }

   private static BlockPos door(int slot, int room, int exit) {
      BlockPos c = base(slot).offset(0, 0, room * 14);
      return exit == 0 ? c.offset(-4, 0, 0) : (exit == 1 ? c.offset(4, 0, 0) : c.offset(0, 0, 4));
   }

   private static void corridor(ServerLevel level, int slot, int from, int to) {
      BlockPos c = base(slot);

      for (int z = from * 8 - 3; z < to * 8; z++) {
         for (int x = -2; x <= 2; x++) {
            for (int y = -1; y <= 5; y++) {
               boolean wall = y == -1 || y == 5 || Math.abs(x) == 2;
               RegistryObject<GhostBlock> block = y == -1 ? ModGhostBlocks.ISLAND : ModGhostBlocks.SOLID;
               level.setBlock(c.offset(x, y, z), wall ? ((GhostBlock)block.get()).defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }

      for (int segment = from; segment < to; segment++) {
         level.setBlock(c.offset(2, 1, segment * 8 + 3), ((GhostBlock)ModGhostBlocks.CORE.get()).defaultBlockState(), 2);
         if (segment % 4 == 3) {
            for (int y = 0; y < 3; y++) {
               level.setBlock(c.offset(-2, y, segment * 8 + 2), ((GhostBlock)ModGhostBlocks.RED.get()).defaultBlockState(), 2);
            }
         }
      }
   }

   @SubscribeEvent
   public static void use(RightClickBlock event) {
      if (event.getEntity() instanceof ServerPlayer player && player.level().dimension() == LEVEL && active(player)) {
         CampaignData data = CampaignData.get(player.server);
         CampaignData.Journey story = data.player(player.getUUID());
         CompoundTag tag = story.pocket;
         BlockPos pos = event.getPos();
         if (tag.getBoolean("Rooms")) {
            int room = tag.getInt("Room");
            int exit = -1;

            for (int i = 0; i < 3; i++) {
               if (door(story.arena, room, i).equals(pos)) {
                  exit = i;
               }
            }

            if (exit < 0) {
               return;
            }

            if ((room != 0 || exit != tag.getInt("Correct")) && tag.getInt("Wrong") < 5) {
               int next = room == 0 ? 1 + exit % 2 : (exit == tag.getInt("Correct") ? 0 : 3 - room);
               tag.putInt("Room", next);
               tag.putInt("Wrong", tag.getInt("Wrong") + 1);
               EndArena.direct(player, player.serverLevel(), Vec3.atBottomCenterOf(base(story.arena).offset(0, 0, next * 14)), 0.0F, 0.0F);
               data.setDirty();
            } else {
               finish(player);
            }

            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
         } else if (player.level().getBlockState(pos).is((Block)ModGhostBlocks.EXIT.get())) {
            event.setCancellationResult(InteractionResult.PASS);
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void tick(PlayerTickEvent event) {
      if (event.phase == Phase.END && event.player instanceof ServerPlayer player && active(player)) {
         CampaignData data = CampaignData.get(player.server);
         CampaignData.Journey story = data.player(player.getUUID());
         CompoundTag tag = story.pocket;
         if (player.level().dimension() != LEVEL) {
            finish(player);
         } else {
            int age = tag.getInt("Age") + 1;
            tag.putInt("Age", age);
            if (age % 100 == 0) {
               data.setDirty();
            }

            BlockPos origin = base(story.arena);
            InteractionHistory.Observation observation = InteractionHistory.get(player);
            if (tag.getBoolean("Rooms")) {
               if (!tag.getBoolean("Overlay") && observation.fullScans > tag.getInt("Full") && player.level().getGameTime() - observation.lastFull > 20L) {
                  tag.putBoolean("Overlay", true);
                  HorrorNetwork.send(
                     player,
                     new HorrorMessage(
                        8, tag.getInt("Source"), 8, player.getX(), player.getY(), player.getZ(), 0.0F, 1.0F, 240, story.arena, 1.0F
                     )
                  );
               }
            } else {
               if (!tag.getBoolean("WalkingExit")) {
                  walkingExit(player.serverLevel(), story.arena, tag.getInt("Mark"));
                  tag.putBoolean("WalkingExit", true);
                  data.setDirty();
               }

               int segments = tag.getInt("Segments");
               int relative = player.getBlockZ() - origin.getZ();
               if (relative > segments * 8 - 24 && segments < 40) {
                  corridor(player.serverLevel(), story.arena, segments, segments + 4);
                  tag.putInt("Segments", segments + 4);
               }

               if (relative > 304) {
                  EndArena.direct(player, player.serverLevel(), Vec3.atBottomCenterOf(origin.offset(0, 0, 64)), 0.0F, 0.0F);
               }

               BlockPos mark = origin.offset(2, 0, tag.getInt("Mark") * 8 + 3);
               if (player.getX() > mark.getX() + 0.25
                  && player.getX() < mark.getX() + 3
                  && Math.abs(player.getZ() - (mark.getZ() + 0.5)) < 0.7
                  && player.getY() >= mark.getY() - 0.2
                  && player.getY() < mark.getY() + 3) {
                  finish(player);
                  return;
               }
            }

            if (player.getY() < origin.getY() - 8 || age > 4800) {
               finish(player);
            }
         }
      }
   }

   private static void walkingExit(ServerLevel level, int slot, int mark) {
      BlockPos gate = base(slot).offset(2, 0, mark * 8 + 3);

      for (int x = 0; x <= 2; x++) {
         for (int z = -1; z <= 1; z++) {
            for (int y = -1; y <= 3; y++) {
               BlockPos pos = gate.offset(x, y, z);
               boolean frame = y == 3 || Math.abs(z) == 1;
               level.setBlockAndUpdate(
                  pos,
                  y == -1
                     ? ((GhostBlock)ModGhostBlocks.ISLAND.get()).defaultBlockState()
                     : (frame ? ((GhostBlock)ModGhostBlocks.RED.get()).defaultBlockState() : Blocks.AIR.defaultBlockState())
               );
            }
         }
      }

      level.setBlockAndUpdate(gate.offset(2, 1, 0), (BlockState)((GhostBlock)ModGhostBlocks.EXIT.get()).defaultBlockState().setValue(GhostBlock.ACTIVE, true));
   }

   public static void finish(ServerPlayer player) {
      CampaignData data = CampaignData.get(player.server);
      CampaignData.Journey story = data.player(player.getUUID());
      CompoundTag tag = story.pocket.copy();
      if (tag.getBoolean("Active")) {
         story.pocket = new CompoundTag();
         data.setDirty();
         ServerLevel region = player.server.getLevel(LEVEL);
         ArrayList<ItemStack> items = new ArrayList<>();
         if (region != null) {
            for (ItemEntity item : region.getEntitiesOfClass(ItemEntity.class, new AABB(base(story.arena)).inflate(50.0, 20.0, 350.0))) {
               if (item.getPersistentData().hasUUID("lidar.pocketOwner") && item.getPersistentData().getUUID("lidar.pocketOwner").equals(player.getUUID())
                  )
                {
                  items.add(item.getItem().copy());
                  item.discard();
               }
            }
         }

         ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(tag.getString("Home")));
         ServerLevel level = player.server.getLevel(key);
         if (level == null) {
            EndArena.returnHome(player);
         } else {
            Vec3 home = new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
            level.getChunkAt(BlockPos.containing(home));

            for (int up = 0; up < 5 && !level.noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(home)); up++) {
               home = home.add(0.0, 1.0, 0.0);
            }

            EndArena.direct(player, level, home, tag.getFloat("Yaw"), tag.getFloat("Pitch"));
         }

         for (ItemStack stack : items) {
            if (!player.getInventory().add(stack)) {
               player.drop(stack, false);
            }
         }

         player.inventoryMenu.broadcastChanges();
         player.server.overworld().getDataStorage().save();
      }
   }

   @SubscribeEvent
   public static void toss(ItemTossEvent event) {
      if (event.getPlayer() instanceof ServerPlayer player && active(player)) {
         event.getEntity().getPersistentData().putUUID("lidar.pocketOwner", player.getUUID());
      }
   }

   @SubscribeEvent
   public static void protection(LivingAttackEvent event) {
      if (event.getEntity() instanceof ServerPlayer player && active(player)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void respawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer player && active(player)) {
         finish(player);
      }
   }
}
