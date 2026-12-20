package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.block.BlockGravitoniumBlock;
import com.OTCHIM.otchim_science.block.BlockGravitoniumRod;
import com.OTCHIM.otchim_science.block.BlockManaOre;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Block registry. Blocks are ported stage by stage (Stage 3).
 */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OtchimScience.MODID);

    /** Port of 1.12.2 {@code BlockManaOre} (was a plain stub in Stage 2 for worldgen JSON). */
    public static final DeferredBlock<BlockManaOre> MANA_ORE = BLOCKS.register("mana_ore",
            () -> new BlockManaOre(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.0F, 5.0F)
                    .requiresCorrectToolForDrops()));

    /** Port of 1.12.2 {@code BlockGravitoniumBlock} (falling metal block). */
    public static final DeferredBlock<BlockGravitoniumBlock> GRAVITONIUM_BLOCK = BLOCKS.register("gravitonium_block",
            () -> new BlockGravitoniumBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(100.0F, 1000.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    /** Port of 1.12.2 {@code BlockGravitoniumRod} (thin vertical rod). */
    public static final DeferredBlock<BlockGravitoniumRod> GRAVITONIUM_ROD = BLOCKS.register("gravitonium_rod",
            () -> new BlockGravitoniumRod(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(70.0F, 1000.0F)
                    .noOcclusion()));

    private ModBlocks() {
    }
}
