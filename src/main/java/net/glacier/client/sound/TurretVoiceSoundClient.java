package net.glacier.client.sound;

import net.glacier.Glacier;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Client-side per-entity turret voice manager. */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TurretVoiceSoundClient {
    private static final Map<Integer, TurretVoiceEntitySound> ACTIVE_TURRET_VOICES = new HashMap<>();

    private TurretVoiceSoundClient() {
    }

    /** Entity-following sound instances retain their entities and therefore their old world. */
    @SubscribeEvent
    public static void onClientWorldUnload(WorldEvent.Unload event) {
        if (!(event.getWorld() instanceof net.minecraft.world.World)
                || !((net.minecraft.world.World)event.getWorld()).isClientSide) return;
        Minecraft minecraft = Minecraft.getInstance();
        for (TurretVoiceEntitySound sound : ACTIVE_TURRET_VOICES.values()) {
            if (sound == null) continue;
            sound.stopNow();
            if (minecraft != null && minecraft.getSoundManager() != null) {
                minecraft.getSoundManager().stop(sound);
            }
        }
        ACTIVE_TURRET_VOICES.clear();
    }

    public static void handle(int entityId, ResourceLocation soundId, int durationTicks, boolean stopOnly) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.level == null || minecraft.getSoundManager() == null) {
            return;
        }

        stop(entityId);
        cleanupStoppedOrRemoved();

        if (stopOnly || soundId == null) {
            return;
        }

        Entity entity = minecraft.level.getEntity(entityId);
        if (entity == null || !entity.isAlive()) {
            return;
        }

        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(soundId);
        if (sound == null) {
            return;
        }

        TurretVoiceEntitySound instance = new TurretVoiceEntitySound(entity, sound, durationTicks);
        ACTIVE_TURRET_VOICES.put(entityId, instance);
        minecraft.getSoundManager().play(instance);
    }

    private static void stop(int entityId) {
        Minecraft minecraft = Minecraft.getInstance();
        TurretVoiceEntitySound existing = ACTIVE_TURRET_VOICES.remove(entityId);
        if (existing != null && minecraft != null && minecraft.getSoundManager() != null) {
            existing.stopNow();
            minecraft.getSoundManager().stop(existing);
        }
    }

    private static void cleanupStoppedOrRemoved() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.getSoundManager() == null) return;

        Iterator<Map.Entry<Integer, TurretVoiceEntitySound>> iterator = ACTIVE_TURRET_VOICES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, TurretVoiceEntitySound> entry = iterator.next();
            TurretVoiceEntitySound sound = entry.getValue();
            if (sound == null || sound.isStopped() || !minecraft.getSoundManager().isActive(sound)) {
                iterator.remove();
            }
        }
    }
}
