package net.portalmod.common.sorted.turret.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.glacier.compat.GravityModCompat;
import net.glacier.util.CubeLockdown;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.turret.TurretState;

/** Incendiary Turret Blockbench model, adapted from the supplied 1.17 Mojang-mapped export to PortalMod/Glacier's 1.16 ModelRenderer renderer path. */
public class IncendiaryTurretV2Model<T extends TurretEntity> extends EntityModel<T> {
    private final ModelRenderer body;
    private final ModelRenderer head;
    private final ModelRenderer left_wire;
    private final ModelRenderer right_wire;
    private final ModelRenderer arm_left;
    private final ModelRenderer arm_start_left;
    private final ModelRenderer gun_left_arm;
    private final ModelRenderer gun_left;
    private final ModelRenderer wing_left;
    private final ModelRenderer arm_right;
    private final ModelRenderer arm_start_right;
    private final ModelRenderer gun_right_arm;
    private final ModelRenderer gun_right;
    private final ModelRenderer wing_right;
    private final ModelRenderer front_leg;
    private final ModelRenderer leg_left2;
    private final ModelRenderer leg_right2;

    private static final float DEG_TO_RAD = ((float) Math.PI / 180.0F);

    private static final float DEPLOY_END_SECONDS = 0.375F;
    private static final float DEPLOY_ARM_END_SECONDS = 0.25F;

    private static final float BODY_BASE_X = 0.0F;
    private static final float BODY_BASE_Y = 24.0F;
    private static final float BODY_BASE_Z = 0.0F;

    private static final float ARM_LEFT_BASE_X = 0.0F;
    private static final float ARM_LEFT_BASE_Y = 0.0F;
    private static final float ARM_LEFT_BASE_Z = 0.0F;

    private static final float ARM_RIGHT_BASE_X = 9.25F;
    private static final float ARM_RIGHT_BASE_Y = -7.5F;
    private static final float ARM_RIGHT_BASE_Z = -3.95F;

    private static final float ARM_START_LEFT_BASE_X = -3.0F;
    private static final float ARM_START_LEFT_BASE_Y = -11.25F;
    private static final float ARM_START_LEFT_BASE_Z = 0.25F;

    private static final float ARM_START_RIGHT_BASE_X = -6.25F;
    private static final float ARM_START_RIGHT_BASE_Y = -3.75F;
    private static final float ARM_START_RIGHT_BASE_Z = 4.25F;

    private static final float GUN_LEFT_BASE_X = -1.7F;
    private static final float GUN_LEFT_BASE_Y = 2.5F;
    private static final float GUN_LEFT_BASE_Z = 2.0F;

    private static final float GUN_RIGHT_BASE_X = -1.7F;
    private static final float GUN_RIGHT_BASE_Y = 2.5F;
    private static final float GUN_RIGHT_BASE_Z = 2.0F;

    private static final float FRONT_LEG_BASE_X = 0.0F;
    private static final float FRONT_LEG_BASE_Y = -0.5F;
    private static final float FRONT_LEG_BASE_Z = 0.0F;

    private static final float LEG_LEFT_BASE_X = 7.5F;
    private static final float LEG_LEFT_BASE_Y = -5.0F;
    private static final float LEG_LEFT_BASE_Z = 7.0F;

    private static final float LEG_RIGHT_BASE_X = -7.5F;
    private static final float LEG_RIGHT_BASE_Y = -5.0F;
    private static final float LEG_RIGHT_BASE_Z = 7.0F;

    private static final float GUN_LEFT_ARM_BASE_XROT = -1.5272F;
    private static final float GUN_LEFT_BASE_XROT = 1.5708F;
    private static final float GUN_RIGHT_ARM_BASE_XROT = -1.5272F;
    private static final float GUN_RIGHT_BASE_XROT = 1.5708F;

    private static final float LEG_LEFT_BASE_XROT = 2.7489F;
    private static final float LEG_LEFT_BASE_YROT = -0.5236F;
    private static final float LEG_LEFT_BASE_ZROT = 3.1416F;
    private static final float LEG_RIGHT_BASE_XROT = 2.7489F;
    private static final float LEG_RIGHT_BASE_YROT = 0.5236F;
    private static final float LEG_RIGHT_BASE_ZROT = 3.1416F;

    public IncendiaryTurretV2Model() {
        texWidth = 64;
        texHeight = 64;

        body = new ModelRenderer(this);
        body.setPos(0.0F, 24.0F, 0.0F);

        head = new ModelRenderer(this);
        head.setPos(-0.25F, -7.5F, -4.0F);
        body.addChild(head);
        head.texOffs(10, 32).addBox(-7.05F, -7.5F, 6.0F, 3.0F, 2.0F, 2.0F, 0.0F, false);
        head.texOffs(10, 32).addBox(4.45F, -7.5F, 6.0F, 3.0F, 2.0F, 2.0F, 0.0F, false);
        head.texOffs(16, 22).addBox(6.95F, -7.0F, 6.5F, 1.0F, 1.0F, 1.0F, 0.0F, false);
        head.texOffs(16, 22).addBox(-7.55F, -7.0F, 6.5F, 1.0F, 1.0F, 1.0F, 0.0F, false);
        head.texOffs(28, 15).addBox(3.75F, -10.7F, 6.0F, 0.0F, 3.0F, 1.0F, 0.0F, false);
        head.texOffs(0, 44).addBox(-3.75F, -6.75F, 1.25F, 8.0F, 6.0F, 6.0F, 0.0F, false);
        head.texOffs(0, 56).addBox(-3.75F, -4.75F, 3.25F, 8.0F, 2.0F, 2.0F, 0.0F, false);
        head.texOffs(0, 0).addBox(-6.25F, -7.65F, 0.25F, 13.0F, 8.0F, 8.0F, 0.0F, false);

        left_wire = new ModelRenderer(this);
        left_wire.setPos(-7.0F, -6.5F, 7.0F);
        head.addChild(left_wire);
        left_wire.texOffs(0, 5).addBox(-4.05F, -0.5F, 0.0F, 4.0F, 2.0F, 0.0F, 0.0F, false);

        right_wire = new ModelRenderer(this);
        right_wire.setPos(7.4F, -6.5F, 7.0F);
        head.addChild(right_wire);
        right_wire.texOffs(0, 20).addBox(0.05F, -0.5F, 0.0F, 4.0F, 2.0F, 0.0F, 0.0F, false);

        arm_left = new ModelRenderer(this);
        arm_left.setPos(0.0F, 0.0F, 0.0F);
        body.addChild(arm_left);

        arm_start_left = new ModelRenderer(this);
        arm_start_left.setPos(ARM_START_LEFT_BASE_X, ARM_START_LEFT_BASE_Y, ARM_START_LEFT_BASE_Z);
        arm_left.addChild(arm_start_left);
        arm_start_left.texOffs(0, 60).addBox(-10.5F, -0.5F, -0.5F, 14.0F, 1.0F, 1.0F, 0.0F, false);

        gun_left_arm = new ModelRenderer(this);
        gun_left_arm.setPos(-2.55F, 0.0F, 0.0F);
        setRotationAngle(gun_left_arm, -1.5272F, 0.0F, 0.0F);
        arm_start_left.addChild(gun_left_arm);

        ModelRenderer cube_r1 = new ModelRenderer(this);
        cube_r1.setPos(0.0F, 0.0F, 0.0F);
        setRotationAngle(cube_r1, -0.8727F, 0.0F, 0.0F);
        gun_left_arm.addChild(cube_r1);
        cube_r1.texOffs(16, 16).addBox(-1.6F, -0.5F, -0.5F, 0.0F, 1.0F, 4.0F, 0.0F, false);

        gun_left = new ModelRenderer(this);
        gun_left.setPos(-1.7F, 2.5F, 2.0F);
        setRotationAngle(gun_left, 1.5708F, 0.0F, 0.0F);
        gun_left_arm.addChild(gun_left);
        gun_left.texOffs(16, 16).addBox(-2.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, 0.0F, false);

        ModelRenderer cube_r2 = new ModelRenderer(this);
        cube_r2.setPos(-1.5F, -5.0F, 0.5F);
        setRotationAngle(cube_r2, 1.5708F, 0.0F, 0.0F);
        gun_left.addChild(cube_r2);
        cube_r2.texOffs(20, 16).addBox(0.0F, -1.0F, -4.0F, 1.0F, 1.0F, 5.0F, 0.0F, false);

        wing_left = new ModelRenderer(this);
        wing_left.setPos(0.0F, 11.25F, -0.25F);
        arm_start_left.addChild(wing_left);
        wing_left.texOffs(0, 16).addBox(-8.5F, -15.15F, -3.75F, 4.0F, 8.0F, 8.0F, 0.0F, false);
        wing_left.texOffs(28, 36).addBox(-6.5F, -15.15F, -3.75F, 0.0F, 8.0F, 8.0F, 0.0F, false);
        wing_left.texOffs(0, 32).addBox(-10.5F, -14.15F, -2.75F, 2.0F, 6.0F, 6.0F, 0.0F, false);

        arm_right = new ModelRenderer(this);
        arm_right.setPos(9.25F, -7.5F, -3.95F);
        body.addChild(arm_right);

        arm_start_right = new ModelRenderer(this);
        arm_start_right.setPos(ARM_START_RIGHT_BASE_X, ARM_START_RIGHT_BASE_Y, ARM_START_RIGHT_BASE_Z);
        arm_right.addChild(arm_start_right);
        arm_start_right.texOffs(0, 60).addBox(-3.5F, -0.5F, -0.5F, 14.0F, 1.0F, 1.0F, 0.0F, false);

        gun_right_arm = new ModelRenderer(this);
        gun_right_arm.setPos(7.95F, 0.0F, 0.0F);
        setRotationAngle(gun_right_arm, -1.5272F, 0.0F, 0.0F);
        arm_start_right.addChild(gun_right_arm);

        ModelRenderer cube_r3 = new ModelRenderer(this);
        cube_r3.setPos(-2.2F, 0.0F, 0.0F);
        setRotationAngle(cube_r3, -0.8727F, 0.0F, 0.0F);
        gun_right_arm.addChild(cube_r3);
        cube_r3.texOffs(16, 16).addBox(-1.6F, -0.5F, -0.5F, 0.0F, 1.0F, 4.0F, 0.0F, false);

        gun_right = new ModelRenderer(this);
        gun_right.setPos(-1.7F, 2.5F, 2.0F);
        setRotationAngle(gun_right, 1.5708F, 0.0F, 0.0F);
        gun_right_arm.addChild(gun_right);
        gun_right.texOffs(16, 16).addBox(-2.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, 0.0F, false);

        ModelRenderer cube_r7 = new ModelRenderer(this);
        cube_r7.setPos(-1.5F, -5.0F, 0.7F);
        setRotationAngle(cube_r7, 1.5272F, 0.0F, 0.0F);
        gun_right.addChild(cube_r7);
        cube_r7.texOffs(20, 16).addBox(0.0F, -1.0F, -4.0F, 1.0F, 1.0F, 5.0F, 0.0F, false);

        wing_right = new ModelRenderer(this);
        wing_right.setPos(9.75F, 3.75F, -4.6F);
        arm_start_right.addChild(wing_right);
        wing_right.texOffs(24, 16).addBox(-5.25F, -7.65F, 0.55F, 4.0F, 8.0F, 8.0F, 0.0F, false);
        wing_right.texOffs(28, 36).addBox(-3.25F, -7.65F, 0.55F, 0.0F, 8.0F, 8.0F, 0.0F, false);
        wing_right.texOffs(16, 32).addBox(-1.25F, -6.65F, 1.55F, 2.0F, 6.0F, 6.0F, 0.0F, false);

        front_leg = new ModelRenderer(this);
        front_leg.setPos(0.0F, -0.5F, 0.0F);
        body.addChild(front_leg);

        ModelRenderer cube_r4 = new ModelRenderer(this);
        cube_r4.setPos(1.0F, -6.0F, 6.0F);
        setRotationAngle(cube_r4, -0.2618F, 0.0F, 0.0F);
        front_leg.addChild(cube_r4);

        ModelRenderer cube_r4_r1 = new ModelRenderer(this);
        cube_r4_r1.setPos(-1.0F, 7.0F, -5.0F);
        setRotationAngle(cube_r4_r1, 2.618F, 0.0F, -3.1416F);
        cube_r4.addChild(cube_r4_r1);
        cube_r4_r1.texOffs(34, 4).addBox(-1.0F, -10.0241F, 4.8827F, 2.0F, 2.0F, 2.0F, 0.0F, false);

        ModelRenderer cube_r5 = new ModelRenderer(this);
        cube_r5.setPos(0.5F, -5.25F, 6.5F);
        setRotationAngle(cube_r5, -0.2618F, 0.0F, 0.0F);
        front_leg.addChild(cube_r5);

        ModelRenderer cube_r3_r1 = new ModelRenderer(this);
        cube_r3_r1.setPos(-0.5F, 10.25F, -9.5F);
        setRotationAngle(cube_r3_r1, -3.098F, 0.0F, -3.1416F);
        cube_r5.addChild(cube_r3_r1);
        cube_r3_r1.texOffs(32, 32).addBox(-0.5F, -8.0241F, 5.3827F, 1.0F, 8.0F, 1.0F, 0.0F, false);

        ModelRenderer cube_r6 = new ModelRenderer(this);
        cube_r6.setPos(0.0F, -6.5193F, 2.0125F);
        setRotationAngle(cube_r6, -1.6581F, 0.0F, 0.0F);
        front_leg.addChild(cube_r6);

        ModelRenderer cube_r2_r1 = new ModelRenderer(this);
        cube_r2_r1.setPos(0.0F, -1.9807F, -1.7625F);
        setRotationAngle(cube_r2_r1, -0.1746F, 0.0F, -3.1416F);
        cube_r6.addChild(cube_r2_r1);
        cube_r2_r1.texOffs(0, -3).addBox(0.0F, -12.2252F, -2.0071F, 0.0F, 5.0F, 3.0F, 0.0F, false);

        leg_left2 = new ModelRenderer(this);
        leg_left2.setPos(7.5F, -5.0F, 7.0F);
        setRotationAngle(leg_left2, 2.7489F, -0.5236F, 3.1416F);
        body.addChild(leg_left2);
        leg_left2.texOffs(34, 0).addBox(-1.0F, -2.3858F, -1.574F, 2.0F, 2.0F, 2.0F, 0.0F, false);
        leg_left2.texOffs(36, 32).addBox(-0.5F, -0.3858F, -1.074F, 1.0F, 6.0F, 1.0F, 0.0F, false);
        leg_left2.texOffs(0, 13).addBox(0.0F, -4.8858F, 0.426F, 0.0F, 4.0F, 3.0F, 0.0F, false);

        leg_right2 = new ModelRenderer(this);
        leg_right2.setPos(-7.5F, -5.0F, 7.0F);
        setRotationAngle(leg_right2, 2.7489F, 0.5236F, 3.1416F);
        body.addChild(leg_right2);
        leg_right2.texOffs(34, 0).addBox(-1.0F, -2.3858F, -1.574F, 2.0F, 2.0F, 2.0F, 0.0F, false);
        leg_right2.texOffs(36, 32).addBox(-0.5F, -0.3858F, -1.074F, 1.0F, 6.0F, 1.0F, 0.0F, false);
        leg_right2.texOffs(0, 13).addBox(0.0F, -4.8858F, 0.426F, 0.0F, 4.0F, 3.0F, 0.0F, false);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        resetAnimatedPose();

        TurretState state = entity.getState();

        if (CubeLockdown.isDisabledElement(entity)) {
            // Disabled turrets are a fixed powered-off prop.
            applyDeployPose(DEPLOY_END_SECONDS);
            return;
        }

        if (!state.isStanding()) {
            // The Blockbench death animation was authored from the deployed/fire pose.
            applyDeployPose(DEPLOY_END_SECONDS);
            applyDeathCollapsePose(entity);
            return;
        }

        float deployTime = getDeployAnimationTime(entity);
        applyDeployPose(deployTime);

        if (deployTime > 0.0F) {
            applyPortalModAiming(entity, deployTime);
        }
    }

    private void resetAnimatedPose() {
        body.setPos(BODY_BASE_X, BODY_BASE_Y, BODY_BASE_Z);
        setRotationAngle(body, 0.0F, 0.0F, 0.0F);

        arm_left.setPos(ARM_LEFT_BASE_X, ARM_LEFT_BASE_Y, ARM_LEFT_BASE_Z);
        setRotationAngle(arm_left, 0.0F, 0.0F, 0.0F);
        arm_start_left.setPos(ARM_START_LEFT_BASE_X, ARM_START_LEFT_BASE_Y, ARM_START_LEFT_BASE_Z);
        setRotationAngle(arm_start_left, 0.0F, 0.0F, 0.0F);

        arm_right.setPos(ARM_RIGHT_BASE_X, ARM_RIGHT_BASE_Y, ARM_RIGHT_BASE_Z);
        setRotationAngle(arm_right, 0.0F, 0.0F, 0.0F);
        arm_start_right.setPos(ARM_START_RIGHT_BASE_X, ARM_START_RIGHT_BASE_Y, ARM_START_RIGHT_BASE_Z);
        setRotationAngle(arm_start_right, 0.0F, 0.0F, 0.0F);

        gun_left.setPos(GUN_LEFT_BASE_X, GUN_LEFT_BASE_Y, GUN_LEFT_BASE_Z);
        gun_right.setPos(GUN_RIGHT_BASE_X, GUN_RIGHT_BASE_Y, GUN_RIGHT_BASE_Z);
        setRotationAngle(gun_left_arm, GUN_LEFT_ARM_BASE_XROT, 0.0F, 0.0F);
        setRotationAngle(gun_left, GUN_LEFT_BASE_XROT, 0.0F, 0.0F);
        setRotationAngle(gun_right_arm, GUN_RIGHT_ARM_BASE_XROT, 0.0F, 0.0F);
        setRotationAngle(gun_right, GUN_RIGHT_BASE_XROT, 0.0F, 0.0F);

        front_leg.setPos(FRONT_LEG_BASE_X, FRONT_LEG_BASE_Y, FRONT_LEG_BASE_Z);
        setRotationAngle(front_leg, 0.0F, 0.0F, 0.0F);
        leg_left2.setPos(LEG_LEFT_BASE_X, LEG_LEFT_BASE_Y, LEG_LEFT_BASE_Z);
        setRotationAngle(leg_left2, LEG_LEFT_BASE_XROT, LEG_LEFT_BASE_YROT, LEG_LEFT_BASE_ZROT);
        leg_right2.setPos(LEG_RIGHT_BASE_X, LEG_RIGHT_BASE_Y, LEG_RIGHT_BASE_Z);
        setRotationAngle(leg_right2, LEG_RIGHT_BASE_XROT, LEG_RIGHT_BASE_YROT, LEG_RIGHT_BASE_ZROT);
    }

    /** Applies the supplied Blockbench "deploy" animation instead of snapping the guns out. */
    private void applyDeployPose(float timeSeconds) {
        float armProgress = inverseLerpClamp(0.0F, DEPLOY_ARM_END_SECONDS, timeSeconds);
        float gunProgress = inverseLerpClamp(0.0F, DEPLOY_END_SECONDS, timeSeconds);

        applyBlockbenchPositionOffset(arm_start_left,
                ARM_START_LEFT_BASE_X, ARM_START_LEFT_BASE_Y, ARM_START_LEFT_BASE_Z,
                lerp(-3.0F, 3.0F, armProgress), 0.0F, 0.0F);
        setRotationAngle(arm_start_left, toJavaXRotation(lerp(0.0F, -90.0F, armProgress)), 0.0F, 0.0F);

        applyBlockbenchPositionOffset(arm_start_right,
                ARM_START_RIGHT_BASE_X, ARM_START_RIGHT_BASE_Y, ARM_START_RIGHT_BASE_Z,
                lerp(3.0F, -3.0F, armProgress), 0.0F, 0.0F);
        setRotationAngle(arm_start_right, toJavaXRotation(lerp(0.0F, -90.0F, armProgress)), 0.0F, 0.0F);

        setRotationAngle(gun_left_arm, GUN_LEFT_ARM_BASE_XROT + toJavaXRotation(lerp(0.0F, 90.0F, gunProgress)), 0.0F, 0.0F);
        setRotationAngle(gun_left, GUN_LEFT_BASE_XROT + toJavaXRotation(lerp(2.5F, -87.5F, gunProgress)), 0.0F, 0.0F);

        setRotationAngle(gun_right_arm, GUN_RIGHT_ARM_BASE_XROT + toJavaXRotation(lerp(0.0F, 92.5F, gunProgress)), 0.0F, 0.0F);
        setRotationAngle(gun_right, GUN_RIGHT_BASE_XROT + toJavaXRotation(lerp(2.5F, -90.0F, gunProgress)), 0.0F, 0.0F);
        applyBlockbenchPositionOffset(gun_right,
                GUN_RIGHT_BASE_X, GUN_RIGHT_BASE_Y, GUN_RIGHT_BASE_Z,
                0.0F, 0.0F, 0.2F);
    }

    /** Uses the supplied Blockbench "death" animation: the body drops and the legs fold. */
    private void applyDeathCollapsePose(T entity) {
        TurretState state = entity.getState();
        float frame = Minecraft.getInstance().getFrameTime();
        float progress = state == TurretState.FALLING
                ? MathHelper.clamp((entity.getAnimationTicks() + frame) / (float) entity.fallDuration, 0.0F, 1.0F)
                : 1.0F;

        applyBlockbenchPositionOffset(body, BODY_BASE_X, BODY_BASE_Y, BODY_BASE_Z,
                0.0F, lerp(0.0F, -6.0F, progress), 0.0F);

        applyBlockbenchPositionOffset(front_leg, FRONT_LEG_BASE_X, FRONT_LEG_BASE_Y, FRONT_LEG_BASE_Z,
                0.0F, lerp(0.0F, -1.0F, progress), lerp(0.0F, -7.5F, progress));
        setRotationAngle(front_leg, toJavaXRotation(lerp(0.0F, 47.5F, progress)), 0.0F, 0.0F);

        applyBlockbenchPositionOffset(leg_left2, LEG_LEFT_BASE_X, LEG_LEFT_BASE_Y, LEG_LEFT_BASE_Z,
                lerp(0.0F, -1.0504903742F, progress),
                lerp(0.0F, 3.2251929925F, progress),
                lerp(0.0F, 1.8195058994F, progress));
        setRotationAngle(leg_left2,
                LEG_LEFT_BASE_XROT + toJavaXRotation(lerp(0.0F, 42.5F, progress)),
                LEG_LEFT_BASE_YROT,
                LEG_LEFT_BASE_ZROT);

        applyBlockbenchPositionOffset(leg_right2, LEG_RIGHT_BASE_X, LEG_RIGHT_BASE_Y, LEG_RIGHT_BASE_Z,
                lerp(0.0F, 1.0718144944F, progress),
                lerp(0.0F, 3.4139238878F, progress),
                lerp(0.0F, 1.856431355F, progress));
        setRotationAngle(leg_right2,
                LEG_RIGHT_BASE_XROT + toJavaXRotation(lerp(0.0F, 42.5F, progress)),
                LEG_RIGHT_BASE_YROT,
                LEG_RIGHT_BASE_ZROT);

        // Death animation starts with the side assemblies shifted inward while the body collapses.
        applyBlockbenchPositionOffset(arm_left, ARM_LEFT_BASE_X, ARM_LEFT_BASE_Y, ARM_LEFT_BASE_Z,
                -3.0F, 0.0F, 0.0F);
        applyBlockbenchPositionOffset(arm_right, ARM_RIGHT_BASE_X, ARM_RIGHT_BASE_Y, ARM_RIGHT_BASE_Z,
                3.0F, 0.0F, 0.0F);
        applyBlockbenchPositionOffset(gun_left, GUN_LEFT_BASE_X, GUN_LEFT_BASE_Y, GUN_LEFT_BASE_Z,
                0.0F, 0.0F, 0.1F);
        applyBlockbenchPositionOffset(gun_right, GUN_RIGHT_BASE_X, GUN_RIGHT_BASE_Y, GUN_RIGHT_BASE_Z,
                0.0F, 0.0F, 0.1F);
    }

    private void applyPortalModAiming(T entity, float deployTime) {
        Vector3d worldLaserDir = entity.turretToTarget;
        if (worldLaserDir.lengthSqr() < 1.0E-6D) {
            worldLaserDir = entity.getLookAngle();
        }

        // The model is authored in normal DOWN-gravity local space and Gravity Mod rotates the complete living model afterward.
        Vector3d gravityLocalLaserDir = GravityModCompat.worldToLocal(entity, worldLaserDir);
        if (gravityLocalLaserDir.lengthSqr() < 1.0E-6D) {
            gravityLocalLaserDir = new Vector3d(0.0D, 0.0D, 1.0D);
        }
        gravityLocalLaserDir = gravityLocalLaserDir.normalize();

        float yRod = -(float) Math.toRadians(entity.yRot);
        float rotatedX = (float) gravityLocalLaserDir.x * MathHelper.cos(yRod)
                - (float) gravityLocalLaserDir.z * MathHelper.sin(yRod);
        float rotatedZ = (float) gravityLocalLaserDir.x * MathHelper.sin(yRod)
                + (float) gravityLocalLaserDir.z * MathHelper.cos(yRod);
        Vector3d localLaserDir = new Vector3d(rotatedX, gravityLocalLaserDir.y, rotatedZ);

        float yaw = -(float) Math.atan2(localLaserDir.x, localLaserDir.z);
        float pitch = -(float) Math.asin(MathHelper.clamp((float) localLaserDir.y, -1.0F, 1.0F));

        int tickTime = entity.tickCount + entity.getId();
        float recoil = entity.getState() == TurretState.SHOOTING && entity.shouldShoot()
                ? (tickTime % 2 + Minecraft.getInstance().getFrameTime()) * 0.1F - 0.07F
                : 0.0F;

        float aimWeight = inverseLerpClamp(DEPLOY_ARM_END_SECONDS * 0.5F, DEPLOY_END_SECONDS, deployTime);
        arm_start_left.xRot += (pitch + recoil) * aimWeight;
        arm_start_left.yRot += yaw * aimWeight;
        arm_start_right.xRot += (pitch + recoil) * aimWeight;
        arm_start_right.yRot += yaw * aimWeight;
    }

    private float getDeployAnimationTime(T entity) {
        TurretState state = entity.getState();
        float frame = Minecraft.getInstance().getFrameTime();

        if (state == TurretState.OPENING) {
            float progress = MathHelper.clamp((entity.getAnimationTicks() + frame) / 10.0F, 0.0F, 1.0F);
            return DEPLOY_END_SECONDS * progress;
        }
        if (state == TurretState.CLOSING) {
            float progress = MathHelper.clamp((entity.getAnimationTicks() + frame) / 15.0F, 0.0F, 1.0F);
            return DEPLOY_END_SECONDS * (1.0F - progress);
        }
        return state.wingsOpen() ? DEPLOY_END_SECONDS : 0.0F;
    }

    private static void applyBlockbenchPositionOffset(ModelRenderer modelRenderer, float baseX, float baseY, float baseZ, float bbX, float bbY, float bbZ) {
        modelRenderer.setPos(baseX - bbX, baseY - bbY, baseZ + bbZ);
    }

    private static float inverseLerpClamp(float start, float end, float value) {
        if (end == start) {
            return value >= end ? 1.0F : 0.0F;
        }
        return MathHelper.clamp((value - start) / (end - start), 0.0F, 1.0F);
    }

    private static float lerp(float start, float end, float progress) {
        return start + (end - start) * progress;
    }

    private static float toJavaXRotation(float blockbenchDegrees) {
        return -blockbenchDegrees * DEG_TO_RAD;
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        body.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    private static void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
        modelRenderer.xRot = x;
        modelRenderer.yRot = y;
        modelRenderer.zRot = z;
    }
}
