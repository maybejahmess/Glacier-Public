package net.glacier.init;

import net.minecraft.world.GameRules;
import net.minecraftforge.fml.network.PacketDistributor;
import net.portalmod.core.init.PacketInit;
import net.portalmod.core.packet.SUpdateBooleanGameRulePacket;
import net.portalmod.mixins.accessors.BooleanValueAccessor;

/** Glacier gamerules. */
public final class GameRuleInit {
    /** Vanilla-style laser damage toggle. */
    public static final GameRules.RuleKey<GameRules.BooleanValue> DO_LASER_DAMAGE = GameRules.register(
            "doLaserDamage",
            GameRules.Category.PLAYER,
            BooleanValueAccessor.pmCreate(true, (server, value) -> {})
    );

    /** Cube crush damage toggle. */
    public static final GameRules.RuleKey<GameRules.BooleanValue> DO_CUBE_DAMAGE = GameRules.register(
            "doCubeDamage",
            GameRules.Category.PLAYER,
            BooleanValueAccessor.pmCreate(false, (server, value) -> {})
    );

    /** Player head collision toggle for cubes. */
    public static final GameRules.RuleKey<GameRules.BooleanValue> CUBE_HEAD_COLLISION = registerSyncedBoolean(
            "cubeHeadCollision",
            GameRules.Category.PLAYER,
            false
    );


    /** Model-collision cube-hop exploit toggle. */
    public static final GameRules.RuleKey<GameRules.BooleanValue> DO_CUBE_HOPPING = registerSyncedBoolean(
            "doCubeHopping",
            GameRules.Category.PLAYER,
            false
    );

    /** Laser item burning toggle. */
    public static final GameRules.RuleKey<GameRules.BooleanValue> DO_LASER_ITEM_BURNING = GameRules.register(
            "doLaserItemBurning",
            GameRules.Category.DROPS,
            BooleanValueAccessor.pmCreate(true, (server, value) -> {})
    );


    /** Orbit-release gravity retention toggle. */
    public static final GameRules.RuleKey<GameRules.BooleanValue> KEEP_ORBIT_GRAVITY = GameRules.register(
            "keepOrbitGravity",
            GameRules.Category.MISC,
            BooleanValueAccessor.pmCreate(true, (server, value) -> {})
    );

    /** Optional dyed reflective-glass laser tinting. */
    public static final GameRules.RuleKey<GameRules.BooleanValue> DO_REFLECTIVE_GLASS_TINTING = registerSyncedBoolean(
            "doReflectiveGlassTinting",
            GameRules.Category.MISC,
            false
    );

    /** Allows a laser to be recolored more than once after leaving its emitter. */
    public static final GameRules.RuleKey<GameRules.BooleanValue> DO_LASER_RECOLORING = registerSyncedBoolean(
            "doLaserRecoloring",
            GameRules.Category.MISC,
            false
    );


    /** Allows the legacy Antline duplicate/ghost-branch behavior that Glacier normally patches out. */
    public static final GameRules.RuleKey<GameRules.BooleanValue> ALLOW_ANTLINE_DUPLICATION = registerSyncedBoolean(
            "allowAntlineDuplication",
            GameRules.Category.MISC,
            false
    );


    private static GameRules.RuleKey<GameRules.BooleanValue> registerSyncedBoolean(
            String name,
            GameRules.Category category,
            boolean defaultValue) {
        GameRules.RuleKey<GameRules.BooleanValue> key = GameRules.register(
                name,
                category,
                BooleanValueAccessor.pmCreate(defaultValue, (server, value) ->
                        PacketInit.INSTANCE.send(
                                PacketDistributor.ALL.noArg(),
                                new SUpdateBooleanGameRulePacket(name, value.get())))
        );

        // Reuse PortalMod's existing boolean-gamerule packet and client lookup.
        net.portalmod.core.init.GameRuleInit.REGISTRY.put(name, key);
        return key;
    }

    private GameRuleInit() {
    }

    public static void init() {
        // Empty.
    }
}
