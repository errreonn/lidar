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
         if (!player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            ListTag list = new ListTag();

            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
               ItemStack stack = player.getInventory().getItem(i);
               if (stack.getItem() instanceof ScannerItem) {
                  list.add(stack.save(new CompoundTag()));
               }
            }

            player.getPersistentData().put("lidar.retainedScanners", list);
         }
      }
   }

   public static boolean isDisarmed(ServerPlayer player) {
      return player.getPersistentData().contains("lidar.disarmed");
   }

   public static boolean disarm(ServerPlayer player, Vec3 at, int ticks) {
      if (isDisarmed(player)) {
         return false;
      } else {
         int slot = player.getMainHandItem().getItem() instanceof ScannerItem
            ? player.getInventory().selected
            : (player.getOffhandItem().getItem() instanceof ScannerItem ? 40 : (player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof ScannerItem ? 39 : -1));
         if (slot < 0) {
            return false;
         } else {
            ItemStack stack = player.getInventory().getItem(slot).copy();
            UUID identity = UUID.randomUUID();
            stack.getOrCreateTag().putUUID("lidar.scannerIdentity", identity);
            player.getInventory().setItem(slot, ItemStack.EMPTY);
            ItemEntity item = player.drop(stack.copy(), false);
            if (item == null) {
               player.getInventory().setItem(slot, stack);
               return false;
            } else {
               item.setPos(at);
               item.setDeltaMovement(Vec3.ZERO);
               item.setInvulnerable(true);
               item.setTarget(player.getUUID());
               item.setPickUpDelay(20);
               item.getPersistentData().putUUID("lidar.disarmOwner", player.getUUID());
               CompoundTag tag = new CompoundTag();
               tag.put("Stack", stack.save(new CompoundTag()));
               tag.putUUID("Entity", item.getUUID());
               tag.putUUID("Identity", identity);
               tag.putInt("Slot", slot);
               tag.putString("Dimension", player.level().dimension().location().toString());
               tag.putLong("Until", player.level().getGameTime() + ticks);
               player.getPersistentData().put("lidar.disarmed", tag);
               player.inventoryMenu.broadcastChanges();
               HorrorNetwork.send(player, new HorrorMessage(9, 0, 2, 0.0, 0.0, 0.0, 0.0F, 1.0F, ticks, 0L, 1.0F));
               return true;
            }
         }
      }
   }

   public static void recoverDisarmed(ServerPlayer player) {
      CompoundTag data = player.getPersistentData();
      if (data.contains("lidar.disarmed")) {
         CompoundTag tag = data.getCompound("lidar.disarmed");
         UUID identity = tag.getUUID("Identity");
         boolean carried = false;

         for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.hasTag() && s.getTag().hasUUID("lidar.scannerIdentity") && s.getTag().getUUID("lidar.scannerIdentity").equals(identity)) {
               carried = true;
            }
         }

         CampaignData campaign = CampaignData.get(player.server);
         campaign.revokeDrop(tag.getUUID("Entity"));
         player.server.overworld().getDataStorage().save();
         ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(tag.getString("Dimension")));
         ServerLevel level = player.server.getLevel(dimension);
         if (level != null) {
            Entity entity = level.getEntity(tag.getUUID("Entity"));
            if (entity != null) {
               entity.discard();
            }
         }

         data.remove("lidar.disarmed");
         HorrorNetwork.send(player, new HorrorMessage(9, 0, 3, 0.0, 0.0, 0.0, 0.0F, 1.0F, 0, 0L, 1.0F));
         if (!carried) {
            ItemStack stack = ItemStack.of(tag.getCompound("Stack"));
            if (!player.getInventory().add(stack)) {
               int slot = tag.getInt("Slot");
               ItemStack displaced = player.getInventory().getItem(slot);
               player.getInventory().setItem(slot, stack);
               if (!displaced.isEmpty()) {
                  player.drop(displaced, false);
               }
            }
         }

         player.inventoryMenu.broadcastChanges();
      }
   }

   @SubscribeEvent
   public static void tick(PlayerTickEvent event) {
      if (event.phase == Phase.END && event.player instanceof ServerPlayer player && isDisarmed(player)) {
         CompoundTag tag = player.getPersistentData().getCompound("lidar.disarmed");
         boolean found = false;

         for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.hasTag()
               && stack.getTag().hasUUID("lidar.scannerIdentity")
               && stack.getTag().getUUID("lidar.scannerIdentity").equals(tag.getUUID("Identity"))) {
               found = true;
            }
         }

         if (found || player.level().getGameTime() >= tag.getLong("Until")) {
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
         && item.getPersistentData().hasUUID("lidar.disarmOwner")
         && CampaignData.get(level.getServer()).revokedDrop(item.getUUID())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void pickup(EntityItemPickupEvent event) {
      CompoundTag tag = event.getItem().getPersistentData();
      if (tag.hasUUID("lidar.disarmOwner") && !tag.getUUID("lidar.disarmOwner").equals(event.getEntity().getUUID())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void drops(LivingDropsEvent event) {
      if (event.getEntity() instanceof ServerPlayer player && player.getPersistentData().contains("lidar.retainedScanners")) {
         event.getDrops().removeIf(item -> item.getItem().getItem() instanceof ScannerItem);
      }
   }

   @SubscribeEvent
   public static void clone(Clone event) {
      if (event.isWasDeath() && event.getEntity() instanceof ServerPlayer player) {
         CompoundTag data = event.getOriginal().getPersistentData();
         if (data.contains("lidar.retainedScanners")) {
            ListTag saved = data.getList("lidar.retainedScanners", 10).copy();
            data.remove("lidar.retainedScanners");

            for (Tag raw : saved) {
               ItemStack stack = ItemStack.of((CompoundTag)raw);
               if (!stack.isEmpty() && !player.getInventory().add(stack)) {
                  player.drop(stack, false);
               }
            }
         }
      }
   }
}
