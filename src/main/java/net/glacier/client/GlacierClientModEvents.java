package net.glacier.client;

import net.glacier.Glacier;
import net.glacier.init.BlockInit;
import net.glacier.init.EntityInit;
import net.glacier.init.ItemInit;
import net.glacier.init.TileEntityTypeInit;
import net.glacier.util.DyedFizzlerUtil;
import net.glacier.util.DyedLaserUtil;
import net.glacier.client.render.laser.LaserCatcherRenderer;
import net.glacier.client.render.laser.LaserEmitterRenderer;
import net.glacier.client.render.laser.LaserRelayRenderer;
import net.glacier.client.render.clipbrush.ClipbrushZoneRenderer;
import net.glacier.client.render.trigger.TriggerPortalFaceModel;
import net.glacier.client.render.disabled.DisabledTestElementModel;
import net.glacier.common.sorted.turret.TurretVoiceEventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.item.DyeColor;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.portalmod.common.sorted.cube.fizzleproof.DirtyFizzleProofCubeRenderer;
import net.portalmod.common.sorted.cube.fizzleproof.FizzleProofCubeRenderer;
import net.portalmod.common.sorted.cube.glacier.*;
import net.portalmod.common.sorted.cube.storage.StorageCubeRenderer;
import net.portalmod.common.sorted.lettering.LetteringClientEvents;
import net.portalmod.common.sorted.lettering.LetteringHostTileEntityRenderer;
import net.portalmod.common.sorted.lettering.LetteringKeybinds;
import net.portalmod.common.sorted.lettering.LetteringTileEntityRenderer;
import net.portalmod.common.sorted.turret.glacier.GrindTurretRenderer;
import net.portalmod.common.sorted.turret.glacier.IncendiaryTurretRenderer;

@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GlacierClientModEvents {
    private GlacierClientModEvents() {
    }


    /** Custom Clipbrush boundary textures are requested directly by its TER. */
    @SubscribeEvent
    public static void onTextureStitch(TextureStitchEvent.Pre event) {
        if (event.getMap().location() != AtlasTexture.LOCATION_BLOCKS) return;
        event.addSprite(new ResourceLocation(Glacier.MODID, "block/clipbrush_zone_field_inside"));
        event.addSprite(new ResourceLocation(Glacier.MODID, "block/clipbrush_zone_field_outside"));

        // Portal-only Trigger visuals are dynamic and are not referenced by PortalMod's static blockstate/model JSON.
        event.addSprite(new ResourceLocation("portalmod", "block/trigger_field_portals_inside"));
        event.addSprite(new ResourceLocation("portalmod", "block/trigger_field_portals_outside"));
        event.addSprite(new ResourceLocation("portalmod", "block/trigger_screen_portal_null"));
        event.addSprite(new ResourceLocation("portalmod", "block/trigger_screen_portal_off"));
        event.addSprite(new ResourceLocation("portalmod", "block/trigger_screen_portal_on"));

        event.addSprite(new ResourceLocation(Glacier.MODID, "entity/faithplate/faithplate_disabled"));
        event.addSprite(new ResourceLocation(Glacier.MODID, "entity/faithplate/faithplate_disabled_emission"));

        // Disabled PortalMod block visuals are retextured at runtime.
        for (ResourceLocation sprite : DisabledTestElementModel.requiredSprites()) {
            event.addSprite(sprite);
        }
    }

    /** Replace PortalMod Trigger screen faces in the baked block model instead of drawing a bright TER decal over the stock Player/Mob icon. */
    @SubscribeEvent
    public static void onModelBake(ModelBakeEvent event) {
        java.util.List<net.minecraft.util.ResourceLocation> keys =
                new java.util.ArrayList<>(event.getModelRegistry().keySet());
        for (net.minecraft.util.ResourceLocation key : keys) {
            if (!"portalmod".equals(key.getNamespace())) continue;
            IBakedModel original = event.getModelRegistry().get(key);
            if (original == null) continue;

            if ("trigger".equals(key.getPath()) && !(original instanceof TriggerPortalFaceModel)) {
                event.getModelRegistry().put(key, new TriggerPortalFaceModel(original));
                continue;
            }

            if (DisabledTestElementModel.supportsModelPath(key.getPath())
                    && !(original instanceof DisabledTestElementModel)) {
                event.getModelRegistry().put(key, new DisabledTestElementModel(original, key.getPath()));
            }
        }
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {

            DyeableCubeDynamicGlowTextures.registerStartupTextures();
            // Baked lettering PNGs need alpha cutout support for see-through pixels without translucent portal sorting.
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_HOST.get(), RenderType.cutout());
            // The new emitter models use real alpha and a separate red glow texture.
            RenderTypeLookup.setRenderLayer(BlockInit.LASER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BATTERY_CHARGER.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.SENDIFICATOR.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.CLIPBRUSH_ZONE.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.DARK_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.DARK_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIGHT_DISRUPTION_FIELD_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIGHT_DISRUPTION_FIELD_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.REFRACTIVE_SMOKESCREEN_FIELD_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.REFRACTIVE_SMOKESCREEN_FIELD_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.ADHESION_GEL.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.COHESION_GEL.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.REFLECTION_GEL.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.WHITE_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.ORANGE_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.MAGENTA_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.YELLOW_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIME_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.PINK_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.GRAY_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.CYAN_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.PURPLE_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BLUE_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BROWN_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.GREEN_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.RED_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BLACK_STAINED_REFLECTIVE_GLASS_PANE.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.WHITE_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.ORANGE_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.MAGENTA_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.YELLOW_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIME_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.PINK_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.GRAY_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.CYAN_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.PURPLE_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BLUE_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BROWN_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.GREEN_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.RED_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BLACK_STAINED_REFLECTIVE_GLASS.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LASER_EMITTER_LOWERED.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.HYPERFLUID_LASER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.HYPERFLUID_LASER_EMITTER_LOWERED.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.HYPERFLUID_WALL_LASER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.HYPERFLUID_WALL_LASER_EMITTER_LOWERED.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.HYPERFLUID_LASER_CATCHER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.HYPERFLUID_LASER_CATCHER_LOWERED.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.HYPERFLUID_LASER_RELAY.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.HYPERFLUID_WALL_LASER_CATCHER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.HYPERFLUID_WALL_LASER_CATCHER_LOWERED.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.WALL_LASER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.WALL_LASER_EMITTER_LOWERED.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.WALL_LASER_CATCHER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LASER_CATCHER_LOWERED.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.WALL_LASER_CATCHER_LOWERED.get(), RenderType.translucent());
            MinecraftForge.EVENT_BUS.register(new LetteringClientEvents());
            // Turret voice scanning is client-only.
            MinecraftForge.EVENT_BUS.register(TurretVoiceEventHandler.class);
            LetteringKeybinds.register();
            ClientRegistry.bindTileEntityRenderer(TileEntityTypeInit.LETTERING.get(), LetteringTileEntityRenderer::new);
            ClientRegistry.bindTileEntityRenderer(TileEntityTypeInit.LASER_EMITTER.get(), LaserEmitterRenderer::new);
            ClientRegistry.bindTileEntityRenderer(TileEntityTypeInit.LASER_CATCHER.get(), LaserCatcherRenderer::new);
            ClientRegistry.bindTileEntityRenderer(TileEntityTypeInit.LASER_RELAY.get(), LaserRelayRenderer::new);
            ClientRegistry.bindTileEntityRenderer(TileEntityTypeInit.CLIPBRUSH_ZONE.get(), ClipbrushZoneRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.FIZZLE_PROOF_CUBE.get(), FizzleProofCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.DIRTY_FIZZLE_PROOF_CUBE.get(), DirtyFizzleProofCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.FIRE_CUBE.get(), FireCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.DIRTY_FIRE_CUBE.get(), DirtyFireCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.ICE_CUBE.get(), IceCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.DIRTY_ICE_CUBE.get(), DirtyIceCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.WATER_CUBE.get(), WaterCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.ASCENSION_CUBE.get(), m -> new GlacierCubeRenderer(m, "ascension_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.AIR_CUBE.get(), StorageCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BOULDER_CUBE.get(), StorageCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.FIZZLE_CUBE.get(), StorageCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.NULL_CUBE.get(), NullCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.DIRTY_NULL_CUBE.get(), DirtyNullCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.DIRTY_CUBE.get(), DirtyCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.REDIRECTION_CUBE.get(), RedirectionCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.HYPERFLUID_REDIRECTION_CUBE.get(), ThermalHyperfluidRedirectionCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.SCHRODINGERS_CUBE.get(), SchrodingersCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.GLASS_CUBE.get(), GlassCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.WHITE_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "white_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.ORANGE_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "orange_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.MAGENTA_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "magenta_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.LIGHT_BLUE_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "light_blue_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.YELLOW_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "yellow_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.LIME_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "lime_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.PINK_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "pink_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.GRAY_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "gray_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.LIGHT_GRAY_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "light_gray_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.CYAN_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "cyan_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.PURPLE_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "purple_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BLUE_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "blue_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BROWN_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "brown_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.GREEN_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "green_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.RED_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "red_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BLACK_STAINED_GLASS_CUBE.get(), m -> new StainedGlassCubeRenderer(m, "black_stained_glass_cube"));
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.REFLECTIVE_GLASS_CUBE.get(), ReflectiveGlassCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.WIRE_MESH_CUBE.get(), WireMeshCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.DIRTY_WIRE_MESH_CUBE.get(), DirtyWireMeshCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.DIRTY_COMPANION_CUBE.get(), DirtyCompanionCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.QUARTER_CUBE.get(), QuarterCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.SMALL_CUBE.get(), SmallCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.POINT_EIGHT_FIVE_CUBE.get(), PointEightFiveCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.MEDIUM_CUBE.get(), MediumCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.ONE_POINT_EIGHT_FIVE_CUBE.get(), OnePointEightFiveCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BIG_CUBE.get(), BigCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.HUGE_CUBE.get(), HugeCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.RESIZE_CUBE.get(), ResizeCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.DIRTY_RESIZE_CUBE.get(), DirtyResizeCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.ACTIVATOR_CUBE.get(), ActivatorCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.DIRTY_ACTIVATOR_CUBE.get(), DirtyActivatorCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.XOKO_CUBE.get(), XokoCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.DIRTY_XOKO_CUBE.get(), DirtyXokoCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.GOPRO_CUBE.get(), GoProCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.DIRTY_GOPRO_CUBE.get(), DirtyGoProCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.SPACE_CUBE.get(), SpaceCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.DIRTY_SPACE_CUBE.get(), DirtySpaceCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.ORBIT_CUBE.get(), OrbitCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.GRAVITY_CHANGING_CUBE.get(), GravityChangingCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.HOPPING_CUBE.get(), HoppingCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BUNNY_CUBE.get(), BunnyCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.SILLY_BUNNY_CUBE.get(), AmaBunnyCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.OLD_APERTURE_FIZZLE_PROOF_CUBE.get(), OldApertureFizzleProofCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.OLD_APERTURE_CUBE.get(), ClassicCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.OLD_APERTURE_COMPANION_CUBE.get(), ClassicCompanionCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.OLD_APERTURE_DIRTY_CUBE.get(), ClassicDirtyCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.OLD_APERTURE_DIRTY_COMPANION_CUBE.get(), ClassicDirtyCompanionCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.EVIL_COMPANION_CUBE.get(), EvilCompanionCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.GRIND_TURRET.get(), GrindTurretRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.INCENDIARY_TURRET.get(), IncendiaryTurretRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.OLD_APERTURE_SPACE_CUBE.get(), OldApertureSpaceCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.OLD_APERTURE_RESIZE_CUBE.get(), OldApertureResizeCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.OLD_APERTURE_ACTIVATOR_CUBE.get(), OldApertureActivatorCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.OLD_APERTURE_FIRE_CUBE.get(), OldApertureFireCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.OLD_APERTURE_ICE_CUBE.get(), OldApertureIceCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.COPY_CUBE.get(), CopyCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.KLEK_CUBE.get(), CopyCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BATTERY_CUBE.get(), BatteryCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.COPY_CUBE_5S.get(), CopyCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.COPY_CUBE_10S.get(), CopyCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.COPY_CUBE_15S.get(), CopyCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.COPY_CUBE_20S.get(), CopyCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.COPY_CUBE_30S.get(), CopyCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.PERMANENT_COPY_CUBE.get(), CopyCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BATTERY_CUBE_5S.get(), BatteryCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BATTERY_CUBE_10S.get(), BatteryCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BATTERY_CUBE_15S.get(), BatteryCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BATTERY_CUBE_20S.get(), BatteryCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BATTERY_CUBE_30S.get(), BatteryCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BATTERY_CUBE_60S.get(), BatteryCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.WHITE_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.ORANGE_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.MAGENTA_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.LIGHT_BLUE_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.YELLOW_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.LIME_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.PINK_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.GRAY_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.LIGHT_GRAY_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.CYAN_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.PURPLE_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BLUE_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BROWN_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.GREEN_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.RED_CUBE.get(), DyeableCubeRenderer::new);
            RenderingRegistry.registerEntityRenderingHandler(EntityInit.BLACK_CUBE.get(), DyeableCubeRenderer::new);

            Minecraft.getInstance().getBlockColors().register(
                    (state, world, pos, tintIndex) -> DyedFizzlerUtil.getBlockColor(state.getBlock()),
                    BlockInit.WHITE_FIZZLER_EMITTER.get(), BlockInit.WHITE_FIZZLER_FIELD.get(),
                    BlockInit.ORANGE_FIZZLER_EMITTER.get(), BlockInit.ORANGE_FIZZLER_FIELD.get(),
                    BlockInit.MAGENTA_FIZZLER_EMITTER.get(), BlockInit.MAGENTA_FIZZLER_FIELD.get(),
                    BlockInit.LIGHT_BLUE_FIZZLER_EMITTER.get(), BlockInit.LIGHT_BLUE_FIZZLER_FIELD.get(),
                    BlockInit.YELLOW_FIZZLER_EMITTER.get(), BlockInit.YELLOW_FIZZLER_FIELD.get(),
                    BlockInit.LIME_FIZZLER_EMITTER.get(), BlockInit.LIME_FIZZLER_FIELD.get(),
                    BlockInit.PINK_FIZZLER_EMITTER.get(), BlockInit.PINK_FIZZLER_FIELD.get(),
                    BlockInit.GRAY_FIZZLER_EMITTER.get(), BlockInit.GRAY_FIZZLER_FIELD.get(),
                    BlockInit.LIGHT_GRAY_FIZZLER_EMITTER.get(), BlockInit.LIGHT_GRAY_FIZZLER_FIELD.get(),
                    BlockInit.CYAN_FIZZLER_EMITTER.get(), BlockInit.CYAN_FIZZLER_FIELD.get(),
                    BlockInit.PURPLE_FIZZLER_EMITTER.get(), BlockInit.PURPLE_FIZZLER_FIELD.get(),
                    BlockInit.BLUE_FIZZLER_EMITTER.get(), BlockInit.BLUE_FIZZLER_FIELD.get(),
                    BlockInit.BROWN_FIZZLER_EMITTER.get(), BlockInit.BROWN_FIZZLER_FIELD.get(),
                    BlockInit.GREEN_FIZZLER_EMITTER.get(), BlockInit.GREEN_FIZZLER_FIELD.get(),
                    BlockInit.RED_FIZZLER_EMITTER.get(), BlockInit.RED_FIZZLER_FIELD.get(),
                    BlockInit.BLACK_FIZZLER_EMITTER.get(), BlockInit.BLACK_FIZZLER_FIELD.get());

            /* The full-block dyed laser emitter item models inherit the tint-indexed dyed_laser_emitter block model. */
            java.util.List<Item> dyedFullEmitterItems = new java.util.ArrayList<>();
            for (DyeColor color : BlockInit.DYED_LASER_DYE_ORDER) {
                dyedFullEmitterItems.add(ItemInit.DYED_LASER_EMITTERS.get(color).get());
                dyedFullEmitterItems.add(ItemInit.DYED_LASER_EMITTERS_LOWERED.get(color).get());
            }
            Minecraft.getInstance().getItemColors().register(
                    (stack, tintIndex) -> tintIndex == 0
                            ? DyedLaserUtil.getLaserItemColor(stack.getItem())
                            : 0xFFFFFF,
                    dyedFullEmitterItems.toArray(new Item[0]));

            Minecraft.getInstance().getItemColors().register(
                    (stack, tintIndex) -> DyedFizzlerUtil.getItemColor(stack.getItem()),
                    ItemInit.WHITE_FIZZLER_EMITTER.get(),
                    ItemInit.ORANGE_FIZZLER_EMITTER.get(),
                    ItemInit.MAGENTA_FIZZLER_EMITTER.get(),
                    ItemInit.LIGHT_BLUE_FIZZLER_EMITTER.get(),
                    ItemInit.YELLOW_FIZZLER_EMITTER.get(),
                    ItemInit.LIME_FIZZLER_EMITTER.get(),
                    ItemInit.PINK_FIZZLER_EMITTER.get(),
                    ItemInit.GRAY_FIZZLER_EMITTER.get(),
                    ItemInit.LIGHT_GRAY_FIZZLER_EMITTER.get(),
                    ItemInit.CYAN_FIZZLER_EMITTER.get(),
                    ItemInit.PURPLE_FIZZLER_EMITTER.get(),
                    ItemInit.BLUE_FIZZLER_EMITTER.get(),
                    ItemInit.BROWN_FIZZLER_EMITTER.get(),
                    ItemInit.GREEN_FIZZLER_EMITTER.get(),
                    ItemInit.RED_FIZZLER_EMITTER.get(),
                    ItemInit.BLACK_FIZZLER_EMITTER.get());

            Minecraft.getInstance().getBlockColors().register(
                    (state, world, pos, tintIndex) -> 0xFFFFFF,
                    BlockInit.WHITE_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.ORANGE_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.MAGENTA_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.YELLOW_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.LIME_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.PINK_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.GRAY_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.CYAN_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.PURPLE_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.BLUE_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.BROWN_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.GREEN_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.RED_STAINED_REFLECTIVE_GLASS.get(),
                    BlockInit.BLACK_STAINED_REFLECTIVE_GLASS.get());

            Minecraft.getInstance().getItemColors().register(
                    (stack, tintIndex) -> 0xFFFFFF,
                    ItemInit.WHITE_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.ORANGE_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.MAGENTA_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.YELLOW_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.LIME_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.PINK_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.GRAY_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.CYAN_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.PURPLE_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.BLUE_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.BROWN_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.GREEN_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.RED_STAINED_REFLECTIVE_GLASS.get(),
                    ItemInit.BLACK_STAINED_REFLECTIVE_GLASS.get());

            Minecraft.getInstance().getBlockColors().register(
                    (state, world, pos, tintIndex) -> 0xFFFFFF,
                    BlockInit.WHITE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.ORANGE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.MAGENTA_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.YELLOW_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.LIME_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.PINK_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.GRAY_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.CYAN_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.PURPLE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.BLUE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.BROWN_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.GREEN_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.RED_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    BlockInit.BLACK_STAINED_REFLECTIVE_GLASS_PANE.get());

            Minecraft.getInstance().getItemColors().register(
                    (stack, tintIndex) -> 0xFFFFFF,
                    ItemInit.WHITE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.ORANGE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.MAGENTA_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.YELLOW_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.LIME_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.PINK_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.GRAY_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.CYAN_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.PURPLE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.BLUE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.BROWN_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.GREEN_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.RED_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    ItemInit.BLACK_STAINED_REFLECTIVE_GLASS_PANE.get());

            RenderTypeLookup.setRenderLayer(BlockInit.MORALITY_SENSOR_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.MORALITY_SENSOR_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.FIZZLE_PROOF_CUBE_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.FIZZLE_PROOF_CUBE_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.COMPRESSED_SMOKE_FIELD_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.COMPRESSED_SMOKE_FIELD_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.FORCE_DEFLECTION_FIELD_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.FORCE_DEFLECTION_FIELD_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.MATTER_INQUISITION_FIELD_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.MATTER_INQUISITION_FIELD_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.PHYSICS_REPULSION_FIELD_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.PHYSICS_REPULSION_FIELD_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.CLOSED_SOLID_FIELD_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.CLOSED_SOLID_FIELD_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LASER_FIELD_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LASER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LASER_RELAY.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LASER_CATCHER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LASER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BATTERY_CHARGER.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.SENDIFICATOR.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(BlockInit.DARK_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.DARK_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIGHT_DISRUPTION_FIELD_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIGHT_DISRUPTION_FIELD_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.REFRACTIVE_SMOKESCREEN_FIELD_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.REFRACTIVE_SMOKESCREEN_FIELD_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.WALL_LASER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.WALL_LASER_EMITTER_LOWERED.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.WALL_LASER_CATCHER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LASER_CATCHER_LOWERED.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.WALL_LASER_CATCHER_LOWERED.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LASER_FIELD_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.DEATH_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.DEATH_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.WHITE_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.WHITE_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.ORANGE_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.ORANGE_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.MAGENTA_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.MAGENTA_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIGHT_BLUE_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIGHT_BLUE_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.YELLOW_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.YELLOW_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIME_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIME_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.PINK_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.PINK_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.GRAY_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.GRAY_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIGHT_GRAY_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LIGHT_GRAY_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.CYAN_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.CYAN_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.PURPLE_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.PURPLE_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BLUE_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BLUE_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BROWN_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BROWN_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.GREEN_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.GREEN_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.RED_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.RED_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BLACK_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.BLACK_FIZZLER_FIELD.get(), RenderType.translucent());
            for (net.minecraftforge.fml.RegistryObject<net.minecraft.block.Block> dyedLaserBlock : BlockInit.getDyedLaserBlocksInTabOrder()) {
                RenderTypeLookup.setRenderLayer(dyedLaserBlock.get(), RenderType.translucent());
            }
            RenderTypeLookup.setRenderLayer(BlockInit.COPY_CUBE_RESET_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.COPY_CUBE_RESET_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.COMBINATION_FIZZLER_EMITTER.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.COMBINATION_FIZZLER_FIELD.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.DUAL_INPUT_INDICATOR.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.SECONDARY_INPUT_INDICATOR.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LINKED_DUAL_INPUT_INDICATOR.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LINKED_SECONDARY_INPUT_INDICATOR.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_A.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_B.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_C.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_D.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_E.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_F.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_G.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_H.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_I.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_J.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_K.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_L.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_M.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_N.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_O.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_P.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_Q.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_R.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_S.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_T.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_U.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_V.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_W.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_X.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_Y.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_Z.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_0.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_1.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_2.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_3.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_4.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_5.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_6.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_7.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_8.get(), RenderType.translucent());
            RenderTypeLookup.setRenderLayer(BlockInit.LETTERING_9.get(), RenderType.translucent());

        }

}
