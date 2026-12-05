package net.portalmod.common.sorted.cube.glacier;

import net.glacier.GlacierConfig;
import net.glacier.compat.GravityModCompat;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.init.CriteriaTriggerInit;
import net.glacier.init.GameRuleInit;
import net.glacier.init.ItemInit;
import net.glacier.util.IcePickConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.ItemStack;
import net.minecraft.particles.BlockParticleData;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ITag;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.portalmod.common.sorted.cube.Cube;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/** Fragile laser-pass-through cube. */
public class GlassCube extends AbstractLaserPassThroughCube {
    public static final ResourceLocation SOFT_SURFACE_TAG = new ResourceLocation("glacier", "glass_cube_soft_surface");
    public static final ResourceLocation SOFT_SURFACE_WHITELIST_TAG = new ResourceLocation("glacier", "glass_cube_soft_surface_whitelist");
    public static final ResourceLocation SOFT_SURFACE_NESTED_WHITELIST_TAG = new ResourceLocation("glacier", "glass_cube_soft_surface/whitelist");

    private static final double SHATTER_FALL_SPEED = 0.68D;
    private static final float PLAYER_HEAD_SHATTER_DAMAGE = 2.0F;
    private boolean shattered = false;

    public GlassCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        boolean wasGrounded = this.wasOnGround;
        Vector3d previousWorldMotion = this.getDeltaMovement();
        double previousFallSpeed = getGravityRelativeFallSpeed(this, this.oldDeltaY);

        super.tick();

        if (IcePickConfig.isFunctionalityDisabled(this)) {
            return;
        }

        if (!this.level.isClientSide
                && !this.shattered
                && !IcePickConfig.isShatterProof(this)
                && previousFallSpeed < -SHATTER_FALL_SPEED) {
            PlayerEntity headVictim = findPlayerHeadShatterVictim(this, previousFallSpeed, previousWorldMotion);
            if (headVictim != null) {
                hurtPlayerForHeadShatter(this, headVictim);
                shatter();
                return;
            }
        }

        if (!this.level.isClientSide
                && !this.shattered
                && !IcePickConfig.isShatterProof(this)
                && this.isOnGround()
                && !wasGrounded) {
            if (previousFallSpeed < -0.15D && bounceFromSlimeSurface(previousFallSpeed)) {
                return;
            }
            if (previousFallSpeed < -SHATTER_FALL_SPEED && !isLandingOnSoftSurface()) {
                shatter();
            }
        }
    }

    protected void shatter() {
        this.shattered = true;
        shatterEntityLikeGlass(this);
    }

    /** Shared Glass-style destruction used by the Ice Pick Shatterable option on normal Cubes. */
    public static void shatterEntityLikeGlass(Entity entity) {
        if (entity == null || entity.level == null || entity.level.isClientSide) return;
        entity.level.playSound(null,
                entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.GLASS_BREAK,
                SoundCategory.NEUTRAL,
                0.95F,
                0.92F + entity.level.random.nextFloat() * 0.16F);
        if (entity.level instanceof ServerWorld) {
            ((ServerWorld)entity.level).sendParticles(
                    new BlockParticleData(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()),
                    entity.getX(), entity.getY(0.5D), entity.getZ(),
                    64,
                    0.42D, 0.42D, 0.42D,
                    0.085D);
        }
        entity.remove();
    }

    public static PlayerEntity findPlayerHeadShatterVictim(Entity cubeEntity) {
        double previousFallSpeed = cubeEntity instanceof Cube ? ((Cube)cubeEntity).oldDeltaY : -SHATTER_FALL_SPEED;
        return findPlayerHeadShatterVictim(cubeEntity, previousFallSpeed);
    }

    public static PlayerEntity findPlayerHeadShatterVictim(Entity cubeEntity, double previousFallSpeed) {
        return findPlayerHeadImpactVictim(cubeEntity, previousFallSpeed);
    }

    public static PlayerEntity findPlayerHeadShatterVictim(Entity cubeEntity,
                                                            double previousFallSpeed,
                                                            Vector3d previousWorldMotion) {
        if (cubeEntity == null || previousWorldMotion == null
                || !Double.isFinite(previousWorldMotion.x)
                || !Double.isFinite(previousWorldMotion.y)
                || !Double.isFinite(previousWorldMotion.z)) {
            return findPlayerHeadImpactVictim(cubeEntity, previousFallSpeed);
        }

        AxisAlignedBB currentBox = getHeadShatterPhysicalBounds(cubeEntity);
        AxisAlignedBB previousBox = currentBox.move(
                -previousWorldMotion.x,
                -previousWorldMotion.y,
                -previousWorldMotion.z);
        return findPlayerHeadImpactVictim(cubeEntity, previousBox, currentBox, previousFallSpeed);
    }

    /** Finds a player whose upper hull/head was crossed by a falling cube this tick. */
    public static PlayerEntity findPlayerHeadImpactVictim(Entity cubeEntity, double previousFallSpeed) {
        if (cubeEntity == null || cubeEntity.level == null) {
            return null;
        }

        AxisAlignedBB currentBox = getHeadShatterPhysicalBounds(cubeEntity);
        double currentBottomY = currentBox.minY;
        double previousBottomY = previousFallSpeed < 0.0D
                ? currentBottomY - previousFallSpeed
                : currentBottomY;

        // Entity#yo stores the previous entity origin, not necessarily the lower edge of the rotated model body.
        double physicalBottomOffset = currentBox.minY - cubeEntity.getY();
        previousBottomY = Math.max(previousBottomY, cubeEntity.yo + physicalBottomOffset);
        AxisAlignedBB previousBox = new AxisAlignedBB(
                currentBox.minX,
                previousBottomY,
                currentBox.minZ,
                currentBox.maxX,
                previousBottomY + currentBox.getYsize(),
                currentBox.maxZ);
        return findPlayerHeadImpactVictim(cubeEntity, previousBox, currentBox, previousFallSpeed);
    }

    /** Finds a player whose upper hull/head was crossed by a falling cube this tick. */
    public static PlayerEntity findPlayerHeadImpactVictim(Entity cubeEntity,
                                                          AxisAlignedBB previousCubeBox,
                                                          AxisAlignedBB currentCubeBox,
                                                          double previousFallSpeed) {
        if (cubeEntity == null || cubeEntity.level == null || previousCubeBox == null || currentCubeBox == null) {
            return null;
        }
        if (previousFallSpeed >= -0.18D) {
            return null;
        }

        AxisAlignedBB sweptCubeBox = new AxisAlignedBB(
                Math.min(previousCubeBox.minX, currentCubeBox.minX),
                Math.min(previousCubeBox.minY, currentCubeBox.minY),
                Math.min(previousCubeBox.minZ, currentCubeBox.minZ),
                Math.max(previousCubeBox.maxX, currentCubeBox.maxX),
                Math.max(previousCubeBox.maxY, currentCubeBox.maxY),
                Math.max(previousCubeBox.maxZ, currentCubeBox.maxZ)).inflate(0.24D, 0.35D, 0.24D);
        List<Entity> entities = cubeEntity.level.getEntities(cubeEntity, sweptCubeBox);
        for (Entity entity : entities) {
            if (!(entity instanceof PlayerEntity) || !entity.isAlive()) {
                continue;
            }

            PlayerEntity player = (PlayerEntity)entity;
            boolean hit = GravityModCompat.isNonDownGravity(cubeEntity)
                    ? isCubeBottomSweepOnPlayerHeadGravityAware(cubeEntity, previousCubeBox, currentCubeBox, player)
                    : isCubeBottomSweepOnPlayerHead(previousCubeBox, currentCubeBox, player);
            if (hit) {
                return player;
            }
        }

        return null;
    }

    private static AxisAlignedBB getHeadShatterPhysicalBounds(Entity cubeEntity) {
        if (cubeEntity instanceof Cube) {
            AxisAlignedBB physical = ModelCubeCollisionResolver.getPhysicalBounds((Cube)cubeEntity);
            if (physical != null) {
                return physical.inflate(1.0E-5D);
            }
        }
        return cubeEntity.getBoundingBox().inflate(1.0E-5D);
    }

    public static void hurtPlayerForHeadShatter(Entity cubeEntity, PlayerEntity player) {
        if (cubeEntity == null || player == null || cubeEntity.level == null || cubeEntity.level.isClientSide) {
            return;
        }

        // Mind-Shattering Experience belongs to the Glass Cube head-shatter event, not to whether cube damage is enabled.
        if (player instanceof ServerPlayerEntity) {
            CriteriaTriggerInit.MIND_SHATTERING_EXPERIENCE.trigger((ServerPlayerEntity)player);
        }

        if (!cubeEntity.level.getGameRules().getBoolean(GameRuleInit.DO_CUBE_DAMAGE)) {
            return;
        }

        DamageSource source = cubeEntity instanceof LivingEntity
                ? Cube.cube((LivingEntity)cubeEntity)
                : DamageSource.GENERIC;
        player.hurt(source, PLAYER_HEAD_SHATTER_DAMAGE);
    }

    private static boolean isCubeBottomSweepOnPlayerHeadGravityAware(Entity cubeEntity,
                                                                        AxisAlignedBB previousCubeBox,
                                                                        AxisAlignedBB currentCubeBox,
                                                                        PlayerEntity player) {
        Vector3d origin = cubeEntity.position();
        AxisAlignedBB previousLocal = GravityAwareCubeMotion.toLocalBounds(cubeEntity, previousCubeBox, origin);
        AxisAlignedBB currentLocal = GravityAwareCubeMotion.toLocalBounds(cubeEntity, currentCubeBox, origin);
        AxisAlignedBB playerLocal = GravityAwareCubeMotion.toLocalBounds(cubeEntity, player.getBoundingBox(), origin);
        return isLocalCubeBottomSweepOnPlayerHead(previousLocal, currentLocal, playerLocal, player.getBbHeight());
    }

    private static boolean isLocalCubeBottomSweepOnPlayerHead(AxisAlignedBB previousCubeBox,
                                                                AxisAlignedBB currentCubeBox,
                                                                AxisAlignedBB playerBox,
                                                                float logicalPlayerHeight) {
        double xOverlapCurrent = Math.min(currentCubeBox.maxX, playerBox.maxX) - Math.max(currentCubeBox.minX, playerBox.minX);
        double zOverlapCurrent = Math.min(currentCubeBox.maxZ, playerBox.maxZ) - Math.max(currentCubeBox.minZ, playerBox.minZ);
        double xOverlapPrevious = Math.min(previousCubeBox.maxX, playerBox.maxX) - Math.max(previousCubeBox.minX, playerBox.minX);
        double zOverlapPrevious = Math.min(previousCubeBox.maxZ, playerBox.maxZ) - Math.max(previousCubeBox.minZ, playerBox.minZ);
        if (Math.max(xOverlapCurrent, xOverlapPrevious) <= 0.04D
                || Math.max(zOverlapCurrent, zOverlapPrevious) <= 0.04D) {
            return false;
        }

        double previousBottom = previousCubeBox.minY;
        double currentBottom = currentCubeBox.minY;
        double playerBase = playerBox.minY;
        double currentHeadTop = playerBox.maxY;
        double standingHeadTop = playerBase + Math.max(1.8D, logicalPlayerHeight);
        double upperHullTop = Math.max(currentHeadTop, standingHeadTop);
        double upperHullBottom = playerBase + 0.72D;
        double sweptTop = Math.max(previousBottom, currentBottom);
        double sweptBottom = Math.min(previousBottom, currentBottom);

        boolean fallingThroughUpperHull = previousBottom >= upperHullBottom - 0.15D
                && currentBottom <= upperHullTop + 0.42D
                && sweptTop >= upperHullBottom
                && sweptBottom <= upperHullTop + 0.42D;
        boolean finalBottomStillInHeadWindow = currentBottom >= upperHullBottom - 0.28D
                && currentBottom <= upperHullTop + 0.42D;
        boolean playerWasForcedLowUnderCube = currentHeadTop < playerBase + 1.15D
                && currentBottom <= standingHeadTop + 0.42D
                && previousBottom >= playerBase + 0.90D;
        return fallingThroughUpperHull || finalBottomStillInHeadWindow || playerWasForcedLowUnderCube;
    }

    private static boolean isCubeBottomSweepOnPlayerHead(AxisAlignedBB previousCubeBox, AxisAlignedBB currentCubeBox, PlayerEntity player) {
        AxisAlignedBB playerBox = player.getBoundingBox();

        double xOverlapCurrent = Math.min(currentCubeBox.maxX, playerBox.maxX) - Math.max(currentCubeBox.minX, playerBox.minX);
        double zOverlapCurrent = Math.min(currentCubeBox.maxZ, playerBox.maxZ) - Math.max(currentCubeBox.minZ, playerBox.minZ);
        double xOverlapPrevious = Math.min(previousCubeBox.maxX, playerBox.maxX) - Math.max(previousCubeBox.minX, playerBox.minX);
        double zOverlapPrevious = Math.min(previousCubeBox.maxZ, playerBox.maxZ) - Math.max(previousCubeBox.minZ, playerBox.minZ);
        double xOverlap = Math.max(xOverlapCurrent, xOverlapPrevious);
        double zOverlap = Math.max(zOverlapCurrent, zOverlapPrevious);
        if (xOverlap <= 0.04D || zOverlap <= 0.04D) {
            return false;
        }

        double previousBottomY = previousCubeBox.minY;
        double currentBottomY = currentCubeBox.minY;
        double sweptTopY = Math.max(currentBottomY, previousBottomY);
        double sweptBottomY = Math.min(currentBottomY, previousBottomY);

        // If Minecraft has already compressed the player into crawl/swim pose, the current bounding-box top is too low to prove a head hit.
        double playerBaseY = playerBox.minY;
        double currentHeadTopY = playerBox.maxY;
        double standingUpperHullTopY = playerBaseY + 1.95D;
        double upperHullTopY = Math.max(currentHeadTopY, standingUpperHullTopY);
        double upperHullBottomY = playerBaseY + 0.72D;

        boolean fallingThroughUpperHull = previousBottomY >= upperHullBottomY - 0.15D
                && currentBottomY <= upperHullTopY + 0.42D
                && sweptTopY >= upperHullBottomY
                && sweptBottomY <= upperHullTopY + 0.42D;
        boolean finalBottomStillInHeadWindow = currentBottomY >= upperHullBottomY - 0.28D
                && currentBottomY <= upperHullTopY + 0.42D;
        boolean playerWasForcedLowUnderCube = currentHeadTopY < playerBaseY + 1.15D
                && currentBottomY <= standingUpperHullTopY + 0.42D
                && previousBottomY >= playerBaseY + 0.90D;

        return fallingThroughUpperHull || finalBottomStillInHeadWindow || playerWasForcedLowUnderCube;
    }

    private void spawnGlassShatterParticles() {
        if (!(this.level instanceof ServerWorld)) {
            return;
        }

        ServerWorld serverWorld = (ServerWorld)this.level;
        double centerX = this.getX();
        double centerY = this.getY(0.5D);
        double centerZ = this.getZ();

        serverWorld.sendParticles(
                new BlockParticleData(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()),
                centerX, centerY, centerZ,
                64,
                0.42D, 0.42D, 0.42D,
                0.085D);
    }

    private boolean isLandingOnSoftSurface() {
        return isGlassCubeSoftLanding(this);
    }

    private boolean bounceFromSlimeSurface(double previousFallSpeed) {
        if (!isGlassCubeLandingOnSlime(this)) {
            return false;
        }

        double bounceY = Math.min(1.25D, Math.max(0.25D, -previousFallSpeed * 0.85D));
        Vector3d localMotion = GravityModCompat.worldToLocal(this, this.getDeltaMovement());
        Vector3d localBounce = new Vector3d(localMotion.x * 0.9D, bounceY, localMotion.z * 0.9D);
        this.setDeltaMovement(GravityModCompat.localToWorld(this, localBounce));
        this.fallDistance = 0.0F;
        this.hasImpulse = true;
        return true;
    }

    /** Returns the previous/local falling speed while preserving the old DOWN path exactly. */
    public static double getGravityRelativeFallSpeed(Entity entity, double downFallback) {
        if (entity == null || !GravityModCompat.isNonDownGravity(entity)) {
            return downFallback;
        }
        return GravityModCompat.worldToLocal(entity, entity.getDeltaMovement()).y;
    }

    public static boolean isGlassCubeSoftLanding(Entity entity) {
        if (entity == null || entity.level == null) return false;
        if (!GravityModCompat.isNonDownGravity(entity)) {
            return isGlassCubeSoftLanding(entity.level, entity.getBoundingBox());
        }
        return isTwoBlockDeepWaterLanding(entity)
                || isGravityRelativeLandingOnState(entity, GlassCube::isSoftSurface);
    }

    public static boolean isGlassCubeLandingOnSlime(Entity entity) {
        if (entity == null || entity.level == null) return false;
        if (!GravityModCompat.isNonDownGravity(entity)) {
            return isGlassCubeLandingOnSlime(entity.level, entity.getBoundingBox());
        }
        return isGravityRelativeLandingOnState(entity, state -> state.getBlock() == Blocks.SLIME_BLOCK);
    }

    private static boolean isGravityRelativeLandingOnState(Entity entity, Predicate<BlockState> predicate) {
        AxisAlignedBB worldBox = entity.getBoundingBox();
        Vector3d origin = entity.position();
        AxisAlignedBB localBox = GravityAwareCubeMotion.toLocalBounds(entity, worldBox, origin);
        AxisAlignedBB search = worldBox.inflate(1.25D);
        int minX = MathHelper.floor(search.minX);
        int maxX = MathHelper.floor(search.maxX);
        int minY = MathHelper.floor(search.minY);
        int maxY = MathHelper.floor(search.maxY);
        int minZ = MathHelper.floor(search.minZ);
        int maxZ = MathHelper.floor(search.maxZ);

        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutable.set(x, y, z);
                    BlockState state = entity.level.getBlockState(mutable);
                    if (!predicate.test(state)) continue;

                    VoxelShape shape = state.getCollisionShape(entity.level, mutable);
                    List<AxisAlignedBB> boxes = shape.isEmpty()
                            ? java.util.Collections.singletonList(new AxisAlignedBB(mutable))
                            : shape.toAabbs();
                    for (AxisAlignedBB shapeBox : boxes) {
                        AxisAlignedBB worldCollision = shape.isEmpty() ? shapeBox : shapeBox.move(mutable);
                        AxisAlignedBB localCollision = GravityAwareCubeMotion.toLocalBounds(entity, worldCollision, origin);
                        boolean overlapX = localCollision.maxX > localBox.minX + 0.001D
                                && localCollision.minX < localBox.maxX - 0.001D;
                        boolean overlapZ = localCollision.maxZ > localBox.minZ + 0.001D
                                && localCollision.minZ < localBox.maxZ - 0.001D;
                        if (!overlapX || !overlapZ) continue;

                        double supportTop = localCollision.maxY;
                        if (supportTop >= localBox.minY - 0.18D
                                && supportTop <= localBox.minY + 0.20D) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static boolean isTwoBlockDeepWaterLanding(Entity entity) {
        AxisAlignedBB worldBox = entity.getBoundingBox();
        Vector3d origin = entity.position();
        AxisAlignedBB localBox = GravityAwareCubeMotion.toLocalBounds(entity, worldBox, origin);
        double[] xs = {localBox.minX + 0.05D, (localBox.minX + localBox.maxX) * 0.5D, localBox.maxX - 0.05D};
        double[] zs = {localBox.minZ + 0.05D, (localBox.minZ + localBox.maxZ) * 0.5D, localBox.maxZ - 0.05D};

        for (double x : xs) {
            for (double z : zs) {
                Vector3d lowerWorld = origin.add(GravityModCompat.localToWorld(entity,
                        new Vector3d(x, localBox.minY + 0.05D, z)));
                Vector3d upperWorld = origin.add(GravityModCompat.localToWorld(entity,
                        new Vector3d(x, localBox.minY + 1.05D, z)));
                BlockPos lower = new BlockPos(lowerWorld.x, lowerWorld.y, lowerWorld.z);
                BlockPos upper = new BlockPos(upperWorld.x, upperWorld.y, upperWorld.z);
                if (isWater(entity.level, lower) && isWater(entity.level, upper)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isGlassCubeSoftLanding(World level, AxisAlignedBB box) {
        if (level == null || box == null) {
            return false;
        }

        if (isTwoBlockDeepWaterLanding(level, box)) {
            return true;
        }

        int minX = MathHelper.floor(box.minX + 0.001D);
        int maxX = MathHelper.floor(box.maxX - 0.001D);
        int minZ = MathHelper.floor(box.minZ + 0.001D);
        int maxZ = MathHelper.floor(box.maxZ - 0.001D);
        int lowerY = MathHelper.floor(box.minY - 0.08D);
        int upperY = MathHelper.floor(box.minY + 0.12D);

        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int x = minX; x <= maxX; x++) {
            for (int y = lowerY; y <= upperY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutable.set(x, y, z);
                    if (isSoftSurface(level.getBlockState(mutable))) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public static boolean isGlassCubeLandingOnSlime(World level, AxisAlignedBB box) {
        if (level == null || box == null) {
            return false;
        }

        int minX = MathHelper.floor(box.minX + 0.001D);
        int maxX = MathHelper.floor(box.maxX - 0.001D);
        int minZ = MathHelper.floor(box.minZ + 0.001D);
        int maxZ = MathHelper.floor(box.maxZ - 0.001D);
        int lowerY = MathHelper.floor(box.minY - 0.08D);
        int upperY = MathHelper.floor(box.minY + 0.12D);

        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int x = minX; x <= maxX; x++) {
            for (int y = lowerY; y <= upperY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutable.set(x, y, z);
                    if (level.getBlockState(mutable).getBlock() == Blocks.SLIME_BLOCK) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private static boolean isTwoBlockDeepWaterLanding(World level, AxisAlignedBB box) {
        int minX = MathHelper.floor(box.minX + 0.001D);
        int maxX = MathHelper.floor(box.maxX - 0.001D);
        int minZ = MathHelper.floor(box.minZ + 0.001D);
        int maxZ = MathHelper.floor(box.maxZ - 0.001D);
        int waterY = MathHelper.floor(box.minY + 0.05D);

        BlockPos.Mutable lower = new BlockPos.Mutable();
        BlockPos.Mutable upper = new BlockPos.Mutable();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                lower.set(x, waterY, z);
                upper.set(x, waterY + 1, z);
                if (isWater(level, lower) && isWater(level, upper)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean isWater(World level, BlockPos pos) {
        FluidState fluidState = level.getFluidState(pos);
        if (fluidState.is(FluidTags.WATER)) {
            return true;
        }
        return level.getBlockState(pos).getBlock() == Blocks.WATER;
    }

    public static boolean isSoftSurface(BlockState state) {
        if (state == null || state.getBlock() == null) {
            return false;
        }

        ResourceLocation id = state.getBlock().getRegistryName();
        if (id == null) {
            return false;
        }

        return isBuiltInSoftSurface(id)
                || GlacierConfig.isGlassCubeSoftSurfaceWhitelisted(id)
                || hasBlockTag(state, SOFT_SURFACE_TAG)
                || hasBlockTag(state, SOFT_SURFACE_WHITELIST_TAG)
                || hasBlockTag(state, SOFT_SURFACE_NESTED_WHITELIST_TAG);
    }

    private static boolean isBuiltInSoftSurface(ResourceLocation id) {
        String namespace = id.getNamespace() == null ? "" : id.getNamespace().toLowerCase(Locale.ROOT);
        String path = id.getPath() == null ? "" : id.getPath().toLowerCase(Locale.ROOT);

        if ("minecraft".equals(namespace)
                && (path.endsWith("_wool")
                || path.endsWith("_carpet")
                || "hay_block".equals(path)
                || "slime_block".equals(path)
                || "honey_block".equals(path))) {
            return true;
        }

        return path.contains("repulsion_gel") || path.contains("physics_repulsion_field");
    }

    private static boolean hasBlockTag(BlockState state, ResourceLocation tagId) {
        try {
            ITag<Block> tag = net.minecraft.tags.BlockTags.getAllTags().getTag(tagId);
            return tag != null && tag.contains(state.getBlock());
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.GLASS_CUBE.get());
    }
}
