package net.glacier.portal;

import java.util.UUID;

/** Glacier-owned extension state for PortalMod Auto Portals linked to a Tri-Shot Portal Gun. */
public interface TriShotAutoPortalAccess {
    void glacier$linkTriShot(UUID root, int primaryColor, int secondaryColor, int tertiaryColor, int mode);

    boolean glacier$isTriShotLinked();

    int glacier$getTriShotMode();

    void glacier$cycleTriShotMode();
}
