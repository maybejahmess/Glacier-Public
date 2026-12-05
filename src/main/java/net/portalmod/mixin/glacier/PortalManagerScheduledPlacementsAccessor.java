package net.portalmod.mixin.glacier;

import net.portalmod.common.sorted.portal.PortalManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/** Narrow accessor used to cancel only the portal end selected by a fizzler. */
@Mixin(value = PortalManager.class, remap = false)
public interface PortalManagerScheduledPlacementsAccessor {
    @Accessor("scheduledPlacements")
    Map<?, ?> glacier$getScheduledPlacements();
}
