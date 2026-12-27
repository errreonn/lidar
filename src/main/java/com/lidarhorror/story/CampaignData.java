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

public class CampaignData extends SavedData {
   public static final float BOSS_HEALTH = 3000.0F;
   private final Map<UUID, CampaignData.Journey> players = new HashMap<>();
   private final Set<UUID> revokedDrops = new HashSet<>();
   private int nextArena;
   private int forcedDay;

   public static CampaignData get(MinecraftServer server) {
      return (CampaignData)server.overworld().getDataStorage().computeIfAbsent(CampaignData::load, CampaignData::new, "lidar_campaign");
   }

   public CampaignData.Journey player(UUID id) {
      return this.players.computeIfAbsent(id, ignored -> {
         this.setDirty();
         return new CampaignData.Journey();
      });
   }

   public int reserve(UUID owner) {
      CampaignData.Journey p = this.player(owner);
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
      data.nextArena = Math.max(0, tag.getInt("NextArena"));
      data.forcedDay = tag.getInt("DayOverride");

      for (Tag raw : tag.getList("RevokedDrops", 8)) {
         try {
            data.revokedDrops.add(UUID.fromString(raw.getAsString()));
         } catch (IllegalArgumentException var5) {
         }
      }

      for (Tag raw : tag.getList("Players", 10)) {
         CompoundTag t = (CompoundTag)raw;
         if (t.hasUUID("Owner")) {
            data.players.put(t.getUUID("Owner"), CampaignData.Journey.load(t));
         }
      }

      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putInt("NextArena", this.nextArena);
      tag.putInt("DayOverride", this.forcedDay);
      ListTag list = new ListTag();
      this.players.forEach((id, j) -> list.add(j.save(id)));
      tag.put("Players", list);
      ListTag revoked = new ListTag();
      this.revokedDrops.forEach(id -> revoked.add(StringTag.valueOf(id.toString())));
      tag.put("RevokedDrops", revoked);
      return tag;
   }

   public static final class Journey {
      public int arena = -1;
      public int wards;
      public int gate;
      public float health = 3000.0F;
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
         t.putUUID("Owner", owner);
         t.putInt("Arena", this.arena);
         t.putInt("Wards", this.wards);
         t.putInt("Gate", this.gate);
         t.putFloat("Health", this.health);
         t.putFloat("BossMaxHealth", 3000.0F);
         t.putBoolean("Won", this.won);
         t.putBoolean("Fighting", this.fighting);
         t.putBoolean("DeathPending", this.deathPending);
         t.putBoolean("InChamber", this.inChamber);
         t.putLong("Fall", this.fallStarted);
         t.put("Pocket", this.pocket.copy());
         return t;
      }

      static CampaignData.Journey load(CompoundTag t) {
         CampaignData.Journey j = new CampaignData.Journey();
         j.arena = t.getInt("Arena");
         j.wards = t.getInt("Wards") & 15;
         j.gate = Math.max(0, Math.min(4, t.getInt("Gate")));
         float oldMaximum = t.contains("BossMaxHealth") ? t.getFloat("BossMaxHealth") : 500.0F;
         j.health = Math.max(0.0F, Math.min(3000.0F, t.getFloat("Health") * 3000.0F / Math.max(1.0F, oldMaximum)));
         j.won = t.getBoolean("Won");
         j.fighting = t.getBoolean("Fighting");
         j.deathPending = t.getBoolean("DeathPending");
         j.inChamber = t.getBoolean("InChamber");
         j.fallStarted = t.contains("Fall") ? t.getLong("Fall") : -1L;
         j.pocket = t.getCompound("Pocket");
         return j;
      }
   }
}
