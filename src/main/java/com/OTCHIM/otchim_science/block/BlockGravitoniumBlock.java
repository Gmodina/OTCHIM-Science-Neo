package com.OTCHIM.otchim_science.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.FallingBlock;

/**
 * Port of 1.12.2 {@code BlockGravitoniumBlock}: a gravity-affected metal block.
 *
 * <p>Stage 3: vanilla {@link FallingBlock} behaviour (schedules a tick and falls
 * as a vanilla falling block entity). Stage 4 will swap the fall entity to
 * {@code EntityGravitoniumFallingBlock} (custom gravity physics).</p>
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
}
