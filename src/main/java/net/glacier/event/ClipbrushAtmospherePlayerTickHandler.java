package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.glacier.init.ItemInit;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Player Clipbrush atmosphere effects that must be applied directly to a player. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClipbrushAtmospherePlayerTickHandler {
    private static final Map<UUID, Integer> DRAINED_AIR = new HashMap<>();

    private ClipbrushAtmospherePlayerTickHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        PlayerEntity player = event.player;
        if (player == null || player.level.isClientSide || !(player.level instanceof ServerWorld)) return;
        if (!player.isAlive()) {
            DRAINED_AIR.remove(player.getUUID());
            ClipbrushZoneManager.setHammerCollisionBypass(player, false);
            return;
        }

        boolean holdingHammer = player.getMainHandItem().getItem() == ItemInit.HAMMER.get()
                || player.getOffhandItem().getItem() == ItemInit.HAMMER.get();
        if (!holdingHammer && ClipbrushZoneManager.isHammerCollisionBypassed(player)) {
            ClipbrushZoneManager.setHammerCollisionBypass(player, false);
        }

        int flags = ClipbrushZoneManager.atmosphereFlags(player);
        boolean drainsAir = (flags & ClipbrushZoneManager.ATMOSPHERE_AIR_DRAIN) != 0;
        if (ClipbrushZoneManager.isBreathableUnderwater(player)) {
            DRAINED_AIR.remove(player.getUUID());
            player.setAirSupply(player.getMaxAirSupply());
        } else if (drainsAir) {
            tickAirDrain(player);
        } else {
            DRAINED_AIR.remove(player.getUUID());
        }

    }

    private static void tickAirDrain(PlayerEntity player) {
        UUID id = player.getUUID();
        int tracked = DRAINED_AIR.containsKey(id)
                ? DRAINED_AIR.get(id)
                : Math.min(player.getAirSupply(), 300);
        tracked--;

        if (tracked <= -20) {
            tracked = 0;
            if (!player.abilities.invulnerable) {
                player.hurt(DamageSource.DROWN, 2.0F);
            }
        }

        DRAINED_AIR.put(id, tracked);
        player.setAirSupply(tracked);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getPlayer() != null) {
            DRAINED_AIR.remove(event.getPlayer().getUUID());
            ClipbrushZoneManager.setHammerCollisionBypass(event.getPlayer(), false);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getPlayer() != null) {
            DRAINED_AIR.remove(event.getPlayer().getUUID());
            ClipbrushZoneManager.setHammerCollisionBypass(event.getPlayer(), false);
        }
    }
}
