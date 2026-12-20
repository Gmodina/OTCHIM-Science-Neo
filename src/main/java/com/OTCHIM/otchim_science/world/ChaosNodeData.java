package com.OTCHIM.otchim_science.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Port of 1.12.2 {@code world/ChaosNodeData} (WorldSavedData): remembers the
 * Chaos Node position and dimension in the level's data storage, so it is
 * available even when the node's chunk is unloaded.
 */
public class ChaosNodeData extends SavedData {
    private static final String DATA_NAME = "otchim_chaos_node";
    private static final SavedData.Factory<ChaosNodeData> FACTORY =
            new SavedData.Factory<>(ChaosNodeData::new, ChaosNodeData::load);

    public BlockPos nodePos = null;
    public ResourceKey<Level> nodeDimension = null;

    public ChaosNodeData() {
    }

    // ------------------------------------------------------------------ load

    public static ChaosNodeData load(CompoundTag tag, HolderLookup.Provider registries) {
        ChaosNodeData data = new ChaosNodeData();
        if (tag.contains("nodePos")) {
            data.nodePos = BlockPos.of(tag.getLong("nodePos"));
            ResourceLocation dim = ResourceLocation.tryParse(tag.getString("nodeDim"));
            if (dim != null) {
                data.nodeDimension = ResourceKey.create(Registries.DIMENSION, dim);
            }
        }
        return data;
    }

    /** Gets (or creates) the data for the given level. */
    public static ChaosNodeData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    /** Convenience overload matching the 1.12.2 signature. */
    public static ChaosNodeData get(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            return get(serverLevel);
        }
        return new ChaosNodeData();
    }

    /** Stores the node position/dimension and marks the data dirty. */
    public void setNode(BlockPos pos, ResourceKey<Level> dimension) {
        this.nodePos = pos.immutable();
        this.nodeDimension = dimension;
        this.setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (nodePos != null) {
            tag.putLong("nodePos", nodePos.asLong());
        }
        if (nodeDimension != null) {
            tag.putString("nodeDim", nodeDimension.location().toString());
        }
        return tag;
    }
}