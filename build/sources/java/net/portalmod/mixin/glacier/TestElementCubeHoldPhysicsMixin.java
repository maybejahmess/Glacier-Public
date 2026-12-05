package net.portalmod.mixin.glacier;

import net.portalmod.common.entities.TestElementEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Compatibility shell retained for overlays made before . */
@Mixin(value = TestElementEntity.class, remap = false)
public abstract class TestElementCubeHoldPhysicsMixin {
}
