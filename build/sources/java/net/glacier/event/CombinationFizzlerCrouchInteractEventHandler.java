package net.glacier.event;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerEmitterBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerMode;

/** Crouch-right-clicking a combo fizzler while holding another fizzler block is normally swallowed by the held BlockItem placement path. */
public final class CombinationFizzlerCrouchInteractEventHandler {
    private CombinationFizzlerCrouchInteractEventHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        PlayerEntity player = event.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return;
        }

        Hand hand = event.getHand();
        ItemStack stack = player.getItemInHand(hand);
        if (CombinationFizzlerMode.fromStack(stack) == CombinationFizzlerMode.NONE) {
            return;
        }

        World world = player.level;
        BlockPos pos = event.getPos();
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof CombinationFizzlerEmitterBlock)) {
            return;
        }

        CombinationFizzlerEmitterBlock block = (CombinationFizzlerEmitterBlock) state.getBlock();
        block.configureModeFromStack(state, world, pos, player, hand, true);

        event.setCancellationResult(ActionResultType.sidedSuccess(world.isClientSide));
        event.setCanceled(true);
    }
}
