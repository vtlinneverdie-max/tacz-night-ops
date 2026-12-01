package io.github.tacz.nightops.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import com.tacz.guns.client.model.functional.BeamRenderer;
import io.github.tacz.nightops.client.NightOpsClientState;
import io.github.tacz.nightops.config.NightOpsConfig;
import io.github.tacz.nightops.util.AttachmentHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.List;

/**
 * Renders the tactical flashlight beam cone and camera-facing dazzle glare spot
 * directly in the gun attachment's animated Bedrock bone space (following Inspect, Reload, ADS, and Third-Person).
 */
public final class FlashlightModelRenderer extends RenderStateShard {
    private static final RenderType FLASHLIGHT_ADDITIVE_QUADS = RenderType.create(
            "tacz_nightops_flashlight_additive",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            1024,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
                    .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(BeamRenderer.LaserBeamRenderState.LIGHTNING_ADDITIVE_TRANSPARENCY)
                    .setOutputState(ITEM_ENTITY_TARGET)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .createCompositeState(false)
    );

    private FlashlightModelRenderer() {
        super("tacz_nightops_dummy", () -> {}, () -> {});
    }

    public static void renderFlashlightEffects(
            ItemStack attachmentItem,
            ItemStack currentGunItem,
            PoseStack poseStack,
            ItemDisplayContext transformType,
            List<BedrockPart> emitterPath
    ) {
        if (attachmentItem == null || attachmentItem.isEmpty() || currentGunItem == null || currentGunItem.isEmpty()) {
            return;
        }
        if (emitterPath == null || emitterPath.isEmpty()) {
            return;
        }
        if (!NightOpsConfig.CLIENT.renderVolumetricBeam.get()) {
            return;
        }

        boolean isFirstPerson = transformType.firstPerson();
        boolean isThirdPersonHand = transformType == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                || transformType == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        if (!isFirstPerson && !isThirdPersonHand) {
            return;
        }

        IAttachment iAttachment = IAttachment.getIAttachmentOrNull(attachmentItem);
        if (iAttachment == null) {
            return;
        }
        ResourceLocation attachmentId = iAttachment.getAttachmentId(attachmentItem);
        boolean isStrobeModel = AttachmentHelper.STROBE_FLASHLIGHT_ID.equals(attachmentId);
        boolean isStandardModel = AttachmentHelper.TACTICAL_FLASHLIGHT_ID.equals(attachmentId);
        if (!isStrobeModel && !isStandardModel) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer localPlayer = mc.player;

        boolean strobing = isStrobeModel && (AttachmentHelper.isGunStrobing(currentGunItem)
                || (isFirstPerson && localPlayer != null && NightOpsClientState.isEntityStrobing(localPlayer.getId())));
        boolean steadyOn = AttachmentHelper.isSteadyLightOn(currentGunItem);

        if (!strobing && !steadyOn) {
            return;
        }

        // High-frequency 10Hz pulse during strobe burst
        if (strobing && ((System.currentTimeMillis() / 45L) % 2L == 1L)) {
            return;
        }

        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        VertexConsumer vc = bufferSource.getBuffer(FLASHLIGHT_ADDITIVE_QUADS);

        poseStack.pushPose();
        for (BedrockPart part : emitterPath) {
            part.translateAndRotateAndScale(poseStack);
        }

        Matrix4f boneMatrix = poseStack.last().pose();

        // 1. Render volumetric cone locked to the gun's flashlight emitter bone (-Z is forward)
        if (strobing) {
            float coneLen = isFirstPerson ? 8.0f : 5.5f;
            float farRadius = isFirstPerson ? 1.35f : 0.95f;
            drawVolumetricCone(vc, boneMatrix, 0.048f, farRadius, coneLen, 195, 245, 255, 72);
            drawVolumetricCone(vc, boneMatrix, 0.028f, farRadius * 0.42f, coneLen * 0.72f, 255, 255, 255, 58);
        } else if (isFirstPerson) {
            // Subtle gun-locked beam in first person so inspecting/moving the gun shows the beam following the barrel
            drawVolumetricCone(vc, boneMatrix, 0.045f, 0.56f, 3.8f, 255, 248, 225, 28);
        } else {
            // Gentle atmospheric cone in third person
            drawVolumetricCone(vc, boneMatrix, 0.045f, 0.44f, 2.6f, 255, 248, 225, 16);
        }

        // 2. Render camera-facing flashlight glare spot (bright dazzle when pointed toward viewer!)
        renderCameraFacingGlareSpot(vc, boneMatrix, isFirstPerson, strobing);

        poseStack.popPose();
        bufferSource.endBatch(FLASHLIGHT_ADDITIVE_QUADS);
    }

    private static void drawVolumetricCone(
            VertexConsumer vc, Matrix4f mat,
            float nearRadius, float farRadius, float length,
            int r, int g, int b, int startAlpha
    ) {
        int segments = 16;
        float zNear = -0.01f;
        float zFar = -length;

        for (int i = 0; i < segments; i++) {
            double a0 = (Math.PI * 2.0 * i) / segments;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segments;
            float c0 = (float) Math.cos(a0);
            float s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1);
            float s1 = (float) Math.sin(a1);

            vc.vertex(mat, c0 * nearRadius, s0 * nearRadius, zNear).color(r, g, b, startAlpha).endVertex();
            vc.vertex(mat, c1 * nearRadius, s1 * nearRadius, zNear).color(r, g, b, startAlpha).endVertex();
            vc.vertex(mat, c1 * farRadius, s1 * farRadius, zFar).color(r, g, b, 0).endVertex();
            vc.vertex(mat, c0 * farRadius, s0 * farRadius, zFar).color(r, g, b, 0).endVertex();
        }
    }

    private static void renderCameraFacingGlareSpot(
            VertexConsumer vc, Matrix4f boneMatrix, boolean isFirstPerson, boolean strobing
    ) {
        Matrix4f sysModelView = new Matrix4f(RenderSystem.getModelViewMatrix());
        Matrix4f toEyeSpace = new Matrix4f(sysModelView).mul(boneMatrix);

        // Flashlight lens center in viewer's Eye Space (viewer camera is at 0,0,0)
        Vector4f origin4 = toEyeSpace.transform(new Vector4f(0.0f, 0.0f, -0.02f, 1.0f));
        Vector3f lensEye = new Vector3f(origin4.x, origin4.y, origin4.z);
        float distToEye = lensEye.length();
        if (distToEye < 0.05f) {
            return;
        }

        // Direction from flashlight lens toward the viewer's camera
        Vector3f toCamera = new Vector3f(-lensEye.x, -lensEye.y, -lensEye.z).normalize();

        // Forward direction of the flashlight (-Z in bone space) transformed into Eye Space
        Vector4f fwd4 = toEyeSpace.transform(new Vector4f(0.0f, 0.0f, -1.0f, 0.0f));
        Vector3f beamDir = new Vector3f(fwd4.x, fwd4.y, fwd4.z);
        if (beamDir.lengthSquared() < 1.0E-6f) {
            return;
        }
        beamDir.normalize();

        // Alignment: +1.0 when shining dead-on into the viewer's eyes, 0.0 at 90 degrees, -1.0 away
        float alignment = beamDir.dot(toCamera);
        if (alignment < -0.15f) {
            // Viewed from behind the flashlight body: bezel is occluded by the housing
            return;
        }

        Matrix4f invSysModelView = new Matrix4f(sysModelView).invert();

        // Nudge slightly toward the viewer along toCamera so glare halo sits cleanly in front of the bezel
        float nudge = Math.min(0.08f, distToEye * 0.12f);
        float cx = lensEye.x + toCamera.x * nudge;
        float cy = lensEye.y + toCamera.y * nudge;
        float cz = lensEye.z + toCamera.z * nudge;

        float dazzle = Math.max(0.0f, alignment); // 0..1
        float dazzleCurve = dazzle * dazzle;

        if (isFirstPerson && dazzle < 0.1f) {
            // Small lit lens rim glow during normal first-person hip/ADS/inspect
            drawEyeBillboardDisc(vc, invSysModelView, cx, cy, cz,
                    0.045f, 255, 252, 235, strobing ? 190 : 95, 12);
            return;
        }

        // Third-person observer (or inspecting gun turned toward self): balanced tactical flashlight glare spot
        float baseScale = strobing ? 1.25f : 0.88f;
        float coreRadius = (0.052f + 0.11f * dazzleCurve) * baseScale;
        float midRadius = (0.11f + 0.28f * dazzleCurve) * baseScale;
        float outerRadius = (0.20f + 0.48f * dazzleCurve) * baseScale;

        int outerR = strobing ? 150 : 255;
        int outerG = strobing ? 240 : 242;
        int outerB = strobing ? 255 : 205;

        int coreAlpha = Math.min(205, Math.round((95 + 68 * dazzle) * (strobing ? 1.15f : 1.0f)));
        int midAlpha = Math.min(155, Math.round((42 + 68 * dazzleCurve) * (strobing ? 1.18f : 1.0f)));
        int outerAlpha = Math.min(105, Math.round((18 + 48 * dazzleCurve) * (strobing ? 1.18f : 1.0f)));

        // Soft outer atmospheric glare corona
        drawEyeBillboardDisc(vc, invSysModelView, cx, cy, cz, outerRadius, outerR, outerG, outerB, outerAlpha, 20);
        // Bright inner glare disc
        drawEyeBillboardDisc(vc, invSysModelView, cx, cy, cz, midRadius, 245, 252, 255, midAlpha, 16);
        // White-hot LED emitter core
        drawEyeBillboardDisc(vc, invSysModelView, cx, cy, cz, coreRadius, 255, 255, 255, coreAlpha, 12);

        // Subtle tactical cross-flare streaks when shining toward the observer
        if (dazzle > 0.30f) {
            float flareFactor = (dazzle - 0.30f) / 0.70f;
            float streakHalfLen = (0.22f + 0.48f * flareFactor) * baseScale;
            float streakHalfThick = 0.022f * baseScale;
            int streakAlpha = Math.min(120, Math.round(78 * flareFactor));
            drawEyeBillboardStreak(vc, invSysModelView, cx, cy, cz, streakHalfLen, streakHalfThick, true, outerR, 250, 255, streakAlpha);
            drawEyeBillboardStreak(vc, invSysModelView, cx, cy, cz, streakHalfLen * 0.62f, streakHalfThick * 0.85f, false, outerR, 250, 255, (int) (streakAlpha * 0.75f));
        }
    }

    private static void drawEyeBillboardDisc(
            VertexConsumer vc, Matrix4f invSysModelView,
            float cx, float cy, float cz, float radius,
            int r, int g, int b, int centerAlpha, int segments
    ) {
        for (int i = 0; i < segments; i++) {
            double a0 = (Math.PI * 2.0 * i) / segments;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segments;
            float x0 = cx + (float) Math.cos(a0) * radius;
            float y0 = cy + (float) Math.sin(a0) * radius;
            float x1 = cx + (float) Math.cos(a1) * radius;
            float y1 = cy + (float) Math.sin(a1) * radius;

            // Degenerate quad acting as a radial triangle fan wedge from center (centerAlpha) to rim (alpha 0)
            vc.vertex(invSysModelView, cx, cy, cz).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(invSysModelView, cx, cy, cz).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(invSysModelView, x1, y1, cz).color(r, g, b, 0).endVertex();
            vc.vertex(invSysModelView, x0, y0, cz).color(r, g, b, 0).endVertex();
        }
    }

    private static void drawEyeBillboardStreak(
            VertexConsumer vc, Matrix4f invSysModelView,
            float cx, float cy, float cz, float halfLen, float halfThick,
            boolean horizontal, int r, int g, int b, int centerAlpha
    ) {
        if (horizontal) {
            // Left wing
            vc.vertex(invSysModelView, cx, cy - halfThick, cz).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(invSysModelView, cx, cy + halfThick, cz).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(invSysModelView, cx - halfLen, cy, cz).color(r, g, b, 0).endVertex();
            vc.vertex(invSysModelView, cx - halfLen, cy, cz).color(r, g, b, 0).endVertex();
            // Right wing
            vc.vertex(invSysModelView, cx, cy + halfThick, cz).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(invSysModelView, cx, cy - halfThick, cz).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(invSysModelView, cx + halfLen, cy, cz).color(r, g, b, 0).endVertex();
            vc.vertex(invSysModelView, cx + halfLen, cy, cz).color(r, g, b, 0).endVertex();
        } else {
            // Top wing
            vc.vertex(invSysModelView, cx - halfThick, cy, cz).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(invSysModelView, cx + halfThick, cy, cz).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(invSysModelView, cx, cy + halfLen, cz).color(r, g, b, 0).endVertex();
            vc.vertex(invSysModelView, cx, cy + halfLen, cz).color(r, g, b, 0).endVertex();
            // Bottom wing
            vc.vertex(invSysModelView, cx + halfThick, cy, cz).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(invSysModelView, cx - halfThick, cy, cz).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(invSysModelView, cx, cy - halfLen, cz).color(r, g, b, 0).endVertex();
            vc.vertex(invSysModelView, cx, cy - halfLen, cz).color(r, g, b, 0).endVertex();
        }
    }
}
