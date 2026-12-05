package net.glacier.event;

import net.glacier.Glacier;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.glacier.compat.GravityModCompat;
import net.glacier.util.PortalGunHammerConfiguration;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Direction;
import net.minecraft.world.World;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.sorted.portalgun.PortalGun;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Player-scoped Clipbrush effects that need entry/exit state rather than simple collision queries. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClipbrushPlayerZoneEffectHandler {
    private static final String PERSISTENT_PORTAL_LOCK_MASK_NBT = "GlacierClipbrushPersistentPortalLockMask";
    private static final Map<UUID, PlayerZoneState> STATES = new HashMap<>();

    private ClipbrushPlayerZoneEffectHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        PlayerEntity player = event.player;
        if (player == null || player.level == null || player.level.isClientSide) return;

        UUID id = player.getUUID();
        PlayerZoneState state = STATES.computeIfAbsent(id, ignored -> new PlayerZoneState());
        if (state.world != null && state.world != player.level) {
            restoreGravity(player, state);
            state.gravityZonesSeen.clear();
            state.persistentZones.clear();
            clearZoneLockMasks(player);
        }
        state.world = player.level;

        if (!player.isAlive()) {
            restoreGravity(player, state);
            state.gravityZonesSeen.clear();
            state.persistentZones.clear();
            clearZoneLockMasks(player);
            STATES.remove(id);
            return;
        }

        tickPortalGunLocks(player, state);
        tickGravity(player, state);
    }

    private static void tickPortalGunLocks(PlayerEntity player, PlayerZoneState state) {
        ClipbrushZoneManager.PortalGunZoneState zoneState = ClipbrushZoneManager.portalGunZoneState(player);
        Set<Long> now = new HashSet<>();

        // Persistent Clipbrush rules are edge-triggered and item-scoped: only the guns that are
        // actually in this player's inventory when they ENTER the boundary are changed. This is
        // deliberately not a player-wide mask; otherwise a gun picked up later while standing in
        // the same zone would inherit a lock it never crossed.
        for (ClipbrushZoneManager.PortalGunPersistentRule rule : zoneState.persistentRules) {
            now.add(rule.id);
            if (!state.persistentZones.contains(rule.id)) {
                applyPersistentRuleToCurrentGuns(player, rule.lockMask, rule.unlockMask);
            }
        }

        state.persistentZones.clear();
        state.persistentZones.addAll(now);

        // While-Inside remains a live overlay. It intentionally applies to guns picked up while
        // already inside and disappears as soon as the player leaves the field.
        syncPortalGunZoneLocks(player, zoneState.insideLockMask);

        // v426-v431 stored Persistent as a player-wide mask. It is no longer authoritative and
        // would recreate the exact "newly picked up guns are locked" bug, so discard it.
        player.getPersistentData().remove(PERSISTENT_PORTAL_LOCK_MASK_NBT);
    }

    private static void applyPersistentRuleToCurrentGuns(PlayerEntity player, int lockMask, int unlockMask) {
        boolean changed = false;
        for (ItemStack stack : player.inventory.items) {
            changed |= applyPersistentRule(stack, lockMask, unlockMask);
        }
        for (ItemStack stack : player.inventory.offhand) {
            changed |= applyPersistentRule(stack, lockMask, unlockMask);
        }
        if (changed) {
            player.inventory.setChanged();
            player.inventoryMenu.broadcastChanges();
        }
    }

    private static boolean applyPersistentRule(ItemStack stack, int lockMask, int unlockMask) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof PortalGun)) return false;
        int oldMask = PortalGunHammerConfiguration.getBaseFireMask(stack);
        int all = PortalGunHammerConfiguration.allMask(stack);
        int locked = lockMask & all;
        int unlocked = unlockMask & all & ~locked;
        int newMask = ((oldMask & ~locked) | unlocked) & all;
        if (newMask == oldMask) return false;
        PortalGunHammerConfiguration.setFireMask(stack, newMask);
        return true;
    }

    private static void syncPortalGunZoneLocks(PlayerEntity player, int mask) {
        boolean changed = false;
        for (ItemStack stack : player.inventory.items) {
            if (stack != null && !stack.isEmpty() && stack.getItem() instanceof PortalGun) {
                changed |= PortalGunHammerConfiguration.setZoneLockMask(stack, mask);
            }
        }
        for (ItemStack stack : player.inventory.offhand) {
            if (stack != null && !stack.isEmpty() && stack.getItem() instanceof PortalGun) {
                changed |= PortalGunHammerConfiguration.setZoneLockMask(stack, mask);
            }
        }
        if (changed) {
            player.inventory.setChanged();
            player.inventoryMenu.broadcastChanges();
        }
    }

    private static void clearZoneLockMasks(PlayerEntity player) {
        syncPortalGunZoneLocks(player, 0);
        if (player != null) player.getPersistentData().remove(PERSISTENT_PORTAL_LOCK_MASK_NBT);
    }

    private static void tickGravity(PlayerEntity player, PlayerZoneState state) {
        if (!GravityModCompat.isLoaded()) {
            state.gravityDirectionOverridden = false;
            state.gravityStrengthOverridden = false;
            state.latchedDirection = false;
            state.latchedStrength = false;
            state.gravityZonesSeen.clear();
            return;
        }

        // Keep/Reset is edge-triggered: crossing a separate Clipbrush changes the
        // latched state, but leaving an existing one does not undo it.
        Set<Long> touching = new HashSet<>();
        for (ClipbrushZoneManager.GravityLatchRule rule : ClipbrushZoneManager.gravityLatchRules(player)) {
            touching.add(rule.id);
            if (state.gravityZonesSeen.contains(rule.id)) continue;
            if (rule.mode == net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration.BOUNDARY_CLEAR) {
                state.latchedDirection = false;
                state.latchedStrength = false;
            } else if (rule.mode == net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration.BOUNDARY_KEEP) {
                if (rule.directionEnabled) {
                    state.latchedDirection = true;
                    state.latchedDirectionValue = rule.direction;
                }
                if (rule.strengthEnabled) {
                    state.latchedStrength = true;
                    state.latchedStrengthValue = rule.strength;
                }
            }
        }
        state.gravityZonesSeen.clear();
        state.gravityZonesSeen.addAll(touching);

        ClipbrushZoneManager.GravityZoneSettings settings = ClipbrushZoneManager.gravityZoneSettings(player);
        boolean directionActive = settings.directionEnabled || state.latchedDirection;
        Direction desiredDirection = settings.directionEnabled ? settings.direction : state.latchedDirectionValue;
        if (directionActive) {
            if (!state.gravityDirectionOverridden) {
                state.originalGravityDirection = GravityModCompat.getDirection(player);
                state.gravityDirectionOverridden = true;
            }
            if (GravityModCompat.getDirection(player) != desiredDirection) {
                GravityModCompat.setDirection(player, desiredDirection, true);
            }
        } else if (state.gravityDirectionOverridden) {
            GravityModCompat.setDirection(player,
                    state.originalGravityDirection == null ? Direction.DOWN : state.originalGravityDirection, true);
            state.gravityDirectionOverridden = false;
            state.originalGravityDirection = null;
        }

        boolean strengthActive = settings.strengthEnabled || state.latchedStrength;
        double desiredStrength = settings.strengthEnabled ? settings.strength : state.latchedStrengthValue;
        if (strengthActive) {
            if (!state.gravityStrengthOverridden) {
                state.originalGravityStrength = GravityModCompat.getStrength(player);
                state.gravityStrengthOverridden = true;
            }
            if (Double.compare(GravityModCompat.getStrength(player), desiredStrength) != 0) {
                GravityModCompat.setStrength(player, desiredStrength);
            }
        } else if (state.gravityStrengthOverridden) {
            GravityModCompat.setStrength(player, state.originalGravityStrength);
            state.gravityStrengthOverridden = false;
            state.originalGravityStrength = 1.0D;
        }
    }

    private static void restoreGravity(PlayerEntity player, PlayerZoneState state) {
        if (player == null || state == null || !GravityModCompat.isLoaded()) return;
        if (state.gravityDirectionOverridden) {
            GravityModCompat.setDirection(player,
                    state.originalGravityDirection == null ? Direction.DOWN : state.originalGravityDirection, true);
        }
        if (state.gravityStrengthOverridden) {
            GravityModCompat.setStrength(player, state.originalGravityStrength);
        }
        state.gravityDirectionOverridden = false;
        state.gravityStrengthOverridden = false;
        state.originalGravityDirection = null;
        state.originalGravityStrength = 1.0D;
        state.latchedDirection = false;
        state.latchedStrength = false;
        state.gravityZonesSeen.clear();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        PlayerEntity player = event.getPlayer();
        if (player == null || player.level.isClientSide) return;
        STATES.remove(player.getUUID());
        // A previous unclean shutdown can leave a transient While-Inside overlay (or the old
        // v426-v431 player-wide Persistent overlay) in saved NBT. Neither belongs across login.
        clearZoneLockMasks(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PlayerEntity player = event.getPlayer();
        if (player == null || player.level.isClientSide) return;
        PlayerZoneState state = STATES.remove(player.getUUID());
        if (state != null) restoreGravity(player, state);
        clearZoneLockMasks(player);
    }

    /** Drop per-player zone bookkeeping that still owns a world being detached. */
    public static void clearWorld(World world) {
        if (world == null || STATES.isEmpty()) return;
        STATES.entrySet().removeIf(entry -> {
            PlayerZoneState state = entry.getValue();
            return state == null || state.world == world;
        });
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        PlayerEntity oldPlayer = event.getOriginal();
        PlayerEntity newPlayer = event.getPlayer();
        if (oldPlayer == null || newPlayer == null) return;
        // Persistent Portal Gun locks now live on the individual gun stacks, not on the player.
        // Strip the obsolete player-wide mask when cloning/migrating a player.
        oldPlayer.getPersistentData().remove(PERSISTENT_PORTAL_LOCK_MASK_NBT);
        newPlayer.getPersistentData().remove(PERSISTENT_PORTAL_LOCK_MASK_NBT);
        STATES.remove(oldPlayer.getUUID());
        STATES.remove(newPlayer.getUUID());
    }

    private static final class PlayerZoneState {
        World world;
        final Set<Long> persistentZones = new HashSet<>();
        boolean gravityDirectionOverridden;
        Direction originalGravityDirection;
        boolean gravityStrengthOverridden;
        double originalGravityStrength = 1.0D;
        final Set<Long> gravityZonesSeen = new HashSet<>();
        boolean latchedDirection;
        boolean latchedStrength;
        Direction latchedDirectionValue = Direction.DOWN;
        double latchedStrengthValue = 1.0D;
    }
}
