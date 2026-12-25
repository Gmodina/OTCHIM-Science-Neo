package com.OTCHIM.otchim_science.client.screen;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.gui.ExtractorMenu;
import com.OTCHIM.otchim_science.tile.TileExtractorCore;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Port of 1.12.2 {@code gui/GuiExtractor}: fuel slot frame, extractor status,
 * bonus mana and time until the next desertification cycle. Values come from
 * the synced client-side block entity.
 */
public class ExtractorScreen extends AbstractContainerScreen<ExtractorMenu> {
    private static final ResourceLocation BG =
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "textures/gui/container/extractor.png");

    public ExtractorScreen(ExtractorMenu menu, Inventory inventory, Component title) {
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
        guiGraphics.blit(BG, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        // Fuel slot frame (position matches ExtractorMenu: 80, 60)
        int slotX = this.leftPos + 79;
        int slotY = this.topPos + 59;
        guiGraphics.fill(slotX, slotY, slotX + 18, slotY + 18, 0xFF8B8B8B);
        guiGraphics.fill(slotX + 1, slotY + 1, slotX + 17, slotY + 17, 0xFF373737);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        TileExtractorCore te = this.menu.te;
        if (te == null) {
            return;
        }

        int left = 10;
        int top = 15;

        // === EXTRACTOR STATUS ===
        String status;
        switch (te.getBlockReason()) {
            case WORKING:
                status = "§aРаботает";
                break;
            case NO_FUEL:
                status = "§eНет топлива — положите взрывчатку";
                break;
            case EDGE:
                status = "§cЭкстрактор на краю биома!";
                break;
            case OCCUPIED:
                status = "§cБиом занят другим экстрактором!";
                break;
            case BIOME_DESTROYED:
                status = "§4Биом уничтожен. Работа остановлена.";
                break;
            default:
                status = "§7Инициализация...";
                break;
        }
        guiGraphics.drawString(this.font, status, left, top, 0xFFFFFF, false);

        if (te.getBlockReason() == TileExtractorCore.BlockReason.WORKING) {
            guiGraphics.drawString(this.font,
                    "§bДобавочная мана: +" + String.format("%.1f", te.getAddedMana()) + " Ф/с",
                    left, top + 15, 0xFFFFFF, false);

            int remaining = te.getDesertExpandInterval() - te.getDesertTimer();
            if (remaining < 0) {
                remaining = 0;
            }
            int minutes = remaining / 1200;
            int seconds = (remaining % 1200) / 20;
            guiGraphics.drawString(this.font, "§7До цикла: " + minutes + "м " + seconds + "с",
                    left, top + 30, 0xFFFFFF, false);
        }

        if (te.isBiomeDestroyed()) {
            guiGraphics.drawString(this.font, "§4Биом уничтожен. Экстрактор остановлен.",
                    left, top + 65, 0xFFFFFF, false);
        }
    }
}
