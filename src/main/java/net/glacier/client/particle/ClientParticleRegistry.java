package net.glacier.client.particle;

import net.glacier.init.ParticleInit;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ParticleFactoryRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "glacier", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientParticleRegistry {
    private ClientParticleRegistry() {
    }

    @SubscribeEvent
    public static void registerFactories(ParticleFactoryRegisterEvent event) {
        net.minecraft.client.Minecraft.getInstance().particleEngine.register(
                ParticleInit.LASER_SPARK.get(),
                LaserSparkParticle.Factory::new);
    }
}
