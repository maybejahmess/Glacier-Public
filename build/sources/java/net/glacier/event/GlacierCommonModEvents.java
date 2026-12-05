package net.glacier.event;

import net.minecraft.entity.EntityType;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.glacier.Glacier;

@EventBusSubscriber(modid = Glacier.MODID, bus = Bus.MOD)
public class GlacierCommonModEvents {
    @SubscribeEvent
    public static void onRegisterSpawnEggs(RegistryEvent.Register<EntityType<?>> event) {

    }
}
