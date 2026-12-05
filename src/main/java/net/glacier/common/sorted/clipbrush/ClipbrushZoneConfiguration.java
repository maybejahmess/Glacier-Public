package net.glacier.common.sorted.clipbrush;

import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;

/** Hammer snapshot/apply bridge for Clipbrush Zone block entities. */
public final class ClipbrushZoneConfiguration {
    public static final String TARGET_CLIPBRUSH_NBT = "TargetClipbrushZone";
    public static final String TARGET_POS_NBT = "ClipbrushZonePos";
    public static final String PORTAL_SHOT_MASK_NBT = "BlockPortalShotMask";
    public static final String PORTAL_PLACEMENT_MASK_NBT = "BlockPortalPlacementMask";
    public static final String PORTAL_GUN_LOCK_MODE_NBT = "ClipbrushPortalGunLockMode";
    public static final String PORTAL_GUN_LOCK_MASK_NBT = "ClipbrushPortalGunLockMask";
    public static final String PORTAL_GUN_UNLOCK_MASK_NBT = "ClipbrushPortalGunUnlockMask";
    public static final int PORTAL_GUN_LOCK_MODE_NONE = 0;
    /** Lock/unlock state follows the player after leaving until another persistent zone changes it. */
    public static final int PORTAL_GUN_LOCK_MODE_PERSISTENT = 1;
    /** Selected shots are locked only while the player physically overlaps the zone. */
    public static final int PORTAL_GUN_LOCK_MODE_INSIDE = 2;
    public static final String SOLID_VOLUME_NBT = "ClipbrushSolidVolume";
    public static final String INVERTED_NBT = "ClipbrushInverted";
    public static final String OFF_NBT = "ClipbrushOff";
    public static final String DARKNESS_NBT = "ClipbrushDarkness";
    public static final String LIGHTING_ENABLED_NBT = "ClipbrushLightingEnabled";
    public static final String LIGHT_LEVEL_NBT = "ClipbrushLightLevel";
    public static final String FORCE_ENABLED_NBT = "ClipbrushForceEnabled";
    public static final String FORCE_STRENGTH_NBT = "ClipbrushForceStrength";
    public static final String FORCE_DIRECTION_NBT = "ClipbrushForceDirection";
    public static final String FORCE_MAX_VELOCITY_NBT = "ClipbrushForceMaxVelocity";
    public static final String FORCE_PLAYERS_NBT = "ClipbrushForcePlayers";
    public static final String FORCE_CUBES_NBT = "ClipbrushForceCubes";
    public static final String FORCE_MOBS_NBT = "ClipbrushForceMobs";
    public static final String FORCE_TEST_ELEMENTS_NBT = "ClipbrushForceTestElements";
    public static final String FORCE_ITEMS_NBT = "ClipbrushForceItems";
    public static final String FORCE_PROJECTILES_NBT = "ClipbrushForceProjectiles";
    public static final String FORCE_VEHICLES_NBT = "ClipbrushForceVehicles";
    public static final String FORCE_MISC_NBT = "ClipbrushForceMiscEntities";
    public static final String AIR_DRAIN_NBT = "ClipbrushAirDrain";
    public static final String REMOVE_AIR_RESISTANCE_NBT = "ClipbrushRemoveAirResistance";
    public static final String GRAVITY_BOUNDARY_MODE_NBT = "ClipbrushGravityBoundaryMode";
    public static final int BOUNDARY_INSIDE = 0;
    public static final int BOUNDARY_KEEP = 1;
    public static final int BOUNDARY_CLEAR = 2;
    public static final String FOG_BOUNDARY_MODE_NBT = "ClipbrushFogBoundaryMode";
    public static final String GRAVITY_DIRECTION_ENABLED_NBT = "ClipbrushGravityDirectionEnabled";
    public static final String GRAVITY_DIRECTION_NBT = "ClipbrushGravityDirection";
    public static final String GRAVITY_STRENGTH_ENABLED_NBT = "ClipbrushGravityStrengthEnabled";
    public static final String GRAVITY_STRENGTH_NBT = "ClipbrushGravityStrength";
    public static final String SMOKE_NBT = "ClipbrushSmoke";
    public static final String SMOKE_COLOR_NBT = "ClipbrushSmokeColor";
    public static final String SMOKE_DENSITY_NBT = "ClipbrushSmokeDensity";
    public static final String SMOKE_VISIBILITY_NBT = "ClipbrushSmokeVisibility";
    public static final String SMOKE_FADE_NBT = "ClipbrushSmokeFade";
    public static final String SMOKE_FADE_MIN_NBT = "ClipbrushSmokeFadeMin";
    public static final String SMOKE_FADE_MAX_NBT = "ClipbrushSmokeFadeMax";
    public static final String SMOKE_FADE_SPEED_MIN_NBT = "ClipbrushSmokeFadeSpeedMin";
    public static final String SMOKE_FADE_SPEED_MAX_NBT = "ClipbrushSmokeFadeSpeedMax";
    public static final String SMOKE_TRANSITION_NBT = "ClipbrushSmokeTransition";
    public static final String SMOKE_FADE_IN_TIME_NBT = "ClipbrushSmokeFadeInTime";
    public static final String SMOKE_FADE_OUT_TIME_NBT = "ClipbrushSmokeFadeOutTime";
    public static final int FORCE_DIRECTION_ALL = 6;
    public static final String PASSAGES_NBT = "Passages";
    public static final int MAX_PASSAGES_PER_TYPE = 8;
    public static final String ENTRANCE_SLOT_COUNT_NBT = "ClipbrushEntranceSlots";
    public static final String EXIT_SLOT_COUNT_NBT = "ClipbrushExitSlots";
    public static final String BOUNDARY_COUNT_NBT = "BoundaryCount";
    public static final String BOUNDARIES_NBT = "BoundarySlots";
    public static final String BOUNDARY_EDIT_INDEX_NBT = "BoundaryEditIndex";
    public static final String PROFILE_NBT = "Profile";
    public static final String FIZZLE_CUBES_NBT = "ClipbrushFizzleCubes";
    public static final String RESET_PORTALS_NBT = "ClipbrushResetPortals";
    public static final String RESET_PORTAL_MASK_NBT = "ClipbrushResetPortalMask";

    public static final String KILL_PLAYERS_NBT = "ClipbrushKillPlayers";
    public static final String KILL_CUBES_NBT = "ClipbrushKillCubes";
    public static final String KILL_MOBS_NBT = "ClipbrushKillMobs";
    public static final String KILL_TEST_ELEMENTS_NBT = "ClipbrushKillTestElements";
    public static final String KILL_ITEMS_NBT = "ClipbrushKillItems";
    public static final String KILL_PROJECTILES_NBT = "ClipbrushKillProjectiles";
    public static final String KILL_VEHICLES_NBT = "ClipbrushKillVehicles";
    public static final String KILL_MISC_NBT = "ClipbrushKillMiscEntities";

    public static final String BLOCK_ITEMS_NBT = "BlockItems";
    public static final String BLOCK_LASERS_NBT = "BlockLasers";
    public static final String BLOCK_PROJECTILES_NBT = "BlockProjectiles";
    public static final String BLOCK_BULLETS_NBT = "BlockBullets";
    public static final String BLOCK_BOATS_NBT = "BlockBoats";
    public static final String BLOCK_MINECARTS_NBT = "BlockMinecarts";
    public static final String BLOCK_ARMOR_STANDS_NBT = "BlockArmorStands";
    public static final String BLOCK_TNT_NBT = "BlockTNT";
    public static final String BLOCK_XP_NBT = "BlockXPOrbs";
    public static final String BLOCK_TURRETS_NBT = "BlockTurrets";
    public static final String BLOCK_ITEM_FRAMES_NBT = "BlockItemFrames";
    public static final String BLOCK_FALLING_BLOCKS_NBT = "BlockFallingBlocks";
    public static final String BLOCK_MISC_NBT = "BlockMiscEntities";

    public static final int PRIMARY_MASK = 1;
    public static final int SECONDARY_MASK = 2;
    public static final int TERTIARY_MASK = 4;
    /** Legacy native PortalMod pair. Kept for save compatibility; use ALL_PORTALS_MASK for "all". */
    public static final int BOTH_MASK = PRIMARY_MASK | SECONDARY_MASK;
    public static final int ALL_PORTALS_MASK = PRIMARY_MASK | SECONDARY_MASK | TERTIARY_MASK;
    public static final int MAX_BOUNDARIES = ClipbrushZoneTileEntity.MAX_BOUNDARIES;

    private ClipbrushZoneConfiguration() {}

    public static int boundaryCount(CompoundNBT data) {
        if (data == null) return 1;
        return Math.max(1, Math.min(MAX_BOUNDARIES, data.contains(BOUNDARY_COUNT_NBT, 3)
                ? data.getInt(BOUNDARY_COUNT_NBT) : 1));
    }

    public static int boundaryEditIndex(CompoundNBT data) {
        int count = boundaryCount(data);
        int index = data != null && data.contains(BOUNDARY_EDIT_INDEX_NBT, 3)
                ? data.getInt(BOUNDARY_EDIT_INDEX_NBT) : 0;
        return Math.max(0, Math.min(count - 1, index));
    }

    public static void setBoundaryEditIndex(CompoundNBT data, int index) {
        if (data == null) return;
        int count = boundaryCount(data);
        data.putInt(BOUNDARY_EDIT_INDEX_NBT, Math.max(0, Math.min(count - 1, index)));
    }

    /** Default settings for a newly-added virtual Clipbrush. */
    public static CompoundNBT defaultBrushProfile() {
        CompoundNBT p = new CompoundNBT();
        p.putBoolean("BlockPlayers", true);
        p.putBoolean("BlockCubes", false);
        p.putBoolean("BlockMobs", false);
        p.putBoolean("BlockOtherEntities", false);
        p.putBoolean(BLOCK_ITEMS_NBT, false); p.putBoolean(BLOCK_LASERS_NBT, false);
        p.putBoolean(BLOCK_PROJECTILES_NBT, false); p.putBoolean(BLOCK_BULLETS_NBT, false);
        p.putBoolean(BLOCK_BOATS_NBT, false); p.putBoolean(BLOCK_MINECARTS_NBT, false);
        p.putBoolean(BLOCK_ARMOR_STANDS_NBT, false); p.putBoolean(BLOCK_TNT_NBT, false);
        p.putBoolean(BLOCK_XP_NBT, false); p.putBoolean(BLOCK_TURRETS_NBT, false);
        p.putBoolean(BLOCK_ITEM_FRAMES_NBT, false); p.putBoolean(BLOCK_FALLING_BLOCKS_NBT, false);
        p.putBoolean(BLOCK_MISC_NBT, false);
        p.putBoolean(INVERTED_NBT, false);
        p.putBoolean(OFF_NBT, false);
        p.putBoolean(DARKNESS_NBT, false);
        p.putBoolean(LIGHTING_ENABLED_NBT, false);
        p.putInt(LIGHT_LEVEL_NBT, 15);
        p.putBoolean(FORCE_ENABLED_NBT, false);
        p.putDouble(FORCE_STRENGTH_NBT, 0.08D);
        p.putInt(FORCE_DIRECTION_NBT, net.minecraft.util.Direction.NORTH.get3DDataValue());
        p.putDouble(FORCE_MAX_VELOCITY_NBT, 10.0D);
        // Preserve the pre-v256 Force behavior by default: Force starts as player-only.
        p.putBoolean(FORCE_PLAYERS_NBT, true);
        p.putBoolean(FORCE_CUBES_NBT, false);
        p.putBoolean(FORCE_MOBS_NBT, false);
        p.putBoolean(FORCE_TEST_ELEMENTS_NBT, false);
        p.putBoolean(FORCE_ITEMS_NBT, false);
        p.putBoolean(FORCE_PROJECTILES_NBT, false);
        p.putBoolean(FORCE_VEHICLES_NBT, false);
        p.putBoolean(FORCE_MISC_NBT, false);
        p.putBoolean(AIR_DRAIN_NBT, false);
        p.putBoolean(REMOVE_AIR_RESISTANCE_NBT, false);
        p.putInt(PORTAL_GUN_LOCK_MODE_NBT, PORTAL_GUN_LOCK_MODE_NONE);
        p.putInt(PORTAL_GUN_LOCK_MASK_NBT, 0);
        p.putInt(PORTAL_GUN_UNLOCK_MASK_NBT, 0);
        p.putInt(GRAVITY_BOUNDARY_MODE_NBT, BOUNDARY_INSIDE);
        p.putBoolean(GRAVITY_DIRECTION_ENABLED_NBT, false);
        p.putInt(GRAVITY_DIRECTION_NBT, net.minecraft.util.Direction.DOWN.get3DDataValue());
        p.putBoolean(GRAVITY_STRENGTH_ENABLED_NBT, false);
        p.putDouble(GRAVITY_STRENGTH_NBT, 1.0D);
        p.putInt(ENTRANCE_SLOT_COUNT_NBT, 0);
        p.putInt(EXIT_SLOT_COUNT_NBT, 0);
        p.putInt(FOG_BOUNDARY_MODE_NBT, BOUNDARY_INSIDE);
        p.putBoolean(SMOKE_NBT, false);
        p.putInt(SMOKE_COLOR_NBT, 0x5C5752);
        p.putDouble(SMOKE_DENSITY_NBT, 35.0D);
        p.putDouble(SMOKE_VISIBILITY_NBT, 0.0D);
        p.putBoolean(SMOKE_FADE_NBT, false);
        p.putDouble(SMOKE_FADE_MIN_NBT, 25.0D);
        p.putDouble(SMOKE_FADE_MAX_NBT, 100.0D);
        p.putDouble(SMOKE_FADE_SPEED_MIN_NBT, 2.0D);
        p.putDouble(SMOKE_FADE_SPEED_MAX_NBT, 5.0D);
        p.putBoolean(SMOKE_TRANSITION_NBT, false);
        p.putDouble(SMOKE_FADE_IN_TIME_NBT, 1.0D);
        p.putDouble(SMOKE_FADE_OUT_TIME_NBT, 1.0D);
        p.putBoolean(FIZZLE_CUBES_NBT, false); p.putInt(RESET_PORTAL_MASK_NBT, 0); p.putBoolean(RESET_PORTALS_NBT, false);
        p.putBoolean(KILL_PLAYERS_NBT, false); p.putBoolean(KILL_CUBES_NBT, false); p.putBoolean(KILL_MOBS_NBT, false);
        p.putBoolean(KILL_TEST_ELEMENTS_NBT, false); p.putBoolean(KILL_ITEMS_NBT, false);
        p.putBoolean(KILL_PROJECTILES_NBT, false); p.putBoolean(KILL_VEHICLES_NBT, false); p.putBoolean(KILL_MISC_NBT, false);
        writePortalMask(p, true, 0); writePortalMask(p, false, 0);
        return p;
    }

    /** Copy the normal single-Clipbrush GUI keys into a self-contained per-brush profile. */
    public static CompoundNBT profileFromRoot(CompoundNBT data) {
        CompoundNBT p = defaultBrushProfile();
        if (data == null) return p;
        String[] bools = {"BlockPlayers","BlockCubes","BlockMobs","BlockOtherEntities",
                BLOCK_ITEMS_NBT,BLOCK_LASERS_NBT,BLOCK_PROJECTILES_NBT,BLOCK_BULLETS_NBT,BLOCK_BOATS_NBT,
                BLOCK_MINECARTS_NBT,BLOCK_ARMOR_STANDS_NBT,BLOCK_TNT_NBT,BLOCK_XP_NBT,BLOCK_TURRETS_NBT,
                BLOCK_ITEM_FRAMES_NBT,BLOCK_FALLING_BLOCKS_NBT,BLOCK_MISC_NBT,FIZZLE_CUBES_NBT,RESET_PORTALS_NBT,
                KILL_PLAYERS_NBT,KILL_CUBES_NBT,KILL_MOBS_NBT,KILL_TEST_ELEMENTS_NBT,KILL_ITEMS_NBT,
                KILL_PROJECTILES_NBT,KILL_VEHICLES_NBT,KILL_MISC_NBT,
                FORCE_PLAYERS_NBT,FORCE_CUBES_NBT,FORCE_MOBS_NBT,FORCE_TEST_ELEMENTS_NBT,
                FORCE_ITEMS_NBT,FORCE_PROJECTILES_NBT,FORCE_VEHICLES_NBT,FORCE_MISC_NBT,
                OFF_NBT,INVERTED_NBT,DARKNESS_NBT,LIGHTING_ENABLED_NBT,FORCE_ENABLED_NBT,AIR_DRAIN_NBT,REMOVE_AIR_RESISTANCE_NBT,GRAVITY_DIRECTION_ENABLED_NBT,GRAVITY_STRENGTH_ENABLED_NBT,SMOKE_NBT,SMOKE_FADE_NBT,SMOKE_TRANSITION_NBT,
                "BlockPortalShotPrimary","BlockPortalShotSecondary","BlockPortalShotTertiary","BlockPortalShots",
                "BlockPortalPlacementPrimary","BlockPortalPlacementSecondary","BlockPortalPlacementTertiary","BlockPortalPlacement"};
        for (String key : bools) if (data.contains(key, 1)) p.putBoolean(key, data.getBoolean(key));
        if (data.contains(LIGHT_LEVEL_NBT,3)) p.putInt(LIGHT_LEVEL_NBT, clampLightLevel(data.getInt(LIGHT_LEVEL_NBT)));
        if (data.contains(ENTRANCE_SLOT_COUNT_NBT,3)) p.putInt(ENTRANCE_SLOT_COUNT_NBT, clampPassageSlots(data.getInt(ENTRANCE_SLOT_COUNT_NBT)));
        if (data.contains(EXIT_SLOT_COUNT_NBT,3)) p.putInt(EXIT_SLOT_COUNT_NBT, clampPassageSlots(data.getInt(EXIT_SLOT_COUNT_NBT)));
        if (data.contains(FORCE_STRENGTH_NBT,6)) p.putDouble(FORCE_STRENGTH_NBT, clampForce(data.getDouble(FORCE_STRENGTH_NBT)));
        else if (data.contains(FORCE_STRENGTH_NBT,5)) p.putDouble(FORCE_STRENGTH_NBT, clampForce(data.getFloat(FORCE_STRENGTH_NBT)));
        if (data.contains(FORCE_DIRECTION_NBT,3)) p.putInt(FORCE_DIRECTION_NBT, sanitizeDirection(data.getInt(FORCE_DIRECTION_NBT)));
        if (data.contains(FORCE_MAX_VELOCITY_NBT,6)) p.putDouble(FORCE_MAX_VELOCITY_NBT, clampMaxVelocity(data.getDouble(FORCE_MAX_VELOCITY_NBT)));
        else if (data.contains(FORCE_MAX_VELOCITY_NBT,5)) p.putDouble(FORCE_MAX_VELOCITY_NBT, clampMaxVelocity(data.getFloat(FORCE_MAX_VELOCITY_NBT)));
        if (data.contains(SMOKE_COLOR_NBT,3)) p.putInt(SMOKE_COLOR_NBT, sanitizeSmokeColor(data.getInt(SMOKE_COLOR_NBT)));
        if (data.contains(SMOKE_DENSITY_NBT,6)) p.putDouble(SMOKE_DENSITY_NBT, clampPercent(data.getDouble(SMOKE_DENSITY_NBT)));
        if (data.contains(SMOKE_VISIBILITY_NBT,6)) p.putDouble(SMOKE_VISIBILITY_NBT, clampPercent(data.getDouble(SMOKE_VISIBILITY_NBT)));
        if (data.contains(SMOKE_FADE_MIN_NBT,6)) p.putDouble(SMOKE_FADE_MIN_NBT, clampPercent(data.getDouble(SMOKE_FADE_MIN_NBT)));
        if (data.contains(SMOKE_FADE_MAX_NBT,6)) p.putDouble(SMOKE_FADE_MAX_NBT, clampPercent(data.getDouble(SMOKE_FADE_MAX_NBT)));
        if (data.contains(SMOKE_FADE_SPEED_MIN_NBT,6)) p.putDouble(SMOKE_FADE_SPEED_MIN_NBT, clampFadeSpeed(data.getDouble(SMOKE_FADE_SPEED_MIN_NBT)));
        if (data.contains(SMOKE_FADE_SPEED_MAX_NBT,6)) p.putDouble(SMOKE_FADE_SPEED_MAX_NBT, clampFadeSpeed(data.getDouble(SMOKE_FADE_SPEED_MAX_NBT)));
        if (data.contains(SMOKE_FADE_IN_TIME_NBT,6)) p.putDouble(SMOKE_FADE_IN_TIME_NBT, clampFadeSpeed(data.getDouble(SMOKE_FADE_IN_TIME_NBT)));
        if (data.contains(SMOKE_FADE_OUT_TIME_NBT,6)) p.putDouble(SMOKE_FADE_OUT_TIME_NBT, clampFadeSpeed(data.getDouble(SMOKE_FADE_OUT_TIME_NBT)));
        if (data.contains(PORTAL_SHOT_MASK_NBT,3)) p.putInt(PORTAL_SHOT_MASK_NBT, sanitizeMask(data.getInt(PORTAL_SHOT_MASK_NBT)));
        if (data.contains(PORTAL_PLACEMENT_MASK_NBT,3)) p.putInt(PORTAL_PLACEMENT_MASK_NBT, sanitizeMask(data.getInt(PORTAL_PLACEMENT_MASK_NBT)));
        if (data.contains(RESET_PORTAL_MASK_NBT,3)) p.putInt(RESET_PORTAL_MASK_NBT, sanitizeMask(data.getInt(RESET_PORTAL_MASK_NBT)));
        if (data.contains(PORTAL_GUN_LOCK_MODE_NBT,3)) p.putInt(PORTAL_GUN_LOCK_MODE_NBT, sanitizePortalGunLockMode(data.getInt(PORTAL_GUN_LOCK_MODE_NBT)));
        if (data.contains(PORTAL_GUN_LOCK_MASK_NBT,3)) p.putInt(PORTAL_GUN_LOCK_MASK_NBT, sanitizeMask(data.getInt(PORTAL_GUN_LOCK_MASK_NBT)));
        if (data.contains(PORTAL_GUN_UNLOCK_MASK_NBT,3)) p.putInt(PORTAL_GUN_UNLOCK_MASK_NBT, sanitizeMask(data.getInt(PORTAL_GUN_UNLOCK_MASK_NBT)) & ~p.getInt(PORTAL_GUN_LOCK_MASK_NBT));
        if (data.contains(GRAVITY_BOUNDARY_MODE_NBT,3)) p.putInt(GRAVITY_BOUNDARY_MODE_NBT, clampBoundaryMode(data.getInt(GRAVITY_BOUNDARY_MODE_NBT)));
        if (data.contains(FOG_BOUNDARY_MODE_NBT,3)) p.putInt(FOG_BOUNDARY_MODE_NBT, clampBoundaryMode(data.getInt(FOG_BOUNDARY_MODE_NBT)));
        if (data.contains(GRAVITY_DIRECTION_NBT,3)) p.putInt(GRAVITY_DIRECTION_NBT, sanitizeGravityDirection(data.getInt(GRAVITY_DIRECTION_NBT)));
        if (data.contains(GRAVITY_STRENGTH_NBT,6)) p.putDouble(GRAVITY_STRENGTH_NBT, clampGravityStrength(data.getDouble(GRAVITY_STRENGTH_NBT)));
        else if (data.contains(GRAVITY_STRENGTH_NBT,5)) p.putDouble(GRAVITY_STRENGTH_NBT, clampGravityStrength(data.getFloat(GRAVITY_STRENGTH_NBT)));
        return p;
    }

    /** Load one numbered brush profile into the unchanged legacy Clipbrush Options screens. */
    public static void applyProfileToRoot(CompoundNBT data, CompoundNBT profile) {
        if (data == null) return;
        CompoundNBT p = profile == null ? defaultBrushProfile() : profile;
        CompoundNBT defaults = defaultBrushProfile();
        String[] bools = {"BlockPlayers","BlockCubes","BlockMobs","BlockOtherEntities",
                BLOCK_ITEMS_NBT,BLOCK_LASERS_NBT,BLOCK_PROJECTILES_NBT,BLOCK_BULLETS_NBT,BLOCK_BOATS_NBT,
                BLOCK_MINECARTS_NBT,BLOCK_ARMOR_STANDS_NBT,BLOCK_TNT_NBT,BLOCK_XP_NBT,BLOCK_TURRETS_NBT,
                BLOCK_ITEM_FRAMES_NBT,BLOCK_FALLING_BLOCKS_NBT,BLOCK_MISC_NBT,FIZZLE_CUBES_NBT,RESET_PORTALS_NBT,
                KILL_PLAYERS_NBT,KILL_CUBES_NBT,KILL_MOBS_NBT,KILL_TEST_ELEMENTS_NBT,KILL_ITEMS_NBT,
                KILL_PROJECTILES_NBT,KILL_VEHICLES_NBT,KILL_MISC_NBT,
                FORCE_PLAYERS_NBT,FORCE_CUBES_NBT,FORCE_MOBS_NBT,FORCE_TEST_ELEMENTS_NBT,
                FORCE_ITEMS_NBT,FORCE_PROJECTILES_NBT,FORCE_VEHICLES_NBT,FORCE_MISC_NBT,
                OFF_NBT,INVERTED_NBT,DARKNESS_NBT,LIGHTING_ENABLED_NBT,FORCE_ENABLED_NBT,AIR_DRAIN_NBT,REMOVE_AIR_RESISTANCE_NBT,GRAVITY_DIRECTION_ENABLED_NBT,GRAVITY_STRENGTH_ENABLED_NBT,SMOKE_NBT,SMOKE_FADE_NBT,SMOKE_TRANSITION_NBT,
                "BlockPortalShotPrimary","BlockPortalShotSecondary","BlockPortalShotTertiary","BlockPortalShots",
                "BlockPortalPlacementPrimary","BlockPortalPlacementSecondary","BlockPortalPlacementTertiary","BlockPortalPlacement"};
        for (String key : bools) data.putBoolean(key, p.contains(key,1) ? p.getBoolean(key) : defaults.getBoolean(key));
        data.putInt(LIGHT_LEVEL_NBT, clampLightLevel(p.contains(LIGHT_LEVEL_NBT,3) ? p.getInt(LIGHT_LEVEL_NBT) : defaults.getInt(LIGHT_LEVEL_NBT)));
        data.putInt(ENTRANCE_SLOT_COUNT_NBT, clampPassageSlots(p.contains(ENTRANCE_SLOT_COUNT_NBT,3) ? p.getInt(ENTRANCE_SLOT_COUNT_NBT) : defaults.getInt(ENTRANCE_SLOT_COUNT_NBT)));
        data.putInt(EXIT_SLOT_COUNT_NBT, clampPassageSlots(p.contains(EXIT_SLOT_COUNT_NBT,3) ? p.getInt(EXIT_SLOT_COUNT_NBT) : defaults.getInt(EXIT_SLOT_COUNT_NBT)));
        data.putDouble(FORCE_STRENGTH_NBT, clampForce(p.contains(FORCE_STRENGTH_NBT,6) ? p.getDouble(FORCE_STRENGTH_NBT) : defaults.getDouble(FORCE_STRENGTH_NBT)));
        data.putInt(FORCE_DIRECTION_NBT, sanitizeDirection(p.contains(FORCE_DIRECTION_NBT,3) ? p.getInt(FORCE_DIRECTION_NBT) : defaults.getInt(FORCE_DIRECTION_NBT)));
        data.putDouble(FORCE_MAX_VELOCITY_NBT, clampMaxVelocity(p.contains(FORCE_MAX_VELOCITY_NBT,6) ? p.getDouble(FORCE_MAX_VELOCITY_NBT) : defaults.getDouble(FORCE_MAX_VELOCITY_NBT)));
        data.putInt(SMOKE_COLOR_NBT, sanitizeSmokeColor(p.contains(SMOKE_COLOR_NBT,3) ? p.getInt(SMOKE_COLOR_NBT) : defaults.getInt(SMOKE_COLOR_NBT)));
        data.putDouble(SMOKE_DENSITY_NBT, clampPercent(p.contains(SMOKE_DENSITY_NBT,6) ? p.getDouble(SMOKE_DENSITY_NBT) : defaults.getDouble(SMOKE_DENSITY_NBT)));
        data.putDouble(SMOKE_VISIBILITY_NBT, clampPercent(p.contains(SMOKE_VISIBILITY_NBT,6) ? p.getDouble(SMOKE_VISIBILITY_NBT) : defaults.getDouble(SMOKE_VISIBILITY_NBT)));
        data.putDouble(SMOKE_FADE_MIN_NBT, clampPercent(p.contains(SMOKE_FADE_MIN_NBT,6) ? p.getDouble(SMOKE_FADE_MIN_NBT) : defaults.getDouble(SMOKE_FADE_MIN_NBT)));
        data.putDouble(SMOKE_FADE_MAX_NBT, clampPercent(p.contains(SMOKE_FADE_MAX_NBT,6) ? p.getDouble(SMOKE_FADE_MAX_NBT) : defaults.getDouble(SMOKE_FADE_MAX_NBT)));
        data.putDouble(SMOKE_FADE_SPEED_MIN_NBT, clampFadeSpeed(p.contains(SMOKE_FADE_SPEED_MIN_NBT,6) ? p.getDouble(SMOKE_FADE_SPEED_MIN_NBT) : defaults.getDouble(SMOKE_FADE_SPEED_MIN_NBT)));
        data.putDouble(SMOKE_FADE_SPEED_MAX_NBT, clampFadeSpeed(p.contains(SMOKE_FADE_SPEED_MAX_NBT,6) ? p.getDouble(SMOKE_FADE_SPEED_MAX_NBT) : defaults.getDouble(SMOKE_FADE_SPEED_MAX_NBT)));
        data.putDouble(SMOKE_FADE_IN_TIME_NBT, clampFadeSpeed(p.contains(SMOKE_FADE_IN_TIME_NBT,6) ? p.getDouble(SMOKE_FADE_IN_TIME_NBT) : defaults.getDouble(SMOKE_FADE_IN_TIME_NBT)));
        data.putDouble(SMOKE_FADE_OUT_TIME_NBT, clampFadeSpeed(p.contains(SMOKE_FADE_OUT_TIME_NBT,6) ? p.getDouble(SMOKE_FADE_OUT_TIME_NBT) : defaults.getDouble(SMOKE_FADE_OUT_TIME_NBT)));
        data.putInt(PORTAL_GUN_LOCK_MODE_NBT, sanitizePortalGunLockMode(p.contains(PORTAL_GUN_LOCK_MODE_NBT,3) ? p.getInt(PORTAL_GUN_LOCK_MODE_NBT) : PORTAL_GUN_LOCK_MODE_NONE));
        int gunLockMask = sanitizeMask(p.contains(PORTAL_GUN_LOCK_MASK_NBT,3) ? p.getInt(PORTAL_GUN_LOCK_MASK_NBT) : 0);
        data.putInt(PORTAL_GUN_LOCK_MASK_NBT, gunLockMask);
        data.putInt(PORTAL_GUN_UNLOCK_MASK_NBT, sanitizeMask(p.contains(PORTAL_GUN_UNLOCK_MASK_NBT,3) ? p.getInt(PORTAL_GUN_UNLOCK_MASK_NBT) : 0) & ~gunLockMask);
        data.putInt(GRAVITY_BOUNDARY_MODE_NBT, clampBoundaryMode(p.getInt(GRAVITY_BOUNDARY_MODE_NBT)));
        data.putInt(FOG_BOUNDARY_MODE_NBT, clampBoundaryMode(p.getInt(FOG_BOUNDARY_MODE_NBT)));
        data.putInt(GRAVITY_DIRECTION_NBT, sanitizeGravityDirection(p.contains(GRAVITY_DIRECTION_NBT,3) ? p.getInt(GRAVITY_DIRECTION_NBT) : net.minecraft.util.Direction.DOWN.get3DDataValue()));
        data.putDouble(GRAVITY_STRENGTH_NBT, clampGravityStrength(p.contains(GRAVITY_STRENGTH_NBT,6) ? p.getDouble(GRAVITY_STRENGTH_NBT) : 1.0D));
        writePortalMask(data, true, readPortalMask(p, true));
        writePortalMask(data, false, readPortalMask(p, false));
        writeResetPortalMask(data, readResetPortalMask(p));
    }

    public static CompoundNBT boundaryProfile(CompoundNBT data, int index) {
        if (data == null || index < 0 || index >= boundaryCount(data)) return defaultBrushProfile();
        ListNBT list = data.getList(BOUNDARIES_NBT, 10);
        if (index < list.size() && list.getCompound(index).contains(PROFILE_NBT,10)) return list.getCompound(index).getCompound(PROFILE_NBT).copy();
        // Stored one controller-wide profile; migrate every existing brush to that behavior.
        return profileFromRoot(data);
    }

    public static void storeRootIntoBoundaryProfile(CompoundNBT data, int index) {
        if (data == null || index < 0 || index >= boundaryCount(data)) return;
        ListNBT list = boundaryList(data);
        list.getCompound(index).put(PROFILE_NBT, profileFromRoot(data));
        data.put(BOUNDARIES_NBT, list);
    }

    public static void loadBoundaryProfileIntoRoot(CompoundNBT data, int index) {
        if (data == null) return;
        setBoundaryEditIndex(data, index);
        applyProfileToRoot(data, boundaryProfile(data, boundaryEditIndex(data)));
        data.putBoolean(SOLID_VOLUME_NBT, boundarySolid(data, boundaryEditIndex(data)));
    }

    public static boolean boundaryHasField(CompoundNBT data, int index) {
        if (data == null || index < 0 || index >= boundaryCount(data)) return false;
        ListNBT list = data.getList(BOUNDARIES_NBT, 10);
        if (index < list.size()) return list.getCompound(index).getBoolean("HasBoundary");
        return index == 0 && data.getBoolean("HasBoundary");
    }

    public static boolean boundarySolid(CompoundNBT data, int index) {
        if (data == null || index < 0 || index >= boundaryCount(data)) return false;
        ListNBT list = data.getList(BOUNDARIES_NBT, 10);
        if (index < list.size()) return list.getCompound(index).getBoolean("SolidVolume");
        return index == 0 && data.getBoolean(SOLID_VOLUME_NBT);
    }

    public static boolean boundaryInverted(CompoundNBT data, int index) {
        if (data == null || index < 0 || index >= boundaryCount(data)) return false;
        return boundaryProfile(data, index).getBoolean(INVERTED_NBT);
    }

    public static int passageCount(CompoundNBT data, int index, ClipbrushPassage.Type type) {
        if (data == null || index < 0 || index >= boundaryCount(data) || type == null) return 0;
        ListNBT slots = data.getList(BOUNDARIES_NBT, 10);
        if (index >= slots.size()) return 0;
        ListNBT passages = slots.getCompound(index).getList(PASSAGES_NBT, 10);
        int count = 0;
        for (int i=0;i<passages.size();i++) {
            ClipbrushPassage p = ClipbrushPassage.load(passages.getCompound(i));
            if (p != null && p.getType() == type) count++;
        }
        return count;
    }
    public static int passageSlotCount(CompoundNBT data, int index, ClipbrushPassage.Type type) {
        if (data == null || index < 0 || index >= boundaryCount(data) || type == null) return 0;
        int actual = passageCount(data, index, type);
        CompoundNBT profile = boundaryProfile(data, index);
        String key = type == ClipbrushPassage.Type.EXIT ? EXIT_SLOT_COUNT_NBT : ENTRANCE_SLOT_COUNT_NBT;
        int reserved = profile.contains(key,3) ? clampPassageSlots(profile.getInt(key)) : 0;
        return Math.max(actual, reserved);
    }

    public static void setPassageSlotCount(CompoundNBT data, int index, ClipbrushPassage.Type type, int requested) {
        if (data == null || index < 0 || index >= boundaryCount(data) || type == null) return;
        int count = Math.max(passageCount(data,index,type), clampPassageSlots(requested));
        String key = type == ClipbrushPassage.Type.EXIT ? EXIT_SLOT_COUNT_NBT : ENTRANCE_SLOT_COUNT_NBT;
        CompoundNBT profile = boundaryProfile(data,index);
        profile.putInt(key,count);
        ListNBT slots = boundaryList(data);
        slots.getCompound(index).put(PROFILE_NBT,profile);
        data.put(BOUNDARIES_NBT,slots);
        if (index == boundaryEditIndex(data)) data.putInt(key,count);
    }

    public static int clampPassageSlots(int value) {
        return Math.max(0, Math.min(MAX_PASSAGES_PER_TYPE, value));
    }

    /** Client-draft mirror of RemoveLastPassagePacket; does not alter profiles. */
    public static boolean removeLastPassage(CompoundNBT data,int index,ClipbrushPassage.Type type) {
        if(data==null||index<0||index>=boundaryCount(data)||type==null)return false;
        ListNBT slots=boundaryList(data);
        if(index>=slots.size())return false;
        CompoundNBT slot=slots.getCompound(index);
        ListNBT passages=slot.getList(PASSAGES_NBT,10);
        for(int i=passages.size()-1;i>=0;i--){
            ClipbrushPassage passage=ClipbrushPassage.load(passages.getCompound(i));
            if(passage!=null&&passage.getType()==type){
                passages.remove(i);slot.put(PASSAGES_NBT,passages);slots.set(index,slot);data.put(BOUNDARIES_NBT,slots);return true;
            }
        }
        return false;
    }

    public static double clampPercent(double value) { return Math.max(0.0D, Math.min(100.0D, value)); }
    public static double clampFadeSpeed(double value) { return Math.max(0.1D, Math.min(60.0D, value)); }
    public static int sanitizeSmokeColor(int rgb) { return rgb & 0xFFFFFF; }

    public static int clampLightLevel(int value) { return Math.max(0, Math.min(15, value)); }
    /** Runtime/NBT sanitization. */
    public static double clampForce(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return 0.0D;
        return Math.max(0.0D, value);
    }
    public static double clampForceGui(double value) {
        return Math.max(0.0D, Math.min(10.0D, clampForce(value)));
    }
    public static int sanitizeDirection(int value) { return Math.max(0, Math.min(FORCE_DIRECTION_ALL, value)); }
    /** Runtime/NBT sanitization. */
    public static double clampMaxVelocity(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return 10.0D;
        return Math.max(0.0D, value);
    }
    public static double clampMaxVelocityGui(double value) {
        return Math.max(0.0D, Math.min(10.0D, clampMaxVelocity(value)));
    }

    private static ListNBT boundaryList(CompoundNBT data) {
        ListNBT old = data == null ? new ListNBT() : data.getList(BOUNDARIES_NBT, 10);
        ListNBT out = new ListNBT();
        int count = boundaryCount(data);
        CompoundNBT migratedShared = profileFromRoot(data);
        for (int i = 0; i < count; i++) {
            boolean existed = i < old.size();
            CompoundNBT entry = existed ? old.getCompound(i).copy() : new CompoundNBT();
            if (i == 0 && !entry.contains("HasBoundary")) entry.putBoolean("HasBoundary", data != null && data.getBoolean("HasBoundary"));
            if (!entry.contains("HasBoundary")) entry.putBoolean("HasBoundary", false);
            if (i == 0 && !entry.contains("SolidVolume")) entry.putBoolean("SolidVolume", data != null && data.getBoolean(SOLID_VOLUME_NBT));
            if (!entry.contains("SolidVolume")) entry.putBoolean("SolidVolume", false);
            if (!entry.contains(PROFILE_NBT,10)) entry.put(PROFILE_NBT, existed ? migratedShared.copy() : defaultBrushProfile());
            out.add(entry);
        }
        return out;
    }

    public static void setBoundaryCount(CompoundNBT data, int requested) {
        if (data == null) return;
        int editIndex = data.contains(BOUNDARY_EDIT_INDEX_NBT, 3) ? data.getInt(BOUNDARY_EDIT_INDEX_NBT) : 0;
        ListNBT old = boundaryList(data);
        int count = Math.max(1, Math.min(MAX_BOUNDARIES, requested));
        ListNBT out = new ListNBT();
        for (int i = 0; i < count; i++) {
            CompoundNBT entry = i < old.size() ? old.getCompound(i).copy() : new CompoundNBT();
            if (!entry.contains("HasBoundary")) entry.putBoolean("HasBoundary", false);
            if (!entry.contains("SolidVolume")) entry.putBoolean("SolidVolume", false);
            if (!entry.contains(PROFILE_NBT,10)) entry.put(PROFILE_NBT, defaultBrushProfile());
            out.add(entry);
        }
        data.putInt(BOUNDARY_COUNT_NBT, count);
        data.put(BOUNDARIES_NBT, out);
        data.putInt(BOUNDARY_EDIT_INDEX_NBT, Math.max(0, Math.min(count - 1, editIndex)));
        boolean any = false;
        for (int i = 0; i < out.size(); i++) any |= out.getCompound(i).getBoolean("HasBoundary");
        data.putBoolean("HasBoundary", any);
        data.putBoolean(SOLID_VOLUME_NBT, out.getCompound(0).getBoolean("SolidVolume"));
    }

    public static void setBoundarySolid(CompoundNBT data, int index, boolean solid) {
        if (data == null || index < 0 || index >= boundaryCount(data)) return;
        ListNBT list = boundaryList(data);
        list.getCompound(index).putBoolean("SolidVolume", solid);
        data.put(BOUNDARIES_NBT, list);
        if (index == 0) data.putBoolean(SOLID_VOLUME_NBT, solid);
    }

    public static int portalMask(boolean primary, boolean secondary) {
        return portalMask(primary, secondary, false);
    }

    public static int portalMask(boolean primary, boolean secondary, boolean tertiary) {
        int mask = 0;
        if (primary) mask |= PRIMARY_MASK;
        if (secondary) mask |= SECONDARY_MASK;
        if (tertiary) mask |= TERTIARY_MASK;
        return mask;
    }

    public static int sanitizeMask(int mask) { return mask & ALL_PORTALS_MASK; }
    public static int sanitizePortalGunLockMode(int mode) {
        return mode == PORTAL_GUN_LOCK_MODE_PERSISTENT || mode == PORTAL_GUN_LOCK_MODE_INSIDE
                ? mode : PORTAL_GUN_LOCK_MODE_NONE;
    }
    public static int clampBoundaryMode(int mode) {
        return mode >= BOUNDARY_INSIDE && mode <= BOUNDARY_CLEAR ? mode : BOUNDARY_INSIDE;
    }

    public static int sanitizeGravityDirection(int value) { return Math.max(0, Math.min(5, value)); }
    /** MysteryMayhem Gravity Mod 3.0.0 IGravityCapability range: 0.0x through 10.0x. */
    public static double clampGravityStrength(double value) {
        if (!Double.isFinite(value)) return 1.0D;
        return Math.max(0.0D, Math.min(10.0D, value));
    }
    public static boolean maskBlocksPrimary(int mask) { return (sanitizeMask(mask) & PRIMARY_MASK) != 0; }
    public static boolean maskBlocksSecondary(int mask) { return (sanitizeMask(mask) & SECONDARY_MASK) != 0; }
    public static boolean maskBlocksTertiary(int mask) { return (sanitizeMask(mask) & TERTIARY_MASK) != 0; }

    public static int readPortalMask(CompoundNBT data, boolean shots) {
        if (data == null) return 0;
        String maskKey = shots ? PORTAL_SHOT_MASK_NBT : PORTAL_PLACEMENT_MASK_NBT;
        if (data.contains(maskKey, 3)) return sanitizeMask(data.getInt(maskKey));
        String primaryKey = shots ? "BlockPortalShotPrimary" : "BlockPortalPlacementPrimary";
        String secondaryKey = shots ? "BlockPortalShotSecondary" : "BlockPortalPlacementSecondary";
        String tertiaryKey = shots ? "BlockPortalShotTertiary" : "BlockPortalPlacementTertiary";
        String aggregateKey = shots ? "BlockPortalShots" : "BlockPortalPlacement";
        boolean fallback = data.getBoolean(aggregateKey);
        boolean primary = data.contains(primaryKey) ? data.getBoolean(primaryKey) : fallback;
        boolean secondary = data.contains(secondaryKey) ? data.getBoolean(secondaryKey) : fallback;
        // Legacy aggregate=true meant "all portals" before Tri-Shot existed, so migrate it to all 3.
        boolean tertiary = data.contains(tertiaryKey) ? data.getBoolean(tertiaryKey) : fallback;
        return portalMask(primary, secondary, tertiary);
    }


    public static int readResetPortalMask(CompoundNBT data) {
        if (data == null) return 0;
        if (data.contains(RESET_PORTAL_MASK_NBT, 3)) return sanitizeMask(data.getInt(RESET_PORTAL_MASK_NBT));
        return data.getBoolean(RESET_PORTALS_NBT) ? ALL_PORTALS_MASK : 0;
    }

    public static void writeResetPortalMask(CompoundNBT data, int mask) {
        if (data == null) return;
        mask = sanitizeMask(mask);
        data.putInt(RESET_PORTAL_MASK_NBT, mask);
        // Legacy aggregate stays true for either selected end so old readers still understand that this Clipbrush has a portal-fizzle effect enabled.
        data.putBoolean(RESET_PORTALS_NBT, mask != 0);
    }

    public static void writePortalMask(CompoundNBT data, boolean shots, int mask) {
        if (data == null) return;
        mask = sanitizeMask(mask);
        boolean primary = maskBlocksPrimary(mask);
        boolean secondary = maskBlocksSecondary(mask);
        boolean tertiary = maskBlocksTertiary(mask);
        String maskKey = shots ? PORTAL_SHOT_MASK_NBT : PORTAL_PLACEMENT_MASK_NBT;
        String primaryKey = shots ? "BlockPortalShotPrimary" : "BlockPortalPlacementPrimary";
        String secondaryKey = shots ? "BlockPortalShotSecondary" : "BlockPortalPlacementSecondary";
        String tertiaryKey = shots ? "BlockPortalShotTertiary" : "BlockPortalPlacementTertiary";
        String aggregateKey = shots ? "BlockPortalShots" : "BlockPortalPlacement";
        data.putInt(maskKey, mask);
        data.putBoolean(primaryKey, primary);
        data.putBoolean(secondaryKey, secondary);
        data.putBoolean(tertiaryKey, tertiary);
        data.putBoolean(aggregateKey, mask == ALL_PORTALS_MASK);
    }

    public static CompoundNBT snapshot(ClipbrushZoneTileEntity zone) {
        if (zone == null) return null;
        CompoundNBT data = new CompoundNBT();
        data.putInt("EntityId", -1);
        data.putBoolean(TARGET_CLIPBRUSH_NBT, true);
        data.putLong(TARGET_POS_NBT, zone.getBlockPos().asLong());
        data.putBoolean("HasBoundary", zone.hasField());
        data.putInt(BOUNDARY_COUNT_NBT, zone.getBoundaryCount());
        ListNBT boundarySlots = new ListNBT();
        for (int i = 0; i < zone.getBoundaryCount(); i++) {
            CompoundNBT boundary = new CompoundNBT();
            boundary.putBoolean("HasBoundary", zone.hasField(i));
            boundary.putBoolean("SolidVolume", zone.isSolidVolume(i));
            boundary.put(PROFILE_NBT, zone.getBoundaryProfile(i));
            boundary.put(PASSAGES_NBT, zone.savePassages(i));
            boundarySlots.add(boundary);
        }
        data.put(BOUNDARIES_NBT, boundarySlots);
        data.putInt(BOUNDARY_EDIT_INDEX_NBT, 0);
        data.putBoolean("BlockPlayers", zone.blocksPlayers());
        data.putBoolean("BlockCubes", zone.blocksCubes());
        data.putBoolean("BlockMobs", zone.blocksMobs());
        data.putBoolean("BlockOtherEntities", zone.blocksAnyLegacyOther());
        data.putBoolean(BLOCK_ITEMS_NBT, zone.blocksItems());
        data.putBoolean(BLOCK_LASERS_NBT, zone.blocksLasers());
        data.putBoolean(BLOCK_PROJECTILES_NBT, zone.blocksProjectiles());
        data.putBoolean(BLOCK_BULLETS_NBT, zone.blocksBullets());
        data.putBoolean(BLOCK_BOATS_NBT, zone.blocksBoats());
        data.putBoolean(BLOCK_MINECARTS_NBT, zone.blocksMinecarts());
        data.putBoolean(BLOCK_ARMOR_STANDS_NBT, zone.blocksArmorStands());
        data.putBoolean(BLOCK_TNT_NBT, zone.blocksTnt());
        data.putBoolean(BLOCK_XP_NBT, zone.blocksXpOrbs());
        data.putBoolean(BLOCK_TURRETS_NBT, zone.blocksTurrets());
        data.putBoolean(BLOCK_ITEM_FRAMES_NBT, zone.blocksItemFrames());
        data.putBoolean(BLOCK_FALLING_BLOCKS_NBT, zone.blocksFallingBlocks());
        data.putBoolean(BLOCK_MISC_NBT, zone.blocksMiscEntities());
        data.putBoolean(SOLID_VOLUME_NBT, zone.isSolidVolume());
        CompoundNBT firstProfile = zone.getBoundaryProfile(0);
        data.putInt(ENTRANCE_SLOT_COUNT_NBT, clampPassageSlots(firstProfile.contains(ENTRANCE_SLOT_COUNT_NBT,3) ? firstProfile.getInt(ENTRANCE_SLOT_COUNT_NBT) : 0));
        data.putInt(EXIT_SLOT_COUNT_NBT, clampPassageSlots(firstProfile.contains(EXIT_SLOT_COUNT_NBT,3) ? firstProfile.getInt(EXIT_SLOT_COUNT_NBT) : 0));
        data.putBoolean(OFF_NBT, firstProfile.getBoolean(OFF_NBT));
        data.putBoolean(INVERTED_NBT, firstProfile.getBoolean(INVERTED_NBT));
        data.putBoolean(DARKNESS_NBT, firstProfile.getBoolean(DARKNESS_NBT));
        data.putBoolean(LIGHTING_ENABLED_NBT, firstProfile.getBoolean(LIGHTING_ENABLED_NBT));
        data.putInt(LIGHT_LEVEL_NBT, clampLightLevel(firstProfile.getInt(LIGHT_LEVEL_NBT)));
        data.putBoolean(FORCE_ENABLED_NBT, firstProfile.getBoolean(FORCE_ENABLED_NBT));
        data.putDouble(FORCE_STRENGTH_NBT, clampForce(firstProfile.getDouble(FORCE_STRENGTH_NBT)));
        data.putInt(FORCE_DIRECTION_NBT, sanitizeDirection(firstProfile.getInt(FORCE_DIRECTION_NBT)));
        data.putDouble(FORCE_MAX_VELOCITY_NBT, clampMaxVelocity(firstProfile.contains(FORCE_MAX_VELOCITY_NBT,6) ? firstProfile.getDouble(FORCE_MAX_VELOCITY_NBT) : 10.0D));
        CompoundNBT forceDefaults = defaultBrushProfile();
        data.putBoolean(FORCE_PLAYERS_NBT, firstProfile.contains(FORCE_PLAYERS_NBT,1) ? firstProfile.getBoolean(FORCE_PLAYERS_NBT) : forceDefaults.getBoolean(FORCE_PLAYERS_NBT));
        data.putBoolean(FORCE_CUBES_NBT, firstProfile.contains(FORCE_CUBES_NBT,1) ? firstProfile.getBoolean(FORCE_CUBES_NBT) : forceDefaults.getBoolean(FORCE_CUBES_NBT));
        data.putBoolean(FORCE_MOBS_NBT, firstProfile.contains(FORCE_MOBS_NBT,1) ? firstProfile.getBoolean(FORCE_MOBS_NBT) : forceDefaults.getBoolean(FORCE_MOBS_NBT));
        data.putBoolean(FORCE_TEST_ELEMENTS_NBT, firstProfile.contains(FORCE_TEST_ELEMENTS_NBT,1) ? firstProfile.getBoolean(FORCE_TEST_ELEMENTS_NBT) : forceDefaults.getBoolean(FORCE_TEST_ELEMENTS_NBT));
        data.putBoolean(FORCE_ITEMS_NBT, firstProfile.contains(FORCE_ITEMS_NBT,1) ? firstProfile.getBoolean(FORCE_ITEMS_NBT) : forceDefaults.getBoolean(FORCE_ITEMS_NBT));
        data.putBoolean(FORCE_PROJECTILES_NBT, firstProfile.contains(FORCE_PROJECTILES_NBT,1) ? firstProfile.getBoolean(FORCE_PROJECTILES_NBT) : forceDefaults.getBoolean(FORCE_PROJECTILES_NBT));
        data.putBoolean(FORCE_VEHICLES_NBT, firstProfile.contains(FORCE_VEHICLES_NBT,1) ? firstProfile.getBoolean(FORCE_VEHICLES_NBT) : forceDefaults.getBoolean(FORCE_VEHICLES_NBT));
        data.putBoolean(FORCE_MISC_NBT, firstProfile.contains(FORCE_MISC_NBT,1) ? firstProfile.getBoolean(FORCE_MISC_NBT) : forceDefaults.getBoolean(FORCE_MISC_NBT));
        data.putBoolean(AIR_DRAIN_NBT, firstProfile.getBoolean(AIR_DRAIN_NBT));
        data.putBoolean(REMOVE_AIR_RESISTANCE_NBT, firstProfile.getBoolean(REMOVE_AIR_RESISTANCE_NBT));
        data.putInt(PORTAL_GUN_LOCK_MODE_NBT, sanitizePortalGunLockMode(firstProfile.getInt(PORTAL_GUN_LOCK_MODE_NBT)));
        int firstGunLockMask = sanitizeMask(firstProfile.getInt(PORTAL_GUN_LOCK_MASK_NBT));
        data.putInt(PORTAL_GUN_LOCK_MASK_NBT, firstGunLockMask);
        data.putInt(PORTAL_GUN_UNLOCK_MASK_NBT, sanitizeMask(firstProfile.getInt(PORTAL_GUN_UNLOCK_MASK_NBT)) & ~firstGunLockMask);
        data.putInt(GRAVITY_BOUNDARY_MODE_NBT, clampBoundaryMode(firstProfile.getInt(GRAVITY_BOUNDARY_MODE_NBT)));
        data.putInt(FOG_BOUNDARY_MODE_NBT, clampBoundaryMode(firstProfile.getInt(FOG_BOUNDARY_MODE_NBT)));
        data.putBoolean(GRAVITY_DIRECTION_ENABLED_NBT, firstProfile.getBoolean(GRAVITY_DIRECTION_ENABLED_NBT));
        data.putInt(GRAVITY_DIRECTION_NBT, sanitizeGravityDirection(firstProfile.getInt(GRAVITY_DIRECTION_NBT)));
        data.putBoolean(GRAVITY_STRENGTH_ENABLED_NBT, firstProfile.getBoolean(GRAVITY_STRENGTH_ENABLED_NBT));
        data.putDouble(GRAVITY_STRENGTH_NBT, clampGravityStrength(firstProfile.getDouble(GRAVITY_STRENGTH_NBT)));
        data.putBoolean(SMOKE_NBT, firstProfile.getBoolean(SMOKE_NBT));
        data.putInt(SMOKE_COLOR_NBT, sanitizeSmokeColor(firstProfile.contains(SMOKE_COLOR_NBT,3) ? firstProfile.getInt(SMOKE_COLOR_NBT) : forceDefaults.getInt(SMOKE_COLOR_NBT)));
        data.putDouble(SMOKE_DENSITY_NBT, clampPercent(firstProfile.contains(SMOKE_DENSITY_NBT,6) ? firstProfile.getDouble(SMOKE_DENSITY_NBT) : forceDefaults.getDouble(SMOKE_DENSITY_NBT)));
        data.putDouble(SMOKE_VISIBILITY_NBT, clampPercent(firstProfile.contains(SMOKE_VISIBILITY_NBT,6) ? firstProfile.getDouble(SMOKE_VISIBILITY_NBT) : forceDefaults.getDouble(SMOKE_VISIBILITY_NBT)));
        data.putBoolean(SMOKE_FADE_NBT, firstProfile.contains(SMOKE_FADE_NBT,1) && firstProfile.getBoolean(SMOKE_FADE_NBT));
        data.putDouble(SMOKE_FADE_MIN_NBT, clampPercent(firstProfile.contains(SMOKE_FADE_MIN_NBT,6) ? firstProfile.getDouble(SMOKE_FADE_MIN_NBT) : forceDefaults.getDouble(SMOKE_FADE_MIN_NBT)));
        data.putDouble(SMOKE_FADE_MAX_NBT, clampPercent(firstProfile.contains(SMOKE_FADE_MAX_NBT,6) ? firstProfile.getDouble(SMOKE_FADE_MAX_NBT) : forceDefaults.getDouble(SMOKE_FADE_MAX_NBT)));
        data.putDouble(SMOKE_FADE_SPEED_MIN_NBT, clampFadeSpeed(firstProfile.contains(SMOKE_FADE_SPEED_MIN_NBT,6) ? firstProfile.getDouble(SMOKE_FADE_SPEED_MIN_NBT) : forceDefaults.getDouble(SMOKE_FADE_SPEED_MIN_NBT)));
        data.putDouble(SMOKE_FADE_SPEED_MAX_NBT, clampFadeSpeed(firstProfile.contains(SMOKE_FADE_SPEED_MAX_NBT,6) ? firstProfile.getDouble(SMOKE_FADE_SPEED_MAX_NBT) : forceDefaults.getDouble(SMOKE_FADE_SPEED_MAX_NBT)));
        data.putBoolean(SMOKE_TRANSITION_NBT, firstProfile.contains(SMOKE_TRANSITION_NBT,1) && firstProfile.getBoolean(SMOKE_TRANSITION_NBT));
        data.putDouble(SMOKE_FADE_IN_TIME_NBT, clampFadeSpeed(firstProfile.contains(SMOKE_FADE_IN_TIME_NBT,6) ? firstProfile.getDouble(SMOKE_FADE_IN_TIME_NBT) : forceDefaults.getDouble(SMOKE_FADE_IN_TIME_NBT)));
        data.putDouble(SMOKE_FADE_OUT_TIME_NBT, clampFadeSpeed(firstProfile.contains(SMOKE_FADE_OUT_TIME_NBT,6) ? firstProfile.getDouble(SMOKE_FADE_OUT_TIME_NBT) : forceDefaults.getDouble(SMOKE_FADE_OUT_TIME_NBT)));
        data.putBoolean(FIZZLE_CUBES_NBT, zone.fizzlesBlockedCubes());
        writeResetPortalMask(data, zone.getResetPortalMask());
        data.putBoolean(KILL_PLAYERS_NBT, zone.killsPlayers());
        data.putBoolean(KILL_CUBES_NBT, zone.killsCubes());
        data.putBoolean(KILL_MOBS_NBT, zone.killsMobs());
        data.putBoolean(KILL_TEST_ELEMENTS_NBT, zone.killsTestElements());
        data.putBoolean(KILL_ITEMS_NBT, zone.killsItems());
        data.putBoolean(KILL_PROJECTILES_NBT, zone.killsProjectiles());
        data.putBoolean(KILL_VEHICLES_NBT, zone.killsVehicles());
        data.putBoolean(KILL_MISC_NBT, zone.killsMiscEntities());
        writePortalMask(data, true, portalMask(zone.blocksPrimaryPortalShots(), zone.blocksSecondaryPortalShots(), zone.blocksTertiaryPortalShots()));
        writePortalMask(data, false, portalMask(zone.blocksPrimaryPortalPlacement(), zone.blocksSecondaryPortalPlacement(), zone.blocksTertiaryPortalPlacement()));
        return data;
    }

    public static void applyHammer(ClipbrushZoneTileEntity zone, CompoundNBT data) {
        if (zone == null || data == null) return;
        int count = boundaryCount(data);
        zone.setBoundaryCount(count);
        for (int i = 0; i < count; i++) {
            zone.setBoundarySolidVolume(i, boundarySolid(data, i));
            zone.setBoundaryProfile(i, boundaryProfile(data, i));
        }
    }

}
