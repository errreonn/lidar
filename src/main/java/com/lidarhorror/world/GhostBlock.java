package com.lidarhorror.world;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GhostBlock extends Block {
   public static final BooleanProperty ACTIVE = BooleanProperty.m_61465_("active");
   public final GhostMaterial material;

   public GhostBlock(GhostMaterial material, float hardness) {
      super(
         Properties.m_284310_()
            .m_284180_(MapColor.f_283927_)
            .m_60913_(hardness, hardness < 0.0F ? 3600000.0F : 15.0F)
            .m_60955_()
            .m_246721_()
            .m_222994_()
            .m_60918_(GhostSounds.forMaterial(material))
            .m_60960_((s, l, p) -> false)
            .m_60971_((s, l, p) -> false)
            .m_60953_(s -> s.m_61143_(ACTIVE) ? 10 : 0)
      );
      this.material = material;
      this.m_49959_((BlockState)((BlockState)this.f_49792_.m_61090_()).m_61124_(ACTIVE, false));
   }

   protected void m_7926_(Builder<Block, BlockState> builder) {
      builder.m_61104_(new Property[]{ACTIVE});
   }

   public RenderShape m_7514_(BlockState state) {
      return RenderShape.INVISIBLE;
   }

   public VoxelShape m_5940_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return GhostShapes.shape(this.material);
   }

   public VoxelShape m_5939_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return GhostShapes.shape(this.material);
   }

   public VoxelShape m_5909_(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return Shapes.m_83040_();
   }

   public boolean m_7420_(BlockState state, BlockGetter level, BlockPos pos) {
      return true;
   }

   public int scanCode(BlockState state) {
      return this.material.code + (state.m_61143_(ACTIVE) ? 64 : 0);
   }

   public boolean transparent() {
      return this.material == GhostMaterial.GLASS;
   }

   public boolean interactive() {
      return this.material == GhostMaterial.CORE || this.material == GhostMaterial.EYE || this.material == GhostMaterial.EXIT;
   }

   protected void m_142387_(Level level, Player player, BlockPos pos, BlockState state) {
      if (this.material != GhostMaterial.BRITTLE && this.material != GhostMaterial.ISLAND) {
         super.m_142387_(level, player, pos, state);
      } else {
         SoundType type = state.getSoundType(level, pos, player);
         level.m_5594_(player, pos, type.m_56775_(), SoundSource.BLOCKS, (type.m_56773_() + 1.0F) / 2.0F, type.m_56774_());
      }
   }

   public InteractionResult m_6227_(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return this.interactive() ? InteractionResult.m_19078_(level.f_46443_) : InteractionResult.PASS;
   }
}
