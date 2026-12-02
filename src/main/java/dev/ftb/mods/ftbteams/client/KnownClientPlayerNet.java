package dev.ftb.mods.ftbteams.client;

import dev.ftb.mods.ftblibrary.modern.core.UUIDUtil;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.codec.ByteBufCodecs;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftbteams.api.client.KnownClientPlayer;

public class KnownClientPlayerNet {

    public static final StreamCodec<FriendlyByteBuf, KnownClientPlayer> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL,
        KnownClientPlayer::online,
        UUIDUtil.STREAM_CODEC,
        KnownClientPlayer::teamId,
        ByteBufCodecs.GAME_PROFILE,
        KnownClientPlayer::profile,
        KnownClientPlayer::new);
}
