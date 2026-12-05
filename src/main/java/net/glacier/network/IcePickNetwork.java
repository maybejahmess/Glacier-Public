package net.glacier.network;

import net.glacier.Glacier;
import net.glacier.init.ItemInit;
import net.glacier.util.CubeDropperConfiguration;
import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.glacier.util.AutoPortalHammerConfiguration;
import net.glacier.util.FaithPlateHammerConfiguration;
import net.glacier.util.TestElementDisableConfiguration;
import net.glacier.util.CubeTimerConfig;
import net.glacier.util.IcePickConfig;
import net.glacier.util.FizzlerPortalResetConfiguration;
import net.glacier.util.HeldCubeItemConfiguration;
import net.glacier.util.PortalResetUtil;
import net.glacier.util.PortalGunHammerConfiguration;
import net.glacier.item.HammerItem;
import net.glacier.util.RedirectionCubeConfig;
import net.glacier.common.sorted.button.CubeSpecificSuperButtonConfiguration;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneTileEntity;
import net.glacier.common.sorted.trigger.PortalTriggerConfiguration;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.world.World;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import net.portalmod.common.sorted.cubedropper.CubeDropperTileEntity;
import net.portalmod.common.sorted.autoportal.AutoPortalTileEntity;
import net.portalmod.common.sorted.faithplate.FaithPlateTileEntity;
import net.portalmod.common.sorted.trigger.TriggerSelectionServer;
import net.portalmod.common.sorted.fizzler.Fizzler;
import net.portalmod.common.sorted.trigger.TriggerTileEntity;
import net.portalmod.common.sorted.turret.TurretEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class IcePickNetwork {
    private static final String PROTOCOL = "6";
    private static int id;
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Glacier.MODID, "configuration_tools"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private IcePickNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(id++, OpenScreenPacket.class, OpenScreenPacket::encode,
                OpenScreenPacket::decode, OpenScreenPacket::handle);
        CHANNEL.registerMessage(id++, SaveIcePickPacket.class, SaveIcePickPacket::encode,
                SaveIcePickPacket::decode, SaveIcePickPacket::handle);
        CHANNEL.registerMessage(id++, SaveHammerPacket.class, SaveHammerPacket::encode,
                SaveHammerPacket::decode, SaveHammerPacket::handle);
        CHANNEL.registerMessage(id++, StartPortalTriggerSelectionPacket.class,
                StartPortalTriggerSelectionPacket::encode, StartPortalTriggerSelectionPacket::decode,
                StartPortalTriggerSelectionPacket::handle);
        CHANNEL.registerMessage(id++, StartFaithPlateTargetSelectionPacket.class,
                StartFaithPlateTargetSelectionPacket::encode, StartFaithPlateTargetSelectionPacket::decode,
                StartFaithPlateTargetSelectionPacket::handle);
        CHANNEL.registerMessage(id++, SelectiveFizzlerResetPacket.class,
                SelectiveFizzlerResetPacket::encode, SelectiveFizzlerResetPacket::decode,
                SelectiveFizzlerResetPacket::handle);
        CHANNEL.registerMessage(id++, OpenPortalGunHammerRequestPacket.class,
                OpenPortalGunHammerRequestPacket::encode, OpenPortalGunHammerRequestPacket::decode,
                OpenPortalGunHammerRequestPacket::handle);
    }

    public static void openIcePick(ServerPlayerEntity player, Entity entity) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new OpenScreenPacket(false, IcePickConfig.snapshot(entity)));
    }

    public static void openHammer(ServerPlayerEntity player, Entity entity) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new OpenScreenPacket(true, IcePickConfig.snapshot(entity)));
    }

    public static boolean openIcePick(ServerPlayerEntity player, CubeDropperTileEntity dropper) {
        CompoundNBT data = CubeDropperConfiguration.snapshot(dropper);
        if (data == null) return false;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenScreenPacket(false, data));
        return true;
    }

    public static boolean openHammer(ServerPlayerEntity player, CubeDropperTileEntity dropper) {
        CompoundNBT data = CubeDropperConfiguration.snapshot(dropper);
        if (data == null) return false;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenScreenPacket(true, data));
        return true;
    }

    public static boolean openHammer(ServerPlayerEntity player, ClipbrushZoneTileEntity zone) {
        CompoundNBT data = ClipbrushZoneConfiguration.snapshot(zone);
        if (data == null) return false;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenScreenPacket(true, data));
        return true;
    }

    public static boolean openHammer(ServerPlayerEntity player, TriggerTileEntity trigger) {
        CompoundNBT data = PortalTriggerConfiguration.snapshot(trigger);
        if (data == null) return false;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenScreenPacket(true, data));
        return true;
    }

    public static boolean openHammer(ServerPlayerEntity player, AutoPortalTileEntity autoPortal) {
        CompoundNBT data = AutoPortalHammerConfiguration.snapshot(autoPortal);
        if (data == null) return false;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenScreenPacket(true, data));
        return true;
    }

    public static boolean openHammer(ServerPlayerEntity player, FaithPlateTileEntity faithPlate) {
        CompoundNBT data = FaithPlateHammerConfiguration.snapshot(faithPlate);
        if (data == null) return false;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenScreenPacket(true, data));
        return true;
    }

    public static boolean openHammer(ServerPlayerEntity player, World world, BlockPos pos) {
        CompoundNBT data = FizzlerPortalResetConfiguration.snapshot(world, pos);
        if (data == null) return false;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenScreenPacket(true, data));
        return true;
    }


    public static boolean openCubeSpecificSuperButtonHammer(ServerPlayerEntity player, World world, BlockPos pos) {
        CompoundNBT data = CubeSpecificSuperButtonConfiguration.snapshot(world, pos);
        if (data == null) return false;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenScreenPacket(true, data));
        return true;
    }

    public static boolean openIndicatorHammer(ServerPlayerEntity player, World world, BlockPos pos) {
        CompoundNBT data = AntlineIndicatorOutputConfiguration.snapshot(world, pos);
        if (data == null) return false;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenScreenPacket(true, data));
        return true;
    }

    public static boolean openTestElementIcePick(ServerPlayerEntity player, World world, BlockPos pos) {
        CompoundNBT data = TestElementDisableConfiguration.snapshot(world, pos);
        if (data == null) return false;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenScreenPacket(false, data));
        return true;
    }

    public static boolean openHeldCubeItemHammer(ServerPlayerEntity player) {
        return openHeldCubeItemHammer(player, Hand.MAIN_HAND);
    }

    public static boolean openHeldCubeItemHammer(ServerPlayerEntity player, Hand cubeHand) {
        CompoundNBT data = HeldCubeItemConfiguration.snapshot(player, cubeHand);
        if (data == null) return false;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenScreenPacket(true, data));
        return true;
    }

    public static boolean openHeldCubeItemIcePick(ServerPlayerEntity player, Hand cubeHand) {
        CompoundNBT data = HeldCubeItemConfiguration.snapshotIcePick(player, cubeHand);
        if (data == null) return false;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenScreenPacket(false, data));
        return true;
    }

    private static boolean hasTool(ServerPlayerEntity player, boolean hammer) {
        return player.getMainHandItem().getItem() == (hammer ? ItemInit.HAMMER.get() : ItemInit.ICE_PICK.get())
                || player.getOffhandItem().getItem() == (hammer ? ItemInit.HAMMER.get() : ItemInit.ICE_PICK.get());
    }

    private static boolean mayEdit(ServerPlayerEntity player, Entity entity, boolean hammer) {
        return player != null && entity != null && entity.level == player.level
                && player.distanceToSqr(entity) <= 144.0D && hasTool(player, hammer);
    }

    private static CubeDropperTileEntity resolveDropper(ServerPlayerEntity player, CompoundNBT data,
                                                         boolean hammer) {
        if (player == null || data == null || !data.getBoolean(CubeDropperConfiguration.TARGET_DROPPER_NBT)
                || !hasTool(player, hammer)) return null;
        BlockPos pos = BlockPos.of(data.getLong(CubeDropperConfiguration.TARGET_POS_NBT));
        if (player.distanceToSqr(pos.getX() + 1.0D, pos.getY(), pos.getZ() + 1.0D) > 144.0D) return null;
        TileEntity tile = player.level.getBlockEntity(pos);
        return tile instanceof CubeDropperTileEntity ? (CubeDropperTileEntity)tile : null;
    }

    private static ClipbrushZoneTileEntity resolveClipbrush(ServerPlayerEntity player, CompoundNBT data,
                                                             boolean hammer) {
        if (player == null || data == null || !data.getBoolean(ClipbrushZoneConfiguration.TARGET_CLIPBRUSH_NBT)
                || !hasTool(player, hammer)) return null;
        BlockPos pos = BlockPos.of(data.getLong(ClipbrushZoneConfiguration.TARGET_POS_NBT));
        if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 144.0D) return null;
        TileEntity tile = player.level.getBlockEntity(pos);
        return tile instanceof ClipbrushZoneTileEntity ? (ClipbrushZoneTileEntity)tile : null;
    }

    private static TriggerTileEntity resolvePortalTrigger(ServerPlayerEntity player, CompoundNBT data,
                                                           boolean hammer) {
        if (player == null || data == null || !data.getBoolean(PortalTriggerConfiguration.TARGET_TRIGGER_NBT)
                || !hasTool(player, hammer)) return null;
        BlockPos pos = BlockPos.of(data.getLong(PortalTriggerConfiguration.TARGET_POS_NBT));
        if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 144.0D) return null;
        TileEntity tile = player.level.getBlockEntity(pos);
        return tile instanceof TriggerTileEntity ? (TriggerTileEntity)tile : null;
    }

    private static AutoPortalTileEntity resolveAutoPortal(ServerPlayerEntity player, CompoundNBT data, boolean hammer) {
        if (player == null || data == null || !data.getBoolean(AutoPortalHammerConfiguration.TARGET_AUTOPORTAL_NBT)
                || !hasTool(player, hammer)) return null;
        BlockPos pos = BlockPos.of(data.getLong(AutoPortalHammerConfiguration.TARGET_POS_NBT));
        if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 144.0D) return null;
        TileEntity tile = player.level.getBlockEntity(pos);
        return tile instanceof AutoPortalTileEntity ? (AutoPortalTileEntity)tile : null;
    }

    private static FaithPlateTileEntity resolveFaithPlate(ServerPlayerEntity player, CompoundNBT data, boolean hammer) {
        if (player == null || data == null || !data.getBoolean(FaithPlateHammerConfiguration.TARGET_FAITH_PLATE_NBT)
                || !hasTool(player, hammer)) return null;
        BlockPos pos = BlockPos.of(data.getLong(FaithPlateHammerConfiguration.TARGET_POS_NBT));
        if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 144.0D) return null;
        TileEntity tile = player.level.getBlockEntity(pos);
        return tile instanceof FaithPlateTileEntity ? (FaithPlateTileEntity)tile : null;
    }

    private static BlockPos resolveIndicator(ServerPlayerEntity player, CompoundNBT data, boolean hammer) {
        if (player == null || data == null
                || !data.getBoolean(AntlineIndicatorOutputConfiguration.TARGET_INDICATOR_NBT)
                || !hasTool(player, hammer)) return null;
        BlockPos pos = BlockPos.of(data.getLong(AntlineIndicatorOutputConfiguration.TARGET_POS_NBT));
        if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 144.0D) return null;
        return AntlineIndicatorOutputConfiguration.isIndicator(player.level.getBlockState(pos)) ? pos : null;
    }

    public static final class OpenScreenPacket {
        private final boolean hammer;
        private final CompoundNBT data;

        private OpenScreenPacket(boolean hammer, CompoundNBT data) {
            this.hammer = hammer;
            this.data = data == null ? new CompoundNBT() : data;
        }

        private static void encode(OpenScreenPacket packet, PacketBuffer buffer) {
            buffer.writeBoolean(packet.hammer);
            buffer.writeNbt(packet.data);
        }

        private static OpenScreenPacket decode(PacketBuffer buffer) {
            return new OpenScreenPacket(buffer.readBoolean(), buffer.readNbt());
        }

        private static void handle(OpenScreenPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                if (packet.hammer && packet.data.getBoolean(CubeSpecificSuperButtonConfiguration.TARGET_BUTTON_NBT)) {
                    net.glacier.client.screen.HammerScreen.open(packet.data);
                } else if (packet.hammer && packet.data.getBoolean(PortalGunHammerConfiguration.TARGET_PORTAL_GUN_NBT)) {
                    net.glacier.client.screen.PortalGunHammerScreen.open(packet.data);
                } else if (packet.hammer && packet.data.getBoolean(AntlineIndicatorOutputConfiguration.TARGET_INDICATOR_NBT)) {
                    net.glacier.client.screen.AntlineIndicatorOutputScreen.open(packet.data);
                } else if (packet.hammer && packet.data.getBoolean(AutoPortalHammerConfiguration.TARGET_AUTOPORTAL_NBT)) {
                    net.glacier.client.screen.AutoPortalHammerScreen.open(packet.data);
                } else if (packet.hammer && packet.data.getBoolean(FaithPlateHammerConfiguration.TARGET_FAITH_PLATE_NBT)) {
                    net.glacier.client.screen.FaithPlateHammerScreen.open(packet.data);
                } else if (packet.hammer) {
                    net.glacier.client.screen.HammerScreen.open(packet.data);
                } else if (packet.data.getBoolean(TestElementDisableConfiguration.TARGET_TEST_ELEMENT_NBT)
                        && !packet.data.getBoolean(CubeDropperConfiguration.TARGET_DROPPER_NBT)) {
                    net.glacier.client.screen.TestElementDisableScreen.open(packet.data);
                } else if (packet.data.getBoolean(CubeDropperConfiguration.TARGET_DROPPER_NBT)
                        && CubeDropperConfiguration.readSelectionList(packet.data).size() > 1) {
                    net.glacier.client.screen.CubeDropperIcePickSelectionScreen.open(packet.data);
                } else {
                    net.glacier.client.screen.IcePickScreen.open(packet.data);
                }
            }));
            context.setPacketHandled(true);
        }
    }

    public static final class SaveIcePickPacket {
        private final int entityId;
        private final CompoundNBT data;

        public SaveIcePickPacket(int entityId, CompoundNBT data) {
            this.entityId = entityId;
            this.data = data == null ? new CompoundNBT() : data;
        }

        private static void encode(SaveIcePickPacket packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.entityId);
            buffer.writeNbt(packet.data);
        }

        private static SaveIcePickPacket decode(PacketBuffer buffer) {
            return new SaveIcePickPacket(buffer.readVarInt(), buffer.readNbt());
        }

        private static void handle(SaveIcePickPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                CubeDropperTileEntity dropper = resolveDropper(player, packet.data, false);
                if (packet.data.getBoolean(CubeDropperConfiguration.TARGET_DROPPER_NBT)) {
                    if (dropper != null) {
                        CubeDropperConfiguration.applyIcePick(dropper, packet.data);
                        TestElementDisableConfiguration.apply(player.level, packet.data);
                    }
                    return;
                }
                if (packet.data.getBoolean(TestElementDisableConfiguration.TARGET_TEST_ELEMENT_NBT)) {
                    if (player != null && hasTool(player, false)) {
                        BlockPos targetPos = BlockPos.of(packet.data.getLong(TestElementDisableConfiguration.TARGET_POS_NBT));
                        if (player.distanceToSqr(targetPos.getX() + 0.5D, targetPos.getY() + 0.5D, targetPos.getZ() + 0.5D) <= 144.0D) {
                            TestElementDisableConfiguration.apply(player.level, packet.data);
                        }
                    }
                    return;
                }
                if (player == null) return;
                if (packet.data.getBoolean(HeldCubeItemConfiguration.TARGET_HELD_CUBE_ICE_PICK_NBT)) {
                    HeldCubeItemConfiguration.applyIcePick(player, packet.data);
                    return;
                }
                Entity entity = player.level.getEntity(packet.entityId);
                if (mayEdit(player, entity, false)) IcePickConfig.applyIcePick(entity, packet.data);
            });
            context.setPacketHandled(true);
        }
    }

    /** Requests PortalMod's native two-corner Trigger selector from the Hammer GUI. */
    public static final class StartPortalTriggerSelectionPacket {
        private final BlockPos pos;
        private final int boundary;

        public StartPortalTriggerSelectionPacket(BlockPos pos, int boundary) {
            this.pos = pos;
            this.boundary = boundary;
        }
        public StartPortalTriggerSelectionPacket(BlockPos pos) { this(pos, 0); }

        private static void encode(StartPortalTriggerSelectionPacket packet, PacketBuffer buffer) {
            buffer.writeBlockPos(packet.pos);
            buffer.writeVarInt(packet.boundary);
        }

        private static StartPortalTriggerSelectionPacket decode(PacketBuffer buffer) {
            return new StartPortalTriggerSelectionPacket(buffer.readBlockPos(), buffer.readVarInt());
        }

        private static void handle(StartPortalTriggerSelectionPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null || !hasTool(player, true)) return;
                if (player.distanceToSqr(packet.pos.getX() + 0.5D, packet.pos.getY() + 0.5D,
                        packet.pos.getZ() + 0.5D) > 144.0D) return;
                TileEntity tile = player.level.getBlockEntity(packet.pos);
                if (!(tile instanceof TriggerTileEntity) || !(tile instanceof net.glacier.common.sorted.trigger.TriggerQuarterFieldAccess)) return;
                TriggerTileEntity trigger = (TriggerTileEntity)tile;
                net.glacier.common.sorted.trigger.TriggerQuarterFieldAccess access =
                        (net.glacier.common.sorted.trigger.TriggerQuarterFieldAccess)trigger;
                if (packet.boundary < 0 || packet.boundary >= access.glacier$getBoundaryCount()) return;
                if (trigger.isBeingConfigured() && trigger.getConfiguringPlayer() != player) return;
                TriggerSelectionServer.startConfiguration(player, trigger);
            });
            context.setPacketHandled(true);
        }
    }

    /** Client-side swept fizzler detection asks the server to reset only this field's configured ends. */
    /** Starts PortalMod's native in-world Faith Plate target editor for one Glacier target slot. */
    public static final class StartFaithPlateTargetSelectionPacket {
        private final BlockPos pos;
        private final int slot;

        public StartFaithPlateTargetSelectionPacket(BlockPos pos, int slot) {
            this.pos = pos;
            this.slot = Math.max(0, slot);
        }

        private static void encode(StartFaithPlateTargetSelectionPacket packet, PacketBuffer buffer) {
            buffer.writeBlockPos(packet.pos);
            buffer.writeVarInt(packet.slot);
        }

        private static StartFaithPlateTargetSelectionPacket decode(PacketBuffer buffer) {
            return new StartFaithPlateTargetSelectionPacket(buffer.readBlockPos(), buffer.readVarInt());
        }

        private static void handle(StartFaithPlateTargetSelectionPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null || !hasTool(player, true)) return;
                TileEntity tile = player.level.getBlockEntity(packet.pos);
                if (!(tile instanceof FaithPlateTileEntity)) return;
                if (player.distanceToSqr(packet.pos.getX() + 0.5D, packet.pos.getY() + 0.5D, packet.pos.getZ() + 0.5D) > 144.0D) return;
                FaithPlateHammerConfiguration.beginNativeTargetSelection((FaithPlateTileEntity)tile, player, packet.slot);
            });
            context.setPacketHandled(true);
        }
    }

    public static final class SelectiveFizzlerResetPacket {
        private final BlockPos pos;

        public SelectiveFizzlerResetPacket(BlockPos pos) { this.pos = pos; }
        private static void encode(SelectiveFizzlerResetPacket packet, PacketBuffer buffer) { buffer.writeBlockPos(packet.pos); }
        private static SelectiveFizzlerResetPacket decode(PacketBuffer buffer) { return new SelectiveFizzlerResetPacket(buffer.readBlockPos()); }
        private static void handle(SelectiveFizzlerResetPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null) return;
                BlockState state = player.level.getBlockState(packet.pos);
                if (!Fizzler.isActiveFizzler(state)) return;
                int mask = FizzlerPortalResetConfiguration.readMask(player.level, packet.pos);
                PortalResetUtil.fizzleGunsInInventory(player, mask);
            });
            context.setPacketHandled(true);
        }
    }

    public static final class SaveHammerPacket {
        private final int entityId;
        private final CompoundNBT data;

        public SaveHammerPacket(int entityId, CompoundNBT data) {
            this.entityId = entityId;
            this.data = data == null ? new CompoundNBT() : data;
        }

        private static void encode(SaveHammerPacket packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.entityId);
            buffer.writeNbt(packet.data);
        }

        private static SaveHammerPacket decode(PacketBuffer buffer) {
            return new SaveHammerPacket(buffer.readVarInt(), buffer.readNbt());
        }

        private static void handle(SaveHammerPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (packet.data.getBoolean(CubeSpecificSuperButtonConfiguration.TARGET_BUTTON_NBT)) {
                    if (player != null && hasTool(player, true)) {
                        CubeSpecificSuperButtonConfiguration.apply(player, packet.data);
                    }
                    return;
                }
                if (packet.data.getBoolean(PortalGunHammerConfiguration.TARGET_PORTAL_GUN_NBT)) {
                    PortalGunHammerConfiguration.apply(player, packet.data);
                    return;
                }
                if (packet.data.getBoolean(AntlineIndicatorOutputConfiguration.TARGET_INDICATOR_NBT)) {
                    BlockPos indicatorPos = resolveIndicator(player, packet.data, true);
                    if (indicatorPos != null) {
                        int mask = packet.data.getInt(AntlineIndicatorOutputConfiguration.OUTPUT_MASK_NBT);
                        int toggleMask = packet.data.getInt(AntlineIndicatorOutputConfiguration.CLIPBRUSH_TOGGLE_MASK_NBT);
                        long subToggleMask = packet.data.getLong(AntlineIndicatorOutputConfiguration.CLIPBRUSH_SUB_TOGGLE_MASK_NBT);
                        AntlineIndicatorOutputConfiguration.setMask(player.level, indicatorPos, mask);
                        AntlineIndicatorOutputConfiguration.setClipbrushToggleMask(player.level, indicatorPos, toggleMask);
                        AntlineIndicatorOutputConfiguration.setClipbrushSubToggleMask(player.level, indicatorPos, subToggleMask);
                        if (player.level instanceof net.minecraft.world.server.ServerWorld) {
                            AntlineIndicatorOutputNetwork.broadcastSingle(
                                    (net.minecraft.world.server.ServerWorld)player.level, indicatorPos, mask, toggleMask, subToggleMask);
                        }
                    }
                    return;
                }
                if (packet.data.getBoolean(AutoPortalHammerConfiguration.TARGET_AUTOPORTAL_NBT)) {
                    AutoPortalTileEntity autoPortal = resolveAutoPortal(player, packet.data, true);
                    if (autoPortal != null) AutoPortalHammerConfiguration.apply(player, autoPortal, packet.data);
                    return;
                }
                if (packet.data.getBoolean(FaithPlateHammerConfiguration.TARGET_FAITH_PLATE_NBT)) {
                    FaithPlateTileEntity faithPlate = resolveFaithPlate(player, packet.data, true);
                    if (faithPlate != null) FaithPlateHammerConfiguration.apply(faithPlate, packet.data);
                    return;
                }
                TriggerTileEntity portalTrigger = resolvePortalTrigger(player, packet.data, true);
                if (packet.data.getBoolean(PortalTriggerConfiguration.TARGET_TRIGGER_NBT)) {
                    if (portalTrigger != null) PortalTriggerConfiguration.applyHammer(portalTrigger, packet.data);
                    return;
                }
                ClipbrushZoneTileEntity clipbrush = resolveClipbrush(player, packet.data, true);
                if (packet.data.getBoolean(ClipbrushZoneConfiguration.TARGET_CLIPBRUSH_NBT)) {
                    if (clipbrush != null) ClipbrushZoneConfiguration.applyHammer(clipbrush, packet.data);
                    return;
                }
                if (packet.data.getBoolean(FizzlerPortalResetConfiguration.TARGET_FIZZLER_NBT)) {
                    if (player != null && hasTool(player, true)) {
                        BlockPos pos = BlockPos.of(packet.data.getLong(FizzlerPortalResetConfiguration.TARGET_POS_NBT));
                        if (player.distanceToSqr(pos.getX()+0.5D,pos.getY()+0.5D,pos.getZ()+0.5D) <= 144.0D) {
                            FizzlerPortalResetConfiguration.apply(player.level, packet.data);
                        }
                    }
                    return;
                }
                CubeDropperTileEntity dropper = resolveDropper(player, packet.data, true);
                if (packet.data.getBoolean(CubeDropperConfiguration.TARGET_DROPPER_NBT)) {
                    if (dropper != null) {
                        CubeDropperConfiguration.applyHammer(dropper, packet.data);
                    }
                    return;
                }
                if (player == null) return;
                if (packet.data.getBoolean(HeldCubeItemConfiguration.TARGET_HELD_CUBE_NBT)) {
                    HeldCubeItemConfiguration.apply(player, packet.data);
                    return;
                }
                Entity entity = player.level.getEntity(packet.entityId);
                if (!mayEdit(player, entity, true)) return;
                if (IcePickConfig.isChannelCapable(entity)) {
                    IcePickConfig.setChannel(entity, packet.data.getString("Channel"));
                }
                CubeTimerConfig.applySnapshot(entity, packet.data);
                RedirectionCubeConfig.applySnapshot(entity, packet.data);
                if (entity instanceof TurretEntity) {
                    IcePickConfig.setFriendNames(entity, readFriends(packet.data));
                }
            });
            context.setPacketHandled(true);
        }

        private static List<String> readFriends(CompoundNBT data) {
            List<String> friends = new ArrayList<>();
            ListNBT list = data.getList("Friends", 8);
            for (int i = 0; i < list.size() && friends.size() < 128; i++) {
                String name = list.getString(i).trim();
                if (!name.isEmpty()) friends.add(name.length() > 16 ? name.substring(0, 16) : name);
            }
            return friends;
        }
    }
    /** Client request emitted by PortalGunClient when the Hammer is held in the offhand. */
    public static final class OpenPortalGunHammerRequestPacket {
        public OpenPortalGunHammerRequestPacket() {
        }

        private static void encode(OpenPortalGunHammerRequestPacket packet, PacketBuffer buffer) {
        }

        private static OpenPortalGunHammerRequestPacket decode(PacketBuffer buffer) {
            return new OpenPortalGunHammerRequestPacket();
        }

        private static void handle(OpenPortalGunHammerRequestPacket packet,
                                   Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                CompoundNBT data = PortalGunHammerConfiguration.snapshot(player);
                if (player == null || data == null) return;
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                        new OpenScreenPacket(true, data));
            });
            context.setPacketHandled(true);
        }
    }

}
