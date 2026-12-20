package com.OTCHIM.otchim_science.mana;

import net.minecraft.core.BlockPos;

/**
 * Provider of extra world mana in an area (in 1.12.2 this was implemented by
 * {@code TileExtractorCore}, and ManaManager iterated all loaded tile
 * entities). In 1.21.1 there is no "loaded tile entity list", so providers
 * register themselves with {@link ManaManager} on load/unload instead.
 */
public interface IManaBonusProvider {
    /** Extra mana this provider adds at the given position (0 if out of range). */
    float getEffectiveManaAt(BlockPos pos);
}