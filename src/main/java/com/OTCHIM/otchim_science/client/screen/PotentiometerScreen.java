package com.OTCHIM.otchim_science.client.screen;

import com.OTCHIM.otchim_science.items.ItemBeamGun;
import com.OTCHIM.otchim_science.network.PacketSyncPower;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

/**
 * Port of 1.12.2 {@code gui/GuiPotentiometer}: a dial (menu-less screen) that
 * sets the beam gun power (0..100). Dragging rotates the knob; the value is
 * sent to the server with {@code PacketSyncPower} when the screen is closed.
 */
public class PotentiometerScreen extends Screen {
    private final Player player;
    private int power;
    private boolean dragging = false;
    private int centerX;
    private int centerY;

    private static final int DIAL_SIZE = 80;
    private static final int KNOB_HALFSIZE = 12;
    private static final int MARKER_LENGTH = 10;
    private static final int MARKER_WIDTH = 8;

    // === COLOR PALETTE ===
    private static final int COLOR_BG_SHADOW = 0xCC1A1A2E;
    private static final int COLOR_BG_TOP = 0xFF2D2D44;
    private static final int COLOR_BG_BOTTOM = 0xFF16213E;
    private static final int COLOR_RING = 0xFF4E4E6A;
    private static final int COLOR_TICK = 0xFF7B7B9A;
    private static final int COLOR_TEXT = 0xFFE0E0E0;
    private static final int COLOR_KNOB = 0xFFF0A500;
    private static final int COLOR_KNOB_DARK = 0xFFB07D00;
    private static final int COLOR_MARKER = 0xFFE63946;
    private static final int COLOR_MARKER_SHADOW = 0xAA000000;
    private static final int COLOR_POWER_LABEL = 0xFFFFFFFF;

    public PotentiometerScreen(Player player) {
        super(Component.translatable("gui.otchim_science.potentiometer"));
        this.player = player;
        ItemStack stack = player.getMainHandItem();
        this.power = stack.getItem() instanceof ItemBeamGun ? ItemBeamGun.getPower(stack) : 0;
    }

    @Override
    protected void init() {
        this.centerX = this.width / 2;
        this.centerY = this.height / 2;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Background (darkened world) + widgets
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        // === DIAL BACKGROUND WITH GRADIENT ===
        drawGradientCircle(guiGraphics, this.centerX, this.centerY, DIAL_SIZE, COLOR_BG_TOP, COLOR_BG_BOTTOM);

        // Ring shadow + ring
        drawCircleOutline(guiGraphics, this.centerX + 2, this.centerY + 2, DIAL_SIZE, COLOR_BG_SHADOW);
        drawCircleOutline(guiGraphics, this.centerX, this.centerY, DIAL_SIZE, COLOR_RING);

        // Scale ticks
        for (int i = 0; i <= 100; i += 10) {
            double angle = (i / 100.0) * Math.PI * 2 - Math.PI / 2;
            int x1 = this.centerX + (int) (Math.cos(angle) * (DIAL_SIZE - 10));
            int y1 = this.centerY + (int) (Math.sin(angle) * (DIAL_SIZE - 10));
            int x2 = this.centerX + (int) (Math.cos(angle) * DIAL_SIZE);
            int y2 = this.centerY + (int) (Math.sin(angle) * DIAL_SIZE);
            drawLine(guiGraphics, x1, y1, x2, y2, COLOR_TICK);
            guiGraphics.drawString(this.font, String.valueOf(i), x2 - 5, y2 - 8, COLOR_TEXT, true);
        }

        // === ROTATING KNOB ===
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate((float) this.centerX, (float) this.centerY, 0.0F);
        guiGraphics.pose().mulPose(new Quaternionf().rotateZ((float) Math.toRadians((this.power / 100.0f) * 360.0f)));

        // Knob shadow
        drawRect(guiGraphics, -KNOB_HALFSIZE + 2, -KNOB_HALFSIZE + 2, KNOB_HALFSIZE + 2, KNOB_HALFSIZE + 2, 0x55000000);
        // Knob body
        drawRect(guiGraphics, -KNOB_HALFSIZE, -KNOB_HALFSIZE, KNOB_HALFSIZE, KNOB_HALFSIZE, COLOR_KNOB);
        // Dark bottom stripe for volume
        drawRect(guiGraphics, -KNOB_HALFSIZE, KNOB_HALFSIZE - 3, KNOB_HALFSIZE, KNOB_HALFSIZE, COLOR_KNOB_DARK);

        // Triangular pointer
        int tipY = -KNOB_HALFSIZE - MARKER_LENGTH;
        int baseY = -KNOB_HALFSIZE;
        int baseLeftX = -MARKER_WIDTH / 2;
        int baseRightX = MARKER_WIDTH / 2;

        drawFilledTriangle(guiGraphics, 1, tipY + 1, baseLeftX + 1, baseY + 1, baseRightX + 1, baseY + 1, COLOR_MARKER_SHADOW);
        drawFilledTriangle(guiGraphics, 0, tipY, baseLeftX, baseY, baseRightX, baseY, COLOR_MARKER);

        guiGraphics.pose().popPose();

        // "Power" label
        guiGraphics.drawCenteredString(this.font, "Power: " + this.power,
                this.centerX, this.centerY + DIAL_SIZE + 10, COLOR_POWER_LABEL);
    }

    // ------------------------------------------------------------------ drawing helpers

    private static void drawRect(GuiGraphics guiGraphics, int x1, int y1, int x2, int y2, int color) {
        guiGraphics.fill(x1, y1, x2, y2, color);
    }

    /** Circle with vertical gradient (top color -> bottom color) built from 1px rows. */
    private static void drawGradientCircle(GuiGraphics guiGraphics, int cx, int cy, int r, int colorTop, int colorBottom) {
        float r1 = ((colorTop >> 16) & 0xFF) / 255f;
        float g1 = ((colorTop >> 8) & 0xFF) / 255f;
        float b1 = (colorTop & 0xFF) / 255f;
        float a1 = ((colorTop >> 24) & 0xFF) / 255f;
        float r2 = ((colorBottom >> 16) & 0xFF) / 255f;
        float g2 = ((colorBottom >> 8) & 0xFF) / 255f;
        float b2 = (colorBottom & 0xFF) / 255f;
        float a2 = ((colorBottom >> 24) & 0xFF) / 255f;

        for (int y = -r; y <= r; y++) {
            float t = (y + r) / (2.0f * r);
            float red = r1 + (r2 - r1) * t;
            float green = g1 + (g2 - g1) * t;
            float blue = b1 + (b2 - b1) * t;
            float alpha = a1 + (a2 - a1) * t;
            int color = ((int) (alpha * 255) << 24)
                    | ((int) (red * 255) << 16)
                    | ((int) (green * 255) << 8)
                    | (int) (blue * 255);

            double halfWidth = Math.sqrt(r * r - y * y);
            int left = (int) (cx - halfWidth);
            int right = (int) (cx + halfWidth);
            guiGraphics.fill(left, cy + y, right, cy + y + 1, color);
        }
    }

    /** Filled triangle built from horizontal 1px rows. */
    private static void drawFilledTriangle(GuiGraphics guiGraphics, int x1, int y1, int x2, int y2, int x3, int y3, int color) {
        if (y1 > y2 || y1 > y3) {
            return;
        }
        for (int y = y1; y <= y2; y++) {
            float t = (float) (y - y1) / (y2 - y1);
            int leftX = (int) (x1 + (x2 - x1) * t);
            int rightX = (int) (x1 + (x3 - x1) * t);
            guiGraphics.fill(leftX, y, rightX + 1, y + 1, color);
        }
    }

    private static void drawCircleOutline(GuiGraphics guiGraphics, int cx, int cy, int r, int color) {
        for (int i = 0; i < 360; i++) {
            double angle1 = Math.toRadians(i);
            double angle2 = Math.toRadians(i + 1);
            int x1 = cx + (int) (Math.cos(angle1) * r);
            int y1 = cy + (int) (Math.sin(angle1) * r);
            int x2 = cx + (int) (Math.cos(angle2) * r);
            int y2 = cy + (int) (Math.sin(angle2) * r);
            drawLine(guiGraphics, x1, y1, x2, y2, color);
        }
    }

    /** 1px line rasterized with {@link GuiGraphics#fill}. */
    private static void drawLine(GuiGraphics guiGraphics, int x1, int y1, int x2, int y2, int color) {
        int dx = x2 - x1;
        int dy = y2 - y1;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        if (steps == 0) {
            guiGraphics.fill(x1, y1, x1 + 1, y1 + 1, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int x = x1 + Math.round((float) dx * i / steps);
            int y = y1 + Math.round((float) dy * i / steps);
            guiGraphics.fill(x, y, x + 1, y + 1, color);
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isInsideDial(mouseX, mouseY)) {
            this.dragging = true;
            updatePower(mouseX, mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.dragging) {
            updatePower(mouseX, mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.dragging) {
            this.dragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void updatePower(double mouseX, double mouseY) {
        double dx = mouseX - this.centerX;
        double dy = mouseY - this.centerY;
        double angle = Math.atan2(dy, dx) + Math.PI / 2;
        if (angle < 0) {
            angle += Math.PI * 2;
        }
        this.power = (int) Math.round((angle / (Math.PI * 2)) * 100) % 101;
    }

    private boolean isInsideDial(double x, double y) {
        double dx = x - this.centerX;
        double dy = y - this.centerY;
        return dx * dx + dy * dy <= (double) DIAL_SIZE * DIAL_SIZE;
    }

    @Override
    public void removed() {
        // 1.12.2 sent the packet in onGuiClosed(), which was called on any close
        PacketSyncPower.sendToServer(this.power);
        super.removed();
    }
}
