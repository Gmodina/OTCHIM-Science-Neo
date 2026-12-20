package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.block.BlockAnthracene;
import com.OTCHIM.otchim_science.block.BlockChaosNode;
import com.OTCHIM.otchim_science.block.BlockCooler;
import com.OTCHIM.otchim_science.block.BlockCreativeManaSource;
import com.OTCHIM.otchim_science.block.BlockCreativeWire;
import com.OTCHIM.otchim_science.block.BlockExtractorCore;
import com.OTCHIM.otchim_science.block.BlockGravitoniumBlock;
import com.OTCHIM.otchim_science.block.BlockGravitoniumRod;
import com.OTCHIM.otchim_science.block.BlockLivingSteel;
import com.OTCHIM.otchim_science.block.BlockManaInfuser;
import com.OTCHIM.otchim_science.block.BlockManaOre;
import com.OTCHIM.otchim_science.block.BlockManaReceiver;
import com.OTCHIM.otchim_science.block.BlockManaTemperer;
import com.OTCHIM.otchim_science.block.BlockSylvariumTubes;
import com.OTCHIM.otchim_science.block.BlockSylvariumWire;
import com.OTCHIM.otchim_science.block.BlockTar;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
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

    // ---- Stage 3 fluids (blocks) ----

    /** Port of 1.12.2 {@code BlockTar} (charcoal_tar liquid block). */
    public static final DeferredBlock<BlockTar> CHARCOAL_TAR = BLOCKS.register("charcoal_tar",
            () -> new BlockTar(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .replaceable()
                    .noCollission()
                    .strength(100.0F)
                    .pushReaction(PushReaction.DESTROY)
                    .noLootTable()
                    .liquid()
                    .sound(SoundType.EMPTY)));

    /** Port of 1.12.2 {@code BlockAnthracene} (liquid_anthracene liquid block). */
    public static final DeferredBlock<BlockAnthracene> LIQUID_ANTHRACENE = BLOCKS.register("liquid_anthracene",
            () -> new BlockAnthracene(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .replaceable()
                    .noCollission()
                    .strength(100.0F)
                    .pushReaction(PushReaction.DESTROY)
                    .noLootTable()
                    .liquid()
                    .sound(SoundType.EMPTY)));

    // ---- Stage 3 wires / mana network ----

    /** Port of 1.12.2 {@code BlockSylvariumWire} (mana wire, connections in blockstate). */
    public static final DeferredBlock<BlockSylvariumWire> SYLVARIUM_WIRE = BLOCKS.register("sylvarium_wire",
            () -> new BlockSylvariumWire(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5F, 5.0F)
                    .noOcclusion()));

    /** Port of 1.12.2 {@code BlockCreativeWire} (creative-only wire, unbreakable). */
    public static final DeferredBlock<BlockCreativeWire> CREATIVE_WIRE = BLOCKS.register("creative_wire",
            () -> new BlockCreativeWire(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(-1.0F, 6000000.0F)
                    .noOcclusion()));

    /** Port of 1.12.2 {@code BlockCreativeManaSource} (creative-only infinite mana source). */
    public static final DeferredBlock<BlockCreativeManaSource> CREATIVE_MANA_SOURCE = BLOCKS.register("creative_mana_source",
            () -> new BlockCreativeManaSource(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(-1.0F, 6000000.0F)));

    /** Port of 1.12.2 {@code BlockManaReceiver} (infinite mana sink with stats). */
    public static final DeferredBlock<BlockManaReceiver> MANA_RECEIVER = BLOCKS.register("mana_receiver",
            () -> new BlockManaReceiver(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(-1.0F, 6000000.0F)));

    // ---- Stage 3 machines ----

    /** Port of 1.12.2 {@code BlockCooler} (cooling module for the infuser). */
    public static final DeferredBlock<BlockCooler> COOLER = BLOCKS.register("cooler",
            () -> new BlockCooler(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0F, 5.0F)));

    /** Port of 1.12.2 {@code BlockManaInfuser} (mana infuser). */
    public static final DeferredBlock<BlockManaInfuser> MANA_INFUSER = BLOCKS.register("mana_infuser",
            () -> new BlockManaInfuser(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0F, 5.0F)));

    /** Port of 1.12.2 {@code BlockManaTemperer} (mana temperer). */
    public static final DeferredBlock<BlockManaTemperer> MANA_TEMPERER = BLOCKS.register("mana_temperer",
            () -> new BlockManaTemperer(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(5.0F, 10.0F)));

    // ---- Stage 3 multiblock extractor + chaos node ----

    /** Port of 1.12.2 {@code BlockLivingSteel} (extractor casing, holds TileExtractorPort). */
    public static final DeferredBlock<BlockLivingSteel> LIVING_STEEL = BLOCKS.register("living_steel_block",
            () -> new BlockLivingSteel(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(5.0F, 10.0F)
                    .sound(SoundType.METAL)));

    /** Port of 1.12.2 {@code BlockSylvariumTubes} (extractor inner block, holds TileExtractorPort). */
    public static final DeferredBlock<BlockSylvariumTubes> SYLVARIUM_TUBES = BLOCKS.register("sylvarium_tubes",
            () -> new BlockSylvariumTubes(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.METAL)));

    /** Port of 1.12.2 {@code BlockExtractorCore} (multiblock controller). */
    public static final DeferredBlock<BlockExtractorCore> EXTRACTOR_CORE = BLOCKS.register("extractor_core",
            () -> new BlockExtractorCore(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(10.0F, 20.0F)
                    .sound(SoundType.METAL)));

    /** Port of 1.12.2 {@code BlockChaosNode} (unbreakable, light level 3 = 0.2 in 1.12). */
    public static final DeferredBlock<BlockChaosNode> CHAOS_NODE = BLOCKS.register("chaos_node",
            () -> new BlockChaosNode(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(-1.0F, 6000000.0F)
                    .lightLevel(state -> 3)
                    .sound(SoundType.STONE)));

    private ModBlocks() {
    }
}
