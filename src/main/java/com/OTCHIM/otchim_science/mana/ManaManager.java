package com.OTCHIM.otchim_science.mana;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.config.CfgFile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Port of 1.12.2 {@code mana/ManaManager}: the global "biome mana" system.
 *
 * <p>Every biome has a mana value stored in {@code otchim_science_mana_config.cfg}
 * (format preserved from 1.12.2). Desert-like biomes always get 20; other
 * biomes get a random 30..99 default, persisted on first generation.</p>
 *
 * <p>BiomeDictionary is replaced by the biome tag
 * {@code #otchim_science:is_desert}.</p>
 */
public final class ManaManager {
    /** Biomes considered "desert" for mana purposes (SANDY in 1.12.2). */
    public static final TagKey<Biome> IS_DESERT_BIOME =
            TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "is_desert"));

    public static final int DESERT_MANA = 20;
    public static final int MIN_RANDOM_MANA = 30;
    public static final int MAX_RANDOM_MANA = 99;
    public static final int FALLBACK_MANA = 50;

    private static final Map<String, Integer> BIOME_MANA = new ConcurrentHashMap<>();
    private static final Random RANDOM = new Random();
    private static final Map<ResourceKey<Level>, List<IManaBonusProvider>> BONUS_PROVIDERS = new HashMap<>();

    private static CfgFile cfg;
    private static Path cfgPath;

    private static final String SECTION = "biomemana";
    private static final String DESERT_COMMENT = "Пустынные биомы. Всегда 20 пси.";
    private static final String NORMAL_COMMENT = "Обычные биомы. Случайное значение от 30 до 99 пси.";

    // ------------------------------------------------------------------ config

    /** Loads (or creates) the mana config file. Values are filled by {@link #reload(Registry)}. */
    public static void init(Path configFile) {
        cfgPath = configFile;
        cfg = CfgFile.load(configFile);
        BIOME_MANA.clear();
    }

    /**
     * Fills/updates biome mana values for every biome in the given registry.
     *
     * <p>Called on the server with the full (modded) biome registry on world
     * load, and on both sides with the builtin registry during setup.</p>
     */
    public static void reload(Registry<Biome> biomes) {
        if (cfg == null || cfgPath == null) {
            return;
        }
        CfgFile.Section section = cfg.section(SECTION);
        for (ResourceKey<Biome> key : biomes.registryKeySet()) {
            Holder.Reference<Biome> holder = biomes.getHolderOrThrow(key);
            boolean isDesert = holder.is(IS_DESERT_BIOME);
            int defaultMana = isDesert
                    ? DESERT_MANA
                    : MIN_RANDOM_MANA + RANDOM.nextInt(MAX_RANDOM_MANA - MIN_RANDOM_MANA + 1);

            String name = key.location().toString();
            int value = cfg.getInt(section, name, defaultMana, isDesert ? DESERT_COMMENT : NORMAL_COMMENT);
            BIOME_MANA.put(name, value);
        }
        if (cfg.wasChanged()) {
            cfg.save(cfgPath);
        }
    }

    // ------------------------------------------------------------------ queries

    /** Mana value of the biome at the player's position. */
    public static int getCurrentMana(Player player) {
        return getManaForBiome(player.level().getBiome(player.blockPosition()));
    }

    /** Mana value for a specific biome (from config). */
    public static int getManaForBiome(Holder<Biome> biome) {
        if (biome == null) {
            return FALLBACK_MANA;
        }
        String name = biome.unwrapKey().map(key -> key.location().toString()).orElse("");
        return BIOME_MANA.getOrDefault(name, FALLBACK_MANA);
    }

    /**
     * Effective mana at a world position: biome base mana + extractor bonus.
     * Used by the Mana Infuser and stationary Etherometer.
     */
    public static float getEffectiveManaAtPosition(Level level, BlockPos pos) {
        return getManaForBiome(level.getBiome(pos)) + getExtractorBonus(level, pos);
    }

    /** Effective "Psi" for a player: biome mana + extractors + active batteries. */
    public static float getEffectivePsiForPlayer(Player player) {
        return getCurrentMana(player)
                + getExtractorBonus(player.level(), player.blockPosition())
                + getBatteryBoost(player);
    }

    /** Sum of bonuses from all active extractors covering the given position. */
    private static float getExtractorBonus(Level level, BlockPos pos) {
        List<IManaBonusProvider> providers;
        synchronized (BONUS_PROVIDERS) {
            List<IManaBonusProvider> list = BONUS_PROVIDERS.get(level.dimension());
            if (list == null || list.isEmpty()) {
                return 0;
            }
            providers = new ArrayList<>(list);
        }
        float bonus = 0;
        for (IManaBonusProvider provider : providers) {
            bonus += provider.getEffectiveManaAt(pos);
        }
        return bonus;
    }

    /** Sum of boosts from active mana batteries in the player's inventory. */
    private static float getBatteryBoost(Player player) {
        float boost = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof IManaBatteryItem battery && battery.isActive(stack)) {
                boost += battery.getBoostValue(stack);
            }
        }
        return boost;
    }

    // ------------------------------------------------------------------ bonus providers

    /** Registers an area mana bonus provider (extractor cores) for a level. */
    public static void registerBonusProvider(Level level, IManaBonusProvider provider) {
        synchronized (BONUS_PROVIDERS) {
            BONUS_PROVIDERS.computeIfAbsent(level.dimension(), k -> new ArrayList<>()).add(provider);
        }
    }

    /**
     * Drops all registered providers. Called when the server stops: the maps
     * are static and would otherwise keep stale block entities from the
     * previous world session (and could return stale bonuses on re-entry).
     */
    public static void clearBonusProviders() {
        synchronized (BONUS_PROVIDERS) {
            BONUS_PROVIDERS.clear();
        }
    }

    /** Removes a previously registered provider. */
    public static void unregisterBonusProvider(Level level, IManaBonusProvider provider) {
        synchronized (BONUS_PROVIDERS) {
            List<IManaBonusProvider> list = BONUS_PROVIDERS.get(level.dimension());
            if (list == null) {
                return;
            }
            list.remove(provider);
            if (list.isEmpty()) {
                BONUS_PROVIDERS.remove(level.dimension());
            }
        }
    }

    private ManaManager() {
    }
}