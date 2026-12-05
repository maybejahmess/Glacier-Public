package net.glacier;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

/** Glacier settings. */
public final class GlacierConfig {
    public static final ForgeConfigSpec CLIENT_SPEC;
    public static final ForgeConfigSpec COMMON_SPEC;

    public static final ForgeConfigSpec.BooleanValue COMBINE_CREATIVE_TABS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_LASER_SPARK_PARTICLES;
    public static final ForgeConfigSpec.BooleanValue HIDE_FIZZLER_MODE_ICONS_ON_INDICATORS;
    public static final ForgeConfigSpec.BooleanValue DISABLE_SCREEN_SHAKE;
    public static final ForgeConfigSpec.BooleanValue DISABLE_CUBE_SCREEN_SHAKE;
    public static final ForgeConfigSpec.BooleanValue DISABLE_SCREEN_FLASH;
    public static final ForgeConfigSpec.DoubleValue ORBIT_CUBE_ORIENTATION_X_DEGREES;
    public static final ForgeConfigSpec.DoubleValue ORBIT_CUBE_ORIENTATION_Y_DEGREES;
    public static final ForgeConfigSpec.DoubleValue ORBIT_CUBE_ORIENTATION_Z_DEGREES;
    public static final ForgeConfigSpec.BooleanValue DYED_TAB_HIDE_NON_WHITE_FIZZLERS;
    public static final ForgeConfigSpec.BooleanValue DYED_TAB_HIDE_NON_WHITE_REFLECTIVE_GLASS;
    public static final ForgeConfigSpec.BooleanValue DYED_TAB_HIDE_NON_WHITE_CUBES;
    public static final ForgeConfigSpec.BooleanValue DYED_TAB_HIDE_NON_WHITE_GLASS_CUBES;
    public static final ForgeConfigSpec.BooleanValue DYED_TAB_HIDE_NON_WHITE_LASERS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> LASER_PASS_THROUGH_WHITELIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> LASER_PASS_THROUGH_BLACKLIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> WATER_CUBE_PASS_THROUGH_WHITELIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> WATER_CUBE_PASS_THROUGH_BLACKLIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> LASER_REFLECTING_WHITELIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> LASER_REFLECTING_BLACKLIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> LASER_SOLID_WHITELIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> LASER_SOLID_BLACKLIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GRAVITY_CHANGE_IMMUNITY_WHITELIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GRAVITY_CHANGE_IMMUNITY_BLACKLIST;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GLASS_CUBE_SOFT_SURFACE_WHITELIST;
    public static final ForgeConfigSpec.BooleanValue ENABLE_MODEL_BASED_CUBE_COLLISIONS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_PORTALMOD_CUBE_DROP_FIXES;
    public static final ForgeConfigSpec.IntValue SCHRODINGER_MAX_LINKED_CUBES;
    public static final ForgeConfigSpec.BooleanValue ENABLE_TURRET_VOICELINES;
    public static final ForgeConfigSpec.BooleanValue ENABLE_HYPERFLUID_REDIRECTION_GRAVITY;

    private static final boolean STARTUP_COMBINE_CREATIVE_TABS = readStartupCombineCreativeTabs();
    private static final boolean STARTUP_DISABLE_SCREEN_SHAKE = readClientBoolean("disableScreenshake", false);
    private static final boolean STARTUP_DISABLE_CUBE_SCREEN_SHAKE = readClientBoolean("disableCubeScreenshake", false);
    private static final boolean STARTUP_DISABLE_SCREEN_FLASH = readClientBoolean("disableScreenFlash", false);
    private static final boolean STARTUP_HIDE_FIZZLER_MODE_ICONS = readClientBoolean("hideFizzlerModeIconsOnIndicators", false);
    private static final boolean STARTUP_ENABLE_LASER_SPARK_PARTICLES = readClientBoolean("enableLaserSparkParticles", true);
    private static final double STARTUP_ORBIT_CUBE_ORIENTATION_X = clamp(readClientDouble("orientationXDegrees", 26.73D), -180.0D, 180.0D);
    private static final double STARTUP_ORBIT_CUBE_ORIENTATION_Y = clamp(readClientDouble("orientationYDegrees", 0.0D), -180.0D, 180.0D);
    private static final double STARTUP_ORBIT_CUBE_ORIENTATION_Z = clamp(readClientDouble("orientationZDegrees", 0.0D), -180.0D, 180.0D);

    static {
        ForgeConfigSpec.Builder clientBuilder = new ForgeConfigSpec.Builder();

        clientBuilder.push("creative_tabs");
        COMBINE_CREATIVE_TABS = clientBuilder
                .comment("When true, Glacier Cubes and Glacier Fizzlers tabs are not created. All Glacier items are shown in the main Glacier creative tab. Requires restart because Minecraft 1.16 creative tabs are built at startup.")
                .define("combineCreativeTabs", STARTUP_COMBINE_CREATIVE_TABS);
        clientBuilder.pop();

        clientBuilder.push("dyed_tab_clutter");
        DYED_TAB_HIDE_NON_WHITE_FIZZLERS = clientBuilder
                .comment("When true, the Glacier Dyed creative tab hides non-white dyed fizzlers. The white fizzler remains visible as the dyeable starter item.")
                .define("hideNonWhiteDyedFizzlers", false);
        DYED_TAB_HIDE_NON_WHITE_REFLECTIVE_GLASS = clientBuilder
                .comment("When true, the Glacier Dyed creative tab hides non-white dyed reflective glass blocks/panes. White reflective glass/panes remain visible as dyeable starter items.")
                .define("hideNonWhiteDyedReflectiveGlass", false);
        DYED_TAB_HIDE_NON_WHITE_CUBES = clientBuilder
                .comment("When true, the Glacier Dyed creative tab hides non-white dyed storage cubes. The white cube remains visible as the dyeable starter item.")
                .define("hideNonWhiteDyedCubes", false);
        DYED_TAB_HIDE_NON_WHITE_GLASS_CUBES = clientBuilder
                .comment("When true, the Glacier Dyed creative tab hides non-white dyed glass cubes. The white glass cube remains visible as the dyeable starter item.")
                .define("hideNonWhiteDyedGlassCubes", false);
        DYED_TAB_HIDE_NON_WHITE_LASERS = clientBuilder
                .comment("When true, the Glacier Dyed creative tab hides non-white dyed laser hardware. The white laser hardware set remains visible as dyeable starter items.")
                .define("hideNonWhiteDyedLasers", false);
        clientBuilder.pop();

        clientBuilder.push("visuals");
        DISABLE_SCREEN_SHAKE = clientBuilder
                .comment(
                        "When true, disables /glacier screenshake command effects for this player.",
                        "Cube impact screenshake is controlled separately by disableCubeScreenshake.",
                        "This is a local visual accessibility setting and does not affect other targeted players."
                )
                .define("disableScreenshake", STARTUP_DISABLE_SCREEN_SHAKE);
        DISABLE_CUBE_SCREEN_SHAKE = clientBuilder
                .comment(
                        "When true, disables heavy Cube impact screenshake for this player, including the 3.0x Cube slam effect.",
                        "Command-driven /glacier screenshake remains controlled separately by disableScreenshake.",
                        "This affects only the local camera and does not change Cube damage, sound, particles, physics, or other players."
                )
                .define("disableCubeScreenshake", STARTUP_DISABLE_CUBE_SCREEN_SHAKE);
        DISABLE_SCREEN_FLASH = clientBuilder
                .comment(
                        "When true, disables Glacier screen-flash effects for this player.",
                        "This blocks /glacier fade <targeter> flash ... while leaving normal fade and smooth in/out transitions available.",
                        "This is a local visual accessibility setting and does not affect other targeted players."
                )
                .define("disableScreenFlash", STARTUP_DISABLE_SCREEN_FLASH);
        HIDE_FIZZLER_MODE_ICONS_ON_INDICATORS = clientBuilder
                .comment(
                        "When true, client rendering hides the selected fizzler/field item icon from Dual Input Indicators and Secondary Input Indicators, including their linked variants.",
                        "The indicator face, activation state, block state, mode logic, and the actual fizzler item textures remain unchanged.",
                        "Default false keeps the item icons visible. This can be changed client-side without affecting a server or other players."
                )
                .define("hideFizzlerModeIconsOnIndicators", STARTUP_HIDE_FIZZLER_MODE_ICONS);
        ENABLE_LASER_SPARK_PARTICLES = clientBuilder
                .comment("When true, Thermal Discouragement Beams spawn client-side firework-style spark particles when they hit surfaces. Set false to disable the laser spark particles for performance or visual preference.")
                .define("enableLaserSparkParticles", STARTUP_ENABLE_LASER_SPARK_PARTICLES);
        ORBIT_CUBE_ORIENTATION_X_DEGREES = clientBuilder
                .comment(
                        "Client-side Orbit Cube model orientation around its local X axis, in degrees.",
                        "Default 26.73 matches Saturn's axial tilt. Range -180 to 180.",
                        "The body and ring continue rotating together after this orientation is applied."
                )
                .defineInRange("orientationXDegrees", STARTUP_ORBIT_CUBE_ORIENTATION_X, -180.0D, 180.0D);
        ORBIT_CUBE_ORIENTATION_Y_DEGREES = clientBuilder
                .comment(
                        "Client-side Orbit Cube model orientation around its local Y axis, in degrees.",
                        "Default 0 keeps the current presentation. Range -180 to 180."
                )
                .defineInRange("orientationYDegrees", STARTUP_ORBIT_CUBE_ORIENTATION_Y, -180.0D, 180.0D);
        ORBIT_CUBE_ORIENTATION_Z_DEGREES = clientBuilder
                .comment(
                        "Client-side Orbit Cube model orientation around its local Z axis, in degrees.",
                        "Default 0 keeps the current presentation. Range -180 to 180."
                )
                .defineInRange("orientationZDegrees", STARTUP_ORBIT_CUBE_ORIENTATION_Z, -180.0D, 180.0D);
        clientBuilder.pop();

        CLIENT_SPEC = clientBuilder.build();

        ForgeConfigSpec.Builder commonBuilder = new ForgeConfigSpec.Builder();

        commonBuilder.push("schrodingers_cube");
        SCHRODINGER_MAX_LINKED_CUBES = commonBuilder
                .comment(
                        "Maximum number of loaded Schrödinger's Cubes that can participate in one channel/network.",
                        "Default is 20. Minimum is 2. Maximum is 100.",
                        "No-channel cubes and one-cube channels still behave like normal Redirection Cubes."
                )
                .defineInRange("maxLinkedCubes", 20, 2, 100);
        commonBuilder.pop();

        // Laser continuation cap is no longer exposed in config.

        commonBuilder.push("cube_model_collisions");
        ENABLE_MODEL_BASED_CUBE_COLLISIONS = commonBuilder
                .comment(
                        "When true, Glacier replaces PortalMod's broad cube entity boxes with collision derived from the visible rotated cube model.",
                        "This applies to players and cubes in every Gravity Mod direction and scales with Resize Cubes, varied-size cubes, and Copy Cube disguises.",
                        "Default true enables the model-based collision system.",
                        "Set false to restore PortalMod/Gravity Mod's original axis-aligned entity-box collision for compatibility or troubleshooting. This is a common/server gameplay setting."
                )
                .define("enableModelBasedCollisions", true);
        commonBuilder.pop();

        commonBuilder.push("portalmod_cube_fixes");
        ENABLE_PORTALMOD_CUBE_DROP_FIXES = commonBuilder
                .comment(
                        "When true, Glacier fixes PortalMod cube drop/release bugs.",
                        "Fixed behavior removes PortalMod's random horizontal cube drop kick and prevents cubes from turning left/right while they are only falling/settling after being dropped.",
                        "Default true = fixed behavior.",
                        "Set false to restore old/unfixed PortalMod behavior for testing or compatibility."
                )
                .define("enableCubeDropFixes", true);
        commonBuilder.pop();

        commonBuilder.push("turrets");
        ENABLE_TURRET_VOICELINES = commonBuilder
                .comment(
                        "When true, Glacier turrets play Portal-style reaction voice lines for target acquisition, target loss, pickup, portal launch, disable, and laser contact.",
                        "Set false to silence the added voice lines while keeping turret gameplay interactions active."
                )
                .define("enableTurretVoicelines", true);
        commonBuilder.pop();

        commonBuilder.push("hyperfluid_laser");
        ENABLE_HYPERFLUID_REDIRECTION_GRAVITY = commonBuilder
                .comment(
                        "When true, a Thermal Hyperfluid Redirection Cube changes the redirected beam's gravity direction to match that cube's Gravity Mod orientation.",
                        "When false, redirected Hyperfluid beams always keep normal world-down gravity while still redirecting normally.",
                        "Default false disables the gravity-direction redirection behavior."
                )
                .define("enableRedirectionCubeGravityDirection", false);
        commonBuilder.pop();

        commonBuilder.push("laser_pass_through");
        LASER_PASS_THROUGH_WHITELIST = commonBuilder
                .comment(
                        "Extra blocks Thermal Discouragement Beams should pass through.",
                        "Entries can be exact ids like minecraft:glass, namespace wildcards like portalmod:*, or path wildcards like *force_deflection_field*.",
                        "Built-in pass-through still includes vanilla glass/stained glass/panes, barriers, chains, iron bars, Portal mesh/frame pieces, Force Deflection Fields, and Physics Repulsion Fields unless blacklisted.",
                        "Glass is pass-through by default and is no longer reflective by default."
                )
                .defineList("whitelist",
                        Arrays.asList(
                                "*force_deflection_field*",
                                "*physics_repulsion_field*"
                        ),
                        value -> value instanceof String && !((String) value).trim().isEmpty());

        LASER_PASS_THROUGH_BLACKLIST = commonBuilder
                .comment(
                        "Blocks Thermal Discouragement Beams must NOT pass through.",
                        "Blacklist wins over whitelist and built-in defaults.",
                        "Use exact ids or wildcards, same format as whitelist.",
                        "Default includes apertureprops:* because Slanted Portals has merged into ApertureProps, and its helper/collision blocks must not become generic laser-passable blocks. apertureprops:testing_window is a built-in pass-through exception.",
                        "Existing configs that still contain slantedportals:* are treated as an ApertureProps namespace alias for migration."
                )
                .defineList("blacklist",
                        Arrays.asList("apertureprops:*"),
                        value -> value instanceof String && !((String) value).trim().isEmpty());
        commonBuilder.pop();

        commonBuilder.push("water_cube_pass_through");
        WATER_CUBE_PASS_THROUGH_WHITELIST = commonBuilder
                .comment(
                        "Extra blocks Water Cubes should pass through as though the block's collision were not present for that Water Cube.",
                        "Entries can be exact ids like minecraft:iron_bars, namespace wildcards like portalmod:*, or wildcard patterns like *mesh*.",
                        "Datapacks can add blocks to glacier:water_cube_pass_through, glacier:water_cube_pass_through_whitelist, or glacier:water_cube_pass_through/whitelist.",
                        "The bundled glacier:water_cube_pass_through tag contains PortalMod frames/mesh pieces by default."
                )
                .defineList("whitelist",
                        Arrays.asList(),
                        value -> value instanceof String && !((String) value).trim().isEmpty());

        WATER_CUBE_PASS_THROUGH_BLACKLIST = commonBuilder
                .comment(
                        "Blocks Water Cubes must NOT pass through.",
                        "Blacklist wins over config whitelist and datapack pass-through tags.",
                        "Datapack blacklist tags are glacier:water_cube_pass_through_blacklist and glacier:water_cube_pass_through/blacklist."
                )
                .defineList("blacklist",
                        Arrays.asList(),
                        value -> value instanceof String && !((String) value).trim().isEmpty());
        commonBuilder.pop();

        commonBuilder.push("laser_solid");
        LASER_SOLID_WHITELIST = commonBuilder
                .comment(
                        "Blocks that should behave as solid laser blockers even if their normal Minecraft collision shape is empty or non-solid.",
                        "Use this for non-solid blocks that should still stop Thermal Discouragement Beams.",
                        "Entries can be exact ids like minecraft:tall_grass, namespace wildcards like modid:*, or path wildcards like *shield*.",
                        "Datapack whitelist tags are glacier:laser_solid_whitelist and glacier:laser_solid/whitelist.",
                        "Laser-solid is checked before pass-through, so a block listed here blocks unless it is laser-solid blacklisted."
                )
                .defineList("whitelist",
                        Arrays.asList(),
                        value -> value instanceof String && !((String) value).trim().isEmpty());

        LASER_SOLID_BLACKLIST = commonBuilder
                .comment(
                        "Blocks that must NOT be forced laser-solid.",
                        "Laser-solid blacklist wins over laser-solid whitelist and datapack solid tags.",
                        "Datapack blacklist tags are glacier:laser_solid_blacklist and glacier:laser_solid/blacklist."
                )
                .defineList("blacklist",
                        Arrays.asList(),
                        value -> value instanceof String && !((String) value).trim().isEmpty());
        commonBuilder.pop();

        commonBuilder.push("laser_reflecting");
        LASER_REFLECTING_WHITELIST = commonBuilder
                .comment(
                        "Blocks that should reflect Thermal Discouragement Beams like mirrors.",
                        "Entries can be exact ids like minecraft:glass, namespace wildcards like modid:*, or path wildcards like *mirror*.",
                        "Datapack whitelist tags are glacier:laser_reflecting_whitelist and glacier:laser_reflecting/whitelist.",
                        "Reflecting is checked before pass-through.",
                        "Vanilla glass is pass-through by default, not reflective.",
                        "If Vanilla Backport is loaded, cavesandcliffs:tinted_glass reflects by default unless reflecting-blacklisted."
                )
                .defineList("whitelist",
                        Arrays.asList(),
                        value -> value instanceof String && !((String) value).trim().isEmpty());

        LASER_REFLECTING_BLACKLIST = commonBuilder
                .comment(
                        "Blocks that must NOT reflect Thermal Discouragement Beams.",
                        "Reflecting blacklist wins over reflecting whitelist, datapack reflecting tags, and the default Vanilla Backport tinted glass reflection.",
                        "Datapack blacklist tags are glacier:laser_reflecting_blacklist and glacier:laser_reflecting/blacklist."
                )
                .defineList("blacklist",
                        Arrays.asList(),
                        value -> value instanceof String && !((String) value).trim().isEmpty());
        commonBuilder.pop();

        commonBuilder.push("glass_cube_soft_surface");
        GLASS_CUBE_SOFT_SURFACE_WHITELIST = commonBuilder
                .comment(
                        "Blocks Glass Cubes can safely land on without shattering.",
                        "Entries can be exact ids like minecraft:white_wool, namespace wildcards like minecraft:*, or path wildcards like *_carpet.",
                        "Built-in soft defaults include all vanilla wool blocks, carpets, hay blocks, slime blocks, honey blocks, and blocks whose path contains repulsion_gel or physics_repulsion_field. Two-block-deep water catches Glass Cubes through special landing logic.",
                        "Datapack whitelist tags are glacier:glass_cube_soft_surface, glacier:glass_cube_soft_surface_whitelist, and glacier:glass_cube_soft_surface/whitelist."
                )
                .defineList("whitelist",
                        Arrays.asList(
                                "*_wool",
                                "*_carpet",
                                "minecraft:hay_block",
                                "minecraft:slime_block",
                                "minecraft:honey_block",
                                "*repulsion_gel*",
                                "*physics_repulsion_field*"
                        ),
                        value -> value instanceof String && !((String) value).trim().isEmpty());

        commonBuilder.pop();

        commonBuilder.push("gravity_change_immunity");
        GRAVITY_CHANGE_IMMUNITY_WHITELIST = commonBuilder
                .comment(
                        "Blocks Gravity Changing Cubes must NOT pull toward / must ignore as gravity targets.",
                        "This is the immunity list: blocks listed here are skipped as gravity-direction targets.",
                        "Entries can be exact ids like minecraft:glass, namespace wildcards like modid:*, or path wildcards like *frame*.",
                        "Datapack whitelist tags are glacier:gravity_change_immunity, glacier:gravity_change_immunity_whitelist, and glacier:gravity_change_immunity/whitelist."
                )
                .defineList("whitelist",
                        Arrays.asList(),
                        value -> value instanceof String && !((String) value).trim().isEmpty());

        GRAVITY_CHANGE_IMMUNITY_BLACKLIST = commonBuilder
                .comment(
                        "Blocks Gravity Changing Cubes ARE allowed to pull toward / choose as gravity targets.",
                        "Use this to opt a block back in as a valid pull surface, even if it is listed by gravity-change-immunity whitelist/datapack tags or ignored by built-in PortalMod frame/platform rules.",
                        "Datapack blacklist tags are glacier:gravity_change_immunity_blacklist and glacier:gravity_change_immunity/blacklist."
                )
                .defineList("blacklist",
                        Arrays.asList(),
                        value -> value instanceof String && !((String) value).trim().isEmpty());

        COMMON_SPEC = commonBuilder.build();
    }

    private GlacierConfig() {
    }

    public static boolean combineCreativeTabs() {
        return COMBINE_CREATIVE_TABS.get();
    }

    public static boolean combineCreativeTabsAtStartup() {
        return STARTUP_COMBINE_CREATIVE_TABS;
    }

    public static boolean laserSparkParticlesEnabled() {
        return ENABLE_LASER_SPARK_PARTICLES.get();
    }

    public static float orbitCubeOrientationXRadians() {
        return (float)Math.toRadians(ORBIT_CUBE_ORIENTATION_X_DEGREES.get());
    }

    public static float orbitCubeOrientationYRadians() {
        return (float)Math.toRadians(ORBIT_CUBE_ORIENTATION_Y_DEGREES.get());
    }

    public static float orbitCubeOrientationZRadians() {
        return (float)Math.toRadians(ORBIT_CUBE_ORIENTATION_Z_DEGREES.get());
    }

    public static boolean hyperfluidRedirectionGravityEnabled() {
        return ENABLE_HYPERFLUID_REDIRECTION_GRAVITY.get();
    }

    public static boolean hideNonWhiteDyedFizzlers() {
        return DYED_TAB_HIDE_NON_WHITE_FIZZLERS.get();
    }

    public static boolean hideNonWhiteDyedReflectiveGlass() {
        return DYED_TAB_HIDE_NON_WHITE_REFLECTIVE_GLASS.get();
    }

    public static boolean hideNonWhiteDyedCubes() {
        return DYED_TAB_HIDE_NON_WHITE_CUBES.get();
    }

    public static boolean hideNonWhiteDyedGlassCubes() {
        return DYED_TAB_HIDE_NON_WHITE_GLASS_CUBES.get();
    }

    public static boolean hideNonWhiteDyedLasers() {
        return DYED_TAB_HIDE_NON_WHITE_LASERS.get();
    }

    public static boolean modelBasedCubeCollisionsEnabled() {
        try {
            return ENABLE_MODEL_BASED_CUBE_COLLISIONS.get();
        } catch (IllegalStateException ignored) {
            // Collision classes can be initialized before Forge has attached the common config during early startup.
            return true;
        }
    }

    public static boolean portalModCubeDropFixesEnabled() {
        return ENABLE_PORTALMOD_CUBE_DROP_FIXES.get();
    }

    public static int schrodingerMaxLinkedCubes() {
        return SCHRODINGER_MAX_LINKED_CUBES.get();
    }

    public static boolean turretVoicelinesEnabled() {
        return ENABLE_TURRET_VOICELINES.get();
    }

    public static boolean isLaserPassThroughBlacklisted(ResourceLocation id) {
        List<? extends String> patterns = LASER_PASS_THROUGH_BLACKLIST.get();
        if (matchesAny(id, patterns)) {
            return true;
        }

        /* Migration: Slanted Portals was merged into ApertureProps and its registry namespace changed from slantedportals to apertureprops. */
        if (id != null && "apertureprops".equalsIgnoreCase(id.getNamespace())) {
            return matchesAny(new ResourceLocation("slantedportals", id.getPath()), patterns);
        }

        return false;
    }

    public static boolean isLaserPassThroughWhitelisted(ResourceLocation id) {
        return matchesAny(id, LASER_PASS_THROUGH_WHITELIST.get());
    }

    public static boolean isWaterCubePassThroughBlacklisted(ResourceLocation id) {
        return matchesAny(id, WATER_CUBE_PASS_THROUGH_BLACKLIST.get());
    }

    public static boolean isWaterCubePassThroughWhitelisted(ResourceLocation id) {
        return matchesAny(id, WATER_CUBE_PASS_THROUGH_WHITELIST.get());
    }

    public static boolean isLaserReflectingBlacklisted(ResourceLocation id) {
        return matchesAny(id, LASER_REFLECTING_BLACKLIST.get());
    }

    public static boolean isLaserReflectingWhitelisted(ResourceLocation id) {
        return matchesAny(id, LASER_REFLECTING_WHITELIST.get());
    }

    public static boolean isLaserSolidBlacklisted(ResourceLocation id) {
        return matchesAny(id, LASER_SOLID_BLACKLIST.get());
    }

    public static boolean isLaserSolidWhitelisted(ResourceLocation id) {
        return matchesAny(id, LASER_SOLID_WHITELIST.get());
    }

    public static boolean isGravityChangeImmunityBlacklisted(ResourceLocation id) {
        return matchesAny(id, GRAVITY_CHANGE_IMMUNITY_BLACKLIST.get());
    }

    public static boolean isGlassCubeSoftSurfaceWhitelisted(ResourceLocation id) {
        return matchesAny(id, GLASS_CUBE_SOFT_SURFACE_WHITELIST.get());
    }

    public static boolean isGravityChangeImmunityWhitelisted(ResourceLocation id) {
        return matchesAny(id, GRAVITY_CHANGE_IMMUNITY_WHITELIST.get());
    }

    private static boolean matchesAny(ResourceLocation id, List<? extends String> patterns) {
        if (id == null || patterns == null) {
            return false;
        }

        String full = id.toString().toLowerCase(Locale.ROOT);
        String namespace = id.getNamespace().toLowerCase(Locale.ROOT);
        String path = id.getPath().toLowerCase(Locale.ROOT);

        for (String raw : patterns) {
            if (raw == null) continue;
            String pattern = raw.trim().toLowerCase(Locale.ROOT);
            if (pattern.isEmpty()) continue;

            if (pattern.equals(full)) {
                return true;
            }

            if (pattern.endsWith(":*") && namespace.equals(pattern.substring(0, pattern.length() - 2))) {
                return true;
            }

            if (pattern.startsWith("*") && pattern.endsWith("*") && pattern.length() > 2) {
                String needle = pattern.substring(1, pattern.length() - 1);
                if (full.contains(needle) || path.contains(needle)) {
                    return true;
                }
            } else if (pattern.startsWith("*") && pattern.length() > 1) {
                String needle = pattern.substring(1);
                if (full.endsWith(needle) || path.endsWith(needle)) {
                    return true;
                }
            } else if (pattern.endsWith("*") && pattern.length() > 1) {
                String needle = pattern.substring(0, pattern.length() - 1);
                if (full.startsWith(needle) || path.startsWith(needle)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean readStartupCombineCreativeTabs() {
        return readClientBoolean("combineCreativeTabs", false);
    }

    private static boolean readClientBoolean(String key, boolean fallback) {
        String value = readClientValue(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static double readClientDouble(String key, double fallback) {
        String value = readClientValue(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String readClientValue(String key) {
        Path configPath = Paths.get("config", "glacier-client.toml");
        if (!Files.exists(configPath)) {
            return null;
        }

        try {
            for (String rawLine : Files.readAllLines(configPath, StandardCharsets.UTF_8)) {
                String line = rawLine.trim();
                if (!line.startsWith(key)) {
                    continue;
                }
                String[] parts = line.split("=", 2);
                if (parts.length == 2 && key.equals(parts[0].trim())) {
                    return parts[1].trim();
                }
            }
        } catch (IOException ignored) {
            return null;
        }

        return null;
    }
}
