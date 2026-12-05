package net.portalmod.common.sorted.cube.glacier;

import net.glacier.GlacierConfig;
import net.glacier.util.DyedFizzlerContactUtil;
import net.glacier.compat.GravityModCompat;
import net.glacier.collision.ModelCubeCollisionDimensions;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.init.ItemInit;
import net.glacier.init.EntityInit;
import net.glacier.util.CubeLockdown;
import net.glacier.util.IcePickConfig;
import net.glacier.compat.PehkuiCompat;
import net.glacier.common.sorted.battery.BatteryChargerBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntitySize;
import net.minecraft.entity.Pose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.DyeColor;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.particles.BlockParticleData;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.SoundEvents;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ITag;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.portalmod.common.entities.CTestElementHoldingPacket;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.copycube.CopyCubeResetEmitterBlock;
import net.portalmod.common.sorted.copycube.CopyCubeResetFieldBlock;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterBlock;
import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerFieldBlock;
import net.portalmod.common.sorted.fizzleproofcubefizzler.FizzleProofCubeFizzlerEmitterBlock;
import net.portalmod.common.sorted.fizzleproofcubefizzler.FizzleProofCubeFizzlerFieldBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerEmitterBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerFieldBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerMode;
import net.portalmod.core.init.PacketInit;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.util.ModUtil;
import net.portalmod.common.sorted.portal.ITeleportable2;

import java.util.Comparator;
import java.util.Optional;
import java.util.List;
import java.util.stream.Stream;

public class CopyCubeBase extends OrbitCube implements ModelCubeCollisionDimensions {
    private boolean copiedBunnyHeldFacingApplied = false;

    private static final ResourceLocation COPY_CUBE_TEXTURE = new ResourceLocation("glacier", "textures/entity/cube/copy_cube.png");
    private static final int TEXTURE_TRANSITION_TICKS = 24;
    private static final String BUNNY_SPECIAL_TARGET_PLAYER = "MrGrindingGores";
    private static final double BUNNY_CARROT_ITEM_SEARCH_RANGE = 16.0D;
    private static final double BUNNY_CARROT_EAT_DISTANCE_SQR = 1.35D;
    private static final double HOPPING_PLAYER_SCAN_RADIUS = 18.0D;
    private static final double HOPPING_MAX_FOV_HALF_ANGLE_DEGREES = 75.0D;
    private static final double HOPPING_MAX_FOV_DOT = Math.cos(Math.toRadians(HOPPING_MAX_FOV_HALF_ANGLE_DEGREES));
    private static final double COPIED_EVIL_TARGET_RANGE = 12.0D;
    private static final double COPIED_EVIL_HOP_HORIZONTAL_SPEED = 0.24D;
    private static final double COPIED_EVIL_HOP_VERTICAL_SPEED = 0.28D;
    private static final int COPIED_EVIL_MIN_HOP_COOLDOWN = 24;
    private static final int COPIED_EVIL_RANDOM_HOP_COOLDOWN = 28;
    private static final float COPIED_EVIL_ATTACK_DAMAGE = 1.0F;
    private static final int COPIED_EVIL_ATTACK_COOLDOWN_TICKS = 30;
    private static final double RESIZE_MAX_RAY_DISTANCE = 64.0D;
    private static final float RESIZE_MIN_SCALE = 0.25F;
    private static final float RESIZE_DEFAULT_SCALE = 1.0F;
    private static final float RESIZE_MAX_SCALE = 1.7F;
    private static final float RESIZE_SCALE_LERP = 0.35F;
    private static final int RESIZE_PEHKUI_TICK_DELAY = 1;
    private static final double RESIZE_BASE_HOLD_DISTANCE = 1.5D;
    private static final double RESIZE_NORMAL_CUBE_RADIUS = 0.4D;
    private static final double RESIZE_GROUND_SAFETY_CLEARANCE = 0.02D;
    private static final double RESIZE_SOLID_SAFETY_CLEARANCE = 0.02D;
    private static final int RESIZE_SOLID_COLLISION_RESOLVE_ITERATIONS = 4;
    private static final int COPIED_SPACE_PORTAL_MOMENTUM_GRACE_TICKS = 14;
    private static final double COPIED_SPACE_PORTAL_MIN_EXIT_SPEED = 0.22D;
    private static final double COPIED_SPACE_PORTAL_PUSH_OUT_SPEED = 0.24D;
    private static final double COPIED_REDIRECTION_MODEL_HALF_WIDTH = 0.405D;
    private static final double COPIED_REDIRECTION_MODEL_HALF_HEIGHT = 0.405D;
    private static final double COPIED_REDIRECTION_MODEL_EDGE_INSET = 0.065D;
    private static final double COPIED_REDIRECTION_MODEL_YAW_OFFSET_DEGREES = 0.0D;
    private static final double COPIED_REFLECTIVE_GLASS_MODEL_HALF_WIDTH = 0.405D;
    private static final double COPIED_REFLECTIVE_GLASS_MODEL_HALF_HEIGHT = 0.405D;
    private static final double COPIED_REFLECTIVE_GLASS_MODEL_EDGE_INSET = 0.002D;
    private static final int COPIED_REDIRECTION_ACTIVE_TICKS = 3;
    private static final double COPIED_GLASS_SHATTER_FALL_SPEED = 0.68D;
    private static final double COPIED_SCHRODINGER_LINK_SEARCH_RANGE = 512.0D;

    private static final double COPIED_GRAVITY_SURFACE_SCAN_DISTANCE = 5.0D;
    private static final ResourceLocation GRAVITY_CHANGE_IMMUNITY_TAG =
            new ResourceLocation("glacier", "gravity_change_immunity");
    private static final ResourceLocation GRAVITY_CHANGE_IMMUNITY_WHITELIST_TAG =
            new ResourceLocation("glacier", "gravity_change_immunity_whitelist");
    private static final ResourceLocation GRAVITY_CHANGE_IMMUNITY_BLACKLIST_TAG =
            new ResourceLocation("glacier", "gravity_change_immunity_blacklist");
    private static final ResourceLocation GRAVITY_CHANGE_IMMUNITY_NESTED_WHITELIST_TAG =
            new ResourceLocation("glacier", "gravity_change_immunity/whitelist");
    private static final ResourceLocation GRAVITY_CHANGE_IMMUNITY_NESTED_BLACKLIST_TAG =
            new ResourceLocation("glacier", "gravity_change_immunity/blacklist");

    private int copiedSpacePortalMomentumGraceTicks = 0;
    private int copiedRedirectionActiveTicks = 0;
    private Vector3d copiedSpaceLastNonZeroMotion = Vector3d.ZERO;

    private static final String NBT_COPIED_TEXTURE = "GlacierCopyCubeCopiedTexture";
    private static final String NBT_COPIED_ENTITY_ID = "GlacierCopyCubeCopiedEntityId";
    private static final String NBT_PREVIOUS_TEXTURE = "GlacierCopyCubePreviousTexture";
    private static final String NBT_PREVIOUS_ENTITY_ID = "GlacierCopyCubePreviousEntityId";
    private static final String NBT_TRANSITION_TICKS = "GlacierCopyCubeTransitionTicks";
    private static final String NBT_TRANSITION_TOTAL_TICKS = "GlacierCopyCubeTransitionTotalTicks";
    private static final String NBT_REMAINING_TICKS = "GlacierCopyCubeRemainingTicks";
    private static final String NBT_COPY_DURATION = "GlacierCopyCubeCopyDuration";
    private static final String NBT_COPIED_BATTERY_REMAINING_TICKS = "GlacierCopyCubeBatteryRemainingTicks";
    private static final String NBT_COPIED_BATTERY_TOTAL_TICKS = "GlacierCopyCubeBatteryTotalTicks";
    private static final String NBT_HITBOX_SIZE = "GlacierCopyCubeHitboxSize";
    private static final String NBT_RESIZE_SCALE = "GlacierCopyCubeResizeScale";
    private static final String NBT_GRAVITY_DIRECTION = "GlacierCopyCubeGravityDirection";
    private static final String NBT_DROPPER_EXIT_TICKS = "GlacierCopyCubeDropperExitTicks";
    private static final String NBT_HOP_COOLDOWN = "GlacierCopyCubeHopCooldown";
    private static final String NBT_RESIZE_GRAB_INITIALIZED = "GlacierCopyCubeResizeGrabInitialized";
    private static final String NBT_RESIZE_GRAB_DISTANCE = "GlacierCopyCubeResizeGrabDistance";
    private static final String NBT_RESIZE_GRAB_SCALE = "GlacierCopyCubeResizeGrabScale";
    private static final String NBT_COPIED_EVIL_ATTACK_COOLDOWN = "GlacierCopyCubeEvilAttackCooldown";
    private static final String NBT_COPIED_SCHRODINGER_CHANNEL = "GlacierCopyCubeSchrodingerChannel";
    private static final String NBT_COPIED_SCHRODINGER_LINK_ORDER = "GlacierCopyCubeSchrodingerLinkOrder";

    private static final DataParameter<String> COPIED_TEXTURE =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.STRING);
    private static final DataParameter<String> COPIED_ENTITY_ID =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.STRING);
    private static final DataParameter<String> PREVIOUS_TEXTURE =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.STRING);
    private static final DataParameter<String> PREVIOUS_ENTITY_ID =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.STRING);
    private static final DataParameter<Integer> TRANSITION_TICKS =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.INT);
    private static final DataParameter<Integer> TRANSITION_TOTAL_TICKS =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.INT);
    private static final DataParameter<Integer> REMAINING_TICKS =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.INT);
    private static final DataParameter<Integer> COPY_DURATION =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.INT);
    private static final DataParameter<Integer> COPIED_BATTERY_REMAINING_TICKS =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.INT);
    private static final DataParameter<Integer> COPIED_BATTERY_TOTAL_TICKS =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.INT);
    private static final DataParameter<Float> COPIED_HITBOX_SIZE =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> COPIED_RESIZE_SCALE =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.FLOAT);
    private static final DataParameter<String> COPIED_SCHRODINGER_CHANNEL =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.STRING);
    private static final DataParameter<Integer> COPIED_SCHRODINGER_LINK_ORDER =
            EntityDataManager.defineId(CopyCubeBase.class, DataSerializers.INT);

    private final int defaultDurationTicks;
    private Direction gravityDirection = Direction.DOWN;
    private int dropperExitTicks = 0;
    private int copiedHopCooldown = 20;
    private boolean copiedResizeGrabInitialized = false;
    private double copiedResizeGrabDistance = 4.0D;
    private float copiedResizeGrabScale = RESIZE_DEFAULT_SCALE;
    private int copiedEvilAttackCooldown = 0;

    /** Whether this Copy-Cube family member visually disguises itself as the sampled cube. */
    public boolean usesCopiedVisualAppearance() {
        return true;
    }

    public CopyCubeBase(EntityType<? extends LivingEntity> entityType, World level, int defaultDurationTicks) {
        super(entityType, level);
        this.defaultDurationTicks = Math.max(0, defaultDurationTicks);
        this.entityData.set(COPY_DURATION, this.defaultDurationTicks);
        // OrbitCube's constructor defaults to no-gravity.
        this.setNoGravity(false);
    }

    @Override
    protected boolean isOrbitControllerActive() {
        return isCopiedOrbitCubeProfile() && !IcePickConfig.isFunctionalityDisabled(this);
    }

    @Override
    protected boolean useSpaceCubePhysics() {
        // CopyCubeBase already owns its copied Space Cube implementation.
        return isCopiedOrbitCubeProfile() && !IcePickConfig.isFunctionalityDisabled(this);
    }

    @Override
    public boolean startRiding(Entity entity, boolean force) {
        boolean result = super.startRiding(entity, force);
        if (result && !this.level.isClientSide && (isCopiedResizeProfile() || isCopiedFixedSizeProfile())) {
            this.copiedResizeGrabInitialized = false;
            if (isCopiedResizeProfile() && PehkuiCompat.isLoaded()) {
                PehkuiCompat.setScale(this, getCopiedResizeScale(), 0);
            }
            applyCopiedScaleNoFlingSafety(true);
        }
        return result;
    }
    @Override
    public void stopRiding() {
        super.stopRiding();
        this.copiedResizeGrabInitialized = false;
        if (!this.level.isClientSide && (isCopiedResizeProfile() || isCopiedFixedSizeProfile())) {
            applyCopiedScaleNoFlingSafety(false);
        }

    }



    @Override
    public void addAdditionalSaveData(CompoundNBT nbt) {
        super.addAdditionalSaveData(nbt);

        nbt.putString(NBT_COPIED_TEXTURE, safeEntityDataString(COPIED_TEXTURE));
        nbt.putString(NBT_COPIED_ENTITY_ID, safeEntityDataString(COPIED_ENTITY_ID));
        nbt.putString(NBT_PREVIOUS_TEXTURE, safeEntityDataString(PREVIOUS_TEXTURE));
        nbt.putString(NBT_PREVIOUS_ENTITY_ID, safeEntityDataString(PREVIOUS_ENTITY_ID));
        nbt.putInt(NBT_TRANSITION_TICKS, Math.max(0, this.entityData.get(TRANSITION_TICKS)));
        nbt.putInt(NBT_TRANSITION_TOTAL_TICKS, Math.max(0, this.entityData.get(TRANSITION_TOTAL_TICKS)));
        nbt.putInt(NBT_REMAINING_TICKS, Math.max(0, this.entityData.get(REMAINING_TICKS)));
        nbt.putInt(NBT_COPY_DURATION, this.entityData.get(COPY_DURATION));
        nbt.putInt(NBT_COPIED_BATTERY_REMAINING_TICKS, Math.max(0, this.entityData.get(COPIED_BATTERY_REMAINING_TICKS)));
        nbt.putInt(NBT_COPIED_BATTERY_TOTAL_TICKS, Math.max(0, this.entityData.get(COPIED_BATTERY_TOTAL_TICKS)));
        nbt.putFloat(NBT_HITBOX_SIZE, getCurrentCopiedHitboxSize());
        nbt.putFloat(NBT_RESIZE_SCALE, getCopiedResizeScale());
        nbt.putInt(NBT_GRAVITY_DIRECTION, this.gravityDirection == null ? Direction.DOWN.get3DDataValue() : this.gravityDirection.get3DDataValue());
        nbt.putInt(NBT_DROPPER_EXIT_TICKS, Math.max(0, this.dropperExitTicks));
        nbt.putInt(NBT_HOP_COOLDOWN, Math.max(0, this.copiedHopCooldown));
        nbt.putBoolean(NBT_RESIZE_GRAB_INITIALIZED, this.copiedResizeGrabInitialized);
        nbt.putDouble(NBT_RESIZE_GRAB_DISTANCE, this.copiedResizeGrabDistance);
        nbt.putFloat(NBT_RESIZE_GRAB_SCALE, this.copiedResizeGrabScale);
        nbt.putInt(NBT_COPIED_EVIL_ATTACK_COOLDOWN, Math.max(0, this.copiedEvilAttackCooldown));
        if (isCopiedSchrodingersCubeProfile() && hasCopiedSchrodingerChannel()) {
            nbt.putString(NBT_COPIED_SCHRODINGER_CHANNEL, getCopiedSchrodingerChannel());
            nbt.putInt(NBT_COPIED_SCHRODINGER_LINK_ORDER, Math.max(0, getCopiedSchrodingerLinkOrder()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT nbt) {
        super.readAdditionalSaveData(nbt);

        this.entityData.set(COPIED_TEXTURE, readOptionalString(nbt, NBT_COPIED_TEXTURE));
        this.entityData.set(COPIED_ENTITY_ID, readOptionalString(nbt, NBT_COPIED_ENTITY_ID));
        this.entityData.set(PREVIOUS_TEXTURE, readOptionalString(nbt, NBT_PREVIOUS_TEXTURE));
        this.entityData.set(PREVIOUS_ENTITY_ID, readOptionalString(nbt, NBT_PREVIOUS_ENTITY_ID));
        this.entityData.set(TRANSITION_TICKS, Math.max(0, nbt.contains(NBT_TRANSITION_TICKS) ? nbt.getInt(NBT_TRANSITION_TICKS) : 0));
        this.entityData.set(TRANSITION_TOTAL_TICKS, Math.max(0, nbt.contains(NBT_TRANSITION_TOTAL_TICKS) ? nbt.getInt(NBT_TRANSITION_TOTAL_TICKS) : 0));
        this.entityData.set(COPY_DURATION, nbt.contains(NBT_COPY_DURATION) ? nbt.getInt(NBT_COPY_DURATION) : this.defaultDurationTicks);
        this.entityData.set(REMAINING_TICKS, Math.max(0, nbt.contains(NBT_REMAINING_TICKS) ? nbt.getInt(NBT_REMAINING_TICKS) : 0));
        this.entityData.set(COPIED_BATTERY_REMAINING_TICKS, Math.max(0, nbt.contains(NBT_COPIED_BATTERY_REMAINING_TICKS) ? nbt.getInt(NBT_COPIED_BATTERY_REMAINING_TICKS) : 0));
        this.entityData.set(COPIED_BATTERY_TOTAL_TICKS, Math.max(0, nbt.contains(NBT_COPIED_BATTERY_TOTAL_TICKS) ? nbt.getInt(NBT_COPIED_BATTERY_TOTAL_TICKS) : 0));
        this.entityData.set(COPIED_RESIZE_SCALE, clampResizeScale(nbt.contains(NBT_RESIZE_SCALE) ? nbt.getFloat(NBT_RESIZE_SCALE) : RESIZE_DEFAULT_SCALE));

        float savedHitbox = nbt.contains(NBT_HITBOX_SIZE) ? nbt.getFloat(NBT_HITBOX_SIZE) : 0.8F;
        this.entityData.set(COPIED_HITBOX_SIZE, Math.max(0.05F, savedHitbox));

        int gravityIndex = nbt.contains(NBT_GRAVITY_DIRECTION) ? nbt.getInt(NBT_GRAVITY_DIRECTION) : Direction.DOWN.get3DDataValue();
        this.gravityDirection = Direction.from3DDataValue(gravityIndex);
        this.dropperExitTicks = Math.max(0, nbt.contains(NBT_DROPPER_EXIT_TICKS) ? nbt.getInt(NBT_DROPPER_EXIT_TICKS) : 0);
        this.copiedHopCooldown = Math.max(0, nbt.contains(NBT_HOP_COOLDOWN) ? nbt.getInt(NBT_HOP_COOLDOWN) : 20);
        this.copiedResizeGrabInitialized = nbt.contains(NBT_RESIZE_GRAB_INITIALIZED) && nbt.getBoolean(NBT_RESIZE_GRAB_INITIALIZED);
        this.copiedResizeGrabDistance = Math.max(0.25D, nbt.contains(NBT_RESIZE_GRAB_DISTANCE) ? nbt.getDouble(NBT_RESIZE_GRAB_DISTANCE) : 4.0D);
        this.copiedResizeGrabScale = clampResizeScale(nbt.contains(NBT_RESIZE_GRAB_SCALE) ? nbt.getFloat(NBT_RESIZE_GRAB_SCALE) : RESIZE_DEFAULT_SCALE);
        this.copiedEvilAttackCooldown = Math.max(0, nbt.contains(NBT_COPIED_EVIL_ATTACK_COOLDOWN) ? nbt.getInt(NBT_COPIED_EVIL_ATTACK_COOLDOWN) : 0);
        this.entityData.set(COPIED_SCHRODINGER_CHANNEL,
                sanitizeCopiedSchrodingerChannel(readOptionalString(nbt, NBT_COPIED_SCHRODINGER_CHANNEL)));
        this.entityData.set(COPIED_SCHRODINGER_LINK_ORDER, Math.max(0, nbt.contains(NBT_COPIED_SCHRODINGER_LINK_ORDER) ? nbt.getInt(NBT_COPIED_SCHRODINGER_LINK_ORDER) : 0));

        normalizeLoadedCopyCubeState();
    }

    private String safeEntityDataString(DataParameter<String> key) {
        String value = this.entityData.get(key);
        return value == null ? "" : value;
    }

    private String readOptionalString(CompoundNBT nbt, String key) {
        return nbt.contains(key) ? nbt.getString(key) : "";
    }

    private void normalizeLoadedCopyCubeState() {
        boolean hasCopied = hasCopiedTexture();
        int duration = this.entityData.get(COPY_DURATION);
        int remaining = this.entityData.get(REMAINING_TICKS);
        int transitionTicks = this.entityData.get(TRANSITION_TICKS);
        int transitionTotal = this.entityData.get(TRANSITION_TOTAL_TICKS);

        if (duration < 0) {
            duration = 0;
            this.entityData.set(COPY_DURATION, 0);
        }

        // Permanent Copy Cube uses duration 0.
        if (!hasCopied) {
            this.entityData.set(REMAINING_TICKS, 0);
        } else if (duration > 0 && remaining <= 0) {
            // If the save caught the cube after the timer technically expired but before the reset transition was written.
            resetCopiedState();
            return;
        }

        // A transition is only valid when it has both an old visual and a total duration.
        if (transitionTicks <= 0 || transitionTotal <= 0 || safeEntityDataString(PREVIOUS_TEXTURE).isEmpty()) {
            this.entityData.set(PREVIOUS_TEXTURE, "");
            this.entityData.set(PREVIOUS_ENTITY_ID, "");
            this.entityData.set(TRANSITION_TICKS, 0);
            this.entityData.set(TRANSITION_TOTAL_TICKS, 0);
        } else if (transitionTicks > transitionTotal) {
            this.entityData.set(TRANSITION_TICKS, transitionTotal);
        }

        if (isCopiedResizeProfile()) {
            if (PehkuiCompat.isLoaded()) {
                float scale = getCopiedResizeScale();
                this.entityData.set(COPIED_HITBOX_SIZE, getResizeHitboxSizeForScale(scale));
                PehkuiCompat.setScale(this, scale, 0);
                updateCopiedResizeGravityMotionScale();
            } else {
                // Match the real Resize Cube: without Pehkui present, copied Resize Cube mode can keep its disguise/profile, but it must not resize.
                disableCopiedResizeScalingWithoutPehkui();
            }
        } else {
            if (PehkuiCompat.isLoaded()) {
                PehkuiCompat.setScale(this, RESIZE_DEFAULT_SCALE, 0);
                PehkuiCompat.setMotionScale(this, 1.0F, 0);
            }

            ResourceLocation copied = getCopiedEntityId();
            this.entityData.set(COPIED_HITBOX_SIZE, hasCopied ? getCopiedEntityHitboxSize(copied) : 0.8F);
        }

        if (!isCopiedSchrodingersCubeProfile()) {
            clearCopiedSchrodingerState();
        } else if (!this.level.isClientSide && hasCopiedSchrodingerChannel() && getCopiedSchrodingerLinkOrder() <= 0) {
            assignNewCopiedSchrodingerLinkOrder();
        }

        this.setNoGravity(isCopiedSpaceProfile() || isCopiedOrbitCubeProfile());
        if (isCopiedBatteryCubeProfile() && !isCopiedBatteryStateInitialized()) {
            initializeCopiedBatteryStateFromSource(null, getCopiedEntityId(), true);
        } else if (!isCopiedBatteryCubeProfile()) {
            clearCopiedBatteryState();
        }

        this.refreshDimensions();
        if (isCopiedFixedSizeProfile()) {
            enforceCopiedFixedSizeHitbox();
            stabilizeCopiedFixedSizeMotion();
        }
    }


    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(COPIED_TEXTURE, "");
        this.entityData.define(COPIED_ENTITY_ID, "");
        this.entityData.define(PREVIOUS_TEXTURE, "");
        this.entityData.define(PREVIOUS_ENTITY_ID, "");
        this.entityData.define(TRANSITION_TICKS, 0);
        this.entityData.define(TRANSITION_TOTAL_TICKS, 0);
        this.entityData.define(REMAINING_TICKS, 0);
        this.entityData.define(COPY_DURATION, 0);
        this.entityData.define(COPIED_BATTERY_REMAINING_TICKS, 0);
        this.entityData.define(COPIED_BATTERY_TOTAL_TICKS, 0);
        this.entityData.define(COPIED_HITBOX_SIZE, 0.8F);
        this.entityData.define(COPIED_RESIZE_SCALE, RESIZE_DEFAULT_SCALE);
        this.entityData.define(COPIED_SCHRODINGER_CHANNEL, "");
        this.entityData.define(COPIED_SCHRODINGER_LINK_ORDER, 0);
    }

    @Override
    public EntitySize getDimensions(Pose pose) {
        // Dynamic Resize Cube copies must behave like the real Resize Cube.
        if (isCopiedResizeProfile() && PehkuiCompat.isLoaded()) {
            return super.getDimensions(pose);
        }

        float size = getCurrentCopiedHitboxSize();
        return EntitySize.scalable(size, size);
    }

    // Minecraft/Forge 1.16 does not expose makeBoundingBox() as an overridable hook on every mapped Entity class used by this workspace.
    protected AxisAlignedBB makeCopiedLiveBoundingBox() {
        return makeCopiedBoundingBox(getCurrentCopiedHitboxSize());
    }

    @Override
    public void onSyncedDataUpdated(DataParameter<?> key) {
        super.onSyncedDataUpdated(key);
        if (COPIED_HITBOX_SIZE.equals(key) || COPIED_ENTITY_ID.equals(key) || COPIED_RESIZE_SCALE.equals(key)) {
            this.refreshDimensions();
            if (isCopiedFixedSizeProfile()) {
                enforceCopiedFixedSizeHitbox();
            } else if (!isCopiedResizeProfile()) {
                forceCopiedBoundingBoxToSyncedSize();
            }
        }
    }

    @Override
    public void tick() {
        boolean copiedSpaceBeforeTick = isCopiedSpaceProfile() && !IcePickConfig.isFunctionalityDisabled(this);
        boolean copiedGlassBeforeTick = isCopiedGlassHeadShatterProfile()
                && !IcePickConfig.isFunctionalityDisabled(this);
        boolean wasGroundedBeforeTick = this.wasOnGround;
        double previousFallSpeedBeforeTick = copiedGlassBeforeTick
                ? GlassCube.getGravityRelativeFallSpeed(this, this.oldDeltaY)
                : this.oldDeltaY;
        Vector3d preTickMotion = this.getDeltaMovement();

        // Space Cube copies must behave like the real Space Cube before the normal PortalMod/Minecraft cube tick applies gravity/air drag.
        if (copiedSpaceBeforeTick && !this.level.isClientSide && !this.isFizzling()) {
            this.setNoGravity(true);
            preTickMotion = prepareCopiedSpaceCubeMotion(preTickMotion);
        }

        super.tick();

        if (!this.level.isClientSide
                && copiedGlassBeforeTick
                && previousFallSpeedBeforeTick < -COPIED_GLASS_SHATTER_FALL_SPEED) {
            PlayerEntity headVictim = GlassCube.findPlayerHeadShatterVictim(this, previousFallSpeedBeforeTick, preTickMotion);
            if (headVictim != null) {
                GlassCube.hurtPlayerForHeadShatter(this, headVictim);
                shatterCopiedGlassCube();
                return;
            }
        }

        if (!this.level.isClientSide
                && copiedGlassBeforeTick
                && this.isOnGround()
                && !wasGroundedBeforeTick) {
            if (previousFallSpeedBeforeTick < -0.15D && isCopiedGlassLandingOnSlimeSurface()) {
                bounceCopiedGlassCubeFromSlime(previousFallSpeedBeforeTick);
            } else if (previousFallSpeedBeforeTick < -COPIED_GLASS_SHATTER_FALL_SPEED
                    && !isCopiedGlassLandingOnSoftSurface()) {
                shatterCopiedGlassCube();
                return;
            }
        }

        restoreCopiedBunnyHeldFacingIfNeeded();

        // Keep the visual blend smooth on the client instead of waiting on server data-manager updates for every render frame.
        updateTextureTransition();
        this.copiedRedirectionActiveTicks = Math.max(this.copiedRedirectionActiveTicks - 1, 0);

        // Match the real Gravity Changing Cube renderer behavior: the texture must react to the nearest floor/wall/ceiling even while the copied.
        if (isGravityChangingCubeType(getCopiedEntityId())) {
            updateCopiedGravityVisualDirection();
        }

        if (this.level.isClientSide || this.isFizzling()) {
            return;
        }

        if (this.copiedEvilAttackCooldown > 0) {
            this.copiedEvilAttackCooldown--;
        }

        if (copiedSpaceBeforeTick) {
            restoreCopiedSpaceCubeNoDrag(preTickMotion);
        }

        // Fixed varied-scale cubes do not use Pehkui.
        if (isCopiedFixedSizeProfile()) {
            enforceCopiedFixedSizeHitbox();
            stabilizeCopiedFixedSizeMotion();
        }

        repairMissingCopiedAppearance();

        if (IcePickConfig.isFunctionalityDisabled(this)) {
            this.setNoGravity(false);
            if (isCopiedResizeProfile()) {
                setCopiedResizeScale(RESIZE_DEFAULT_SCALE, 0);
            }
            resetCopiedResizeGrabStateIfNeeded();
            return;
        }

        updateCopyTimerEvenWhenHeld();
        updateCopiedBatteryChargeEvenWhenHeld();

        // Elemental copied-cube effects must win over recopying.
        if (handleCopiedElementalTouchEffects()) {
            return;
        }

        // Resize Cube copies must keep their held Superliminal behavior even while riding the player.
        if (isCopiedResizeProfile()) {
            applyCopiedResizeCubeProfile();
        }

        // Reset field wins before copy logic.
        boolean resetNow = resetIfInsideCopyCubeResetField(this);
        boolean copySuppressedByResetBoundary = resetNow || isInsideCopyCubeResetSuppressionBoundary();

        // Copy must still work while carried.
        if (!copySuppressedByResetBoundary) {
            tryCopyTouchedCube();
        }

        if (this.isPassenger()) {
            return;
        }

        applyCopiedBehaviorProfile();
    }

    private void repairMissingCopiedAppearance() {
        ResourceLocation copied = getCopiedEntityId();
        if (copied == null) {
            return;
        }

        String currentTexture = this.entityData.get(COPIED_TEXTURE);
        if (currentTexture != null && !currentTexture.isEmpty()) {
            return;
        }

        ResourceLocation repaired = getTextureForCopiedCube(copied);
        if (repaired != null) {
            this.entityData.set(COPIED_TEXTURE, repaired.toString());
            this.entityData.set(PREVIOUS_TEXTURE, COPY_CUBE_TEXTURE.toString());
            this.entityData.set(PREVIOUS_ENTITY_ID, "");
            this.entityData.set(TRANSITION_TOTAL_TICKS, TEXTURE_TRANSITION_TICKS);
            this.entityData.set(TRANSITION_TICKS, TEXTURE_TRANSITION_TICKS);
        }
    }

    private void updateCopyTimerEvenWhenHeld() {
        if (!hasCopiedTexture()) {
            return;
        }

        int duration = this.entityData.get(COPY_DURATION);
        if (duration <= 0) {
            return; // Permanent copy cube.
        }

        int remaining = this.entityData.get(REMAINING_TICKS) - 1;
        this.entityData.set(REMAINING_TICKS, Math.max(remaining, 0));

        if (remaining <= 0) {
            resetCopiedState();
        }
    }

    private void updateTextureTransition() {
        int ticks = this.entityData.get(TRANSITION_TICKS);
        if (ticks <= 0) {
            return;
        }

        int remaining = ticks - 1;
        this.entityData.set(TRANSITION_TICKS, remaining);

        if (remaining <= 0) {
            this.entityData.set(PREVIOUS_TEXTURE, "");
            this.entityData.set(PREVIOUS_ENTITY_ID, "");
            this.entityData.set(TRANSITION_TOTAL_TICKS, 0);
        }
    }

    private void tryCopyTouchedCube() {
        AxisAlignedBB copyBox = this.getBoundingBox().inflate(0.16D);
        List<Entity> touching = this.level.getEntities(this, copyBox,
                entity -> entity instanceof Cube && entity.isAlive() && !isCopyCubeEntity(entity));

        for (Entity entity : touching) {
            ResourceLocation typeId = EntityType.getKey(entity.getType());
            if (shouldBlockFireIceRecopy(typeId)) {
                continue;
            }

            ResourceLocation texture = getTextureForCopiedCube(typeId);
            if (texture == null || isCopyCubeType(typeId)) {
                continue;
            }

            copyFromCube(entity, typeId, texture);
            return;
        }
    }

    private boolean shouldBlockFireIceRecopy(ResourceLocation targetTypeId) {
        if (targetTypeId == null) {
            return false;
        }

        // Fire/Ice Copy Cubes need stable elemental behavior.
        if (!isCopiedFireProfile() && !isCopiedIceProfile()) {
            return false;
        }

        return isFireOrIceCubeType(targetTypeId);
    }

    private boolean isFireOrIceCubeType(ResourceLocation typeId) {
        return isFireCubeType(typeId) || isIceCubeType(typeId);
    }

    private boolean isFireCubeType(ResourceLocation typeId) {
        if (typeId == null) {
            return false;
        }
        String path = typeId.getPath();
        return path != null && path.contains("fire_cube");
    }

    private boolean isIceCubeType(ResourceLocation typeId) {
        if (typeId == null) {
            return false;
        }
        String path = typeId.getPath();
        return path != null && path.contains("ice_cube");
    }

    private boolean isCopyCubeEntity(Entity entity) {
        // Never allow recursive Copy Cube disguise theft.
        return entity instanceof CopyCubeBase;
    }

    private boolean isCopyCubeType(ResourceLocation typeId) {
        if (typeId == null) return false;
        String path = typeId.getPath();
        return "copy_cube".equals(path)
                || "copy_cube_5s".equals(path)
                || "copy_cube_10s".equals(path)
                || "copy_cube_15s".equals(path)
                || "copy_cube_20s".equals(path)
                || "copy_cube_30s".equals(path)
                || "permanent_copy_cube".equals(path);
    }

    private void copyFromCube(Entity sourceCube, ResourceLocation typeId, ResourceLocation texture) {
        if (isCopyCubeEntity(sourceCube) || isCopyCubeType(typeId)) {
            return;
        }

        boolean wasCopiedOrbitController = isCopiedOrbitCubeProfile();
        boolean willBeCopiedOrbitController = "glacier".equals(typeId.getNamespace())
                && "orbit_cube".equals(typeId.getPath());
        if (wasCopiedOrbitController && !willBeCopiedOrbitController) {
            deactivateOrbitController();
        } else if (!wasCopiedOrbitController && willBeCopiedOrbitController) {
            detachFromCurrentOrbitController(this);
        }

        String previousTypeId = this.entityData.get(COPIED_ENTITY_ID);
        String previousTexture = this.entityData.get(COPIED_TEXTURE);
        String newTypeId = typeId.toString();
        String newTexture = texture.toString();
        boolean sameCopiedEntity = newTypeId.equals(previousTypeId);
        boolean sameTexture = newTexture.equals(previousTexture);

        if (!sameCopiedEntity || !sameTexture) {
            this.entityData.set(PREVIOUS_TEXTURE, hasCopiedTexture() ? previousTexture : COPY_CUBE_TEXTURE.toString());
            this.entityData.set(PREVIOUS_ENTITY_ID, previousTypeId == null ? "" : previousTypeId);
            this.entityData.set(TRANSITION_TOTAL_TICKS, TEXTURE_TRANSITION_TICKS);
            this.entityData.set(TRANSITION_TICKS, TEXTURE_TRANSITION_TICKS);
            this.setNoGravity(false);
            this.gravityDirection = Direction.DOWN;
            this.dropperExitTicks = 0;
            this.copiedHopCooldown = 0;
            this.copiedResizeGrabInitialized = false;
        }

        boolean copyingResizeCube = isResizeCubeType(typeId);
        boolean copyingFixedSizeCube = isFixedSizeCubeType(typeId);

        if (copyingResizeCube) {
            if (PehkuiCompat.isLoaded()) {
                float sourceScale = RESIZE_DEFAULT_SCALE;
                if (sourceCube != null) {
                    sourceScale = PehkuiCompat.getScale(sourceCube, RESIZE_DEFAULT_SCALE);
                }
                setCopiedResizeScale(sourceScale, 0);
            } else {
                // Real Resize Cube cannot resize without Pehkui; copied Resize Cube must follow the same rule instead of fake-resizing.
                disableCopiedResizeScalingWithoutPehkui();
            }
        } else {
            // Fixed varied-size cubes are NOT Resize Cubes.
            resetCopiedResizeScaleForNonResizeCopy();
        }

        this.entityData.set(COPIED_TEXTURE, newTexture);
        this.entityData.set(COPIED_ENTITY_ID, newTypeId);

        if (isBatteryCubeType(typeId)) {
            initializeCopiedBatteryStateFromSource(sourceCube, typeId, !sameCopiedEntity || !isCopiedBatteryStateInitialized());
        } else {
            clearCopiedBatteryState();
        }

        if (isSchrodingersCubeType(typeId)) {
            copySchrodingerChannelFromSource(sourceCube);
        } else {
            clearCopiedSchrodingerState();
        }

        boolean sizeSensitiveCopy = copyingResizeCube || copyingFixedSizeCube;

        // Fixed-size cube variants use their own registered dimensions.
        if (copyingResizeCube) {
            setCopiedHitboxSize(getResizeHitboxSizeForScale(getCopiedResizeScale()));
        } else if (copyingFixedSizeCube) {
            setCopiedHitboxSize(getCopiedEntityHitboxSize(typeId));
            enforceCopiedFixedSizeHitbox();
        } else {
            setCopiedHitboxSize(0.8F);
        }

        int configuredDuration = Math.max(0, this.entityData.get(COPY_DURATION));
        this.entityData.set(COPY_DURATION, configuredDuration);
        this.entityData.set(REMAINING_TICKS, configuredDuration);
        this.refreshDimensions();

        // Match the real Resize Cube's no-fling behavior for any copied scale change.
        if (sizeSensitiveCopy) {
            applyCopiedScaleNoFlingSafety(true);
        }

        applyCopiedBehaviorProfile();
    }

    private void applyCopiedBehaviorProfile() {
        ResourceLocation copied = getCopiedEntityId();
        if (copied == null) {
            this.setNoGravity(false);
            return;
        }

        String path = copied.getPath();

        if (isCopiedOrbitCubeProfile()) {
            applyCopiedOrbitCubeProfile();
            return;
        }

        if (path.contains("space_cube")) {
            applySpaceCubeProfile();
            return;
        }


        if (isGravityChangingCubeType(copied)) {
            applyGravityChangingProfile();
            return;
        }

        if ("hopping_cube".equals(path)) {
            if (IcePickConfig.isLiving(this)) applyCopiedHoppingCubeProfile();
            else this.setNoGravity(false);
            return;
        }

        if ("bunny_cube".equals(path)) {
            if (IcePickConfig.isLiving(this)) applyCopiedBunnyCubeProfile();
            else this.setNoGravity(false);
            return;
        }

        if ("evil_companion_cube".equals(path)) {
            applyCopiedEvilCompanionCubeProfile();
            return;
        }

        if (isResizeCubeType(copied)) {
            applyCopiedResizeCubeProfile();
            return;
        }

        this.setNoGravity(false);
        resetCopiedResizeGrabStateIfNeeded();

        // Glass/Wire Mesh copies are laser pass-through profiles.
        if (isCopiedLaserPassThroughProfile()) {
            return;
        }

        if (path.contains("fire_cube") && isTouchingWater()) {
            this.onTouchingFizzler();
            return;
        }

        if (path.contains("ice_cube") && isTouchingFireCube()) {
            this.onTouchingFizzler();
        }
    }

    private void applyCopiedOrbitCubeProfile() {
        // The full controller (hover, zero drag/gravity, six shared orbit slots, turrets, rider support.
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
    }

    private void applySpaceCubeProfile() {
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
    }

    private Vector3d prepareCopiedSpaceCubeMotion(Vector3d motion) {
        this.setNoGravity(true);
        this.fallDistance = 0.0F;

        if (!this.isPassenger() && this.isNearCubeDropperOrBelow() && motion.y > -0.240D) {
            motion = new Vector3d(motion.x, Math.min(motion.y - 0.180D, -0.240D), motion.z);
            this.setDeltaMovement(motion);
        }

        return motion;
    }

    private void restoreCopiedSpaceCubeNoDrag(Vector3d preTickMotion) {
        this.setNoGravity(true);
        this.fallDistance = 0.0F;

        if (preTickMotion.lengthSqr() > 0.0004D) {
            this.copiedSpaceLastNonZeroMotion = preTickMotion;
        }

        if (this.isPassenger()) {
            return;
        }

        Vector3d postTickMotion = this.getDeltaMovement();

        // PortalMod already transforms velocity during teleport.
        if (((ITeleportable2)this).hasJustUsedPortal()) {
            Vector3d transformedMotion = postTickMotion.lengthSqr() > 0.0004D ? postTickMotion : this.copiedSpaceLastNonZeroMotion;
            this.setDeltaMovement(transformedMotion);
            this.copiedSpaceLastNonZeroMotion = transformedMotion;
            this.copiedSpacePortalMomentumGraceTicks = COPIED_SPACE_PORTAL_MOMENTUM_GRACE_TICKS;
            this.hasImpulse = true;
            return;
        }

        boolean nearPortal = isInsideOrNearPortal();
        if (nearPortal || this.copiedSpacePortalMomentumGraceTicks > 0) {
            preserveCopiedSpacePortalMomentum(postTickMotion, nearPortal);
            return;
        }

        if (this.horizontalCollision || this.verticalCollision || this.isOnGround()) {
            this.setDeltaMovement(Vector3d.ZERO);
        } else {
            // Match SpaceCube: restore pre-tick velocity so LivingEntity air resistance/friction cannot bleed momentum away in open air.
            this.setDeltaMovement(preTickMotion);
        }
    }

    private void preserveCopiedSpacePortalMomentum(Vector3d postTickMotion, boolean currentlyNearPortal) {
        Vector3d motion = postTickMotion.lengthSqr() > 0.0004D ? postTickMotion : this.getDeltaMovement();

        if (motion.lengthSqr() < 0.0004D && this.copiedSpaceLastNonZeroMotion.lengthSqr() > 0.0004D) {
            motion = this.copiedSpaceLastNonZeroMotion;
        }

        if (currentlyNearPortal) {
            this.copiedSpacePortalMomentumGraceTicks = COPIED_SPACE_PORTAL_MOMENTUM_GRACE_TICKS;
        } else if (this.copiedSpacePortalMomentumGraceTicks > 0) {
            this.copiedSpacePortalMomentumGraceTicks--;
        }

        // Preserve PortalMod's post-teleport transformed velocity while the copied Space Cube clears the portal plane.
        this.setDeltaMovement(motion);
        this.copiedSpaceLastNonZeroMotion = motion;
        this.hasImpulse = true;
        this.fallDistance = 0.0F;
    }

    private Direction getNearestPortalFacing() {
        if (this.level == null) {
            return null;
        }

        BlockPos center = this.blockPosition();
        Direction fallback = null;
        double bestDistance = Double.MAX_VALUE;

        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            BlockState state = this.level.getBlockState(pos);
            ResourceLocation id = state.getBlock().getRegistryName();
            if (id == null || !id.getPath().contains("portal")) {
                continue;
            }

            double distance = pos.distSqr(center);
            if (distance < bestDistance) {
                bestDistance = distance;
                fallback = getPortalFacingFromState(state);
            }
        }

        return fallback;
    }

    private Direction getPortalFacingFromState(BlockState state) {
        if (state.hasProperty(net.minecraft.state.properties.BlockStateProperties.FACING)) {
            return state.getValue(net.minecraft.state.properties.BlockStateProperties.FACING);
        }
        if (state.hasProperty(net.minecraft.state.properties.BlockStateProperties.HORIZONTAL_FACING)) {
            return state.getValue(net.minecraft.state.properties.BlockStateProperties.HORIZONTAL_FACING);
        }
        return null;
    }

    private boolean isInsideOrNearPortal() {
        if (this.level == null) {
            return false;
        }

        BlockPos center = this.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            BlockState state = this.level.getBlockState(pos);
            ResourceLocation id = state.getBlock().getRegistryName();
            if (id != null && id.getPath().contains("portal")) {
                return true;
            }
        }
        return false;
    }

    private void updateCopiedGravityVisualDirection() {
        if (this.isFizzling()) {
            return;
        }

        Direction nearbySurface = findNearestSolidSurfaceDirection();
        if (nearbySurface != null) {
            this.gravityDirection = nearbySurface;
            return;
        }

        if (this.isOnGround()) {
            this.gravityDirection = Direction.DOWN;
        }
    }

    public Direction getCopiedGravityDirectionForRender() {
        Direction worldDirection = this.gravityDirection == null ? Direction.DOWN : this.gravityDirection;
        Vector3d worldNormal = Vector3d.atLowerCornerOf(worldDirection.getNormal());
        Vector3d localNormal = GravityModCompat.worldToLocal(this, worldNormal);
        return localNormal.lengthSqr() <= 0.000001D
                ? worldDirection
                : Direction.getNearest(localNormal.x, localNormal.y, localNormal.z);
    }

    public int getCopiedGravityYawIndexForRender() {
        float yaw = Float.isFinite(this.yBodyRot) ? this.yBodyRot : this.yRot;
        return positiveMod(Math.round(yaw / 90.0F), 4);
    }

    private void applyGravityChangingProfile() {
        this.setNoGravity(true);
        this.fallDistance = 0.0F;
        updateCopiedGravityVisualDirection();

        if (this.isNearCubeDropperOrBelow()) {
            this.dropperExitTicks = 35;
        }

        if (this.dropperExitTicks > 0) {
            this.dropperExitTicks--;
            Vector3d motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x * 0.15D, Math.min(motion.y, -0.34D), motion.z * 0.15D);
            return;
        }

        if (this.horizontalCollision || this.verticalCollision || this.isOnGround()) {
            this.setDeltaMovement(Vector3d.ZERO);
            return;
        }

        Direction surface = findNearestSolidSurfaceDirection();
        if (surface != null) {
            this.gravityDirection = surface;
        } else if (this.isOnGround()) {
            this.gravityDirection = Direction.DOWN;
        }

        Vector3d normal = Vector3d.atLowerCornerOf(this.gravityDirection.getNormal());
        Vector3d motion = this.getDeltaMovement().add(normal.scale(surface != null ? 0.22D : 0.12D));

        if (motion.length() > 1.35D) {
            motion = motion.normalize().scale(1.35D);
        }

        this.setDeltaMovement(motion);
    }

    private void applyCopiedHoppingCubeProfile() {
        this.setNoGravity(false);

        if (isTopBlockedForCopiedHop()) {
            this.setDeltaMovement(GravityAwareCubeMotion.dampForBlockedTop(this));
            this.hasImpulse = true;
            this.copiedHopCooldown = 8;
            return;
        }

        if (this.copiedHopCooldown > 0) {
            this.copiedHopCooldown--;
            return;
        }

        CopiedViewInfo nearestViewer = getNearestViewingPlayerInfoForCopiedHop();
        if (nearestViewer == null) {
            Vector3d hop = chooseCopiedOutOfViewHopDirection();
            double y = 0.42D + this.random.nextDouble() * 0.25D;
            faceCopiedHopDirection(hop.x, hop.z);
            this.setDeltaMovement(GravityAwareCubeMotion.addLocalImpulse(
                    this, new Vector3d(hop.x, y, hop.z)));
            this.hasImpulse = true;
            this.copiedHopCooldown = 20 + this.random.nextInt(45);
        } else {
            this.copiedHopCooldown = 10;
        }
    }

    @Override
    public void rideTick() {
        super.rideTick();
        applyCopiedBunnyHeldFacingIfNeeded();
    }

    @Override
    public ActionResultType interactAt(PlayerEntity player, Vector3d pos, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (isCurrentlyCopiedBunnyCube() && IcePickConfig.isLiving(this)
                && !IcePickConfig.isFunctionalityDisabled(this) && isCarrotFood(stack)) {
            if (!this.level.isClientSide) {
                playCopiedBunnyEatFeedback();
                if (isGoldenCarrot(stack)) {
                    duplicateCopiedBunnyCube();
                }
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
            }
            return ActionResultType.sidedSuccess(this.level.isClientSide);
        }

        return ActionResultType.PASS;
    }

    public boolean hasNativeLivingCopiedProfile() {
        ResourceLocation copied = getCopiedEntityId();
        if (copied == null) return false;
        String path = copied.getPath();
        return "hopping_cube".equals(path) || "bunny_cube".equals(path);
    }

    private boolean isCurrentlyCopiedBunnyCube() {
        ResourceLocation copied = getCopiedEntityId();
        return copied != null && "bunny_cube".equals(copied.getPath());
    }

    private void applyCopiedBunnyHeldFacingIfNeeded() {
        if (!this.level.isClientSide
                || !(this.getVehicle() instanceof PlayerEntity)
                || !isCurrentlyCopiedBunnyCube()) {
            return;
        }

        float targetYaw = MathHelper.wrapDegrees(this.yRot + 180.0F);
        this.yRot = targetYaw;
        this.yRotO = targetYaw;
        this.yBodyRot = targetYaw;
        this.yBodyRotO = targetYaw;
        this.yHeadRot = targetYaw;
        this.yHeadRotO = targetYaw;
        this.copiedBunnyHeldFacingApplied = true;

        // Send the corrected real rotation after PortalMod's normal holding packet.
        PacketInit.INSTANCE.sendToServer(new CTestElementHoldingPacket(
                this.getId(),
                new Vec3(ModUtil.getOldPos(this)),
                new Vec3(this.position()),
                targetYaw,
                targetYaw));
    }

    private void restoreCopiedBunnyHeldFacingIfNeeded() {
        if (!this.copiedBunnyHeldFacingApplied) {
            return;
        }

        if (this.isPassenger() && isCurrentlyCopiedBunnyCube()) {
            return;
        }

        this.copiedBunnyHeldFacingApplied = false;
    }



    private void applyCopiedBunnyCubeProfile() {
        this.setNoGravity(false);

        ItemEntity carrotItem = getNearestGroundCarrotItemForCopiedBunny();
        if (carrotItem != null && this.distanceToSqr(carrotItem) <= BUNNY_CARROT_EAT_DISTANCE_SQR) {
            eatGroundCarrotForCopiedBunny(carrotItem);
            this.copiedHopCooldown = 8;
            return;
        }

        Entity target = getNearestBunnySpecialTargetPlayer();
        if (target == null) {
            target = carrotItem;
        }
        if (target == null) {
            target = getNearestCarrotPlayerForCopiedBunny();
        }
        if (target == null) {
            this.copiedHopCooldown = 10;
            return;
        }

        if (isTopBlockedForCopiedHop()) {
            this.setDeltaMovement(GravityAwareCubeMotion.dampForBlockedTop(this));
            this.hasImpulse = true;
            this.copiedHopCooldown = 8;
            return;
        }

        if (this.copiedHopCooldown > 0) {
            this.copiedHopCooldown--;
            return;
        }

        Vector3d toTargetWorld = target.getBoundingBox().getCenter().subtract(this.getBoundingBox().getCenter());
        Vector3d toTarget = GravityModCompat.worldToLocal(this, toTargetWorld);
        double distance = Math.max(0.001D, Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z));
        double x = (toTarget.x / distance) * 0.42D;
        double z = (toTarget.z / distance) * 0.42D;
        double y = 0.42D + this.random.nextDouble() * 0.18D;

        faceCopiedHopDirection(x, z);
        this.setDeltaMovement(GravityAwareCubeMotion.addLocalImpulse(
                this, new Vector3d(x, y, z)));
        this.hasImpulse = true;
        this.copiedHopCooldown = 14 + this.random.nextInt(25);
    }

    private boolean isTopBlockedForCopiedHop() {
        return GravityAwareCubeMotion.isTopBlocked(this);
    }

    private CopiedViewInfo getNearestViewingPlayerInfoForCopiedHop() {
        List<PlayerEntity> players = this.level.getEntitiesOfClass(PlayerEntity.class, this.getBoundingBox().inflate(HOPPING_PLAYER_SCAN_RADIUS));
        CopiedViewInfo closest = null;

        for (PlayerEntity player : players) {
            if (player.isSpectator()) continue;
            if (player.distanceTo(this) >= HOPPING_PLAYER_SCAN_RADIUS) continue;

            Vector3d eye = player.getEyePosition(1.0F);
            Vector3d look = player.getLookAngle().normalize();

            for (Vector3d sample : getCopiedVisibilitySamplePoints()) {
                Vector3d toSample = sample.subtract(eye);
                double distanceSqr = toSample.lengthSqr();
                if (distanceSqr < 0.0001D) continue;

                double dot = look.dot(toSample.normalize());
                if (dot > HOPPING_MAX_FOV_DOT && hasClearBlockSight(player, eye, sample)) {
                    if (closest == null || distanceSqr < closest.distanceSqr) {
                        closest = new CopiedViewInfo(player, eye, look, distanceSqr);
                    }
                }
            }
        }

        return closest;
    }

    private Vector3d chooseCopiedOutOfViewHopDirection() {
        List<PlayerEntity> players = this.level.getEntitiesOfClass(PlayerEntity.class, this.getBoundingBox().inflate(HOPPING_PLAYER_SCAN_RADIUS));
        PlayerEntity nearest = null;
        double nearestDistance = Double.MAX_VALUE;

        for (PlayerEntity player : players) {
            if (player.isSpectator()) continue;

            double distance = player.distanceToSqr(this);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = player;
            }
        }

        if (nearest == null) {
            return randomCopiedHopVector();
        }

        Vector3d eye = nearest.getEyePosition(1.0F);
        Vector3d look = GravityModCompat.worldToLocal(this, nearest.getLookAngle()).normalize();
        Vector3d toCubeWorld = this.getBoundingBox().getCenter().subtract(eye);
        Vector3d toCube = GravityModCompat.worldToLocal(this, toCubeWorld);
        Vector3d horizontalLook = new Vector3d(look.x, 0.0D, look.z);
        if (horizontalLook.lengthSqr() < 0.0001D) {
            return randomCopiedHopVector();
        }
        horizontalLook = horizontalLook.normalize();

        Vector3d horizontalToCube = new Vector3d(toCube.x, 0.0D, toCube.z);
        if (horizontalToCube.lengthSqr() < 0.0001D) {
            return randomCopiedHopVector();
        }

        Vector3d projectedOnLook = horizontalLook.scale(horizontalToCube.dot(horizontalLook));
        Vector3d awayFromViewLine = horizontalToCube.subtract(projectedOnLook);

        if (awayFromViewLine.lengthSqr() < 0.0001D) {
            awayFromViewLine = new Vector3d(-horizontalLook.z, 0.0D, horizontalLook.x);
            if (this.random.nextBoolean()) {
                awayFromViewLine = awayFromViewLine.scale(-1.0D);
            }
        }

        Vector3d preferred = awayFromViewLine.normalize();
        Vector3d random = randomCopiedHopVector().normalize().scale(0.18D);
        Vector3d hop = preferred.scale(0.50D).add(random);

        if (hop.lengthSqr() < 0.0001D) {
            return randomCopiedHopVector();
        }

        return hop.normalize().scale(0.55D);
    }

    private Vector3d randomCopiedHopVector() {
        double x = (this.random.nextDouble() - 0.5D) * 0.55D;
        double z = (this.random.nextDouble() - 0.5D) * 0.55D;
        if (Math.abs(x) < 0.0001D && Math.abs(z) < 0.0001D) {
            x = 0.35D;
        }
        return new Vector3d(x, 0.0D, z);
    }

    private Vector3d[] getCopiedVisibilitySamplePoints() {
        return GravityAwareCubeMotion.getVisibilitySamplePoints(this);
    }

    private boolean hasClearBlockSight(PlayerEntity player, Vector3d from, Vector3d to) {
        RayTraceContext context = new RayTraceContext(from, to,
                RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.NONE, player);
        BlockRayTraceResult result = this.level.clip(context);
        return result.getType() == RayTraceResult.Type.MISS;
    }

    private PlayerEntity getNearestBunnySpecialTargetPlayer() {
        List<PlayerEntity> players = this.level.getEntitiesOfClass(PlayerEntity.class, this.getBoundingBox().inflate(24.0D),
                player -> player != null && !player.isSpectator() && BUNNY_SPECIAL_TARGET_PLAYER.equals(player.getGameProfile().getName()));
        return players.stream().min(Comparator.comparingDouble(player -> this.distanceToSqr(player))).orElse(null);
    }

    private PlayerEntity getNearestCarrotPlayerForCopiedBunny() {
        List<PlayerEntity> players = this.level.getEntitiesOfClass(PlayerEntity.class, this.getBoundingBox().inflate(16.0D),
                player -> player != null && !player.isSpectator() && isHoldingCarrot(player));
        return players.stream().min(Comparator.comparingDouble(player -> this.distanceToSqr(player))).orElse(null);
    }

    private ItemEntity getNearestGroundCarrotItemForCopiedBunny() {
        List<ItemEntity> carrots = this.level.getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(BUNNY_CARROT_ITEM_SEARCH_RANGE),
                item -> item != null && item.isAlive() && isCarrotFood(item.getItem()));
        return carrots.stream().min(Comparator.comparingDouble(item -> this.distanceToSqr(item))).orElse(null);
    }

    private boolean isHoldingCarrot(PlayerEntity player) {
        return isCarrotFood(player.getMainHandItem()) || isCarrotFood(player.getOffhandItem());
    }

    private static boolean isCarrotFood(ItemStack stack) {
        return isCarrot(stack) || isGoldenCarrot(stack);
    }

    private static boolean isCarrot(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() == Items.CARROT;
    }

    private static boolean isGoldenCarrot(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() == Items.GOLDEN_CARROT;
    }

    private void eatGroundCarrotForCopiedBunny(ItemEntity carrotItem) {
        if (carrotItem == null || !carrotItem.isAlive()) {
            return;
        }

        ItemStack stack = carrotItem.getItem();
        if (!isCarrotFood(stack)) {
            return;
        }

        playCopiedBunnyEatFeedback();
        if (isGoldenCarrot(stack)) {
            duplicateCopiedBunnyCube();
        }
        stack.shrink(1);

        if (stack.isEmpty()) {
            carrotItem.remove();
        } else {
            carrotItem.setItem(stack);
        }
    }

    private void playCopiedBunnyEatFeedback() {
        this.level.playSound(
                null,
                this.getX(),
                this.getY(),
                this.getZ(),
                SoundEvents.GENERIC_EAT,
                SoundCategory.NEUTRAL,
                0.75F,
                1.15F + (this.random.nextFloat() * 0.20F)
        );

        if (this.level instanceof ServerWorld) {
            ((ServerWorld) this.level).sendParticles(
                    ParticleTypes.HEART,
                    this.getX(),
                    this.getY() + 0.85D,
                    this.getZ(),
                    6,
                    0.28D,
                    0.28D,
                    0.28D,
                    0.02D
            );
        }
    }

    private void duplicateCopiedBunnyCube() {
        BunnyCube duplicate = EntityInit.BUNNY_CUBE.get().create(this.level);
        if (duplicate == null) {
            return;
        }

        GravityModCompat.copyDirection(this, duplicate, true);

        Vector3d localOffset = new Vector3d(
                (this.random.nextDouble() - 0.5D) * 0.6D,
                0.0D,
                (this.random.nextDouble() - 0.5D) * 0.6D);
        Vector3d worldOffset = GravityModCompat.localToWorld(this, localOffset);
        Vector3d spawnPosition = this.position().add(worldOffset);
        duplicate.moveTo(spawnPosition.x, spawnPosition.y, spawnPosition.z, this.yRot, this.xRot);

        Vector3d localMotion = new Vector3d(
                (this.random.nextDouble() - 0.5D) * 0.18D,
                0.28D,
                (this.random.nextDouble() - 0.5D) * 0.18D);
        duplicate.setDeltaMovement(GravityModCompat.localToWorld(this, localMotion));
        duplicate.hasImpulse = true;
        this.level.addFreshEntity(duplicate);
    }

    private void faceCopiedHopDirection(double x, double z) {
        if (Math.abs(x) < 0.0001D && Math.abs(z) < 0.0001D) {
            return;
        }

        float targetYaw = (float)(net.minecraft.util.math.MathHelper.atan2(z, x) * (180.0D / Math.PI)) - 90.0F;
        this.yRot = targetYaw;
        this.yRotO = targetYaw;
    }


    private void applyCopiedEvilCompanionCubeProfile() {
        this.setNoGravity(false);
        resetCopiedResizeGrabStateIfNeeded();

        if (this.isPassenger()) {
            return;
        }

        PlayerEntity target = getCopiedEvilNearestTargetPlayer();
        if (target == null) {
            this.copiedHopCooldown = Math.min(this.copiedHopCooldown, 12);
            return;
        }

        tryCopiedEvilAttack(target);

        if (isCopiedHopTopBlocked()) {
            this.setDeltaMovement(GravityAwareCubeMotion.dampForBlockedTop(this));
            this.hasImpulse = true;
            this.copiedHopCooldown = 8;
            return;
        }

        if (this.copiedHopCooldown > 0) {
            this.copiedHopCooldown--;
            return;
        }

        Vector3d toPlayerWorld = target.getBoundingBox().getCenter().subtract(this.getBoundingBox().getCenter());
        Vector3d toPlayer = GravityModCompat.worldToLocal(this, toPlayerWorld);
        double distance = Math.max(0.001D, Math.sqrt(toPlayer.x * toPlayer.x + toPlayer.z * toPlayer.z));
        double x = (toPlayer.x / distance) * COPIED_EVIL_HOP_HORIZONTAL_SPEED;
        double z = (toPlayer.z / distance) * COPIED_EVIL_HOP_HORIZONTAL_SPEED;
        double y = COPIED_EVIL_HOP_VERTICAL_SPEED + this.random.nextDouble() * 0.10D;

        faceCopiedHopDirection(x, z);
        this.setDeltaMovement(GravityAwareCubeMotion.addLocalImpulse(
                this, new Vector3d(x, y, z)));
        this.hasImpulse = true;
        this.copiedHopCooldown = COPIED_EVIL_MIN_HOP_COOLDOWN + this.random.nextInt(COPIED_EVIL_RANDOM_HOP_COOLDOWN);
    }

    private void tryCopiedEvilAttack(PlayerEntity target) {
        if (this.copiedEvilAttackCooldown > 0 || target == null || target.isSpectator() || !target.isAlive()) {
            return;
        }

        AxisAlignedBB attackBox = this.getBoundingBox().inflate(0.35D, 0.25D, 0.35D);
        if (attackBox.intersects(target.getBoundingBox())) {
            target.hurt(DamageSource.GENERIC, COPIED_EVIL_ATTACK_DAMAGE);
            this.copiedEvilAttackCooldown = COPIED_EVIL_ATTACK_COOLDOWN_TICKS;
        }
    }

    private PlayerEntity getCopiedEvilNearestTargetPlayer() {
        List<PlayerEntity> players = this.level.getEntitiesOfClass(PlayerEntity.class, this.getBoundingBox().inflate(COPIED_EVIL_TARGET_RANGE),
                player -> player != null && !player.isSpectator() && player.isAlive());
        return players.stream().min(Comparator.comparingDouble(player -> this.distanceToSqr(player))).orElse(null);
    }

    private boolean isCopiedHopTopBlocked() {
        return GravityAwareCubeMotion.isTopBlocked(this);
    }

    private boolean handleCopiedElementalTouchEffects() {
        if (isCopiedFireProfile()) {
            return fizzleTouchedIceTargets();
        }

        if (isCopiedIceProfile() && isTouchingFireCube()) {
            this.onTouchingFizzler();
            return true;
        }

        return false;
    }

    private boolean fizzleTouchedIceTargets() {
        final double contactTolerance = 0.04D;
        AxisAlignedBB physicalBounds = ModelCubeCollisionResolver.getPhysicalBounds(this);
        AxisAlignedBB checkBox = (physicalBounds == null ? this.getBoundingBox() : physicalBounds)
                .inflate(0.75D + contactTolerance);
        List<Entity> iceTargets = this.level.getEntities(this, checkBox, entity -> {
            if (!entity.isAlive() || !(entity instanceof Cube)
                    || IcePickConfig.isFunctionalityDisabled(entity)) return false;
            boolean iceProfile = entity instanceof IceCube
                    ? !((IceCube) entity).isFizzling()
                    : entity instanceof CopyCubeBase
                    && !((CopyCubeBase) entity).isFizzling()
                    && ((CopyCubeBase) entity).isCopiedIceProfile();
            return iceProfile && ModelCubeCollisionResolver.arePhysicalBodiesTouching(
                    this, (Cube) entity, contactTolerance);
        });

        boolean fizzledAny = false;
        for (Entity target : iceTargets) {
            ((Cube) target).onTouchingFizzler();
            fizzledAny = true;
        }

        return fizzledAny;
    }

    private boolean isTouchingWater() {
        AxisAlignedBB box = this.getBoundingBox().inflate(0.03D);
        int minX = net.minecraft.util.math.MathHelper.floor(box.minX);
        int minY = net.minecraft.util.math.MathHelper.floor(box.minY);
        int minZ = net.minecraft.util.math.MathHelper.floor(box.minZ);
        int maxX = net.minecraft.util.math.MathHelper.floor(box.maxX);
        int maxY = net.minecraft.util.math.MathHelper.floor(box.maxY);
        int maxZ = net.minecraft.util.math.MathHelper.floor(box.maxZ);

        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutable.set(x, y, z);
                    FluidState fluidState = this.level.getFluidState(mutable);
                    if (fluidState.is(FluidTags.WATER)) return true;
                    if (this.level.getBlockState(mutable).getBlock() == net.minecraft.block.Blocks.WATER) return true;
                }
            }
        }

        return false;
    }

    private boolean isTouchingFireCube() {
        final double contactTolerance = 0.04D;
        AxisAlignedBB physicalBounds = ModelCubeCollisionResolver.getPhysicalBounds(this);
        AxisAlignedBB checkBox = (physicalBounds == null ? this.getBoundingBox() : physicalBounds)
                .inflate(0.75D + contactTolerance);
        List<Entity> fireCubes = this.level.getEntities(this, checkBox, entity -> {
            if (!entity.isAlive() || !(entity instanceof Cube)
                    || IcePickConfig.isFunctionalityDisabled(entity)) return false;
            boolean fireProfile = entity instanceof FireCube
                    ? !((FireCube) entity).isFizzling()
                    : entity instanceof CopyCubeBase
                    && !((CopyCubeBase) entity).isFizzling()
                    && ((CopyCubeBase) entity).isCopiedFireProfile();
            return fireProfile && ModelCubeCollisionResolver.arePhysicalBodiesTouching(
                    this, (Cube) entity, contactTolerance);
        });
        return !fireCubes.isEmpty();
    }

    private boolean isNearCubeDropperOrBelow() {
        BlockPos center = this.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 5, 1))) {
            BlockState state = this.level.getBlockState(pos);
            ResourceLocation id = state.getBlock().getRegistryName();
            if (id != null && (id.getPath().contains("cube_dropper") || id.getPath().contains("dropper"))) {
                return true;
            }
        }
        return false;
    }

    private Direction findNearestSolidSurfaceDirection() {
        Vector3d center = this.getBoundingBox().getCenter();
        Direction closestDirection = null;
        double closestDistanceSq = COPIED_GRAVITY_SURFACE_SCAN_DISTANCE * COPIED_GRAVITY_SURFACE_SCAN_DISTANCE + 0.0001D;

        for (Direction direction : Direction.values()) {
            Vector3d normal = Vector3d.atLowerCornerOf(direction.getNormal());
            Vector3d end = center.add(normal.scale(COPIED_GRAVITY_SURFACE_SCAN_DISTANCE));

            BlockRayTraceResult result = this.level.clip(new RayTraceContext(
                    center, end, RayTraceContext.BlockMode.COLLIDER, RayTraceContext.FluidMode.NONE, this));

            if (result.getType() == RayTraceResult.Type.BLOCK) {
                BlockState hitState = this.level.getBlockState(result.getBlockPos());

                /* Exact-copy gravity behavior: when the Copy Cube is currently copying a Gravity Changing Cube. */
                if (isCopiedGravitySurfaceIgnored(hitState)) {
                    continue;
                }

                double distanceSq = center.distanceToSqr(result.getLocation());
                if (distanceSq < closestDistanceSq) {
                    closestDistanceSq = distanceSq;
                    closestDirection = direction;
                }
            }
        }

        return closestDirection;
    }

    private boolean isCopiedGravitySurfaceIgnored(BlockState state) {
        if (state == null || state.getBlock() == null) {
            return false;
        }

        ResourceLocation id = state.getBlock().getRegistryName();
        if (id == null) {
            return false;
        }

        /* Blacklist entries can be pulled from; whitelist entries are ignored. */
        if (GlacierConfig.isGravityChangeImmunityBlacklisted(id)
                || isGravityChangeImmunityDatapackBlacklisted(state)) {
            return false;
        }

        if (GlacierConfig.isGravityChangeImmunityWhitelisted(id)
                || isGravityChangeImmunityDatapackWhitelisted(state)) {
            return true;
        }

        String namespace = id.getNamespace();
        String path = id.getPath();

        if (isPortalModNamespace(namespace) && (path.contains("cube_dropper") || path.contains("dropper"))) {
            return true;
        }

        if (path.contains("platform_beam") || (path.contains("platform") && path.contains("beam"))) {
            return true;
        }

        return path.contains("frame");
    }

    private boolean isGravityChangeImmunityDatapackWhitelisted(BlockState state) {
        return hasBlockTag(state, GRAVITY_CHANGE_IMMUNITY_TAG)
                || hasBlockTag(state, GRAVITY_CHANGE_IMMUNITY_WHITELIST_TAG)
                || hasBlockTag(state, GRAVITY_CHANGE_IMMUNITY_NESTED_WHITELIST_TAG);
    }

    private boolean isGravityChangeImmunityDatapackBlacklisted(BlockState state) {
        return hasBlockTag(state, GRAVITY_CHANGE_IMMUNITY_BLACKLIST_TAG)
                || hasBlockTag(state, GRAVITY_CHANGE_IMMUNITY_NESTED_BLACKLIST_TAG);
    }

    private boolean hasBlockTag(BlockState state, ResourceLocation tagId) {
        if (state == null || state.getBlock() == null || tagId == null) {
            return false;
        }

        try {
            ITag<Block> tag = BlockTags.getAllTags().getTag(tagId);
            return tag != null && tag.contains(state.getBlock());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean isPortalModNamespace(String namespace) {
        return namespace != null && namespace.contains("portal");
    }

    @Override
    public boolean shouldCheckForFizzlers() {
        // A copied fizzle-proof cube must still run its special-cube scan so it can react to the fizzle-proof-only fizzler.
        if (isCopiedFizzleProofProfile()) {
            return !this.isFizzling();
        }
        return super.shouldCheckForFizzlers();
    }

    @Override
    public void checkForFizzlers(Entity entity) {
        if (resetIfInsideCopyCubeResetField(entity)) {
            return;
        }

        if (isCopiedDyedCubeProfile()) {
            checkForFizzlersAsDyedCube(entity);
            return;
        }

        if (!isCopiedFizzleProofProfile()) {
            super.checkForFizzlers(entity);
            return;
        }

        AxisAlignedBB oldBox = this.boundingBoxAtPos(entity, ModUtil.getOldPos(entity));
        AxisAlignedBB movementBox = entity.getBoundingBox().minmax(oldBox);
        Stream<BlockPos> collidedPositions = BlockPos.betweenClosedStream(movementBox);

        collidedPositions.forEach(pos -> {
            BlockState state = entity.level.getBlockState(pos);
            if (isInsideFizzleProofCubeFizzler(pos, state, movementBox)) {
                this.onTouchingFizzler();
            }
        });
    }


    private boolean resetIfInsideCopyCubeResetField(Entity entity) {
        AxisAlignedBB oldBox = this.boundingBoxAtPos(entity, ModUtil.getOldPos(entity));
        AxisAlignedBB movementBox = entity.getBoundingBox().minmax(oldBox);

        boolean insideResetField = BlockPos.betweenClosedStream(movementBox).anyMatch(pos -> {
            BlockState state = entity.level.getBlockState(pos);
            Block block = state.getBlock();

            if (block instanceof CopyCubeResetFieldBlock) {
                return ((CopyCubeResetFieldBlock) block).isInsideField(movementBox, pos, state);
            }

            if (block instanceof CopyCubeResetEmitterBlock) {
                return ((CopyCubeResetEmitterBlock) block).isInsideField(movementBox, pos, state);
            }

            if (block instanceof CombinationFizzlerFieldBlock
                    && state.hasProperty(CombinationFizzlerFieldBlock.MODE)
                    && state.getValue(CombinationFizzlerFieldBlock.MODE) == CombinationFizzlerMode.COPY_CUBE_RESET) {
                return ((CombinationFizzlerFieldBlock) block).isInsideField(movementBox, pos, state);
            }

            if (block instanceof CombinationFizzlerEmitterBlock
                    && state.hasProperty(CombinationFizzlerEmitterBlock.MODE)
                    && state.getValue(CombinationFizzlerEmitterBlock.MODE) == CombinationFizzlerMode.COPY_CUBE_RESET) {
                return ((CombinationFizzlerEmitterBlock) block).isInsideField(movementBox, pos, state);
            }

            return false;
        });

        if (insideResetField) {
            if (IcePickConfig.ignoresCopyReset(this)) {
                if (!this.isFizzling()) this.onTouchingFizzler();
            } else {
                this.resetCopiedState();
            }
            return true;
        }

        return false;
    }

    private boolean isInsideCopyCubeResetSuppressionBoundary() {
        if (this.level == null) {
            return false;
        }

        // Same idea as the sensor edge buffer: the actual reset field still resets normally.
        AxisAlignedBB suppressionBox = this.getBoundingBox().inflate(1.0D);

        return BlockPos.betweenClosedStream(suppressionBox).anyMatch(pos -> {
            BlockState state = this.level.getBlockState(pos);
            Block block = state.getBlock();

            if (block instanceof CopyCubeResetFieldBlock) {
                return ((CopyCubeResetFieldBlock) block).isInsideField(suppressionBox, pos, state);
            }

            if (block instanceof CopyCubeResetEmitterBlock) {
                return ((CopyCubeResetEmitterBlock) block).isInsideField(suppressionBox, pos, state);
            }

            if (block instanceof CombinationFizzlerFieldBlock
                    && state.hasProperty(CombinationFizzlerFieldBlock.MODE)
                    && state.getValue(CombinationFizzlerFieldBlock.MODE) == CombinationFizzlerMode.COPY_CUBE_RESET) {
                return ((CombinationFizzlerFieldBlock) block).isInsideField(suppressionBox, pos, state);
            }

            if (block instanceof CombinationFizzlerEmitterBlock
                    && state.hasProperty(CombinationFizzlerEmitterBlock.MODE)
                    && state.getValue(CombinationFizzlerEmitterBlock.MODE) == CombinationFizzlerMode.COPY_CUBE_RESET) {
                return ((CombinationFizzlerEmitterBlock) block).isInsideField(suppressionBox, pos, state);
            }

            return false;
        });
    }

    private void checkForFizzlersAsDyedCube(Entity entity) {
        AxisAlignedBB oldBox = this.boundingBoxAtPos(entity, ModUtil.getOldPos(entity));
        AxisAlignedBB movementBox = entity.getBoundingBox().minmax(oldBox);

        boolean shouldFizzle = BlockPos.betweenClosedStream(movementBox).anyMatch(pos -> {
            BlockState state = entity.level.getBlockState(pos);
            Block block = state.getBlock();
            if (block instanceof DyeableFizzlerFieldBlock || block instanceof DyeableFizzlerEmitterBlock) {
                return DyedFizzlerContactUtil.shouldFizzleColoredCube(this, pos, state, movementBox);
            }
            return this.isInsideFizzler(pos, state, movementBox);
        });

        if (shouldFizzle) {
            this.onTouchingFizzler();
        }
    }

    private boolean isInsideFizzleProofCubeFizzler(BlockPos pos, BlockState state, AxisAlignedBB box) {
        Block block = state.getBlock();

        if (block instanceof FizzleProofCubeFizzlerFieldBlock) {
            return ((FizzleProofCubeFizzlerFieldBlock) block).isInsideField(box, pos, state);
        }

        if (block instanceof FizzleProofCubeFizzlerEmitterBlock) {
            return ((FizzleProofCubeFizzlerEmitterBlock) block).isInsideField(box, pos, state);
        }

        if (block instanceof CombinationFizzlerFieldBlock
                && state.hasProperty(CombinationFizzlerFieldBlock.MODE)
                && state.getValue(CombinationFizzlerFieldBlock.MODE) == CombinationFizzlerMode.FIZZLE_PROOF_CUBE) {
            return ((CombinationFizzlerFieldBlock) block).isInsideField(box, pos, state);
        }

        if (block instanceof CombinationFizzlerEmitterBlock
                && state.hasProperty(CombinationFizzlerEmitterBlock.MODE)
                && state.getValue(CombinationFizzlerEmitterBlock.MODE) == CombinationFizzlerMode.FIZZLE_PROOF_CUBE) {
            return ((CombinationFizzlerEmitterBlock) block).isInsideField(box, pos, state);
        }

        return false;
    }

    public boolean isCopiedGlassCubeProfile() {
        String copiedGlassId = getCopiedGlassCubeProfileId();
        return "glass_cube".equals(copiedGlassId)
                || (copiedGlassId != null && copiedGlassId.endsWith("_stained_glass_cube"));
    }

    public boolean isCopiedReflectiveGlassCubeProfile() {
        return "reflective_glass_cube".equals(getCopiedGlassCubeProfileId());
    }

    public boolean isCopiedGlassHeadShatterProfile() {
        return isCopiedGlassCubeProfile() || isCopiedReflectiveGlassCubeProfile();
    }

    public boolean isCopiedWireMeshCubeProfile() {
        ResourceLocation copied = getCopiedEntityId();
        if (copied == null || !"glacier".equals(copied.getNamespace())) {
            return false;
        }
        return isWireMeshCubePath(copied.getPath());
    }

    private static boolean isWireMeshCubePath(String path) {
        return "wire_mesh_cube".equals(path) || "dirty_wire_mesh_cube".equals(path);
    }

    public boolean isCopiedLaserPassThroughProfile() {
        return isCopiedGlassCubeProfile() || isCopiedWireMeshCubeProfile();
    }

    private String getCopiedGlassCubeProfileId() {
        String fromEntity = getGlassCubeProfileIdFromEntity(getCopiedEntityId());
        if (fromEntity != null) {
            return fromEntity;
        }
        return getGlassCubeProfileIdFromTexture(getRenderTexture());
    }

    private static String getGlassCubeProfileIdFromEntity(ResourceLocation copiedEntityId) {
        if (copiedEntityId == null || !"glacier".equals(copiedEntityId.getNamespace())) {
            return null;
        }
        return normalizeCopiedGlassCubeProfileId(copiedEntityId.getPath());
    }

    private static String getGlassCubeProfileIdFromTexture(ResourceLocation copiedTexture) {
        if (copiedTexture == null || !"glacier".equals(copiedTexture.getNamespace())) {
            return null;
        }
        String path = copiedTexture.getPath();
        if (path == null || !path.startsWith("textures/entity/cube/") || !path.endsWith(".png")) {
            return null;
        }
        String stem = path.substring("textures/entity/cube/".length(), path.length() - ".png".length());
        if (stem.endsWith("_solid")) {
            stem = stem.substring(0, stem.length() - "_solid".length());
        } else if (stem.endsWith("_glass")) {
            stem = stem.substring(0, stem.length() - "_glass".length());
        } else if (stem.endsWith("_active_glow")) {
            stem = stem.substring(0, stem.length() - "_active_glow".length());
        } else if (stem.endsWith("_glow")) {
            stem = stem.substring(0, stem.length() - "_glow".length());
        }
        return normalizeCopiedGlassCubeProfileId(stem);
    }

    private static String normalizeCopiedGlassCubeProfileId(String path) {
        if (path == null) {
            return null;
        }
        if ("glass_cube".equals(path)
                || "reflective_glass_cube".equals(path)
                || path.endsWith("_stained_glass_cube")) {
            return path;
        }
        return null;
    }

    public boolean isCopiedSchrodingersCubeProfile() {
        return isSchrodingersCubeType(getCopiedEntityId());
    }

    private boolean isSchrodingersCubeType(ResourceLocation typeId) {
        return typeId != null && "glacier".equals(typeId.getNamespace()) && "schrodingers_cube".equals(typeId.getPath());
    }

    private void copySchrodingerChannelFromSource(Entity sourceCube) {
        if (!(sourceCube instanceof SchrodingersCube)) {
            clearCopiedSchrodingerState();
            return;
        }

        SchrodingersCube schrodinger = (SchrodingersCube) sourceCube;
        String channel = schrodinger.getSchrodingerChannel();
        channel = channel == null ? "" : channel.trim();
        String previousChannel = getCopiedSchrodingerChannel();

        this.entityData.set(COPIED_SCHRODINGER_CHANNEL, channel);
        if (channel.isEmpty()) {
            this.entityData.set(COPIED_SCHRODINGER_LINK_ORDER, 0);
            return;
        }

        /* A copied Schrödinger Cube joins the same channel as the source cube it touched, but it must get its own link order. */
        if (!channel.equals(previousChannel) || getCopiedSchrodingerLinkOrder() <= 0) {
            assignNewCopiedSchrodingerLinkOrder();
        }
    }

    private void clearCopiedSchrodingerState() {
        this.entityData.set(COPIED_SCHRODINGER_CHANNEL, "");
        this.entityData.set(COPIED_SCHRODINGER_LINK_ORDER, 0);
    }

    public String getCopiedSchrodingerChannel() {
        return sanitizeCopiedSchrodingerChannel(this.entityData.get(COPIED_SCHRODINGER_CHANNEL));
    }

    /** Hammer-managed channel assignment for a Copy Cube using the Schrödinger profile. */
    public void setCopiedSchrodingerChannel(String channel) {
        if (!isCopiedSchrodingersCubeProfile()) {
            clearCopiedSchrodingerState();
            return;
        }
        String sanitized = sanitizeCopiedSchrodingerChannel(channel);
        this.entityData.set(COPIED_SCHRODINGER_CHANNEL, sanitized);
        if (sanitized.isEmpty()) {
            this.entityData.set(COPIED_SCHRODINGER_LINK_ORDER, 0);
        } else {
            assignNewCopiedSchrodingerLinkOrder();
        }
    }

    private static String sanitizeCopiedSchrodingerChannel(String channel) {
        String normalized = channel == null ? "" : channel.trim();
        return normalized.length() > 16 ? normalized.substring(0, 16) : normalized;
    }

    public boolean hasCopiedSchrodingerChannel() {
        return !getCopiedSchrodingerChannel().isEmpty();
    }

    public int getCopiedSchrodingerLinkOrder() {
        Integer order = this.entityData.get(COPIED_SCHRODINGER_LINK_ORDER);
        return order == null ? 0 : Math.max(0, order);
    }

    private void assignNewCopiedSchrodingerLinkOrder() {
        if (this.level == null || !hasCopiedSchrodingerChannel()) {
            this.entityData.set(COPIED_SCHRODINGER_LINK_ORDER, 0);
            return;
        }

        String channel = getCopiedSchrodingerChannel();
        int maxOrder = 0;
        AxisAlignedBB search = this.getBoundingBox().inflate(COPIED_SCHRODINGER_LINK_SEARCH_RANGE);
        List<Entity> linked = this.level.getEntities(this, search, entity ->
                entity != null
                        && entity.isAlive()
                        && isSchrodingerNetworkEntity(entity)
                        && channel.equals(getSchrodingerChannelFromNetworkEntity(entity)));

        for (Entity entity : linked) {
            int order = getSchrodingerLinkOrderFromNetworkEntity(entity);
            if (order > maxOrder) {
                maxOrder = order;
            }
        }

        if (maxOrder < 0 || maxOrder >= Integer.MAX_VALUE) {
            maxOrder = 0;
        }
        this.entityData.set(COPIED_SCHRODINGER_LINK_ORDER, maxOrder + 1);
    }

    private boolean isSchrodingerNetworkEntity(Entity entity) {
        if (entity instanceof SchrodingersCube) {
            SchrodingersCube cube = (SchrodingersCube) entity;
            return cube.hasSchrodingerChannel()
                    && !cube.isFizzling()
                    && !IcePickConfig.isFunctionalityDisabled(cube);
        }
        if (entity instanceof CopyCubeBase) {
            CopyCubeBase copy = (CopyCubeBase) entity;
            return copy.isCopiedSchrodingersCubeProfile()
                    && copy.hasCopiedSchrodingerChannel()
                    && !copy.isFizzling()
                    && !IcePickConfig.isFunctionalityDisabled(copy);
        }
        return false;
    }

    private String getSchrodingerChannelFromNetworkEntity(Entity entity) {
        if (entity instanceof SchrodingersCube) {
            return ((SchrodingersCube) entity).getSchrodingerChannel();
        }
        if (entity instanceof CopyCubeBase) {
            return ((CopyCubeBase) entity).getCopiedSchrodingerChannel();
        }
        return "";
    }

    private int getSchrodingerLinkOrderFromNetworkEntity(Entity entity) {
        if (entity instanceof SchrodingersCube) {
            return ((SchrodingersCube) entity).getSchrodingerLinkOrder();
        }
        if (entity instanceof CopyCubeBase) {
            return ((CopyCubeBase) entity).getCopiedSchrodingerLinkOrder();
        }
        return 0;
    }

    private boolean shouldCopiedGlassCubeShatter(boolean wasGroundedBeforeTick, double previousFallSpeedBeforeTick) {
        return isCopiedGlassHeadShatterProfile()
                && this.isOnGround()
                && !wasGroundedBeforeTick
                && previousFallSpeedBeforeTick < -COPIED_GLASS_SHATTER_FALL_SPEED
                && !isCopiedGlassLandingOnSoftSurface();
    }

    private boolean isCopiedGlassLandingOnSoftSurface() {
        return GlassCube.isGlassCubeSoftLanding(this);
    }

    private boolean isCopiedGlassLandingOnSlimeSurface() {
        return GlassCube.isGlassCubeLandingOnSlime(this);
    }

    private void bounceCopiedGlassCubeFromSlime(double previousFallSpeedBeforeTick) {
        double bounceY = Math.min(1.25D, Math.max(0.25D, -previousFallSpeedBeforeTick * 0.85D));
        Vector3d localMotion = GravityModCompat.worldToLocal(this, this.getDeltaMovement());
        Vector3d localBounce = new Vector3d(localMotion.x * 0.9D, bounceY, localMotion.z * 0.9D);
        this.setDeltaMovement(GravityModCompat.localToWorld(this, localBounce));
        this.fallDistance = 0.0F;
        this.hasImpulse = true;
    }

    private void shatterCopiedGlassCube() {
        this.level.playSound(null,
                this.getX(), this.getY(), this.getZ(),
                SoundEvents.GLASS_BREAK,
                SoundCategory.NEUTRAL,
                0.95F,
                0.92F + this.random.nextFloat() * 0.16F);
        spawnCopiedGlassShatterParticles();
        this.remove();
    }

    private void spawnCopiedGlassShatterParticles() {
        if (!(this.level instanceof ServerWorld)) {
            return;
        }

        ServerWorld serverWorld = (ServerWorld)this.level;
        serverWorld.sendParticles(
                new BlockParticleData(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()),
                this.getX(), this.getY(0.5D), this.getZ(),
                64,
                0.42D, 0.42D, 0.42D,
                0.085D);
    }

    public boolean isCopiedFizzleProofProfile() {
        ResourceLocation copied = getCopiedEntityId();
        return copied != null && copied.getPath().contains("fizzle_proof_cube");
    }

    public boolean isCopiedSpaceProfile() {
        ResourceLocation copied = getCopiedEntityId();
        return copied != null && copied.getPath().contains("space_cube");
    }

    public boolean isCopiedOrbitCubeProfile() {
        ResourceLocation copied = getCopiedEntityId();
        return copied != null
                && "glacier".equals(copied.getNamespace())
                && "orbit_cube".equals(copied.getPath());
    }

    public boolean isCopiedRedirectionCubeProfile() {
        ResourceLocation copied = getCopiedEntityId();
        return copied != null && (copied.getPath().contains("redirection_cube") || "schrodingers_cube".equals(copied.getPath()));
    }

    public void markRedirectionCopyActive() {
        if (isCopiedRedirectionCubeProfile()) {
            this.copiedRedirectionActiveTicks = COPIED_REDIRECTION_ACTIVE_TICKS;
        }
    }

    public boolean isCopiedRedirectionCopyActive() {
        return isCopiedRedirectionCubeProfile() && this.copiedRedirectionActiveTicks > 0;
    }

    @Override
    public boolean isActive() {
        return isCopiedRedirectionCopyActive() || super.isActive();
    }

    public Vector3d getLaserDirectionVector() {
        GravityModCompat.CubeRigidTransform rigid = getCopiedRedirectionLaserRigidTransform();
        Vector3d worldDirection = copiedRedirectionModelLocalToWorld(new Vector3d(0.0D, 0.0D, 1.0D), rigid);
        return worldDirection.lengthSqr() < 0.000001D
                ? new Vector3d(0.0D, 0.0D, 1.0D)
                : worldDirection.normalize();
    }

    public Vector3d getLaserVisualCenterPosition() {
        Vector3d localCenterOffset = new Vector3d(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        return this.position().add(GravityModCompat.localToWorld(this, localCenterOffset));
    }

    private Vector3d getCopiedRedirectionLaserVisualCenterPosition(GravityModCompat.CubeRigidTransform rigid) {
        if (isUsableCopiedRedirectionRigidTransform(rigid)) {
            return rigid.center;
        }
        Vector3d localCenterOffset = new Vector3d(0.0D, this.getBbHeight() * 0.5D, 0.0D);
        return this.position().add(GravityModCompat.localToWorld(this, localCenterOffset));
    }

    public Vector3d getLaserOutputPosition(Vector3d direction) {
        Vector3d dir = direction.lengthSqr() <= 0.000001D ? getLaserDirectionVector() : direction.normalize();
        return getLaserModelSurfacePoint(dir);
    }

    public Optional<Vector3d> clipLaserModel(Vector3d worldStart, Vector3d worldEnd) {
        GravityModCompat.CubeRigidTransform rigid = getCopiedRedirectionLaserRigidTransform();
        Vector3d center = getCopiedRedirectionLaserVisualCenterPosition(rigid);
        Vector3d localStart = worldToCopiedRedirectionModelLocal(worldStart.subtract(center), rigid);
        Vector3d localEnd = worldToCopiedRedirectionModelLocal(worldEnd.subtract(center), rigid);

        Optional<Vector3d> localHit = clipCopiedRedirectionLocalBox(
                localStart,
                localEnd,
                COPIED_REDIRECTION_MODEL_HALF_WIDTH,
                COPIED_REDIRECTION_MODEL_HALF_HEIGHT,
                COPIED_REDIRECTION_MODEL_HALF_WIDTH);

        return localHit.map(local -> {
            Vector3d localDirection = localEnd.subtract(localStart);
            if (localDirection.lengthSqr() > 0.000001D) {
                local = local.add(localDirection.normalize().scale(COPIED_REDIRECTION_MODEL_EDGE_INSET));
            }
            return copiedRedirectionModelLocalToWorld(local, rigid).add(center);
        });
    }

    public Vector3d getLaserModelSurfacePoint(Vector3d worldDirection) {
        GravityModCompat.CubeRigidTransform rigid = getCopiedRedirectionLaserRigidTransform();
        Vector3d dir = worldDirection.lengthSqr() <= 0.000001D
                ? copiedRedirectionModelLocalToWorld(new Vector3d(0.0D, 0.0D, 1.0D), rigid).normalize()
                : worldDirection.normalize();
        Vector3d localDir = worldToCopiedRedirectionModelLocal(dir, rigid);

        double t = Double.POSITIVE_INFINITY;
        if (Math.abs(localDir.x) > 0.000001D) {
            t = Math.min(t, COPIED_REDIRECTION_MODEL_HALF_WIDTH / Math.abs(localDir.x));
        }
        if (Math.abs(localDir.y) > 0.000001D) {
            t = Math.min(t, COPIED_REDIRECTION_MODEL_HALF_HEIGHT / Math.abs(localDir.y));
        }
        if (Math.abs(localDir.z) > 0.000001D) {
            t = Math.min(t, COPIED_REDIRECTION_MODEL_HALF_WIDTH / Math.abs(localDir.z));
        }

        Vector3d center = getCopiedRedirectionLaserVisualCenterPosition(rigid);
        if (!Double.isFinite(t)) {
            return center;
        }

        Vector3d localSurface = localDir.scale(Math.max(0.0D, t - COPIED_REDIRECTION_MODEL_EDGE_INSET));
        return center.add(copiedRedirectionModelLocalToWorld(localSurface, rigid));
    }

    private Vector3d worldToCopiedRedirectionModelLocal(Vector3d vector, GravityModCompat.CubeRigidTransform rigid) {
        if (isUsableCopiedRedirectionRigidTransform(rigid)) {
            Vector3d bodyLocal = copiedRedirectionRigidWorldToLocal(vector, rigid);
            return rotateCopiedRedirectionY(bodyLocal, -Math.toRadians(COPIED_REDIRECTION_MODEL_YAW_OFFSET_DEGREES));
        }
        Vector3d gravityLocal = GravityModCompat.worldToLocal(this, vector);
        return rotateCopiedRedirectionY(gravityLocal, -getCopiedRedirectionLaserModelYawRadians());
    }

    private Vector3d copiedRedirectionModelLocalToWorld(Vector3d vector, GravityModCompat.CubeRigidTransform rigid) {
        if (isUsableCopiedRedirectionRigidTransform(rigid)) {
            Vector3d bodyLocal = rotateCopiedRedirectionY(vector, Math.toRadians(COPIED_REDIRECTION_MODEL_YAW_OFFSET_DEGREES));
            return copiedRedirectionRigidLocalToWorld(bodyLocal, rigid);
        }
        Vector3d gravityLocal = rotateCopiedRedirectionY(vector, getCopiedRedirectionLaserModelYawRadians());
        return GravityModCompat.localToWorld(this, gravityLocal);
    }

    private double getCopiedRedirectionLaserModelYawRadians() {
        return Math.toRadians(getCopiedRedirectionLaserVisualYawDegrees() + COPIED_REDIRECTION_MODEL_YAW_OFFSET_DEGREES);
    }

    private GravityModCompat.CubeRigidTransform getCopiedRedirectionLaserRigidTransform() {
        return GravityModCompat.isCubePhysicsControlling(this)
                ? GravityModCompat.getCubeRigidTransform(this)
                : null;
    }

    private static boolean isUsableCopiedRedirectionRigidTransform(GravityModCompat.CubeRigidTransform rigid) {
        return rigid != null
                && Double.isFinite(rigid.axisX.lengthSqr()) && rigid.axisX.lengthSqr() > 0.000001D
                && Double.isFinite(rigid.axisY.lengthSqr()) && rigid.axisY.lengthSqr() > 0.000001D
                && Double.isFinite(rigid.axisZ.lengthSqr()) && rigid.axisZ.lengthSqr() > 0.000001D;
    }

    private static Vector3d copiedRedirectionRigidLocalToWorld(Vector3d local, GravityModCompat.CubeRigidTransform rigid) {
        Vector3d axisX = rigid.axisX.normalize();
        Vector3d axisY = rigid.axisY.normalize();
        Vector3d axisZ = rigid.axisZ.normalize();
        return axisX.scale(local.x).add(axisY.scale(local.y)).add(axisZ.scale(local.z));
    }

    private static Vector3d copiedRedirectionRigidWorldToLocal(Vector3d world, GravityModCompat.CubeRigidTransform rigid) {
        Vector3d axisX = rigid.axisX.normalize();
        Vector3d axisY = rigid.axisY.normalize();
        Vector3d axisZ = rigid.axisZ.normalize();
        return new Vector3d(world.dot(axisX), world.dot(axisY), world.dot(axisZ));
    }

    public float getCopiedRedirectionLaserVisualYawDegrees() {
        return Float.isFinite(this.yBodyRot) ? this.yBodyRot : this.yRot;
    }

    public void syncDroppedLaserRotationToVisual() {
        float yaw = getCopiedRedirectionLaserVisualYawDegrees();
        this.yRot = yaw;
        this.yRotO = yaw;
        this.yBodyRot = yaw;
        this.yBodyRotO = yaw;
        this.yHeadRot = yaw;
        this.yHeadRotO = yaw;
        this.hasImpulse = true;
    }

    public Optional<Vector3d> clipCopiedReflectiveGlassLaserModel(Vector3d worldStart, Vector3d worldEnd) {
        Vector3d center = getLaserVisualCenterPosition();
        Vector3d localStart = worldToCopiedReflectiveGlassModelLocal(worldStart.subtract(center));
        Vector3d localEnd = worldToCopiedReflectiveGlassModelLocal(worldEnd.subtract(center));

        Optional<Vector3d> localHit = clipCopiedRedirectionLocalBox(
                localStart,
                localEnd,
                COPIED_REFLECTIVE_GLASS_MODEL_HALF_WIDTH,
                COPIED_REFLECTIVE_GLASS_MODEL_HALF_HEIGHT,
                COPIED_REFLECTIVE_GLASS_MODEL_HALF_WIDTH);

        return localHit.map(local -> copiedReflectiveGlassModelLocalToWorld(local).add(center));
    }

    public Vector3d reflectCopiedReflectiveGlassDirection(Vector3d incomingDirection, Vector3d worldHitPoint) {
        Vector3d incomingLocal = worldToCopiedReflectiveGlassModelLocal(incomingDirection).normalize();
        Vector3d hitLocal = worldToCopiedReflectiveGlassModelLocal(worldHitPoint.subtract(getLaserVisualCenterPosition()));
        Vector3d normalLocal = getNearestCopiedReflectiveGlassLocalFaceNormal(hitLocal);

        double dot = incomingLocal.dot(normalLocal);
        Vector3d reflectedLocal = incomingLocal.subtract(normalLocal.scale(2.0D * dot));
        Vector3d reflectedWorld = copiedReflectiveGlassModelLocalToWorld(reflectedLocal);
        if (reflectedWorld.lengthSqr() <= 0.000001D) {
            return incomingDirection.reverse().normalize();
        }
        return reflectedWorld.normalize();
    }

    public Vector3d getCopiedReflectiveGlassSurfaceStart(Vector3d reflectedDirection, Vector3d hitPoint) {
        Vector3d dir = reflectedDirection.lengthSqr() <= 0.000001D ? Vector3d.ZERO : reflectedDirection.normalize();
        return hitPoint.add(dir.scale(COPIED_REFLECTIVE_GLASS_MODEL_EDGE_INSET));
    }

    private Vector3d getNearestCopiedReflectiveGlassLocalFaceNormal(Vector3d localHit) {
        double dx = Math.abs(Math.abs(localHit.x) - COPIED_REFLECTIVE_GLASS_MODEL_HALF_WIDTH);
        double dy = Math.abs(Math.abs(localHit.y) - COPIED_REFLECTIVE_GLASS_MODEL_HALF_HEIGHT);
        double dz = Math.abs(Math.abs(localHit.z) - COPIED_REFLECTIVE_GLASS_MODEL_HALF_WIDTH);

        if (dy <= dx && dy <= dz) {
            return new Vector3d(0.0D, localHit.y >= 0.0D ? 1.0D : -1.0D, 0.0D);
        }
        if (dx <= dz) {
            return new Vector3d(localHit.x >= 0.0D ? 1.0D : -1.0D, 0.0D, 0.0D);
        }
        return new Vector3d(0.0D, 0.0D, localHit.z >= 0.0D ? 1.0D : -1.0D);
    }

    private Vector3d worldToCopiedReflectiveGlassModelLocal(Vector3d vector) {
        Vector3d gravityLocal = GravityModCompat.worldToLocal(this, vector);
        return rotateCopiedRedirectionY(gravityLocal, -Math.toRadians(getCopiedRedirectionLaserVisualYawDegrees()));
    }

    private Vector3d copiedReflectiveGlassModelLocalToWorld(Vector3d vector) {
        Vector3d gravityLocal = rotateCopiedRedirectionY(vector, Math.toRadians(getCopiedRedirectionLaserVisualYawDegrees()));
        return GravityModCompat.localToWorld(this, gravityLocal);
    }

    private static Vector3d rotateCopiedRedirectionY(Vector3d vector, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        double x = vector.x * cos - vector.z * sin;
        double z = vector.x * sin + vector.z * cos;
        return new Vector3d(x, vector.y, z);
    }

    private static Optional<Vector3d> clipCopiedRedirectionLocalBox(Vector3d start, Vector3d end,
                                                                    double halfX, double halfY, double halfZ) {
        Vector3d delta = end.subtract(start);
        double[] range = new double[] {0.0D, 1.0D};

        if (!clipCopiedRedirectionSlab(start.x, delta.x, -halfX, halfX, range)) return Optional.empty();
        if (!clipCopiedRedirectionSlab(start.y, delta.y, -halfY, halfY, range)) return Optional.empty();
        if (!clipCopiedRedirectionSlab(start.z, delta.z, -halfZ, halfZ, range)) return Optional.empty();

        return Optional.of(start.add(delta.scale(range[0])));
    }

    private static boolean clipCopiedRedirectionSlab(double start, double delta, double min, double max, double[] range) {
        if (Math.abs(delta) < 0.000001D) {
            return start >= min && start <= max;
        }

        double near = (min - start) / delta;
        double far = (max - start) / delta;
        if (near > far) {
            double swap = near;
            near = far;
            far = swap;
        }

        range[0] = Math.max(range[0], near);
        range[1] = Math.min(range[1], far);
        return range[0] <= range[1];
    }

    public boolean isCopiedFireProfile() {
        ResourceLocation copied = getCopiedEntityId();
        return copied != null && copied.getPath().contains("fire_cube");
    }

    public boolean isCopiedIceProfile() {
        ResourceLocation copied = getCopiedEntityId();
        return copied != null && copied.getPath().contains("ice_cube");
    }

    public boolean isCopiedDyedCubeProfile() {
        return getCopiedDyedCubeColor() != null;
    }

    public DyeColor getCopiedDyedCubeColor() {
        return getDyedCubeColorFor(getCopiedEntityId());
    }

    private DyeColor getDyedCubeColorFor(ResourceLocation copied) {
        if (copied == null || !"glacier".equals(copied.getNamespace())) {
            return null;
        }

        switch (copied.getPath()) {
            case "white_cube":
            case "white_stained_glass_cube": return DyeColor.WHITE;
            case "orange_cube":
            case "orange_stained_glass_cube": return DyeColor.ORANGE;
            case "magenta_cube":
            case "magenta_stained_glass_cube": return DyeColor.MAGENTA;
            case "light_blue_cube":
            case "light_blue_stained_glass_cube": return DyeColor.LIGHT_BLUE;
            case "yellow_cube":
            case "yellow_stained_glass_cube": return DyeColor.YELLOW;
            case "lime_cube":
            case "lime_stained_glass_cube": return DyeColor.LIME;
            case "pink_cube":
            case "pink_stained_glass_cube": return DyeColor.PINK;
            case "gray_cube":
            case "gray_stained_glass_cube": return DyeColor.GRAY;
            case "light_gray_cube":
            case "light_gray_stained_glass_cube": return DyeColor.LIGHT_GRAY;
            case "cyan_cube":
            case "cyan_stained_glass_cube": return DyeColor.CYAN;
            case "purple_cube":
            case "purple_stained_glass_cube": return DyeColor.PURPLE;
            case "blue_cube":
            case "blue_stained_glass_cube": return DyeColor.BLUE;
            case "brown_cube":
            case "brown_stained_glass_cube": return DyeColor.BROWN;
            case "green_cube":
            case "green_stained_glass_cube": return DyeColor.GREEN;
            case "red_cube":
            case "red_stained_glass_cube": return DyeColor.RED;
            case "black_cube":
            case "black_stained_glass_cube": return DyeColor.BLACK;
            default: return null;
        }
    }

    private void updateCopiedBatteryChargeEvenWhenHeld() {
        if (!isCopiedBatteryCubeProfile()) {
            if (isCopiedBatteryStateInitialized()) {
                clearCopiedBatteryState();
            }
            return;
        }

        if (this.level == null || this.level.isClientSide || this.isFizzling()) {
            return;
        }

        if (!isCopiedBatteryStateInitialized()) {
            initializeCopiedBatteryStateFromSource(null, getCopiedEntityId(), true);
        }

        if (tryRechargeCopiedBatteryFromPoweredBatteryCharger()) {
            return;
        }

        int remaining = getCopiedBatteryRemainingTicks();
        if (remaining > 0) {
            setCopiedBatteryRemainingTicks(remaining - 1);
            if (getCopiedBatteryRemainingTicks() <= 0) {
                /* Copied Battery Cubes inherit the actual Battery Cube failure behavior, not just the look: when the copied battery charge runs out. */
                this.startFizzling();
                setCopiedBatteryRemainingTicks(0);
            }
        }
    }

    private boolean tryRechargeCopiedBatteryFromPoweredBatteryCharger() {
        if (this.level == null || this.level.isClientSide || this.isFizzling() || !isCopiedBatteryCubeProfile()) {
            return false;
        }

        AxisAlignedBB cubeBox = this.getBoundingBox().inflate(0.02D);
        BlockPos center = this.blockPosition();

        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            BlockState state = this.level.getBlockState(pos);
            if (state.getBlock() instanceof BatteryChargerBlock
                    && state.hasProperty(BatteryChargerBlock.POWERED)
                    && state.getValue(BatteryChargerBlock.POWERED)
                    && BatteryChargerBlock.getChargeBox(pos, state).intersects(cubeBox)) {
                this.rechargeCopiedBatteryTicks(8);
                return true;
            }
        }

        return false;
    }

    private void initializeCopiedBatteryStateFromSource(Entity sourceCube, ResourceLocation typeId, boolean force) {
        if (!isBatteryCubeType(typeId)) {
            clearCopiedBatteryState();
            return;
        }

        if (!force && isCopiedBatteryStateInitialized()) {
            return;
        }

        int total = getBatteryDurationTicksForType(typeId);
        int remaining = total;

        if (sourceCube instanceof BatteryCubeBase) {
            BatteryCubeBase batteryCube = (BatteryCubeBase) sourceCube;
            total = Math.max(1, batteryCube.getTotalChargeTicks());
            remaining = Math.max(0, Math.min(total, batteryCube.getRemainingTicks()));
        }

        this.entityData.set(COPIED_BATTERY_TOTAL_TICKS, Math.max(1, total));
        this.entityData.set(COPIED_BATTERY_REMAINING_TICKS, Math.max(0, Math.min(Math.max(1, total), remaining)));
    }

    private void clearCopiedBatteryState() {
        this.entityData.set(COPIED_BATTERY_REMAINING_TICKS, 0);
        this.entityData.set(COPIED_BATTERY_TOTAL_TICKS, 0);
    }

    private boolean isCopiedBatteryStateInitialized() {
        return this.entityData.get(COPIED_BATTERY_TOTAL_TICKS) > 0;
    }

    public boolean isCopiedBatteryCubeProfile() {
        return isBatteryCubeType(getCopiedEntityId());
    }

    public boolean rechargeCopiedBatteryTicks(int ticks) {
        if (this.level == null || this.level.isClientSide || ticks <= 0 || this.isFizzling() || !isCopiedBatteryCubeProfile()) {
            return false;
        }

        if (!isCopiedBatteryStateInitialized()) {
            initializeCopiedBatteryStateFromSource(null, getCopiedEntityId(), true);
        }

        int before = getCopiedBatteryRemainingTicks();
        setCopiedBatteryRemainingTicks(before + ticks);
        return getCopiedBatteryRemainingTicks() > before;
    }

    public int getCopiedBatteryRemainingTicks() {
        return Math.max(0, this.entityData.get(COPIED_BATTERY_REMAINING_TICKS));
    }

    public int getCopiedBatteryTotalTicks() {
        int total = this.entityData.get(COPIED_BATTERY_TOTAL_TICKS);
        if (total > 0) {
            return total;
        }

        ResourceLocation copied = getCopiedEntityId();
        return isBatteryCubeType(copied) ? getBatteryDurationTicksForType(copied) : 0;
    }

    private void setCopiedBatteryRemainingTicks(int ticks) {
        int total = Math.max(1, getCopiedBatteryTotalTicks());
        this.entityData.set(COPIED_BATTERY_TOTAL_TICKS, total);
        this.entityData.set(COPIED_BATTERY_REMAINING_TICKS, Math.max(0, Math.min(total, ticks)));
    }

    public float getCopiedBatteryChargeRatio() {
        int total = getCopiedBatteryTotalTicks();
        return total <= 0 ? 0.0F : (float)getCopiedBatteryRemainingTicks() / (float)total;
    }

    public int getCopiedBatteryBillboardChargeStage() {
        return getChargeStage(getCopiedBatteryRemainingTicks(), getCopiedBatteryTotalTicks());
    }

    private static int getChargeStage(int remainingTicks, int totalTicks) {
        if (remainingTicks < 0 || totalTicks <= 0) {
            return 0;
        }

        float ratio = (float) remainingTicks / (float) totalTicks;
        if (ratio > 0.75F) {
            return 3;
        }
        if (ratio > 0.50F) {
            return 2;
        }
        if (ratio > 0.25F) {
            return 1;
        }
        return 0;
    }

    private static boolean isBatteryCubeType(ResourceLocation typeId) {
        if (typeId == null || !"glacier".equals(typeId.getNamespace())) {
            return false;
        }

        String path = typeId.getPath();
        return "battery_cube_5s".equals(path)
                || "battery_cube_10s".equals(path)
                || "battery_cube_15s".equals(path)
                || "battery_cube_20s".equals(path)
                || "battery_cube_30s".equals(path)
                || "battery_cube_60s".equals(path);
    }

    private static int getBatteryDurationTicksForType(ResourceLocation typeId) {
        if (typeId == null) {
            return 20 * 30;
        }

        String path = typeId.getPath();
        if ("battery_cube_5s".equals(path)) return 20 * 5;
        if ("battery_cube_10s".equals(path)) return 20 * 10;
        if ("battery_cube_15s".equals(path)) return 20 * 15;
        if ("battery_cube_20s".equals(path)) return 20 * 20;
        if ("battery_cube_30s".equals(path)) return 20 * 30;
        if ("battery_cube_60s".equals(path)) return 20 * 60;
        return 20 * 30;
    }

    public void resetCopiedState() {
        boolean wasCopiedOrbitController = isCopiedOrbitCubeProfile();
        boolean wasSizeSensitiveCopy = isCopiedResizeProfile() || isCopiedFixedSizeProfile();
        if (wasCopiedOrbitController) {
            deactivateOrbitController();
        }
        String currentTexture = this.entityData.get(COPIED_TEXTURE);
        String currentEntityId = this.entityData.get(COPIED_ENTITY_ID);
        boolean hasCopiedVisual = currentTexture != null && !currentTexture.isEmpty();

        if (hasCopiedVisual) {
            // Normal reset: fade from the currently copied disguise back into the real Copy Cube texture/model/glow.
            this.entityData.set(PREVIOUS_TEXTURE, currentTexture);
            this.entityData.set(PREVIOUS_ENTITY_ID, currentEntityId == null ? "" : currentEntityId);
            this.entityData.set(TRANSITION_TOTAL_TICKS, TEXTURE_TRANSITION_TICKS);
            this.entityData.set(TRANSITION_TICKS, TEXTURE_TRANSITION_TICKS);
        } else if (this.entityData.get(TRANSITION_TICKS) > 0
                && this.entityData.get(TRANSITION_TOTAL_TICKS) > 0
                && !safeEntityDataString(PREVIOUS_TEXTURE).isEmpty()) {
            // Already fading back to normal.
        } else {
            this.entityData.set(PREVIOUS_TEXTURE, "");
            this.entityData.set(PREVIOUS_ENTITY_ID, "");
            this.entityData.set(TRANSITION_TICKS, 0);
            this.entityData.set(TRANSITION_TOTAL_TICKS, 0);
        }

        this.entityData.set(COPIED_TEXTURE, "");
        this.entityData.set(COPIED_ENTITY_ID, "");
        clearCopiedBatteryState();
        this.entityData.set(REMAINING_TICKS, 0);
        this.setNoGravity(false);
        this.gravityDirection = Direction.DOWN;
        this.dropperExitTicks = 0;
        this.copiedHopCooldown = 20;
        this.copiedResizeGrabInitialized = false;
        this.copiedResizeGrabDistance = 4.0D;
        this.copiedResizeGrabScale = RESIZE_DEFAULT_SCALE;
        this.copiedEvilAttackCooldown = 0;
        clearCopiedSchrodingerState();
        resetCopiedResizeScale();
        setCopiedHitboxSize(0.8F);
        this.refreshDimensions();
        if (wasSizeSensitiveCopy) {
            applyCopiedScaleNoFlingSafety(true);
        }
    }

    public boolean hasCopiedTexture() {
        return !this.entityData.get(COPIED_TEXTURE).isEmpty();
    }

    public float getCopyCubeFizzleVisualProgress(float partialTicks) {
        if (!this.isFizzling()) {
            return 0.0F;
        }
        float elapsed = Math.max(0.0F, this.getFizzleTicks() - 1.0F + partialTicks);
        float duration = Math.max(1.0F, this.maxFizzleTime);
        float progress = elapsed / duration;
        return Math.max(0.0F, Math.min(1.0F, progress));
    }

    public float getCopyCubeFizzleBrightness(float partialTicks) {
        return 1.0F - getCopyCubeFizzleVisualProgress(partialTicks) * 0.92F;
    }

    public float getCopyCubeFizzleAlpha(float partialTicks) {
        // PortalMod cubes darken to black while remaining opaque until removal.
        return 1.0F;
    }

    public ResourceLocation getRenderTexture() {
        ResourceLocation copiedEntity = getCopiedEntityId();
        if (isGravityChangingCubeType(copiedEntity)) {
            return GravityChangingCubeRenderer.getBaseTexture(getCopiedGravityDirectionForRender(), getCopiedGravityYawIndexForRender());
        }

        String copied = this.entityData.get(COPIED_TEXTURE);
        if (copied == null || copied.isEmpty()) {
            return COPY_CUBE_TEXTURE;
        }
        return new ResourceLocation(copied);
    }

    public ResourceLocation getTransitionBaseTexture() {
        ResourceLocation previousEntity = getTransitionBaseEntityId();
        if (isGravityChangingCubeType(previousEntity)) {
            return GravityChangingCubeRenderer.getBaseTexture(getCopiedGravityDirectionForRender(), getCopiedGravityYawIndexForRender());
        }

        String previous = this.entityData.get(PREVIOUS_TEXTURE);
        if (previous == null || previous.isEmpty()) {
            return getRenderTexture();
        }
        return new ResourceLocation(previous);
    }

    public float getCopyTextureBlend(float partialTicks) {
        int total = this.entityData.get(TRANSITION_TOTAL_TICKS);
        int remaining = this.entityData.get(TRANSITION_TICKS);
        if (total <= 0 || remaining <= 0) {
            return 0.0F;
        }

        // Render-side tween/crossfade.
        float elapsed = total - remaining + partialTicks;
        float t = elapsed / (float) total;
        if (t < 0.0F) t = 0.0F;
        if (t > 1.0F) t = 1.0F;

        // 0.45F means the target texture/model reaches full alpha at about 45% of the transition instead of waiting until the very end.
        float fastIn = t / 0.45F;
        if (fastIn < 0.0F) fastIn = 0.0F;
        if (fastIn > 1.0F) fastIn = 1.0F;
        return fastIn * fastIn * (3.0F - 2.0F * fastIn);
    }

    public boolean isCopyTextureTransitioning() {
        return this.entityData.get(TRANSITION_TICKS) > 0;
    }

    public ResourceLocation getRenderGlowTexture(boolean active) {
        ResourceLocation copiedEntity = getCopiedEntityId();
        if (isGravityChangingCubeType(copiedEntity)) {
            return active
                    ? GravityChangingCubeGlowLayer.getActiveGlowTexture(getCopiedGravityDirectionForRender(), getCopiedGravityYawIndexForRender())
                    : GravityChangingCubeGlowLayer.getGlowTexture(getCopiedGravityDirectionForRender(), getCopiedGravityYawIndexForRender());
        }
        return getGlowTextureForCopiedCube(copiedEntity, getRenderTexture(), active);
    }

    public ResourceLocation getTransitionBaseGlowTexture(boolean active) {
        ResourceLocation previousEntity = getTransitionBaseEntityId();
        if (isGravityChangingCubeType(previousEntity)) {
            return active
                    ? GravityChangingCubeGlowLayer.getActiveGlowTexture(getCopiedGravityDirectionForRender(), getCopiedGravityYawIndexForRender())
                    : GravityChangingCubeGlowLayer.getGlowTexture(getCopiedGravityDirectionForRender(), getCopiedGravityYawIndexForRender());
        }
        return getGlowTextureForCopiedCube(previousEntity, getTransitionBaseTexture(), active);
    }

    public DyeColor getTransitionBaseDyedCubeColor() {
        return getDyedCubeColorFor(getTransitionBaseEntityId());
    }

    public ResourceLocation getTransitionBaseEntityId() {
        String copied = this.entityData.get(PREVIOUS_ENTITY_ID);
        if (copied == null || copied.isEmpty()) {
            return null;
        }
        return new ResourceLocation(copied);
    }

    public ResourceLocation getCopiedEntityId() {
        String copied = this.entityData.get(COPIED_ENTITY_ID);
        if (copied == null || copied.isEmpty()) {
            return null;
        }
        return new ResourceLocation(copied);
    }

    private void setCopiedHitboxSize(float size) {
        if (size < 0.05F) size = 0.05F;
        this.entityData.set(COPIED_HITBOX_SIZE, size);
        this.refreshDimensions();
        if (isCopiedFixedSizeProfile()) {
            forceCopiedBoundingBoxToSyncedSize();
        } else if (!isCopiedResizeProfile()) {
            forceCopiedBoundingBoxToSyncedSize();
        }
    }

    private void enforceCopiedFixedSizeHitbox() {
        ResourceLocation copied = getCopiedEntityId();
        if (!isFixedSizeCubeType(copied)) {
            return;
        }

        float fixedSize = getCopiedEntityHitboxSize(copied);
        if (fixedSize < 0.05F) fixedSize = 0.05F;

        if (Math.abs(getCurrentCopiedHitboxSize() - fixedSize) > 0.001F) {
            this.entityData.set(COPIED_HITBOX_SIZE, fixedSize);
        }

        // Varied-size cubes are fixed registered sizes, not Pehkui resize cubes.
        if (PehkuiCompat.isLoaded()) {
            PehkuiCompat.setScale(this, RESIZE_DEFAULT_SCALE, 0);
            PehkuiCompat.setMotionScale(this, 1.0F, 0);
        }

        this.refreshDimensions();
        forceCopiedBoundingBoxToSyncedSize();
    }

    private AxisAlignedBB makeCopiedBoundingBox(float size) {
        if (size < 0.05F) size = 0.05F;
        Vector3d pos = this.position();
        double half = size * 0.5D;
        return new AxisAlignedBB(
                pos.x - half,
                pos.y,
                pos.z - half,
                pos.x + half,
                pos.y + size,
                pos.z + half
        );
    }

    private void forceCopiedBoundingBoxToSyncedSize() {
        // Gravity Mod has already rebuilt the entity box in refreshDimensions() using its gravity-relative anchor and axis permutation.
        if (GravityModCompat.isNonDownGravity(this)) {
            return;
        }
        this.setBoundingBox(makeCopiedLiveBoundingBox());
    }

    @Override
    public double glacier$getModelCollisionWidth() {
        if (isCopiedResizeProfile() && PehkuiCompat.isLoaded()) {
            return this.getBbWidth();
        }
        return Math.max(0.05D, getCurrentCopiedHitboxSize());
    }

    @Override
    public double glacier$getModelCollisionHeight() {
        if (isCopiedResizeProfile() && PehkuiCompat.isLoaded()) {
            return this.getBbHeight();
        }
        return Math.max(0.05D, getCurrentCopiedHitboxSize());
    }

    private float getCurrentCopiedHitboxSize() {
        try {
            Float size = this.entityData.get(COPIED_HITBOX_SIZE);
            if (size != null && size > 0.0F) {
                return size;
            }
        } catch (IllegalArgumentException ignored) {
            // During very early entity construction the copied size data may not be defined yet.
        }
        return 0.8F;
    }

    private boolean isGravityChangingCubeType(ResourceLocation typeId) {
        return typeId != null && "glacier".equals(typeId.getNamespace()) && "gravity_changing_cube".equals(typeId.getPath());
    }

    private static int positiveMod(int value, int mod) {
        int result = value % mod;
        return result < 0 ? result + mod : result;
    }

    private void stabilizeCopiedFixedSizeMotion() {
        if (this.isPassenger() || this.isFizzling() || this.level == null || this.level.isClientSide) {
            return;
        }

        Vector3d motion = this.getDeltaMovement();
        if (motion.lengthSqr() <= 0.000001D) {
            return;
        }

        float size = Math.max(0.05F, getCurrentCopiedHitboxSize());
        double horizontalDamping;
        if (this.isOnGround()) {
            horizontalDamping = size >= 2.0F ? 0.42D : size >= 1.5F ? 0.55D : 0.72D;
        } else if (this.horizontalCollision || this.verticalCollision) {
            horizontalDamping = 0.60D;
        } else {
            horizontalDamping = 0.96D;
        }

        double maxHorizontalSpeed = size >= 2.0F ? 0.34D : size >= 1.5F ? 0.46D : 0.62D;
        double x = motion.x * horizontalDamping;
        double z = motion.z * horizontalDamping;
        double horizontal = Math.sqrt(x * x + z * z);
        if (horizontal > maxHorizontalSpeed) {
            double scale = maxHorizontalSpeed / horizontal;
            x *= scale;
            z *= scale;
        }

        double y = motion.y;
        if (this.isOnGround() && y < 0.0D) {
            y = 0.0D;
        }

        if (Math.abs(x) < 0.003D) x = 0.0D;
        if (Math.abs(z) < 0.003D) z = 0.0D;

        Vector3d stabilized = new Vector3d(x, y, z);
        if (stabilized.distanceToSqr(motion) > 0.0000005D) {
            this.setDeltaMovement(stabilized);
            this.hasImpulse = true;
        }
    }

    private boolean isCopiedResizeProfile() {
        return isResizeCubeType(getCopiedEntityId());
    }

    /** Client hold physics needs to recognize a Copy Cube that is currently emulating a dynamic Resize Cube. */
    public boolean glacier$isCopiedResizeHoldProfile() {
        return isCopiedResizeProfile();
    }

    private boolean isCopiedFixedSizeProfile() {
        return isFixedSizeCubeType(getCopiedEntityId());
    }

    private boolean isFixedSizeCubeType(ResourceLocation typeId) {
        if (typeId == null || !"glacier".equals(typeId.getNamespace())) {
            return false;
        }

        switch (typeId.getPath()) {
            case "quarter_cube":
            case "small_cube":
            case "point_eight_five_cube":
            case "medium_cube":
            case "one_point_eight_five_cube":
            case "big_cube":
            case "huge_cube":
                return true;
            default:
                return false;
        }
    }

    private void applyCopiedScaleNoFlingSafety(boolean resolveSolidCollision) {
        if (this.level == null) return;

        Vector3d pos = this.position();
        syncCopiedResizeMotionHistory(pos, true);
        keepCopiedResizeHitboxAboveGround();
        if (resolveSolidCollision) {
            keepCopiedResizeHitboxOutOfSolidCollision();
        }
        syncCopiedResizeMotionHistory(this.position(), true);
    }

    private boolean isResizeCubeType(ResourceLocation typeId) {
        if (typeId == null || !"glacier".equals(typeId.getNamespace())) {
            return false;
        }
        String path = typeId.getPath();
        return "resize_cube".equals(path)
                || "dirty_resize_cube".equals(path)
                || "old_aperture_resize_cube".equals(path);
    }

    private void applyCopiedResizeCubeProfile() {
        this.setNoGravity(false);

        if (!PehkuiCompat.isLoaded()) {
            // Match AbstractResizeCube behavior: no Pehkui means no resize ability.
            disableCopiedResizeScalingWithoutPehkui();
            resetCopiedResizeGrabStateIfNeeded();
            return;
        }

        updateCopiedResizeGravityMotionScale();

        if (this.isPassenger() && this.getVehicle() instanceof PlayerEntity) {
            PlayerEntity player = (PlayerEntity) this.getVehicle();

            if (!this.copiedResizeGrabInitialized) {
                this.copiedResizeGrabScale = clampResizeScale(PehkuiCompat.getScale(this, getCopiedResizeScale()));
                this.copiedResizeGrabDistance = Math.max(0.25D, getCopiedResizeLookDistance(player));
                this.copiedResizeGrabInitialized = true;
                setCopiedResizeScale(this.copiedResizeGrabScale, 0);
                keepCopiedResizeHitboxAboveGround();
                keepCopiedResizeHitboxOutOfSolidCollision();
                syncCopiedResizeHeldOffset(player, this.copiedResizeGrabScale);
                return;
            }

            double currentDistance = Math.max(0.25D, getCopiedResizeLookDistance(player));
            float targetScale = (float) (this.copiedResizeGrabScale * (currentDistance / this.copiedResizeGrabDistance));
            targetScale = clampResizeScale(targetScale);

            float currentScale = PehkuiCompat.getScale(this, getCopiedResizeScale());
            float nextScale = currentScale + (targetScale - currentScale) * RESIZE_SCALE_LERP;
            if (Math.abs(nextScale - targetScale) < 0.003F) {
                nextScale = targetScale;
            }

            setCopiedResizeScale(nextScale, RESIZE_PEHKUI_TICK_DELAY);
            keepCopiedResizeHitboxAboveGround();
            keepCopiedResizeHitboxOutOfSolidCollision();
            syncCopiedResizeHeldOffset(player, nextScale);
        } else {
            this.copiedResizeGrabInitialized = false;
            setCopiedHitboxSize(getResizeHitboxSizeForScale(getCopiedResizeScale()));
        }
    }

    private void resetCopiedResizeGrabStateIfNeeded() {
        this.copiedResizeGrabInitialized = false;
        this.copiedResizeGrabDistance = 4.0D;
        this.copiedResizeGrabScale = RESIZE_DEFAULT_SCALE;
        if (!isCopiedResizeProfile()) {
            resetCopiedResizeScale();
        }
    }

    private void disableCopiedResizeScalingWithoutPehkui() {
        this.entityData.set(COPIED_RESIZE_SCALE, RESIZE_DEFAULT_SCALE);
        this.entityData.set(COPIED_HITBOX_SIZE, 0.8F);
        this.copiedResizeGrabInitialized = false;
        this.copiedResizeGrabDistance = 4.0D;
        this.copiedResizeGrabScale = RESIZE_DEFAULT_SCALE;
        this.refreshDimensions();
        forceCopiedBoundingBoxToSyncedSize();
    }

    private void setCopiedResizeScale(float scale, int delay) {
        float clamped = clampResizeScale(scale);
        this.entityData.set(COPIED_RESIZE_SCALE, clamped);

        if (PehkuiCompat.isLoaded()) {
            // Match AbstractResizeCube: Pehkui owns dynamic resize scale.
            this.entityData.set(COPIED_HITBOX_SIZE, 0.8F);
            PehkuiCompat.setScale(this, clamped, delay);
            updateCopiedResizeGravityMotionScale();
            this.refreshDimensions();
        } else {
            // Safe fallback for no Pehkui: keep normal cube behavior.
            setCopiedHitboxSize(0.8F);
        }
    }

    private void updateCopiedResizeGravityMotionScale() {
        if (!PehkuiCompat.isLoaded()) return;

        float currentBaseScale = PehkuiCompat.getScale(this, getCopiedResizeScale());
        // Cancel Pehkui BASE's inherited movement multiplier on every gravity direction.
        float rawMotionScale = currentBaseScale > 1.0E-4F
                ? 1.0F / currentBaseScale
                : 1.0F;
        PehkuiCompat.setMotionScale(this, rawMotionScale, 0);
    }

    private void resetCopiedResizeScaleForNonResizeCopy() {
        this.entityData.set(COPIED_RESIZE_SCALE, RESIZE_DEFAULT_SCALE);
        if (PehkuiCompat.isLoaded()) {
            PehkuiCompat.setScale(this, RESIZE_DEFAULT_SCALE, 0);
            PehkuiCompat.setMotionScale(this, 1.0F, 0);
        }
        this.copiedResizeGrabInitialized = false;
    }

    private void resetCopiedResizeScale() {
        this.entityData.set(COPIED_RESIZE_SCALE, RESIZE_DEFAULT_SCALE);
        this.entityData.set(COPIED_HITBOX_SIZE, 0.8F);
        if (PehkuiCompat.isLoaded()) {
            PehkuiCompat.setScale(this, RESIZE_DEFAULT_SCALE, 0);
            PehkuiCompat.setMotionScale(this, 1.0F, 0);
        }
        this.copiedResizeGrabInitialized = false;
        this.refreshDimensions();
        if (!isCopiedResizeProfile()) {
            forceCopiedBoundingBoxToSyncedSize();
        }
    }

    private float getCopiedResizeScale() {
        try {
            Float scale = this.entityData.get(COPIED_RESIZE_SCALE);
            if (scale != null) {
                return clampResizeScale(scale);
            }
        } catch (IllegalArgumentException ignored) {
        }
        return RESIZE_DEFAULT_SCALE;
    }

    private double getCopiedResizeLookDistance(PlayerEntity player) {
        Vector3d eye = player.getEyePosition(1.0F);
        Vector3d view = player.getViewVector(1.0F).normalize();
        Vector3d end = eye.add(view.scale(RESIZE_MAX_RAY_DISTANCE));

        RayTraceResult result = this.level.clip(new RayTraceContext(
                eye,
                end,
                RayTraceContext.BlockMode.COLLIDER,
                RayTraceContext.FluidMode.NONE,
                player
        ));

        if (result != null && result.getType() != RayTraceResult.Type.MISS) {
            return Math.max(0.25D, eye.distanceTo(result.getLocation()));
        }

        return this.copiedResizeGrabInitialized ? this.copiedResizeGrabDistance : 4.0D;
    }

    private void syncCopiedResizeHeldOffset(PlayerEntity player, float scale) {
        /* The shared TestElementCubeHoldPhysicsMixin applies the copied Resize Cube's live width to PortalMod's real hold target. */
    }

    private void syncCopiedResizeMotionHistory(Vector3d pos, boolean clearMotion) {
        this.xo = pos.x;
        this.yo = pos.y;
        this.zo = pos.z;
        this.xOld = pos.x;
        this.yOld = pos.y;
        this.zOld = pos.z;
        if (clearMotion) {
            this.setDeltaMovement(Vector3d.ZERO);
            this.fallDistance = 0.0F;
        }
    }

    private void keepCopiedResizeHitboxAboveGround() {
        Vector3d correction = GravityAwareCubeMotion.getGravitySurfaceCorrection(
                this, RESIZE_GROUND_SAFETY_CLEARANCE);
        if (correction.lengthSqr() <= 1.0E-12D) {
            return;
        }

        Vector3d pos = this.position().add(correction);
        this.setPos(pos.x, pos.y, pos.z);
        syncCopiedResizeMotionHistory(pos, false);
    }

    private void keepCopiedResizeHitboxOutOfSolidCollision() {
        if (this.level == null) return;

        for (int i = 0; i < RESIZE_SOLID_COLLISION_RESOLVE_ITERATIONS; i++) {
            AxisAlignedBB box = this.getBoundingBox();
            if (box == null) return;

            Vector3d correction = getCopiedResizeSmallestSolidCollisionCorrection(box);
            if (correction == null) return;

            Vector3d pos = this.position().add(correction);
            this.setPos(pos.x, pos.y, pos.z);
            syncCopiedResizeMotionHistory(pos, false);
        }
    }

    private Vector3d getCopiedResizeSmallestSolidCollisionCorrection(AxisAlignedBB box) {
        double bestDistance = Double.POSITIVE_INFINITY;
        Vector3d bestCorrection = null;

        int minX = MathHelper.floor(box.minX - RESIZE_SOLID_SAFETY_CLEARANCE);
        int maxX = MathHelper.floor(box.maxX + RESIZE_SOLID_SAFETY_CLEARANCE);
        int minY = MathHelper.floor(box.minY - RESIZE_SOLID_SAFETY_CLEARANCE);
        int maxY = MathHelper.floor(box.maxY + RESIZE_SOLID_SAFETY_CLEARANCE);
        int minZ = MathHelper.floor(box.minZ - RESIZE_SOLID_SAFETY_CLEARANCE);
        int maxZ = MathHelper.floor(box.maxZ + RESIZE_SOLID_SAFETY_CLEARANCE);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos blockPos = new BlockPos(x, y, z);
                    BlockState blockState = this.level.getBlockState(blockPos);
                    VoxelShape collisionShape = blockState.getCollisionShape(this.level, blockPos);

                    if (collisionShape.isEmpty()) continue;

                    for (AxisAlignedBB localCollisionBox : collisionShape.toAabbs()) {
                        AxisAlignedBB collisionBox = localCollisionBox.move(blockPos);
                        if (!box.intersects(collisionBox)) continue;

                        ResizeCollisionPush push = getCopiedResizeSmallestPushOut(box, collisionBox);
                        if (push != null && push.distance < bestDistance) {
                            bestDistance = push.distance;
                            bestCorrection = push.vector;
                        }
                    }
                }
            }
        }

        return bestCorrection;
    }

    private ResizeCollisionPush getCopiedResizeSmallestPushOut(AxisAlignedBB box, AxisAlignedBB collisionBox) {
        ResizeCollisionPush best = null;

        best = chooseCopiedResizeSmallerPush(best, new Vector3d(-(box.maxX - collisionBox.minX + RESIZE_SOLID_SAFETY_CLEARANCE), 0.0D, 0.0D));
        best = chooseCopiedResizeSmallerPush(best, new Vector3d(collisionBox.maxX - box.minX + RESIZE_SOLID_SAFETY_CLEARANCE, 0.0D, 0.0D));
        best = chooseCopiedResizeSmallerPush(best, new Vector3d(0.0D, -(box.maxY - collisionBox.minY + RESIZE_SOLID_SAFETY_CLEARANCE), 0.0D));
        best = chooseCopiedResizeSmallerPush(best, new Vector3d(0.0D, collisionBox.maxY - box.minY + RESIZE_SOLID_SAFETY_CLEARANCE, 0.0D));
        best = chooseCopiedResizeSmallerPush(best, new Vector3d(0.0D, 0.0D, -(box.maxZ - collisionBox.minZ + RESIZE_SOLID_SAFETY_CLEARANCE)));
        best = chooseCopiedResizeSmallerPush(best, new Vector3d(0.0D, 0.0D, collisionBox.maxZ - box.minZ + RESIZE_SOLID_SAFETY_CLEARANCE));

        return best;
    }

    private ResizeCollisionPush chooseCopiedResizeSmallerPush(ResizeCollisionPush current, Vector3d vector) {
        double distance = Math.abs(vector.x) + Math.abs(vector.y) + Math.abs(vector.z);
        if (distance <= 0.0D) return current;
        if (current == null || distance < current.distance) {
            return new ResizeCollisionPush(vector, distance);
        }
        return current;
    }

    private static class ResizeCollisionPush {
        private final Vector3d vector;
        private final double distance;

        private ResizeCollisionPush(Vector3d vector, double distance) {
            this.vector = vector;
            this.distance = distance;
        }
    }

    private float clampResizeScale(float value) {
        return Math.max(RESIZE_MIN_SCALE, Math.min(RESIZE_MAX_SCALE, value));
    }

    private float getResizeHitboxSizeForScale(float scale) {
        // PortalMod's normal storage cube entity is .8 x .8.
        return Math.max(0.05F, 0.8F * clampResizeScale(scale));
    }

    private float getCopiedEntityHitboxSize(ResourceLocation copiedEntityId) {
        if (copiedEntityId == null || !"glacier".equals(copiedEntityId.getNamespace())) {
            return 0.8F;
        }

        switch (copiedEntityId.getPath()) {
            case "quarter_cube": return 0.2F;
            case "small_cube": return 0.4F;
            case "point_eight_five_cube": return 0.68F;
            case "medium_cube": return 1.2F;
            case "one_point_eight_five_cube": return 1.48F;
            case "big_cube": return 1.6F;
            case "huge_cube": return 2.4F;
            default: return 0.8F;
        }
    }

    private ResourceLocation getGlowTextureForCopiedCube(ResourceLocation typeId, ResourceLocation texture, boolean active) {
        if (typeId == null) {
            return new ResourceLocation("glacier", "textures/entity/cube/copy_cube" + (active ? "_active_glow.png" : "_glow.png"));
        }

        String namespace = typeId.getNamespace();
        String path = typeId.getPath();

        if (getDyedCubeColorFor(typeId) != null) {
            return null; // Dyed copy-cube glow is rendered dynamically by CopyCubeRenderer.
        }

        if ("portalmod".equals(namespace)) {
            if ("storage_cube".equals(path) || "companion_cube".equals(path)) {
                return new ResourceLocation("portalmod", "textures/entity/cube/" + path + (active ? "_active_glow.png" : "_glow.png"));
            }
            return null;
        }

        if ("glacier".equals(namespace)) {
            if ("glass_cube".equals(path) || "reflective_glass_cube".equals(path) || path.endsWith("_stained_glass_cube")) {
                return new ResourceLocation("glacier", "textures/entity/cube/glass_cube" + (active ? "_active_glow.png" : "_glow.png"));
            }

            // The Vintage Space Cube entity is registered as old_aperture_space_cube, but its renderer/assets use old_aperture_space_cube.
            if ("old_aperture_space_cube".equals(path) || "old_space_cube".equals(path)) {
                path = "old_aperture_space_cube";
            }

            // These size variants render with the normal storage cube texture scaled to a different model/hitbox.
            if ("quarter_cube".equals(path) || "point_eight_five_cube".equals(path) || "one_point_eight_five_cube".equals(path)) {
                return new ResourceLocation("glacier", "textures/entity/cube/storage_cube" + (active ? "_active_glow.png" : "_glow.png"));
            }

            switch (path) {
            case "activator_cube":
            case "big_cube":
            case "bunny_cube":
            case "copy_cube":
            case "dirty_activator_cube":
            case "dirty_companion_cube":
            case "dirty_cube":
            case "dirty_fire_cube":
            case "dirty_fizzle_proof_cube":
            case "dirty_gopro_cube":
            case "dirty_ice_cube":
            case "dirty_null_cube":
            case "dirty_resize_cube":
            case "dirty_space_cube":
            case "dirty_xoko_cube":
            case "dyed_cube_base":
            case "evil_companion_cube":
            case "fire_cube":
            case "fizzle_proof_cube":
            case "gopro_cube":
            case "glass_cube":
            case "reflective_glass_cube":
            case "hopping_cube":
            case "huge_cube":
            case "ice_cube":
            case "medium_cube":
            case "null_cube":
            case "classic_companion_cube":
            case "classic_cube":
            case "classic_dirty_companion_cube":
            case "classic_dirty_cube":
            case "old_aperture_fire_cube":
            case "old_aperture_fizzle_proof_cube":
            case "old_aperture_ice_cube":
            case "old_aperture_resize_cube":
            case "resize_cube":
            case "small_cube":
            case "space_cube":
            case "storage_cube":
            case "wire_mesh_cube":
            case "dirty_wire_mesh_cube":
            case "schrodingers_cube":
            case "old_aperture_space_cube":
            case "xoko_cube":
                return new ResourceLocation("glacier", "textures/entity/cube/" + path + (active ? "_active_glow.png" : "_glow.png"));
                default:
                    return null;
            }
        }

        return null;
    }

    private ResourceLocation getTextureForCopiedCube(ResourceLocation typeId) {
        if (typeId == null || isCopyCubeType(typeId)) return null;

        String namespace = typeId.getNamespace();
        String path = typeId.getPath();

        if ("portalmod".equals(namespace)) {
            if ("storage_cube".equals(path)) return new ResourceLocation("portalmod", "textures/entity/cube/storage_cube.png");
            if ("companion_cube".equals(path)) return new ResourceLocation("portalmod", "textures/entity/cube/companion_cube.png");
            if ("vintage_cube".equals(path)) return new ResourceLocation("portalmod", "textures/entity/cube/vintage_cube.png");
        }

        if ("glacier".equals(namespace)) {
            // The Vintage Space Cube entity id and texture stem do not match.
            if ("old_aperture_space_cube".equals(path) || "old_space_cube".equals(path)) {
                path = "old_aperture_space_cube";
            }

            if (getDyedCubeColorFor(typeId) != null) {
                return new ResourceLocation("glacier", "textures/entity/cube/storage_cube.png");
            }

            if (isBatteryCubeType(typeId)) {
                return new ResourceLocation("glacier", "textures/entity/cube/battery_cube.png");
            }

            if ("quarter_cube".equals(path) || "point_eight_five_cube".equals(path) || "one_point_eight_five_cube".equals(path)) {
                return new ResourceLocation("glacier", "textures/entity/cube/storage_cube.png");
            }

            return new ResourceLocation("glacier", "textures/entity/cube/" + path + ".png");
        }

        return null;
    }

    private static final class CopiedViewInfo {
        private final PlayerEntity player;
        private final Vector3d eye;
        private final Vector3d look;
        private final double distanceSqr;

        private CopiedViewInfo(PlayerEntity player, Vector3d eye, Vector3d look, double distanceSqr) {
            this.player = player;
            this.eye = eye;
            this.look = look;
            this.distanceSqr = distanceSqr;
        }
    }

    public int getConfiguredTimerTicks() {
        return Math.max(0, this.entityData.get(COPY_DURATION));
    }

    public int getConfiguredTimerSeconds() {
        int ticks = getConfiguredTimerTicks();
        return ticks <= 0 ? 0 : Math.max(1, (ticks + 19) / 20);
    }

    public int getRemainingTimerTicks() {
        return Math.max(0, this.entityData.get(REMAINING_TICKS));
    }

    public boolean isTimerPermanent() {
        return getConfiguredTimerTicks() <= 0;
    }

    public void configureTimer(int seconds, boolean permanent) {
        int ticks = permanent ? 0 : Math.max(1, Math.min(999, seconds)) * 20;
        this.entityData.set(COPY_DURATION, ticks);
        this.entityData.set(REMAINING_TICKS, hasCopiedTexture() ? ticks : 0);
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        ItemStack stack = new ItemStack(ItemInit.COPY_CUBE.get());
        net.glacier.util.CubeTimerConfig.writeTimerToItem(stack, this);
        return stack;
    }
}
