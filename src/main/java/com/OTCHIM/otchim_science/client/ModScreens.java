package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.ModMenuTypes;
import com.OTCHIM.otchim_science.client.screen.ExtractorScreen;
import com.OTCHIM.otchim_science.client.screen.LeadCaseScreen;
import com.OTCHIM.otchim_science.client.screen.ManaInfuserScreen;
import com.OTCHIM.otchim_science.client.screen.ManaTempererScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * Client-side screen registration (1.21.1 replacement for the GUI part of the
 * 1.12.2 {@code ModGuiHandler}). {@code PotentiometerScreen} has no menu and
 * is opened directly from the client.
 */
@EventBusSubscriber(modid = OtchimScience.MODID, value = Dist.CLIENT)
public final class ModScreens {

    private ModScreens() {
    }

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.MANA_INFUSER.get(), ManaInfuserScreen::new);
        event.register(ModMenuTypes.MANA_TEMPERER.get(), ManaTempererScreen::new);
        event.register(ModMenuTypes.EXTRACTOR.get(), ExtractorScreen::new);
        event.register(ModMenuTypes.LEAD_CASE.get(), LeadCaseScreen::new);
    }
}
