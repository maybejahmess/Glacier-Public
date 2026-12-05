package net.glacier.util;

/** Synced Ice Pick configuration mixed into every supported cube and turret. */
public interface DisabledCubeState {
    void glacier$defineDisabledData();

    boolean glacier$isDisabled();

    void glacier$setDisabled(boolean disabled);

    boolean glacier$isUngrabbable();

    void glacier$setUngrabbable(boolean ungrabbable);

    boolean glacier$isCollisionDisabled();

    void glacier$setCollisionDisabled(boolean collisionDisabled);

    int glacier$getIcePickFlags();

    void glacier$setIcePickFlags(int flags);
}
