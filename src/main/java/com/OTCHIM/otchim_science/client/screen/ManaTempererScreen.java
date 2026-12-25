package com.OTCHIM.otchim_science.client.screen;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.gui.ManaTempererMenu;
import com.OTCHIM.otchim_science.tile.TileManaTemperer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of 1.12.2 {@code gui/GuiManaTemperer}: FE bar, tempering progress bar
 * and two status lines. Values come from the synced client-side block entity.
 */
public class ManaTempererScreen extends AbstractContainerScreen<ManaTempererMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "textures/gui/container/temperer.png");

    public ManaTempererScreen(ManaTempererMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        // 1.21.1: AbstractContainerScreen.render no longer renders item tooltips
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        TileManaTemperer te = this.menu.te;
        int energy = te != null ? te.getEnergy() : 0;
        int progress = te != null ? te.getProgress() : 0;

        // FE bar
        guiGraphics.fill(this.leftPos + 8, this.topPos + 8, this.leftPos + 168, this.topPos + 18, 0xFF555555);
        int ew = (int) (158 * (energy / (float) TileManaTemperer.MAX_ENERGY));
        guiGraphics.fill(this.leftPos + 9, this.topPos + 9, this.leftPos + 9 + ew, this.topPos + 17, 0xFFFF6600);

        // Tempering progress
        int pw = (int) (48 * (progress / (float) TileManaTemperer.PROCESS_DURATION));
        guiGraphics.fill(this.leftPos + 64, this.topPos + 38, this.leftPos + 64 + pw, this.topPos + 48, 0xFF00CCFF);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        TileManaTemperer te = this.menu.te;
        int energy = te != null ? te.getEnergy() : 0;
        float manaRate = te != null ? te.getManaRate() : 0;

        guiGraphics.drawString(this.font, "FE: " + energy + " / " + TileManaTemperer.MAX_ENERGY,
                8, 21, 0x404040, false);
        guiGraphics.drawString(this.font, "Мана: " + String.format("%.0f", manaRate) + " Ф/с",
                8, 31, 0x404040, false);
    }
}
