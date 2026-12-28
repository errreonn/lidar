/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ClientLevel
 */
package com.lidarhorror.client.horror;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.horror.Manifestation;
import com.lidarhorror.horror.ManifestationForm;
import com.lidarhorror.network.HorrorMessage;
import com.lidarhorror.network.SharedManifestationMessage;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

public class SharedPresence {
    private static final Map<Integer, Observed> ACTIVE = new LinkedHashMap<Integer, Observed>();
    private static final Set<Integer> KNOWN = new HashSet<Integer>();
    private static final Map<Integer, Integer> COLORS = new HashMap<Integer, Integer>();

    public static void receive(SharedManifestationMessage message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || message.dimension() != mc.level.dimension() || message.owner().equals(mc.player.getUUID())) {
            return;
        }
        HorrorMessage visual = message.visual();
        if (visual.action() == 1) {
            Observed old = ACTIVE.get(visual.id());
            if (old != null && old.owner.equals(message.owner())) {
                ACTIVE.remove(visual.id());
            }
            return;
        }
        Manifestation form = visual.form();
        KNOWN.add(form.id());
        COLORS.put(form.id(), message.color());
        LidarClient.INSTANCE.memory().sourceSeverity(form.id(), form.form() == ManifestationForm.BARRIER ? 2 : 3);
        ACTIVE.put(form.id(), new Observed(message.owner(), form, message.color(), mc.level.getGameTime() + (long)form.durationTicks()));
    }

    public static void tick() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            ACTIVE.values().removeIf(entry -> entry.until <= level.getGameTime());
        }
    }

    public static List<Manifestation> visible() {
        return ACTIVE.values().stream().map(Observed::form).toList();
    }

    public static boolean hasManifestations() {
        return !ACTIVE.isEmpty();
    }

    public static boolean knows(int source) {
        return KNOWN.contains(source);
    }

    public static int color(int source) {
        return COLORS.getOrDefault(source, -16776961);
    }

    public static void clear() {
        ACTIVE.clear();
        KNOWN.clear();
        COLORS.clear();
    }

    private record Observed(UUID owner, Manifestation form, int color, long until) {
    }
}

