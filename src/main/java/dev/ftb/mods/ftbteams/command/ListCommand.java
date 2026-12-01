package dev.ftb.mods.ftbteams.command;

import java.util.Comparator;
import java.util.function.Predicate;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import dev.ftb.mods.ftblibrary.modern.commands.CommandSourceStack;
import dev.ftb.mods.ftblibrary.modern.commands.Commands;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;

public class ListCommand {

    public static LiteralArgumentBuilder<CommandSourceStack> register() {
        return Commands.literal("list")
            .executes(ctx -> list(ctx.getSource(), _ -> true))
            .then(
                Commands.literal("parties")
                    .executes(ctx -> list(ctx.getSource(), Team::isPartyTeam)))
            .then(
                Commands.literal("server_teams")
                    .executes(ctx -> list(ctx.getSource(), Team::isServerTeam)))
            .then(
                Commands.literal("players")
                    .executes(ctx -> list(ctx.getSource(), Team::isPlayerTeam)));
    }

    private static int list(CommandSourceStack source, Predicate<Team> predicate) {
        Component teams = FTBTeamsAPI.api()
            .getManager()
            .getTeams()
            .stream()
            .filter(predicate)
            .sorted(Comparator.comparing(Team::getShortName))
            .map(Team::getName)
            .reduce(
                (c1, c2) -> c1.copy()
                    .append(", ")
                    .append(c2))
            .orElse(Component.literal("<none>"));

        source.sendSuccess(() -> Component.translatable("ftbteams.list", teams), false);
        return Command.SINGLE_SUCCESS;
    }
}
