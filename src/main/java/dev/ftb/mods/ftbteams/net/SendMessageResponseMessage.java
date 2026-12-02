package dev.ftb.mods.ftbteams.net;

import java.util.UUID;

import dev.ftb.mods.ftblibrary.modern.core.UUIDUtil;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftblibrary.modern.network.chat.ComponentSerialization;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.network.protocol.CustomPacketPayload;
import dev.ftb.mods.ftblibrary.platform.network.PacketContext;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.client.FTBTeamsClient;

public record SendMessageResponseMessage(UUID senderId, Component text) implements CustomPacketPayload {

    public static final Type<SendMessageResponseMessage> TYPE = new Type<>(FTBTeamsAPI.id("send_message_response"));

    public static final StreamCodec<FriendlyByteBuf, SendMessageResponseMessage> STREAM_CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC,
        SendMessageResponseMessage::senderId,
        ComponentSerialization.STREAM_CODEC,
        SendMessageResponseMessage::text,
        SendMessageResponseMessage::new);

    public static void handle(SendMessageResponseMessage message, PacketContext ignored) {
        FTBTeamsClient.sendMessage(message.senderId, message.text);
    }

    @Override
    public Type<SendMessageResponseMessage> type() {
        return TYPE;
    }
}
