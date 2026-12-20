package com.OTCHIM.otchim_science.block;

import com.OTCHIM.otchim_science.tile.TileManaReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Port of 1.12.2 {@code BlockManaReceiver}: infinite mana sink with stats.
 * Right-click shows reception statistics in chat.
 */
public class BlockManaReceiver extends Block implements EntityBlock {

    public BlockManaReceiver(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileManaReceiver(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof TileManaReceiver receiver) {
                receiver.tick();
            }
        };
    }

    // Right click: show reception statistics
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof TileManaReceiver receiver) {
                player.displayClientMessage(Component.literal("§d[Приёмник маны]"), false);
                player.displayClientMessage(Component.literal(
                        "§7Сейчас: §e" + String.format("%.1f", receiver.getReceivedPerSecond()) + " Ф/с"), false);
                player.displayClientMessage(Component.literal(
                        "§7Всего: §e" + String.format("%.1f", receiver.getReceivedTotal()) + " Ф"), false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
