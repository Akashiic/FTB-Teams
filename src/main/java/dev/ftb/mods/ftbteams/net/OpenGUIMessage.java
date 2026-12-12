package dev.ftb.mods.ftbteams.net;

import net.minecraft.entity.player.EntityPlayerMP;

import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.network.protocol.CustomPacketPayload;
import dev.ftb.mods.ftblibrary.platform.network.PacketContext;
import dev.ftb.mods.ftblibrary.platform.network.Play2ServerNetworking;
import dev.ftb.mods.ftblibrary.platform.network.Server2PlayNetworking;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.data.PlayerPermissions;

public record OpenGUIMessage() implements CustomPacketPayload {

    public static final Type<OpenGUIMessage> TYPE = new Type<>(FTBTeamsAPI.id("open_gui"));

    private static final OpenGUIMessage INSTANCE = new OpenGUIMessage();

    public static final StreamCodec<FriendlyByteBuf, OpenGUIMessage> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    public static void handle(@SuppressWarnings("unused") OpenGUIMessage message, PacketContext context) {
        EntityPlayerMP player = (EntityPlayerMP) context.player();
        FTBTeamsAPI.api()
            .getManager()
            .getTeamForPlayer(player)
            .ifPresent(
                _ -> Server2PlayNetworking.send(player, new OpenMyTeamGUIMessage(PlayerPermissions.forPlayer(player))));
    }

    public static void sendToServer() {
        Play2ServerNetworking.send(INSTANCE);
    }

    @Override
    public Type<OpenGUIMessage> type() {
        return TYPE;
    }
}
