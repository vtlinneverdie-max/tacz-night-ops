package io.github.tacz.nightops.network;

import io.github.tacz.nightops.common.FlashlightServerHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SToggleLightPacket {
    public C2SToggleLightPacket() {
    }

    public static void encode(C2SToggleLightPacket msg, FriendlyByteBuf buf) {
    }

    public static C2SToggleLightPacket decode(FriendlyByteBuf buf) {
        return new C2SToggleLightPacket();
    }

    public static void handle(C2SToggleLightPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender != null) {
                FlashlightServerHandler.toggleSteadyLight(sender);
            }
        });
        ctx.setPacketHandled(true);
    }
}
