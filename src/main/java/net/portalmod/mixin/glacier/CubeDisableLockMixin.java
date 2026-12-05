package net.portalmod.mixin.glacier;

import net.glacier.common.CubeWeightState;
import net.glacier.util.CubeLockdown;
import net.glacier.util.DisabledCubeState;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.portalmod.common.sorted.cube.Cube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds synchronized universal and Cube-specific Ice Pick data to PortalMod cubes. */
@Mixin(Cube.class)
public abstract class CubeDisableLockMixin implements DisabledCubeState, CubeWeightState {
    @Unique private static final DataParameter<Boolean> glacier$disabledData =
            EntityDataManager.defineId(Cube.class, DataSerializers.BOOLEAN);
    @Unique private static final DataParameter<Boolean> glacier$ungrabbableData =
            EntityDataManager.defineId(Cube.class, DataSerializers.BOOLEAN);
    @Unique private static final DataParameter<Boolean> glacier$collisionDisabledData =
            EntityDataManager.defineId(Cube.class, DataSerializers.BOOLEAN);
    @Unique private static final DataParameter<Integer> glacier$icePickFlagsData =
            EntityDataManager.defineId(Cube.class, DataSerializers.INT);
    @Unique private static final DataParameter<Float> glacier$configuredWeightData =
            EntityDataManager.defineId(Cube.class, DataSerializers.FLOAT);

    @Override
    public void glacier$defineDisabledData() {
        Cube cube = (Cube)(Object)this;
        cube.getEntityData().define(glacier$disabledData, false);
        cube.getEntityData().define(glacier$ungrabbableData, false);
        cube.getEntityData().define(glacier$collisionDisabledData, false);
        cube.getEntityData().define(glacier$icePickFlagsData, 0);
        cube.getEntityData().define(glacier$configuredWeightData, 0.0F);
    }

    @Override public boolean glacier$isDisabled() {
        return ((Cube)(Object)this).getEntityData().get(glacier$disabledData);
    }

    @Override public void glacier$setDisabled(boolean disabled) {
        ((Cube)(Object)this).getEntityData().set(glacier$disabledData, disabled);
    }

    @Override public boolean glacier$isUngrabbable() {
        return ((Cube)(Object)this).getEntityData().get(glacier$ungrabbableData);
    }

    @Override public void glacier$setUngrabbable(boolean ungrabbable) {
        ((Cube)(Object)this).getEntityData().set(glacier$ungrabbableData, ungrabbable);
    }

    @Override public boolean glacier$isCollisionDisabled() {
        return ((Cube)(Object)this).getEntityData().get(glacier$collisionDisabledData);
    }

    @Override public void glacier$setCollisionDisabled(boolean collisionDisabled) {
        ((Cube)(Object)this).getEntityData().set(glacier$collisionDisabledData, collisionDisabled);
    }

    @Override public int glacier$getIcePickFlags() {
        return ((Cube)(Object)this).getEntityData().get(glacier$icePickFlagsData);
    }

    @Override public void glacier$setIcePickFlags(int flags) {
        ((Cube)(Object)this).getEntityData().set(glacier$icePickFlagsData, flags);
    }


    @Override public float glacier$getConfiguredWeight() {
        return ((Cube)(Object)this).getEntityData().get(glacier$configuredWeightData);
    }

    @Override public void glacier$setConfiguredWeight(float weight) {
        ((Cube)(Object)this).getEntityData().set(glacier$configuredWeightData, weight);
    }

    @Inject(method = "isPushable()Z", at = @At("HEAD"), cancellable = true)
    private void glacier$disabledCubeIsNotPushable(CallbackInfoReturnable<Boolean> cir) {
        if (CubeLockdown.hasNoEntityPush((Cube)(Object)this)) cir.setReturnValue(false);
    }
}
