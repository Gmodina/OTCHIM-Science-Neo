package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.items.ItemBeamGun;
import com.OTCHIM.otchim_science.network.PacketActivateGravityWell;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

/**
 * Port of 1.12.2 {@code client/KeyBindings} (client-only part):
 * <ul>
 *   <li>G (old {@code openGuiKey}) - open the beam gun potentiometer dial</li>
 *   <li>Y (old {@code GRAVITY_WELL_KEY}) - activate the gravity well</li>
 * </ul>
 */
@EventBusSubscriber(modid = OtchimScience.MODID, value = Dist.CLIENT)
public final class ClientKeyMappings {
    public static KeyMapping gravityWellKey;
    public static KeyMapping openGuiKey;

    private ClientKeyMappings() {
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        openGuiKey = new KeyMapping(KeyBindings.KEY_OPEN_GUI, InputConstants.KEY_G, KeyBindings.CATEGORY);
        event.register(openGuiKey);

        gravityWellKey = new KeyMapping(KeyBindings.KEY_GRAVITY_WELL, InputConstants.KEY_Y, KeyBindings.CATEGORY);
        event.register(gravityWellKey);

        // Display name used in the gravity pendant tooltips
        KeyBindings.setGravityWellKeyName(gravityWellKey.getTranslatedKeyMessage().getString());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (TimeFreezeClientHandler.isFrozen()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        while (openGuiKey != null && openGuiKey.consumeClick()) {
            if (mc.player != null) {
                ItemBeamGun.openGuiIfHolding(mc.player);
            }
        }
        while (gravityWellKey != null && gravityWellKey.consumeClick()) {
            PacketActivateGravityWell.sendToServer();
        }
    }
}
