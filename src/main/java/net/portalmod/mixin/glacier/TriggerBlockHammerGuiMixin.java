package net.portalmod.mixin.glacier;

import net.glacier.common.sorted.trigger.PortalTriggerModeAccess;
import net.glacier.common.sorted.trigger.TriggerQuarterFieldAccess;
import net.glacier.init.ItemInit;
import net.glacier.network.IcePickNetwork;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import net.portalmod.common.items.WrenchItem;
import net.portalmod.common.sorted.trigger.TriggerBlock;
import net.portalmod.common.sorted.trigger.TriggerTileEntity;
import net.portalmod.common.sorted.trigger.TriggerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds Glacier's Hammer GUI and three-state Shift+Wrench detection cycle to PortalMod's default Trigger. */
@Mixin(value = TriggerBlock.class, remap = false)
public abstract class TriggerBlockHammerGuiMixin {
    @Inject(
            method = {
                    "use(Lnet/minecraft/block/BlockState;Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/util/Hand;Lnet/minecraft/util/math/BlockRayTraceResult;)Lnet/minecraft/util/ActionResultType;",
                    "func_225533_a_(Lnet/minecraft/block/BlockState;Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/util/Hand;Lnet/minecraft/util/math/BlockRayTraceResult;)Lnet/minecraft/util/ActionResultType;"
            },
            at = @At("HEAD"),
            cancellable = true,
            require = 1,
            remap = false
    )
    private void glacier$openTriggerHammerGui(BlockState state, World level, BlockPos pos,
                                               PlayerEntity player, Hand hand, BlockRayTraceResult hit,
                                               CallbackInfoReturnable<ActionResultType> cir) {
        TileEntity tile = level.getBlockEntity(pos);

        /* PortalMod natively cycles only PLAYER <-> MOB on Shift+Wrench. */
        if (player.isShiftKeyDown() && WrenchItem.usedWrench(player, hand)
                && tile instanceof TriggerTileEntity && tile instanceof PortalTriggerModeAccess) {
            TriggerTileEntity trigger = (TriggerTileEntity) tile;
            PortalTriggerModeAccess access = (PortalTriggerModeAccess) tile;
            TriggerType currentType = state.getValue(TriggerBlock.TYPE);
            boolean portalMode = access.glacier$isPortalDetection();

            int currentMode = portalMode ? 2 : (currentType == TriggerType.MOB ? 1 : 0);
            int nextMode = (currentMode + 1) % 3;
            TriggerType nextType = nextMode == 1 ? TriggerType.MOB : TriggerType.PLAYER;
            boolean nextPortalMode = nextMode == 2;
            String label = nextMode == 2 ? "Portals" : (nextMode == 1 ? "Mobs" : "Players");
            TriggerQuarterFieldAccess fieldAccess = tile instanceof TriggerQuarterFieldAccess
                    ? (TriggerQuarterFieldAccess) tile : null;

            if (level.isClientSide) {
                /*
                 * PortalMod's normal PLAYER/MOB cycle is blockstate-backed, so the client sees
                 * that texture change from the block update packet. PORTAL is tile-data-backed.
                 * Waiting for the server tile update here leaves the client-side TriggerTER with
                 * MOB cached during the exact Mobs -> Portals transition. Predict only the portal
                 * mode flag locally; the server still owns the authoritative blockstate/NBT.
                 */
                access.glacier$setPortalDetection(nextPortalMode);
                // TriggerTERQuarterFieldMixin renders from boundary #0 mode whenever the
                // Glacier field-access mixin is present. Keep that renderer state in lock-step
                // with the Shift+Wrench logical state; otherwise Mobs -> Portals leaves mode 1
                // cached even though the separate portal flag is true.
                if (fieldAccess != null) fieldAccess.glacier$setBoundaryMode(0, nextMode);
                trigger.requestModelDataUpdate();
            } else {
                if (currentType != nextType) {
                    level.setBlockAndUpdate(pos, state.setValue(TriggerBlock.TYPE, nextType));
                }
                access.glacier$setPortalDetection(nextPortalMode);
                if (fieldAccess != null) fieldAccess.glacier$setBoundaryMode(0, nextMode);
                trigger.updateTriggerType();
                trigger.requestModelDataUpdate();
                trigger.setChanged();

                // Explicitly dirty the rendered block after BOTH the native TYPE and Glacier's
                // portal flag have reached their final values. This prevents the first server
                // update (MOB -> PLAYER) from being the last visual packet the client receives.
                BlockState finalState = level.getBlockState(pos);
                level.sendBlockUpdated(pos, finalState, finalState, 3);

                WrenchItem.playUseSound(level, hit.getLocation());
                player.displayClientMessage(new StringTextComponent("Trigger Detection: " + label), true);
            }

            cir.setReturnValue(ActionResultType.sidedSuccess(level.isClientSide));
            return;
        }

        if (player.getItemInHand(hand).getItem() != ItemInit.HAMMER.get()) return;
        if (!(tile instanceof TriggerTileEntity)) return;

        if (!level.isClientSide && player instanceof ServerPlayerEntity) {
            if (IcePickNetwork.openHammer((ServerPlayerEntity)player, (TriggerTileEntity)tile)) {
                WrenchItem.playUseSound(level, hit.getLocation());
            } else {
                WrenchItem.playFailSound(level, hit.getLocation());
            }
        }
        cir.setReturnValue(ActionResultType.sidedSuccess(level.isClientSide));
    }
}
