package dev.ftb.mods.ftbteams.net;

import java.util.List;

import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.codec.ByteBufCodecs;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.network.protocol.CustomPacketPayload;
import dev.ftb.mods.ftblibrary.platform.network.PacketContext;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.TeamMessage;
import dev.ftb.mods.ftbteams.client.gui.MyTeamScreen;
import dev.ftb.mods.ftbteams.data.ClientTeam;
import dev.ftb.mods.ftbteams.data.ClientTeamManagerImpl;
import dev.ftb.mods.ftbteams.data.TeamMessageImpl;

public record SyncMessageHistoryMessage(List<TeamMessage> messages) implements CustomPacketPayload {

    public static final Type<SyncMessageHistoryMessage> TYPE = new Type<>(FTBTeamsAPI.id("sync_msg_history"));

    public static final StreamCodec<FriendlyByteBuf, SyncMessageHistoryMessage> STREAM_CODEC = StreamCodec.composite(
        TeamMessageImpl.STREAM_CODEC.apply(ByteBufCodecs.list()),
        SyncMessageHistoryMessage::messages,
        SyncMessageHistoryMessage::new);

    public static SyncMessageHistoryMessage forTeam(Team team) {
        return new SyncMessageHistoryMessage(team.getMessageHistory());
    }

    public static void handle(SyncMessageHistoryMessage message, PacketContext context) {
        ClientTeam team = ClientTeamManagerImpl.getInstance()
            .selfTeam();
        if (team.isValid()) {
            team.setMessageHistory(message.messages);
            MyTeamScreen.refreshIfOpen();
        }
    }

    @Override
    public Type<SyncMessageHistoryMessage> type() {
        return TYPE;
    }
}
