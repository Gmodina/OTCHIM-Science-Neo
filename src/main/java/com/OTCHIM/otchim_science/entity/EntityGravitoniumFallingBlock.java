package com.OTCHIM.otchim_science.entity;

import com.OTCHIM.otchim_science.ModBlocks;
import com.OTCHIM.otchim_science.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of 1.12.2 {@code EntityGravitoniumFallingBlock}: the falling Gravitonium
 * Block. Keeps the 1.12.2 custom physics: on landing after a fall of more than
 * 2 blocks it crushes a block below (hardness <= 70, not bedrock) and plays an
 * anvil sound with stone particles.
 *
 * <p>In 1.21.1 {@code FallingBlockEntity.blockState} is private without a setter,
 * so this subclass keeps its own state, overrides {@link #getBlockState()} (used
 * by the vanilla {@code FallingBlockRenderer}) and fully overrides {@link #tick()}.
 * </p>
 */
public class EntityGravitoniumFallingBlock extends FallingBlockEntity {

    private BlockState gravitoniumState;
    private double initialY;
    private boolean hasTrackedInitialY = false;

    public EntityGravitoniumFallingBlock(EntityType<? extends EntityGravitoniumFallingBlock> type, Level level) {
        super(type, level);
        this.gravitoniumState = ModBlocks.GRAVITONIUM_BLOCK.get().defaultBlockState();
    }

    public EntityGravitoniumFallingBlock(Level level, double x, double y, double z, BlockState state) {
        this(ModEntities.GRAVITONIUM_FALLING_BLOCK.get(), level);
        this.setPos(x, y, z);
        this.gravitoniumState = state;
        this.initialY = y;
        this.hasTrackedInitialY = true;
    }

    @Override
    public BlockState getBlockState() {
        return this.gravitoniumState;
    }

    @Override
    public void tick() {
        BlockState blockState = this.gravitoniumState;
        if (blockState == null || blockState.isAir()) {
            this.discard();
            return;
        }

        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();

        if (this.time++ == 0) {
            BlockPos blockpos = this.blockPosition();
            if (this.level().isLoaded(blockpos)
                    && this.level().getBlockState(blockpos).getBlock() == blockState.getBlock()) {
                this.level().removeBlock(blockpos, false);
            } else if (!this.level().isClientSide) {
                this.discard();
                return;
            }
        }

        if (this.time > 100 && !this.level().isClientSide) {
            this.discard();
            return;
        }

        if (!this.hasTrackedInitialY) {
            this.initialY = this.getY();
            this.hasTrackedInitialY = true;
        }

        this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.04, 0.0));
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().scale(0.98));

        if (!this.level().isClientSide) {
            if (this.onGround()) {
                double fallen = this.initialY - this.getY();

                // Impact damage to entities standing at the landing spot
                // (vanilla falling-anvil formula: ceil(fallDistance - 1) * 2, capped at 40)
                int hurtSteps = Mth.ceil(fallen - 1.0);
                if (hurtSteps > 0) {
                    float damage = Math.min(hurtSteps * 2.0F, 40.0F);
                    for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox(),
                            e -> e.isAlive() && !e.isSpectator() && !(e instanceof Player p && p.isCreative()))) {
                        target.hurt(this.level().damageSources().fallingBlock(this), damage);
                    }
                }

                if (fallen > 2.0) {
                    BlockPos below = this.blockPosition().below();
                    BlockState belowState = this.level().getBlockState(below);
                    float hardness = belowState.getDestroySpeed(this.level(), below);

                    // Break only if the block is not air/bedrock, is breakable and hardness <= 70
                    if (!belowState.isAir()
                            && !belowState.is(Blocks.BEDROCK)
                            && hardness >= 0
                            && hardness <= 70) {
                        this.level().destroyBlock(below, true);
                    }

                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.0F, 0.5F);

                    if (this.level() instanceof ServerLevel ws) {
                        ws.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                                this.getX(), this.getY(), this.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
                    }
                } else {
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.5F, 0.8F);
                }

                BlockPos pos = this.blockPosition();
                if (this.level().isEmptyBlock(pos)) {
                    this.level().setBlock(pos, blockState, 3);
                } else {
                    this.spawnAtLocation(new ItemStack(ModBlocks.GRAVITONIUM_BLOCK.get()));
                }
                this.discard();
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        // Do not call super: it would save the unused private vanilla blockState (sand).
        compound.put("BlockState", NbtUtils.writeBlockState(this.gravitoniumState));
        compound.putInt("Time", this.time);
        compound.putDouble("InitialY", this.initialY);
        compound.putBoolean("HasTrackedInitialY", this.hasTrackedInitialY);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        // Do not call super: it would overwrite the vanilla private blockState.
        if (compound.contains("BlockState", 10)) {
            this.gravitoniumState = NbtUtils.readBlockState(
                    this.level().holderLookup(Registries.BLOCK), compound.getCompound("BlockState"));
        }
        this.time = compound.getInt("Time");
        this.initialY = compound.getDouble("InitialY");
        this.hasTrackedInitialY = compound.getBoolean("HasTrackedInitialY");
    }
}
