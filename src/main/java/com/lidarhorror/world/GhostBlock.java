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
   public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
   public final GhostMaterial material;

   public GhostBlock(GhostMaterial material, float hardness) {
      super(
         Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .strength(hardness, hardness < 0.0F ? 3600000.0F : 15.0F)
            .noOcclusion()
            .noParticlesOnBreak()
            .noLootTable()
            .sound(GhostSounds.forMaterial(material))
            .isSuffocating((s, l, p) -> false)
            .isViewBlocking((s, l, p) -> false)
            .lightLevel(s -> s.getValue(ACTIVE) ? 10 : 0)
      );
      this.material = material;
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(ACTIVE, false));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{ACTIVE});
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.INVISIBLE;
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return GhostShapes.shape(this.material);
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return GhostShapes.shape(this.material);
   }

   public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return Shapes.empty();
   }

   public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
      return true;
   }

   public int scanCode(BlockState state) {
      return this.material.code + (state.getValue(ACTIVE) ? 64 : 0);
   }

   public boolean transparent() {
      return this.material == GhostMaterial.GLASS;
   }

   public boolean interactive() {
      return this.material == GhostMaterial.CORE || this.material == GhostMaterial.EYE || this.material == GhostMaterial.EXIT;
   }

   protected void spawnDestroyParticles(Level level, Player player, BlockPos pos, BlockState state) {
      if (this.material != GhostMaterial.BRITTLE && this.material != GhostMaterial.ISLAND) {
         super.spawnDestroyParticles(level, player, pos, state);
      } else {
         SoundType type = state.getSoundType(level, pos, player);
         level.playSound(player, pos, type.getBreakSound(), SoundSource.BLOCKS, (type.getVolume() + 1.0F) / 2.0F, type.getPitch());
      }
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return this.interactive() ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
   }
}
