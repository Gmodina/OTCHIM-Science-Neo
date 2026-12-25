package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.network.PacketSwitchGameMode;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * Port of 1.12.2 {@code client/GameModeSwitcher}: hold F3 and press F4 to open
 * a horizontal game mode selector (icons + name); releasing F3 sends
 * {@code PacketSwitchGameMode} for the selected mode (the server checks op
 * permissions). When a previous game mode is known, it is pre-selected first.
 */
@EventBusSubscriber(modid = OtchimScience.MODID, value = Dist.CLIENT)
public final class GameModeSwitcher {

    private static boolean menuOpen = false;
    private static int selectedMode = 0;
    private static boolean wasF4Down = false;

    // lastKnownMode - current game mode in the previous tick
    // previousMode  - game mode before the last switch (pre-selected in the menu)
    private static GameType lastKnownMode = null;
    private static GameType previousMode = null;

    // Order: Adventure, Creative, Survival, Spectator (must match PacketSwitchGameMode.MODES)
    public static final GameType[] MODES = {
            GameType.ADVENTURE, GameType.CREATIVE, GameType.SURVIVAL, GameType.SPECTATOR
    };

    private static ItemStack[] iconStacks = null;

    private static final int SLOT_SIZE = 24;
    private static final int SLOT_GAP = 6;

    private GameModeSwitcher() {
    }

    // ==========================================
    // KEY HANDLING + MODE TRACKING
    // ==========================================

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gameMode == null) {
            return;
        }

        // Detect game mode changes and remember the previous mode
        GameType current = mc.gameMode.getPlayerMode();
        if (current != null) {
            if (lastKnownMode == null) {
                lastKnownMode = current;
            } else if (current != lastKnownMode) {
                previousMode = lastKnownMode;
                lastKnownMode = current;
            }
        }

        // Any opened screen closes the selector
        if (mc.screen != null && menuOpen) {
            menuOpen = false;
            return;
        }

        long window = mc.getWindow().getWindow();
        boolean f3Down = InputConstants.isKeyDown(window, InputConstants.KEY_F3);
        boolean f4Down = InputConstants.isKeyDown(window, InputConstants.KEY_F4);

        if (f3Down) {
            // F3 is held
            if (f4Down && !wasF4Down) {
                // F4 pressed (with F3 held)
                if (!menuOpen) {
                    menuOpen = true;
                    hideDebugOverlay(mc);

                    // Pre-select the PREVIOUS mode; on first open - next after the current one
                    if (previousMode != null) {
                        selectedMode = getIndex(previousMode);
                    } else {
                        selectedMode = (getIndex(current) + 1) % MODES.length;
                    }
                } else {
                    selectedMode = (selectedMode + 1) % MODES.length;
                }
            }
        } else if (menuOpen) {
            // F3 released -> close the menu and apply the selected mode
            menuOpen = false;
            hideDebugOverlay(mc);

            GameType selected = MODES[selectedMode];
            if (selected != mc.gameMode.getPlayerMode()) {
                PacketSwitchGameMode.sendToServer(selectedMode);
            }
        }

        wasF4Down = f4Down;
    }

    private static void hideDebugOverlay(Minecraft mc) {
        // Old: mc.gameSettings.showDebugInfo = false
        if (mc.getDebugOverlay().showDebugScreen()) {
            mc.getDebugOverlay().toggleOverlay();
        }
    }

    private static int getIndex(GameType type) {
        for (int i = 0; i < MODES.length; i++) {
            if (MODES[i] == type) {
                return i;
            }
        }
        return 0;
    }

    private static String getModeName(GameType type) {
        return switch (type) {
            case ADVENTURE -> "Приключение";
            case CREATIVE -> "Творческий";
            case SURVIVAL -> "Выживание";
            case SPECTATOR -> "Наблюдатель";
        };
    }

    private static ItemStack getIcon(int index) {
        if (iconStacks == null) {
            iconStacks = new ItemStack[]{
                    new ItemStack(Items.MAP),              // Adventure - empty map
                    new ItemStack(Blocks.GRASS_BLOCK),     // Creative - grass block
                    new ItemStack(Items.IRON_SWORD),       // Survival - iron sword
                    new ItemStack(Items.ENDER_EYE)         // Spectator - eye of ender
            };
        }
        return iconStacks[index];
    }

    // ==========================================
    // RENDERING (horizontal bar with icons)
    // ==========================================

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !menuOpen) {
            return;
        }

        GuiGraphics guiGraphics = event.getGuiGraphics();
        int centerX = guiGraphics.guiWidth() / 2;
        int menuY = guiGraphics.guiHeight() / 8;

        int totalWidth = MODES.length * SLOT_SIZE + (MODES.length - 1) * SLOT_GAP;
        int startX = centerX - totalWidth / 2;

        // Background panel
        guiGraphics.fill(startX - 8, menuY - 8, startX + totalWidth + 8, menuY + SLOT_SIZE + 8, 0xAA000000);

        for (int i = 0; i < MODES.length; i++) {
            int x = startX + i * (SLOT_SIZE + SLOT_GAP);
            if (i == selectedMode) {
                guiGraphics.fill(x - 2, menuY - 2, x + SLOT_SIZE + 2, menuY + SLOT_SIZE + 2, 0xFFFFFFFF);
                guiGraphics.fill(x - 1, menuY - 1, x + SLOT_SIZE + 1, menuY + SLOT_SIZE + 1, 0xFF3C3C3C);
            } else {
                guiGraphics.fill(x, menuY, x + SLOT_SIZE, menuY + SLOT_SIZE, 0x80000000);
            }
        }

        // Mode icons
        for (int i = 0; i < MODES.length; i++) {
            int x = startX + i * (SLOT_SIZE + SLOT_GAP);
            int iconX = x + (SLOT_SIZE - 16) / 2;
            int iconY = menuY + (SLOT_SIZE - 16) / 2;
            guiGraphics.renderItem(getIcon(i), iconX, iconY);
        }

        // Selected mode name
        String name = getModeName(MODES[selectedMode]);
        guiGraphics.drawCenteredString(mc.font, name, centerX, menuY + SLOT_SIZE + 12, 0xFFFFFF);
    }
}
