package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.ModDataComponents;
import com.OTCHIM.otchim_science.world.ChaosNodeData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Port of 1.12.2 {@code items/ItemSylvariumIngot} (registry id {@code sylvarium_ingot}).
 * Clean sylvarium turns into the Ag3Kh-coated variant when the carrier stands
 * within 100 blocks of the Chaos Node (checked once per second).
 *
 * <p>1.21.1: the coated state is stored in the {@code sylvarium_coated} data
 * component instead of item metadata.</p>
 */
public class ItemSylvariumIngot extends Item {

    public ItemSylvariumIngot(Properties properties) {
        super(properties);
    }

    public static boolean isCoated(ItemStack stack) {
        return !stack.isEmpty()
                && stack.getItem() instanceof ItemSylvariumIngot
                && stack.getOrDefault(ModDataComponents.SYLVARIUM_COATED.get(), false);
    }

    public static void setCoated(ItemStack stack, boolean coated) {
        if (coated) {
            stack.set(ModDataComponents.SYLVARIUM_COATED.get(), true);
        } else {
            stack.remove(ModDataComponents.SYLVARIUM_COATED.get());
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player)) {
            return;
        }
        // Coated film is permanent
        if (isCoated(stack)) {
            return;
        }
        // Scan once per second
        if (level.getGameTime() % 20 != 0) {
            return;
        }
        ChaosNodeData data = ChaosNodeData.get(level);
        if (data.nodePos != null && level.dimension().equals(data.nodeDimension)) {
            double dx = entity.getX() - (data.nodePos.getX() + 0.5);
            double dz = entity.getZ() - (data.nodePos.getZ() + 0.5);
            if (dx * dx + dz * dz <= 10000.0) { // 100^2
                setCoated(stack, true);
            }
        }
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return super.getDescriptionId(stack) + (isCoated(stack) ? "_coated" : "");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (isCoated(stack)) {
            tooltip.add(Component.literal("§dПоверхность покрыта пленкой хронида серебра (Ag3Kh)."));
        }
        tooltip.add(Component.literal("§7Сверхпроводящий эфиро-металл."));
        tooltip.add(Component.literal("§bОбладает абсолютно чистой кристаллической решеткой."));
    }
}
