package net.portalmod.common.sorted.cube.glacier;

import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.init.ItemInit;
import net.glacier.util.IcePickConfig;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Direction;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.gel.AbstractGelBlock;
import net.portalmod.core.init.SoundInit;
import net.portalmod.core.util.ModUtil;

import java.util.List;

public class WaterCube extends Cube {
    public static final int WATER_DISSOLVE_TICKS = 24;
    private static final String NBT_WATER_DISSOLVE_TICKS = "GlacierWaterCubeDissolveTicks";
    private static final DataParameter<Integer> WATER_DISSOLVE_PROGRESS =
            EntityDataManager.defineId(WaterCube.class, DataSerializers.INT);

    public WaterCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(WATER_DISSOLVE_PROGRESS, 0);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level.isClientSide) {
            return;
        }

        cleanseTouchingGels();

        boolean touchingWater = isTouchingWater();
        if (isWaterDissolving()) {
            tickWaterDissolve(touchingWater);
            if (!this.isAlive() || isWaterDissolving()) {
                return;
            }
        }

        if (!this.isFizzling() && !IcePickConfig.isFunctionalityDisabled(this)) {
            if (touchingWater) {
                beginWaterDissolve();
                return;
            }
            fizzleTouchingFireCubes();
        }
    }

    private void beginWaterDissolve() {
        if (isWaterDissolving() || !this.isAlive()) {
            return;
        }

        this.entityData.set(WATER_DISSOLVE_PROGRESS, 1);
    }

    private void tickWaterDissolve(boolean touchingWater) {
        int progress = this.entityData.get(WATER_DISSOLVE_PROGRESS);

        if (!touchingWater) {
            this.entityData.set(WATER_DISSOLVE_PROGRESS, Math.max(0, progress - 1));
            return;
        }

        if (progress >= WATER_DISSOLVE_TICKS) {
            if (this.isPassenger()) {
                this.dropIfPickedUp();
            }
            this.remove();
            return;
        }

        this.entityData.set(WATER_DISSOLVE_PROGRESS, progress + 1);
    }

    public boolean isWaterDissolving() {
        return this.entityData.get(WATER_DISSOLVE_PROGRESS) > 0;
    }

    public float getWaterDissolveAlpha(float partialTicks) {
        int progress = this.entityData.get(WATER_DISSOLVE_PROGRESS);
        if (progress <= 0) {
            return 1.0F;
        }

        float direction = isTouchingWater() ? 1.0F : -1.0F;
        float visualProgress = MathHelper.clamp(progress + direction * partialTicks, 0.0F, (float) WATER_DISSOLVE_TICKS);
        float t = visualProgress / (float) WATER_DISSOLVE_TICKS;
        float smooth = t * t * (3.0F - 2.0F * t);
        return 1.0F - smooth;
    }

    @Override
    public void addAdditionalSaveData(CompoundNBT nbt) {
        super.addAdditionalSaveData(nbt);
        nbt.putInt(NBT_WATER_DISSOLVE_TICKS, Math.max(0, this.entityData.get(WATER_DISSOLVE_PROGRESS)));
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT nbt) {
        super.readAdditionalSaveData(nbt);
        int progress = nbt.contains(NBT_WATER_DISSOLVE_TICKS)
                ? MathHelper.clamp(nbt.getInt(NBT_WATER_DISSOLVE_TICKS), 0, WATER_DISSOLVE_TICKS)
                : 0;
        this.entityData.set(WATER_DISSOLVE_PROGRESS, progress);
    }

    /** Water Cubes physically wash gel coatings off every painted face their model body touches. */
    private void cleanseTouchingGels() {
        if (this.level == null || this.level.isClientSide || !this.isAlive()) return;
        AxisAlignedBB physical = ModelCubeCollisionResolver.getPhysicalBounds(this);
        AxisAlignedBB scan = (physical == null ? this.getBoundingBox() : physical).inflate(0.08D);
        int minX = MathHelper.floor(scan.minX);
        int minY = MathHelper.floor(scan.minY);
        int minZ = MathHelper.floor(scan.minZ);
        int maxX = MathHelper.floor(scan.maxX);
        int maxY = MathHelper.floor(scan.maxY);
        int maxZ = MathHelper.floor(scan.maxZ);
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int x=minX; x<=maxX; x++) for (int y=minY; y<=maxY; y++) for (int z=minZ; z<=maxZ; z++) {
            mutable.set(x,y,z);
            BlockState state = this.level.getBlockState(mutable);
            if (!(state.getBlock() instanceof AbstractGelBlock)) continue;
            BlockState cleaned = state;
            boolean changed = false;
            for (Direction face : Direction.values()) {
                if (cleaned.getBlock() instanceof AbstractGelBlock
                        && cleaned.getValue(AbstractGelBlock.STATES.get(face))) {
                    AxisAlignedBB faceBox = AbstractGelBlock.SHAPES.get(face).getShape().bounds()
                            .move(mutable.getX(), mutable.getY(), mutable.getZ());
                    if (ModelCubeCollisionResolver.isPhysicalBodyTouching(this, faceBox, 0.04D)) {
                        cleaned = AbstractGelBlock.removeSide(face, cleaned);
                        changed = true;
                        if (!(cleaned.getBlock() instanceof AbstractGelBlock)) break;
                    }
                }
            }
            if (changed) {
                BlockPos pos = mutable.immutable();
                this.level.setBlockAndUpdate(pos, cleaned);
                this.level.playSound(null, pos, SoundInit.GEL_BREAK.get(), SoundCategory.BLOCKS,
                        0.75F, ModUtil.randomSlightSoundPitch());
            }
        }
    }

    private void fizzleTouchingFireCubes() {
        final double contactTolerance = 0.05D;
        AxisAlignedBB physicalBounds = ModelCubeCollisionResolver.getPhysicalBounds(this);
        AxisAlignedBB checkBox = (physicalBounds == null ? this.getBoundingBox() : physicalBounds)
                .inflate(0.8D + contactTolerance);
        List<FireCube> fireCubes = this.level.getEntitiesOfClass(
                FireCube.class,
                checkBox,
                fireCube -> fireCube.isAlive()
                        && !fireCube.isFizzling()
                        && !IcePickConfig.isFunctionalityDisabled(fireCube)
                        && ModelCubeCollisionResolver.arePhysicalBodiesTouching(
                        this, fireCube, contactTolerance));

        for (FireCube fireCube : fireCubes) {
            fireCube.onTouchingFizzler();
        }
    }

    public boolean isTouchingWater() {
        // Any water contact dissolves the Water Cube, including flowing water. The physical
        // cube body is sampled directly so model collision and shallow currents agree.
        AxisAlignedBB physical = ModelCubeCollisionResolver.getPhysicalBounds(this);
        AxisAlignedBB box = (physical == null ? this.getBoundingBox() : physical).deflate(0.005D);
        int minX = MathHelper.floor(box.minX);
        int minY = MathHelper.floor(box.minY);
        int minZ = MathHelper.floor(box.minZ);
        int maxX = MathHelper.floor(box.maxX);
        int maxY = MathHelper.floor(box.maxY);
        int maxZ = MathHelper.floor(box.maxZ);
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutable.set(x, y, z);
                    FluidState fluidState = this.level.getFluidState(mutable);
                    if (fluidState.is(FluidTags.WATER)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.WATER_CUBE.get());
    }
}
