package net.portalmod.mixin.glacier;

import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.portalmod.common.sorted.door.ChamberDoorTileEntity;
import net.portalmod.common.sorted.antline.indicator.IndicatorActivated;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import org.spongepowered.asm.mixin.Mixin;

/** PortalMod Chamber Doors decide indicator ownership through a concrete checkIndicators implementation. */
@Mixin(value = ChamberDoorTileEntity.class, remap = false)
public abstract class IndicatorActivatedOutputFilterMixin implements IndicatorActivated {
    @Override
    public IndicatorInfo checkIndicators(BlockState state, World world, BlockPos pos) {
        ChamberDoorTileEntity self = (ChamberDoorTileEntity)(Object)this;
        return AntlineIndicatorOutputConfiguration.checkPositions(
                world, self.getIndicatorPositions(state, world, pos),
                AntlineIndicatorOutputConfiguration.Category.DOORS);
    }
}
