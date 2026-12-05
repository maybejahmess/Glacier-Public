package net.glacier.network;

import net.glacier.Glacier;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;

import java.util.function.Supplier;

public final class GlacierCommandEffectNetwork {
    private static final String PROTOCOL = "3";
    private static int nextPacketId;

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Glacier.MODID, "command_effects"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals);

    private GlacierCommandEffectNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(nextPacketId++, ScreenShakePacket.class,
                ScreenShakePacket::encode,
                ScreenShakePacket::decode,
                ScreenShakePacket::handle);
        CHANNEL.registerMessage(nextPacketId++, FadePacket.class,
                FadePacket::encode,
                FadePacket::decode,
                FadePacket::handle);
    }

    public static void sendScreenShake(ServerPlayerEntity player, int type, float strength, int ticks, float speed, long seed) {
        if (player == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ScreenShakePacket(type, strength, ticks, speed, seed));
    }

    public static void sendFade(ServerPlayerEntity player, int direction, int type, int ticks, int rgb) {
        if (player == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new FadePacket(direction, type, ticks, rgb));
    }

    public static final class ScreenShakePacket {
        private final int type;
        private final float strength;
        private final int ticks;
        private final float speed;
        private final long seed;

        private ScreenShakePacket(int type, float strength, int ticks, float speed, long seed) {
            this.type = type;
            this.strength = strength;
            this.ticks = ticks;
            this.speed = speed;
            this.seed = seed;
        }

        private static void encode(ScreenShakePacket packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.type);
            buffer.writeFloat(packet.strength);
            buffer.writeVarInt(packet.ticks);
            buffer.writeFloat(packet.speed);
            buffer.writeLong(packet.seed);
        }

        private static ScreenShakePacket decode(PacketBuffer buffer) {
            return new ScreenShakePacket(
                    buffer.readVarInt(),
                    buffer.readFloat(),
                    buffer.readVarInt(),
                    buffer.readFloat(),
                    buffer.readLong());
        }

        private static void handle(ScreenShakePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    net.glacier.client.effect.GlacierCommandEffectsClient.startScreenShake(
                            packet.type, packet.strength, packet.ticks, packet.speed, packet.seed)));
            context.setPacketHandled(true);
        }
    }

    public static final class FadePacket {
        private final int direction;
        private final int type;
        private final int ticks;
        private final int rgb;

        private FadePacket(int direction, int type, int ticks, int rgb) {
            this.direction = direction;
            this.type = type;
            this.ticks = ticks;
            this.rgb = rgb;
        }

        private static void encode(FadePacket packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.direction);
            buffer.writeVarInt(packet.type);
            buffer.writeVarInt(packet.ticks);
            buffer.writeInt(packet.rgb);
        }

        private static FadePacket decode(PacketBuffer buffer) {
            return new FadePacket(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readInt());
        }

        private static void handle(FadePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    net.glacier.client.effect.GlacierCommandEffectsClient.startFade(
                            packet.direction, packet.type, packet.ticks, packet.rgb)));
            context.setPacketHandled(true);
        }
    }
}
