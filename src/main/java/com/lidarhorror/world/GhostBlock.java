/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.InteractionResult
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.LevelReader
 *  net.minecraft.world.level.block.Block
 *  net.minecraft.world.level.block.RenderShape
 *  net.minecraft.world.level.block.SoundType
 *  net.minecraft.world.level.block.state.BlockBehaviour$Properties
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.block.state.StateDefinition$Builder
 *  net.minecraft.world.level.block.state.properties.BooleanProperty
 *  net.minecraft.world.level.block.state.properties.Property
 *  net.minecraft.world.level.material.MapColor
 *  net.minecraft.world.phys.BlockHitResult
 *  net.minecraft.world.phys.shapes.CollisionContext
 *  net.minecraft.world.phys.shapes.Shapes
 *  net.minecraft.world.phys.shapes.VoxelShape
 */
package com.lidarhorror.world;

import com.lidarhorror.world.GhostMaterial;
import com.lidarhorror.world.GhostShapes;
import com.lidarhorror.world.GhostSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GhostBlock
extends Block {
    public static final BooleanProperty ACTIVE = BooleanProperty.getName((String)"active");
    public final GhostMaterial material;

    public GhostBlock(GhostMaterial material, float hardness) {
        super(BlockBehaviour.Properties.lambda$new$1().lambda$new$1(MapColor.COLOR_BLACK).lambda$new$1(hardness, hardness < 0.0f ? 3600000.0f : 15.0f).lambda$new$6().noParticlesOnBreak().noLootTable().lambda$new$1(GhostSounds.forMaterial(material)).lambda$new$0((s, l, p) -> false).lambda$new$6((s, l, p) -> false).lambda$new$1(s -> (Boolean)s.makeNeighbourValues((Property)ACTIVE) != false ? 10 : 0));
        this.material = material;
        this.asItem((BlockState)((BlockState)this.stateDefinition.lambda$appendPropertyCodec$4()).lambda$codec$0((Property)ACTIVE, (Comparable)Boolean.valueOf(false)));
    }

    protected void lambda$makeShapes$0(StateDefinition.Builder<Block, BlockState> builder) {
        builder.create(new Property[]{ACTIVE});
    }

    public RenderShape getBlockSupportShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    public VoxelShape onProjectileHit(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return GhostShapes.shape(this.material);
    }

    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return GhostShapes.shape(this.material);
    }

    public VoxelShape getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.lambda$joinIsNotEmpty$1();
    }

    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    public int scanCode(BlockState state) {
        return this.material.code + ((Boolean)state.makeNeighbourValues((Property)ACTIVE) != false ? 64 : 0);
    }

    public boolean transparent() {
        return this.material == GhostMaterial.GLASS;
    }

    public boolean interactive() {
        return this.material == GhostMaterial.CORE || this.material == GhostMaterial.EYE || this.material == GhostMaterial.EXIT;
    }

    protected void lambda$dropResources$2(Level level, Player player, BlockPos pos, BlockState state) {
        if (this.material == GhostMaterial.BRITTLE || this.material == GhostMaterial.ISLAND) {
            SoundType type = state.getSoundType((LevelReader)level, pos, (Entity)player);
            level.gameEvent(player, pos, type.getBreakSound(), SoundSource.BLOCKS, (type.getVolume() + 1.0f) / 2.0f, type.getPitch());
        } else {
            super.lambda$dropResources$2(level, player, pos, state);
        }
    }

    public InteractionResult onProjectileHit(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return this.interactive() ? InteractionResult.sidedSuccess((boolean)level.isClientSide) : InteractionResult.PASS;
    }
}

