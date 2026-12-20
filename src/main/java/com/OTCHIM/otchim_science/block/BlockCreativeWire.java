package com.OTCHIM.otchim_science.block;

import com.OTCHIM.otchim_science.tile.TileCreativeWire;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Port of 1.12.2 {@code BlockCreativeWire}: creative-only wire core
 * (no connections, unlimited throughput, separate network).
 */
public class BlockCreativeWire extends Block implements EntityBlock {

    private static final VoxelShape WIRE_BOX = Block.box(4, 4, 4, 12, 12, 12);

    public BlockCreativeWire(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileCreativeWire(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return WIRE_BOX;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return WIRE_BOX;
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }
}
