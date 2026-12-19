package com.OTCHIM.otchim_science;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Main mod entry point for OTCHIM Science on NeoForge 1.21.1.
 * Ported from Cleanroom 1.12.2 (see old project D:\OTCHIM_SIENCE).
 */
@Mod(OtchimScience.MODID)
public class OtchimScience {
    public static final String MODID = "otchim_science";
    public static final Logger LOGGER = LogUtils.getLogger();

    public OtchimScience(IEventBus modEventBus, ModContainer modContainer) {
        // Registry scaffolding (DeferredRegister instances) is wired up in Stage 1.
        LOGGER.info("OTCHIM Science initializing on NeoForge 1.21.1");
    }
}
