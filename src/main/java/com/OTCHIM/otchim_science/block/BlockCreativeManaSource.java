package com.OTCHIM.otchim_science.block;

import com.OTCHIM.otchim_science.tile.TileCreativeManaSource;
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
 * Port of 1.12.2 {@code BlockCreativeManaSource}: creative-only infinite mana
 * source. Right-click adjusts output rate (+100), Shift+right-click (-100).
 */
public class BlockCreativeManaSource extends Block implements EntityBlock {

    public BlockCreativeManaSource(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileCreativeManaSource(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof TileCreativeManaSource source) {
                source.tick();
            }
        };
    }

    // Right click: configure output rate
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof TileCreativeManaSource source) {
                // Shift+right-click decreases, right-click increases
                float delta = player.isShiftKeyDown() ? -100.0F : 100.0F;
                source.adjustOutputRate(delta);

                player.displayClientMessage(Component.literal(
                        "§b[Творческий источник] Отдача: §e" + String.format("%.0f", source.getOutputRate()) + " Ф/с"), false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
