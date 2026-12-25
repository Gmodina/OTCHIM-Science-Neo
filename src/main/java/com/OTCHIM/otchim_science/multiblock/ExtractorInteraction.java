package com.OTCHIM.otchim_science.multiblock;

import com.OTCHIM.otchim_science.client.StructureHologram;
import com.OTCHIM.otchim_science.gui.ExtractorMenu;
import com.OTCHIM.otchim_science.tile.TileExtractorCore;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Port of 1.12.2 {@code multiblock/ExtractorInteraction}: right-click handler
 * for any block of the extractor structure. Finds the core, shows diagnostics
 * or opens the GUI.
 */
public class ExtractorInteraction {

    /**
     * Handles a right-click on a structure block.
     *
     * @return true if the interaction was handled
     */
    public static boolean handleRightClick(Level level, BlockPos pos, Player player) {
        // === CLIENT: show the structure hologram ===
        if (level.isClientSide) {
            TileExtractorCore core = TileExtractorCore.findCore(level, pos);
            if (core != null) {
                StructureHologram.show(core.getBlockPos(), TileExtractorCore.buildPattern());
            }
            return true;
        }

        // Find the core
        TileExtractorCore core = TileExtractorCore.findCore(level, pos);
        if (core == null) {
            return true;
        }

        // Force-refresh the structure status right now
        core.forceRevalidate();
        BlockPos corePos = core.getBlockPos();

        // === CHECK: DESERT (DEAD ZONE) ===
        if (core.isCenterDesert()) {
            player.sendSystemMessage(Component.literal("§4[КРИТИЧЕСКАЯ ОШИБКА] Экстрактор находится в мёртвой зоне!"));
            player.sendSystemMessage(Component.literal("§cПустыня не содержит маны. Переместите структуру в другой биом."));
            return true;
        }

        // === STRUCTURE DIAGNOSTICS ===
        List<MultiblockValidator.ValidationError> blockErrors =
                MultiblockValidator.validate(level, corePos, TileExtractorCore.buildPattern());
        List<String> rodErrors =
                MultiblockValidator.validateRodUnderground(level, corePos, 5);

        if (!blockErrors.isEmpty() || !rodErrors.isEmpty()) {
            player.sendSystemMessage(Component.literal("§6=== Диагностика экстрактора ==="));

            if (!blockErrors.isEmpty()) {
                player.sendSystemMessage(Component.literal("§eОшибки блоков (" + blockErrors.size() + "):"));
                int limit = Math.min(blockErrors.size(), 10);
                for (int i = 0; i < limit; i++) {
                    player.sendSystemMessage(Component.literal("  " + blockErrors.get(i).getMessage()));
                }
                if (blockErrors.size() > 10) {
                    player.sendSystemMessage(Component.literal("  §7... и ещё " + (blockErrors.size() - 10) + " ошибок"));
                }
            }

            if (!rodErrors.isEmpty()) {
                player.sendSystemMessage(Component.literal("§eОшибки стержня:"));
                int limit = Math.min(rodErrors.size(), 5);
                for (int i = 0; i < limit; i++) {
                    player.sendSystemMessage(Component.literal("  " + rodErrors.get(i)));
                }
                if (rodErrors.size() > 5) {
                    player.sendSystemMessage(Component.literal("  §7... и ещё " + (rodErrors.size() - 5) + " ошибок"));
                }
            }

            player.sendSystemMessage(Component.literal("§6==============================="));
            return true;
        }

        // === STRUCTURE IS VALID -> OPEN GUI ===
        if (player instanceof ServerPlayer serverPlayer) {
            ExtractorMenu.open(serverPlayer, corePos);
        }
        return true;
    }
}
