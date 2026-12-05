package net.portalmod.mixin.glacier;

import net.portalmod.common.entities.TestElementEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Compatibility shell retained so old source overlays that still contain this class do not fail compilation. */
@Mixin(value = TestElementEntity.class, remap = false)
public abstract class BunnyHeldFacingPacketMixin {
}
