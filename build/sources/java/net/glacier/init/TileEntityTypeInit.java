package net.glacier.init;

import net.minecraft.tileentity.TileEntityType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.portalmod.common.sorted.mss.MoralitySensorEmitterTileEntity;
import net.portalmod.common.sorted.fizzleproofcubefizzler.FizzleProofCubeFizzlerEmitterTileEntity;
import net.portalmod.common.sorted.darkfizzler.DarkFizzlerEmitterTileEntity;
import net.portalmod.common.sorted.lightdisruptionfield.LightDisruptionFieldEmitterTileEntity;
import net.portalmod.common.sorted.refractivesmokescreenfield.RefractiveSmokescreenFieldEmitterTileEntity;
import net.portalmod.common.sorted.compressedsmokefield.CompressedSmokeFieldEmitterTileEntity;
import net.portalmod.common.sorted.forcedeflectionfield.ForceDeflectionFieldEmitterTileEntity;
import net.portalmod.common.sorted.matterinquisitionfield.MatterInquisitionFieldEmitterTileEntity;
import net.portalmod.common.sorted.physicsrepulsionfield.PhysicsRepulsionFieldEmitterTileEntity;
import net.portalmod.common.sorted.closedsolidfield.ClosedSolidFieldEmitterTileEntity;
import net.portalmod.common.sorted.laserfield.LaserFieldEmitterTileEntity;
import net.glacier.common.sorted.laser.LaserTileEntity;
import net.glacier.common.sorted.laser.LaserEmitterTileEntity;
import net.glacier.common.sorted.laser.LaserCatcherTileEntity;
import net.glacier.common.sorted.laser.LaserRelayTileEntity;
import net.glacier.common.sorted.battery.BatteryChargerTileEntity;
import net.glacier.common.sorted.button.CubeSpecificSuperButtonTileEntity;
import net.glacier.common.sorted.sendificator.SendificatorTileEntity;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneTileEntity;
import net.portalmod.common.sorted.deathfizzler.DeathFizzlerEmitterTileEntity;
import net.portalmod.common.sorted.copycube.CopyCubeResetEmitterTileEntity;

import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterTileEntity;
import net.portalmod.common.sorted.lettering.LetteringTileEntity;
import net.portalmod.common.sorted.lettering.LetteringHostTileEntity;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerEmitterTileEntity;

public class TileEntityTypeInit {

    public static final DeferredRegister<TileEntityType<?>> TILE_ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.TILE_ENTITIES, "glacier");

    public static final RegistryObject<TileEntityType<ClipbrushZoneTileEntity>> CLIPBRUSH_ZONE =
            TILE_ENTITY_TYPES.register("clipbrush_zone",
                    () -> TileEntityType.Builder.of(
                            ClipbrushZoneTileEntity::new,
                            BlockInit.CLIPBRUSH_ZONE.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<BatteryChargerTileEntity>> BATTERY_CHARGER =
            TILE_ENTITY_TYPES.register("battery_charger",
                    () -> TileEntityType.Builder.of(
                            BatteryChargerTileEntity::new,
                            BlockInit.BATTERY_CHARGER.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<SendificatorTileEntity>> SENDIFICATOR =
            TILE_ENTITY_TYPES.register("sendificator",
                    () -> TileEntityType.Builder.of(
                            SendificatorTileEntity::new,
                            BlockInit.SENDIFICATOR.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<CubeSpecificSuperButtonTileEntity>> CUBE_SPECIFIC_SUPER_BUTTON =
            TILE_ENTITY_TYPES.register("cube_specific_super_button",
                    () -> TileEntityType.Builder.of(
                            CubeSpecificSuperButtonTileEntity::new,
                            BlockInit.CUBE_SPECIFIC_SUPER_BUTTON.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<CombinationFizzlerEmitterTileEntity>> COMBINATION_FIZZLER_EMITTER =
            TILE_ENTITY_TYPES.register("combination_fizzler_emitter",
                    () -> TileEntityType.Builder.of(
                            CombinationFizzlerEmitterTileEntity::new,
                            BlockInit.COMBINATION_FIZZLER_EMITTER.get())
                            .build(null));





    public static final RegistryObject<TileEntityType<MoralitySensorEmitterTileEntity>> MORALITY_SENSOR_EMITTER =
            TILE_ENTITY_TYPES.register("mortality_sensitive_sensor_emitter",
                    () -> TileEntityType.Builder.of(
                            MoralitySensorEmitterTileEntity::new,
                            BlockInit.MORALITY_SENSOR_EMITTER.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<FizzleProofCubeFizzlerEmitterTileEntity>> FIZZLE_PROOF_CUBE_FIZZLER_EMITTER =
            TILE_ENTITY_TYPES.register("fizzle_proof_cube_fizzler_emitter",
                    () -> TileEntityType.Builder.of(
                            FizzleProofCubeFizzlerEmitterTileEntity::new,
                            BlockInit.FIZZLE_PROOF_CUBE_FIZZLER_EMITTER.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<DarkFizzlerEmitterTileEntity>> DARK_FIZZLER_EMITTER =
            TILE_ENTITY_TYPES.register("dark_fizzler_emitter",
                    () -> TileEntityType.Builder.of(
                            DarkFizzlerEmitterTileEntity::new,
                            BlockInit.DARK_FIZZLER_EMITTER.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<LightDisruptionFieldEmitterTileEntity>> LIGHT_DISRUPTION_FIELD_EMITTER =
            TILE_ENTITY_TYPES.register("light_disruption_field_emitter",
                    () -> TileEntityType.Builder.of(
                            LightDisruptionFieldEmitterTileEntity::new,
                            BlockInit.LIGHT_DISRUPTION_FIELD_EMITTER.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<RefractiveSmokescreenFieldEmitterTileEntity>> REFRACTIVE_SMOKESCREEN_FIELD_EMITTER =
            TILE_ENTITY_TYPES.register("refractive_smokescreen_field_emitter",
                    () -> TileEntityType.Builder.of(
                            RefractiveSmokescreenFieldEmitterTileEntity::new,
                            BlockInit.REFRACTIVE_SMOKESCREEN_FIELD_EMITTER.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<CompressedSmokeFieldEmitterTileEntity>> COMPRESSED_SMOKE_FIELD_EMITTER =
            TILE_ENTITY_TYPES.register("compressed_smoke_field_emitter",
                    () -> TileEntityType.Builder.of(
                            CompressedSmokeFieldEmitterTileEntity::new,
                            BlockInit.COMPRESSED_SMOKE_FIELD_EMITTER.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<ForceDeflectionFieldEmitterTileEntity>> FORCE_DEFLECTION_FIELD_EMITTER =
            TILE_ENTITY_TYPES.register("force_deflection_field_emitter",
                    () -> TileEntityType.Builder.of(
                            ForceDeflectionFieldEmitterTileEntity::new,
                            BlockInit.FORCE_DEFLECTION_FIELD_EMITTER.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<MatterInquisitionFieldEmitterTileEntity>> MATTER_INQUISITION_FIELD_EMITTER =
            TILE_ENTITY_TYPES.register("matter_inquisition_field_emitter",
                    () -> TileEntityType.Builder.of(
                            MatterInquisitionFieldEmitterTileEntity::new,
                            BlockInit.MATTER_INQUISITION_FIELD_EMITTER.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<PhysicsRepulsionFieldEmitterTileEntity>> PHYSICS_REPULSION_FIELD_EMITTER =
            TILE_ENTITY_TYPES.register("physics_repulsion_field_emitter",
                    () -> TileEntityType.Builder.of(
                            PhysicsRepulsionFieldEmitterTileEntity::new,
                            BlockInit.PHYSICS_REPULSION_FIELD_EMITTER.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<ClosedSolidFieldEmitterTileEntity>> CLOSED_SOLID_FIELD_EMITTER =
            TILE_ENTITY_TYPES.register("closed_solid_field_emitter",
                    () -> TileEntityType.Builder.of(
                            ClosedSolidFieldEmitterTileEntity::new,
                            BlockInit.CLOSED_SOLID_FIELD_EMITTER.get())
                            .build(null));



    public static final RegistryObject<TileEntityType<DeathFizzlerEmitterTileEntity>> DEATH_FIZZLER_EMITTER =
            TILE_ENTITY_TYPES.register("death_fizzler_emitter",
                    () -> TileEntityType.Builder.of(
                            DeathFizzlerEmitterTileEntity::new,
                            BlockInit.DEATH_FIZZLER_EMITTER.get())
                            .build(null));




    public static final RegistryObject<TileEntityType<LaserTileEntity>> LASER =
            TILE_ENTITY_TYPES.register("laser",
                    () -> TileEntityType.Builder.of(
                            LaserTileEntity::new,
                            BlockInit.LASER.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<LaserEmitterTileEntity>> LASER_EMITTER =
            TILE_ENTITY_TYPES.register("laser_emitter",
                    () -> TileEntityType.Builder.of(
                            LaserEmitterTileEntity::new,
                            BlockInit.getAllLaserEmitterBlocksForTileEntity())
                            .build(null));

    public static final RegistryObject<TileEntityType<LaserCatcherTileEntity>> LASER_CATCHER =
            TILE_ENTITY_TYPES.register("laser_catcher",
                    () -> TileEntityType.Builder.of(
                            LaserCatcherTileEntity::new,
                            BlockInit.getAllLaserCatcherBlocksForTileEntity())
                            .build(null));

    public static final RegistryObject<TileEntityType<LaserRelayTileEntity>> LASER_RELAY =
            TILE_ENTITY_TYPES.register("laser_relay",
                    () -> TileEntityType.Builder.of(
                            LaserRelayTileEntity::new,
                            BlockInit.getAllLaserRelayBlocksForTileEntity())
                            .build(null));

    public static final RegistryObject<TileEntityType<LaserFieldEmitterTileEntity>> LASER_FIELD_EMITTER =
            TILE_ENTITY_TYPES.register("laser_field_emitter",
                    () -> TileEntityType.Builder.of(
                            LaserFieldEmitterTileEntity::new,
                            BlockInit.LASER_FIELD_EMITTER.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<CopyCubeResetEmitterTileEntity>> COPY_CUBE_RESET_EMITTER =
            TILE_ENTITY_TYPES.register("copy_cube_reset_emitter",
                    () -> TileEntityType.Builder.of(
                            CopyCubeResetEmitterTileEntity::new,
                            BlockInit.COPY_CUBE_RESET_EMITTER.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<DyeableFizzlerEmitterTileEntity>> DYEABLE_FIZZLER_EMITTER =
            TILE_ENTITY_TYPES.register("dyeable_fizzler_emitter",
                    () -> TileEntityType.Builder.of(
                            DyeableFizzlerEmitterTileEntity::new,
                            BlockInit.WHITE_FIZZLER_EMITTER.get(),
                            BlockInit.ORANGE_FIZZLER_EMITTER.get(),
                            BlockInit.MAGENTA_FIZZLER_EMITTER.get(),
                            BlockInit.LIGHT_BLUE_FIZZLER_EMITTER.get(),
                            BlockInit.YELLOW_FIZZLER_EMITTER.get(),
                            BlockInit.LIME_FIZZLER_EMITTER.get(),
                            BlockInit.PINK_FIZZLER_EMITTER.get(),
                            BlockInit.GRAY_FIZZLER_EMITTER.get(),
                            BlockInit.LIGHT_GRAY_FIZZLER_EMITTER.get(),
                            BlockInit.CYAN_FIZZLER_EMITTER.get(),
                            BlockInit.PURPLE_FIZZLER_EMITTER.get(),
                            BlockInit.BLUE_FIZZLER_EMITTER.get(),
                            BlockInit.BROWN_FIZZLER_EMITTER.get(),
                            BlockInit.GREEN_FIZZLER_EMITTER.get(),
                            BlockInit.RED_FIZZLER_EMITTER.get(),
                            BlockInit.BLACK_FIZZLER_EMITTER.get())
                            .build(null));


    public static final RegistryObject<TileEntityType<LetteringTileEntity>> LETTERING =
            TILE_ENTITY_TYPES.register("lettering",
                    () -> TileEntityType.Builder.of(
                            LetteringTileEntity::new,
                            BlockInit.LETTERING_A.get(),
                            BlockInit.LETTERING_B.get(),
                            BlockInit.LETTERING_C.get(),
                            BlockInit.LETTERING_D.get(),
                            BlockInit.LETTERING_E.get(),
                            BlockInit.LETTERING_F.get(),
                            BlockInit.LETTERING_G.get(),
                            BlockInit.LETTERING_H.get(),
                            BlockInit.LETTERING_I.get(),
                            BlockInit.LETTERING_J.get(),
                            BlockInit.LETTERING_K.get(),
                            BlockInit.LETTERING_L.get(),
                            BlockInit.LETTERING_M.get(),
                            BlockInit.LETTERING_N.get(),
                            BlockInit.LETTERING_O.get(),
                            BlockInit.LETTERING_P.get(),
                            BlockInit.LETTERING_Q.get(),
                            BlockInit.LETTERING_R.get(),
                            BlockInit.LETTERING_S.get(),
                            BlockInit.LETTERING_T.get(),
                            BlockInit.LETTERING_U.get(),
                            BlockInit.LETTERING_V.get(),
                            BlockInit.LETTERING_W.get(),
                            BlockInit.LETTERING_X.get(),
                            BlockInit.LETTERING_Y.get(),
                            BlockInit.LETTERING_Z.get(),
                            BlockInit.LETTERING_0.get(),
                            BlockInit.LETTERING_1.get(),
                            BlockInit.LETTERING_2.get(),
                            BlockInit.LETTERING_3.get(),
                            BlockInit.LETTERING_4.get(),
                            BlockInit.LETTERING_5.get(),
                            BlockInit.LETTERING_6.get(),
                            BlockInit.LETTERING_7.get(),
                            BlockInit.LETTERING_8.get(),
                            BlockInit.LETTERING_9.get())
                            .build(null));

    public static final RegistryObject<TileEntityType<LetteringHostTileEntity>> LETTERING_HOST = TILE_ENTITY_TYPES.register("lettering_host",
            () -> TileEntityType.Builder.of(LetteringHostTileEntity::new, BlockInit.LETTERING_HOST.get()).build(null));

}
