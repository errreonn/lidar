package com.lidarhorror.horror;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries.Keys;

public class ReturnedBlockLoot extends LootModifier {
   public static final Codec<ReturnedBlockLoot> CODEC = RecordCodecBuilder.create(instance -> codecStart(instance).apply(instance, ReturnedBlockLoot::new));
   public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> REGISTRY = DeferredRegister.create(Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, "lidar");

   public ReturnedBlockLoot(LootItemCondition[] conditions) {
      super(conditions);
   }

   protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generated, LootContext context) {
      Vec3 at = (Vec3)context.m_78953_(LootContextParams.f_81460_);
      if (at != null
         && context.m_78936_(LootContextParams.f_81461_)
         && WorldEditJournal.get(context.m_78952_()).suppressLoot(BlockPos.m_274446_(at), context.m_78952_().m_46467_())) {
         generated.clear();
      }

      return generated;
   }

   public Codec<? extends IGlobalLootModifier> codec() {
      return CODEC;
   }

   static {
      REGISTRY.register("returned_block", () -> CODEC);
   }
}
