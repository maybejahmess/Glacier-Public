package net.portalmod.common.sorted.lettering;

import net.glacier.init.TileEntityTypeInit;
import net.glacier.util.DyedFizzlerUtil;
import net.minecraft.item.DyeColor;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockState;

import javax.annotation.Nullable;

public class LetteringTileEntity extends TileEntity {
    private String letterId = "a";
    private DyeColor color = DyeColor.WHITE;
    private boolean glowing = false;
    private int scale = 16;
    private int offsetX = 0;
    private int offsetY = 0;

    public LetteringTileEntity() {
        this(TileEntityTypeInit.LETTERING.get());
    }

    public LetteringTileEntity(TileEntityType<?> type) {
        super(type);
    }
    public void setup(String letterId, int scale, int offsetX, int offsetY) {
        this.letterId = letterId == null ? "a" : letterId;

        if (!LetteringCD4017BECompat.allowMicroPlacement()) {
            this.scale = 16;
            this.offsetX = 0;
            this.offsetY = 0;
        } else {
            this.scale = clamp(scale, 1, 16);
            this.offsetX = clamp(offsetX, 0, 16 - this.scale);
            this.offsetY = clamp(offsetY, 0, 16 - this.scale);
        }

        setChangedAndUpdate();
    }



    public String getLetterId() {
        return letterId;
    }

    public DyeColor getColor() {
        return color;
    }

    public int getColorRgb() {
        return DyedFizzlerUtil.getRgb(color);
    }

    public void setColor(DyeColor color) {
        this.color = color == null ? DyeColor.WHITE : color;
        setChangedAndUpdate();
    }

    public boolean isGlowing() {
        return glowing;
    }

    public void toggleGlowing() {
        this.glowing = !this.glowing;
        setChangedAndUpdate();
    }

    public int getScale() {
        return scale;
    }

    public int getOffsetX() {
        return offsetX;
    }

    public int getOffsetY() {
        return offsetY;
    }

    private void setChangedAndUpdate() {
        setChanged();
        if (level != null && worldPosition != null) {
            BlockState state = level.getBlockState(worldPosition);
            level.sendBlockUpdated(worldPosition, state, state, 3);
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.putString("Letter", this.letterId);
        tag.putString("Color", this.color.getName());
        tag.putBoolean("Glowing", this.glowing);
        tag.putInt("Scale", this.scale);
        tag.putInt("OffsetX", this.offsetX);
        tag.putInt("OffsetY", this.offsetY);
        return tag;
    }
    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        this.letterId = tag.contains("Letter") ? tag.getString("Letter") : "a";
        this.color = DyeColor.byName(tag.getString("Color"), DyeColor.WHITE);
        this.glowing = tag.getBoolean("Glowing");

        if (!LetteringCD4017BECompat.allowMicroPlacement()) {
            this.scale = 16;
            this.offsetX = 0;
            this.offsetY = 0;
        } else {
            this.scale = clamp(tag.contains("Scale") ? tag.getInt("Scale") : 16, 1, 16);
            this.offsetX = clamp(tag.getInt("OffsetX"), 0, 16 - this.scale);
            this.offsetY = clamp(tag.getInt("OffsetY"), 0, 16 - this.scale);
        }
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
    }
}
