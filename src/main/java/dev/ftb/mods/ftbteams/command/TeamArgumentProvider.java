package dev.ftb.mods.ftbteams.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import dev.ftb.mods.ftblibrary.modern.commands.CommandSourceStack;
import dev.ftb.mods.ftbteams.api.Team;

@FunctionalInterface
public interface TeamArgumentProvider {

    Team getTeam(CommandSourceStack source) throws CommandSyntaxException;
}
