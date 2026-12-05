package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.trigger.TriggerQuarterFieldAccess;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.portalmod.common.sorted.trigger.TriggerBlock;
import net.portalmod.common.sorted.trigger.TriggerTileEntity;
import net.portalmod.common.sorted.trigger.TriggerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds up to six independent quarter-block fields to PortalMod's original Trigger. */
@Mixin(value = TriggerTileEntity.class, remap = false)
public abstract class TriggerQuarterFieldMixin implements TriggerQuarterFieldAccess {
    @Shadow private BlockPos fieldStart;
    @Shadow private BlockPos fieldEnd;

    @Unique private static final String glacier$COUNT = "GlacierTriggerBoundaryCount";
    @Unique private static final String glacier$LIST = "GlacierTriggerBoundaries";
    @Unique private int glacier$boundaryCount = 1;
    @Unique private final boolean[] glacier$set = new boolean[MAX_BOUNDARIES];
    @Unique private final int[] glacier$sx = new int[MAX_BOUNDARIES];
    @Unique private final int[] glacier$sy = new int[MAX_BOUNDARIES];
    @Unique private final int[] glacier$sz = new int[MAX_BOUNDARIES];
    @Unique private final int[] glacier$ex = new int[MAX_BOUNDARIES];
    @Unique private final int[] glacier$ey = new int[MAX_BOUNDARIES];
    @Unique private final int[] glacier$ez = new int[MAX_BOUNDARIES];
    @Unique private final int[] glacier$mode = new int[MAX_BOUNDARIES];

    @Override public int glacier$getBoundaryCount() { return glacier$boundaryCount; }
    @Override public int glacier$getBoundaryMode(int boundary) { return boundary >= 0 && boundary < glacier$boundaryCount ? Math.max(0, Math.min(2, glacier$mode[boundary])) : 0; }
    @Override public void glacier$setBoundaryMode(int boundary, int mode) {
        if (boundary < 0 || boundary >= glacier$boundaryCount) return;
        glacier$mode[boundary] = Math.max(0, Math.min(2, mode));
        TriggerTileEntity self = (TriggerTileEntity)(Object)this;
        self.setChanged(); glacier$notifyUpdate(self);
    }

    @Override
    public void glacier$setBoundaryCount(int requested) {
        int count = Math.max(1, Math.min(MAX_BOUNDARIES, requested));
        if (count < glacier$boundaryCount) {
            for (int i = count; i < MAX_BOUNDARIES; i++) { glacier$set[i] = false; glacier$mode[i] = 0; }
        }
        glacier$boundaryCount = count;
        glacier$syncNativeBoundaryZero();
        TriggerTileEntity self = (TriggerTileEntity)(Object)this;
        self.setChanged();
        glacier$notifyUpdate(self);
    }

    @Override
    public void glacier$setQuarterField(int boundary, int sx, int sy, int sz, int ex, int ey, int ez) {
        if (boundary < 0 || boundary >= glacier$boundaryCount) return;
        glacier$set[boundary] = true;
        glacier$sx[boundary] = sx; glacier$sy[boundary] = sy; glacier$sz[boundary] = sz;
        glacier$ex[boundary] = ex; glacier$ey[boundary] = ey; glacier$ez[boundary] = ez;
        if (boundary == 0) glacier$syncNativeBoundaryZero();
        TriggerTileEntity self = (TriggerTileEntity)(Object)this;
        self.setChanged();
        glacier$notifyUpdate(self);
    }

    @Override
    public int[] glacier$getQuarterField(int boundary) {
        return boundary >= 0 && boundary < glacier$boundaryCount && glacier$set[boundary]
                ? new int[]{glacier$sx[boundary], glacier$sy[boundary], glacier$sz[boundary],
                glacier$ex[boundary], glacier$ey[boundary], glacier$ez[boundary]} : null;
    }

    @Override public boolean glacier$hasField(int boundary) {
        return boundary >= 0 && boundary < glacier$boundaryCount && glacier$set[boundary];
    }

    @Override public boolean glacier$hasFractionalField(int boundary) {
        return glacier$hasField(boundary) && (((glacier$sx[boundary] | glacier$sy[boundary] | glacier$sz[boundary]
                | glacier$ex[boundary] | glacier$ey[boundary] | glacier$ez[boundary]) & 3) != 0);
    }

    @Override
    public AxisAlignedBB glacier$getField(int boundary) {
        if (!glacier$hasField(boundary)) return null;
        return new AxisAlignedBB(
                Math.min(glacier$sx[boundary], glacier$ex[boundary]) / 4.0D,
                Math.min(glacier$sy[boundary], glacier$ey[boundary]) / 4.0D,
                Math.min(glacier$sz[boundary], glacier$ez[boundary]) / 4.0D,
                Math.max(glacier$sx[boundary], glacier$ex[boundary]) / 4.0D + 1.0D,
                Math.max(glacier$sy[boundary], glacier$ey[boundary]) / 4.0D + 1.0D,
                Math.max(glacier$sz[boundary], glacier$ez[boundary]) / 4.0D + 1.0D);
    }

    @Unique
    private void glacier$syncNativeBoundaryZero() {
        if (glacier$set[0]) {
            this.fieldStart = new BlockPos(Math.floorDiv(glacier$sx[0], 4), Math.floorDiv(glacier$sy[0], 4), Math.floorDiv(glacier$sz[0], 4));
            this.fieldEnd = new BlockPos(Math.floorDiv(glacier$ex[0], 4), Math.floorDiv(glacier$ey[0], 4), Math.floorDiv(glacier$ez[0], 4));
        } else {
            this.fieldStart = null;
            this.fieldEnd = null;
        }
    }

    @Unique
    private static void glacier$notifyUpdate(TriggerTileEntity self) {
        if (self.getLevel() == null) return;
        BlockState state = self.getLevel().getBlockState(self.getBlockPos());
        self.getLevel().sendBlockUpdated(self.getBlockPos(), state, state, 3);
    }

    @Inject(method = "getTriggerType", at = @At("HEAD"), cancellable = true, remap = false)
    private void glacier$liveTriggerType(CallbackInfoReturnable<TriggerType> cir) {
        TriggerTileEntity self = (TriggerTileEntity)(Object)this;
        if (self.getLevel() == null) return;
        BlockState state = self.getLevel().getBlockState(self.getBlockPos());
        if (state.hasProperty(TriggerBlock.TYPE)) cir.setReturnValue(state.getValue(TriggerBlock.TYPE));
    }

    /** Native/Wrench selection remains boundary #1 for backward compatibility. */
    @Inject(method = "setField", at = @At("TAIL"), remap = false)
    private void glacier$captureGridField(BlockPos start, BlockPos end, CallbackInfo ci) {
        if (start == null || end == null) {
            glacier$set[0] = false;
            return;
        }
        glacier$set[0] = true;
        glacier$sx[0] = start.getX() * 4; glacier$sy[0] = start.getY() * 4; glacier$sz[0] = start.getZ() * 4;
        glacier$ex[0] = end.getX() * 4; glacier$ey[0] = end.getY() * 4; glacier$ez[0] = end.getZ() * 4;
    }

    @Inject(method = "hasField", at = @At("HEAD"), cancellable = true, remap = false)
    private void glacier$anyField(CallbackInfoReturnable<Boolean> cir) {
        for (int i = 0; i < glacier$boundaryCount; i++) {
            if (glacier$set[i]) { cir.setReturnValue(true); return; }
        }
    }

    /** Legacy consumers get boundary #1, or the first configured field if #1 is empty. */
    @Inject(method = "getField", at = @At("HEAD"), cancellable = true, remap = false)
    private void glacier$compatFieldBox(CallbackInfoReturnable<AxisAlignedBB> cir) {
        if (glacier$set[0]) { cir.setReturnValue(glacier$getField(0)); return; }
        for (int i = 1; i < glacier$boundaryCount; i++) {
            if (glacier$set[i]) { cir.setReturnValue(glacier$getField(i)); return; }
        }
    }

    @Inject(method = {"save(Lnet/minecraft/nbt/CompoundNBT;)Lnet/minecraft/nbt/CompoundNBT;",
            "func_189515_b(Lnet/minecraft/nbt/CompoundNBT;)Lnet/minecraft/nbt/CompoundNBT;"},
            at = @At("TAIL"), require = 1, remap = false)
    private void glacier$saveFields(CompoundNBT nbt, CallbackInfoReturnable<CompoundNBT> cir) {
        nbt.putInt(glacier$COUNT, glacier$boundaryCount);
        ListNBT list = new ListNBT();
        for (int i = 0; i < glacier$boundaryCount; i++) {
            CompoundNBT entry = new CompoundNBT();
            entry.putBoolean("HasField", glacier$set[i]);
            entry.putInt("Mode", glacier$getBoundaryMode(i));
            if (glacier$set[i]) {
                entry.putInt("SX", glacier$sx[i]); entry.putInt("SY", glacier$sy[i]); entry.putInt("SZ", glacier$sz[i]);
                entry.putInt("EX", glacier$ex[i]); entry.putInt("EY", glacier$ey[i]); entry.putInt("EZ", glacier$ez[i]);
            }
            list.add(entry);
        }
        nbt.put(glacier$LIST, list);
        // Compatibility keys remain boundary #1.
        if (glacier$set[0]) {
            nbt.putInt("GlacierTriggerStartQX", glacier$sx[0]); nbt.putInt("GlacierTriggerStartQY", glacier$sy[0]); nbt.putInt("GlacierTriggerStartQZ", glacier$sz[0]);
            nbt.putInt("GlacierTriggerEndQX", glacier$ex[0]); nbt.putInt("GlacierTriggerEndQY", glacier$ey[0]); nbt.putInt("GlacierTriggerEndQZ", glacier$ez[0]);
        }
    }

    @Inject(method = "load(Lnet/minecraft/nbt/CompoundNBT;)V", at = @At("TAIL"), remap = false)
    private void glacier$loadFields(CompoundNBT nbt, CallbackInfo ci) {
        for (int i = 0; i < MAX_BOUNDARIES; i++) { glacier$set[i] = false; glacier$mode[i] = 0; }
        if (nbt.contains(glacier$LIST, 9)) {
            glacier$boundaryCount = Math.max(1, Math.min(MAX_BOUNDARIES, nbt.getInt(glacier$COUNT)));
            ListNBT list = nbt.getList(glacier$LIST, 10);
            for (int i = 0; i < glacier$boundaryCount && i < list.size(); i++) {
                CompoundNBT entry = list.getCompound(i);
                glacier$mode[i] = entry.contains("Mode",3) ? Math.max(0, Math.min(2, entry.getInt("Mode"))) : 0;
                if (!entry.getBoolean("HasField")) continue;
                glacier$set[i] = true;
                glacier$sx[i] = entry.getInt("SX"); glacier$sy[i] = entry.getInt("SY"); glacier$sz[i] = entry.getInt("SZ");
                glacier$ex[i] = entry.getInt("EX"); glacier$ey[i] = entry.getInt("EY"); glacier$ez[i] = entry.getInt("EZ");
            }
        } else {
            glacier$boundaryCount = 1;
            if (nbt.contains("GlacierTriggerStartQX", 3) && nbt.contains("GlacierTriggerEndQX", 3)) {
                glacier$set[0] = true;
                glacier$sx[0] = nbt.getInt("GlacierTriggerStartQX"); glacier$sy[0] = nbt.getInt("GlacierTriggerStartQY"); glacier$sz[0] = nbt.getInt("GlacierTriggerStartQZ");
                glacier$ex[0] = nbt.getInt("GlacierTriggerEndQX"); glacier$ey[0] = nbt.getInt("GlacierTriggerEndQY"); glacier$ez[0] = nbt.getInt("GlacierTriggerEndQZ");
            } else if (fieldStart != null && fieldEnd != null) {
                glacier$set[0] = true;
                glacier$sx[0] = fieldStart.getX() * 4; glacier$sy[0] = fieldStart.getY() * 4; glacier$sz[0] = fieldStart.getZ() * 4;
                glacier$ex[0] = fieldEnd.getX() * 4; glacier$ey[0] = fieldEnd.getY() * 4; glacier$ez[0] = fieldEnd.getZ() * 4;
            }
        }
        glacier$syncNativeBoundaryZero();
    }

    @Inject(method = {
            "rotate(Lnet/minecraft/util/Rotation;)V",
            "func_189667_a(Lnet/minecraft/util/Rotation;)V"
    }, at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void glacier$rotateAll(Rotation rotation, CallbackInfo ci) {
        for (int i = 0; i < glacier$boundaryCount; i++) {
            if (!glacier$set[i]) continue;
            int sx = glacier$sx[i], sz = glacier$sz[i], ex = glacier$ex[i], ez = glacier$ez[i];
            switch (rotation) {
                case CLOCKWISE_90:
                    glacier$sx[i] = -sz; glacier$sz[i] = sx; glacier$ex[i] = -ez; glacier$ez[i] = ex; break;
                case CLOCKWISE_180:
                    glacier$sx[i] = -sx; glacier$sz[i] = -sz; glacier$ex[i] = -ex; glacier$ez[i] = -ez; break;
                case COUNTERCLOCKWISE_90:
                    glacier$sx[i] = sz; glacier$sz[i] = -sx; glacier$ex[i] = ez; glacier$ez[i] = -ex; break;
                default: break;
            }
        }
        glacier$syncNativeBoundaryZero();
        ((TriggerTileEntity)(Object)this).setChanged();
        ci.cancel();
    }

    @Inject(method = {
            "mirror(Lnet/minecraft/util/Mirror;)V",
            "func_189668_a(Lnet/minecraft/util/Mirror;)V"
    }, at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void glacier$mirrorAll(Mirror mirror, CallbackInfo ci) {
        int flipX = mirror == Mirror.FRONT_BACK ? -1 : 1;
        int flipZ = mirror == Mirror.LEFT_RIGHT ? -1 : 1;
        for (int i = 0; i < glacier$boundaryCount; i++) {
            if (!glacier$set[i]) continue;
            glacier$sx[i] *= flipX; glacier$ex[i] *= flipX;
            glacier$sz[i] *= flipZ; glacier$ez[i] *= flipZ;
        }
        glacier$syncNativeBoundaryZero();
        ((TriggerTileEntity)(Object)this).setChanged();
        ci.cancel();
    }
}
