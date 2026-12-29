package com.OTCHIM.otchim_science.mixin;

import com.OTCHIM.otchim_science.client.TimeFreezeClientHandler;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Time Freeze (2.4.0): completely mutes all sounds while the player is frozen —
 * new sounds, delayed sounds and ticking sounds are blocked; already playing
 * sounds are stopped via {@code SoundManager.stop()} in the client handler.
 */
@Mixin(SoundEngine.class)
public abstract class MixinSoundEngineFreeze {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void otchim$blockPlayWhenFrozen(SoundInstance sound, CallbackInfo ci) {
        if (TimeFreezeClientHandler.isFrozen()) {
            ci.cancel();
        }
    }

    @Inject(method = "playDelayed", at = @At("HEAD"), cancellable = true)
    private void otchim$blockPlayDelayedWhenFrozen(SoundInstance sound, int delay, CallbackInfo ci) {
        if (TimeFreezeClientHandler.isFrozen()) {
            ci.cancel();
        }
    }

    @Inject(method = "queueTickingSound", at = @At("HEAD"), cancellable = true)
    private void otchim$blockQueueTickingWhenFrozen(TickableSoundInstance sound, CallbackInfo ci) {
        if (TimeFreezeClientHandler.isFrozen()) {
            ci.cancel();
        }
    }
}
