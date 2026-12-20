package com.OTCHIM.otchim_science.mana;

/**
 * Interface for blocks that provide mana (sources).
 * Ported from 1.12.2 {@code mana/IManaSource}.
 */
public interface IManaSource {
    /**
     * Extracts mana from the source.
     *
     * @param maxAmount how much to try to extract
     * @param simulate  if true - only measure, don't actually change anything
     * @return how much was actually extracted
     */
    float extractMana(float maxAmount, boolean simulate);

    /** Whether the source currently has mana to give. */
    boolean canProvideMana();
}
