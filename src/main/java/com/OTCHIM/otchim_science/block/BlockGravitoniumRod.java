package com.OTCHIM.otchim_science.block;

import com.OTCHIM.otchim_science.multiblock.ExtractorInteraction;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of 1.12.2 {@code BlockGravitoniumRod}: a thin vertical rod (6..10 px, full height).
 * Right-click triggers the extractor core validation ({@link ExtractorInteraction}).
 */
public class BlockGravitoniumRod extends Block {
    public static final MapCodec<BlockGravitoniumRod> CODEC = simpleCodec(BlockGravitoniumRod::new);

    private static final VoxelShape ROD_SHAPE =
            Shapes.box(0.375D, 0.0D, 0.375D, 0.625D, 1.0D, 0.625D);

    public BlockGravitoniumRod(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ROD_SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ROD_SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        return ExtractorInteraction.handleRightClick(level, pos, player)
                ? InteractionResult.sidedSuccess(level.isClientSide)
                : InteractionResult.PASS;
    }
}
