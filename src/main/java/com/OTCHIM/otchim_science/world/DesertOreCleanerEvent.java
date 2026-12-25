package com.OTCHIM.otchim_science.world;

import com.OTCHIM.otchim_science.OtchimScience;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Port of 1.12.2 {@code world/DesertOreCleanerEvent}: safety net that removes
 * non-whitelisted ore-like blocks from already generated desert chunks (the
 * mixin prevents them during generation; this cleans old/foreign chunks).
 * Loaded overworld chunks are queued and processed a few per server tick.
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class DesertOreCleanerEvent {
    private static final Set<Long> PENDING_CHUNKS = Collections.synchronizedSet(new HashSet<>());
    private static final int MAX_CHUNKS_PER_TICK = 16;
    private static final int MAX_SCAN_Y = 128;

    /** Blocks skipped during the scan (same list as 1.12.2). */
    private static final Set<Block> SKIP_BLOCKS = Set.of(
            Blocks.AIR, Blocks.CAVE_AIR, Blocks.VOID_AIR, Blocks.STONE, Blocks.SAND,
            Blocks.SANDSTONE, Blocks.BEDROCK, Blocks.WATER, Blocks.LAVA,
            Blocks.GRAVEL, Blocks.DIRT, Blocks.GRASS_BLOCK);

    private DesertOreCleanerEvent() {
    }

    // Queue a chunk when it loads
    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        if (!(event.getChunk() instanceof LevelChunk chunk) || chunk.isEmpty()) {
            return;
        }
        PENDING_CHUNKS.add(chunkKey(chunk.getPos().x, chunk.getPos().z));
    }

    // Process at the end of the server tick
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING_CHUNKS.isEmpty()) {
            return;
        }

        // Take at most MAX_CHUNKS_PER_TICK chunks so the tick is not stalled
        List<Long> toProcess = new ArrayList<>();
        synchronized (PENDING_CHUNKS) {
            Iterator<Long> it = PENDING_CHUNKS.iterator();
            while (it.hasNext() && toProcess.size() < MAX_CHUNKS_PER_TICK) {
                toProcess.add(it.next());
                it.remove();
            }
        }

        ServerLevel overworld = event.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return;
        }
        for (long key : toProcess) {
            processChunk(overworld, keyX(key), keyZ(key));
        }
    }

    private static void processChunk(ServerLevel level, int chunkX, int chunkZ) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
        if (chunk == null || chunk.isEmpty()) {
            return;
        }

        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int minY = level.getMinBuildHeight();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        List<BlockPos> removed = new ArrayList<>();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int wx = baseX + x;
                int wz = baseZ + z;

                // Biome lookup from chunk data (no neighbour access)
                Holder<Biome> biome = level.getBiome(pos.set(wx, minY, wz));
                if (!biome.is(Biomes.DESERT)) {
                    continue;
                }

                for (int y = minY; y <= MAX_SCAN_Y; y++) {
                    pos.set(wx, y, wz);
                    BlockState state = chunk.getBlockState(pos);
                    Block block = state.getBlock();

                    if (SKIP_BLOCKS.contains(block)) {
                        continue;
                    }

                    ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
                    if (id == null) {
                        continue;
                    }
                    String blockId = id.toString();

                    if (DesertOreFilter.isOreLike(blockId) && !DesertOreFilter.isWhitelisted(blockId)) {
                        chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), false);
                        removed.add(pos.immutable());
                    }
                }
            }
        }

        if (!removed.isEmpty()) {
            chunk.setUnsaved(true);
            // Send the changed blocks to the clients (old: markBlockRangeForRenderUpdate)
            if (level.getChunkSource() instanceof ServerChunkCache cache) {
                for (BlockPos changed : removed) {
                    cache.blockChanged(changed);
                }
            }
        }
    }

    private static long chunkKey(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    private static int keyX(long key) {
        return (int) (key >> 32);
    }

    private static int keyZ(long key) {
        return (int) key;
    }
}
