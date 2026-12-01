package io.github.tacz.nightops.client;

import com.tacz.guns.entity.EntityKineticBullet;
import io.github.tacz.nightops.TaczNightOps;
import io.github.tacz.nightops.network.C2SToggleLightPacket;
import io.github.tacz.nightops.network.C2STriggerStrobePacket;
import io.github.tacz.nightops.network.NightOpsNetwork;
import io.github.tacz.nightops.util.AttachmentHelper;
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
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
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
            while (NightOpsKeyMappings.KEY_TOGGLE_LIGHT.consumeClick()) {
                // drain buffered clicks
            }
            while (NightOpsKeyMappings.KEY_TRIGGER_STROBE.consumeClick()) {
                // drain buffered clicks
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
                if (owner instanceof LivingEntity shooter) {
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
    public static void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        NightOpsClientState.reset();
    }
}
