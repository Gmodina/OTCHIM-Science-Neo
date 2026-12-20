package com.OTCHIM.otchim_science.entity;

import com.OTCHIM.otchim_science.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of 1.12.2 {@code EntityGravityPendantItem}: a dropped gravity pendant
 * reacts with liquids instantly and with rain after 5 seconds, starting a
 * luminuim implosion at its position.
 */
public class EntityGravityPendantItem extends ItemEntity {

    private static final int RAIN_THRESHOLD = 100; // 5 seconds

    private int rainExposureTimer = 0;
    private int spawnDelay = 20;

    public EntityGravityPendantItem(EntityType<? extends EntityGravityPendantItem> type, Level level) {
        super(type, level);
    }

    public EntityGravityPendantItem(Level level, double x, double y, double z, ItemStack stack) {
        this(ModEntities.GRAVITY_PENDANT_ITEM.get(), level);
        this.setPos(x, y, z);
        this.setItem(stack);
        this.lifespan = stack.getEntityLifespan(level);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }

        // Activation delay
        if (this.spawnDelay > 0) {
            this.spawnDelay--;
            return;
        }

        // Recursion guard
        if (this.getPersistentData().getBoolean("SpawnedByImplosion")) {
            this.getPersistentData().remove("SpawnedByImplosion");
            return;
        }

        BlockPos pos = this.blockPosition();

        // Water / lava / other liquid check
        if (!this.level().getBlockState(pos).getFluidState().isEmpty()) {
            this.triggerImplosion();
            return;
        }

        // Rain check
        if (this.level().isRainingAt(pos)) {
            this.rainExposureTimer++;

            // Visualization
            if (this.rainExposureTimer % 10 == 0 && this.level() instanceof ServerLevel ws) {
                ws.sendParticles(ParticleTypes.LARGE_SMOKE,
                        pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                        1, 0.0, 0.1, 0.0, 0.05);
            }

            if (this.rainExposureTimer >= RAIN_THRESHOLD) {
                this.triggerImplosion();
            }
        } else {
            this.rainExposureTimer = 0;
        }
    }

    private void triggerImplosion() {
        // Implosion with the strength of 4 ingots
        Vec3 implosionPos = new Vec3(this.getX(), this.getY(), this.getZ());
        EntityLuminiumItem.createImplosion(this.level(), implosionPos, 4);
        this.discard();
    }
}
