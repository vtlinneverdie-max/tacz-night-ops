package io.github.tacz.nightops;

import io.github.tacz.nightops.common.DynamicLightManager;
import io.github.tacz.nightops.common.FlashlightServerHandler;
import io.github.tacz.nightops.common.GlowTracerHandler;
import io.github.tacz.nightops.config.NightOpsConfig;
import io.github.tacz.nightops.network.NightOpsNetwork;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(TaczNightOps.MOD_ID)
public class TaczNightOps {
    public static final String MOD_ID = "tacz_nightops";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public TaczNightOps() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::onCommonSetup);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, NightOpsConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, NightOpsConfig.CLIENT_SPEC);

        MinecraftForge.EVENT_BUS.register(FlashlightServerHandler.class);
        MinecraftForge.EVENT_BUS.register(GlowTracerHandler.class);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopping);
    }

    private void onCommonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(NightOpsNetwork::register);
        LOGGER.info("TaCZ: Night Ops initialized (Strobe Tactical Flashlight & Fluorescent Glow Tracer ready).");
    }

    private void onServerStopping(final ServerStoppingEvent event) {
        DynamicLightManager.cleanupAll(event.getServer());
        FlashlightServerHandler.clearAll();
        GlowTracerHandler.clearAll();
    }
}
