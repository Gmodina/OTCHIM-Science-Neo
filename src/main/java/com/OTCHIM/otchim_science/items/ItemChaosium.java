package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.ModDamageTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Port of 1.12.2 {@code items/ItemChaosium} (registry id {@code chaosium_shard},
 * stack size 16): the Chaosium Shard. Ages items in the carrier's inventory and
 * damages the carrier with chrono-decay when more than 4 shards are held.
 */
public class ItemChaosium extends Item {

    public ItemChaosium(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player)) {
            return;
        }
        int count = stack.getCount();

        // 1. ITEM AGING (every 20 seconds / 400 ticks)
        if (level.getGameTime() % 400 == 0) {
            // Chance: base 5% + 5% per shard in the stack (1 = 10%, 16 = 85%)
            float chance = Math.min(1.0f, 0.05f + (count * 0.05f));
            Inventory inventory = player.getInventory();

            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack invStack = inventory.getItem(i);

                // Skip empty slots, chaosium itself and the lead case
                if (invStack.isEmpty()
                        || invStack.getItem() instanceof ItemChaosium
                        || invStack.getItem() instanceof ItemLeadCase) {
                    continue;
                }

                // Coated / clean sylvarium: one ingot at a time turns into the coated variant
                if (invStack.getItem() instanceof ItemSylvariumIngot) {
                    if (ItemSylvariumIngot.isCoated(invStack)) {
                        continue; // Ag3Kh film is fully immune
                    }
                    if (level.random.nextFloat() < chance) {
                        ItemStack coated = invStack.copyWithCount(1);
                        ItemSylvariumIngot.setCoated(coated, true);
                        invStack.shrink(1);
                        if (invStack.isEmpty()) {
                            inventory.setItem(i, coated);
                        } else {
                            inventory.setItem(i, invStack);
                            mergeOrAddToInventory(player, coated);
                        }
                    }
                    continue; // no standard aging for sylvarium
                }

                if (level.random.nextFloat() < chance) {
                    if (invStack.isDamageableItem()) {
                        // Wear 10 durability; if it breaks, the item turns to dust
                        invStack.setDamageValue(invStack.getDamageValue() + 10);
                        if (invStack.getDamageValue() > invStack.getMaxDamage()) {
                            invStack.shrink(1);
                        }
                        inventory.setItem(i, invStack);
                    } else {
                        // Items without durability are simply destroyed
                        invStack.shrink(1);
                        inventory.setItem(i, invStack);
                    }
                }
            }
        }

        // 2. DAMAGE (if there are more than 4 shards in the stack)
        if (count > 4) {
            // Base interval 200 ticks (10 s); each shard above 4 reduces it by 15 ticks,
            // minimum interval 20 ticks (1 s).
            int damageInterval = Math.max(20, 200 - ((count - 4) * 15));

            if (level.getGameTime() % damageInterval == 0) {
                player.hurt(level.damageSources().source(ModDamageTypes.CHRONO_DECAY), 5.5F);
            }
        }
    }

    /**
     * Tries to merge the stack into existing stacks of the same item/components,
     * then into empty slots, and drops the remainder if the inventory is full.
     */
    private static void mergeOrAddToInventory(Player player, ItemStack toAdd) {
        Inventory inventory = player.getInventory();

        // 1. Existing stacks of the same item with matching components
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (toAdd.isEmpty()) {
                return;
            }
            ItemStack invStack = inventory.getItem(i);
            if (!invStack.isEmpty()
                    && ItemStack.isSameItemSameComponents(invStack, toAdd)
                    && invStack.getCount() < invStack.getMaxStackSize()) {
                int space = invStack.getMaxStackSize() - invStack.getCount();
                int toMove = Math.min(space, toAdd.getCount());
                invStack.grow(toMove);
                toAdd.shrink(toMove);
                inventory.setItem(i, invStack);
            }
        }

        // 2. Empty slots
        if (!toAdd.isEmpty()) {
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                if (toAdd.isEmpty()) {
                    return;
                }
                if (inventory.getItem(i).isEmpty()) {
                    inventory.setItem(i, toAdd.copy());
                    toAdd.setCount(0);
                }
            }
        }

        // 3. Inventory full — drop the remainder
        if (!toAdd.isEmpty()) {
            player.drop(toAdd, false);
        }
    }

    public static int getSaturation(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemChaosium)) {
            return 0;
        }
        return stack.getOrDefault(com.OTCHIM.otchim_science.ModDataComponents.CHAOSIUM_SATURATION.get(), 0);
    }

    public static void setSaturation(ItemStack stack, int saturation) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemChaosium)) {
            return;
        }
        stack.set(com.OTCHIM.otchim_science.ModDataComponents.CHAOSIUM_SATURATION.get(), net.minecraft.util.Mth.clamp(saturation, 0, 10000));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§4Элемент Судного Дня."));
        tooltip.add(Component.literal("§cИзлучает хроно-частицы"));
    }
}
