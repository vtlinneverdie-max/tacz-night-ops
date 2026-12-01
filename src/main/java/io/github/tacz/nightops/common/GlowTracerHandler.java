package io.github.tacz.nightops.common;

import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.entity.EntityKineticBullet;
import io.github.tacz.nightops.TaczNightOps;
import io.github.tacz.nightops.config.NightOpsConfig;
import io.github.tacz.nightops.util.AttachmentHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class GlowTracerHandler {
    private static Field isTracerAmmoField;
    private static boolean fieldResolved = false;

    private static final List<TrackedGlowBullet> TRACKED_BULLETS = new ArrayList<>();

    private record TrackedGlowBullet(EntityKineticBullet bullet, Vec3[] lastPosHolder) {
    }

    private GlowTracerHandler() {
    }

    private static void forceBulletTracerFlag(EntityKineticBullet bullet) {
        if (!fieldResolved) {
            fieldResolved = true;
            try {
                Field f = EntityKineticBullet.class.getDeclaredField("isTracerAmmo");
                f.setAccessible(true);
                isTracerAmmoField = f;
            } catch (Exception e) {
                TaczNightOps.LOGGER.warn("Could not access EntityKineticBullet.isTracerAmmo field", e);
            }
        }
        if (isTracerAmmoField != null) {
            try {
                isTracerAmmoField.setBoolean(bullet, true);
            } catch (Exception ignored) {
            }
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof EntityKineticBullet bullet)) {
            return;
        }
        Entity owner = bullet.getOwner();
        if (!(owner instanceof LivingEntity shooter) || !AttachmentHelper.hasGlowTracer(shooter)) {
            return;
        }

        var pd = bullet.getPersistentData();
        pd.putBoolean(AttachmentHelper.BULLET_TAG_GLOW_TRACER, true);
        pd.putIntArray(EntityKineticBullet.TRACER_COLOR_OVERRIDER_KEY, new int[]{35, 255, 190, 255});
        pd.putFloat(EntityKineticBullet.TRACER_SIZE_OVERRIDER_KEY, 2.4f);

        if (!event.getLevel().isClientSide()) {
            // Ensure every single round renders as a tracer in TaCZ's native bullet renderer
            forceBulletTracerFlag(bullet);
            TRACKED_BULLETS.add(new TrackedGlowBullet(bullet, new Vec3[]{bullet.position()}));
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || TRACKED_BULLETS.isEmpty()) {
            return;
        }
        int impactLightTicks = NightOpsConfig.COMMON.glowTracerImpactLightTicks.get();
        Iterator<TrackedGlowBullet> it = TRACKED_BULLETS.iterator();
        while (it.hasNext()) {
            TrackedGlowBullet tracked = it.next();
            EntityKineticBullet bullet = tracked.bullet();
            if (bullet.isAlive() && !bullet.isRemoved()) {
                // Step slightly back from current velocity so block hit light sits right outside solid faces
                Vec3 safeAirPos = bullet.position().subtract(bullet.getDeltaMovement().normalize().scale(0.35));
                tracked.lastPosHolder()[0] = safeAirPos;
            } else {
                if (bullet.level() instanceof ServerLevel serverLevel) {
                    Vec3 impactPos = tracked.lastPosHolder()[0];
                    serverLevel.sendParticles(ParticleTypes.GLOW_SQUID_INK,
                            impactPos.x, impactPos.y, impactPos.z, 5, 0.08, 0.08, 0.08, 0.02);
                    serverLevel.sendParticles(ParticleTypes.GLOW,
                            impactPos.x, impactPos.y, impactPos.z, 6, 0.12, 0.12, 0.12, 0.01);
                    if (impactLightTicks > 0) {
                        DynamicLightManager.placeTemporaryLight(
                                serverLevel, BlockPos.containing(impactPos), 9, impactLightTicks);
                    }
                }
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onEntityHurtByGun(EntityHurtByGunEvent.Post event) {
        if (!event.getLogicalSide().isServer()) {
            return;
        }
        if (!(event.getHurtEntity() instanceof LivingEntity target) || !target.isAlive()) {
            return;
        }

        boolean isGlowShot = false;
        Entity bullet = event.getBullet();
        if (bullet != null && bullet.getPersistentData().getBoolean(AttachmentHelper.BULLET_TAG_GLOW_TRACER)) {
            isGlowShot = true;
        } else if (AttachmentHelper.hasGlowTracer(event.getAttacker())) {
            isGlowShot = true;
        }

        if (!isGlowShot) {
            return;
        }

        int markTicks = NightOpsConfig.COMMON.glowTracerMarkTicks.get();
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, markTicks, 0, false, true, true));

        if (target.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.GLOW_SQUID_INK,
                    target.getX(), target.getY(0.6), target.getZ(),
                    10, 0.25, 0.35, 0.25, 0.03);
        }
    }

    public static void clearAll() {
        TRACKED_BULLETS.clear();
    }
}
