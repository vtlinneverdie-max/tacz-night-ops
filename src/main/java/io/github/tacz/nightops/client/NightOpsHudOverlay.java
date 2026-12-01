package io.github.tacz.nightops.client;

import io.github.tacz.nightops.config.NightOpsConfig;
import io.github.tacz.nightops.util.AttachmentHelper;
import io.github.tacz.nightops.util.AttachmentHelper.TracerVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class NightOpsHudOverlay {
    private NightOpsHudOverlay() {
    }

    public static final IGuiOverlay STATUS_OVERLAY = (ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) -> {
        if (!NightOpsConfig.CLIENT.showHudIndicator.get()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || player.isSpectator()) {
            return;
        }

        ItemStack mainHand = player.getMainHandItem();
        boolean hasAnyFlashlight = AttachmentHelper.hasAnyFlashlight(mainHand);
        boolean hasStrobeFlashlight = AttachmentHelper.hasStrobeFlashlight(mainHand);
        TracerVariant tracerVariant = AttachmentHelper.getGlowTracerVariant(mainHand);
        if (!hasAnyFlashlight && tracerVariant == TracerVariant.NONE) {
            return;
        }

        Font font = mc.font;
        int x = 12;
        int y = height - 48;

        if (hasAnyFlashlight) {
            boolean lightOn = AttachmentHelper.isSteadyLightOn(mainHand);
            Component lightLine = Component.translatable(
                    lightOn ? "hud.tacz_nightops.light_on" : "hud.tacz_nightops.light_off",
                    NightOpsKeyMappings.KEY_TOGGLE_LIGHT.getTranslatedKeyMessage());
            int lightColor = lightOn ? 0xFFF7A8 : 0x9AA4B2;
            graphics.drawString(font, lightLine, x, y, lightColor, true);
            y += 11;

            if (hasStrobeFlashlight) {
                boolean strobing = NightOpsClientState.isEntityStrobing(player.getId());
                int cooldownTicks = NightOpsClientState.getLocalCooldownTicks();

                Component strobeLine;
                int strobeColor;
                if (strobing) {
                    int remainTicks = NightOpsClientState.getEntityStrobeTicks(player.getId());
                    String secs = String.format("%.1fs", remainTicks / 20.0f);
                    strobeLine = Component.translatable("hud.tacz_nightops.strobe_active", secs);
                    strobeColor = ((System.currentTimeMillis() / 70L) % 2L == 0L) ? 0x66FFFF : 0xFFFFFF;
                } else if (cooldownTicks > 0) {
                    String secs = String.format("%.1fs", cooldownTicks / 20.0f);
                    strobeLine = Component.translatable("hud.tacz_nightops.strobe_cooldown", secs);
                    strobeColor = 0xFF8866;
                } else {
                    strobeLine = Component.translatable("hud.tacz_nightops.strobe_ready",
                            NightOpsKeyMappings.KEY_TRIGGER_STROBE.getTranslatedKeyMessage());
                    strobeColor = 0x55FFAA;
                }
                graphics.drawString(font, strobeLine, x, y, strobeColor, true);

                if (cooldownTicks > 0) {
                    float progress = NightOpsClientState.getLocalCooldownProgress();
                    int barW = 72;
                    int filled = Math.round(barW * (1.0f - progress));
                    graphics.fill(x, y + 10, x + barW, y + 12, 0x66000000);
                    graphics.fill(x, y + 10, x + filled, y + 12, 0xCCFF8866);
                    y += 4;
                }
                y += 11;
            }
        }

        if (tracerVariant != TracerVariant.NONE) {
            Component tracerLine = Component.translatable(tracerVariant.hudTranslationKey);
            graphics.drawString(font, tracerLine, x, y, tracerVariant.hudColor, true);
        }
    };

    public static final IGuiOverlay STROBE_GLARE_OVERLAY = (ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) -> {
        float alpha = NightOpsClientState.getCurrentGlareAlpha(partialTick);
        if (alpha <= 0.005f) {
            return;
        }
        int a = Math.min(255, Math.max(0, Math.round(alpha * 255.0f)));
        boolean tintFrame = ((System.currentTimeMillis() / 50L) % 2L == 0L);
        int rgb = tintFrame ? 0xF5FFFF : 0xFFFFFF;
        int argb = (a << 24) | rgb;
        graphics.fill(0, 0, width, height, argb);
    };
}
