package io.github.tacz.nightops.common;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Manages temporary invisible vanilla LightBlocks for both the tactical flashlight beam
 * and brief fluorescent bullet impact illumination, ensuring zero lingering ghost lights.
 */
public final class DynamicLightManager {
    private static final Map<ResourceKey<Level>, Map<BlockPos, Long>> ACTIVE_LIGHTS = new HashMap<>();

    private DynamicLightManager() {
    }

    public static void placeTemporaryLight(ServerLevel level, BlockPos pos, int lightLevel, int durationTicks) {
        if (lightLevel <= 0 || durationTicks <= 0 || !level.isLoaded(pos)) {
            return;
        }
        BlockState current = level.getBlockState(pos);
        boolean canReplace = current.is(Blocks.AIR) || current.is(Blocks.CAVE_AIR) || current.is(Blocks.LIGHT);
        if (!canReplace) {
            return;
        }

        int clamped = Math.max(1, Math.min(15, lightLevel));
        if (current.is(Blocks.LIGHT)) {
            int existingLevel = current.getValue(LightBlock.LEVEL);
            if (existingLevel < clamped) {
                level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, clamped), 2);
            }
        } else {
            level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, clamped), 2);
        }

        long expireAt = level.getGameTime() + durationTicks;
        Map<BlockPos, Long> dimMap = ACTIVE_LIGHTS.computeIfAbsent(level.dimension(), k -> new HashMap<>());
        BlockPos immutable = pos.immutable();
        Long prevExpire = dimMap.get(immutable);
        if (prevExpire == null || expireAt > prevExpire) {
            dimMap.put(immutable, expireAt);
        }
    }

    public static void illuminateBeam(ServerLevel level, Vec3 eyePos, Vec3 lookVec, double maxRange, int peakLight, int durationTicks) {
        Vec3 endPos = eyePos.add(lookVec.scale(maxRange));
        BlockHitResult hit = level.clip(new ClipContext(
                eyePos, endPos, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, null));

        double actualDist = hit.getType() == HitResult.Type.MISS
                ? maxRange
                : Math.max(0.5, eyePos.distanceTo(hit.getLocation()) - 0.35);

        // Place tapered invisible light nodes along the flashlight ray
        for (double d = 1.5; d <= actualDist; d += 3.0) {
            Vec3 sample = eyePos.add(lookVec.scale(d));
            double ratio = 1.0 - (d / (maxRange + 4.0));
            int light = Math.max(8, (int) Math.round(peakLight * ratio));
            placeTemporaryLight(level, BlockPos.containing(sample), light, durationTicks);
        }

        // Extra bright spot right in front of the block hit surface
        if (hit.getType() == HitResult.Type.BLOCK) {
            Vec3 beforeWall = hit.getLocation().subtract(lookVec.scale(0.45));
            int spotLight = Math.max(10, peakLight - 1);
            placeTemporaryLight(level, BlockPos.containing(beforeWall), spotLight, durationTicks);
        }
    }

    public static void tickLevel(ServerLevel level) {
        Map<BlockPos, Long> dimMap = ACTIVE_LIGHTS.get(level.dimension());
        if (dimMap == null || dimMap.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        Iterator<Map.Entry<BlockPos, Long>> it = dimMap.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, Long> entry = it.next();
            if (now >= entry.getValue()) {
                BlockPos pos = entry.getKey();
                if (level.isLoaded(pos) && level.getBlockState(pos).is(Blocks.LIGHT)) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                }
                it.remove();
            }
        }
    }

    public static void cleanupAll(MinecraftServer server) {
        for (Map.Entry<ResourceKey<Level>, Map<BlockPos, Long>> dimEntry : ACTIVE_LIGHTS.entrySet()) {
            ServerLevel level = server.getLevel(dimEntry.getKey());
            if (level == null) {
                continue;
            }
            for (BlockPos pos : dimEntry.getValue().keySet()) {
                if (level.isLoaded(pos) && level.getBlockState(pos).is(Blocks.LIGHT)) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        ACTIVE_LIGHTS.clear();
    }
}
