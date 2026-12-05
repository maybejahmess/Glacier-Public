package net.glacier.common.sorted.button;

import net.glacier.init.TileEntityTypeInit;
import net.glacier.util.CubeDropperConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class CubeSpecificSuperButtonTileEntity extends TileEntity {
    private final List<String> allowedCubeIds = new ArrayList<>();
    private int selectionSlots = 1;

    public CubeSpecificSuperButtonTileEntity() {
        super(TileEntityTypeInit.CUBE_SPECIFIC_SUPER_BUTTON.get());
    }

    public List<String> getAllowedCubeIds() {
        return new ArrayList<>(this.allowedCubeIds);
    }

    public int getSelectionSlots() {
        return Math.max(1, Math.min(CubeDropperConfiguration.MAX_SELECTED_CUBES, this.selectionSlots));
    }

    public void setSelectionSlots(int selectionSlots) {
        this.selectionSlots = Math.max(1, Math.min(CubeDropperConfiguration.MAX_SELECTED_CUBES, selectionSlots));
        this.setChanged();
    }

    public boolean hasCubeFilter() {
        return !this.allowedCubeIds.isEmpty();
    }

    public boolean allowsCubeId(String entityId) {
        return entityId != null && this.allowedCubeIds.contains(entityId);
    }

    public void setAllowedCubeIds(List<String> ids) {
        replaceSelection(ids);
        this.setChanged();
    }

    private void replaceSelection(List<String> ids) {
        this.allowedCubeIds.clear();
        if (ids == null) return;
        Set<String> unique = new LinkedHashSet<>();
        for (String raw : ids) {
            if (unique.size() >= CubeDropperConfiguration.MAX_SELECTED_CUBES) break;
            if (raw == null) continue;
            String id = raw.trim();
            if (!id.isEmpty()) unique.add(id);
        }
        this.allowedCubeIds.addAll(unique);
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        CubeDropperConfiguration.writeSelectionList(tag, this.allowedCubeIds);
        tag.putInt(CubeSpecificSuperButtonConfiguration.SELECTION_SLOTS_NBT, getSelectionSlots());
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        replaceSelection(CubeDropperConfiguration.readSelectionList(tag));
        this.selectionSlots = tag.contains(CubeSpecificSuperButtonConfiguration.SELECTION_SLOTS_NBT)
                ? Math.max(1, Math.min(CubeDropperConfiguration.MAX_SELECTED_CUBES,
                tag.getInt(CubeSpecificSuperButtonConfiguration.SELECTION_SLOTS_NBT)))
                : Math.max(1, this.allowedCubeIds.size());
    }
}
