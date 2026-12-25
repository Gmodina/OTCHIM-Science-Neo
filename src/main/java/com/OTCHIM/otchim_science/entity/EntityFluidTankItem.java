package com.OTCHIM.otchim_science.entity;

import com.OTCHIM.otchim_science.ModEntities;
import com.OTCHIM.otchim_science.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of 1.12.2 {@code entity/EntityFluidTankItem}: a dropped HBM fluid tank
 * (liquid anthracene). If it lies in water that is surrounded by ice on the
 * bottom and the four horizontal sides (not the top), after 5 seconds it
 * freezes into Anthracene (same stack size).
 *
 * <p>HBM is optional: the entity is only spawned by {@code FluidTankFreezeHandler}
 * when the matching HBM tank item is present.</p>
 */
public class EntityFluidTankItem extends ItemEntity {
    private static final int CONVERSION_DELAY = 100; // 5 seconds = 100 ticks

    private int conversionTimer = 0;

    public EntityFluidTankItem(EntityType<? extends EntityFluidTankItem> type, Level level) {
        super(type, level);
    }

    public EntityFluidTankItem(Level level, double x, double y, double z, ItemStack stack) {
        this(ModEntities.FLUID_TANK_ITEM.get(), level);
        this.setPos(x, y, z);
        this.setItem(stack);
        this.lifespan = stack.getEntityLifespan(level);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || this.isRemoved()) {
            return;
        }

        // Find the water block the item is in
        BlockPos pos = this.blockPosition();
        BlockPos waterPos = null;
        if (isWater(this.level().getBlockState(pos))) {
            waterPos = pos;
        } else if (isWater(this.level().getBlockState(pos.below()))) {
            waterPos = pos.below();
        }

        // Not in water -> reset the timer
        if (waterPos == null) {
            this.conversionTimer = 0;
            return;
        }

        // Check the 5 neighbours of the water block (all sides except the top)
        boolean surroundedByIce = isIce(this.level().getBlockState(waterPos.below()))
                && isIce(this.level().getBlockState(waterPos.north()))
                && isIce(this.level().getBlockState(waterPos.south()))
                && isIce(this.level().getBlockState(waterPos.east()))
                && isIce(this.level().getBlockState(waterPos.west()));

        if (surroundedByIce) {
            this.conversionTimer++;

            // Visual freezing indication (particles every 10 ticks)
            if (this.conversionTimer % 10 == 0 && this.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SNOWFLAKE,
                        this.getX(), this.getY() + 0.3, this.getZ(),
                        3, 0.2, 0.2, 0.2, 0.02);
            }

            if (this.conversionTimer >= CONVERSION_DELAY) {
                this.convertToAnthracene();
            }
        } else {
            // Ice removed or the item moved -> reset the timer
            this.conversionTimer = 0;
        }
    }

    private static boolean isWater(BlockState state) {
        return state.is(Blocks.WATER);
    }

    private static boolean isIce(BlockState state) {
        return state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE) || state.is(Blocks.FROSTED_ICE);
    }

    private void convertToAnthracene() {
        int count = this.getItem().getCount();
        ItemStack anthracene = new ItemStack(ModItems.ANTHRACENE.get(), count);

        ItemEntity newItem = new ItemEntity(this.level(), this.getX(), this.getY(), this.getZ(), anthracene);
        newItem.setDeltaMovement(this.getDeltaMovement());
        newItem.setDefaultPickUpDelay();
        this.level().addFreshEntity(newItem);

        // Conversion effects
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SNOWFLAKE,
                    this.getX(), this.getY() + 0.3, this.getZ(),
                    20, 0.3, 0.3, 0.3, 0.05);
            serverLevel.sendParticles(ParticleTypes.CLOUD,
                    this.getX(), this.getY() + 0.3, this.getZ(),
                    10, 0.2, 0.2, 0.2, 0.02);
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 0.8F, 1.4F);

        this.discard();
    }
}
