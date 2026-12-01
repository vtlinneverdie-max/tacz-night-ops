package io.github.tacz.nightops.common;

import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import com.tacz.guns.entity.EntityKineticBullet;
import io.github.tacz.nightops.TaczNightOps;
import io.github.tacz.nightops.config.NightOpsConfig;
import io.github.tacz.nightops.network.NightOpsNetwork;
import io.github.tacz.nightops.network.S2CGlowBulletHolePacket;
import io.github.tacz.nightops.util.AttachmentHelper;
import io.github.tacz.nightops.util.AttachmentHelper.TracerVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.lang.reflect.Field;

public final class GlowTracerHandler {
    private static Field isTracerAmmoField;
    private static boolean fieldResolved = false;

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
        if (!(owner instanceof LivingEntity shooter)) {
            return;
        }
        TracerVariant variant = AttachmentHelper.getGlowTracerVariant(shooter);
        if (variant == TracerVariant.NONE) {
            return;
        }

        var pd = bullet.getPersistentData();
        pd.putInt(AttachmentHelper.BULLET_TAG_TRACER_VARIANT, variant.id);
        pd.putIntArray(EntityKineticBullet.TRACER_COLOR_OVERRIDER_KEY, variant.tracerRgba);
        pd.putFloat(EntityKineticBullet.TRACER_SIZE_OVERRIDER_KEY, 3.1f);

        if (!event.getLevel().isClientSide()) {
            forceBulletTracerFlag(bullet);
        }
    }

    @SubscribeEvent
    public static void onAmmoHitBlock(AmmoHitBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        EntityKineticBullet bullet = event.getAmmo();
        if (bullet == null) {
            return;
        }
        TracerVariant variant = TracerVariant.byId(
                bullet.getPersistentData().getInt(AttachmentHelper.BULLET_TAG_TRACER_VARIANT));
        if (variant == TracerVariant.NONE && bullet.getOwner() instanceof LivingEntity shooter) {
            variant = AttachmentHelper.getGlowTracerVariant(shooter);
        }
        if (variant == TracerVariant.NONE) {
            return;
        }

        BlockHitResult hit = event.getHitResult();
        Vec3 hitLoc = hit.getLocation();
        Direction face = hit.getDirection();
        BlockPos hitBlockPos = hit.getBlockPos();

        NightOpsNetwork.sendNear(serverLevel, hitLoc.x, hitLoc.y, hitLoc.z, 96.0,
                new S2CGlowBulletHolePacket(hitLoc, face, hitBlockPos, variant.id));

        int impactLightTicks = NightOpsConfig.COMMON.glowTracerImpactLightTicks.get();
        if (impactLightTicks > 0) {
            BlockPos airAdjacent = hitBlockPos.relative(face);
            DynamicLightManager.placeTemporaryLight(serverLevel, airAdjacent, 8, impactLightTicks);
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

        TracerVariant variant = TracerVariant.NONE;
        Entity bullet = event.getBullet();
        if (bullet != null) {
            variant = TracerVariant.byId(
                    bullet.getPersistentData().getInt(AttachmentHelper.BULLET_TAG_TRACER_VARIANT));
        }
        if (variant == TracerVariant.NONE) {
            variant = AttachmentHelper.getGlowTracerVariant(event.getAttacker());
        }
        if (variant == TracerVariant.NONE) {
            return;
        }

        // Color-matched impact sparks only (no wallhack Glowing outline effect)
        if (target.level() instanceof ServerLevel serverLevel) {
            DustParticleOptions hitSpark = new DustParticleOptions(variant.dustColor, 1.0f);
            serverLevel.sendParticles(hitSpark,
                    target.getX(), target.getY(0.6), target.getZ(),
                    6, 0.18, 0.25, 0.18, 0.02);
        }
    }

    public static void clearAll() {
    }
}
