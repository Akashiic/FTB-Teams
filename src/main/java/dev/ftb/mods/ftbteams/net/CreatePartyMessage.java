package dev.ftb.mods.ftbteams.net;

import java.util.List;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import dev.ftb.mods.ftblibrary.modern.ChatFormatting;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftblibrary.modern.network.codec.ByteBufCodecs;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.network.protocol.CustomPacketPayload;
import dev.ftb.mods.ftblibrary.modern.server.ServerCompat;
import dev.ftb.mods.ftblibrary.platform.network.PacketContext;
import dev.ftb.mods.ftbteams.FTBTeamsAPIImpl;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.data.PlayerPermissions;
import dev.ftb.mods.ftbteams.data.PlayerTeam;

public record CreatePartyMessage(String name, String description, int color, Set<GameProfile> invited)
    implements CustomPacketPayload {

    public static final Type<CreatePartyMessage> TYPE = new Type<>(FTBTeamsAPI.id("create_party"));

    public static final StreamCodec<FriendlyByteBuf, CreatePartyMessage> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8,
        CreatePartyMessage::name,
        ByteBufCodecs.STRING_UTF8,
        CreatePartyMessage::description,
        ByteBufCodecs.INT,
        CreatePartyMessage::color,
        ByteBufCodecs.GAME_PROFILE.apply(ByteBufCodecs.list())
            .map(Set::copyOf, List::copyOf),
        CreatePartyMessage::invited,
        CreatePartyMessage::new);

    public static void handle(CreatePartyMessage message, PacketContext context) {
        EntityPlayerMP player = (EntityPlayerMP) context.player();
        if (PlayerPermissions.forPlayer(player)
            .createParty()) {
            FTBTeamsAPI.api()
                .getManager()
                .getTeamForPlayer(player)
                .ifPresent(team -> {
                    var res = FTBTeamsAPIImpl.INSTANCE.validatePartyCreation(player);
                    if (res.isSuccess()) {
                        if (team instanceof PlayerTeam playerTeam) {
                            try {
                                playerTeam.createParty(
                                    player.getUniqueID(),
                                    player,
                                    message.name,
                                    message.description,
                                    message.color,
                                    message.invited);
                            } catch (CommandSyntaxException e) {
                                ServerCompat.sendSystemMessage(
                                    player,
                                    Component.translatable("ftbteams.party_creation_failed", e.getMessage()));
                            }
                        }
                    } else {
                        ServerCompat.displayClientMessage(
                            player,
                            Component.translatable(
                                "ftbteams.party_api_only",
                                res.reason()
                                    .copy()
                                    .withStyle(ChatFormatting.GOLD))
                                .withStyle(ChatFormatting.RED),
                            false);
                    }
                });
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
