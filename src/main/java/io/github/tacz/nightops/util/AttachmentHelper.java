package io.github.tacz.nightops.util;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import io.github.tacz.nightops.TaczNightOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class AttachmentHelper {
    public static final ResourceLocation STROBE_FLASHLIGHT_ID =
            new ResourceLocation(TaczNightOps.MOD_ID, "strobe_flashlight");
    public static final ResourceLocation GLOW_TRACER_ID =
            new ResourceLocation(TaczNightOps.MOD_ID, "ammo_mod_glow_tracer");

    public static final String NBT_STEADY_LIGHT_ON = "tacz_nightops_light_on";
    public static final String NBT_STROBE_ACTIVE = "tacz_nightops_strobing";
    public static final String BULLET_TAG_GLOW_TRACER = "tacz_nightops:glow_tracer";

    private AttachmentHelper() {
    }

    public static boolean hasStrobeFlashlight(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        return hasStrobeFlashlight(entity.getMainHandItem());
    }

    public static boolean hasStrobeFlashlight(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        IGun iGun = IGun.getIGunOrNull(stack);
        if (iGun == null) {
            return false;
        }
        ResourceLocation laserId = iGun.getAttachmentId(stack, AttachmentType.LASER);
        if (STROBE_FLASHLIGHT_ID.equals(laserId)) {
            return true;
        }
        ResourceLocation builtInId = iGun.getBuiltInAttachmentId(stack, AttachmentType.LASER);
        return STROBE_FLASHLIGHT_ID.equals(builtInId);
    }

    public static boolean hasGlowTracer(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        return hasGlowTracer(entity.getMainHandItem());
    }

    public static boolean hasGlowTracer(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        IGun iGun = IGun.getIGunOrNull(stack);
        if (iGun == null) {
            return false;
        }
        ResourceLocation magId = iGun.getAttachmentId(stack, AttachmentType.EXTENDED_MAG);
        if (GLOW_TRACER_ID.equals(magId)) {
            return true;
        }
        ResourceLocation builtInId = iGun.getBuiltInAttachmentId(stack, AttachmentType.EXTENDED_MAG);
        return GLOW_TRACER_ID.equals(builtInId);
    }

    public static boolean isSteadyLightOn(ItemStack gunStack) {
        if (!hasStrobeFlashlight(gunStack)) {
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
