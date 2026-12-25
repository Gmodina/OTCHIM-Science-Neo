package com.OTCHIM.otchim_science.events;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.entity.EntityHotItem;
import com.OTCHIM.otchim_science.tile.TileManaTemperer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Port of 1.12.2 {@code events/ManaTemperEventHandler}:
 * <ul>
 *   <li>dropped hot items are replaced by {@link EntityHotItem} (temper in water,
 *       melt after the deadline);</li>
 *   <li>hot items left in the player's inventory melt after their deadline;</li>
 *   <li>tooltip lines for hot / tempered items.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class ManaTemperEventHandler {

    private ManaTemperEventHandler() {
    }

    // Dropped hot item -> EntityHotItem
    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) {
            return;
        }
        if (!(event.getEntity() instanceof ItemEntity original)) {
            return;
        }
        if (original instanceof EntityHotItem) {
            return;
        }

        ItemStack stack = original.getItem();
        if (!TileManaTemperer.isHot(stack)) {
            return;
        }

        event.setCanceled(true);
        EntityHotItem hot = new EntityHotItem(original.level(),
                original.getX(), original.getY(), original.getZ(), stack);
        hot.setDeltaMovement(original.getDeltaMovement());
        hot.setDefaultPickUpDelay();
        original.level().addFreshEntity(hot);
    }

    // Hot items in the player's inventory melt after the deadline
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        long now = level.getGameTime();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!TileManaTemperer.isHot(stack)) {
                continue;
            }

            long deadline = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                    .copyTag().getLong(TileManaTemperer.TAG_DEADLINE);
            if (now > deadline) {
                inventory.setItem(i, ItemStack.EMPTY);

                level.sendParticles(ParticleTypes.LARGE_SMOKE,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        30, 0.35, 0.5, 0.35, 0.02);
                level.sendParticles(ParticleTypes.FLAME,
                        player.getX(), player.getY() + 0.8, player.getZ(),
                        12, 0.2, 0.3, 0.2, 0.01);
            }
        }
    }

    // Tooltip lines
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (TileManaTemperer.isHot(stack)) {
            event.getToolTip().add(Component.literal("§cВ процессе мана-закалки"));
            event.getToolTip().add(Component.literal("§cЭкстремально горячее"));
        } else if (TileManaTemperer.isTempered(stack)) {
            event.getToolTip().add(Component.literal("§9Закалено маной"));
        }
    }
}
