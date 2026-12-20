package com.OTCHIM.otchim_science.items;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Port of 1.12.2 {@code items/ItemPendantCase} (registry id {@code pendant_case}).
 */
public class ItemPendantCase extends Item {

    public ItemPendantCase(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Защитный корпус из борного стекла."));
        tooltip.add(Component.literal("§8Предохраняет люминий от контакта с водой."));
    }
}
