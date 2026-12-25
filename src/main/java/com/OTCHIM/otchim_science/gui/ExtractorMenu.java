package com.OTCHIM.otchim_science.gui;

import com.OTCHIM.otchim_science.ModMenuTypes;
import com.OTCHIM.otchim_science.tile.TileExtractorCore;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Port of 1.12.2 {@code gui/ContainerExtractor}: single TNT fuel slot (0)
 * of the multiblock extractor core.
 */
public class ExtractorMenu extends AbstractContainerMenu {
    public static final int FUEL_SLOT = 0;

    private final BlockPos pos;
    /** Client-side block entity (null on the client if the block entity is not present). */
    public final TileExtractorCore te;

    public ExtractorMenu(int id, Inventory inv, BlockPos pos) {
        super(ModMenuTypes.EXTRACTOR.get(), id);
        this.pos = pos;
        this.te = inv.player.level().getBlockEntity(pos) instanceof TileExtractorCore core ? core : null;
        IItemHandler handler = te != null ? te.getInventory() : new ItemStackHandler(1);

        // Fuel slot (TNT only)
        this.addSlot(new SlotItemHandler(handler, FUEL_SLOT, 80, 60) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.TNT);
            }
        });

        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) {
                this.addSlot(new Slot(inv, x + y * 9 + 9, 8 + x * 18, 84 + y * 18));
            }
        }
        for (int x = 0; x < 9; x++) {
            this.addSlot(new Slot(inv, x, 8 + x * 18, 142));
        }
    }

    public BlockPos getPos() {
        return pos;
    }

    /** Opens the extractor GUI for the given player. */
    public static void open(ServerPlayer player, TileExtractorCore core) {
        open(player, core.getBlockPos());
    }

    /** Opens the extractor GUI for the given player. */
    public static void open(ServerPlayer player, BlockPos pos) {
        player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new ExtractorMenu(id, inv, pos),
                        Component.translatable("container.otchim_science.extractor")),
                buf -> buf.writeBlockPos(pos));
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockEntity(pos) instanceof TileExtractorCore
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();

            if (index == FUEL_SLOT) {
                // Fuel slot -> player inventory
                if (!this.moveItemStackTo(stack, 1, 37, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // Player inventory -> fuel slot (TNT only)
                if (stack.is(Items.TNT)) {
                    if (!this.moveItemStackTo(stack, FUEL_SLOT, FUEL_SLOT + 1, false)) {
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
        }
        return result;
    }
}
