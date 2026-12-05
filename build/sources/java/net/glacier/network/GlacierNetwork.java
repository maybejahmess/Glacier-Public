package net.glacier.network;

import net.glacier.Glacier;
import net.glacier.common.OrbitRiderSupportTracker;
import net.glacier.event.AdhesionGelGravityHandler;
import net.glacier.portal.TriShotPortalRuntime;
import net.glacier.item.TriShotPortalGun;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.portalgun.PortalGun;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;
import java.util.function.Supplier;

/** Glacier's small clientbound utility network. */
public final class GlacierNetwork {
    private static final String PROTOCOL = "15";
    private static int nextPacketId = 0;

    /** Glacier-owned multiplayer CPGS appearance state for Tri-Shot Primary/Secondary/Tertiary. */
    private static final Map<UUID, TriShotCpgsAppearanceData> SERVER_TRI_SHOT_CPGS = new ConcurrentHashMap<>();

    /** Glacier-owned multiplayer CPGS appearance state for ordinary Portal Guns. */
    private static final Map<UUID, PortalGunCpgsAppearanceData> SERVER_PORTAL_GUN_CPGS = new ConcurrentHashMap<>();

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Glacier.MODID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals);

    private GlacierNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(nextPacketId++, TurretVoicePacket.class,
                TurretVoicePacket::encode,
                TurretVoicePacket::decode,
                TurretVoicePacket::handle);
        CHANNEL.registerMessage(nextPacketId++, OrbitRiderMovePacket.class,
                OrbitRiderMovePacket::encode,
                OrbitRiderMovePacket::decode,
                OrbitRiderMovePacket::handle);
        CHANNEL.registerMessage(nextPacketId++, OrbitRiderInputPacket.class,
                OrbitRiderInputPacket::encode,
                OrbitRiderInputPacket::decode,
                OrbitRiderInputPacket::handle);
        CHANNEL.registerMessage(nextPacketId++, AdhesionMovementInputPacket.class,
                AdhesionMovementInputPacket::encode,
                AdhesionMovementInputPacket::decode,
                AdhesionMovementInputPacket::handle);
        CHANNEL.registerMessage(nextPacketId++, AdhesionPortalExitPacket.class,
                AdhesionPortalExitPacket::encode,
                AdhesionPortalExitPacket::decode,
                AdhesionPortalExitPacket::handle);
        CHANNEL.registerMessage(nextPacketId++, SendificatorFadePacket.class,
                SendificatorFadePacket::encode,
                SendificatorFadePacket::decode,
                SendificatorFadePacket::handle);
        CHANNEL.registerMessage(nextPacketId++, TriShotRootSyncPacket.class,
                TriShotRootSyncPacket::encode,
                TriShotRootSyncPacket::decode,
                TriShotRootSyncPacket::handle);
        CHANNEL.registerMessage(nextPacketId++, TriShotCpgsAppearanceUpdatePacket.class,
                TriShotCpgsAppearanceUpdatePacket::encode,
                TriShotCpgsAppearanceUpdatePacket::decode,
                TriShotCpgsAppearanceUpdatePacket::handle);
        CHANNEL.registerMessage(nextPacketId++, TriShotCpgsAppearanceSyncPacket.class,
                TriShotCpgsAppearanceSyncPacket::encode,
                TriShotCpgsAppearanceSyncPacket::decode,
                TriShotCpgsAppearanceSyncPacket::handle);
        CHANNEL.registerMessage(nextPacketId++, PortalGunCpgsAppearanceUpdatePacket.class,
                PortalGunCpgsAppearanceUpdatePacket::encode,
                PortalGunCpgsAppearanceUpdatePacket::decode,
                PortalGunCpgsAppearanceUpdatePacket::handle);
        CHANNEL.registerMessage(nextPacketId++, PortalGunCpgsAppearanceSyncPacket.class,
                PortalGunCpgsAppearanceSyncPacket::encode,
                PortalGunCpgsAppearanceSyncPacket::decode,
                PortalGunCpgsAppearanceSyncPacket::handle);
    }


    /** Broadcasts one newly authoritative Tri-Shot root to every connected client. */
    public static void broadcastTriShotRoot(UUID root) {
        if (root == null) return;
        CHANNEL.send(PacketDistributor.ALL.noArg(),
                new TriShotRootSyncPacket(java.util.Collections.singletonList(root)));
    }

    /** Broadcasts that a UUID is no longer a Tri-Shot root (repairs old accidental promotions). */
    public static void broadcastTriShotRootRemoval(UUID root) {
        if (root == null) return;
        CHANNEL.send(PacketDistributor.ALL.noArg(),
                new TriShotRootSyncPacket(java.util.Collections.singletonList(root), true));
    }

    /** Sends all server-authoritative Tri-Shot roots to one joining/resyncing client. */
    public static void sendTriShotRootSnapshot(ServerPlayerEntity player) {
        if (player == null || player.level == null || player.level.isClientSide) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new TriShotRootSyncPacket(TriShotPortalRuntime.serverRootsSnapshot()));
    }

    /**
     * Server -> client routing identity sync. Portal entities themselves are still
     * synchronized by PortalMod; Glacier only mirrors which root UUIDs must use
     * directed Tri-Shot semantics instead of PortalMod's native pair fallback.
     */
    public static final class TriShotRootSyncPacket {
        private final List<UUID> roots;
        private final boolean remove;

        private TriShotRootSyncPacket(Collection<UUID> roots) {
            this(roots, false);
        }

        private TriShotRootSyncPacket(Collection<UUID> roots, boolean remove) {
            this.roots = roots == null ? new ArrayList<>() : new ArrayList<>(roots);
            this.remove = remove;
        }

        public static void encode(TriShotRootSyncPacket packet, PacketBuffer buffer) {
            buffer.writeBoolean(packet.remove);
            buffer.writeVarInt(packet.roots.size());
            for (UUID root : packet.roots) {
                buffer.writeLong(root.getMostSignificantBits());
                buffer.writeLong(root.getLeastSignificantBits());
            }
        }

        public static TriShotRootSyncPacket decode(PacketBuffer buffer) {
            boolean remove = buffer.readBoolean();
            int count = Math.max(0, Math.min(buffer.readVarInt(), 16384));
            List<UUID> roots = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                roots.add(new UUID(buffer.readLong(), buffer.readLong()));
            }
            return new TriShotRootSyncPacket(roots, remove);
        }

        public static void handle(TriShotRootSyncPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                for (UUID root : packet.roots) {
                    if (packet.remove) TriShotPortalRuntime.unregisterRoot(root);
                    else TriShotPortalRuntime.registerRoot(root);
                }
            }));
            context.setPacketHandled(true);
        }
    }


    /** Client -> server CPGS appearance update for ordinary Portal Guns. */
    public static void sendPortalGunCpgsAppearance(UUID root, boolean enabled,
                                                    int primaryRgb, int secondaryRgb,
                                                    String primarySkin, String secondarySkin) {
        if (root == null) return;
        CHANNEL.sendToServer(new PortalGunCpgsAppearanceUpdatePacket(root, enabled,
                primaryRgb, secondaryRgb, primarySkin, secondarySkin));
    }

    /** Sends all ordinary Portal Gun appearance records to one joining/resyncing client. */
    public static void sendPortalGunCpgsAppearanceSnapshot(ServerPlayerEntity player) {
        if (player == null || player.level == null || player.level.isClientSide) return;
        for (Map.Entry<UUID, PortalGunCpgsAppearanceData> entry : SERVER_PORTAL_GUN_CPGS.entrySet()) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new PortalGunCpgsAppearanceSyncPacket(entry.getKey(), entry.getValue()));
        }
    }

    private static boolean playerOwnsPortalGunRoot(ServerPlayerEntity player, UUID root) {
        if (player == null || root == null) return false;
        for (ItemStack stack : player.inventory.items) {
            if (isOwnedNormalPortalGun(stack, root)) return true;
        }
        return isOwnedNormalPortalGun(player.getOffhandItem(), root);
    }

    private static boolean isOwnedNormalPortalGun(ItemStack stack, UUID root) {
        return stack != null && !stack.isEmpty()
                && stack.getItem() instanceof PortalGun
                && !(stack.getItem() instanceof TriShotPortalGun)
                && PortalGun.getUUID(stack).filter(root::equals).isPresent();
    }

    /**
     * Client -> server Tri-Shot CPGS appearance update. Normal two-end Portal
     * Guns remain on CPGS's own relay; Tri-Shot keeps all three ends on one
     * owner-validated Minecraft-server path.
     */
    public static void sendTriShotCpgsAppearance(UUID root, boolean enabled,
                                                  int primaryRgb, int secondaryRgb, int tertiaryRgb,
                                                  String primarySkin, String secondarySkin, String tertiarySkin) {
        if (root == null) return;
        CHANNEL.sendToServer(new TriShotCpgsAppearanceUpdatePacket(root, enabled,
                primaryRgb, secondaryRgb, tertiaryRgb,
                primarySkin, secondarySkin, tertiarySkin));
    }

    /** Sends all known Tri-Shot CPGS appearance records to a late-joining/resyncing client. */
    public static void sendTriShotCpgsAppearanceSnapshot(ServerPlayerEntity player) {
        if (player == null || player.level == null || player.level.isClientSide) return;
        for (Map.Entry<UUID, TriShotCpgsAppearanceData> entry : SERVER_TRI_SHOT_CPGS.entrySet()) {
            TriShotCpgsAppearanceData data = entry.getValue();
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new TriShotCpgsAppearanceSyncPacket(entry.getKey(), data));
        }
    }

    private static boolean playerOwnsTriShotRoot(ServerPlayerEntity player, UUID root) {
        if (player == null || root == null) return false;
        for (ItemStack stack : player.inventory.items) {
            if (stack != null && !stack.isEmpty() && stack.getItem() instanceof TriShotPortalGun) {
                if (PortalGun.getUUID(stack).filter(root::equals).isPresent()) return true;
            }
        }
        ItemStack offhand = player.getOffhandItem();
        return offhand != null && !offhand.isEmpty() && offhand.getItem() instanceof TriShotPortalGun
                && PortalGun.getUUID(offhand).filter(root::equals).isPresent();
    }

    private static String cleanSkinId(String skinId) {
        String clean = skinId == null ? "" : skinId.trim();
        return clean.length() > 256 ? clean.substring(0, 256) : clean;
    }

    private static final class TriShotCpgsAppearanceData {
        private final boolean enabled;
        private final int primaryRgb;
        private final int secondaryRgb;
        private final int tertiaryRgb;
        private final String primarySkin;
        private final String secondarySkin;
        private final String tertiarySkin;

        private TriShotCpgsAppearanceData(boolean enabled,
                                          int primaryRgb, int secondaryRgb, int tertiaryRgb,
                                          String primarySkin, String secondarySkin, String tertiarySkin) {
            this.enabled = enabled;
            this.primaryRgb = primaryRgb & 0xFFFFFF;
            this.secondaryRgb = secondaryRgb & 0xFFFFFF;
            this.tertiaryRgb = tertiaryRgb & 0xFFFFFF;
            this.primarySkin = cleanSkinId(primarySkin);
            this.secondarySkin = cleanSkinId(secondarySkin);
            this.tertiarySkin = cleanSkinId(tertiarySkin);
        }
    }

    public static final class TriShotCpgsAppearanceUpdatePacket {
        private final UUID root;
        private final TriShotCpgsAppearanceData data;

        private TriShotCpgsAppearanceUpdatePacket(UUID root, boolean enabled,
                                                   int primaryRgb, int secondaryRgb, int tertiaryRgb,
                                                   String primarySkin, String secondarySkin, String tertiarySkin) {
            this.root = root;
            this.data = new TriShotCpgsAppearanceData(enabled,
                    primaryRgb, secondaryRgb, tertiaryRgb,
                    primarySkin, secondarySkin, tertiarySkin);
        }

        public static void encode(TriShotCpgsAppearanceUpdatePacket packet, PacketBuffer buffer) {
            writeTriShotCpgsAppearance(buffer, packet.root, packet.data);
        }

        public static TriShotCpgsAppearanceUpdatePacket decode(PacketBuffer buffer) {
            UUID root = new UUID(buffer.readLong(), buffer.readLong());
            boolean enabled = buffer.readBoolean();
            int primaryRgb = buffer.readInt() & 0xFFFFFF;
            int secondaryRgb = buffer.readInt() & 0xFFFFFF;
            int tertiaryRgb = buffer.readInt() & 0xFFFFFF;
            String primarySkin = buffer.readUtf(256);
            String secondarySkin = buffer.readUtf(256);
            String tertiarySkin = buffer.readUtf(256);
            return new TriShotCpgsAppearanceUpdatePacket(root, enabled,
                    primaryRgb, secondaryRgb, tertiaryRgb,
                    primarySkin, secondarySkin, tertiarySkin);
        }

        public static void handle(TriShotCpgsAppearanceUpdatePacket packet,
                                  Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayerEntity sender = context.getSender();
            context.enqueueWork(() -> {
                if (sender == null || !playerOwnsTriShotRoot(sender, packet.root)) return;
                TriShotPortalRuntime.registerServerRootAndBroadcast(packet.root);
                SERVER_TRI_SHOT_CPGS.put(packet.root, packet.data);
                CHANNEL.send(PacketDistributor.ALL.noArg(),
                        new TriShotCpgsAppearanceSyncPacket(packet.root, packet.data));
            });
            context.setPacketHandled(true);
        }
    }

    public static final class TriShotCpgsAppearanceSyncPacket {
        private final UUID root;
        private final TriShotCpgsAppearanceData data;

        private TriShotCpgsAppearanceSyncPacket(UUID root, TriShotCpgsAppearanceData data) {
            this.root = root;
            this.data = data;
        }

        public static void encode(TriShotCpgsAppearanceSyncPacket packet, PacketBuffer buffer) {
            writeTriShotCpgsAppearance(buffer, packet.root, packet.data);
        }

        public static TriShotCpgsAppearanceSyncPacket decode(PacketBuffer buffer) {
            UUID root = new UUID(buffer.readLong(), buffer.readLong());
            boolean enabled = buffer.readBoolean();
            int primaryRgb = buffer.readInt() & 0xFFFFFF;
            int secondaryRgb = buffer.readInt() & 0xFFFFFF;
            int tertiaryRgb = buffer.readInt() & 0xFFFFFF;
            String primarySkin = buffer.readUtf(256);
            String secondarySkin = buffer.readUtf(256);
            String tertiarySkin = buffer.readUtf(256);
            return new TriShotCpgsAppearanceSyncPacket(root,
                    new TriShotCpgsAppearanceData(enabled,
                            primaryRgb, secondaryRgb, tertiaryRgb,
                            primarySkin, secondarySkin, tertiarySkin));
        }

        public static void handle(TriShotCpgsAppearanceSyncPacket packet,
                                  Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    net.glacier.client.compat.CustomizablePortalGunSkinsCompat.applySyncedTriShotAppearance(
                            packet.root, packet.data.enabled,
                            packet.data.primaryRgb, packet.data.secondaryRgb, packet.data.tertiaryRgb,
                            packet.data.primarySkin, packet.data.secondarySkin, packet.data.tertiarySkin)));
            context.setPacketHandled(true);
        }
    }

    private static void writeTriShotCpgsAppearance(PacketBuffer buffer, UUID root, TriShotCpgsAppearanceData data) {
        buffer.writeLong(root.getMostSignificantBits());
        buffer.writeLong(root.getLeastSignificantBits());
        buffer.writeBoolean(data.enabled);
        buffer.writeInt(data.primaryRgb);
        buffer.writeInt(data.secondaryRgb);
        buffer.writeInt(data.tertiaryRgb);
        buffer.writeUtf(data.primarySkin, 256);
        buffer.writeUtf(data.secondarySkin, 256);
        buffer.writeUtf(data.tertiarySkin, 256);
    }

    private static final class PortalGunCpgsAppearanceData {
        private final boolean enabled;
        private final int primaryRgb;
        private final int secondaryRgb;
        private final String primarySkin;
        private final String secondarySkin;

        private PortalGunCpgsAppearanceData(boolean enabled, int primaryRgb, int secondaryRgb,
                                            String primarySkin, String secondarySkin) {
            this.enabled = enabled;
            this.primaryRgb = primaryRgb & 0xFFFFFF;
            this.secondaryRgb = secondaryRgb & 0xFFFFFF;
            this.primarySkin = cleanSkinId(primarySkin);
            this.secondarySkin = cleanSkinId(secondarySkin);
        }
    }

    public static final class PortalGunCpgsAppearanceUpdatePacket {
        private final UUID root;
        private final PortalGunCpgsAppearanceData data;

        private PortalGunCpgsAppearanceUpdatePacket(UUID root, boolean enabled,
                                                     int primaryRgb, int secondaryRgb,
                                                     String primarySkin, String secondarySkin) {
            this.root = root;
            this.data = new PortalGunCpgsAppearanceData(enabled, primaryRgb, secondaryRgb, primarySkin, secondarySkin);
        }

        public static void encode(PortalGunCpgsAppearanceUpdatePacket packet, PacketBuffer buffer) {
            writePortalGunCpgsAppearance(buffer, packet.root, packet.data);
        }

        public static PortalGunCpgsAppearanceUpdatePacket decode(PacketBuffer buffer) {
            UUID root = new UUID(buffer.readLong(), buffer.readLong());
            boolean enabled = buffer.readBoolean();
            int primaryRgb = buffer.readInt() & 0xFFFFFF;
            int secondaryRgb = buffer.readInt() & 0xFFFFFF;
            String primarySkin = buffer.readUtf(256);
            String secondarySkin = buffer.readUtf(256);
            return new PortalGunCpgsAppearanceUpdatePacket(root, enabled, primaryRgb, secondaryRgb, primarySkin, secondarySkin);
        }

        public static void handle(PortalGunCpgsAppearanceUpdatePacket packet,
                                  Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayerEntity sender = context.getSender();
            context.enqueueWork(() -> {
                if (sender == null || !playerOwnsPortalGunRoot(sender, packet.root)) return;
                SERVER_PORTAL_GUN_CPGS.put(packet.root, packet.data);
                CHANNEL.send(PacketDistributor.ALL.noArg(),
                        new PortalGunCpgsAppearanceSyncPacket(packet.root, packet.data));
            });
            context.setPacketHandled(true);
        }
    }

    public static final class PortalGunCpgsAppearanceSyncPacket {
        private final UUID root;
        private final PortalGunCpgsAppearanceData data;

        private PortalGunCpgsAppearanceSyncPacket(UUID root, PortalGunCpgsAppearanceData data) {
            this.root = root;
            this.data = data;
        }

        public static void encode(PortalGunCpgsAppearanceSyncPacket packet, PacketBuffer buffer) {
            writePortalGunCpgsAppearance(buffer, packet.root, packet.data);
        }

        public static PortalGunCpgsAppearanceSyncPacket decode(PacketBuffer buffer) {
            UUID root = new UUID(buffer.readLong(), buffer.readLong());
            boolean enabled = buffer.readBoolean();
            int primaryRgb = buffer.readInt() & 0xFFFFFF;
            int secondaryRgb = buffer.readInt() & 0xFFFFFF;
            String primarySkin = buffer.readUtf(256);
            String secondarySkin = buffer.readUtf(256);
            return new PortalGunCpgsAppearanceSyncPacket(root,
                    new PortalGunCpgsAppearanceData(enabled, primaryRgb, secondaryRgb, primarySkin, secondarySkin));
        }

        public static void handle(PortalGunCpgsAppearanceSyncPacket packet,
                                  Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    net.glacier.client.compat.CustomizablePortalGunSkinsCompat.applySyncedPortalGunAppearance(
                            packet.root, packet.data.enabled, packet.data.primaryRgb, packet.data.secondaryRgb,
                            packet.data.primarySkin, packet.data.secondarySkin)));
            context.setPacketHandled(true);
        }
    }

    private static void writePortalGunCpgsAppearance(PacketBuffer buffer, UUID root, PortalGunCpgsAppearanceData data) {
        buffer.writeLong(root.getMostSignificantBits());
        buffer.writeLong(root.getLeastSignificantBits());
        buffer.writeBoolean(data.enabled);
        buffer.writeInt(data.primaryRgb);
        buffer.writeInt(data.secondaryRgb);
        buffer.writeUtf(data.primarySkin, 256);
        buffer.writeUtf(data.secondarySkin, 256);
    }

    public static void sendTurretVoice(Entity turret, SoundEvent sound, int durationTicks) {
        if (turret == null || sound == null || sound.getRegistryName() == null || turret.level == null || turret.level.isClientSide) {
            return;
        }
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> turret),
                TurretVoicePacket.play(turret.getId(), sound.getRegistryName(), durationTicks));
    }

    public static void sendTurretVoiceStop(Entity turret) {
        if (turret == null || turret.level == null || turret.level.isClientSide) {
            return;
        }
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> turret),
                TurretVoicePacket.stop(turret.getId()));
    }


    /** Authorizes one orbiting platform as the server-selected support for the local rider. */
    public static void sendOrbitRiderMove(ServerPlayerEntity player, Entity platform,
                                          Vector3d playerPosition, Vector3d velocity) {
        if (player == null || platform == null || playerPosition == null || velocity == null
                || player.level.isClientSide || platform.level != player.level) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new OrbitRiderMovePacket(
                        platform.getId(),
                        platform.getX(), platform.getY(), platform.getZ(),
                        playerPosition.x, playerPosition.y, playerPosition.z,
                        velocity.x, velocity.y, velocity.z));
    }


    /** Immediately revokes a client's Orbit rider authorization when its platform is released or its controller is broken. */
    public static void sendOrbitRiderClear(ServerPlayerEntity player) {
        if (player == null || player.level == null || player.level.isClientSide) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new OrbitRiderMovePacket(
                        -1,
                        0.0D, 0.0D, 0.0D,
                        player.getX(), player.getY(), player.getZ(),
                        player.getDeltaMovement().x,
                        player.getDeltaMovement().y,
                        player.getDeltaMovement().z));
    }



    /** Sends the physical crouch-key state independently of vanilla's transient moving-ground flag. */
    public static void sendOrbitRiderInput(int platformEntityId, boolean crouching) {
        CHANNEL.sendToServer(new OrbitRiderInputPacket(platformEntityId, crouching));
    }


    /** Sends the local movement controls needed to distinguish a real floor-to-wall inside-corner transition from merely standing still. */
    public static void sendAdhesionMovementInput(float strafe, float forward, boolean jumping) {
        CHANNEL.sendToServer(new AdhesionMovementInputPacket(strafe, forward, jumping));
    }

    /** PortalMod performs local-player traversal client-side and only sends a flag packet to the server. */
    public static void sendAdhesionPortalExit(Vector3d movement) {
        if (movement == null || !Double.isFinite(movement.x)
                || !Double.isFinite(movement.y) || !Double.isFinite(movement.z)) return;
        CHANNEL.sendToServer(new AdhesionPortalExitPacket(movement));
    }

    /** Starts a client-side cube fade for the Sendificator transfer animation. */
    public static void sendSendificatorFade(Entity cube, boolean fadeIn, int durationTicks, int sourceOutlineTicks,
                                             Vector3d destination, int destinationOutlineTicks,
                                             AxisAlignedBB sourceOutlineBox, AxisAlignedBB destinationOutlineBox,
                                             float outlineYaw, float outlinePitch) {
        if (cube == null || cube.level == null || cube.level.isClientSide) return;
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> cube),
                new SendificatorFadePacket(
                        cube.getId(), fadeIn, Math.max(1, durationTicks), Math.max(0, sourceOutlineTicks),
                        destination, Math.max(0, destinationOutlineTicks),
                        sourceOutlineBox, destinationOutlineBox, outlineYaw, outlinePitch));
    }

    public static final class SendificatorFadePacket {
        private final int entityId;
        private final boolean fadeIn;
        private final int durationTicks;
        private final int sourceOutlineTicks;
        private final Vector3d destination;
        private final int destinationOutlineTicks;
        private final AxisAlignedBB sourceOutlineBox;
        private final AxisAlignedBB destinationOutlineBox;
        private final float outlineYaw;
        private final float outlinePitch;

        private SendificatorFadePacket(int entityId, boolean fadeIn, int durationTicks, int sourceOutlineTicks,
                                       Vector3d destination, int destinationOutlineTicks,
                                       AxisAlignedBB sourceOutlineBox, AxisAlignedBB destinationOutlineBox,
                                       float outlineYaw, float outlinePitch) {
            this.entityId = entityId;
            this.fadeIn = fadeIn;
            this.durationTicks = Math.max(1, durationTicks);
            this.sourceOutlineTicks = Math.max(0, sourceOutlineTicks);
            this.destination = destination;
            this.destinationOutlineTicks = Math.max(0, destinationOutlineTicks);
            this.sourceOutlineBox = sourceOutlineBox;
            this.destinationOutlineBox = destinationOutlineBox;
            this.outlineYaw = outlineYaw;
            this.outlinePitch = outlinePitch;
        }

        public static void encode(SendificatorFadePacket packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.entityId);
            buffer.writeBoolean(packet.fadeIn);
            buffer.writeVarInt(packet.durationTicks);
            buffer.writeVarInt(packet.sourceOutlineTicks);
            buffer.writeBoolean(packet.destination != null);
            if (packet.destination != null) {
                buffer.writeDouble(packet.destination.x);
                buffer.writeDouble(packet.destination.y);
                buffer.writeDouble(packet.destination.z);
            }
            buffer.writeVarInt(packet.destinationOutlineTicks);
            writeOptionalBox(buffer, packet.sourceOutlineBox);
            writeOptionalBox(buffer, packet.destinationOutlineBox);
            buffer.writeFloat(packet.outlineYaw);
            buffer.writeFloat(packet.outlinePitch);
        }

        private static void writeOptionalBox(PacketBuffer buffer, AxisAlignedBB box) {
            buffer.writeBoolean(box != null);
            if (box == null) return;
            buffer.writeDouble(box.minX);
            buffer.writeDouble(box.minY);
            buffer.writeDouble(box.minZ);
            buffer.writeDouble(box.maxX);
            buffer.writeDouble(box.maxY);
            buffer.writeDouble(box.maxZ);
        }

        private static AxisAlignedBB readOptionalBox(PacketBuffer buffer) {
            if (!buffer.readBoolean()) return null;
            return new AxisAlignedBB(
                    buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                    buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        }

        public static SendificatorFadePacket decode(PacketBuffer buffer) {
            int entityId = buffer.readVarInt();
            boolean fadeIn = buffer.readBoolean();
            int durationTicks = buffer.readVarInt();
            int sourceOutlineTicks = buffer.readVarInt();
            Vector3d destination = null;
            if (buffer.readBoolean()) {
                destination = new Vector3d(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
            }
            int destinationOutlineTicks = buffer.readVarInt();
            AxisAlignedBB sourceOutlineBox = readOptionalBox(buffer);
            AxisAlignedBB destinationOutlineBox = readOptionalBox(buffer);
            float outlineYaw = buffer.readFloat();
            float outlinePitch = buffer.readFloat();
            return new SendificatorFadePacket(
                    entityId, fadeIn, durationTicks, sourceOutlineTicks, destination, destinationOutlineTicks,
                    sourceOutlineBox, destinationOutlineBox, outlineYaw, outlinePitch);
        }

        public static void handle(SendificatorFadePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    net.glacier.client.SendificatorFadeClient.begin(
                            packet.entityId, packet.fadeIn, packet.durationTicks, packet.sourceOutlineTicks,
                            packet.destination, packet.destinationOutlineTicks,
                            packet.sourceOutlineBox, packet.destinationOutlineBox,
                            packet.outlineYaw, packet.outlinePitch)));
            context.setPacketHandled(true);
        }
    }

    public static final class TurretVoicePacket {
        private final int entityId;
        private final ResourceLocation soundId;
        private final int durationTicks;
        private final boolean stopOnly;

        private TurretVoicePacket(int entityId, ResourceLocation soundId, int durationTicks, boolean stopOnly) {
            this.entityId = entityId;
            this.soundId = soundId;
            this.durationTicks = durationTicks;
            this.stopOnly = stopOnly;
        }

        public static TurretVoicePacket play(int entityId, ResourceLocation soundId, int durationTicks) {
            return new TurretVoicePacket(entityId, soundId, Math.max(1, durationTicks), false);
        }

        public static TurretVoicePacket stop(int entityId) {
            return new TurretVoicePacket(entityId, null, 1, true);
        }

        public static void encode(TurretVoicePacket packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.entityId);
            buffer.writeBoolean(packet.stopOnly);
            buffer.writeVarInt(packet.durationTicks);
            buffer.writeBoolean(packet.soundId != null);
            if (packet.soundId != null) {
                buffer.writeResourceLocation(packet.soundId);
            }
        }

        public static TurretVoicePacket decode(PacketBuffer buffer) {
            int entityId = buffer.readVarInt();
            boolean stopOnly = buffer.readBoolean();
            int durationTicks = buffer.readVarInt();
            ResourceLocation soundId = null;
            if (buffer.readBoolean()) {
                soundId = buffer.readResourceLocation();
            }
            return new TurretVoicePacket(entityId, soundId, durationTicks, stopOnly);
        }

        public static void handle(TurretVoicePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    net.glacier.client.sound.TurretVoiceSoundClient.handle(packet.entityId, packet.soundId, packet.durationTicks, packet.stopOnly)));
            context.setPacketHandled(true);
        }
    }

    public static final class OrbitRiderMovePacket {
        private final int platformEntityId;
        private final double platformX;
        private final double platformY;
        private final double platformZ;
        private final double playerX;
        private final double playerY;
        private final double playerZ;
        private final double velocityX;
        private final double velocityY;
        private final double velocityZ;

        private OrbitRiderMovePacket(int platformEntityId,
                                     double platformX, double platformY, double platformZ,
                                     double playerX, double playerY, double playerZ,
                                     double velocityX, double velocityY, double velocityZ) {
            this.platformEntityId = platformEntityId;
            this.platformX = platformX;
            this.platformY = platformY;
            this.platformZ = platformZ;
            this.playerX = playerX;
            this.playerY = playerY;
            this.playerZ = playerZ;
            this.velocityX = velocityX;
            this.velocityY = velocityY;
            this.velocityZ = velocityZ;
        }

        public static void encode(OrbitRiderMovePacket packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.platformEntityId);
            buffer.writeDouble(packet.platformX);
            buffer.writeDouble(packet.platformY);
            buffer.writeDouble(packet.platformZ);
            buffer.writeDouble(packet.playerX);
            buffer.writeDouble(packet.playerY);
            buffer.writeDouble(packet.playerZ);
            buffer.writeDouble(packet.velocityX);
            buffer.writeDouble(packet.velocityY);
            buffer.writeDouble(packet.velocityZ);
        }

        public static OrbitRiderMovePacket decode(PacketBuffer buffer) {
            return new OrbitRiderMovePacket(
                    buffer.readVarInt(),
                    buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                    buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                    buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        }

        public static void handle(OrbitRiderMovePacket packet,
                                  Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    net.glacier.client.OrbitRiderClientController.handleServerCarry(
                            packet.platformEntityId,
                            new Vector3d(packet.platformX, packet.platformY, packet.platformZ),
                            new Vector3d(packet.playerX, packet.playerY, packet.playerZ),
                            new Vector3d(packet.velocityX, packet.velocityY, packet.velocityZ))));
            context.setPacketHandled(true);
        }
    }

    public static final class OrbitRiderInputPacket {
        private final int platformEntityId;
        private final boolean crouching;

        private OrbitRiderInputPacket(int platformEntityId, boolean crouching) {
            this.platformEntityId = platformEntityId;
            this.crouching = crouching;
        }

        public static void encode(OrbitRiderInputPacket packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.platformEntityId);
            buffer.writeBoolean(packet.crouching);
        }

        public static OrbitRiderInputPacket decode(PacketBuffer buffer) {
            return new OrbitRiderInputPacket(buffer.readVarInt(), buffer.readBoolean());
        }

        public static void handle(OrbitRiderInputPacket packet,
                                  Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity sender = context.getSender();
                if (sender == null || sender.level == null) {
                    return;
                }

                Entity platform = sender.level.getEntity(packet.platformEntityId);
                if (platform == null || !platform.isAlive()
                        || platform.level != sender.level
                        || !OrbitRiderSupportTracker.isSupportedBy(sender, platform)) {
                    return;
                }

                OrbitRiderSupportTracker.markCrouchIntent(
                        sender, platform, packet.crouching);
            });
            context.setPacketHandled(true);
        }
    }


    public static final class AdhesionMovementInputPacket {
        private final float strafe;
        private final float forward;
        private final boolean jumping;

        private AdhesionMovementInputPacket(float strafe, float forward, boolean jumping) {
            this.strafe = strafe;
            this.forward = forward;
            this.jumping = jumping;
        }

        public static void encode(AdhesionMovementInputPacket packet, PacketBuffer buffer) {
            buffer.writeFloat(packet.strafe);
            buffer.writeFloat(packet.forward);
            buffer.writeBoolean(packet.jumping);
        }

        public static AdhesionMovementInputPacket decode(PacketBuffer buffer) {
            return new AdhesionMovementInputPacket(
                    buffer.readFloat(), buffer.readFloat(), buffer.readBoolean());
        }

        public static void handle(AdhesionMovementInputPacket packet,
                                  Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity sender = context.getSender();
                if (sender == null || sender.level == null) {
                    return;
                }
                AdhesionGelGravityHandler.updateClientMovementInput(
                        sender, packet.strafe, packet.forward, packet.jumping);
            });
            context.setPacketHandled(true);
        }
    }

    public static final class AdhesionPortalExitPacket {
        private final Vector3d movement;

        private AdhesionPortalExitPacket(Vector3d movement) {
            this.movement = movement == null ? Vector3d.ZERO : movement;
        }

        public static void encode(AdhesionPortalExitPacket packet, PacketBuffer buffer) {
            buffer.writeDouble(packet.movement.x);
            buffer.writeDouble(packet.movement.y);
            buffer.writeDouble(packet.movement.z);
        }

        public static AdhesionPortalExitPacket decode(PacketBuffer buffer) {
            return new AdhesionPortalExitPacket(new Vector3d(
                    buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
        }

        public static void handle(AdhesionPortalExitPacket packet,
                                  Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity sender = context.getSender();
                Vector3d movement = packet.movement;
                if (sender == null || sender.level == null || movement == null
                        || !Double.isFinite(movement.x)
                        || !Double.isFinite(movement.y)
                        || !Double.isFinite(movement.z)) return;

                // Do not trust absurd client vectors for a contact scan.
                double max = 128.0D;
                if (movement.lengthSqr() > max * max) {
                    movement = movement.normalize().scale(max);
                }
                AdhesionGelGravityHandler.markPredictedPortalExit(sender, movement);
            });
            context.setPacketHandled(true);
        }
    }

}
