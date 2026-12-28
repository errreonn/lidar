/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.horror.StoryClient;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.network.HorrorMessage;
import java.util.HashMap;
import net.minecraft.client.Minecraft;

public class CombatVisuals {
    private static final HashMap<Integer, Long> WAVES = new HashMap();

    public static void wave(HorrorMessage message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || StoryClient.won) {
            return;
        }
        PointMemory memory = LidarClient.INSTANCE.memory();
        memory.hideSource(message.id());
        double radius = Math.max(0.2, (double)Math.min(16.0f, message.height()));
        int count = (int)Math.max(100.0, radius * 95.0);
        for (int i = 0; i < count; ++i) {
            double a = (double)i * Math.PI * 2.0 / (double)count;
            double x = message.x() + Math.cos(a) * radius;
            double z = message.z() + Math.sin(a) * radius;
            double y = message.y() + Math.sin(a * 11.0) * 0.015;
            if (mc.player != null && mc.player.getEyePosition().z(x, y, z) < 0.49) continue;
            int color = 0xFF000000 | Math.max(0, Math.min(255, (int)(message.strength() * 255.0f)));
            memory.addTagged(x, y, z, color, memory.shutterSeconds(), message.id());
        }
        WAVES.put(message.id(), mc.level.getGameTime() + 8L);
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            CombatVisuals.clear();
            return;
        }
        WAVES.entrySet().removeIf(entry -> {
            if (mc.level.getGameTime() < (Long)entry.getValue()) {
                return false;
            }
            LidarClient.INSTANCE.memory().hideSource((Integer)entry.getKey());
            return true;
        });
    }

    public static void clear() {
        WAVES.keySet().forEach(LidarClient.INSTANCE.memory()::hideSource);
        WAVES.clear();
    }
}

