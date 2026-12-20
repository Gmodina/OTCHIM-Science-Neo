package com.OTCHIM.otchim_science.items;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;

/**
 * Port of 1.12.2 {@code items/ItemGravitoniumBoots}: diamond-like boots with
 * 2048 durability, 100% knockback resistance (from the {@code gravitonium}
 * armor material) and a weight effect: Slowness IV while worn.
 */
public class ItemGravitoniumBoots extends ArmorItem {

    public ItemGravitoniumBoots(Holder<ArmorMaterial> material, ArmorItem.Type type, Properties properties) {
        super(material, type, properties);
    }

    // ==========================================
    // 1. WEIGHT EFFECT (SLOWNESS)
    // ==========================================

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide && entity instanceof Player player
                && player.getItemBySlot(EquipmentSlot.FEET) == stack) {
            // The boots apply Slowness IV (amplifier 3), ambient, no particles
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3, true, false));
        }
    }
}
