package com.OTCHIM.otchim_science.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.OTCHIM.otchim_science.world.DesertOreFilter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 1.21.1 port of {@code MixinWorldOreFilter}.
 *
 * <p>In 1.12.2 the mixin targeted {@code World.setBlockState}. In 1.21.1 ore
 * features (OreFeature) write straight into {@code LevelChunkSection} via
 * {@code BulkSectionAccess}, and runtime block changes also end up in
 * {@code LevelChunkSection.setBlockState}. Hooking the section method covers
 * both worldgen and runtime block placements.</p>
 *
 * <p>Biome data is read from the section itself (quart coordinates, local
 * 0..15 -> 0..3). Biomes are filled at ChunkStatus.BIOMES, before FEATURES
 * place ores.</p>
 */
@Mixin(LevelChunkSection.class)
public abstract class MixinChunkSectionOreFilter {

    @ModifyVariable(
            method = "setBlockState(IIILnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;",
            at = @At("HEAD"),
            index = 4
    )
    private BlockState otchim$replaceUnwantedOres(BlockState state,
                                                   @Local(argsOnly = true, ordinal = 0) int localX,
                                                   @Local(argsOnly = true, ordinal = 1) int localY,
                                                   @Local(argsOnly = true, ordinal = 2) int localZ) {
        if (state == null) return null;
        LevelChunkSection section = (LevelChunkSection) (Object) this;
        return DesertOreFilter.filter(section, localX, localY, localZ, state);
    }
}
