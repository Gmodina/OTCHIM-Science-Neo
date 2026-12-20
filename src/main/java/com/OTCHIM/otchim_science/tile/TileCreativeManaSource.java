package com.OTCHIM.otchim_science.tile;

import com.OTCHIM.otchim_science.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of 1.12.2 {@code TileCreativeManaSource}: adjustable infinite mana
 * source. Every second it scans adjacent wires and injects an impulse.
 */
public class TileCreativeManaSource extends BlockEntity {

    /** Adjustable generation rate in F/s. */
    private float outputRate = 1000.0F;
    private int tickCounter = 0;
    private final List<TileSylvariumWire> connectedWires = new ArrayList<>();

    public TileCreativeManaSource(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CREATIVE_MANA_SOURCE.get(), pos, state);
    }

    /** Called every tick by the block entity ticker. */
    public void tick() {
        if (level == null || level.isClientSide) {
            return;
        }
        tickCounter++;

        // Once per second: scan wires and emit a pulse
        if (tickCounter % 20 == 0) {
            updateConnectedWires();
            if (!connectedWires.isEmpty() && outputRate > 0) {
                float fluxPacket = outputRate;
                List<List<TileSylvariumWire>> networks = TileSylvariumWire.findDistinctNetworks(connectedWires);
                if (!networks.isEmpty()) {
                    float perNetwork = fluxPacket / networks.size();
                    for (List<TileSylvariumWire> network : networks) {
                        if (!network.isEmpty()) {
                            network.get(0).transmitFlux(perNetwork);
                        }
                    }
                }
            }
        }
    }

    private void updateConnectedWires() {
        connectedWires.clear();
        for (Direction dir : Direction.values()) {
            BlockEntity te = level.getBlockEntity(getBlockPos().relative(dir));
            if (te instanceof TileSylvariumWire wire) {
                connectedWires.add(wire);
            }
        }
    }

    public float getOutputRate() {
        return outputRate;
    }

    public void setOutputRate(float rate) {
        this.outputRate = Math.max(0, rate);
        setChanged();
    }

    public void adjustOutputRate(float delta) {
        setOutputRate(outputRate + delta);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("outputRate", outputRate);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        outputRate = tag.getFloat("outputRate");
    }
}
