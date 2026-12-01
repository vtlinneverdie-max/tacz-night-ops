package io.github.tacz.nightops.util;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import io.github.tacz.nightops.TaczNightOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

public final class AttachmentHelper {
    public static final ResourceLocation TACTICAL_FLASHLIGHT_ID =
            new ResourceLocation(TaczNightOps.MOD_ID, "tactical_flashlight");
    public static final ResourceLocation STROBE_FLASHLIGHT_ID =
            new ResourceLocation(TaczNightOps.MOD_ID, "strobe_flashlight");

    public static final ResourceLocation GLOW_TRACER_CYAN_ID =
            new ResourceLocation(TaczNightOps.MOD_ID, "ammo_mod_glow_tracer");
    public static final ResourceLocation GLOW_TRACER_YELLOW_ID =
            new ResourceLocation(TaczNightOps.MOD_ID, "ammo_mod_glow_tracer_yellow");
    public static final ResourceLocation GLOW_TRACER_RED_ID =
            new ResourceLocation(TaczNightOps.MOD_ID, "ammo_mod_glow_tracer_red");

    public static final String NBT_STEADY_LIGHT_ON = "tacz_nightops_light_on";
    public static final String NBT_STROBE_ACTIVE = "tacz_nightops_strobing";
    public static final String BULLET_TAG_TRACER_VARIANT = "tacz_nightops:tracer_variant";

    public enum TracerVariant {
        NONE(0, null,
                new int[]{0, 0, 0, 0},
                new Vector3f(0f, 0f, 0f),
                new int[]{0, 0, 0}, new int[]{0, 0, 0}, new int[]{0, 0, 0},
                0xFFFFFF, ""),
        CYAN(1, GLOW_TRACER_CYAN_ID,
                new int[]{55, 255, 195, 255},
                new Vector3f(0.20f, 1.0f, 0.76f),
                new int[]{30, 255, 180}, new int[]{85, 255, 210}, new int[]{225, 255, 245},
                0x38FFBA, "hud.tacz_nightops.glow_tracer_cyan"),
        YELLOW(2, GLOW_TRACER_YELLOW_ID,
                new int[]{255, 238, 45, 255},
                new Vector3f(1.0f, 0.92f, 0.18f),
                new int[]{255, 200, 20}, new int[]{255, 238, 75}, new int[]{255, 255, 215},
                0xFFEE44, "hud.tacz_nightops.glow_tracer_yellow"),
        RED(3, GLOW_TRACER_RED_ID,
                new int[]{255, 38, 65, 255},
                new Vector3f(1.0f, 0.16f, 0.25f),
                new int[]{255, 25, 50}, new int[]{255, 85, 105}, new int[]{255, 220, 225},
                0xFF4860, "hud.tacz_nightops.glow_tracer_red");

        public final int id;
        public final ResourceLocation attachmentId;
        public final int[] tracerRgba;
        public final Vector3f dustColor;
        public final int[] holeOuterRgb;
        public final int[] holeMidRgb;
        public final int[] holeCoreRgb;
        public final int hudColor;
        public final String hudTranslationKey;

        TracerVariant(int id, ResourceLocation attachmentId, int[] tracerRgba, Vector3f dustColor,
                      int[] holeOuterRgb, int[] holeMidRgb, int[] holeCoreRgb,
                      int hudColor, String hudTranslationKey) {
            this.id = id;
            this.attachmentId = attachmentId;
            this.tracerRgba = tracerRgba;
            this.dustColor = dustColor;
            this.holeOuterRgb = holeOuterRgb;
            this.holeMidRgb = holeMidRgb;
            this.holeCoreRgb = holeCoreRgb;
            this.hudColor = hudColor;
            this.hudTranslationKey = hudTranslationKey;
        }

        public static TracerVariant byId(int id) {
            return switch (id) {
                case 1 -> CYAN;
                case 2 -> YELLOW;
                case 3 -> RED;
                default -> NONE;
            };
        }

        public static TracerVariant byAttachmentId(ResourceLocation loc) {
            if (loc == null) {
                return NONE;
            }
            if (GLOW_TRACER_CYAN_ID.equals(loc)) {
                return CYAN;
            }
            if (GLOW_TRACER_YELLOW_ID.equals(loc)) {
                return YELLOW;
            }
            if (GLOW_TRACER_RED_ID.equals(loc)) {
                return RED;
            }
            return NONE;
        }
    }

    private AttachmentHelper() {
    }

    private static ResourceLocation getEquippedLaserId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        IGun iGun = IGun.getIGunOrNull(stack);
        if (iGun == null) {
            return null;
        }
        ResourceLocation id = iGun.getAttachmentId(stack, AttachmentType.LASER);
        if (id != null && !"tacz:empty".equals(id.toString())) {
            return id;
        }
        return iGun.getBuiltInAttachmentId(stack, AttachmentType.LASER);
    }

    public static boolean hasAnyFlashlight(LivingEntity entity) {
        return entity != null && hasAnyFlashlight(entity.getMainHandItem());
    }

    public static boolean hasAnyFlashlight(ItemStack stack) {
        ResourceLocation id = getEquippedLaserId(stack);
        return STROBE_FLASHLIGHT_ID.equals(id) || TACTICAL_FLASHLIGHT_ID.equals(id);
    }

    public static boolean hasStrobeFlashlight(LivingEntity entity) {
        return entity != null && hasStrobeFlashlight(entity.getMainHandItem());
    }

    public static boolean hasStrobeFlashlight(ItemStack stack) {
        return STROBE_FLASHLIGHT_ID.equals(getEquippedLaserId(stack));
    }

    public static TracerVariant getGlowTracerVariant(LivingEntity entity) {
        if (entity == null) {
            return TracerVariant.NONE;
        }
        return getGlowTracerVariant(entity.getMainHandItem());
    }

    public static TracerVariant getGlowTracerVariant(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return TracerVariant.NONE;
        }
        IGun iGun = IGun.getIGunOrNull(stack);
        if (iGun == null) {
            return TracerVariant.NONE;
        }
        TracerVariant v = TracerVariant.byAttachmentId(iGun.getAttachmentId(stack, AttachmentType.EXTENDED_MAG));
        if (v != TracerVariant.NONE) {
            return v;
        }
        return TracerVariant.byAttachmentId(iGun.getBuiltInAttachmentId(stack, AttachmentType.EXTENDED_MAG));
    }

    public static boolean isSteadyLightOn(ItemStack gunStack) {
        if (!hasAnyFlashlight(gunStack)) {
            return false;
        }
        CompoundTag tag = gunStack.getTag();
        return tag != null && tag.getBoolean(NBT_STEADY_LIGHT_ON);
    }

    public static void setSteadyLightOn(ItemStack gunStack, boolean on) {
        if (gunStack == null || gunStack.isEmpty()) {
            return;
        }
        gunStack.getOrCreateTag().putBoolean(NBT_STEADY_LIGHT_ON, on);
    }

    public static boolean isGunStrobing(ItemStack gunStack) {
        if (!hasStrobeFlashlight(gunStack)) {
            return false;
        }
        CompoundTag tag = gunStack.getTag();
        return tag != null && tag.getBoolean(NBT_STROBE_ACTIVE);
    }

    public static void setGunStrobing(ItemStack gunStack, boolean strobing) {
        if (gunStack == null || gunStack.isEmpty()) {
            return;
        }
        if (strobing) {
            gunStack.getOrCreateTag().putBoolean(NBT_STROBE_ACTIVE, true);
        } else if (gunStack.hasTag()) {
            gunStack.getTag().remove(NBT_STROBE_ACTIVE);
        }
    }
}
