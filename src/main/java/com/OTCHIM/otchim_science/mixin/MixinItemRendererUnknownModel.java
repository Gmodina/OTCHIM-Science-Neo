package com.OTCHIM.otchim_science.mixin;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.items.ItemUnknown;
import com.OTCHIM.otchim_science.util.ItemIdentityManager;
import net.minecraft.client.renderer.ItemModelShaper;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.21.1 replacement for 1.12.2 {@code UnknownModelHandler} +
 * {@code UnknownItemModelWrapper}: every item of a hidden ("unknown") type is
 * rendered with the {@code unknown_item} model in GUIs, dropped items and in
 * hand, instead of wrapping every baked item model.
 */
@Mixin(ItemRenderer.class)
public abstract class MixinItemRendererUnknownModel {
    @Unique
    private static final ModelResourceLocation OTCHIM$UNKNOWN_MODEL = ModelResourceLocation.inventory(
            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "unknown_item"));

    @Shadow
    public abstract ItemModelShaper getItemModelShaper();

    @Inject(method = "getModel", at = @At("HEAD"), cancellable = true)
    private void otchim$unknownModel(ItemStack stack, @Nullable Level level, @Nullable LivingEntity entity, int seed,
                                     CallbackInfoReturnable<BakedModel> cir) {
        Item item = stack.getItem();
        if (item instanceof ItemUnknown || !ItemIdentityManager.isUnknownType(item)) {
            return;
        }
        cir.setReturnValue(this.getItemModelShaper().getModelManager().getModel(OTCHIM$UNKNOWN_MODEL));
    }
}
