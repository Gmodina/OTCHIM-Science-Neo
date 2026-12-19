package com.OTCHIM.otchim_science;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Menu type registry scaffold. Menus are ported in Stage 5.
 */
public final class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, OtchimScience.MODID);

    private ModMenuTypes() {
    }
}