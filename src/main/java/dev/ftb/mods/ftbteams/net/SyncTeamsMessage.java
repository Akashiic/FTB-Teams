package dev.ftb.mods.ftbteams.net;

import java.util.UUID;

import dev.ftb.mods.ftblibrary.modern.core.UUIDUtil;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.codec.ByteBufCodecs;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.network.protocol.CustomPacketPayload;
import dev.ftb.mods.ftblibrary.platform.network.PacketContext;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.client.gui.MyTeamScreen;
import dev.ftb.mods.ftbteams.data.ClientTeamManagerImpl;

public record SyncTeamsMessage(ClientTeamManagerImpl manager, UUID selfTeamID, boolean fullSync)
    implements CustomPacketPayload {

    public static final Type<SyncTeamsMessage> TYPE = new Type<>(FTBTeamsAPI.id("sync_teams"));

    public static final StreamCodec<FriendlyByteBuf, SyncTeamsMessage> STREAM_CODEC = StreamCodec.composite(
        ClientTeamManagerImpl.STREAM_CODEC,
        SyncTeamsMessage::manager,
        UUIDUtil.STREAM_CODEC,
        SyncTeamsMessage::selfTeamID,
        ByteBufCodecs.BOOL,
        SyncTeamsMessage::fullSync,
        SyncTeamsMessage::new);

    public static void handle(SyncTeamsMessage message, PacketContext context) {
        ClientTeamManagerImpl.syncFromServer(message.manager, message.selfTeamID, message.fullSync);
        MyTeamScreen.refreshIfOpen();
    }

    @Override
    public Type<SyncTeamsMessage> type() {
        return TYPE;
    }
}
