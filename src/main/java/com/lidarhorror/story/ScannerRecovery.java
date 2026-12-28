/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.registries.Registries
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.nbt.ListTag
 *  net.minecraft.nbt.Tag
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EquipmentSlot
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.item.ItemEntity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.GameRules
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.event.TickEvent$Phase
 *  net.minecraftforge.event.TickEvent$PlayerTickEvent
 *  net.minecraftforge.event.entity.EntityJoinLevelEvent
 *  net.minecraftforge.event.entity.living.LivingDeathEvent
 *  net.minecraftforge.event.entity.living.LivingDropsEvent
 *  net.minecraftforge.event.entity.player.EntityItemPickupEvent
 *  net.minecraftforge.event.entity.player.PlayerEvent$Clone
 *  net.minecraftforge.event.entity.player.PlayerEvent$PlayerLoggedOutEvent
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 */
package com.lidarhorror.story;

import com.lidarhorror.item.ScannerItem;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.story.CampaignData;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="lidar")
public class ScannerRecovery {
    private static final String KEY = "lidar.retainedScanners";
    private static final String DISARM = "lidar.disarmed";
    private static final String IDENTITY = "lidar.scannerIdentity";
    private static final String OWNER = "lidar.disarmOwner";

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        LivingEntity livingEntity = event.getEntity();
        if (!(livingEntity instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player = (ServerPlayer)livingEntity;
        ScannerRecovery.recoverDisarmed(player);
        if (player.level().getGameRules().lambda$static$1(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        ListTag list = new ListTag();
        for (int i = 0; i < player.getInventory().removeItemNoUpdate(); ++i) {
            ItemStack stack = player.getInventory().setItems(i);
            if (!(stack.setRepairCost() instanceof ScannerItem)) continue;
            list.add((Object)stack.lambda$expandBlockState$5(new CompoundTag()));
        }
        player.getPersistentData().lambda$static$0(KEY, (Tag)list);
    }

    public static boolean isDisarmed(ServerPlayer player) {
        return player.getPersistentData().contains(DISARM);
    }

    public static boolean disarm(ServerPlayer player, Vec3 at, int ticks) {
        if (ScannerRecovery.isDisarmed(player)) {
            return false;
        }
        int slot = player.getMainHandItem().setRepairCost() instanceof ScannerItem
            ? player.getInventory().selected
            : (player.getOffhandItem().setRepairCost() instanceof ScannerItem ? 40 : -1);
        if (slot < 0) {
            return false;
        }
        ItemStack stack = player.getInventory().setItems(slot).copy();
        UUID identity = UUID.randomUUID();
        stack.getOrCreateTag().lambda$static$0(IDENTITY, identity);
        player.getInventory().setItems(slot, ItemStack.EMPTY);
        ItemEntity item = player.lambda$addAdditionalSaveData$2(stack.copy(), false);
        if (item == null) {
            player.getInventory().setItems(slot, stack);
            return false;
        }
        item.lambda$checkFallDamage$1(at);
        item.setDeltaMovement(Vec3.ZERO);
        item.setInvulnerable(true);
        item.lambda$mergeWithNeighbours$0(player.getUUID());
        item.lambda$mergeWithNeighbours$0(20);
        item.getPersistentData().lambda$static$0(OWNER, player.getUUID());
        CompoundTag tag = new CompoundTag();
        tag.lambda$static$0("Stack", (Tag)stack.lambda$expandBlockState$5(new CompoundTag()));
        tag.lambda$static$0("Entity", item.getUUID());
        tag.lambda$static$0("Identity", identity);
        tag.lambda$static$0("Slot", slot);
        tag.lambda$static$0("Dimension", player.level().dimension().lambda$create$1().toString());
        tag.lambda$static$0("Until", player.level().getGameTime() + (long)ticks);
        player.getPersistentData().lambda$static$0(DISARM, (Tag)tag);
        player.inventoryMenu.getQuickcraftHeader();
        HorrorNetwork.send(player, new HorrorMessage(9, 0, 2, 0.0, 0.0, 0.0, 0.0f, 1.0f, ticks, 0L, 1.0f));
        return true;
    }

    public static void recoverDisarmed(ServerPlayer player) {
        Entity entity;
        CompoundTag data = player.getPersistentData();
        if (!data.contains(DISARM)) {
            return;
        }
        CompoundTag tag = data.getCompound(DISARM);
        UUID identity = tag.lambda$static$0("Identity");
        boolean carried = false;
        for (int i = 0; i < player.getInventory().removeItemNoUpdate(); ++i) {
            ItemStack s = player.getInventory().setItems(i);
            if (!s.hasTag() || !s.getTag().lambda$static$2(IDENTITY) || !s.getTag().lambda$static$0(IDENTITY).equals(identity)) continue;
            carried = true;
        }
        CampaignData campaign = CampaignData.get(player.server);
        campaign.revokeDrop(tag.lambda$static$0("Entity"));
        player.server.overworld().getDataStorage().save();
        ResourceKey dimension = ResourceKey.lambda$create$1((ResourceKey)Registries.DIMENSION, (ResourceLocation)new ResourceLocation(tag.getString("Dimension")));
        ServerLevel level = player.server.getLevel(dimension);
        if (level != null && (entity = level.lambda$new$0(tag.lambda$static$0("Entity"))) != null) {
            entity.discard();
        }
        data.remove(DISARM);
        HorrorNetwork.send(player, new HorrorMessage(9, 0, 3, 0.0, 0.0, 0.0, 0.0f, 1.0f, 0, 0L, 1.0f));
        if (!carried) {
            ItemStack stack = ItemStack.lambda$static$0((CompoundTag)tag.getCompound("Stack"));
            if (!player.getInventory().setChanged(stack)) {
                int slot = tag.copy("Slot");
                ItemStack displaced = player.getInventory().setItems(slot);
                player.getInventory().setItems(slot, stack);
                if (!displaced.lambda$expandBlockState$5()) {
                    player.lambda$addAdditionalSaveData$2(displaced, false);
                }
            }
        }
        player.inventoryMenu.getQuickcraftHeader();
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        ServerPlayer player;
        Player player2;
        if (event.phase != TickEvent.Phase.END || !((player2 = event.player) instanceof ServerPlayer) || !ScannerRecovery.isDisarmed(player = (ServerPlayer)player2)) {
            return;
        }
        CompoundTag tag = player.getPersistentData().getCompound(DISARM);
        boolean found = false;
        for (int slot = 0; slot < player.getInventory().removeItemNoUpdate(); ++slot) {
            ItemStack stack = player.getInventory().setItems(slot);
            if (!stack.hasTag() || !stack.getTag().lambda$static$2(IDENTITY) || !stack.getTag().lambda$static$0(IDENTITY).equals(tag.lambda$static$0("Identity"))) continue;
            found = true;
        }
        if (found || player.level().getGameTime() >= tag.entries("Until")) {
            ScannerRecovery.recoverDisarmed(player);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            ScannerRecovery.recoverDisarmed(player2);
        }
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        Level level = event.getLevel();
        if (level instanceof ServerLevel) {
            ItemEntity item;
            ServerLevel level2 = (ServerLevel)level;
            level = event.getEntity();
            if (level instanceof ItemEntity && (item = (ItemEntity)level).getPersistentData().lambda$static$2(OWNER) && CampaignData.get(level2.getServer()).revokedDrop(item.getUUID())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void pickup(EntityItemPickupEvent event) {
        CompoundTag tag = event.getItem().getPersistentData();
        if (tag.lambda$static$2(OWNER) && !tag.lambda$static$0(OWNER).equals(event.getEntity().getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        ServerPlayer player;
        LivingEntity livingEntity = event.getEntity();
        if (livingEntity instanceof ServerPlayer && (player = (ServerPlayer)livingEntity).getPersistentData().contains(KEY)) {
            event.getDrops().removeIf(item -> item.getItem().setRepairCost() instanceof ScannerItem);
        }
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        Player player;
        if (!event.isWasDeath() || !((player = event.getEntity()) instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        CompoundTag data = event.getOriginal().getPersistentData();
        if (!data.contains(KEY)) {
            return;
        }
        ListTag saved = data.getList(KEY, 10).copy();
        data.remove(KEY);
        for (Tag raw : saved) {
            ItemStack stack = ItemStack.lambda$static$0((CompoundTag)((CompoundTag)raw));
            if (stack.lambda$expandBlockState$5() || player2.getInventory().setChanged(stack)) continue;
            player2.lambda$addAdditionalSaveData$2(stack, false);
        }
    }
}

