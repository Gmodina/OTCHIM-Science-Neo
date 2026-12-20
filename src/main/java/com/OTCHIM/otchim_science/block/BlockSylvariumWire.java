package com.OTCHIM.otchim_science.block;

import com.OTCHIM.otchim_science.ModBlocks;
import com.OTCHIM.otchim_science.mana.IManaConsumer;
import com.OTCHIM.otchim_science.mana.IManaSource;
import com.OTCHIM.otchim_science.tile.TileSylvariumWire;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Port of 1.12.2 {@code BlockSylvariumWire}: mana wire with dynamic
 * connections (computed on the fly in 1.12.2 via getActualState; in 1.21.1
 * they are real blockstate properties refreshed in updateShape).
 */
public class BlockSylvariumWire extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;

    private static final VoxelShape CORE_BOX = Block.box(4, 4, 4, 12, 12, 12);
    private static final VoxelShape NORTH_BOX = Block.box(6, 6, 0, 10, 10, 6);
    private static final VoxelShape SOUTH_BOX = Block.box(6, 6, 10, 10, 10, 16);
    private static final VoxelShape EAST_BOX = Block.box(10, 6, 6, 16, 10, 10);
    private static final VoxelShape WEST_BOX = Block.box(0, 6, 6, 6, 10, 10);
    private static final VoxelShape UP_BOX = Block.box(6, 10, 6, 10, 16, 10);
    private static final VoxelShape DOWN_BOX = Block.box(6, 0, 6, 10, 6, 10);

    public BlockSylvariumWire(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(NORTH, false).setValue(SOUTH, false)
                .setValue(EAST, false).setValue(WEST, false)
                .setValue(UP, false).setValue(DOWN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, NORTH, SOUTH, EAST, WEST, UP, DOWN);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileSylvariumWire(pos, state);
    }

    // === ROTATION BY PLAYER LOOK ===
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
        return getConnectedState(state, context.getLevel(), context.getClickedPos());
    }

    // === CONNECTIONS ARE RECOMPUTED ON NEIGHBOUR CHANGES ===
    @Override
    protected BlockState updateShape(BlockState state, Direction facing, BlockState facingState,
                                     LevelAccessor level, BlockPos currentPos, BlockPos facingPos) {
        return getConnectedState(state, level, currentPos);
    }

    private BlockState getConnectedState(BlockState state, BlockGetter level, BlockPos pos) {
        return state
                .setValue(NORTH, canConnect(level, pos.north()))
                .setValue(SOUTH, canConnect(level, pos.south()))
                .setValue(EAST, canConnect(level, pos.east()))
                .setValue(WEST, canConnect(level, pos.west()))
                .setValue(UP, canConnect(level, pos.above()))
                .setValue(DOWN, canConnect(level, pos.below()));
    }

    private boolean canConnect(BlockGetter level, BlockPos pos) {
        Block block = level.getBlockState(pos).getBlock();
        // neighbouring wire
        if (block instanceof BlockSylvariumWire) {
            return true;
        }
        // extractor structure elements (living steel and tubes have no mana BE)
        if (block == ModBlocks.LIVING_STEEL.get() || block == ModBlocks.SYLVARIUM_TUBES.get()) {
            return true;
        }
        // machines: extractor core, creative source, receiver, temperer
        BlockEntity te = level.getBlockEntity(pos);
        return te instanceof IManaSource || te instanceof IManaConsumer;
    }

    // === DYNAMIC HITBOX (grows with connections) ===
    private static VoxelShape shapeFor(BlockState state) {
        VoxelShape shape = CORE_BOX;
        if (state.getValue(NORTH)) shape = Shapes.or(shape, NORTH_BOX);
        if (state.getValue(SOUTH)) shape = Shapes.or(shape, SOUTH_BOX);
        if (state.getValue(EAST)) shape = Shapes.or(shape, EAST_BOX);
        if (state.getValue(WEST)) shape = Shapes.or(shape, WEST_BOX);
        if (state.getValue(UP)) shape = Shapes.or(shape, UP_BOX);
        if (state.getValue(DOWN)) shape = Shapes.or(shape, DOWN_BOX);
        return shape;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }
}
