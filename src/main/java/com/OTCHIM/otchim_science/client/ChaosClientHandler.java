package com.OTCHIM.otchim_science.client;

import com.OTCHIM.otchim_science.ModBlocks;
import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.tile.TileChaosNode;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Port of 1.12.2 {@code client/ChaosClientHandler}: client-side effects near a
 * Chaos Node (within 5 blocks):
 * <ul>
 *   <li>WASD inversion ({@link MovementInputUpdateEvent});</li>
 *   <li>mouse (camera) inversion - handled by {@code MixinMouseHandlerChaosInvert};</li>
 *   <li>blood vignette on the HUD ({@link RenderGuiEvent.Post});</li>
 *   <li>red billboard cubes spawned by the node ({@link RenderLevelStageEvent}).</li>
 * </ul>
 *
 * <p>Rewrite notes vs 1.12.2: the cube lifetime is decremented once per client
 * tick instead of once per rendered frame (the old code decremented inside the
 * render method, which made the animation frame-rate dependent). Nodes are
 * looked up through loaded client chunks instead of {@code loadedTileEntityList}.</p>
 */
@EventBusSubscriber(modid = OtchimScience.MODID, value = Dist.CLIENT)
public final class ChaosClientHandler {
    private static final double CHAOS_RADIUS = 5.0;
    private static final int NODE_SCAN_INTERVAL = 10;
    private static final int MAX_SCAN_CHUNKS = 12;

    // Light pillars (new mechanic, see plan §2.1.3)
    private static final int BEAM_PLANES = 4;
    /** Half-width of a light strip (blocks). */
    private static final float BEAM_STRIP_WIDTH = 0.22F;
    private static final float BEAM_BASE_HEIGHT = 2.5F;
    private static final float BEAM_HEIGHT_AMPLITUDE = 0.4F;
    private static final int BEAM_R = 200;
    private static final int BEAM_G = 120;
    private static final int BEAM_B = 255;
    private static final float BEAM_BASE_ALPHA = 220.0F;

    private static final Set<BlockPos> CHAOS_NODES = new HashSet<>();
    private static int scanTimer = 0;

    private ChaosClientHandler() {
    }

    // ==========================================
    // 1. WASD INVERSION
    // ==========================================

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        if (isNearChaosNode(player, CHAOS_RADIUS)) {
            Input input = event.getInput();
            input.forwardImpulse *= -1.0F;
            input.leftImpulse *= -1.0F;
        }
    }

    // ==========================================
    // 2. MOUSE INVERSION
    // (see mixin/MixinMouseHandlerChaosInvert, which calls isNearChaosNode)
    // ==========================================

    // ==========================================
    // 3. BLOOD VIGNETTE (4 SIDES)
    // ==========================================

    @SubscribeEvent
    public static void onRenderGuiPost(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && isNearChaosNode(mc.player, CHAOS_RADIUS)) {
            drawBloodVignette(event.getGuiGraphics());
        }
    }

    private static void drawBloodVignette(GuiGraphics guiGraphics) {
        int w = guiGraphics.guiWidth();
        int h = guiGraphics.guiHeight();
        int qw = w / 4;
        int qh = h / 4;

        // Top strip (vertical gradient: black -> transparent)
        guiGraphics.fillGradient(0, 0, w, qh, 0xAA000000, 0x00000000);
        // Bottom strip (vertical gradient: transparent -> black)
        guiGraphics.fillGradient(0, h - qh, w, h, 0x00000000, 0xAA000000);
        // Left strip (horizontal gradient: black -> transparent)
        drawHorizontalGradient(guiGraphics, 0, 0, qw, h, 0xAA000000, 0x00000000);
        // Right strip (horizontal gradient: transparent -> black)
        drawHorizontalGradient(guiGraphics, w - qw, 0, w, h, 0x00000000, 0xAA000000);
    }

    /** Horizontal ARGB gradient approximated with vertical strips (GuiGraphics has only vertical gradients). */
    private static void drawHorizontalGradient(GuiGraphics guiGraphics, int x1, int y1, int x2, int y2,
                                               int startColor, int endColor) {
        int width = x2 - x1;
        if (width <= 0 || y2 <= y1) {
            return;
        }
        int strips = Math.min(48, width);
        int a1 = (startColor >>> 24) & 0xFF;
        int r1 = (startColor >> 16) & 0xFF;
        int g1 = (startColor >> 8) & 0xFF;
        int b1 = startColor & 0xFF;
        int a2 = (endColor >>> 24) & 0xFF;
        int r2 = (endColor >> 16) & 0xFF;
        int g2 = (endColor >> 8) & 0xFF;
        int b2 = endColor & 0xFF;

        for (int i = 0; i < strips; i++) {
            float t = strips == 1 ? 1.0F : (float) i / (strips - 1);
            int a = (int) (a1 + (a2 - a1) * t);
            int r = (int) (r1 + (r2 - r1) * t);
            int g = (int) (g1 + (g2 - g1) * t);
            int b = (int) (b1 + (b2 - b1) * t);
            int color = (a << 24) | (r << 16) | (g << 8) | b;
            int sx = x1 + width * i / strips;
            int ex = x1 + width * (i + 1) / strips;
            guiGraphics.fill(sx, y1, ex, y2, color);
        }
    }

    // ==========================================
    // 4. RED CUBES: CLIENT TICK (lifetime) + WORLD RENDER (billboards)
    // ==========================================

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            CHAOS_NODES.clear();
            return;
        }

        if (scanTimer <= 0) {
            scanTimer = NODE_SCAN_INTERVAL;
            refreshChaosNodes(mc);
        }
        scanTimer--;

        // Decrement cube lifetime once per tick (client-side animation)
        for (BlockPos pos : new ArrayList<>(CHAOS_NODES)) {
            if (mc.level.getBlockEntity(pos) instanceof TileChaosNode node) {
                node.cubes.removeIf(cube -> {
                    cube.life--;
                    return cube.life <= 0;
                });
            } else {
                CHAOS_NODES.remove(pos);
            }
        }
    }

    private static void refreshChaosNodes(Minecraft mc) {
        CHAOS_NODES.clear();
        if (mc.level == null || mc.player == null) {
            return;
        }
        int viewDistance = Math.max(4, Math.min(MAX_SCAN_CHUNKS, mc.options.renderDistance().get()));
        int centerX = mc.player.chunkPosition().x;
        int centerZ = mc.player.chunkPosition().z;
        for (int dx = -viewDistance; dx <= viewDistance; dx++) {
            for (int dz = -viewDistance; dz <= viewDistance; dz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(centerX + dx, centerZ + dz, ChunkStatus.FULL, false);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof TileChaosNode) {
                        CHAOS_NODES.add(be.getBlockPos());
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || CHAOS_NODES.isEmpty()) {
            return;
        }

        List<TileChaosNode> nodes = new ArrayList<>();
        List<TileChaosNode> nodesWithCubes = new ArrayList<>();
        for (BlockPos pos : CHAOS_NODES) {
            if (mc.level.getBlockEntity(pos) instanceof TileChaosNode node) {
                nodes.add(node);
                if (!node.cubes.isEmpty()) {
                    nodesWithCubes.add(node);
                }
            }
        }
        if (nodes.isEmpty()) {
            return;
        }

        Camera camera = event.getCamera();
        Vec3 view = camera.getPosition();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = (mc.level.getGameTime() % 2400L) + partialTick;

        // AFTER_LEVEL is dispatched outside LevelRenderer with an empty pose stack; the
        // camera orientation (rotation-only view matrix) is passed as modelViewMatrix.
        // BufferUploader.drawWithShader uses RenderSystem's model view matrix, so put
        // the camera rotation on the model view stack and feed camera-relative coords.
        var modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushMatrix();
        modelViewStack.identity();
        modelViewStack.mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();

        // 1. Light pillars up and down from the node (additive glow)
        renderLightPillars(nodes, view, time);

        // 2. Red cubes (normal alpha blending)
        if (!nodesWithCubes.isEmpty()) {
            renderCubes(nodesWithCubes, camera, view);
        }

        modelViewStack.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    /**
     * Chaos Node glow (plan §2.1.3): small light pillars (2.1..2.9 blocks) shooting
     * up and down from the node block. Built from crossed soft gradient strips
     * (4 vertical planes, transparent edges, bright center near the block) drawn
     * with the vanilla {@code position_color} shader and additive blending - no
     * custom GLSL program or texture is required.
     */
    private static void renderLightPillars(List<TileChaosNode> nodes, Vec3 view, float time) {
        float pulse = 0.75F + 0.25F * Mth.sin(time * 0.12F);
        float height = BEAM_BASE_HEIGHT + BEAM_HEIGHT_AMPLITUDE * Mth.sin(time * 0.09F);
        int alpha = (int) (BEAM_BASE_ALPHA * pulse);

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (TileChaosNode node : nodes) {
            BlockPos pos = node.getBlockPos();
            double cx = pos.getX() + 0.5 - view.x;
            double cz = pos.getZ() + 0.5 - view.z;
            double topY = pos.getY() + 1.0 - view.y; // top face of the node block
            double bottomY = pos.getY() - view.y;    // bottom face of the node block

            for (int plane = 0; plane < BEAM_PLANES; plane++) {
                double angle = Math.PI * plane / BEAM_PLANES;
                double wx = Math.cos(angle) * BEAM_STRIP_WIDTH;
                double wz = Math.sin(angle) * BEAM_STRIP_WIDTH;
                // upward pillar
                addBeamPlane(buffer, cx, topY, cz, wx, wz, height, false, alpha);
                // downward pillar
                addBeamPlane(buffer, cx, bottomY, cz, wx, wz, height, true, alpha);
            }
        }

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /** One strip of a light pillar: soft edge -> bright center near the block -> transparent far end. */
    private static void addBeamPlane(BufferBuilder buffer, double cx, double baseY, double cz,
                                     double wx, double wz, float height, boolean downward, int alpha) {
        double farY = downward ? baseY - height : baseY + height;

        // left half: edge (transparent) -> center (bright at base)
        addBeamVertex(buffer, cx, baseY, cz, alpha);
        addBeamVertex(buffer, cx - wx, baseY, cz - wz, 0);
        addBeamVertex(buffer, cx - wx, farY, cz - wz, 0);
        addBeamVertex(buffer, cx, farY, cz, 0);
        // right half: center -> edge (transparent)
        addBeamVertex(buffer, cx, baseY, cz, alpha);
        addBeamVertex(buffer, cx, farY, cz, 0);
        addBeamVertex(buffer, cx + wx, farY, cz + wz, 0);
        addBeamVertex(buffer, cx + wx, baseY, cz + wz, 0);
    }

    private static void addBeamVertex(BufferBuilder buffer, double x, double y, double z, int alpha) {
        buffer.addVertex((float) x, (float) y, (float) z).setColor(BEAM_R, BEAM_G, BEAM_B, alpha);
    }

    private static void renderCubes(List<TileChaosNode> nodes, Camera camera, Vec3 view) {
        // Camera-relative axes (world space)
        Vector3f look = new Vector3f(camera.getLookVector());
        Vector3f right = new Vector3f(look).cross(0.0F, 1.0F, 0.0F);
        if (right.lengthSquared() < 1.0E-6F) {
            right.set(1.0F, 0.0F, 0.0F);
        }
        right.normalize();
        Vector3f up = new Vector3f(right).cross(look).normalize();

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        for (TileChaosNode node : nodes) {
            for (TileChaosNode.ChaosCubeData cube : node.cubes) {
                float progress = Math.max(0.0F, cube.life / 40.0F);
                float scale = progress * 0.8F;
                int alpha = (int) (progress * 180);

                double cx = cube.x - view.x;
                double cy = cube.y - view.y;
                double cz = cube.z - view.z;

                double rx = right.x() * scale;
                double ry = right.y() * scale;
                double rz = right.z() * scale;
                double ux = up.x() * scale;
                double uy = up.y() * scale;
                double uz = up.z() * scale;

                addCubeVertex(buffer, cx - rx - ux, cy - ry - uy, cz - rz - uz, alpha);
                addCubeVertex(buffer, cx + rx - ux, cy + ry - uy, cz + rz - uz, alpha);
                addCubeVertex(buffer, cx + rx + ux, cy + ry + uy, cz + rz + uz, alpha);
                addCubeVertex(buffer, cx - rx + ux, cy - ry + uy, cz - rz + uz, alpha);
            }
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void addCubeVertex(BufferBuilder buffer, double x, double y, double z, int alpha) {
        buffer.addVertex((float) x, (float) y, (float) z).setColor(255, 0, 0, alpha);
    }

    // ==========================================
    // HELPER
    // ==========================================

    /** Whether any Chaos Node block entity is within {@code radius} blocks of the player. */
    public static boolean isNearChaosNode(Player player, double radius) {
        if (player == null || player.level() == null) {
            return false;
        }
        Level level = player.level();
        int r = Mth.ceil(radius);
        BlockPos center = player.blockPosition();
        double radiusSq = radius * radius;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            if (!level.getBlockState(pos).is(ModBlocks.CHAOS_NODE.get())) {
                continue;
            }
            if (!(level.getBlockEntity(pos) instanceof TileChaosNode)) {
                continue;
            }
            if (pos.distToCenterSqr(player.getX(), player.getY(), player.getZ()) <= radiusSq) {
                return true;
            }
        }
        return false;
    }
}
