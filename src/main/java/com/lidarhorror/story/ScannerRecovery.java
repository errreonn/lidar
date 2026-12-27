package com.lidarhorror.story;

import com.lidarhorror.item.ScannerItem;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "lidar"
)
public class ScannerRecovery {
   private static final String KEY = "lidar.retainedScanners";
   private static final String DISARM = "lidar.disarmed";
   private static final String IDENTITY = "lidar.scannerIdentity";
   private static final String OWNER = "lidar.disarmOwner";

   @SubscribeEvent
   public static void death(LivingDeathEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         recoverDisarmed(player);
         if (!player.m_9236_().m_46469_().m_46207_(GameRules.f_46133_)) {
            ListTag list = new ListTag();

            for (int i = 0; i < player.m_150109_().m_6643_(); i++) {
               ItemStack stack = player.m_150109_().m_8020_(i);
               if (stack.m_41720_() instanceof ScannerItem) {
                  list.add(stack.m_41739_(new CompoundTag()));
               }
            }

            player.getPersistentData().m_128365_("lidar.retainedScanners", list);
         }
      }
   }

   public static boolean isDisarmed(ServerPlayer player) {
      return player.getPersistentData().m_128441_("lidar.disarmed");
   }

   public static boolean disarm(ServerPlayer player, Vec3 at, int ticks) {
      if (isDisarmed(player)) {
         return false;
      } else {
         int slot = player.m_21205_().m_41720_() instanceof ScannerItem
            ? player.m_150109_().f_35977_
            : (player.m_21206_().m_41720_() instanceof ScannerItem ? 40 : (player.m_6844_(EquipmentSlot.HEAD).m_41720_() instanceof ScannerItem ? 39 : -1));
         if (slot < 0) {
            return false;
         } else {
            ItemStack stack = player.m_150109_().m_8020_(slot).m_41777_();
            UUID identity = UUID.randomUUID();
            stack.m_41784_().m_128362_("lidar.scannerIdentity", identity);
            player.m_150109_().m_6836_(slot, ItemStack.f_41583_);
            ItemEntity item = player.m_36176_(stack.m_41777_(), false);
            if (item == null) {
               player.m_150109_().m_6836_(slot, stack);
               return false;
            } else {
               item.m_146884_(at);
               item.m_20256_(Vec3.f_82478_);
               item.m_20331_(true);
               item.m_266426_(player.m_20148_());
               item.m_32010_(20);
               item.getPersistentData().m_128362_("lidar.disarmOwner", player.m_20148_());
               CompoundTag tag = new CompoundTag();
               tag.m_128365_("Stack", stack.m_41739_(new CompoundTag()));
               tag.m_128362_("Entity", item.m_20148_());
               tag.m_128362_("Identity", identity);
               tag.m_128405_("Slot", slot);
               tag.m_128359_("Dimension", player.m_9236_().m_46472_().m_135782_().toString());
               tag.m_128356_("Until", player.m_9236_().m_46467_() + ticks);
               player.getPersistentData().m_128365_("lidar.disarmed", tag);
               player.f_36095_.m_38946_();
               HorrorNetwork.send(player, new HorrorMessage(9, 0, 2, 0.0, 0.0, 0.0, 0.0F, 1.0F, ticks, 0L, 1.0F));
               return true;
            }
         }
      }
   }

   public static void recoverDisarmed(ServerPlayer player) {
      CompoundTag data = player.getPersistentData();
      if (data.m_128441_("lidar.disarmed")) {
         CompoundTag tag = data.m_128469_("lidar.disarmed");
         UUID identity = tag.m_128342_("Identity");
         boolean carried = false;

         for (int i = 0; i < player.m_150109_().m_6643_(); i++) {
            ItemStack s = player.m_150109_().m_8020_(i);
            if (s.m_41782_() && s.m_41783_().m_128403_("lidar.scannerIdentity") && s.m_41783_().m_128342_("lidar.scannerIdentity").equals(identity)) {
               carried = true;
            }
         }

         CampaignData campaign = CampaignData.get(player.f_8924_);
         campaign.revokeDrop(tag.m_128342_("Entity"));
         player.f_8924_.m_129783_().m_8895_().m_78151_();
         ResourceKey<Level> dimension = ResourceKey.m_135785_(Registries.f_256858_, new ResourceLocation(tag.m_128461_("Dimension")));
         ServerLevel level = player.f_8924_.m_129880_(dimension);
         if (level != null) {
            Entity entity = level.m_8791_(tag.m_128342_("Entity"));
            if (entity != null) {
               entity.m_146870_();
            }
         }

         data.m_128473_("lidar.disarmed");
         HorrorNetwork.send(player, new HorrorMessage(9, 0, 3, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, 0L, 1.0F));
         if (!carried) {
            ItemStack stack = ItemStack.m_41712_(tag.m_128469_("Stack"));
            if (!player.m_150109_().m_36054_(stack)) {
               int slot = tag.m_128451_("Slot");
               ItemStack displaced = player.m_150109_().m_8020_(slot);
               player.m_150109_().m_6836_(slot, stack);
               if (!displaced.m_41619_()) {
                  player.m_36176_(displaced, false);
               }
            }
         }

         player.f_36095_.m_38946_();
      }
   }

   @SubscribeEvent
   public static void tick(PlayerTickEvent event) {
      if (event.phase == Phase.END && event.player instanceof ServerPlayer player && isDisarmed(player)) {
         CompoundTag tag = player.getPersistentData().m_128469_("lidar.disarmed");
         boolean found = false;

         for (int slot = 0; slot < player.m_150109_().m_6643_(); slot++) {
            ItemStack stack = player.m_150109_().m_8020_(slot);
            if (stack.m_41782_()
               && stack.m_41783_().m_128403_("lidar.scannerIdentity")
               && stack.m_41783_().m_128342_("lidar.scannerIdentity").equals(tag.m_128342_("Identity"))) {
               found = true;
            }
         }

         if (found || player.m_9236_().m_46467_() >= tag.m_128454_("Until")) {
            recoverDisarmed(player);
         }
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         recoverDisarmed(player);
      }
   }

   @SubscribeEvent
   public static void join(EntityJoinLevelEvent event) {
      if (event.getLevel() instanceof ServerLevel level
         && event.getEntity() instanceof ItemEntity item
         && item.getPersistentData().m_128403_("lidar.disarmOwner")
         && CampaignData.get(level.m_7654_()).revokedDrop(item.m_20148_())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void pickup(EntityItemPickupEvent event) {
      CompoundTag tag = event.getItem().getPersistentData();
      if (tag.m_128403_("lidar.disarmOwner") && !tag.m_128342_("lidar.disarmOwner").equals(event.getEntity().m_20148_())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void drops(LivingDropsEvent event) {
      if (event.getEntity() instanceof ServerPlayer player && player.getPersistentData().m_128441_("lidar.retainedScanners")) {
         event.getDrops().removeIf(item -> item.m_32055_().m_41720_() instanceof ScannerItem);
      }
   }

   @SubscribeEvent
   public static void clone(Clone event) {
      if (event.isWasDeath() && event.getEntity() instanceof ServerPlayer player) {
         CompoundTag data = event.getOriginal().getPersistentData();
         if (data.m_128441_("lidar.retainedScanners")) {
            ListTag saved = data.m_128437_("lidar.retainedScanners", 10).m_6426_();
            data.m_128473_("lidar.retainedScanners");

            for (Tag raw : saved) {
               ItemStack stack = ItemStack.m_41712_((CompoundTag)raw);
               if (!stack.m_41619_() && !player.m_150109_().m_36054_(stack)) {
                  player.m_36176_(stack, false);
               }
            }
         }
      }
   }
}
