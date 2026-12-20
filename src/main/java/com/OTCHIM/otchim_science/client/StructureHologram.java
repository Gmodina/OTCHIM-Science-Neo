package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.multiblock.MultiblockPattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of 1.12.2 {@code client/StructureHologram}: client-side "hologram" of
 * the multiblock structure. Highlights block positions with particles for 5
 * seconds:
 * <ul>
 *   <li>missing blocks (air) - ghost colour of the expected block</li>
 *   <li>wrong blocks - red</li>
 * </ul>
 */
@EventBusSubscriber(modid = OtchimScience.MODID, value = Dist.CLIENT)
public final class StructureHologram {

    private static final List<HologramInstance> activeHolograms = new ArrayList<>();
    private static final int DURATION_TICKS = 100; // 5 seconds
    private static final int COLOR_MISSING = 0xFF2222;
    private static final int COLOR_CORE = 0xF5A623; // gold for the core

    /** Starts showing the hologram for the structure. */
    public static void show(BlockPos corePos, MultiblockPattern pattern) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        // Replace an already active hologram for the same core
        activeHolograms.removeIf(h -> h.corePos.equals(corePos));
        long expire = mc.level.getGameTime() + DURATION_TICKS;
        activeHolograms.add(new HologramInstance(corePos, pattern, expire));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;

        long now = mc.level.getGameTime();
        activeHolograms.removeIf(h -> now >= h.expireTick);
        if (activeHolograms.isEmpty()) return;

        // Spawn every 4 ticks to avoid overloading rendering
        if (now % 4 != 0) return;

        for (HologramInstance h : activeHolograms) {
            long remaining = h.expireTick - now;
            // Smooth fade-out during the last second
            float spawnChance = remaining < 20 ? (remaining / 20f) : 1.0f;

            // === STRUCTURE BLOCK POSITIONS ===
            for (MultiblockPattern.PatternEntry entry : h.pattern.getEntries()) {
                BlockPos target = h.corePos.offset(entry.offset);
                BlockState state = mc.level.getBlockState(target);

                // 1. Correct block - show nothing
                if (state.getBlock() == entry.requiredBlock) {
                    continue;
                }

                // 2. Colour: air -> expected block colour ("ghost"), other block -> red
                boolean isAir = state.isAir();
                int color = isAir ? entry.displayColor : COLOR_MISSING;
                int count = isAir ? 1 : 3;

                DustParticleOptions particle = dust(color);
                for (int i = 0; i < count; i++) {
                    if (mc.level.random.nextFloat() > spawnChance) continue;
                    mc.level.addParticle(particle,
                            target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5,
                            0.0, 0.0, 0.0);
                }
            }

            // === THE CORE ITSELF (golden glow) ===
            DustParticleOptions coreParticle = dust(COLOR_CORE);
            for (int i = 0; i < 2; i++) {
                double px = h.corePos.getX() + 0.2 + mc.level.random.nextDouble() * 0.6;
                double py = h.corePos.getY() + 0.2 + mc.level.random.nextDouble() * 0.6;
                double pz = h.corePos.getZ() + 0.2 + mc.level.random.nextDouble() * 0.6;
                mc.level.addParticle(coreParticle, px, py, pz, 0.0, 0.0, 0.0);
            }
        }
    }

    private static DustParticleOptions dust(int color) {
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        return new DustParticleOptions(new Vector3f(r, g, b), 1.0f);
    }

    private static class HologramInstance {
        final BlockPos corePos;
        final MultiblockPattern pattern;
        final long expireTick;

        HologramInstance(BlockPos corePos, MultiblockPattern pattern, long expireTick) {
            this.corePos = corePos;
            this.pattern = pattern;
            this.expireTick = expireTick;
        }
    }

    private StructureHologram() {
    }
}
