package com.OTCHIM.otchim_science.block;

import com.OTCHIM.otchim_science.gui.ManaInfuserMenu;
import com.OTCHIM.otchim_science.tile.TileCooler;
import com.OTCHIM.otchim_science.tile.TileManaInfuser;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
 * Port of 1.12.2 {@code BlockCooler}: cooling module.
 * Right-click shows stored energy; Shift+right-click opens the adjacent
 * infuser GUI (wired in Stage 5 together with the menus).
 */
public class BlockCooler extends Block implements EntityBlock {

    public BlockCooler(Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileCooler(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof TileCooler cooler) {
                cooler.tick();
            }
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TileCooler cooler) {
            if (player.isShiftKeyDown()) {
                // Shift+right-click: open the connected Mana Infuser menu
                TileManaInfuser infuser = cooler.getFirstConnectedInfuser();
                if (infuser == null) {
                    player.displayClientMessage(Component.literal("§cНет подключённого наполнителя"), true);
                } else if (player instanceof ServerPlayer serverPlayer) {
                    ManaInfuserMenu.open(serverPlayer, infuser);
                }
            } else {
                String status = cooler.isActive() ? "§a[Активен]" : "[Простаивает]";
                player.displayClientMessage(Component.literal(
                        "§bЭнергия куллера: §f" + cooler.getEnergyStored() + " / " + cooler.getEnergyCapacity()
                                + " FE  " + status), false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}