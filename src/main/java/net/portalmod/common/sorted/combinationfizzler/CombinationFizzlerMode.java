package net.portalmod.common.sorted.combinationfizzler;

import net.glacier.init.ItemInit;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.IStringSerializable;
import net.minecraftforge.registries.ForgeRegistries;

public enum CombinationFizzlerMode implements IStringSerializable {
    NONE("none", "None"),
    BASE_PORTALMOD_FIZZLER("base_portalmod_fizzler", "Fizzler"),
    FIZZLE_PROOF_CUBE("fizzle_proof_cube_fizzler", "Fizzle Proof Cube Fizzler"),
    COMPRESSED_SMOKE("compressed_smoke_field", "Compressed Smoke Field"),
    FORCE_DEFLECTION("force_deflection_field", "Force Deflection Field"),
    MATTER_INQUISITION("matter_inquisition_field", "Matter Inquisition Field"),
    PHYSICS_REPULSION("physics_repulsion_field", "Physics Repulsion Field"),
    CLOSED_SOLID("closed_solid_field", "Closed Solid Field"),
    COPY_CUBE_RESET("copy_cube_reset", "Copy Cube Reset"),
    DEATH_FIZZLER("death_fizzler", "Death Fizzler"),
    DARK_FIZZLER("dark_fizzler", "Dark Fizzler"),
    LASER_FIELD("laser_field", "Laser Field"),
    LIGHT_DISRUPTION_FIELD("light_disruption_field", "Light Disruption Field"),
    REFRACTIVE_SMOKESCREEN_FIELD("refractive_smokescreen_field", "Refractive Smokescreen Field"),
    MORALITY_SENSOR("morality_sensitivity_sensor", "Mortality Sensitive Sensor");

    private final String id;
    private final String displayName;

    CombinationFizzlerMode(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String getId() {
        return id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isConfigured() {
        return this != NONE;
    }

    public static CombinationFizzlerMode byId(String id) {
        if (id == null) return NONE;
        // Keep the historic serialized id for existing worlds, but accept the corrected name too.
        if ("mortality_sensitive_sensor".equals(id)) return MORALITY_SENSOR;
        for (CombinationFizzlerMode mode : values()) {
            if (mode.id.equals(id)) return mode;
        }
        return NONE;
    }

    public static CombinationFizzlerMode fromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return NONE;
        Item item = stack.getItem();

        if (item == ItemInit.FIZZLE_PROOF_CUBE_FIZZLER_EMITTER.get()) return FIZZLE_PROOF_CUBE;
        if (item == ItemInit.COMPRESSED_SMOKE_FIELD_EMITTER.get()) return COMPRESSED_SMOKE;
        if (item == ItemInit.FORCE_DEFLECTION_FIELD_EMITTER.get()) return FORCE_DEFLECTION;
        if (item == ItemInit.MATTER_INQUISITION_FIELD_EMITTER.get()) return MATTER_INQUISITION;
        if (item == ItemInit.PHYSICS_REPULSION_FIELD_EMITTER.get()) return PHYSICS_REPULSION;
        if (item == ItemInit.CLOSED_SOLID_FIELD_EMITTER.get()) return CLOSED_SOLID;
        if (item == ItemInit.COPY_CUBE_RESET_EMITTER.get()) return COPY_CUBE_RESET;
        if (item == ItemInit.DEATH_FIZZLER_EMITTER.get()) return DEATH_FIZZLER;
        if (item == ItemInit.DARK_FIZZLER_EMITTER.get()) return DARK_FIZZLER;
        if (item == ItemInit.LASER_FIELD_EMITTER.get()) return LASER_FIELD;
        if (item == ItemInit.LIGHT_DISRUPTION_FIELD_EMITTER.get()) return LIGHT_DISRUPTION_FIELD;
        if (item == ItemInit.REFRACTIVE_SMOKESCREEN_FIELD_EMITTER.get()) return REFRACTIVE_SMOKESCREEN_FIELD;
        if (item == ItemInit.MORALITY_SENSOR_EMITTER.get()) return MORALITY_SENSOR;

        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null) return NONE;
        String path = id.getPath();

        // PortalMod's base/vanilla fizzler emitter is its own combo mode.
        if (id.getNamespace().equals("portalmod") && (path.equals("fizzler_emitter") || path.equals("fizzler"))) return BASE_PORTALMOD_FIZZLER;
        if (path.equals("fizzler_emitter") || path.equals("base_fizzler_emitter") || path.equals("portalmod_fizzler_emitter")) return BASE_PORTALMOD_FIZZLER;

        if (path.contains("fizzle_proof_cube_fizzler")) return FIZZLE_PROOF_CUBE;
        if (path.contains("compressed_smoke_field")) return COMPRESSED_SMOKE;
        if (path.contains("force_deflection_field")) return FORCE_DEFLECTION;
        if (path.contains("matter_inquisition_field")) return MATTER_INQUISITION;
        if (path.contains("physics_repulsion_field")) return PHYSICS_REPULSION;
        if (path.contains("closed_solid_field")) return CLOSED_SOLID;
        if (path.contains("copy_cube_reset")) return COPY_CUBE_RESET;
        if (path.contains("death_fizzler")) return DEATH_FIZZLER;
        if (path.contains("dark_fizzler")) return DARK_FIZZLER;
        if (path.contains("laser_field")) return LASER_FIELD;
        if (path.contains("light_disruption_field")) return LIGHT_DISRUPTION_FIELD;
        if (path.contains("refractive_smokescreen_field")) return REFRACTIVE_SMOKESCREEN_FIELD;
        if (path.contains("mortality_sensitive_sensor") || path.contains("morality_sensitivity_sensor") || path.contains("morality_sensor")) return MORALITY_SENSOR;

        return NONE;
    }
}
