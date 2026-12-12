package dev.ftb.mods.ftbteams.data;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import org.jetbrains.annotations.Nullable;

import com.mojang.brigadier.tree.CommandNode;

import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.math.MathUtils;
import dev.ftb.mods.ftblibrary.modern.commands.BrigadierCommands;
import dev.ftb.mods.ftblibrary.modern.commands.CommandSourceStack;
import dev.ftb.mods.ftblibrary.modern.network.chat.ClickEvent;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftblibrary.modern.network.chat.HoverEvent;
import dev.ftb.mods.ftblibrary.modern.network.chat.MutableComponent;
import dev.ftb.mods.ftblibrary.modern.server.ServerCompat;
import dev.ftb.mods.ftblibrary.modern.server.players.NameAndId;
import dev.ftb.mods.ftblibrary.modern.util.Util;

public class FTBTUtils {

    @Nullable
    public static EntityPlayerMP getPlayerByUUID(MinecraftServer server, @Nullable UUID id) {
        return id == null || Util.NIL_UUID.equals(id) ? null : ServerCompat.player(server, id);
    }

    public static Color4I randomColor() {
        return Color4I.hsb(MathUtils.RAND.nextFloat(), 0.65F, 1F);
    }

    public static boolean canPlayerUseCommand(EntityPlayerMP player, String command) {
        List<String> parts = Arrays.asList(command.split("\\."));
        CommandNode<CommandSourceStack> node = BrigadierCommands.dispatcher()
            .findNode(parts);
        return node != null && node.canUse(CommandSourceStack.of(player));
    }

    public static String getDefaultPartyName(MinecraftServer server, UUID playerId, @Nullable EntityPlayerMP player) {
        String playerName;
        if (player != null) {
            playerName = player.getGameProfile()
                .getName();
        } else {
            playerName = ServerCompat.cachedProfile(server, playerId)
                .map(NameAndId::name)
                .orElse(playerId.toString());
        }
        return playerName + "'s Party";
    }

    public static MutableComponent makeCopyableComponent(String id) {
        return Component.literal(id)
            .withStyle(
                style -> style.withHoverEvent(new HoverEvent.ShowText(Component.translatable("chat.copy.click"))))
            .withStyle(style -> style.withClickEvent(new ClickEvent.CopyToClipboard(id)));
    }
}
