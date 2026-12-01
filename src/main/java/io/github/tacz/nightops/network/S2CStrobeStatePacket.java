package io.github.tacz.nightops.network;

import io.github.tacz.nightops.client.NightOpsClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CStrobeStatePacket {
    private final int entityId;
    private final int activeStrobeTicks;
    private final int cooldownTicks;

    public S2CStrobeStatePacket(int entityId, int activeStrobeTicks, int cooldownTicks) {
        this.entityId = entityId;
        this.activeStrobeTicks = activeStrobeTicks;
        this.cooldownTicks = cooldownTicks;
    }

    public static void encode(S2CStrobeStatePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeVarInt(msg.activeStrobeTicks);
        buf.writeVarInt(msg.cooldownTicks);
    }

    public static S2CStrobeStatePacket decode(FriendlyByteBuf buf) {
        return new S2CStrobeStatePacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(S2CStrobeStatePacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> NightOpsClientState.handleStrobeState(msg.entityId, msg.activeStrobeTicks, msg.cooldownTicks)));
        ctx.setPacketHandled(true);
    }
}
