package dev.ftb.mods.ftbteams.net;

import net.minecraft.entity.player.EntityPlayerMP;

import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.network.protocol.CustomPacketPayload;
import dev.ftb.mods.ftblibrary.platform.network.PacketContext;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.TeamManager;

public enum ToggleChatRedirectionMessage implements CustomPacketPayload {

    INSTANCE;

    public static final StreamCodec<FriendlyByteBuf, ToggleChatRedirectionMessage> STREAM_CODEC = StreamCodec
        .unit(INSTANCE);
    public static final Type<ToggleChatRedirectionMessage> TYPE = new Type<>(FTBTeamsAPI.id("toggle_chat_redirection"));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ToggleChatRedirectionMessage ignored, PacketContext packetContext) {
        if (packetContext.player() instanceof EntityPlayerMP sp) {
            TeamManager mgr = FTBTeamsAPI.api()
                .getManager();
            FTBTeamsAPI.api()
                .getManager()
                .setChatRedirected(sp, !mgr.isChatRedirected(sp));
        }
    }
}
