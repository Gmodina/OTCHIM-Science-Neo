package com.OTCHIM.otchim_science.tile;

import com.OTCHIM.otchim_science.ModBlockEntities;
import com.OTCHIM.otchim_science.mana.IManaConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * Port of 1.12.2 {@code TileSylvariumWire}: the mana wire network.
 * Flux is injected by sources once per second and instantly delivered to all
 * connected consumers, capped at 500 F/s per line (excess is "tunneled"/leaked
 * as particles). Creative wire overrides the cap to unlimited.
 */
public class TileSylvariumWire extends BlockEntity {
    /** Line throughput: 500 F/s. */
    public static final float MAX_TRANSFER_PER_SECOND = 500.0F;
    /** Protection against huge networks. */
    private static final int MAX_NETWORK_SCAN = 500;

    public TileSylvariumWire(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SYLVARIUM_WIRE.get(), pos, state);
    }

    protected TileSylvariumWire(net.minecraft.world.level.block.entity.BlockEntityType<?> type,
                                BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Max throughput of this wire. Overridden in creative wire (no limit). */
    protected float getMaxTransferPerSecond() {
        return MAX_TRANSFER_PER_SECOND;
    }

    /**
     * Flux pulse injection into the network. Called by sources once per second.
     * The network instantly delivers mana to consumers (max 500 F/s).
     * Everything above the limit and everything not accepted is leaked.
     */
    public void transmitFlux(float amount) {
        if (level == null || level.isClientSide || amount <= 0) {
            return;
        }

        // 1. Whole wire network
        List<TileSylvariumWire> network = findNetwork();

        // 2. Throughput cap -> tunneling
        float toDeliver = Math.min(amount, getMaxTransferPerSecond());
        float tunnelingExcess = amount - toDeliver;

        // 3. All consumers connected to the network
        List<IManaConsumer> consumers = findConsumers(network);

        // 4. Delivery
        float undelivered = distributeToConsumers(consumers, toDeliver);

        // 5. Leak excess along the whole network
        float totalLeak = tunnelingExcess + undelivered;
        if (totalLeak > 0) {
            spawnLeakParticles(network, totalLeak);
        }
    }

    /** Distributes mana between consumers. Returns undelivered remainder. */
    private float distributeToConsumers(List<IManaConsumer> consumers, float amount) {
        List<IManaConsumer> active = new ArrayList<>();
        for (IManaConsumer c : consumers) {
            if (c.canAcceptMana()) {
                active.add(c);
            }
        }
        if (active.isEmpty()) {
            return amount;
        }

        float remaining = amount;
        for (int i = 0; i < active.size() && remaining > 0.001f; i++) {
            // Fair share: remainder divided between the remaining consumers
            float share = remaining / (active.size() - i);
            float accepted = active.get(i).insertMana(share, false);
            remaining -= accepted;
        }
        return remaining;
    }

    /** BFS: all wires connected to this one. */
    public List<TileSylvariumWire> findNetwork() {
        List<TileSylvariumWire> network = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        Queue<TileSylvariumWire> queue = new LinkedList<>();
        queue.add(this);
        visited.add(getBlockPos());
        Class<?> myClass = this.getClass();
        while (!queue.isEmpty() && network.size() < MAX_NETWORK_SCAN) {
            TileSylvariumWire cur = queue.poll();
            network.add(cur);
            for (Direction dir : Direction.values()) {
                BlockPos np = cur.getBlockPos().relative(dir);
                if (visited.contains(np)) {
                    continue;
                }
                BlockEntity te = cur.getLevel().getBlockEntity(np);
                if (te != null && te.getClass() == myClass) {
                    visited.add(np);
                    queue.add((TileSylvariumWire) te);
                }
            }
        }
        return network;
    }

    /** All consumers adjacent to any wire of the network. */
    private List<IManaConsumer> findConsumers(List<TileSylvariumWire> network) {
        List<IManaConsumer> consumers = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        for (TileSylvariumWire wire : network) {
            for (Direction dir : Direction.values()) {
                BlockPos np = wire.getBlockPos().relative(dir);
                if (seen.contains(np)) {
                    continue;
                }
                seen.add(np);
                BlockEntity te = wire.getLevel().getBlockEntity(np);
                if (te instanceof IManaConsumer && !(te instanceof TileSylvariumWire)) {
                    consumers.add((IManaConsumer) te);
                }
            }
        }
        return consumers;
    }

    /**
     * Splits the list of wires into DISTINCT networks.
     * Needed by sources that have several connection points.
     */
    public static List<List<TileSylvariumWire>> findDistinctNetworks(List<TileSylvariumWire> seeds) {
        List<List<TileSylvariumWire>> networks = new ArrayList<>();
        Set<BlockPos> globalVisited = new HashSet<>();

        for (TileSylvariumWire seed : seeds) {
            if (seed.isRemoved() || globalVisited.contains(seed.getBlockPos())) {
                continue;
            }
            Class<?> wireClass = seed.getClass(); // network type is determined by the seed
            List<TileSylvariumWire> network = new ArrayList<>();
            Queue<TileSylvariumWire> queue = new LinkedList<>();
            queue.add(seed);
            globalVisited.add(seed.getBlockPos());
            while (!queue.isEmpty() && network.size() < MAX_NETWORK_SCAN) {
                TileSylvariumWire cur = queue.poll();
                network.add(cur);
                for (Direction dir : Direction.values()) {
                    BlockPos np = cur.getBlockPos().relative(dir);
                    if (globalVisited.contains(np)) {
                        continue;
                    }
                    BlockEntity te = cur.getLevel().getBlockEntity(np);
                    if (te != null && te.getClass() == wireClass) {
                        globalVisited.add(np);
                        queue.add((TileSylvariumWire) te);
                    }
                }
            }
            networks.add(network);
        }
        return networks;
    }

    /** Leak particles along the whole network. */
    private void spawnLeakParticles(List<TileSylvariumWire> network, float leakAmount) {
        if (network.isEmpty()) {
            return;
        }
        int total = Math.min(100, 6 + (int) Math.sqrt(leakAmount));
        int perWire = Math.max(1, total / network.size());
        for (TileSylvariumWire wire : network) {
            wire.spawnLeakParticlesLocal(perWire);
        }
    }

    public void spawnLeakParticlesLocal(int count) {
        if (level == null || level.isClientSide || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        double cx = getBlockPos().getX() + 0.5;
        double cy = getBlockPos().getY() + 0.5;
        double cz = getBlockPos().getZ() + 0.5;
        for (int i = 0; i < count; i++) {
            double phi = level.random.nextDouble() * Math.PI * 2;
            double cosTheta = level.random.nextDouble() * 2.0 - 1.0;
            double sinTheta = Math.sqrt(1.0 - cosTheta * cosTheta);
            double speed = 0.2 + level.random.nextDouble() * 0.4;
            serverLevel.sendParticles(ParticleTypes.ENCHANT, cx, cy, cz, 0,
                    sinTheta * Math.cos(phi) * speed,
                    cosTheta * speed,
                    sinTheta * Math.sin(phi) * speed, 1.0);
        }
    }
}
