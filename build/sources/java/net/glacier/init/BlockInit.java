package net.glacier.init;

import net.glacier.Glacier;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.GlassBlock;
import net.minecraft.block.PaneBlock;
import net.portalmod.common.sorted.copycube.CopyCubeResetEmitterBlock;
import net.portalmod.common.sorted.copycube.CopyCubeResetFieldBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.material.MaterialColor;
import net.minecraft.item.DyeColor;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.portalmod.common.sorted.mss.MoralitySensorEmitterBlock;
import net.portalmod.common.sorted.mss.MoralitySensorFieldBlock;
import net.portalmod.common.sorted.fizzleproofcubefizzler.FizzleProofCubeFizzlerFieldBlock;
import net.portalmod.common.sorted.fizzleproofcubefizzler.FizzleProofCubeFizzlerEmitterBlock;
import net.portalmod.common.sorted.compressedsmokefield.CompressedSmokeFieldEmitterBlock;
import net.portalmod.common.sorted.compressedsmokefield.CompressedSmokeFieldFieldBlock;
import net.portalmod.common.sorted.forcedeflectionfield.ForceDeflectionFieldEmitterBlock;
import net.portalmod.common.sorted.forcedeflectionfield.ForceDeflectionFieldFieldBlock;
import net.portalmod.common.sorted.matterinquisitionfield.MatterInquisitionFieldEmitterBlock;
import net.portalmod.common.sorted.matterinquisitionfield.MatterInquisitionFieldFieldBlock;
import net.portalmod.common.sorted.physicsrepulsionfield.PhysicsRepulsionFieldEmitterBlock;
import net.portalmod.common.sorted.physicsrepulsionfield.PhysicsRepulsionFieldFieldBlock;
import net.portalmod.common.sorted.closedsolidfield.ClosedSolidFieldEmitterBlock;
import net.portalmod.common.sorted.closedsolidfield.ClosedSolidFieldFieldBlock;
import net.portalmod.common.sorted.laserfield.LaserFieldFieldBlock;
import net.portalmod.common.sorted.laserfield.LaserFieldEmitterBlock;
import net.glacier.common.sorted.laser.LaserBlock;
import net.glacier.common.sorted.laser.LaserEmitterBlock;
import net.glacier.common.sorted.laser.LaserCatcherBlock;
import net.glacier.common.sorted.laser.LaserRelayBlock;
import net.glacier.common.sorted.laser.LoweredLaserCatcherBlock;
import net.glacier.common.sorted.laser.LoweredWallLaserCatcherBlock;
import net.glacier.common.sorted.laser.WallLaserEmitterBlock;
import net.glacier.common.sorted.laser.WallLaserCatcherBlock;
import net.glacier.common.sorted.laser.ThermalHyperfluidLaserEmitterBlock;
import net.glacier.common.sorted.laser.ThermalHyperfluidLaserCatcherBlock;
import net.glacier.common.sorted.laser.ThermalHyperfluidLaserRelayBlock;
import net.glacier.common.sorted.laser.ThermalHyperfluidWallLaserEmitterBlock;
import net.glacier.common.sorted.laser.ThermalHyperfluidLoweredLaserCatcherBlock;
import net.glacier.common.sorted.laser.ThermalHyperfluidWallLaserCatcherBlock;
import net.glacier.common.sorted.laser.ThermalHyperfluidLoweredWallLaserCatcherBlock;
import net.glacier.common.sorted.gel.AdhesionGelBlock;
import net.glacier.common.sorted.gel.CohesionGelBlock;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneBlock;
import net.glacier.common.sorted.gel.ReflectionGelBlock;
import net.glacier.common.sorted.battery.BatteryChargerBlock;
import net.glacier.common.sorted.button.CubeSpecificSuperButtonBlock;
import net.glacier.common.sorted.button.CubeSuperButtonBlock;
import net.glacier.common.sorted.sendificator.SendificatorBlock;
import net.portalmod.common.sorted.deathfizzler.DeathFizzlerFieldBlock;
import net.portalmod.common.sorted.darkfizzler.DarkFizzlerEmitterBlock;
import net.portalmod.common.sorted.darkfizzler.DarkFizzlerFieldBlock;
import net.portalmod.common.sorted.lightdisruptionfield.LightDisruptionFieldEmitterBlock;
import net.portalmod.common.sorted.lightdisruptionfield.LightDisruptionFieldFieldBlock;
import net.portalmod.common.sorted.refractivesmokescreenfield.RefractiveSmokescreenFieldEmitterBlock;
import net.portalmod.common.sorted.refractivesmokescreenfield.RefractiveSmokescreenFieldFieldBlock;
import net.portalmod.common.sorted.deathfizzler.DeathFizzlerEmitterBlock;

import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerEmitterBlock;

import net.portalmod.common.sorted.dyeablefizzler.DyeableFizzlerFieldBlock;
import net.portalmod.common.sorted.lettering.LetteringBlock;
import net.portalmod.common.sorted.lettering.LetteringHostBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerEmitterBlock;
import net.portalmod.common.sorted.combinationfizzler.CombinationFizzlerFieldBlock;
import net.portalmod.common.sorted.secondaryinputindicator.SecondaryInputIndicatorBlock;
import net.portalmod.common.sorted.secondaryinputindicator.DualInputIndicatorBlock;
import net.portalmod.common.sorted.secondaryinputindicator.LinkageIndicatorBlock;
import net.portalmod.common.sorted.secondaryinputindicator.LinkedSecondaryInputIndicatorBlock;
import net.portalmod.common.sorted.secondaryinputindicator.LinkedDualInputIndicatorBlock;
import net.portalmod.core.init.SoundTypeInit;
import net.portalmod.core.init.SoundInit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class BlockInit {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, "glacier");





    public static final RegistryObject<Block> CLIPBRUSH_ZONE = BLOCKS.register(
            "clipbrush_zone",
            () -> new ClipbrushZoneBlock(
                    AbstractBlock.Properties.copy(Blocks.COBBLESTONE_SLAB)
                            .lightLevel(state -> 0)));

    public static final RegistryObject<Block> ADHESION_GEL = BLOCKS.register(
            "adhesion_gel",
            () -> new AdhesionGelBlock(
                    AbstractBlock.Properties.of(net.portalmod.core.init.BlockInit.TESTING_ELEMENT, MaterialColor.COLOR_PURPLE)
                            .sound(SoundTypeInit.GEL)
                            .noOcclusion()
                            .noCollission()
                            .strength(-1)));

    public static final RegistryObject<Block> COHESION_GEL = BLOCKS.register(
            "cohesion_gel",
            () -> new CohesionGelBlock(
                    AbstractBlock.Properties.of(net.portalmod.core.init.BlockInit.TESTING_ELEMENT, MaterialColor.COLOR_YELLOW)
                            .sound(new SoundTypeInit.Entry(1.0F, 1.0F,
                                    () -> SoundInit.GEL_BREAK.get(),
                                    () -> SoundInit.GEL_STEP.get(),
                                    () -> SoundInit.GEL_PLACE.get(),
                                    () -> SoundInit.GEL_STEP.get(),
                                    () -> SoundInit.GEL_STEP.get()))
                            .noOcclusion()
                            .noCollission()
                            .strength(-1)));

    public static final RegistryObject<Block> REFLECTION_GEL = BLOCKS.register(
            "reflection_gel",
            () -> new ReflectionGelBlock(
                    AbstractBlock.Properties.of(net.portalmod.core.init.BlockInit.TESTING_ELEMENT, MaterialColor.COLOR_GRAY)
                            .sound(SoundTypeInit.GEL)
                            .noOcclusion()
                            .noCollission()
                            .strength(-1)));

    public static final RegistryObject<Block> BATTERY_CHARGER = BLOCKS.register(
            "battery_charger",
            () -> new BatteryChargerBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_GRAY)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(BatteryChargerBlock.POWERED) ? 9 : 0)));

    public static final RegistryObject<Block> SENDIFICATOR = BLOCKS.register(
            "sendificator",
            () -> new SendificatorBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_GRAY)
                            .noOcclusion()));

    public static final RegistryObject<Block> CUBE_SUPER_BUTTON = BLOCKS.register(
            "cube_super_button",
            () -> new CubeSuperButtonBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_RED)
                            .noOcclusion()));

    public static final RegistryObject<Block> CUBE_SPECIFIC_SUPER_BUTTON = BLOCKS.register(
            "cube_specific_super_button",
            () -> new CubeSpecificSuperButtonBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_RED)
                            .noOcclusion()));

    public static final RegistryObject<Block> REFLECTIVE_GLASS = BLOCKS.register(
            "reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> WHITE_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "white_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> ORANGE_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "orange_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> MAGENTA_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "magenta_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> LIGHT_BLUE_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "light_blue_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> YELLOW_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "yellow_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> LIME_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "lime_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> PINK_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "pink_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> GRAY_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "gray_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> LIGHT_GRAY_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "light_gray_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> CYAN_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "cyan_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> PURPLE_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "purple_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> BLUE_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "blue_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> BROWN_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "brown_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> GREEN_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "green_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> RED_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "red_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));

    public static final RegistryObject<Block> BLACK_STAINED_REFLECTIVE_GLASS = BLOCKS.register(
            "black_stained_reflective_glass",
            () -> new GlassBlock(AbstractBlock.Properties.copy(Blocks.GLASS)));


    public static final RegistryObject<Block> REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> WHITE_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "white_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> ORANGE_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "orange_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> MAGENTA_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "magenta_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> LIGHT_BLUE_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "light_blue_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> YELLOW_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "yellow_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> LIME_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "lime_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> PINK_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "pink_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> GRAY_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "gray_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> LIGHT_GRAY_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "light_gray_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> CYAN_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "cyan_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> PURPLE_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "purple_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> BLUE_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "blue_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> BROWN_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "brown_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> GREEN_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "green_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> RED_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "red_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> BLACK_STAINED_REFLECTIVE_GLASS_PANE = BLOCKS.register(
            "black_stained_reflective_glass_pane",
            () -> new PaneBlock(AbstractBlock.Properties.copy(Blocks.GLASS_PANE)));

    public static final RegistryObject<Block> LINKAGE_INDICATOR = BLOCKS.register(
            "linkage_indicator",
            () -> new LinkageIndicatorBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLUE)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LinkageIndicatorBlock.ACTIVATED) ? 8 : 0)));

    public static final RegistryObject<Block> DUAL_INPUT_INDICATOR = BLOCKS.register(
            "dual_input_indicator",
            () -> new DualInputIndicatorBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLUE)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DualInputIndicatorBlock.ACTIVATED) ? 8 : 0)));

    public static final RegistryObject<Block> SECONDARY_INPUT_INDICATOR = BLOCKS.register(
            "secondary_input_indicator",
            () -> new SecondaryInputIndicatorBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLUE)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(SecondaryInputIndicatorBlock.ACTIVATED) ? 8 : 0)));

    public static final RegistryObject<Block> LINKED_SECONDARY_INPUT_INDICATOR = BLOCKS.register(
            "linked_secondary_input_indicator",
            () -> new LinkedSecondaryInputIndicatorBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLUE)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LinkedSecondaryInputIndicatorBlock.ACTIVATED) ? 8 : 0)));

    public static final RegistryObject<Block> LINKED_DUAL_INPUT_INDICATOR = BLOCKS.register(
            "linked_dual_input_indicator",
            () -> new LinkedDualInputIndicatorBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLUE)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LinkedDualInputIndicatorBlock.ACTIVATED) ? 8 : 0)));

    public static final RegistryObject<Block> COMBINATION_FIZZLER_EMITTER = BLOCKS.register(
            "combination_fizzler_emitter",
            () -> new CombinationFizzlerEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(CombinationFizzlerEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> COMBINATION_FIZZLER_FIELD = BLOCKS.register(
            "combination_fizzler_field",
            () -> new CombinationFizzlerFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));










    public static final RegistryObject<Block> MORALITY_SENSOR_EMITTER = BLOCKS.register(
            "mortality_sensitive_sensor_emitter",
            () -> new MoralitySensorEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(MoralitySensorEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> MORALITY_SENSOR_FIELD = BLOCKS.register(
            "morality_sensitivity_sensor_field",
            () -> new MoralitySensorFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));

    public static final RegistryObject<Block> FIZZLE_PROOF_CUBE_FIZZLER_EMITTER = BLOCKS.register(
            "fizzle_proof_cube_fizzler_emitter",
            () -> new FizzleProofCubeFizzlerEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(FizzleProofCubeFizzlerEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> FIZZLE_PROOF_CUBE_FIZZLER_FIELD = BLOCKS.register(
            "fizzle_proof_cube_fizzler_field",
            () -> new FizzleProofCubeFizzlerFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));

    public static final RegistryObject<Block> DARK_FIZZLER_EMITTER = BLOCKS.register(
            "dark_fizzler_emitter",
            () -> new DarkFizzlerEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DarkFizzlerEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> DARK_FIZZLER_FIELD = BLOCKS.register(
            "dark_fizzler_field",
            () -> new DarkFizzlerFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));

    public static final RegistryObject<Block> LIGHT_DISRUPTION_FIELD_EMITTER = BLOCKS.register(
            "light_disruption_field_emitter",
            () -> new LightDisruptionFieldEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LightDisruptionFieldEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> LIGHT_DISRUPTION_FIELD_FIELD = BLOCKS.register(
            "light_disruption_field_field",
            () -> new LightDisruptionFieldFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));

    public static final RegistryObject<Block> REFRACTIVE_SMOKESCREEN_FIELD_EMITTER = BLOCKS.register(
            "refractive_smokescreen_field_emitter",
            () -> new RefractiveSmokescreenFieldEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(RefractiveSmokescreenFieldEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> REFRACTIVE_SMOKESCREEN_FIELD_FIELD = BLOCKS.register(
            "refractive_smokescreen_field_field",
            () -> new RefractiveSmokescreenFieldFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));

    public static final RegistryObject<Block> COMPRESSED_SMOKE_FIELD_EMITTER = BLOCKS.register(
            "compressed_smoke_field_emitter",
            () -> new CompressedSmokeFieldEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(CompressedSmokeFieldEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> COMPRESSED_SMOKE_FIELD_FIELD = BLOCKS.register(
            "compressed_smoke_field_field",
            () -> new CompressedSmokeFieldFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));

    public static final RegistryObject<Block> FORCE_DEFLECTION_FIELD_EMITTER = BLOCKS.register(
            "force_deflection_field_emitter",
            () -> new ForceDeflectionFieldEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(ForceDeflectionFieldEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> FORCE_DEFLECTION_FIELD_FIELD = BLOCKS.register(
            "force_deflection_field_field",
            () -> new ForceDeflectionFieldFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));

    public static final RegistryObject<Block> MATTER_INQUISITION_FIELD_EMITTER = BLOCKS.register(
            "matter_inquisition_field_emitter",
            () -> new MatterInquisitionFieldEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(MatterInquisitionFieldEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> MATTER_INQUISITION_FIELD_FIELD = BLOCKS.register(
            "matter_inquisition_field_field",
            () -> new MatterInquisitionFieldFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));

    public static final RegistryObject<Block> PHYSICS_REPULSION_FIELD_EMITTER = BLOCKS.register(
            "physics_repulsion_field_emitter",
            () -> new PhysicsRepulsionFieldEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(PhysicsRepulsionFieldEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> PHYSICS_REPULSION_FIELD_FIELD = BLOCKS.register(
            "physics_repulsion_field_field",
            () -> new PhysicsRepulsionFieldFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));

    public static final RegistryObject<Block> CLOSED_SOLID_FIELD_EMITTER = BLOCKS.register(
            "closed_solid_field_emitter",
            () -> new ClosedSolidFieldEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(ClosedSolidFieldEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> CLOSED_SOLID_FIELD_FIELD = BLOCKS.register(
            "closed_solid_field_field",
            () -> new ClosedSolidFieldFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));



    public static final RegistryObject<Block> DEATH_FIZZLER_EMITTER = BLOCKS.register(
            "death_fizzler_emitter",
            () -> new DeathFizzlerEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DeathFizzlerEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> DEATH_FIZZLER_FIELD = BLOCKS.register(
            "death_fizzler_field",
            () -> new DeathFizzlerFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));





    public static final RegistryObject<Block> LASER = BLOCKS.register(
            "laser",
            () -> new LaserBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 15)));

    public static final RegistryObject<Block> LASER_EMITTER = BLOCKS.register(
            "laser_emitter",
            () -> new LaserEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserEmitterBlock.POWERED) ? 12 : 0)));

    public static final RegistryObject<Block> LASER_EMITTER_LOWERED = BLOCKS.register(
            "laser_emitter_lowered",
            () -> new LaserEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserEmitterBlock.POWERED) ? 12 : 0)));

    public static final RegistryObject<Block> LASER_CATCHER = BLOCKS.register(
            "laser_catcher",
            () -> new LaserCatcherBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserCatcherBlock.ENABLED) ? 12 : 0)));

    public static final RegistryObject<Block> LASER_CATCHER_LOWERED = BLOCKS.register(
            "laser_catcher_lowered",
            () -> new LoweredLaserCatcherBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserCatcherBlock.ENABLED) ? 12 : 0)));

    public static final RegistryObject<Block> WALL_LASER_EMITTER = BLOCKS.register(
            "wall_laser_emitter",
            () -> new WallLaserEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserEmitterBlock.POWERED) ? 12 : 0)));

    public static final RegistryObject<Block> WALL_LASER_EMITTER_LOWERED = BLOCKS.register(
            "wall_laser_emitter_lowered",
            () -> new WallLaserEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserEmitterBlock.POWERED) ? 12 : 0)));

    public static final RegistryObject<Block> WALL_LASER_CATCHER = BLOCKS.register(
            "wall_laser_catcher",
            () -> new WallLaserCatcherBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserCatcherBlock.ENABLED) ? 12 : 0)));

    public static final RegistryObject<Block> WALL_LASER_CATCHER_LOWERED = BLOCKS.register(
            "wall_laser_catcher_lowered",
            () -> new LoweredWallLaserCatcherBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserCatcherBlock.ENABLED) ? 12 : 0)));

    public static final RegistryObject<Block> HYPERFLUID_LASER_EMITTER = BLOCKS.register(
            "hyperfluid_laser_emitter",
            () -> new ThermalHyperfluidLaserEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserEmitterBlock.POWERED) ? 12 : 0)));

    public static final RegistryObject<Block> HYPERFLUID_LASER_EMITTER_LOWERED = BLOCKS.register(
            "hyperfluid_laser_emitter_lowered",
            () -> new ThermalHyperfluidLaserEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserEmitterBlock.POWERED) ? 12 : 0)));

    public static final RegistryObject<Block> HYPERFLUID_WALL_LASER_EMITTER = BLOCKS.register(
            "hyperfluid_wall_laser_emitter",
            () -> new ThermalHyperfluidWallLaserEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserEmitterBlock.POWERED) ? 12 : 0)));

    public static final RegistryObject<Block> HYPERFLUID_WALL_LASER_EMITTER_LOWERED = BLOCKS.register(
            "hyperfluid_wall_laser_emitter_lowered",
            () -> new ThermalHyperfluidWallLaserEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserEmitterBlock.POWERED) ? 12 : 0)));

    public static final RegistryObject<Block> HYPERFLUID_LASER_CATCHER = BLOCKS.register(
            "hyperfluid_laser_catcher",
            () -> new ThermalHyperfluidLaserCatcherBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserCatcherBlock.ENABLED) ? 12 : 0)));

    public static final RegistryObject<Block> HYPERFLUID_LASER_CATCHER_LOWERED = BLOCKS.register(
            "hyperfluid_laser_catcher_lowered",
            () -> new ThermalHyperfluidLoweredLaserCatcherBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserCatcherBlock.ENABLED) ? 12 : 0)));

    public static final RegistryObject<Block> HYPERFLUID_LASER_RELAY = BLOCKS.register(
            "hyperfluid_laser_relay",
            () -> new ThermalHyperfluidLaserRelayBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserRelayBlock.ENABLED) ? 12 : 0)));

    public static final RegistryObject<Block> HYPERFLUID_WALL_LASER_CATCHER = BLOCKS.register(
            "hyperfluid_wall_laser_catcher",
            () -> new ThermalHyperfluidWallLaserCatcherBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserCatcherBlock.ENABLED) ? 12 : 0)));

    public static final RegistryObject<Block> HYPERFLUID_WALL_LASER_CATCHER_LOWERED = BLOCKS.register(
            "hyperfluid_wall_laser_catcher_lowered",
            () -> new ThermalHyperfluidLoweredWallLaserCatcherBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserCatcherBlock.ENABLED) ? 12 : 0)));

    public static final RegistryObject<Block> LASER_RELAY = BLOCKS.register(
            "laser_relay",
            () -> new LaserRelayBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            /* Do NOT call noOcclusion() here. */
                            /* The Java-rendered relay should not behave like a solid cube for lighting. */
                        .noOcclusion()
                        .lightLevel(state -> state.getValue(LaserRelayBlock.ENABLED) ? 12 : 0)));

    public static final RegistryObject<Block> LASER_FIELD_EMITTER = BLOCKS.register(
            "laser_field_emitter",
            () -> new LaserFieldEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(LaserFieldEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> LASER_FIELD_FIELD = BLOCKS.register(
            "laser_field_field",
            () -> new LaserFieldFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));


    public static final RegistryObject<Block> WHITE_FIZZLER_FIELD = BLOCKS.register(
            "white_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("white",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> WHITE_FIZZLER_EMITTER = BLOCKS.register(
            "white_fizzler",
            () -> new DyeableFizzlerEmitterBlock("white",
                    () -> WHITE_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> ORANGE_FIZZLER_FIELD = BLOCKS.register(
            "orange_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("orange",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> ORANGE_FIZZLER_EMITTER = BLOCKS.register(
            "orange_fizzler",
            () -> new DyeableFizzlerEmitterBlock("orange",
                    () -> ORANGE_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> MAGENTA_FIZZLER_FIELD = BLOCKS.register(
            "magenta_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("magenta",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> MAGENTA_FIZZLER_EMITTER = BLOCKS.register(
            "magenta_fizzler",
            () -> new DyeableFizzlerEmitterBlock("magenta",
                    () -> MAGENTA_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> LIGHT_BLUE_FIZZLER_FIELD = BLOCKS.register(
            "light_blue_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("light_blue",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> LIGHT_BLUE_FIZZLER_EMITTER = BLOCKS.register(
            "light_blue_fizzler",
            () -> new DyeableFizzlerEmitterBlock("light_blue",
                    () -> LIGHT_BLUE_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> YELLOW_FIZZLER_FIELD = BLOCKS.register(
            "yellow_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("yellow",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> YELLOW_FIZZLER_EMITTER = BLOCKS.register(
            "yellow_fizzler",
            () -> new DyeableFizzlerEmitterBlock("yellow",
                    () -> YELLOW_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> LIME_FIZZLER_FIELD = BLOCKS.register(
            "lime_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("lime",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> LIME_FIZZLER_EMITTER = BLOCKS.register(
            "lime_fizzler",
            () -> new DyeableFizzlerEmitterBlock("lime",
                    () -> LIME_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> PINK_FIZZLER_FIELD = BLOCKS.register(
            "pink_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("pink",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> PINK_FIZZLER_EMITTER = BLOCKS.register(
            "pink_fizzler",
            () -> new DyeableFizzlerEmitterBlock("pink",
                    () -> PINK_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> GRAY_FIZZLER_FIELD = BLOCKS.register(
            "gray_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("gray",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> GRAY_FIZZLER_EMITTER = BLOCKS.register(
            "gray_fizzler",
            () -> new DyeableFizzlerEmitterBlock("gray",
                    () -> GRAY_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> LIGHT_GRAY_FIZZLER_FIELD = BLOCKS.register(
            "light_gray_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("light_gray",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> LIGHT_GRAY_FIZZLER_EMITTER = BLOCKS.register(
            "light_gray_fizzler",
            () -> new DyeableFizzlerEmitterBlock("light_gray",
                    () -> LIGHT_GRAY_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> CYAN_FIZZLER_FIELD = BLOCKS.register(
            "cyan_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("cyan",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> CYAN_FIZZLER_EMITTER = BLOCKS.register(
            "cyan_fizzler",
            () -> new DyeableFizzlerEmitterBlock("cyan",
                    () -> CYAN_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> PURPLE_FIZZLER_FIELD = BLOCKS.register(
            "purple_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("purple",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> PURPLE_FIZZLER_EMITTER = BLOCKS.register(
            "purple_fizzler",
            () -> new DyeableFizzlerEmitterBlock("purple",
                    () -> PURPLE_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> BLUE_FIZZLER_FIELD = BLOCKS.register(
            "blue_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("blue",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> BLUE_FIZZLER_EMITTER = BLOCKS.register(
            "blue_fizzler",
            () -> new DyeableFizzlerEmitterBlock("blue",
                    () -> BLUE_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> BROWN_FIZZLER_FIELD = BLOCKS.register(
            "brown_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("brown",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> BROWN_FIZZLER_EMITTER = BLOCKS.register(
            "brown_fizzler",
            () -> new DyeableFizzlerEmitterBlock("brown",
                    () -> BROWN_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> GREEN_FIZZLER_FIELD = BLOCKS.register(
            "green_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("green",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> GREEN_FIZZLER_EMITTER = BLOCKS.register(
            "green_fizzler",
            () -> new DyeableFizzlerEmitterBlock("green",
                    () -> GREEN_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> RED_FIZZLER_FIELD = BLOCKS.register(
            "red_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("red",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> RED_FIZZLER_EMITTER = BLOCKS.register(
            "red_fizzler",
            () -> new DyeableFizzlerEmitterBlock("red",
                    () -> RED_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> BLACK_FIZZLER_FIELD = BLOCKS.register(
            "black_fizzler_field",
            () -> new DyeableFizzlerFieldBlock("black",
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 8)));

    public static final RegistryObject<Block> BLACK_FIZZLER_EMITTER = BLOCKS.register(
            "black_fizzler",
            () -> new DyeableFizzlerEmitterBlock("black",
                    () -> BLACK_FIZZLER_FIELD.get(),
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(DyeableFizzlerEmitterBlock.ACTIVE) ? 8 : 0)));

    public static final RegistryObject<Block> COPY_CUBE_RESET_EMITTER = BLOCKS.register(
            "copy_cube_reset_emitter",
            () -> new CopyCubeResetEmitterBlock(
                    net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                            .noOcclusion()
                            .lightLevel(state -> state.getValue(CopyCubeResetEmitterBlock.ACTIVE) ? 10 : 0)));

    public static final RegistryObject<Block> COPY_CUBE_RESET_FIELD = BLOCKS.register(
            "copy_cube_reset_field",
            () -> new CopyCubeResetFieldBlock(
                    AbstractBlock.Properties.copy(Blocks.AIR)
                            .noOcclusion()
                            .strength(-1.0F, 3600000.0F)
                            .noDrops()
                            .lightLevel(state -> 10)));


        public static final RegistryObject<Block> LETTERING_HOST = BLOCKS.register("lettering_host",
            () -> new LetteringHostBlock(AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)));
    // Glacier lettering blocks: current letters, lowercase letters, numbers, then symbols/pixels.
    public static final RegistryObject<Block> LETTERING_A = BLOCKS.register(
            "lettering_a",
            () -> new LetteringBlock("a", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_B = BLOCKS.register(
            "lettering_b",
            () -> new LetteringBlock("b", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_C = BLOCKS.register(
            "lettering_c",
            () -> new LetteringBlock("c", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_D = BLOCKS.register(
            "lettering_d",
            () -> new LetteringBlock("d", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_E = BLOCKS.register(
            "lettering_e",
            () -> new LetteringBlock("e", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_F = BLOCKS.register(
            "lettering_f",
            () -> new LetteringBlock("f", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_G = BLOCKS.register(
            "lettering_g",
            () -> new LetteringBlock("g", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_H = BLOCKS.register(
            "lettering_h",
            () -> new LetteringBlock("h", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_I = BLOCKS.register(
            "lettering_i",
            () -> new LetteringBlock("i", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_J = BLOCKS.register(
            "lettering_j",
            () -> new LetteringBlock("j", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_K = BLOCKS.register(
            "lettering_k",
            () -> new LetteringBlock("k", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_L = BLOCKS.register(
            "lettering_l",
            () -> new LetteringBlock("l", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_M = BLOCKS.register(
            "lettering_m",
            () -> new LetteringBlock("m", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_N = BLOCKS.register(
            "lettering_n",
            () -> new LetteringBlock("n", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_O = BLOCKS.register(
            "lettering_o",
            () -> new LetteringBlock("o", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_P = BLOCKS.register(
            "lettering_p",
            () -> new LetteringBlock("p", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_Q = BLOCKS.register(
            "lettering_q",
            () -> new LetteringBlock("q", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_R = BLOCKS.register(
            "lettering_r",
            () -> new LetteringBlock("r", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_S = BLOCKS.register(
            "lettering_s",
            () -> new LetteringBlock("s", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_T = BLOCKS.register(
            "lettering_t",
            () -> new LetteringBlock("t", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_U = BLOCKS.register(
            "lettering_u",
            () -> new LetteringBlock("u", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_V = BLOCKS.register(
            "lettering_v",
            () -> new LetteringBlock("v", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_W = BLOCKS.register(
            "lettering_w",
            () -> new LetteringBlock("w", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_X = BLOCKS.register(
            "lettering_x",
            () -> new LetteringBlock("x", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_Y = BLOCKS.register(
            "lettering_y",
            () -> new LetteringBlock("y", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_Z = BLOCKS.register(
            "lettering_z",
            () -> new LetteringBlock("z", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_A = BLOCKS.register(
            "lettering_lowercase_a",
            () -> new LetteringBlock("lowercase_a", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_B = BLOCKS.register(
            "lettering_lowercase_b",
            () -> new LetteringBlock("lowercase_b", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_C = BLOCKS.register(
            "lettering_lowercase_c",
            () -> new LetteringBlock("lowercase_c", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_D = BLOCKS.register(
            "lettering_lowercase_d",
            () -> new LetteringBlock("lowercase_d", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_E = BLOCKS.register(
            "lettering_lowercase_e",
            () -> new LetteringBlock("lowercase_e", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_F = BLOCKS.register(
            "lettering_lowercase_f",
            () -> new LetteringBlock("lowercase_f", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_G = BLOCKS.register(
            "lettering_lowercase_g",
            () -> new LetteringBlock("lowercase_g", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_H = BLOCKS.register(
            "lettering_lowercase_h",
            () -> new LetteringBlock("lowercase_h", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_I = BLOCKS.register(
            "lettering_lowercase_i",
            () -> new LetteringBlock("lowercase_i", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_J = BLOCKS.register(
            "lettering_lowercase_j",
            () -> new LetteringBlock("lowercase_j", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_K = BLOCKS.register(
            "lettering_lowercase_k",
            () -> new LetteringBlock("lowercase_k", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_L = BLOCKS.register(
            "lettering_lowercase_l",
            () -> new LetteringBlock("lowercase_l", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_M = BLOCKS.register(
            "lettering_lowercase_m",
            () -> new LetteringBlock("lowercase_m", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_N = BLOCKS.register(
            "lettering_lowercase_n",
            () -> new LetteringBlock("lowercase_n", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_O = BLOCKS.register(
            "lettering_lowercase_o",
            () -> new LetteringBlock("lowercase_o", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_P = BLOCKS.register(
            "lettering_lowercase_p",
            () -> new LetteringBlock("lowercase_p", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_Q = BLOCKS.register(
            "lettering_lowercase_q",
            () -> new LetteringBlock("lowercase_q", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_R = BLOCKS.register(
            "lettering_lowercase_r",
            () -> new LetteringBlock("lowercase_r", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_S = BLOCKS.register(
            "lettering_lowercase_s",
            () -> new LetteringBlock("lowercase_s", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_T = BLOCKS.register(
            "lettering_lowercase_t",
            () -> new LetteringBlock("lowercase_t", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_U = BLOCKS.register(
            "lettering_lowercase_u",
            () -> new LetteringBlock("lowercase_u", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_V = BLOCKS.register(
            "lettering_lowercase_v",
            () -> new LetteringBlock("lowercase_v", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_W = BLOCKS.register(
            "lettering_lowercase_w",
            () -> new LetteringBlock("lowercase_w", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_X = BLOCKS.register(
            "lettering_lowercase_x",
            () -> new LetteringBlock("lowercase_x", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_Y = BLOCKS.register(
            "lettering_lowercase_y",
            () -> new LetteringBlock("lowercase_y", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LOWERCASE_Z = BLOCKS.register(
            "lettering_lowercase_z",
            () -> new LetteringBlock("lowercase_z", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_0 = BLOCKS.register(
            "lettering_0",
            () -> new LetteringBlock("0", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_1 = BLOCKS.register(
            "lettering_1",
            () -> new LetteringBlock("1", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_2 = BLOCKS.register(
            "lettering_2",
            () -> new LetteringBlock("2", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_3 = BLOCKS.register(
            "lettering_3",
            () -> new LetteringBlock("3", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_4 = BLOCKS.register(
            "lettering_4",
            () -> new LetteringBlock("4", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_5 = BLOCKS.register(
            "lettering_5",
            () -> new LetteringBlock("5", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_6 = BLOCKS.register(
            "lettering_6",
            () -> new LetteringBlock("6", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_7 = BLOCKS.register(
            "lettering_7",
            () -> new LetteringBlock("7", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_8 = BLOCKS.register(
            "lettering_8",
            () -> new LetteringBlock("8", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_9 = BLOCKS.register(
            "lettering_9",
            () -> new LetteringBlock("9", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_EXCLAMATION = BLOCKS.register(
            "lettering_exclamation",
            () -> new LetteringBlock("exclamation", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_QUESTION = BLOCKS.register(
            "lettering_question",
            () -> new LetteringBlock("question", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_FULL_STOP = BLOCKS.register(
            "lettering_full_stop",
            () -> new LetteringBlock("full_stop", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_COMMA = BLOCKS.register(
            "lettering_comma",
            () -> new LetteringBlock("comma", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_ADDITION = BLOCKS.register(
            "lettering_addition",
            () -> new LetteringBlock("addition", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_SUBTRACT = BLOCKS.register(
            "lettering_subtract",
            () -> new LetteringBlock("subtract", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_EQUAL = BLOCKS.register(
            "lettering_equal",
            () -> new LetteringBlock("equal", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_UNDERSCORE = BLOCKS.register(
            "lettering_underscore",
            () -> new LetteringBlock("underscore", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_MIDDLESCORE = BLOCKS.register(
            "lettering_middlescore",
            () -> new LetteringBlock("middlescore", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_UPPERSCORE = BLOCKS.register(
            "lettering_upperscore",
            () -> new LetteringBlock("upperscore", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_HASHTAG = BLOCKS.register(
            "lettering_hashtag",
            () -> new LetteringBlock("hashtag", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LEFT_BRACKET = BLOCKS.register(
            "lettering_left_bracket",
            () -> new LetteringBlock("left_bracket", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_RIGHT_BRACKET = BLOCKS.register(
            "lettering_right_bracket",
            () -> new LetteringBlock("right_bracket", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));


    public static final RegistryObject<Block> LETTERING_LEFT_PARANTHESIS = BLOCKS.register(
            "lettering_left_paranthesis",
            () -> new LetteringBlock("left_paranthesis", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_RIGHT_PARANTHESIS = BLOCKS.register(
            "lettering_right_paranthesis",
            () -> new LetteringBlock("right_paranthesis", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LESS_THAN = BLOCKS.register(
            "lettering_less_than",
            () -> new LetteringBlock("less_than", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_GREATER_THAN = BLOCKS.register(
            "lettering_greater_than",
            () -> new LetteringBlock("greater_than", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_BAR = BLOCKS.register(
            "lettering_bar",
            () -> new LetteringBlock("bar", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_COLON = BLOCKS.register(
            "lettering_colon",
            () -> new LetteringBlock("colon", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_SEMICOLON = BLOCKS.register(
            "lettering_semicolon",
            () -> new LetteringBlock("semicolon", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_SLASH = BLOCKS.register(
            "lettering_slash",
            () -> new LetteringBlock("slash", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_BACKWARD_SLASH = BLOCKS.register(
            "lettering_backward_slash",
            () -> new LetteringBlock("backward_slash", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_LEFT_BRACE = BLOCKS.register(
            "lettering_left_brace",
            () -> new LetteringBlock("left_brace", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_RIGHT_BRACE = BLOCKS.register(
            "lettering_right_brace",
            () -> new LetteringBlock("right_brace", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_APOSTROPHE = BLOCKS.register(
            "lettering_apostrophe",
            () -> new LetteringBlock("apostrophe", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_QUOTATION = BLOCKS.register(
            "lettering_quotation",
            () -> new LetteringBlock("quotation", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_PIXEL = BLOCKS.register(
            "lettering_pixel",
            () -> new LetteringBlock("pixel", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_BRIGHTER_PIXEL = BLOCKS.register(
            "lettering_brighter_pixel",
            () -> new LetteringBlock("brighter_pixel", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));

    public static final RegistryObject<Block> LETTERING_DARKER_PIXEL = BLOCKS.register(
            "lettering_darker_pixel",
            () -> new LetteringBlock("darker_pixel", AbstractBlock.Properties.copy(Blocks.LADDER)
                    .noOcclusion()
                    .strength(0.2F)
                    .lightLevel(state -> state.getBlock() instanceof LetteringBlock ? 0 : 0)));


    // Glacier lettering blocks: current letters, lowercase letters, numbers, then symbols/pixels.
    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    





    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    


    public static final DyeColor[] DYED_LASER_DYE_ORDER = new DyeColor[] {
            DyeColor.WHITE, DyeColor.ORANGE, DyeColor.MAGENTA, DyeColor.LIGHT_BLUE,
            DyeColor.YELLOW, DyeColor.LIME, DyeColor.PINK, DyeColor.GRAY,
            DyeColor.LIGHT_GRAY, DyeColor.CYAN, DyeColor.PURPLE, DyeColor.BLUE,
            DyeColor.BROWN, DyeColor.GREEN, DyeColor.RED, DyeColor.BLACK
    };

    public static final Map<DyeColor, RegistryObject<Block>> DYED_LASER_EMITTERS =
            registerDyedLaserFamily("laser_emitter", () -> new LaserEmitterBlock(laserEmitterProperties()));
    public static final Map<DyeColor, RegistryObject<Block>> DYED_LASER_EMITTERS_LOWERED =
            registerDyedLaserFamily("laser_emitter_lowered", () -> new LaserEmitterBlock(laserEmitterProperties()));
    public static final Map<DyeColor, RegistryObject<Block>> DYED_LASER_CATCHERS =
            registerDyedLaserFamily("laser_catcher", () -> new LaserCatcherBlock(laserCatcherProperties()));
    public static final Map<DyeColor, RegistryObject<Block>> DYED_LASER_CATCHERS_LOWERED =
            registerDyedLaserFamily("laser_catcher_lowered", () -> new LoweredLaserCatcherBlock(laserCatcherProperties()));
    public static final Map<DyeColor, RegistryObject<Block>> DYED_LASER_RELAYS =
            registerDyedLaserFamily("laser_relay", () -> new LaserRelayBlock(laserRelayProperties()));
    public static final Map<DyeColor, RegistryObject<Block>> DYED_WALL_LASER_EMITTERS =
            registerDyedLaserFamily("wall_laser_emitter", () -> new WallLaserEmitterBlock(laserEmitterProperties()));
    public static final Map<DyeColor, RegistryObject<Block>> DYED_WALL_LASER_EMITTERS_LOWERED =
            registerDyedLaserFamily("wall_laser_emitter_lowered", () -> new WallLaserEmitterBlock(laserEmitterProperties()));
    public static final Map<DyeColor, RegistryObject<Block>> DYED_WALL_LASER_CATCHERS =
            registerDyedLaserFamily("wall_laser_catcher", () -> new WallLaserCatcherBlock(laserCatcherProperties()));
    public static final Map<DyeColor, RegistryObject<Block>> DYED_WALL_LASER_CATCHERS_LOWERED =
            registerDyedLaserFamily("wall_laser_catcher_lowered", () -> new LoweredWallLaserCatcherBlock(laserCatcherProperties()));

    private static Map<DyeColor, RegistryObject<Block>> registerDyedLaserFamily(String suffix, Supplier<Block> supplier) {
        Map<DyeColor, RegistryObject<Block>> map = new LinkedHashMap<>();
        for (DyeColor color : DYED_LASER_DYE_ORDER) {
            map.put(color, BLOCKS.register(color.getName() + "_" + suffix, supplier));
        }
        return Collections.unmodifiableMap(map);
    }

    private static AbstractBlock.Properties laserEmitterProperties() {
        return net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                .noOcclusion()
                .lightLevel(state -> state.getValue(LaserEmitterBlock.POWERED) ? 12 : 0);
    }

    private static AbstractBlock.Properties laserCatcherProperties() {
        return net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                .noOcclusion()
                .lightLevel(state -> state.getValue(LaserCatcherBlock.ENABLED) ? 12 : 0);
    }

    private static AbstractBlock.Properties laserRelayProperties() {
        return net.portalmod.core.init.BlockInit.stoneCopy(MaterialColor.COLOR_BLACK)
                .noOcclusion()
                .lightLevel(state -> state.getValue(LaserRelayBlock.ENABLED) ? 12 : 0);
    }

    public static List<RegistryObject<Block>> getDyedLaserBlocksInTabOrder() {
        List<RegistryObject<Block>> blocks = new ArrayList<>();
        appendDyedLaserFamily(blocks, DYED_LASER_EMITTERS);
        appendDyedLaserFamily(blocks, DYED_LASER_EMITTERS_LOWERED);
        appendDyedLaserFamily(blocks, DYED_LASER_CATCHERS);
        appendDyedLaserFamily(blocks, DYED_LASER_CATCHERS_LOWERED);
        appendDyedLaserFamily(blocks, DYED_LASER_RELAYS);
        appendDyedLaserFamily(blocks, DYED_WALL_LASER_EMITTERS);
        appendDyedLaserFamily(blocks, DYED_WALL_LASER_EMITTERS_LOWERED);
        appendDyedLaserFamily(blocks, DYED_WALL_LASER_CATCHERS);
        appendDyedLaserFamily(blocks, DYED_WALL_LASER_CATCHERS_LOWERED);
        return blocks;
    }

    public static List<RegistryObject<Block>> getDyedLaserEmitterBlocks() {
        List<RegistryObject<Block>> blocks = new ArrayList<>();
        appendDyedLaserFamily(blocks, DYED_LASER_EMITTERS);
        appendDyedLaserFamily(blocks, DYED_LASER_EMITTERS_LOWERED);
        appendDyedLaserFamily(blocks, DYED_WALL_LASER_EMITTERS);
        appendDyedLaserFamily(blocks, DYED_WALL_LASER_EMITTERS_LOWERED);
        return blocks;
    }

    public static List<RegistryObject<Block>> getDyedLaserCatcherBlocks() {
        List<RegistryObject<Block>> blocks = new ArrayList<>();
        appendDyedLaserFamily(blocks, DYED_LASER_CATCHERS);
        appendDyedLaserFamily(blocks, DYED_LASER_CATCHERS_LOWERED);
        appendDyedLaserFamily(blocks, DYED_WALL_LASER_CATCHERS);
        appendDyedLaserFamily(blocks, DYED_WALL_LASER_CATCHERS_LOWERED);
        return blocks;
    }

    public static List<RegistryObject<Block>> getDyedLaserRelayBlocks() {
        List<RegistryObject<Block>> blocks = new ArrayList<>();
        appendDyedLaserFamily(blocks, DYED_LASER_RELAYS);
        return blocks;
    }

    public static Block[] getAllLaserEmitterBlocksForTileEntity() {
        List<Block> blocks = new ArrayList<>();
        blocks.add(LASER_EMITTER.get());
        blocks.add(LASER_EMITTER_LOWERED.get());
        blocks.add(HYPERFLUID_LASER_EMITTER.get());
        blocks.add(HYPERFLUID_LASER_EMITTER_LOWERED.get());
        blocks.add(HYPERFLUID_WALL_LASER_EMITTER.get());
        blocks.add(HYPERFLUID_WALL_LASER_EMITTER_LOWERED.get());
        blocks.add(WALL_LASER_EMITTER.get());
        blocks.add(WALL_LASER_EMITTER_LOWERED.get());
        addBlocks(blocks, getDyedLaserEmitterBlocks());
        return blocks.toArray(new Block[0]);
    }

    public static Block[] getAllLaserCatcherBlocksForTileEntity() {
        List<Block> blocks = new ArrayList<>();
        blocks.add(LASER_CATCHER.get());
        blocks.add(LASER_CATCHER_LOWERED.get());
        blocks.add(HYPERFLUID_LASER_CATCHER.get());
        blocks.add(HYPERFLUID_LASER_CATCHER_LOWERED.get());
        blocks.add(HYPERFLUID_WALL_LASER_CATCHER.get());
        blocks.add(HYPERFLUID_WALL_LASER_CATCHER_LOWERED.get());
        blocks.add(WALL_LASER_CATCHER.get());
        blocks.add(WALL_LASER_CATCHER_LOWERED.get());
        addBlocks(blocks, getDyedLaserCatcherBlocks());
        return blocks.toArray(new Block[0]);
    }

    public static Block[] getAllLaserRelayBlocksForTileEntity() {
        List<Block> blocks = new ArrayList<>();
        blocks.add(LASER_RELAY.get());
        blocks.add(HYPERFLUID_LASER_RELAY.get());
        addBlocks(blocks, getDyedLaserRelayBlocks());
        return blocks.toArray(new Block[0]);
    }

    private static void appendDyedLaserFamily(List<RegistryObject<Block>> blocks, Map<DyeColor, RegistryObject<Block>> family) {
        for (DyeColor color : DYED_LASER_DYE_ORDER) {
            blocks.add(family.get(color));
        }
    }

    private static void addBlocks(List<Block> target, List<RegistryObject<Block>> source) {
        for (RegistryObject<Block> object : source) {
            target.add(object.get());
        }
    }

}
