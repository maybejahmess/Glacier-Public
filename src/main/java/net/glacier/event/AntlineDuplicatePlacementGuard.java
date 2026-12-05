package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.init.GameRuleInit;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.sorted.antline.AntlineBlock;
import net.portalmod.common.sorted.antline.AntlineBlockItem;
import net.portalmod.common.sorted.antline.AntlineTileEntity;

/**
 * Stops an Antline item from re-entering BlockItem's replace-in-place lifecycle when the exact
 * face being clicked already exists.  PortalMod supports adding a second face to one Antline block,
 * so only the duplicate face is rejected; other faces remain placeable normally.
 */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AntlineDuplicatePlacementGuard {
    private AntlineDuplicatePlacementGuard() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event == null || event.getFace() == null) return;
        PlayerEntity player = event.getPlayer();
        if (player == null) return;

        ItemStack held = player.getItemInHand(event.getHand());
        if (!(held.getItem() instanceof AntlineBlockItem)) return;

        World world = player.level;
        // Mapper opt-in for maps that intentionally rely on PortalMod's old duplicate-face exploit.
        if (world != null && world.getGameRules().getBoolean(GameRuleInit.ALLOW_ANTLINE_DUPLICATION)) return;
        BlockPos pos = event.getPos();
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof AntlineBlock)) return;

        TileEntity tile = world.getBlockEntity(pos);
        if (!(tile instanceof AntlineTileEntity)) return;
        AntlineTileEntity.SideMap sideMap = ((AntlineTileEntity)tile).getSideMap();
        if (sideMap == null) return;

        Direction requestedSide = event.getFace().getOpposite();
        if (!sideMap.hasSide(requestedSide) || sideMap.get(requestedSide).isEmpty()) return;

        // Do not let BlockItemUseContext redirect this duplicate click into a remove/re-place pass.
        // Nothing is changed or dropped; the already-present face simply wins the interaction.
        event.setCancellationResult(ActionResultType.SUCCESS);
        event.setCanceled(true);
    }
}
