package net.glacier.collision;

/** Optional live dimensions for entities whose visible/copied cube form is not reliably represented by Entity#getBbWidth/getBbHeight at every sync point. */
public interface ModelCubeCollisionDimensions {
    double glacier$getModelCollisionWidth();

    double glacier$getModelCollisionHeight();
}
