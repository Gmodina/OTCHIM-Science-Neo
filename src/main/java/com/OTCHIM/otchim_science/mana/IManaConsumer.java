package com.OTCHIM.otchim_science.mana;

/**
 * Interface for blocks that consume mana (consumers).
 * Ported from 1.12.2 {@code mana/IManaConsumer}.
 */
public interface IManaConsumer {
    /**
     * Inserts mana into the consumer.
     *
     * @param amount   how much to insert
     * @param simulate if true - only measure, don't actually change anything
     * @return how much was actually accepted
     */
    float insertMana(float amount, boolean simulate);

    /** Whether the consumer can accept mana right now. */
    boolean canAcceptMana();
}
