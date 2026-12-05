package net.portalmod.common.sorted.cube.glacier;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.client.CubeRotationInterpolation;
import net.glacier.client.GravityRenderCompat;
import net.glacier.compat.GravityModCompat;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.model.ModelBakery;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.item.DyeColor;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;

/** Dedicated Copy Cube renderer. */
public class CopyCubeRenderer extends EntityRenderer<CopyCubeBase> {
    private static final ResourceLocation COPY_CUBE_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/cube/copy_cube.png");
    private static final ResourceLocation KLEK_CUBE_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/cube/klek_kube.png");
    private static final ResourceLocation GLASS_CUBE_SOLID_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/cube/glass_cube_solid.png");
    private static final ResourceLocation GLASS_CUBE_GLASS_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/cube/glass_cube_glass.png");
    private static final ResourceLocation REFLECTIVE_GLASS_CUBE_SOLID_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/cube/reflective_glass_cube_solid.png");
    private static final ResourceLocation REFLECTIVE_GLASS_CUBE_GLASS_TEXTURE =
            new ResourceLocation("glacier", "textures/entity/cube/reflective_glass_cube_glass.png");

    private final CopyCubeModel normalModel = new CopyCubeModel();
    private final HoppingCubeModel hoppingModel = new HoppingCubeModel();
    private final BunnyCubeModel bunnyModel = new BunnyCubeModel();
    private final OrbitCubeModel orbitModel = new OrbitCubeModel();

    public CopyCubeRenderer(EntityRendererManager manager) {
        super(manager);
        this.shadowRadius = 0.5F;
    }

    @Override
    public void render(CopyCubeBase cube, float entityYaw, float partialTicks, MatrixStack matrixStack,
                       IRenderTypeBuffer buffer, int packedLight) {
        if (CustomCubeRenderState.isInvisibleToLocalPlayer(cube)) {
            super.render(cube, entityYaw, partialTicks, matrixStack, buffer, packedLight);
            return;
        }

        buffer = buffer;
        int fizzleLight = CustomCubeRenderState.getFizzleLight(cube, packedLight);

        // EntityRendererManager supplies a raw linear yaw interpolation to direct EntityRenderer implementations.
        float wrappedYaw = CubeRotationInterpolation.lerpDegrees(partialTicks, cube.yRotO, cube.yRot);

        // Klek Cube deliberately copies functionality only. Its behavior profile may
        // still be any Copy-Cube profile, but its rendered geometry and texture stay Klek.
        if (!cube.usesCopiedVisualAppearance()) {
            this.shadowRadius = 0.5F;
            renderVisualState(cube, null, KLEK_CUBE_TEXTURE, null, null,
                    1.0F, wrappedYaw, partialTicks, matrixStack, buffer, fizzleLight, true);
            super.render(cube, entityYaw, partialTicks, matrixStack, buffer, packedLight);
            return;
        }

        // Fixed-size copied profiles do not use Pehkui, so their manually scaled model/hitbox would otherwise keep the normal 0.5 block Copy Cube shadow.
        this.shadowRadius = 0.5F * getCopiedModelScale(cube.getCopiedEntityId());

        if (cube.isCopyTextureTransitioning()) {
            float alphaIn = cube.getCopyTextureBlend(partialTicks);
            float alphaOut = 1.0F - alphaIn;

            // Old state first, new state second.
            renderVisualState(cube, cube.getTransitionBaseEntityId(), cube.getTransitionBaseTexture(),
                    cube.getTransitionBaseGlowTexture(cube.isActive()), cube.getTransitionBaseDyedCubeColor(),
                    alphaOut, wrappedYaw, partialTicks, matrixStack, buffer, fizzleLight, false);
            renderVisualState(cube, cube.getCopiedEntityId(), cube.getRenderTexture(),
                    cube.getRenderGlowTexture(cube.isActive()), cube.getCopiedDyedCubeColor(),
                    alphaIn, wrappedYaw, partialTicks, matrixStack, buffer, fizzleLight, true);
        } else {
            renderVisualState(cube, cube.getCopiedEntityId(), cube.getRenderTexture(),
                    cube.getRenderGlowTexture(cube.isActive()), cube.getCopiedDyedCubeColor(),
                    1.0F, wrappedYaw, partialTicks, matrixStack, buffer, fizzleLight, true);
        }

        if (cube.isCopiedBatteryCubeProfile() && !cube.isFizzling()) {
            BatteryCubeIndicatorLayer.renderBillboard(
                    cube,
                    cube.getCopiedBatteryBillboardChargeStage(),
                    partialTicks,
                    matrixStack,
                    buffer,
                    this.entityRenderDispatcher
            );
        }

        super.render(cube, entityYaw, partialTicks, matrixStack, buffer, packedLight);
    }

    private void renderVisualState(CopyCubeBase cube, ResourceLocation copiedEntityId, ResourceLocation texture,
                                   ResourceLocation glowTexture, DyeColor dyedGlowColor, float alpha,
                                   float entityYaw, float partialTicks, MatrixStack matrixStack,
                                   IRenderTypeBuffer buffer, int packedLight, boolean foregroundPass) {
        if (alpha <= 0.003F || texture == null) {
            return;
        }

        float scale = getCopiedModelScale(copiedEntityId);
        boolean useHoppingModel = isHoppingModel(copiedEntityId);
        boolean useBunnyModel = isBunnyModel(copiedEntityId);

        String copiedGlassCubeId = getCopiedGlassCubeTextureId(copiedEntityId, texture);
        boolean copiedGlassFamily = copiedGlassCubeId != null;
        float[] copyTint = copiedGlassFamily ? new float[] {1.0F, 1.0F, 1.0F} : getCopyDisguiseTint(copiedEntityId);
        float fizzleBrightness = cube.getCopyCubeFizzleBrightness(partialTicks);
        float fizzleAlpha = cube.getCopyCubeFizzleAlpha(partialTicks);
        float finalAlpha = alpha * fizzleAlpha * CustomCubeRenderState.getSendificatorAlpha(cube, partialTicks);
        float finalRed = copyTint[0] * fizzleBrightness;
        float finalGreen = copyTint[1] * fizzleBrightness;
        float finalBlue = copyTint[2] * fizzleBrightness;

        boolean redirectionTextureFlip = false;

        if (copiedGlassFamily) {
            renderCopiedGlassCubeState(cube, getCopiedGlassGlowTexture(copiedGlassCubeId, cube.isActive()),
                    getCopiedGlassSolidTexture(copiedGlassCubeId), getCopiedGlassPaneTexture(copiedGlassCubeId),
                    scale, finalAlpha, finalRed, finalGreen, finalBlue,
                    entityYaw, partialTicks, matrixStack, buffer, packedLight, foregroundPass);
            return;
        }

        if (isOrbitModel(copiedEntityId)) {
            renderCopiedOrbitCubeState(cube, texture, finalAlpha, finalRed, finalGreen, finalBlue,
                    entityYaw, partialTicks, matrixStack, buffer, packedLight, foregroundPass);
            return;
        }

        renderModel(cube, useHoppingModel, useBunnyModel, redirectionTextureFlip, texture, scale, finalAlpha, finalRed, finalGreen, finalBlue, entityYaw, partialTicks,
                matrixStack, buffer, packedLight, foregroundPass);

        ResourceLocation finalGlow = dyedGlowColor != null
                ? DyeableCubeDynamicGlowTextures.getGlow(dyedGlowColor, cube.isActive())
                : glowTexture;

        if (finalGlow != null) {
            int glowLight = isWireMeshCube(copiedEntityId)
                    ? LightTexture.pack(15, 15)
                    : LightTexture.pack(
                    Math.max(LightTexture.block(packedLight), 9),
                    Math.max(LightTexture.sky(packedLight), 9)
            );
            RenderType glowRenderType = isWireMeshCube(copiedEntityId)
                    ? RenderType.entityCutoutNoCull(finalGlow)
                    : RenderType.entityTranslucent(finalGlow);
            renderModelWithType(cube, useHoppingModel, useBunnyModel, redirectionTextureFlip, glowRenderType, scale, finalAlpha, finalRed, finalGreen, finalBlue, entityYaw, partialTicks,
                    matrixStack, buffer, glowLight, foregroundPass);
        }
    }

    private void renderModel(CopyCubeBase cube, boolean hopping, boolean bunny, boolean redirectionTextureFlip,
                             ResourceLocation texture, float scale, float alpha,
                             float red, float green, float blue, float entityYaw, float partialTicks, MatrixStack matrixStack,
                             IRenderTypeBuffer buffer, int packedLight, boolean foregroundPass) {
        renderModelWithType(cube, hopping, bunny, redirectionTextureFlip, RenderType.entityTranslucent(texture),
                scale, alpha, red, green, blue, entityYaw, partialTicks, matrixStack, buffer, packedLight, foregroundPass);
    }

    private void renderModelWithType(CopyCubeBase cube, boolean hopping, boolean bunny, boolean redirectionTextureFlip,
                                     RenderType renderType, float scale, float alpha,
                                     float red, float green, float blue, float entityYaw, float partialTicks, MatrixStack matrixStack,
                                     IRenderTypeBuffer buffer, int packedLight, boolean foregroundPass) {
        matrixStack.pushPose();
        // CopyCubeRenderer extends EntityRenderer directly, so explicitly consume Gravity Mod's
        // synchronized rigid-body quaternion. This only rotates the visual; Gravity Mod keeps
        // complete ownership of its physics/MBC solver.
        boolean rigidRotation = GravityRenderCompat.applyCubePhysicsOrientation(cube, partialTicks, matrixStack);
        if (rigidRotation) {
            if (redirectionTextureFlip) {
                matrixStack.mulPose(Vector3f.YP.rotationDegrees(-90.0F));
            }
            if (!bunny) {
                // Normal/Hopping/Glass copied models use the normal cube 180-degree authoring correction.
                matrixStack.mulPose(Vector3f.YP.rotationDegrees(180.0F));
            }
        } else {
            GravityRenderCompat.apply(cube, partialTicks, matrixStack);
            if (redirectionTextureFlip) {
                matrixStack.mulPose(Vector3f.YP.rotationDegrees(-90.0F));
            }
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(180.0F - entityYaw));
            if (bunny) {
                // Match the live Bunny Cube custom model orientation.
                matrixStack.mulPose(Vector3f.YP.rotationDegrees(180.0F));
            }
        }

        // PortalMod/Glacier's normal varied-size cube renderers scale the whole cube render transform, not just the model geometry.
        float depthNudge = foregroundPass ? 1.0008F : 0.9992F;
        float finalScale = scale * depthNudge;
        matrixStack.translate(0.0D, 1.5D * finalScale, 0.0D);
        matrixStack.scale(-finalScale, -finalScale, finalScale);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        if (hopping) {
            this.hoppingModel.renderToBuffer(
                    matrixStack,
                    buffer.getBuffer(renderType),
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    red,
                    green,
                    blue,
                    alpha
            );
        } else if (bunny) {
            this.bunnyModel.setupAnim(cube, 0.0F, 0.0F, cube.tickCount + partialTicks, 0.0F, 0.0F);
            this.bunnyModel.renderToBuffer(
                    matrixStack,
                    buffer.getBuffer(renderType),
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    red,
                    green,
                    blue,
                    alpha
            );
        } else {
            this.normalModel.setupAnim(cube, 0.0F, 0.0F, cube.tickCount + partialTicks, 0.0F, 0.0F);
            this.normalModel.renderToBuffer(
                    matrixStack,
                    buffer.getBuffer(renderType),
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    red,
                    green,
                    blue,
                    alpha
            );
        }

        matrixStack.popPose();
    }

    private void renderCopiedOrbitCubeState(CopyCubeBase cube, ResourceLocation texture,
                                            float alpha, float red, float green, float blue,
                                            float entityYaw, float partialTicks, MatrixStack matrixStack,
                                            IRenderTypeBuffer buffer, int packedLight, boolean foregroundPass) {
        matrixStack.pushPose();

        // Match the real OrbitCubeRenderer transform. Gravity Mod's rigid quaternion already
        // contains gravity frame + yaw + tumble, so do not apply a second yaw when it exists.
        boolean rigidRotation = GravityRenderCompat.applyCubePhysicsOrientation(cube, partialTicks, matrixStack);
        if (!rigidRotation) {
            applyGravityOrientation(cube, matrixStack);
            matrixStack.mulPose(Vector3f.YP.rotationDegrees(360.0F - entityYaw));
        }
        float depthNudge = foregroundPass ? 1.0008F : 0.9992F;
        matrixStack.translate(0.0D, 1.5D * depthNudge, 0.0D);
        matrixStack.scale(-depthNudge, -depthNudge, depthNudge);

        this.orbitModel.setupAnim(cube, 0.0F, 0.0F, cube.tickCount + partialTicks, 0.0F, 0.0F);
        this.orbitModel.renderPlanet(
                matrixStack,
                buffer.getBuffer(RenderType.entityTranslucent(texture)),
                packedLight,
                OverlayTexture.NO_OVERLAY,
                red, green, blue, alpha
        );

        // In the main world this ring is submitted by OrbitCubeLateRingRenderer after opaque entities, preserving the stained-glass tint.
        float ringAlpha = alpha * cube.getRingVisibility(partialTicks);
        if (net.portalmod.common.sorted.portal.PortalRenderer.getInstance().currentlyRenderingPortals
                && ringAlpha > 0.001F) {
            this.orbitModel.renderRing(
                    matrixStack,
                    buffer.getBuffer(GlacierCubeRenderTypes.itemEntityTranslucentNoCullNoDepth(texture)),
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    red, green, blue, ringAlpha
            );
        }

        matrixStack.popPose();
    }

    private void renderCopiedGlassCubeState(CopyCubeBase cube, ResourceLocation glowTexture,
                                            ResourceLocation solidTexture, ResourceLocation glassTexture,
                                            float scale, float alpha,
                                            float red, float green, float blue, float entityYaw, float partialTicks,
                                            MatrixStack matrixStack, IRenderTypeBuffer buffer, int packedLight,
                                            boolean foregroundPass) {
        /* Match the real Glass Cube render split: solid/cutout frame + blue activation geometry are not glass. */
        renderModelWithType(cube, false, false, false,
                RenderType.entityCutoutNoCull(solidTexture),
                scale, alpha, red, green, blue, entityYaw, partialTicks,
                matrixStack, buffer, packedLight, foregroundPass);

        renderModelWithType(cube, false, false, false,
                GlacierCubeRenderTypes.itemEntityTranslucentCullNoDepth(glassTexture),
                scale, alpha, red, green, blue, entityYaw, partialTicks,
                matrixStack, buffer, packedLight, foregroundPass);

        renderModelWithType(cube, false, false, false,
                GlacierCubeRenderTypes.itemEntityTranslucentNoCullNoDepth(glassTexture),
                scale, alpha * 0.28F, red, green, blue, entityYaw, partialTicks,
                matrixStack, buffer, packedLight, foregroundPass);

        if (glowTexture != null) {
            renderModelWithType(cube, false, false, false,
                    RenderType.entityCutoutNoCull(glowTexture),
                    scale, alpha, red, green, blue, entityYaw, partialTicks,
                    matrixStack, buffer, LightTexture.pack(15, 15), foregroundPass);
        }
    }

    /** Gives copied disguises a nearly invisible color fingerprint so players can tell a Copy Cube from the real cube if they look closely. */
    private float[] getCopyDisguiseTint(ResourceLocation copiedEntityId) {
        if (copiedEntityId == null || isResetCopyCubeIdentity(copiedEntityId)) {
            return new float[] {1.0F, 1.0F, 1.0F};
        }

        // Subtle cool/seafoam lean: still hard to catch at a glance, but noticeable when compared next to the original cube under the same light.
        return new float[] {0.955F, 0.985F, 1.0F};
    }

    private boolean isResetCopyCubeIdentity(ResourceLocation copiedEntityId) {
        String path = copiedEntityId.getPath();
        return path == null || path.isEmpty()
                || "copy_cube".equals(path)
                || "copy_cube_5s".equals(path)
                || "copy_cube_10s".equals(path)
                || "copy_cube_15s".equals(path)
                || "copy_cube_20s".equals(path)
                || "copy_cube_30s".equals(path)
                || "permanent_copy_cube".equals(path);
    }

    private void applyGravityOrientation(CopyCubeBase entity, MatrixStack matrixStack) {
        Vector3d gravityDown = GravityModCompat.localToWorld(
                entity, new Vector3d(0.0D, -1.0D, 0.0D));
        if (gravityDown.lengthSqr() < 0.5D) {
            return;
        }
        gravityDown = gravityDown.normalize();

        if (gravityDown.y > 0.5D) {
            matrixStack.mulPose(Vector3f.ZP.rotationDegrees(180.0F));
        } else if (gravityDown.z < -0.5D) {
            matrixStack.mulPose(Vector3f.XP.rotationDegrees(90.0F));
        } else if (gravityDown.z > 0.5D) {
            matrixStack.mulPose(Vector3f.XP.rotationDegrees(-90.0F));
        } else if (gravityDown.x > 0.5D) {
            matrixStack.mulPose(Vector3f.ZP.rotationDegrees(90.0F));
        } else if (gravityDown.x < -0.5D) {
            matrixStack.mulPose(Vector3f.ZP.rotationDegrees(-90.0F));
        }
    }

    private boolean isOrbitModel(ResourceLocation copiedEntityId) {
        return copiedEntityId != null
                && "glacier".equals(copiedEntityId.getNamespace())
                && "orbit_cube".equals(copiedEntityId.getPath());
    }

    private boolean isHoppingModel(ResourceLocation copiedEntityId) {
        if (copiedEntityId == null) {
            return false;
        }
        String path = copiedEntityId.getPath();
        return "hopping_cube".equals(path);
    }

    private boolean isRedirectionCube(ResourceLocation copiedEntityId) {
        if (copiedEntityId == null) {
            return false;
        }
        String path = copiedEntityId.getPath();
        return path != null && (path.contains("redirection_cube") || "schrodingers_cube".equals(path));
    }

    private String getCopiedGlassCubeTextureId(ResourceLocation copiedEntityId, ResourceLocation copiedTexture) {
        String id = getGlassCubeIdFromEntityId(copiedEntityId);
        if (id != null) {
            return id;
        }
        return getGlassCubeIdFromTexture(copiedTexture);
    }

    private String getGlassCubeIdFromEntityId(ResourceLocation copiedEntityId) {
        if (copiedEntityId == null || !"glacier".equals(copiedEntityId.getNamespace())) {
            return null;
        }
        return normalizeGlassCubeId(copiedEntityId.getPath());
    }

    private String getGlassCubeIdFromTexture(ResourceLocation copiedTexture) {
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
        }
        return normalizeGlassCubeId(stem);
    }

    private String normalizeGlassCubeId(String path) {
        if (path == null) {
            return null;
        }
        if ("glass_cube".equals(path) || "reflective_glass_cube".equals(path) || path.endsWith("_stained_glass_cube")) {
            return path;
        }
        return null;
    }

    private ResourceLocation getCopiedGlassSolidTexture(String cubeId) {
        if ("reflective_glass_cube".equals(cubeId)) {
            return REFLECTIVE_GLASS_CUBE_SOLID_TEXTURE;
        }
        if ("glass_cube".equals(cubeId)) {
            return GLASS_CUBE_SOLID_TEXTURE;
        }
        return new ResourceLocation("glacier", "textures/entity/cube/" + cubeId + "_solid.png");
    }

    private ResourceLocation getCopiedGlassPaneTexture(String cubeId) {
        if ("reflective_glass_cube".equals(cubeId)) {
            return REFLECTIVE_GLASS_CUBE_GLASS_TEXTURE;
        }
        if ("glass_cube".equals(cubeId)) {
            return GLASS_CUBE_GLASS_TEXTURE;
        }
        return new ResourceLocation("glacier", "textures/entity/cube/" + cubeId + "_glass.png");
    }

    private ResourceLocation getCopiedGlassGlowTexture(String cubeId, boolean active) {
        /* Match GlacierCubeEmptyGlowLayer exactly: the whole glass cube family uses the base Glass Cube blue ring/glow textures. */
        return new ResourceLocation("glacier", "textures/entity/cube/glass_cube" + (active ? "_active_glow.png" : "_glow.png"));
    }

    private boolean isWireMeshCube(ResourceLocation copiedEntityId) {
        if (copiedEntityId == null || !"glacier".equals(copiedEntityId.getNamespace())) {
            return false;
        }
        String path = copiedEntityId.getPath();
        return "wire_mesh_cube".equals(path) || "dirty_wire_mesh_cube".equals(path);
    }

    private boolean isBunnyModel(ResourceLocation copiedEntityId) {
        if (copiedEntityId == null) {
            return false;
        }
        String path = copiedEntityId.getPath();
        return "bunny_cube".equals(path);
    }

    private float getCopiedModelScale(ResourceLocation copiedEntityId) {
        if (copiedEntityId == null) {
            return 1.0F;
        }

        switch (copiedEntityId.getPath()) {
            case "quarter_cube": return 0.25F;
            case "small_cube": return 0.5F;
            case "point_eight_five_cube": return 0.85F;
            case "medium_cube": return 1.5F;
            case "one_point_eight_five_cube": return 1.85F;
            case "big_cube": return 2.0F;
            case "huge_cube": return 3.0F;
            default: return 1.0F;
        }
    }

    @Override
    public ResourceLocation getTextureLocation(CopyCubeBase entity) {
        return COPY_CUBE_TEXTURE;
    }
}
