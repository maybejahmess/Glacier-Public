package net.glacier.client.render.trigger;

import com.google.common.collect.ImmutableList;
import net.glacier.common.sorted.trigger.PortalTriggerModeAccess;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.model.ItemOverrideList;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraftforge.client.model.data.IDynamicBakedModel;
import net.minecraftforge.client.model.data.IModelData;
import net.minecraftforge.client.model.data.ModelDataMap;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.client.model.pipeline.BakedQuadBuilder;
import net.portalmod.common.sorted.trigger.TriggerBlock;
import net.portalmod.common.sorted.trigger.TriggerState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.lang.reflect.Method;

/** Replaces the Trigger's baked screen faces when the primary Trigger brush is in portal-detection mode. */
public final class TriggerPortalFaceModel implements IDynamicBakedModel {
    private static final ModelProperty<Boolean> PORTAL_MODE = new ModelProperty<>();

    private static final float SCREEN_WEST_X = 5.95F / 16.0F;
    private static final float SCREEN_EAST_X = 10.05F / 16.0F;
    private static final float SCREEN_MIN_Y = 5.0F / 16.0F;
    private static final float SCREEN_MAX_Y = 13.0F / 16.0F;
    private static final float SCREEN_MIN_Z = 3.0F / 16.0F;
    private static final float SCREEN_MAX_Z = 13.0F / 16.0F;

    private final IBakedModel delegate;
    private final Map<String, List<BakedQuad>> portalScreenCache = new HashMap<>();
    private Set<TextureAtlasSprite> vanillaScreenSprites;
    private static volatile boolean quadSpriteAccessorResolved;
    private static Method quadSpriteAccessor;

    public TriggerPortalFaceModel(IBakedModel delegate) {
        this.delegate = delegate;
    }

    @Nonnull
    @Override
    public IModelData getModelData(@Nonnull IBlockDisplayReader world, @Nonnull BlockPos pos,
                                   @Nonnull BlockState state, @Nonnull IModelData tileData) {
        TileEntity tile = world.getBlockEntity(pos);
        boolean portal = tile instanceof PortalTriggerModeAccess
                && ((PortalTriggerModeAccess) tile).glacier$isPortalDetection();
        return new ModelDataMap.Builder().withInitial(PORTAL_MODE, portal).build();
    }

    @Nonnull
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
                                    @Nonnull Random rand, @Nonnull IModelData extraData) {
        List<BakedQuad> base = this.delegate.getQuads(state, side, rand, extraData);
        Boolean portal = extraData.getData(PORTAL_MODE);
        if (!Boolean.TRUE.equals(portal) || state == null || side != null) return base;
        if (!state.hasProperty(TriggerBlock.AXIS) || !state.hasProperty(TriggerBlock.STATE)) return base;

        List<BakedQuad> out = new ArrayList<>(base.size() + 2);
        for (BakedQuad quad : base) {
            if (!this.isStockTriggerScreen(quad)) out.add(quad);
        }
        out.addAll(this.portalScreenQuads(state.getValue(TriggerBlock.STATE), state.getValue(TriggerBlock.AXIS)));
        return out;
    }

    private boolean isStockTriggerScreen(BakedQuad quad) {
        if (quad == null) return false;
        if (this.vanillaScreenSprites == null) {
            this.vanillaScreenSprites = new HashSet<>();
            for (String family : new String[] {"player", "mob"}) {
                for (String state : new String[] {"null", "off", "on"}) {
                    this.vanillaScreenSprites.add(sprite(new ResourceLocation(
                            "portalmod", "block/trigger_screen_" + family + "_" + state)));
                }
            }
        }
        TextureAtlasSprite sprite = getQuadSprite(quad);
        return sprite != null && this.vanillaScreenSprites.contains(sprite);
    }


    /** BakedQuad's sprite getter is exposed as getSprite() in some 1.16.5 development mappings and func_187508_a() in the mappings used by. */
    @Nullable
    private static TextureAtlasSprite getQuadSprite(BakedQuad quad) {
        if (!quadSpriteAccessorResolved) resolveQuadSpriteAccessor();
        Method accessor = quadSpriteAccessor;
        if (accessor == null) return null;
        try {
            Object value = accessor.invoke(quad);
            return value instanceof TextureAtlasSprite ? (TextureAtlasSprite) value : null;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static synchronized void resolveQuadSpriteAccessor() {
        if (quadSpriteAccessorResolved) return;
        for (String name : new String[] {"getSprite", "func_187508_a"}) {
            try {
                Method method = BakedQuad.class.getMethod(name);
                method.setAccessible(true);
                quadSpriteAccessor = method;
                break;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Try the other 1.16.5 mapping name.
            }
        }
        quadSpriteAccessorResolved = true;
    }

    private List<BakedQuad> portalScreenQuads(TriggerState triggerState, Direction.Axis axis) {
        String suffix = triggerState == TriggerState.ACTIVE ? "on"
                : triggerState == TriggerState.INACTIVE ? "off" : "null";
        String key = suffix + ":" + axis.getSerializedName();
        List<BakedQuad> cached = this.portalScreenCache.get(key);
        if (cached != null) return cached;

        TextureAtlasSprite sprite = sprite(new ResourceLocation("portalmod", "block/trigger_screen_portal_" + suffix));
        List<BakedQuad> built = new ArrayList<>(2);

        Vector3d e1 = v(SCREEN_EAST_X, SCREEN_MAX_Y, SCREEN_MAX_Z);
        Vector3d e2 = v(SCREEN_EAST_X, SCREEN_MIN_Y, SCREEN_MAX_Z);
        Vector3d e3 = v(SCREEN_EAST_X, SCREEN_MIN_Y, SCREEN_MIN_Z);
        Vector3d e4 = v(SCREEN_EAST_X, SCREEN_MAX_Y, SCREEN_MIN_Z);

        Vector3d w1 = v(SCREEN_WEST_X, SCREEN_MAX_Y, SCREEN_MIN_Z);
        Vector3d w2 = v(SCREEN_WEST_X, SCREEN_MIN_Y, SCREEN_MIN_Z);
        Vector3d w3 = v(SCREEN_WEST_X, SCREEN_MIN_Y, SCREEN_MAX_Z);
        Vector3d w4 = v(SCREEN_WEST_X, SCREEN_MAX_Y, SCREEN_MAX_Z);

        if (axis == Direction.Axis.Z) {
            e1 = rotateY90(e1); e2 = rotateY90(e2); e3 = rotateY90(e3); e4 = rotateY90(e4);
            w1 = rotateY90(w1); w2 = rotateY90(w2); w3 = rotateY90(w3); w4 = rotateY90(w4);
        }

        built.add(createQuad(e1, e2, e3, e4, sprite));
        built.add(createQuad(w1, w2, w3, w4, sprite));
        List<BakedQuad> immutable = java.util.Collections.unmodifiableList(built);
        this.portalScreenCache.put(key, immutable);
        return immutable;
    }

    private static TextureAtlasSprite sprite(ResourceLocation texture) {
        return Minecraft.getInstance().getTextureAtlas(AtlasTexture.LOCATION_BLOCKS).apply(texture);
    }

    private static Vector3d rotateY90(Vector3d p) {
        double dx = p.x - 0.5D;
        double dz = p.z - 0.5D;
        return new Vector3d(0.5D + dz, p.y, 0.5D - dx);
    }

    private static Vector3d v(double x, double y, double z) {
        return new Vector3d(x, y, z);
    }

    private static BakedQuad createQuad(Vector3d v1, Vector3d v2, Vector3d v3, Vector3d v4,
                                        TextureAtlasSprite sprite) {
        Vector3d normal = v3.subtract(v2).cross(v1.subtract(v2)).normalize();
        BakedQuadBuilder builder = new BakedQuadBuilder(sprite);
        builder.setQuadOrientation(Direction.getNearest(normal.x, normal.y, normal.z));
        // Critical difference from the removed TER decal: this is a normal shaded block-model quad.
        builder.setApplyDiffuseLighting(true);

        putVertex(builder, normal, v1, 1.0F, 1.0F, sprite);
        putVertex(builder, normal, v2, 1.0F, 9.0F, sprite);
        putVertex(builder, normal, v3, 11.0F, 9.0F, sprite);
        putVertex(builder, normal, v4, 11.0F, 1.0F, sprite);
        return builder.build();
    }

    private static void putVertex(BakedQuadBuilder builder, Vector3d normal, Vector3d pos,
                                  float u, float v, TextureAtlasSprite sprite) {
        ImmutableList<VertexFormatElement> elements = builder.getVertexFormat().getElements().asList();
        for (int i = 0; i < elements.size(); i++) {
            VertexFormatElement e = elements.get(i);
            switch (e.getUsage()) {
                case POSITION:
                    builder.put(i, (float) pos.x, (float) pos.y, (float) pos.z, 1.0F);
                    break;
                case COLOR:
                    builder.put(i, 1.0F, 1.0F, 1.0F, 1.0F);
                    break;
                case UV:
                    if (e.getIndex() == 0) {
                        builder.put(i, sprite.getU(u), sprite.getV(v));
                    } else if (e.getIndex() == 2) {
                        builder.put(i, (short) 0, (short) 0);
                    } else {
                        builder.put(i);
                    }
                    break;
                case NORMAL:
                    builder.put(i, (float) normal.x, (float) normal.y, (float) normal.z);
                    break;
                default:
                    builder.put(i);
                    break;
            }
        }
    }

    @Override public boolean useAmbientOcclusion() { return this.delegate.useAmbientOcclusion(); }
    @Override public boolean isGui3d() { return this.delegate.isGui3d(); }
    @Override public boolean isCustomRenderer() { return this.delegate.isCustomRenderer(); }
    @Override public boolean usesBlockLight() { return this.delegate.usesBlockLight(); }
    @Override public TextureAtlasSprite getParticleIcon() { return this.delegate.getParticleIcon(); }
    @Override public ItemCameraTransforms getTransforms() { return this.delegate.getTransforms(); }
    @Override public TextureAtlasSprite getParticleTexture(@Nonnull IModelData data) { return this.delegate.getParticleTexture(data); }
    @Override public ItemOverrideList getOverrides() { return this.delegate.getOverrides(); }
}
