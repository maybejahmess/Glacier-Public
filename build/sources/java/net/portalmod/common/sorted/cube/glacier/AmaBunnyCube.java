package net.portalmod.common.sorted.cube.glacier;

import net.glacier.init.EntityInit;
import net.glacier.compat.GravityModCompat;
import net.glacier.init.ItemInit;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.portalmod.common.entities.CTestElementHoldingPacket;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.core.init.PacketInit;
import net.portalmod.core.math.Vec3;
import net.portalmod.core.util.ModUtil;

import java.util.Comparator;
import java.util.List;

/** PortalMod-style cube variant for Glacier. */
public class AmaBunnyCube extends Cube {
    private static final String SPECIAL_TARGET_PLAYER = "mrgrindinggores";
    private static final String LEX_TARGET_PLAYER = "LexLim";
    private static final double CARROT_ITEM_SEARCH_RANGE = 16.0D;
    private static final double CARROT_EAT_DISTANCE_SQR = 1.35D;

    private int hopCooldown = 20;
    private int specialTargetDamageCooldown = 0;

    public AmaBunnyCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    public void tick() {
        super.tick();


        if (this.level.isClientSide || this.isFizzling() || this.isPassenger()) {
            return;
        }

        damageSpecialTargetIfTouching();

        ItemEntity carrotItem = getNearestGroundCarrotItem();
        if (carrotItem != null && this.distanceToSqr(carrotItem) <= CARROT_EAT_DISTANCE_SQR) {
            eatGroundCarrot(carrotItem);
            this.hopCooldown = 8;
            return;
        }

        Entity target = getNearestSpecialTargetPlayer();
        if (target == null) {
            target = carrotItem;
        }
        if (target == null) {
            target = getNearestCarrotPlayer();
        }
        if (target == null) {
            this.hopCooldown = 10;
            return;
        }

        if (isTopBlocked()) {
            this.setDeltaMovement(GravityAwareCubeMotion.dampForBlockedTop(this));
            this.hasImpulse = true;
            this.hopCooldown = 8;
            return;
        }

        if (this.hopCooldown > 0) {
            this.hopCooldown--;
            return;
        }

        Vector3d toTargetWorld = target.getBoundingBox().getCenter().subtract(this.getBoundingBox().getCenter());
        Vector3d toTarget = GravityModCompat.worldToLocal(this, toTargetWorld);
        double distance = Math.max(0.001D, Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z));
        double x = (toTarget.x / distance) * 0.42D;
        double z = (toTarget.z / distance) * 0.42D;
        double y = 0.42D + this.random.nextDouble() * 0.18D;

        faceHopDirection(x, z);
        this.setDeltaMovement(GravityAwareCubeMotion.addLocalImpulse(
                this, new Vector3d(x, y, z)));
        this.hasImpulse = true;
        this.hopCooldown = 14 + this.random.nextInt(25);
    }

    @Override
    public void rideTick() {
        super.rideTick();
        updateActualHeldFacing();
    }

    /** PortalMod writes the holder-facing yaw during rideTick. */
    private void updateActualHeldFacing() {
        if (!this.level.isClientSide || !(this.getVehicle() instanceof PlayerEntity)) {
            return;
        }

        // TestElementEntity has just calculated and transmitted PortalMod's normal held yaw.
        float targetYaw = MathHelper.wrapDegrees(this.yRot + 180.0F);
        this.yRot = targetYaw;
        this.yRotO = targetYaw;
        this.yBodyRot = targetYaw;
        this.yBodyRotO = targetYaw;
        this.yHeadRot = targetYaw;
        this.yHeadRotO = targetYaw;

        PacketInit.INSTANCE.sendToServer(new CTestElementHoldingPacket(
                this.getId(),
                new Vec3(ModUtil.getOldPos(this)),
                new Vec3(this.position()),
                targetYaw,
                targetYaw));
    }

    @Override
    public ActionResultType interactAt(PlayerEntity player, Vector3d pos, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isGoldenCarrot(stack)) {
            if (!this.level.isClientSide) {
                playEatFeedback();
                duplicateBunnyCube();
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
            }
            return ActionResultType.sidedSuccess(this.level.isClientSide);
        }

        if (isCarrot(stack)) {
            if (!this.level.isClientSide) {
                playEatFeedback();
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
            }
            return ActionResultType.sidedSuccess(this.level.isClientSide);
        }

        return ActionResultType.PASS;
    }

    private void eatGroundCarrot(ItemEntity carrotItem) {
        if (carrotItem == null || !carrotItem.isAlive()) {
            return;
        }

        ItemStack stack = carrotItem.getItem();
        if (stack.isEmpty()) {
            return;
        }

        if (isGoldenCarrot(stack)) {
            playEatFeedback();
            duplicateBunnyCube();
            stack.shrink(1);
        } else if (isCarrot(stack)) {
            playEatFeedback();
            stack.shrink(1);
        } else {
            return;
        }

        if (stack.isEmpty()) {
            carrotItem.remove();
        } else {
            carrotItem.setItem(stack);
        }
    }

    private void playEatFeedback() {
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

        if (this.level instanceof net.minecraft.world.server.ServerWorld) {
            ((net.minecraft.world.server.ServerWorld) this.level).sendParticles(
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

    private void duplicateBunnyCube() {
        AmaBunnyCube duplicate = EntityInit.SILLY_BUNNY_CUBE.get().create(this.level);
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

    private void damageSpecialTargetIfTouching() {
        if (this.specialTargetDamageCooldown > 0) {
            this.specialTargetDamageCooldown--;
        }

        if (this.specialTargetDamageCooldown > 0) {
            return;
        }

        AxisAlignedBB damageBox = this.getBoundingBox().inflate(0.10D);
        List<PlayerEntity> players = this.level.getEntitiesOfClass(PlayerEntity.class, damageBox,
                player -> player != null && !player.isSpectator() && isSpecialTargetPlayer(player));

        if (players.isEmpty()) {
            return;
        }

        PlayerEntity target = players.get(0);
        target.hurt(net.minecraft.util.DamageSource.OUT_OF_WORLD, Float.MAX_VALUE);
        this.specialTargetDamageCooldown = 20;
    }

    private boolean isTopBlocked() {
        return GravityAwareCubeMotion.isTopBlocked(this);
    }

    private PlayerEntity getNearestSpecialTargetPlayer() {
        List<PlayerEntity> players = this.level.getEntitiesOfClass(PlayerEntity.class, this.getBoundingBox().inflate(24.0D),
                player -> player != null && !player.isSpectator() && isSpecialTargetPlayer(player));
        return players.stream().min(Comparator.comparingDouble(player -> this.distanceToSqr(player))).orElse(null);
    }

    private static boolean isSpecialTargetPlayer(PlayerEntity player) {
        if (player == null || player.getGameProfile() == null) return false;
        String name = player.getGameProfile().getName();
        return SPECIAL_TARGET_PLAYER.equalsIgnoreCase(name) || LEX_TARGET_PLAYER.equals(name);
    }

    private PlayerEntity getNearestCarrotPlayer() {
        List<PlayerEntity> players = this.level.getEntitiesOfClass(PlayerEntity.class, this.getBoundingBox().inflate(16.0D),
                player -> player != null && !player.isSpectator() && isHoldingCarrot(player));
        return players.stream().min(Comparator.comparingDouble(player -> this.distanceToSqr(player))).orElse(null);
    }

    private ItemEntity getNearestGroundCarrotItem() {
        List<ItemEntity> carrots = this.level.getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(CARROT_ITEM_SEARCH_RANGE),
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

    private void faceHopDirection(double x, double z) {
        if (Math.abs(x) < 0.0001D && Math.abs(z) < 0.0001D) {
            return;
        }

        float targetYaw = (float)(MathHelper.atan2(z, x) * (180.0D / Math.PI)) - 90.0F;
        this.yRot = targetYaw;
        this.yRotO = targetYaw;
        this.yBodyRot = targetYaw;
        this.yBodyRotO = targetYaw;
        this.yHeadRot = targetYaw;
        this.yHeadRotO = targetYaw;
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.SILLY_BUNNY_CUBE.get());
    }
}
