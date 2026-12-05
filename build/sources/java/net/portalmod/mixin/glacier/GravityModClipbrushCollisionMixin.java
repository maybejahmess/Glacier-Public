package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import uk.co.mysterymayhem.gravitymod.api.EnumGravityDirection;

import java.util.stream.Stream;

/** Adds Clipbrush virtual walls to Gravity Mod's main collision stream. */
@Pseudo
@Mixin(targets = "uk.co.mysterymayhem.gravitymod.util.PortalModCollisionHelper", remap = false)
public abstract class GravityModClipbrushCollisionMixin {

    @Dynamic("Gravity Mod PortalModCollisionHelper#additionalCollisions")
    @Inject(
            method = "additionalCollisions",
            at = @At("RETURN"),
            cancellable = true,
            require = 1,
            remap = false
    )
    private static void glacier$appendClipbrushWalls(
            Entity entity,
            Vector3d moveVec,
            EnumGravityDirection direction,
            CallbackInfoReturnable<Stream<VoxelShape>> cir) {
        Stream<VoxelShape> original = cir.getReturnValue();
        Stream<VoxelShape> clipbrush = ClipbrushZoneManager.gravityCollisionShapes(entity, moveVec);
        cir.setReturnValue(original == null ? clipbrush : Stream.concat(original, clipbrush));
    }
}
