package net.portalmod.common.sorted.lettering;

import net.glacier.init.TileEntityTypeInit;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraftforge.client.model.data.IModelData;
import net.minecraftforge.client.model.data.ModelDataMap;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.common.util.Constants;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.List;

public class LetteringHostTileEntity extends TileEntity implements ITickableTileEntity {
    public static final ModelProperty<java.util.List<LetterPart>> LETTERING_PARTS_PROPERTY = new ModelProperty<>();

    /* Performance notes: Large lettering walls used to be expensive because model data was copied every render query. */
    private static final int RAINBOW_REFRESH_INTERVAL_TICKS = 4;
    private static final int SMOOTH_PLACEMENT_UPDATE_INTERVAL_TICKS = 2;


    private final List<LetterPart> parts = new ArrayList<>();

    private List<LetterPart> cachedModelParts = Collections.emptyList();
    private IModelData cachedModelData = buildModelData(Collections.<LetterPart>emptyList());
    private VoxelShape cachedShape = VoxelShapes.empty();

    private boolean cachesDirty = true;
    private boolean cachedHasRainbowPart = false;

    private final Map<Direction, Set<Long>> occupiedCellsByFace = new EnumMap<>(Direction.class);
    private boolean occupancyDirty = true;
    private int rainbowRefreshTicker = 0;
    private int smoothPlacementRefreshTicker = 0;
    private boolean pendingSmoothPlacementUpdate = false;


    public LetteringHostTileEntity() {
        this(TileEntityTypeInit.LETTERING_HOST.get());
    }

    public LetteringHostTileEntity(TileEntityType<?> type) {
        super(type);
    }

    public List<LetterPart> getParts() {
        return Collections.unmodifiableList(parts);
    }

    public boolean addPart(LetterPart part) {
        if (part == null) return false;
        if (part.face == null) return false;
        if (part.face == Direction.UP || part.face == Direction.DOWN) return false;

        if (overlapsAnyFast(part)) {
            return false;
        }

        parts.add(part);
        addPartToOccupancy(part);
        markChangedAndUpdate();
        return true;
    }


    public boolean addPartSmooth(LetterPart part) {
        if (part == null) return false;
        if (part.face == null) return false;
        if (part.face == Direction.UP || part.face == Direction.DOWN) return false;

        if (overlapsAnyFast(part)) {
            return false;
        }

        parts.add(part);
        addPartToOccupancy(part);
        markChangedSmoothPlacement();
        return true;
    }

    private static boolean overlaps(LetterPart a, LetterPart b) {
        return a != null && a.overlaps(b);
    }

    public boolean addPartUnchecked(LetterPart part) {
        if (part == null) return false;
        parts.add(part);
        markChangedAndUpdate();
        return true;
    }

    public void clearParts() {
        if (parts.isEmpty()) {
            return;
        }

        parts.clear();
        markChangedAndUpdate();
    }

    public LetterPart getTargetedPart(Direction face, int pixelX, int pixelY) {
        for (int i = parts.size() - 1; i >= 0; i--) {
            LetterPart part = parts.get(i);
            if (part.face == face && part.containsPixel(pixelX, pixelY)) {
                return part;
            }
        }
        return null;
    }

    public boolean removePart(LetterPart part) {
        boolean removed = parts.remove(part);
        if (removed) markChangedAndUpdate();
        return removed;
    }

    public boolean isEmpty() {
        return parts.isEmpty();
    }

    public boolean hasRainbowPartCached() {
        ensureCaches();
        return cachedHasRainbowPart;
    }

    public VoxelShape getCachedShape() {
        ensureCaches();
        return cachedShape;
    }

    @Override
    public void tick() {
        if (level == null) {
            return;
        }

        if (pendingSmoothPlacementUpdate) {
            smoothPlacementRefreshTicker++;
            if (smoothPlacementRefreshTicker >= SMOOTH_PLACEMENT_UPDATE_INTERVAL_TICKS) {
                smoothPlacementRefreshTicker = 0;
                pendingSmoothPlacementUpdate = false;
                refreshLetteringModel();
            }
        } else {
            smoothPlacementRefreshTicker = 0;
        }

        if (!level.isClientSide) {
            return;
        }

        ensureCaches();

        if (!cachedHasRainbowPart) {
            rainbowRefreshTicker = 0;
            return;
        }

        /* Rainbow is the only lettering state that needs a client-side visual refresh while nothing is being edited. */
        rainbowRefreshTicker++;
        if (rainbowRefreshTicker >= RAINBOW_REFRESH_INTERVAL_TICKS) {
            rainbowRefreshTicker = 0;
            requestModelDataUpdate();

            if (level != null && worldPosition != null) {
                BlockState state = getBlockState();
                level.sendBlockUpdated(worldPosition, state, state, 2);
            }
        }
    }

    private void invalidateCaches() {
        cachesDirty = true;
        occupancyDirty = true;
    }

    private void invalidateRenderCachesOnly() {
        cachesDirty = true;
    }

    private void ensureCaches() {
        if (!cachesDirty) {
            return;
        }

        rebuildCaches();
    }

    private void rebuildCaches() {
        List<LetterPart> copied = new ArrayList<>();
        VoxelShape shape = VoxelShapes.empty();
        boolean hasRainbow = false;

        for (LetterPart part : parts) {
            if (part == null) {
                continue;
            }

            LetterPart copy = part.copy();
            copied.add(copy);

            if (copy.isRainbow()) {
                hasRainbow = true;
            }

            if (copy.face != null) {
                shape = VoxelShapes.or(shape, LetteringHostBlock.shapeForPart(copy));
            }
        }

        cachedModelParts = Collections.unmodifiableList(copied);
        cachedModelData = buildModelData(cachedModelParts);
        cachedShape = shape;
        cachedHasRainbowPart = hasRainbow;
        cachesDirty = false;
    }

    private static IModelData buildModelData(List<LetterPart> parts) {
        ModelDataMap.Builder builder = new ModelDataMap.Builder();
        builder.withInitial(LETTERING_PARTS_PROPERTY, parts == null ? Collections.<LetterPart>emptyList() : parts);
        return builder.build();
    }

    private void refreshLetteringModel() {
        ensureCaches();
        requestModelDataUpdate();

        if (level != null && worldPosition != null) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, 3);
        }
    }

    public void markChangedSmoothPlacement() {
        /* Dense pixel placement must not rebuild model/shape data immediately. */
        invalidateRenderCachesOnly();
        setChanged();
        pendingSmoothPlacementUpdate = true;
    }

    public void markChangedAndUpdate() {
        invalidateCaches();
        setChanged();
        refreshLetteringModel();
    }

    public ListNBT savePartsOnly() {
        ListNBT list = new ListNBT();
        for (LetterPart part : parts) {
            list.add(part.save());
        }
        return list;
    }

    public void loadPartsOnlyRetargeted(ListNBT list, Direction newFace) {
        parts.clear();
        occupancyDirty = true;
        if (list == null || list.isEmpty()) {
            markChangedAndUpdate();
            return;
        }

        List<LetterPart> loadedParts = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            loadedParts.add(LetterPart.load(list.getCompound(i)));
        }

        Direction oldFace = loadedParts.get(0).face;
        boolean mirrorX = needsCopyMirrorX(oldFace, newFace);

        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        for (LetterPart loaded : loadedParts) {
            minX = Math.min(minX, loaded.offsetX);
            maxX = Math.max(maxX, loaded.offsetX + loaded.scale);
        }

        for (LetterPart loaded : loadedParts) {
            int offsetX = loaded.offsetX;
            if (mirrorX) {
                offsetX = minX + maxX - (loaded.offsetX + loaded.scale);
            }

            LetterPart retargeted = new LetterPart(
                    loaded.letterId,
                    loaded.color,
                    loaded.glowing,
                    loaded.scale,
                    offsetX,
                    loaded.offsetY,
                    newFace,
                    loaded.rotation
            );
            retargeted.customColor = loaded.customColor;
            retargeted.setRainbow(loaded.isRainbow());
            if (!overlapsAny(retargeted)) {
                parts.add(retargeted);
                addPartToOccupancy(retargeted);
            }
        }
        markChangedAndUpdate();
    }

    private static boolean needsCopyMirrorX(Direction oldFace, Direction newFace) {
        if (oldFace == null || newFace == null) return false;
        if (oldFace == newFace) return false;
        if (oldFace.getAxis().isVertical() || newFace.getAxis().isVertical()) return false;

        // Must match LetteringHostTileEntityRenderer wall quad orientation: NORTH/EAST read one horizontal way; SOUTH/WEST read the opposite way.
        return wallHorizontalSign(oldFace) != wallHorizontalSign(newFace);
    }

    private static int wallHorizontalSign(Direction face) {
        switch (face) {
            case SOUTH:
            case WEST:
                return -1;
            case NORTH:
            case EAST:
            default:
                return 1;
        }
    }

    private boolean overlapsAnyFast(LetterPart part) {
        if (part == null || part.face == null) {
            return false;
        }

        ensureOccupancyIndex();

        Set<Long> occupied = occupiedCellsByFace.get(part.face);
        if (occupied == null || occupied.isEmpty()) {
            return false;
        }

        LetterPart.HitBounds bounds = part.getHitBounds();
        for (int x = bounds.minX; x < bounds.maxX; x++) {
            for (int y = bounds.minY; y < bounds.maxY; y++) {
                if (occupied.contains(packCell(x, y))) {
                    return true;
                }
            }
        }

        return false;
    }

    private void ensureOccupancyIndex() {
        if (!occupancyDirty) {
            return;
        }

        rebuildOccupancyIndex();
    }

    private void rebuildOccupancyIndex() {
        occupiedCellsByFace.clear();

        for (LetterPart part : parts) {
            addPartToOccupancy(part);
        }

        occupancyDirty = false;
    }

    private void addPartToOccupancy(LetterPart part) {
        if (part == null || part.face == null) {
            return;
        }

        Set<Long> occupied = occupiedCellsByFace.computeIfAbsent(part.face, key -> new HashSet<>());
        LetterPart.HitBounds bounds = part.getHitBounds();

        for (int x = bounds.minX; x < bounds.maxX; x++) {
            for (int y = bounds.minY; y < bounds.maxY; y++) {
                occupied.add(packCell(x, y));
            }
        }

        occupancyDirty = false;
    }

    private static long packCell(int x, int y) {
        return (((long) x) << 32) ^ (y & 0xFFFFFFFFL);
    }

    private boolean overlapsAny(LetterPart part) {
        return overlapsAnyFast(part);
    }

    public void loadPartsOnly(ListNBT list) {
        parts.clear();
        if (list != null) {
            for (int i = 0; i < list.size(); i++) {
                parts.add(LetterPart.load(list.getCompound(i)));
            }
        }
        markChangedAndUpdate();
    }

    @Override
    public IModelData getModelData() {
        ensureCaches();
        return cachedModelData;
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        ListNBT list = new ListNBT();
        for (LetterPart part : parts) {
            list.add(part.save());
        }
        tag.put("Parts", list);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        parts.clear();
        ListNBT list = tag.getList("Parts", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            parts.add(LetterPart.load(list.getCompound(i)));
        }

        // NBT deserialization must be side-effect free.  A chunk being loaded is already going to
        // build this model from getModelData(); sending a block update here caused an immediate
        // second render/update pass for every Lettering Host and also dirtied server chunks while
        // they were merely being read from disk.  Live edit paths still call refreshLetteringModel.
        invalidateCaches();
    }

    @Override
    public CompoundNBT getUpdateTag() {
        return save(new CompoundNBT());
    }

    @Nullable
    @Override
    public SUpdateTileEntityPacket getUpdatePacket() {
        return new SUpdateTileEntityPacket(this.worldPosition, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SUpdateTileEntityPacket pkt) {
        load(getBlockState(), pkt.getTag());
        refreshLetteringModel();
    }
}
