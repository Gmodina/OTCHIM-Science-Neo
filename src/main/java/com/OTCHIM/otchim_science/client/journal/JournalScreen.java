package com.OTCHIM.otchim_science.client.journal;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.api.JournalEntry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * Research Journal screen (2.5.0): an open old greasy diary with two pages.
 * Left page — list of unlocked entries (click to open), right page — the full
 * entry rendered with markdown, colored text and images. Scroll with the mouse
 * wheel; ESC or the "X" in the corner closes the journal.
 */
public class JournalScreen extends Screen {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "textures/gui/journal/journal_bg.png");
    private static final int IMAGE_W = 360;
    private static final int IMAGE_H = 232;

    // Left page (list)
    private static final int LIST_X = 30;
    private static final int LIST_Y = 54;
    private static final int LIST_W = 132;
    private static final int ROW_H = 14;
    private static final int MAX_ROWS = 10;

    // Right page (entry)
    private static final int CONTENT_X = 198;
    private static final int CONTENT_Y = 50;
    private static final int CONTENT_W = 132;
    private static final int CONTENT_H = 150;

    private int leftPos;
    private int topPos;

    private ResourceLocation selectedId;
    private JournalMarkdown.Layout layout;
    private JournalEntry layoutEntry;
    private int contentScroll = 0;
    private int listScrollRow = 0;

    public JournalScreen() {
        super(Component.translatable("container.otchim_science.journal"));
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - IMAGE_W) / 2;
        this.topPos = (this.height - IMAGE_H) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static int textColor() {
        return JournalMarkdown.INK;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0.0F, 0.0F, IMAGE_W, IMAGE_H, IMAGE_W, IMAGE_H);

        List<JournalEntry> entries = ClientJournalData.getEntries();
        if (selectedId == null && !entries.isEmpty()) {
            selectedId = entries.get(0).id();
        }
        JournalEntry selected = null;
        int selectedIndex = -1;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).id().equals(selectedId)) {
                selected = entries.get(i);
                selectedIndex = i;
                break;
            }
        }
        if (selected == null) {
            selectedId = null;
            layout = null;
            layoutEntry = null;
        }

        drawList(graphics, entries, selectedIndex, mouseX, mouseY);
        drawEntry(graphics, selected, mouseX, mouseY);
        drawCloseButton(graphics, mouseX, mouseY);
    }

    // ------------------------------------------------------------------ left page

    private void drawList(GuiGraphics graphics, List<JournalEntry> entries, int selectedIndex, int mouseX, int mouseY) {
        int x = leftPos + LIST_X;
        int y = topPos + 31;
        graphics.drawString(font, "§lЗаписи", x, y, JournalMarkdown.HEADING_1, false);
        graphics.fill(x, y + 11, x + LIST_W, y + 12, 0x668A6A45);

        int maxRow = Math.max(0, entries.size() - MAX_ROWS);
        listScrollRow = Mth.clamp(listScrollRow, 0, maxRow);

        if (entries.isEmpty()) {
            graphics.drawString(font, "Журнал пуст", x, topPos + LIST_Y + 4, JournalMarkdown.QUOTE, false);
            graphics.drawString(font, "Новые записи", x, topPos + LIST_Y + 16, JournalMarkdown.QUOTE, false);
            graphics.drawString(font, "появятся по мере", x, topPos + LIST_Y + 26, JournalMarkdown.QUOTE, false);
            graphics.drawString(font, "исследований.", x, topPos + LIST_Y + 36, JournalMarkdown.QUOTE, false);
            return;
        }

        int baseY = topPos + LIST_Y;
        for (int row = 0; row < MAX_ROWS; row++) {
            int idx = listScrollRow + row;
            if (idx >= entries.size()) {
                break;
            }
            JournalEntry entry = entries.get(idx);
            int rowY = baseY + row * ROW_H;
            boolean hovered = mouseX >= x - 4 && mouseX <= x + LIST_W + 4
                    && mouseY >= rowY - 2 && mouseY <= rowY + font.lineHeight + 2;
            boolean isSelected = idx == selectedIndex;
            if (isSelected) {
                graphics.fill(x - 4, rowY - 2, x + LIST_W + 4, rowY + font.lineHeight + 2, 0x447A2E1D);
            } else if (hovered) {
                graphics.fill(x - 4, rowY - 2, x + LIST_W + 4, rowY + font.lineHeight + 2, 0x227A2E1D);
            }
            String title = font.plainSubstrByWidth(entry.title(), LIST_W - 8);
            int color = isSelected ? JournalMarkdown.HEADING_1 : (hovered ? 0x3A1208 : textColor());
            graphics.drawString(font, title, x + 2, rowY, color, false);
        }

        if (maxRow > 0) {
            int trackX = x + LIST_W + 4;
            int trackTop = baseY;
            int trackH = MAX_ROWS * ROW_H;
            graphics.fill(trackX, trackTop, trackX + 2, trackTop + trackH, 0x338A6A45);
            int thumbH = Math.max(10, trackH * MAX_ROWS / entries.size());
            int thumbY = trackTop + (trackH - thumbH) * listScrollRow / maxRow;
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, 0xAA6B2C12);
        }
    }

    // ------------------------------------------------------------------ right page

    private void drawEntry(GuiGraphics graphics, JournalEntry entry, int mouseX, int mouseY) {
        int contentX = leftPos + CONTENT_X;
        int contentTop = topPos + CONTENT_Y;

        if (entry == null) {
            String line1 = "Выберите запись слева";
            int w1 = font.width(line1);
            graphics.drawString(font, line1, leftPos + 188 + (144 - w1) / 2, topPos + 96, JournalMarkdown.QUOTE, false);
            String line2 = "чтобы прочитать её";
            int w2 = font.width(line2);
            graphics.drawString(font, line2, leftPos + 188 + (144 - w2) / 2, topPos + 108, JournalMarkdown.QUOTE, false);
            return;
        }

        // Entry title
        String title = font.plainSubstrByWidth(entry.title(), CONTENT_W);
        graphics.drawString(font, title, contentX, topPos + 32, JournalMarkdown.HEADING_1, false);
        graphics.fill(contentX, topPos + 43, contentX + CONTENT_W, topPos + 44, 0x668A6A45);

        if (layout == null || layoutEntry != entry) {
            layout = JournalMarkdown.layout(font, entry.body(), CONTENT_W);
            layoutEntry = entry;
            contentScroll = 0;
        }
        int maxScroll = Math.max(0, layout.height - CONTENT_H);
        boolean overPage = mouseX >= contentX && mouseX <= contentX + CONTENT_W
                && mouseY >= contentTop && mouseY <= contentTop + CONTENT_H;
        contentScroll = Mth.clamp(contentScroll, 0, maxScroll);

        graphics.enableScissor(contentX, contentTop, contentX + CONTENT_W, contentTop + CONTENT_H);
        JournalMarkdown.render(graphics, font, layout, contentX, contentTop, CONTENT_W, contentScroll);
        graphics.disableScissor();

        if (maxScroll > 0) {
            int trackX = contentX + CONTENT_W + 3;
            graphics.fill(trackX, contentTop, trackX + 2, contentTop + CONTENT_H, 0x338A6A45);
            int thumbH = Math.max(12, CONTENT_H * CONTENT_H / layout.height);
            int thumbY = contentTop + (CONTENT_H - thumbH) * contentScroll / maxScroll;
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, 0xAA6B2C12);
        }
    }

    private void drawCloseButton(GuiGraphics graphics, int mouseX, int mouseY) {
        int bx = leftPos + 336;
        int by = topPos + 16;
        boolean hovered = mouseX >= bx - 4 && mouseX <= bx + 14 && mouseY >= by - 2 && mouseY <= by + 14;
        int color = hovered ? 0x9B1A10 : 0x5A1A0E;
        graphics.drawString(font, "§lX", bx, by, color, false);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int bx = leftPos + 336;
            int by = topPos + 16;
            if (mouseX >= bx - 4 && mouseX <= bx + 14 && mouseY >= by - 2 && mouseY <= by + 14) {
                onClose();
                return true;
            }
            if (mouseX >= leftPos + LIST_X - 4 && mouseX <= leftPos + LIST_X + LIST_W + 4
                    && mouseY >= topPos + LIST_Y && mouseY <= topPos + LIST_Y + MAX_ROWS * ROW_H) {
                int row = (int) ((mouseY - (topPos + LIST_Y)) / ROW_H);
                int idx = listScrollRow + row;
                List<JournalEntry> entries = ClientJournalData.getEntries();
                if (idx >= 0 && idx < entries.size()) {
                    JournalEntry entry = entries.get(idx);
                    if (selectedId == null || !selectedId.equals(entry.id())) {
                        selectedId = entry.id();
                        contentScroll = 0;
                        layout = null;
                        layoutEntry = null;
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0) {
            List<JournalEntry> entries = ClientJournalData.getEntries();
            if (mouseX >= leftPos + LIST_X && mouseX <= leftPos + LIST_X + LIST_W
                    && mouseY >= topPos + LIST_Y && mouseY <= topPos + LIST_Y + MAX_ROWS * ROW_H) {
                int maxRow = Math.max(0, entries.size() - MAX_ROWS);
                listScrollRow = Mth.clamp(listScrollRow - (int) Math.signum(scrollY), 0, maxRow);
                return true;
            }
            if (mouseX >= leftPos + CONTENT_X && mouseX <= leftPos + CONTENT_X + CONTENT_W
                    && mouseY >= topPos + CONTENT_Y && mouseY <= topPos + CONTENT_Y + CONTENT_H) {
                if (layout != null) {
                    int maxScroll = Math.max(0, layout.height - CONTENT_H);
                    contentScroll = Mth.clamp(contentScroll - (int) Math.round(scrollY * 16), 0, maxScroll);
                }
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
