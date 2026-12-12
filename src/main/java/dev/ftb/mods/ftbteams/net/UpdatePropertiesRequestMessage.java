package dev.ftb.mods.ftbteams.net;

import net.minecraft.entity.player.EntityPlayerMP;

import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.network.protocol.CustomPacketPayload;
import dev.ftb.mods.ftblibrary.modern.server.ServerCompat;
import dev.ftb.mods.ftblibrary.platform.network.PacketContext;
import dev.ftb.mods.ftblibrary.platform.network.Server2PlayNetworking;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.property.TeamProperty;
import dev.ftb.mods.ftbteams.api.property.TeamPropertyCollection;
import dev.ftb.mods.ftbteams.data.AbstractTeam;
import dev.ftb.mods.ftbteams.data.TeamPropertyCollectionImpl;

public record UpdatePropertiesRequestMessage(TeamPropertyCollection properties) implements CustomPacketPayload {

    public static final Type<UpdatePropertiesRequestMessage> TYPE = new Type<>(
        FTBTeamsAPI.id("update_properties_request"));

    public static final StreamCodec<FriendlyByteBuf, UpdatePropertiesRequestMessage> STREAM_CODEC = StreamCodec
        .composite(
            TeamPropertyCollectionImpl.STREAM_CODEC,
            UpdatePropertiesRequestMessage::properties,
            UpdatePropertiesRequestMessage::new);

    public static void handle(UpdatePropertiesRequestMessage message, PacketContext context) {
        if (context.player() instanceof EntityPlayerMP player) {
            FTBTeamsAPI.api()
                .getManager()
                .getTeamForPlayer(player)
                .ifPresent(team -> {
                    if (team instanceof AbstractTeam abstractTeam
                        && abstractTeam.isOfficerOrBetter(player.getUniqueID())) {
                        if (!(team.getProperties() instanceof TeamPropertyCollectionImpl registered)) {
                            return;
                        }
                        var updates = registered.editableUpdatesFrom(message.properties);
                        if (updates.size() == 0) {
                            return;
                        }
                        abstractTeam.updatePropertiesFrom(updates);
                        var publicUpdates = updates.copyIf(TeamProperty::shouldSyncToAll);
                        for (EntityPlayerMP recipient : ServerCompat.players()) {
                            var visible = team.getRankForPlayer(recipient.getUniqueID())
                                .isMemberOrBetter() ? updates : publicUpdates;
                            if (visible.size() > 0) {
                                Server2PlayNetworking
                                    .send(recipient, new UpdatePropertiesResponseMessage(team.getId(), visible));
                            }
                        }
                    }
                });
        }
    }

    @Override
    public Type<UpdatePropertiesRequestMessage> type() {
        return TYPE;
    }
}
