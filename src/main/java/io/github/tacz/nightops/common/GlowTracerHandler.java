package io.github.tacz.nightops.common;

import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import com.tacz.guns.entity.EntityKineticBullet;
import io.github.tacz.nightops.TaczNightOps;
import io.github.tacz.nightops.config.NightOpsConfig;
import io.github.tacz.nightops.network.NightOpsNetwork;
import io.github.tacz.nightops.network.S2CGlowBulletHolePacket;
import io.github.tacz.nightops.util.AttachmentHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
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
        if (!(owner instanceof LivingEntity shooter) || !AttachmentHelper.hasGlowTracer(shooter)) {
            return;
        }

        var pd = bullet.getPersistentData();
        pd.putBoolean(AttachmentHelper.BULLET_TAG_GLOW_TRACER, true);
        pd.putIntArray(EntityKineticBullet.TRACER_COLOR_OVERRIDER_KEY, new int[]{55, 255, 195, 255});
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
        boolean isGlow = bullet.getPersistentData().getBoolean(AttachmentHelper.BULLET_TAG_GLOW_TRACER)
                || (bullet.getOwner() instanceof LivingEntity shooter && AttachmentHelper.hasGlowTracer(shooter));
        if (!isGlow) {
            return;
        }

        BlockHitResult hit = event.getHitResult();
        Vec3 hitLoc = hit.getLocation();
        Direction face = hit.getDirection();
        BlockPos hitBlockPos = hit.getBlockPos();

        // Broadcast glowing fluorescent bullet hole decal to nearby players
        NightOpsNetwork.sendNear(serverLevel, hitLoc.x, hitLoc.y, hitLoc.z, 96.0,
                new S2CGlowBulletHolePacket(hitLoc, face, hitBlockPos));

        // Optional dim temporary light right outside the impacted face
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

        // Subtle impact spark feedback only (no wallhack Glowing outline effect for PvP/PvE balance)
        if (target.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.GLOW,
                    target.getX(), target.getY(0.6), target.getZ(),
                    5, 0.18, 0.25, 0.18, 0.02);
        }
    }

    public static void clearAll() {
    }
}
