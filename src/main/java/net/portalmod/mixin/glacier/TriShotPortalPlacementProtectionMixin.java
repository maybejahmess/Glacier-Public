package net.portalmod.mixin.glacier;

import net.glacier.portal.TriShotPortalRuntime;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.world.World;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portal.PortalEntity;
import net.portalmod.common.sorted.portal.PortalPlacer;
import net.portalmod.core.math.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Makes Portal 3 participate in PortalMod's ORIGINAL same-gun placement rules.
 *
 * Important: this mixin deliberately does not add custom portal AABBs to
 * PortalPlacer#getCollision. Doing that changed the geometry and made Tri-Shot
 * unable to reproduce legal stock Portal Gun placements (tight corners,
 * perpendicular portals, opposite faces, etc.).
 *
 * Instead we only bridge the companion UUID at the two identity checks where
 * PortalPlacer distinguishes "same gun" from "foreign gun":
 *   1) same-gun portals stay in the native bump set when foreign overwrite is on
 *   2) same-gun portals are excluded from the final foreign-eviction pass
 *
 * Everything else -- surface validation, portal AABB, corner reactions, texel
 * snapping, overlap checks, and bump directions -- is PortalMod's exact code.
 */
@Mixin(value = PortalPlacer.class, remap = false)
public abstract class TriShotPortalPlacementProtectionMixin {

    @Inject(
            method = "placePortal(Lnet/minecraft/world/World;Lnet/portalmod/common/sorted/portal/PortalEnd;Ljava/lang/String;Ljava/util/UUID;Lnet/portalmod/core/math/Vec3;Lnet/minecraft/util/Direction;Lnet/minecraft/util/Direction;ZZ[Lnet/minecraft/util/Direction;Lnet/minecraft/entity/player/ServerPlayerEntity;)Lnet/portalmod/common/sorted/portal/PortalEntity;",
            at = @At("HEAD"),
            require = 1,
            remap = false
    )
    private static void glacier$beginTriShotPlacement(World level,
                                                      PortalEnd end,
                                                      String hue,
                                                      UUID gunUuid,
                                                      Vec3 position,
                                                      Direction face,
                                                      Direction upDirection,
                                                      boolean override,
                                                      boolean overwriteForeignPortals,
                                                      @Nullable Direction[] lookingDirections,
                                                      @Nullable ServerPlayerEntity player,
                                                      CallbackInfoReturnable<PortalEntity> cir) {
        TriShotPortalRuntime.beginPlacement(gunUuid, end, override, overwriteForeignPortals);
    }

    /**
     * PortalPlacer's only Stream#filter in this method builds bumpingPortals.
     * If Portal 3's companion UUID caused the stock predicate to classify it as
     * foreign, promote it back into the set exactly as a normal same-gun portal.
     */
    @Redirect(
            method = "placePortal(Lnet/minecraft/world/World;Lnet/portalmod/common/sorted/portal/PortalEnd;Ljava/lang/String;Ljava/util/UUID;Lnet/portalmod/core/math/Vec3;Lnet/minecraft/util/Direction;Lnet/minecraft/util/Direction;ZZ[Lnet/minecraft/util/Direction;Lnet/minecraft/entity/player/ServerPlayerEntity;)Lnet/portalmod/common/sorted/portal/PortalEntity;",
            at = @At(
                    value = "INVOKE",
                    target = "Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;",
                    ordinal = 0
            ),
            require = 1,
            remap = false
    )
    private static Stream<PortalEntity> glacier$useNativeSameGunBumpRules(Stream<PortalEntity> stream,
                                                                          Predicate<PortalEntity> originalPredicate) {
        return stream.filter(portal -> originalPredicate.test(portal)
                || TriShotPortalRuntime.shouldForceLogicalSiblingIntoBumpSet(portal));
    }

    /**
     * The second PortalEntity#getPortals call is PortalPlacer's final foreign
     * overwrite pass. Keep its native predicate, except that the companion UUID
     * is logically the same Tri-Shot gun and therefore gets the stock same-gun
     * exemption instead of being deleted.
     */
    @Redirect(
            method = "placePortal(Lnet/minecraft/world/World;Lnet/portalmod/common/sorted/portal/PortalEnd;Ljava/lang/String;Ljava/util/UUID;Lnet/portalmod/core/math/Vec3;Lnet/minecraft/util/Direction;Lnet/minecraft/util/Direction;ZZ[Lnet/minecraft/util/Direction;Lnet/minecraft/entity/player/ServerPlayerEntity;)Lnet/portalmod/common/sorted/portal/PortalEntity;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/portalmod/common/sorted/portal/PortalEntity;getPortals(Lnet/minecraft/world/World;Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/function/Predicate;)Ljava/util/List;",
                    ordinal = 1
            ),
            require = 1,
            remap = false
    )
    private static List<PortalEntity> glacier$protectTriShotSiblingFromForeignEviction(World level,
                                                                                       AxisAlignedBB box,
                                                                                       Predicate<PortalEntity> originalPredicate) {
        return PortalEntity.getPortals(level, box, portal -> originalPredicate.test(portal)
                && !TriShotPortalRuntime.shouldProtectLogicalSiblingFromForeignOverwrite(portal));
    }

    @Inject(
            method = "placePortal(Lnet/minecraft/world/World;Lnet/portalmod/common/sorted/portal/PortalEnd;Ljava/lang/String;Ljava/util/UUID;Lnet/portalmod/core/math/Vec3;Lnet/minecraft/util/Direction;Lnet/minecraft/util/Direction;ZZ[Lnet/minecraft/util/Direction;Lnet/minecraft/entity/player/ServerPlayerEntity;)Lnet/portalmod/common/sorted/portal/PortalEntity;",
            at = @At("RETURN"),
            require = 1,
            remap = false
    )
    private static void glacier$endTriShotPlacement(World level,
                                                    PortalEnd end,
                                                    String hue,
                                                    UUID gunUuid,
                                                    Vec3 position,
                                                    Direction face,
                                                    Direction upDirection,
                                                    boolean override,
                                                    boolean overwriteForeignPortals,
                                                    @Nullable Direction[] lookingDirections,
                                                    @Nullable ServerPlayerEntity player,
                                                    CallbackInfoReturnable<PortalEntity> cir) {
        TriShotPortalRuntime.endPlacement();
    }
}
