package com.OTCHIM.otchim_science.mixin;

import com.OTCHIM.otchim_science.client.TimeFreezeClientHandler;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Time Freeze (2.2.0): blocks all key presses (including ESC/pause, inventory,
 * hotbar keys, etc.) while the player is frozen. Key releases are allowed so
 * held keys are properly cleared.
 */
@Mixin(KeyboardHandler.class)
public abstract class MixinKeyboardHandlerFreeze {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void otchim$blockKeysWhenFrozen(long window, int key, int scanCode, int action, int modifiers, CallbackInfo ci) {
        if (action != 0 && TimeFreezeClientHandler.isFrozen()) {
            ci.cancel();
        }
    }
}
