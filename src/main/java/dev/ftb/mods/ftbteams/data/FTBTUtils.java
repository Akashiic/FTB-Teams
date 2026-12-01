package dev.ftb.mods.ftbteams.data;

import dev.ftb.mods.ftblibrary.modern.server.ServerCompat;
import com.mojang.brigadier.tree.CommandNode;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.math.MathUtils;
import dev.ftb.mods.ftblibrary.modern.commands.CommandSourceStack;
import dev.ftb.mods.ftblibrary.modern.network.chat.ClickEvent;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftblibrary.modern.network.chat.HoverEvent;
import dev.ftb.mods.ftblibrary.modern.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.entity.player.EntityPlayerMP;
import dev.ftb.mods.ftblibrary.modern.server.players.NameAndId;
import dev.ftb.mods.ftblibrary.modern.util.Util;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class FTBTUtils {
	@Nullable
	public static EntityPlayerMP getPlayerByUUID(MinecraftServer server, @Nullable UUID id) {
		return id == null || id == Util.NIL_UUID ? null : ServerCompat.player(server, id);
	}

	public static Color4I randomColor() {
		return Color4I.hsb(MathUtils.RAND.nextFloat(), 0.65F, 1F);
	}

	public static boolean canPlayerUseCommand(EntityPlayerMP player, String command) {
		List<String> parts = Arrays.asList(command.split("\\."));
		CommandNode<CommandSourceStack> node = ServerCompat.server().getCommands().getDispatcher().findNode(parts);
		return node != null && node.canUse(player.createCommandSourceStack());
	}

	public static String getDefaultPartyName(MinecraftServer server, UUID playerId, @Nullable EntityPlayerMP player) {
		String playerName;
		if (player != null) {
			playerName = player.getGameProfile().getName();
		} else {
			Optional<NameAndId> profileCache =  server.services().nameToIdCache().get(playerId);
            playerName = profileCache.map(NameAndId::name).orElse(playerId.toString());
		}
		return playerName + "'s Party";
	}

	public static MutableComponent makeCopyableComponent(String id) {
		return Component.literal(id)
				.withStyle(style -> style.withHoverEvent(new HoverEvent.ShowText(Component.translatable("chat.copy.click"))))
				.withStyle(style -> style.withClickEvent(new ClickEvent.CopyToClipboard(id)));
	}
}
