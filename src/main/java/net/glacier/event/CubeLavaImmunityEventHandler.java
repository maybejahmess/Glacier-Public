package net.glacier.event;

import net.glacier.common.CubeFluidContact;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.portalmod.common.sorted.cube.Cube;

/** Portal test-element cubes float in lava without catching fire or taking vanilla lava damage. */
public final class CubeLavaImmunityEventHandler {
    private CubeLavaImmunityEventHandler() {
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntityLiving() instanceof Cube)) return;
        Cube cube = (Cube)event.getEntityLiving();
        DamageSource source = event.getSource();
        if (source == DamageSource.LAVA
                || (CubeFluidContact.isTouchingLava(cube)
                    && (source == DamageSource.IN_FIRE || source == DamageSource.ON_FIRE))) {
            event.setCanceled(true);
            cube.clearFire();
        }
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (event.getEntityLiving() instanceof Cube
                && CubeFluidContact.isTouchingLava((Cube)event.getEntityLiving())) {
            event.getEntityLiving().clearFire();
        }
    }
}
