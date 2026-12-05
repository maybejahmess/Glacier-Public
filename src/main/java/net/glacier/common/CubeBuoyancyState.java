package net.glacier.common;

/** Per-Cube bridge used so native Space/Orbit physics do not overwrite fluid buoyancy. */
public interface CubeBuoyancyState {
    boolean glacier$isBuoyancyActiveThisTick();
}
