package io.github.tacz.nightops.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure client-side runtime state synced from server packets (free of client-only Minecraft imports
 * so packet classes remain safe to verify on dedicated servers).
 */
public final class NightOpsClientState {
    public static final int MAX_GLOW_HOLES = 256;
    public static final int GLOW_HOLE_LIFETIME_TICKS = 220;

    public static final class GlowHole {
        public final double x;
        public final double y;
        public final double z;
        public final Direction face;
        public final BlockPos blockPos;
        public final byte variantId;
        public int ageTicks;

        public GlowHole(double x, double y, double z, Direction face, BlockPos blockPos, byte variantId) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.face = face;
            this.blockPos = blockPos.immutable();
            this.variantId = variantId;
            this.ageTicks = 0;
        }
    }

    private static final Map<Integer, Integer> ENTITY_STROBE_TICKS = new ConcurrentHashMap<>();
    private static final Deque<GlowHole> GLOW_BULLET_HOLES = new ArrayDeque<>();

    private static int localPlayerEntityId = -1;
    private static int localCooldownTicks = 0;
    private static int localMaxCooldownTicks = 160;

    private static int glareTicksRemaining = 0;
    private static int glareTotalTicks = 1;
    private static float glarePeakIntensity = 0.0f;

    private NightOpsClientState() {
    }

    public static void setLocalPlayerEntityId(int entityId) {
        localPlayerEntityId = entityId;
    }

    public static void handleStrobeState(int entityId, int activeStrobeTicks, int cooldownTicks) {
        if (activeStrobeTicks > 0) {
            ENTITY_STROBE_TICKS.put(entityId, activeStrobeTicks);
        } else {
            ENTITY_STROBE_TICKS.remove(entityId);
        }

        if (entityId == localPlayerEntityId && activeStrobeTicks == 0 && cooldownTicks > 0) {
            localCooldownTicks = cooldownTicks;
            localMaxCooldownTicks = Math.max(1, cooldownTicks);
        } else if (entityId == localPlayerEntityId && activeStrobeTicks > 0) {
            localCooldownTicks = 0;
            localMaxCooldownTicks = Math.max(1, cooldownTicks);
        }
    }

    public static void triggerScreenGlare(int durationTicks, float intensity) {
        if (durationTicks <= 0) {
            return;
        }
        glareTotalTicks = Math.max(glareTotalTicks, durationTicks);
        glareTicksRemaining = Math.max(glareTicksRemaining, durationTicks);
        glarePeakIntensity = Math.max(glarePeakIntensity, Math.min(1.0f, intensity));
    }

    public static synchronized void addGlowBulletHole(double x, double y, double z, Direction face, BlockPos blockPos, byte variantId) {
        while (GLOW_BULLET_HOLES.size() >= MAX_GLOW_HOLES) {
            GLOW_BULLET_HOLES.pollFirst();
        }
        GLOW_BULLET_HOLES.addLast(new GlowHole(x, y, msgZ(z), face, blockPos, variantId));
    }

    private static double msgZ(double z) {
        return z;
    }

    public static synchronized Deque<GlowHole> getGlowBulletHoles() {
        return GLOW_BULLET_HOLES;
    }

    public static void clientTick() {
        ENTITY_STROBE_TICKS.replaceAll((id, ticks) -> ticks - 1);
        ENTITY_STROBE_TICKS.entrySet().removeIf(e -> e.getValue() <= 0);

        if (localCooldownTicks > 0) {
            localCooldownTicks--;
        }

        if (glareTicksRemaining > 0) {
            glareTicksRemaining--;
            if (glareTicksRemaining <= 0) {
                glarePeakIntensity = 0.0f;
                glareTotalTicks = 1;
            }
        }

        synchronized (NightOpsClientState.class) {
            Iterator<GlowHole> it = GLOW_BULLET_HOLES.iterator();
            while (it.hasNext()) {
                GlowHole hole = it.next();
                hole.ageTicks++;
                if (hole.ageTicks >= GLOW_HOLE_LIFETIME_TICKS) {
                    it.remove();
                }
            }
        }
    }

    public static boolean isEntityStrobing(int entityId) {
        return ENTITY_STROBE_TICKS.getOrDefault(entityId, 0) > 0;
    }

    public static int getEntityStrobeTicks(int entityId) {
        return ENTITY_STROBE_TICKS.getOrDefault(entityId, 0);
    }

    public static int getLocalCooldownTicks() {
        return localCooldownTicks;
    }

    public static float getLocalCooldownProgress() {
        if (localCooldownTicks <= 0) {
            return 0.0f;
        }
        return Math.min(1.0f, (float) localCooldownTicks / (float) localMaxCooldownTicks);
    }

    public static float getCurrentGlareAlpha(float partialTick) {
        if (glareTicksRemaining <= 0 || glarePeakIntensity <= 0.0f) {
            return 0.0f;
        }
        float remaining = Math.max(0.0f, glareTicksRemaining - partialTick);
        float normalized = Math.min(1.0f, remaining / (float) Math.max(1, glareTotalTicks));
        float pulse = normalized > 0.45f
                ? (0.82f + 0.18f * (float) Math.sin(remaining * 2.4f))
                : 1.0f;
        return Math.min(0.96f, glarePeakIntensity * (float) Math.pow(normalized, 0.65) * pulse);
    }

    public static synchronized void reset() {
        ENTITY_STROBE_TICKS.clear();
        GLOW_BULLET_HOLES.clear();
        localCooldownTicks = 0;
        glareTicksRemaining = 0;
        glarePeakIntensity = 0.0f;
    }
}
