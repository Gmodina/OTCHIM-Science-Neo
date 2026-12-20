package com.OTCHIM.otchim_science.block;

import com.OTCHIM.otchim_science.multiblock.ExtractorInteraction;
import com.OTCHIM.otchim_science.tile.TileExtractorPort;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Port of 1.12.2 {@code BlockSylvariumTubes}: inner block of the mana
 * extractor multiblock (holds a {@link TileExtractorPort} BE).
 */
public class BlockSylvariumTubes extends Block implements EntityBlock {
    public static final MapCodec<BlockSylvariumTubes> CODEC = simpleCodec(BlockSylvariumTubes::new);

    public BlockSylvariumTubes(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileExtractorPort(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        return ExtractorInteraction.handleRightClick(level, pos, player)
                ? InteractionResult.sidedSuccess(level.isClientSide)
                : InteractionResult.PASS;
    }
}
