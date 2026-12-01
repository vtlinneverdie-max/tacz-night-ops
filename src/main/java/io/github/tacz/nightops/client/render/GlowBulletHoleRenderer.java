package io.github.tacz.nightops.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.tacz.nightops.client.NightOpsClientState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Deque;
import java.util.Iterator;

/**
 * Renders emissive neon-phosphor bullet hole decals flush against impacted walls, floors, and ceilings.
 */
public final class GlowBulletHoleRenderer {
    private GlowBulletHoleRenderer() {
    }

    public static void renderBulletHoles(PoseStack poseStack, ClientLevel level, Vec3 camPos, float partialTick) {
        Deque<NightOpsClientState.GlowHole> holes = NightOpsClientState.getGlowBulletHoles();
        if (holes.isEmpty()) {
            return;
        }

        Matrix4f mat = poseStack.last().pose();

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();

        boolean drewAny = false;
        synchronized (NightOpsClientState.class) {
            Iterator<NightOpsClientState.GlowHole> it = holes.iterator();
            while (it.hasNext()) {
                NightOpsClientState.GlowHole hole = it.next();
                if (!level.isLoaded(hole.blockPos) || level.getBlockState(hole.blockPos).isAir()) {
                    it.remove();
                    continue;
                }

                double distSqr = camPos.distanceToSqr(hole.x, hole.y, hole.z);
                if (distSqr > 96.0 * 96.0) {
                    continue;
                }

                float age = hole.ageTicks + partialTick;
                float lifeRatio = age / (float) NightOpsClientState.GLOW_HOLE_LIFETIME_TICKS;
                if (lifeRatio >= 1.0f) {
                    continue;
                }

                if (!drewAny) {
                    buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
                    drewAny = true;
                }

                // Stay bright for 70% of lifetime, then fade smoothly over final 30%
                float fade = lifeRatio < 0.70f ? 1.0f : (1.0f - (lifeRatio - 0.70f) / 0.30f);
                fade = Math.max(0.0f, Math.min(1.0f, fade));

                Direction face = hole.face;
                float nx = face.getStepX();
                float ny = face.getStepY();
                float nz = face.getStepZ();

                // Offset slightly off the block surface to prevent z-fighting with block faces & TaCZ's base decal
                float cx = (float) (hole.x + nx * 0.0045 - camPos.x);
                float cy = (float) (hole.y + ny * 0.0045 - camPos.y);
                float cz = (float) (hole.z + nz * 0.0045 - camPos.z);

                float ux = 0, uy = 0, uz = 0;
                float vx = 0, vy = 0, vz = 0;
                switch (face) {
                    case UP, DOWN -> {
                        ux = 1.0f;
                        vz = 1.0f;
                    }
                    case NORTH, SOUTH -> {
                        ux = 1.0f;
                        vy = 1.0f;
                    }
                    case EAST, WEST -> {
                        uz = 1.0f;
                        vy = 1.0f;
                    }
                }

                int outerAlpha = Math.round(145 * fade);
                int midAlpha = Math.round(215 * fade);
                int coreAlpha = Math.round(245 * fade);

                io.github.tacz.nightops.util.AttachmentHelper.TracerVariant variant =
                        io.github.tacz.nightops.util.AttachmentHelper.TracerVariant.byId(hole.variantId);
                if (variant == io.github.tacz.nightops.util.AttachmentHelper.TracerVariant.NONE) {
                    variant = io.github.tacz.nightops.util.AttachmentHelper.TracerVariant.CYAN;
                }
                int[] oRgb = variant.holeOuterRgb;
                int[] mRgb = variant.holeMidRgb;
                int[] cRgb = variant.holeCoreRgb;

                // Outer fluorescent phosphor splash halo
                emitSurfaceDisc(buffer, mat, cx, cy, cz, ux, uy, uz, vx, vy, vz,
                        0.095f, oRgb[0], oRgb[1], oRgb[2], outerAlpha, 12);
                // Mid neon ring
                emitSurfaceDisc(buffer, mat, cx, cy, cz, ux, uy, uz, vx, vy, vz,
                        0.052f, mRgb[0], mRgb[1], mRgb[2], midAlpha, 10);
                // Inner molten glowing bullet hole core
                emitSurfaceDisc(buffer, mat, cx, cy, cz, ux, uy, uz, vx, vy, vz,
                        0.025f, cRgb[0], cRgb[1], cRgb[2], coreAlpha, 8);

                drewAny = true;
            }
        }

        if (drewAny) {
            tesselator.end();
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static void emitSurfaceDisc(
            BufferBuilder buffer, Matrix4f mat,
            float cx, float cy, float cz,
            float ux, float uy, float uz,
            float vx, float vy, float vz,
            float radius, int r, int g, int b, int centerAlpha, int segments
    ) {
        for (int i = 0; i < segments; i++) {
            double a0 = (Math.PI * 2.0 * i) / segments;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segments;
            float c0 = (float) Math.cos(a0) * radius;
            float s0 = (float) Math.sin(a0) * radius;
            float c1 = (float) Math.cos(a1) * radius;
            float s1 = (float) Math.sin(a1) * radius;

            float x0 = cx + ux * c0 + vx * s0;
            float y0 = cy + uy * c0 + vy * s0;
            float z0 = cz + uz * c0 + vz * s0;

            float x1 = cx + ux * c1 + vx * s1;
            float y1 = cy + uy * c1 + vy * s1;
            float z1 = cz + uz * c1 + vz * s1;

            buffer.vertex(mat, cx, cy, cz).color(r, g, b, centerAlpha).endVertex();
            buffer.vertex(mat, x0, y0, z0).color(r, g, b, 0).endVertex();
            buffer.vertex(mat, x1, y1, z1).color(r, g, b, 0).endVertex();
        }
    }
}
