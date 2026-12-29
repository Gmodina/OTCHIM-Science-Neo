package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.ModMobEffects;
import com.OTCHIM.otchim_science.OtchimScience;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.Locale;

/**
 * New mechanic (2.2.0, see plan §2.1.5): client-side Time Freeze handling.
 * <ul>
 *   <li>Blocks movement input, mouse buttons, scrolling and interaction keys;</li>
 *   <li>Prevents opening any screen (inventory, chat, pause, etc.);</li>
 *   <li>Captures the last rendered frame when the effect starts, shows it as a
 *       frozen fullscreen picture while the effect is active, and releases the
 *       texture when the effect ends;</li>
 *   <li>Draws an animated indicator (title, countdown, scanline, pulsing border)
 *       so the player does not think the game has hung.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OtchimScience.MODID, value = Dist.CLIENT)
public final class TimeFreezeClientHandler {
    private static final ResourceLocation FRAME_TEXTURE_ID =
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "time_freeze_frame");

    private static boolean frozen = false;
    private static boolean capturePending = false;
    private static boolean frameCaptured = false;
    private static int frameWidth = 0;
    private static int frameHeight = 0;

    private TimeFreezeClientHandler() {
    }

    /** Live check used by mixins (keyboard / mouse). */
    public static boolean isFrozen() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.hasEffect(ModMobEffects.TIME_FREEZE);
    }

    // ------------------------------------------------------------------ tick

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        boolean frozenNow = mc.player != null && mc.player.hasEffect(ModMobEffects.TIME_FREEZE);

        if (frozenNow) {
            if (!frozen) {
                frozen = true;
                capturePending = true;
                frameCaptured = false;
                if (mc.screen != null) {
                    mc.setScreen(null);
                }
                KeyMapping.releaseAll();
                // Mute everything: stop currently playing sounds; new ones are blocked by MixinSoundEngineFreeze
                mc.getSoundManager().stop();
            }
        } else {
            if (frozen) {
                frozen = false;
                capturePending = false;
                releaseFrame(mc);
            }
            if (mc.player == null || mc.level == null) {
                releaseFrame(mc);
            }
        }
    }

    // ------------------------------------------------------------------ input blocking

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!isFrozen()) {
            return;
        }
        Input input = event.getInput();
        input.forwardImpulse = 0.0F;
        input.leftImpulse = 0.0F;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
    }

    @SubscribeEvent
    public static void onMouseButtonPre(InputEvent.MouseButton.Pre event) {
        if (isFrozen() && event.getAction() != 0) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMouseScrolling(InputEvent.MouseScrollingEvent event) {
        if (isFrozen()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onInteractionKeyMapping(InputEvent.InteractionKeyMappingTriggered event) {
        if (isFrozen()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (isFrozen() && event.getNewScreen() != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onScreenKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (isFrozen()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onScreenMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (isFrozen()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onScreenMouseScrolled(ScreenEvent.MouseScrolled.Pre event) {
        if (isFrozen()) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ frame capture / render

    @SubscribeEvent
    public static void onRenderGuiPre(RenderGuiEvent.Pre event) {
        if (!frozen || !capturePending) {
            return;
        }
        capturePending = false;
        Minecraft mc = Minecraft.getInstance();
        try {
            NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());
            if (image != null) {
                releaseFrame(mc);
                frameWidth = image.getWidth();
                frameHeight = image.getHeight();
                DynamicTexture texture = new DynamicTexture(image);
                mc.getTextureManager().register(FRAME_TEXTURE_ID, texture);
                frameCaptured = true;
            }
        } catch (Exception e) {
            OtchimScience.LOGGER.warn("Failed to capture time-freeze frame", e);
            frameCaptured = false;
        }
    }

    @SubscribeEvent
    public static void onRenderGuiPost(RenderGuiEvent.Post event) {
        if (!frozen) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        if (frameCaptured && frameWidth > 0 && frameHeight > 0) {
            graphics.blit(FRAME_TEXTURE_ID, 0, 0, width, height, 0.0F, 0.0F,
                    frameWidth, frameHeight, frameWidth, frameHeight);
        }

        drawIndicator(graphics, width, height);
    }

    private static void drawIndicator(GuiGraphics graphics, int width, int height) {
        long now = System.currentTimeMillis();
        Minecraft mc = Minecraft.getInstance();

        // Subtle cold tint over the frozen picture
        graphics.fill(0, 0, width, height, 0x2A0A2244);

        // Moving scanline so the player sees the game is still alive
        int scanY = (int) ((now / 5L) % (height + 60)) - 30;
        int bandTop = Math.max(0, scanY - 14);
        int bandBottom = Math.min(height, scanY);
        if (bandBottom > bandTop) {
            graphics.fillGradient(0, bandTop, width, bandBottom, 0x0000E5FF, 0x4400E5FF);
        }
        if (scanY >= 0 && scanY < height) {
            graphics.fill(0, scanY, width, Math.min(height, scanY + 2), 0xAA66F0FF);
        }

        // Pulsing cyan border
        int alpha = (int) (130 + 90 * Math.sin(now / 180.0));
        if (alpha < 0) {
            alpha = 0;
        } else if (alpha > 255) {
            alpha = 255;
        }
        int borderColor = (alpha << 24) | 0x66E0FF;
        int border = Math.max(3, width / 320);
        graphics.fill(0, 0, width, border, borderColor);
        graphics.fill(0, height - border, width, height, borderColor);
        graphics.fill(0, 0, border, height, borderColor);
        graphics.fill(width - border, 0, width, height, borderColor);

        // Pause icon (two pulsing bars)
        int barWidth = Math.max(8, width / 120);
        int barHeight = Math.max(28, height / 10);
        int gap = Math.max(6, width / 160);
        int iconCenterX = width / 2;
        int iconCenterY = height / 2 - Math.max(34, height / 9);
        int iconAlpha = (int) (180 + 60 * Math.sin(now / 140.0));
        int iconColor = (Math.min(255, iconAlpha) << 24) | 0xB3F5FF;
        graphics.fill(iconCenterX - gap - barWidth, iconCenterY - barHeight / 2,
                iconCenterX - gap, iconCenterY + barHeight / 2, iconColor);
        graphics.fill(iconCenterX + gap, iconCenterY - barHeight / 2,
                iconCenterX + gap + barWidth, iconCenterY + barHeight / 2, iconColor);

        // Title
        int titleY = height / 2 + 4;
        graphics.drawCenteredString(mc.font, "§bВРЕМЯ ОСТАНОВЛЕНО", width / 2, titleY, 0xFFB3F5FF);

        // Animated dots + remaining duration
        int dotsCount = (int) ((now / 300L) % 4L);
        String dots = ".".repeat(dotsCount);
        MobEffectInstance effect = mc.player != null ? mc.player.getEffect(ModMobEffects.TIME_FREEZE) : null;
        float seconds = effect != null ? Math.max(0, effect.getDuration()) / 20.0F : 0.0F;
        String remaining = String.format(Locale.ROOT, "§7Осталось: §f%.1f с%s", seconds, dots);
        graphics.drawCenteredString(mc.font, remaining, width / 2, titleY + 14, 0xFFCCE8FF);
    }

    private static void releaseFrame(Minecraft mc) {
        if (frameCaptured) {
            mc.getTextureManager().release(FRAME_TEXTURE_ID);
        }
        frameCaptured = false;
        frameWidth = 0;
        frameHeight = 0;
    }
}
