package com.lidarhorror.forge;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ScannerItem extends Item {
    public ScannerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            GameController.scan(serverPlayer, player.isShiftKeyDown());
        }
        return InteractionResult.SUCCESS;
    }

    static void renderScan(ServerPlayer player, boolean full) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 direction = player.getLookAngle();
        double distance = full ? 96.0 : 32.0;
        int points = full ? 96 : 32;
        for (int i = 1; i <= points; i++) {
            double t = distance * i / points;
            level.sendParticles(ParticleTypes.END_ROD,
                    eye.x + direction.x * t, eye.y + direction.y * t, eye.z + direction.z * t,
                    1, 0, 0, 0, 0);
        }
    }
}
