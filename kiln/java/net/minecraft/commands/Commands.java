package net.minecraft.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.PermissionSetSupplier;
import net.minecraft.server.permissions.Permissions;

/**
 * Kiln's stand-in for {@code Commands}: the server's commands. The game's own are Horizon's; this dispatcher holds the
 * Java mods', made as the game makes its own (Fabric's {@code CommandRegistrationCallback} in the constructor), and runs
 * a player's command that is one of them ({@link kiln.ServerCommands}).
 */
public class Commands {
    public static final String COMMAND_PREFIX = "/";
    public static final PermissionCheck LEVEL_ALL = PermissionCheck.AlwaysPass.INSTANCE;
    public static final PermissionCheck LEVEL_MODERATORS = new PermissionCheck.Require(Permissions.COMMANDS_MODERATOR);
    public static final PermissionCheck LEVEL_GAMEMASTERS = new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER);
    public static final PermissionCheck LEVEL_ADMINS = new PermissionCheck.Require(Permissions.COMMANDS_ADMIN);
    public static final PermissionCheck LEVEL_OWNERS = new PermissionCheck.Require(Permissions.COMMANDS_OWNER);

    private final CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();

    public Commands(CommandSelection selection, CommandBuildContext context) {
        CommandRegistrationCallback.EVENT.invoker().register(dispatcher, context, selection);
    }

    public CommandDispatcher<CommandSourceStack> getDispatcher() {
        return dispatcher;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> literal(String name) {
        return LiteralArgumentBuilder.literal(name);
    }

    public static <T> RequiredArgumentBuilder<CommandSourceStack, T> argument(String name, ArgumentType<T> type) {
        return RequiredArgumentBuilder.argument(name, type);
    }

    public static <T extends PermissionSetSupplier> PermissionProviderCheck<T> hasPermission(PermissionCheck check) {
        return new PermissionProviderCheck<>(check);
    }

    /** A command with or without its slash, as the game takes one. */
    public static String trimOptionalPrefix(String command) {
        return command.startsWith(COMMAND_PREFIX) ? command.substring(1) : command;
    }

    /**
     * Runs {@code command} (its slash optional) as {@code source}: one of the Java mods' ({@link kiln.ServerCommands}),
     * or else the game's own (a data pack's {@code function}, {@code give}, ...), which the game runs once the mod's
     * code is done, as the call's player at the source's place, with the source's operator level and, when the
     * source is silent, without its feedback (a {@code command} effect, D-250). Standby runs its functions so.
     */
    public void performPrefixedCommand(CommandSourceStack source, String command) {
        String line = trimOptionalPrefix(command).strip();
        String name = line.split(" ", 2)[0];
        if (line.isEmpty() || dispatcher.getRoot().getChild(name) != null) {
            kiln.ServerCommands.perform(dispatcher, source, line);
            return;
        }
        net.minecraft.world.phys.Vec3 at = source.getPosition();
        net.minecraft.world.phys.Vec2 facing = source.getRotation();
        if (at == null || facing == null || !Double.isFinite(at.x) || !Double.isFinite(at.y) || !Double.isFinite(at.z)) {
            kiln.Native.log("a mod's game command /" + line + " has no place to run at; not run");
            return;
        }
        String level = source.getLevel() == null ? "minecraft:overworld"
                : source.getLevel().dimension().identifier().toString();
        kiln.Server.effect("command " + level + " " + kiln$operatorLevel(source.permissions()) + " "
                + (source.isSilent() ? 1 : 0) + " " + at.x + " " + at.y + " " + at.z + " " + facing.y + " " + facing.x
                + " " + line.replace('\n', ' '));
    }

    /** The highest operator level {@code permissions} grants, 0 to 4. */
    private static int kiln$operatorLevel(net.minecraft.server.permissions.PermissionSet permissions) {
        if (permissions == null) {
            return 0;
        }
        net.minecraft.server.permissions.PermissionLevel[] levels = net.minecraft.server.permissions.PermissionLevel.values();
        for (int i = levels.length - 1; i > 0; i--) {
            if (permissions.hasPermission(new net.minecraft.server.permissions.Permission.HasCommandLevel(levels[i]))) {
                return i;
            }
        }
        return 0;
    }

    public void performCommand(ParseResults<CommandSourceStack> parse, String command) {
        kiln.ServerCommands.perform(dispatcher, parse.getContext().getSource(), command);
    }

    public static <S> ParseResults<S> mapSource(ParseResults<S> parse, UnaryOperator<S> mapper) {
        return new ParseResults<>(parse.getContext().withSource(mapper.apply(parse.getContext().getSource())),
                parse.getReader(), parse.getExceptions());
    }

    /**
     * The game's: a parse checked, then flattened into the chain the game runs; null, said to {@code source}, when it
     * is wrong. Kiln runs the mods' commands through {@link kiln.ServerCommands}; this is the game's shape, where
     * Architectury's mixin hooks its command event (D-218).
     */
    private static com.mojang.brigadier.context.ContextChain<CommandSourceStack> finishParsing(
            ParseResults<CommandSourceStack> parse, String command, CommandSourceStack source) {
        try {
            validateParseResults(parse);
            return com.mojang.brigadier.context.ContextChain.tryFlatten(parse.getContext().build(command))
                    .orElseThrow(() -> CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand()
                            .createWithContext(parse.getReader()));
        } catch (CommandSyntaxException e) {
            source.sendFailure(net.minecraft.network.chat.Component.literal(e.getMessage()));
            return null;
        }
    }

    /** Throws what a parse found wrong, as Brigadier's execute would. */
    public static <S> void validateParseResults(ParseResults<S> parse) throws CommandSyntaxException {
        CommandSyntaxException e = getParseException(parse);
        if (e != null) {
            throw e;
        }
    }

    public static <S> CommandSyntaxException getParseException(ParseResults<S> parse) {
        if (!parse.getReader().canRead()) {
            return null;
        }
        if (parse.getExceptions().size() == 1) {
            return parse.getExceptions().values().iterator().next();
        }
        return parse.getContext().getRange().isEmpty()
                ? CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().createWithContext(parse.getReader())
                : CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().createWithContext(parse.getReader());
    }

    public enum CommandSelection {
        ALL(true, true), DEDICATED(false, true), INTEGRATED(true, false);

        public final boolean includeIntegrated;
        public final boolean includeDedicated;

        CommandSelection(boolean integrated, boolean dedicated) {
            this.includeIntegrated = integrated;
            this.includeDedicated = dedicated;
        }
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void sendCommands(net.minecraft.server.level.ServerPlayer p0) { kiln.Missing.called("net.minecraft.commands.Commands.sendCommands"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
