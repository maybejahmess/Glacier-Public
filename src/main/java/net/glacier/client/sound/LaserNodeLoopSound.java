package net.glacier.client.sound;

import net.glacier.common.sorted.laser.LaserCatcherBlock;
import net.glacier.common.sorted.laser.LaserCatcherTileEntity;
import net.glacier.common.sorted.laser.LaserRelayBlock;
import net.glacier.common.sorted.laser.LaserRelayTileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.client.audio.TickableSound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class LaserNodeLoopSound extends TickableSound {
    private final TileEntity tileEntity;

    public LaserNodeLoopSound(TileEntity tileEntity, SoundEvent sound) {
        super(sound, SoundCategory.BLOCKS);
        this.tileEntity = tileEntity;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.5F;
        this.pitch = 1.0F;
        this.updatePosition();
    }

    @Override
    public void tick() {
        if (this.tileEntity == null || this.tileEntity.isRemoved() || this.tileEntity.getLevel() == null || !this.isNodeEnabled()) {
            this.stop();
            return;
        }
        this.updatePosition();
    }

    private boolean isNodeEnabled() {
        BlockState state = this.tileEntity.getBlockState();
        if (this.tileEntity instanceof LaserCatcherTileEntity && state.getBlock() instanceof LaserCatcherBlock) {
            return state.getValue(LaserCatcherBlock.ENABLED);
        }
        if (this.tileEntity instanceof LaserRelayTileEntity && state.getBlock() instanceof LaserRelayBlock) {
            return state.getValue(LaserRelayBlock.ENABLED);
        }
        return false;
    }

    private void updatePosition() {
        BlockPos pos = this.tileEntity.getBlockPos();
        this.x = pos.getX() + 0.5D;
        this.y = pos.getY() + 0.5D;
        this.z = pos.getZ() + 0.5D;
    }
}
