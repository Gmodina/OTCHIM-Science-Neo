package com.OTCHIM.otchim_science;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;

/**
 * Armor materials (1.21.1 replacement for 1.12.2 {@code EnumHelper.addArmorMaterial}).
 */
public final class ModMaterials {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, OtchimScience.MODID);

    /**
     * Gravitonium boots material: diamond-like base (3 defense for boots, 2.0 toughness,
     * enchantment value 10) plus 100% knockback resistance (1.0), mirroring 1.12.2
     * {@code ItemGravitoniumBoots} (diamond material + KNOCKBACK_RESISTANCE +1.0).
     * The armor layer texture is {@code textures/models/armor/gravitonium_layer_1.png}.
     */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> GRAVITONIUM =
            ARMOR_MATERIALS.register("gravitonium", () -> new ArmorMaterial(
                    Map.of(ArmorItem.Type.BOOTS, 3),
                    10,
                    SoundEvents.ARMOR_EQUIP_DIAMOND,
                    () -> Ingredient.of(ModItems.GRAVITONIUM_INGOT.get()),
                    List.of(new ArmorMaterial.Layer(
                            ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, "gravitonium"))),
                    2.0F,
                    1.0F));

    private ModMaterials() {
    }
}
