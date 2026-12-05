package net.glacier.collision;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.glacier.GlacierConfig;
import net.glacier.compat.GravityModCompat;
import net.minecraft.entity.Entity;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.faithplate.Flingable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Supplies one shared server-safe Storage Cube collision profile to every PortalMod Cube subclass. */
public final class ModelCubeCollisionProfiles {
    public static final String ORIGINAL_COLLISION_NBT = "GlacierUseOriginalCubeCollision";

    private static final Gson GSON = new Gson();
    private static final ModelCubeCollisionProfile STANDARD_PROFILE = loadRequired(
            "/data/glacier/cube_collision_profiles/portal_cube.json"
    );
    /** Faith Plates need only a short legacy-clearance window, not legacy collision for the entire flight. */
    private static final Map<Cube, Integer> FAITH_PLATE_LEGACY_UNTIL_TICK =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final int FAITH_PLATE_CLEARANCE_TICKS = 3;

    private ModelCubeCollisionProfiles() {}

    public static boolean usesModelCollision(Entity entity) {
        return entity instanceof Cube && getProfile((Cube)entity) != null;
    }

    public static ModelCubeCollisionProfile getProfile(Cube cube) {
        if (cube == null
                || !GlacierConfig.modelBasedCubeCollisionsEnabled()
                || usesOriginalCollision(cube)) {
            return null;
        }

        // Glacier's own movement solver is still DOWN-gravity only.  The newer Gravity Mod
        // cube-physics build supplies a full rigid-body orientation/OBB, so those cubes may keep
        // Glacier's model profile for player/contact/raycast work while Gravity Mod owns their
        // actual movement.  Older non-DOWN Gravity Mod cubes retain the legacy fallback.
        if (GravityModCompat.isNonDownGravity(cube)
                && !GravityModCompat.isCubePhysicsControlling(cube)) {
            return null;
        }

        if (isPortalModBallisticFlight(cube)) {
            Integer faithPlateGraceUntil = FAITH_PLATE_LEGACY_UNTIL_TICK.get(cube);
            if (faithPlateGraceUntil == null) {
                // Preserve the established PortalMod/portal-flight compatibility path. Only a
                // confirmed Faith Plate launch is allowed to wake MBC while Flingable remains set.
                return null;
            }
            if (cube.tickCount <= faithPlateGraceUntil) {
                return null;
            }
        } else {
            FAITH_PLATE_LEGACY_UNTIL_TICK.remove(cube);
        }

        return STANDARD_PROFILE;
    }

    /** Arms only the few ticks needed for the launched model to clear the physical Faith Plate. */
    public static void beginFaithPlateLaunch(Cube cube) {
        if (cube == null) return;
        FAITH_PLATE_LEGACY_UNTIL_TICK.put(cube, cube.tickCount + FAITH_PLATE_CLEARANCE_TICKS);
    }

    /** PortalMod marks faith-plate and portal-launched LivingEntities as Flingable before their first movement tick and keeps that state. */
    private static boolean isPortalModBallisticFlight(Cube cube) {
        return cube instanceof Flingable && ((Flingable)cube).isFlinging();
    }

    public static boolean usesOriginalCollision(Cube cube) {
        // Emergency/manual compatibility opt-out.
        return cube.getPersistentData().getBoolean(ORIGINAL_COLLISION_NBT);
    }

    private static ModelCubeCollisionProfile loadRequired(String path) {
        ModelCubeCollisionProfile profile = loadOptional(path);
        return profile == null ? createSafeFallback() : profile;
    }

    private static ModelCubeCollisionProfile loadOptional(String path) {
        try (InputStream stream = ModelCubeCollisionProfiles.class.getResourceAsStream(path)) {
            if (stream == null) {
                return null;
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonObject root = GSON.fromJson(reader, JsonObject.class);
                if (root == null) {
                    return null;
                }

                double width = getDouble(root, "model_width_pixels", 13.0D);
                double height = getDouble(root, "model_height_pixels", 13.0D);
                double baseEntityWidth = getDouble(root, "base_entity_width", 0.8D);
                double baseEntityHeight = getDouble(root, "base_entity_height", 0.8D);
                double pixelsPerBlock = getDouble(root, "pixels_per_block", 16.0D);
                JsonArray array = root.getAsJsonArray("boxes");
                if (array == null || array.size() == 0) {
                    return null;
                }

                List<ModelCubeCollisionProfile.LocalBox> boxes = new ArrayList<>();
                for (JsonElement element : array) {
                    if (!element.isJsonObject()) {
                        continue;
                    }
                    JsonObject box = element.getAsJsonObject();
                    double[] from = readVector(box.getAsJsonArray("from"));
                    double[] to = readVector(box.getAsJsonArray("to"));
                    if (from == null || to == null) {
                        continue;
                    }
                    boxes.add(new ModelCubeCollisionProfile.LocalBox(
                            from[0], from[1], from[2],
                            to[0], to[1], to[2]
                    ));
                }

                return boxes.isEmpty()
                        ? null
                        : new ModelCubeCollisionProfile(
                                width,
                                height,
                                baseEntityWidth,
                                baseEntityHeight,
                                pixelsPerBlock,
                                boxes
                        );
            }
        } catch (Exception ignored) {
            return null;
        }
    }

    private static double getDouble(JsonObject root, String key, double fallback) {
        JsonElement value = root.get(key);
        return value != null && value.isJsonPrimitive()
                ? value.getAsDouble()
                : fallback;
    }

    private static double[] readVector(JsonArray array) {
        if (array == null || array.size() != 3) {
            return null;
        }
        return new double[] {
                array.get(0).getAsDouble(),
                array.get(1).getAsDouble(),
                array.get(2).getAsDouble()
        };
    }

    private static ModelCubeCollisionProfile createSafeFallback() {
        List<ModelCubeCollisionProfile.LocalBox> boxes = Collections.singletonList(
                new ModelCubeCollisionProfile.LocalBox(
                        -6.5D, -6.5D, -6.5D,
                        6.5D, 6.5D, 6.5D
                )
        );
        return new ModelCubeCollisionProfile(
                13.0D,
                13.0D,
                0.8D,
                0.8D,
                16.0D,
                boxes
        );
    }
}
