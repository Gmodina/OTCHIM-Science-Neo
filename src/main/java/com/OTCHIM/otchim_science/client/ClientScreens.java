package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.client.screen.PotentiometerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * Opens menu-less client screens (ported from the 1.12.2 client proxy /
 * {@code ItemBeamGun.openGuiIfHolding}). Client-only.
 */
public final class ClientScreens {

    private ClientScreens() {
    }

    /** Opens the beam gun power dial (old {@code GuiPotentiometer}). */
    public static void openPotentiometer(Player player) {
        Minecraft.getInstance().setScreen(new PotentiometerScreen(player));
    }
}
