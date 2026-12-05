package net.portalmod.mixin.glacier;

import net.glacier.common.CubePhysicalProperties;
import net.glacier.util.CohesionGelConfig;
import net.glacier.util.CubeLockdown;
import net.glacier.util.DisabledCubeState;
import net.glacier.util.IcePickConfig;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.CompoundNBT;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Defines, saves, and loads persistent Ice Pick data for all cubes and turrets. */
@Mixin(TestElementEntity.class)
public abstract class TestElementCubeDisableStateMixin {
    @Inject(method = "defineSynchedData()V", at = @At("TAIL"))
    private void glacier$defineIcePickData(CallbackInfo ci) {
        if ((Object)this instanceof DisabledCubeState) {
            ((DisabledCubeState)(Object)this).glacier$defineDisabledData();
        }
    }

    @Inject(method = "addAdditionalSaveData(Lnet/minecraft/nbt/CompoundNBT;)V", at = @At("TAIL"))
    private void glacier$saveIcePickData(CompoundNBT nbt, CallbackInfo ci) {
        if (!((Object)this instanceof DisabledCubeState)) return;

        DisabledCubeState state = (DisabledCubeState)(Object)this;
        glacier$writeBoolean(nbt, CubeLockdown.DISABLED_NBT, state.glacier$isDisabled());
        glacier$writeBoolean(nbt, CubeLockdown.UNGRABBABLE_NBT, state.glacier$isUngrabbable());
        glacier$writeBoolean(nbt, CubeLockdown.COLLISION_DISABLED_NBT, state.glacier$isCollisionDisabled());
        Entity entity = (Entity)(Object)this;
        IcePickConfig.saveState(entity, nbt);
        if (entity instanceof Cube) {
            Cube cube = (Cube)entity;
            CubePhysicalProperties.saveWeight(cube, nbt);
            CohesionGelConfig.save(cube, nbt);
        }
    }

    @Inject(method = "readAdditionalSaveData(Lnet/minecraft/nbt/CompoundNBT;)V", at = @At("TAIL"))
    private void glacier$loadIcePickData(CompoundNBT nbt, CallbackInfo ci) {
        if (!((Object)this instanceof DisabledCubeState)) return;

        boolean disabled = nbt.getBoolean(CubeLockdown.DISABLED_NBT);
        boolean ungrabbable = nbt.getBoolean(CubeLockdown.UNGRABBABLE_NBT);
        boolean noCollide = nbt.getBoolean(CubeLockdown.COLLISION_DISABLED_NBT);

        // General Disable, Ungrabbable, and No Collide states are independent.

        Entity entity = (Entity)(Object)this;
        CubeLockdown.setDisabledCube(entity, disabled);
        CubeLockdown.setUngrabbableCube(entity, ungrabbable);
        CubeLockdown.setCollisionDisabled(entity, noCollide);
        IcePickConfig.loadState(entity, nbt);
        if (entity instanceof Cube) {
            Cube cube = (Cube)entity;
            CubePhysicalProperties.loadWeight(cube, nbt);
            CohesionGelConfig.load(cube, nbt);
        }
    }

    private static void glacier$writeBoolean(CompoundNBT nbt, String key, boolean value) {
        if (value) nbt.putBoolean(key, true);
        else nbt.remove(key);
    }
}
