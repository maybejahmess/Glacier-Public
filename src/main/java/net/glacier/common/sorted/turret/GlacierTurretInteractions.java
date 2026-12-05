package net.glacier.common.sorted.turret;

import net.glacier.util.CubeLockdown;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretState;

/** Server-side Glacier gameplay interactions for PortalMod turrets. */
public final class GlacierTurretInteractions {
    private static final String LASER_CONTACT_TICKS = "GlacierTurretLaserContactTicks";
    private static final String LAST_LASER_CONTACT_GAME_TIME = "GlacierTurretLastLaserContactGameTime";
    private static final String PENDING_SAFE_EXPLOSION = "GlacierTurretPendingSafeLaserExplosion";
    private static final String NEXT_LASER_PAIN_GAME_TIME = "GlacierTurretNextLaserPainGameTime";

    private static final int CONTACTS_TO_EXPLODE = 100;
    private static final int CONTACT_DECAY_PER_MISSED_UPDATE = 3;

    private GlacierTurretInteractions() {
    }

    public static void tick(TurretEntity turret) {
        if (turret == null || turret.level == null || turret.level.isClientSide) return;
        CompoundNBT data = turret.getPersistentData();
        if (CubeLockdown.isDisabledElement(turret)) {
            clearLaserContactState(data);
            return;
        }

        if (data.getBoolean(PENDING_SAFE_EXPLOSION)) {
            safeLaserPop(turret);
            return;
        }

        int contactTicks = data.getInt(LASER_CONTACT_TICKS);
        if (contactTicks <= 0) return;

        long now = turret.level.getGameTime();
        long last = data.getLong(LAST_LASER_CONTACT_GAME_TIME);
        if (last < now - 2L) {
            int decayed = Math.max(0, contactTicks - CONTACT_DECAY_PER_MISSED_UPDATE);
            data.putInt(LASER_CONTACT_TICKS, decayed);
            if (decayed <= 0) {
                data.remove(NEXT_LASER_PAIN_GAME_TIME);
            }
        }
    }

    /** Called by Thermal Discouragement Beam segment collision. */
    public static boolean onLaserContact(TurretEntity turret) {
        if (turret == null || turret.level == null || turret.level.isClientSide) return true;
        if (CubeLockdown.isDisabledElement(turret)) {
            clearLaserContactState(turret.getPersistentData());
            return true;
        }
        if (!turret.isAlive()
                || turret.getState() == TurretState.FALLING
                || turret.getState() == TurretState.DEAD
                || turret.isFizzling()) return true;

        World world = turret.level;
        CompoundNBT data = turret.getPersistentData();
        if (data.getBoolean(PENDING_SAFE_EXPLOSION)) {
            return true;
        }

        long now = world.getGameTime();

        if (data.getLong(LAST_LASER_CONTACT_GAME_TIME) == now) {
            return true;
        }

        int contactTicks = data.getInt(LASER_CONTACT_TICKS);
        long last = data.getLong(LAST_LASER_CONTACT_GAME_TIME);
        if (last < now - 2L) {
            contactTicks = Math.max(0, contactTicks - CONTACT_DECAY_PER_MISSED_UPDATE);
        }

        contactTicks++;
        data.putInt(LASER_CONTACT_TICKS, contactTicks);
        data.putLong(LAST_LASER_CONTACT_GAME_TIME, now);

        // Portal-style laser destruction should not physically shove/wiggle the turret every tick.
        turret.setSecondsOnFire(1);

        if (contactTicks >= CONTACTS_TO_EXPLODE) {
            data.putBoolean(PENDING_SAFE_EXPLOSION, true);
            // Portal-style rule for Glacier: sustained laser contact destroys the turret after exactly five seconds of accumulated contact.
            safeLaserPop(turret);
        }

        return true;
    }

    private static void clearLaserContactState(CompoundNBT data) {
        data.remove(PENDING_SAFE_EXPLOSION);
        data.remove(NEXT_LASER_PAIN_GAME_TIME);
        data.remove(LAST_LASER_CONTACT_GAME_TIME);
        data.putInt(LASER_CONTACT_TICKS, 0);
    }

    private static void safeLaserPop(TurretEntity turret) {
        if (turret == null || turret.level == null || turret.level.isClientSide || !turret.isAlive()) return;

        World world = turret.level;
        CompoundNBT data = turret.getPersistentData();
        data.remove(PENDING_SAFE_EXPLOSION);
        data.remove(NEXT_LASER_PAIN_GAME_TIME);
        data.putInt(LASER_CONTACT_TICKS, 0);

        // Turret voicelines are client-only.

        double x = turret.getX();
        double y = turret.getY() + 0.45D;
        double z = turret.getZ();

        world.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundCategory.HOSTILE, 0.85F, 1.0F);
        if (world instanceof ServerWorld) {
            ((ServerWorld) world).sendParticles(ParticleTypes.EXPLOSION, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            ((ServerWorld) world).sendParticles(ParticleTypes.SMOKE, x, y, z, 10, 0.16D, 0.22D, 0.16D, 0.025D);
        }

        // Remove without World#explode: no player damage, no knockback, no block damage.
        turret.remove();
    }
}
