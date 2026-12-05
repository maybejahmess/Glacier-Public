package net.portalmod.mixin.glacier;

import net.glacier.util.CubeDropperStateHelper;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.portalmod.common.sorted.cube.glacier.SchrodingersCube;
import net.portalmod.common.sorted.cubedropper.CubeDropperBlock;
import net.portalmod.common.sorted.cubedropper.CubeDropperTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Protects stocked Schrödinger replacements and activates Hammer-managed pending channels only after a cube has actually left the dropper. */
@Mixin(value = CubeDropperTileEntity.class, remap = false)
public abstract class CubeDropperSchrodingerChannelMixin {
    @Shadow public List<UUID> entityUUIDs;

/** PortalMod normally fizzles entityUUIDs[0]. */
    @Inject(method = "fizzleFirstCube", at = @At("HEAD"), cancellable = true, require = 0)
    private void glacier$fizzleOnlyReleasedSchrodingerCube(CallbackInfo ci) {
        CubeDropperTileEntity self = (CubeDropperTileEntity) (Object) this;
        World world = self.getLevel();
        if (!(world instanceof ServerWorld) || this.entityUUIDs == null || this.entityUUIDs.isEmpty()) {
            return;
        }

        ServerWorld serverWorld = (ServerWorld) world;
        List<UUID> stale = new ArrayList<>();
        UUID releasedId = null;
        SchrodingersCube releasedCube = null;
        boolean schrodingerDropper = false;

        for (UUID uuid : this.entityUUIDs) {
            if (uuid == null) {
                continue;
            }
            Entity entity = serverWorld.getEntity(uuid);
            if (entity == null) {
                stale.add(uuid);
                continue;
            }
            if (!(entity instanceof SchrodingersCube)) {
                continue;
            }

            schrodingerDropper = true;
            if (!CubeDropperStateHelper.isInsideDropper(entity)) {
                releasedId = uuid;
                releasedCube = (SchrodingersCube) entity;
                break;
            }
        }

        if (!schrodingerDropper) {
            return;
        }

        this.entityUUIDs.removeAll(stale);
        if (releasedCube != null) {
            if (!releasedCube.isFizzling()) {
                releasedCube.startFizzling();
            }
            this.entityUUIDs.remove(releasedId);
        }

        // Even when no released cube is loaded, cancel PortalMod's index-based fallback so it cannot consume the protected replacement in the chamber.
        self.setChanged();
        ci.cancel();
    }

    @Inject(method = "openDropper", at = @At("TAIL"), require = 0)
    private void glacier$activateSchrodingerChannelAfterReleaseCubeSelected(CubeDropperBlock dropperBlock, CallbackInfo ci) {
        CubeDropperTileEntity self = (CubeDropperTileEntity) (Object) this;
        World world = self.getLevel();
        if (!(world instanceof ServerWorld) || this.entityUUIDs == null || this.entityUUIDs.isEmpty()) {
            return;
        }

        /* Do not rely on entityUUIDs[0] only. */
        ServerWorld serverWorld = (ServerWorld) world;
        for (UUID uuid : this.entityUUIDs) {
            if (uuid == null) {
                continue;
            }
            Entity entity = serverWorld.getEntity(uuid);
            if (entity instanceof SchrodingersCube
                    && (!CubeDropperStateHelper.isInsideDropper(entity)
                    || CubeDropperStateHelper.isInsideOpenDropper(entity))) {
                ((SchrodingersCube) entity).activatePendingDropperSchrodingerChannel();
            }
        }
    }
}
