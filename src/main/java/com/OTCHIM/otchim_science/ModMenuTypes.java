package com.OTCHIM.otchim_science;

import com.OTCHIM.otchim_science.gui.ExtractorMenu;
import com.OTCHIM.otchim_science.gui.LeadCaseMenu;
import com.OTCHIM.otchim_science.gui.ManaInfuserMenu;
import com.OTCHIM.otchim_science.gui.ManaTempererMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Menu types (1.21.1 replacement for the 1.12.2 {@code ModGuiHandler} ids).
 * All menus carry extra data (block pos / hand), so they are created through
 * {@link IMenuTypeExtension#create}.
 */
public final class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, OtchimScience.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<ManaInfuserMenu>> MANA_INFUSER =
            MENU_TYPES.register("mana_infuser", () -> IMenuTypeExtension.create(
                    (id, inv, buf) -> new ManaInfuserMenu(id, inv, buf.readBlockPos())));

    public static final DeferredHolder<MenuType<?>, MenuType<ManaTempererMenu>> MANA_TEMPERER =
            MENU_TYPES.register("mana_temperer", () -> IMenuTypeExtension.create(
                    (id, inv, buf) -> new ManaTempererMenu(id, inv, buf.readBlockPos())));

    public static final DeferredHolder<MenuType<?>, MenuType<ExtractorMenu>> EXTRACTOR =
            MENU_TYPES.register("extractor", () -> IMenuTypeExtension.create(
                    (id, inv, buf) -> new ExtractorMenu(id, inv, buf.readBlockPos())));

    public static final DeferredHolder<MenuType<?>, MenuType<LeadCaseMenu>> LEAD_CASE =
            MENU_TYPES.register("lead_case", () -> IMenuTypeExtension.create(
                    (id, inv, buf) -> new LeadCaseMenu(id, inv, buf.readEnum(net.minecraft.world.InteractionHand.class))));

    private ModMenuTypes() {
    }
}
