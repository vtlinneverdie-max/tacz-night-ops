package io.github.tacz.nightops.network;

import io.github.tacz.nightops.common.FlashlightServerHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2STriggerStrobePacket {
    public C2STriggerStrobePacket() {
    }

    public static void encode(C2STriggerStrobePacket msg, FriendlyByteBuf buf) {
    }

    public static C2STriggerStrobePacket decode(FriendlyByteBuf buf) {
        return new C2STriggerStrobePacket();
    }

    public static void handle(C2STriggerStrobePacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender != null) {
                FlashlightServerHandler.triggerStrobeBurst(sender);
            }
        });
        ctx.setPacketHandled(true);
    }
}
