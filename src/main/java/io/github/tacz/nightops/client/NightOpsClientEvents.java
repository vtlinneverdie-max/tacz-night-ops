package io.github.tacz.nightops.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tacz.guns.entity.EntityKineticBullet;
import io.github.tacz.nightops.TaczNightOps;
import io.github.tacz.nightops.config.NightOpsConfig;
import io.github.tacz.nightops.network.C2SToggleLightPacket;
import io.github.tacz.nightops.network.C2STriggerStrobePacket;
import io.github.tacz.nightops.network.NightOpsNetwork;
import io.github.tacz.nightops.util.AttachmentHelper;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = TaczNightOps.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class NightOpsClientEvents {
    private static final DustParticleOptions NEON_TRACER_DUST =
            new DustParticleOptions(new Vector3f(0.15f, 1.0f, 0.72f), 0.85f);

    private NightOpsClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }

        NightOpsClientState.setLocalPlayerEntityId(player.getId());

        if (!mc.isPaused()) {
            NightOpsClientState.clientTick();
            spawnClientGlowTracerParticles(mc.level);
        }

        if (mc.screen == null && AttachmentHelper.hasStrobeFlashlight(player)) {
            while (NightOpsKeyMappings.KEY_TOGGLE_LIGHT.consumeClick()) {
                NightOpsNetwork.CHANNEL.sendToServer(new C2SToggleLightPacket());
            }
            while (NightOpsKeyMappings.KEY_TRIGGER_STROBE.consumeClick()) {
                NightOpsNetwork.CHANNEL.sendToServer(new C2STriggerStrobePacket());
            }
        } else {
            // Drain clicks so buffered inputs don't fire unexpectedly later
            while (NightOpsKeyMappings.KEY_TOGGLE_LIGHT.consumeClick()) {
                // ignored
            }
            while (NightOpsKeyMappings.KEY_TRIGGER_STROBE.consumeClick()) {
                // ignored
            }
        }
    }

    private static void spawnClientGlowTracerParticles(ClientLevel level) {
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof EntityKineticBullet bullet) || !bullet.isAlive()) {
                continue;
            }
            var pd = bullet.getPersistentData();
            if (!pd.getBoolean("tacz_nightops:checked")) {
                Entity owner = bullet.getOwner();
                if (owner instanceof net.minecraft.world.entity.LivingEntity shooter) {
                    pd.putBoolean("tacz_nightops:checked", true);
                    if (AttachmentHelper.hasGlowTracer(shooter)) {
                        pd.putBoolean(AttachmentHelper.BULLET_TAG_GLOW_TRACER, true);
                        pd.putIntArray(EntityKineticBullet.TRACER_COLOR_OVERRIDER_KEY, new int[]{35, 255, 190, 255});
                        pd.putFloat(EntityKineticBullet.TRACER_SIZE_OVERRIDER_KEY, 2.4f);
                    }
                }
            }
            if (!pd.getBoolean(AttachmentHelper.BULLET_TAG_GLOW_TRACER)) {
                continue;
            }
            Vec3 pos = bullet.position();
            Vec3 delta = bullet.getDeltaMovement();
            int steps = 3;
            for (int i = 0; i < steps; i++) {
                double t = (double) i / steps;
                double px = pos.x - delta.x * t * 0.6;
                double py = pos.y - delta.y * t * 0.6;
                double pz = pos.z - delta.z * t * 0.6;
                level.addParticle(NEON_TRACER_DUST, true, px, py, pz, 0.0, 0.0, 0.0);
                if (i == 0) {
                    level.addParticle(ParticleTypes.GLOW, true, px, py, pz, 0.0, 0.0, 0.0);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        if (!NightOpsConfig.CLIENT.renderVolumetricBeam.get()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            return;
        }

        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();
        float partialTick = event.getPartialTick();
        PoseStack poseStack = event.getPoseStack();

        for (Player player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || !AttachmentHelper.hasStrobeFlashlight(player)) {
                continue;
            }
            boolean strobing = NightOpsClientState.isEntityStrobing(player.getId());
            boolean steady = AttachmentHelper.isSteadyLightOn(player.getMainHandItem());
            if (!strobing && !steady) {
                continue;
            }

            // High-frequency 10Hz flicker when strobing
            if (strobing) {
                long subFrame = (System.currentTimeMillis() / 45L);
                if ((subFrame % 2L) == 1L) {
                    continue;
                }
            }

            renderPlayerFlashlightCone(poseStack, level, player, camPos, partialTick, strobing,
                    player == mc.player && mc.options.getCameraType().isFirstPerson());
        }
    }

    private static void renderPlayerFlashlightCone(
            PoseStack poseStack, ClientLevel level, Player player,
            Vec3 camPos, float partialTick, boolean strobing, boolean firstPersonSelf) {

        Vec3 eyePos = player.getEyePosition(partialTick);
        Vec3 look = player.getViewVector(partialTick).normalize();
        Vec3 upGuide = new Vec3(0.0, 1.0, 0.0);
        Vec3 right = look.cross(upGuide);
        if (right.lengthSqr() < 1.0E-4) {
            right = new Vec3(1.0, 0.0, 0.0);
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(look).normalize();

        // Offset beam origin slightly down-right to match the mounted rail position
        Vec3 origin = firstPersonSelf
                ? eyePos.add(look.scale(0.55)).add(right.scale(0.18)).subtract(up.scale(0.14))
                : eyePos.add(look.scale(0.50)).add(right.scale(0.22)).subtract(up.scale(0.22));

        double maxLen = strobing ? 13.5 : 15.0;
        BlockHitResult hit = level.clip(new ClipContext(
                eyePos, eyePos.add(look.scale(maxLen)),
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        double beamLen = hit.getType() == HitResult.Type.MISS
                ? maxLen
                : Math.max(0.8, eyePos.distanceTo(hit.getLocation()));

        Vec3 endCenter = origin.add(look.scale(beamLen));
        double startRadius = 0.035;
        double endRadius = strobing ? (beamLen * 0.24) : (beamLen * 0.16);

        int r = strobing ? 215 : 255;
        int g = strobing ? 245 : 248;
        int b = 255;
        int startAlpha = strobing ? 115 : 52;
        int endAlpha = 0;

        poseStack.pushPose();
        Matrix4f mat = poseStack.last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);

        int segments = 16;
        for (int i = 0; i <= segments; i++) {
            double angle = (Math.PI * 2.0 * i) / segments;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);

            Vec3 radial = right.scale(cos).add(up.scale(sin));
            Vec3 pStart = origin.add(radial.scale(startRadius)).subtract(camPos);
            Vec3 pEnd = endCenter.add(radial.scale(endRadius)).subtract(camPos);

            buffer.vertex(mat, (float) pStart.x, (float) pStart.y, (float) pStart.z)
                    .color(r, g, b, startAlpha).endVertex();
            buffer.vertex(mat, (float) pEnd.x, (float) pEnd.y, (float) pEnd.z)
                    .color(r, g, b, endAlpha).endVertex();
        }

        tesselator.end();

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    @SubscribeEvent
    public static void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        NightOpsClientState.reset();
    }
}
