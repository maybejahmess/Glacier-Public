package net.portalmod.mixin.glacier;

import net.glacier.portal.TriShotAutoPortalAccess;
import net.glacier.portal.TriShotPortalRuntime;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.Direction;
import net.minecraft.util.Tuple;
import net.minecraft.world.World;
import net.portalmod.common.sorted.autoportal.AutoPortalBlock;
import net.portalmod.common.sorted.autoportal.AutoPortalTileEntity;
import net.portalmod.common.sorted.portal.PortalColors;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portal.PortalEntity;
import net.portalmod.common.sorted.portal.PortalPlacer;
import net.portalmod.core.math.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.UUID;

/** Adds a persistent third/Tertiary mode to PortalMod's Auto Portal without extending PortalEnd. */
@Mixin(value = AutoPortalTileEntity.class, remap = false)
public abstract class TriShotAutoPortalTileEntityMixin implements TriShotAutoPortalAccess {
    @Shadow public UUID gunUUID;
    @Shadow public PortalEnd end;
    @Shadow public Integer primaryColor;
    @Shadow public Integer secondaryColor;
    @Shadow public UUID lastOpenedUUID;

    @Unique private static final String GLACIER_TRI_SHOT = "GlacierTriShot";
    @Unique private static final String GLACIER_TRI_SHOT_MODE = "GlacierTriShotMode";
    @Unique private static final String GLACIER_TERTIARY_COLOR = "GlacierTertiaryColor";

    /** 0=Primary, 1=Secondary, 2=Tertiary. */
    @Unique private int glacier$triShotMode = 1;
    @Unique private boolean glacier$triShotLinked;
    @Unique private Integer glacier$tertiaryColor;

    @Override
    public void glacier$linkTriShot(UUID root, int primaryColor, int secondaryColor, int tertiaryColor, int mode) {
        this.gunUUID = root;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.glacier$tertiaryColor = tertiaryColor;
        this.glacier$triShotLinked = true;
        this.glacier$triShotMode = glacier$normalizeMode(mode);
        this.end = this.glacier$triShotMode == 0 ? PortalEnd.PRIMARY : PortalEnd.SECONDARY;

        AutoPortalTileEntity self = (AutoPortalTileEntity)(Object)this;
        World level = self.getLevel();
        if (level != null && !level.isClientSide) {
            TriShotPortalRuntime.registerServerRootAndBroadcast(root);
        } else {
            TriShotPortalRuntime.registerRoot(root);
        }
        self.sendUpdate();
    }

    @Override
    public boolean glacier$isTriShotLinked() {
        return this.glacier$triShotLinked;
    }

    @Override
    public int glacier$getTriShotMode() {
        return this.glacier$triShotMode;
    }

    @Override
    public void glacier$cycleTriShotMode() {
        if (!this.glacier$triShotLinked) return;
        this.glacier$triShotMode = (this.glacier$triShotMode + 1) % 3;
        // PortalMod itself can only store PRIMARY/SECONDARY. Keep a harmless
        // native value mirrored while Glacier owns the logical Tertiary state.
        this.end = this.glacier$triShotMode == 0 ? PortalEnd.PRIMARY : PortalEnd.SECONDARY;
        ((AutoPortalTileEntity)(Object)this).sendUpdate();
    }

    /** A regular Portal Gun relink must clear any old Tri-Shot extension state. */
    @Inject(method = "link(Ljava/util/UUID;Lnet/portalmod/common/sorted/portal/PortalEnd;II)V", at = @At("HEAD"), require = 1)
    private void glacier$clearTriShotOnNormalLink(UUID gunUUID, PortalEnd end, int primaryColor, int secondaryColor, CallbackInfo ci) {
        this.glacier$triShotLinked = false;
        this.glacier$tertiaryColor = null;
        this.glacier$triShotMode = end == PortalEnd.PRIMARY ? 0 : 1;
    }

    /** Keep the server/client routing registry warm for saved Auto Portal links. */
    @Inject(method = {"tick()V", "func_73660_a()V"}, at = @At("HEAD"), require = 1, remap = false)
    private void glacier$registerSavedTriShotRoot(CallbackInfo ci) {
        if (!this.glacier$triShotLinked || this.gunUUID == null) return;
        AutoPortalTileEntity self = (AutoPortalTileEntity)(Object)this;
        World level = self.getLevel();
        if (level == null) return;
        if (level.isClientSide) TriShotPortalRuntime.registerRoot(this.gunUUID);
        else TriShotPortalRuntime.registerServerRootAndBroadcast(this.gunUUID);
    }

    /** Tertiary Auto Portal placement uses PRIMARY on the deterministic companion UUID. */
    @Inject(method = "openPortal(Lnet/minecraft/block/BlockState;)V", at = @At("HEAD"), cancellable = true, require = 1)
    private void glacier$openTertiaryPortal(BlockState blockState, CallbackInfo ci) {
        if (!this.glacier$triShotLinked || this.glacier$triShotMode != 2) return;

        AutoPortalTileEntity self = (AutoPortalTileEntity)(Object)this;
        World level = self.getLevel();
        if (level == null || level.isClientSide || this.gunUUID == null || this.glacier$tertiaryColor == null) {
            ci.cancel();
            return;
        }
        if (!(blockState.getBlock() instanceof AutoPortalBlock)) {
            ci.cancel();
            return;
        }

        TriShotPortalRuntime.registerServerRootAndBroadcast(this.gunUUID);

        Direction facing = self.getBlockState().getValue(AutoPortalBlock.FACING);
        Direction direction = self.getBlockState().getValue(AutoPortalBlock.DIRECTION);
        AutoPortalBlock block = (AutoPortalBlock)blockState.getBlock();
        Tuple<Direction, Direction> directions = block.placementDirectionsFromFacingAndDirection(facing, direction);
        Direction left = directions.getA();
        Direction up = directions.getB();
        if (facing.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            left = left.getOpposite();
        }

        Vec3 position = new Vec3(self.getBlockPos()).add(.5)
                .add(new Vec3(left.getOpposite()).mul(.5))
                .add(new Vec3(up).mul(.5))
                .add(new Vec3(facing.getOpposite()).mul(.5));

        int colorIndex = this.glacier$tertiaryColor;
        if (colorIndex < 0 || colorIndex >= PortalColors.values().length) {
            ci.cancel();
            return;
        }

        String color = PortalColors.values()[colorIndex].name();
        PortalEntity portal = PortalPlacer.placePortal(level, PortalEnd.PRIMARY, color,
                TriShotPortalRuntime.companionUuid(this.gunUUID), position, facing, up,
                true, null, null);
        if (portal != null) {
            this.lastOpenedUUID = portal.getUUID();
        }
        self.sendUpdate();
        ci.cancel();
    }

    /** Make the Auto Portal's luminous strips use the Tertiary color while in mode 3. */
    @Inject(method = "getCurrentColorIndex()Ljava/util/Optional;", at = @At("HEAD"), cancellable = true, require = 1)
    private void glacier$getTertiaryColorIndex(CallbackInfoReturnable<Optional<Integer>> cir) {
        if (this.glacier$triShotLinked && this.glacier$triShotMode == 2) {
            cir.setReturnValue(Optional.ofNullable(this.glacier$tertiaryColor));
        }
    }

    @Inject(method = {
            "save(Lnet/minecraft/nbt/CompoundNBT;)Lnet/minecraft/nbt/CompoundNBT;",
            "func_189515_b(Lnet/minecraft/nbt/CompoundNBT;)Lnet/minecraft/nbt/CompoundNBT;"
    }, at = @At("RETURN"), require = 1, remap = false)
    private void glacier$saveTriShotState(CompoundNBT nbt, CallbackInfoReturnable<CompoundNBT> cir) {
        CompoundNBT out = cir.getReturnValue();
        if (out == null) out = nbt;
        if (this.glacier$triShotLinked) {
            out.putBoolean(GLACIER_TRI_SHOT, true);
            out.putInt(GLACIER_TRI_SHOT_MODE, this.glacier$triShotMode);
            if (this.glacier$tertiaryColor != null) {
                out.putInt(GLACIER_TERTIARY_COLOR, this.glacier$tertiaryColor);
            }
        } else {
            out.remove(GLACIER_TRI_SHOT);
            out.remove(GLACIER_TRI_SHOT_MODE);
            out.remove(GLACIER_TERTIARY_COLOR);
        }
    }

    @Inject(method = "load(Lnet/minecraft/nbt/CompoundNBT;)V", at = @At("TAIL"), require = 1, remap = false)
    private void glacier$loadTriShotState(CompoundNBT nbt, CallbackInfo ci) {
        this.glacier$triShotLinked = nbt.getBoolean(GLACIER_TRI_SHOT);
        if (!this.glacier$triShotLinked) {
            this.glacier$tertiaryColor = null;
            return;
        }

        this.glacier$triShotMode = glacier$normalizeMode(nbt.contains(GLACIER_TRI_SHOT_MODE)
                ? nbt.getInt(GLACIER_TRI_SHOT_MODE) : 1);
        this.glacier$tertiaryColor = nbt.contains(GLACIER_TERTIARY_COLOR)
                ? nbt.getInt(GLACIER_TERTIARY_COLOR) : PortalColors.getIndex("lime");
        this.end = this.glacier$triShotMode == 0 ? PortalEnd.PRIMARY : PortalEnd.SECONDARY;
        if (this.gunUUID != null) {
            TriShotPortalRuntime.registerRoot(this.gunUUID);
        }
    }

    @Unique
    private static int glacier$normalizeMode(int mode) {
        return mode < 0 ? 0 : mode > 2 ? 2 : mode;
    }
}
