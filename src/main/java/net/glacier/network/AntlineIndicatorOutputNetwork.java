package net.glacier.network;

import net.glacier.Glacier;
import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Small server->client mirror for per-indicator output permissions. */
public final class AntlineIndicatorOutputNetwork {
    private static final String PROTOCOL = "1";
    private static int id;
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Glacier.MODID, "indicator_output_filters"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private AntlineIndicatorOutputNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(id++, SyncPacket.class, SyncPacket::encode, SyncPacket::decode, SyncPacket::handle);
    }

    public static void sendFull(ServerPlayerEntity player) {
        if (player == null || !(player.level instanceof ServerWorld)) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SyncPacket(AntlineIndicatorOutputConfiguration.fullSync((ServerWorld)player.level)));
    }

    public static void broadcastSingle(ServerWorld world, BlockPos pos, int mask) {
        broadcastSingle(world, pos, mask,
                AntlineIndicatorOutputConfiguration.getClipbrushToggleMask(world, pos),
                AntlineIndicatorOutputConfiguration.getClipbrushSubToggleMask(world, pos));
    }

    public static void broadcastSingle(ServerWorld world, BlockPos pos, int mask, int toggleMask) {
        broadcastSingle(world, pos, mask, toggleMask,
                AntlineIndicatorOutputConfiguration.getClipbrushSubToggleMask(world, pos));
    }

    public static void broadcastSingle(ServerWorld world, BlockPos pos, int mask, int toggleMask, long subToggleMask) {
        if (world == null || pos == null) return;
        SyncPacket packet = new SyncPacket(AntlineIndicatorOutputConfiguration.singleSync(pos, mask, toggleMask, subToggleMask));
        for (PlayerEntity player : world.players()) {
            if (player instanceof ServerPlayerEntity) {
                ServerPlayerEntity serverPlayer = (ServerPlayerEntity)player;
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer), packet);
            }
        }
    }

    public static final class SyncPacket {
        private final CompoundNBT data;

        private SyncPacket(CompoundNBT data) {
            this.data = data == null ? new CompoundNBT() : data;
        }

        private static void encode(SyncPacket packet, PacketBuffer buffer) {
            buffer.writeNbt(packet.data);
        }

        private static SyncPacket decode(PacketBuffer buffer) {
            return new SyncPacket(buffer.readNbt());
        }

        private static void handle(SyncPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> net.glacier.client.sync.AntlineIndicatorOutputClient.apply(packet.data)));
            context.setPacketHandled(true);
        }
    }
}
