package com.OTCHIM.otchim_science.block;

import com.OTCHIM.otchim_science.items.ItemManaCrystal;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Port of 1.12.2 {@code BlockManaOre}: silk touch gives mana crystals + 3-7 XP,
 * otherwise the block only crumbles into dust particles (no item drop).
 *
 * <p>Stage 3: particles + XP are ported. The silk-touch crystal drop
 * ({@code ItemManaCrystal.createRandomCrystal()}) is wired in Stage 4 when the
 * item exists (loot table {@code data/otchim_science/loot_table/blocks/mana_ore.json}).</p>
 */
public class BlockManaOre extends Block {
    public static final MapCodec<BlockManaOre> CODEC = simpleCodec(BlockManaOre::new);

    public BlockManaOre(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    private static boolean hasSilkTouch(LevelAccessor level, ItemStack tool) {
        if (tool.isEmpty()) {
            return false;
        }
        return tool.getEnchantmentLevel(
                level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                        .getHolderOrThrow(Enchantments.SILK_TOUCH)) > 0;
    }

    @Override
    public int getExpDrop(BlockState state, LevelAccessor level, BlockPos pos,
                          @Nullable BlockEntity blockEntity, @Nullable Entity breaker, ItemStack tool) {
        if (hasSilkTouch(level, tool)) {
            return Mth.nextInt(level.getRandom(), 3, 7);
        }
        return 0;
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (level instanceof ServerLevel serverLevel) {
            boolean silk = hasSilkTouch(serverLevel, tool);
            if (!silk) {
                // 1.12.2: light-blue concrete dust (meta 3) as FALLING_DUST particles
                BlockParticleOption dust = new BlockParticleOption(ParticleTypes.FALLING_DUST,
                        Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState());
                RandomSource rand = serverLevel.getRandom();
                for (int i = 0; i < 25; i++) {
                    double px = pos.getX() + 0.2 + rand.nextDouble() * 0.6;
                    double py = pos.getY() + 0.6 + rand.nextDouble() * 0.5;
                    double pz = pos.getZ() + 0.2 + rand.nextDouble() * 0.6;
                    serverLevel.sendParticles(dust, px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
            // Stage 4: silk touch -> spawn 1 random Mana Crystal stack (ItemManaCrystal.createRandomCrystal)
            if (silk) {
                ItemStack crystal = ItemManaCrystal.createRandomCrystal();
                Block.popResource(level, pos, crystal);
            }
        }
    }
}
