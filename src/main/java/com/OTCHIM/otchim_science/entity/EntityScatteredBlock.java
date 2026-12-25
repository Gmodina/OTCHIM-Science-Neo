package com.OTCHIM.otchim_science.entity;

import com.OTCHIM.otchim_science.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block knocked out of the ground by the Gravitonium Boots landing shockwave.
 *
 * <p>Uses the same falling-block entity principle as the falling Gravitonium
 * Block (a {@link FallingBlockEntity} subclass with its own {@code BlockState},
 * rendered by {@code FallingBlockRenderer}), but it is launched with an initial
 * velocity: it hops and flies sideways, then places itself on landing. It does
 * NOT crush blocks on landing. If it cannot be placed (occupied landing spot),
 * it drops the block's loot as if the block was broken with a pickaxe, instead
 * of dropping the raw block item.</p>
 */
public class EntityScatteredBlock extends FallingBlockEntity {
    /** Tool used to compute drops ("as if broken with a pickaxe"). */
    private static final ItemStack DROP_TOOL = new ItemStack(Items.DIAMOND_PICKAXE);

    private BlockState scatteredState;

    public EntityScatteredBlock(EntityType<? extends EntityScatteredBlock> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public EntityScatteredBlock(Level level, double x, double y, double z, BlockState state) {
        this(ModEntities.SCATTERED_BLOCK.get(), level);
        this.setPos(x, y, z);
        this.xo = x;
        this.yo = y;
        this.zo = z;
        this.scatteredState = state;
        this.setStartPos(this.blockPosition());
    }

    @Override
    public BlockState getBlockState() {
        return this.scatteredState != null ? this.scatteredState : super.getBlockState();
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        // The vanilla spawn packet carries the block state id (Block.getId(getBlockState()))
        super.recreateFromPacket(packet);
        this.scatteredState = Block.stateById(packet.getData());
    }

    @Override
    public void tick() {
        BlockState state = this.getBlockState();
        if (state == null || state.isAir()) {
            this.discard();
            return;
        }

        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        this.time++;

        // Vanilla falling block physics (gravity 0.04, drag 0.98)
        this.applyGravity();
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().scale(0.98));

        if (this.level().isClientSide) {
            return;
        }

        if (this.onGround()) {
            BlockPos landingPos = this.blockPosition();
            BlockState current = this.level().getBlockState(landingPos);
            boolean freeBelow = FallingBlock.isFree(this.level().getBlockState(landingPos.below()));
            boolean canSurvive = state.canSurvive(this.level(), landingPos) && !freeBelow;
            boolean canReplace = current.canBeReplaced(
                    new DirectionalPlaceContext(this.level(), landingPos, Direction.DOWN, ItemStack.EMPTY, Direction.UP));

            if (canReplace && canSurvive && this.level().setBlock(landingPos, state, 3)) {
                this.discard();
            } else {
                // Could not be placed -> drop as if the block was broken with a pickaxe
                this.dropLikeBrokenWithPickaxe(landingPos, state);
                this.discard();
            }
        } else if (this.time > 200) {
            this.dropLikeBrokenWithPickaxe(this.blockPosition(), state);
            this.discard();
        }
    }

    /** Drops the block's loot table (using a pickaxe) instead of the raw block item. */
    private void dropLikeBrokenWithPickaxe(BlockPos pos, BlockState state) {
        if (this.level() instanceof ServerLevel serverLevel) {
            Block.dropResources(state, serverLevel, pos, null, null, DROP_TOOL.copy());
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        // Do not call super: it would save the unused private vanilla blockState (sand).
        if (this.scatteredState != null) {
            compound.put("BlockState", NbtUtils.writeBlockState(this.scatteredState));
        }
        compound.putInt("Time", this.time);
        compound.putDouble("VX", this.getDeltaMovement().x);
        compound.putDouble("VY", this.getDeltaMovement().y);
        compound.putDouble("VZ", this.getDeltaMovement().z);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        // Do not call super: it would overwrite the vanilla private blockState.
        if (compound.contains("BlockState", 10)) {
            this.scatteredState = NbtUtils.readBlockState(
                    this.level().holderLookup(Registries.BLOCK), compound.getCompound("BlockState"));
        }
        this.time = compound.getInt("Time");
        this.setDeltaMovement(compound.getDouble("VX"), compound.getDouble("VY"), compound.getDouble("VZ"));
    }
}
