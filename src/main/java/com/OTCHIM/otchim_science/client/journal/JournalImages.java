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
 * Client helper for journal images: resolves markdown image paths to full texture
 * resource ids ({@code namespace:textures/...png}) and caches the native image size.
 */
public final class JournalImages {
    private static final Map<ResourceLocation, int[]> SIZE_CACHE = new HashMap<>();

    private JournalImages() {
    }

    /**
     * Parses a markdown image target into a full texture resource location that the
     * TextureManager can load (e.g. {@code otchim_science:textures/gui/journal/pic.png}).
     * Accepted forms: {@code otchim_science:gui/journal/pic.png},
     * {@code textures/gui/journal/pic.png}, {@code gui/journal/pic}, {@code pic.png}
     * (defaults to the mod namespace).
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
        String namespace = OtchimScience.MODID;
        int colon = s.indexOf(':');
        if (colon >= 0) {
            namespace = s.substring(0, colon);
            s = s.substring(colon + 1);
        }
        if (s.startsWith("textures/")) {
            s = s.substring("textures/".length());
        }
        if (s.endsWith(".png")) {
            s = s.substring(0, s.length() - 4);
        }
        if (s.isEmpty()) {
            return null;
        }
        try {
            return ResourceLocation.fromNamespaceAndPath(namespace, "textures/" + s + ".png");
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
            var resource = Minecraft.getInstance().getResourceManager().getResource(textureId);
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
