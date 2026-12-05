package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.laser.LaserAntlineUtil;
import net.glacier.init.GameRuleInit;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.antline.AntlineBlock;
import net.portalmod.common.sorted.antline.AntlineConnector;
import net.portalmod.common.sorted.antline.AntlineTileEntity;
import net.portalmod.common.sorted.mss.MoralitySensorEmitterBlock;
import net.portalmod.common.sorted.mss.MoralitySensorFieldBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Multi-face antline compatibility for Glacier laser test elements. */
@Mixin(value = AntlineBlock.class, remap = false)
public abstract class AntlineSensorMultiFaceMixin {
    @Inject(method = "getConnectionType", at = @At("HEAD"), cancellable = true)
    private static void glacier$connectGlacierElementFaces(World level,
                                                           BlockPos pos,
                                                           Direction sideDir,
                                                           Direction direction,
                                                           int threshold,
                                                           CallbackInfoReturnable<AntlineBlock.ConnectionType> cir) {
        if (level == null || pos == null || sideDir == null || direction == null) return;
        if (direction.getAxis() == sideDir.getAxis()) return;

        BlockPos targetPos = pos.relative(direction);
        BlockState adjacentState = level.getBlockState(targetPos);

        // Direct physical block case.
        if (isGlacierMultiFaceElement(adjacentState)) {
            Block block = adjacentState.getBlock();

            if (LaserAntlineUtil.isLaserElement(adjacentState)) {
                // Connection queries must not mutate/repower the network. Doing that here
                // recursively re-entered Antline sideUpdate while a side map was still being
                // resolved, which produced the duplicated/ghost branches around full emitters.
                if (LaserAntlineUtil.isDirectLaserConnectorSide(adjacentState, sideDir)) {
                    cir.setReturnValue(AntlineBlock.ConnectionType.ELEMENT);
                }
                return;
            }

            // The Mortality Sensitive Sensor is a protruding two-block device, not a flat indicator painted onto one support face.
            if (block instanceof MoralitySensorEmitterBlock
                    || block instanceof MoralitySensorFieldBlock) {
                cir.setReturnValue(AntlineBlock.ConnectionType.ELEMENT);
                return;
            }

            if (!(block instanceof AntlineConnector) || ((AntlineConnector) block).getHorsedOn(adjacentState) == sideDir) {
                cir.setReturnValue(AntlineBlock.ConnectionType.ELEMENT);
            }
            return;
        }

        // Legacy virtual-hub probe.
        if (LaserAntlineUtil.shouldConnectToVirtualLaserHub(level, pos, sideDir, direction, threshold)) {
            cir.setReturnValue(AntlineBlock.ConnectionType.ELEMENT);
        }
    }

    /**
     * Glacier normally leaves PortalMod's side-map rebuild alone because re-entering laser/antline
     * refresh here is the source of the old duplicate/ghost branches. The gamerule intentionally
     * restores that legacy behavior for maps that depended on the exploit.
     */
    @Inject(method = "sideUpdate", at = @At("TAIL"), require = 0)
    private void glacier$optionalLegacyAntlineDuplication(World level,
                                                           AntlineTileEntity.Side side,
                                                           BlockPos pos,
                                                           boolean allowNewConnections,
                                                           boolean shift,
                                                           Direction allowedConnectDirection,
                                                           CallbackInfo ci) {
        if (level == null || !level.getGameRules().getBoolean(GameRuleInit.ALLOW_ANTLINE_DUPLICATION)) return;
        LaserAntlineUtil.refreshVirtualHubConnectionsFromAntline(
                level,
                (AntlineBlock)(Object)this,
                side,
                pos,
                allowNewConnections,
                shift,
                allowedConnectDirection
        );
        LaserAntlineUtil.refreshLaserSourcesNearAntline(level, pos);
    }

    private static boolean isGlacierMultiFaceElement(BlockState state) {
        return state.getBlock() instanceof MoralitySensorFieldBlock
                || state.getBlock() instanceof MoralitySensorEmitterBlock
                || LaserAntlineUtil.isLaserElement(state);
    }
}
