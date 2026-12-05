package net.glacier.init;

import net.glacier.Glacier;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class SoundInit {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, Glacier.MODID);

    public static final RegistryObject<SoundEvent> MORALITY_SENSOR_BELL = SOUND_EVENTS.register(
            "morality_sensitivity_sensor.bell",
            () -> new SoundEvent(new ResourceLocation(Glacier.MODID, "morality_sensitivity_sensor.bell")));

    public static final RegistryObject<SoundEvent> UWU = SOUND_EVENTS.register(
            "cube.uwu",
            () -> new SoundEvent(new ResourceLocation(Glacier.MODID, "cube.uwu")));

    public static final RegistryObject<SoundEvent> LASER_EMITTER_ACTIVATE = SOUND_EVENTS.register(
            "laser/emitter_activate",
            () -> new SoundEvent(new ResourceLocation(Glacier.MODID, "laser/emitter_activate")));

    public static final RegistryObject<SoundEvent> LASER_NODE_ACTIVATE = SOUND_EVENTS.register(
            "laser/node_activate",
            () -> new SoundEvent(new ResourceLocation(Glacier.MODID, "laser/node_activate")));

    public static final RegistryObject<SoundEvent> LASER_NODE_DEACTIVATE = SOUND_EVENTS.register(
            "laser/node_deactivate",
            () -> new SoundEvent(new ResourceLocation(Glacier.MODID, "laser/node_deactivate")));


    public static final RegistryObject<SoundEvent> LASER_BEAM_MUSIC = SOUND_EVENTS.register(
            "laser/beam_music",
            () -> new SoundEvent(new ResourceLocation(Glacier.MODID, "laser/beam_music")));

    public static final RegistryObject<SoundEvent> LASER_NODE_MUSIC = SOUND_EVENTS.register(
            "laser/node_music",
            () -> new SoundEvent(new ResourceLocation(Glacier.MODID, "laser/node_music")));

    public static final RegistryObject<SoundEvent> LASER_TRIPLE_SOUND_1 = SOUND_EVENTS.register(
            "laser/triple_laser_sound_demo_1",
            () -> new SoundEvent(new ResourceLocation(Glacier.MODID, "laser/triple_laser_sound_demo_1")));

    public static final RegistryObject<SoundEvent> LASER_TRIPLE_SOUND_2 = SOUND_EVENTS.register(
            "laser/triple_laser_sound_demo_2",
            () -> new SoundEvent(new ResourceLocation(Glacier.MODID, "laser/triple_laser_sound_demo_2")));

    public static final RegistryObject<SoundEvent> LASER_TRIPLE_SOUND_3 = SOUND_EVENTS.register(
            "laser/triple_laser_sound_demo_3",
            () -> new SoundEvent(new ResourceLocation(Glacier.MODID, "laser/triple_laser_sound_demo_3")));

    public static final RegistryObject<SoundEvent> TURRET_VOICE_ACTIVE = register("turret.voice.active");
    public static final RegistryObject<SoundEvent> TURRET_VOICE_AUTOSEARCH = register("turret.voice.autosearch");
    public static final RegistryObject<SoundEvent> TURRET_VOICE_DEPLOY = register("turret.voice.deploy");
    public static final RegistryObject<SoundEvent> TURRET_VOICE_DISABLED = register("turret.voice.disabled");
    public static final RegistryObject<SoundEvent> TURRET_VOICE_FIZZLER = register("turret.voice.fizzler");
    public static final RegistryObject<SoundEvent> TURRET_VOICE_PICKUP = register("turret.voice.pickup");
    public static final RegistryObject<SoundEvent> TURRET_VOICE_RETIRE = register("turret.voice.retire");
    public static final RegistryObject<SoundEvent> TURRET_VOICE_SEARCH = register("turret.voice.search");
    public static final RegistryObject<SoundEvent> TURRET_VOICE_TIPPED = register("turret.voice.tipped");
    public static final RegistryObject<SoundEvent> TURRET_VOICE_LAUNCHED = register("turret.voice.launched");
    public static final RegistryObject<SoundEvent> TURRET_VOICE_SHOT_BY_LASER = register("turret.voice.shot_by_laser");

    private static RegistryObject<SoundEvent> register(String id) {
        return SOUND_EVENTS.register(id, () -> new SoundEvent(new ResourceLocation(Glacier.MODID, id)));
    }
}
