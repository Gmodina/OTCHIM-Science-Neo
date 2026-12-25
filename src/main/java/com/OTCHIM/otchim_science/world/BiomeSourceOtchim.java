package com.OTCHIM.otchim_science.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Port of 1.12.2 {@code BiomeProviderOtchim}: a desert "sea" with rare
 * island-like cells of other biomes on a deterministic grid (3000 blocks).
 *
 * <p>The world seed is injected at runtime by {@link WorldSeedHandler}
 * (ServerAboutToStartEvent), because 1.21.1 instantiates biome sources from
 * JSON/world preset without the seed.</p>
 */
public class BiomeSourceOtchim extends BiomeSource {
    public static final MapCodec<BiomeSourceOtchim> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Biome.LIST_CODEC.fieldOf("biomes").forGetter(BiomeSourceOtchim::islandBiomes),
            Biome.CODEC.fieldOf("default_biome").forGetter(BiomeSourceOtchim::defaultBiome)
    ).apply(instance, BiomeSourceOtchim::new));

    // Configuration (identical to the 1.12.2 BiomeProviderOtchim)
    // Tuning (2026-12-20, by user request): islands ~3x smaller and ~5x more
    // frequent than the 1.12.2 original (radius 1000, 10% of cells).
    private static final int GRID_SIZE = 3000;        // cell size
    private static final double BASE_RADIUS = 333.0;  // minimal island radius (1.12.2: 1000)
    private static final double NOISE_SCALE = 0.03;   // noise scale for organic borders
    private static final double NOISE_AMP = 33.0;     // border distortion amplitude (1.12.2: 100)
    private static final double JITTER_RANGE = 150.0; // island center jitter inside a cell

    private final HolderSet<Biome> islandBiomes;
    private final Holder<Biome> defaultBiome;
    /**
     * Lazily resolved: the biome tag may not be bound yet while the world
     * preset (and therefore this biome source) is being decoded, so the list
     * is built on first use (during chunk generation, after tag binding).
     */
    private volatile List<Holder<Biome>> allowedBiomes;
    private volatile long seed;

    public BiomeSourceOtchim(HolderSet<Biome> islandBiomes, Holder<Biome> defaultBiome) {
        this.islandBiomes = islandBiomes;
        this.defaultBiome = defaultBiome;
    }

    private List<Holder<Biome>> allowedBiomes() {
        List<Holder<Biome>> list = this.allowedBiomes;
        if (list == null) {
            list = this.islandBiomes.stream()
                    .filter(biome -> !biome.is(Biomes.DESERT))
                    .toList();
            this.allowedBiomes = list;
            com.OTCHIM.otchim_science.OtchimScience.LOGGER.info(
                    "[OTCHIM] BiomeSourceOtchim resolved {} island biomes", list.size());
        }
        return list;
    }

    public HolderSet<Biome> islandBiomes() {
        return this.islandBiomes;
    }

    public Holder<Biome> defaultBiome() {
        return this.defaultBiome;
    }

    public void setSeed(long seed) {
        this.seed = seed;
    }

    public long getSeed() {
        return this.seed;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(this.allowedBiomes().stream(), Stream.of(this.defaultBiome));
    }

    @Override
    public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
        return this.getBiomeAt(QuartPos.toBlock(quartX), QuartPos.toBlock(quartZ));
    }

    /**
     * Same math as the 1.12.2 provider (block coordinates in, biome out).
     */
    private Holder<Biome> getBiomeAt(int x, int z) {
        List<Holder<Biome>> allowed = this.allowedBiomes();
        if (allowed.isEmpty()) {
            return this.defaultBiome;
        }
        int gx = (int) Math.floor(x / (double) GRID_SIZE);
        int gz = (int) Math.floor(z / (double) GRID_SIZE);

        Holder<Biome> closestBiome = this.defaultBiome;
        double closestDist = Double.MAX_VALUE;
        long seed = this.seed;

        // check the 3x3 cells around the requested position
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cellX = gx + dx;
                int cellZ = gz + dz;

                // deterministic cell hash
                long h = cellHash(cellX, cellZ, seed);

                // 50% chance for a cell to become an island (1.12.2: 10%)
                if (!cellHasIsland(h)) continue;

                // cell center + random jitter
                double cx = cellCenterX(cellX, h);
                double cz = cellCenterZ(cellZ, h);

                double dist = Math.hypot(x - cx, z - cz);

                // organic radius deformation
                double boundary = Math.sin(x * NOISE_SCALE + z * 0.7) * 0.5
                        + Math.cos(x * 0.6 - z * NOISE_SCALE) * 0.5;
                double effectiveRadius = BASE_RADIUS + boundary * NOISE_AMP;

                if (dist < effectiveRadius && dist < closestDist) {
                    closestDist = dist;
                    int idx = islandBiomeIndex(h, allowed.size());
                    closestBiome = allowed.get(idx);
                }
            }
        }
        return closestBiome;
    }

    // ------------------------------------------------------------------ island cell math

    /** Deterministic hash of a grid cell for the given seed. */
    private static long cellHash(int cellX, int cellZ, long seed) {
        long h = ((long) cellX << 16) ^ (long) cellZ ^ seed;
        h = (h ^ (h >>> 13)) * 0x5bd1e995L;
        return h ^ (h >>> 15);
    }

    /** 50% chance for a cell to become an island (1.12.2: 10%). */
    private static boolean cellHasIsland(long h) {
        return Math.abs(h) % 2 == 0;
    }

    private static double cellCenterX(int cellX, long h) {
        double cx = cellX * GRID_SIZE + GRID_SIZE / 2.0;
        cx += ((h >> 8) & 0xFF) / 255.0 * 2 * JITTER_RANGE - JITTER_RANGE;
        return cx;
    }

    private static double cellCenterZ(int cellZ, long h) {
        double cz = cellZ * GRID_SIZE + GRID_SIZE / 2.0;
        cz += ((h >> 16) & 0xFF) / 255.0 * 2 * JITTER_RANGE - JITTER_RANGE;
        return cz;
    }

    private static int islandBiomeIndex(long h, int biomeCount) {
        return (int) (Math.abs(h >> 24) % biomeCount);
    }

    /** One island cell of the archipelago grid (used by the /otchim islands command). */
    public record Island(int cellX, int cellZ, ResourceLocation biomeId,
                         double centerX, double centerZ, double radius, double distance) {
    }

    /**
     * Lists all island cells in a (2*cellRadius+1)^2 square around the given
     * block position, sorted by distance from it. Uses exactly the same cell
     * formula as {@link #getBiomeAt(int, int)}.
     */
    public List<Island> findIslandsNear(int blockX, int blockZ, int cellRadius) {
        List<Holder<Biome>> allowed = this.allowedBiomes();
        List<Island> result = new ArrayList<>();
        if (allowed.isEmpty()) {
            return result;
        }

        int gx = (int) Math.floor(blockX / (double) GRID_SIZE);
        int gz = (int) Math.floor(blockZ / (double) GRID_SIZE);
        long seed = this.seed;
        int radius = Math.max(0, cellRadius);

        for (int cellX = gx - radius; cellX <= gx + radius; cellX++) {
            for (int cellZ = gz - radius; cellZ <= gz + radius; cellZ++) {
                long h = cellHash(cellX, cellZ, seed);
                if (!cellHasIsland(h)) {
                    continue;
                }
                double cx = cellCenterX(cellX, h);
                double cz = cellCenterZ(cellZ, h);
                int idx = islandBiomeIndex(h, allowed.size());
                ResourceLocation biomeId = allowed.get(idx).unwrapKey().map(key -> key.location()).orElse(null);
                if (biomeId == null) {
                    continue;
                }
                double dist = Math.hypot(blockX - cx, blockZ - cz);
                result.add(new Island(cellX, cellZ, biomeId, cx, cz, BASE_RADIUS, dist));
            }
        }
        result.sort(Comparator.comparingDouble(Island::distance));
        return result;
    }
}
