package com.OTCHIM.otchim_science.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.OTCHIM.otchim_science.client.PlayerArmEvents;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies the beam gun "zombie arm" pose right after {@code setupAnim} in
 * {@code LivingEntityRenderer.render} (1.21.1 replacement for the
 * {@code RenderPlayerEvent.Pre/Post} angle backup from 1.12.2
 * {@code PlayerArmEvents}; setupAnim overwrites angles set in Pre, and
 * injecting after the call avoids touching first-person arm rendering).
 */
@Mixin(LivingEntityRenderer.class)
public abstract class MixinLivingEntityRendererBeamGunPose {
    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V",
            shift = At.Shift.AFTER))
    private void otchim$beamGunArmPose(CallbackInfo ci, @Local(argsOnly = true) LivingEntity entity) {
        PlayerArmEvents.applyBeamGunPose((LivingEntityRenderer<?, ?>) (Object) this, entity);
    }
}
