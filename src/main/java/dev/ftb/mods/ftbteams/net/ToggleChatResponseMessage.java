package dev.ftb.mods.ftbteams.net;

import dev.ftb.mods.ftblibrary.platform.network.PacketContext;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.client.FTBTeamsClient;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.codec.ByteBufCodecs;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.network.protocol.CustomPacketPayload;

public record ToggleChatResponseMessage(boolean chatRedirected) implements CustomPacketPayload {
    public static final StreamCodec<FriendlyByteBuf, ToggleChatResponseMessage> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ToggleChatResponseMessage::chatRedirected,
            ToggleChatResponseMessage::new
    );

    public static final Type<ToggleChatResponseMessage> TYPE = new Type<>(FTBTeamsAPI.id("toggle_chat_response"));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ToggleChatResponseMessage message, PacketContext ignored) {
        FTBTeamsClient.setChatRedirected(message.chatRedirected);
    }
}
