package com.OTCHIM.otchim_science.tile;

import com.OTCHIM.otchim_science.multiblock.MultiblockPattern;
import com.OTCHIM.otchim_science.multiblock.MultiblockValidator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of 1.12.2 {@code tile/TileMultiblockController}: base class for
 * multiblock controllers. Handles structure validation and caches the state.
 *
 * <p>In 1.21.1 there is no {@code ITickable}: the owning block's
 * {@code EntityBlock.getTicker} calls {@link #tick()} every server tick.</p>
 */
public abstract class TileMultiblockController extends BlockEntity {

    protected boolean structureValid = false;
    protected int validationCooldown = 0;

    /** How often the structure is re-validated (ticks). 100 = 5 seconds. */
    protected static final int VALIDATION_INTERVAL = 100;

    protected TileMultiblockController(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Returns the pattern of this structure. */
    public abstract MultiblockPattern getPattern();

    /** Called every tick while the structure is valid. */
    protected abstract void onStructureTick();

    /** Called when the structure becomes valid. */
    protected void onStructureFormed() {
    }

    /** Called when the structure breaks. */
    protected void onStructureBroken() {
    }

    /** Extra checks (e.g. the rod must be buried underground). */
    protected boolean additionalValidation() {
        return true;
    }

    /** Called every tick on the server by the block entity ticker. */
    public void tick() {
        Level level = this.level;
        if (level == null || level.isClientSide) {
            return;
        }

        validationCooldown--;
        if (validationCooldown <= 0) {
            validationCooldown = VALIDATION_INTERVAL;
            boolean wasValid = structureValid;
            structureValid = MultiblockValidator.isValid(level, worldPosition, getPattern())
                    && additionalValidation();

            if (structureValid && !wasValid) {
                onStructureFormed();
            } else if (!structureValid && wasValid) {
                onStructureBroken();
            }
        }

        if (structureValid) {
            onStructureTick();
        }
    }

    /** Immediately re-validates the structure (called on right-click / GUI open). */
    public void forceRevalidate() {
        Level level = this.level;
        if (level == null) {
            return;
        }
        boolean wasValid = structureValid;
        structureValid = MultiblockValidator.isValid(level, worldPosition, getPattern()) && additionalValidation();

        if (structureValid && !wasValid) {
            onStructureFormed();
        } else if (!structureValid && wasValid) {
            onStructureBroken();
        }
        validationCooldown = VALIDATION_INTERVAL;
    }

    public boolean isStructureValid() {
        return structureValid;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("structureValid", structureValid);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        // Never trust the saved flag: a reloaded controller must re-validate on
        // its first tick so that onStructureFormed() (bonus/zone registration)
        // runs again after a world reload or a chunk unload/reload.
        structureValid = false;
        validationCooldown = 0;
    }
}
