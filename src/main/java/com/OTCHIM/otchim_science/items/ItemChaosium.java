package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.ModDamageTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Port of 1.12.2 {@code items/ItemChaosium} (registry id {@code chaosium_shard},
 * stack size 16): the Chaosium Shard. Ages items in the carrier's inventory and
 * damages the carrier with chrono-decay when more than 4 shards are held.
 *
 * <p>Stage 3: the chrono-decay damage is ported. The item aging branch that
 * needs {@code ItemLeadCase} and {@code ItemSylvariumIngot} (coated sylarium)
 * is completed in Stage 4 together with those items.</p>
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
        // TODO Stage 4: implement once ItemLeadCase / ItemSylvariumIngot exist.
        if (level.getGameTime() % 400 == 0) {
            // aging is completed together with the Stage 4 items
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

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§4Элемент Судного Дня."));
        tooltip.add(Component.literal("§cИзлучает хроно-частицы"));
    }
}
