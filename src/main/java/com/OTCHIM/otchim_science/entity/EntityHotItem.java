package com.OTCHIM.otchim_science.entity;

import com.OTCHIM.otchim_science.ModEntities;
import com.OTCHIM.otchim_science.tile.TileManaTemperer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.Level;

/**
 * Port of 1.12.2 {@code EntityHotItem}: a freshly tempered ("hot") item.
 * Falling into water tempers it (and makes it unbreakable); otherwise it melts
 * once its 5-second {@code TemperDeadline} passes.
 */
public class EntityHotItem extends ItemEntity {

    public EntityHotItem(EntityType<? extends EntityHotItem> type, Level level) {
        super(type, level);
    }

    public EntityHotItem(Level level, double x, double y, double z, ItemStack stack) {
        this(ModEntities.HOT_ITEM.get(), level);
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

        ItemStack stack = this.getItem();
        if (!TileManaTemperer.isHot(stack)) {
            return;
        }

        // Fell into water -> tempered
        if (this.isInWater()) {
            this.temper(stack);
            return;
        }

        // 5-second timer (game time)
        long deadline = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getLong(TileManaTemperer.TAG_DEADLINE);
        if (this.level().getGameTime() > deadline) {
            this.melt();
        }
    }

    private void temper(ItemStack stack) {
        CompoundTag nbt = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        nbt.putInt(TileManaTemperer.TAG_STATE, TileManaTemperer.STATE_TEMPERED);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(nbt));
        // Old NBT "Unbreakable = true" -> 1.21.1 unbreakable component
        stack.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        this.setItem(stack);
        if (this.level() instanceof ServerLevel ws) {
            ws.sendParticles(ParticleTypes.SMOKE,
                    this.getX(), this.getY() + 0.3, this.getZ(), 20, 0.2, 0.2, 0.2, 0.01);
        }
    }

    private void melt() {
        if (this.level() instanceof ServerLevel ws) {
            ws.sendParticles(ParticleTypes.LARGE_SMOKE,
                    this.getX(), this.getY() + 0.3, this.getZ(), 30, 0.25, 0.25, 0.25, 0.02);
        }
        this.discard();
    }
}
