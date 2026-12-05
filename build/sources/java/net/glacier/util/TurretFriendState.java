package net.glacier.util;

/** Client-synchronized display-name list used by Friendly turret targeting. */
public interface TurretFriendState {
    String glacier$getFriendlyNames();

    void glacier$setFriendlyNames(String names);
}
