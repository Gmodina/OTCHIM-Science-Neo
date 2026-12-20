package com.OTCHIM.otchim_science.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of 1.12.2 {@code multiblock/MultiblockPattern}: describes a multiblock
 * structure template. Each entry is a relative position from the controller
 * plus the required block.
 */
public class MultiblockPattern {

    private final List<PatternEntry> entries = new ArrayList<>();
    private final String name;

    public MultiblockPattern(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public List<PatternEntry> getEntries() {
        return entries;
    }

    /** Adds a block with the default white hologram colour. */
    public MultiblockPattern add(BlockPos offset, Block block) {
        return add(offset, block, 0xFFFFFF);
    }

    /** Adds a block by coordinates (white hologram colour). */
    public MultiblockPattern add(int x, int y, int z, Block block) {
        return add(new BlockPos(x, y, z), block, 0xFFFFFF);
    }

    /**
     * Adds a block to the template.
     *
     * @param offset       relative position from the controller
     * @param block        required block
     * @param displayColor hologram particle colour
     */
    public MultiblockPattern add(BlockPos offset, Block block, int displayColor) {
        entries.add(new PatternEntry(offset, block, displayColor));
        return this;
    }

    /** Adds a block by coordinates with a hologram colour. */
    public MultiblockPattern add(int x, int y, int z, Block block, int displayColor) {
        return add(new BlockPos(x, y, z), block, displayColor);
    }

    public static class PatternEntry {
        public final BlockPos offset;
        public final Block requiredBlock;
        public final int displayColor;

        public PatternEntry(BlockPos offset, Block requiredBlock, int displayColor) {
            this.offset = offset;
            this.requiredBlock = requiredBlock;
            this.displayColor = displayColor;
        }
    }
}
