package net.glacier.client;

import net.glacier.Glacier;
import net.glacier.init.BlockInit;
import net.glacier.network.GlacierNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** Sends the local player's gravity-relative movement controls only while they are close enough to interact with Adhesion Gel. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, value = Dist.CLIENT)
public final class AdhesionGelInputClient {
    private static final double NEARBY_SCAN_INFLATE = 1.25D;

    private static UUID lastPlayerId;
    private static float lastSentStrafe;
    private static float lastSentForward;
    private static boolean lastSentJumping;
    private static boolean sentInputState;

    private AdhesionGelInputClient() {
    }

    @SubscribeEvent
    public static void onClientPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || !(event.player instanceof ClientPlayerEntity)) {
            return;
        }

        ClientPlayerEntity player = (ClientPlayerEntity) event.player;
        if (Minecraft.getInstance().player != player || player.level == null) {
            return;
        }

        UUID playerId = player.getUUID();
        if (!playerId.equals(lastPlayerId)) {
            lastPlayerId = playerId;
            lastSentStrafe = 0.0F;
            lastSentForward = 0.0F;
            lastSentJumping = false;
            sentInputState = false;
        }

        boolean nearAdhesion = isNearAdhesionGel(player);
        float strafe = nearAdhesion
                ? MathHelper.clamp(player.input.leftImpulse, -1.0F, 1.0F)
                : 0.0F;
        float forward = nearAdhesion
                ? MathHelper.clamp(player.input.forwardImpulse, -1.0F, 1.0F)
                : 0.0F;
        boolean jumping = nearAdhesion && player.input.jumping;
        boolean moving = Math.abs(strafe) > 1.0E-4F || Math.abs(forward) > 1.0E-4F;

        if (moving || jumping) {
            // Send every active nearby input tick.
            GlacierNetwork.sendAdhesionMovementInput(strafe, forward, jumping);
            lastSentStrafe = strafe;
            lastSentForward = forward;
            lastSentJumping = jumping;
            sentInputState = true;
        } else if (sentInputState
                || Math.abs(lastSentStrafe) > 1.0E-4F
                || Math.abs(lastSentForward) > 1.0E-4F
                || lastSentJumping) {
            // Clear the server immediately when input stops or the player leaves the gel area so old movement/jump intent cannot fire later.
            GlacierNetwork.sendAdhesionMovementInput(0.0F, 0.0F, false);
            lastSentStrafe = 0.0F;
            lastSentForward = 0.0F;
            lastSentJumping = false;
            sentInputState = false;
        }
    }

    private static boolean isNearAdhesionGel(ClientPlayerEntity player) {
        AxisAlignedBB scan = player.getBoundingBox().inflate(NEARBY_SCAN_INFLATE);
        int minX = MathHelper.floor(scan.minX);
        int minY = MathHelper.floor(scan.minY);
        int minZ = MathHelper.floor(scan.minZ);
        int maxX = MathHelper.floor(scan.maxX);
        int maxY = MathHelper.floor(scan.maxY);
        int maxZ = MathHelper.floor(scan.maxZ);

        for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            if (player.level.getBlockState(pos).getBlock() == BlockInit.ADHESION_GEL.get()) {
                return true;
            }
        }
        return false;
    }
}
