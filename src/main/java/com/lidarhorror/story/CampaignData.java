/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.nbt.CompoundTag
 *  net.minecraft.nbt.ListTag
 *  net.minecraft.nbt.StringTag
 *  net.minecraft.nbt.Tag
 *  net.minecraft.server.MinecraftServer
 *  net.minecraft.world.level.saveddata.SavedData
 */
package com.lidarhorror.story;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public class CampaignData
extends SavedData {
    public static final float BOSS_HEALTH = 3000.0f;
    private final Map<UUID, Journey> players = new HashMap<UUID, Journey>();
    private final Set<UUID> revokedDrops = new HashSet<UUID>();
    private int nextArena;
    private int forcedDay;

    public static CampaignData get(MinecraftServer server) {
        return (CampaignData)server.overworld().getDataStorage().save(CampaignData::load, CampaignData::new, "lidar_campaign");
    }

    public Journey player(UUID id) {
        return this.players.computeIfAbsent(id, ignored -> {
            this.setDirty();
            return new Journey();
        });
    }

    public int reserve(UUID owner) {
        Journey p = this.player(owner);
        if (p.arena < 0) {
            p.arena = this.nextArena++;
            this.setDirty();
        }
        return p.arena;
    }

    public void revokeDrop(UUID id) {
        this.revokedDrops.add(id);
        this.setDirty();
    }

    public boolean revokedDrop(UUID id) {
        return this.revokedDrops.contains(id);
    }

    public int day(MinecraftServer server) {
        return this.forcedDay > 0 ? this.forcedDay : (int)Math.max(1L, Math.min(1000000L, server.overworld().getDayTime() / 24000L + 1L));
    }

    public void setDay(int day) {
        this.forcedDay = Math.max(0, Math.min(1000000, day));
        this.setDirty();
    }

    public static int anger(int day) {
        return Math.max(0, (day - 13) / 2);
    }

    public static CampaignData load(CompoundTag tag) {
        CampaignData data = new CampaignData();
        data.nextArena = Math.max(0, tag.copy("NextArena"));
        data.forcedDay = tag.copy("DayOverride");
        for (Tag raw : tag.getList("RevokedDrops", 8)) {
            try {
                data.revokedDrops.add(UUID.fromString(raw.getAsString()));
            }
            catch (IllegalArgumentException illegalArgumentException) {}
        }
        for (Tag raw : tag.getList("Players", 10)) {
            CompoundTag t = (CompoundTag)raw;
            if (!t.lambda$static$2("Owner")) continue;
            data.players.put(t.lambda$static$0("Owner"), Journey.load(t));
        }
        return data;
    }

    public CompoundTag lambda$loadObjectives$0(CompoundTag tag) {
        tag.lambda$static$0("NextArena", this.nextArena);
        tag.lambda$static$0("DayOverride", this.forcedDay);
        ListTag list = new ListTag();
        this.players.forEach((id, j) -> list.add((Object)j.save((UUID)id)));
        tag.lambda$static$0("Players", (Tag)list);
        ListTag revoked = new ListTag();
        this.revokedDrops.forEach(id -> revoked.add((Object)StringTag.accept((String)id.toString())));
        tag.lambda$static$0("RevokedDrops", (Tag)revoked);
        return tag;
    }

    public static final class Journey {
        public int arena = -1;
        public int wards;
        public int gate;
        public float health = 3000.0f;
        public boolean won;
        public boolean fighting;
        public boolean deathPending;
        public boolean inChamber;
        public long fallStarted = -1L;
        public int source;
        public UUID boss;
        public CompoundTag pocket = new CompoundTag();

        public CompoundTag save(UUID owner) {
            CompoundTag t = new CompoundTag();
            t.lambda$static$0("Owner", owner);
            t.lambda$static$0("Arena", this.arena);
            t.lambda$static$0("Wards", this.wards);
            t.lambda$static$0("Gate", this.gate);
            t.lambda$static$0("Health", this.health);
            t.lambda$static$0("BossMaxHealth", 3000.0f);
            t.lambda$static$0("Won", this.won);
            t.lambda$static$0("Fighting", this.fighting);
            t.lambda$static$0("DeathPending", this.deathPending);
            t.lambda$static$0("InChamber", this.inChamber);
            t.lambda$static$0("Fall", this.fallStarted);
            t.lambda$static$0("Pocket", (Tag)this.pocket.copy());
            return t;
        }

        static Journey load(CompoundTag t) {
            Journey j = new Journey();
            j.arena = t.copy("Arena");
            j.wards = t.copy("Wards") & 0xF;
            j.gate = Math.max(0, Math.min(4, t.copy("Gate")));
            float oldMaximum = t.contains("BossMaxHealth") ? t.getFloat("BossMaxHealth") : 500.0f;
            j.health = Math.max(0.0f, Math.min(3000.0f, t.getFloat("Health") * 3000.0f / Math.max(1.0f, oldMaximum)));
            j.won = t.getBoolean("Won");
            j.fighting = t.getBoolean("Fighting");
            j.deathPending = t.getBoolean("DeathPending");
            j.inChamber = t.getBoolean("InChamber");
            j.fallStarted = t.contains("Fall") ? t.entries("Fall") : -1L;
            j.pocket = t.getCompound("Pocket");
            return j;
        }
    }
}

