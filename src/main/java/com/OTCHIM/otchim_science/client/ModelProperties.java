package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.ModItems;
import com.OTCHIM.otchim_science.OtchimScience;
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
            // Chaotic glitching Chaosium Shard texture
            ItemProperties.register(ModItems.CHAOSIUM_SHARD.get(), CHAOSIUM_FRAME, (stack, level, entity, seed) -> {
                long time = System.currentTimeMillis();
                int frame;
                // 20% chance of a "glitch": a fully random frame
                if (GLITCH_RANDOM.nextInt(100) < 20) {
                    frame = GLITCH_RANDOM.nextInt(GLITCH_FRAMES);
                    // 5% chance to show the "broken" frame (index 5)
                    if (GLITCH_RANDOM.nextInt(100) < 5) {
                        frame = 5;
                    }
                } else {
                    frame = (int) ((time / 400) % GLITCH_FRAMES);
                }
                return (float) frame;
            });

            // Coated Sylvarium Ingot model
            ItemProperties.register(ModItems.SYLVARIUM_INGOT.get(), SYLVARIUM_COATED,
                    (stack, level, entity, seed) -> ItemSylvariumIngot.isCoated(stack) ? 1.0F : 0.0F);
        });
    }
}
