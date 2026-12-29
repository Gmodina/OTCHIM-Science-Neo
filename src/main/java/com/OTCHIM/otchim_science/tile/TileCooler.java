package com.OTCHIM.otchim_science.tile;

import com.OTCHIM.otchim_science.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of 1.12.2 {@code TileCooler}: cooling module for Mana Infusers.
 * Consumes 20k FE/tick while a connected infuser is actually crafting
 * (or still hot).
 */
public class TileCooler extends BlockEntity {

    public static final int ENERGY_CAPACITY = 2_000_000;
    public static final int ENERGY_PER_TICK = 20_000;

    private EnergyStorage energy = new EnergyStorage(ENERGY_CAPACITY, ENERGY_CAPACITY, ENERGY_CAPACITY, 0);
    private boolean isActive = false;

    public TileCooler(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COOLER.get(), pos, state);
    }

    /** Called every tick by the block entity ticker. */
    public void tick() {
        if (level == null || level.isClientSide) {
            return;
        }

        // Cooler is only needed while a connected infuser is crafting (heating)
        boolean hasWork = false;
        for (TileManaInfuser infuser : getConnectedInfusers()) {
            if (infuser.isCrafting() || infuser.heat > 0) {
                hasWork = true;
                break;
            }
        }

        if (hasWork && energy.getEnergyStored() >= ENERGY_PER_TICK) {
            energy.extractEnergy(ENERGY_PER_TICK, false);
            isActive = true;
        } else {
            isActive = false;
        }
        setChanged();
    }

    public boolean isActive() {
        return isActive;
    }

    public int getEnergyStored() {
        return energy.getEnergyStored();
    }

    public int getEnergyCapacity() {
        return energy.getMaxEnergyStored();
    }

    /** Energy capability of this block (cable/generator may feed it). */
    public IEnergyStorage getEnergyStorage(@Nullable Direction side) {
        return energy;
    }

    /**
     * Item handler exposed on a given side: forwards to the adjacent Mana
     * Infuser's inventory so hoppers can interact through the cooler.
     */
    @Nullable
    public IItemHandler getItemHandler(@Nullable Direction side) {
        TileManaInfuser infuser = getInfuserAtFacing(side);
        return infuser == null ? null : infuser.getItemHandler(side);
    }

    /** All infusers adjacent to this cooler. */
    public List<TileManaInfuser> getConnectedInfusers() {
        List<TileManaInfuser> infusers = new ArrayList<>();
        if (level == null) {
            return infusers;
        }
        for (Direction facing : Direction.values()) {
            BlockEntity te = level.getBlockEntity(worldPosition.relative(facing));
            if (te instanceof TileManaInfuser infuser) {
                infusers.add(infuser);
            }
        }
        return infusers;
    }

    /** First adjacent infuser (needed to open its GUI). */
    @Nullable
    public TileManaInfuser getFirstConnectedInfuser() {
        return getConnectedInfusers().stream().findFirst().orElse(null);
    }

    /** Cooling provided to one infuser. No energy -> no cooling. */
    public float getCoolingPerInfuser() {
        if (!isActive) {
            return 0;
        }
        List<TileManaInfuser> infusers = getConnectedInfusers();
        if (infusers.isEmpty()) {
            return 0;
        }
        return 10_000_000.0f / infusers.size();
    }

    @Nullable
    private TileManaInfuser getInfuserAtFacing(@Nullable Direction facing) {
        if (level == null) {
            return null;
        }
        if (facing == null) {
            return getFirstConnectedInfuser();
        }
        BlockEntity te = level.getBlockEntity(worldPosition.relative(facing.getOpposite()));
        return te instanceof TileManaInfuser infuser ? infuser : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("energy", energy.getEnergyStored());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int stored = Math.min(tag.getInt("energy"), ENERGY_CAPACITY);
        energy = new EnergyStorage(ENERGY_CAPACITY, ENERGY_CAPACITY, ENERGY_CAPACITY, stored);
    }
}