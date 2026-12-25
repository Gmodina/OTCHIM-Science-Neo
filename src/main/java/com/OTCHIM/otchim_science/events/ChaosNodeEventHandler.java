package com.OTCHIM.otchim_science.events;

import com.OTCHIM.otchim_science.ModBlocks;
import com.OTCHIM.otchim_science.ModDamageTypes;
import com.OTCHIM.otchim_science.ModMobEffects;
import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.tile.TileChaosNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;

/**
 * Port of 1.12.2 {@code events/ChaosNodeEventHandler}:
 * <ul>
 *   <li>Chaos Vision effect: +20% XP from orbs (min +1) and happy villager particles;</li>
 *   <li>death by chrono decay: a cloud of white dust (snow falling dust);</li>
 *   <li>taking damage within 10 blocks of a Chaos Node: random x0.0..x3.0 damage
 *       multiplier with action bar hints.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class ChaosNodeEventHandler {
    private static final int NODE_CHECK_RADIUS = 10;

    private ChaosNodeEventHandler() {
    }

    // ------------------------------------------------------------------ XP bonus

    @SubscribeEvent
    public static void onPlayerPickupXp(PlayerXpEvent.PickupXp event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }

        if (player.hasEffect(ModMobEffects.CHAOS_VISION)) {
            ExperienceOrb orb = event.getOrb();
            int originalXP = orb.value;
            int bonusXP = Math.max(1, (int) (originalXP * 0.20f)); // +20%, minimum +1
            orb.value = originalXP + bonusXP;

            // Visual feedback: green particles around the player
            if (player.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        player.getX(), player.getY() + 1.5, player.getZ(),
                        5, 0.3, 0.3, 0.3, 0.05);
            }
        }
    }

    // ------------------------------------------------------------------ death by aging

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide) {
            return;
        }
        // Only chrono decay (aging) deaths crumble to dust
        if (!event.getSource().is(ModDamageTypes.CHRONO_DECAY)) {
            return;
        }

        if (player.level() instanceof ServerLevel level) {
            // Dense cloud of white dust (snow layer block dust)
            level.sendParticles(
                    new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SNOW.defaultBlockState()),
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    150, 0.4, 0.8, 0.4, 0.05);
        }
    }

    // ------------------------------------------------------------------ damage near a chaos node

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide) {
            return;
        }

        if (!isNearChaosNode(player)) {
            return;
        }

        float originalDamage = event.getNewDamage();
        // Random modifier from -1.0 to +2.0 (-100% .. +200%)
        float randomModifier = (float) (player.level().random.nextDouble() * 3.0 - 1.0);
        float multiplier = Math.max(0.0f, 1.0f + randomModifier);
        event.setNewDamage(originalDamage * multiplier);

        // Visual feedback in the action bar to avoid chat spam
        if (multiplier < 0.5f) {
            player.displayClientMessage(Component.literal("§a§l§k Боль Уменьшена"), true);
        } else if (multiplier > 1.5f) {
            player.displayClientMessage(Component.literal("§c§l§k Боль Усилена"), true);
        }
    }

    /**
     * Whether any Chaos Node block entity is within 10 blocks of the player.
     * (1.12.2 iterated the loaded tile entity list; the cube scan only touches
     * already loaded chunks and only runs when the player takes damage.)
     */
    private static boolean isNearChaosNode(Player player) {
        BlockPos center = player.blockPosition();
        BlockPos min = center.offset(-NODE_CHECK_RADIUS, -NODE_CHECK_RADIUS, -NODE_CHECK_RADIUS);
        BlockPos max = center.offset(NODE_CHECK_RADIUS, NODE_CHECK_RADIUS, NODE_CHECK_RADIUS);
        double maxDistSq = (double) NODE_CHECK_RADIUS * NODE_CHECK_RADIUS;

        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (!player.level().isLoaded(pos)) {
                continue;
            }
            // Cheap block check before touching the block entity
            if (!player.level().getBlockState(pos).is(ModBlocks.CHAOS_NODE.get())) {
                continue;
            }
            if (player.level().getBlockEntity(pos) instanceof TileChaosNode
                    && pos.distToCenterSqr(player.getX(), player.getY(), player.getZ()) <= maxDistSq) {
                return true;
            }
        }
        return false;
    }
}
