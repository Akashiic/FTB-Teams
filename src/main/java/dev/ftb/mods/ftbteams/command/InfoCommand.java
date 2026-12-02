package dev.ftb.mods.ftbteams.command;

import static dev.ftb.mods.ftbteams.command.FTBTeamsCommands.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import dev.ftb.mods.ftblibrary.modern.ChatFormatting;
import dev.ftb.mods.ftblibrary.modern.commands.CommandSourceStack;
import dev.ftb.mods.ftblibrary.modern.commands.Commands;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftblibrary.platform.event.NativeEventPosting;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.event.TeamInfoEvent;
import dev.ftb.mods.ftbteams.data.FTBTUtils;

public class InfoCommand {

    public static LiteralArgumentBuilder<CommandSourceStack> register() {
        return Commands.literal("info")
            .then(
                Commands.literal("server_id")
                    .executes(ctx -> serverId(ctx.getSource())))
            .then(createTeamArg().executes(ctx -> info(ctx.getSource(), teamArg(ctx))))
            .executes(ctx -> info(ctx.getSource(), getTeam(ctx)));
    }

    private static int info(CommandSourceStack source, Team team) {
        List<Component> lines = new ArrayList<>(team.getTeamInfo());

        NativeEventPosting.INSTANCE.postEvent(new TeamInfoEvent.Data(team, lines::add));

        lines.forEach(line -> source.sendSuccess(() -> line, false));

        return Command.SINGLE_SUCCESS;
    }

    private static int serverId(CommandSourceStack source) {
        UUID managerId = FTBTeamsAPI.api()
            .getManager()
            .getId();
        source.sendSuccess(
            () -> Component.literal("Server ID: ")
                .append(
                    FTBTUtils.makeCopyableComponent(managerId.toString())
                        .withStyle(ChatFormatting.YELLOW)),
            false);
        return Command.SINGLE_SUCCESS;
    }
}
