package com.OTCHIM.otchim_science.tile;

import com.OTCHIM.otchim_science.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of 1.12.2 {@code TileCreativeWire}: transfers mana WITHOUT any
 * throughput limit. Forms a separate network (connects only to other
 * creative wires, enforced by class equality in {@link TileSylvariumWire}).
 */
public class TileCreativeWire extends TileSylvariumWire {
    public TileCreativeWire(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CREATIVE_WIRE.get(), pos, state);
    }

    @Override
    protected float getMaxTransferPerSecond() {
        return Float.MAX_VALUE;
    }
}
