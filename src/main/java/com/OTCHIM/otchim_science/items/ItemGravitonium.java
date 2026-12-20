package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.entity.EntityGravitoniumItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Port of 1.12.2 {@code items/ItemGravitonium} (registry id {@code gravitonium_ingot},
 * stack size 1): a heavy dropped item that uses {@link EntityGravitoniumItem}.
 */
public class ItemGravitonium extends Item {
    public ItemGravitonium(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return true;
    }

    @Override
    public Entity createEntity(Level level, Entity location, ItemStack stack) {
        EntityGravitoniumItem customItem = new EntityGravitoniumItem(level,
                location.getX(), location.getY(), location.getZ(), stack);
        if (location instanceof ItemEntity original) {
            customItem.setDeltaMovement(original.getDeltaMovement());
            customItem.setDefaultPickUpDelay();
        }
        return customItem;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Облучённый маной осмий."));
        tooltip.add(Component.literal("§6Эффект 'Сила' облегчает ношу."));
        tooltip.add(Component.literal("§8'Как будто ж/д вагон держу!'"));
    }
}
