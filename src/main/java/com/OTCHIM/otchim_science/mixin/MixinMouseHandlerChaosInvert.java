package com.OTCHIM.otchim_science.mixin;

import com.OTCHIM.otchim_science.client.ChaosClientHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client-side mouse (camera) inversion near a Chaos Node (port of the
 * {@code MouseEvent} handler from 1.12.2 {@code ChaosClientHandler}).
 * 1.21.1 has no mouse-move event, so {@code MouseHandler.turnPlayer} is hooked:
 * inside the chaos radius the yaw is inverted (pitch keeps its normal sign,
 * as in 1.12.2), using the same sensitivity formula as vanilla.
 */
@Mixin(MouseHandler.class)
public abstract class MixinMouseHandlerChaosInvert {
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    private double accumulatedDX;
    @Shadow
    private double accumulatedDY;

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void otchim$invertMouseNearChaosNode(double movementTime, CallbackInfo ci) {
        // Time Freeze: block camera rotation completely
        if (com.OTCHIM.otchim_science.client.TimeFreezeClientHandler.isFrozen()) {
            this.accumulatedDX = 0.0;
            this.accumulatedDY = 0.0;
            ci.cancel();
            return;
        }
        if (this.minecraft.player == null || !ChaosClientHandler.isNearChaosNode(this.minecraft.player, 5.0)) {
            return;
        }

        double sensitivity = this.minecraft.options.sensitivity().get() * 0.6 + 0.2;
        double factor = sensitivity * sensitivity * sensitivity * 8.0;
        double dx = this.accumulatedDX * factor;
        double dy = this.accumulatedDY * factor;
        this.accumulatedDX = 0.0;
        this.accumulatedDY = 0.0;

        // Old 1.12.2: rotationYaw -= dx * 0.15, rotationPitch += dy * 0.15
        // (Entity.turn multiplies both arguments by 0.15)
        this.minecraft.player.turn(-dx, dy);
        float pitch = this.minecraft.player.getXRot();
        if (pitch > 90.0F) {
            pitch = 90.0F;
        }
        if (pitch < -90.0F) {
            pitch = -90.0F;
        }
        this.minecraft.player.setXRot(pitch);
        ci.cancel();
    }
}
