package net.glacier;

import net.glacier.event.BaseStorageCubeDyeEventHandler;
import net.glacier.event.CombinationFizzlerCrouchInteractEventHandler;
import net.glacier.event.CubeLavaImmunityEventHandler;
import net.glacier.event.DyeableStarterRedyeEventHandler;
import net.glacier.init.BlockInit;
import net.glacier.init.CriteriaTriggerInit;
import net.glacier.init.EntityInit;
import net.glacier.init.GameRuleInit;
import net.glacier.init.ItemInit;
import net.glacier.init.ParticleInit;
import net.glacier.init.RecipeInit;
import net.glacier.init.SoundInit;
import net.glacier.init.TileEntityTypeInit;
import net.glacier.item.GlacierCubeItem;
import net.glacier.item.GlacierSpawnEggItem;
import net.glacier.network.GlacierNetwork;
import net.glacier.network.GlacierCommandEffectNetwork;
import net.glacier.network.ClipbrushNetwork;
import net.glacier.network.IcePickNetwork;
import net.glacier.network.AntlineIndicatorOutputNetwork;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.lettering.LetteringNetwork;
import net.portalmod.common.sorted.turret.TurretEntity;

@Mod(Glacier.MODID)
public class Glacier {

    public static final String MODID = "glacier";
    private static final Logger LOGGER = LogManager.getLogger();

    public Glacier() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, GlacierConfig.CLIENT_SPEC, "glacier-client.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, GlacierConfig.COMMON_SPEC, "glacier-common.toml");

        BlockInit.BLOCKS.register(bus);
        ItemInit.ITEMS.register(bus);
        EntityInit.ENTITIES.register(bus);
        TileEntityTypeInit.TILE_ENTITY_TYPES.register(bus);
        SoundInit.SOUND_EVENTS.register(bus);
        RecipeInit.RECIPE_SERIALIZERS.register(bus);
        ParticleInit.PARTICLES.register(bus);
        LetteringNetwork.register();
        GlacierNetwork.register();
        GlacierCommandEffectNetwork.register();
        IcePickNetwork.register();
        AntlineIndicatorOutputNetwork.register();
        ClipbrushNetwork.register();
        GameRuleInit.init();
        CriteriaTriggerInit.init();

        bus.addListener(this::entityAttributes);
        bus.addGenericListener(EntityType.class, this::onRegisterSpawnEggs);

        // MissingMappings is fired on the main Forge event bus in 1.16.x, not the mod-loading bus.
        MinecraftForge.EVENT_BUS.addGenericListener(Block.class, this::onMissingBlockMappings);
        MinecraftForge.EVENT_BUS.addGenericListener(Item.class, this::onMissingItemMappings);
        MinecraftForge.EVENT_BUS.addGenericListener(EntityType.class, this::onMissingEntityMappings);

        MinecraftForge.EVENT_BUS.register(BaseStorageCubeDyeEventHandler.class);
        MinecraftForge.EVENT_BUS.register(CombinationFizzlerCrouchInteractEventHandler.class);
        MinecraftForge.EVENT_BUS.register(CubeLavaImmunityEventHandler.class);
        MinecraftForge.EVENT_BUS.register(DyeableStarterRedyeEventHandler.class);
    }


    private void onRegisterSpawnEggs(final RegistryEvent.Register<EntityType<?>> event) {
        GlacierCubeItem.register();
        GlacierSpawnEggItem.register();
    }


    /** Registry rename compatibility: preserve worlds from both historical gel IDs without registering duplicate aliases. */
    private void onMissingBlockMappings(final RegistryEvent.MissingMappings<Block> event) {
        for (RegistryEvent.MissingMappings.Mapping<Block> mapping : event.getMappings(MODID)) {
            if ("sticky_gel".equals(mapping.key.getPath()) || "adhesive_gel".equals(mapping.key.getPath())) {
                LOGGER.info("[Glacier] Remapping legacy block {} -> glacier:cohesion_gel", mapping.key);
                mapping.remap(BlockInit.COHESION_GEL.get());
            }
        }
    }

    private void onMissingItemMappings(final RegistryEvent.MissingMappings<Item> event) {
        for (RegistryEvent.MissingMappings.Mapping<Item> mapping : event.getMappings(MODID)) {
            if ("sticky_gel".equals(mapping.key.getPath()) || "adhesive_gel".equals(mapping.key.getPath())) {
                LOGGER.info("[Glacier] Remapping legacy item {} -> glacier:cohesion_gel", mapping.key);
                mapping.remap(ItemInit.COHESION_GEL.get());
            } else if ("ama_bunny_cube".equals(mapping.key.getPath())) {
                LOGGER.info("[Glacier] Remapping legacy item {} -> glacier:silly_bunny_cube", mapping.key);
                mapping.remap(ItemInit.SILLY_BUNNY_CUBE.get());
            }
        }
    }

    /** Entity registry rename compatibility. */
    private void onMissingEntityMappings(final RegistryEvent.MissingMappings<EntityType<?>> event) {
        for (RegistryEvent.MissingMappings.Mapping<EntityType<?>> mapping : event.getMappings(MODID)) {
            if ("ama_bunny_cube".equals(mapping.key.getPath())) {
                LOGGER.info("[Glacier] Remapping legacy entity {} -> glacier:silly_bunny_cube", mapping.key);
                mapping.remap(EntityInit.SILLY_BUNNY_CUBE.get());
            }
        }
    }


    private void entityAttributes(EntityAttributeCreationEvent event) {
        // Every Glacier Cube uses PortalMod's same immutable base attribute map. Building
        // that identical map 101 times during mod loading creates avoidable startup work.
        AttributeModifierMap cubeAttributes = Cube.createAttributes().build();
        AttributeModifierMap turretAttributes = TurretEntity.createAttributes().build();
        event.put(EntityInit.COPY_CUBE.get(), cubeAttributes);
        event.put(EntityInit.KLEK_CUBE.get(), cubeAttributes);
        event.put(EntityInit.BATTERY_CUBE.get(), cubeAttributes);
        event.put(EntityInit.COPY_CUBE_5S.get(), cubeAttributes);
        event.put(EntityInit.COPY_CUBE_10S.get(), cubeAttributes);
        event.put(EntityInit.COPY_CUBE_15S.get(), cubeAttributes);
        event.put(EntityInit.COPY_CUBE_20S.get(), cubeAttributes);
        event.put(EntityInit.COPY_CUBE_30S.get(), cubeAttributes);
        event.put(EntityInit.PERMANENT_COPY_CUBE.get(), cubeAttributes);
        event.put(EntityInit.BATTERY_CUBE_5S.get(), cubeAttributes);
        event.put(EntityInit.BATTERY_CUBE_10S.get(), cubeAttributes);
        event.put(EntityInit.BATTERY_CUBE_15S.get(), cubeAttributes);
        event.put(EntityInit.BATTERY_CUBE_20S.get(), cubeAttributes);
        event.put(EntityInit.BATTERY_CUBE_30S.get(), cubeAttributes);
        event.put(EntityInit.BATTERY_CUBE_60S.get(), cubeAttributes);
        event.put(EntityInit.WHITE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.ORANGE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.MAGENTA_CUBE.get(), cubeAttributes);
        event.put(EntityInit.LIGHT_BLUE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.YELLOW_CUBE.get(), cubeAttributes);
        event.put(EntityInit.LIME_CUBE.get(), cubeAttributes);
        event.put(EntityInit.PINK_CUBE.get(), cubeAttributes);
        event.put(EntityInit.GRAY_CUBE.get(), cubeAttributes);
        event.put(EntityInit.LIGHT_GRAY_CUBE.get(), cubeAttributes);
        event.put(EntityInit.CYAN_CUBE.get(), cubeAttributes);
        event.put(EntityInit.PURPLE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.BLUE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.BROWN_CUBE.get(), cubeAttributes);
        event.put(EntityInit.GREEN_CUBE.get(), cubeAttributes);
        event.put(EntityInit.RED_CUBE.get(), cubeAttributes);
        event.put(EntityInit.BLACK_CUBE.get(), cubeAttributes);
        event.put(EntityInit.GRIND_TURRET.get(), turretAttributes);
        event.put(EntityInit.INCENDIARY_TURRET.get(), turretAttributes);
        event.put(EntityInit.DIRTY_CUBE.get(), cubeAttributes);
        event.put(EntityInit.REDIRECTION_CUBE.get(), cubeAttributes);
        event.put(EntityInit.HYPERFLUID_REDIRECTION_CUBE.get(), cubeAttributes);
        event.put(EntityInit.SCHRODINGERS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.WHITE_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.ORANGE_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.MAGENTA_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.LIGHT_BLUE_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.YELLOW_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.LIME_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.PINK_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.GRAY_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.LIGHT_GRAY_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.CYAN_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.PURPLE_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.BLUE_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.BROWN_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.GREEN_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.RED_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.BLACK_STAINED_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.REFLECTIVE_GLASS_CUBE.get(), cubeAttributes);
        event.put(EntityInit.WIRE_MESH_CUBE.get(), cubeAttributes);
        event.put(EntityInit.DIRTY_WIRE_MESH_CUBE.get(), cubeAttributes);
        event.put(EntityInit.DIRTY_COMPANION_CUBE.get(), cubeAttributes);
        event.put(EntityInit.OLD_APERTURE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.OLD_APERTURE_COMPANION_CUBE.get(), cubeAttributes);
        event.put(EntityInit.OLD_APERTURE_DIRTY_CUBE.get(), cubeAttributes);
        event.put(EntityInit.OLD_APERTURE_DIRTY_COMPANION_CUBE.get(), cubeAttributes);
        event.put(EntityInit.EVIL_COMPANION_CUBE.get(), cubeAttributes);
        event.put(EntityInit.FIZZLE_PROOF_CUBE.get(), cubeAttributes);
        event.put(EntityInit.DIRTY_FIZZLE_PROOF_CUBE.get(), cubeAttributes);
        event.put(EntityInit.FIRE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.DIRTY_FIRE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.ICE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.DIRTY_ICE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.WATER_CUBE.get(), cubeAttributes);
        event.put(EntityInit.ASCENSION_CUBE.get(), cubeAttributes);
        event.put(EntityInit.AIR_CUBE.get(), cubeAttributes);
        event.put(EntityInit.BOULDER_CUBE.get(), cubeAttributes);
        event.put(EntityInit.FIZZLE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.NULL_CUBE.get(), cubeAttributes);
        event.put(EntityInit.DIRTY_NULL_CUBE.get(), cubeAttributes);
        event.put(EntityInit.QUARTER_CUBE.get(), cubeAttributes);
        event.put(EntityInit.SMALL_CUBE.get(), cubeAttributes);
        event.put(EntityInit.POINT_EIGHT_FIVE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.MEDIUM_CUBE.get(), cubeAttributes);
        event.put(EntityInit.ONE_POINT_EIGHT_FIVE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.BIG_CUBE.get(), cubeAttributes);
        event.put(EntityInit.HUGE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.RESIZE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.DIRTY_RESIZE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.ACTIVATOR_CUBE.get(), cubeAttributes);
        event.put(EntityInit.DIRTY_ACTIVATOR_CUBE.get(), cubeAttributes);
        event.put(EntityInit.XOKO_CUBE.get(), cubeAttributes);
        event.put(EntityInit.DIRTY_XOKO_CUBE.get(), cubeAttributes);
        event.put(EntityInit.GOPRO_CUBE.get(), cubeAttributes);
        event.put(EntityInit.DIRTY_GOPRO_CUBE.get(), cubeAttributes);
        event.put(EntityInit.SPACE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.DIRTY_SPACE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.ORBIT_CUBE.get(), cubeAttributes);
        event.put(EntityInit.GRAVITY_CHANGING_CUBE.get(), cubeAttributes);
        event.put(EntityInit.HOPPING_CUBE.get(), cubeAttributes);
        event.put(EntityInit.BUNNY_CUBE.get(), cubeAttributes);
        event.put(EntityInit.SILLY_BUNNY_CUBE.get(), cubeAttributes);
        event.put(EntityInit.OLD_APERTURE_FIZZLE_PROOF_CUBE.get(), cubeAttributes);
        event.put(EntityInit.OLD_APERTURE_SPACE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.OLD_APERTURE_RESIZE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.OLD_APERTURE_ACTIVATOR_CUBE.get(), cubeAttributes);
        event.put(EntityInit.OLD_APERTURE_FIRE_CUBE.get(), cubeAttributes);
        event.put(EntityInit.OLD_APERTURE_ICE_CUBE.get(), cubeAttributes);    }
}
