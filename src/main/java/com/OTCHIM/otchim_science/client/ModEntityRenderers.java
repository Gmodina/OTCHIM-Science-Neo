package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.ModEntities;
import com.OTCHIM.otchim_science.OtchimScience;
import net.minecraft.client.renderer.entity.FallingBlockRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Client-only entity renderers. The custom item entities are {@code ItemEntity}
 * subclasses, so the vanilla {@link ItemEntityRenderer} renders them; the custom
 * falling block reuses the vanilla {@link FallingBlockRenderer} (its
 * {@code getBlockState()} returns the gravitonium state).
 */
@EventBusSubscriber(modid = OtchimScience.MODID, value = Dist.CLIENT)
public final class ModEntityRenderers {
    private ModEntityRenderers() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.GRAVITONIUM_ITEM.get(), ItemEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.LUMINIUM_ITEM.get(), ItemEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.HOT_ITEM.get(), ItemEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.GRAVITY_PENDANT_ITEM.get(), ItemEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.GRAVITONIUM_FALLING_BLOCK.get(), FallingBlockRenderer::new);
        event.registerEntityRenderer(ModEntities.SCATTERED_BLOCK.get(), FallingBlockRenderer::new);
        event.registerEntityRenderer(ModEntities.FLUID_TANK_ITEM.get(), ItemEntityRenderer::new);
    }
}
