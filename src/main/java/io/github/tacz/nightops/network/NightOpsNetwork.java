package io.github.tacz.nightops.network;

import io.github.tacz.nightops.TaczNightOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class NightOpsNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TaczNightOps.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    private NightOpsNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(packetId++, C2SToggleLightPacket.class,
                C2SToggleLightPacket::encode, C2SToggleLightPacket::decode, C2SToggleLightPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(packetId++, C2STriggerStrobePacket.class,
                C2STriggerStrobePacket::encode, C2STriggerStrobePacket::decode, C2STriggerStrobePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(packetId++, S2CStrobeStatePacket.class,
                S2CStrobeStatePacket::encode, S2CStrobeStatePacket::decode, S2CStrobeStatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(packetId++, S2CStrobeGlarePacket.class,
                S2CStrobeGlarePacket::encode, S2CStrobeGlarePacket::decode, S2CStrobeGlarePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(packetId++, S2CGlowBulletHolePacket.class,
                S2CGlowBulletHolePacket::encode, S2CGlowBulletHolePacket::decode, S2CGlowBulletHolePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendNear(net.minecraft.server.level.ServerLevel level, double x, double y, double z, double radius, Object packet) {
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(x, y, z, radius, level.dimension())), packet);
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToTrackingAndSelf(Entity entity, Object packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), packet);
    }
}
