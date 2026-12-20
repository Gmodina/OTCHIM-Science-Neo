package com.OTCHIM.otchim_science.multiblock;

import com.OTCHIM.otchim_science.mana.ManaManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Port of 1.12.2 {@code multiblock/BiomeZoneScanner}: scans the borders of the
 * biome island by casting 4 rays towards the cardinal directions until the
 * first desert biome is hit.
 */
public class BiomeZoneScanner {

    /** Maximum ray length (if no desert is found, the zone is considered huge). */
    public static final int MAX_SCAN_DISTANCE = 256;

    /** Scans the borders from the given centre position. */
    public static BiomeBounds scan(Level level, BlockPos center) {
        int north = scanDirection(level, center, Direction.NORTH);
        int south = scanDirection(level, center, Direction.SOUTH);
        int east = scanDirection(level, center, Direction.EAST);
        int west = scanDirection(level, center, Direction.WEST);
        return new BiomeBounds(north, south, east, west);
    }

    /** Walks in direction {@code dir} until a desert is found. */
    private static int scanDirection(Level level, BlockPos center, Direction dir) {
        for (int dist = 1; dist <= MAX_SCAN_DISTANCE; dist++) {
            BlockPos checkPos = center.relative(dir, dist);
            // Border detection BY BIOME (more reliable than by sand block)
            if (isDesertBiome(level.getBiome(checkPos))) {
                return dist;
            }
        }
        return MAX_SCAN_DISTANCE;
    }

    /** In 1.21.1 BiomeDictionary is replaced by the {@code #otchim_science:is_desert} tag. */
    private static boolean isDesertBiome(Holder<Biome> biome) {
        return biome.is(ManaManager.IS_DESERT_BIOME);
    }
}
