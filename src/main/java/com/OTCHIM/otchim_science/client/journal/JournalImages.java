package com.OTCHIM.otchim_science.client.journal;

import com.OTCHIM.otchim_science.OtchimScience;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Client helper for journal images: resolves markdown image paths to texture ids
 * and caches the native image size (needed to preserve aspect ratio).
 */
public final class JournalImages {
    private static final Map<ResourceLocation, int[]> SIZE_CACHE = new HashMap<>();

    private JournalImages() {
    }

    /**
     * Parses a markdown image target into a texture {@link ResourceLocation}:
     * {@code otchim_science:gui/journal/pic.png}, {@code textures/gui/...},
     * {@code gui/journal/pic} and {@code pic.png} (defaults to the mod namespace) are accepted.
     */
    @Nullable
    public static ResourceLocation parseTextureId(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim();
        if (s.isEmpty()) {
            return null;
        }
        if (s.endsWith(".png")) {
            s = s.substring(0, s.length() - 4);
        }
        if (s.startsWith("textures/")) {
            s = s.substring("textures/".length());
        }
        try {
            return s.contains(":") ? ResourceLocation.parse(s)
                    : ResourceLocation.fromNamespaceAndPath(OtchimScience.MODID, s);
        } catch (Exception e) {
            return null;
        }
    }

    /** Returns {width, height} of the image or null if the resource does not exist. */
    @Nullable
    public static int[] getSize(ResourceLocation textureId) {
        if (SIZE_CACHE.containsKey(textureId)) {
            return SIZE_CACHE.get(textureId);
        }
        int[] dims = null;
        try {
            ResourceLocation file = ResourceLocation.fromNamespaceAndPath(textureId.getNamespace(),
                    "textures/" + textureId.getPath() + ".png");
            var resource = Minecraft.getInstance().getResourceManager().getResource(file);
            if (resource.isPresent()) {
                try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
                    dims = new int[]{image.getWidth(), image.getHeight()};
                }
            }
        } catch (Exception e) {
            OtchimScience.LOGGER.warn("Cannot read journal image {}", textureId, e);
        }
        SIZE_CACHE.put(textureId, dims);
        return dims;
    }

    /** Ensures the texture is registered/loaded in the texture manager. */
    public static void ensureLoaded(ResourceLocation textureId) {
        try {
            Minecraft.getInstance().getTextureManager().getTexture(textureId);
        } catch (Exception e) {
            OtchimScience.LOGGER.warn("Cannot load journal texture {}", textureId, e);
        }
    }
}
