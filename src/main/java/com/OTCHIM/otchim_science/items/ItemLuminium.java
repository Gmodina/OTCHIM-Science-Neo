package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.entity.EntityLuminiumItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Port of 1.12.2 {@code items/ItemLuminium} (registry id {@code luminium},
 * stack size 64): dropped luminium reacts with water/rain via
 * {@link EntityLuminiumItem}.
 */
public class ItemLuminium extends Item {
    public ItemLuminium(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return true;
    }

    @Override
    public Entity createEntity(Level level, Entity location, ItemStack stack) {
        EntityLuminiumItem customItem = new EntityLuminiumItem(level,
                location.getX(), location.getY(), location.getZ(), stack);

        if (location instanceof ItemEntity original) {
            customItem.setDeltaMovement(original.getDeltaMovement());
            customItem.setPickUpDelay(20);
            // Copy the recursion flag if it was set on the original ItemEntity
            if (original.getPersistentData().getBoolean("SpawnedByImplosion")) {
                customItem.getPersistentData().putBoolean("SpawnedByImplosion", true);
            }
        }
        return customItem;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§bСплав эфиро-лития."));
        tooltip.add(Component.literal("§bВ отличие от своего родителя, не высвобождает энергию при контакте с водой"));
    }
}
