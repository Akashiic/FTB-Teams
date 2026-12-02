package dev.ftb.mods.ftbteams.net;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import dev.ftb.mods.ftblibrary.modern.ChatFormatting;
import dev.ftb.mods.ftblibrary.modern.commands.CommandSourceStack;
import dev.ftb.mods.ftblibrary.modern.core.UUIDUtil;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftblibrary.modern.network.codec.ByteBufCodecs;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.network.protocol.CustomPacketPayload;
import dev.ftb.mods.ftblibrary.modern.server.ServerCompat;
import dev.ftb.mods.ftblibrary.modern.server.players.NameAndId;
import dev.ftb.mods.ftblibrary.platform.network.PacketContext;
import dev.ftb.mods.ftblibrary.platform.network.Play2ServerNetworking;
import dev.ftb.mods.ftblibrary.util.NetworkHelper;
import dev.ftb.mods.ftbteams.FTBTeams;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.TeamRank;
import dev.ftb.mods.ftbteams.api.client.KnownClientPlayer;
import dev.ftb.mods.ftbteams.data.PartyTeam;

public record PlayerGUIOperationMessage(Operation op, List<UUID> targets) implements CustomPacketPayload {

    public static final Type<PlayerGUIOperationMessage> TYPE = new Type<>(FTBTeamsAPI.id("player_gui_operation"));

    public static final StreamCodec<FriendlyByteBuf, PlayerGUIOperationMessage> STREAM_CODEC = StreamCodec.composite(
        NetworkHelper.enumStreamCodec(Operation.class),
        PlayerGUIOperationMessage::op,
        UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list()),
        PlayerGUIOperationMessage::targets,
        PlayerGUIOperationMessage::new);

    public static PlayerGUIOperationMessage forUUID(Operation op, UUID target) {
        return new PlayerGUIOperationMessage(op, List.of(target));
    }

    public static PlayerGUIOperationMessage forGameProfiles(Operation op, Collection<GameProfile> targets) {
        return new PlayerGUIOperationMessage(
            op,
            targets.stream()
                .map(GameProfile::getId)
                .toList());
    }

    public static void handle(PlayerGUIOperationMessage message, PacketContext context) {
        if (!(context.player() instanceof EntityPlayerMP serverPlayer)) return;

        UUID senderId = serverPlayer.getUniqueID();
        FTBTeamsAPI.api()
            .getManager()
            .getTeamForPlayerID(senderId)
            .ifPresent(team -> {
                if (team instanceof PartyTeam partyTeam) {
                    TeamRank senderRank = partyTeam.getRankForPlayer(serverPlayer.getUniqueID());
                    message.targets
                        .forEach(target -> processTarget(serverPlayer, senderRank, partyTeam, message.op, target));
                }
            });
    }

    private static void processTarget(EntityPlayerMP sourcePlayer, TeamRank senderRank, PartyTeam partyTeam,
        Operation op, UUID targetId) {
        if (op.requireSameTeam() && !FTBTeamsAPI.api()
            .getManager()
            .arePlayersInSameTeam(sourcePlayer.getUniqueID(), targetId)) return;

        TeamRank targetRank = partyTeam.getRankForPlayer(targetId);

        FTBTeams.LOGGER.debug(
            "received teams operation msg {} from {} (rank {}), team {}, target {} (rank {})",
            op,
            sourcePlayer.getUniqueID(),
            senderRank,
            partyTeam.getName()
                .getString(),
            targetId,
            targetRank);

        try {
            final List<NameAndId> targetProfile = List.of(new NameAndId(targetId, ""));
            switch (op) {
                case KICK -> {
                    if (senderRank.compareTo(targetRank) > 0) {
                        // if (senderRank.getPower() > targetRank.getPower()) {
                        partyTeam.kick(CommandSourceStack.of(sourcePlayer), targetProfile);
                    }
                }
                case PROMOTE -> {
                    if (senderRank.isAtLeast(TeamRank.OWNER) && targetRank.isAtLeast(TeamRank.MEMBER)) {
                        partyTeam.promote(sourcePlayer, targetProfile);
                    }
                }
                case DEMOTE -> {
                    if (senderRank.isAtLeast(TeamRank.OWNER) && targetRank.isAtLeast(TeamRank.OFFICER)) {
                        partyTeam.demote(sourcePlayer, targetProfile);
                    }
                }
                case TRANSFER_OWNER -> {
                    if (senderRank.isAtLeast(TeamRank.OWNER)) {
                        EntityPlayerMP p = ServerCompat.player(ServerCompat.server(), targetId);
                        if (p != null) {
                            partyTeam.transferOwnership(CommandSourceStack.of(sourcePlayer), NameAndId.of(p));
                        }
                    }
                }
                case LEAVE -> partyTeam.leave(sourcePlayer.getUniqueID());
                case INVITE -> {
                    if (senderRank.isAtLeast(TeamRank.OFFICER)) {
                        EntityPlayerMP p = ServerCompat.player(ServerCompat.server(), targetId);
                        if (p != null) {
                            // need the player to be online to receive an invitation
                            partyTeam.invite(sourcePlayer, List.of(NameAndId.of(p)));
                        }
                    }
                }
                case ADD_ALLY -> {
                    if (senderRank.isAtLeast(TeamRank.OFFICER) && targetRank.isAtLeast(TeamRank.NONE)) {
                        partyTeam.addAlly(CommandSourceStack.of(sourcePlayer), targetProfile);
                    }
                }
                case REMOVE_ALLY -> {
                    if (senderRank.isAtLeast(TeamRank.OFFICER) && targetRank.isAtLeast(TeamRank.ALLY)) {
                        partyTeam.removeAlly(CommandSourceStack.of(sourcePlayer), targetProfile);
                    }
                }
            }
        } catch (CommandSyntaxException e) {
            // TODO send proper response packet?
            ServerCompat.sendSystemMessage(
                sourcePlayer,
                Component.literal(e.getMessage())
                    .withStyle(ChatFormatting.RED));
        }
    }

    @Override
    public Type<PlayerGUIOperationMessage> type() {
        return TYPE;
    }

    public enum Operation {

        PROMOTE(true),
        DEMOTE(true),
        LEAVE(true),
        KICK(true),
        TRANSFER_OWNER(true),
        INVITE(false),
        ADD_ALLY(false),
        REMOVE_ALLY(false);

        private final boolean requireSameTeam;

        Operation(boolean requireSameTeam) {
            this.requireSameTeam = requireSameTeam;
        }

        boolean requireSameTeam() {
            return requireSameTeam;
        }

        public void sendMessage(KnownClientPlayer target) {
            Play2ServerNetworking.send(PlayerGUIOperationMessage.forUUID(this, target.id()));
        }
    }
}
