package dev.ftb.mods.ftbteams.command;

import java.util.Collection;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import dev.ftb.mods.ftblibrary.modern.commands.CommandSourceStack;
import dev.ftb.mods.ftblibrary.modern.commands.Commands;
import dev.ftb.mods.ftblibrary.modern.commands.arguments.GameProfileArgument;
import dev.ftb.mods.ftblibrary.modern.server.permissions.Permissions;
import dev.ftb.mods.ftblibrary.modern.server.players.NameAndId;
import dev.ftb.mods.ftblibrary.platform.Platform;
import dev.ftb.mods.ftbteams.data.TeamManagerImpl;

public class AddFakePlayerCommand {

    public static LiteralArgumentBuilder<CommandSourceStack> register() {
        return Commands.literal("add_fake_player")
            .requires(
                cs -> Platform.get()
                    .isDev()
                    && cs.permissions()
                        .hasPermission(Permissions.COMMANDS_GAMEMASTER))
            .then(
                Commands.argument("profile", GameProfileArgument.gameProfile())
                    .executes(ctx -> addFakePlayer(GameProfileArgument.getGameProfiles(ctx, "profile"))));
    }

    private static int addFakePlayer(Collection<NameAndId> profiles) {
        if (TeamManagerImpl.INSTANCE != null) {
            for (NameAndId profile : profiles) {
                TeamManagerImpl.INSTANCE.playerLoggedIn(null, profile.getId(), profile.getName());
            }
            return Command.SINGLE_SUCCESS;
        }
        return 0;
    }
}
