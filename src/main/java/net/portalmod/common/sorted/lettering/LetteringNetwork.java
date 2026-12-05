package net.portalmod.common.sorted.lettering;

import net.glacier.Glacier;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

import java.util.function.Supplier;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;

public final class LetteringNetwork {
    private static final Map<UUID, Integer> SERVER_SCALES = new ConcurrentHashMap<>();

    public static int getServerScale(net.minecraft.entity.player.PlayerEntity player, net.minecraft.item.ItemStack stack) {
        if (player != null && SERVER_SCALES.containsKey(player.getUUID())) {
            return SERVER_SCALES.get(player.getUUID());
        }
        return 16;
    }

    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Glacier.MODID, "lettering"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals);

    private LetteringNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(0, ScalePacket.class, ScalePacket::encode, ScalePacket::decode, ScalePacket::handle);
        CHANNEL.registerMessage(1, RemovePartPacket.class, RemovePartPacket::encode, RemovePartPacket::decode, RemovePartPacket::handle);
    }

    public static class ScalePacket {
        private final int scale;

        public ScalePacket(int scale) {
            this.scale = scale;
        }

        public static void encode(ScalePacket packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.scale);
        }

        public static ScalePacket decode(PacketBuffer buffer) {
            return new ScalePacket(buffer.readVarInt());
        }

        public static void handle(ScalePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null) return;

                int scale = Math.max(1, Math.min(16, packet.scale));
                SERVER_SCALES.put(player.getUUID(), scale);

                ItemStack stack = player.getMainHandItem();
                if (stack.getItem() instanceof LetteringBlockItem) {
                    LetteringBlockItem.setScale(stack, scale);
                }
            });
            context.setPacketHandled(true);
        }
    }
    public static class RemovePartPacket {
        private final BlockPos pos;
        private final Direction face;
        private final double localX;
        private final double localY;
        private final double localZ;

        public RemovePartPacket(BlockPos pos, Direction face, double localX, double localY, double localZ) {
            this.pos = pos;
            this.face = face == null ? Direction.NORTH : face;
            this.localX = localX;
            this.localY = localY;
            this.localZ = localZ;
        }

        public static void encode(RemovePartPacket packet, PacketBuffer buffer) {
            buffer.writeBlockPos(packet.pos);
            buffer.writeVarInt(packet.face.get3DDataValue());
            buffer.writeDouble(packet.localX);
            buffer.writeDouble(packet.localY);
            buffer.writeDouble(packet.localZ);
        }

        public static RemovePartPacket decode(PacketBuffer buffer) {
            return new RemovePartPacket(
                    buffer.readBlockPos(),
                    Direction.from3DDataValue(buffer.readVarInt()),
                    buffer.readDouble(),
                    buffer.readDouble(),
                    buffer.readDouble()
            );
        }

        public static void handle(RemovePartPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null) return;

                ServerWorld world = player.getLevel();
                if (world == null || !world.isLoaded(packet.pos)) return;

                if (player.distanceToSqr(
                        packet.pos.getX() + 0.5D,
                        packet.pos.getY() + 0.5D,
                        packet.pos.getZ() + 0.5D) > 64.0D) {
                    return;
                }

                // Server-side authority: single-letter break is only allowed in editor mode.
                if (!(player.getMainHandItem().getItem() instanceof LetteringBlockItem)) {
                    return;
                }

                TileEntity te = world.getBlockEntity(packet.pos);
                if (!(te instanceof LetteringHostTileEntity)) return;

                Vector3d hitVec = new Vector3d(
                        packet.pos.getX() + packet.localX,
                        packet.pos.getY() + packet.localY,
                        packet.pos.getZ() + packet.localZ
                );
                BlockRayTraceResult hit = new BlockRayTraceResult(hitVec, packet.face, packet.pos, false);

                LetteringHostTileEntity host = (LetteringHostTileEntity) te;
                LetterPart target = LetteringHostBlock.findTargetedPart(host, hit, packet.pos);
                if (target == null) return;

                LetteringHostBlock.removeOnlyTargetedPart(world, packet.pos, world.getBlockState(packet.pos), host, target);
            });
            context.setPacketHandled(true);
        }
    }

}
