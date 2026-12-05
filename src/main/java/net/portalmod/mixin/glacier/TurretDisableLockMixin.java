package net.portalmod.mixin.glacier;

import net.glacier.util.DisabledCubeState;
import net.glacier.util.TurretFriendState;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.portalmod.common.sorted.turret.TurretEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Adds synchronized universal and turret-specific Ice Pick data to turrets. */
@Mixin(TurretEntity.class)
public abstract class TurretDisableLockMixin implements DisabledCubeState, TurretFriendState {
    @Unique private static final DataParameter<Boolean> glacier$disabledData =
            EntityDataManager.defineId(TurretEntity.class, DataSerializers.BOOLEAN);
    @Unique private static final DataParameter<Boolean> glacier$ungrabbableData =
            EntityDataManager.defineId(TurretEntity.class, DataSerializers.BOOLEAN);
    @Unique private static final DataParameter<Boolean> glacier$collisionDisabledData =
            EntityDataManager.defineId(TurretEntity.class, DataSerializers.BOOLEAN);
    @Unique private static final DataParameter<Integer> glacier$icePickFlagsData =
            EntityDataManager.defineId(TurretEntity.class, DataSerializers.INT);
    @Unique private static final DataParameter<String> glacier$friendlyNamesData =
            EntityDataManager.defineId(TurretEntity.class, DataSerializers.STRING);

    @Override
    public void glacier$defineDisabledData() {
        TurretEntity turret = (TurretEntity)(Object)this;
        turret.getEntityData().define(glacier$disabledData, false);
        turret.getEntityData().define(glacier$ungrabbableData, false);
        turret.getEntityData().define(glacier$collisionDisabledData, false);
        turret.getEntityData().define(glacier$icePickFlagsData, 0);
        turret.getEntityData().define(glacier$friendlyNamesData, "");
    }

    @Override public boolean glacier$isDisabled() {
        return ((TurretEntity)(Object)this).getEntityData().get(glacier$disabledData);
    }

    @Override public void glacier$setDisabled(boolean disabled) {
        ((TurretEntity)(Object)this).getEntityData().set(glacier$disabledData, disabled);
    }

    @Override public boolean glacier$isUngrabbable() {
        return ((TurretEntity)(Object)this).getEntityData().get(glacier$ungrabbableData);
    }

    @Override public void glacier$setUngrabbable(boolean ungrabbable) {
        ((TurretEntity)(Object)this).getEntityData().set(glacier$ungrabbableData, ungrabbable);
    }

    @Override public boolean glacier$isCollisionDisabled() {
        return ((TurretEntity)(Object)this).getEntityData().get(glacier$collisionDisabledData);
    }

    @Override public void glacier$setCollisionDisabled(boolean collisionDisabled) {
        ((TurretEntity)(Object)this).getEntityData().set(glacier$collisionDisabledData, collisionDisabled);
    }

    @Override public int glacier$getIcePickFlags() {
        return ((TurretEntity)(Object)this).getEntityData().get(glacier$icePickFlagsData);
    }

    @Override public void glacier$setIcePickFlags(int flags) {
        ((TurretEntity)(Object)this).getEntityData().set(glacier$icePickFlagsData, flags);
    }

    @Override public String glacier$getFriendlyNames() {
        return ((TurretEntity)(Object)this).getEntityData().get(glacier$friendlyNamesData);
    }

    @Override public void glacier$setFriendlyNames(String names) {
        ((TurretEntity)(Object)this).getEntityData().set(glacier$friendlyNamesData, names == null ? "" : names);
    }
}
