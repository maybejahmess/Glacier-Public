package net.glacier.common.sorted.cube;

import net.glacier.Glacier;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.BoatEntity;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.sorted.cube.Cube;

/** Prevents PortalMod/Glacier cubes from riding boats. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CubeBoatMountEventHandler {
    private CubeBoatMountEventHandler() {
    }

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (!event.isMounting()) {
            return;
        }

        Entity mounting = event.getEntityMounting();
        Entity vehicle = event.getEntityBeingMounted();

        if (mounting instanceof Cube && vehicle instanceof BoatEntity) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        Entity entity = event.getEntityLiving();

        /* Belt-and-suspenders cleanup for old worlds or mods that force passengers without going through the normal mount event. */
        if (entity instanceof Cube && entity.getVehicle() instanceof BoatEntity) {
            entity.stopRiding();
        }
    }
}
