package dev.ftb.mods.ftbteams.command;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import dev.ftb.mods.ftblibrary.modern.ChatFormatting;
import dev.ftb.mods.ftblibrary.modern.commands.CommandSourceStack;
import dev.ftb.mods.ftblibrary.modern.commands.Commands;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.TeamManager;

public class RedirectChatCommand {

    public static LiteralArgumentBuilder<CommandSourceStack> register() {
        return Commands.literal("redirect_chat")
            .executes(RedirectChatCommand::redirectChatToggle);
    }

    private static int redirectChatToggle(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        EntityPlayerMP player = ctx.getSource()
            .getPlayerOrException();
        TeamManager mgr = FTBTeamsAPI.api()
            .getManager();
        mgr.setChatRedirected(player, !mgr.isChatRedirected(player));
        String key = "ftbteams.message.chat_redirected." + (mgr.isChatRedirected(player) ? "on" : "off");
        ctx.getSource()
            .sendSuccess(
                () -> Component.translatable(key)
                    .withStyle(ChatFormatting.ITALIC, ChatFormatting.GOLD),
                false);
        return Command.SINGLE_SUCCESS;
    }
}
