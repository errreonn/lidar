package com.lidarhorror.fabric;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

final class PhantomFigures {
    private record Figure(Vec3 position, int color, int ticks) {}

    private static final Map<UUID, Figure> ACTIVE = new HashMap<>();

    private PhantomFigures() {}

    static void behind(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        spawn(player, player.position().subtract(look.x * 5, 0, look.z * 5), 0xCC1111);
    }

    static void falseAlly(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        spawn(player, player.position().add(look.x * 9 - look.z * 3, 0,
                look.z * 9 + look.x * 3), 0xDDEEFF);
    }

    static void hit(ServerPlayer player) {
        player.connection.send(new ClientboundHurtAnimationPacket(
                player.getId(), player.getRandom().nextFloat() * 360));
    }

    static void clear() {
        ACTIVE.clear();
    }

    static void tick(ServerPlayer player) {
        Figure figure = ACTIVE.get(player.getUUID());
        if (figure == null) return;
        if (figure.ticks() <= 0 || player.position().distanceTo(figure.position()) < 3) {
            ACTIVE.remove(player.getUUID());
            return;
        }
        ACTIVE.put(player.getUUID(), new Figure(figure.position(), figure.color(), figure.ticks() - 1));
        if (figure.ticks() % 4 != 0) return;
        var random = player.getRandom();
        var dust = new DustParticleOptions(figure.color(), 0.6F);
        for (int i = 0; i < 32; i++) {
            double y = random.nextDouble() * 2.2;
            double width = y > 1.75 ? 0.18 : y > 0.8 ? 0.32 : 0.16;
            Vec3 pos = figure.position().add(
                    (random.nextDouble() - 0.5) * 2 * width, y,
                    (random.nextDouble() - 0.5) * 2 * width);
            player.serverLevel().sendParticles(player, dust, true, true,
                    pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        }
    }

    private static void spawn(ServerPlayer player, Vec3 position, int color) {
        ACTIVE.put(player.getUUID(), new Figure(position, color, 60));
    }
}
