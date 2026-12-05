package net.glacier.client;

import net.glacier.Glacier;
import net.glacier.item.TriShotPortalGun;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Gives the Tri-Shot exclusive ownership of physical middle mouse input.
 *
 * This intentionally does not call new methods on PortalMod classes. The real
 * PortalMod jar owns PortalGunClient at runtime, so Tertiary firing stays fully
 * inside Glacier and then uses PortalMod's existing packet format with a
 * Glacier marker handled by a mixin on the server.
 */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TriShotMiddleClickGuard {
    private TriShotMiddleClickGuard() {}

    private static boolean isHoldingTriShot(Minecraft minecraft) {
        if (minecraft == null) {
            return false;
        }
        PlayerEntity player = minecraft.player;
        return player != null && player.getMainHandItem().getItem() instanceof TriShotPortalGun;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void glacier$ownTriShotMiddleMouse(InputEvent.RawMouseEvent event) {
        if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (!isHoldingTriShot(minecraft)) {
            return;
        }

        // Fire exactly once on the physical press. Release is consumed too so
        // no vanilla/PortalMod/other-mod middle-mouse action receives either
        // half of the click. Menus consume middle click but never fire portals.
        if (event.getAction() == GLFW.GLFW_PRESS
                && minecraft.overlay == null
                && minecraft.screen == null
                && minecraft.mouseHandler.isMouseGrabbed()) {
            TriShotClientFire.fireTertiary();
        }

        event.setCanceled(true);
    }

    /** Fallback for logical/synthesized Pick Block input paths. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void glacier$consumePickBlockWhileHoldingTriShot(InputEvent.ClickInputEvent event) {
        if (!event.isPickBlock()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (!isHoldingTriShot(minecraft)) {
            return;
        }

        event.setSwingHand(false);
        event.setCanceled(true);
    }
}
