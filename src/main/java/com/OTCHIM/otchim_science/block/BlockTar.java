package com.OTCHIM.otchim_science.block;

import com.OTCHIM.otchim_science.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.util.ObfuscationReflectionHelper;

import java.util.Optional;

/**
 * Port of 1.12.2 {@code BlockTar}: viscous charcoal tar.
 * Slows entities strongly, pulls them down, lets them swim up slowly on jump.
 * Burning entities that stand in tar are ignited.
 */
public class BlockTar extends LiquidBlock {
    public BlockTar(Properties properties) {
        super(ModFluids.CHARCOAL_TAR.get(), properties);
    }

    /**
     * 1.21.1 replacement for the 1.12.2 {@code BucketFillHandler} tar branch:
     * picking up a tar source with a bucket already works through
     * {@code LiquidBlock.pickupBlock} + {@code BaseFlowingFluid.Properties.bucket};
     * only the lava-like fill sound differs from vanilla.
     */
    @Override
    public Optional<SoundEvent> getPickupSound() {
        return Optional.of(SoundEvents.BUCKET_FILL_LAVA);
    }

    private static boolean isTryingToSwimUp(Entity entity) {
        if (entity instanceof LivingEntity living) {
            try {
                Boolean jumping = ObfuscationReflectionHelper.getPrivateValue(LivingEntity.class, living, "jumping");
                return jumping != null && jumping;
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        // 1.12.2: only when entity center is inside this block's Y range
        double entityCenterY = entity.getY() + entity.getBbHeight() / 2.0;
        if (entityCenterY < pos.getY() || entityCenterY > pos.getY() + 1.0) {
            return;
        }

        Vec3 motion = entity.getDeltaMovement();
        double mx = motion.x * 0.4D;
        double mz = motion.z * 0.4D;
        double my = motion.y;

        if (isTryingToSwimUp(entity)) {
            // Jump pressed: compensate gravity + slow buoyancy impulse
            my += 0.04D;
            if (my < 0.12D) {
                my = 0.12D;
            }
        } else {
            // No jump: tar strongly resists sinking
            if (my < 0) {
                my *= 0.6D;
            }
            // Inertia dies out immediately after releasing jump
            if (my > 0) {
                my *= 0.5D;
            }
        }

        // Very low max sinking/buoyancy speed in tar
        if (my > 0.18D) my = 0.18D;
        if (my < -0.18D) my = -0.18D;

        entity.setDeltaMovement(mx, my, mz);

        // Ignite living entities standing in tar (server side)
        if (!level.isClientSide && entity instanceof LivingEntity) {
            entity.igniteForSeconds(2.0F);
        }
    }
}
