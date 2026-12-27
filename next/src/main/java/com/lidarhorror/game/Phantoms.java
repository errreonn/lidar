package com.lidarhorror.game;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Фигуры из точек, видимые только жертве, и удар без урона. */
final class Phantoms {
    private record Figure(Vec3 pos, int color, int ticks) {}

    private static final Map<UUID, Figure> ACTIVE = new HashMap<>();

    static void behind(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        spawn(p, p.position().subtract(look.x * 5, 0, look.z * 5), 0xCC1111);
    }

    /** Ложный союзник: светлый силуэт впереди сбоку. */
    static void falseAlly(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        spawn(p, p.position().add(look.x * 9 - look.z * 3, 0, look.z * 9 + look.x * 3), 0xDDEEFF);
    }

    static void hit(ServerPlayer p) {
        p.connection.send(new ClientboundHurtAnimationPacket(p.getId(), p.getRandom().nextFloat() * 360));
    }

    private static void spawn(ServerPlayer p, Vec3 pos, int color) {
        ACTIVE.put(p.getUUID(), new Figure(pos, color, 60));
    }

    static void clear() {
        ACTIVE.clear();
    }

    static void tick(ServerPlayer p) {
        Figure f = ACTIVE.get(p.getUUID());
        if (f == null) return;
        // Подошли близко или время вышло: фигура пропадает.
        if (f.ticks() <= 0 || p.position().distanceTo(f.pos()) < 3) {
            ACTIVE.remove(p.getUUID());
            return;
        }
        ACTIVE.put(p.getUUID(), new Figure(f.pos(), f.color(), f.ticks() - 1));
        if (f.ticks() % 4 != 0) return;
        var random = p.getRandom();
        var dust = new DustParticleOptions(f.color(), 0.6F);
        for (int i = 0; i < 70; i++) {
            double y = random.nextDouble() * 2.2;
            double width = y > 1.75 ? 0.18 : y > 0.8 ? 0.32 : 0.16;
            p.level().sendParticles(p, dust, true, true,
                    f.pos().x + (random.nextDouble() - 0.5) * 2 * width,
                    f.pos().y + y,
                    f.pos().z + (random.nextDouble() - 0.5) * 2 * width,
                    1, 0, 0, 0, 0);
        }
    }
}
