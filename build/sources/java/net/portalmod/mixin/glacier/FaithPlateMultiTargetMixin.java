package net.portalmod.mixin.glacier;

import net.glacier.faithplate.FaithPlateMultiTargetAccess;
import net.glacier.util.FaithPlateHammerConfiguration;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.util.Direction;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.faithplate.FaithPlateTileEntity;
import net.portalmod.common.sorted.portal.VolatilePortalHelperManager;
import net.portalmod.core.math.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.ArrayList;
import java.util.List;

/** Adds ordered, filtered target slots while retaining PortalMod's native parabola/launch implementation. */
@Mixin(value = FaithPlateTileEntity.class, remap = false)
public abstract class FaithPlateMultiTargetMixin implements FaithPlateMultiTargetAccess {
    @Shadow private Vector3d targetPos;
    @Shadow private Direction targetFace;
    @Shadow private Float height;
    @Invoker("launchEntity") protected abstract void glacier$invokeLaunchEntity(Entity entity);

    @Unique private static final String GLACIER_TARGETS_NBT = "GlacierFaithPlateTargets";
    @Unique private final List<CompoundNBT> glacier$targets = new ArrayList<>();
    @Unique private boolean glacier$multiTargetConfigured;
    @Unique private int glacier$configuringTargetSlot = -1;

    @Override
    public CompoundNBT glacier$snapshotFaithPlateTargets() {
        glacier$seedFromNativeIfNeeded();
        CompoundNBT data = new CompoundNBT();
        ListNBT list = new ListNBT();
        for (CompoundNBT entry : this.glacier$targets) list.add(entry.copy());
        if (list.isEmpty()) list.add(glacier$blankTarget());
        data.put(FaithPlateHammerConfiguration.TARGETS_NBT, list);
        return data;
    }

    @Override
    public void glacier$applyFaithPlateTargets(CompoundNBT data) {
        if (data == null) return;
        ListNBT input = data.getList(FaithPlateHammerConfiguration.TARGETS_NBT, 10);
        this.glacier$targets.clear();
        int count = Math.max(1, Math.min(FaithPlateHammerConfiguration.MAX_TARGETS, input.size()));
        for (int i = 0; i < count; i++) this.glacier$targets.add(glacier$sanitizeEntry(input.getCompound(i)));
        if (this.glacier$targets.isEmpty()) this.glacier$targets.add(glacier$blankTarget());
        this.glacier$multiTargetConfigured = true;
        glacier$syncNativeTarget();
    }

    @Override
    public void glacier$beginFaithPlateTargetConfiguration(ServerPlayerEntity player, int slot) {
        glacier$seedFromNativeIfNeeded();
        while (this.glacier$targets.size() <= slot && this.glacier$targets.size() < FaithPlateHammerConfiguration.MAX_TARGETS) {
            this.glacier$targets.add(glacier$blankTarget());
        }
        this.glacier$multiTargetConfigured = true;
        this.glacier$configuringTargetSlot = Math.max(0, Math.min(slot, this.glacier$targets.size() - 1));
        ((FaithPlateTileEntity)(Object)this).startConfiguration(player);
    }

    /**
     * PortalMod's stock Wrench bypasses Glacier's Hammer packet, so claim target slot 1 before
     * the native Faith Plate configuration session begins. This keeps the original Wrench fully
     * functional after multi-target support is enabled. A stock-Wrench edit deliberately restores
     * the normal PortalMod behaviour for slot 1: all supported entity filters use that target.
     */
    @Inject(
            method = "startConfiguration(Lnet/minecraft/entity/player/ServerPlayerEntity;)V",
            at = @At("HEAD"),
            require = 1,
            remap = false
    )
    private void glacier$prepareDefaultWrenchTarget(ServerPlayerEntity player, CallbackInfo ci) {
        // Glacier's Hammer path selects a slot before calling startConfiguration; do not override it.
        if (this.glacier$configuringTargetSlot >= 0) return;

        glacier$seedFromNativeIfNeeded();
        if (this.glacier$targets.isEmpty()) this.glacier$targets.add(glacier$blankTarget());
        this.glacier$multiTargetConfigured = true;
        this.glacier$configuringTargetSlot = 0;

        CompoundNBT first = this.glacier$targets.get(0);
        first.putInt(FaithPlateHammerConfiguration.MASK_NBT, FaithPlateHammerConfiguration.ALL);
    }

    @Redirect(
            method = {"tick()V", "func_73660_a()V"},
            at = @At(value = "INVOKE", target = "Lnet/portalmod/common/sorted/faithplate/FaithPlateTileEntity;launchEntity(Lnet/minecraft/entity/Entity;)V"),
            require = 1,
            remap = false
    )
    private void glacier$routeEntityToFilteredTarget(FaithPlateTileEntity self, Entity entity) {
        if (!this.glacier$multiTargetConfigured) {
            this.glacier$invokeLaunchEntity(entity);
            return;
        }
        CompoundNBT selected = glacier$firstTargetFor(entity);
        if (selected == null || !selected.getBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT)) return;
        CompoundNBT target = selected.getCompound(FaithPlateHammerConfiguration.TARGET_NBT);
        Vector3d oldPos = this.targetPos;
        Direction oldFace = this.targetFace;
        Float oldHeight = this.height;
        try {
            glacier$loadNativeTarget(target);
            if (this.targetPos != null && this.targetFace != null && this.height != null) this.glacier$invokeLaunchEntity(entity);
        } finally {
            this.targetPos = oldPos;
            this.targetFace = oldFace;
            this.height = oldHeight;
        }
    }

    /** Native target-selection packets call load(CompoundNBT); capture that result into the selected Glacier slot. */
    @Inject(method = "load(Lnet/minecraft/nbt/CompoundNBT;)V", at = @At("TAIL"), require = 1, remap = false)
    private void glacier$loadTargetsAndCaptureNativeSelection(CompoundNBT nbt, CallbackInfo ci) {
        if (nbt.contains(GLACIER_TARGETS_NBT, 9)) {
            this.glacier$targets.clear();
            ListNBT list = nbt.getList(GLACIER_TARGETS_NBT, 10);
            for (int i = 0; i < list.size() && i < FaithPlateHammerConfiguration.MAX_TARGETS; i++) {
                this.glacier$targets.add(glacier$sanitizeEntry(list.getCompound(i)));
            }
            this.glacier$multiTargetConfigured = !this.glacier$targets.isEmpty();
            if (this.glacier$multiTargetConfigured) glacier$syncNativeTarget();
            return;
        }

        if (this.glacier$configuringTargetSlot >= 0 && nbt.contains("target", 10)) {
            while (this.glacier$targets.size() <= this.glacier$configuringTargetSlot
                    && this.glacier$targets.size() < FaithPlateHammerConfiguration.MAX_TARGETS) {
                this.glacier$targets.add(glacier$blankTarget());
            }
            if (this.glacier$configuringTargetSlot < this.glacier$targets.size()) {
                CompoundNBT entry = this.glacier$targets.get(this.glacier$configuringTargetSlot);
                entry.putBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT, true);
                entry.put(FaithPlateHammerConfiguration.TARGET_NBT, nbt.getCompound("target").copy());
                if (!entry.contains(FaithPlateHammerConfiguration.MASK_NBT)) {
                    entry.putInt(FaithPlateHammerConfiguration.MASK_NBT, FaithPlateHammerConfiguration.ALL);
                }
                this.glacier$multiTargetConfigured = true;
                glacier$syncNativeTarget();
                FaithPlateTileEntity self = (FaithPlateTileEntity)(Object)this;
                self.setChanged();
                if (self.getLevel() != null) self.getLevel().sendBlockUpdated(self.getBlockPos(), self.getBlockState(), self.getBlockState(), 3);
            }
        }
    }

    @Inject(method = "endConfiguration()V", at = @At("TAIL"), require = 1, remap = false)
    private void glacier$finishSelectedTarget(CallbackInfo ci) {
        this.glacier$configuringTargetSlot = -1;
        glacier$syncNativeTarget();
    }

    @Inject(method = {
            "save(Lnet/minecraft/nbt/CompoundNBT;)Lnet/minecraft/nbt/CompoundNBT;",
            "func_189515_b(Lnet/minecraft/nbt/CompoundNBT;)Lnet/minecraft/nbt/CompoundNBT;"
    }, at = @At("RETURN"), require = 1, remap = false)
    private void glacier$saveTargets(CompoundNBT nbt, CallbackInfoReturnable<CompoundNBT> cir) {
        if (!this.glacier$multiTargetConfigured) return;
        CompoundNBT out = cir.getReturnValue();
        if (out == null) out = nbt;
        ListNBT list = new ListNBT();
        for (CompoundNBT entry : this.glacier$targets) list.add(entry.copy());
        out.put(GLACIER_TARGETS_NBT, list);
    }

    /** Native only exposes one helper; add the remaining configured target helpers for mapper parity. */
    @Inject(method = {"tick()V", "func_73660_a()V"}, at = @At("TAIL"), require = 1, remap = false)
    private void glacier$extraTargetHelpers(CallbackInfo ci) {
        if (!this.glacier$multiTargetConfigured) return;
        FaithPlateTileEntity self = (FaithPlateTileEntity)(Object)this;
        if (self.getLevel() == null || self.getLevel().isClientSide) return;
        boolean skippedNative = false;
        for (CompoundNBT entry : this.glacier$targets) {
            if (!entry.getBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT)) continue;
            if (!skippedNative) { skippedNative = true; continue; }
            CompoundNBT target = entry.getCompound(FaithPlateHammerConfiguration.TARGET_NBT);
            if (!glacier$validTarget(target)) continue;
            Vector3d pos = new Vector3d(target.getDouble("x"), target.getDouble("y"), target.getDouble("z"));
            Direction face = Direction.from3DDataValue(target.getByte("side"));
            Vec3 helper = new Vec3(pos).add(self.getBlockPos()).add(.5).add(new Vec3(face).mul(.5));
            VolatilePortalHelperManager.getInstance().addVolatilePortalHelper(self.getLevel(), helper, face, 1);
        }
    }

    @Inject(method = {
            "rotate(Lnet/minecraft/util/Rotation;)V",
            "func_189667_a(Lnet/minecraft/util/Rotation;)V"
    }, at = @At("TAIL"), require = 1, remap = false)
    private void glacier$rotateTargets(Rotation rotation, CallbackInfo ci) {
        if (!this.glacier$multiTargetConfigured) return;
        for (CompoundNBT entry : this.glacier$targets) {
            if (!entry.getBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT)) continue;
            CompoundNBT t = entry.getCompound(FaithPlateHammerConfiguration.TARGET_NBT);
            if (!glacier$validTarget(t)) continue;
            Vector3d p = new Vector3d(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"));
            switch (rotation) {
                case CLOCKWISE_90: p = new Vector3d(-p.z, p.y, p.x); break;
                case CLOCKWISE_180: p = new Vector3d(-p.x, p.y, -p.z); break;
                case COUNTERCLOCKWISE_90: p = new Vector3d(p.z, p.y, -p.x); break;
                default: break;
            }
            Direction face = rotation.rotate(Direction.from3DDataValue(t.getByte("side")));
            t.putDouble("x", p.x); t.putDouble("y", p.y); t.putDouble("z", p.z);
            t.putByte("side", (byte)face.get3DDataValue());
        }
        glacier$syncNativeTarget();
    }

    @Inject(method = {
            "mirror(Lnet/minecraft/util/Mirror;)V",
            "func_189668_a(Lnet/minecraft/util/Mirror;)V"
    }, at = @At("TAIL"), require = 1, remap = false)
    private void glacier$mirrorTargets(Mirror mirror, CallbackInfo ci) {
        if (!this.glacier$multiTargetConfigured) return;
        for (CompoundNBT entry : this.glacier$targets) {
            if (!entry.getBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT)) continue;
            CompoundNBT t = entry.getCompound(FaithPlateHammerConfiguration.TARGET_NBT);
            if (!glacier$validTarget(t)) continue;
            Vector3d p = new Vector3d(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"));
            p = new Vector3d(p.x * (mirror == Mirror.FRONT_BACK ? -1 : 1), p.y,
                    p.z * (mirror == Mirror.LEFT_RIGHT ? -1 : 1));
            Direction face = mirror.mirror(Direction.from3DDataValue(t.getByte("side")));
            t.putDouble("x", p.x); t.putDouble("y", p.y); t.putDouble("z", p.z);
            t.putByte("side", (byte)face.get3DDataValue());
        }
        glacier$syncNativeTarget();
    }

    @Unique
    private void glacier$seedFromNativeIfNeeded() {
        if (this.glacier$multiTargetConfigured || !this.glacier$targets.isEmpty()) return;
        CompoundNBT entry = glacier$blankTarget();
        if (this.targetPos != null && this.targetFace != null && this.height != null) {
            entry.putBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT, true);
            entry.put(FaithPlateHammerConfiguration.TARGET_NBT, glacier$nativeTarget());
        }
        this.glacier$targets.add(entry);
    }

    @Unique
    private CompoundNBT glacier$firstTargetFor(Entity entity) {
        int bit = glacier$entityBit(entity);
        for (CompoundNBT entry : this.glacier$targets) {
            if (entry.getBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT)
                    && (FaithPlateHammerConfiguration.mask(entry) & bit) != 0) return entry;
        }
        return null;
    }

    @Unique
    private static int glacier$entityBit(Entity entity) {
        if (entity instanceof PlayerEntity) return FaithPlateHammerConfiguration.PLAYERS;
        if (entity instanceof Cube) return FaithPlateHammerConfiguration.CUBES;
        if (entity instanceof MobEntity) return FaithPlateHammerConfiguration.MOBS;
        if (entity instanceof LivingEntity) return FaithPlateHammerConfiguration.OTHER_LIVING;
        return 0;
    }

    @Unique
    private void glacier$syncNativeTarget() {
        for (CompoundNBT entry : this.glacier$targets) {
            if (entry.getBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT)) {
                CompoundNBT target = entry.getCompound(FaithPlateHammerConfiguration.TARGET_NBT);
                if (glacier$validTarget(target)) { glacier$loadNativeTarget(target); return; }
            }
        }
        this.targetPos = null;
        this.targetFace = null;
        this.height = null;
    }

    @Unique
    private CompoundNBT glacier$nativeTarget() {
        CompoundNBT target = new CompoundNBT();
        target.putDouble("x", this.targetPos.x());
        target.putDouble("y", this.targetPos.y());
        target.putDouble("z", this.targetPos.z());
        target.putByte("side", (byte)this.targetFace.get3DDataValue());
        target.putFloat("height", this.height);
        return target;
    }

    @Unique
    private void glacier$loadNativeTarget(CompoundNBT target) {
        if (!glacier$validTarget(target)) return;
        this.targetPos = new Vector3d(target.getDouble("x"), target.getDouble("y"), target.getDouble("z"));
        this.targetFace = Direction.from3DDataValue(target.getByte("side"));
        this.height = target.getFloat("height");
    }

    @Unique
    private static CompoundNBT glacier$blankTarget() {
        CompoundNBT entry = new CompoundNBT();
        entry.putBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT, false);
        entry.putInt(FaithPlateHammerConfiguration.MASK_NBT, FaithPlateHammerConfiguration.ALL);
        return entry;
    }

    @Unique
    private static CompoundNBT glacier$sanitizeEntry(CompoundNBT source) {
        CompoundNBT entry = new CompoundNBT();
        int mask = FaithPlateHammerConfiguration.mask(source);
        entry.putInt(FaithPlateHammerConfiguration.MASK_NBT, mask == 0 ? FaithPlateHammerConfiguration.ALL : mask);
        if (source != null && source.getBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT)
                && source.contains(FaithPlateHammerConfiguration.TARGET_NBT, 10)
                && glacier$validTarget(source.getCompound(FaithPlateHammerConfiguration.TARGET_NBT))) {
            entry.putBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT, true);
            entry.put(FaithPlateHammerConfiguration.TARGET_NBT,
                    source.getCompound(FaithPlateHammerConfiguration.TARGET_NBT).copy());
        } else {
            entry.putBoolean(FaithPlateHammerConfiguration.CONFIGURED_NBT, false);
        }
        return entry;
    }

    @Unique
    private static boolean glacier$validTarget(CompoundNBT target) {
        return target != null && target.contains("x") && target.contains("y") && target.contains("z")
                && target.contains("side") && target.contains("height");
    }
}
