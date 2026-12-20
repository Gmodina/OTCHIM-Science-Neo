package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.mana.IManaBatteryItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Port of 1.12.2 {@code items/ItemManaBattery}. Three tiers are registered as
 * separate items ({@code small_mana_battery}, {@code medium_mana_battery},
 * {@code large_mana_battery}) that share this class.
 *
 * <p>State is stored in the item's {@code custom_data} component under the same
 * NBT keys as in 1.12.2: {@code CurrentFlux}, {@code IsActive}, {@code BoostValue}.</p>
 */
public class ItemManaBattery extends Item implements IManaBatteryItem {

    public enum Tier {
        SMALL(1350, "small_mana_battery"),
        MEDIUM(2700, "medium_mana_battery"),
        LARGE(5400, "large_mana_battery");

        public final int maxCapacity;
        public final String registryName;

        Tier(int maxCapacity, String registryName) {
            this.maxCapacity = maxCapacity;
            this.registryName = registryName;
        }
    }

    private static final String TAG_FLUX = "CurrentFlux";
    private static final String TAG_ACTIVE = "IsActive";
    private static final String TAG_BOOST = "BoostValue";

    private final Tier tier;

    public ItemManaBattery(Properties properties, Tier tier) {
        super(properties);
        this.tier = tier;
    }

    public Tier getTier() {
        return tier;
    }

    // ---------------------------------------------------------------- NBT helpers

    private static CompoundTag copyTag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    private static void saveTag(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    // ---------------------------------------------------------------- IManaBatteryItem

    @Override
    public int getCapacity(ItemStack stack) {
        return tier.maxCapacity;
    }

    @Override
    public int getCurrentFlux(ItemStack stack) {
        return copyTag(stack).getInt(TAG_FLUX);
    }

    @Override
    public void setCurrentFlux(ItemStack stack, int flux) {
        CompoundTag tag = copyTag(stack);
        tag.putInt(TAG_FLUX, Math.max(0, Math.min(flux, getCapacity(stack))));
        saveTag(stack, tag);
    }

    @Override
    public boolean isActive(ItemStack stack) {
        return copyTag(stack).getBoolean(TAG_ACTIVE);
    }

    public void setActive(ItemStack stack, boolean active) {
        CompoundTag tag = copyTag(stack);
        tag.putBoolean(TAG_ACTIVE, active);
        saveTag(stack, tag);
    }

    @Override
    public int getBoostValue(ItemStack stack) {
        return copyTag(stack).getInt(TAG_BOOST);
    }

    public void setBoostValue(ItemStack stack, int value) {
        CompoundTag tag = copyTag(stack);
        tag.putInt(TAG_BOOST, value);
        saveTag(stack, tag);
    }

    // ---------------------------------------------------------------- behaviour

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) {
                // Shift+Right click: cycle the boost 0 -> 5 -> ... -> 50 -> 0
                int newBoost = (getBoostValue(stack) + 5) % 55;
                setBoostValue(stack, newBoost);
                player.displayClientMessage(Component.literal("§bНадбавка Пси: +" + newBoost), true);
            } else {
                // Right click: toggle the active state
                boolean active = isActive(stack);
                setActive(stack, !active);
                player.displayClientMessage(Component.literal(active ? "§cДеактивирован" : "§aАктивирован"), true);
            }
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) {
            return;
        }
        if (!isActive(stack)) {
            return;
        }
        if (level.getGameTime() % 20 != 0) {
            return;
        }
        int boost = getBoostValue(stack);
        if (boost <= 0) {
            return;
        }
        int newFlux = getCurrentFlux(stack) - boost;
        if (newFlux <= 0) {
            setCurrentFlux(stack, 0);
            setActive(stack, false);
            player.displayClientMessage(Component.literal("§cАккумулятор разряжен!"), true);
        } else {
            setCurrentFlux(stack, newFlux);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int current = getCurrentFlux(stack);
        int max = getCapacity(stack);
        tooltip.add(Component.literal("§7Ёмкость: §e" + current + " / " + max + " §7Ф"));
        tooltip.add(Component.literal("§7Надбавка к Пси: §b+" + getBoostValue(stack)));
        tooltip.add(Component.literal(isActive(stack) ? "§a● Активен" : "§c● Неактивен"));
    }
}
