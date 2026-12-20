package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.client.KeyBindings;
import com.OTCHIM.otchim_science.entity.EntityGravityPendantItem;
import com.OTCHIM.otchim_science.util.GravityWellHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/**
 * Port of 1.12.2 {@code items/ItemGravityPendant} (registry id {@code gravity_pendant},
 * stack size 1): the uncased gravity pendant. Baubles AMULET slot becomes the
 * Curios {@code necklace} slot ({@link ICurioItem}).
 *
 * <p>Water, 5 seconds of rain, or health below 2 hearts triggers a luminuim
 * implosion and destroys the pendant. Item NBT lives in {@code custom_data}
 * under the same keys as in 1.12.2.</p>
 */
public class ItemGravityPendant extends Item implements ICurioItem {
    public static final int VIRTUAL_MAX_DURABILITY = 100;

    public ItemGravityPendant(Properties properties) {
        super(properties);
    }

    // ==========================================
    // CUSTOM ENTITY (same behaviour as luminium)
    // ==========================================

    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return true;
    }

    @Override
    public Entity createEntity(Level level, Entity location, ItemStack stack) {
        EntityGravityPendantItem customItem = new EntityGravityPendantItem(level,
                location.getX(), location.getY(), location.getZ(), stack);
        if (location instanceof ItemEntity original) {
            customItem.setDeltaMovement(original.getDeltaMovement());
            customItem.setDefaultPickUpDelay();
        }
        return customItem;
    }

    // ==========================================
    // CURIO TICK
    // ==========================================

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide) {
            return;
        }

        GravityWellHelper.initNBT(stack);
        CompoundTag nbt = GravityWellHelper.getTag(stack);

        // Ability cooldown
        int cooldown = nbt.getInt(GravityWellHelper.TAG_ABILITY_COOLDOWN);
        if (cooldown > 0) {
            nbt.putInt(GravityWellHelper.TAG_ABILITY_COOLDOWN, cooldown - 1);
            GravityWellHelper.saveTag(stack, nbt);
        }

        // === Gravity well visual effect ===
        // (re-reads and saves the tag itself, decrementing GravityWellActiveTicks)
        GravityWellHelper.tickGravityWellParticles(player, stack);

        // === WATER CHECK (implosion) ===
        nbt = GravityWellHelper.getTag(stack);
        if (player.isInWater()) {
            if (!nbt.getBoolean(GravityWellHelper.TAG_WATER_IMPLOSION)) {
                nbt.putBoolean(GravityWellHelper.TAG_WATER_IMPLOSION, true);
                GravityWellHelper.saveTag(stack, nbt);
                GravityWellHelper.triggerWaterImplosion(player);
                return;
            }
        } else {
            nbt.putBoolean(GravityWellHelper.TAG_WATER_IMPLOSION, false);
            GravityWellHelper.saveTag(stack, nbt);
        }

        // === RAIN CHECK (5 seconds = 100 ticks) ===
        BlockPos pos = player.blockPosition();
        if (player.level().isRainingAt(pos)) {
            int rainTimer = nbt.getInt("RainExposureTimer") + 1;
            nbt.putInt("RainExposureTimer", rainTimer);
            GravityWellHelper.saveTag(stack, nbt);

            // Visualisation: smoke every 10 ticks
            if (rainTimer % 10 == 0 && player.level() instanceof ServerLevel ws) {
                ws.sendParticles(ParticleTypes.LARGE_SMOKE,
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        1, 0.0, 0.1, 0.0, 0.05);
            }

            if (rainTimer >= 100) {
                nbt.putInt("RainExposureTimer", 0);
                GravityWellHelper.saveTag(stack, nbt);
                GravityWellHelper.triggerWaterImplosion(player);
                return;
            }
        } else {
            nbt.putInt("RainExposureTimer", 0);
            GravityWellHelper.saveTag(stack, nbt);
        }

        // === LOW HEALTH CHECK (< 2 hearts = 4 HP) ===
        if (player.getHealth() < 4.0F) {
            if (!nbt.getBoolean("LowHealthImplosionTriggered")) {
                nbt.putBoolean("LowHealthImplosionTriggered", true);
                GravityWellHelper.saveTag(stack, nbt);

                // Red blood particles
                if (player.level() instanceof ServerLevel ws) {
                    DustParticleOptions red = new DustParticleOptions(new Vector3f(1.0F, 0.0F, 0.0F), 1.0F);
                    for (int i = 0; i < 30; i++) {
                        ws.sendParticles(red,
                                player.getX(), player.getY() + 1.0, player.getZ(),
                                1, 1.0, 0.0, 0.0, 0.0);
                    }
                }

                GravityWellHelper.triggerWaterImplosion(player);
                return;
            }
        } else {
            nbt.putBoolean("LowHealthImplosionTriggered", false);
            GravityWellHelper.saveTag(stack, nbt);
        }
    }

    @Override
    public void onEquip(SlotContext slotContext, ItemStack prevStack, ItemStack stack) {
        GravityWellHelper.initNBT(stack);
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    @Override
    public boolean canUnequip(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    // ==========================================
    // ENCHANTING
    // ==========================================

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public int getEnchantmentValue() {
        return 0;
    }

    // ==========================================
    // TOOLTIP
    // ==========================================

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        GravityWellHelper.initNBT(stack);
        CompoundTag nbt = GravityWellHelper.getTag(stack);
        int charge = nbt.getInt(GravityWellHelper.TAG_CHARGE);
        String btn = KeyBindings.getGravityWellKeyName();

        String chargeColor = charge >= GravityWellHelper.MAX_CHARGE ? "§a" : "§e";
        tooltip.add(Component.literal("§7Кулон из гравитония и люминия без защитного корпуса."));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§7Заряд: " + chargeColor + charge + "/" + GravityWellHelper.MAX_CHARGE));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§5Кнопка способности(" + btn + "): " + "Гравитационный колодец"));
    }
}
