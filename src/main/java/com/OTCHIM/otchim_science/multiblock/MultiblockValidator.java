package com.OTCHIM.otchim_science.multiblock;

import com.OTCHIM.otchim_science.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of 1.12.2 {@code multiblock/MultiblockValidator}.
 */
public class MultiblockValidator {

    /** Detailed validation error. */
    public static class ValidationError {
        public final BlockPos pos;
        public final Block expectedBlock;
        public final Block actualBlock;

        public ValidationError(BlockPos pos, Block expectedBlock, Block actualBlock) {
            this.pos = pos;
            this.expectedBlock = expectedBlock;
            this.actualBlock = actualBlock;
        }

        public String getMessage() {
            String expected = describe(expectedBlock);
            String actual = describe(actualBlock);
            return String.format("§c[%d, %d, %d] §7Ожидается: §e%s§7, стоит: §c%s",
                    pos.getX(), pos.getY(), pos.getZ(), expected, actual);
        }

        private static String describe(Block block) {
            // 1.12.2: getTranslationKey().replace("tile.", "").replace(".name", "")
            return block.getDescriptionId().replace("tile.", "").replace("block.", "").replace(".name", "");
        }
    }

    /**
     * Validates the structure and returns the list of errors.
     * An empty list means the structure is valid.
     */
    public static List<ValidationError> validate(Level level, BlockPos controllerPos, MultiblockPattern pattern) {
        List<ValidationError> errors = new ArrayList<>();

        for (MultiblockPattern.PatternEntry entry : pattern.getEntries()) {
            BlockPos targetPos = controllerPos.offset(entry.offset);
            BlockState state = level.getBlockState(targetPos);

            if (state.getBlock() != entry.requiredBlock) {
                errors.add(new ValidationError(targetPos, entry.requiredBlock, state.getBlock()));
            }
        }

        return errors;
    }

    /** Fast check: is the structure valid. */
    public static boolean isValid(Level level, BlockPos controllerPos, MultiblockPattern pattern) {
        return validate(level, controllerPos, pattern).isEmpty();
    }

    /**
     * Checks that the gravitonium rod is fully buried underground.
     * For each of the 5 rod blocks all 4 horizontal neighbours must be
     * solid blocks (not air, not liquid).
     */
    public static boolean isRodUnderground(Level level, BlockPos controllerPos, int rodLength) {
        Direction[] sides = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

        for (int i = 1; i <= rodLength; i++) {
            BlockPos rodPos = controllerPos.below(i);

            BlockState rodState = level.getBlockState(rodPos);
            if (rodState.getBlock() != ModBlocks.GRAVITONIUM_ROD.get()) {
                return false;
            }

            for (Direction facing : sides) {
                BlockPos neighborPos = rodPos.relative(facing);
                BlockState neighborState = level.getBlockState(neighborPos);

                if (neighborState.isAir()) {
                    return false;
                }
                if (!neighborState.getFluidState().isEmpty()) {
                    return false;
                }
            }
        }

        return true;
    }

    /** Returns the rod burial errors (for chat output). */
    public static List<String> validateRodUnderground(Level level, BlockPos controllerPos, int rodLength) {
        List<String> errors = new ArrayList<>();
        Direction[] sides = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

        for (int i = 1; i <= rodLength; i++) {
            BlockPos rodPos = controllerPos.below(i);

            BlockState rodState = level.getBlockState(rodPos);
            if (rodState.getBlock() != ModBlocks.GRAVITONIUM_ROD.get()) {
                errors.add(String.format("§c[%d, %d, %d] §7Ожидается стержень, стоит: §c%s",
                        rodPos.getX(), rodPos.getY(), rodPos.getZ(),
                        rodState.getBlock().getDescriptionId().replace("tile.", "").replace("block.", "").replace(".name", "")));
                continue;
            }

            for (Direction facing : sides) {
                BlockPos neighborPos = rodPos.relative(facing);
                BlockState neighborState = level.getBlockState(neighborPos);

                if (neighborState.isAir() || !neighborState.getFluidState().isEmpty()) {
                    errors.add(String.format("§c[%d, %d, %d] §7Стержень не закопан (рядом %s: §c%s§7)",
                            neighborPos.getX(), neighborPos.getY(), neighborPos.getZ(),
                            facing.getName(),
                            neighborState.getBlock().getDescriptionId().replace("tile.", "").replace("block.", "").replace(".name", "")));
                }
            }
        }

        return errors;
    }
}
