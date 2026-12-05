package net.glacier.common.sorted.laser;

import net.portalmod.common.sorted.cube.glacier.RedirectionCube;
import net.glacier.init.BlockInit;
import net.glacier.init.TileEntityTypeInit;
import net.glacier.util.IcePickConfig;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public class LaserTileEntity extends TileEntity implements ITickableTileEntity {
    private static final ResourceLocation APERTUREPROPS_REDIRECTION_CUBE =
            new ResourceLocation("apertureprops", "redirection_cube");

    private final List<BlockPos> emitters = new ArrayList<>();
    private final List<BlockPos> portalEmitters = new ArrayList<>();
    private final List<Direction> facings = new ArrayList<>();

    public LaserTileEntity() {
        super(TileEntityTypeInit.LASER.get());
    }

    public void markFromEmitter(BlockPos emitterPos, BlockPos portalEmitterPos, Direction facing) {
        int existing = indexOf(emitterPos, facing);
        if (existing >= 0) {
            this.portalEmitters.set(existing, portalEmitterPos.immutable());
            return;
        }

        this.emitters.add(emitterPos.immutable());
        this.portalEmitters.add(portalEmitterPos.immutable());
        this.facings.add(facing);
    }


    public void removeEmitter(BlockPos emitterPos) {
        for (int i = this.emitters.size() - 1; i >= 0; i--) {
            if (this.emitters.get(i).equals(emitterPos)) {
                this.emitters.remove(i);
                this.portalEmitters.remove(i);
                this.facings.remove(i);
            }
        }
        updateLaserState();
    }

    private int indexOf(BlockPos emitterPos, Direction facing) {
        for (int i = 0; i < this.emitters.size(); i++) {
            if (this.emitters.get(i).equals(emitterPos) && this.facings.get(i) == facing) {
                return i;
            }
        }
        return -1;
    }

    public boolean hasBeamTravelling(Direction direction) {
        return this.facings.contains(direction);
    }

    public Direction getReflectDirection() {
        Entity cube = this.getRedirectionEntity();
        if (cube instanceof RedirectionCube) {
            return ((RedirectionCube) cube).getLaserDirection();
        }
        return cube == null ? Direction.NORTH : Direction.fromYRot(getAperturePropsRedirectionVisualYawDegrees(cube));
    }

    public RedirectionCube getRedirectionCube() {
        if (this.level == null) return null;
        AxisAlignedBB box = new AxisAlignedBB(this.worldPosition).inflate(0.25D);
        List<RedirectionCube> cubes = this.level.getEntitiesOfClass(RedirectionCube.class, box,
                cube -> !IcePickConfig.ignoresLasers(cube));
        return cubes.isEmpty() ? null : cubes.get(0);
    }

    private Entity getRedirectionEntity() {
        if (this.level == null) return null;
        AxisAlignedBB box = new AxisAlignedBB(this.worldPosition).inflate(0.25D);
        List<Entity> cubes = this.level.getEntities((Entity) null, box,
                e -> (e instanceof RedirectionCube || isAperturePropsRedirectionCube(e))
                        && !IcePickConfig.ignoresLasers(e));
        return cubes.isEmpty() ? null : cubes.get(0);
    }


    private static boolean isAperturePropsRedirectionCube(Entity entity) {
        if (entity == null || entity.getType() == null) {
            return false;
        }
        ResourceLocation id = entity.getType().getRegistryName();
        return APERTUREPROPS_REDIRECTION_CUBE.equals(id);
    }

    private static float getAperturePropsRedirectionVisualYawDegrees(Entity entity) {
        if (entity instanceof LivingEntity && Float.isFinite(((LivingEntity) entity).yBodyRot)) {
            return ((LivingEntity) entity).yBodyRot;
        }
        return entity == null ? 0.0F : entity.yRot;
    }

    private static void tryMarkAperturePropsRedirectionCubeActive(Entity entity) {
        if (entity == null) {
            return;
        }

        try {
            entity.getClass().getMethod("markActive").invoke(entity);
            return;
        } catch (Throwable ignored) {
        }

        try {
            entity.getClass().getMethod("setLaserTouchTimer", int.class).invoke(entity, 3);
        } catch (Throwable ignored) {
        }
    }

    public void updateLaserState() {
        if (this.level == null || this.level.isClientSide) return;
        if (!(this.level.getBlockState(this.worldPosition).getBlock() instanceof LaserBlock)) return;

        boolean north = false;
        boolean east = false;
        boolean south = false;
        boolean west = false;
        boolean up = false;
        boolean down = false;

        for (Direction facing : this.facings) {
            switch (facing) {
                case NORTH: north = true; break;
                case EAST: east = true; break;
                case SOUTH: south = true; break;
                case WEST: west = true; break;
                case UP: up = true; break;
                case DOWN: down = true; break;
            }
        }

        Entity cube = this.getRedirectionEntity();
        boolean reflect = cube != null;
        Direction reflectDirection = Direction.NORTH;
        if (cube instanceof RedirectionCube) {
            reflectDirection = ((RedirectionCube) cube).getLaserDirection();
            ((RedirectionCube) cube).markActive();
        } else if (isAperturePropsRedirectionCube(cube)) {
            reflectDirection = Direction.fromYRot(getAperturePropsRedirectionVisualYawDegrees(cube));
            tryMarkAperturePropsRedirectionCubeActive(cube);
        }

        BlockState newState = this.level.getBlockState(this.worldPosition)
                .setValue(LaserBlock.NORTH, north)
                .setValue(LaserBlock.EAST, east)
                .setValue(LaserBlock.SOUTH, south)
                .setValue(LaserBlock.WEST, west)
                .setValue(LaserBlock.UP, up)
                .setValue(LaserBlock.DOWN, down)
                .setValue(LaserBlock.REFLECT, reflect)
                .setValue(LaserBlock.FACING, reflectDirection);

        this.level.setBlock(this.worldPosition, newState, 3);
    }

    @Override
    public void tick() {
        World world = this.level;
        if (world == null || world.isClientSide) return;

        for (int i = this.emitters.size() - 1; i >= 0; i--) {
            BlockPos emitterPos = this.emitters.get(i);
            TileEntity tile = world.getBlockEntity(emitterPos);
            boolean stillOwned = tile instanceof LaserEmitterTileEntity
                    && ((LaserEmitterTileEntity) tile).hasLaserSegment(this.worldPosition);

            if (!stillOwned) {
                this.emitters.remove(i);
                this.portalEmitters.remove(i);
                this.facings.remove(i);
            }
        }

        if (this.emitters.isEmpty()) {
            world.setBlock(this.worldPosition, Blocks.AIR.defaultBlockState(), 3);
        } else {
            this.updateLaserState();
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        ListNBT emitterList = new ListNBT();
        ListNBT portalEmitterList = new ListNBT();
        ListNBT facingList = new ListNBT();

        for (BlockPos pos : this.emitters) {
            CompoundNBT entry = new CompoundNBT();
            entry.putInt("x", pos.getX());
            entry.putInt("y", pos.getY());
            entry.putInt("z", pos.getZ());
            emitterList.add(entry);
        }
        for (BlockPos pos : this.portalEmitters) {
            CompoundNBT entry = new CompoundNBT();
            entry.putInt("x", pos.getX());
            entry.putInt("y", pos.getY());
            entry.putInt("z", pos.getZ());
            portalEmitterList.add(entry);
        }
        for (Direction direction : this.facings) {
            CompoundNBT entry = new CompoundNBT();
            entry.putString("name", direction.getSerializedName());
            facingList.add(entry);
        }

        tag.put("emitters", emitterList);
        tag.put("portal_emitters", portalEmitterList);
        tag.put("facings", facingList);
        return tag;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        this.emitters.clear();
        this.portalEmitters.clear();
        this.facings.clear();

        ListNBT emitterList = tag.getList("emitters", 10);
        ListNBT portalEmitterList = tag.getList("portal_emitters", 10);
        ListNBT facingList = tag.getList("facings", 10);

        int count = Math.min(emitterList.size(), facingList.size());
        for (int i = 0; i < count; i++) {
            CompoundNBT posTag = emitterList.getCompound(i);
            this.emitters.add(new BlockPos(posTag.getInt("x"), posTag.getInt("y"), posTag.getInt("z")));

            CompoundNBT portalPosTag = i < portalEmitterList.size() ? portalEmitterList.getCompound(i) : posTag;
            this.portalEmitters.add(new BlockPos(portalPosTag.getInt("x"), portalPosTag.getInt("y"), portalPosTag.getInt("z")));

            Direction direction = Direction.byName(facingList.getCompound(i).getString("name"));
            this.facings.add(direction == null ? Direction.NORTH : direction);
        }
    }
}
