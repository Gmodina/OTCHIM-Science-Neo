package com.OTCHIM.otchim_science.items;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Port of 1.12.2 {@code items/ItemArcanium} (registry id {@code arcanium_ingot}):
 * a lead ingot irradiated with mana. Once every 20 seconds, if the carrier is
 * below experience level 15, it turns back into a lead ingot.
 *
 * <p>1.12.2 OreDictionary {@code ingotLead} is replaced by the common tag
 * {@code c:ingots/lead}.</p>
 */
public class ItemArcanium extends Item {
    private static final TagKey<Item> LEAD_INGOT_TAG =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/lead"));

    public ItemArcanium(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }
        if (level.getGameTime() % 400 != 0) {
            return;
        }
        if (player.experienceLevel >= 15) {
            return;
        }
        Optional<HolderSet.Named<Item>> leadOres = BuiltInRegistries.ITEM.getTag(LEAD_INGOT_TAG);
        if (leadOres.isEmpty() || leadOres.get().size() == 0) {
            return;
        }
        // Pick the first lead ingot that is not arcanium itself
        Holder<Item> leadItem = null;
        for (Holder<Item> holder : leadOres.get()) {
            if (holder.value() != stack.getItem()) {
                leadItem = holder;
                break;
            }
        }
        if (leadItem == null) {
            return;
        }
        ItemStack leadStack = new ItemStack(leadItem.value(), stack.getCount());
        player.getInventory().setItem(slot, leadStack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Слиток свинца, облучённый маной"));
    }
}
