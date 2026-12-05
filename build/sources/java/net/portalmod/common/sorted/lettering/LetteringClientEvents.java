package net.portalmod.common.sorted.lettering;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import java.lang.reflect.Field;

public class LetteringClientEvents {
    private static final String RIGHT_CLICK_DELAY_SRG = "field_71467_ac";

    private static Field rightClickDelayField;
    private static boolean rightClickDelayFieldResolved = false;

    @SubscribeEvent
    public void onMouseScroll(InputEvent.MouseScrollEvent event) {
        Minecraft mc = Minecraft.getInstance();
        PlayerEntity player = mc.player;
        if (player == null || !player.isShiftKeyDown()) return;

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof LetteringBlockItem)) return;

        event.setCanceled(true);

        int delta = event.getScrollDelta() > 0.0D ? 1 : -1;
        int scale = LetteringBlockItem.changeScale(stack, delta);
        LetteringScaleState.setClientScale(scale);
        LetteringNetwork.CHANNEL.sendToServer(new LetteringNetwork.ScalePacket(scale));
        player.displayClientMessage(new TranslationTextComponent("message.glacier.lettering.scale", LetteringBlockItem.scaleLabel(scale)), true);
    }

    @SubscribeEvent
    public void onPickBlock(InputEvent.ClickInputEvent event) {
        if (!event.isPickBlock()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        PlayerEntity player = mc.player;
        if (player == null || mc.level == null || mc.hitResult == null) {
            return;
        }

        if (mc.hitResult.getType() != RayTraceResult.Type.BLOCK) {
            return;
        }

        BlockRayTraceResult hit = (BlockRayTraceResult) mc.hitResult;
        BlockPos pos = hit.getBlockPos();
        TileEntity te = mc.level.getBlockEntity(pos);
        if (!(te instanceof LetteringHostTileEntity)) {
            return;
        }

        LetteringHostTileEntity host = (LetteringHostTileEntity) te;
        ItemStack picked;

        if (Screen.hasControlDown()) {
            picked = LetteringHostBlock.createHostCopyStack(host);
        } else {
            LetterPart part = LetteringHostBlock.findTargetedPart(host, hit, pos);
            picked = part == null ? ItemStack.EMPTY : LetteringHostBlock.createSingleLetterStack(part);
            if (!picked.isEmpty()) {
                picked.setTag(null);
            }
        }

        if (picked.isEmpty()) {
            return;
        }

        player.inventory.setPickedItem(picked);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onAttackLettering(InputEvent.ClickInputEvent event) {
        if (!event.isAttack()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.hitResult == null) {
            return;
        }

        if (mc.hitResult.getType() != RayTraceResult.Type.BLOCK) {
            return;
        }

        // Editor mode only: holding a lettering item breaks one targeted letter.
        if (!(mc.player.getMainHandItem().getItem() instanceof LetteringBlockItem)) {
            return;
        }

        BlockRayTraceResult hit = (BlockRayTraceResult) mc.hitResult;
        BlockPos pos = hit.getBlockPos();
        TileEntity te = mc.level.getBlockEntity(pos);
        if (!(te instanceof LetteringHostTileEntity)) {
            return;
        }

        LetteringHostTileEntity host = (LetteringHostTileEntity) te;
        LetterPart part = LetteringHostBlock.findTargetedPart(host, hit, pos);
        if (part == null) {
            return;
        }

        Vector3d location = hit.getLocation();
        double localX = location.x - pos.getX();
        double localY = location.y - pos.getY();
        double localZ = location.z - pos.getZ();

        LetteringNetwork.CHANNEL.sendToServer(new LetteringNetwork.RemovePartPacket(
                pos,
                hit.getDirection(),
                localX,
                localY,
                localZ
        ));

        // Prevent vanilla from trying to mine/break the whole invisible host block.
        event.setCanceled(true);
    }
    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        if (LetteringKeybinds.TOGGLE_GRID_SNAP != null && LetteringKeybinds.TOGGLE_GRID_SNAP.consumeClick()) {
            LetteringGridSnapState.toggle();

            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.displayClientMessage(
                        new StringTextComponent("Lettering grid snap: " + (LetteringGridSnapState.isEnabled() ? "ON" : "OFF")),
                        true
                );
            }
        }
    }

    @SubscribeEvent
    public void onFastLetteringPlacementTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.level == null || mc.options == null) {
            return;
        }

        if (!mc.options.keyUse.isDown()) {
            return;
        }

        ItemStack stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof LetteringBlockItem)) {
            return;
        }

        /* Vanilla block placement has a small right-click delay. */
        setRightClickDelay(mc, 0);
    }

    private static void setRightClickDelay(Minecraft minecraft, int delay) {
        Field field = getRightClickDelayField();
        if (field == null) {
            return;
        }

        try {
            field.setInt(minecraft, delay);
        } catch (Throwable ignored) {
            // Do not crash the client if another mapping changes this field.
        }
    }

    private static Field getRightClickDelayField() {
        if (rightClickDelayFieldResolved) {
            return rightClickDelayField;
        }

        rightClickDelayFieldResolved = true;

        String[] deobfNames = new String[] {
                "rightClickDelay",
                "rightClickDelayTimer"
        };

        for (String name : deobfNames) {
            try {
                Field field = Minecraft.class.getDeclaredField(name);
                field.setAccessible(true);
                rightClickDelayField = field;
                return rightClickDelayField;
            } catch (Throwable ignored) {
                // Try the next name.
            }
        }

        try {
            Field field = ObfuscationReflectionHelper.findField(Minecraft.class, RIGHT_CLICK_DELAY_SRG);
            field.setAccessible(true);
            rightClickDelayField = field;
            return rightClickDelayField;
        } catch (Throwable ignored) {
            return null;
        }
    }


}
