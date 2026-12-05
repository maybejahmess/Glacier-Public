package net.glacier.client.clipbrush;

import net.minecraft.block.BlockState;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;

/** Converts the current crosshair hit into a relative quarter-block cell anchor. */
public final class QuarterBoundarySelectionUtil {
    private QuarterBoundarySelectionUtil() {}

    public static int[] getRelativeQuarterAnchor(World level, BlockRayTraceResult hit,
                                                  BlockPos controller, boolean quarterMode) {
        if (level == null || hit == null || controller == null) return new int[]{0,0,0};
        if (quarterMode) {
            /* Quarter-grid cells attach to the clicked face when there is a real block hit. */
            Vector3d p = hit.getLocation();
            double x = snapQuarter(p.x) - 0.5D;
            double y = snapQuarter(p.y) - 0.5D;
            double z = snapQuarter(p.z) - 0.5D;

            if (hit.getType() == RayTraceResult.Type.BLOCK) {
                BlockPos pos = hit.getBlockPos();
                Direction face = hit.getDirection();
                switch (face) {
                    case EAST:  x = pos.getX() + 1.0D; break;
                    case WEST:  x = pos.getX() - 1.0D; break;
                    case UP:    y = pos.getY() + 1.0D; break;
                    case DOWN:  y = pos.getY() - 1.0D; break;
                    case SOUTH: z = pos.getZ() + 1.0D; break;
                    case NORTH: z = pos.getZ() - 1.0D; break;
                }
            }

            return new int[]{
                    (int)Math.round((x-controller.getX())*4.0D),
                    (int)Math.round((y-controller.getY())*4.0D),
                    (int)Math.round((z-controller.getZ())*4.0D)
            };
        }

        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (state.isFaceSturdy(level,pos,hit.getDirection())) pos = pos.relative(hit.getDirection());
        BlockPos rel = pos.subtract(controller);
        return new int[]{rel.getX()*4,rel.getY()*4,rel.getZ()*4};
    }

    private static double snapQuarter(double value) { return Math.round(value*4.0D)/4.0D; }
}
