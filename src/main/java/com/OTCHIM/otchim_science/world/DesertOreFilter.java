package com.OTCHIM.otchim_science.world;

import com.OTCHIM.otchim_science.OtchimScience;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Port of the 1.12.2 desert ore logic:
 * <ul>
 *   <li>{@code MixinWorldOreFilter} - replace any ore-like non-whitelisted block
 *       with stone when it is placed inside a desert biome;</li>
 *   <li>{@code DesertOreHandler.isWhitelisted} - whitelist of allowed ores
 *       ({@link OtchimScience#DESERT_ORE_IDS}).</li>
 * </ul>
 *
 * In 1.21.1 both worldgen features (OreFeature writes directly into the chunk
 * section) and runtime block changes end up in
 * {@code LevelChunkSection.setBlockState}; the mixin hooks that single point
 * and passes section-local coordinates (0..15) here.
 */
public final class DesertOreFilter {
    private static final Set<Block> SAFE_BLOCKS = Set.of(
            Blocks.AIR, Blocks.CAVE_AIR, Blocks.VOID_AIR, Blocks.STONE, Blocks.SAND,
            Blocks.SANDSTONE, Blocks.WATER, Blocks.LAVA);

    private static final Set<String> WHITELIST_ORES;

    private static final Map<Block, Boolean> ORE_LIKE_CACHE = new ConcurrentHashMap<>();
    private static final Map<Block, Boolean> WHITELIST_CACHE = new ConcurrentHashMap<>();
    private static final AtomicLong REPLACED_COUNT = new AtomicLong();

    static {
        Set<String> whitelist = new HashSet<>();
        for (String oreId : OtchimScience.DESERT_ORE_IDS) {
            whitelist.add(oreId.toLowerCase(Locale.ROOT));
        }
        WHITELIST_ORES = Set.copyOf(whitelist);
    }

    private DesertOreFilter() {
    }

    public static boolean isWhitelisted(String blockId) {
        return WHITELIST_ORES.contains(blockId.toLowerCase(Locale.ROOT));
    }

    public static boolean isWhitelisted(Block block) {
        return WHITELIST_CACHE.computeIfAbsent(block, b -> isWhitelisted(idOf(b)));
    }

    public static boolean isOreLike(String blockId) {
        String lower = blockId.toLowerCase(Locale.ROOT);
        // Never filter our own blocks (e.g. extractor_core contains "ore" as a
        // substring of "core"); our mana_ore is handled by the whitelist.
        if (lower.startsWith("otchim_science:")) {
            return false;
        }
        // Match "ore" only as a whole id segment: coal_ore, deepslate_iron_ore,
        // ore_tin, but NOT extractor_core / core / more_blocks.
        String path = lower.substring(lower.indexOf(':') + 1);
        for (String token : path.split("_")) {
            if (token.equals("ore")) {
                return true;
            }
        }
        return path.contains("cluster") || path.contains("deposit") || path.contains("crystal");
    }

    private static boolean isOreLike(Block block) {
        return ORE_LIKE_CACHE.computeIfAbsent(block, b -> isOreLike(idOf(b)));
    }

    private static String idOf(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    /**
     * @param section chunk section being modified
     * @param localX  local x inside the section (0..15)
     * @param localY  local y inside the section (0..15)
     * @param localZ  local z inside the section (0..15)
     * @param state   block state being placed
     * @return replacement state (stone) or the original state
     */
    public static BlockState filter(LevelChunkSection section, int localX, int localY, int localZ, BlockState state) {
        Block block = state.getBlock();
        if (SAFE_BLOCKS.contains(block)) return state;
        if (!isOreLike(block)) return state;
        if (isWhitelisted(block)) return state;

        Holder<Biome> biome = section.getNoiseBiome(localX >> 2, localY >> 2, localZ >> 2);
        if (!biome.is(Biomes.DESERT)) return state;

        long count = REPLACED_COUNT.incrementAndGet();
        if (count <= 5 || count % 100 == 0) {
            OtchimScience.LOGGER.info("[OTCHIM|OreFilter] Replaced '{}' with stone in desert (total replaced: {})",
                    idOf(block), count);
        }
        return Blocks.STONE.defaultBlockState();
    }
}
