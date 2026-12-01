package io.github.tacz.nightops.client;

import com.tacz.guns.entity.EntityKineticBullet;
import io.github.tacz.nightops.TaczNightOps;
import io.github.tacz.nightops.client.render.GlowBulletHoleRenderer;
import io.github.tacz.nightops.network.C2SToggleLightPacket;
import io.github.tacz.nightops.network.C2STriggerStrobePacket;
import io.github.tacz.nightops.network.NightOpsNetwork;
import io.github.tacz.nightops.util.AttachmentHelper;
import io.github.tacz.nightops.util.AttachmentHelper.TracerVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TaczNightOps.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class NightOpsClientEvents {
    private static final DustParticleOptions DUST_CYAN =
            new DustParticleOptions(TracerVariant.CYAN.dustColor, 0.95f);
    private static final DustParticleOptions DUST_YELLOW =
            new DustParticleOptions(TracerVariant.YELLOW.dustColor, 0.95f);
    private static final DustParticleOptions DUST_RED =
            new DustParticleOptions(TracerVariant.RED.dustColor, 0.95f);

    // Minimum squared distance from camera (3.2 blocks) before spawning billboard particles so they never block the shooter's sight
    private static final double MIN_PARTICLE_CAM_DIST_SQR = 3.2 * 3.2;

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
            spawnClientGlowTracerParticles(mc, mc.level);
        }

        boolean hasAnyLight = mc.screen == null && AttachmentHelper.hasAnyFlashlight(player);
        boolean hasStrobeLight = mc.screen == null && AttachmentHelper.hasStrobeFlashlight(player);

        while (NightOpsKeyMappings.KEY_TOGGLE_LIGHT.consumeClick()) {
            if (hasAnyLight) {
                NightOpsNetwork.CHANNEL.sendToServer(new C2SToggleLightPacket());
            }
        }
        while (NightOpsKeyMappings.KEY_TRIGGER_STROBE.consumeClick()) {
            if (hasStrobeLight) {
                NightOpsNetwork.CHANNEL.sendToServer(new C2STriggerStrobePacket());
            }
        }
    }

    private static void spawnClientGlowTracerParticles(Minecraft mc, ClientLevel level) {
        Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();

        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof EntityKineticBullet bullet) || !bullet.isAlive()) {
                continue;
            }
            var pd = bullet.getPersistentData();
            if (!pd.getBoolean("tacz_nightops:checked")) {
                Entity owner = bullet.getOwner();
                if (owner instanceof LivingEntity shooter) {
                    pd.putBoolean("tacz_nightops:checked", true);
                    TracerVariant variant = AttachmentHelper.getGlowTracerVariant(shooter);
                    if (variant != TracerVariant.NONE) {
                        pd.putInt(AttachmentHelper.BULLET_TAG_TRACER_VARIANT, variant.id);
                        pd.putIntArray(EntityKineticBullet.TRACER_COLOR_OVERRIDER_KEY, variant.tracerRgba);
                        pd.putFloat(EntityKineticBullet.TRACER_SIZE_OVERRIDER_KEY, 3.1f);
                    }
                }
            }
            TracerVariant variant = TracerVariant.byId(pd.getInt(AttachmentHelper.BULLET_TAG_TRACER_VARIANT));
            if (variant == TracerVariant.NONE) {
                continue;
            }

            DustParticleOptions dust = switch (variant) {
                case YELLOW -> DUST_YELLOW;
                case RED -> DUST_RED;
                default -> DUST_CYAN;
            };

            Vec3 pos = bullet.position();
            Vec3 delta = bullet.getDeltaMovement();
            int steps = 3;
            for (int i = 0; i < steps; i++) {
                double t = (double) i / steps;
                double px = pos.x - delta.x * t * 0.6;
                double py = pos.y - delta.y * t * 0.6;
                double pz = pos.z - delta.z * t * 0.6;

                if (camPos.distanceToSqr(px, py, pz) < MIN_PARTICLE_CAM_DIST_SQR) {
                    continue;
                }

                level.addParticle(dust, true, px, py, pz, 0.0, 0.0, 0.0);
                if (i == 0 && variant == TracerVariant.CYAN) {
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
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        GlowBulletHoleRenderer.renderBulletHoles(
                event.getPoseStack(),
                mc.level,
                event.getCamera().getPosition(),
                event.getPartialTick()
        );
    }

    @SubscribeEvent
    public static void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        NightOpsClientState.reset();
    }
}
