package com.OTCHIM.otchim_science.gui;

import com.OTCHIM.otchim_science.ModMenuTypes;
import com.OTCHIM.otchim_science.tile.TileManaInfuser;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Port of 1.12.2 {@code gui/ContainerManaInfuser}: input slot (0) and
 * output slot (1, extraction only) of the Mana Infuser.
 */
public class ManaInfuserMenu extends AbstractContainerMenu {
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;

    private final BlockPos pos;
    /** Client-side block entity (null on the client if the block entity is not present). */
    public final TileManaInfuser te;

    public ManaInfuserMenu(int id, Inventory inv, BlockPos pos) {
        super(ModMenuTypes.MANA_INFUSER.get(), id);
        this.pos = pos;
        this.te = inv.player.level().getBlockEntity(pos) instanceof TileManaInfuser infuser ? infuser : null;
        ItemStackHandler handler = te != null ? te.getInventory() : new ItemStackHandler(2);

        // Slot 0: input
        this.addSlot(new SlotItemHandler(handler, INPUT_SLOT, 74, 35));
        // Slot 1: output (manual insertion forbidden)
        this.addSlot(new SlotItemHandler(handler, OUTPUT_SLOT, 139, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        // Player inventory (slots 2..28)
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) {
                this.addSlot(new Slot(inv, x + y * 9 + 9, 8 + x * 18, 84 + y * 18));
            }
        }
        // Hotbar (slots 29..37)
        for (int x = 0; x < 9; x++) {
            this.addSlot(new Slot(inv, x, 8 + x * 18, 142));
        }
    }

    public BlockPos getPos() {
        return pos;
    }

    /** Opens the infuser GUI for the given player. */
    public static void open(ServerPlayer player, TileManaInfuser infuser) {
        open(player, infuser.getBlockPos());
    }

    /** Opens the infuser GUI for the given player. */
    public static void open(ServerPlayer player, BlockPos pos) {
        player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new ManaInfuserMenu(id, inv, pos),
                        Component.translatable("container.otchim_science.mana_infuser")),
                buf -> buf.writeBlockPos(pos));
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockEntity(pos) instanceof TileManaInfuser
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();

            if (index == INPUT_SLOT || index == OUTPUT_SLOT) {
                // Machine -> player inventory
                if (!this.moveItemStackTo(stack, 2, 38, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // Player inventory -> input slot only (never into the output slot)
                if (!this.moveItemStackTo(stack, INPUT_SLOT, INPUT_SLOT + 1, false)) {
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
