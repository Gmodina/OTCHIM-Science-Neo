package com.OTCHIM.otchim_science.block;

import com.OTCHIM.otchim_science.tile.TileChaosNode;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Port of 1.12.2 {@code BlockChaosNode}: the Chaos Node (unbreakable, light
 * level 3, damages players who try to mine it).
 */
public class BlockChaosNode extends Block implements EntityBlock {
    public static final MapCodec<BlockChaosNode> CODEC = simpleCodec(BlockChaosNode::new);

    public BlockChaosNode(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileChaosNode(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof TileChaosNode node) {
                node.tick();
            }
        };
    }

    // ==========================================
    // PUNISHMENT FOR TRYING TO BREAK IT WITH A PICKAXE
    // (1.12.2 onBlockClicked -> 1.21.1 attack)
    // ==========================================
    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && player != null) {
            player.hurt(level.damageSources().magic(), 4.0F);
        }
    }
}
