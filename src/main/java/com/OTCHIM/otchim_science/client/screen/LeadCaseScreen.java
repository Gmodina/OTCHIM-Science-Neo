package com.OTCHIM.otchim_science.client.screen;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.gui.LeadCaseMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of 1.12.2 {@code gui/GuiLeadCase}: plain background texture, the
 * Chaosium slot is rendered by the container screen itself.
 */
public class LeadCaseScreen extends AbstractContainerScreen<LeadCaseMenu> {
    private static final ResourceLocation BG_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "textures/gui/container/case.png");

    public LeadCaseScreen(LeadCaseMenu menu, Inventory inventory, Component title) {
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
        guiGraphics.blit(BG_TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // The 1.12.2 GUI had no title / inventory labels.
    }
}
