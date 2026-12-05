package net.portalmod.mixin.glacier.client;

import net.glacier.init.ItemInit;
import net.glacier.network.IcePickNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.portalmod.common.sorted.portalgun.PortalGun;
import net.portalmod.common.sorted.portalgun.PortalGunClient;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Portal Gun in main hand + Hammer in offhand is an intentional configuration mode. */
@Mixin(value = PortalGunClient.class, remap = false)
public abstract class PortalGunHammerConfigMixin {
    @Inject(method = "handleMouseButtons", at = @At("HEAD"), cancellable = true,
            remap = false, require = 0)
    private void glacier$hammerConfigInsteadOfShooting(int button, int action,
                                                        CallbackInfoReturnable<Boolean> cir) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT && button != GLFW.GLFW_MOUSE_BUTTON_RIGHT) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientPlayerEntity player = minecraft == null ? null : minecraft.player;
        if (player == null
                || !(player.getMainHandItem().getItem() instanceof PortalGun)
                || player.getOffhandItem().getItem() != ItemInit.HAMMER.get()) return;

        // Consume both press and release so PortalGunClient never leaves one of its internal held-button flags active behind the configuration screen.
        if (action == GLFW.GLFW_PRESS && minecraft.screen == null) {
            IcePickNetwork.CHANNEL.sendToServer(new IcePickNetwork.OpenPortalGunHammerRequestPacket());
        }
        cir.setReturnValue(true);
    }
}
