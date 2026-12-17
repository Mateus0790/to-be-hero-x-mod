package dev.tobeherox.mc;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.tobeherox.core.Hero;
import java.util.Arrays;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;

/** {@code /herox}: the same commands as the Horizon mod. */
public final class HeroCommands {
    private HeroCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("herox")
                .executes(c -> { HeroService.help(c.getSource().getPlayerOrException()); return 1; })
                .then(Commands.literal("help")
                        .executes(c -> { HeroService.help(c.getSource().getPlayerOrException()); return 1; }))
                .then(Commands.literal("status")
                        .executes(c -> { HeroService.status(c.getSource().getPlayerOrException()); return 1; }))
                .then(Commands.literal("ranking")
                        .executes(c -> { HeroService.ranking(c.getSource().getPlayerOrException()); return 1; }))
                .then(Commands.literal("power")
                        .executes(c -> { HeroService.usePower(c.getSource().getPlayerOrException(), null); return 1; }))
                .then(Commands.literal("choose")
                        .then(Commands.argument("hero", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(Hero.values()).map(Hero::id), b))
                                .executes(c -> {
                                    HeroService.choose(c.getSource().getPlayerOrException(),
                                            StringArgumentType.getString(c, "hero"));
                                    return 1;
                                })))
                .then(Commands.literal("trust").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(c -> {
                                            HeroService.setValue(EntityArgument.getPlayer(c, "target"), true,
                                                    IntegerArgumentType.getInteger(c, "amount"));
                                            return 1;
                                        }))))
                .then(Commands.literal("fear").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(c -> {
                                            HeroService.setValue(EntityArgument.getPlayer(c, "target"), false,
                                                    IntegerArgumentType.getInteger(c, "amount"));
                                            return 1;
                                        })))));
    }
}
