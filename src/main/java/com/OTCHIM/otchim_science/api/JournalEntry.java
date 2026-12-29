package com.OTCHIM.otchim_science.api;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * A single entry of the Research Journal (2.5.0).
 *
 * @param id    unique entry id
 * @param title entry title shown in the journal list
 * @param body  entry text in the journal markdown dialect:
 *              {@code # / ## / ###} headings, {@code **bold**}, {@code *italic*},
 *              {@code __underline__}, {@code ~~strike~~}, {@code `code`},
 *              {@code [color=#RRGGBB]colored text[/color]}, {@code - } lists,
 *              {@code > } quotes, {@code ---} separators and
 *              {@code ![caption](namespace:path/to/texture)} images
 */
public record JournalEntry(ResourceLocation id, String title, String body) {
    public static final StreamCodec<RegistryFriendlyByteBuf, JournalEntry> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, JournalEntry::id,
            ByteBufCodecs.STRING_UTF8, JournalEntry::title,
            ByteBufCodecs.STRING_UTF8, JournalEntry::body,
            JournalEntry::new);
}
