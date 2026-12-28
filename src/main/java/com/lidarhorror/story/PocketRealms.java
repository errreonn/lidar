/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Position
 *  net.minecraft.core.Vec3i
 *  net.minecraft.core.registries.Registries
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.server.MinecraftServer
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.InteractionResult
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.item.ItemEntity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.Block
 *  net.minecraft.world.level.block.Blocks
 *  net.minecraft.world.level.block.DoorBlock
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.block.state.properties.Property
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.event.TickEvent$Phase
 *  net.minecraftforge.event.TickEvent$PlayerTickEvent
 *  net.minecraftforge.event.entity.item.ItemTossEvent
 *  net.minecraftforge.event.entity.living.LivingAttackEvent
 *  net.minecraftforge.event.entity.player.PlayerEvent$PlayerLoggedInEvent
 *  net.minecraftforge.event.entity.player.PlayerEvent$PlayerRespawnEvent
 *  net.minecraftforge.event.entity.player.PlayerInteractEvent$RightClickBlock
 *  net.minecraftforge.eventbus.api.SubscribeEvent
 *  net.minecraftforge.fml.common.Mod$EventBusSubscriber
 *  net.minecraftforge.registries.RegistryObject
 */
package com.lidarhorror.story;

import com.lidarhorror.horror.EntityDirector;
import com.lidarhorror.horror.InteractionHistory;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.HorrorNetwork;
import com.lidarhorror.story.CampaignData;
import com.lidarhorror.story.EndArena;
import com.lidarhorror.world.GhostBlock;
import com.lidarhorror.world.ModGhostBlocks;
import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid="lidar")
public class PocketRealms {
    public static final ResourceKey<Level> LEVEL = ResourceKey.lambda$create$1((ResourceKey)Registries.DIMENSION, (ResourceLocation)new ResourceLocation("lidar", "interstice"));
    private static final String ITEM_OWNER = "lidar.pocketOwner";

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        ServerPlayer player;
        Player player2 = event.getEntity();
        if (!(player2 instanceof ServerPlayer) || !PocketRealms.active(player = (ServerPlayer)player2)) {
            return;
        }
        CampaignData data = CampaignData.get(player.server);
        CompoundTag tag = data.player((UUID)player.getUUID()).pocket;
        tag.lambda$static$0("Full", InteractionHistory.get((ServerPlayer)player).fullScans);
        tag.lambda$static$0("Source", EntityDirector.nextSource());
        tag.lambda$static$0("Overlay", false);
        data.setDirty();
    }

    private static BlockPos base(int slot) {
        return new BlockPos(100000 + slot % 1024 * 256, 80, 100000 + slot / 1024 * 512);
    }

    public static boolean active(ServerPlayer player) {
        return CampaignData.get((MinecraftServer)player.server).player((UUID)player.getUUID()).pocket.getBoolean("Active");
    }

    public static boolean begin(ServerPlayer player, boolean rooms) {
        ServerLevel realm = player.server.getLevel(LEVEL);
        if (realm == null || PocketRealms.active(player)) {
            return false;
        }
        CampaignData data = CampaignData.get(player.server);
        CampaignData.Journey story = data.player(player.getUUID());
        int slot = data.reserve(player.getUUID());
        CompoundTag tag = new CompoundTag();
        tag.lambda$static$0("Active", true);
        tag.lambda$static$0("Rooms", rooms);
        tag.lambda$static$0("Home", player.level().dimension().lambda$create$1().toString());
        tag.lambda$static$0("X", player.getX());
        tag.lambda$static$0("Y", player.getY());
        tag.lambda$static$0("Z", player.getZ());
        tag.lambda$static$0("Yaw", player.getYRot());
        tag.lambda$static$0("Pitch", player.getXRot());
        tag.lambda$static$0("Room", 0);
        tag.lambda$static$0("Correct", Math.floorMod(player.getUUID().hashCode(), 3));
        tag.lambda$static$0("Segments", 12);
        tag.lambda$static$0("Mark", 3 + Math.floorMod(player.getUUID().hashCode(), 4));
        tag.lambda$static$0("Full", InteractionHistory.get((ServerPlayer)player).fullScans);
        tag.lambda$static$0("Source", EntityDirector.nextSource());
        story.pocket = tag;
        data.setDirty();
        player.server.overworld().getDataStorage().save();
        if (rooms) {
            PocketRealms.rooms(player, realm, slot);
        } else {
            PocketRealms.corridor(realm, slot, 0, 12);
            PocketRealms.walkingExit(realm, slot, tag.copy("Mark"));
            tag.lambda$static$0("WalkingExit", true);
        }
        BlockPos at = PocketRealms.base(slot);
        EndArena.direct(player, realm, Vec3.z((Vec3i)at), 0.0f, 0.0f);
        return true;
    }

    private static void rooms(ServerPlayer player, ServerLevel realm, int slot) {
        BlockPos original = player.blockPosition();
        boolean[] template = new boolean[196];
        for (int x = -3; x <= 3; ++x) {
            for (int z = -3; z <= 3; ++z) {
                for (int y = 0; y < 4; ++y) {
                    BlockState s = player.level().getBlockState(original.distToCenterSqr(x, y, z));
                    template[((x + 3) * 7 + z + 3) * 4 + y] = !s.isSolidRender() && s.getFluidState().getFlow() && !s.hasBlockEntity() && !(s.getMenuProvider() instanceof DoorBlock);
                }
            }
        }
        BlockPos origin = PocketRealms.base(slot);
        for (int room = 0; room < 3; ++room) {
            BlockPos center = origin.distToCenterSqr(0, 0, room * 14);
            for (int x = -4; x <= 4; ++x) {
                for (int z = -4; z <= 4; ++z) {
                    for (int y = -1; y <= 5; ++y) {
                        BlockState state;
                        boolean boundary;
                        boolean bl = boundary = y == -1 || y == 5 || Math.abs(x) == 4 || Math.abs(z) == 4;
                        BlockState blockState = boundary ? ((GhostBlock)((Object)(y == -1 ? ModGhostBlocks.ISLAND : ModGhostBlocks.SOLID).get())).defaultBlockState() : (state = Blocks.AIR.defaultBlockState());
                        if (!boundary && y >= 0 && y < 4 && Math.abs(x) > 1 && Math.abs(z) > 1 && template[((x + 3) * 7 + z + 3) * 4 + y]) {
                            state = ((GhostBlock)((Object)ModGhostBlocks.SOLID.get())).defaultBlockState();
                        }
                        realm.destroyBlock(center.distToCenterSqr(x, y, z), state, 2);
                    }
                }
            }
            for (int exit = 0; exit < 3; ++exit) {
                BlockPos pos = PocketRealms.door(slot, room, exit);
                realm.destroyBlock(pos, ((GhostBlock)((Object)ModGhostBlocks.EXIT.get())).defaultBlockState(), 2);
                realm.destroyBlock(pos.above(), ((GhostBlock)((Object)ModGhostBlocks.GLASS.get())).defaultBlockState(), 2);
            }
        }
    }

    private static BlockPos door(int slot, int room, int exit) {
        BlockPos c = PocketRealms.base(slot).distToCenterSqr(0, 0, room * 14);
        return exit == 0 ? c.distToCenterSqr(-4, 0, 0) : (exit == 1 ? c.distToCenterSqr(4, 0, 0) : c.distToCenterSqr(0, 0, 4));
    }

    private static void corridor(ServerLevel level, int slot, int from, int to) {
        BlockPos c = PocketRealms.base(slot);
        for (int z = from * 8 - 3; z < to * 8; ++z) {
            for (int x = -2; x <= 2; ++x) {
                for (int y = -1; y <= 5; ++y) {
                    boolean wall = y == -1 || y == 5 || Math.abs(x) == 2;
                    RegistryObject<GhostBlock> block = y == -1 ? ModGhostBlocks.ISLAND : ModGhostBlocks.SOLID;
                    level.destroyBlock(c.distToCenterSqr(x, y, z), wall ? ((GhostBlock)((Object)block.get())).defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        for (int segment = from; segment < to; ++segment) {
            level.destroyBlock(c.distToCenterSqr(2, 1, segment * 8 + 3), ((GhostBlock)((Object)ModGhostBlocks.CORE.get())).defaultBlockState(), 2);
            if (segment % 4 != 3) continue;
            for (int y = 0; y < 3; ++y) {
                level.destroyBlock(c.distToCenterSqr(-2, y, segment * 8 + 2), ((GhostBlock)((Object)ModGhostBlocks.RED.get())).defaultBlockState(), 2);
            }
        }
    }

    @SubscribeEvent
    public static void use(PlayerInteractEvent.RightClickBlock event) {
        ServerPlayer player;
        Player player2 = event.getEntity();
        if (!(player2 instanceof ServerPlayer) || (player = (ServerPlayer)player2).level().dimension() != LEVEL || !PocketRealms.active(player)) {
            return;
        }
        CampaignData data = CampaignData.get(player.server);
        CampaignData.Journey story = data.player(player.getUUID());
        CompoundTag tag = story.pocket;
        BlockPos pos = event.getPos();
        if (tag.getBoolean("Rooms")) {
            int room = tag.copy("Room");
            int exit = -1;
            for (int i = 0; i < 3; ++i) {
                if (!PocketRealms.door(story.arena, room, i).equals((Object)pos)) continue;
                exit = i;
            }
            if (exit < 0) {
                return;
            }
            if (room == 0 && exit == tag.copy("Correct") || tag.copy("Wrong") >= 5) {
                PocketRealms.finish(player);
            } else {
                int next = room == 0 ? 1 + exit % 2 : (exit == tag.copy("Correct") ? 0 : 3 - room);
                tag.lambda$static$0("Room", next);
                tag.lambda$static$0("Wrong", tag.copy("Wrong") + 1);
                EndArena.direct(player, player.serverLevel(), Vec3.z((Vec3i)PocketRealms.base(story.arena).distToCenterSqr(0, 0, next * 14)), 0.0f, 0.0f);
                data.setDirty();
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        } else if (player.level().getBlockState(pos).lambda$getOffset$0((Block)ModGhostBlocks.EXIT.get())) {
            event.setCancellationResult(InteractionResult.PASS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        ServerPlayer player;
        Player player2;
        if (event.phase != TickEvent.Phase.END || !((player2 = event.player) instanceof ServerPlayer) || !PocketRealms.active(player = (ServerPlayer)player2)) {
            return;
        }
        CampaignData data = CampaignData.get(player.server);
        CampaignData.Journey story = data.player(player.getUUID());
        CompoundTag tag = story.pocket;
        if (player.level().dimension() != LEVEL) {
            PocketRealms.finish(player);
            return;
        }
        int age = tag.copy("Age") + 1;
        tag.lambda$static$0("Age", age);
        if (age % 100 == 0) {
            data.setDirty();
        }
        BlockPos origin = PocketRealms.base(story.arena);
        InteractionHistory.Observation observation = InteractionHistory.get(player);
        if (tag.getBoolean("Rooms")) {
            if (!tag.getBoolean("Overlay") && observation.fullScans > tag.copy("Full") && player.level().getGameTime() - observation.lastFull > 20L) {
                tag.lambda$static$0("Overlay", true);
                HorrorNetwork.send(player, new HorrorMessage(8, tag.copy("Source"), 8, player.getX(), player.getY(), player.getZ(), 0.0f, 1.0f, 240, story.arena, 1.0f));
            }
        } else {
            if (!tag.getBoolean("WalkingExit")) {
                PocketRealms.walkingExit(player.serverLevel(), story.arena, tag.copy("Mark"));
                tag.lambda$static$0("WalkingExit", true);
                data.setDirty();
            }
            int segments = tag.copy("Segments");
            int relative = player.getBlockZ() - origin.getZ();
            if (relative > segments * 8 - 24 && segments < 40) {
                PocketRealms.corridor(player.serverLevel(), story.arena, segments, segments + 4);
                tag.lambda$static$0("Segments", segments + 4);
            }
            if (relative > 304) {
                EndArena.direct(player, player.serverLevel(), Vec3.z((Vec3i)origin.distToCenterSqr(0, 0, 64)), 0.0f, 0.0f);
            }
            BlockPos mark = origin.distToCenterSqr(2, 0, tag.copy("Mark") * 8 + 3);
            if (player.getX() > (double)mark.setX() + 0.25 && player.getX() < (double)(mark.setX() + 3) && Math.abs(player.getZ() - ((double)mark.getZ() + 0.5)) < 0.7 && player.getY() >= (double)mark.getY() - 0.2 && player.getY() < (double)(mark.getY() + 3)) {
                PocketRealms.finish(player);
                return;
            }
        }
        if (player.getY() < (double)(origin.getY() - 8) || age > 4800) {
            PocketRealms.finish(player);
        }
    }

    private static void walkingExit(ServerLevel level, int slot, int mark) {
        BlockPos gate = PocketRealms.base(slot).distToCenterSqr(2, 0, mark * 8 + 3);
        for (int x = 0; x <= 2; ++x) {
            for (int z = -1; z <= 1; ++z) {
                for (int y = -1; y <= 3; ++y) {
                    boolean frame;
                    BlockPos pos = gate.distToCenterSqr(x, y, z);
                    boolean bl = frame = y == 3 || Math.abs(z) == 1;
                    level.isFluidAtPosition(pos, y == -1 ? ((GhostBlock)((Object)ModGhostBlocks.ISLAND.get())).defaultBlockState() : (frame ? ((GhostBlock)((Object)ModGhostBlocks.RED.get())).defaultBlockState() : Blocks.AIR.defaultBlockState()));
                }
            }
        }
        level.isFluidAtPosition(gate.distToCenterSqr(2, 1, 0), (BlockState)((GhostBlock)((Object)ModGhostBlocks.EXIT.get())).defaultBlockState().lambda$codec$0((Property)GhostBlock.ACTIVE, (Comparable)Boolean.valueOf(true)));
    }

    public static void finish(ServerPlayer player) {
        ResourceKey key;
        ServerLevel level;
        CampaignData data = CampaignData.get(player.server);
        CampaignData.Journey story = data.player(player.getUUID());
        CompoundTag tag = story.pocket.copy();
        if (!tag.getBoolean("Active")) {
            return;
        }
        story.pocket = new CompoundTag();
        data.setDirty();
        ServerLevel region = player.server.getLevel(LEVEL);
        ArrayList<ItemStack> items = new ArrayList<ItemStack>();
        if (region != null) {
            for (ItemEntity item : region.lambda$getNearbyEntities$1(ItemEntity.class, new AABB(PocketRealms.base(story.arena)).getYsize(50.0, 20.0, 350.0))) {
                if (!item.getPersistentData().lambda$static$2(ITEM_OWNER) || !item.getPersistentData().lambda$static$0(ITEM_OWNER).equals(player.getUUID())) continue;
                items.add(item.getItem().copy());
                item.discard();
            }
        }
        if ((level = player.server.getLevel(key = ResourceKey.lambda$create$1((ResourceKey)Registries.DIMENSION, (ResourceLocation)new ResourceLocation(tag.getString("Home"))))) == null) {
            EndArena.returnHome(player);
        } else {
            Vec3 home = new Vec3(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
            level.getChunkAt(BlockPos.lambda$static$0((Position)home));
            for (int up = 0; up < 5 && !level.lambda$findSupportingBlock$3((Entity)player, player.lambda$addAdditionalSaveData$2(player.getPose()).scale(home)); ++up) {
                home = home.lambda$static$0(0.0, 1.0, 0.0);
            }
            EndArena.direct(player, level, home, tag.getFloat("Yaw"), tag.getFloat("Pitch"));
        }
        for (ItemStack stack : items) {
            if (player.getInventory().setChanged(stack)) continue;
            player.lambda$addAdditionalSaveData$2(stack, false);
        }
        player.inventoryMenu.getQuickcraftHeader();
        player.server.overworld().getDataStorage().save();
    }

    @SubscribeEvent
    public static void toss(ItemTossEvent event) {
        ServerPlayer player;
        Player player2 = event.getPlayer();
        if (player2 instanceof ServerPlayer && PocketRealms.active(player = (ServerPlayer)player2)) {
            event.getEntity().getPersistentData().lambda$static$0(ITEM_OWNER, player.getUUID());
        }
    }

    @SubscribeEvent
    public static void protection(LivingAttackEvent event) {
        ServerPlayer player;
        LivingEntity livingEntity = event.getEntity();
        if (livingEntity instanceof ServerPlayer && PocketRealms.active(player = (ServerPlayer)livingEntity)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        ServerPlayer player;
        Player player2 = event.getEntity();
        if (player2 instanceof ServerPlayer && PocketRealms.active(player = (ServerPlayer)player2)) {
            PocketRealms.finish(player);
        }
    }
}

