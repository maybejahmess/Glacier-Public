package net.glacier.client;

import net.glacier.item.TriShotPortalGun;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.glacier.portal.TriShotPortalRuntime;
import net.glacier.util.PortalGunHammerConfiguration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.portalmod.common.entities.TestElementEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portalgun.CPortalGunInteractionPacket;
import net.portalmod.common.sorted.portalgun.PortalGun;
import net.portalmod.common.sorted.portalgun.PortalGunInteraction;
import net.portalmod.core.init.PacketInit;

/** Client-only Tertiary firing path. */
public final class TriShotClientFire {
    private TriShotClientFire() {}

    public static boolean fireTertiary() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPlayerEntity player = minecraft.player;
        if (player == null) {
            return false;
        }

        ItemStack gun = player.getMainHandItem();
        if (!(gun.getItem() instanceof TriShotPortalGun)) {
            return false;
        }
        if (player.hasPassenger(TestElementEntity.class)) {
            return true;
        }

        CompoundNBT nbt = gun.getOrCreateTag();
        if (!PortalGunHammerConfiguration.isShotAllowed(gun, PortalGunHammerConfiguration.TERTIARY)) {
            return true;
        }

        float partialTicks = minecraft.getFrameTime();
        Vector3d from = player.getEyePosition(partialTicks);
        Vector3d to = from.add(player.getViewVector(partialTicks).scale(200.0D));
        RayTraceContext rayContext = new RayTraceContext(from, to,
                RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.NONE, null);
        BlockRayTraceResult ray;
        ClipbrushZoneManager.beginTertiaryPortalShot();
        try {
            ray = PortalGun.customClip(player.level, rayContext);
        } finally {
            ClipbrushZoneManager.endPortalShot();
        }

        PacketInit.INSTANCE.sendToServer(new CPortalGunInteractionPacket.Builder(PortalGunInteraction.SHOOT_PORTAL)
                .end(PortalEnd.PRIMARY)
                .data(TriShotPortalRuntime.TERTIARY_PACKET_MAGIC)
                .blockHit(ray)
                .build());
        return true;
    }
}
