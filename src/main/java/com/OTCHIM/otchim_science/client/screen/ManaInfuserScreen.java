package com.OTCHIM.otchim_science.client.screen;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.gui.ManaInfuserMenu;
import com.OTCHIM.otchim_science.network.PacketInfuserSettings;
import com.OTCHIM.otchim_science.tile.TileManaInfuser;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of 1.12.2 {@code gui/GuiManaInfuser}: two editable fields (mana flow
 * and flux per ingot) that send {@code PacketInfuserSettings} on every valid
 * change, plus timer, ambient mana and heat readouts.
 */
public class ManaInfuserScreen extends AbstractContainerScreen<ManaInfuserMenu> {
    private static final ResourceLocation BG_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "textures/gui/container/mana_infuser.png");

    private EditBox manaFlowField;
    private EditBox fluxField;

    private float lastManaFlow = -1;
    private float lastFlux = -1;

    public ManaInfuserScreen(ManaInfuserMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();

        TileManaInfuser te = this.menu.te;
        float manaFlow = te != null ? te.manaFlow : 10.0f;
        float fluxPerIngot = te != null ? te.fluxPerIngot : 100.0f;

        this.manaFlowField = new EditBox(this.font, this.leftPos + 10, this.topPos + 15, 50, 12,
                Component.literal("Mana flow"));
        this.manaFlowField.setMaxLength(10);
        this.manaFlowField.setBordered(true);
        this.manaFlowField.setValue(String.valueOf(manaFlow));
        this.manaFlowField.setResponder(text -> trySendUpdate(0, text));

        this.fluxField = new EditBox(this.font, this.leftPos + 10, this.topPos + 35, 50, 12,
                Component.literal("Flux per ingot"));
        this.fluxField.setMaxLength(10);
        this.fluxField.setBordered(true);
        this.fluxField.setValue(String.valueOf(fluxPerIngot));
        this.fluxField.setResponder(text -> trySendUpdate(1, text));

        this.lastManaFlow = manaFlow;
        this.lastFlux = fluxPerIngot;

        this.addRenderableWidget(this.manaFlowField);
        this.addRenderableWidget(this.fluxField);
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
        TileManaInfuser te = this.menu.te;
        float manaFlow = te != null ? te.manaFlow : 0.0f;
        float fluxPerIngot = te != null ? te.fluxPerIngot : 0.0f;
        ItemStack input = te != null ? te.getInventory().getStackInSlot(ManaInfuserMenu.INPUT_SLOT) : ItemStack.EMPTY;
        float displayTimer = input.isEmpty()
                ? (fluxPerIngot / Math.max(0.1f, manaFlow))
                : (te != null ? te.timer : 0.0f);

        guiGraphics.drawString(this.font, String.format("Таймер: %.1f", displayTimer),
                10, 55, 0x404040, false);
        guiGraphics.drawString(this.font, "Среда (Ψ): " + (te != null ? te.ambientMana : 0),
                10, 67, 0x404040, false);

        double heat = te != null ? te.heat : 0.0;
        int heatColor = heat > 50_000_000.0 ? 0xFF0000 : 0x404040;
        String heatStr = "Тепло (Q): " + formatHeat(heat);
        guiGraphics.drawString(this.font, heatStr, 90, 67, heatColor, false);
    }

    private void trySendUpdate(int fieldId, String text) {
        try {
            float value = Float.parseFloat(text);
            if (fieldId == 0 && value != this.lastManaFlow) {
                PacketInfuserSettings.sendToServer(this.menu.getPos(), 0, value);
                this.lastManaFlow = value;
            } else if (fieldId == 1 && value != this.lastFlux) {
                PacketInfuserSettings.sendToServer(this.menu.getPos(), 1, value);
                this.lastFlux = value;
            }
        } catch (NumberFormatException e) {
            // Not a number (yet) - ignore
        }
    }

    private static String formatHeat(double heat) {
        if (heat >= 1_000_000.0) {
            return String.format("%.1fM", heat / 1_000_000.0);
        } else if (heat >= 1_000.0) {
            return String.format("%.1fK", heat / 1_000.0);
        }
        return String.format("%.0f", heat);
    }
}
