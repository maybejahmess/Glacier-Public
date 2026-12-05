package net.glacier.common.sorted.laser;

import net.glacier.init.SoundInit;
import net.glacier.init.TileEntityTypeInit;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;

public class LaserRelayTileEntity extends TileEntity implements ITickableTileEntity {
    private static final int LASER_TOUCH_TIMEOUT_TICKS = 6;
    private static final double LASER_CLIENT_RENDER_VIEW_DISTANCE = 512.0D;
    private static final float CLIENT_RELAY_SPIN_STEP = 0.26927860F;
    private static final float TWO_PI = 6.2831855F;

    private int laserCount = 0;
    private long lastLaserTouchTick = Long.MIN_VALUE;
    private int clientRenderActiveTicks = 0;
    private float clientRelaySpinAngle = 0.0F;

    public LaserRelayTileEntity() {
        super(TileEntityTypeInit.LASER_RELAY.get());
    }

    public void addLaser() {
        int oldCount = this.laserCount;
        this.laserCount = Math.max(0, this.laserCount) + 1;
        touchLaser();
        if (oldCount <= 0) updateState(true);
    }

    public void touchLaser() {
        if (this.level == null || this.level.isClientSide) return;
        this.lastLaserTouchTick = this.level.getGameTime();
        if (this.laserCount <= 0) {
            this.laserCount = 1;
            updateState(true);
        }
    }

    public void removeLaser() {
        this.laserCount--;
        if (this.laserCount <= 0) {
            this.laserCount = 0;
            this.lastLaserTouchTick = Long.MIN_VALUE;
            updateState(false);
        }
    }

    private void updateState(boolean enabled) {
        World world = this.level;
        if (world == null || world.isClientSide) return;
        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof LaserRelayBlock)) return;
        if (state.getValue(LaserRelayBlock.ENABLED) != enabled) {
            world.playSound(null, this.worldPosition, enabled ? SoundInit.LASER_NODE_ACTIVATE.get() : SoundInit.LASER_NODE_DEACTIVATE.get(), SoundCategory.BLOCKS, 0.3F, 1.0F);
            BlockState newState = state.setValue(LaserRelayBlock.ENABLED, enabled);
            // Use full block update flags so the client tile renderer sees ENABLED changes immediately.
            world.setBlock(this.worldPosition, newState, 3);
            LaserAntlineUtil.updateAntlineNeighbors(world, this.worldPosition, newState.getBlock());
        }
        // laserCount/lastLaserTouchTick are deliberately transient (save() writes their neutral
        // values), so touching an already-correct node must not dirty its chunk for the next world
        // save.  A real ENABLED block-state transition above already marks the chunk dirty itself.
    }


    @Override
    public void tick() {
        if (this.level == null) return;

        if (!this.level.isClientSide) {
            BlockState state = this.getBlockState();
            if (state.getBlock() instanceof LaserRelayBlock && state.getValue(LaserRelayBlock.ENABLED)) {
                long now = this.level.getGameTime();
                if (this.lastLaserTouchTick == Long.MIN_VALUE || now - this.lastLaserTouchTick > LASER_TOUCH_TIMEOUT_TICKS) {
                    this.laserCount = 0;
                    updateState(false);
                }
            }
            return;
        }

        boolean enabled = isEnabledBlockState();
        if (enabled) {
            this.clientRenderActiveTicks = 4;
            this.clientRelaySpinAngle = wrapClientRelaySpin(this.clientRelaySpinAngle - CLIENT_RELAY_SPIN_STEP);
        } else if (this.clientRenderActiveTicks > 0) {
            this.clientRenderActiveTicks--;
        }

        final boolean shouldSing = enabled;
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> net.glacier.client.sound.LaserNodeSoundClient.tick(this, shouldSing));
    }

    public float getClientRelaySpinAngle(float partialTicks) {
        if (this.level != null && this.level.isClientSide && isEnabledBlockState()) {
            return wrapClientRelaySpin(this.clientRelaySpinAngle - CLIENT_RELAY_SPIN_STEP * partialTicks);
        }

        return this.clientRelaySpinAngle;
    }

    private static float wrapClientRelaySpin(float angle) {
        if (angle <= -TWO_PI || angle >= TWO_PI) {
            angle = angle % TWO_PI;
        }
        return angle;
    }

    public boolean shouldRenderActiveAnimation() {
        if (this.level != null && this.level.isClientSide) {
            return isEnabledBlockState() || this.clientRenderActiveTicks > 0;
        }

        return isEnabledBlockState() || this.laserCount > 0;
    }

    private boolean isEnabledBlockState() {
        BlockState state = this.getBlockState();
        return state.getBlock() instanceof LaserRelayBlock && state.getValue(LaserRelayBlock.ENABLED);
    }

    @Override
    public void setRemoved() {
        if (this.level != null && this.level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> net.glacier.client.sound.LaserNodeSoundClient.stop(this));
        }
        super.setRemoved();
    }



    /** Keep laser node visuals available past the vanilla ~64-block tile-entity render cutoff. */
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.worldPosition).inflate(LASER_CLIENT_RENDER_VIEW_DISTANCE);
    }

    public double getViewDistance() {
        return LASER_CLIENT_RENDER_VIEW_DISTANCE;
    }

    public double getMaxRenderDistanceSquared() {
        return LASER_CLIENT_RENDER_VIEW_DISTANCE * LASER_CLIENT_RENDER_VIEW_DISTANCE;
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        // Beam counts/timestamps are runtime heartbeats, not world state.  Older Glacier builds
        // wrote neutral placeholders for them; omit those tags entirely to keep node NBT lean.
        tag.remove("LaserCount");
        tag.remove("LastLaserTouchTick");
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        this.laserCount = 0;
        this.lastLaserTouchTick = Long.MIN_VALUE;
    }
}
