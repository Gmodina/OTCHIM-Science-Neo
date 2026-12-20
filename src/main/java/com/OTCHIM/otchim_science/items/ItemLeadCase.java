package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.ModDataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Port of 1.12.2 {@code items/ItemLeadCase} (registry id {@code lead_case}):
 * a single-slot container that only accepts Chaosium Shards.
 *
 * <p>1.21.1: the content is stored in the {@code lead_case_content} data
 * component; the item handler capability is registered in
 * {@code ModCapabilities}. The GUI is ported in Stage 5.</p>
 */
public class ItemLeadCase extends Item {

    public ItemLeadCase(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            // TODO Stage 5: open the Lead Case GUI (ContainerLeadCase)
        }
        return InteractionResultHolder.success(stack);
    }

    /** Returns the shard stored in the case (or an empty stack). */
    public static ItemStack getContained(ItemStack caseStack) {
        if (!(caseStack.getItem() instanceof ItemLeadCase)) {
            return ItemStack.EMPTY;
        }
        return caseStack.getOrDefault(ModDataComponents.LEAD_CASE_CONTENT.get(), ItemStack.EMPTY);
    }

    /** Creates an item handler bound to the given lead case stack. */
    public static ItemStackHandler getHandler(ItemStack caseStack) {
        ItemStackHandler handler = new ItemStackHandler(1) {
            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return stack.getItem() instanceof ItemChaosium;
            }

            @Override
            protected void onContentsChanged(int slot) {
                ItemStack content = this.getStackInSlot(slot);
                if (content.isEmpty()) {
                    caseStack.remove(ModDataComponents.LEAD_CASE_CONTENT.get());
                } else {
                    caseStack.set(ModDataComponents.LEAD_CASE_CONTENT.get(), content.copyWithCount(1));
                }
            }
        };
        handler.setStackInSlot(0, getContained(caseStack).copy());
        return handler;
    }
}
