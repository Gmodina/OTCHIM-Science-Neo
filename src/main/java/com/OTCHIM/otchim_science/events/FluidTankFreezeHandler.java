package com.OTCHIM.otchim_science.events;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.entity.EntityFluidTankItem;
import com.OTCHIM.otchim_science.util.HbmCompat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Port of 1.12.2 {@code events/FluidTankFreezeHandler}: dropped HBM fluid tanks
 * (liquid anthracene) are replaced by {@link EntityFluidTankItem}, which freezes
 * into Anthracene when surrounded by ice in water.
 *
 * <p>Optional HBM integration: when HBM is not installed (or the tank item is
 * absent) this handler does nothing.</p>
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class FluidTankFreezeHandler {

    private FluidTankFreezeHandler() {
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) {
            return;
        }
        Entity entity = event.getEntity();

        // Recursion guard: do not touch our own custom entity
        if (entity instanceof EntityFluidTankItem) {
            return;
        }
        if (!(entity instanceof ItemEntity item)) {
            return;
        }

        ItemStack stack = item.getItem();
        if (!HbmCompat.isAnthraceneTank(stack)) {
            return;
        }

        EntityFluidTankItem custom = new EntityFluidTankItem(event.getLevel(),
                item.getX(), item.getY(), item.getZ(), stack);
        custom.setDeltaMovement(item.getDeltaMovement());
        custom.setDefaultPickUpDelay();
        event.setCanceled(true);
        event.getLevel().addFreshEntity(custom);
    }
}
