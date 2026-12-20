package com.OTCHIM.otchim_science.entity;

import com.OTCHIM.otchim_science.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of 1.12.2 {@code EntityGravitoniumItem}: a heavy dropped item that sinks
 * to the bottom of liquids instantly and slowly crushes soft blocks below it.
 */
public class EntityGravitoniumItem extends ItemEntity {

    /** Cooldown so the ingot does not break blocks too often. */
    private int breakCooldown = 0;

    public EntityGravitoniumItem(EntityType<? extends EntityGravitoniumItem> type, Level level) {
        super(type, level);
    }

    public EntityGravitoniumItem(Level level, double x, double y, double z, ItemStack stack) {
        this(ModEntities.GRAVITONIUM_ITEM.get(), level);
        this.setPos(x, y, z);
        this.setItem(stack);
        this.lifespan = stack.getEntityLifespan(level);
        // Slightly faster fall in the air for a feeling of weight (old: motionY = -1.6)
        this.setDeltaMovement(level.random.nextDouble() * 0.2 - 0.1, -1.6, level.random.nextDouble() * 0.2 - 0.1);
    }

    @Override
    public void tick() {
        super.tick();

        // Logic runs on the server only
        if (this.level().isClientSide) {
            return;
        }

        if (this.breakCooldown > 0) {
            this.breakCooldown--;
        }

        // 1. LIQUID MECHANICS: instant sinking to the bottom
        BlockPos pos = this.blockPosition();
        if (!this.level().getBlockState(pos).getFluidState().isEmpty()) {
            BlockPos.MutableBlockPos checkPos = pos.mutable();
            while (checkPos.getY() > 0 && !this.level().getBlockState(checkPos).getFluidState().isEmpty()) {
                checkPos.move(Direction.DOWN);
            }
            // Teleport the item to the bottom surface
            this.setPos(this.getX(), checkPos.getY() + 0.5, this.getZ());
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x, 0.0, motion.z);
            this.fallDistance = 0;
            return; // no block breaking inside liquids
        }

        // 2. BLOCK MECHANICS: crush strictly one block below
        if (this.breakCooldown <= 0) {
            BlockPos below = BlockPos.containing(this.getX(), this.getY() - 0.1, this.getZ());
            BlockState stateBelow = this.level().getBlockState(below);

            if (!stateBelow.isAir()) {
                float hardness = stateBelow.getDestroySpeed(this.level(), below);
                // hardness >= 0 excludes bedrock; hardness < 50 is strictly weaker than obsidian
                if (hardness >= 0.0F && hardness < 50.0F) {
                    this.level().destroyBlock(below, true);
                    // 500-tick cooldown imitates the "pressing through" time
                    this.breakCooldown = 500;
                }
            }
        }
    }
}
