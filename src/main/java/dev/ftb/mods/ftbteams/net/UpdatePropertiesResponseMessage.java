package dev.ftb.mods.ftbteams.net;

import java.util.UUID;

import dev.ftb.mods.ftblibrary.modern.core.UUIDUtil;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.network.protocol.CustomPacketPayload;
import dev.ftb.mods.ftblibrary.modern.util.Util;
import dev.ftb.mods.ftblibrary.platform.network.PacketContext;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.property.TeamProperty;
import dev.ftb.mods.ftbteams.api.property.TeamPropertyCollection;
import dev.ftb.mods.ftbteams.client.FTBTeamsClient;
import dev.ftb.mods.ftbteams.data.TeamPropertyCollectionImpl;

public record UpdatePropertiesResponseMessage(UUID teamId, TeamPropertyCollection properties)
    implements CustomPacketPayload {

    public static final Type<UpdatePropertiesResponseMessage> TYPE = new Type<>(
        FTBTeamsAPI.id("update_properties_response"));

    public static final StreamCodec<FriendlyByteBuf, UpdatePropertiesResponseMessage> STREAM_CODEC = StreamCodec
        .composite(
            UUIDUtil.STREAM_CODEC,
            UpdatePropertiesResponseMessage::teamId,
            TeamPropertyCollectionImpl.STREAM_CODEC,
            UpdatePropertiesResponseMessage::properties,
            UpdatePropertiesResponseMessage::new);

    public static <T> UpdatePropertiesResponseMessage oneProperty(UUID teamId, TeamProperty<T> prop, T value) {
        return new UpdatePropertiesResponseMessage(
            teamId,
            Util.make(new TeamPropertyCollectionImpl(), c -> c.set(prop, value)));
    }

    public static void handle(UpdatePropertiesResponseMessage message, PacketContext ignored) {
        FTBTeamsClient.updateSettings(message.teamId, message.properties);
    }

    @Override
    public Type<UpdatePropertiesResponseMessage> type() {
        return TYPE;
    }
}
