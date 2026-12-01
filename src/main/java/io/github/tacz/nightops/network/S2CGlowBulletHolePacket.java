package io.github.tacz.nightops.network;

import io.github.tacz.nightops.client.NightOpsClientState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CGlowBulletHolePacket {
    private final double x;
    private final double y;
    private final double z;
    private final Direction face;
    private final BlockPos blockPos;
    private final byte variantId;

    public S2CGlowBulletHolePacket(Vec3 hitVec, Direction face, BlockPos blockPos, int variantId) {
        this(hitVec.x, hitVec.y, hitVec.z, face, blockPos, (byte) variantId);
    }

    public S2CGlowBulletHolePacket(double x, double y, double z, Direction face, BlockPos blockPos, byte variantId) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.face = face;
        this.blockPos = blockPos;
        this.variantId = variantId;
    }

    public static void encode(S2CGlowBulletHolePacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeEnum(msg.face);
        buf.writeBlockPos(msg.blockPos);
        buf.writeByte(msg.variantId);
    }

    public static S2CGlowBulletHolePacket decode(FriendlyByteBuf buf) {
        return new S2CGlowBulletHolePacket(
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readEnum(Direction.class),
                buf.readBlockPos(),
                buf.readByte()
        );
    }

    public static void handle(S2CGlowBulletHolePacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> NightOpsClientState.addGlowBulletHole(msg.x, msg.y, msg.z, msg.face, msg.blockPos, msg.variantId)));
        ctx.setPacketHandled(true);
    }
}
