package net.glacier.common.sorted.trigger;

/** Glacier extension state added to PortalMod's built-in Trigger tile entity. */
public interface PortalTriggerModeAccess {
    boolean glacier$isPortalDetection();
    void glacier$setPortalDetection(boolean enabled);
}
