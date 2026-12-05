package net.glacier.network;

import net.glacier.Glacier;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneSelectionClient;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneTileEntity;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.glacier.common.sorted.clipbrush.ClipbrushPassage;
import net.glacier.common.sorted.trigger.TriggerQuarterFieldAccess;
import net.glacier.init.ItemInit;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import net.portalmod.common.items.WrenchItem;
import net.portalmod.common.sorted.trigger.TriggerSelectionServer;
import net.portalmod.common.sorted.trigger.TriggerTileEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** Dedicated Glacier boundary packets for Clipbrush and quarter-grid PortalMod Triggers. */
public final class ClipbrushNetwork {
    private static final String PROTOCOL = "5";
    private static int id;
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Glacier.MODID, "clipbrush_zone"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static final Map<UUID, BlockPos> ACTIVE_SELECTIONS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> ACTIVE_BOUNDARIES = new ConcurrentHashMap<>();
    /** Present only while the active selection is an Entrance/Exit patch rather than the boundary itself. */
    private static final Map<UUID, ClipbrushPassage.Type> ACTIVE_PASSAGE_TYPES = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> ACTIVE_PASSAGE_INDICES = new ConcurrentHashMap<>();

    private ClipbrushNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(id++, StartSelectionRequestPacket.class, StartSelectionRequestPacket::encode, StartSelectionRequestPacket::decode, StartSelectionRequestPacket::handle);
        CHANNEL.registerMessage(id++, StartSelectionPacket.class, StartSelectionPacket::encode, StartSelectionPacket::decode, StartSelectionPacket::handle);
        CHANNEL.registerMessage(id++, EndSelectionPacket.class, EndSelectionPacket::encode, EndSelectionPacket::decode, EndSelectionPacket::handle);
        CHANNEL.registerMessage(id++, AbortSelectionPacket.class, AbortSelectionPacket::encode, AbortSelectionPacket::decode, AbortSelectionPacket::handle);
        CHANNEL.registerMessage(id++, EndTriggerSelectionPacket.class, EndTriggerSelectionPacket::encode, EndTriggerSelectionPacket::decode, EndTriggerSelectionPacket::handle);
        CHANNEL.registerMessage(id++, StartPassageSelectionRequestPacket.class, StartPassageSelectionRequestPacket::encode, StartPassageSelectionRequestPacket::decode, StartPassageSelectionRequestPacket::handle);
        CHANNEL.registerMessage(id++, StartPassageSelectionPacket.class, StartPassageSelectionPacket::encode, StartPassageSelectionPacket::decode, StartPassageSelectionPacket::handle);
        CHANNEL.registerMessage(id++, EndPassageSelectionPacket.class, EndPassageSelectionPacket::encode, EndPassageSelectionPacket::decode, EndPassageSelectionPacket::handle);
        CHANNEL.registerMessage(id++, RemoveLastPassagePacket.class, RemoveLastPassagePacket::encode, RemoveLastPassagePacket::decode, RemoveLastPassagePacket::handle);
        CHANNEL.registerMessage(id++, SetHammerCollisionBypassPacket.class, SetHammerCollisionBypassPacket::encode, SetHammerCollisionBypassPacket::decode, SetHammerCollisionBypassPacket::handle);
    }

    public static boolean isSelecting(ServerPlayerEntity player) {
        if (player == null) return false;
        UUID id = player.getUUID();
        BlockPos active = ACTIVE_SELECTIONS.get(id);
        if (active == null) return false;
        TileEntity tile = player.level == null ? null : player.level.getBlockEntity(active);
        if (!(tile instanceof ClipbrushZoneTileEntity) || tile.isRemoved()) {
            clearSelection(id);
            return false;
        }
        int boundary = ACTIVE_BOUNDARIES.getOrDefault(id, -1);
        if (boundary < 0 || boundary >= ((ClipbrushZoneTileEntity)tile).getBoundaryCount()) {
            clearSelection(id);
            return false;
        }
        ClipbrushPassage.Type type=ACTIVE_PASSAGE_TYPES.get(id);
        if(type!=null){
            int index=ACTIVE_PASSAGE_INDICES.getOrDefault(id,-1);
            int count=((ClipbrushZoneTileEntity)tile).getPassageCount(boundary,type);
            if(index<0||index>count||index>=net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration.MAX_PASSAGES_PER_TYPE){clearSelection(id);return false;}
        }
        return true;
    }

    public static boolean startSelection(ServerPlayerEntity player, ClipbrushZoneTileEntity zone) {
        return startSelection(player, zone, 0);
    }

    public static boolean startSelection(ServerPlayerEntity player, ClipbrushZoneTileEntity zone, int boundary) {
        if (!mayConfigure(player, zone) || boundary < 0 || boundary >= zone.getBoundaryCount()) return false;
        UUID id=player.getUUID();
        ACTIVE_SELECTIONS.put(id, zone.getBlockPos());
        ACTIVE_BOUNDARIES.put(id, boundary);
        ACTIVE_PASSAGE_TYPES.remove(id); ACTIVE_PASSAGE_INDICES.remove(id);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StartSelectionPacket(zone.getBlockPos(), boundary));
        return true;
    }

    private static boolean holdingBoundaryTool(ServerPlayerEntity player) {
        return player != null && (player.getMainHandItem().getItem() == ItemInit.HAMMER.get()
                || player.getOffhandItem().getItem() == ItemInit.HAMMER.get()
                || WrenchItem.holdingWrench(player));
    }

    private static boolean holdingHammer(ServerPlayerEntity player){
        return player!=null&&(player.getMainHandItem().getItem()==ItemInit.HAMMER.get()
                ||player.getOffhandItem().getItem()==ItemInit.HAMMER.get());
    }

    /** A disconnected player must not leave a stale active selection in static session maps. */
    public static void clearPlayerSession(UUID playerId) {
        clearSelection(playerId);
    }

    private static void clearSelection(UUID id){
        if(id==null)return;ACTIVE_SELECTIONS.remove(id);ACTIVE_BOUNDARIES.remove(id);
        ACTIVE_PASSAGE_TYPES.remove(id);ACTIVE_PASSAGE_INDICES.remove(id);
    }

    public static boolean startPassageSelection(ServerPlayerEntity player,ClipbrushZoneTileEntity zone,int boundary,
                                                ClipbrushPassage.Type type,int index){
        if(player==null||zone==null||type==null||!holdingHammer(player)||!mayConfigure(player,zone)
                ||boundary<0||boundary>=zone.getBoundaryCount()||!zone.hasField(boundary))return false;
        int count=zone.getPassageCount(boundary,type);
        if(index<0||index>count||index>=net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration.MAX_PASSAGES_PER_TYPE)return false;
        UUID id=player.getUUID();ACTIVE_SELECTIONS.put(id,zone.getBlockPos());ACTIVE_BOUNDARIES.put(id,boundary);
        ACTIVE_PASSAGE_TYPES.put(id,type);ACTIVE_PASSAGE_INDICES.put(id,index);
        CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new StartPassageSelectionPacket(zone.getBlockPos(),boundary,type,index));
        return true;
    }

    private static boolean mayConfigure(ServerPlayerEntity player, ClipbrushZoneTileEntity zone) {
        if (player == null || zone == null || zone.getLevel() != player.level || !holdingBoundaryTool(player)) return false;
        BlockPos pos = zone.getBlockPos();
        return player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 144;
    }

    private static ClipbrushZoneTileEntity resolve(ServerPlayerEntity player, BlockPos pos) {
        if (player == null || pos == null || !holdingBoundaryTool(player)
                || player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > 144) return null;
        TileEntity tile = player.level.getBlockEntity(pos);
        return tile instanceof ClipbrushZoneTileEntity ? (ClipbrushZoneTileEntity)tile : null;
    }

    private static ClipbrushZoneTileEntity resolveActiveSelection(ServerPlayerEntity player, BlockPos pos, int boundary) {
        if (player == null || pos == null || !holdingBoundaryTool(player)) return null;
        UUID id = player.getUUID();
        BlockPos active = ACTIVE_SELECTIONS.get(id);
        Integer activeBoundary = ACTIVE_BOUNDARIES.get(id);
        if (active == null || !active.equals(pos) || activeBoundary == null || activeBoundary != boundary
                || ACTIVE_PASSAGE_TYPES.containsKey(id)) return null;
        TileEntity tile = player.level.getBlockEntity(pos);
        if (!(tile instanceof ClipbrushZoneTileEntity)) return null;
        ClipbrushZoneTileEntity zone = (ClipbrushZoneTileEntity)tile;
        return boundary >= 0 && boundary < zone.getBoundaryCount() ? zone : null;
    }

    private static boolean validQ(int value) {
        return Math.abs(value) <= ((ClipbrushZoneSelectionClient.MAX_DISTANCE_FROM_BLOCK - 1) * 4);
    }
    private static boolean validSize(int a, int b) {
        return Math.abs(a - b) <= ((ClipbrushZoneSelectionClient.MAX_FIELD_SIZE - 1) * 4);
    }
    private static boolean validField(int sx, int sy, int sz, int ex, int ey, int ez) {
        return validQ(sx) && validQ(sy) && validQ(sz) && validQ(ex) && validQ(ey) && validQ(ez)
                && validSize(sx, ex) && validSize(sy, ey) && validSize(sz, ez);
    }
    private static boolean validPassageCoordinate(int value) {
        return Math.abs(value) <= (ClipbrushZoneSelectionClient.MAX_DISTANCE_FROM_BLOCK * ClipbrushPassage.PIXEL_GRID);
    }
    private static boolean validPassageSize(int a,int b) {
        return Math.abs(a-b) <= (ClipbrushZoneSelectionClient.MAX_FIELD_SIZE * ClipbrushPassage.PIXEL_GRID);
    }
    private static boolean validPassage(int sx,int sy,int sz,int ex,int ey,int ez) {
        return validPassageCoordinate(sx)&&validPassageCoordinate(sy)&&validPassageCoordinate(sz)
                &&validPassageCoordinate(ex)&&validPassageCoordinate(ey)&&validPassageCoordinate(ez)
                &&validPassageSize(sx,ex)&&validPassageSize(sy,ey)&&validPassageSize(sz,ez);
    }

    private static ClipbrushZoneTileEntity resolvePassageSelection(ServerPlayerEntity player,BlockPos pos,int boundary,
                                                                    ClipbrushPassage.Type type,int index){
        if(player==null||pos==null||type==null||!holdingHammer(player))return null;UUID id=player.getUUID();
        if(!pos.equals(ACTIVE_SELECTIONS.get(id))||ACTIVE_BOUNDARIES.getOrDefault(id,-1)!=boundary
                ||ACTIVE_PASSAGE_TYPES.get(id)!=type||ACTIVE_PASSAGE_INDICES.getOrDefault(id,-1)!=index)return null;
        TileEntity tile=player.level.getBlockEntity(pos);if(!(tile instanceof ClipbrushZoneTileEntity))return null;
        ClipbrushZoneTileEntity zone=(ClipbrushZoneTileEntity)tile;
        return boundary>=0&&boundary<zone.getBoundaryCount()&&zone.hasField(boundary)?zone:null;
    }

    public static final class StartSelectionRequestPacket {
        private final BlockPos pos;
        private final int boundary;
        public StartSelectionRequestPacket(BlockPos pos, int boundary) { this.pos = pos; this.boundary = boundary; }
        /** Legacy callers edit boundary #1. */
        public StartSelectionRequestPacket(BlockPos pos) { this(pos, 0); }
        private static void encode(StartSelectionRequestPacket packet, PacketBuffer buffer) {
            buffer.writeBlockPos(packet.pos); buffer.writeVarInt(packet.boundary);
        }
        private static StartSelectionRequestPacket decode(PacketBuffer buffer) {
            return new StartSelectionRequestPacket(buffer.readBlockPos(), buffer.readVarInt());
        }
        private static void handle(StartSelectionRequestPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                ClipbrushZoneTileEntity zone = resolve(player, packet.pos);
                if (zone != null) startSelection(player, zone, packet.boundary);
            });
            context.setPacketHandled(true);
        }
    }

    public static final class StartSelectionPacket {
        private final BlockPos pos;
        private final int boundary;
        public StartSelectionPacket(BlockPos pos, int boundary) { this.pos = pos; this.boundary = boundary; }
        private static void encode(StartSelectionPacket packet, PacketBuffer buffer) {
            buffer.writeBlockPos(packet.pos); buffer.writeVarInt(packet.boundary);
        }
        private static StartSelectionPacket decode(PacketBuffer buffer) {
            return new StartSelectionPacket(buffer.readBlockPos(), buffer.readVarInt());
        }
        private static void handle(StartSelectionPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> net.glacier.client.clipbrush.ClipbrushZoneClientPacketHandler.startSelection(packet.pos, packet.boundary)));
            context.setPacketHandled(true);
        }
    }

    public static final class EndSelectionPacket {
        private final BlockPos pos;
        private final int boundary, sx, sy, sz, ex, ey, ez;
        public EndSelectionPacket(BlockPos pos, int boundary, int sx, int sy, int sz, int ex, int ey, int ez) {
            this.pos = pos; this.boundary = boundary;
            this.sx = sx; this.sy = sy; this.sz = sz; this.ex = ex; this.ey = ey; this.ez = ez;
        }
        private static void encode(EndSelectionPacket packet, PacketBuffer buffer) {
            buffer.writeBlockPos(packet.pos); buffer.writeVarInt(packet.boundary);
            buffer.writeInt(packet.sx); buffer.writeInt(packet.sy); buffer.writeInt(packet.sz);
            buffer.writeInt(packet.ex); buffer.writeInt(packet.ey); buffer.writeInt(packet.ez);
        }
        private static EndSelectionPacket decode(PacketBuffer buffer) {
            return new EndSelectionPacket(buffer.readBlockPos(), buffer.readVarInt(), buffer.readInt(), buffer.readInt(),
                    buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readInt());
        }
        private static void handle(EndSelectionPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null) return;
                UUID id = player.getUUID();
                ClipbrushZoneTileEntity zone = resolveActiveSelection(player, packet.pos, packet.boundary);
                if (zone == null || !validField(packet.sx, packet.sy, packet.sz, packet.ex, packet.ey, packet.ez)) {
                    clearSelection(id); return;
                }
                // Passage coordinates belong to the old boundary geometry.
                zone.clearPassages(packet.boundary);
                zone.setQuarterField(packet.boundary, packet.sx, packet.sy, packet.sz, packet.ex, packet.ey, packet.ez);
                clearSelection(id);
            });
            context.setPacketHandled(true);
        }
    }

    public static final class StartPassageSelectionRequestPacket {
        private final BlockPos pos;private final int boundary,index;private final ClipbrushPassage.Type type;
        public StartPassageSelectionRequestPacket(BlockPos pos,int boundary,ClipbrushPassage.Type type,int index){this.pos=pos;this.boundary=boundary;this.type=type;this.index=index;}
        private static void encode(StartPassageSelectionRequestPacket p,PacketBuffer b){b.writeBlockPos(p.pos);b.writeVarInt(p.boundary);b.writeBoolean(p.type==ClipbrushPassage.Type.EXIT);b.writeVarInt(p.index);}
        private static StartPassageSelectionRequestPacket decode(PacketBuffer b){return new StartPassageSelectionRequestPacket(b.readBlockPos(),b.readVarInt(),b.readBoolean()?ClipbrushPassage.Type.EXIT:ClipbrushPassage.Type.ENTRANCE,b.readVarInt());}
        private static void handle(StartPassageSelectionRequestPacket p,Supplier<NetworkEvent.Context>s){NetworkEvent.Context c=s.get();c.enqueueWork(()->{ServerPlayerEntity player=c.getSender();ClipbrushZoneTileEntity zone=resolve(player,p.pos);if(zone!=null)startPassageSelection(player,zone,p.boundary,p.type,p.index);});c.setPacketHandled(true);}
    }

    public static final class StartPassageSelectionPacket {
        private final BlockPos pos;private final int boundary,index;private final ClipbrushPassage.Type type;
        public StartPassageSelectionPacket(BlockPos pos,int boundary,ClipbrushPassage.Type type,int index){this.pos=pos;this.boundary=boundary;this.type=type;this.index=index;}
        private static void encode(StartPassageSelectionPacket p,PacketBuffer b){b.writeBlockPos(p.pos);b.writeVarInt(p.boundary);b.writeBoolean(p.type==ClipbrushPassage.Type.EXIT);b.writeVarInt(p.index);}
        private static StartPassageSelectionPacket decode(PacketBuffer b){return new StartPassageSelectionPacket(b.readBlockPos(),b.readVarInt(),b.readBoolean()?ClipbrushPassage.Type.EXIT:ClipbrushPassage.Type.ENTRANCE,b.readVarInt());}
        private static void handle(StartPassageSelectionPacket p,Supplier<NetworkEvent.Context>s){NetworkEvent.Context c=s.get();c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->net.glacier.client.clipbrush.ClipbrushZoneClientPacketHandler.startPassageSelection(p.pos,p.boundary,p.type,p.index)));c.setPacketHandled(true);}
    }

    public static final class EndPassageSelectionPacket {
        private final BlockPos pos;private final int boundary,index,sx,sy,sz,ex,ey,ez;private final ClipbrushPassage.Type type;private final Direction face;
        public EndPassageSelectionPacket(BlockPos pos,int boundary,ClipbrushPassage.Type type,int index,Direction face,int sx,int sy,int sz,int ex,int ey,int ez){this.pos=pos;this.boundary=boundary;this.type=type;this.index=index;this.face=face;this.sx=sx;this.sy=sy;this.sz=sz;this.ex=ex;this.ey=ey;this.ez=ez;}
        private static void encode(EndPassageSelectionPacket p,PacketBuffer b){b.writeBlockPos(p.pos);b.writeVarInt(p.boundary);b.writeBoolean(p.type==ClipbrushPassage.Type.EXIT);b.writeVarInt(p.index);b.writeVarInt(p.face.get3DDataValue());b.writeInt(p.sx);b.writeInt(p.sy);b.writeInt(p.sz);b.writeInt(p.ex);b.writeInt(p.ey);b.writeInt(p.ez);}
        private static EndPassageSelectionPacket decode(PacketBuffer b){return new EndPassageSelectionPacket(b.readBlockPos(),b.readVarInt(),b.readBoolean()?ClipbrushPassage.Type.EXIT:ClipbrushPassage.Type.ENTRANCE,b.readVarInt(),Direction.from3DDataValue(b.readVarInt()),b.readInt(),b.readInt(),b.readInt(),b.readInt(),b.readInt(),b.readInt());}
        private static void handle(EndPassageSelectionPacket p,Supplier<NetworkEvent.Context>s){NetworkEvent.Context c=s.get();c.enqueueWork(()->{ServerPlayerEntity player=c.getSender();if(player==null)return;UUID id=player.getUUID();ClipbrushZoneTileEntity zone=resolvePassageSelection(player,p.pos,p.boundary,p.type,p.index);if(zone==null||!validPassage(p.sx,p.sy,p.sz,p.ex,p.ey,p.ez)){clearSelection(id);return;}ClipbrushPassage passage=new ClipbrushPassage(p.type,p.face,p.sx,p.sy,p.sz,p.ex,p.ey,p.ez);zone.setPassage(p.boundary,p.type,p.index,passage);clearSelection(id);});c.setPacketHandled(true);}
    }

    public static final class RemoveLastPassagePacket {
        private final BlockPos pos;private final int boundary;private final ClipbrushPassage.Type type;
        public RemoveLastPassagePacket(BlockPos pos,int boundary,ClipbrushPassage.Type type){this.pos=pos;this.boundary=boundary;this.type=type;}
        private static void encode(RemoveLastPassagePacket p,PacketBuffer b){b.writeBlockPos(p.pos);b.writeVarInt(p.boundary);b.writeBoolean(p.type==ClipbrushPassage.Type.EXIT);}
        private static RemoveLastPassagePacket decode(PacketBuffer b){return new RemoveLastPassagePacket(b.readBlockPos(),b.readVarInt(),b.readBoolean()?ClipbrushPassage.Type.EXIT:ClipbrushPassage.Type.ENTRANCE);}
        private static void handle(RemoveLastPassagePacket p,Supplier<NetworkEvent.Context>s){NetworkEvent.Context c=s.get();c.enqueueWork(()->{ServerPlayerEntity player=c.getSender();ClipbrushZoneTileEntity zone=resolve(player,p.pos);if(zone!=null&&holdingHammer(player)&&p.boundary>=0&&p.boundary<zone.getBoundaryCount())zone.removeLastPassage(p.boundary,p.type);});c.setPacketHandled(true);}
    }


    /** Client -> server mapper-session toggle for ignoring Clipbrush player collision while a Hammer is equipped. */
    public static final class SetHammerCollisionBypassPacket {
        private final boolean bypass;
        public SetHammerCollisionBypassPacket(boolean bypass) { this.bypass = bypass; }
        private static void encode(SetHammerCollisionBypassPacket packet, PacketBuffer buffer) { buffer.writeBoolean(packet.bypass); }
        private static SetHammerCollisionBypassPacket decode(PacketBuffer buffer) { return new SetHammerCollisionBypassPacket(buffer.readBoolean()); }
        private static void handle(SetHammerCollisionBypassPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null) return;
                boolean enabled = packet.bypass && holdingHammer(player);
                ClipbrushZoneManager.setHammerCollisionBypass(player, enabled);
            });
            context.setPacketHandled(true);
        }
    }

    public static final class EndTriggerSelectionPacket {
        private final BlockPos pos;
        private final int boundary, sx, sy, sz, ex, ey, ez;
        public EndTriggerSelectionPacket(BlockPos pos, int boundary, int sx, int sy, int sz, int ex, int ey, int ez) {
            this.pos = pos; this.boundary = boundary;
            this.sx = sx; this.sy = sy; this.sz = sz; this.ex = ex; this.ey = ey; this.ez = ez;
        }
        private static void encode(EndTriggerSelectionPacket packet, PacketBuffer buffer) {
            buffer.writeBlockPos(packet.pos); buffer.writeVarInt(packet.boundary);
            buffer.writeInt(packet.sx); buffer.writeInt(packet.sy); buffer.writeInt(packet.sz);
            buffer.writeInt(packet.ex); buffer.writeInt(packet.ey); buffer.writeInt(packet.ez);
        }
        private static EndTriggerSelectionPacket decode(PacketBuffer buffer) {
            return new EndTriggerSelectionPacket(buffer.readBlockPos(), buffer.readVarInt(), buffer.readInt(), buffer.readInt(),
                    buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readInt());
        }
        private static void handle(EndTriggerSelectionPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null || !validField(packet.sx, packet.sy, packet.sz, packet.ex, packet.ey, packet.ez)) return;
                TriggerTileEntity active = TriggerSelectionServer.TRIGGER_PER_PLAYER.get(player);
                if (active == null || active.isRemoved() || !active.getBlockPos().equals(packet.pos)
                        || !(active instanceof TriggerQuarterFieldAccess)) return;
                TriggerQuarterFieldAccess access = (TriggerQuarterFieldAccess)active;
                if (packet.boundary < 0 || packet.boundary >= access.glacier$getBoundaryCount()) return;
                access.glacier$setQuarterField(packet.boundary, packet.sx, packet.sy, packet.sz, packet.ex, packet.ey, packet.ez);
                BlockState state = player.level.getBlockState(packet.pos);
                player.level.sendBlockUpdated(packet.pos, state, state, 3);
                TriggerSelectionServer.endConfiguration(player);
            });
            context.setPacketHandled(true);
        }
    }

    public static final class AbortSelectionPacket {
        private final BlockPos pos;
        public AbortSelectionPacket(BlockPos pos) { this.pos = pos; }
        private static void encode(AbortSelectionPacket packet, PacketBuffer buffer) { buffer.writeBlockPos(packet.pos); }
        private static AbortSelectionPacket decode(PacketBuffer buffer) { return new AbortSelectionPacket(buffer.readBlockPos()); }
        private static void handle(AbortSelectionPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null) return;
                UUID id = player.getUUID();
                BlockPos active = ACTIVE_SELECTIONS.get(id);
                if (active != null && active.equals(packet.pos)) {
                    clearSelection(id);
                }
            });
            context.setPacketHandled(true);
        }
    }
}
