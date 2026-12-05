package net.portalmod.mixin.glacier;

import net.glacier.util.AperturePropsPowerCompatibility;

import net.glacier.util.CubeDropperConfiguration;
import net.glacier.util.CubeDropperStateHelper;
import net.glacier.util.IcePickConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import net.portalmod.common.sorted.cubedropper.CubeDropperTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Optional PortalModMod/PMM vacuum-tube bridge.
 *
 * PMM normally turns a Cube Dropper into a one-cube tube source by spawning the template at a
 * remote Vacuum Grate intake, routing it toward the dropper, and replacing entityUUIDs with that
 * single cube. Glacier keeps PMM's intake -> dropper direction and native tube ride, but allows a
 * multi-output dropper to feed the whole configured batch into the same intake one cube per second
 * while preserving all tracked UUIDs. This pseudo mixin is inert when PMM is absent.
 */
@Pseudo
@Mixin(targets = "net.mcreator.portalmodmod.block.CubeDropperTubeEnd", remap = false)
public abstract class PortalModModVacuumDropperMixin {
    @Unique private static final int GLACIER_MULTI_TUBE_DELAY_TICKS = 20;
    @Unique private boolean glacier$tubeBatchFilling;
    @Unique private int glacier$lastDesired = -1;
    @Unique private long glacier$nextMultiTubeSpawnTick = Long.MIN_VALUE;
    @Unique private static Field glacier$dropperField;
    @Unique private static Method glacier$intakeFor;
    @Unique private static Method glacier$walkRoute;
    @Unique private static Method glacier$partnersOf;
    @Unique private static Method glacier$curvePath;
    @Unique private static Method glacier$startTravel;
    @Unique private static Method glacier$tubeEndAt;
    @Unique private static Method glacier$tubeEndSideOf;
    @Unique private static Method glacier$tubeEndFacing;
    @Unique private static Method glacier$boreCentre;

    @Inject(method = "tick()V", at = @At("HEAD"), require = 0, remap = false)
    private void glacier$prepareMultiOutputTubeBatch(CallbackInfo ci) {
        CubeDropperTileEntity dropper = glacier$dropper();
        if (!glacier$managed(dropper) || !(dropper.getLevel() instanceof ServerWorld)) return;

        int desired = CubeDropperConfiguration.getOutputCount(dropper);
        int live = glacier$liveTracked((ServerWorld)dropper.getLevel(), dropper);
        if (this.glacier$lastDesired >= 0 && desired != this.glacier$lastDesired && live < desired) {
            this.glacier$tubeBatchFilling = desired > 1;
            this.glacier$nextMultiTubeSpawnTick = Long.MIN_VALUE;
        }
        this.glacier$lastDesired = desired;

        IndicatorInfo info = AperturePropsPowerCompatibility.fold(
                dropper.checkIndicators(dropper.getBlockState(), dropper.getLevel(), dropper.getBlockPos()),
                dropper.getLevel(),
                dropper.getIndicatorPositions(dropper.getBlockState(), dropper.getLevel(), dropper.getBlockPos()),
                dropper.getBlockState(), dropper.getBlockPos());
        boolean active = !info.hasIndicators || info.allIndicatorsActivated;
        if (active && !dropper.wasActive && live > 0) {
            glacier$fizzleAllTracked((ServerWorld)dropper.getLevel(), dropper);
            this.glacier$tubeBatchFilling = desired > 1;
            // A newly triggered batch may put its first cube into the intake immediately.
            this.glacier$nextMultiTubeSpawnTick = Long.MIN_VALUE;
        } else if (live >= desired) {
            this.glacier$nextMultiTubeSpawnTick = Long.MIN_VALUE;
        }
    }

    /**
     * Make PMM's one-cube respawn decision see an incomplete Glacier batch as "missing" while the
     * batch is being filled.  Replace-each-broken does this for every missing output; wait-until-all
     * only begins filling again after the complete previous batch is gone.
     */
    @Inject(
            method = "trackedCube(Lnet/minecraft/world/server/ServerWorld;)Lnet/minecraft/entity/Entity;",
            at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private void glacier$trackWholeBatch(ServerWorld world, CallbackInfoReturnable<Entity> cir) {
        CubeDropperTileEntity dropper = glacier$dropper();
        if (!glacier$managed(dropper)) return;
        int desired = CubeDropperConfiguration.getOutputCount(dropper);
        int live = glacier$liveTracked(world, dropper);
        if (desired <= 1) {
            this.glacier$tubeBatchFilling = false;
            return;
        }
        if (live == 0) {
            this.glacier$tubeBatchFilling = true;
            if (this.glacier$nextMultiTubeSpawnTick != Long.MIN_VALUE
                    && world.getGameTime() >= this.glacier$nextMultiTubeSpawnTick) {
                this.glacier$nextMultiTubeSpawnTick = Long.MIN_VALUE;
            }
        }
        if (live >= desired) {
            this.glacier$tubeBatchFilling = false;
            this.glacier$nextMultiTubeSpawnTick = Long.MIN_VALUE;
        }

        if ((this.glacier$tubeBatchFilling || CubeDropperConfiguration.respawnsIndividually(dropper))
                && live < desired) {
            cir.setReturnValue(null);
        }
    }

    /** Keep PMM's intake-side spawn, but feed Glacier's configured outputs into it one per second. */
    @Inject(
            method = "spawnAtIntake(Lnet/minecraft/world/server/ServerWorld;)Z",
            at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void glacier$spawnConfiguredOutputFromDropper(ServerWorld world, CallbackInfoReturnable<Boolean> cir) {
        CubeDropperTileEntity dropper = glacier$dropper();
        if (!glacier$managed(dropper)) return;
        cir.setReturnValue(glacier$spawnIntoTube(world, dropper));
    }

    @Unique
    private boolean glacier$spawnIntoTube(ServerWorld world, CubeDropperTileEntity dropper) {
        if (world == null || dropper == null || dropper.entityNBT == null) return false;

        int slot = CubeDropperConfiguration.findMissingSelectionSlot(dropper);
        if (slot < 0) {
            this.glacier$nextMultiTubeSpawnTick = Long.MIN_VALUE;
            return true;
        }

        // PMM's tick calls spawnAtIntake repeatedly while Glacier reports an incomplete batch.
        // Successful spawns therefore need their own pacing gate or a whole multidrop batch would
        // enter the tube on adjacent ticks. The first cube is immediate; every later cube is 20
        // ticks (one second) behind the previous one, and already-travelling cubes do not block it.
        long now = world.getGameTime();
        if (this.glacier$nextMultiTubeSpawnTick != Long.MIN_VALUE
                && now < this.glacier$nextMultiTubeSpawnTick) {
            return true;
        }

        List<BlockPos> route = glacier$routeIntakeToDropper(world, dropper.getBlockPos());
        if (route == null || route.size() < 2) return false;
        BlockPos intake = route.get(0);

        CompoundNBT spawnTemplate = CubeDropperConfiguration.buildSelectionSpawnTemplate(dropper.entityNBT, slot);
        if (spawnTemplate == null) return false;

        // Match PMM's native CubeDropperTubeEnd spawn location at the Vacuum Grate bore. If an
        // optional PMM implementation changes those helper signatures, fall back to the first
        // point of PMM's own tube curve rather than moving the spawn to the dropper.
        Vector3d centre = glacier$nativeIntakeSpawnCentre(world, intake, route.get(1));
        if (centre == null) {
            List<Vector3d> curve = glacier$curve(world, route);
            if (curve == null || curve.isEmpty()) return false;
            centre = curve.get(0);
        }

        final Vector3d spawnCentre = centre;
        float yaw = world.random.nextFloat() * 360.0F;
        Entity cube = EntityType.loadEntityRecursive(spawnTemplate, world, entity -> {
            entity.moveTo(spawnCentre.x, spawnCentre.y - entity.getBbHeight() / 2.0D, spawnCentre.z, yaw, 0.0F);
            return entity;
        });
        if (cube == null) return false;
        if (cube instanceof TestElementEntity) ((TestElementEntity)cube).setFromDropper(true);
        CubeDropperStateHelper.markReleased(cube);
        cube.getPersistentData().putInt("GlacierDropperSelectionSlot", slot);
        IcePickConfig.reassertDropperLivingState(cube, spawnTemplate);

        if (!world.addFreshEntity(cube)) return false;
        if (!glacier$start(world, intake, cube, route)) {
            cube.remove();
            return false;
        }

        if (dropper.entityUUIDs == null) dropper.entityUUIDs = new ArrayList<>();
        if (!dropper.entityUUIDs.contains(cube.getUUID())) dropper.entityUUIDs.add(cube.getUUID());
        dropper.setChanged();
        CubeDropperConfiguration.activatePendingChannels(dropper);
        this.glacier$nextMultiTubeSpawnTick = now + GLACIER_MULTI_TUBE_DELAY_TICKS;

        int desired = CubeDropperConfiguration.getOutputCount(dropper);
        if (glacier$liveTracked(world, dropper) >= desired) {
            this.glacier$tubeBatchFilling = false;
            this.glacier$nextMultiTubeSpawnTick = Long.MIN_VALUE;
        }
        return true;
    }

    @Unique
    private static boolean glacier$managed(CubeDropperTileEntity dropper) {
        if (dropper == null || dropper.entityNBT == null) return false;
        // Preserve PMM's native one-cube tube behavior. Glacier only takes over when this
        // dropper is genuinely configured to emit more than one output.
        return CubeDropperConfiguration.getOutputCount(dropper) > 1;
    }

    @Unique
    private static int glacier$liveTracked(ServerWorld world, CubeDropperTileEntity dropper) {
        if (world == null || dropper == null || dropper.entityUUIDs == null) return 0;
        int live = 0;
        for (UUID uuid : dropper.entityUUIDs) {
            Entity entity = uuid == null ? null : world.getEntity(uuid);
            if (entity != null && entity.isAlive()) live++;
        }
        return live;
    }

    @Unique
    private static void glacier$fizzleAllTracked(ServerWorld world, CubeDropperTileEntity dropper) {
        if (dropper.entityUUIDs == null) return;
        for (UUID uuid : new ArrayList<>(dropper.entityUUIDs)) {
            Entity entity = uuid == null ? null : world.getEntity(uuid);
            if (entity instanceof TestElementEntity) {
                if (!((TestElementEntity)entity).isFizzling()) ((TestElementEntity)entity).startFizzling();
            } else if (entity != null && entity.isAlive()) {
                entity.remove();
            }
        }
        dropper.entityUUIDs.clear();
        dropper.setChanged();
    }

    @Unique
    private CubeDropperTileEntity glacier$dropper() {
        try {
            if (glacier$dropperField == null) {
                glacier$dropperField = this.getClass().getDeclaredField("dropper");
                glacier$dropperField.setAccessible(true);
            }
            Object value = glacier$dropperField.get(this);
            return value instanceof CubeDropperTileEntity ? (CubeDropperTileEntity)value : null;
        } catch (ReflectiveOperationException | SecurityException ignored) {
            return null;
        }
    }

    @Unique
    @SuppressWarnings("unchecked")
    private static List<BlockPos> glacier$routeIntakeToDropper(World world, BlockPos dropperPos) {
        try {
            Class<?> routeClass = Class.forName("net.mcreator.portalmodmod.block.TubeRoute");
            Class<?> linksClass = Class.forName("net.mcreator.portalmodmod.block.TubeLinks");
            if (glacier$intakeFor == null) {
                glacier$intakeFor = routeClass.getMethod("intakeFor", World.class, BlockPos.class);
            }
            if (glacier$walkRoute == null) {
                glacier$walkRoute = routeClass.getMethod("walk", BlockPos.class, Predicate.class, Function.class, Predicate.class);
            }
            if (glacier$partnersOf == null) {
                glacier$partnersOf = linksClass.getMethod("partnersOf", World.class, BlockPos.class);
            }

            BlockPos intake = (BlockPos)glacier$intakeFor.invoke(null, world, dropperPos);
            if (intake == null) return null;

            Predicate<BlockPos> loaded = world::hasChunkAt;
            Function<BlockPos, Iterable<BlockPos>> partners = here -> {
                try {
                    Object value = glacier$partnersOf.invoke(null, world, here);
                    return value instanceof Iterable ? (Iterable<BlockPos>)value : Collections.emptyList();
                } catch (ReflectiveOperationException ignored) {
                    return Collections.emptyList();
                }
            };
            Predicate<BlockPos> wantedDropper = dropperPos::equals;
            List<BlockPos> intakeToDropper = (List<BlockPos>)glacier$walkRoute.invoke(
                    null, intake, loaded, partners, wantedDropper);
            if (intakeToDropper == null || intakeToDropper.size() < 2) return null;

            return intakeToDropper;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    @Unique
    private static Vector3d glacier$nativeIntakeSpawnCentre(IBlockReader world, BlockPos intake, BlockPos next) {
        try {
            Class<?> endsClass = Class.forName("net.mcreator.portalmodmod.block.TubeEnds");
            Class<?> endClass = Class.forName("net.mcreator.portalmodmod.block.TubeEnd");
            if (glacier$tubeEndAt == null) {
                glacier$tubeEndAt = endsClass.getMethod("at", IBlockReader.class, BlockPos.class);
            }
            if (glacier$tubeEndSideOf == null) {
                glacier$tubeEndSideOf = endClass.getMethod("sideOf", BlockPos.class);
            }
            if (glacier$tubeEndFacing == null) {
                glacier$tubeEndFacing = endClass.getMethod("getTubeFacing");
            }
            if (glacier$boreCentre == null) {
                glacier$boreCentre = endsClass.getMethod("boreCentre", BlockPos.class, Direction.class, Direction.class);
            }

            Object end = glacier$tubeEndAt.invoke(null, world, intake);
            if (end == null) return null;
            Direction side = (Direction)glacier$tubeEndSideOf.invoke(end, next);
            Direction facing = (Direction)glacier$tubeEndFacing.invoke(end);
            if (side == null || facing == null) return null;
            return (Vector3d)glacier$boreCentre.invoke(null, intake, facing, side);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    @Unique
    @SuppressWarnings("unchecked")
    private static List<Vector3d> glacier$curve(IBlockReader world, List<BlockPos> route) {
        try {
            if (glacier$curvePath == null) {
                Class<?> travel = Class.forName("net.mcreator.portalmodmod.block.TubeTravel");
                glacier$curvePath = travel.getMethod("curvePath", IBlockReader.class, List.class);
            }
            return (List<Vector3d>)glacier$curvePath.invoke(null, world, route);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    @Unique
    private static boolean glacier$start(World world, BlockPos start, Entity entity, List<BlockPos> route) {
        try {
            if (glacier$startTravel == null) {
                Class<?> travel = Class.forName("net.mcreator.portalmodmod.block.TubeTravel");
                glacier$startTravel = travel.getMethod("start", World.class, BlockPos.class, Entity.class, List.class);
            }
            return Boolean.TRUE.equals(glacier$startTravel.invoke(null, world, start, entity, route));
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }
}
