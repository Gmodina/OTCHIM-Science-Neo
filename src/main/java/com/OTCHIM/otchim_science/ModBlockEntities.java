package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.tile.TileCreativeManaSource;
import com.OTCHIM.otchim_science.tile.TileCreativeWire;
import com.OTCHIM.otchim_science.tile.TileManaReceiver;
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

    private ModBlockEntities() {
    }
}
