package net.glacier.common;

import net.minecraft.entity.Entity;

/** Per-Cube impact latch exposed by Glacier's Cube mixin. */
public interface CubeImpactDamageState {
    boolean glacier$tryBeginCubeImpact(Entity victim);
}
