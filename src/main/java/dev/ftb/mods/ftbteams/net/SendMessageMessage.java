package dev.ftb.mods.ftbteams.net;

import net.minecraft.entity.player.EntityPlayerMP;

import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.codec.ByteBufCodecs;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.network.protocol.CustomPacketPayload;
import dev.ftb.mods.ftblibrary.platform.network.PacketContext;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;

public record SendMessageMessage(String msg) implements CustomPacketPayload {

    public static final Type<SendMessageMessage> TYPE = new Type<>(FTBTeamsAPI.id("send_message"));

    public static final StreamCodec<FriendlyByteBuf, SendMessageMessage> STREAM_CODEC = StreamCodec
        .composite(ByteBufCodecs.STRING_UTF8, SendMessageMessage::msg, SendMessageMessage::new);

    public static void handle(SendMessageMessage message, PacketContext context) {
        EntityPlayerMP player = (EntityPlayerMP) context.player();
        FTBTeamsAPI.api()
            .getManager()
            .getTeamForPlayer(player)
            .ifPresent(team -> team.sendMessage(player.getUniqueID(), message.msg));
    }

    @Override
    public Type<SendMessageMessage> type() {
        return TYPE;
    }
}
