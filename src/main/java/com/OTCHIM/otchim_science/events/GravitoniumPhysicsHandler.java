package com.OTCHIM.otchim_science.events;

import com.OTCHIM.otchim_science.ModItems;
import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.items.ItemGravitoniumBoots;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Port of 1.12.2 {@code events/GravitoniumPhysicsHandler}: carried Gravitonium
 * is heavy.
 * <ul>
 *   <li>Slowness (level 4, reduced by Strength) while any gravitonium is carried;</li>
 *   <li>after 20 ticks of falling extra downward velocity, heavier than vanilla;</li>
 *   <li>increased fall distance/damage, and with Gravitonium Boots a falling
 *       player crushes entities below (anvil damage, capped at 100).</li>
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
            AABB aabb = new AABB(
                    player.getX() - 1.0, player.getY() - 1.0, player.getZ() - 1.0,
                    player.getX() + 1.0, player.getY() + 0.5, player.getZ() + 1.0);
            List<LivingEntity> entities = player.level().getEntitiesOfClass(LivingEntity.class, aabb);
            float damage = Math.min(100.0F, player.fallDistance * 2.0F);
            for (LivingEntity target : entities) {
                if (target != player && target.isAlive()) {
                    target.hurt(player.damageSources().source(DamageTypes.FALLING_ANVIL), damage);
                    target.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                            SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0F, 0.8F);
                }
            }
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
