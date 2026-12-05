package net.portalmod.mixin;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.FluidState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.PacketDistributor;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.portalmod.common.sorted.fizzler.Fizzler;
import net.portalmod.common.sorted.mss.MoralitySensorEmitterBlock;
import net.portalmod.common.sorted.mss.MoralitySensorFieldBlock;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portalgun.PortalGun;
import net.portalmod.common.sorted.portalgun.PortalGunAnimation;
import net.portalmod.common.sorted.portalgun.SPortalGunAnimationPacket;
import net.portalmod.common.sorted.portalgun.SPortalGunFailShotPacket;
import net.portalmod.core.init.BlockTagInit;
import net.portalmod.core.init.PacketInit;
import net.portalmod.core.init.SoundInit;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.util.ModUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.portalmod.common.sorted.compressedsmokefield.CompressedSmokeFieldEmitterBlock;
import net.portalmod.common.sorted.compressedsmokefield.CompressedSmokeFieldFieldBlock;
import net.portalmod.common.sorted.matterinquisitionfield.MatterInquisitionFieldEmitterBlock;
import net.portalmod.common.sorted.matterinquisitionfield.MatterInquisitionFieldFieldBlock;
import net.portalmod.common.sorted.closedsolidfield.ClosedSolidFieldEmitterBlock;
import net.portalmod.common.sorted.closedsolidfield.ClosedSolidFieldFieldBlock;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterBlock;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerFieldBlock;
import net.portalmod.common.sorted.lightdisruptionfield.LightDisruptionFieldEmitterBlock;
import net.portalmod.common.sorted.lightdisruptionfield.LightDisruptionFieldFieldBlock;
import net.portalmod.common.sorted.refractivesmokescreenfield.RefractiveSmokescreenFieldEmitterBlock;
import net.portalmod.common.sorted.refractivesmokescreenfield.RefractiveSmokescreenFieldFieldBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerEmitterBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerFieldBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerMode;

/** Extends PortalMod's portal-gun ray clipping. */
@Mixin(value = PortalGun.class, remap = false)
public abstract class PortalGunFizzlerClipMixin {

    /** PortalMod normally treats a MISS ray as a shot into empty space and does not spawn its failed-placement impact. */
    @Inject(method = "placePortal", at = @At("HEAD"), cancellable = true)
    private static void glacier$clipbrushPortalImpact(PlayerEntity player, World level, PortalEnd end,
                                                       ItemStack gun, BlockRayTraceResult ray, CallbackInfo ci) {
        if (player == null || level == null || level.isClientSide || ray == null) return;

        boolean shotBoundary = ray.getType() == net.minecraft.util.math.RayTraceResult.Type.MISS
                && ClipbrushZoneManager.isPortalShotBoundaryImpact(level, ray.getLocation(), end);
        boolean placementBlocked = ray.getType() == net.minecraft.util.math.RayTraceResult.Type.BLOCK
                && ClipbrushZoneManager.isPortalPlacementBlocked(level, ray.getLocation(), end);
        boolean modelCubeImpact = ray.getType() == net.minecraft.util.math.RayTraceResult.Type.BLOCK
                && ModelCubeCollisionResolver.isModelCubeImpactAt(level, ray.getLocation());
        if (!shotBoundary && !placementBlocked && !modelCubeImpact) return;

        glacier$playClipbrushFailedPortalImpact(player, level, end, gun, ray, ci);
    }

    private static void glacier$playClipbrushFailedPortalImpact(PlayerEntity player, World level, PortalEnd end,
                                                                  ItemStack gun, BlockRayTraceResult ray, CallbackInfo ci) {
        java.util.Optional<java.util.UUID> uuid = PortalGun.getUUID(gun);
        if (player.isSpectator() || !uuid.isPresent()) {
            ci.cancel();
            return;
        }

        CompoundNBT nbt = gun.getOrCreateTag();
        boolean primary = end == PortalEnd.PRIMARY;
        if (nbt.contains("Locked")
                && nbt.getString("Locked").equals(primary ? "Left" : "Right")) {
            ci.cancel();
            return;
        }

        // PortalMod normally reaches this exact visual path after a real surface rejects placement.
        PacketInit.INSTANCE.send(PacketDistributor.PLAYER.with(() -> (ServerPlayerEntity) player),
                new SPortalGunAnimationPacket(uuid.get(), PortalGunAnimation.SHOOT));
        level.playSound(null, player.position().x, player.position().y, player.position().z,
                primary ? SoundInit.PORTALGUN_FIRE_PRIMARY.get() : SoundInit.PORTALGUN_FIRE_SECONDARY.get(),
                SoundCategory.PLAYERS, 1.0F, ModUtil.randomSoundPitch());

        Vec3 position = new Vec3(ray.getLocation());
        Direction face = ray.getDirection();
        Direction up = face.getAxis().isHorizontal() ? Direction.UP : player.getDirection();
        String hue = nbt.contains(primary ? "LeftColor" : "RightColor")
                ? nbt.getString(primary ? "LeftColor" : "RightColor") : "blue";

        level.playSound(null, position.x, position.y, position.z, SoundInit.PORTALGUN_MISS.get(),
                SoundCategory.PLAYERS, 1.0F, ModUtil.randomSlightSoundPitch());
        PacketInit.INSTANCE.send(PacketDistributor.DIMENSION.with(level::dimension),
                new SPortalGunFailShotPacket(position, new Vec3(face), new Vec3(up), hue));
        ci.cancel();
    }

    /** @author PortalMod: Glacier @reason Make portal shots collide with addon true fizzlers and sensor fields. */
    @Overwrite
    public static BlockRayTraceResult customClip(World level, RayTraceContext context) {
        BlockRayTraceResult worldResult = IBlockReader.traverseBlocks(context, (ctx, pos) -> {
            BlockState blockstate = level.getBlockState(pos);

            if (blockstate.is(BlockTagInit.PORTAL_TRANSPARENT)) {
                return null;
            }

            FluidState fluidstate = level.getFluidState(pos);
            Vector3d from = ctx.getFrom();
            Vector3d to = ctx.getTo();

            Block block = blockstate.getBlock();
            VoxelShape voxelshape = block.getShape(blockstate, level, pos, ISelectionContext.empty());

            // Sensor-style explicit portal-shot collision.
            if (block instanceof MoralitySensorEmitterBlock
                    && blockstate.getValue(MoralitySensorEmitterBlock.ACTIVE)) {
                voxelshape = ((MoralitySensorEmitterBlock) block).getFieldShape(blockstate);
            } else if (block instanceof MoralitySensorFieldBlock) {
                voxelshape = ((MoralitySensorFieldBlock) block).getFieldShape(blockstate);
            } else if (block instanceof CompressedSmokeFieldEmitterBlock
                    && blockstate.getValue(CompressedSmokeFieldEmitterBlock.ACTIVE)) {
                voxelshape = ((CompressedSmokeFieldEmitterBlock) block).getFieldShape(blockstate);
            } else if (block instanceof CompressedSmokeFieldFieldBlock) {
                voxelshape = ((CompressedSmokeFieldFieldBlock) block).getFieldShape(blockstate);
            } else if (block instanceof MatterInquisitionFieldEmitterBlock
                    && blockstate.getValue(MatterInquisitionFieldEmitterBlock.ACTIVE)) {
                voxelshape = ((MatterInquisitionFieldEmitterBlock) block).getFieldShape(blockstate);
            } else if (block instanceof MatterInquisitionFieldFieldBlock) {
                voxelshape = ((MatterInquisitionFieldFieldBlock) block).getFieldShape(blockstate);
            } else if (block instanceof ClosedSolidFieldEmitterBlock
                    && blockstate.getValue(ClosedSolidFieldEmitterBlock.ACTIVE)) {
                voxelshape = ((ClosedSolidFieldEmitterBlock) block).getFieldShape(blockstate);
            } else if (block instanceof ClosedSolidFieldFieldBlock) {
                voxelshape = ((ClosedSolidFieldFieldBlock) block).getFieldShape(blockstate);
            } else if (block instanceof DyeableFizzlerEmitterBlock
                    && blockstate.getValue(DyeableFizzlerEmitterBlock.ACTIVE)) {
                voxelshape = ((DyeableFizzlerEmitterBlock) block).getFieldShape(blockstate);
            } else if (block instanceof DyeableFizzlerFieldBlock) {
                voxelshape = ((DyeableFizzlerFieldBlock) block).getFieldShape(blockstate);
            } else if (block instanceof LightDisruptionFieldEmitterBlock
                    || block instanceof LightDisruptionFieldFieldBlock
                    || block instanceof RefractiveSmokescreenFieldEmitterBlock
                    || block instanceof RefractiveSmokescreenFieldFieldBlock) {
                /* These two laser-only fields must be transparent to portal shots. */
                voxelshape = VoxelShapes.empty();
            } else if (block instanceof CombinationFizzlerEmitterBlock
                    && blockstate.getValue(CombinationFizzlerEmitterBlock.ACTIVE)) {
                CombinationFizzlerMode mode = blockstate.getValue(CombinationFizzlerEmitterBlock.MODE);
                if (comboBlocksPortalShot(mode) || comboResetsPortals(mode)) {
                    voxelshape = ((CombinationFizzlerEmitterBlock) block).getFieldShape(blockstate);
                } else if (comboAllowsPortalShot(mode)) {
                    voxelshape = VoxelShapes.empty();
                }
            } else if (block instanceof CombinationFizzlerFieldBlock) {
                CombinationFizzlerMode mode = blockstate.getValue(CombinationFizzlerFieldBlock.MODE);
                if (comboBlocksPortalShot(mode) || comboResetsPortals(mode)) {
                    voxelshape = ((CombinationFizzlerFieldBlock) block).getFieldShape(blockstate);
                } else if (comboAllowsPortalShot(mode)) {
                    voxelshape = VoxelShapes.empty();
                }
            } else if (Fizzler.isActiveFizzler(blockstate)) {
                voxelshape = ((Fizzler) block).getFieldShape(blockstate);
            }

            BlockRayTraceResult blockResult = level.clipWithInteractionOverride(from, to, pos, voxelshape, blockstate);
            VoxelShape fluidShape = ctx.getFluidShape(fluidstate, level, pos);
            BlockRayTraceResult fluidResult = fluidShape.clip(from, to, pos);

            double blockDistance = blockResult == null ? Double.MAX_VALUE : ctx.getFrom().distanceToSqr(blockResult.getLocation());
            double fluidDistance = fluidResult == null ? Double.MAX_VALUE : ctx.getFrom().distanceToSqr(fluidResult.getLocation());

            return blockDistance <= fluidDistance ? blockResult : fluidResult;
        }, ctx -> {
            Vector3d missVector = ctx.getFrom().subtract(ctx.getTo());
            return BlockRayTraceResult.miss(ctx.getTo(), Direction.getNearest(missVector.x, missVector.y, missVector.z), new BlockPos(ctx.getTo()));
        });

        BlockRayTraceResult clippedResult = ClipbrushZoneManager.applyPortalBlocking(
                level, context, worldResult);

        // PortalMod's block ray never sees the model-only body of a Cube.
        ModelCubeCollisionResolver.ModelRayHit cubeHit =
                ModelCubeCollisionResolver.rayTraceModelCubes(
                        level, null, context.getFrom(), context.getTo());
        if (cubeHit != null) {
            double existingDistance = clippedResult == null
                    ? Double.MAX_VALUE
                    : context.getFrom().distanceToSqr(clippedResult.getLocation());
            if (cubeHit.distanceSqr + 1.0E-7D < existingDistance) {
                Direction face = Direction.getNearest(
                        cubeHit.normal.x, cubeHit.normal.y, cubeHit.normal.z);
                return new BlockRayTraceResult(
                        cubeHit.location, face,
                        new BlockPos(cubeHit.location.x, cubeHit.location.y, cubeHit.location.z),
                        false);
            }
        }
        return clippedResult;
    }
    private static boolean comboResetsPortals(CombinationFizzlerMode mode) {
        return mode == CombinationFizzlerMode.COPY_CUBE_RESET
                || mode == CombinationFizzlerMode.BASE_PORTALMOD_FIZZLER
                || mode == CombinationFizzlerMode.DARK_FIZZLER
                || mode == CombinationFizzlerMode.DEATH_FIZZLER
                || mode == CombinationFizzlerMode.FIZZLE_PROOF_CUBE;
    }

    private static boolean comboBlocksPortalShot(CombinationFizzlerMode mode) {
        return mode == CombinationFizzlerMode.MATTER_INQUISITION
                || mode == CombinationFizzlerMode.COMPRESSED_SMOKE
                || mode == CombinationFizzlerMode.CLOSED_SOLID
                || mode == CombinationFizzlerMode.MORALITY_SENSOR;
    }

    private static boolean comboAllowsPortalShot(CombinationFizzlerMode mode) {
        return mode == CombinationFizzlerMode.FORCE_DEFLECTION
                || mode == CombinationFizzlerMode.PHYSICS_REPULSION
                || mode == CombinationFizzlerMode.LASER_FIELD
                || mode == CombinationFizzlerMode.LIGHT_DISRUPTION_FIELD
                || mode == CombinationFizzlerMode.REFRACTIVE_SMOKESCREEN_FIELD;
    }
}
