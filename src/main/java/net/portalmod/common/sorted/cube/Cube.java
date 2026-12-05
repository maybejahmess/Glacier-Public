package net.portalmod.common.sorted.cube;

import net.glacier.common.CubeFluidContact;
import net.glacier.collision.ModelCubeCollisionResolver;
import net.glacier.common.sorted.sendificator.SendificatorBlock;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.sorted.button.SuperButtonBlock;
import net.portalmod.core.init.BlockInit;
import net.portalmod.core.init.CriteriaTriggerInit;
import net.portalmod.core.init.EntityInit;
import net.portalmod.core.init.SoundInit;
import net.portalmod.core.util.ModUtil;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

public class Cube extends TestElementEntity {

    private static final DataParameter<Boolean> GLACIER_SENDIFICATOR_ACTIVE =
            EntityDataManager.defineId(Cube.class, DataSerializers.BOOLEAN);

    public double oldDeltaY = 0;
    public boolean oldActive = true;
    public boolean wasOnGround = true;
    public float wasVerticalSpeed = 0;

    /** Weak backup for a Cube dismount performed outside the normal stopRiding path. */
    private WeakReference<PlayerEntity> glacier$lastCarryingPlayer;

    public Cube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(GLACIER_SENDIFICATOR_ACTIVE, false);
    }
    
    public static DamageSource cube(LivingEntity entity) {
        return new EntityDamageSource("cube", entity);
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return MobEntity.createMobAttributes();
    }

    @Override
    public void remove() {
        this.glacier$lastCarryingPlayer = null;
        super.remove();
    }

    /**
     * Register the release at the actual Cube dismount entry point. Previous Glacier
     * versions only listened through an optional TestElementEntity mixin; that could
     * leave the recent-drop table empty while PortalMod was already pushing the player.
     *
     * Register before AND after the parent method. The first registration covers any
     * release-time collision/repositioning; the second covers the subsequent movement
     * ticks. This doesn't change the parent's throw velocity or release positioning.
     */
    @Override
    public void stopRiding() {
        Entity formerVehicle = this.getVehicle();
        PlayerEntity holder = formerVehicle instanceof PlayerEntity
                ? (PlayerEntity)formerVehicle : null;
        if (holder != null) {
            ModelCubeCollisionResolver.registerRecentPlayerDrop(this, holder);
        }
        super.stopRiding();
        if (holder != null && this.getVehicle() != formerVehicle) {
            ModelCubeCollisionResolver.registerRecentPlayerDrop(this, holder);
            ModelCubeCollisionResolver.separateDroppedCubeFromHolder(this, holder);
            this.glacier$lastCarryingPlayer = null;
        }
    }

    @Override
    public boolean isPushable() {
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return entity instanceof PlayerEntity
                && !ModelCubeCollisionResolver.shouldSuppressPlayerCubeCollision(
                        (PlayerEntity)entity, this)
                && !entity.hasPassenger(this)
                && super.canCollideWith(entity);
    }

    @Override
    public void setSecondsOnFire(int seconds) {
        if (CubeFluidContact.isTouchingLava(this)) {
            this.clearFire();
            return;
        }
        super.setSecondsOnFire(seconds);
    }

    @Override
    public boolean isOnFire() {
        return !CubeFluidContact.isTouchingLava(this) && super.isOnFire();
    }

    @Override
    public void tick() {
        // Track held -> unheld transitions even if another PortalMod/Gravity Mod
        // code path removes the passenger without invoking Cube#stopRiding normally.
        // The backup reference is cleared immediately after the release is observed.
        Entity vehicle = this.getVehicle();
        if (vehicle instanceof PlayerEntity) {
            if (this.glacier$lastCarryingPlayer == null
                    || this.glacier$lastCarryingPlayer.get() != vehicle) {
                this.glacier$lastCarryingPlayer = new WeakReference<>((PlayerEntity)vehicle);
            }
        } else if (this.glacier$lastCarryingPlayer != null) {
            PlayerEntity previousHolder = this.glacier$lastCarryingPlayer.get();
            this.glacier$lastCarryingPlayer = null;
            if (previousHolder != null) {
                ModelCubeCollisionResolver.registerRecentPlayerDrop(this, previousHolder);
                ModelCubeCollisionResolver.separateDroppedCubeFromHolder(this, previousHolder);
            }
        }
        super.tick();

        if (this.getType() == EntityInit.GABE.get() && this.random.nextDouble() < 0.001) {
            this.playSound(SoundInit.CUBE_GABE.get(), 3, ModUtil.randomSlightSoundPitch());
        }

        if (!this.isFizzling()) {

            // Super Buttons expose their active state to Cube#isActive through synced blockstate.
            // Do the equivalent for Sendificators by syncing the cube's occupancy state itself,
            // so the client glow renderer never has to guess from local block/entity interpolation.
            if (!this.level.isClientSide) {
                this.entityData.set(GLACIER_SENDIFICATOR_ACTIVE, this.glacier$isOnSendificatorTrigger());
            }

            // Todo only super button.
            if (!this.level.isClientSide && this.isPassenger() && this.isActive() && !this.oldActive) {
                CriteriaTriggerInit.CUBE_ON_BUTTON.get().trigger((ServerPlayerEntity) this.getVehicle());
            }

            this.oldActive = isActive();

//        System.out.println(this.position());
//        System.out.println(this.getDeltaMovement());
//        System.out.println(((ITeleportable)this).getLastUsedPortal());

// Debug print for cube position changes.

            // Todo better damage system.

            AxisAlignedBB aabb = getBoundingBox().inflate(1.0E-7D);
            List<Entity> entities = this.level.getEntities(this, aabb.inflate(1.0E-1D));

            for (Entity entity : entities) {
                AxisAlignedBB entityAABB = entity.getBoundingBox();
                double x0 = (aabb.maxX - entityAABB.minX);
                double x1 = -(aabb.minX - entityAABB.maxX);
                double y1 = -(aabb.minY - entityAABB.maxY);
                double z0 = (aabb.maxZ - entityAABB.minZ);
                double z1 = -(aabb.minZ - entityAABB.maxZ);

                double x = Math.min(x0, x1);
                double z = Math.min(z0, z1);

                if (y1 < x && y1 < z && getDeltaMovement().y > -.1 && oldDeltaY < -0.5f && entity instanceof LivingEntity) {
                    DamageSource damageSource = cube(this);
                    float damage = (float) oldDeltaY * -3;
                    ((LivingEntity) entity).getCombatTracker().recordDamage(damageSource, ((LivingEntity) entity).getHealth(), damage);
                    entity.hurt(damageSource, damage);
                }
            }

            if (this.isOnGround() && !this.wasOnGround && oldDeltaY < -0.3) {
                float volume = MathHelper.clamp((float) -this.oldDeltaY, 0, 1);
                this.level.playSound(null, this.position().x, this.position().y, this.position().z, SoundInit.CUBE_HIT.get(), SoundCategory.NEUTRAL, volume, ModUtil.randomSoundPitch());
            }

            this.wasOnGround = this.isOnGround();

            // Push when entity near (copied from BoatEntity).
            this.checkInsideBlocks();
            List<Entity> list = this.level.getEntities(this, this.getBoundingBox().inflate(0.05, -0.01, 0.05), EntityPredicates.pushableBy(this));
            for(Entity entity : list) {
                // PortalMod has its own BoatEntity-style crowd push here, separate
                // from World#getEntityCollisions and Gravity Mod's floor streams.
                // Skipping the former holder at this source prevents the cube-hop
                // boost even when a collision-stream mixin is bypassed.
                if (entity instanceof PlayerEntity
                        && ModelCubeCollisionResolver.shouldSuppressPlayerCubeCollision(
                                (PlayerEntity)entity, this)) {
                    continue;
                }
                this.push(entity);
            }
        }

        this.yBodyRot = this.yRot;

        oldDeltaY = getDeltaMovement().y;

        this.yHeadRot = this.yBodyRot;
    }

    public void onSpawnedByPlayer() {
        this.level.playSound(null, this.position().x, this.position().y, this.position().z, SoundInit.CUBE_HIT.get(), SoundCategory.NEUTRAL, 0.5f, ModUtil.randomSoundPitch());
    }

    @Override
    public boolean isPassenger() {
        return super.isPassenger();
    }

    public boolean isActive() {
        // Sendificator occupancy is server-authoritative and synchronized on the cube entity.
        // PortalMod's existing glow layers already call Cube#isActive(), so this drives the exact
        // same orange active-glow textures they use for Super Buttons.
        if (this.entityData.get(GLACIER_SENDIFICATOR_ACTIVE)) {
            return true;
        }

        // Preserve PortalMod's original Super Button behavior unchanged.
        AxisAlignedBB cubeBounds = this.getBoundingBox();
        for(int z = -1; z <= 1; z++) {
            for(int y = -1; y <= 1; y++) {
                for(int x = -1; x <= 1; x++) {
                    BlockPos pos = new BlockPos(x, y, z).offset(this.blockPosition());
                    BlockState state = this.level.getBlockState(pos);
                    if(state.getBlock() == BlockInit.SUPER_BUTTON.get() && state.getValue(SuperButtonBlock.ACTIVE)) {
                        if(((SuperButtonBlock)BlockInit.SUPER_BUTTON.get()).getTrigger(state, pos).intersects(cubeBounds)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private boolean glacier$isOnSendificatorTrigger() {
        AxisAlignedBB cubeBounds = this.getBoundingBox();

        // Use the entity bounds rather than just blockPosition so this remains reliable when the
        // cube rests over the seam between the four Sendificator quadrants or has a resized hitbox.
        int minX = MathHelper.floor(cubeBounds.minX - 0.25D);
        int minY = MathHelper.floor(cubeBounds.minY - 0.25D);
        int minZ = MathHelper.floor(cubeBounds.minZ - 0.25D);
        int maxX = MathHelper.floor(cubeBounds.maxX + 0.25D);
        int maxY = MathHelper.floor(cubeBounds.maxY + 0.25D);
        int maxZ = MathHelper.floor(cubeBounds.maxZ + 0.25D);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = this.level.getBlockState(pos);
                    if (!(state.getBlock() instanceof SendificatorBlock)) continue;
                    AxisAlignedBB trigger = ((SendificatorBlock) state.getBlock()).getCubeTrigger(state, pos);
                    if (trigger != null && trigger.intersects(cubeBounds)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    protected boolean isMovementNoisy() {
        // Entity#move and Gravity Mod's relative movement bookkeeping both use this gate before entering the block-step path.
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // Cubes are Test Elements, not walking mobs.
    }

    @Override
    protected int calculateFallDamage(float f1, float f2) {
        return 0;
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return new ArrayList<>();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlotType slotType) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlotType slotType, ItemStack itemStack) {}

    @Override
    public HandSide getMainArm() {
        return HandSide.RIGHT;
    }
}