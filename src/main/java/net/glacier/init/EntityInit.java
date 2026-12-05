package net.glacier.init;

import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.item.DyeColor;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.portalmod.common.sorted.cube.fizzleproof.FizzleProofCube;
import net.portalmod.common.sorted.cube.fizzleproof.DirtyFizzleProofCube;
import net.portalmod.common.sorted.cube.glacier.FireCube;
import net.portalmod.common.sorted.cube.glacier.ActivatorCube;
import net.portalmod.common.sorted.cube.glacier.XokoCube;
import net.portalmod.common.sorted.cube.glacier.SpaceCube;
import net.portalmod.common.sorted.cube.glacier.GoProCube;
import net.portalmod.common.sorted.cube.glacier.IceCube;
import net.portalmod.common.sorted.cube.glacier.NullCube;
import net.portalmod.common.sorted.cube.glacier.SmallCube;
import net.portalmod.common.sorted.cube.glacier.BigCube;
import net.portalmod.common.sorted.cube.glacier.MediumCube;
import net.portalmod.common.sorted.cube.glacier.HugeCube;
import net.portalmod.common.sorted.cube.glacier.ResizeCube;
import net.portalmod.common.sorted.cube.glacier.QuarterCube;
import net.portalmod.common.sorted.cube.glacier.PointEightFiveCube;
import net.portalmod.common.sorted.cube.glacier.DirtyFireCube;
import net.portalmod.common.sorted.cube.glacier.DirtyActivatorCube;
import net.portalmod.common.sorted.cube.glacier.DirtyXokoCube;
import net.portalmod.common.sorted.cube.glacier.DirtySpaceCube;
import net.portalmod.common.sorted.cube.glacier.DirtyGoProCube;
import net.portalmod.common.sorted.cube.glacier.DirtyNullCube;
import net.portalmod.common.sorted.cube.glacier.DirtyIceCube;
import net.portalmod.common.sorted.cube.glacier.DirtyResizeCube;
import net.portalmod.common.sorted.cube.glacier.OnePointEightFiveCube;
import net.portalmod.common.sorted.cube.glacier.OldApertureIceCube;
import net.portalmod.common.sorted.cube.glacier.OldApertureFireCube;
import net.portalmod.common.sorted.cube.glacier.OldApertureActivatorCube;
import net.portalmod.common.sorted.cube.glacier.OldApertureSpaceCube;
import net.portalmod.common.sorted.cube.glacier.OldApertureResizeCube;
import net.portalmod.common.sorted.cube.glacier.OldApertureFizzleProofCube;
import net.portalmod.common.sorted.cube.glacier.HoppingCube;
import net.portalmod.common.sorted.cube.glacier.BunnyCube;
import net.portalmod.common.sorted.cube.glacier.*;

import net.portalmod.common.sorted.cube.glacier.DyeableCube;
import net.portalmod.common.sorted.cube.glacier.BatteryCube5;
import net.portalmod.common.sorted.cube.glacier.BatteryCube10;
import net.portalmod.common.sorted.cube.glacier.BatteryCube15;
import net.portalmod.common.sorted.cube.glacier.BatteryCube20;
import net.portalmod.common.sorted.cube.glacier.BatteryCube30;
import net.portalmod.common.sorted.cube.glacier.BatteryCube60;
import net.portalmod.common.sorted.cube.glacier.CopyCube5;
import net.portalmod.common.sorted.cube.glacier.CopyCube10;
import net.portalmod.common.sorted.cube.glacier.CopyCube15;
import net.portalmod.common.sorted.cube.glacier.CopyCube20;
import net.portalmod.common.sorted.cube.glacier.CopyCube30;
import net.portalmod.common.sorted.cube.glacier.PermanentCopyCube;
import net.portalmod.common.sorted.cube.glacier.RedirectionCube;
import net.portalmod.common.sorted.turret.glacier.GrindTurretEntity;
import net.portalmod.common.sorted.turret.glacier.IncendiaryTurretEntity;

public class EntityInit {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITIES, "glacier");

    public static final RegistryObject<EntityType<FizzleProofCube>> FIZZLE_PROOF_CUBE = ENTITIES.register(
            "fizzle_proof_cube",
            () -> EntityType.Builder.of(FizzleProofCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "fizzle_proof_cube").toString()));

    public static final RegistryObject<EntityType<DirtyFizzleProofCube>> DIRTY_FIZZLE_PROOF_CUBE = ENTITIES.register(
            "dirty_fizzle_proof_cube",
            () -> EntityType.Builder.of(DirtyFizzleProofCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "dirty_fizzle_proof_cube").toString()));

    public static final RegistryObject<EntityType<XokoCube>> XOKO_CUBE = ENTITIES.register(
            "xoko_cube",
            () -> EntityType.Builder.of(XokoCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "xoko_cube").toString()));

    public static final RegistryObject<EntityType<DirtyXokoCube>> DIRTY_XOKO_CUBE = ENTITIES.register(
            "dirty_xoko_cube",
            () -> EntityType.Builder.of(DirtyXokoCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "dirty_xoko_cube").toString()));


    public static final RegistryObject<EntityType<GoProCube>> GOPRO_CUBE = ENTITIES.register(
            "gopro_cube",
            () -> EntityType.Builder.of(GoProCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "gopro_cube").toString()));

    public static final RegistryObject<EntityType<DirtyGoProCube>> DIRTY_GOPRO_CUBE = ENTITIES.register(
            "dirty_gopro_cube",
            () -> EntityType.Builder.of(DirtyGoProCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "dirty_gopro_cube").toString()));

    public static final RegistryObject<EntityType<SpaceCube>> SPACE_CUBE = ENTITIES.register(
            "space_cube",
            () -> EntityType.Builder.of(SpaceCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "space_cube").toString()));

    public static final RegistryObject<EntityType<DirtySpaceCube>> DIRTY_SPACE_CUBE = ENTITIES.register(
            "dirty_space_cube",
            () -> EntityType.Builder.of(DirtySpaceCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "dirty_space_cube").toString()));


    public static final RegistryObject<EntityType<OrbitCube>> ORBIT_CUBE = ENTITIES.register(
            "orbit_cube",
            () -> EntityType.Builder.of(OrbitCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "orbit_cube").toString()));

    public static final RegistryObject<EntityType<ActivatorCube>> ACTIVATOR_CUBE = ENTITIES.register(
            "activator_cube",
            () -> EntityType.Builder.of(ActivatorCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "activator_cube").toString()));

    public static final RegistryObject<EntityType<DirtyActivatorCube>> DIRTY_ACTIVATOR_CUBE = ENTITIES.register(
            "dirty_activator_cube",
            () -> EntityType.Builder.of(DirtyActivatorCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "dirty_activator_cube").toString()));

    public static final RegistryObject<EntityType<FireCube>> FIRE_CUBE = ENTITIES.register(
            "fire_cube",
            () -> EntityType.Builder.of(FireCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "fire_cube").toString()));

    public static final RegistryObject<EntityType<DirtyFireCube>> DIRTY_FIRE_CUBE = ENTITIES.register(
            "dirty_fire_cube",
            () -> EntityType.Builder.of(DirtyFireCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "dirty_fire_cube").toString()));

    public static final RegistryObject<EntityType<IceCube>> ICE_CUBE = ENTITIES.register(
            "ice_cube",
            () -> EntityType.Builder.of(IceCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "ice_cube").toString()));

    public static final RegistryObject<EntityType<DirtyIceCube>> DIRTY_ICE_CUBE = ENTITIES.register(
            "dirty_ice_cube",
            () -> EntityType.Builder.of(DirtyIceCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "dirty_ice_cube").toString()));

    public static final RegistryObject<EntityType<WaterCube>> WATER_CUBE = ENTITIES.register(
            "water_cube",
            () -> EntityType.Builder.of(WaterCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "water_cube").toString()));

    public static final RegistryObject<EntityType<AscensionCube>> ASCENSION_CUBE = ENTITIES.register(
            "ascension_cube",
            () -> EntityType.Builder.of(AscensionCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "ascension_cube").toString()));

    public static final RegistryObject<EntityType<AirCube>> AIR_CUBE = ENTITIES.register(
            "air_cube",
            () -> EntityType.Builder.of(AirCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "air_cube").toString()));

    public static final RegistryObject<EntityType<BoulderCube>> BOULDER_CUBE = ENTITIES.register(
            "boulder_cube",
            () -> EntityType.Builder.of(BoulderCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "boulder_cube").toString()));

    public static final RegistryObject<EntityType<FizzleCube>> FIZZLE_CUBE = ENTITIES.register(
            "fizzle_cube",
            () -> EntityType.Builder.of(FizzleCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "fizzle_cube").toString()));

    public static final RegistryObject<EntityType<NullCube>> NULL_CUBE = ENTITIES.register(
            "null_cube",
            () -> EntityType.Builder.of(NullCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "null_cube").toString()));

    public static final RegistryObject<EntityType<DirtyNullCube>> DIRTY_NULL_CUBE = ENTITIES.register(
            "dirty_null_cube",
            () -> EntityType.Builder.of(DirtyNullCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "dirty_null_cube").toString()));


    public static final RegistryObject<EntityType<RedirectionCube>> REDIRECTION_CUBE = ENTITIES.register(
            "redirection_cube",
            () -> EntityType.Builder.of(RedirectionCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "redirection_cube").toString()));

    public static final RegistryObject<EntityType<ThermalHyperfluidRedirectionCube>> HYPERFLUID_REDIRECTION_CUBE = ENTITIES.register(
            "hyperfluid_redirection_cube",
            () -> EntityType.Builder.of(ThermalHyperfluidRedirectionCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "hyperfluid_redirection_cube").toString()));

    public static final RegistryObject<EntityType<SchrodingersCube>> SCHRODINGERS_CUBE = ENTITIES.register(
            "schrodingers_cube",
            () -> EntityType.Builder.of(SchrodingersCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "schrodingers_cube").toString()));

    public static final RegistryObject<EntityType<GlassCube>> GLASS_CUBE = ENTITIES.register(
            "glass_cube",
            () -> EntityType.Builder.of(GlassCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "glass_cube").toString()));


    public static final RegistryObject<EntityType<StainedGlassCube>> WHITE_STAINED_GLASS_CUBE = ENTITIES.register(
            "white_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.WHITE, ItemInit.WHITE_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "white_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> ORANGE_STAINED_GLASS_CUBE = ENTITIES.register(
            "orange_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.ORANGE, ItemInit.ORANGE_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "orange_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> MAGENTA_STAINED_GLASS_CUBE = ENTITIES.register(
            "magenta_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.MAGENTA, ItemInit.MAGENTA_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "magenta_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> LIGHT_BLUE_STAINED_GLASS_CUBE = ENTITIES.register(
            "light_blue_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.LIGHT_BLUE, ItemInit.LIGHT_BLUE_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "light_blue_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> YELLOW_STAINED_GLASS_CUBE = ENTITIES.register(
            "yellow_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.YELLOW, ItemInit.YELLOW_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "yellow_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> LIME_STAINED_GLASS_CUBE = ENTITIES.register(
            "lime_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.LIME, ItemInit.LIME_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "lime_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> PINK_STAINED_GLASS_CUBE = ENTITIES.register(
            "pink_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.PINK, ItemInit.PINK_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "pink_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> GRAY_STAINED_GLASS_CUBE = ENTITIES.register(
            "gray_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.GRAY, ItemInit.GRAY_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "gray_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> LIGHT_GRAY_STAINED_GLASS_CUBE = ENTITIES.register(
            "light_gray_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.LIGHT_GRAY, ItemInit.LIGHT_GRAY_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "light_gray_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> CYAN_STAINED_GLASS_CUBE = ENTITIES.register(
            "cyan_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.CYAN, ItemInit.CYAN_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "cyan_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> PURPLE_STAINED_GLASS_CUBE = ENTITIES.register(
            "purple_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.PURPLE, ItemInit.PURPLE_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "purple_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> BLUE_STAINED_GLASS_CUBE = ENTITIES.register(
            "blue_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.BLUE, ItemInit.BLUE_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "blue_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> BROWN_STAINED_GLASS_CUBE = ENTITIES.register(
            "brown_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.BROWN, ItemInit.BROWN_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "brown_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> GREEN_STAINED_GLASS_CUBE = ENTITIES.register(
            "green_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.GREEN, ItemInit.GREEN_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "green_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> RED_STAINED_GLASS_CUBE = ENTITIES.register(
            "red_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.RED, ItemInit.RED_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "red_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<StainedGlassCube>> BLACK_STAINED_GLASS_CUBE = ENTITIES.register(
            "black_stained_glass_cube",
            () -> EntityType.Builder.of((EntityType<StainedGlassCube> type, net.minecraft.world.World level) ->
                    new StainedGlassCube(type, level, DyeColor.BLACK, ItemInit.BLACK_STAINED_GLASS_CUBE), EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "black_stained_glass_cube").toString()));

    public static final RegistryObject<EntityType<ReflectiveGlassCube>> REFLECTIVE_GLASS_CUBE = ENTITIES.register(
            "reflective_glass_cube",
            () -> EntityType.Builder.of(ReflectiveGlassCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "reflective_glass_cube").toString()));

    public static final RegistryObject<EntityType<WireMeshCube>> WIRE_MESH_CUBE = ENTITIES.register(
            "wire_mesh_cube",
            () -> EntityType.Builder.of(WireMeshCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "wire_mesh_cube").toString()));

    public static final RegistryObject<EntityType<DirtyWireMeshCube>> DIRTY_WIRE_MESH_CUBE = ENTITIES.register(
            "dirty_wire_mesh_cube",
            () -> EntityType.Builder.of(DirtyWireMeshCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "dirty_wire_mesh_cube").toString()));

    public static final RegistryObject<EntityType<GravityChangingCube>> GRAVITY_CHANGING_CUBE = ENTITIES.register(
            "gravity_changing_cube",
            () -> EntityType.Builder.of(GravityChangingCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "gravity_changing_cube").toString()));

    public static final RegistryObject<EntityType<DirtyCube>> DIRTY_CUBE = ENTITIES.register(
            "dirty_cube",
            () -> EntityType.Builder.of(DirtyCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "dirty_cube").toString()));

    public static final RegistryObject<EntityType<DirtyCompanionCube>> DIRTY_COMPANION_CUBE = ENTITIES.register(
            "dirty_companion_cube",
            () -> EntityType.Builder.of(DirtyCompanionCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "dirty_companion_cube").toString()));


    public static final RegistryObject<EntityType<QuarterCube>> QUARTER_CUBE = ENTITIES.register(
            "quarter_cube",
            () -> EntityType.Builder.of(QuarterCube::new, EntityClassification.AMBIENT)
                    .sized(0.2f, 0.2f)
                    .build(new ResourceLocation("glacier", "quarter_cube").toString()));

    public static final RegistryObject<EntityType<PointEightFiveCube>> POINT_EIGHT_FIVE_CUBE = ENTITIES.register(
            "point_eight_five_cube",
            () -> EntityType.Builder.of(PointEightFiveCube::new, EntityClassification.AMBIENT)
                    .sized(0.68f, 0.68f)
                    .build(new ResourceLocation("glacier", "point_eight_five_cube").toString()));

    public static final RegistryObject<EntityType<OnePointEightFiveCube>> ONE_POINT_EIGHT_FIVE_CUBE = ENTITIES.register(
            "one_point_eight_five_cube",
            () -> EntityType.Builder.of(OnePointEightFiveCube::new, EntityClassification.AMBIENT)
                    .sized(1.48f, 1.48f)
                    .build(new ResourceLocation("glacier", "one_point_eight_five_cube").toString()));

    public static final RegistryObject<EntityType<SmallCube>> SMALL_CUBE = ENTITIES.register(
            "small_cube",
            () -> EntityType.Builder.of(SmallCube::new, EntityClassification.AMBIENT)
                    .sized(0.4f, 0.4f)
                    .build(new ResourceLocation("glacier", "small_cube").toString()));

    public static final RegistryObject<EntityType<BigCube>> BIG_CUBE = ENTITIES.register(
            "big_cube",
            () -> EntityType.Builder.of(BigCube::new, EntityClassification.AMBIENT)
                    .sized(1.6f, 1.6f)
                    .build(new ResourceLocation("glacier", "big_cube").toString()));

    public static final RegistryObject<EntityType<MediumCube>> MEDIUM_CUBE = ENTITIES.register(
            "medium_cube",
            () -> EntityType.Builder.of(MediumCube::new, EntityClassification.AMBIENT)
                    .sized(1.2f, 1.2f)
                    .build(new ResourceLocation("glacier", "medium_cube").toString()));

    public static final RegistryObject<EntityType<HugeCube>> HUGE_CUBE = ENTITIES.register(
            "huge_cube",
            () -> EntityType.Builder.of(HugeCube::new, EntityClassification.AMBIENT)
                    .sized(2.4f, 2.4f)
                    .build(new ResourceLocation("glacier", "huge_cube").toString()));

    public static final RegistryObject<EntityType<ResizeCube>> RESIZE_CUBE = ENTITIES.register(
            "resize_cube",
            () -> EntityType.Builder.of(ResizeCube::new, EntityClassification.AMBIENT)
                    .sized(0.8f, 0.8f)
                    .build(new ResourceLocation("glacier", "resize_cube").toString()));

    public static final RegistryObject<EntityType<DirtyResizeCube>> DIRTY_RESIZE_CUBE = ENTITIES.register(
            "dirty_resize_cube",
            () -> EntityType.Builder.of(DirtyResizeCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "dirty_resize_cube").toString()));

    public static final RegistryObject<EntityType<HoppingCube>> HOPPING_CUBE = ENTITIES.register(
            "hopping_cube",
            () -> EntityType.Builder.of(HoppingCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "hopping_cube").toString()));

    public static final RegistryObject<EntityType<BunnyCube>> BUNNY_CUBE = ENTITIES.register(
            "bunny_cube",
            () -> EntityType.Builder.of(BunnyCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "bunny_cube").toString()));

    public static final RegistryObject<EntityType<AmaBunnyCube>> SILLY_BUNNY_CUBE = ENTITIES.register(
            "silly_bunny_cube",
            () -> EntityType.Builder.of(AmaBunnyCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "silly_bunny_cube").toString()));

    public static final RegistryObject<EntityType<OldApertureFizzleProofCube>> OLD_APERTURE_FIZZLE_PROOF_CUBE = ENTITIES.register(
            "old_aperture_fizzle_proof_cube",
            () -> EntityType.Builder.of(OldApertureFizzleProofCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "old_aperture_fizzle_proof_cube").toString()));

    public static final RegistryObject<EntityType<ClassicCube>> OLD_APERTURE_CUBE = ENTITIES.register(
            "classic_cube",
            () -> EntityType.Builder.of(ClassicCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "classic_cube").toString()));

    public static final RegistryObject<EntityType<ClassicCompanionCube>> OLD_APERTURE_COMPANION_CUBE = ENTITIES.register(
            "classic_companion_cube",
            () -> EntityType.Builder.of(ClassicCompanionCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "classic_companion_cube").toString()));

    public static final RegistryObject<EntityType<ClassicDirtyCube>> OLD_APERTURE_DIRTY_CUBE = ENTITIES.register(
            "classic_dirty_cube",
            () -> EntityType.Builder.of(ClassicDirtyCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "classic_dirty_cube").toString()));

    public static final RegistryObject<EntityType<ClassicDirtyCompanionCube>> OLD_APERTURE_DIRTY_COMPANION_CUBE = ENTITIES.register(
            "classic_dirty_companion_cube",
            () -> EntityType.Builder.of(ClassicDirtyCompanionCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "classic_dirty_companion_cube").toString()));

    public static final RegistryObject<EntityType<EvilCompanionCube>> EVIL_COMPANION_CUBE = ENTITIES.register(
            "evil_companion_cube",
            () -> EntityType.Builder.of(EvilCompanionCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "evil_companion_cube").toString()));

    public static final RegistryObject<EntityType<OldApertureSpaceCube>> OLD_APERTURE_SPACE_CUBE = ENTITIES.register(
            "old_aperture_space_cube",
            () -> EntityType.Builder.of(OldApertureSpaceCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "old_aperture_space_cube").toString()));

    public static final RegistryObject<EntityType<OldApertureResizeCube>> OLD_APERTURE_RESIZE_CUBE = ENTITIES.register(
            "old_aperture_resize_cube",
            () -> EntityType.Builder.of(OldApertureResizeCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "old_aperture_resize_cube").toString()));

    public static final RegistryObject<EntityType<OldApertureActivatorCube>> OLD_APERTURE_ACTIVATOR_CUBE = ENTITIES.register(
            "old_aperture_activator_cube",
            () -> EntityType.Builder.of(OldApertureActivatorCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "old_aperture_activator_cube").toString()));

    public static final RegistryObject<EntityType<OldApertureFireCube>> OLD_APERTURE_FIRE_CUBE = ENTITIES.register(
            "old_aperture_fire_cube",
            () -> EntityType.Builder.of(OldApertureFireCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "old_aperture_fire_cube").toString()));

    public static final RegistryObject<EntityType<OldApertureIceCube>> OLD_APERTURE_ICE_CUBE = ENTITIES.register(
            "old_aperture_ice_cube",
            () -> EntityType.Builder.of(OldApertureIceCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "old_aperture_ice_cube").toString()));

    private EntityInit() {}

    public static final RegistryObject<EntityType<GrindTurretEntity>> GRIND_TURRET = ENTITIES.register(
            "grind_turret",
            () -> EntityType.Builder.<GrindTurretEntity>of(GrindTurretEntity::new, EntityClassification.CREATURE)
                    .build(new ResourceLocation("glacier", "grind_turret").toString()));

    public static final RegistryObject<EntityType<IncendiaryTurretEntity>> INCENDIARY_TURRET = ENTITIES.register(
            "incendiary_turret",
            () -> EntityType.Builder.<IncendiaryTurretEntity>of(IncendiaryTurretEntity::new, EntityClassification.CREATURE)
                    .sized(0.9F, 1.05F)
                    .build(new ResourceLocation("glacier", "incendiary_turret").toString()));

    public static final RegistryObject<EntityType<CopyCube>> COPY_CUBE = ENTITIES.register(
            "copy_cube",
            () -> EntityType.Builder.of(CopyCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "copy_cube").toString()));

    public static final RegistryObject<EntityType<KlekCube>> KLEK_CUBE = ENTITIES.register(
            "klek_cube",
            () -> EntityType.Builder.of(KlekCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "klek_cube").toString()));

    public static final RegistryObject<EntityType<BatteryCube>> BATTERY_CUBE = ENTITIES.register(
            "battery_cube",
            () -> EntityType.Builder.of(BatteryCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "battery_cube").toString()));

    public static final RegistryObject<EntityType<CopyCube5>> COPY_CUBE_5S = ENTITIES.register(
            "copy_cube_5s",
            () -> EntityType.Builder.of(CopyCube5::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "copy_cube_5s").toString()));

    public static final RegistryObject<EntityType<CopyCube10>> COPY_CUBE_10S = ENTITIES.register(
            "copy_cube_10s",
            () -> EntityType.Builder.of(CopyCube10::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "copy_cube_10s").toString()));

    public static final RegistryObject<EntityType<CopyCube15>> COPY_CUBE_15S = ENTITIES.register(
            "copy_cube_15s",
            () -> EntityType.Builder.of(CopyCube15::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "copy_cube_15s").toString()));

    public static final RegistryObject<EntityType<CopyCube20>> COPY_CUBE_20S = ENTITIES.register(
            "copy_cube_20s",
            () -> EntityType.Builder.of(CopyCube20::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "copy_cube_20s").toString()));

    public static final RegistryObject<EntityType<CopyCube30>> COPY_CUBE_30S = ENTITIES.register(
            "copy_cube_30s",
            () -> EntityType.Builder.of(CopyCube30::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "copy_cube_30s").toString()));

    public static final RegistryObject<EntityType<PermanentCopyCube>> PERMANENT_COPY_CUBE = ENTITIES.register(
            "permanent_copy_cube",
            () -> EntityType.Builder.of(PermanentCopyCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "permanent_copy_cube").toString()));


    public static final RegistryObject<EntityType<BatteryCube5>> BATTERY_CUBE_5S = ENTITIES.register(
            "battery_cube_5s",
            () -> EntityType.Builder.of(BatteryCube5::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "battery_cube_5s").toString()));

    public static final RegistryObject<EntityType<BatteryCube10>> BATTERY_CUBE_10S = ENTITIES.register(
            "battery_cube_10s",
            () -> EntityType.Builder.of(BatteryCube10::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "battery_cube_10s").toString()));

    public static final RegistryObject<EntityType<BatteryCube15>> BATTERY_CUBE_15S = ENTITIES.register(
            "battery_cube_15s",
            () -> EntityType.Builder.of(BatteryCube15::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "battery_cube_15s").toString()));

    public static final RegistryObject<EntityType<BatteryCube20>> BATTERY_CUBE_20S = ENTITIES.register(
            "battery_cube_20s",
            () -> EntityType.Builder.of(BatteryCube20::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "battery_cube_20s").toString()));

    public static final RegistryObject<EntityType<BatteryCube30>> BATTERY_CUBE_30S = ENTITIES.register(
            "battery_cube_30s",
            () -> EntityType.Builder.of(BatteryCube30::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "battery_cube_30s").toString()));

    public static final RegistryObject<EntityType<BatteryCube60>> BATTERY_CUBE_60S = ENTITIES.register(
            "battery_cube_60s",
            () -> EntityType.Builder.of(BatteryCube60::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "battery_cube_60s").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> WHITE_CUBE = ENTITIES.register(
            "white_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "white_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> ORANGE_CUBE = ENTITIES.register(
            "orange_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "orange_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> MAGENTA_CUBE = ENTITIES.register(
            "magenta_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "magenta_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> LIGHT_BLUE_CUBE = ENTITIES.register(
            "light_blue_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "light_blue_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> YELLOW_CUBE = ENTITIES.register(
            "yellow_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "yellow_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> LIME_CUBE = ENTITIES.register(
            "lime_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "lime_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> PINK_CUBE = ENTITIES.register(
            "pink_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "pink_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> GRAY_CUBE = ENTITIES.register(
            "gray_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "gray_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> LIGHT_GRAY_CUBE = ENTITIES.register(
            "light_gray_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "light_gray_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> CYAN_CUBE = ENTITIES.register(
            "cyan_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "cyan_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> PURPLE_CUBE = ENTITIES.register(
            "purple_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "purple_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> BLUE_CUBE = ENTITIES.register(
            "blue_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "blue_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> BROWN_CUBE = ENTITIES.register(
            "brown_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "brown_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> GREEN_CUBE = ENTITIES.register(
            "green_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "green_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> RED_CUBE = ENTITIES.register(
            "red_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "red_cube").toString()));

    public static final RegistryObject<EntityType<DyeableCube>> BLACK_CUBE = ENTITIES.register(
            "black_cube",
            () -> EntityType.Builder.of(DyeableCube::new, EntityClassification.AMBIENT)
                    .sized(.8f, .8f)
                    .build(new ResourceLocation("glacier", "black_cube").toString()));

}
