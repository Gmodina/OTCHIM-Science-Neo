package com.OTCHIM.otchim_science;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Block registry. Blocks are ported stage by stage (Stage 3).
 */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(OtchimScience.MODID);

    /**
     * Temporary stub so the Stage 2 worldgen JSON (mana_ore configured/placed
     * features) validates. Replaced by the real {@code BlockManaOre} in
     * Stage 3 (same registry id: {@code otchim_science:mana_ore}).
     */
    public static final DeferredBlock<Block> MANA_ORE = BLOCKS.registerSimpleBlock("mana_ore",
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0F, 3.0F).requiresCorrectToolForDrops());

    private ModBlocks() {
    }
}