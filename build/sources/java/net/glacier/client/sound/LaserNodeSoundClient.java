package net.glacier.client.sound;

import net.glacier.Glacier;
import net.glacier.init.SoundInit;
import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Map;
import java.util.IdentityHashMap;
import java.util.Iterator;

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class LaserNodeSoundClient {
    // The previous WeakHashMap never released keys: each sound strongly held its TileEntity.
    private static final Map<TileEntity, LaserNodeLoopSound> ACTIVE_NODE_SOUNDS = new IdentityHashMap<>();

    public static void tick(TileEntity tileEntity, boolean enabled) {
        if (tileEntity == null) {
            return;
        }
        if (!enabled || tileEntity.isRemoved()) {
            stop(tileEntity);
            return;
        }
        prune(tileEntity.getLevel());
        if (ACTIVE_NODE_SOUNDS.containsKey(tileEntity)) {
            return;
        }
        LaserNodeLoopSound sound = new LaserNodeLoopSound(tileEntity, SoundInit.LASER_NODE_MUSIC.get());
        ACTIVE_NODE_SOUNDS.put(tileEntity, sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    public static void stop(TileEntity tileEntity) {
        if (tileEntity == null) {
            return;
        }
        LaserNodeLoopSound sound = ACTIVE_NODE_SOUNDS.remove(tileEntity);
        if (sound != null) {
            Minecraft.getInstance().getSoundManager().stop(sound);
        }
    }
    private static void prune(World current) {
        Iterator<Map.Entry<TileEntity, LaserNodeLoopSound>> it = ACTIVE_NODE_SOUNDS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<TileEntity, LaserNodeLoopSound> entry = it.next();
            TileEntity tile = entry.getKey();
            if (tile == null || tile.isRemoved() || tile.getLevel() == null
                    || (current != null && tile.getLevel() != current)) {
                Minecraft.getInstance().getSoundManager().stop(entry.getValue());
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (!(event.getWorld() instanceof World)) return;
        World world = (World)event.getWorld();
        Iterator<Map.Entry<TileEntity, LaserNodeLoopSound>> it = ACTIVE_NODE_SOUNDS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<TileEntity, LaserNodeLoopSound> entry = it.next();
            if (entry.getKey() == null || entry.getKey().getLevel() == world) {
                Minecraft.getInstance().getSoundManager().stop(entry.getValue());
                it.remove();
            }
        }
    }

}
