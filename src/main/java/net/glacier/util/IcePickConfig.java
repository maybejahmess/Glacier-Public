package net.glacier.util;

import net.glacier.common.CubePhysicalProperties;
import net.glacier.compat.GravityModCompat;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.monster.SlimeEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.StringNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;
import net.portalmod.common.sorted.cube.glacier.AscensionCube;
import net.portalmod.common.sorted.cube.glacier.BunnyCube;
import net.portalmod.common.sorted.cube.glacier.HoppingCube;
import net.portalmod.common.sorted.cube.glacier.GlassCube;
import net.portalmod.common.sorted.cube.glacier.ReflectiveGlassCube;
import net.portalmod.common.sorted.cube.glacier.SpaceCube;
import net.portalmod.common.sorted.cube.glacier.SchrodingersCube;
import net.portalmod.common.sorted.turret.TurretEntity;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Persistent and synchronized configuration used by the Ice Pick and Hammer. */
public final class IcePickConfig {
    public static final int LIVING = 1;
    public static final int STEALTH = 1 << 1;
    public static final int FRIENDLY = 1 << 2;
    public static final int PEACEFUL = 1 << 3;
    public static final int DEACTIVATED = 1 << 4;

    // Cube-only Disable/Ignore and Cube Options bits.
    public static final int IGNORE_BUTTONS = 1 << 5;
    public static final int IGNORE_LASERS = 1 << 6;
    public static final int IGNORE_FIZZLERS = 1 << 7;
    public static final int IGNORE_FAITH_PLATES = 1 << 8;
    public static final int IGNORE_GELS = 1 << 9;
    public static final int FREEZE = 1 << 10;
    public static final int ZERO_GRAVITY = 1 << 11;
    public static final int FUNCTIONALITY_DISABLED = 1 << 12;
    public static final int IGNORE_SENSOR = 1 << 13;
    public static final int IGNORE_GOO = 1 << 14;
    public static final int SHATTER_PROOF = 1 << 15;
    public static final int BUOYANT_WATER = 1 << 16;
    public static final int BUOYANT_GOO = 1 << 17;
    public static final int BUOYANT_LAVA = 1 << 18;
    public static final int IGNORE_COPY_RESET = 1 << 19;
    public static final int SHATTERABLE = 1 << 20;
    /** Base PortalMod Storage/Companion Cube-only visual option shown under Disable. */
    public static final int DISABLED_TEXTURE = 1 << 21;
    public static final int REPULSION = 1 << 22;
    public static final int FRICTIONLESS = 1 << 23;
    public static final int ORBITABLE = 1 << 24;
    public static final int BUOYANT_MASK = BUOYANT_WATER | BUOYANT_GOO | BUOYANT_LAVA;
    public static final int IGNORE_MASK = IGNORE_BUTTONS | IGNORE_LASERS
            | IGNORE_FIZZLERS | IGNORE_FAITH_PLATES | IGNORE_GELS
            | IGNORE_SENSOR | IGNORE_GOO | IGNORE_COPY_RESET;
    public static final int CUBE_FLAGS_MASK = LIVING | FREEZE | ZERO_GRAVITY
            | FUNCTIONALITY_DISABLED | SHATTER_PROOF | SHATTERABLE | DISABLED_TEXTURE
            | REPULSION | FRICTIONLESS | ORBITABLE | BUOYANT_MASK | IGNORE_MASK;

    public static final String FLAGS_NBT = "GlacierIcePickFlags";
    public static final String IGNORE_SCHEMA_NBT = "GlacierIcePickIgnoreSchema";
    public static final int IGNORE_SCHEMA_VERSION = 5;
    private static final String PROFILE_DEFAULTS_NBT = "GlacierIcePickProfileDefaults";
    private static final String ZERO_GRAVITY_ORIGINAL_NBT = "GlacierIcePickZeroGravityOriginal";
    private static final String ZERO_GRAVITY_ORIGINAL_STORED_NBT = "GlacierIcePickZeroGravityOriginalStored";
    private static final String ZERO_GRAVITY_ORIGINAL_GRAVITY_STRENGTH_NBT =
            "GlacierIcePickZeroGravityOriginalGravityStrength";
    private static final String ZERO_GRAVITY_ORIGINAL_GRAVITY_STRENGTH_STORED_NBT =
            "GlacierIcePickZeroGravityOriginalGravityStrengthStored";
    public static final String FRIENDS_NBT = "GlacierTurretFriends";
    public static final String FRIEND_NAME_NBT = "Name";
    public static final String FRIEND_UUID_NBT = "Uuid";

    private IcePickConfig() {
    }

    public static boolean isSupported(Entity entity) {
        return entity instanceof DisabledCubeState && (entity instanceof Cube || entity instanceof TurretEntity);
    }

    private static DisabledCubeState state(Entity entity) {
        return isSupported(entity) ? (DisabledCubeState)entity : null;
    }

    public static int flags(Entity entity) {
        DisabledCubeState state = state(entity);
        return state == null ? 0 : state.glacier$getIcePickFlags();
    }

    public static void setFlags(Entity entity, int flags) {
        DisabledCubeState state = state(entity);
        if (state == null) return;

        // Reset Emitter Ignore is a Copy-Cube-only capability.
        if (!(entity instanceof CopyCubeBase)) {
            flags &= ~IGNORE_COPY_RESET;
        }

        // Ascension Cubes permanently own Gravity Mod UP gravity; Zero Gravity cannot override that native profile.
        if (entity instanceof AscensionCube) {
            flags &= ~ZERO_GRAVITY;
        }

        // Real Glass-family cubes already shatter natively, so their inverse control is Shatter-Proof.
        if (isGlassCube(entity)) {
            flags &= ~SHATTERABLE;
        } else if (entity instanceof Cube) {
            flags &= ~SHATTER_PROOF;
        }

        // The supplied gray entity textures belong only to PortalMod's base Storage Cube and Companion Cube.
        if (!isDisabledTextureCapable(entity)) {
            flags &= ~DISABLED_TEXTURE;
        }

        // Freeze owns a fixed transform while Zero Gravity owns free inertial movement.
        if ((flags & FREEZE) != 0 && (flags & ZERO_GRAVITY) != 0) {
            flags &= ~ZERO_GRAVITY;
        }

        int previous = state.glacier$getIcePickFlags();
        boolean previousZeroGravity = (previous & ZERO_GRAVITY) != 0
                && (previous & FUNCTIONALITY_DISABLED) == 0;
        boolean nextZeroGravity = (flags & ZERO_GRAVITY) != 0
                && (flags & FUNCTIONALITY_DISABLED) == 0;
        state.glacier$setIcePickFlags(flags);
        if (entity instanceof Cube && previousZeroGravity != nextZeroGravity) {
            updateZeroGravityState(entity, nextZeroGravity);
        }
    }

    public static boolean flag(Entity entity, int flag) {
        return (flags(entity) & flag) != 0;
    }

    /** True only for PortalMod's two base cubes that received disabled entity artwork. */
    public static boolean isDisabledTextureCapable(Entity entity) {
        if (!(entity instanceof Cube) || entity.getType() == null) return false;
        if (entity.getType() == net.portalmod.core.init.EntityInit.STORAGE_CUBE.get()
                || entity.getType() == net.portalmod.core.init.EntityInit.COMPANION_CUBE.get()) {
            return true;
        }

        // Compatibility jars can register PortalMod's base visual Cube under their own namespace
        // while still using the stock Storage/Companion renderer. Match the exact base registry
        // path as a fallback; dirty/special families have different paths and remain excluded.
        net.minecraft.util.ResourceLocation id = entity.getType().getRegistryName();
        if (id == null) return false;
        return "storage_cube".equals(id.getPath()) || "companion_cube".equals(id.getPath());
    }

    /** The gray entity skin is controlled directly by the synchronized Disabled Texture flag. */
    public static boolean usesDisabledTexture(Entity entity) {
        // setFlags() already strips DISABLED_TEXTURE from unsupported entity types, so the synced
        // flag is authoritative on the render side. This visual option is intentionally independent
        // from the separate full Disabled/lockdown and Functionality Disabled controls.
        return entity instanceof Cube && flag(entity, DISABLED_TEXTURE);
    }

    public static void setFlag(Entity entity, int flag, boolean enabled) {
        int flags = flags(entity);
        flags = enabled ? flags | flag : flags & ~flag;
        setFlags(entity, resolveConflicts(flags, flag, enabled));
    }

    /** Newest enabled option wins; incompatible older options are cleared. */
    public static int resolveConflicts(int flags, int changedFlag, boolean enabled) {
        if (!enabled) return flags;

        if (changedFlag == STEALTH) {
            flags &= ~DEACTIVATED;
        } else if (changedFlag == FRIENDLY) {
            flags &= ~(PEACEFUL | DEACTIVATED);
        } else if (changedFlag == PEACEFUL) {
            flags &= ~(FRIENDLY | DEACTIVATED);
        } else if (changedFlag == DEACTIVATED) {
            flags &= ~(STEALTH | FRIENDLY | PEACEFUL);
        } else if (changedFlag == FREEZE) {
            flags &= ~ZERO_GRAVITY;
        } else if (changedFlag == ZERO_GRAVITY) {
            flags &= ~FREEZE;
        }
        return flags;
    }

    public static boolean isLiving(Entity entity) { return flag(entity, LIVING); }
    public static boolean isStealth(Entity entity) { return flag(entity, STEALTH); }
    public static boolean isFriendly(Entity entity) { return flag(entity, FRIENDLY); }
    public static boolean isPeaceful(Entity entity) { return flag(entity, PEACEFUL); }
    public static boolean isDeactivated(Entity entity) { return flag(entity, DEACTIVATED); }
    public static boolean isFrozen(Entity entity) { return entity instanceof Cube && flag(entity, FREEZE); }
    /** Effective zero gravity; Functionality disables both native and Ice-Pick zero gravity. */
    public static boolean isZeroGravity(Entity entity) {
        return entity instanceof Cube
                && !(entity instanceof AscensionCube)
                && flag(entity, ZERO_GRAVITY)
                && !isFunctionalityDisabled(entity);
    }
    public static boolean isFunctionalityDisabled(Entity entity) {
        return entity instanceof Cube && flag(entity, FUNCTIONALITY_DISABLED);
    }
    public static boolean isRepulsion(Entity entity) {
        return entity instanceof Cube && flag(entity, REPULSION) && !isFunctionalityDisabled(entity);
    }
    public static boolean isFrictionless(Entity entity) {
        return entity instanceof Cube
                && (flag(entity, FRICTIONLESS) || entity.getPersistentData().getBoolean("GlacierPropulsionGelFrictionless"))
                && !isFunctionalityDisabled(entity);
    }
    public static boolean isOrbitable(Entity entity) {
        return entity instanceof Cube && flag(entity, ORBITABLE) && !isFunctionalityDisabled(entity);
    }
    public static boolean ignores(Entity entity, int ignoreFlag) {
        return entity instanceof Cube && (ignoreFlag & IGNORE_MASK) != 0 && flag(entity, ignoreFlag);
    }

    public static boolean hasAnyIgnoredTestElement(Entity entity) {
        return entity instanceof Cube && (flags(entity) & IGNORE_MASK) != 0;
    }

    /** Disabled Cubes and Cubes explicitly ignoring Buttons do not press them. */
    public static boolean ignoresButtons(Entity entity) {
        return entity instanceof Cube
                && (CubeLockdown.isDisabledElement(entity) || ignores(entity, IGNORE_BUTTONS));
    }

    /** Disabled Cubes and Cubes explicitly ignoring Lasers do not block or react to them. */
    public static boolean ignoresLasers(Entity entity) {
        return entity instanceof Cube
                && (CubeLockdown.isDisabledElement(entity) || ignores(entity, IGNORE_LASERS));
    }

    public static boolean ignoresFizzlers(Entity entity) {
        return entity instanceof Cube
                && (CubeLockdown.isDisabledElement(entity) || ignores(entity, IGNORE_FIZZLERS));
    }

    public static boolean ignoresFaithPlates(Entity entity) {
        return entity instanceof Cube
                && (CubeLockdown.isDisabledElement(entity) || ignores(entity, IGNORE_FAITH_PLATES));
    }

    public static boolean ignoresGels(Entity entity) {
        return entity instanceof Cube
                && (CubeLockdown.isDisabledElement(entity) || ignores(entity, IGNORE_GELS));
    }

    public static boolean ignoresSensors(Entity entity) {
        return entity instanceof Cube
                && (CubeLockdown.isDisabledElement(entity) || ignores(entity, IGNORE_SENSOR));
    }

    public static boolean ignoresGoo(Entity entity) {
        return entity instanceof Cube
                && (CubeLockdown.isDisabledElement(entity) || ignores(entity, IGNORE_GOO));
    }

    /** Copy Reset fields fizzle tagged Copy Cubes instead of restoring their base profile. */
    public static boolean ignoresCopyReset(Entity entity) {
        return entity instanceof CopyCubeBase && ignores(entity, IGNORE_COPY_RESET);
    }

    public static boolean isGlassCube(Entity entity) {
        return entity instanceof GlassCube || entity instanceof ReflectiveGlassCube;
    }

    public static boolean isShatterProof(Entity entity) {
        return isGlassCube(entity) && flag(entity, SHATTER_PROOF);
    }

    /** Non-glass Cubes can opt into the same hard-impact shatter behavior as Glass Cube. */
    public static boolean isShatterable(Entity entity) {
        return entity instanceof Cube && !isGlassCube(entity) && flag(entity, SHATTERABLE);
    }

    public static boolean isBuoyant(Entity entity) {
        // Buoyancy is an explicit physical property, not a native Cube ability.
        return entity instanceof Cube && (flags(entity) & BUOYANT_MASK) != 0;
    }

    public static boolean floatsOnWater(Entity entity) { return flag(entity, BUOYANT_WATER); }
    public static boolean floatsOnGoo(Entity entity) { return flag(entity, BUOYANT_GOO); }
    public static boolean floatsOnLava(Entity entity) { return flag(entity, BUOYANT_LAVA); }

    public static CompoundNBT snapshot(Entity entity) {
        ensureNativeProfileDefaults(entity);
        CompoundNBT nbt = new CompoundNBT();
        nbt.putInt("EntityId", entity.getId());
        nbt.putBoolean("Cube", entity instanceof Cube);
        nbt.putBoolean("Turret", entity instanceof TurretEntity);
        nbt.putBoolean("ChannelCapable", isChannelCapable(entity));
        nbt.putBoolean("GlassCube", isGlassCube(entity));
        nbt.putBoolean("DisabledTextureCapable", isDisabledTextureCapable(entity));
        nbt.putBoolean("CopyCube", entity instanceof CopyCubeBase);
        nbt.putBoolean("Disabled", CubeLockdown.isDisabledElement(entity));
        nbt.putBoolean("Ungrabbable", CubeLockdown.isUngrabbableElement(entity));
        nbt.putBoolean("NoCollide", CubeLockdown.hasNoEntityCollision(entity));
        nbt.putInt("Flags", flags(entity));
        if (entity instanceof Cube) {
            Cube cube = (Cube)entity;
            nbt.putDouble("Weight", CubePhysicalProperties.getWeight(cube));
            nbt.putDouble("DefaultWeight", CubePhysicalProperties.getDefaultWeight(cube));
            nbt.putBoolean("WeightOverridden", CubePhysicalProperties.hasWeightOverride(cube));
            CohesionGelConfig.addSnapshot(cube, nbt);
        }
        nbt.putString("Name", entity.hasCustomName() && entity.getCustomName() != null
                ? entity.getCustomName().getString() : "");
        nbt.putString("Channel", getChannel(entity));
        CubeTimerConfig.addSnapshot(entity, nbt);
        RedirectionCubeConfig.addSnapshot(entity, nbt);
        ListNBT friends = new ListNBT();
        for (String name : friendNames(entity)) friends.add(StringNBT.valueOf(name));
        nbt.put("Friends", friends);
        return nbt;
    }

    /** Projects an Ice Pick GUI snapshot directly into a Cube Dropper spawn template. */
    public static void writeDropperSnapshotToEntityNbt(CompoundNBT entityNbt, CompoundNBT snapshot) {
        if (entityNbt == null || snapshot == null) return;

        boolean disabled = snapshot.getBoolean("Disabled");
        boolean ungrabbable = snapshot.getBoolean("Ungrabbable");
        boolean noCollide = snapshot.getBoolean("NoCollide");
        int flags = snapshot.getInt("Flags") & CUBE_FLAGS_MASK & ~FREEZE;
        if ((flags & LIVING) != 0) {
            disabled = false;
            noCollide = false;
        }

        writeBooleanNbt(entityNbt, CubeLockdown.DISABLED_NBT, disabled);
        writeBooleanNbt(entityNbt, CubeLockdown.UNGRABBABLE_NBT, ungrabbable);
        writeBooleanNbt(entityNbt, CubeLockdown.COLLISION_DISABLED_NBT, noCollide);
        entityNbt.putInt(FLAGS_NBT, flags);
        entityNbt.putInt(IGNORE_SCHEMA_NBT, IGNORE_SCHEMA_VERSION);
        entityNbt.putBoolean(PROFILE_DEFAULTS_NBT, true);

        if (snapshot.contains("Weight", 99) && snapshot.getBoolean("WeightOverridden")) {
            double weight = Math.max(CubePhysicalProperties.MIN_WEIGHT,
                    Math.min(CubePhysicalProperties.MAX_WEIGHT, snapshot.getDouble("Weight")));
            entityNbt.putDouble(CubePhysicalProperties.WEIGHT_NBT_KEY, weight);
        } else {
            entityNbt.remove(CubePhysicalProperties.WEIGHT_NBT_KEY);
        }
        CohesionGelConfig.writeSnapshotToEntityNbt(entityNbt, snapshot);

        String name = snapshot.getString("Name").trim();
        if (name.isEmpty()) {
            entityNbt.remove("CustomName");
            entityNbt.remove("CustomNameVisible");
        } else {
            if (name.length() > 64) name = name.substring(0, 64);
            entityNbt.putString("CustomName", ITextComponent.Serializer.toJson(new StringTextComponent(name)));
            entityNbt.putBoolean("CustomNameVisible", true);
        }

        RedirectionCubeConfig.writeSnapshotToEntityNbt(entityNbt, snapshot);
    }

    private static void writeBooleanNbt(CompoundNBT nbt, String key, boolean value) {
        if (value) nbt.putBoolean(key, true);
        else nbt.remove(key);
    }

    public static void applyIcePick(Entity entity, CompoundNBT nbt) {
        if (!isSupported(entity)) return;

        boolean disabled = nbt.getBoolean("Disabled");
        boolean ungrabbable = nbt.getBoolean("Ungrabbable");
        boolean noCollide = nbt.getBoolean("NoCollide");

        // These three general settings are independent.
        CubeLockdown.setDisabledCube(entity, disabled);
        CubeLockdown.setUngrabbableCube(entity, ungrabbable);
        CubeLockdown.setCollisionDisabled(entity, noCollide);

        int requestedFlags = nbt.getInt("Flags");
        if (entity instanceof Cube) {
            requestedFlags &= CUBE_FLAGS_MASK;
            if (disabled || noCollide) requestedFlags &= ~LIVING;
        } else {
            requestedFlags &= STEALTH | FRIENDLY | PEACEFUL | DEACTIVATED;
            if (disabled) {
                requestedFlags = 0;
            } else if ((requestedFlags & DEACTIVATED) != 0) {
                requestedFlags &= ~(STEALTH | FRIENDLY | PEACEFUL);
            } else if ((requestedFlags & FRIENDLY) != 0 && (requestedFlags & PEACEFUL) != 0) {
                // Old/malformed data has no click order.
                requestedFlags &= ~PEACEFUL;
            }
        }
        setFlags(entity, requestedFlags);
        if (entity instanceof Cube) {
            Cube cube = (Cube)entity;
            if (nbt.contains("Weight", 99)) {
                if (nbt.contains("WeightOverridden") && !nbt.getBoolean("WeightOverridden")) {
                    CubePhysicalProperties.clearWeight(cube);
                } else {
                    CubePhysicalProperties.setWeight(cube, nbt.getDouble("Weight"));
                }
            }
            CohesionGelConfig.applySnapshot(cube, nbt);
        }

        String name = nbt.getString("Name").trim();
        if (name.isEmpty()) {
            entity.setCustomName(null);
            entity.setCustomNameVisible(false);
        } else {
            if (name.length() > 64) name = name.substring(0, 64);
            entity.setCustomName(new StringTextComponent(name));
            entity.setCustomNameVisible(true);
        }

        RedirectionCubeConfig.applySnapshot(entity, nbt);
    }

    public static void saveState(Entity entity, CompoundNBT nbt) {
        if (!isSupported(entity)) return;
        nbt.putInt(FLAGS_NBT, flags(entity));
        if (entity instanceof Cube) {
            nbt.putInt(IGNORE_SCHEMA_NBT, IGNORE_SCHEMA_VERSION);
            nbt.putBoolean(PROFILE_DEFAULTS_NBT, true);
        }
    }

    public static void loadState(Entity entity, CompoundNBT nbt) {
        if (!isSupported(entity)) return;
        int loaded = nbt.getInt(FLAGS_NBT);
        if (entity instanceof Cube) {
            if (!nbt.getBoolean(PROFILE_DEFAULTS_NBT)) {
                loaded |= nativeProfileDefaultFlags(entity);
            }
            // Accidentally used the first Ignore bit positions for Cube-family collision categories.
            int schema = nbt.getInt(IGNORE_SCHEMA_NBT);
            if (schema <= 0) loaded &= ~IGNORE_MASK;
            else if (schema == 1) loaded &= ~(IGNORE_FIZZLERS | IGNORE_FAITH_PLATES | IGNORE_GELS
                    | IGNORE_SENSOR | IGNORE_GOO);
            else if (schema == 2) loaded &= ~(IGNORE_SENSOR | IGNORE_GOO | IGNORE_COPY_RESET);
            else if (schema <= 4) loaded &= ~IGNORE_COPY_RESET;
            loaded &= CUBE_FLAGS_MASK;
            if (CubeLockdown.isDisabledElement(entity) || CubeLockdown.hasNoEntityCollision(entity)) {
                loaded &= ~LIVING;
            }
        } else {
            loaded &= STEALTH | FRIENDLY | PEACEFUL | DEACTIVATED;
            if (CubeLockdown.isDisabledElement(entity)) {
                loaded = 0;
            } else if ((loaded & DEACTIVATED) != 0) {
                loaded &= ~(STEALTH | FRIENDLY | PEACEFUL);
            } else if ((loaded & FRIENDLY) != 0 && (loaded & PEACEFUL) != 0) {
                loaded &= ~PEACEFUL;
            }
        }
        setFlags(entity, loaded);
        if (entity instanceof Cube) {
            entity.getPersistentData().putBoolean(PROFILE_DEFAULTS_NBT, true);
        }
        syncFriendNames(entity);
    }

    /** Reasserts the Living state encoded by a Cube Dropper template after PortalMod constructs and registers a stocked cube. */
    public static void reassertDropperLivingState(Entity entity, CompoundNBT templateNbt) {
        if (!(entity instanceof Cube) || !isSupported(entity) || templateNbt == null) return;

        int savedFlags = templateNbt.getInt(FLAGS_NBT);
        boolean explicitProfile = templateNbt.getBoolean(PROFILE_DEFAULTS_NBT);
        boolean wantsLiving = (savedFlags & LIVING) != 0;
        if (!explicitProfile) {
            wantsLiving = wantsLiving || (nativeProfileDefaultFlags(entity) & LIVING) != 0;
        }

        if (wantsLiving) {
            CubeLockdown.setDisabledCube(entity, false);
            CubeLockdown.setCollisionDisabled(entity, false);
            setFlag(entity, LIVING, true);
        } else if (explicitProfile) {
            setFlag(entity, LIVING, false);
        }
        entity.getPersistentData().putBoolean(PROFILE_DEFAULTS_NBT, true);
    }

    /** Applies native capability defaults once so existing special cubes appear checked in the GUI. */
    public static void ensureNativeProfileDefaults(Entity entity) {
        if (!(entity instanceof Cube) || !isSupported(entity)) return;
        CompoundNBT data = entity.getPersistentData();
        if (data.getBoolean(PROFILE_DEFAULTS_NBT)) return;
        int defaults = nativeProfileDefaultFlags(entity);
        if (defaults != 0) setFlags(entity, flags(entity) | defaults);
        data.putBoolean(PROFILE_DEFAULTS_NBT, true);
    }

    private static int nativeProfileDefaultFlags(Entity entity) {
        int defaults = 0;
        if (entity instanceof HoppingCube || entity instanceof BunnyCube) defaults |= LIVING;
        if (entity instanceof SpaceCube && !(entity instanceof CopyCubeBase)) defaults |= ZERO_GRAVITY;
        return defaults;
    }

    /** Snapshot only the Ice Pick tag state, excluding identity, channel, timer, and weight. */
    public static CompoundNBT snapshotTagState(Entity entity) {
        CompoundNBT nbt = new CompoundNBT();
        if (!(entity instanceof Cube) || !isSupported(entity)) return nbt;
        ensureNativeProfileDefaults(entity);
        nbt.putBoolean("Valid", true);
        nbt.putBoolean("Disabled", CubeLockdown.isDisabledElement(entity));
        nbt.putBoolean("Ungrabbable", CubeLockdown.isUngrabbableElement(entity));
        nbt.putBoolean("NoCollide", CubeLockdown.hasNoEntityCollision(entity));
        nbt.putInt("Flags", flags(entity) & CUBE_FLAGS_MASK);
        return nbt;
    }

    /** Applies a copied Ice Pick tag set while preserving name, channel, timer, and weight. */
    public static boolean applyTagState(Entity entity, CompoundNBT nbt) {
        if (!(entity instanceof Cube) || !isSupported(entity) || nbt == null || !nbt.getBoolean("Valid")) {
            return false;
        }
        boolean disabled = nbt.getBoolean("Disabled");
        boolean ungrabbable = nbt.getBoolean("Ungrabbable");
        boolean noCollide = nbt.getBoolean("NoCollide");
        CubeLockdown.setDisabledCube(entity, disabled);
        CubeLockdown.setUngrabbableCube(entity, ungrabbable);
        CubeLockdown.setCollisionDisabled(entity, noCollide);
        int copiedFlags = nbt.getInt("Flags") & CUBE_FLAGS_MASK;
        if (isGlassCube(entity)) copiedFlags &= ~SHATTERABLE;
        else copiedFlags &= ~SHATTER_PROOF;
        if (!(entity instanceof CopyCubeBase)) copiedFlags &= ~IGNORE_COPY_RESET;
        if (disabled || noCollide) copiedFlags &= ~LIVING;
        setFlags(entity, copiedFlags);
        return true;
    }

    public static List<String> friendNames(Entity entity) {
        if (!(entity instanceof TurretEntity)) return Collections.emptyList();

        List<String> names = namesFromPersistentData(entity);
        if (!names.isEmpty()) return names;

        if (entity instanceof TurretFriendState) {
            return decodeFriendNames(((TurretFriendState)entity).glacier$getFriendlyNames());
        }
        return Collections.emptyList();
    }

    private static List<String> namesFromPersistentData(Entity entity) {
        ListNBT list = entity.getPersistentData().getList(FRIENDS_NBT, 10);
        List<String> names = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            String name = list.getCompound(i).getString(FRIEND_NAME_NBT);
            if (!name.isEmpty()) names.add(name);
        }
        return names;
    }

    public static void setFriendNames(Entity entity, List<String> names) {
        if (!(entity instanceof TurretEntity)) return;
        ListNBT list = new ListNBT();
        List<String> cleanNames = new ArrayList<>();
        if (names != null) {
            for (String raw : names) {
                if (list.size() >= 128) break;
                String name = raw == null ? "" : raw.trim();
                if (name.isEmpty()) continue;
                if (name.length() > 16) name = name.substring(0, 16);
                boolean duplicate = false;
                for (String existing : cleanNames) {
                    if (existing.equalsIgnoreCase(name)) {
                        duplicate = true;
                        break;
                    }
                }
                if (duplicate) continue;

                CompoundNBT entry = new CompoundNBT();
                entry.putString(FRIEND_NAME_NBT, name);
                entry.putUUID(FRIEND_UUID_NBT,
                        UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8)));
                list.add(entry);
                cleanNames.add(name);
            }
        }
        entity.getPersistentData().put(FRIENDS_NBT, list);
        setSyncedFriendNames(entity, cleanNames);
    }

    public static void syncFriendNames(Entity entity) {
        if (!(entity instanceof TurretEntity)) return;
        setSyncedFriendNames(entity, namesFromPersistentData(entity));
    }

    private static void setSyncedFriendNames(Entity entity, List<String> names) {
        if (entity instanceof TurretFriendState) {
            ((TurretFriendState)entity).glacier$setFriendlyNames(encodeFriendNames(names));
        }
    }

    private static String encodeFriendNames(List<String> names) {
        if (names == null || names.isEmpty()) return "";
        StringBuilder builder = new StringBuilder();
        for (String name : names) {
            if (name == null || name.isEmpty()) continue;
            if (builder.length() > 0) builder.append('\n');
            builder.append(name.replace("\n", ""));
        }
        return builder.toString();
    }

    private static List<String> decodeFriendNames(String encoded) {
        if (encoded == null || encoded.isEmpty()) return Collections.emptyList();
        List<String> names = new ArrayList<>();
        for (String name : encoded.split("\\n")) {
            String trimmed = name.trim();
            if (!trimmed.isEmpty()) names.add(trimmed);
        }
        return names;
    }

    public static boolean isProtectedPlayer(TurretEntity turret, PlayerEntity player) {
        if (turret == null || player == null) return false;
        UUID uuid = player.getUUID();
        String name = player.getGameProfile().getName();

        ListNBT list = turret.getPersistentData().getList(FRIENDS_NBT, 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundNBT entry = list.getCompound(i);
            if (entry.hasUUID(FRIEND_UUID_NBT) && uuid.equals(entry.getUUID(FRIEND_UUID_NBT))) return true;
            if (name.equalsIgnoreCase(entry.getString(FRIEND_NAME_NBT))) return true;
        }

        if (turret instanceof TurretFriendState) {
            for (String protectedName : decodeFriendNames(((TurretFriendState)turret).glacier$getFriendlyNames())) {
                if (name.equalsIgnoreCase(protectedName)) return true;
            }
        }
        return false;
    }

    public static boolean peacefulTarget(LivingEntity entity) {
        if (entity == null || entity instanceof PlayerEntity) return false;
        if (entity instanceof SlimeEntity) return ((SlimeEntity)entity).getSize() > 1;
        if (entity instanceof MonsterEntity) return true;
        return entity.getClassification(false) == net.minecraft.entity.EntityClassification.MONSTER;
    }

    /** Returns the no-gravity state that existed before the Ice Pick tag was enabled. */
    static boolean originalNoGravity(Entity entity) {
        CompoundNBT data = entity.getPersistentData();
        return data.getBoolean(ZERO_GRAVITY_ORIGINAL_STORED_NBT)
                ? data.getBoolean(ZERO_GRAVITY_ORIGINAL_NBT)
                : entity.isNoGravity();
    }

    private static void updateZeroGravityState(Entity entity, boolean enabled) {
        CompoundNBT data = entity.getPersistentData();
        if (enabled) {
            if (!data.getBoolean(ZERO_GRAVITY_ORIGINAL_STORED_NBT)) {
                data.putBoolean(ZERO_GRAVITY_ORIGINAL_NBT,
                        isNativeZeroGravityProfile(entity) ? false : entity.isNoGravity());
                data.putBoolean(ZERO_GRAVITY_ORIGINAL_STORED_NBT, true);
            }
            enforceZeroGravityPhysics(entity);
            return;
        }

        if (entity instanceof Cube) {
            ZeroGravityInertiaState.clear((Cube)entity);
        }

        if (data.getBoolean(ZERO_GRAVITY_ORIGINAL_STORED_NBT)) {
            entity.setNoGravity(data.getBoolean(ZERO_GRAVITY_ORIGINAL_NBT));
            data.remove(ZERO_GRAVITY_ORIGINAL_NBT);
            data.remove(ZERO_GRAVITY_ORIGINAL_STORED_NBT);
        } else if (isNativeZeroGravityProfile(entity)) {
            entity.setNoGravity(false);
        }

        if (data.getBoolean(ZERO_GRAVITY_ORIGINAL_GRAVITY_STRENGTH_STORED_NBT)) {
            GravityModCompat.setStrength(entity,
                    data.getDouble(ZERO_GRAVITY_ORIGINAL_GRAVITY_STRENGTH_NBT));
            data.remove(ZERO_GRAVITY_ORIGINAL_GRAVITY_STRENGTH_NBT);
            data.remove(ZERO_GRAVITY_ORIGINAL_GRAVITY_STRENGTH_STORED_NBT);
        }
    }

    /** Keeps Gravity Mod's own travel path in its true zero-gravity/no-drag branch. */
    public static void enforceZeroGravityPhysics(Entity entity) {
        if (!isZeroGravity(entity)) return;
        CompoundNBT data = entity.getPersistentData();
        if (!data.getBoolean(ZERO_GRAVITY_ORIGINAL_GRAVITY_STRENGTH_STORED_NBT)) {
            data.putDouble(ZERO_GRAVITY_ORIGINAL_GRAVITY_STRENGTH_NBT,
                    GravityModCompat.getStrength(entity));
            data.putBoolean(ZERO_GRAVITY_ORIGINAL_GRAVITY_STRENGTH_STORED_NBT, true);
        }
        entity.setNoGravity(true);
        entity.fallDistance = 0.0F;
        GravityModCompat.setStrength(entity, 0.0D);
    }

    private static boolean isNativeZeroGravityProfile(Entity entity) {
        return entity instanceof SpaceCube && !(entity instanceof CopyCubeBase);
    }

    public static boolean isChannelCapable(Entity entity) {
        if (entity instanceof SchrodingersCube
                || entity instanceof CopyCubeBase && ((CopyCubeBase)entity).isCopiedSchrodingersCubeProfile()) {
            return true;
        }
        // Runtime fallback for functional Glacier entities.
        if (entity != null && entity.getType() != null && entity.getType().getRegistryName() != null) {
            net.minecraft.util.ResourceLocation id = entity.getType().getRegistryName();
            return "glacier".equals(id.getNamespace()) && "schrodingers_cube".equals(id.getPath());
        }
        return false;
    }

    public static String getChannel(Entity entity) {
        if (entity instanceof SchrodingersCube) {
            SchrodingersCube cube = (SchrodingersCube)entity;
            String active = cube.getSchrodingerChannel();
            return active.isEmpty() ? cube.getPendingDropperSchrodingerChannel() : active;
        }
        if (entity instanceof CopyCubeBase && ((CopyCubeBase)entity).isCopiedSchrodingersCubeProfile()) {
            return ((CopyCubeBase)entity).getCopiedSchrodingerChannel();
        }
        if (isChannelCapable(entity)) {
            try {
                Object value = entity.getClass().getMethod("getSchrodingerChannel").invoke(entity);
                if (value instanceof String) return sanitizeChannel((String)value);
            } catch (ReflectiveOperationException ignored) {
                // The concrete Glacier implementation above remains the normal path.
            }
        }
        return "";
    }

    public static void setChannel(Entity entity, String channel) {
        String sanitized = sanitizeChannel(channel);
        if (entity instanceof SchrodingersCube) {
            SchrodingersCube cube = (SchrodingersCube)entity;
            if (CubeDropperStateHelper.isInsideDropper(cube)
                    && !CubeDropperStateHelper.isInsideOpenDropper(cube)) {
                cube.setPendingDropperSchrodingerChannel(sanitized);
                // setSchrodingerChannel("") already clears the private link order.
                cube.setSchrodingerChannel("");
            } else {
                cube.setPendingDropperSchrodingerChannel("");
                cube.setSchrodingerChannel(sanitized);
                cube.refreshSchrodingerLinkOrder();
            }
        } else if (entity instanceof CopyCubeBase && ((CopyCubeBase)entity).isCopiedSchrodingersCubeProfile()) {
            ((CopyCubeBase)entity).setCopiedSchrodingerChannel(sanitized);
        } else if (isChannelCapable(entity)) {
            try {
                entity.getClass().getMethod("setSchrodingerChannel", String.class).invoke(entity, sanitized);
                try {
                    entity.getClass().getMethod("refreshSchrodingerLinkOrder").invoke(entity);
                } catch (ReflectiveOperationException ignored) {
                }
            } catch (ReflectiveOperationException ignored) {
                // Unknown compatibility entity: leave it unchanged instead of failing the interaction.
            }
        }
    }

    public static String sanitizeChannel(String channel) {
        String value = channel == null ? "" : channel.trim();
        return value.length() > 16 ? value.substring(0, 16) : value;
    }
}
