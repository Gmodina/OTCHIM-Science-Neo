package com.OTCHIM.otchim_science.tile;

import com.OTCHIM.otchim_science.ModBlockEntities;
import com.OTCHIM.otchim_science.ModBlocks;
import com.OTCHIM.otchim_science.mana.IManaBonusProvider;
import com.OTCHIM.otchim_science.mana.IManaSource;
import com.OTCHIM.otchim_science.mana.ManaManager;
import com.OTCHIM.otchim_science.multiblock.BiomeBounds;
import com.OTCHIM.otchim_science.multiblock.BiomeZoneScanner;
import com.OTCHIM.otchim_science.multiblock.ExtractorRegistry;
import com.OTCHIM.otchim_science.multiblock.MultiblockPattern;
import com.OTCHIM.otchim_science.multiblock.MultiblockValidator;
import com.OTCHIM.otchim_science.util.ScreenShakeHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.QuartPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Port of 1.12.2 {@code tile/TileExtractorCore}: the multiblock mana
 * extractor controller. Validates the 5x5x3 living steel structure with a
 * 5-block gravitonium rod below, consumes TNT as fuel, extracts mana from
 * the biome (tripling ambient mana in the working radius), transmits flux
 * pulses into connected sylvarium wires and slowly "desertifies" the biome
 * ring by ring.
 *
 * <p>1.21.1 notes: biomes are 3D quart cells inside chunk sections instead of
 * a per-chunk byte array, so the desertification writes quart columns via
 * {@code ChunkAccess.fillBiomesFromNoise} and resends them to clients.</p>
 */
public class TileExtractorCore extends TileMultiblockController
        implements IManaSource, IManaBonusProvider {

    private final Random rand = new Random();

    // ==========================================
    // STRUCTURE TEMPLATE (3 layers + rod)
    // ==========================================
    private static MultiblockPattern PATTERN;
    private static final int COLOR_LIVING_STEEL = 0x7FA8C9;  // steel blue
    private static final int COLOR_SYLVARIUM    = 0xD4E8F7;  // silver blue
    private static final int COLOR_GRAVITONIUM  = 0x8B5CF6;  // violet

    public static MultiblockPattern buildPattern() {
        if (PATTERN != null) return PATTERN;

        PATTERN = new MultiblockPattern("mana_extractor");
        Block tubes = ModBlocks.SYLVARIUM_TUBES.get();
        Block steel = ModBlocks.LIVING_STEEL.get();
        Block rod = ModBlocks.GRAVITONIUM_ROD.get();

        // === LAYER 0 (Y=0): tubes + casing ===
        PATTERN.add( 1, 0,  0, tubes, COLOR_SYLVARIUM);
        PATTERN.add(-1, 0,  0, tubes, COLOR_SYLVARIUM);
        PATTERN.add( 0, 0,  1, tubes, COLOR_SYLVARIUM);
        PATTERN.add( 0, 0, -1, tubes, COLOR_SYLVARIUM);

        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                    PATTERN.add(x, 0, z, steel, COLOR_LIVING_STEEL);
                }
            }
        }
        PATTERN.add( 1, 0,  1, steel, COLOR_LIVING_STEEL);
        PATTERN.add( 1, 0, -1, steel, COLOR_LIVING_STEEL);
        PATTERN.add(-1, 0,  1, steel, COLOR_LIVING_STEEL);
        PATTERN.add(-1, 0, -1, steel, COLOR_LIVING_STEEL);

        // === LAYER +1 (Y=+1) ===
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (x == 0 && z == 0) {
                    PATTERN.add(0, 1, 0, tubes, COLOR_SYLVARIUM);
                } else {
                    PATTERN.add(x, 1, z, steel, COLOR_LIVING_STEEL);
                }
            }
        }

        // === LAYER +2 (Y=+2) ===
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                PATTERN.add(x, 2, z, steel, COLOR_LIVING_STEEL);
            }
        }

        // === ROD DOWN (5 blocks) ===
        for (int i = 1; i <= 5; i++) {
            PATTERN.add(0, -i, 0, rod, COLOR_GRAVITONIUM);
        }

        return PATTERN;
    }

    @Override
    public MultiblockPattern getPattern() {
        return buildPattern();
    }

    // === CONNECTED WIRES (cache) ===
    private final List<BlockPos> connectedWires = new ArrayList<>();
    private int wireScanCooldown = 0;

    // ==========================================
    // EXTRACTOR STATE
    // ==========================================
    private int tickCounter = 0;
    private int desertRadius = 2;
    private int desertTimer = 0;
    private float addedMana = 0;
    private boolean biomeDestroyed = false;
    private boolean initialized = false;

    // === BIOME ZONE BOUNDS AND REGISTRATION ===
    private boolean registered = false;
    private boolean bonusRegistered = false;
    private BiomeBounds cachedBounds = null;
    private BlockPos occupantPos = null;
    private BlockReason blockReason = BlockReason.NONE;

    public enum BlockReason {
        NONE,             // not determined / structure not valid
        WORKING,          // working
        NO_FUEL,          // no luminium / TNT
        EDGE,             // on the biome edge
        OCCUPIED,         // zone already occupied
        BIOME_DESTROYED   // biome completely destroyed
    }

    /** Remembered original biome id (string, because 1.21.1 has no numeric biome ids). */
    private String originalBiomeId = "";

    /** Maximum working radius (border of the original biome). */
    private static final int WORK_RADIUS = 64;
    private static final int DESERT_EXPAND_INTERVAL = 2400; // 2 minutes

    public TileExtractorCore(BlockPos pos, BlockState state) {
        super(ModBlockEntities.EXTRACTOR_CORE.get(), pos, state);
    }

    // ==========================================
    // VALIDATION
    // ==========================================
    @Override
    protected boolean additionalValidation() {
        return level != null && MultiblockValidator.isRodUnderground(level, worldPosition, 5);
    }

    @Override
    protected void onStructureFormed() {
        if (level == null) return;
        // Scan the biome island borders once on assembly
        if (cachedBounds == null) {
            cachedBounds = BiomeZoneScanner.scan(level, worldPosition);
            setChanged();
        }
        if (!initialized) {
            initialized = true;
            if (originalBiomeId.isEmpty()) {
                Holder<Biome> raw = getRawBiome(worldPosition);
                if (raw != null && !isDesertBiome(raw)) {
                    originalBiomeId = biomeKey(raw);
                }
            }
            setChanged();
        }
        registerBonus();
    }

    // === FUEL INVENTORY (TNT) ===
    private final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(Items.TNT);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public IItemHandler getInventory() {
        return inventory;
    }

    @Override
    protected void onStructureBroken() {
        addedMana = 0;
        blockReason = BlockReason.NONE;
        connectedWires.clear(); // wires are no longer connected
        unregisterFromZone();
        unregisterBonus();
    }

    @Override
    public void setRemoved() {
        unregisterFromZone();
        unregisterBonus();
        super.setRemoved();
    }

    /**
     * {@code setRemoved} is NOT called for ordinary block entities when the
     * chunk unloads, so without this hook the extractor keeps its stale
     * {@link ManaManager} bonus registration after re-entering the world
     * (the etherometer then shows the base biome value forever).
     */
    @Override
    public void onChunkUnloaded() {
        unregisterFromZone();
        unregisterBonus();
        super.onChunkUnloaded();
    }

    private void registerBonus() {
        if (!bonusRegistered && level != null) {
            ManaManager.registerBonusProvider(level, this);
            bonusRegistered = true;
        }
    }

    private void unregisterBonus() {
        if (bonusRegistered && level != null) {
            ManaManager.unregisterBonusProvider(level, this);
        }
        bonusRegistered = false;
    }

    // ==========================================
    // MAIN LOGIC
    // ==========================================
    @Override
    protected void onStructureTick() {
        if (level == null) return;
        tickCounter++;

        // Refresh the cable list every tick (with internal cooldown)
        updateConnectedWires();

        BlockReason newReason;
        float newMana = 0;

        if (!initialized || cachedBounds == null) {
            newReason = BlockReason.NONE;
        } else if (biomeDestroyed) {
            newReason = BlockReason.BIOME_DESTROYED;
        } else if (cachedBounds.isOnEdge()) {
            newReason = BlockReason.EDGE;
        } else {
            BlockPos occupant = ExtractorRegistry.findOccupant(level, worldPosition, cachedBounds);
            if (occupant != null) {
                unregisterFromZone();
                occupantPos = occupant;
                newReason = BlockReason.OCCUPIED;
            } else {
                if (!registered) {
                    registered = (ExtractorRegistry.tryRegister(level, worldPosition, cachedBounds) == null);
                }
                if (!registered) {
                    newReason = BlockReason.OCCUPIED;
                } else {
                    occupantPos = null;
                    Holder<Biome> currentBiome = getRawBiome(worldPosition);
                    if (isDesertBiome(currentBiome)) {
                        biomeDestroyed = true;
                        unregisterFromZone();
                        newReason = BlockReason.BIOME_DESTROYED;
                    } else {
                        ItemStack fuel = inventory.getStackInSlot(0);
                        boolean hasFuel = !fuel.isEmpty() && fuel.is(Items.TNT);

                        if (!hasFuel) {
                            newReason = BlockReason.NO_FUEL;
                        } else {
                            // === WORKING ===
                            newReason = BlockReason.WORKING;
                            int baseMana = ManaManager.getManaForBiome(currentBiome);
                            newMana = baseMana * 2.0F;

                            // === DESERTIFICATION CYCLE ===
                            desertTimer++;
                            if (desertTimer >= DESERT_EXPAND_INTERVAL) {
                                desertTimer = 0;
                                runCycle(fuel);
                            }
                        }
                    }
                }
            }
        }

        blockReason = newReason;
        addedMana = newMana;

        if (tickCounter % 20 == 0) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** One cycle: consumes EXACTLY 1 item and expands the desert by 1 block. */
    private void runCycle(ItemStack fuel) {
        fuel.shrink(1);
        if (fuel.isEmpty()) {
            inventory.setStackInSlot(0, ItemStack.EMPTY);
        }

        desertRadius++;

        if (isRingAlreadyDesert(desertRadius)) {
            // The ring is already desert. The biome is destroyed only if the centre is desert too.
            if (isCenterDesert()) {
                biomeDestroyed = true;
            }
        } else {
            performDesertification(desertRadius);
            // Biome destroyed only if the original biome is gone
            if (!hasOriginalBiomeRemaining()) {
                biomeDestroyed = true;
            }
        }

        onCycleComplete();
        setChanged();
    }

    private void unregisterFromZone() {
        if (registered && level != null) {
            ExtractorRegistry.unregister(level, worldPosition);
        }
        registered = false;
    }

    /**
     * Called when a cycle completes. Sound + screen shake for every player in
     * the working area + particle burst + one mana pulse into the wires.
     */
    private void onCycleComplete() {
        if (level == null) return;
        level.playSound(null, worldPosition, SoundEvents.END_GATEWAY_SPAWN,
                SoundSource.BLOCKS, 1.5F, 0.6F);

        if (level instanceof ServerLevel serverLevel) {
            double r2 = (double) WORK_RADIUS * WORK_RADIUS;
            double cx = worldPosition.getX() + 0.5;
            double cy = worldPosition.getY() + 0.5;
            double cz = worldPosition.getZ() + 0.5;
            List<ServerPlayer> players = serverLevel.getPlayers(p -> p.distanceToSqr(cx, cy, cz) <= r2);
            for (ServerPlayer p : players) {
                ScreenShakeHelper.shakeFor(p, 10, 2);
            }
        }
        spawnCycleBurstParticles();
        // === SINGLE MANA PULSE PER CYCLE ===
        if (hasConnectedWire()) {
            transferManaPulse();
        }
    }

    // === DIRECTED TRANSMISSION MODE ===

    /**
     * Scans the WHOLE outer living steel layer of the structure and finds
     * wires adjacent to it. Cached, rescanned once per second.
     */
    private void updateConnectedWires() {
        if (level == null) return;
        wireScanCooldown--;
        if (wireScanCooldown > 0) return;
        wireScanCooldown = 20; // rescan once per second

        connectedWires.clear();
        MultiblockPattern pattern = getPattern();
        Block livingSteel = ModBlocks.LIVING_STEEL.get();

        for (MultiblockPattern.PatternEntry entry : pattern.getEntries()) {
            // Only living steel blocks (outer layer)
            if (entry.requiredBlock != livingSteel) continue;

            BlockPos steelPos = worldPosition.offset(entry.offset);

            for (Direction dir : Direction.values()) {
                BlockPos neighborPos = steelPos.relative(dir);
                BlockEntity te = level.getBlockEntity(neighborPos);
                if (te instanceof TileSylvariumWire && !connectedWires.contains(neighborPos)) {
                    connectedWires.add(neighborPos.immutable());
                }
            }
        }
    }

    /** Whether a wire is connected to the outer layer of the structure. */
    public boolean hasConnectedWire() {
        return !connectedWires.isEmpty();
    }

    /**
     * PULSE MANA TRANSMISSION. The extractor produces a packet of flux by
     * formula and gives ALL of it to the connected wires. The wires decide how
     * much to pass through and leak the excess.
     */
    private void transferManaPulse() {
        if (level == null || connectedWires.isEmpty()) return;
        float fluxPacket = calculateDirectedFlux();

        List<TileSylvariumWire> wires = new ArrayList<>();
        for (BlockPos wp : connectedWires) {
            BlockEntity te = level.getBlockEntity(wp);
            if (te instanceof TileSylvariumWire wire) {
                wires.add(wire);
            }
        }
        if (wires.isEmpty()) return;

        // Split into distinct networks and feed each one once per pulse
        List<List<TileSylvariumWire>> networks = TileSylvariumWire.findDistinctNetworks(wires);
        if (networks.isEmpty()) return;

        float perNetwork = fluxPacket / networks.size();
        for (List<TileSylvariumWire> network : networks) {
            if (!network.isEmpty()) {
                network.get(0).transmitFlux(perNetwork);
            }
        }
    }

    /**
     * Flux generated by the extractor per pulse (1 second):
     * (initial distribution volume * added mana) / time between cycles.
     */
    public float calculateDirectedFlux() {
        if (cachedBounds == null) return 0;
        double volume = ((4.0 / 3.0) * Math.PI * Math.pow(WORK_RADIUS, 3)) / 2.0;
        float added = getAddedMana();
        float time = DESERT_EXPAND_INTERVAL / 20;
        return (float) Math.min(200_000, (volume * added) / time);
    }

    // === IManaSource ===

    @Override
    public float extractMana(float maxAmount, boolean simulate) {
        // Give mana only in directed transmission mode and only while working
        if (blockReason != BlockReason.WORKING) return 0;
        if (!hasConnectedWire()) return 0;

        float flow = calculateDirectedFlux();
        float flowPerTick = flow / 20.0F;
        return Math.min(maxAmount, flowPerTick);
    }

    @Override
    public boolean canProvideMana() {
        return blockReason == BlockReason.WORKING && hasConnectedWire();
    }

    // ==========================================
    // BIOME HELPERS (1.21.1: quart cells)
    // ==========================================

    /** Raw (non-blended) biome at the given block position, read from the chunk's quart cell. */
    @Nullable
    private Holder<Biome> getRawBiome(BlockPos pos) {
        if (level == null) return null;
        return level.getChunk(pos).getNoiseBiome(
                QuartPos.fromBlock(pos.getX()),
                QuartPos.fromBlock(pos.getY()),
                QuartPos.fromBlock(pos.getZ()));
    }

    private static String biomeKey(@Nullable Holder<Biome> biome) {
        if (biome == null) return "";
        return biome.unwrapKey().map(key -> key.location().toString()).orElse("");
    }

    private static boolean isDesertBiome(@Nullable Holder<Biome> biome) {
        return biome != null && biome.is(ManaManager.IS_DESERT_BIOME);
    }

    /** Whether the extractor's own quart column is a desert biome (used by ExtractorInteraction). */
    public boolean isCenterDesert() {
        return isDesertBiome(getRawBiome(worldPosition));
    }

    /**
     * Scans the area around the extractor and checks whether at least one
     * position still has the original biome.
     */
    private boolean hasOriginalBiomeRemaining() {
        if (originalBiomeId.isEmpty() || level == null) {
            return true;
        }

        // 1. The centre is always checked separately (it is never desertified)
        if (originalBiomeId.equals(biomeKey(getRawBiome(worldPosition)))) {
            return true;
        }

        // 2. Grid scan with a 4-block step to catch small islands
        for (int x = -WORK_RADIUS; x <= WORK_RADIUS; x += 4) {
            for (int z = -WORK_RADIUS; z <= WORK_RADIUS; z += 4) {
                if (x * x + z * z > WORK_RADIUS * WORK_RADIUS) continue;
                BlockPos checkPos = worldPosition.offset(x, 0, z);
                if (originalBiomeId.equals(biomeKey(getRawBiome(checkPos)))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether the ring of the given radius is already fully desert. */
    private boolean isRingAlreadyDesert(int radius) {
        if (level == null) return false;
        int checkedBlocks = 0;
        int desertBlocks = 0;

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int distSq = x * x + z * z;
                if (distSq > radius * radius) continue;
                if (distSq < (radius - 1) * (radius - 1)) continue;

                BlockPos column = worldPosition.offset(x, 0, z);

                if (!isDesertBiome(getRawBiome(column))) {
                    return false;
                }

                BlockPos surface = getSurfaceBlock(column);
                if (surface != null) {
                    BlockState surfaceState = level.getBlockState(surface);
                    checkedBlocks++;
                    if (surfaceState.is(Blocks.SAND) || surfaceState.is(Blocks.SANDSTONE)) {
                        desertBlocks++;
                    }
                }
            }
        }

        return checkedBlocks > 0 && desertBlocks == checkedBlocks;
    }

    private BlockPos getSurfaceBlock(BlockPos column) {
        if (level == null) return null;
        for (int y = level.getMaxBuildHeight() - 1; y >= level.getMinBuildHeight(); y--) {
            BlockPos target = new BlockPos(column.getX(), y, column.getZ());
            BlockState state = level.getBlockState(target);
            if (!state.isAir() && state.getFluidState().isEmpty()) {
                return target;
            }
        }
        return null;
    }

    // ==========================================
    // BIOME DESERTIFICATION
    // ==========================================
    private void performDesertification(int radius) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        Holder<Biome> desert = serverLevel.registryAccess()
                .registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.DESERT);

        // --- 1. Blocks of the ring ---
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int distSq = x * x + z * z;
                if (distSq > radius * radius) continue;

                // Inner bound = (radius - 1)^2, but never below 1: the centre is never touched
                int innerBound = (radius - 1) * (radius - 1);
                if (innerBound < 1) innerBound = 1;
                if (distSq < innerBound) continue;

                BlockPos column = worldPosition.offset(x, 0, z);

                // PROTECTION: do not touch blocks inside the structure footprint (5x5 = radius 2)
                if (Math.abs(x) <= 2 && Math.abs(z) <= 2) continue;

                for (int y = serverLevel.getMinBuildHeight(); y < serverLevel.getMaxBuildHeight(); y++) {
                    BlockPos target = new BlockPos(column.getX(), y, column.getZ());
                    BlockState state = serverLevel.getBlockState(target);

                    if (state.isAir()) continue;

                    // PROTECTION: do not break blocks of our own structure
                    Block block = state.getBlock();
                    if (block == ModBlocks.LIVING_STEEL.get()
                            || block == ModBlocks.SYLVARIUM_TUBES.get()
                            || block == ModBlocks.GRAVITONIUM_ROD.get()
                            || block == ModBlocks.EXTRACTOR_CORE.get()) {
                        continue;
                    }

                    if (block == Blocks.GRASS_BLOCK || block == Blocks.DIRT) {
                        serverLevel.setBlock(target, Blocks.SAND.defaultBlockState(), 3);
                    } else if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) {
                        serverLevel.setBlock(target, Blocks.AIR.defaultBlockState(), 3);
                    } else if (state.is(BlockTags.SMALL_FLOWERS)
                            || state.is(BlockTags.TALL_FLOWERS)
                            || block == Blocks.SHORT_GRASS
                            || block == Blocks.TALL_GRASS
                            || block == Blocks.FERN
                            || block == Blocks.LARGE_FERN) {
                        serverLevel.setBlock(target, Blocks.DEAD_BUSH.defaultBlockState(), 3);
                    }
                }
            }
        }

        // --- 2. Biomes: quart columns of the ring ---
        int coreQx = Math.floorDiv(worldPosition.getX(), 4);
        int coreQz = Math.floorDiv(worldPosition.getZ(), 4);
        int minProtectedQx = Math.floorDiv(worldPosition.getX() - 2, 4);
        int maxProtectedQx = Math.floorDiv(worldPosition.getX() + 2, 4);
        int minProtectedQz = Math.floorDiv(worldPosition.getZ() - 2, 4);
        int maxProtectedQz = Math.floorDiv(worldPosition.getZ() + 2, 4);

        Set<Long> quartCols = new HashSet<>();
        Set<Long> chunkKeys = new HashSet<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int distSq = x * x + z * z;
                if (distSq > radius * radius) continue;
                int innerBound = (radius - 1) * (radius - 1);
                if (innerBound < 1) innerBound = 1;
                if (distSq < innerBound) continue;
                if (Math.abs(x) <= 2 && Math.abs(z) <= 2) continue;

                int qx = Math.floorDiv(worldPosition.getX() + x, 4);
                int qz = Math.floorDiv(worldPosition.getZ() + z, 4);
                // Protect the quart cells that cover the structure footprint, so the
                // core's own position never turns into desert.
                if (qx >= minProtectedQx && qx <= maxProtectedQx
                        && qz >= minProtectedQz && qz <= maxProtectedQz) {
                    continue;
                }
                quartCols.add(packColumn(qx, qz));
                chunkKeys.add(ChunkPos.asLong(qx >> 2, qz >> 2));
            }
        }
        if (quartCols.isEmpty()) return;

        List<ChunkAccess> touched = new ArrayList<>();
        var sampler = serverLevel.getChunkSource().randomState().sampler();
        for (long key : chunkKeys) {
            ChunkPos cp = new ChunkPos(key);
            ChunkAccess chunk = serverLevel.getChunk(cp.x, cp.z, ChunkStatus.FULL, false);
            if (chunk == null) continue;
            chunk.fillBiomesFromNoise((qx, qy, qz, s) ->
                    quartCols.contains(packColumn(qx, qz)) ? desert : chunk.getNoiseBiome(qx, qy, qz), sampler);
            chunk.setUnsaved(true);
            touched.add(chunk);
        }
        if (!touched.isEmpty()) {
            serverLevel.getChunkSource().chunkMap.resendBiomesForChunks(touched);
        }
    }

    private static long packColumn(int qx, int qz) {
        return ((long) qx << 32) | (qz & 0xFFFFFFFFL);
    }

    // ==========================================
    // PUBLIC: EFFECTIVE MANA AT A POSITION (IManaBonusProvider)
    // ==========================================

    /**
     * Effective mana bonus at the given position. If the position is within
     * the working radius and the biome is not destroyed, the mana is tripled
     * (base + 2x base bonus). Not applied while transmitting into wires.
     */
    @Override
    public float getEffectiveManaAt(BlockPos targetPos) {
        if (level == null) return 0;
        if (hasConnectedWire()) {
            return 0;
        }
        // Add mana only while actually working
        if (blockReason != BlockReason.WORKING) {
            return 0;
        }
        if (biomeDestroyed || !structureValid || !initialized) {
            return 0;
        }
        if (!hasFuel()) {
            return 0;
        }

        double distSq = targetPos.distSqr(worldPosition);
        if (distSq > (double) WORK_RADIUS * WORK_RADIUS) {
            return 0;
        }

        Holder<Biome> biomeAtTarget = getRawBiome(targetPos);
        if (isDesertBiome(biomeAtTarget)) {
            return 0;
        }

        int baseMana = ManaManager.getManaForBiome(biomeAtTarget);
        return baseMana * 2.0F;
    }

    /**
     * Finds the extractor core near the given position (called on right-click
     * of any structure block). Maximum distance from a structure block to the
     * core is ~5 blocks.
     */
    @Nullable
    public static TileExtractorCore findCore(Level world, BlockPos pos) {
        for (int x = -3; x <= 3; x++) {
            for (int y = -6; y <= 3; y++) {
                for (int z = -3; z <= 3; z++) {
                    BlockEntity te = world.getBlockEntity(pos.offset(x, y, z));
                    if (te instanceof TileExtractorCore core) {
                        return core;
                    }
                }
            }
        }
        return null;
    }

    // ==========================================
    // VISUAL EFFECT: BLUE HEMISPHERE BURST
    // ==========================================
    private void spawnCycleBurstParticles() {
        if (!(level instanceof ServerLevel ws)) return;

        double cx = worldPosition.getX() + 0.5;
        double cy = worldPosition.getY() + 0.7;
        double cz = worldPosition.getZ() + 0.5;

        for (int i = 0; i < 130; i++) {
            // Random direction in the upper hemisphere
            double phi = rand.nextDouble() * Math.PI * 2.0;
            double cosTheta = rand.nextDouble();
            double sinTheta = Math.sqrt(1.0 - cosTheta * cosTheta);

            double speed = 1.0 + rand.nextDouble() * 1.5;
            double vx = sinTheta * Math.cos(phi) * speed;
            double vy = cosTheta * speed;
            double vz = sinTheta * Math.sin(phi) * speed;

            // count = 0 -> offsets are used as the velocity of a single particle
            ws.sendParticles(ParticleTypes.ENCHANTED_HIT, cx, cy, cz, 0, vx, vy, vz, 1.0);
        }

        // Bright "energy" END_ROD sparks for volume
        for (int i = 0; i < 40; i++) {
            double phi = rand.nextDouble() * Math.PI * 2.0;
            double cosTheta = rand.nextDouble();
            double sinTheta = Math.sqrt(1.0 - cosTheta * cosTheta);

            double speed = 0.8 + rand.nextDouble() * 1.2;
            double vx = sinTheta * Math.cos(phi) * speed;
            double vy = cosTheta * speed;
            double vz = sinTheta * Math.sin(phi) * speed;

            ws.sendParticles(ParticleTypes.END_ROD, cx, cy, cz, 0, vx, vy, vz, 1.0);
        }
    }

    // ==========================================
    // Getters
    // ==========================================
    public BlockReason getBlockReason() { return blockReason; }
    public BiomeBounds getCachedBounds() { return cachedBounds; }
    public BlockPos getOccupantPos() { return occupantPos; }
    public boolean isZoneBlocked() { return blockReason != BlockReason.NONE; }
    public int getDesertExpandInterval() { return DESERT_EXPAND_INTERVAL; }

    public boolean hasFuel() {
        ItemStack fuel = inventory.getStackInSlot(0);
        return !fuel.isEmpty() && fuel.is(Items.TNT);
    }

    // ==========================================
    // NBT AND SYNC
    // ==========================================

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("desertRadius", desertRadius);
        tag.putInt("desertTimer", desertTimer);
        tag.putInt("blockReason", blockReason.ordinal());
        tag.putFloat("addedMana", addedMana);
        tag.putBoolean("biomeDestroyed", biomeDestroyed);
        tag.putBoolean("initialized", initialized);
        tag.putString("originalBiomeId", originalBiomeId);
        tag.put("inventory", inventory.serializeNBT(registries));
        if (cachedBounds != null) {
            tag.putInt("boundNorth", cachedBounds.north);
            tag.putInt("boundSouth", cachedBounds.south);
            tag.putInt("boundEast", cachedBounds.east);
            tag.putInt("boundWest", cachedBounds.west);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        desertRadius = tag.getInt("desertRadius");
        desertTimer = tag.getInt("desertTimer");
        biomeDestroyed = tag.getBoolean("biomeDestroyed");
        initialized = tag.getBoolean("initialized");
        originalBiomeId = tag.getString("originalBiomeId");
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        if (tag.contains("boundNorth")) {
            cachedBounds = new BiomeBounds(
                    tag.getInt("boundNorth"),
                    tag.getInt("boundSouth"),
                    tag.getInt("boundEast"),
                    tag.getInt("boundWest"));
        }
        int reasonIdx = tag.getInt("blockReason");
        blockReason = (reasonIdx >= 0 && reasonIdx < BlockReason.values().length)
                ? BlockReason.values()[reasonIdx]
                : BlockReason.NONE;
        addedMana = tag.getFloat("addedMana");
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        // Full NBT: the client loadAdditional() resets all fields from the tag,
        // so a partial tag would wipe the inventory / state.
        return saveWithoutMetadata(registries);
    }

    // Wrapper for hoppers: allows INSERTING fuel, forbids EXTRACTION
    private final IItemHandler fuelInputHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return inventory.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return inventory.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY; // extraction forbidden
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inventory.isItemValid(slot, stack);
        }
    };

    public IItemHandler getFuelInputHandler() {
        return fuelInputHandler;
    }

    // Getters for GUI
    public float getAddedMana() { return addedMana; }
    public int getDesertRadius() { return desertRadius; }
    public int getDesertTimer() { return desertTimer; }
    public boolean isBiomeDestroyed() { return biomeDestroyed; }
    public String getOriginalBiomeId() { return originalBiomeId; }
}
