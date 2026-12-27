package com.lidarhorror.story;

import com.lidarhorror.horror.ManifestationForm;
import java.util.UUID;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class PresenceBossEntity extends Mob {
   public UUID owner;
   public int ringSource;
   public int beaconSource;
   public int beamSource;
   public int decoyA;
   public int decoyB;
   public int voiceSource;
   public int combatAge;
   public int lastPhase = -1;
   public int teleports;
   public int dives;
   public int phasePasses;
   public int beamShots;
   public int hitsAttempted;
   public int hitsLanded;
   public int waves;
   public int sectors;
   public int decoys;
   public Vec3 waveCenter = Vec3.f_82478_;
   public ManifestationForm combatPose = ManifestationForm.FIGURE;
   public Vec3 beamStart = Vec3.f_82478_;
   public Vec3 beamEnd = Vec3.f_82478_;
   public long lastScan = -100L;
   public Vec3 marked = Vec3.f_82478_;
   public boolean struck;

   public PresenceBossEntity(EntityType<? extends PresenceBossEntity> type, Level level) {
      super(type, level);
      this.m_21557_(true);
      this.m_20242_(true);
      this.m_6842_(true);
      this.m_274367_(1.1F);
   }

   public static Builder attributes() {
      return Mob.m_21552_().m_22268_(Attributes.f_22276_, 3000.0).m_22268_(Attributes.f_22279_, 0.25).m_22268_(Attributes.f_22281_, 12.0);
   }

   public void m_8119_() {
      super.m_8119_();
      if (!this.m_9236_().f_46443_) {
         EndArena.fightTick(this);
      }
   }

   public boolean m_6469_(DamageSource source, float amount) {
      return false;
   }

   public boolean m_6087_() {
      return false;
   }

   public boolean m_142391_() {
      return false;
   }

   public boolean m_6072_() {
      return false;
   }

   public boolean m_6785_(double distance) {
      return false;
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
