package com.OTCHIM.otchim_science.items;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Port of 1.12.2 {@code items/ItemLuminiumBullet} (registry id {@code lumidium_bullet}).
 */
public class ItemLuminiumBullet extends Item {

    public ItemLuminiumBullet(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Патроны из §bлюминия"));
        tooltip.add(Component.literal("Не бойтесь, гильза защищает §bлюминиевую §fчасть от влаги"));
    }
}
