package com.OTCHIM.otchim_science.items;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Port of 1.12.2 {@code items/ItemLivingSteel} (registry id {@code living_steel_ingot}).
 */
public class ItemLivingSteel extends Item {

    public ItemLivingSteel(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Живая сталь — сплав, способный к регенерации."));
    }
}
