package com.OTCHIM.otchim_science.gui;

import com.OTCHIM.otchim_science.ModMenuTypes;
import com.OTCHIM.otchim_science.items.ItemChaosium;
import com.OTCHIM.otchim_science.items.ItemLeadCase;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Port of 1.12.2 {@code gui/ContainerLeadCase}: one Chaosium Shard slot (0)
 * backed by the {@code lead_case_content} component of the held Lead Case,
 * plus the player inventory.
 */
public class LeadCaseMenu extends AbstractContainerMenu {
    public static final int CASE_SLOT = 0;

    private final InteractionHand hand;
    private final ItemStack caseStack;
    private final ItemStackHandler handler;

    public LeadCaseMenu(int id, Inventory inv, InteractionHand hand) {
        super(ModMenuTypes.LEAD_CASE.get(), id);
        this.hand = hand;
        this.caseStack = inv.player.getItemInHand(hand);
        this.handler = ItemLeadCase.getHandler(caseStack);

        // Chaosium slot (centered)
        this.addSlot(new SlotItemHandler(handler, 0, 80, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ItemChaosium;
            }
        });

        // Player inventory
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) {
                this.addSlot(new Slot(inv, x + y * 9 + 9, 8 + x * 18, 84 + y * 18));
            }
        }
        // Hotbar
        for (int x = 0; x < 9; x++) {
            this.addSlot(new Slot(inv, x, 8 + x * 18, 142));
        }
    }

    public ItemStack getCaseStack() {
        return caseStack;
    }

    /** Opens the Lead Case GUI for the case held in the given hand. */
    public static void open(ServerPlayer player, InteractionHand hand) {
        player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new LeadCaseMenu(id, inv, hand),
                        Component.translatable("container.otchim_science.lead_case")),
                buf -> buf.writeEnum(hand));
    }

    @Override
    public boolean stillValid(Player player) {
        // The player must still hold the same case in the hand used to open it
        ItemStack held = player.getItemInHand(hand);
        return held == caseStack
                || (!held.isEmpty() && ItemStack.isSameItemSameComponents(held, caseStack));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();

            if (index == CASE_SLOT) {
                // Case -> player inventory
                if (!this.moveItemStackTo(stack, 1, 37, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (stack.getItem() instanceof ItemChaosium) {
                    if (!this.moveItemStackTo(stack, CASE_SLOT, CASE_SLOT + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY;
                }
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (stack.getCount() == result.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return result;
    }
}
