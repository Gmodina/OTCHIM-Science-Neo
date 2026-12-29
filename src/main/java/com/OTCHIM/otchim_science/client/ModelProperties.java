package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.ModItems;
import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.items.ItemChaosium;
import com.OTCHIM.otchim_science.items.ItemSylvariumIngot;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.Random;

/**
 * Client item model properties (1.21.1 replacement for 1.12.2
 * {@code ModelRegistryHandler} + the sylvarium model switch from
 * {@code ClientProxy}).
 * <ul>
 *   <li>{@code otchim_science:chaosium_frame} (0..5): glitchy Chaosium Shard
 *       texture frames (20% random frame, 5% "broken" frame 5, otherwise the
 *       frame changes every 400 ms), like 1.12.2 {@code ModelRegistryHandler};</li>
 *   <li>{@code otchim_science:sylvarium_coated} (0/1): coated Sylvarium Ingot
 *       uses the Ag3Kh texture.</li>
 * </ul>
 * The matching overrides live in {@code models/item/chaosium_shard.json} and
 * {@code models/item/sylvarium_ingot.json}.
 */
@EventBusSubscriber(modid = OtchimScience.MODID, value = Dist.CLIENT)
public final class ModelProperties {
    public static final ResourceLocation CHAOSIUM_FRAME =
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "chaosium_frame");
    public static final ResourceLocation SYLVARIUM_COATED =
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "sylvarium_coated");

    /** Number of glitch frames (chaosium_0 .. chaosium_5). */
    private static final int GLITCH_FRAMES = 6;
    private static final Random GLITCH_RANDOM = new Random();

    private ModelProperties() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            // Chaotic glitching Chaosium Shard texture (speeds up with saturation)
            ItemProperties.register(ModItems.CHAOSIUM_SHARD.get(), CHAOSIUM_FRAME, (stack, level, entity, seed) -> {
                int saturation = ItemChaosium.getSaturation(stack);
                long time = System.currentTimeMillis();
                long interval = Math.max(25, 400 - (long) (375.0 * ((double) saturation / 10000.0)));
                int frame;
                if (GLITCH_RANDOM.nextInt(100) < (20 + (int)(60.0 * ((double) saturation / 10000.0)))) {
                    frame = GLITCH_RANDOM.nextInt(GLITCH_FRAMES);
                    if (GLITCH_RANDOM.nextInt(100) < (5 + (int)(20.0 * ((double) saturation / 10000.0)))) {
                        frame = 5;
                    }
                } else {
                    frame = (int) ((time / interval) % GLITCH_FRAMES);
                }
                return (float) frame;
            });

            // Coated Sylvarium Ingot model
            ItemProperties.register(ModItems.SYLVARIUM_INGOT.get(), SYLVARIUM_COATED,
                    (stack, level, entity, seed) -> ItemSylvariumIngot.isCoated(stack) ? 1.0F : 0.0F);
        });
    }
}
