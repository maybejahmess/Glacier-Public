package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.FizzlerPortalResetConfiguration;
import net.glacier.util.PortalResetUtil;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.fizzler.Fizzler;
import net.portalmod.common.sorted.portalgun.PortalGun;
import net.portalmod.core.util.ModUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/** Gives PortalMod's legacy no-context portal-gun fizzle helper enough field context to honor Glacier's per-fizzler Primary/Secondary reset mask. */
@Mixin(value = PortalGun.class, remap = false)
public abstract class PortalGunLegacyFizzlerResetMixin {
    @Inject(method = "fizzleGunsInInventory", at = @At("HEAD"), cancellable = true, remap = false)
    private static void glacier$routeLegacyFizzlerReset(PlayerEntity player, CallbackInfo ci) {
        if (player == null || player.isSpectator()) return;

        List<BlockPos> contacts = glacier$findActiveFizzlerContacts(player);
        if (contacts.isEmpty()) {
            // Preserve PortalMod's original helper for any non-contact caller.
            return;
        }

        if (player.level.isClientSide) {
            // Match PortalMod's local-player guard.
            if (player.isLocalPlayer()) {
                for (BlockPos pos : contacts) {
                    IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.SelectiveFizzlerResetPacket(pos));
                }
            }
            ci.cancel();
            return;
        }

        // A player can overlap two fields at once.
        int resetMask = 0;
        for (BlockPos pos : contacts) {
            resetMask |= FizzlerPortalResetConfiguration.readMask(player.level, pos);
        }
        PortalResetUtil.fizzleGunsInInventory(player, resetMask);
        ci.cancel();
    }

    private static List<BlockPos> glacier$findActiveFizzlerContacts(PlayerEntity player) {
        double halfWidth = 0.5D * player.getBbWidth();
        double height = player.getBbHeight();
        Vector3d oldPos = ModUtil.getOldPos(player);
        AxisAlignedBB oldBox = new AxisAlignedBB(
                oldPos.x - halfWidth, oldPos.y, oldPos.z - halfWidth,
                oldPos.x + halfWidth, oldPos.y + height, oldPos.z + halfWidth);
        AxisAlignedBB swept = player.getBoundingBox().minmax(oldBox);

        List<BlockPos> result = new ArrayList<>();
        BlockPos.betweenClosedStream(swept).forEach(pos -> {
            BlockState state = player.level.getBlockState(pos);
            if (!Fizzler.isActiveFizzler(state)) return;
            Fizzler fizzler = (Fizzler) state.getBlock();
            if (fizzler.isInsideField(swept, pos, state)) {
                result.add(pos.immutable());
            }
        });
        return result;
    }
}
