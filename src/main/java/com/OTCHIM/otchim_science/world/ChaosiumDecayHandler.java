package com.OTCHIM.otchim_science.world;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.items.ItemChaosium;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Port of 1.12.2 {@code world/ChaosiumDecayHandler}: Chaosium Shards stored in
 * block storage (chests, machines, ...) rot other items inside and, when only
 * shards are left, eventually destroy the storage block and drop the shards.
 * Portable storage (shulker boxes, via the {@code container} data component)
 * is processed inside the player's inventory and inside storages too.
 *
 * <p>1.21.1 rewrite notes:
 * <ul>
 *   <li>per-dimension state instead of one global static set (the 1.12.2 code
 *       shared positions between dimensions);</li>
 *   <li>item handlers come from the block entity {@code Capabilities.ItemHandler.BLOCK}
 *       capability (fallback: vanilla {@link Container} wrapped in {@link InvWrapper});</li>
 *   <li>portable storage uses {@code DataComponents.CONTAINER} / {@link ItemContainerContents}
 *       instead of the 1.12.2 {@code BlockEntityTag.Items} NBT;</li>
 *   <li>the periodic background scan walks block entities of loaded chunks around
 *       players (1.21.1 has no public loaded-block-entity list).</li>
 * </ul>
 * </p>
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class ChaosiumDecayHandler {
    private static final int BLOCK_DECAY_THRESHOLD = 1200; // 60 seconds
    private static final int SCAN_CHUNK_RADIUS = 8;
    private static final int BACKGROUND_SCAN_INTERVAL = 6000; // every 5 minutes
    private static final int CONTAINER_CHECK_RADIUS = 8;

    private static final Map<ResourceKey<Level>, Set<BlockPos>> INFECTED_STORAGES = new HashMap<>();
    private static final Map<ResourceKey<Level>, Map<BlockPos, Integer>> BLOCK_DECAY_TIMERS = new HashMap<>();

    private ChaosiumDecayHandler() {
    }

    private static Set<BlockPos> infected(Level level) {
        return INFECTED_STORAGES.computeIfAbsent(level.dimension(), k -> new HashSet<>());
    }

    private static Map<BlockPos, Integer> timers(Level level) {
        return BLOCK_DECAY_TIMERS.computeIfAbsent(level.dimension(), k -> new HashMap<>());
    }

    // ==========================================
    // 1. PLAYER CONTAINER INTERACTIONS
    // ==========================================

    @SubscribeEvent
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity().level() instanceof ServerLevel level) {
            checkStoragesNear(level, event.getEntity().blockPosition());
        }
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (event.getEntity().level() instanceof ServerLevel level) {
            checkStoragesNear(level, event.getEntity().blockPosition());
        }
    }

    /**
     * Refreshes the infection state of all storages around the player (the
     * 1.12.2 version inspected the slot inventories of the opened menu; in
     * 1.21.1 NeoForge handler slots do not expose their block entity, so the
     * nearby block entities are checked instead - same result for every
     * container reachable by the player).
     */
    private static void checkStoragesNear(ServerLevel level, BlockPos center) {
        BlockPos min = center.offset(-CONTAINER_CHECK_RADIUS, -CONTAINER_CHECK_RADIUS, -CONTAINER_CHECK_RADIUS);
        BlockPos max = center.offset(CONTAINER_CHECK_RADIUS, CONTAINER_CHECK_RADIUS, CONTAINER_CHECK_RADIUS);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (!level.isLoaded(pos) || !level.getBlockState(pos).hasBlockEntity()) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(pos);
            if (be == null) {
                continue;
            }
            IItemHandler handler = getItemHandler(level, be);
            if (handler == null) {
                continue;
            }
            BlockPos immutable = pos.immutable();
            if (hasChaosiumInHandler(handler)) {
                infected(level).add(immutable);
            } else {
                infected(level).remove(immutable);
                timers(level).remove(immutable);
            }
        }
    }

    // ==========================================
    // 2. MAIN TICK
    // ==========================================

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        long gameTime = level.getGameTime();

        // A. Decay in infected storages (every second)
        if (gameTime % 20 == 0) {
            tickInfectedStorages(level);
            tickPlayerInventories(level);
        }

        // B. Lazy background scan (every 5 minutes)
        if (gameTime % BACKGROUND_SCAN_INTERVAL == 0) {
            backgroundScan(level);
        }
    }

    private static void tickInfectedStorages(ServerLevel level) {
        Set<BlockPos> infected = infected(level);
        for (BlockPos pos : new ArrayList<>(infected)) {
            if (level.getBlockEntity(pos) != null) {
                processStorage(level, pos);
            } else {
                infected.remove(pos);
                timers(level).remove(pos);
            }
        }
    }

    private static void tickPlayerInventories(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            Inventory inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (isPortableStorage(stack)) {
                    int index = i;
                    processPortableStorage(stack, level, player.blockPosition(),
                            newStack -> inventory.setItem(index, newStack));
                }
            }
        }
    }

    private static void backgroundScan(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            int centerChunkX = player.chunkPosition().x;
            int centerChunkZ = player.chunkPosition().z;
            for (int dx = -SCAN_CHUNK_RADIUS; dx <= SCAN_CHUNK_RADIUS; dx++) {
                for (int dz = -SCAN_CHUNK_RADIUS; dz <= SCAN_CHUNK_RADIUS; dz++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(centerChunkX + dx, centerChunkZ + dz);
                    if (chunk == null) {
                        continue;
                    }
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        if (be.isRemoved()) {
                            continue;
                        }
                        IItemHandler handler = getItemHandler(level, be);
                        if (handler != null && hasChaosiumInHandler(handler)) {
                            infected(level).add(be.getBlockPos());
                        }
                    }
                }
            }
        }
    }

    // ==========================================
    // 3. DECAY LOGIC (BLOCKS AND BLOCK ENTITIES)
    // ==========================================

    private static void processStorage(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) {
            return;
        }
        IItemHandler handler = getItemHandler(level, be);
        if (handler == null) {
            return;
        }

        boolean hasChaosium = false;
        boolean hasOtherItems = false;

        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }

            // Portable storage (shulker box): processed separately
            if (isPortableStorage(stack)) {
                int index = i;
                processPortableStorage(stack, level, pos, newStack -> setHandlerSlot(handler, index, newStack));
                // Treat the slot as "something else", so the block decay timer does not run
                hasOtherItems = true;
                continue;
            }

            if (stack.getItem() instanceof ItemChaosium) {
                hasChaosium = true;
            } else {
                hasOtherItems = true;
            }
        }

        if (!hasChaosium) {
            infected(level).remove(pos);
            timers(level).remove(pos);
            return;
        }

        if (hasOtherItems) {
            timers(level).remove(pos);

            boolean changed = false;
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack stack = handler.getStackInSlot(i);
                if (stack.isEmpty() || stack.getItem() instanceof ItemChaosium || isPortableStorage(stack)) {
                    continue;
                }
                if (ageItemInHandler(level, handler, i, stack)) {
                    changed = true;
                }
            }
            if (changed) {
                be.setChanged();
            }
        } else {
            int timer = timers(level).getOrDefault(pos, 0) + 20;
            timers(level).put(pos, timer);

            if (timer >= BLOCK_DECAY_THRESHOLD) {
                destroyStorageAndDropContents(level, handler, pos);
            }
        }
    }

    /** One decay roll for a regular item in a handler slot. */
    private static boolean ageItemInHandler(ServerLevel level, IItemHandler handler, int slot, ItemStack stack) {
        if (level.random.nextFloat() >= 0.05f) {
            return false;
        }
        if (stack.isDamageableItem()) {
            int newDamage = stack.getDamageValue() + 10;
            if (newDamage > stack.getMaxDamage()) {
                removeOneItem(handler, slot, stack);
            } else {
                ItemStack damaged = stack.copy();
                damaged.setDamageValue(newDamage);
                setHandlerSlot(handler, slot, damaged);
            }
        } else if (level.random.nextFloat() < 0.2f) {
            removeOneItem(handler, slot, stack);
        }
        return true;
    }

    // ==========================================
    // 4. PORTABLE STORAGE
    // ==========================================

    /** Whether the stack is a portable storage (shulker box with container contents). */
    private static boolean isPortableStorage(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.CONTAINER);
    }

    /**
     * Processes decay of items inside a portable storage (the {@code container}
     * data component) and updates or destroys the item through {@code updateSlot}.
     */
    private static void processPortableStorage(ItemStack stack, ServerLevel level, BlockPos dropPos,
                                               Consumer<ItemStack> updateSlot) {
        ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
        if (contents == null) {
            return;
        }
        NonNullList<ItemStack> items = NonNullList.withSize(contents.getSlots(), ItemStack.EMPTY);
        contents.copyInto(items);

        boolean hasChaosium = false;
        boolean hasOtherItems = false;
        boolean modified = false;

        for (int i = 0; i < items.size(); i++) {
            ItemStack inner = items.get(i);
            if (inner.isEmpty()) {
                continue;
            }

            if (inner.getItem() instanceof ItemChaosium) {
                hasChaosium = true;
                continue;
            }

            hasOtherItems = true;
            if (level.random.nextFloat() < 0.05f) {
                if (inner.isDamageableItem()) {
                    int newDamage = inner.getDamageValue() + 10;
                    if (newDamage > inner.getMaxDamage()) {
                        items.set(i, ItemStack.EMPTY);
                    } else {
                        ItemStack damaged = inner.copy();
                        damaged.setDamageValue(newDamage);
                        items.set(i, damaged);
                    }
                    modified = true;
                } else if (level.random.nextFloat() < 0.2f) {
                    ItemStack reduced = inner.copy();
                    reduced.shrink(1);
                    items.set(i, reduced.isEmpty() ? ItemStack.EMPTY : reduced);
                    modified = true;
                }
            }
        }

        // Only Chaosium left inside: drop the shards and destroy the portable storage
        if (hasChaosium && !hasOtherItems) {
            for (ItemStack inner : items) {
                if (!inner.isEmpty() && inner.getItem() instanceof ItemChaosium) {
                    Containers.dropItemStack(level,
                            dropPos.getX() + 0.5, dropPos.getY() + 0.5, dropPos.getZ() + 0.5,
                            inner.copy());
                }
            }
            if (updateSlot != null) {
                updateSlot.accept(ItemStack.EMPTY);
            }
            return;
        }

        if (modified) {
            ItemStack newStack = stack.copy();
            newStack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
            if (updateSlot != null) {
                updateSlot.accept(newStack);
            }
        }
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private static IItemHandler getItemHandler(ServerLevel level, BlockEntity be) {
        IItemHandler cap = level.getCapability(Capabilities.ItemHandler.BLOCK, be.getBlockPos(), (Direction) null);
        if (cap != null) {
            return cap;
        }
        if (be instanceof Container container) {
            return new InvWrapper(container);
        }
        return null;
    }

    private static boolean hasChaosiumInHandler(IItemHandler handler) {
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (!stack.isEmpty()) {
                if (stack.getItem() instanceof ItemChaosium) {
                    return true;
                }
                if (isPortableStorage(stack) && hasChaosiumInPortable(stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasChaosiumInPortable(ItemStack stack) {
        ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
        if (contents == null) {
            return false;
        }
        for (ItemStack inner : contents.nonEmptyItems()) {
            if (inner.getItem() instanceof ItemChaosium) {
                return true;
            }
        }
        return false;
    }

    private static void setHandlerSlot(IItemHandler handler, int slot, ItemStack stack) {
        if (handler instanceof IItemHandlerModifiable modifiable) {
            modifiable.setStackInSlot(slot, stack);
        }
    }

    private static void removeOneItem(IItemHandler handler, int slot, ItemStack stack) {
        int count = stack.getCount();
        if (handler instanceof IItemHandlerModifiable modifiable) {
            if (count > 1) {
                ItemStack reduced = stack.copy();
                reduced.shrink(1);
                modifiable.setStackInSlot(slot, reduced);
            } else {
                modifiable.setStackInSlot(slot, ItemStack.EMPTY);
            }
        } else {
            handler.extractItem(slot, 1, false);
        }
    }

    private static void destroyStorageAndDropContents(ServerLevel level, IItemHandler handler, BlockPos pos) {
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
                if (handler instanceof IItemHandlerModifiable modifiable) {
                    modifiable.setStackInSlot(i, ItemStack.EMPTY);
                } else {
                    handler.extractItem(i, stack.getCount(), false);
                }
            }
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        infected(level).remove(pos);
        timers(level).remove(pos);
    }
}
