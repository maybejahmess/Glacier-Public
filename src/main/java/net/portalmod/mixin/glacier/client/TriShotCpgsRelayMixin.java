package net.portalmod.mixin.glacier.client;

/**
 * Compatibility tombstone retained so older overlays that already created this source file
 * continue to compile after Glacier stopped piggybacking Tertiary state onto CPGS networking.
 *
 * This class is intentionally not registered as a mixin and contains no runtime hooks.
 */
public final class TriShotCpgsRelayMixin {
    private TriShotCpgsRelayMixin() {}
}
