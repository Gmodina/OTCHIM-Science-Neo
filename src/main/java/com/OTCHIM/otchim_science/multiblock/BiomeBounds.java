package com.OTCHIM.otchim_science.multiblock;

import net.minecraft.core.BlockPos;

/**
 * Port of 1.12.2 {@code multiblock/BiomeBounds}: distances from the island
 * centre to the desert in four directions (in blocks).
 */
public class BiomeBounds {

    public final int north; // -Z
    public final int south; // +Z
    public final int east;  // +X
    public final int west;  // -X

    public BiomeBounds(int north, int south, int east, int west) {
        this.north = north;
        this.south = south;
        this.east = east;
        this.west = west;
    }

    /**
     * Whether the centre stands on the edge of the biome:
     * one of the directions is noticeably shorter than the others.
     */
    public boolean isOnEdge() {
        int max = Math.max(Math.max(north, south), Math.max(east, west));
        int min = Math.min(Math.min(north, south), Math.min(east, west));

        // Absolute threshold: less than 8 blocks to the desert on at least one side
        if (min < 8) return true;

        // Relative threshold: the short side is less than 60% of the long one
        return min < max * 0.6;
    }

    /**
     * Whether {@code other} lies inside the rectangular zone defined by these
     * bounds around {@code center}.
     */
    public boolean contains(BlockPos center, BlockPos other) {
        int dx = other.getX() - center.getX();
        int dz = other.getZ() - center.getZ();
        // east=+X, west=-X, south=+Z, north=-Z
        return dx <= east && dx >= -west && dz <= south && dz >= -north;
    }

    public int getMinRadius() {
        return Math.min(Math.min(north, south), Math.min(east, west));
    }

    public int getMaxRadius() {
        return Math.max(Math.max(north, south), Math.max(east, west));
    }

    @Override
    public String toString() {
        return "N:" + north + " S:" + south + " E:" + east + " W:" + west;
    }
}
