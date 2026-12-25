package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.items.ItemBeamGun;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Port of 1.12.2 {@code client/event/PlayerArmEvents}: players holding the beam
 * gun in either hand get the "zombie" pose (both arms stretched forward) when
 * rendered in the world.
 *
 * <p>In 1.21.1 {@code RenderPlayerEvent.Pre} fires before the model is posed by
 * {@code setupAnim}, so the pose is applied right after the {@code setupAnim}
 * call by {@code MixinLivingEntityRendererBeamGunPose}.</p>
 */
public final class PlayerArmEvents {

    private PlayerArmEvents() {
    }

    /** Applies the zombie arm pose for a third-person player model holding the beam gun. */
    public static void applyBeamGunPose(LivingEntityRenderer<?, ?> renderer, LivingEntity entity) {
        if (!(entity instanceof Player player)) {
            return;
        }
        boolean hasGun = player.getMainHandItem().getItem() instanceof ItemBeamGun
                || player.getOffhandItem().getItem() instanceof ItemBeamGun;
        if (!hasGun) {
            return;
        }
        if (!(renderer.getModel() instanceof PlayerModel<?> model)) {
            return;
        }
        // In 1.21.1 the second skin layer (sleeves) are separate root parts of PlayerModel,
        // not children of the arms, so they have to be posed together with the arms.
        model.rightArm.xRot = -1.5F;
        model.rightArm.yRot = 0.0F;
        model.rightArm.zRot = 0.0F;
        model.leftArm.xRot = -1.5F;
        model.leftArm.yRot = 0.0F;
        model.leftArm.zRot = 0.0F;
        model.rightSleeve.xRot = -1.5F;
        model.rightSleeve.yRot = 0.0F;
        model.rightSleeve.zRot = 0.0F;
        model.leftSleeve.xRot = -1.5F;
        model.leftSleeve.yRot = 0.0F;
        model.leftSleeve.zRot = 0.0F;
    }
}
