package net.glacier.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.glacier.Glacier;
import net.glacier.GlacierConfig;
import net.glacier.compat.GravityModCompat;
import net.glacier.network.GlacierCommandEffectNetwork;
import net.glacier.portal.TriShotPortalRuntime;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.command.ISuggestionProvider;
import net.minecraft.command.arguments.EntityArgument;
import net.minecraft.command.arguments.UUIDArgument;
import net.minecraft.command.arguments.Vec3Argument;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.state.properties.AttachFace;
import net.minecraft.util.Direction;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.commands.LowercaseEnumArgument;
import net.portalmod.common.commands.PortalCommand;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.portal.PortalColors;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portal.PortalEntity;
import net.portalmod.common.sorted.portal.PortalManager;
import net.portalmod.common.sorted.portal.PortalPlacer;
import net.portalmod.core.math.Vec3;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Mod.EventBusSubscriber(modid = Glacier.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GlacierCommand {
    private static final DynamicCommandExceptionType INVALID_FADE_DIRECTION = new DynamicCommandExceptionType(
            value -> new StringTextComponent("Unknown fade direction '" + value + "'. Use in or out."));
    private static final DynamicCommandExceptionType INVALID_COLOR = new DynamicCommandExceptionType(
            value -> new StringTextComponent("Unknown color '" + value + "'. Use a named color or hex such as #33AAFF."));

    private static final SimpleCommandExceptionType TERTIARY_OPEN_FAILED = new SimpleCommandExceptionType(
            new StringTextComponent("Failed to open Tertiary portal."));
    private static final SimpleCommandExceptionType TERTIARY_CLOSE_FAILED = new SimpleCommandExceptionType(
            new StringTextComponent("No Tertiary portal exists for that UUID."));

    private static final Map<String, Integer> COLORS = createColors();

    private GlacierCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSource> dispatcher) {
        LiteralArgumentBuilder<CommandSource> root = Commands.literal("glacier")
                .requires(source -> source.hasPermission(2))
                .executes(command -> listCommands(command.getSource()));

        root.then(Commands.literal("debug")
                .executes(command -> debug(command.getSource())));

        root.then(Commands.literal("screenshake")
                .then(Commands.argument("targeter", EntityArgument.players())
                        .then(screenShakeTypeBranch("smooth", ScreenShakeType.SMOOTH))
                        .then(screenShakeTypeBranch("rough", ScreenShakeType.ROUGH))));

        root.then(Commands.literal("fade")
                .then(Commands.argument("targeter", EntityArgument.players())
                        .then(Commands.literal("flash")
                                .then(Commands.argument("time", FloatArgumentType.floatArg(0.05F, 120.0F))
                                        .then(Commands.argument("color", StringArgumentType.greedyString())
                                                .suggests(GlacierCommand::suggestColors)
                                                .executes(GlacierCommand::flash))))
                        .then(Commands.literal("fade")
                                .then(Commands.argument("direction", StringArgumentType.word())
                                        .suggests(GlacierCommand::suggestFadeDirections)
                                        .then(Commands.argument("time", FloatArgumentType.floatArg(0.05F, 120.0F))
                                                .then(Commands.argument("color", StringArgumentType.greedyString())
                                                        .suggests(GlacierCommand::suggestColors)
                                                        .executes(command -> fade(command, FadeType.FADE))))))
                        .then(Commands.literal("smooth")
                                .then(Commands.argument("direction", StringArgumentType.word())
                                        .suggests(GlacierCommand::suggestFadeDirections)
                                        .then(Commands.argument("time", FloatArgumentType.floatArg(0.05F, 120.0F))
                                                .then(Commands.argument("color", StringArgumentType.greedyString())
                                                        .suggests(GlacierCommand::suggestColors)
                                                        .executes(command -> fade(command, FadeType.SMOOTH))))))));

        dispatcher.register(root);
        registerTriShotPortalCommandExtensions(dispatcher);
    }

    /** Adds a real Tertiary branch to PortalMod's existing /portal command without replacing its command class. */
    private static void registerTriShotPortalCommandExtensions(CommandDispatcher<CommandSource> dispatcher) {
        LiteralArgumentBuilder<CommandSource> portalRoot = Commands.literal("portal")
                .requires(source -> source.hasPermission(2));

        portalRoot.then(Commands.literal("open")
                .then(Commands.argument("uuid", UUIDArgument.uuid())
                        .then(Commands.literal("tertiary")
                                .then(Commands.argument("color", LowercaseEnumArgument.enumArgument(PortalColors.class))
                                        .then(Commands.argument("pos", Vec3Argument.vec3())
                                                .then(Commands.argument("face", LowercaseEnumArgument.enumArgument(AttachFace.class))
                                                        .then(Commands.argument("direction", LowercaseEnumArgument.enumArgument(PortalCommand.HorizontalDirection.class))
                                                                .executes(GlacierCommand::openTertiaryPortal))))))));

        portalRoot.then(Commands.literal("close")
                .then(Commands.argument("uuid", UUIDArgument.uuid())
                        .then(Commands.literal("tertiary")
                                .executes(GlacierCommand::closeTertiaryPortal))));

        dispatcher.register(portalRoot);
    }

    private static int openTertiaryPortal(CommandContext<CommandSource> command) throws CommandSyntaxException {
        CommandSource source = command.getSource();
        UUID root = UUIDArgument.getUuid(command, "uuid");
        PortalColors color = command.getArgument("color", PortalColors.class);
        Vector3d position = Vec3Argument.getVec3(command, "pos");
        AttachFace face = command.getArgument("face", AttachFace.class);
        PortalCommand.HorizontalDirection direction = command.getArgument("direction", PortalCommand.HorizontalDirection.class);

        TriShotPortalRuntime.registerServerRootAndBroadcast(root);
        boolean wall = face == AttachFace.WALL;
        PortalEntity result = PortalPlacer.placePortal(
                source.getLevel(),
                PortalEnd.PRIMARY,
                color.name().toLowerCase(Locale.ROOT),
                TriShotPortalRuntime.companionUuid(root),
                new Vec3(position),
                wall ? direction.toDirection() : face == AttachFace.FLOOR ? Direction.UP : Direction.DOWN,
                wall ? Direction.UP : direction.toDirection(),
                false,
                null,
                null
        );

        if (result == null) {
            throw TERTIARY_OPEN_FAILED.create();
        }

        source.sendSuccess(new StringTextComponent("Opened Tertiary portal."), true);
        return 1;
    }

    private static int closeTertiaryPortal(CommandContext<CommandSource> command) throws CommandSyntaxException {
        CommandSource source = command.getSource();
        UUID root = UUIDArgument.getUuid(command, "uuid");
        PortalEntity portal = PortalManager.getInstance().get(TriShotPortalRuntime.companionUuid(root), PortalEnd.PRIMARY);
        if (portal == null || !portal.isAlive()) {
            throw TERTIARY_CLOSE_FAILED.create();
        }

        portal.remove();
        source.sendSuccess(new StringTextComponent("Closed Tertiary portal."), true);
        return 1;
    }

    private static int listCommands(CommandSource source) {
        source.sendSuccess(new StringTextComponent("Glacier commands:").withStyle(TextFormatting.AQUA), false);
        source.sendSuccess(new StringTextComponent("/glacier debug").withStyle(TextFormatting.GRAY), false);
        source.sendSuccess(new StringTextComponent("/glacier screenshake <targeter> <smooth|rough> <strength> <length> [speed]").withStyle(TextFormatting.GRAY), false);
        source.sendSuccess(new StringTextComponent("/glacier fade <targeter> flash <time> <color>").withStyle(TextFormatting.GRAY), false);
        source.sendSuccess(new StringTextComponent("/glacier fade <targeter> <fade|smooth> <in|out> <time> <color>").withStyle(TextFormatting.GRAY), false);
        return 1;
    }

    private static int debug(CommandSource source) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrException();
        Vector3d position = player.position();
        Vector3d velocity = player.getDeltaMovement();
        Direction gravity = GravityModCompat.getDirection(player);
        double gravityStrength = GravityModCompat.getStrength(player);
        int nearbyCubes = player.level.getEntitiesOfClass(Cube.class,
                player.getBoundingBox().inflate(32.0D), cube -> cube != null && cube.isAlive()).size();

        source.sendSuccess(new StringTextComponent("Glacier debug").withStyle(TextFormatting.AQUA), false);
        source.sendSuccess(new StringTextComponent(String.format(Locale.ROOT,
                "Position: %.3f, %.3f, %.3f | Dimension: %s",
                position.x, position.y, position.z, player.level.dimension().location())), false);
        source.sendSuccess(new StringTextComponent(String.format(Locale.ROOT,
                "Velocity: %.4f, %.4f, %.4f",
                velocity.x, velocity.y, velocity.z)), false);
        source.sendSuccess(new StringTextComponent(String.format(Locale.ROOT,
                "Gravity: %s @ %.3fx",
                gravity.getName().toUpperCase(Locale.ROOT), gravityStrength)), false);
        source.sendSuccess(new StringTextComponent("Model-based cube collisions: "
                + (GlacierConfig.modelBasedCubeCollisionsEnabled() ? "ON" : "OFF")), false);
        source.sendSuccess(new StringTextComponent("Nearby loaded Cubes (32 blocks): " + nearbyCubes), false);
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSource> screenShakeTypeBranch(String literal, ScreenShakeType type) {
        return Commands.literal(literal)
                .then(Commands.argument("strength", FloatArgumentType.floatArg(0.0F, 30.0F))
                        .then(Commands.argument("length", FloatArgumentType.floatArg(0.05F, 60.0F))
                                .executes(command -> screenShake(command, type, 1.0F))
                                .then(Commands.argument("speed", FloatArgumentType.floatArg(0.05F, 10.0F))
                                        .executes(command -> screenShake(command, type,
                                                FloatArgumentType.getFloat(command, "speed"))))));
    }

    private static int screenShake(CommandContext<CommandSource> command, ScreenShakeType type, float speed) throws CommandSyntaxException {
        Collection<ServerPlayerEntity> targets = EntityArgument.getPlayers(command, "targeter");
        float strength = FloatArgumentType.getFloat(command, "strength");
        float seconds = FloatArgumentType.getFloat(command, "length");
        int ticks = Math.max(1, Math.round(seconds * 20.0F));
        long seed = command.getSource().getLevel().getGameTime();

        for (ServerPlayerEntity player : targets) {
            GlacierCommandEffectNetwork.sendScreenShake(player, type.networkId, strength, ticks, speed,
                    seed ^ player.getUUID().getLeastSignificantBits());
        }

        command.getSource().sendSuccess(new StringTextComponent(String.format(Locale.ROOT,
                "%s screenshake sent to %d player%s: %.2f strength, %.2fs, %.2fx speed.",
                type.displayName, targets.size(), targets.size() == 1 ? "" : "s", strength, seconds, speed)), true);
        return targets.size();
    }

    private static int flash(CommandContext<CommandSource> command) throws CommandSyntaxException {
        Collection<ServerPlayerEntity> targets = EntityArgument.getPlayers(command, "targeter");
        float seconds = FloatArgumentType.getFloat(command, "time");
        int rgb = parseColor(StringArgumentType.getString(command, "color"));
        int ticks = Math.max(1, Math.round(seconds * 20.0F));

        for (ServerPlayerEntity player : targets) {
            GlacierCommandEffectNetwork.sendFade(player, FadeDirection.IN.networkId, FadeType.FLASH.networkId, ticks, rgb);
        }

        command.getSource().sendSuccess(new StringTextComponent(String.format(Locale.ROOT,
                "Flash sent to %d player%s for %.2fs using #%06X.",
                targets.size(), targets.size() == 1 ? "" : "s", seconds, rgb)), true);
        return targets.size();
    }

    private static int fade(CommandContext<CommandSource> command, FadeType type) throws CommandSyntaxException {
        Collection<ServerPlayerEntity> targets = EntityArgument.getPlayers(command, "targeter");
        FadeDirection direction = parseFadeDirection(StringArgumentType.getString(command, "direction"));
        float seconds = FloatArgumentType.getFloat(command, "time");
        int rgb = parseColor(StringArgumentType.getString(command, "color"));
        int ticks = Math.max(1, Math.round(seconds * 20.0F));

        for (ServerPlayerEntity player : targets) {
            GlacierCommandEffectNetwork.sendFade(player, direction.networkId, type.networkId, ticks, rgb);
        }

        command.getSource().sendSuccess(new StringTextComponent(String.format(Locale.ROOT,
                "%s %s sent to %d player%s for %.2fs using #%06X.",
                type.displayName, direction.displayName, targets.size(), targets.size() == 1 ? "" : "s", seconds, rgb)), true);
        return targets.size();
    }


    private static FadeDirection parseFadeDirection(String value) throws CommandSyntaxException {
        if (value != null) {
            for (FadeDirection direction : FadeDirection.values()) {
                if (direction.commandName.equalsIgnoreCase(value.trim())) {
                    return direction;
                }
            }
        }
        throw INVALID_FADE_DIRECTION.create(value);
    }

    private static int parseColor(String raw) throws CommandSyntaxException {
        String value = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1).trim();
        }
        Integer named = COLORS.get(value);
        if (named != null) {
            return named;
        }

        String hex = value;
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        } else if (hex.startsWith("0x")) {
            hex = hex.substring(2);
        }
        if (hex.matches("[0-9a-f]{6}")) {
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        }
        throw INVALID_COLOR.create(raw);
    }

    private static CompletableFuture<Suggestions> suggestFadeDirections(CommandContext<CommandSource> context, SuggestionsBuilder builder) {
        return ISuggestionProvider.suggest(Arrays.asList("in", "out"), builder);
    }

    private static CompletableFuture<Suggestions> suggestColors(CommandContext<CommandSource> context, SuggestionsBuilder builder) {
        return ISuggestionProvider.suggest(COLORS.keySet(), builder);
    }

    private static Map<String, Integer> createColors() {
        Map<String, Integer> colors = new LinkedHashMap<>();
        colors.put("black", 0x000000);
        colors.put("white", 0xFFFFFF);
        colors.put("red", 0xFF5555);
        colors.put("dark_red", 0xAA0000);
        colors.put("orange", 0xFFAA00);
        colors.put("yellow", 0xFFFF55);
        colors.put("green", 0x55FF55);
        colors.put("dark_green", 0x00AA00);
        colors.put("lime", 0x55FF55);
        colors.put("aqua", 0x55FFFF);
        colors.put("cyan", 0x00AAAA);
        colors.put("dark_aqua", 0x00AAAA);
        colors.put("blue", 0x5555FF);
        colors.put("dark_blue", 0x0000AA);
        colors.put("purple", 0xAA00AA);
        colors.put("dark_purple", 0xAA00AA);
        colors.put("pink", 0xFF55FF);
        colors.put("gray", 0xAAAAAA);
        colors.put("dark_gray", 0x555555);
        return colors;
    }

    private enum ScreenShakeType {
        ROUGH(0, "Rough"),
        SMOOTH(1, "Smooth");

        private final int networkId;
        private final String displayName;

        ScreenShakeType(int networkId, String displayName) {
            this.networkId = networkId;
            this.displayName = displayName;
        }
    }

    private enum FadeDirection {
        IN("in", "fade-in", 0),
        OUT("out", "fade-out", 1);

        private final String commandName;
        private final String displayName;
        private final int networkId;

        FadeDirection(String commandName, String displayName, int networkId) {
            this.commandName = commandName;
            this.displayName = displayName;
            this.networkId = networkId;
        }
    }

    private enum FadeType {
        FLASH("flash", "Flash", 0),
        FADE("fade", "Fade", 1),
        SMOOTH("smooth", "Smooth", 2);

        private final String commandName;
        private final String displayName;
        private final int networkId;

        FadeType(String commandName, String displayName, int networkId) {
            this.commandName = commandName;
            this.displayName = displayName;
            this.networkId = networkId;
        }
    }
}
