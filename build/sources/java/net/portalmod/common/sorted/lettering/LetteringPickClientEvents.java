package net.portalmod.common.sorted.lettering;

import net.glacier.Glacier;
import net.glacier.init.BlockInit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class LetteringPickClientEvents {
    private LetteringPickClientEvents() {}

    @SubscribeEvent
    public static void onPickBlock(InputEvent.ClickInputEvent event) {
        if (!event.isPickBlock()) return;

        Minecraft mc = Minecraft.getInstance();
        PlayerEntity player = mc.player;
        if (player == null || mc.level == null || !(mc.hitResult instanceof BlockRayTraceResult)) return;

        BlockRayTraceResult hit = (BlockRayTraceResult) mc.hitResult;
        BlockPos pos = hit.getBlockPos();

        if (!mc.level.getBlockState(pos).is(BlockInit.LETTERING_HOST.get())) return;

        TileEntity te = mc.level.getBlockEntity(pos);
        if (!(te instanceof LetteringHostTileEntity)) return;

        LetteringHostTileEntity host = (LetteringHostTileEntity) te;
        ItemStack picked;

        if (Screen.hasControlDown()) {
            // Restore the working Ctrl + middle-click host-copy path.
            picked = LetteringHostBlock.createHostCopyStack(host);
        } else {
            // Normal middle-click only returns the clean single letter item.
            LetterPart part = LetteringHostBlock.findTargetedPart(host, hit, pos);
            picked = part == null ? ItemStack.EMPTY : LetteringHostBlock.createSingleLetterStack(part);
            if (!picked.isEmpty()) {
                picked.setTag(null);
            }
        }

        if (!picked.isEmpty()) {
            player.inventory.setPickedItem(picked);
            event.setCanceled(true);
        }
    }
}
