package io.github.tacz.nightops.network;

import io.github.tacz.nightops.client.NightOpsClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CStrobeGlarePacket {
    private final int durationTicks;
    private final float intensity;

    public S2CStrobeGlarePacket(int durationTicks, float intensity) {
        this.durationTicks = durationTicks;
        this.intensity = intensity;
    }

    public static void encode(S2CStrobeGlarePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.durationTicks);
        buf.writeFloat(msg.intensity);
    }

    public static S2CStrobeGlarePacket decode(FriendlyByteBuf buf) {
        return new S2CStrobeGlarePacket(buf.readVarInt(), buf.readFloat());
    }

    public static void handle(S2CStrobeGlarePacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> NightOpsClientState.triggerScreenGlare(msg.durationTicks, msg.intensity)));
        ctx.setPacketHandled(true);
    }
}
