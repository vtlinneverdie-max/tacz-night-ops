package io.github.tacz.nightops.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class NightOpsConfig {
    public static final ForgeConfigSpec COMMON_SPEC;
    public static final Common COMMON;

    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final Client CLIENT;

    static {
        ForgeConfigSpec.Builder commonBuilder = new ForgeConfigSpec.Builder();
        COMMON = new Common(commonBuilder);
        COMMON_SPEC = commonBuilder.build();

        ForgeConfigSpec.Builder clientBuilder = new ForgeConfigSpec.Builder();
        CLIENT = new Client(clientBuilder);
        CLIENT_SPEC = clientBuilder.build();
    }

    public static final class Common {
        public final ForgeConfigSpec.IntValue flashlightRange;
        public final ForgeConfigSpec.DoubleValue strobeRange;
        public final ForgeConfigSpec.DoubleValue strobeConeDegrees;
        public final ForgeConfigSpec.IntValue strobeDurationTicks;
        public final ForgeConfigSpec.IntValue strobeCooldownTicks;
        public final ForgeConfigSpec.IntValue strobeBlindTicks;
        public final ForgeConfigSpec.IntValue glowTracerMarkTicks;
        public final ForgeConfigSpec.IntValue glowTracerImpactLightTicks;

        private Common(ForgeConfigSpec.Builder builder) {
            builder.push("strobe_flashlight");
            flashlightRange = builder
                    .comment("Maximum block illumination distance for the steady tactical flashlight.")
                    .defineInRange("flashlightRange", 18, 6, 36);
            strobeRange = builder
                    .comment("Maximum effective blinding range (in blocks) of the high-frequency strobe burst.")
                    .defineInRange("strobeRange", 14.0, 4.0, 32.0);
            strobeConeDegrees = builder
                    .comment("Half-angle (in degrees) of the forward strobe blinding cone.")
                    .defineInRange("strobeConeDegrees", 38.0, 10.0, 80.0);
            strobeDurationTicks = builder
                    .comment("Duration of an active strobe burst in ticks (20 ticks = 1 second).")
                    .defineInRange("strobeDurationTicks", 60, 20, 200);
            strobeCooldownTicks = builder
                    .comment("Cooldown after triggering a strobe burst in ticks (20 ticks = 1 second).")
                    .defineInRange("strobeCooldownTicks", 160, 20, 1200);
            strobeBlindTicks = builder
                    .comment("Duration of blindness/stun applied to targets facing the strobe (in ticks).")
                    .defineInRange("strobeBlindTicks", 70, 20, 300);
            builder.pop();

            builder.push("glow_tracer");
            glowTracerMarkTicks = builder
                    .comment("Duration of the fluorescent Glowing outline applied on bullet hit (in ticks).")
                    .defineInRange("glowTracerMarkTicks", 120, 20, 600);
            glowTracerImpactLightTicks = builder
                    .comment("Duration of temporary dim fluorescent light placed at bullet block impact (in ticks, 0 to disable).")
                    .defineInRange("glowTracerImpactLightTicks", 50, 0, 200);
            builder.pop();
        }
    }

    public static final class Client {
        public final ForgeConfigSpec.BooleanValue showHudIndicator;
        public final ForgeConfigSpec.BooleanValue renderVolumetricBeam;

        private Client(ForgeConfigSpec.Builder builder) {
            builder.push("visuals");
            showHudIndicator = builder
                    .comment("Show tactical light / strobe status HUD indicator when holding an equipped weapon.")
                    .define("showHudIndicator", true);
            renderVolumetricBeam = builder
                    .comment("Render translucent volumetric flashlight and strobe cone beam.")
                    .define("renderVolumetricBeam", true);
            builder.pop();
        }
    }

    private NightOpsConfig() {
    }
}
