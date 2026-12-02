package dev.ftb.mods.ftbteams.data;

import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.ftb.mods.ftblibrary.modern.core.UUIDUtil;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftblibrary.modern.network.chat.ComponentSerialization;
import dev.ftb.mods.ftblibrary.modern.network.codec.ByteBufCodecs;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.util.ExtraCodecs;
import dev.ftb.mods.ftbteams.api.TeamMessage;

public record TeamMessageImpl(UUID sender, long date, Component text) implements TeamMessage {

    public static final StreamCodec<FriendlyByteBuf, TeamMessage> STREAM_CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC,
        TeamMessage::sender,
        ByteBufCodecs.VAR_LONG,
        TeamMessage::date,
        ComponentSerialization.STREAM_CODEC,
        TeamMessage::text,
        TeamMessageImpl::new);

    public static final Codec<TeamMessage> CODEC = RecordCodecBuilder.create(
        (instance) -> instance.group(
            UUIDUtil.STRING_CODEC.fieldOf("from")
                .forGetter(TeamMessage::sender),
            Codec.LONG.fieldOf("date")
                .forGetter(TeamMessage::date),
            ComponentSerialization.CODEC.fieldOf("text")
                .forGetter(TeamMessage::text))
            .apply(instance, TeamMessageImpl::new));

    public static final Codec<List<TeamMessage>> LIST_CODEC = ExtraCodecs.compactListCodec(CODEC);
}
