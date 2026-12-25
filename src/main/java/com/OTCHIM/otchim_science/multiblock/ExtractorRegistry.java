package com.OTCHIM.otchim_science.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of 1.12.2 {@code multiblock/ExtractorRegistry}: registry of active
 * extractors. Rule: one extractor per biome zone. A zone is defined by
 * asymmetric {@link BiomeBounds}.
 */
public class ExtractorRegistry {

    private static final List<RegisteredExtractor> active = new ArrayList<>();

    private static class RegisteredExtractor {
        final net.minecraft.resources.ResourceKey<Level> dimension;
        final BlockPos pos;
        final BiomeBounds bounds;

        RegisteredExtractor(net.minecraft.resources.ResourceKey<Level> dimension, BlockPos pos, BiomeBounds bounds) {
            this.dimension = dimension;
            this.pos = pos.immutable();
            this.bounds = bounds;
        }
    }

    /**
     * Tries to register an extractor.
     *
     * @return position of the competing extractor if the zone is occupied; null on success.
     */
    public static BlockPos tryRegister(Level level, BlockPos pos, BiomeBounds bounds) {
        var dim = level.dimension();

        // Re-registration of the same core (e.g. after a chunk reload): drop our
        // own stale entry first, otherwise the core would compete with itself.
        active.removeIf(re -> re.dimension.equals(dim) && re.pos.equals(pos));

        for (RegisteredExtractor re : active) {
            if (!re.dimension.equals(dim)) continue;

            // Symmetric check: the new one is inside the old zone OR the old one inside the new zone
            if (re.bounds.contains(re.pos, pos) || bounds.contains(pos, re.pos)) {
                return re.pos;
            }
        }

        active.add(new RegisteredExtractor(dim, pos, bounds));
        return null;
    }

    /**
     * Looks for ANOTHER active extractor whose zone overlaps the given one
     * (ignores {@code exclude}). Returns the competitor position or null.
     */
    public static BlockPos findOccupant(Level level, BlockPos exclude, BiomeBounds bounds) {
        var dim = level.dimension();
        for (RegisteredExtractor re : active) {
            if (!re.dimension.equals(dim)) continue;
            if (re.pos.equals(exclude)) continue;
            if (re.bounds.contains(re.pos, exclude) || bounds.contains(exclude, re.pos)) {
                return re.pos;
            }
        }
        return null;
    }

    public static void unregister(Level level, BlockPos pos) {
        if (level == null) return;
        var dim = level.dimension();
        active.removeIf(re -> re.dimension.equals(dim) && re.pos.equals(pos));
    }

    public static void clear() {
        active.clear();
    }
}
