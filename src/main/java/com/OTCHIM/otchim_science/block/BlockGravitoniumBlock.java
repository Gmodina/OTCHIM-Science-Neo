package com.OTCHIM.otchim_science.block;

import com.mojang.serialization.MapCodec;
import com.OTCHIM.otchim_science.entity.EntityGravitoniumFallingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of 1.12.2 {@code BlockGravitoniumBlock}: a gravity-affected metal block.
 *
 * <p>Unlike the vanilla {@link FallingBlock}, it spawns the custom
 * {@link EntityGravitoniumFallingBlock} (1.12.2 {@code checkFallableCustom}),
 * which crushes blocks below on landing.</p>
 */
public class BlockGravitoniumBlock extends FallingBlock {
    public static final MapCodec<BlockGravitoniumBlock> CODEC = simpleCodec(BlockGravitoniumBlock::new);

    public BlockGravitoniumBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends FallingBlock> codec() {
        return CODEC;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (isFree(level.getBlockState(pos.below())) && pos.getY() >= level.getMinBuildHeight()) {
            BlockPos from = pos.offset(-32, -32, -32);
            BlockPos to = pos.offset(32, 32, 32);
            if (level.hasChunksAt(from, to)) {
                // Spawn the custom entity; it removes the block at its position on its first tick
                EntityGravitoniumFallingBlock entity = new EntityGravitoniumFallingBlock(
                        level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, state);
                level.addFreshEntity(entity);
            } else {
                // Fallback: instant fall (e.g. unloaded surrounding chunks)
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                BlockPos landingPos = pos.below();
                while (isFree(level.getBlockState(landingPos)) && landingPos.getY() > level.getMinBuildHeight()) {
                    landingPos = landingPos.below();
                }
                if (landingPos.getY() > level.getMinBuildHeight()) {
                    level.setBlock(landingPos.above(), state, 3);
                }
            }
        }
    }
}
