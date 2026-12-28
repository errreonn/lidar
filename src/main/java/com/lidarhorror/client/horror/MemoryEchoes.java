/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Position
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.horror.AnomalyFaceColors;
import com.lidarhorror.client.memory.PointMemory;
import com.lidarhorror.horror.AnomalyPlacement;
import com.lidarhorror.horror.EchoPlacement;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.horror.shape.AnomalyGeometry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class MemoryEchoes {
    public static Result emit(PointMemory memory, Manifestation form, Vec3 player, int copies) {
        int historySize = memory.size();
        ClientLevel level = Minecraft.getInstance().level;
        if (historySize == 0 || level == null) {
            return new Result(0, 0, List.of(), List.of());
        }
        boolean reference = LidarClient.INSTANCE.upgrades().perception() == 3 && AnomalyFaceColors.available();
        AnomalyGeometry.Mesh mesh = AnomalyGeometry.build(form.form(), form.meshHeight(), form.seed(), 0.0f, reference);
        Random random = new Random(form.seed());
        ArrayList<Vec3> anchors = new ArrayList<Vec3>();
        ArrayList<Manifestation> placements = new ArrayList<Manifestation>();
        ArrayList<PointMemory.Mask> groups = new ArrayList<PointMemory.Mask>();
        HashMap<FloorKey, Optional> floors = new HashMap<FloorKey, Optional>();
        int added = 0;
        int completed = 0;
        for (int copy = 0; copy < copies; ++copy) {
            double targetX = form.x();
            double targetZ = form.z();
            if (copies > 1) {
                double angle = (double)copy * 2.39996323 + random.nextDouble() * 0.4;
                double radius = 4 + copy % 5 * 3;
                targetX = player.x + Math.cos(angle) * radius;
                targetZ = player.z + Math.sin(angle) * radius;
            }
            AnomalyPlacement.Spot spot = null;
            double best = Double.POSITIVE_INFINITY;
            for (int attempt = 0; attempt < 128; ++attempt) {
                Vec3 recorded;
                FloorKey key;
                AnomalyPlacement.Spot candidate;
                double score;
                int index = random.nextInt(historySize);
                int slot = memory.slotFromOldest(index);
                if ((memory.color(slot) & 0xFF) == 0 || memory.source(slot) != 0) continue;
                double x = memory.x(slot);
                double z = memory.z(slot);
                double dy = Math.abs(memory.y(slot) - player.y);
                double distance = (x - player.x) * (x - player.x) + (z - player.z) * (z - player.z);
                if (distance < 9.0 || distance > 1024.0 || dy > 8.0 || (score = (x - targetX) * (x - targetX) + (z - targetZ) * (z - targetZ) + (double)index * 6.0 / (double)historySize) >= best || (candidate = (AnomalyPlacement.Spot)floors.computeIfAbsent(key = new FloorKey(BlockPos.lambda$static$0((Position)(recorded = new Vec3(x, memory.y(slot), z))), recorded.y), ignored -> Optional.ofNullable(EchoPlacement.find((Level)level, recorded))).orElse(null)) == null) continue;
                boolean occupied = false;
                for (Vec3 prior : anchors) {
                    if (!(prior.lengthSqr(candidate.feet()) < 1.5)) continue;
                    occupied = true;
                    break;
                }
                if (occupied || !((score += Math.abs(candidate.feet().y - recorded.y) * 0.5) < best)) continue;
                best = score;
                spot = candidate;
            }
            if (spot == null) continue;
            Vec3 anchor = spot.feet();
            anchors.add(anchor);
            double yaw = Math.toRadians(form.yaw()) + (copies > 1 ? random.nextDouble() * Math.PI * 2.0 : 0.0);
            double cos = Math.cos(yaw);
            double sin = Math.sin(yaw);
            Manifestation placed = new Manifestation(form.id(), form.form(), anchor.x, anchor.y, anchor.z, (float)Math.toDegrees(yaw), form.form().fullBody() ? spot.height() : form.height(), form.durationTicks(), form.seed(), form.density());
            int first = memory.size();
            int targetCount = form.form() == ManifestationForm.FRACTURE ? 48 : 2500;
            int points = 0;
            for (int attempt = 0; attempt < targetCount * 24 && points < targetCount; ++attempt) {
                AnomalyGeometry.Point p = mesh.sample(random);
                double y = p.y() + placed.modelOffsetY();
                if (form.form().fullBody() && (y < 0.0 || y > (double)placed.height())) continue;
                int color = reference ? AnomalyFaceColors.sample(mesh.face(), p, -16776961) : -16776961;
                memory.addTagged(anchor.x + cos * p.x() - sin * p.z(), anchor.y + y, anchor.z + sin * p.x() + cos * p.z(), color, memory.shutterSeconds(), form.id());
                ++points;
            }
            if (points > 0) {
                ++completed;
                placements.add(placed);
                groups.add(memory.sourceSince(form.id(), first));
            }
            added += points;
        }
        return new Result(completed, added, List.copyOf(placements), List.copyOf(groups));
    }

    public record Result(int copies, int points, List<Manifestation> placements, List<PointMemory.Mask> groups) {
    }

    private record FloorKey(BlockPos cell, double sampledY) {
    }
}

