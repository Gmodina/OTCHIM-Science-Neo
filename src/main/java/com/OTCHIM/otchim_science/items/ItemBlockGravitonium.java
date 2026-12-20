package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.entity.EntityGravitoniumItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Port of 1.12.2 {@code items/ItemBlockGravitonium}: the Gravitonium Block
 * item drops as a heavy {@link EntityGravitoniumItem} (stack size 64).
 */
public class ItemBlockGravitonium extends BlockItem {

    public ItemBlockGravitonium(Block block, Properties properties) {
        super(block, properties);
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
}
