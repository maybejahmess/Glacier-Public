package net.glacier.client.render.laser;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.Direction;

/** Java Blockbench model wrapper for WallLaserEmitterModel. */
public class WallLaserEmitterModel extends EntityModel<Entity> {
    private ModelRenderer bone;
    private ModelRenderer cube_r1;
    private ModelRenderer bb_main;
    private ModelRenderer cube_r2;
    private ModelRenderer cube_r3;
    private ModelRenderer cube_r4;
    private ModelRenderer cube_r5;
    private ModelRenderer cube_r6;
    private ModelRenderer cube_r7;
    private ModelRenderer cube_r8;
    private ModelRenderer cube_r9;
    private ModelRenderer cube_r10;
    private ModelRenderer cube_r11;
    private ModelRenderer cube_r12;

    public WallLaserEmitterModel(boolean activeVariant) {
        if (activeVariant) {
            buildActiveModel();
        } else {
            buildInactiveModel();
        }
    }

    private void buildInactiveModel() {
        texWidth = 64;
        		texHeight = 64;

        		bone = new ModelRenderer(this);
        		bone.setPos(0.0F, 16.0F, -8.9545F);
        		bone.texOffs(3, 26).addBox(-2.5F, 0.0F, 15.9495F, 5.0F, 5.0F, 0.01F, 0.0F, false);
        		bone.texOffs(20, 37).addBox(-3.5F, -1.0F, 14.9545F, 7.0F, 7.0F, 3.0F, 0.0F, false);
        		bone.texOffs(23, 40).addBox(-2.505F, 0.0F, 14.9545F, 0.01F, 5.0F, 1.0F, 0.0F, false);
        		bone.texOffs(28, 40).addBox(2.495F, 0.0F, 14.9545F, 0.01F, 5.0F, 1.0F, 0.0F, false);

        		cube_r1 = new ModelRenderer(this);
        		cube_r1.setPos(0.0F, 2.5F, 15.4545F);
        		bone.addChild(cube_r1);
        		setRotationAngle(cube_r1, 0.0F, 0.0F, 1.5708F);
        		cube_r1.texOffs(23, 40).addBox(-2.505F, -2.5F, -0.5F, 0.01F, 5.0F, 1.0F, 0.0F, false);
        		cube_r1.texOffs(28, 40).addBox(2.495F, -2.5F, -0.5F, 0.01F, 5.0F, 1.0F, 0.0F, false);

        		bb_main = new ModelRenderer(this);
        		bb_main.setPos(0.0F, 24.0F, 0.0F);
        		bb_main.texOffs(24, 0).addBox(-6.0F, -14.0F, 8.245F, 12.0F, 12.0F, 0.01F, 0.0F, false);
        		bb_main.texOffs(0, 0).addBox(-6.0F, -14.0F, 14.895F, 12.0F, 12.0F, 0.01F, 0.0F, false);
        		bb_main.texOffs(0, 28).addBox(5.995F, -14.0F, 7.0F, 2.0F, 12.0F, 8.0F, 0.0F, false);
        		bb_main.texOffs(0, 26).addBox(-8.0F, -16.0F, 7.0F, 16.0F, 2.0F, 8.0F, -0.01F, false);
        		bb_main.texOffs(30, 47).addBox(-8.0F, -16.0F, 15.0F, 16.0F, 16.0F, 1.0F, -0.01F, false);
        		bb_main.texOffs(0, 28).addBox(-7.995F, -14.0F, 7.0F, 2.0F, 12.0F, 8.0F, 0.0F, true);
        		bb_main.texOffs(42, 29).addBox(-1.0F, -6.5F, 4.25F, 2.0F, 2.0F, 3.0F, 0.0F, false);
        		bb_main.texOffs(62, 17).addBox(-0.5F, -14.0F, 6.995F, 1.0F, 5.0F, 0.01F, 0.0F, false);

        		cube_r2 = new ModelRenderer(this);
        		cube_r2.setPos(0.0F, -5.5F, 7.0F);
        		bb_main.addChild(cube_r2);
        		setRotationAngle(cube_r2, 0.0F, 0.0F, -1.5708F);
        		cube_r2.texOffs(62, 19).addBox(-0.5F, -6.0F, -0.005F, 1.0F, 3.0F, 0.01F, 0.0F, false);
        		cube_r2.texOffs(62, 30).addBox(-0.5F, 3.0F, -0.005F, 1.0F, 3.0F, 0.01F, 0.0F, false);

        		cube_r3 = new ModelRenderer(this);
        		cube_r3.setPos(0.0F, -5.5F, 6.5F);
        		bb_main.addChild(cube_r3);
        		setRotationAngle(cube_r3, 0.0F, 0.0F, -0.7854F);
        		cube_r3.texOffs(36, 36).addBox(-1.505F, -1.5F, -0.5F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        		cube_r4 = new ModelRenderer(this);
        		cube_r4.setPos(0.0F, -5.5F, 6.5F);
        		bb_main.addChild(cube_r4);
        		setRotationAngle(cube_r4, 0.0F, 0.0F, -2.3562F);
        		cube_r4.texOffs(36, 36).addBox(-1.505F, -1.5F, -0.5F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        		cube_r5 = new ModelRenderer(this);
        		cube_r5.setPos(0.0F, -5.5F, 6.5F);
        		bb_main.addChild(cube_r5);
        		setRotationAngle(cube_r5, 0.0F, 0.0F, 2.3562F);
        		cube_r5.texOffs(36, 36).addBox(-1.505F, -1.5F, -0.5F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        		cube_r6 = new ModelRenderer(this);
        		cube_r6.setPos(0.0F, -5.5F, 4.25F);
        		bb_main.addChild(cube_r6);
        		setRotationAngle(cube_r6, 0.0F, 0.0F, 0.7854F);
        		cube_r6.texOffs(31, 36).addBox(-0.005F, -0.5F, -1.0F, 0.01F, 1.0F, 1.0F, 0.0F, false);
        		cube_r6.texOffs(36, 36).addBox(-1.505F, -1.5F, 1.75F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        		cube_r7 = new ModelRenderer(this);
        		cube_r7.setPos(0.0F, -7.05F, 6.25F);
        		bb_main.addChild(cube_r7);
        		setRotationAngle(cube_r7, -0.7854F, 0.0F, 0.0F);
        		cube_r7.texOffs(19, 40).addBox(-0.005F, 0.5F, -3.0F, 0.01F, 2.0F, 1.0F, 0.0F, false);
        		cube_r7.texOffs(13, 34).addBox(-0.005F, -0.5F, -3.0F, 0.01F, 1.0F, 3.0F, 0.0F, false);

        		cube_r8 = new ModelRenderer(this);
        		cube_r8.setPos(-1.55F, -5.5F, 6.25F);
        		bb_main.addChild(cube_r8);
        		setRotationAngle(cube_r8, 0.0F, 0.7854F, 0.0F);
        		cube_r8.texOffs(13, 32).addBox(0.5F, -0.005F, -3.0F, 2.0F, 0.01F, 1.0F, 0.0F, false);
        		cube_r8.texOffs(17, 28).addBox(-0.5F, -0.005F, -3.0F, 1.0F, 0.01F, 3.0F, 0.0F, false);

        		cube_r9 = new ModelRenderer(this);
        		cube_r9.setPos(0.0F, -3.95F, 6.25F);
        		bb_main.addChild(cube_r9);
        		setRotationAngle(cube_r9, 0.7854F, 0.0F, 0.0F);
        		cube_r9.texOffs(19, 40).addBox(-0.005F, -2.5F, -3.0F, 0.01F, 2.0F, 1.0F, 0.0F, false);
        		cube_r9.texOffs(12, 34).addBox(-0.005F, -0.5F, -3.0F, 0.01F, 1.0F, 3.0F, 0.0F, false);

        		cube_r10 = new ModelRenderer(this);
        		cube_r10.setPos(1.55F, -5.5F, 6.25F);
        		bb_main.addChild(cube_r10);
        		setRotationAngle(cube_r10, 0.0F, -0.7854F, 0.0F);
        		cube_r10.texOffs(13, 32).addBox(-2.5F, -0.005F, -3.0F, 2.0F, 0.01F, 1.0F, 0.0F, false);
        		cube_r10.texOffs(17, 28).addBox(-0.5F, -0.005F, -3.0F, 1.0F, 0.01F, 3.0F, 0.0F, false);

        		cube_r11 = new ModelRenderer(this);
        		cube_r11.setPos(0.0F, -5.5F, 12.5F);
        		bb_main.addChild(cube_r11);
        		setRotationAngle(cube_r11, 1.5708F, 0.0F, 0.0F);
        		cube_r11.texOffs(48, 38).addBox(-2.0F, -2.5F, -2.0F, 4.0F, 5.0F, 4.0F, 0.0F, false);

        		cube_r12 = new ModelRenderer(this);
        		cube_r12.setPos(0.0F, -1.0F, 11.0F);
        		bb_main.addChild(cube_r12);
        		setRotationAngle(cube_r12, 0.0F, 0.0F, -3.1416F);
        		cube_r12.texOffs(0, 26).addBox(-8.0F, -1.0F, -4.0F, 16.0F, 2.0F, 8.0F, -0.01F, false);
    }

    private void buildActiveModel() {
        texWidth = 64;
        		texHeight = 64;

        		bone = new ModelRenderer(this);
        		bone.setPos(0.0F, 16.0F, -8.9545F);
        		bone.texOffs(3, 26).addBox(-2.5F, -2.5F, 15.9495F, 5.0F, 5.0F, 0.01F, 0.0F, false);
        		bone.texOffs(20, 37).addBox(-3.5F, -3.5F, 14.9545F, 7.0F, 7.0F, 3.0F, 0.0F, false);
        		bone.texOffs(23, 40).addBox(-2.505F, -2.5F, 14.9545F, 0.01F, 5.0F, 1.0F, 0.0F, false);
        		bone.texOffs(28, 40).addBox(2.495F, -2.5F, 14.9545F, 0.01F, 5.0F, 1.0F, 0.0F, false);

        		cube_r1 = new ModelRenderer(this);
        		cube_r1.setPos(0.0F, 0.0F, 15.4545F);
        		bone.addChild(cube_r1);
        		setRotationAngle(cube_r1, 0.0F, 0.0F, 1.5708F);
        		cube_r1.texOffs(23, 40).addBox(-2.505F, -2.5F, -0.5F, 0.01F, 5.0F, 1.0F, 0.0F, false);
        		cube_r1.texOffs(28, 40).addBox(2.495F, -2.5F, -0.5F, 0.01F, 5.0F, 1.0F, 0.0F, false);

        		bb_main = new ModelRenderer(this);
        		bb_main.setPos(0.0F, 24.0F, 0.0F);
        		bb_main.texOffs(24, 0).addBox(-6.0F, -14.0F, 8.245F, 12.0F, 12.0F, 0.01F, 0.0F, false);
        		bb_main.texOffs(0, 0).addBox(-5.95F, -13.95F, 14.895F, 12.0F, 12.0F, 0.01F, 0.0F, false);
        		bb_main.texOffs(0, 28).addBox(5.995F, -14.0F, 7.0F, 2.0F, 12.0F, 8.0F, 0.0F, false);
        		bb_main.texOffs(0, 26).addBox(-8.0F, -16.0F, 7.0F, 16.0F, 2.0F, 8.0F, -0.01F, false);
        		bb_main.texOffs(30, 47).addBox(-8.0F, -16.0F, 15.0F, 16.0F, 16.0F, 1.0F, -0.01F, false);
        		bb_main.texOffs(0, 28).addBox(-7.995F, -14.0F, 7.0F, 2.0F, 12.0F, 8.0F, 0.0F, true);
        		bb_main.texOffs(42, 29).addBox(-1.0F, -9.0F, 4.25F, 2.0F, 2.0F, 3.0F, 0.0F, false);
        		bb_main.texOffs(62, 19).addBox(-0.5F, -14.0F, 6.995F, 1.0F, 3.0F, 0.01F, 0.0F, false);
        		bb_main.texOffs(62, 30).addBox(-0.5F, -5.0F, 6.995F, 1.0F, 3.0F, 0.01F, 0.0F, false);

        		cube_r2 = new ModelRenderer(this);
        		cube_r2.setPos(0.0F, -8.0F, 7.0F);
        		bb_main.addChild(cube_r2);
        		setRotationAngle(cube_r2, 0.0F, 0.0F, -1.5708F);
        		cube_r2.texOffs(62, 19).addBox(-0.5F, -6.0F, -0.005F, 1.0F, 3.0F, 0.01F, 0.0F, false);
        		cube_r2.texOffs(62, 30).addBox(-0.5F, 3.0F, -0.005F, 1.0F, 3.0F, 0.01F, 0.0F, false);

        		cube_r3 = new ModelRenderer(this);
        		cube_r3.setPos(0.0F, -8.0F, 6.5F);
        		bb_main.addChild(cube_r3);
        		setRotationAngle(cube_r3, 0.0F, 0.0F, -0.7854F);
        		cube_r3.texOffs(36, 36).addBox(-1.505F, -1.5F, -0.5F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        		cube_r4 = new ModelRenderer(this);
        		cube_r4.setPos(0.0F, -8.0F, 6.5F);
        		bb_main.addChild(cube_r4);
        		setRotationAngle(cube_r4, 0.0F, 0.0F, -2.3562F);
        		cube_r4.texOffs(36, 36).addBox(-1.505F, -1.5F, -0.5F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        		cube_r5 = new ModelRenderer(this);
        		cube_r5.setPos(0.0F, -8.0F, 6.5F);
        		bb_main.addChild(cube_r5);
        		setRotationAngle(cube_r5, 0.0F, 0.0F, 2.3562F);
        		cube_r5.texOffs(36, 36).addBox(-1.505F, -1.5F, -0.5F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        		cube_r6 = new ModelRenderer(this);
        		cube_r6.setPos(0.0F, -8.0F, 4.25F);
        		bb_main.addChild(cube_r6);
        		setRotationAngle(cube_r6, 0.0F, 0.0F, 0.7854F);
        		cube_r6.texOffs(31, 36).addBox(-0.005F, -0.5F, -1.0F, 0.01F, 1.0F, 1.0F, 0.0F, false);
        		cube_r6.texOffs(36, 36).addBox(-1.505F, -1.5F, 1.75F, 0.01F, 3.0F, 1.0F, 0.0F, false);

        		cube_r7 = new ModelRenderer(this);
        		cube_r7.setPos(0.0F, -9.55F, 6.25F);
        		bb_main.addChild(cube_r7);
        		setRotationAngle(cube_r7, -0.7854F, 0.0F, 0.0F);
        		cube_r7.texOffs(19, 40).addBox(-0.005F, 0.5F, -3.0F, 0.01F, 2.0F, 1.0F, 0.0F, false);
        		cube_r7.texOffs(13, 34).addBox(-0.005F, -0.5F, -3.0F, 0.01F, 1.0F, 3.0F, 0.0F, false);

        		cube_r8 = new ModelRenderer(this);
        		cube_r8.setPos(-1.55F, -8.0F, 6.25F);
        		bb_main.addChild(cube_r8);
        		setRotationAngle(cube_r8, 0.0F, 0.7854F, 0.0F);
        		cube_r8.texOffs(13, 32).addBox(0.5F, -0.005F, -3.0F, 2.0F, 0.01F, 1.0F, 0.0F, false);
        		cube_r8.texOffs(17, 28).addBox(-0.5F, -0.005F, -3.0F, 1.0F, 0.01F, 3.0F, 0.0F, false);

        		cube_r9 = new ModelRenderer(this);
        		cube_r9.setPos(0.0F, -6.45F, 6.25F);
        		bb_main.addChild(cube_r9);
        		setRotationAngle(cube_r9, 0.7854F, 0.0F, 0.0F);
        		cube_r9.texOffs(19, 40).addBox(-0.005F, -2.5F, -3.0F, 0.01F, 2.0F, 1.0F, 0.0F, false);
        		cube_r9.texOffs(12, 34).addBox(-0.005F, -0.5F, -3.0F, 0.01F, 1.0F, 3.0F, 0.0F, false);

        		cube_r10 = new ModelRenderer(this);
        		cube_r10.setPos(1.55F, -8.0F, 6.25F);
        		bb_main.addChild(cube_r10);
        		setRotationAngle(cube_r10, 0.0F, -0.7854F, 0.0F);
        		cube_r10.texOffs(13, 32).addBox(-2.5F, -0.005F, -3.0F, 2.0F, 0.01F, 1.0F, 0.0F, false);
        		cube_r10.texOffs(17, 28).addBox(-0.5F, -0.005F, -3.0F, 1.0F, 0.01F, 3.0F, 0.0F, false);

        		cube_r11 = new ModelRenderer(this);
        		cube_r11.setPos(0.0F, -8.0F, 12.5F);
        		bb_main.addChild(cube_r11);
        		setRotationAngle(cube_r11, 1.5708F, 0.0F, 0.0F);
        		cube_r11.texOffs(48, 38).addBox(-2.0F, -2.5F, -2.0F, 4.0F, 5.0F, 4.0F, 0.0F, false);

        		cube_r12 = new ModelRenderer(this);
        		cube_r12.setPos(0.0F, -1.0F, 11.0F);
        		bb_main.addChild(cube_r12);
        		setRotationAngle(cube_r12, 0.0F, 0.0F, -3.1416F);
        		cube_r12.texOffs(0, 26).addBox(-8.0F, -1.0F, -4.0F, 16.0F, 2.0F, 8.0F, -0.01F, false);
    }

    public void setLoweredVisual(boolean lowered, Direction facing, Direction placementRotation) {
        /* Lowered protruding emitter: keep the mounted frame in place and move only the spinning/nozzle assembly. */
        this.bone.x = 0.0F;
        this.bone.y = 16.0F;
        this.bone.z = -8.9545F;

        if (!lowered) {
            return;
        }

        float offset = 2.5F;
        Direction safeFacing = facing == null ? Direction.NORTH : facing;
        Direction safeRotation = placementRotation == null ? Direction.NORTH : placementRotation;

        switch (safeFacing) {
            case UP:
                applyUpperFaceLoweredOffset(safeRotation, offset);
                break;
            case DOWN:
                applyUpperFaceLoweredOffset(safeRotation.getOpposite(), offset);
                break;
            case NORTH:
            case SOUTH:
            case EAST:
            case WEST:
            default:
                this.bone.y += safeRotation == Direction.SOUTH ? -offset : offset;
                break;
        }
    }

    private void applyUpperFaceLoweredOffset(Direction rotation, float offset) {
        switch (rotation) {
            case SOUTH:
                this.bone.y -= offset;
                break;
            case EAST:
                this.bone.x -= offset;
                break;
            case WEST:
                this.bone.x += offset;
                break;
            case NORTH:
            default:
                this.bone.y += offset;
                break;
        }
    }

    public void setupEmitterAnimation(boolean active, float ageInTicks) {
        // Reserved for future emitter animation.
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        this.bone.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        this.bb_main.render(matrixStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }

    public void setRotationAngle(ModelRenderer modelRenderer, float x, float y, float z) {
        modelRenderer.xRot = x;
        modelRenderer.yRot = y;
        modelRenderer.zRot = z;
    }
}
