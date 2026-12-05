package net.glacier.util;

import net.glacier.network.IcePickNetwork;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.portalmod.common.sorted.fizzler.Fizzler;

/** Routes player/fizzler contact through the per-structure portal reset mask. */
public final class FizzlerContactHandler {
    private FizzlerContactHandler() {}

    public static void onPlayerTouch(PlayerEntity player, BlockPos pos, BlockState state) {
        if (player == null || pos == null || player.isSpectator() || !Fizzler.isActiveFizzler(state)) return;
        if (player.level.isClientSide) {
            // Keep PortalMod's original local-player-only rule: remote replicas on every client must never send reset requests for another player.
            if (!player.isLocalPlayer()) return;
            IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SelectiveFizzlerResetPacket(pos));
            return;
        }
        PortalResetUtil.fizzleGunsInInventory(player,
                FizzlerPortalResetConfiguration.readMask(player.level, pos));
    }
}
