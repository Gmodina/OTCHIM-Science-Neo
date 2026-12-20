package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.tile.TileChaosNode;
import com.OTCHIM.otchim_science.tile.TileCooler;
import com.OTCHIM.otchim_science.tile.TileCreativeManaSource;
import com.OTCHIM.otchim_science.tile.TileCreativeWire;
import com.OTCHIM.otchim_science.tile.TileExtractorCore;
import com.OTCHIM.otchim_science.tile.TileExtractorPort;
import com.OTCHIM.otchim_science.tile.TileManaInfuser;
import com.OTCHIM.otchim_science.tile.TileManaReceiver;
import com.OTCHIM.otchim_science.tile.TileManaTemperer;
import com.OTCHIM.otchim_science.tile.TileSylvariumWire;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Block entity type registry (Stage 3: ported together with the blocks).
 */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, OtchimScience.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileSylvariumWire>> SYLVARIUM_WIRE =
            BLOCK_ENTITY_TYPES.register("sylvarium_wire", () -> BlockEntityType.Builder
                    .of(TileSylvariumWire::new, ModBlocks.SYLVARIUM_WIRE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileCreativeWire>> CREATIVE_WIRE =
            BLOCK_ENTITY_TYPES.register("creative_wire", () -> BlockEntityType.Builder
                    .of(TileCreativeWire::new, ModBlocks.CREATIVE_WIRE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileCreativeManaSource>> CREATIVE_MANA_SOURCE =
            BLOCK_ENTITY_TYPES.register("creative_mana_source", () -> BlockEntityType.Builder
                    .of(TileCreativeManaSource::new, ModBlocks.CREATIVE_MANA_SOURCE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileManaReceiver>> MANA_RECEIVER =
            BLOCK_ENTITY_TYPES.register("mana_receiver", () -> BlockEntityType.Builder
                    .of(TileManaReceiver::new, ModBlocks.MANA_RECEIVER.get()).build(null));

    // ---- Stage 3 machines ----
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileCooler>> COOLER =
            BLOCK_ENTITY_TYPES.register("cooler", () -> BlockEntityType.Builder
                    .of(TileCooler::new, ModBlocks.COOLER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileManaInfuser>> MANA_INFUSER =
            BLOCK_ENTITY_TYPES.register("mana_infuser", () -> BlockEntityType.Builder
                    .of(TileManaInfuser::new, ModBlocks.MANA_INFUSER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileManaTemperer>> MANA_TEMPERER =
            BLOCK_ENTITY_TYPES.register("mana_temperer", () -> BlockEntityType.Builder
                    .of(TileManaTemperer::new, ModBlocks.MANA_TEMPERER.get()).build(null));

    // ---- Stage 3 multiblock extractor + chaos node ----
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileExtractorCore>> EXTRACTOR_CORE =
            BLOCK_ENTITY_TYPES.register("extractor_core", () -> BlockEntityType.Builder
                    .of(TileExtractorCore::new, ModBlocks.EXTRACTOR_CORE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileExtractorPort>> EXTRACTOR_PORT =
            BLOCK_ENTITY_TYPES.register("extractor_port", () -> BlockEntityType.Builder
                    .of(TileExtractorPort::new, ModBlocks.LIVING_STEEL.get(), ModBlocks.SYLVARIUM_TUBES.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileChaosNode>> CHAOS_NODE =
            BLOCK_ENTITY_TYPES.register("chaos_node", () -> BlockEntityType.Builder
                    .of(TileChaosNode::new, ModBlocks.CHAOS_NODE.get()).build(null));

    private ModBlockEntities() {
    }
}
