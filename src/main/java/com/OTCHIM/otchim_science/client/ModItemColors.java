package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.ModItems;
import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.items.ItemManaCrystal;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * Port of 1.12.2 {@code client/ModItemColors}: tints the Mana Crystal by its
 * flux amount (min flux: pale blue-green, max flux: violet-blue).
 * 1.21.1 reads the flux from the {@code mana_flux} data component.
 */
@EventBusSubscriber(modid = OtchimScience.MODID, value = Dist.CLIENT)
public final class ModItemColors {

    private ModItemColors() {
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            if (tintIndex != 0) {
                return 0xFFFFFFFF;
            }
            int flux = ItemManaCrystal.getFlux(stack);
            float ratio = (float) (flux - ItemManaCrystal.MIN_FLUX)
                    / (ItemManaCrystal.MAX_FLUX - ItemManaCrystal.MIN_FLUX);
            ratio = Mth.clamp(ratio, 0.0F, 1.0F);

            int red = (int) (100 + ratio * 50);
            int green = (int) (200 - ratio * 100);
            int blue = 255;
            // 1.21.1 uses the alpha channel of the tint colour (0 would make the item invisible)
            return 0xFF000000 | (red << 16) | (green << 8) | blue;
        }, ModItems.MANA_CRYSTAL.get());
    }
}
