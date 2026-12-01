package io.github.tacz.nightops.common;

import io.github.tacz.nightops.config.NightOpsConfig;
import io.github.tacz.nightops.network.NightOpsNetwork;
import io.github.tacz.nightops.network.S2CStrobeGlarePacket;
import io.github.tacz.nightops.network.S2CStrobeStatePacket;
import io.github.tacz.nightops.util.AttachmentHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class FlashlightServerHandler {
    private static final Map<UUID, Integer> ACTIVE_STROBE_TICKS = new HashMap<>();
    private static final Map<UUID, Integer> STROBE_COOLDOWN_TICKS = new HashMap<>();

    private FlashlightServerHandler() {
    }

    public static void toggleSteadyLight(ServerPlayer player) {
        ItemStack gunStack = player.getMainHandItem();
        if (!AttachmentHelper.hasStrobeFlashlight(gunStack)) {
            return;
        }
        boolean nextState = !AttachmentHelper.isSteadyLightOn(gunStack);
        AttachmentHelper.setSteadyLightOn(gunStack, nextState);

        float pitch = nextState ? 1.35f : 1.05f;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.55f, pitch);
    }

    public static void triggerStrobeBurst(ServerPlayer player) {
        ItemStack gunStack = player.getMainHandItem();
        if (!AttachmentHelper.hasStrobeFlashlight(gunStack)) {
            return;
        }
        UUID uuid = player.getUUID();
        int cd = STROBE_COOLDOWN_TICKS.getOrDefault(uuid, 0);
        if (cd > 0 || ACTIVE_STROBE_TICKS.getOrDefault(uuid, 0) > 0) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.4f, 1.6f);
            return;
        }

        int duration = NightOpsConfig.COMMON.strobeDurationTicks.get();
        int cooldown = NightOpsConfig.COMMON.strobeCooldownTicks.get();
        ACTIVE_STROBE_TICKS.put(uuid, duration);
        AttachmentHelper.setGunStrobing(gunStack, true);

        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.45f, 2.0f);

        NightOpsNetwork.sendToTrackingAndSelf(player,
                new S2CStrobeStatePacket(player.getId(), duration, cooldown));
    }

    private static void clearPlayerInventoryStrobeTag(ServerPlayer player) {
        AttachmentHelper.setGunStrobing(player.getMainHandItem(), false);
        AttachmentHelper.setGunStrobing(player.getOffhandItem(), false);
        for (ItemStack invStack : player.getInventory().items) {
            if (AttachmentHelper.isGunStrobing(invStack)) {
                AttachmentHelper.setGunStrobing(invStack, false);
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel serverLevel)) {
            return;
        }
        DynamicLightManager.tickLevel(serverLevel);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        UUID uuid = player.getUUID();
        boolean holdingFlashlightGun = AttachmentHelper.hasStrobeFlashlight(player);

        // Tick cooldown timer
        int cd = STROBE_COOLDOWN_TICKS.getOrDefault(uuid, 0);
        if (cd > 0) {
            cd--;
            if (cd <= 0) {
                STROBE_COOLDOWN_TICKS.remove(uuid);
            } else {
                STROBE_COOLDOWN_TICKS.put(uuid, cd);
            }
        }

        // Tick active strobe burst
        int strobeRemaining = ACTIVE_STROBE_TICKS.getOrDefault(uuid, 0);
        if (strobeRemaining > 0) {
            if (!holdingFlashlightGun || player.isSpectator()) {
                ACTIVE_STROBE_TICKS.remove(uuid);
                clearPlayerInventoryStrobeTag(player);
                int fullCd = NightOpsConfig.COMMON.strobeCooldownTicks.get();
                STROBE_COOLDOWN_TICKS.put(uuid, fullCd);
                NightOpsNetwork.sendToTrackingAndSelf(player,
                        new S2CStrobeStatePacket(player.getId(), 0, fullCd));
                return;
            }

            strobeRemaining--;
            if (strobeRemaining <= 0) {
                ACTIVE_STROBE_TICKS.remove(uuid);
                clearPlayerInventoryStrobeTag(player);
                int fullCd = NightOpsConfig.COMMON.strobeCooldownTicks.get();
                STROBE_COOLDOWN_TICKS.put(uuid, fullCd);
                NightOpsNetwork.sendToTrackingAndSelf(player,
                        new S2CStrobeStatePacket(player.getId(), 0, fullCd));
            } else {
                ACTIVE_STROBE_TICKS.put(uuid, strobeRemaining);
                AttachmentHelper.setGunStrobing(player.getMainHandItem(), true);
            }

            // Pulse sound & directional blinding check every 3 ticks during the 1.5s burst
            if (strobeRemaining % 3 == 0) {
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 0.35f, 2.0f);

                applyStrobeConeBlinding(serverLevel, player, player.getEyePosition(), player.getLookAngle());
            }
        } else if (holdingFlashlightGun && AttachmentHelper.isGunStrobing(player.getMainHandItem())) {
            AttachmentHelper.setGunStrobing(player.getMainHandItem(), false);
        }
    }

    private static void applyStrobeConeBlinding(ServerLevel level, ServerPlayer shooter, Vec3 shooterEye, Vec3 shooterLook) {
        double maxRange = NightOpsConfig.COMMON.strobeRange.get();
        double halfConeRad = Math.toRadians(NightOpsConfig.COMMON.strobeConeDegrees.get());
        double minConeDot = Math.cos(halfConeRad);
        int blindTicks = NightOpsConfig.COMMON.strobeBlindTicks.get();

        AABB searchBox = shooter.getBoundingBox().expandTowards(shooterLook.scale(maxRange)).inflate(maxRange * 0.65);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, searchBox,
                target -> target != shooter && target.isAlive() && !target.isSpectator());

        for (LivingEntity target : candidates) {
            Vec3 targetEye = target.getEyePosition();
            Vec3 toTarget = targetEye.subtract(shooterEye);
            double dist = toTarget.length();
            if (dist < 0.25 || dist > maxRange) {
                continue;
            }

            Vec3 dirToTarget = toTarget.scale(1.0 / dist);
            // 1. Target must lie inside the forward flashlight cone
            double coneDot = shooterLook.dot(dirToTarget);
            if (coneDot < minConeDot) {
                continue;
            }

            // 2. Target must be facing toward the shooter's strobe light (within ~75 degrees)
            Vec3 targetLook = target.getLookAngle().normalize();
            Vec3 dirToShooter = dirToTarget.scale(-1.0);
            double facingDot = targetLook.dot(dirToShooter);
            if (facingDot < 0.25) {
                continue;
            }

            // 3. Clear visual line-of-sight check
            BlockHitResult losHit = level.clip(new ClipContext(
                    shooterEye, targetEye, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, shooter));
            if (losHit.getType() != HitResult.Type.MISS
                    && losHit.getLocation().distanceToSqr(targetEye) > 1.2) {
                continue;
            }

            // Distance & angle falloff (halved duration: 15..35 ticks = 0.75s..1.75s)
            float distFactor = (float) Math.max(0.42, 1.0 - (dist / (maxRange + 2.0)));
            float angleFactor = (float) Math.min(1.0, (facingDot - 0.2) / 0.6);
            int effectiveBlindTicks = Math.max(15, Math.round(blindTicks * distFactor));

            if (target instanceof Mob mob) {
                mob.setTarget(null);
                mob.setLastHurtByMob(null);
                mob.getNavigation().stop();
                if (mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) {
                    mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                }

                mob.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, effectiveBlindTicks, 0, false, true));
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, effectiveBlindTicks, 2, false, true));
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, effectiveBlindTicks, 0, false, false));

                level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        targetEye.x, targetEye.y + 0.15, targetEye.z,
                        5, 0.2, 0.15, 0.2, 0.03);
            } else if (target instanceof ServerPlayer targetPlayer) {
                targetPlayer.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, effectiveBlindTicks, 0, false, false, true));
                float glareIntensity = Math.min(1.0f, 0.55f + 0.45f * distFactor * angleFactor);
                NightOpsNetwork.sendToPlayer(targetPlayer, new S2CStrobeGlarePacket(effectiveBlindTicks, glareIntensity));
            } else {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, effectiveBlindTicks, 0, false, true));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, effectiveBlindTicks, 1, false, true));
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            clearPlayerInventoryStrobeTag(sp);
        }
        UUID uuid = event.getEntity().getUUID();
        ACTIVE_STROBE_TICKS.remove(uuid);
        STROBE_COOLDOWN_TICKS.remove(uuid);
    }

    public static void clearAll() {
        ACTIVE_STROBE_TICKS.clear();
        STROBE_COOLDOWN_TICKS.clear();
    }
}
