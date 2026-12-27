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
      return (CampaignData)server.m_129783_().m_8895_().m_164861_(CampaignData::load, CampaignData::new, "lidar_campaign");
   }

   public CampaignData.Journey player(UUID id) {
      return this.players.computeIfAbsent(id, ignored -> {
         this.m_77762_();
         return new CampaignData.Journey();
      });
   }

   public int reserve(UUID owner) {
      CampaignData.Journey p = this.player(owner);
      if (p.arena < 0) {
         p.arena = this.nextArena++;
         this.m_77762_();
      }

      return p.arena;
   }

   public void revokeDrop(UUID id) {
      this.revokedDrops.add(id);
      this.m_77762_();
   }

   public boolean revokedDrop(UUID id) {
      return this.revokedDrops.contains(id);
   }

   public int day(MinecraftServer server) {
      return this.forcedDay > 0 ? this.forcedDay : (int)Math.max(1L, Math.min(1000000L, server.m_129783_().m_46468_() / 24000L + 1L));
   }

   public void setDay(int day) {
      this.forcedDay = Math.max(0, Math.min(1000000, day));
      this.m_77762_();
   }

   public static int anger(int day) {
      return Math.max(0, (day - 13) / 2);
   }

   public static CampaignData load(CompoundTag tag) {
      CampaignData data = new CampaignData();
      data.nextArena = Math.max(0, tag.m_128451_("NextArena"));
      data.forcedDay = tag.m_128451_("DayOverride");

      for (Tag raw : tag.m_128437_("RevokedDrops", 8)) {
         try {
            data.revokedDrops.add(UUID.fromString(raw.m_7916_()));
         } catch (IllegalArgumentException var5) {
         }
      }

      for (Tag raw : tag.m_128437_("Players", 10)) {
         CompoundTag t = (CompoundTag)raw;
         if (t.m_128403_("Owner")) {
            data.players.put(t.m_128342_("Owner"), CampaignData.Journey.load(t));
         }
      }

      return data;
   }

   public CompoundTag m_7176_(CompoundTag tag) {
      tag.m_128405_("NextArena", this.nextArena);
      tag.m_128405_("DayOverride", this.forcedDay);
      ListTag list = new ListTag();
      this.players.forEach((id, j) -> list.add(j.save(id)));
      tag.m_128365_("Players", list);
      ListTag revoked = new ListTag();
      this.revokedDrops.forEach(id -> revoked.add(StringTag.m_129297_(id.toString())));
      tag.m_128365_("RevokedDrops", revoked);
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
         t.m_128362_("Owner", owner);
         t.m_128405_("Arena", this.arena);
         t.m_128405_("Wards", this.wards);
         t.m_128405_("Gate", this.gate);
         t.m_128350_("Health", this.health);
         t.m_128350_("BossMaxHealth", 3000.0F);
         t.m_128379_("Won", this.won);
         t.m_128379_("Fighting", this.fighting);
         t.m_128379_("DeathPending", this.deathPending);
         t.m_128379_("InChamber", this.inChamber);
         t.m_128356_("Fall", this.fallStarted);
         t.m_128365_("Pocket", this.pocket.m_6426_());
         return t;
      }

      static CampaignData.Journey load(CompoundTag t) {
         CampaignData.Journey j = new CampaignData.Journey();
         j.arena = t.m_128451_("Arena");
         j.wards = t.m_128451_("Wards") & 15;
         j.gate = Math.max(0, Math.min(4, t.m_128451_("Gate")));
         float oldMaximum = t.m_128441_("BossMaxHealth") ? t.m_128457_("BossMaxHealth") : 500.0F;
         j.health = Math.max(0.0F, Math.min(3000.0F, t.m_128457_("Health") * 3000.0F / Math.max(1.0F, oldMaximum)));
         j.won = t.m_128471_("Won");
         j.fighting = t.m_128471_("Fighting");
         j.deathPending = t.m_128471_("DeathPending");
         j.inChamber = t.m_128471_("InChamber");
         j.fallStarted = t.m_128441_("Fall") ? t.m_128454_("Fall") : -1L;
         j.pocket = t.m_128469_("Pocket");
         return j;
      }
   }
}
