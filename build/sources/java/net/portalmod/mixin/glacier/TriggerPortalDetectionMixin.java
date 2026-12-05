package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.trigger.PortalTriggerModeAccess;
import net.glacier.common.sorted.trigger.TriggerQuarterFieldAccess;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.AxisAlignedBB;
import net.portalmod.common.sorted.portal.PortalEntity;
import net.portalmod.common.sorted.trigger.TriggerBlock;
import net.portalmod.common.sorted.trigger.TriggerState;
import net.portalmod.common.sorted.trigger.TriggerTileEntity;
import net.portalmod.common.sorted.trigger.TriggerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.Set;

/** Adds portal-only detection and multi-boundary detection to PortalMod's Trigger tile entity. */
@Mixin(value = TriggerTileEntity.class, remap = false)
public abstract class TriggerPortalDetectionMixin implements PortalTriggerModeAccess {
    @Shadow private int entityCount;
    @Unique private boolean glacier$portalDetection;

    @Override public boolean glacier$isPortalDetection() { return glacier$portalDetection; }

    @Override
    public void glacier$setPortalDetection(boolean enabled) {
        if (glacier$portalDetection == enabled) return;
        glacier$portalDetection = enabled;
        TriggerTileEntity self = (TriggerTileEntity)(Object)this;
        self.setChanged();
        // Portal mode is model-data driven rather than a native blockstate property. Without
        // explicitly invalidating model data, Shift+Wrench could reach the third mode while the
        // renderer kept the cached MOB screen until another GUI/config update happened.
        self.requestModelDataUpdate();
        if (self.getLevel() != null) {
            BlockState state = self.getLevel().getBlockState(self.getBlockPos());
            self.getLevel().sendBlockUpdated(self.getBlockPos(), state, state, 3);
        }
    }

    @Inject(method = {"tick()V", "func_73660_a()V"}, at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private void glacier$detectAcrossBoundaries(CallbackInfo ci) {
        TriggerTileEntity self = (TriggerTileEntity)(Object)this;
        TriggerQuarterFieldAccess fields = self instanceof TriggerQuarterFieldAccess
                ? (TriggerQuarterFieldAccess)self : null;
        boolean multi = fields != null && fields.glacier$getBoundaryCount() > 1;
        if (!glacier$portalDetection && !multi) return;

        if (self.getLevel() == null) { ci.cancel(); return; }
        BlockState state = self.getLevel().getBlockState(self.getBlockPos());

        int configured = 0;
        if (fields != null) {
            for (int i = 0; i < fields.glacier$getBoundaryCount(); i++) if (fields.glacier$hasField(i)) configured++;
        } else if (self.hasField()) configured = 1;

        if (configured == 0) {
            if (state.getValue(TriggerBlock.STATE) != TriggerState.NULL) {
                self.getLevel().setBlockAndUpdate(self.getBlockPos(), state.setValue(TriggerBlock.STATE, TriggerState.NULL));
            }
            if (entityCount != 0) {
                entityCount = 0;
                self.getLevel().updateNeighborsAt(self.getBlockPos(), state.getBlock());
            }
            ci.cancel();
            return;
        }

        int count;
        if (multi && fields != null) {
            Set<Entity> found = new HashSet<>();
            for (int i = 0; i < fields.glacier$getBoundaryCount(); i++) {
                AxisAlignedBB field = fields.glacier$getField(i);
                if (field == null) continue;
                int mode = fields.glacier$getBoundaryMode(i);
                AxisAlignedBB worldField = field.move(self.getBlockPos());
                if (mode == 2) {
                    found.addAll(self.getLevel().getEntitiesOfClass(PortalEntity.class, worldField, portal -> true));
                } else {
                    TriggerType type = mode == 1 ? TriggerType.MOB : TriggerType.PLAYER;
                    found.addAll(self.getLevel().getEntitiesOfClass(LivingEntity.class, worldField,
                            type.getPredicate().and(entity -> !entity.isSpectator())));
                }
            }
            count = found.size();
        } else if (glacier$portalDetection) {
            Set<PortalEntity> found = new HashSet<>();
            glacier$forEachField(self, fields, field -> found.addAll(self.getLevel().getEntitiesOfClass(
                    PortalEntity.class, field.move(self.getBlockPos()), portal -> true)));
            count = found.size();
        } else {
            Set<LivingEntity> found = new HashSet<>();
            glacier$forEachField(self, fields, field -> found.addAll(self.getLevel().getEntitiesOfClass(
                    LivingEntity.class, field.move(self.getBlockPos()),
                    state.getValue(TriggerBlock.TYPE).getPredicate().and(entity -> !entity.isSpectator()))));
            count = found.size();
        }

        if (entityCount != count) {
            entityCount = count;
            self.getLevel().updateNeighborsAt(self.getBlockPos(), state.getBlock());
        }
        boolean shouldActivate = !self.isBeingConfigured() && count > 0;
        if (!state.getValue(TriggerBlock.STATE).isActive(shouldActivate)) {
            self.getLevel().setBlockAndUpdate(self.getBlockPos(),
                    state.setValue(TriggerBlock.STATE, TriggerState.fromActive(shouldActivate)));
        }
        ci.cancel();
    }

    @Unique
    private static void glacier$forEachField(TriggerTileEntity self, TriggerQuarterFieldAccess fields,
                                              java.util.function.Consumer<AxisAlignedBB> consumer) {
        if (fields == null) {
            AxisAlignedBB field = self.getField();
            if (field != null) consumer.accept(field);
            return;
        }
        for (int i = 0; i < fields.glacier$getBoundaryCount(); i++) {
            AxisAlignedBB field = fields.glacier$getField(i);
            if (field != null) consumer.accept(field);
        }
    }

    @Inject(method = {"save(Lnet/minecraft/nbt/CompoundNBT;)Lnet/minecraft/nbt/CompoundNBT;",
            "func_189515_b(Lnet/minecraft/nbt/CompoundNBT;)Lnet/minecraft/nbt/CompoundNBT;"},
            at = @At("TAIL"), require = 1, remap = false)
    private void glacier$savePortalDetection(CompoundNBT nbt, CallbackInfoReturnable<CompoundNBT> cir) {
        nbt.putBoolean("GlacierTriggerPortalDetection", glacier$portalDetection);
    }

    @Inject(method = "load(Lnet/minecraft/nbt/CompoundNBT;)V", at = @At("TAIL"), remap = false)
    private void glacier$loadPortalDetection(CompoundNBT nbt, CallbackInfo ci) {
        glacier$portalDetection = nbt.getBoolean("GlacierTriggerPortalDetection");
        ((TriggerTileEntity)(Object)this).requestModelDataUpdate();
    }
}
