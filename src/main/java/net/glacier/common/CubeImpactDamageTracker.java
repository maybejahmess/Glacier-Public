package net.glacier.common;

import net.glacier.collision.ModelCubeCollisionProfile;
import net.glacier.collision.ModelCubeCollisionProfiles;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.portalmod.common.sorted.cube.Cube;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Server-side one-hit-per-impact state for a single Cube. */
public final class CubeImpactDamageTracker {
    private static final double SEPARATION_DISTANCE = 0.30D;
    private static final int REQUIRED_SEPARATED_TICKS = 2;
    private static final long MINIMUM_LATCH_TICKS = 4L;

    private final Map<Integer, ImpactState> activeImpacts = new HashMap<>();

    public boolean tryBeginImpact(Cube cube, Entity victim) {
        if (cube == null
                || victim == null
                || cube.level == null
                || cube.level.isClientSide
                || victim.level != cube.level
                || !victim.isAlive()) {
            return false;
        }

        int victimId = victim.getId();
        ImpactState existing = this.activeImpacts.get(victimId);
        if (existing != null) {
            if (existing.victim == victim && victim.isAlive()) {
                return false;
            }
            this.activeImpacts.remove(victimId);
        }

        this.activeImpacts.put(
                victimId,
                new ImpactState(victim, cube.level.getGameTime())
        );
        return true;
    }

    public void tick(Cube cube) {
        if (cube == null
                || cube.level == null
                || cube.level.isClientSide
                || this.activeImpacts.isEmpty()) {
            return;
        }

        AxisAlignedBB cubeBounds = getImpactBounds(cube);
        if (cubeBounds == null) {
            this.activeImpacts.clear();
            return;
        }

        long gameTime = cube.level.getGameTime();
        Iterator<Map.Entry<Integer, ImpactState>> iterator = this.activeImpacts.entrySet().iterator();
        while (iterator.hasNext()) {
            ImpactState state = iterator.next().getValue();
            Entity victim = state.victim;
            if (victim == null
                    || !victim.isAlive()
                    || victim.level != cube.level
                    || victim.getBoundingBox() == null) {
                iterator.remove();
                continue;
            }

            if (isSeparated(cubeBounds, victim.getBoundingBox())) {
                state.separatedTicks++;
            } else {
                state.separatedTicks = 0;
            }

            if (state.separatedTicks >= REQUIRED_SEPARATED_TICKS
                    && gameTime - state.impactTick >= MINIMUM_LATCH_TICKS) {
                iterator.remove();
            }
        }
    }

    private static AxisAlignedBB getImpactBounds(Cube cube) {
        ModelCubeCollisionProfile profile = ModelCubeCollisionProfiles.getProfile(cube);
        if (profile != null) {
            AxisAlignedBB modelBounds = profile.getBounds(cube);
            if (modelBounds != null) {
                return modelBounds;
            }
        }
        return cube.getBoundingBox();
    }

    private static boolean isSeparated(AxisAlignedBB first, AxisAlignedBB second) {
        double dx = axisGap(first.minX, first.maxX, second.minX, second.maxX);
        double dy = axisGap(first.minY, first.maxY, second.minY, second.maxY);
        double dz = axisGap(first.minZ, first.maxZ, second.minZ, second.maxZ);
        return dx * dx + dy * dy + dz * dz
                > SEPARATION_DISTANCE * SEPARATION_DISTANCE;
    }

    private static double axisGap(double firstMin, double firstMax, double secondMin, double secondMax) {
        if (firstMax < secondMin) {
            return secondMin - firstMax;
        }
        if (secondMax < firstMin) {
            return firstMin - secondMax;
        }
        return 0.0D;
    }

    private static final class ImpactState {
        private final Entity victim;
        private final long impactTick;
        private int separatedTicks;

        private ImpactState(Entity victim, long impactTick) {
            this.victim = victim;
            this.impactTick = impactTick;
        }
    }
}
