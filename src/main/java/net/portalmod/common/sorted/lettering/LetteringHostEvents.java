package net.portalmod.common.sorted.lettering;

import net.glacier.Glacier;
import net.glacier.init.BlockInit;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Handles per-letter breaking for the custom Letter Host system. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LetteringHostEvents {
    private LetteringHostEvents() {}

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        BlockState state = world.getBlockState(pos);

        if (!state.is(BlockInit.LETTERING_HOST.get())) {
            return;
        }

        PlayerEntity player = event.getPlayer();
        ItemStack held = player.getMainHandItem();

        // Holding a lettering item means "edit/remove one letter part".
        if (!(held.getItem() instanceof LetteringBlockItem)) {
            return;
        }

        TileEntity te = world.getBlockEntity(pos);
        if (!(te instanceof LetteringHostTileEntity)) {
            return;
        }

        RayTraceResult raw = player.pick(5.0D, 0.0F, false);
        if (!(raw instanceof BlockRayTraceResult)) {
            event.setCanceled(true);
            event.setCancellationResult(ActionResultType.SUCCESS);
            return;
        }

        BlockRayTraceResult hit = (BlockRayTraceResult) raw;
        if (!hit.getBlockPos().equals(pos)) {
            event.setCanceled(true);
            event.setCancellationResult(ActionResultType.SUCCESS);
            return;
        }

        LetteringHostTileEntity host = (LetteringHostTileEntity) te;
        LetterPart target = LetteringHostBlock.findTargetedPart(host, hit, pos);

        if (!world.isClientSide && target != null) {
            LetteringHostBlock.removeOnlyTargetedPart(world, pos, state, host, target);
        }

        // Always cancel the normal break path for the host.
        event.setCanceled(true);
        event.setCancellationResult(ActionResultType.SUCCESS);
    }
}
