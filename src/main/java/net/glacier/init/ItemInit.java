package net.glacier.init;

import net.glacier.GlacierTab;
import net.glacier.item.FizzleProofCubeItem;
import net.glacier.item.DirtyFizzleProofCubeItem;
import net.glacier.item.DyeableStarterBlockItem;
import net.glacier.item.GlacierCubeItem;
import net.glacier.item.BatteryCubeItem;
import net.glacier.item.TimedCubeItem;
import net.glacier.item.AdhesionGelContainerItem;
import net.glacier.item.CohesionGelContainerItem;
import net.glacier.item.GlacierSpawnEggItem;
import net.glacier.item.LaserCatcherBlockItem;
import net.glacier.item.LaserEmitterBlockItem;
import net.glacier.item.LaserRelayBlockItem;
import net.glacier.item.ReflectionGelContainerItem;
import net.glacier.item.WallLaserEmitterBlockItem;
import net.glacier.item.WallLaserCatcherBlockItem;
import net.glacier.item.IcePickItem;
import net.glacier.item.HammerItem;
import net.glacier.item.TriShotPortalGun;
import net.glacier.item.ClipbrushZoneItem;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.DyeColor;
import net.portalmod.common.sorted.lettering.LetteringBlock;
import net.portalmod.common.sorted.lettering.LetteringBlockItem;
import net.portalmod.common.sorted.portalgun.PortalGunISTER;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ItemInit {

    // Also register under "glacier" so item IDs match block IDs.
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "glacier");

    public static final RegistryObject<Item> ICE_PICK = ITEMS.register(
            "ice_pick", () -> new IcePickItem(new Item.Properties()
                    .tab(GlacierTab.glacierTab()).stacksTo(1)));

    public static final RegistryObject<Item> HAMMER = ITEMS.register(
            "hammer", () -> new HammerItem(new Item.Properties()
                    .tab(GlacierTab.glacierTab()).stacksTo(1)));

    public static final RegistryObject<Item> TRI_SHOT_PORTAL_GUN = ITEMS.register(
            "tri_shot_portal_gun", () -> new TriShotPortalGun(new Item.Properties()
                    .tab(GlacierTab.glacierTab()).stacksTo(1).fireResistant()
                    .setISTER(() -> PortalGunISTER::new)));




    public static final RegistryObject<Item> CLIPBRUSH_ZONE = ITEMS.register(
            "clipbrush_zone", () -> new ClipbrushZoneItem(BlockInit.CLIPBRUSH_ZONE.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> ADHESION_GEL = ITEMS.register(
            "adhesion_gel",
            () -> new AdhesionGelContainerItem(BlockInit.ADHESION_GEL.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab()).stacksTo(1),
                    0x8733DC));

    public static final RegistryObject<Item> COHESION_GEL = ITEMS.register(
            "cohesion_gel",
            () -> new CohesionGelContainerItem(BlockInit.COHESION_GEL.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab()).stacksTo(1),
                    0xD89B2B));

    public static final RegistryObject<Item> REFLECTION_GEL = ITEMS.register(
            "reflection_gel",
            () -> new ReflectionGelContainerItem(BlockInit.REFLECTION_GEL.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab()).stacksTo(1),
                    0x8D8D8D));

    public static final RegistryObject<Item> BATTERY_CHARGER = ITEMS.register(
            "battery_charger",
            () -> new BlockItem(BlockInit.BATTERY_CHARGER.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> SENDIFICATOR = ITEMS.register(
            "sendificator",
            () -> new BlockItem(BlockInit.SENDIFICATOR.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> CUBE_SUPER_BUTTON = ITEMS.register(
            "cube_super_button",
            () -> new BlockItem(BlockInit.CUBE_SUPER_BUTTON.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> CUBE_SPECIFIC_SUPER_BUTTON = ITEMS.register(
            "cube_specific_super_button",
            () -> new BlockItem(BlockInit.CUBE_SPECIFIC_SUPER_BUTTON.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> REFLECTIVE_GLASS = ITEMS.register(
            "reflective_glass",
            () -> new BlockItem(BlockInit.REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> WHITE_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "white_stained_reflective_glass",
            () -> new DyeableStarterBlockItem(BlockInit.WHITE_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> ORANGE_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "orange_stained_reflective_glass",
            () -> new BlockItem(BlockInit.ORANGE_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> MAGENTA_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "magenta_stained_reflective_glass",
            () -> new BlockItem(BlockInit.MAGENTA_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LIGHT_BLUE_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "light_blue_stained_reflective_glass",
            () -> new BlockItem(BlockInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> YELLOW_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "yellow_stained_reflective_glass",
            () -> new BlockItem(BlockInit.YELLOW_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LIME_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "lime_stained_reflective_glass",
            () -> new BlockItem(BlockInit.LIME_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> PINK_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "pink_stained_reflective_glass",
            () -> new BlockItem(BlockInit.PINK_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> GRAY_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "gray_stained_reflective_glass",
            () -> new BlockItem(BlockInit.GRAY_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LIGHT_GRAY_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "light_gray_stained_reflective_glass",
            () -> new BlockItem(BlockInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> CYAN_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "cyan_stained_reflective_glass",
            () -> new BlockItem(BlockInit.CYAN_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> PURPLE_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "purple_stained_reflective_glass",
            () -> new BlockItem(BlockInit.PURPLE_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> BLUE_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "blue_stained_reflective_glass",
            () -> new BlockItem(BlockInit.BLUE_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> BROWN_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "brown_stained_reflective_glass",
            () -> new BlockItem(BlockInit.BROWN_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> GREEN_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "green_stained_reflective_glass",
            () -> new BlockItem(BlockInit.GREEN_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> RED_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "red_stained_reflective_glass",
            () -> new BlockItem(BlockInit.RED_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> BLACK_STAINED_REFLECTIVE_GLASS = ITEMS.register(
            "black_stained_reflective_glass",
            () -> new BlockItem(BlockInit.BLACK_STAINED_REFLECTIVE_GLASS.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));


    public static final RegistryObject<Item> REFLECTIVE_GLASS_PANE = ITEMS.register(
            "reflective_glass_pane",
            () -> new BlockItem(BlockInit.REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> WHITE_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "white_stained_reflective_glass_pane",
            () -> new DyeableStarterBlockItem(BlockInit.WHITE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> ORANGE_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "orange_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.ORANGE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> MAGENTA_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "magenta_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.MAGENTA_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LIGHT_BLUE_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "light_blue_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> YELLOW_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "yellow_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.YELLOW_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LIME_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "lime_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.LIME_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> PINK_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "pink_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.PINK_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> GRAY_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "gray_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.GRAY_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LIGHT_GRAY_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "light_gray_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> CYAN_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "cyan_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.CYAN_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> PURPLE_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "purple_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.PURPLE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> BLUE_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "blue_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.BLUE_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> BROWN_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "brown_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.BROWN_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> GREEN_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "green_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.GREEN_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> RED_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "red_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.RED_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> BLACK_STAINED_REFLECTIVE_GLASS_PANE = ITEMS.register(
            "black_stained_reflective_glass_pane",
            () -> new BlockItem(BlockInit.BLACK_STAINED_REFLECTIVE_GLASS_PANE.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LINKAGE_INDICATOR = ITEMS.register(
            "linkage_indicator",
            () -> new BlockItem(BlockInit.LINKAGE_INDICATOR.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> DUAL_INPUT_INDICATOR = ITEMS.register(
            "dual_input_indicator",
            () -> new BlockItem(BlockInit.DUAL_INPUT_INDICATOR.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> SECONDARY_INPUT_INDICATOR = ITEMS.register(
            "secondary_input_indicator",
            () -> new BlockItem(BlockInit.SECONDARY_INPUT_INDICATOR.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> LINKED_SECONDARY_INPUT_INDICATOR = ITEMS.register(
            "linked_secondary_input_indicator",
            () -> new BlockItem(BlockInit.LINKED_SECONDARY_INPUT_INDICATOR.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> LINKED_DUAL_INPUT_INDICATOR = ITEMS.register(
            "linked_dual_input_indicator",
            () -> new BlockItem(BlockInit.LINKED_DUAL_INPUT_INDICATOR.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> COMBINATION_FIZZLER_EMITTER = ITEMS.register(
            "combination_fizzler_emitter",
            () -> new BlockItem(BlockInit.COMBINATION_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.fizzlerTab())));








    public static final RegistryObject<Item> MORALITY_SENSOR_EMITTER = ITEMS.register(
            "mortality_sensitive_sensor_emitter",
            () -> new BlockItem(BlockInit.MORALITY_SENSOR_EMITTER.get(), new Item.Properties().tab(GlacierTab.fizzlerTab())));
    public static final RegistryObject<Item> FIZZLE_PROOF_CUBE = ITEMS.register(
            "fizzle_proof_cube",
            () -> new FizzleProofCubeItem(new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> DIRTY_FIZZLE_PROOF_CUBE = ITEMS.register(
            "dirty_fizzle_proof_cube",
            () -> new DirtyFizzleProofCubeItem(new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> FIZZLE_PROOF_CUBE_FIZZLER_EMITTER = ITEMS.register(
            "fizzle_proof_cube_fizzler_emitter",
            () -> new BlockItem(BlockInit.FIZZLE_PROOF_CUBE_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.fizzlerTab())));

    public static final RegistryObject<Item> DARK_FIZZLER_EMITTER = ITEMS.register(
            "dark_fizzler_emitter",
            () -> new BlockItem(BlockInit.DARK_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.fizzlerTab())));

    public static final RegistryObject<Item> LIGHT_DISRUPTION_FIELD_EMITTER = ITEMS.register(
            "light_disruption_field_emitter",
            () -> new BlockItem(BlockInit.LIGHT_DISRUPTION_FIELD_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.fizzlerTab())));

    public static final RegistryObject<Item> REFRACTIVE_SMOKESCREEN_FIELD_EMITTER = ITEMS.register(
            "refractive_smokescreen_field_emitter",
            () -> new BlockItem(BlockInit.REFRACTIVE_SMOKESCREEN_FIELD_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.fizzlerTab())));

    public static final RegistryObject<Item> COMPRESSED_SMOKE_FIELD_EMITTER = ITEMS.register(
            "compressed_smoke_field_emitter",
            () -> new BlockItem(BlockInit.COMPRESSED_SMOKE_FIELD_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.fizzlerTab())));

    public static final RegistryObject<Item> FORCE_DEFLECTION_FIELD_EMITTER = ITEMS.register(
            "force_deflection_field_emitter",
            () -> new BlockItem(BlockInit.FORCE_DEFLECTION_FIELD_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.fizzlerTab())));

    public static final RegistryObject<Item> MATTER_INQUISITION_FIELD_EMITTER = ITEMS.register(
            "matter_inquisition_field_emitter",
            () -> new BlockItem(BlockInit.MATTER_INQUISITION_FIELD_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.fizzlerTab())));

    public static final RegistryObject<Item> PHYSICS_REPULSION_FIELD_EMITTER = ITEMS.register(
            "physics_repulsion_field_emitter",
            () -> new BlockItem(BlockInit.PHYSICS_REPULSION_FIELD_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.fizzlerTab())));

    public static final RegistryObject<Item> CLOSED_SOLID_FIELD_EMITTER = ITEMS.register(
            "closed_solid_field_emitter",
            () -> new BlockItem(BlockInit.CLOSED_SOLID_FIELD_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.fizzlerTab())));

    public static final RegistryObject<Item> XOKO_CUBE = ITEMS.register(
            "xoko_cube",
            () -> new GlacierCubeItem(EntityInit.XOKO_CUBE, "item.glacier.xoko_cube", "Xoko Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> DIRTY_XOKO_CUBE = ITEMS.register(
            "dirty_xoko_cube",
            () -> new GlacierCubeItem(EntityInit.DIRTY_XOKO_CUBE, "item.glacier.dirty_xoko_cube", "Dirty Xoko Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));


    public static final RegistryObject<Item> GOPRO_CUBE = ITEMS.register(
            "gopro_cube",
            () -> new GlacierCubeItem(EntityInit.GOPRO_CUBE, "item.glacier.gopro_cube", "GoPro Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> DIRTY_GOPRO_CUBE = ITEMS.register(
            "dirty_gopro_cube",
            () -> new GlacierCubeItem(EntityInit.DIRTY_GOPRO_CUBE, "item.glacier.dirty_gopro_cube", "Dirty GoPro Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> SPACE_CUBE = ITEMS.register(
            "space_cube",
            () -> new GlacierCubeItem(EntityInit.SPACE_CUBE, "item.glacier.space_cube", "Space Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> DIRTY_SPACE_CUBE = ITEMS.register(
            "dirty_space_cube",
            () -> new GlacierCubeItem(EntityInit.DIRTY_SPACE_CUBE, "item.glacier.dirty_space_cube", "Dirty Space Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));


    public static final RegistryObject<Item> ORBIT_CUBE = ITEMS.register(
            "orbit_cube",
            () -> new GlacierCubeItem(EntityInit.ORBIT_CUBE, "item.glacier.orbit_cube", "Orbit Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> ACTIVATOR_CUBE = ITEMS.register(
            "activator_cube",
            () -> new GlacierCubeItem(EntityInit.ACTIVATOR_CUBE, "item.glacier.activator_cube", "Activator Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> DIRTY_ACTIVATOR_CUBE = ITEMS.register(
            "dirty_activator_cube",
            () -> new GlacierCubeItem(EntityInit.DIRTY_ACTIVATOR_CUBE, "item.glacier.dirty_activator_cube", "Dirty Activator Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> FIRE_CUBE = ITEMS.register(
            "fire_cube",
            () -> new GlacierCubeItem(EntityInit.FIRE_CUBE, "item.glacier.fire_cube", "Fire Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> DIRTY_FIRE_CUBE = ITEMS.register(
            "dirty_fire_cube",
            () -> new GlacierCubeItem(EntityInit.DIRTY_FIRE_CUBE, "item.glacier.dirty_fire_cube", "Dirty Fire Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> ICE_CUBE = ITEMS.register(
            "ice_cube",
            () -> new GlacierCubeItem(EntityInit.ICE_CUBE, "item.glacier.ice_cube", "Ice Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> DIRTY_ICE_CUBE = ITEMS.register(
            "dirty_ice_cube",
            () -> new GlacierCubeItem(EntityInit.DIRTY_ICE_CUBE, "item.glacier.dirty_ice_cube", "Dirty Ice Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> NULL_CUBE = ITEMS.register(
            "null_cube",
            () -> new GlacierCubeItem(EntityInit.NULL_CUBE, "item.glacier.null_cube", "Null Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> DIRTY_NULL_CUBE = ITEMS.register(
            "dirty_null_cube",
            () -> new GlacierCubeItem(EntityInit.DIRTY_NULL_CUBE, "item.glacier.dirty_null_cube", "Dirty Null Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));




    public static final RegistryObject<Item> REDIRECTION_CUBE = ITEMS.register(
            "redirection_cube",
            () -> new GlacierCubeItem(EntityInit.REDIRECTION_CUBE, "item.glacier.redirection_cube", "Redirection Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> HYPERFLUID_REDIRECTION_CUBE = ITEMS.register(
            "hyperfluid_redirection_cube",
            () -> new GlacierCubeItem(EntityInit.HYPERFLUID_REDIRECTION_CUBE, "item.glacier.hyperfluid_redirection_cube", "Hyperfluid Redirection Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> SCHRODINGERS_CUBE = ITEMS.register(
            "schrodingers_cube",
            () -> new GlacierCubeItem(EntityInit.SCHRODINGERS_CUBE, "item.glacier.schrodingers_cube", "Schrödinger's Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> WATER_CUBE = ITEMS.register(
            "water_cube",
            () -> new GlacierCubeItem(EntityInit.WATER_CUBE, "item.glacier.water_cube", "Water Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> ASCENSION_CUBE = ITEMS.register(
            "ascension_cube",
            () -> new GlacierCubeItem(EntityInit.ASCENSION_CUBE, "item.glacier.ascension_cube", "Ascension Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> AIR_CUBE = ITEMS.register(
            "air_cube",
            () -> new GlacierCubeItem(EntityInit.AIR_CUBE, "item.glacier.air_cube", "Air Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> BOULDER_CUBE = ITEMS.register(
            "boulder_cube",
            () -> new GlacierCubeItem(EntityInit.BOULDER_CUBE, "item.glacier.boulder_cube", "Boulder Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> FIZZLE_CUBE = ITEMS.register(
            "fizzle_cube",
            () -> new GlacierCubeItem(EntityInit.FIZZLE_CUBE, "item.glacier.fizzle_cube", "Fizzle Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> GLASS_CUBE = ITEMS.register(
            "glass_cube",
            () -> new GlacierCubeItem(EntityInit.GLASS_CUBE, "item.glacier.glass_cube", "Glass Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));


    public static final RegistryObject<Item> WHITE_STAINED_GLASS_CUBE = ITEMS.register(
            "white_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.WHITE_STAINED_GLASS_CUBE, "item.glacier.white_stained_glass_cube", "White Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> ORANGE_STAINED_GLASS_CUBE = ITEMS.register(
            "orange_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.ORANGE_STAINED_GLASS_CUBE, "item.glacier.orange_stained_glass_cube", "Orange Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> MAGENTA_STAINED_GLASS_CUBE = ITEMS.register(
            "magenta_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.MAGENTA_STAINED_GLASS_CUBE, "item.glacier.magenta_stained_glass_cube", "Magenta Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> LIGHT_BLUE_STAINED_GLASS_CUBE = ITEMS.register(
            "light_blue_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.LIGHT_BLUE_STAINED_GLASS_CUBE, "item.glacier.light_blue_stained_glass_cube", "Light Blue Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> YELLOW_STAINED_GLASS_CUBE = ITEMS.register(
            "yellow_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.YELLOW_STAINED_GLASS_CUBE, "item.glacier.yellow_stained_glass_cube", "Yellow Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> LIME_STAINED_GLASS_CUBE = ITEMS.register(
            "lime_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.LIME_STAINED_GLASS_CUBE, "item.glacier.lime_stained_glass_cube", "Lime Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> PINK_STAINED_GLASS_CUBE = ITEMS.register(
            "pink_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.PINK_STAINED_GLASS_CUBE, "item.glacier.pink_stained_glass_cube", "Pink Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> GRAY_STAINED_GLASS_CUBE = ITEMS.register(
            "gray_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.GRAY_STAINED_GLASS_CUBE, "item.glacier.gray_stained_glass_cube", "Gray Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> LIGHT_GRAY_STAINED_GLASS_CUBE = ITEMS.register(
            "light_gray_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.LIGHT_GRAY_STAINED_GLASS_CUBE, "item.glacier.light_gray_stained_glass_cube", "Light Gray Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> CYAN_STAINED_GLASS_CUBE = ITEMS.register(
            "cyan_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.CYAN_STAINED_GLASS_CUBE, "item.glacier.cyan_stained_glass_cube", "Cyan Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> PURPLE_STAINED_GLASS_CUBE = ITEMS.register(
            "purple_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.PURPLE_STAINED_GLASS_CUBE, "item.glacier.purple_stained_glass_cube", "Purple Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> BLUE_STAINED_GLASS_CUBE = ITEMS.register(
            "blue_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.BLUE_STAINED_GLASS_CUBE, "item.glacier.blue_stained_glass_cube", "Blue Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> BROWN_STAINED_GLASS_CUBE = ITEMS.register(
            "brown_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.BROWN_STAINED_GLASS_CUBE, "item.glacier.brown_stained_glass_cube", "Brown Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> GREEN_STAINED_GLASS_CUBE = ITEMS.register(
            "green_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.GREEN_STAINED_GLASS_CUBE, "item.glacier.green_stained_glass_cube", "Green Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> RED_STAINED_GLASS_CUBE = ITEMS.register(
            "red_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.RED_STAINED_GLASS_CUBE, "item.glacier.red_stained_glass_cube", "Red Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> BLACK_STAINED_GLASS_CUBE = ITEMS.register(
            "black_stained_glass_cube",
            () -> new GlacierCubeItem(EntityInit.BLACK_STAINED_GLASS_CUBE, "item.glacier.black_stained_glass_cube", "Black Stained Glass Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> REFLECTIVE_GLASS_CUBE = ITEMS.register(
            "reflective_glass_cube",
            () -> new GlacierCubeItem(EntityInit.REFLECTIVE_GLASS_CUBE, "item.glacier.reflective_glass_cube", "Reflective Glass Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> WIRE_MESH_CUBE = ITEMS.register(
            "wire_mesh_cube",
            () -> new GlacierCubeItem(EntityInit.WIRE_MESH_CUBE, "item.glacier.wire_mesh_cube", "Wire Mesh Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> DIRTY_WIRE_MESH_CUBE = ITEMS.register(
            "dirty_wire_mesh_cube",
            () -> new GlacierCubeItem(EntityInit.DIRTY_WIRE_MESH_CUBE, "item.glacier.dirty_wire_mesh_cube", "Dirty Wire Mesh Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> DIRTY_CUBE = ITEMS.register(
            "dirty_cube",
            () -> new GlacierCubeItem(EntityInit.DIRTY_CUBE, "item.glacier.dirty_cube", "Dirty Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> DIRTY_COMPANION_CUBE = ITEMS.register(
            "dirty_companion_cube",
            () -> new GlacierCubeItem(EntityInit.DIRTY_COMPANION_CUBE, "item.glacier.dirty_companion_cube", "Dirty Companion Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> QUARTER_CUBE = ITEMS.register(
            "quarter_cube",
            () -> new GlacierCubeItem(EntityInit.QUARTER_CUBE, "item.glacier.quarter_cube", "0.25x Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> POINT_EIGHT_FIVE_CUBE = ITEMS.register(
            "point_eight_five_cube",
            () -> new GlacierCubeItem(EntityInit.POINT_EIGHT_FIVE_CUBE, "item.glacier.point_eight_five_cube", "0.85x Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> ONE_POINT_EIGHT_FIVE_CUBE = ITEMS.register(
            "one_point_eight_five_cube",
            () -> new GlacierCubeItem(EntityInit.ONE_POINT_EIGHT_FIVE_CUBE, "item.glacier.one_point_eight_five_cube", "1.85x Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> SMALL_CUBE = ITEMS.register(
            "small_cube",
            () -> new GlacierCubeItem(EntityInit.SMALL_CUBE, "item.glacier.small_cube", "0.5x Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> BIG_CUBE = ITEMS.register(
            "big_cube",
            () -> new GlacierCubeItem(EntityInit.BIG_CUBE, "item.glacier.big_cube", "2.0x Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> MEDIUM_CUBE = ITEMS.register(
            "medium_cube",
            () -> new GlacierCubeItem(EntityInit.MEDIUM_CUBE, "item.glacier.medium_cube", "1.5x Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> HUGE_CUBE = ITEMS.register(
            "huge_cube",
            () -> new GlacierCubeItem(EntityInit.HUGE_CUBE, "item.glacier.huge_cube", "3.0x Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> RESIZE_CUBE = ITEMS.register(
            "resize_cube",
            () -> new GlacierCubeItem(EntityInit.RESIZE_CUBE, "item.glacier.resize_cube", "Resize Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> DIRTY_RESIZE_CUBE = ITEMS.register(
            "dirty_resize_cube",
            () -> new GlacierCubeItem(EntityInit.DIRTY_RESIZE_CUBE, "item.glacier.dirty_resize_cube", "Dirty Resize Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> GRAVITY_CHANGING_CUBE = ITEMS.register(
            "gravity_changing_cube",
            () -> new GlacierCubeItem(EntityInit.GRAVITY_CHANGING_CUBE, "item.glacier.gravity_changing_cube", "Gravity-Changing Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> HOPPING_CUBE = ITEMS.register(
            "hopping_cube",
            () -> new GlacierCubeItem(EntityInit.HOPPING_CUBE, "item.glacier.hopping_cube", "Hopping Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> BUNNY_CUBE = ITEMS.register(
            "bunny_cube",
            () -> new GlacierCubeItem(EntityInit.BUNNY_CUBE, "item.glacier.bunny_cube", "Bunny Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> SILLY_BUNNY_CUBE = ITEMS.register(
            "silly_bunny_cube",
            () -> new GlacierCubeItem(EntityInit.SILLY_BUNNY_CUBE, "item.glacier.silly_bunny_cube", "Silly Bunny Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> OLD_APERTURE_FIZZLE_PROOF_CUBE = ITEMS.register(
            "old_aperture_fizzle_proof_cube",
            () -> new GlacierCubeItem(EntityInit.OLD_APERTURE_FIZZLE_PROOF_CUBE, "item.glacier.old_aperture_fizzle_proof_cube", "Vintage Fizzle-Proof Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));


    public static final RegistryObject<Item> OLD_APERTURE_CUBE = ITEMS.register(
            "classic_cube",
            () -> new GlacierCubeItem(EntityInit.OLD_APERTURE_CUBE, "item.glacier.classic_cube", "Classic Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> OLD_APERTURE_COMPANION_CUBE = ITEMS.register(
            "classic_companion_cube",
            () -> new GlacierCubeItem(EntityInit.OLD_APERTURE_COMPANION_CUBE, "item.glacier.classic_companion_cube", "Classic Companion Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> OLD_APERTURE_DIRTY_CUBE = ITEMS.register(
            "classic_dirty_cube",
            () -> new GlacierCubeItem(EntityInit.OLD_APERTURE_DIRTY_CUBE, "item.glacier.classic_dirty_cube", "Classic Dirty Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> OLD_APERTURE_DIRTY_COMPANION_CUBE = ITEMS.register(
            "classic_dirty_companion_cube",
            () -> new GlacierCubeItem(EntityInit.OLD_APERTURE_DIRTY_COMPANION_CUBE, "item.glacier.classic_dirty_companion_cube", "Classic Dirty Companion Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> EVIL_COMPANION_CUBE = ITEMS.register(
            "evil_companion_cube",
            () -> new GlacierCubeItem(EntityInit.EVIL_COMPANION_CUBE, "item.glacier.evil_companion_cube", "Evil Companion Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> OLD_APERTURE_SPACE_CUBE = ITEMS.register(
            "old_aperture_space_cube",
            () -> new GlacierCubeItem(EntityInit.OLD_APERTURE_SPACE_CUBE, "item.glacier.old_aperture_space_cube", "Vintage Space Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> OLD_APERTURE_RESIZE_CUBE = ITEMS.register(
            "old_aperture_resize_cube",
            () -> new GlacierCubeItem(EntityInit.OLD_APERTURE_RESIZE_CUBE, "item.glacier.old_aperture_resize_cube", "Vintage Resize Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> OLD_APERTURE_ACTIVATOR_CUBE = ITEMS.register(
            "old_aperture_activator_cube",
            () -> new GlacierCubeItem(EntityInit.OLD_APERTURE_ACTIVATOR_CUBE, "item.glacier.old_aperture_activator_cube", "Vintage Activator Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> OLD_APERTURE_FIRE_CUBE = ITEMS.register(
            "old_aperture_fire_cube",
            () -> new GlacierCubeItem(EntityInit.OLD_APERTURE_FIRE_CUBE, "item.glacier.old_aperture_fire_cube", "Vintage Fire Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> OLD_APERTURE_ICE_CUBE = ITEMS.register(
            "old_aperture_ice_cube",
            () -> new GlacierCubeItem(EntityInit.OLD_APERTURE_ICE_CUBE, "item.glacier.old_aperture_ice_cube", "Vintage Ice Cube",
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));



    public static final RegistryObject<Item> DEATH_FIZZLER_EMITTER = ITEMS.register(
            "death_fizzler_emitter",
            () -> new BlockItem(BlockInit.DEATH_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.fizzlerTab())));




    public static final RegistryObject<Item> LASER_EMITTER = ITEMS.register(
            "laser_emitter",
            () -> new LaserEmitterBlockItem(BlockInit.LASER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> LASER_EMITTER_LOWERED = ITEMS.register(
            "laser_emitter_lowered",
            () -> new LaserEmitterBlockItem(BlockInit.LASER_EMITTER_LOWERED.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> LASER_CATCHER = ITEMS.register(
            "laser_catcher",
            () -> new LaserCatcherBlockItem(BlockInit.LASER_CATCHER.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> LASER_CATCHER_LOWERED = ITEMS.register(
            "laser_catcher_lowered",
            () -> new LaserCatcherBlockItem(BlockInit.LASER_CATCHER_LOWERED.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> HYPERFLUID_LASER_EMITTER = ITEMS.register(
            "hyperfluid_laser_emitter",
            () -> new LaserEmitterBlockItem(BlockInit.HYPERFLUID_LASER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> HYPERFLUID_LASER_EMITTER_LOWERED = ITEMS.register(
            "hyperfluid_laser_emitter_lowered",
            () -> new LaserEmitterBlockItem(BlockInit.HYPERFLUID_LASER_EMITTER_LOWERED.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> HYPERFLUID_WALL_LASER_EMITTER = ITEMS.register(
            "hyperfluid_wall_laser_emitter",
            () -> new WallLaserEmitterBlockItem(BlockInit.HYPERFLUID_WALL_LASER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> HYPERFLUID_WALL_LASER_EMITTER_LOWERED = ITEMS.register(
            "hyperfluid_wall_laser_emitter_lowered",
            () -> new WallLaserEmitterBlockItem(BlockInit.HYPERFLUID_WALL_LASER_EMITTER_LOWERED.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> HYPERFLUID_LASER_CATCHER = ITEMS.register(
            "hyperfluid_laser_catcher",
            () -> new LaserCatcherBlockItem(BlockInit.HYPERFLUID_LASER_CATCHER.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> HYPERFLUID_LASER_CATCHER_LOWERED = ITEMS.register(
            "hyperfluid_laser_catcher_lowered",
            () -> new LaserCatcherBlockItem(BlockInit.HYPERFLUID_LASER_CATCHER_LOWERED.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> HYPERFLUID_LASER_RELAY = ITEMS.register(
            "hyperfluid_laser_relay",
            () -> new LaserRelayBlockItem(BlockInit.HYPERFLUID_LASER_RELAY.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> HYPERFLUID_WALL_LASER_CATCHER = ITEMS.register(
            "hyperfluid_wall_laser_catcher",
            () -> new WallLaserCatcherBlockItem(BlockInit.HYPERFLUID_WALL_LASER_CATCHER.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> HYPERFLUID_WALL_LASER_CATCHER_LOWERED = ITEMS.register(
            "hyperfluid_wall_laser_catcher_lowered",
            () -> new WallLaserCatcherBlockItem(BlockInit.HYPERFLUID_WALL_LASER_CATCHER_LOWERED.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> LASER_RELAY = ITEMS.register(
            "laser_relay",
            () -> new LaserRelayBlockItem(BlockInit.LASER_RELAY.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> WALL_LASER_EMITTER = ITEMS.register(
            "wall_laser_emitter",
            () -> new WallLaserEmitterBlockItem(BlockInit.WALL_LASER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> WALL_LASER_EMITTER_LOWERED = ITEMS.register(
            "wall_laser_emitter_lowered",
            () -> new WallLaserEmitterBlockItem(BlockInit.WALL_LASER_EMITTER_LOWERED.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> WALL_LASER_CATCHER = ITEMS.register(
            "wall_laser_catcher",
            () -> new WallLaserCatcherBlockItem(BlockInit.WALL_LASER_CATCHER.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> WALL_LASER_CATCHER_LOWERED = ITEMS.register(
            "wall_laser_catcher_lowered",
            () -> new WallLaserCatcherBlockItem(BlockInit.WALL_LASER_CATCHER_LOWERED.get(),
                    new Item.Properties().tab(GlacierTab.glacierTab())));

    public static final RegistryObject<Item> LASER_FIELD_EMITTER = ITEMS.register(
            "laser_field_emitter",
            () -> new BlockItem(BlockInit.LASER_FIELD_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.fizzlerTab())));


    public static final RegistryObject<Item> COPY_CUBE = ITEMS.register(
            "copy_cube",
            () -> new TimedCubeItem(EntityInit.COPY_CUBE, "item.glacier.copy_cube", "Copy Cube", false,
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> KLEK_CUBE = ITEMS.register(
            "klek_cube",
            () -> new TimedCubeItem(EntityInit.KLEK_CUBE, "item.glacier.klek_cube", "Klek Cube", false,
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> BATTERY_CUBE = ITEMS.register(
            "battery_cube",
            () -> new TimedCubeItem(EntityInit.BATTERY_CUBE, "item.glacier.battery_cube", "Battery Cube", true,
                    new Item.Properties().tab(GlacierTab.cubeTab()).stacksTo(1)));

    public static final RegistryObject<Item> COPY_CUBE_5S = ITEMS.register(
            "copy_cube_5s",
            () -> new GlacierCubeItem(EntityInit.COPY_CUBE_5S, "item.glacier.copy_cube_5s", "Copy Cube 5s",
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> COPY_CUBE_10S = ITEMS.register(
            "copy_cube_10s",
            () -> new GlacierCubeItem(EntityInit.COPY_CUBE_10S, "item.glacier.copy_cube_10s", "Copy Cube 10s",
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> COPY_CUBE_15S = ITEMS.register(
            "copy_cube_15s",
            () -> new GlacierCubeItem(EntityInit.COPY_CUBE_15S, "item.glacier.copy_cube_15s", "Copy Cube 15s",
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> COPY_CUBE_20S = ITEMS.register(
            "copy_cube_20s",
            () -> new GlacierCubeItem(EntityInit.COPY_CUBE_20S, "item.glacier.copy_cube_20s", "Copy Cube 20s",
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> COPY_CUBE_30S = ITEMS.register(
            "copy_cube_30s",
            () -> new GlacierCubeItem(EntityInit.COPY_CUBE_30S, "item.glacier.copy_cube_30s", "Copy Cube 30s",
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> PERMANENT_COPY_CUBE = ITEMS.register(
            "permanent_copy_cube",
            () -> new GlacierCubeItem(EntityInit.PERMANENT_COPY_CUBE, "item.glacier.permanent_copy_cube", "Permanent Copy Cube",
                    new Item.Properties().stacksTo(1)));


    public static final RegistryObject<Item> BATTERY_CUBE_5S = ITEMS.register(
            "battery_cube_5s",
            () -> new BatteryCubeItem(EntityInit.BATTERY_CUBE_5S, "item.glacier.battery_cube_5s", "Battery Cube 5s",
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> BATTERY_CUBE_10S = ITEMS.register(
            "battery_cube_10s",
            () -> new BatteryCubeItem(EntityInit.BATTERY_CUBE_10S, "item.glacier.battery_cube_10s", "Battery Cube 10s",
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> BATTERY_CUBE_15S = ITEMS.register(
            "battery_cube_15s",
            () -> new BatteryCubeItem(EntityInit.BATTERY_CUBE_15S, "item.glacier.battery_cube_15s", "Battery Cube 15s",
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> BATTERY_CUBE_20S = ITEMS.register(
            "battery_cube_20s",
            () -> new BatteryCubeItem(EntityInit.BATTERY_CUBE_20S, "item.glacier.battery_cube_20s", "Battery Cube 20s",
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> BATTERY_CUBE_30S = ITEMS.register(
            "battery_cube_30s",
            () -> new BatteryCubeItem(EntityInit.BATTERY_CUBE_30S, "item.glacier.battery_cube_30s", "Battery Cube 30s",
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> BATTERY_CUBE_60S = ITEMS.register(
            "battery_cube_60s",
            () -> new BatteryCubeItem(EntityInit.BATTERY_CUBE_60S, "item.glacier.battery_cube_60s", "Battery Cube 60s",
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> COPY_CUBE_RESET_EMITTER = ITEMS.register(
            "copy_cube_reset_emitter",
            () -> new BlockItem(BlockInit.COPY_CUBE_RESET_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.fizzlerTab())));

    public static final RegistryObject<Item> WHITE_FIZZLER_EMITTER = ITEMS.register(
            "white_fizzler",
            () -> new DyeableStarterBlockItem(BlockInit.WHITE_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> GRIND_TURRET = ITEMS.register(
            "grind_turret",
            () -> new GlacierSpawnEggItem(EntityInit.GRIND_TURRET,
                    new Item.Properties().tab(GlacierTab.glacierTab()).stacksTo(1),
                    "tooltip.glacier.grind_turret_1",
                    "tooltip.glacier.grind_turret_2",
                    "tooltip.glacier.grind_turret_3",
                    "tooltip.glacier.grind_turret_4",
                    "tooltip.glacier.grind_turret_5",
                    "tooltip.glacier.grind_turret_6",
                    "tooltip.glacier.grind_turret_credit"));

    public static final RegistryObject<Item> INCENDIARY_TURRET = ITEMS.register(
            "incendiary_turret",
            () -> new GlacierSpawnEggItem(EntityInit.INCENDIARY_TURRET,
                    new Item.Properties().tab(GlacierTab.glacierTab()).stacksTo(1),
                    "tooltip.glacier.incendiary_turret_1",
                    "tooltip.glacier.incendiary_turret_2",
                    "tooltip.glacier.incendiary_turret_3",
                    "tooltip.glacier.incendiary_turret_4",
                    "tooltip.glacier.incendiary_turret_5",
                    "tooltip.glacier.incendiary_turret_6",
                    "tooltip.glacier.incendiary_turret_7"));

    public static final RegistryObject<Item> WHITE_CUBE = ITEMS.register(
            "white_cube",
            () -> new GlacierCubeItem(EntityInit.WHITE_CUBE, "item.glacier.white_cube", "White Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> ORANGE_FIZZLER_EMITTER = ITEMS.register(
            "orange_fizzler",
            () -> new BlockItem(BlockInit.ORANGE_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> ORANGE_CUBE = ITEMS.register(
            "orange_cube",
            () -> new GlacierCubeItem(EntityInit.ORANGE_CUBE, "item.glacier.orange_cube", "Orange Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> MAGENTA_FIZZLER_EMITTER = ITEMS.register(
            "magenta_fizzler",
            () -> new BlockItem(BlockInit.MAGENTA_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> MAGENTA_CUBE = ITEMS.register(
            "magenta_cube",
            () -> new GlacierCubeItem(EntityInit.MAGENTA_CUBE, "item.glacier.magenta_cube", "Magenta Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> LIGHT_BLUE_FIZZLER_EMITTER = ITEMS.register(
            "light_blue_fizzler",
            () -> new BlockItem(BlockInit.LIGHT_BLUE_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LIGHT_BLUE_CUBE = ITEMS.register(
            "light_blue_cube",
            () -> new GlacierCubeItem(EntityInit.LIGHT_BLUE_CUBE, "item.glacier.light_blue_cube", "Light Blue Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> YELLOW_FIZZLER_EMITTER = ITEMS.register(
            "yellow_fizzler",
            () -> new BlockItem(BlockInit.YELLOW_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> YELLOW_CUBE = ITEMS.register(
            "yellow_cube",
            () -> new GlacierCubeItem(EntityInit.YELLOW_CUBE, "item.glacier.yellow_cube", "Yellow Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> LIME_FIZZLER_EMITTER = ITEMS.register(
            "lime_fizzler",
            () -> new BlockItem(BlockInit.LIME_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LIME_CUBE = ITEMS.register(
            "lime_cube",
            () -> new GlacierCubeItem(EntityInit.LIME_CUBE, "item.glacier.lime_cube", "Lime Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> PINK_FIZZLER_EMITTER = ITEMS.register(
            "pink_fizzler",
            () -> new BlockItem(BlockInit.PINK_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> PINK_CUBE = ITEMS.register(
            "pink_cube",
            () -> new GlacierCubeItem(EntityInit.PINK_CUBE, "item.glacier.pink_cube", "Pink Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> GRAY_FIZZLER_EMITTER = ITEMS.register(
            "gray_fizzler",
            () -> new BlockItem(BlockInit.GRAY_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> GRAY_CUBE = ITEMS.register(
            "gray_cube",
            () -> new GlacierCubeItem(EntityInit.GRAY_CUBE, "item.glacier.gray_cube", "Gray Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> LIGHT_GRAY_FIZZLER_EMITTER = ITEMS.register(
            "light_gray_fizzler",
            () -> new BlockItem(BlockInit.LIGHT_GRAY_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LIGHT_GRAY_CUBE = ITEMS.register(
            "light_gray_cube",
            () -> new GlacierCubeItem(EntityInit.LIGHT_GRAY_CUBE, "item.glacier.light_gray_cube", "Light Gray Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> CYAN_FIZZLER_EMITTER = ITEMS.register(
            "cyan_fizzler",
            () -> new BlockItem(BlockInit.CYAN_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> CYAN_CUBE = ITEMS.register(
            "cyan_cube",
            () -> new GlacierCubeItem(EntityInit.CYAN_CUBE, "item.glacier.cyan_cube", "Cyan Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> PURPLE_FIZZLER_EMITTER = ITEMS.register(
            "purple_fizzler",
            () -> new BlockItem(BlockInit.PURPLE_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> PURPLE_CUBE = ITEMS.register(
            "purple_cube",
            () -> new GlacierCubeItem(EntityInit.PURPLE_CUBE, "item.glacier.purple_cube", "Purple Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> BLUE_FIZZLER_EMITTER = ITEMS.register(
            "blue_fizzler",
            () -> new BlockItem(BlockInit.BLUE_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> BLUE_CUBE = ITEMS.register(
            "blue_cube",
            () -> new GlacierCubeItem(EntityInit.BLUE_CUBE, "item.glacier.blue_cube", "Blue Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> BROWN_FIZZLER_EMITTER = ITEMS.register(
            "brown_fizzler",
            () -> new BlockItem(BlockInit.BROWN_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> BROWN_CUBE = ITEMS.register(
            "brown_cube",
            () -> new GlacierCubeItem(EntityInit.BROWN_CUBE, "item.glacier.brown_cube", "Brown Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> GREEN_FIZZLER_EMITTER = ITEMS.register(
            "green_fizzler",
            () -> new BlockItem(BlockInit.GREEN_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> GREEN_CUBE = ITEMS.register(
            "green_cube",
            () -> new GlacierCubeItem(EntityInit.GREEN_CUBE, "item.glacier.green_cube", "Green Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> RED_FIZZLER_EMITTER = ITEMS.register(
            "red_fizzler",
            () -> new BlockItem(BlockInit.RED_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> RED_CUBE = ITEMS.register(
            "red_cube",
            () -> new GlacierCubeItem(EntityInit.RED_CUBE, "item.glacier.red_cube", "Red Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));

    public static final RegistryObject<Item> BLACK_FIZZLER_EMITTER = ITEMS.register(
            "black_fizzler",
            () -> new BlockItem(BlockInit.BLACK_FIZZLER_EMITTER.get(),
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> BLACK_CUBE = ITEMS.register(
            "black_cube",
            () -> new GlacierCubeItem(EntityInit.BLACK_CUBE, "item.glacier.black_cube", "Black Cube",
                    new Item.Properties().tab(GlacierTab.dyedTab()).stacksTo(1)));


    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    

    // Glacier lettering items: current letters, lowercase letters, numbers, then symbols/pixels.
    public static final RegistryObject<Item> LETTERING_A = ITEMS.register(
            "lettering_a",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_A.get(), "a",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_B = ITEMS.register(
            "lettering_b",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_B.get(), "b",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_C = ITEMS.register(
            "lettering_c",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_C.get(), "c",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_D = ITEMS.register(
            "lettering_d",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_D.get(), "d",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_E = ITEMS.register(
            "lettering_e",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_E.get(), "e",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_F = ITEMS.register(
            "lettering_f",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_F.get(), "f",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_G = ITEMS.register(
            "lettering_g",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_G.get(), "g",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_H = ITEMS.register(
            "lettering_h",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_H.get(), "h",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_I = ITEMS.register(
            "lettering_i",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_I.get(), "i",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_J = ITEMS.register(
            "lettering_j",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_J.get(), "j",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_K = ITEMS.register(
            "lettering_k",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_K.get(), "k",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_L = ITEMS.register(
            "lettering_l",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_L.get(), "l",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_M = ITEMS.register(
            "lettering_m",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_M.get(), "m",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_N = ITEMS.register(
            "lettering_n",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_N.get(), "n",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_O = ITEMS.register(
            "lettering_o",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_O.get(), "o",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_P = ITEMS.register(
            "lettering_p",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_P.get(), "p",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_Q = ITEMS.register(
            "lettering_q",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_Q.get(), "q",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_R = ITEMS.register(
            "lettering_r",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_R.get(), "r",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_S = ITEMS.register(
            "lettering_s",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_S.get(), "s",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_T = ITEMS.register(
            "lettering_t",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_T.get(), "t",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_U = ITEMS.register(
            "lettering_u",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_U.get(), "u",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_V = ITEMS.register(
            "lettering_v",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_V.get(), "v",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_W = ITEMS.register(
            "lettering_w",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_W.get(), "w",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_X = ITEMS.register(
            "lettering_x",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_X.get(), "x",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_Y = ITEMS.register(
            "lettering_y",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_Y.get(), "y",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_Z = ITEMS.register(
            "lettering_z",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_Z.get(), "z",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_A = ITEMS.register(
            "lettering_lowercase_a",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_A.get(), "lowercase_a",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_B = ITEMS.register(
            "lettering_lowercase_b",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_B.get(), "lowercase_b",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_C = ITEMS.register(
            "lettering_lowercase_c",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_C.get(), "lowercase_c",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_D = ITEMS.register(
            "lettering_lowercase_d",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_D.get(), "lowercase_d",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_E = ITEMS.register(
            "lettering_lowercase_e",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_E.get(), "lowercase_e",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_F = ITEMS.register(
            "lettering_lowercase_f",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_F.get(), "lowercase_f",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_G = ITEMS.register(
            "lettering_lowercase_g",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_G.get(), "lowercase_g",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_H = ITEMS.register(
            "lettering_lowercase_h",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_H.get(), "lowercase_h",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_I = ITEMS.register(
            "lettering_lowercase_i",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_I.get(), "lowercase_i",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_J = ITEMS.register(
            "lettering_lowercase_j",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_J.get(), "lowercase_j",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_K = ITEMS.register(
            "lettering_lowercase_k",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_K.get(), "lowercase_k",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_L = ITEMS.register(
            "lettering_lowercase_l",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_L.get(), "lowercase_l",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_M = ITEMS.register(
            "lettering_lowercase_m",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_M.get(), "lowercase_m",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_N = ITEMS.register(
            "lettering_lowercase_n",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_N.get(), "lowercase_n",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_O = ITEMS.register(
            "lettering_lowercase_o",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_O.get(), "lowercase_o",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_P = ITEMS.register(
            "lettering_lowercase_p",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_P.get(), "lowercase_p",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_Q = ITEMS.register(
            "lettering_lowercase_q",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_Q.get(), "lowercase_q",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_R = ITEMS.register(
            "lettering_lowercase_r",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_R.get(), "lowercase_r",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_S = ITEMS.register(
            "lettering_lowercase_s",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_S.get(), "lowercase_s",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_T = ITEMS.register(
            "lettering_lowercase_t",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_T.get(), "lowercase_t",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_U = ITEMS.register(
            "lettering_lowercase_u",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_U.get(), "lowercase_u",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_V = ITEMS.register(
            "lettering_lowercase_v",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_V.get(), "lowercase_v",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_W = ITEMS.register(
            "lettering_lowercase_w",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_W.get(), "lowercase_w",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_X = ITEMS.register(
            "lettering_lowercase_x",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_X.get(), "lowercase_x",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_Y = ITEMS.register(
            "lettering_lowercase_y",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_Y.get(), "lowercase_y",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LOWERCASE_Z = ITEMS.register(
            "lettering_lowercase_z",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LOWERCASE_Z.get(), "lowercase_z",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_0 = ITEMS.register(
            "lettering_0",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_0.get(), "0",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_1 = ITEMS.register(
            "lettering_1",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_1.get(), "1",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_2 = ITEMS.register(
            "lettering_2",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_2.get(), "2",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_3 = ITEMS.register(
            "lettering_3",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_3.get(), "3",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_4 = ITEMS.register(
            "lettering_4",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_4.get(), "4",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_5 = ITEMS.register(
            "lettering_5",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_5.get(), "5",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_6 = ITEMS.register(
            "lettering_6",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_6.get(), "6",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_7 = ITEMS.register(
            "lettering_7",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_7.get(), "7",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_8 = ITEMS.register(
            "lettering_8",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_8.get(), "8",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_9 = ITEMS.register(
            "lettering_9",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_9.get(), "9",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_EXCLAMATION = ITEMS.register(
            "lettering_exclamation",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_EXCLAMATION.get(), "exclamation",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_QUESTION = ITEMS.register(
            "lettering_question",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_QUESTION.get(), "question",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_FULL_STOP = ITEMS.register(
            "lettering_full_stop",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_FULL_STOP.get(), "full_stop",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_COMMA = ITEMS.register(
            "lettering_comma",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_COMMA.get(), "comma",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_ADDITION = ITEMS.register(
            "lettering_addition",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_ADDITION.get(), "addition",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_SUBTRACT = ITEMS.register(
            "lettering_subtract",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_SUBTRACT.get(), "subtract",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_EQUAL = ITEMS.register(
            "lettering_equal",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_EQUAL.get(), "equal",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_UNDERSCORE = ITEMS.register(
            "lettering_underscore",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_UNDERSCORE.get(), "underscore",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_MIDDLESCORE = ITEMS.register(
            "lettering_middlescore",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_MIDDLESCORE.get(), "middlescore",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_UPPERSCORE = ITEMS.register(
            "lettering_upperscore",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_UPPERSCORE.get(), "upperscore",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_HASHTAG = ITEMS.register(
            "lettering_hashtag",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_HASHTAG.get(), "hashtag",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LEFT_BRACKET = ITEMS.register(
            "lettering_left_bracket",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LEFT_BRACKET.get(), "left_bracket",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_RIGHT_BRACKET = ITEMS.register(
            "lettering_right_bracket",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_RIGHT_BRACKET.get(), "right_bracket",
                    new Item.Properties().tab(GlacierTab.dyedTab())));


    public static final RegistryObject<Item> LETTERING_LEFT_PARANTHESIS = ITEMS.register(
            "lettering_left_paranthesis",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LEFT_PARANTHESIS.get(), "left_paranthesis",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_RIGHT_PARANTHESIS = ITEMS.register(
            "lettering_right_paranthesis",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_RIGHT_PARANTHESIS.get(), "right_paranthesis",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LESS_THAN = ITEMS.register(
            "lettering_less_than",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LESS_THAN.get(), "less_than",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_GREATER_THAN = ITEMS.register(
            "lettering_greater_than",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_GREATER_THAN.get(), "greater_than",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_BAR = ITEMS.register(
            "lettering_bar",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_BAR.get(), "bar",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_COLON = ITEMS.register(
            "lettering_colon",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_COLON.get(), "colon",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_SEMICOLON = ITEMS.register(
            "lettering_semicolon",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_SEMICOLON.get(), "semicolon",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_SLASH = ITEMS.register(
            "lettering_slash",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_SLASH.get(), "slash",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_BACKWARD_SLASH = ITEMS.register(
            "lettering_backward_slash",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_BACKWARD_SLASH.get(), "backward_slash",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_LEFT_BRACE = ITEMS.register(
            "lettering_left_brace",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_LEFT_BRACE.get(), "left_brace",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_RIGHT_BRACE = ITEMS.register(
            "lettering_right_brace",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_RIGHT_BRACE.get(), "right_brace",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_APOSTROPHE = ITEMS.register(
            "lettering_apostrophe",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_APOSTROPHE.get(), "apostrophe",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_QUOTATION = ITEMS.register(
            "lettering_quotation",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_QUOTATION.get(), "quotation",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_PIXEL = ITEMS.register(
            "lettering_pixel",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_PIXEL.get(), "pixel",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_BRIGHTER_PIXEL = ITEMS.register(
            "lettering_brighter_pixel",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_BRIGHTER_PIXEL.get(), "brighter_pixel",
                    new Item.Properties().tab(GlacierTab.dyedTab())));

    public static final RegistryObject<Item> LETTERING_DARKER_PIXEL = ITEMS.register(
            "lettering_darker_pixel",
            () -> new LetteringBlockItem((LetteringBlock) BlockInit.LETTERING_DARKER_PIXEL.get(), "darker_pixel",
                    new Item.Properties().tab(GlacierTab.dyedTab())));



    public static final Map<DyeColor, RegistryObject<Item>> DYED_LASER_EMITTERS =
            registerDyedLaserItems(BlockInit.DYED_LASER_EMITTERS, (block, properties) -> new LaserEmitterBlockItem(block, properties));
    public static final Map<DyeColor, RegistryObject<Item>> DYED_LASER_EMITTERS_LOWERED =
            registerDyedLaserItems(BlockInit.DYED_LASER_EMITTERS_LOWERED, (block, properties) -> new LaserEmitterBlockItem(block, properties));
    public static final Map<DyeColor, RegistryObject<Item>> DYED_LASER_CATCHERS =
            registerDyedLaserItems(BlockInit.DYED_LASER_CATCHERS, (block, properties) -> new LaserCatcherBlockItem(block, properties));
    public static final Map<DyeColor, RegistryObject<Item>> DYED_LASER_CATCHERS_LOWERED =
            registerDyedLaserItems(BlockInit.DYED_LASER_CATCHERS_LOWERED, (block, properties) -> new LaserCatcherBlockItem(block, properties));
    public static final Map<DyeColor, RegistryObject<Item>> DYED_LASER_RELAYS =
            registerDyedLaserItems(BlockInit.DYED_LASER_RELAYS, (block, properties) -> new LaserRelayBlockItem(block, properties));
    public static final Map<DyeColor, RegistryObject<Item>> DYED_WALL_LASER_EMITTERS =
            registerDyedLaserItems(BlockInit.DYED_WALL_LASER_EMITTERS, (block, properties) -> new WallLaserEmitterBlockItem(block, properties));
    public static final Map<DyeColor, RegistryObject<Item>> DYED_WALL_LASER_EMITTERS_LOWERED =
            registerDyedLaserItems(BlockInit.DYED_WALL_LASER_EMITTERS_LOWERED, (block, properties) -> new WallLaserEmitterBlockItem(block, properties));
    public static final Map<DyeColor, RegistryObject<Item>> DYED_WALL_LASER_CATCHERS =
            registerDyedLaserItems(BlockInit.DYED_WALL_LASER_CATCHERS, (block, properties) -> new WallLaserCatcherBlockItem(block, properties));
    public static final Map<DyeColor, RegistryObject<Item>> DYED_WALL_LASER_CATCHERS_LOWERED =
            registerDyedLaserItems(BlockInit.DYED_WALL_LASER_CATCHERS_LOWERED, (block, properties) -> new WallLaserCatcherBlockItem(block, properties));

    private interface DyedLaserItemFactory {
        Item create(net.minecraft.block.Block block, Item.Properties properties);
    }

    private static Map<DyeColor, RegistryObject<Item>> registerDyedLaserItems(
            Map<DyeColor, RegistryObject<net.minecraft.block.Block>> blocks, DyedLaserItemFactory factory) {
        Map<DyeColor, RegistryObject<Item>> map = new LinkedHashMap<>();
        for (DyeColor color : BlockInit.DYED_LASER_DYE_ORDER) {
            RegistryObject<net.minecraft.block.Block> blockObject = blocks.get(color);
            map.put(color, ITEMS.register(color.getName() + "_" + blockObject.getId().getPath().substring(color.getName().length() + 1),
                    () -> factory.create(blockObject.get(), new Item.Properties().tab(GlacierTab.dyedTab()))));
        }
        return Collections.unmodifiableMap(map);
    }

    public static List<RegistryObject<Item>> getDyedLaserItemsInTabOrder() {
        List<RegistryObject<Item>> items = new ArrayList<>();
        for (DyeColor color : BlockInit.DYED_LASER_DYE_ORDER) {
            items.add(DYED_LASER_EMITTERS.get(color));
            items.add(DYED_LASER_EMITTERS_LOWERED.get(color));
            items.add(DYED_LASER_CATCHERS.get(color));
            items.add(DYED_LASER_CATCHERS_LOWERED.get(color));
            items.add(DYED_LASER_RELAYS.get(color));
            items.add(DYED_WALL_LASER_EMITTERS.get(color));
            items.add(DYED_WALL_LASER_EMITTERS_LOWERED.get(color));
            items.add(DYED_WALL_LASER_CATCHERS.get(color));
            items.add(DYED_WALL_LASER_CATCHERS_LOWERED.get(color));
        }
        return items;
    }

    public static List<RegistryObject<Item>> getWhiteDyedLaserItemsInTabOrder() {
        List<RegistryObject<Item>> items = new ArrayList<>();
        DyeColor color = DyeColor.WHITE;
        items.add(DYED_LASER_EMITTERS.get(color));
        items.add(DYED_LASER_EMITTERS_LOWERED.get(color));
        items.add(DYED_LASER_CATCHERS.get(color));
        items.add(DYED_LASER_CATCHERS_LOWERED.get(color));
        items.add(DYED_LASER_RELAYS.get(color));
        items.add(DYED_WALL_LASER_EMITTERS.get(color));
        items.add(DYED_WALL_LASER_EMITTERS_LOWERED.get(color));
        items.add(DYED_WALL_LASER_CATCHERS.get(color));
        items.add(DYED_WALL_LASER_CATCHERS_LOWERED.get(color));
        return items;
    }

}
