package net.portalmod.mixin.glacier.client;

import net.glacier.portal.TriShotPortalRuntime;
import net.portalmod.common.sorted.portal.PortalRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.UUID;

/**
 * Makes Portal 3's companion UUID count as the held Tri-Shot gun's UUID for
 * PortalMod's through-wall/backside portal highlight render.
 */
@Mixin(value = PortalRenderer.class, remap = false)
public abstract class TriShotPortalHighlightMixin {

    @Redirect(
            method = "renderHighlights",
            at = @At(value = "INVOKE", target = "Ljava/util/UUID;equals(Ljava/lang/Object;)Z"),
            require = 0,
            remap = false
    )
    private boolean glacier$includeTertiaryPortalHighlight(UUID heldGunUuid, Object portalGunUuidObject) {
        if (heldGunUuid.equals(portalGunUuidObject)) {
            return true;
        }
        if (!(portalGunUuidObject instanceof UUID)) {
            return false;
        }
        if (!TriShotPortalRuntime.isRegisteredRoot(heldGunUuid)) {
            return false;
        }

        UUID portalGunUuid = (UUID) portalGunUuidObject;
        return TriShotPortalRuntime.companionUuid(heldGunUuid).equals(portalGunUuid);
    }
}
