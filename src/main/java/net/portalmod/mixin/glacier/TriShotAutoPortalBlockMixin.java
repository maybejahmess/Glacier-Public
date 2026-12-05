package net.portalmod.mixin.glacier;

import net.glacier.item.TriShotPortalGun;
import net.glacier.portal.TriShotAutoPortalAccess;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.portalmod.common.items.WrenchItem;
import net.portalmod.common.sorted.autoportal.AutoPortalBlock;
import net.portalmod.common.sorted.autoportal.AutoPortalTileEntity;
import net.portalmod.common.sorted.button.QuadBlockCorner;
import net.portalmod.common.sorted.portal.PortalColors;
import net.portalmod.common.sorted.portalgun.PortalGun;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.UUID;

/** Wrench interaction bridge that exposes Auto Portal's third mode only for Tri-Shot links. */
@Mixin(value = AutoPortalBlock.class, remap = false)
public abstract class TriShotAutoPortalBlockMixin {
    @Inject(
            method = {
                    "use(Lnet/minecraft/block/BlockState;Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/util/Hand;Lnet/minecraft/util/math/BlockRayTraceResult;)Lnet/minecraft/util/ActionResultType;",
                    "func_225533_a_(Lnet/minecraft/block/BlockState;Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/util/Hand;Lnet/minecraft/util/math/BlockRayTraceResult;)Lnet/minecraft/util/ActionResultType;"
            },
            at = @At("HEAD"), cancellable = true, require = 1)
    private void glacier$handleTriShotAutoPortal(BlockState state, World level, BlockPos pos, PlayerEntity player,
                                                  Hand hand, BlockRayTraceResult ray,
                                                  CallbackInfoReturnable<ActionResultType> cir) {
        if (!WrenchItem.usedWrench(player, hand)) return;
        if (level.isClientSide) return;

        AutoPortalBlock block = (AutoPortalBlock)(Object)this;
        BlockPos tePos = block.getOtherBlock(pos, state.getValue(AutoPortalBlock.CORNER), QuadBlockCorner.DOWN_LEFT,
                state.getValue(AutoPortalBlock.FACING), state.getValue(AutoPortalBlock.DIRECTION));
        TileEntity raw = level.getBlockEntity(tePos);
        if (!(raw instanceof AutoPortalTileEntity) || !(raw instanceof TriShotAutoPortalAccess)) return;

        AutoPortalTileEntity autoPortal = (AutoPortalTileEntity)raw;
        TriShotAutoPortalAccess access = (TriShotAutoPortalAccess)raw;
        ItemStack offhand = player.getOffhandItem();

        if (offhand.getItem() instanceof TriShotPortalGun) {
            PortalGun.addUUID(offhand);
            Optional<UUID> uuid = PortalGun.getUUID(offhand);
            CompoundNBT nbt = offhand.getTag();
            if (!uuid.isPresent() || nbt == null || !nbt.contains("LeftColor") || !nbt.contains("RightColor")) {
                cir.setReturnValue(ActionResultType.PASS);
                return;
            }

            int primaryColor = PortalColors.getIndex(nbt.getString("LeftColor"));
            int secondaryColor = PortalColors.getIndex(nbt.getString("RightColor"));
            int tertiaryColor = PortalColors.getIndex(TriShotPortalGun.getTertiaryDyeColour(nbt).getName());
            String locked = nbt.contains("Locked") ? nbt.getString("Locked") : "None";
            int mode = "Left".equals(locked) ? 0 : "Tertiary".equals(locked) ? 2 : 1;

            access.glacier$linkTriShot(uuid.get(), primaryColor, secondaryColor, tertiaryColor, mode);
            WrenchItem.playUseSound(level, ray.getLocation());
            player.displayClientMessage(new TranslationTextComponent("actionbar.portalmod.autoportal.set"), true);
            cir.setReturnValue(ActionResultType.SUCCESS);
            return;
        }

        // Let PortalMod handle regular Portal Guns normally. We only own the
        // no-gun cycle/close interaction for Auto Portals already linked to Tri-Shot.
        if (offhand.getItem() instanceof PortalGun || !access.glacier$isTriShotLinked()) return;

        if (autoPortal.lastOpenedUUID != null) {
            autoPortal.closePortal();
            WrenchItem.playUseSound(level, ray.getLocation());
            cir.setReturnValue(ActionResultType.SUCCESS);
            return;
        }

        access.glacier$cycleTriShotMode();
        WrenchItem.playUseSound(level, ray.getLocation());
        String key;
        switch (access.glacier$getTriShotMode()) {
            case 0: key = "actionbar.portalmod.autoportal.primary"; break;
            case 2: key = "actionbar.glacier.autoportal.tertiary"; break;
            default: key = "actionbar.portalmod.autoportal.secondary"; break;
        }
        player.displayClientMessage(new TranslationTextComponent(key), true);
        cir.setReturnValue(ActionResultType.SUCCESS);
    }
}
