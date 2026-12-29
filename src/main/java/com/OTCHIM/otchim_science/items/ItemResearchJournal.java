package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.network.PacketRequestJournal;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Research Journal item (2.5.0): right-click opens the player's journal UI.
 * The journal data itself is stored per player (see {@code api.JournalAPI}),
 * the item is only an access key.
 */
public class ItemResearchJournal extends Item {

    public ItemResearchJournal(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            PacketRequestJournal.sendToServer();
            com.OTCHIM.otchim_science.client.journal.ClientJournalOpener.open();
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§6Засаленный дневник исследователя."));
        tooltip.add(Component.literal("§7ПКМ — открыть записи"));
    }
}
