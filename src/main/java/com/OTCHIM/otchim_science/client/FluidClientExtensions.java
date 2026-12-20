package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.ModFluids;
import com.OTCHIM.otchim_science.OtchimScience;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * Client-only fluid rendering (still/flowing textures) for tar and anthracene.
 * 1.12.2 used forge fluid blockstates; in 1.21.1 textures are supplied through
 * {@link IClientFluidTypeExtensions}.
 */
@EventBusSubscriber(modid = OtchimScience.MODID, value = Dist.CLIENT)
public final class FluidClientExtensions {
    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "block/charcoal_tar_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "block/charcoal_tar_flow");
            }
        }, ModFluids.CHARCOAL_TAR_TYPE.get());

        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "block/liquid_anthracene_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "block/liquid_anthracene_flow");
            }
        }, ModFluids.LIQUID_ANTHRACENE_TYPE.get());
    }

    private FluidClientExtensions() {
    }
}