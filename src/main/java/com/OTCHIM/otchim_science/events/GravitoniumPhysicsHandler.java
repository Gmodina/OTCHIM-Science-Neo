package com.OTCHIM.otchim_science.events;

import com.OTCHIM.otchim_science.ModItems;
import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.items.ItemGravitoniumBoots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Port of 1.12.2 {@code events/GravitoniumPhysicsHandler}: carried Gravitonium
 * is heavy.
 * <ul>
 *   <li>Slowness (level 4, reduced by Strength) while any gravitonium is carried;</li>
 *   <li>after 20 ticks of falling extra downward velocity, heavier than vanilla;</li>
 *   <li>increased fall distance/damage, and with Gravitonium Boots a landing after
 *       more than 2 blocks of fall triggers a ground shockwave: blocks of a flat
 *       circle around the impact are launched outward as vanilla falling block
 *       entities (they hop and land one block away from the center; no block crushing)
 *       and all living entities standing in that circle take anvil damage (capped at 100).</li>
 * </ul>
 *
 * <p>Weights: ingot = 1, block = 9, rod = 3, boots = 2. Shulker box contents are
 * counted through the {@code container} data component (1.21.1 replacement for
 * the 1.12.2 {@code BlockEntityTag} NBT).</p>
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class GravitoniumPhysicsHandler {
    private static final Map<UUID, Integer> FALLING_TICKS = new HashMap<>();

    private static final int INGOT_WEIGHT = 1;
    private static final int BLOCK_WEIGHT = 9;
    private static final int ROD_WEIGHT = 3;

    /** Boots shockwave: radius grows by 1 per 20 blocks of fall, capped at 4. */
    private static final float SHOCKWAVE_RADIUS_STEP = 20.0F;
    private static final int MAX_SHOCKWAVE_RADIUS = 4;
    /** Launch velocity of scattered blocks: ~1 block outward, ~1.3 blocks upward hop. */
    private static final double SCATTER_HORIZONTAL_SPEED = 0.10;
    private static final double SCATTER_VERTICAL_SPEED = 0.32;
    /** Same hardness limit as the falling Gravitonium Block (excludes bedrock/unbreakable). */
    private static final float SCATTER_MAX_HARDNESS = 70.0F;

    private GravitoniumPhysicsHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        int count = getTotalGravitoniumCount(player);
        UUID uuid = player.getUUID();

        // ==========================================
        // 1. SLOWNESS EFFECT (REDUCED BY STRENGTH)
        // ==========================================
        if (count > 0) {
            int slownessAmp = 3;
            MobEffectInstance strength = player.getEffect(MobEffects.DAMAGE_BOOST);
            if (strength != null) {
                slownessAmp -= (strength.getAmplifier() + 1);
            }
            if (slownessAmp >= 0) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, slownessAmp, false, false));
            } else {
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            }
        }

        // ==========================================
        // 2. FALLING PHYSICS
        // (same adjustment on both sides, like 1.12.2, so the client prediction matches)
        // ==========================================
        if (count == 0) {
            FALLING_TICKS.remove(uuid);
            return;
        }

        float weightMult = getWeightMultiplier(player);
        Vec3 motion = player.getDeltaMovement();
        boolean isFalling = !player.onGround()
                && motion.y < 0
                && !player.isFallFlying()
                && !player.getAbilities().flying;

        if (isFalling) {
            int ticks = FALLING_TICKS.getOrDefault(uuid, 0) + 1;
            FALLING_TICKS.put(uuid, ticks);
            if (ticks >= 20 && weightMult > 0.0F) {
                double my;
                if (!player.isInWater() && !player.isInLava()) {
                    my = motion.y - (0.15 * count) * weightMult;
                    if (my < -3.0) {
                        my = -3.0;
                    }
                } else {
                    my = motion.y - (0.3 * count) * weightMult;
                    if (my < -1.5) {
                        my = -1.5;
                    }
                }
                player.setDeltaMovement(motion.x, my, motion.z);
            }
        } else {
            FALLING_TICKS.put(uuid, 0);
        }
    }

    // ==========================================
    // FALL DAMAGE (SELF + ENTITIES BELOW)
    // ==========================================

    @SubscribeEvent
    public static void onPlayerFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        boolean hasBoots = !boots.isEmpty() && boots.getItem() instanceof ItemGravitoniumBoots;

        int count = getTotalGravitoniumCount(player);
        if (count == 0 && !hasBoots) {
            return;
        }

        float weightMult = getWeightMultiplier(player);
        event.setDistance(event.getDistance() * (1.0F + (count * 0.5F * weightMult)));
        event.setDamageMultiplier(event.getDamageMultiplier() * (1.0F + (count * weightMult)));

        if (hasBoots && !player.level().isClientSide && player.fallDistance > 2.0F) {
            impactShockwave(player, player.fallDistance);
        }
    }

    /** Boots shockwave radius: 1 block, +1 per 20 blocks fallen, maximum 4 blocks. */
    public static int getShockwaveRadius(float fallDistance) {
        return Math.max(1, Math.min(MAX_SHOCKWAVE_RADIUS, 1 + (int) (fallDistance / SHOCKWAVE_RADIUS_STEP)));
    }

    /**
     * Landing shockwave of the Gravitonium Boots.
     *
     * <p>Everything happens on a flat circle of {@link #getShockwaveRadius} blocks
     * around the supporting block the player landed on (only that single block layer,
     * nothing above or below):</p>
     * <ul>
     *   <li>all blocks of the circle (except the block directly under the player) are
     *       removed without drops and spawned as vanilla {@link FallingBlockEntity}
     *       (the same falling-block entity technique the Gravitonium Block uses when it
     *       falls) launched outward: they hop up and fly ~1 block away from the center,
     *       then land and place themselves. They do NOT crush blocks on landing;</li>
     *   <li>all living entities standing in the circle (old vertical band around the
     *       player's feet) take the anvil-like impact damage.</li>
     * </ul>
     */
    private static void impactShockwave(Player player, float fallDistance) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        int radius = getShockwaveRadius(fallDistance);

        // Block layer the player landed on (supporting block, e.g. full block or slab)
        BlockPos groundCenter = player.getOnPos();
        int radiusSq = radius * radius;

        // 1. Scatter the blocks of the flat circular layer
        int scattered = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radiusSq) {
                    continue; // flat circle, not a square
                }
                if (dx == 0 && dz == 0) {
                    continue; // keep the block under the player's feet
                }

                BlockPos target = new BlockPos(groundCenter.getX() + dx, groundCenter.getY(), groundCenter.getZ() + dz);
                BlockState state = level.getBlockState(target);
                if (state.isAir() || state.liquid()) {
                    continue;
                }
                float hardness = state.getDestroySpeed(level, target);
                if (hardness < 0.0F || hardness > SCATTER_MAX_HARDNESS) {
                    continue; // unbreakable / too hard (same rule as the falling Gravitonium Block)
                }

                // Remove without drops: the block itself flies away as a vanilla falling block
                level.destroyBlock(target, false);
                FallingBlockEntity falling = FallingBlockEntity.fall(level, target, state);
                double len = Math.sqrt(dx * dx + dz * dz);
                falling.setDeltaMovement(
                        (dx / len) * SCATTER_HORIZONTAL_SPEED,
                        SCATTER_VERTICAL_SPEED,
                        (dz / len) * SCATTER_HORIZONTAL_SPEED);
                scattered++;
            }
        }

        if (scattered > 0) {
            level.playSound(null, groundCenter.getX() + 0.5, groundCenter.getY() + 1.0, groundCenter.getZ() + 0.5,
                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0F, 0.5F);
        }

        // 2. Area damage: flat circle around the player (+0.5 block margin so entities
        // standing on the affected rim blocks are included), old vertical band (y-1..y+0.5)
        double hitRadius = radius + 0.5;
        double hitRadiusSq = hitRadius * hitRadius;
        AABB area = new AABB(
                player.getX() - hitRadius, player.getY() - 1.0, player.getZ() - hitRadius,
                player.getX() + hitRadius, player.getY() + 0.5, player.getZ() + hitRadius);
        float damage = Math.min(100.0F, fallDistance * 2.0F);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (target == player || !target.isAlive()) {
                continue;
            }
            double ddx = target.getX() - player.getX();
            double ddz = target.getZ() - player.getZ();
            if (ddx * ddx + ddz * ddz > hitRadiusSq) {
                continue; // circular area, not a square
            }
            target.hurt(level.damageSources().source(DamageTypes.FALLING_ANVIL), damage);
        }
    }

    // ==========================================
    // WEIGHT COUNTING (INGOTS + BLOCKS + RODS + SHULKERS + BOOTS)
    // ==========================================

    private static int getTotalGravitoniumCount(Player player) {
        int count = 0;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            count += countGravitoniumInStack(inventory.getItem(i));
        }
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        if (!boots.isEmpty() && boots.getItem() instanceof ItemGravitoniumBoots) {
            count += 2;
        }
        return count;
    }

    /** Weight of a single item in ingot equivalents (ingot 1, block 9, rod 3, else 0). */
    private static int getWeightPerItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        Item item = stack.getItem();
        if (item == ModItems.GRAVITONIUM_INGOT.get()) {
            return INGOT_WEIGHT;
        }
        if (item == ModItems.GRAVITONIUM_BLOCK.get()) {
            return BLOCK_WEIGHT;
        }
        if (item == ModItems.GRAVITONIUM_ROD.get()) {
            return ROD_WEIGHT;
        }
        return 0;
    }

    /**
     * Total weight of a stack (weight per item x stack size), including the
     * contents of shulker boxes / containers stored in the {@code container}
     * data component.
     */
    private static int countGravitoniumInStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        int count = 0;

        int weight = getWeightPerItem(stack);
        if (weight > 0) {
            count += stack.getCount() * weight;
        }

        ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
        if (contents != null) {
            for (ItemStack inner : contents.nonEmptyItems()) {
                int innerWeight = getWeightPerItem(inner);
                if (innerWeight > 0) {
                    count += inner.getCount() * innerWeight;
                }
            }
        }
        return count;
    }

    private static float getWeightMultiplier(Player player) {
        MobEffectInstance strength = player.getEffect(MobEffects.DAMAGE_BOOST);
        if (strength != null) {
            int amp = strength.getAmplifier();
            float reduction = (amp + 1) * 0.2F;
            return Math.max(0.0F, 1.0F - reduction);
        }
        return 1.0F;
    }
}
