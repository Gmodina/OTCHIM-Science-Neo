package com.OTCHIM.otchim_science.tile;

import com.OTCHIM.otchim_science.ModBlockEntities;
import com.OTCHIM.otchim_science.mana.IManaConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of 1.12.2 {@code TileManaReceiver}: infinite mana sink with stats.
 */
public class TileManaReceiver extends BlockEntity implements IManaConsumer {

    private float receivedTotal = 0;        // total received over all time
    private float receivedPerSecond = 0;    // received during the last second
    private float secondAccumulator = 0;    // accumulator for per-second calculation
    private int tickCounter = 0;

    public TileManaReceiver(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MANA_RECEIVER.get(), pos, state);
    }

    @Override
    public float insertMana(float amount, boolean simulate) {
        // Infinite receiver: accepts everything
        if (!simulate) {
            receivedTotal += amount;
            secondAccumulator += amount;
        }
        return amount;
    }

    @Override
    public boolean canAcceptMana() {
        return true;
    }

    /** Called every tick by the block entity ticker. */
    public void tick() {
        if (level == null || level.isClientSide) {
            return;
        }
        tickCounter++;

        // Once per second capture the reception rate
        if (tickCounter % 20 == 0) {
            receivedPerSecond = secondAccumulator;
            secondAccumulator = 0;
        }
    }

    public float getReceivedTotal() {
        return receivedTotal;
    }

    public float getReceivedPerSecond() {
        return receivedPerSecond;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("receivedTotal", receivedTotal);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        receivedTotal = tag.getFloat("receivedTotal");
    }
}
