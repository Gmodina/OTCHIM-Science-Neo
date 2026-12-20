package com.OTCHIM.otchim_science.tile;

import com.OTCHIM.otchim_science.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Port of 1.12.2 {@code tile/TileExtractorPort}: the block entity of the
 * extractor casing blocks (living steel, sylvarium tubes). Proxies the item
 * handler (TNT fuel input) of the extractor core while the structure is valid.
 */
public class TileExtractorPort extends BlockEntity {

    @Nullable
    private BlockPos cachedCorePos = null;

    public TileExtractorPort(BlockPos pos, BlockState state) {
        super(ModBlockEntities.EXTRACTOR_PORT.get(), pos, state);
    }

    /**
     * NeoForge 1.21.1 capability provider. Returns the core's insert-only fuel
     * handler only when the core is found AND the structure is valid;
     * {@code null} means "no capability on this side".
     */
    @Nullable
    public IItemHandler getItemHandler(@Nullable Direction side) {
        TileExtractorCore core = findCore();
        if (core != null && core.isStructureValid()) {
            return core.getFuelInputHandler();
        }
        return null;
    }

    /** Searches for the extractor core nearby, caching its position. */
    @Nullable
    private TileExtractorCore findCore() {
        if (level == null) {
            return null;
        }
        // Fast cache check
        if (cachedCorePos != null) {
            BlockEntity te = level.getBlockEntity(cachedCorePos);
            if (te instanceof TileExtractorCore core) {
                return core;
            }
            cachedCorePos = null; // core disappeared - search again
        }

        // Scan within the structure (5x5, height up to +2, rod down to -5)
        for (int x = -3; x <= 3; x++) {
            for (int y = -6; y <= 3; y++) {
                for (int z = -3; z <= 3; z++) {
                    BlockPos target = worldPosition.offset(x, y, z);
                    BlockEntity te = level.getBlockEntity(target);
                    if (te instanceof TileExtractorCore core) {
                        cachedCorePos = target;
                        return core;
                    }
                }
            }
        }
        return null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (cachedCorePos != null) {
            tag.putInt("coreX", cachedCorePos.getX());
            tag.putInt("coreY", cachedCorePos.getY());
            tag.putInt("coreZ", cachedCorePos.getZ());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("coreX")) {
            cachedCorePos = new BlockPos(tag.getInt("coreX"), tag.getInt("coreY"), tag.getInt("coreZ"));
        }
    }
}
