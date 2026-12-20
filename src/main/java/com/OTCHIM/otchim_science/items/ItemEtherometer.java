package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.mana.ManaManager;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of 1.12.2 {@code items/ItemEtherometer} (registry id {@code etherometer}):
 * right click reports the current atmospheric mana ("Psi") level of the player.
 */
public class ItemEtherometer extends Item {

    public ItemEtherometer(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            int mana = (int) ManaManager.getEffectivePsiForPlayer(player);
            String message = String.format("§b[Эфирометр] §fТекущий уровень маны в атмосфере: §d%d Ψ", mana);
            player.displayClientMessage(Component.literal(message), false);
        }
        // 1 second cooldown to avoid chat spam
        player.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.success(stack);
    }
}
