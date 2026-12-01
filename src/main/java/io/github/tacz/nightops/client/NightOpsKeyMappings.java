package io.github.tacz.nightops.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.tacz.nightops.TaczNightOps;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = TaczNightOps.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NightOpsKeyMappings {
    public static final String CATEGORY = "key.categories.tacz_nightops";

    public static final KeyMapping KEY_TOGGLE_LIGHT = new KeyMapping(
            "key.tacz_nightops.toggle_light",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            CATEGORY
    );

    public static final KeyMapping KEY_TRIGGER_STROBE = new KeyMapping(
            "key.tacz_nightops.trigger_strobe",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            CATEGORY
    );

    private NightOpsKeyMappings() {
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY_TOGGLE_LIGHT);
        event.register(KEY_TRIGGER_STROBE);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "tactical_status", NightOpsHudOverlay.STATUS_OVERLAY);
        event.registerAboveAll("strobe_glare", NightOpsHudOverlay.STROBE_GLARE_OVERLAY);
    }
}
