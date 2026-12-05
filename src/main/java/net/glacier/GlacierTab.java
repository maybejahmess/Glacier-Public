package net.glacier;

import net.glacier.init.ItemInit;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

/** Glacier creative tabs. */
public class GlacierTab extends ItemGroup {
    private enum Kind {
        MAIN,
        CUBES,
        FIZZLERS,
        DYED
    }

    public static final ItemGroup INSTANCE = new GlacierTab("glacier", Kind.MAIN);

    public static final ItemGroup CUBES = GlacierConfig.combineCreativeTabsAtStartup()
            ? null
            : new GlacierTab("glacier_cubes", Kind.CUBES);

    public static final ItemGroup FIZZLERS = GlacierConfig.combineCreativeTabsAtStartup()
            ? null
            : new GlacierTab("glacier_fizzlers", Kind.FIZZLERS);

    public static final ItemGroup DYED = new GlacierTab("glacier_dyed", Kind.DYED);


    private final Kind kind;

    private GlacierTab(String label, Kind kind) {
        super(label);
        this.kind = kind;
    }

    public static ItemGroup cubeTab() {
        return CUBES != null ? CUBES : INSTANCE;
    }

    public static ItemGroup fizzlerTab() {
        return FIZZLERS != null ? FIZZLERS : INSTANCE;
    }

    public static ItemGroup glacierTab() {
        return INSTANCE;
    }

    public static ItemGroup dyedTab() {
        return DYED;
    }

    @Override
    public ItemStack makeIcon() {
        if (this.kind == Kind.CUBES) {
            return new ItemStack(ItemInit.FIZZLE_PROOF_CUBE.get());
        }
        if (this.kind == Kind.FIZZLERS) {
            return new ItemStack(ItemInit.MORALITY_SENSOR_EMITTER.get());
        }
        if (this.kind == Kind.DYED) {
            return new ItemStack(ItemInit.LIGHT_BLUE_FIZZLER_EMITTER.get());
        }
        return new ItemStack(ItemInit.HAMMER.get());
    }

    @Override
    public void fillItemList(NonNullList<ItemStack> items) {
        if (this.kind == Kind.CUBES) {
            addCubeItems(items);
            return;
        }

        if (this.kind == Kind.FIZZLERS) {
            addFizzlerItems(items);
            return;
        }

        if (this.kind == Kind.DYED) {
            addDyedItems(items);
            return;
        }

        if (GlacierConfig.combineCreativeTabsAtStartup()) {
            addMainItems(items);
            addFizzlerItems(items);
            addCubeItems(items);
        } else {
            addMainItems(items);
        }
    }

    private static void addMainItems(NonNullList<ItemStack> items) {
        items.add(new ItemStack(ItemInit.ICE_PICK.get()));
        items.add(new ItemStack(ItemInit.HAMMER.get()));
        items.add(new ItemStack(ItemInit.CLIPBRUSH_ZONE.get()));
        items.add(new ItemStack(ItemInit.GRIND_TURRET.get()));
        items.add(new ItemStack(ItemInit.INCENDIARY_TURRET.get()));
        items.add(new ItemStack(ItemInit.LINKAGE_INDICATOR.get()));
        items.add(new ItemStack(ItemInit.DUAL_INPUT_INDICATOR.get()));
        items.add(new ItemStack(ItemInit.SECONDARY_INPUT_INDICATOR.get()));
        items.add(new ItemStack(ItemInit.LINKED_DUAL_INPUT_INDICATOR.get()));
        items.add(new ItemStack(ItemInit.LINKED_SECONDARY_INPUT_INDICATOR.get()));
        items.add(new ItemStack(ItemInit.BATTERY_CHARGER.get()));
        items.add(new ItemStack(ItemInit.SENDIFICATOR.get()));
        items.add(new ItemStack(ItemInit.CUBE_SUPER_BUTTON.get()));
        items.add(new ItemStack(ItemInit.CUBE_SPECIFIC_SUPER_BUTTON.get()));
        items.add(new ItemStack(ItemInit.ADHESION_GEL.get()));
        items.add(new ItemStack(ItemInit.COHESION_GEL.get()));
        items.add(new ItemStack(ItemInit.REFLECTION_GEL.get()));
        items.add(new ItemStack(ItemInit.REFLECTIVE_GLASS.get()));
        items.add(new ItemStack(ItemInit.REFLECTIVE_GLASS_PANE.get()));
        // Original laser hardware, kept in the established PortalMod/Glacier order.
        items.add(new ItemStack(ItemInit.LASER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.LASER_EMITTER_LOWERED.get()));
        items.add(new ItemStack(ItemInit.LASER_CATCHER.get()));
        items.add(new ItemStack(ItemInit.LASER_CATCHER_LOWERED.get()));
        items.add(new ItemStack(ItemInit.LASER_RELAY.get()));
        items.add(new ItemStack(ItemInit.WALL_LASER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.WALL_LASER_EMITTER_LOWERED.get()));
        items.add(new ItemStack(ItemInit.WALL_LASER_CATCHER.get()));
        items.add(new ItemStack(ItemInit.WALL_LASER_CATCHER_LOWERED.get()));

        // Thermal Hyperfluid beam hardware mirrors the original laser order and sits directly below it.
        items.add(new ItemStack(ItemInit.HYPERFLUID_LASER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.HYPERFLUID_LASER_EMITTER_LOWERED.get()));
        items.add(new ItemStack(ItemInit.HYPERFLUID_LASER_CATCHER.get()));
        items.add(new ItemStack(ItemInit.HYPERFLUID_LASER_CATCHER_LOWERED.get()));
        items.add(new ItemStack(ItemInit.HYPERFLUID_LASER_RELAY.get()));
        items.add(new ItemStack(ItemInit.HYPERFLUID_WALL_LASER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.HYPERFLUID_WALL_LASER_EMITTER_LOWERED.get()));
        items.add(new ItemStack(ItemInit.HYPERFLUID_WALL_LASER_CATCHER.get()));
        items.add(new ItemStack(ItemInit.HYPERFLUID_WALL_LASER_CATCHER_LOWERED.get()));
    }

    private static void addFizzlerItems(NonNullList<ItemStack> items) {
        items.add(new ItemStack(ItemInit.MORALITY_SENSOR_EMITTER.get()));
        items.add(new ItemStack(ItemInit.FIZZLE_PROOF_CUBE_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.DARK_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.LIGHT_DISRUPTION_FIELD_EMITTER.get()));
        items.add(new ItemStack(ItemInit.REFRACTIVE_SMOKESCREEN_FIELD_EMITTER.get()));
        items.add(new ItemStack(ItemInit.COMPRESSED_SMOKE_FIELD_EMITTER.get()));
        items.add(new ItemStack(ItemInit.FORCE_DEFLECTION_FIELD_EMITTER.get()));
        items.add(new ItemStack(ItemInit.MATTER_INQUISITION_FIELD_EMITTER.get()));
        items.add(new ItemStack(ItemInit.PHYSICS_REPULSION_FIELD_EMITTER.get()));
        items.add(new ItemStack(ItemInit.CLOSED_SOLID_FIELD_EMITTER.get()));
        items.add(new ItemStack(ItemInit.DEATH_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.LASER_FIELD_EMITTER.get()));
        items.add(new ItemStack(ItemInit.COPY_CUBE_RESET_EMITTER.get()));
        items.add(new ItemStack(ItemInit.COMBINATION_FIZZLER_EMITTER.get()));
    }

    private static void addDyedItems(NonNullList<ItemStack> items) {
        addDyedFizzlerItems(items);
        addDyedCubeItems(items);
        addDyedReflectiveGlassItems(items);

        // Dyed laser hardware belongs below the other dyed systems/cubes but above lettering.
        if (GlacierConfig.hideNonWhiteDyedLasers()) {
            for (net.minecraftforge.fml.RegistryObject<net.minecraft.item.Item> dyedLaserItem : ItemInit.getWhiteDyedLaserItemsInTabOrder()) {
                items.add(new ItemStack(dyedLaserItem.get()));
            }
        } else {
            for (net.minecraftforge.fml.RegistryObject<net.minecraft.item.Item> dyedLaserItem : ItemInit.getDyedLaserItemsInTabOrder()) {
                items.add(new ItemStack(dyedLaserItem.get()));
            }
        }

        // Lettering belongs at the bottom of the Glacier Dyed tab.
        addGlacierLetteringItemsToDyedTab(items);
    }

    private static void addDyedFizzlerItems(NonNullList<ItemStack> items) {
        items.add(new ItemStack(ItemInit.WHITE_FIZZLER_EMITTER.get()));
        if (GlacierConfig.hideNonWhiteDyedFizzlers()) return;
        items.add(new ItemStack(ItemInit.ORANGE_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.MAGENTA_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.LIGHT_BLUE_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.YELLOW_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.LIME_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.PINK_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.GRAY_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.LIGHT_GRAY_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.CYAN_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.PURPLE_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.BLUE_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.BROWN_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.GREEN_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.RED_FIZZLER_EMITTER.get()));
        items.add(new ItemStack(ItemInit.BLACK_FIZZLER_EMITTER.get()));
    }

    private static void addDyedReflectiveGlassItems(NonNullList<ItemStack> items) {
        items.add(new ItemStack(ItemInit.WHITE_STAINED_REFLECTIVE_GLASS.get()));
        if (!GlacierConfig.hideNonWhiteDyedReflectiveGlass()) {
            items.add(new ItemStack(ItemInit.ORANGE_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.MAGENTA_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.YELLOW_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.LIME_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.PINK_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.GRAY_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.CYAN_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.PURPLE_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.BLUE_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.BROWN_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.GREEN_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.RED_STAINED_REFLECTIVE_GLASS.get()));
            items.add(new ItemStack(ItemInit.BLACK_STAINED_REFLECTIVE_GLASS.get()));
        }

        items.add(new ItemStack(ItemInit.WHITE_STAINED_REFLECTIVE_GLASS_PANE.get()));
        if (GlacierConfig.hideNonWhiteDyedReflectiveGlass()) return;
        items.add(new ItemStack(ItemInit.ORANGE_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.MAGENTA_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.LIGHT_BLUE_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.YELLOW_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.LIME_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.PINK_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.GRAY_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.LIGHT_GRAY_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.CYAN_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.PURPLE_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.BLUE_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.BROWN_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.GREEN_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.RED_STAINED_REFLECTIVE_GLASS_PANE.get()));
        items.add(new ItemStack(ItemInit.BLACK_STAINED_REFLECTIVE_GLASS_PANE.get()));
    }

    private static void addDyedCubeItems(NonNullList<ItemStack> items) {
        items.add(new ItemStack(ItemInit.WHITE_CUBE.get()));
        if (!GlacierConfig.hideNonWhiteDyedCubes()) {
            items.add(new ItemStack(ItemInit.ORANGE_CUBE.get()));
            items.add(new ItemStack(ItemInit.MAGENTA_CUBE.get()));
            items.add(new ItemStack(ItemInit.LIGHT_BLUE_CUBE.get()));
            items.add(new ItemStack(ItemInit.YELLOW_CUBE.get()));
            items.add(new ItemStack(ItemInit.LIME_CUBE.get()));
            items.add(new ItemStack(ItemInit.PINK_CUBE.get()));
            items.add(new ItemStack(ItemInit.GRAY_CUBE.get()));
            items.add(new ItemStack(ItemInit.LIGHT_GRAY_CUBE.get()));
            items.add(new ItemStack(ItemInit.CYAN_CUBE.get()));
            items.add(new ItemStack(ItemInit.PURPLE_CUBE.get()));
            items.add(new ItemStack(ItemInit.BLUE_CUBE.get()));
            items.add(new ItemStack(ItemInit.BROWN_CUBE.get()));
            items.add(new ItemStack(ItemInit.GREEN_CUBE.get()));
            items.add(new ItemStack(ItemInit.RED_CUBE.get()));
            items.add(new ItemStack(ItemInit.BLACK_CUBE.get()));
        }

        // Dyed glass cubes: Glass Cube behavior plus white-laser color conversion.
        items.add(new ItemStack(ItemInit.WHITE_STAINED_GLASS_CUBE.get()));
        if (GlacierConfig.hideNonWhiteDyedGlassCubes()) return;
        items.add(new ItemStack(ItemInit.ORANGE_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.MAGENTA_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.LIGHT_BLUE_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.YELLOW_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.LIME_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.PINK_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.GRAY_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.LIGHT_GRAY_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.CYAN_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.PURPLE_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.BLUE_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.BROWN_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.GREEN_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.RED_STAINED_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.BLACK_STAINED_GLASS_CUBE.get()));
    }

    private static void addCubeItems(NonNullList<ItemStack> items) {
        // Standard / Companion family.
        items.add(new ItemStack(ItemInit.DIRTY_CUBE.get()));
        items.add(new ItemStack(ItemInit.DIRTY_COMPANION_CUBE.get()));
        items.add(new ItemStack(ItemInit.OLD_APERTURE_CUBE.get()));
        items.add(new ItemStack(ItemInit.OLD_APERTURE_COMPANION_CUBE.get()));
        items.add(new ItemStack(ItemInit.OLD_APERTURE_DIRTY_CUBE.get()));
        items.add(new ItemStack(ItemInit.OLD_APERTURE_DIRTY_COMPANION_CUBE.get()));
        items.add(new ItemStack(ItemInit.EVIL_COMPANION_CUBE.get()));

        // Fizzle-Proof family.
        items.add(new ItemStack(ItemInit.FIZZLE_PROOF_CUBE.get()));
        items.add(new ItemStack(ItemInit.DIRTY_FIZZLE_PROOF_CUBE.get()));
        items.add(new ItemStack(ItemInit.OLD_APERTURE_FIZZLE_PROOF_CUBE.get()));

        // Xoko family.
        items.add(new ItemStack(ItemInit.XOKO_CUBE.get()));
        items.add(new ItemStack(ItemInit.DIRTY_XOKO_CUBE.get()));

        // GoPro family.
        items.add(new ItemStack(ItemInit.GOPRO_CUBE.get()));
        items.add(new ItemStack(ItemInit.DIRTY_GOPRO_CUBE.get()));

        // Space family.
        items.add(new ItemStack(ItemInit.SPACE_CUBE.get()));
        items.add(new ItemStack(ItemInit.DIRTY_SPACE_CUBE.get()));
        items.add(new ItemStack(ItemInit.OLD_APERTURE_SPACE_CUBE.get()));
        items.add(new ItemStack(ItemInit.ORBIT_CUBE.get()));

        // Activator family.
        items.add(new ItemStack(ItemInit.ACTIVATOR_CUBE.get()));
        items.add(new ItemStack(ItemInit.DIRTY_ACTIVATOR_CUBE.get()));
        items.add(new ItemStack(ItemInit.OLD_APERTURE_ACTIVATOR_CUBE.get()));

        // Fire family.
        items.add(new ItemStack(ItemInit.FIRE_CUBE.get()));
        items.add(new ItemStack(ItemInit.DIRTY_FIRE_CUBE.get()));
        items.add(new ItemStack(ItemInit.OLD_APERTURE_FIRE_CUBE.get()));

        // Ice family.
        items.add(new ItemStack(ItemInit.ICE_CUBE.get()));
        items.add(new ItemStack(ItemInit.DIRTY_ICE_CUBE.get()));
        items.add(new ItemStack(ItemInit.OLD_APERTURE_ICE_CUBE.get()));

        // Water family.
        items.add(new ItemStack(ItemInit.WATER_CUBE.get()));

        // New behavior cubes.
        items.add(new ItemStack(ItemInit.ASCENSION_CUBE.get()));
        items.add(new ItemStack(ItemInit.AIR_CUBE.get()));
        items.add(new ItemStack(ItemInit.BOULDER_CUBE.get()));
        items.add(new ItemStack(ItemInit.FIZZLE_CUBE.get()));

        // Null family.
        items.add(new ItemStack(ItemInit.NULL_CUBE.get()));
        items.add(new ItemStack(ItemInit.DIRTY_NULL_CUBE.get()));

        // Special behavior cubes.
        items.add(new ItemStack(ItemInit.HOPPING_CUBE.get()));
        items.add(new ItemStack(ItemInit.BUNNY_CUBE.get()));
        items.add(new ItemStack(ItemInit.SILLY_BUNNY_CUBE.get()));
        items.add(new ItemStack(ItemInit.GRAVITY_CHANGING_CUBE.get()));
        items.add(new ItemStack(ItemInit.COPY_CUBE.get()));
        items.add(new ItemStack(ItemInit.KLEK_CUBE.get()));
        items.add(new ItemStack(ItemInit.BATTERY_CUBE.get()));

        // Varied scale / resize family.
        items.add(new ItemStack(ItemInit.QUARTER_CUBE.get()));
        items.add(new ItemStack(ItemInit.SMALL_CUBE.get()));
        items.add(new ItemStack(ItemInit.POINT_EIGHT_FIVE_CUBE.get()));
        items.add(new ItemStack(ItemInit.MEDIUM_CUBE.get()));
        items.add(new ItemStack(ItemInit.ONE_POINT_EIGHT_FIVE_CUBE.get()));
        items.add(new ItemStack(ItemInit.BIG_CUBE.get()));
        items.add(new ItemStack(ItemInit.HUGE_CUBE.get()));
        items.add(new ItemStack(ItemInit.RESIZE_CUBE.get()));
        items.add(new ItemStack(ItemInit.DIRTY_RESIZE_CUBE.get()));
        items.add(new ItemStack(ItemInit.OLD_APERTURE_RESIZE_CUBE.get()));

        // Fragile / laser-interaction glass-family cubes.
        items.add(new ItemStack(ItemInit.GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.REFLECTIVE_GLASS_CUBE.get()));
        items.add(new ItemStack(ItemInit.WIRE_MESH_CUBE.get()));
        items.add(new ItemStack(ItemInit.DIRTY_WIRE_MESH_CUBE.get()));

        // Redirection-based cubes stay at the end of the Cubes tab.
        items.add(new ItemStack(ItemInit.REDIRECTION_CUBE.get()));
        items.add(new ItemStack(ItemInit.HYPERFLUID_REDIRECTION_CUBE.get()));
        items.add(new ItemStack(ItemInit.SCHRODINGERS_CUBE.get()));
    }



    private static void addGlacierLetteringItemsToDyedTab(NonNullList<ItemStack> items) {
        addIfMissing(items, ItemInit.LETTERING_A.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_B.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_C.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_D.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_E.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_F.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_G.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_H.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_I.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_J.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_K.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_L.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_M.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_N.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_O.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_P.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_Q.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_R.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_S.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_T.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_U.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_V.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_W.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_X.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_Y.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_Z.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_A.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_B.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_C.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_D.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_E.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_F.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_G.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_H.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_I.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_J.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_K.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_L.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_M.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_N.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_O.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_P.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_Q.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_R.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_S.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_T.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_U.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_V.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_W.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_X.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_Y.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LOWERCASE_Z.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_0.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_1.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_2.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_3.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_4.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_5.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_6.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_7.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_8.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_9.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_EXCLAMATION.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_QUESTION.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_FULL_STOP.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_COMMA.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_ADDITION.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_SUBTRACT.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_EQUAL.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_UNDERSCORE.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_MIDDLESCORE.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_UPPERSCORE.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_HASHTAG.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LEFT_BRACKET.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_RIGHT_BRACKET.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LEFT_PARANTHESIS.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_RIGHT_PARANTHESIS.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LESS_THAN.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_GREATER_THAN.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_BAR.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_COLON.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_SEMICOLON.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_SLASH.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_BACKWARD_SLASH.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_LEFT_BRACE.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_RIGHT_BRACE.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_APOSTROPHE.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_QUOTATION.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_PIXEL.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_BRIGHTER_PIXEL.get().getDefaultInstance());
        addIfMissing(items, ItemInit.LETTERING_DARKER_PIXEL.get().getDefaultInstance());
    }

    private static void addIfMissing(NonNullList<ItemStack> items, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }

        for (ItemStack existing : items) {
            if (ItemStack.isSame(existing, stack)) {
                return;
            }
        }

        items.add(stack);
    }


    public static final ItemGroup LETTER_DYEING_TAB = new ItemGroup("glacier_letter_dyeing") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(Items.WHITE_DYE);
        }

        @Override
        public void fillItemList(NonNullList<ItemStack> items) {
            addLetterDyeingItems(items);
        }
    };

    public static ItemGroup letterDyeingTab() {
        return LETTER_DYEING_TAB;
    }

    private static void addLetterDyeingItems(NonNullList<ItemStack> items) {
        // First white dye is fixed quick-access for default lettering color.
        addRegistryItem(items, "minecraft:white_dye");
        addRegistryItem(items, "minecraft:paper");
        addRegistryItem(items, "minecraft:ghast_tear");
        addRegistryItem(items, "minecraft:sugar");
        addRegistryItem(items, "minecraft:snowball");
        addRegistryItem(items, "minecraft:quartz");
        addRegistryItem(items, "minecraft:prismarine_crystals");
        addRegistryItem(items, "minecraft:phantom_membrane");
        addRegistryItem(items, "minecraft:iron_ingot");
        addRegistryItem(items, "minecraft:nether_star");
        addRegistryItem(items, "minecraft:light_gray_dye");
        addRegistryItem(items, "minecraft:flint");
        addRegistryItem(items, "minecraft:gray_dye");
        addRegistryItem(items, "minecraft:clay_ball");
        addRegistryItem(items, "minecraft:gunpowder");
        addRegistryItem(items, "minecraft:netherite_ingot");
        addRegistryItem(items, "minecraft:charcoal");
        addRegistryItem(items, "minecraft:fire_charge");
        addRegistryItem(items, "minecraft:acacia_log");
        addRegistryItem(items, "minecraft:black_dye");
        addRegistryItem(items, "minecraft:obsidian");
        addRegistryItem(items, "minecraft:wither_rose");
        addRegistryItem(items, "minecraft:netherite_scrap");
        addRegistryItem(items, "minecraft:pink_tulip");
        addRegistryItem(items, "minecraft:pink_dye");
        addRegistryItem(items, "minecraft:apple");
        addRegistryItem(items, "minecraft:red_dye");
        addRegistryItem(items, "minecraft:melon_slice");
        addRegistryItem(items, "minecraft:redstone");
        addRegistryItem(items, "minecraft:nether_wart");
        addRegistryItem(items, "minecraft:fermented_spider_eye");
        addRegistryItem(items, "minecraft:nautilus_shell");
        addRegistryItem(items, "minecraft:netherrack");
        addRegistryItem(items, "minecraft:nether_brick");
        addRegistryItem(items, "minecraft:carrot");
        addRegistryItem(items, "minecraft:blaze_powder");
        addRegistryItem(items, "minecraft:orange_dye");
        addRegistryItem(items, "minecraft:tropical_fish");
        addRegistryItem(items, "cavesandcliffs:glow_berries");
        addRegistryItem(items, "cavesandcliffs:raw_copper");
        addRegistryItem(items, "minecraft:brick");
        addRegistryItem(items, "minecraft:sunflower");
        addRegistryItem(items, "minecraft:pufferfish");
        addRegistryItem(items, "minecraft:magma_cream");
        addRegistryItem(items, "cavesandcliffs:copper_ingot");
        addRegistryItem(items, "minecraft:cookie");
        addRegistryItem(items, "portalmod:bullets");
        addRegistryItem(items, "portalmod:bullet");
        addRegistryItem(items, "portal:bullets");
        addRegistryItem(items, "portal:bullet");
        addRegistryItem(items, "minecraft:pumpkin");
        addRegistryItem(items, "minecraft:acacia_planks");
        addRegistryItem(items, "minecraft:leather");
        addRegistryItem(items, "minecraft:blaze_rod");
        addRegistryItem(items, "minecraft:enchanted_golden_apple");
        addRegistryItem(items, "cavesandcliffs:raw_iron");
        addRegistryItem(items, "cavesandcliffs:raw_gold");
        addRegistryItem(items, "minecraft:yellow_dye");
        addRegistryItem(items, "minecraft:gold_ingot");
        addRegistryItem(items, "minecraft:glowstone");
        addRegistryItem(items, "minecraft:honey_bottle");
        addRegistryItem(items, "minecraft:potato");
        addRegistryItem(items, "minecraft:clock");
        addRegistryItem(items, "minecraft:totem_of_undying");
        addRegistryItem(items, "minecraft:wheat");
        addRegistryItem(items, "minecraft:birch_planks");
        addRegistryItem(items, "minecraft:end_stone");
        addRegistryItem(items, "minecraft:sponge");
        addRegistryItem(items, "minecraft:egg");
        addRegistryItem(items, "minecraft:lime_dye");
        addRegistryItem(items, "minecraft:bamboo");
        addRegistryItem(items, "minecraft:experience_bottle");
        addRegistryItem(items, "minecraft:poisonous_potato");
        addRegistryItem(items, "minecraft:scute");
        addRegistryItem(items, "minecraft:emerald");
        addRegistryItem(items, "minecraft:slime_ball");
        addRegistryItem(items, "minecraft:green_dye");
        addRegistryItem(items, "minecraft:grass_block");
        addRegistryItem(items, "minecraft:cyan_dye");
        addRegistryItem(items, "portalmod:antline");
        addRegistryItem(items, "portalmod:antlines");
        addRegistryItem(items, "portalmod:wall_antline");
        addRegistryItem(items, "portalmod:wall_antlines");
        addRegistryItem(items, "portalmod:antline_block");
        addRegistryItem(items, "portalmod:antline_item");
        addRegistryItem(items, "portal:antline");
        addRegistryItem(items, "portal:antlines");
        addRegistryItem(items, "portal:wall_antline");
        addRegistryItem(items, "portal:wall_antlines");
        addRegistryItem(items, "minecraft:prismarine_shard");
        addRegistryItem(items, "minecraft:heart_of_the_sea");
        addRegistryItem(items, "minecraft:ender_pearl");
        addRegistryItem(items, "minecraft:ender_eye");
        addRegistryItem(items, "minecraft:eye_of_ender");
        addRegistryItem(items, "minecraft:light_blue_dye");
        addRegistryItem(items, "minecraft:diamond");
        addRegistryItem(items, "minecraft:blue_dye");
        addRegistryItem(items, "minecraft:lapis_lazuli");
        addRegistryItem(items, "minecraft:purple_dye");
        addRegistryItem(items, "minecraft:crying_obsidian");
        addRegistryItem(items, "cavesandcliffs:amethyst_shard");
        addRegistryItem(items, "vanillabackport:amethyst_shard");
        addRegistryItem(items, "vanilla_backport:amethyst_shard");
        addRegistryItem(items, "backport:amethyst_shard");
        addRegistryItem(items, "minecraft:dragon_egg");
        addRegistryItem(items, "minecraft:crimson_stem");
        addRegistryItem(items, "minecraft:warped_stem");
        addRegistryItem(items, "minecraft:crimson_planks");
        addRegistryItem(items, "minecraft:warped_planks");
        addRegistryItem(items, "minecraft:magenta_dye");
        addRegistryItem(items, "minecraft:chorus_fruit");
        addRegistryItem(items, "minecraft:popped_chorus_fruit");
        addRegistryItem(items, "minecraft:shulker_shell");
        addRegistryItem(items, "minecraft:brown_dye");
        addRegistryItem(items, "minecraft:rabbit_foot");
        addRegistryItem(items, "minecraft:oak_planks");
        addRegistryItem(items, "minecraft:oak_log");
        addRegistryItem(items, "minecraft:birch_log");
        addRegistryItem(items, "minecraft:jungle_planks");
        addRegistryItem(items, "minecraft:jungle_log");
        addRegistryItem(items, "backport:pointed_dripstone");
        addRegistryItem(items, "cavesandcliffs:pointed_dripstone");
        addRegistryItem(items, "vanillabackport:pointed_dripstone");
        addRegistryItem(items, "vanilla_backport:pointed_dripstone");
        addRegistryItem(items, "minecraft:spruce_planks");
        addRegistryItem(items, "minecraft:spruce_log");
        addRegistryItem(items, "minecraft:dark_oak_planks");
        addRegistryItem(items, "minecraft:dark_oak_log");
        addRegistryItem(items, "minecraft:book");
        addRegistryItem(items, "minecraft:rotten_flesh");
        addRegistryItem(items, "minecraft:bowl");
    }

    private static void addRegistryItem(NonNullList<ItemStack> items, String id) {
        ResourceLocation location = new ResourceLocation(id);
        if (!ForgeRegistries.ITEMS.containsKey(location)) {
            return;
        }

        Item item = ForgeRegistries.ITEMS.getValue(location);
        if (item == null) {
            return;
        }

        ItemStack stack = new ItemStack(item);
        if (!stack.isEmpty()) {
            addIfMissing(items, stack);
        }
    }

}
