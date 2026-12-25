package com.OTCHIM.otchim_science.items;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * Immutable value stored in the {@code lead_case_content} data component.
 *
 * <p>A raw {@link ItemStack} cannot be used as a data component value directly:
 * {@code ItemStack} does not implement {@code equals}/{@code hashCode} and is
 * mutable, which NeoForge rejects at runtime. This record wraps the stack and
 * compares/hashes it by item and components ({@link ItemStack#matches} /
 * {@link ItemStack#hashItemAndComponents}).</p>
 */
public record LeadCaseContent(ItemStack stack) {
    public static final LeadCaseContent EMPTY = new LeadCaseContent(ItemStack.EMPTY);

    public static final Codec<LeadCaseContent> CODEC =
            ItemStack.OPTIONAL_CODEC.xmap(LeadCaseContent::new, LeadCaseContent::stack);

    public static final StreamCodec<RegistryFriendlyByteBuf, LeadCaseContent> STREAM_CODEC =
            ItemStack.OPTIONAL_STREAM_CODEC.map(LeadCaseContent::new, LeadCaseContent::stack);

    public LeadCaseContent {
        stack = stack == null ? ItemStack.EMPTY : stack;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        return o instanceof LeadCaseContent other && ItemStack.matches(this.stack, other.stack);
    }

    @Override
    public int hashCode() {
        return ItemStack.hashItemAndComponents(this.stack);
    }
}
