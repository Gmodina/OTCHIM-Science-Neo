package com.OTCHIM.otchim_science.block;

import com.OTCHIM.otchim_science.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.util.ObfuscationReflectionHelper;

/**
 * Port of 1.12.2 {@code BlockAnthracene}: liquid anthracene, low viscosity.
 * Slightly slows entities, lets them swim up faster than in tar.
 */
public class BlockAnthracene extends LiquidBlock {
    public BlockAnthracene(Properties properties) {
        super(ModFluids.LIQUID_ANTHRACENE.get(), properties);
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
        double entityCenterY = entity.getY() + entity.getBbHeight() / 2.0;
        if (entityCenterY < pos.getY() || entityCenterY > pos.getY() + 1.0) {
            return;
        }

        Vec3 motion = entity.getDeltaMovement();
        double mx = motion.x * 0.8D;
        double mz = motion.z * 0.8D;
        double my = motion.y;

        if (isTryingToSwimUp(entity)) {
            my += 0.05D;
            if (my < 0.18D) {
                my = 0.18D;
            }
        } else {
            if (my < 0) {
                my *= 0.85D;
            }
            if (my > 0) {
                my *= 0.65D;
            }
        }

        if (my > 0.25D) my = 0.25D;
        if (my < -0.25D) my = -0.25D;

        entity.setDeltaMovement(mx, my, mz);
    }
}
