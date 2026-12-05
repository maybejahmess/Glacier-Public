package net.portalmod.mixin.glacier;

import net.glacier.common.CubePhysicalProperties;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.util.IcePickConfig;
import net.glacier.util.PortalGunThrowState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/** Scales PortalMod's left-click throw by designated Cube weight. */
@Mixin(value = TestElementEntity.class, remap = false)
public abstract class HeavyCubePortalGunThrowMixin {
    @Unique
    private static final ThreadLocal<List<Cube>> glacier$throwingCubes = new ThreadLocal<>();

    @Inject(method = "dropHeldEntities", at = @At("HEAD"), require = 0, remap = false)
    private static void glacier$captureWeightedPortalGunThrow(PlayerEntity player,
                                                               boolean yeet,
                                                               boolean nullifyMomentum,
                                                               ItemStack itemStack,
                                                               CallbackInfo ci) {
        glacier$throwingCubes.remove();
        if (!yeet || player == null) {
            return;
        }

        List<Cube> cubes = new ArrayList<>();
        for (Entity passenger : player.getPassengers()) {
            if (passenger instanceof Cube) {
                cubes.add((Cube)passenger);
            }
        }
        if (!cubes.isEmpty()) {
            glacier$throwingCubes.set(cubes);
        }
    }

    @Inject(method = "dropHeldEntities", at = @At("RETURN"), require = 0, remap = false)
    private static void glacier$applyWeightedPortalGunThrow(PlayerEntity player,
                                                             boolean yeet,
                                                             boolean nullifyMomentum,
                                                             ItemStack itemStack,
                                                             CallbackInfo ci) {
        List<Cube> cubes = glacier$throwingCubes.get();
        glacier$throwingCubes.remove();
        if (!yeet || player == null || cubes == null) {
            return;
        }

        Vector3d view = player.getViewVector(0.0F);
        for (Cube cube : cubes) {
            if (cube == null || !cube.isAlive()) {
                continue;
            }
            double strength = CubePhysicalProperties.getPortalGunThrowStrength(cube);
            Vector3d throwMotion = view.scale(strength);
            if (IcePickConfig.isZeroGravity(cube)) {
                ModelCubeCollisionResolver.prepareZeroGravityThrow(cube, throwMotion);
            }
            cube.setDeltaMovement(throwMotion);
            if (IcePickConfig.isZeroGravity(cube)) {
                PortalGunThrowState.mark(cube, throwMotion);
            }
            cube.hasImpulse = true;
        }
    }
}
