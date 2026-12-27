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
   public static final ResourceKey<Level> LEVEL = ResourceKey.m_135785_(Registries.f_256858_, new ResourceLocation("lidar", "interstice"));
   private static final String ITEM_OWNER = "lidar.pocketOwner";

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player && active(player)) {
         CampaignData data = CampaignData.get(player.f_8924_);
         CompoundTag tag = data.player(player.m_20148_()).pocket;
         tag.m_128405_("Full", InteractionHistory.get(player).fullScans);
         tag.m_128405_("Source", EntityDirector.nextSource());
         tag.m_128379_("Overlay", false);
         data.m_77762_();
      }
   }

   private static BlockPos base(int slot) {
      return new BlockPos(100000 + slot % 1024 * 256, 80, 100000 + slot / 1024 * 512);
   }

   public static boolean active(ServerPlayer player) {
      return CampaignData.get(player.f_8924_).player(player.m_20148_()).pocket.m_128471_("Active");
   }

   public static boolean begin(ServerPlayer player, boolean rooms) {
      ServerLevel realm = player.f_8924_.m_129880_(LEVEL);
      if (realm != null && !active(player)) {
         CampaignData data = CampaignData.get(player.f_8924_);
         CampaignData.Journey story = data.player(player.m_20148_());
         int slot = data.reserve(player.m_20148_());
         CompoundTag tag = new CompoundTag();
         tag.m_128379_("Active", true);
         tag.m_128379_("Rooms", rooms);
         tag.m_128359_("Home", player.m_9236_().m_46472_().m_135782_().toString());
         tag.m_128347_("X", player.m_20185_());
         tag.m_128347_("Y", player.m_20186_());
         tag.m_128347_("Z", player.m_20189_());
         tag.m_128350_("Yaw", player.m_146908_());
         tag.m_128350_("Pitch", player.m_146909_());
         tag.m_128405_("Room", 0);
         tag.m_128405_("Correct", Math.floorMod(player.m_20148_().hashCode(), 3));
         tag.m_128405_("Segments", 12);
         tag.m_128405_("Mark", 3 + Math.floorMod(player.m_20148_().hashCode(), 4));
         tag.m_128405_("Full", InteractionHistory.get(player).fullScans);
         tag.m_128405_("Source", EntityDirector.nextSource());
         story.pocket = tag;
         data.m_77762_();
         player.f_8924_.m_129783_().m_8895_().m_78151_();
         if (rooms) {
            rooms(player, realm, slot);
         } else {
            corridor(realm, slot, 0, 12);
            walkingExit(realm, slot, tag.m_128451_("Mark"));
            tag.m_128379_("WalkingExit", true);
         }

         BlockPos at = base(slot);
         EndArena.direct(player, realm, Vec3.m_82539_(at), 0.0F, 0.0F);
         return true;
      } else {
         return false;
      }
   }

   private static void rooms(ServerPlayer player, ServerLevel realm, int slot) {
      BlockPos original = player.m_20183_();
      boolean[] template = new boolean[196];

      for (int x = -3; x <= 3; x++) {
         for (int z = -3; z <= 3; z++) {
            for (int y = 0; y < 4; y++) {
               BlockState s = player.m_9236_().m_8055_(original.m_7918_(x, y, z));
               template[((x + 3) * 7 + z + 3) * 4 + y] = !s.m_60795_() && s.m_60819_().m_76178_() && !s.m_155947_() && !(s.m_60734_() instanceof DoorBlock);
            }
         }
      }

      BlockPos origin = base(slot);

      for (int room = 0; room < 3; room++) {
         BlockPos center = origin.m_7918_(0, 0, room * 14);

         for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
               for (int y = -1; y <= 5; y++) {
                  boolean boundary = y == -1 || y == 5 || Math.abs(x) == 4 || Math.abs(z) == 4;
                  BlockState state = boundary
                     ? ((GhostBlock)(y == -1 ? ModGhostBlocks.ISLAND : ModGhostBlocks.SOLID).get()).m_49966_()
                     : Blocks.f_50016_.m_49966_();
                  if (!boundary && y >= 0 && y < 4 && Math.abs(x) > 1 && Math.abs(z) > 1 && template[((x + 3) * 7 + z + 3) * 4 + y]) {
                     state = ((GhostBlock)ModGhostBlocks.SOLID.get()).m_49966_();
                  }

                  realm.m_7731_(center.m_7918_(x, y, z), state, 2);
               }
            }
         }

         for (int exit = 0; exit < 3; exit++) {
            BlockPos pos = door(slot, room, exit);
            realm.m_7731_(pos, ((GhostBlock)ModGhostBlocks.EXIT.get()).m_49966_(), 2);
            realm.m_7731_(pos.m_7494_(), ((GhostBlock)ModGhostBlocks.GLASS.get()).m_49966_(), 2);
         }
      }
   }

   private static BlockPos door(int slot, int room, int exit) {
      BlockPos c = base(slot).m_7918_(0, 0, room * 14);
      return exit == 0 ? c.m_7918_(-4, 0, 0) : (exit == 1 ? c.m_7918_(4, 0, 0) : c.m_7918_(0, 0, 4));
   }

   private static void corridor(ServerLevel level, int slot, int from, int to) {
      BlockPos c = base(slot);

      for (int z = from * 8 - 3; z < to * 8; z++) {
         for (int x = -2; x <= 2; x++) {
            for (int y = -1; y <= 5; y++) {
               boolean wall = y == -1 || y == 5 || Math.abs(x) == 2;
               RegistryObject<GhostBlock> block = y == -1 ? ModGhostBlocks.ISLAND : ModGhostBlocks.SOLID;
               level.m_7731_(c.m_7918_(x, y, z), wall ? ((GhostBlock)block.get()).m_49966_() : Blocks.f_50016_.m_49966_(), 2);
            }
         }
      }

      for (int segment = from; segment < to; segment++) {
         level.m_7731_(c.m_7918_(2, 1, segment * 8 + 3), ((GhostBlock)ModGhostBlocks.CORE.get()).m_49966_(), 2);
         if (segment % 4 == 3) {
            for (int y = 0; y < 3; y++) {
               level.m_7731_(c.m_7918_(-2, y, segment * 8 + 2), ((GhostBlock)ModGhostBlocks.RED.get()).m_49966_(), 2);
            }
         }
      }
   }

   @SubscribeEvent
   public static void use(RightClickBlock event) {
      if (event.getEntity() instanceof ServerPlayer player && player.m_9236_().m_46472_() == LEVEL && active(player)) {
         CampaignData data = CampaignData.get(player.f_8924_);
         CampaignData.Journey story = data.player(player.m_20148_());
         CompoundTag tag = story.pocket;
         BlockPos pos = event.getPos();
         if (tag.m_128471_("Rooms")) {
            int room = tag.m_128451_("Room");
            int exit = -1;

            for (int i = 0; i < 3; i++) {
               if (door(story.arena, room, i).equals(pos)) {
                  exit = i;
               }
            }

            if (exit < 0) {
               return;
            }

            if ((room != 0 || exit != tag.m_128451_("Correct")) && tag.m_128451_("Wrong") < 5) {
               int next = room == 0 ? 1 + exit % 2 : (exit == tag.m_128451_("Correct") ? 0 : 3 - room);
               tag.m_128405_("Room", next);
               tag.m_128405_("Wrong", tag.m_128451_("Wrong") + 1);
               EndArena.direct(player, player.m_284548_(), Vec3.m_82539_(base(story.arena).m_7918_(0, 0, next * 14)), 0.0F, 0.0F);
               data.m_77762_();
            } else {
               finish(player);
            }

            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
         } else if (player.m_9236_().m_8055_(pos).m_60713_((Block)ModGhostBlocks.EXIT.get())) {
            event.setCancellationResult(InteractionResult.PASS);
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void tick(PlayerTickEvent event) {
      if (event.phase == Phase.END && event.player instanceof ServerPlayer player && active(player)) {
         CampaignData data = CampaignData.get(player.f_8924_);
         CampaignData.Journey story = data.player(player.m_20148_());
         CompoundTag tag = story.pocket;
         if (player.m_9236_().m_46472_() != LEVEL) {
            finish(player);
         } else {
            int age = tag.m_128451_("Age") + 1;
            tag.m_128405_("Age", age);
            if (age % 100 == 0) {
               data.m_77762_();
            }

            BlockPos origin = base(story.arena);
            InteractionHistory.Observation observation = InteractionHistory.get(player);
            if (tag.m_128471_("Rooms")) {
               if (!tag.m_128471_("Overlay") && observation.fullScans > tag.m_128451_("Full") && player.m_9236_().m_46467_() - observation.lastFull > 20L) {
                  tag.m_128379_("Overlay", true);
                  HorrorNetwork.send(
                     player,
                     new HorrorMessage(
                        8, tag.m_128451_("Source"), 8, player.m_20185_(), player.m_20186_(), player.m_20189_(), 0.0F, 1.0F, 240, story.arena, 1.0F
                     )
                  );
               }
            } else {
               if (!tag.m_128471_("WalkingExit")) {
                  walkingExit(player.m_284548_(), story.arena, tag.m_128451_("Mark"));
                  tag.m_128379_("WalkingExit", true);
                  data.m_77762_();
               }

               int segments = tag.m_128451_("Segments");
               int relative = player.m_146907_() - origin.m_123343_();
               if (relative > segments * 8 - 24 && segments < 40) {
                  corridor(player.m_284548_(), story.arena, segments, segments + 4);
                  tag.m_128405_("Segments", segments + 4);
               }

               if (relative > 304) {
                  EndArena.direct(player, player.m_284548_(), Vec3.m_82539_(origin.m_7918_(0, 0, 64)), 0.0F, 0.0F);
               }

               BlockPos mark = origin.m_7918_(2, 0, tag.m_128451_("Mark") * 8 + 3);
               if (player.m_20185_() > mark.m_123341_() + 0.25
                  && player.m_20185_() < mark.m_123341_() + 3
                  && Math.abs(player.m_20189_() - (mark.m_123343_() + 0.5)) < 0.7
                  && player.m_20186_() >= mark.m_123342_() - 0.2
                  && player.m_20186_() < mark.m_123342_() + 3) {
                  finish(player);
                  return;
               }
            }

            if (player.m_20186_() < origin.m_123342_() - 8 || age > 4800) {
               finish(player);
            }
         }
      }
   }

   private static void walkingExit(ServerLevel level, int slot, int mark) {
      BlockPos gate = base(slot).m_7918_(2, 0, mark * 8 + 3);

      for (int x = 0; x <= 2; x++) {
         for (int z = -1; z <= 1; z++) {
            for (int y = -1; y <= 3; y++) {
               BlockPos pos = gate.m_7918_(x, y, z);
               boolean frame = y == 3 || Math.abs(z) == 1;
               level.m_46597_(
                  pos,
                  y == -1
                     ? ((GhostBlock)ModGhostBlocks.ISLAND.get()).m_49966_()
                     : (frame ? ((GhostBlock)ModGhostBlocks.RED.get()).m_49966_() : Blocks.f_50016_.m_49966_())
               );
            }
         }
      }

      level.m_46597_(gate.m_7918_(2, 1, 0), (BlockState)((GhostBlock)ModGhostBlocks.EXIT.get()).m_49966_().m_61124_(GhostBlock.ACTIVE, true));
   }

   public static void finish(ServerPlayer player) {
      CampaignData data = CampaignData.get(player.f_8924_);
      CampaignData.Journey story = data.player(player.m_20148_());
      CompoundTag tag = story.pocket.m_6426_();
      if (tag.m_128471_("Active")) {
         story.pocket = new CompoundTag();
         data.m_77762_();
         ServerLevel region = player.f_8924_.m_129880_(LEVEL);
         ArrayList<ItemStack> items = new ArrayList<>();
         if (region != null) {
            for (ItemEntity item : region.m_45976_(ItemEntity.class, new AABB(base(story.arena)).m_82377_(50.0, 20.0, 350.0))) {
               if (item.getPersistentData().m_128403_("lidar.pocketOwner") && item.getPersistentData().m_128342_("lidar.pocketOwner").equals(player.m_20148_())
                  )
                {
                  items.add(item.m_32055_().m_41777_());
                  item.m_146870_();
               }
            }
         }

         ResourceKey<Level> key = ResourceKey.m_135785_(Registries.f_256858_, new ResourceLocation(tag.m_128461_("Home")));
         ServerLevel level = player.f_8924_.m_129880_(key);
         if (level == null) {
            EndArena.returnHome(player);
         } else {
            Vec3 home = new Vec3(tag.m_128459_("X"), tag.m_128459_("Y"), tag.m_128459_("Z"));
            level.m_46745_(BlockPos.m_274446_(home));

            for (int up = 0; up < 5 && !level.m_45756_(player, player.m_6972_(player.m_20089_()).m_20393_(home)); up++) {
               home = home.m_82520_(0.0, 1.0, 0.0);
            }

            EndArena.direct(player, level, home, tag.m_128457_("Yaw"), tag.m_128457_("Pitch"));
         }

         for (ItemStack stack : items) {
            if (!player.m_150109_().m_36054_(stack)) {
               player.m_36176_(stack, false);
            }
         }

         player.f_36095_.m_38946_();
         player.f_8924_.m_129783_().m_8895_().m_78151_();
      }
   }

   @SubscribeEvent
   public static void toss(ItemTossEvent event) {
      if (event.getPlayer() instanceof ServerPlayer player && active(player)) {
         event.getEntity().getPersistentData().m_128362_("lidar.pocketOwner", player.m_20148_());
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
