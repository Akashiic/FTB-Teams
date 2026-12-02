package dev.ftb.mods.ftbteams.net;

import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.network.protocol.CustomPacketPayload;
import dev.ftb.mods.ftblibrary.platform.network.PacketContext;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.client.KnownClientPlayer;
import dev.ftb.mods.ftbteams.client.FTBTeamsClient;
import dev.ftb.mods.ftbteams.client.KnownClientPlayerNet;

public record UpdatePresenceMessage(KnownClientPlayer update) implements CustomPacketPayload {

    public static final Type<UpdatePresenceMessage> TYPE = new Type<>(FTBTeamsAPI.id("update_presence"));

    public static final StreamCodec<FriendlyByteBuf, UpdatePresenceMessage> STREAM_CODEC = StreamCodec
        .composite(KnownClientPlayerNet.STREAM_CODEC, UpdatePresenceMessage::update, UpdatePresenceMessage::new);

    public static void handle(UpdatePresenceMessage message, PacketContext ignored) {
        FTBTeamsClient.updatePresence(message.update);
    }

    @Override
    public Type<UpdatePresenceMessage> type() {
        return TYPE;
    }
}
