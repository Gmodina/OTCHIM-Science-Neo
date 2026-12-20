package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.OtchimScience;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Port of 1.12.2 {@code items/ItemAetherCarbon} (registry id {@code aether_carbon}).
 * Once every 20 seconds, unless the carrier wears a gas mask from HBM's mod,
 * "lung crystallization" advances one level and permanently (until respawn)
 * lowers max health by 2 HP per level.
 */
public class ItemAetherCarbon extends Item {
    /** Attribute modifier id (1.12.2 used a fixed UUID). */
    private static final ResourceLocation LUNG_CRYSTAL_ID =
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "lung_crystallization");
    /** Key stored in the player's persistent data. */
    private static final String NBT_KEY = "wastelands_lung_crystal_level";

    /** Gas mask item ids (from other mods). */
    private static final Set<String> GASMASK_IDS = new HashSet<>(Arrays.asList(
            "hbm:gas_mask",
            "hbm:gas_mask_m65",
            "hbm:gas_mask_olde",
            "hbm:mask_piss",
            "hbm:euphemium_helmet",
            "hbm:dns_helmet",
            "hbm:fau_helmet",
            "hbm:ncrpa_helmet",
            "hbm:rpa_helmet",
            "hbm:hev_helmet",
            "hbm:ajro_helmet",
            "hbm:ajr_helmet",
            "hbm:envsuit_helmet",
            "hbm:taurun_helmet",
            "hbm:trenchmaster_helmet",
            "hbm:steamsuit_helmet",
            "hbm:t51_helmet",
            "hbm:schrabidium_helmet",
            "hbm:hazmat_paa_helmet",
            "hbm:liquidator_helmet",
            "hbm:hazmat_helmet_grey",
            "hbm:hazmat_helmet_red",
            "hbm:hazmat_helmet"
    ));

    public ItemAetherCarbon(Properties properties) {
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
        if (isWearingGasmask(player)) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        int lungLevel = data.getInt(NBT_KEY) + 1;
        data.putInt(NBT_KEY, lungLevel);

        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.removeModifier(LUNG_CRYSTAL_ID);
            // 1 heart = 2 HP; -2 HP per crystallization level (transient: resets on respawn like old EntityData).
            maxHealth.addTransientModifier(new AttributeModifier(LUNG_CRYSTAL_ID, -2.0 * lungLevel,
                    AttributeModifier.Operation.ADD_VALUE));
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    private static boolean isWearingGasmask(Player player) {
        if (GASMASK_IDS.isEmpty()) {
            return false;
        }
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (head.isEmpty()) {
            return false;
        }
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(head.getItem());
        return GASMASK_IDS.contains(key.toString().toLowerCase(Locale.ROOT));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7Обычный углерод, прошедший через облучение маной."));
    }
}
