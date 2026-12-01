package dev.ftb.mods.ftbteams.data;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import de.marhali.json5.Json5Object;
import dev.ftb.mods.ftblibrary.json5.Json5Util;
import dev.ftb.mods.ftblibrary.modern.ChatFormatting;
import dev.ftb.mods.ftblibrary.modern.commands.CommandSourceStack;
import dev.ftb.mods.ftblibrary.modern.core.UUIDUtil;
import dev.ftb.mods.ftblibrary.modern.network.chat.ClickEvent;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftblibrary.modern.network.chat.Style;
import dev.ftb.mods.ftblibrary.modern.server.ServerCompat;
import dev.ftb.mods.ftblibrary.modern.server.players.NameAndId;
import dev.ftb.mods.ftblibrary.modern.util.Util;
import dev.ftb.mods.ftblibrary.platform.event.NativeEventPosting;
import dev.ftb.mods.ftbteams.ScoreboardTeamHelper;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.TeamRank;
import dev.ftb.mods.ftbteams.api.event.PlayerTransferredOwnershipEvent;
import dev.ftb.mods.ftbteams.api.event.TeamAllyEvent;
import dev.ftb.mods.ftbteams.api.property.TeamProperties;
import dev.ftb.mods.ftbteams.command.TeamArgument;
import dev.ftb.mods.ftbteams.config.ServerConfig;

public class PartyTeam extends AbstractTeam {

    UUID owner;

    public PartyTeam(TeamManagerImpl manager, UUID id) {
        super(manager, id);
        owner = Util.NIL_UUID;
    }

    @Override
    public TeamType getType() {
        return TeamType.PARTY;
    }

    @Override
    protected void serializeExtraJson(Json5Object json) {
        Json5Util.store(json, "owner", UUIDUtil.STRING_CODEC, owner);
    }

    @Override
    public void deserializeJson(@UnknownNullability Json5Object json) {
        super.deserializeJson(json);

        owner = Json5Util.fetch(json, "owner", UUIDUtil.STRING_CODEC)
            .orElseThrow();
    }

    @Override
    public TeamRank getRankForPlayer(UUID playerId) {
        return owner.equals(playerId) ? TeamRank.OWNER : super.getRankForPlayer(playerId);
    }

    public boolean isOwner(UUID profile) {
        return owner.equals(profile);
    }

    @Override
    public UUID getOwner() {
        return owner;
    }

    @Override
    public boolean isPartyTeam() {
        return true;
    }

    public int join(EntityPlayerMP player) throws CommandSyntaxException {
        return join(player, NameAndId.of(player));
    }

    public int join(@Nullable EntityPlayerMP player, NameAndId playerProfile) throws CommandSyntaxException {
        UUID id = playerProfile.getId();

        if (ServerConfig.limitedLives()
            .isPresent() && getProperty(TeamProperties.LIVES_REMAINING) <= 0) {
            throw TeamArgument.OUT_OF_LIVES.create();
        }

        if (ServerConfig.isPartyFull(getMembers().size())) {
            throw TeamArgument.PARTY_FULL.create(ServerConfig.MAX_TEAM_SIZE.get());
        }

        Team oldTeam = manager.getTeamForPlayerID(id)
            .orElseThrow(() -> TeamArgument.TEAM_NOT_FOUND.create(playerProfile.getName()));

        if (!(oldTeam instanceof PlayerTeam playerTeam)) {
            throw TeamArgument.ALREADY_IN_PARTY.create();
        }

        playerTeam.setEffectiveTeam(this);
        ranks.put(id, TeamRank.MEMBER);
        sendMessage(
            Util.NIL_UUID,
            Component.translatable("ftbteams.message.joined", playerProfile.getName())
                .withStyle(ChatFormatting.GREEN));
        markDirty();

        playerTeam.ranks.remove(id);
        playerTeam.markDirty();
        playerTeam.updatePresence();
        manager.syncToAll(this, oldTeam);
        onPlayerChangeTeam(oldTeam, id, player, false);

        ScoreboardTeamHelper.addPlayerToTeam(manager.getServer(), this, playerProfile);

        return Command.SINGLE_SUCCESS;
    }

    public int invite(EntityPlayerMP inviter, Collection<NameAndId> profiles) throws CommandSyntaxException {
        if (!FTBTUtils.canPlayerUseCommand(inviter, "ftbteams.party.invite")) {
            throw TeamArgument.NO_PERMISSION.create();
        }

        if (ServerConfig.limitedLives()
            .isPresent() && getProperty(TeamProperties.LIVES_REMAINING) <= 0) {
            throw TeamArgument.OUT_OF_LIVES.create();
        }

        if (ServerConfig.isPartyFull(getMembers().size())) {
            throw TeamArgument.PARTY_FULL.create(ServerConfig.MAX_TEAM_SIZE.get());
        }

        for (NameAndId profile : profiles) {
            FTBTeamsAPI.api()
                .getManager()
                .getTeamForPlayerID(profile.getId())
                .ifPresent(team -> {
                    if (!(team instanceof PartyTeam)) {
                        ranks.put(profile.getId(), TeamRank.INVITED);
                        markDirty();

                        sendMessage(
                            inviter.getUniqueID(),
                            Component.translatable(
                                "ftbteams.message.invited",
                                Component.literal(profile.getName())
                                    .withStyle(ChatFormatting.YELLOW))
                                .withStyle(ChatFormatting.GREEN));

                        EntityPlayerMP invitee = FTBTUtils.getPlayerByUUID(manager.getServer(), profile.getId());

                        if (invitee != null && !invitee.getUniqueID()
                            .equals(inviter.getUniqueID())) {
                            ServerCompat.sendSystemMessage(
                                invitee,
                                Component.translatable(
                                    "ftbteams.message.invite_sent",
                                    ServerCompat.nameComponent(inviter)
                                        .withStyle(ChatFormatting.YELLOW)));

                            Component acceptButton = makeInviteButton(
                                "ftbteams.accept",
                                ChatFormatting.GREEN,
                                "/ftbteams party join " + getShortName());
                            Component declineButton = makeInviteButton(
                                "ftbteams.decline",
                                ChatFormatting.RED,
                                "/ftbteams party decline " + getShortName());
                            ServerCompat.sendSystemMessage(
                                invitee,
                                Component.literal("[")
                                    .append(acceptButton)
                                    .append("] [")
                                    .append(declineButton)
                                    .append("]"));
                        }
                    }
                });
        }

        return Command.SINGLE_SUCCESS;
    }

    private Component makeInviteButton(String xlate, ChatFormatting color, String command) {
        return Component.translatable(xlate)
            .withStyle(
                Style.EMPTY.withColor(color)
                    .withClickEvent(new ClickEvent.RunCommand(command)));
    }

    public int kick(CommandSourceStack from, Collection<NameAndId> players) throws CommandSyntaxException {
        for (NameAndId player : players) {
            UUID id = player.id();
            Team oldTeam = manager.getTeamForPlayerID(id)
                .orElseThrow(TeamArgument.NOT_IN_PARTY::create);

            if (oldTeam != this) {
                throw TeamArgument.NOT_IN_PARTY.create();
            } else if (isOwner(id)) {
                throw TeamArgument.CANT_KICK_OWNER.create();
            }

            PlayerTeam playerTeam = manager.getPersonalTeamForPlayerID(id);
            if (playerTeam == null) {
                throw TeamArgument.TEAM_NOT_FOUND.create(id);
            }
            playerTeam.setEffectiveTeam(playerTeam);

            EntityPlayerMP playerToKick = FTBTUtils.getPlayerByUUID(manager.getServer(), id);

            playerTeam.ranks.put(id, TeamRank.OWNER);
            UUID fromId = from.getPlayer() != null ? from.getPlayer()
                .getUniqueID() : Util.NIL_UUID;
            sendMessage(
                fromId,
                Component.translatable(
                    "ftbteams.message.kicked",
                    manager.getPlayerName(id)
                        .copy()
                        .withStyle(ChatFormatting.YELLOW),
                    getName())
                    .withStyle(ChatFormatting.GOLD));
            playerTeam.markDirty();

            ranks.remove(id);
            markDirty();

            playerTeam.updatePresence();
            manager.syncToAll(this, playerTeam);

            if (playerToKick != null) {
                ServerCompat.sendSystemMessage(
                    playerToKick,
                    Component.translatable(
                        "ftbteams.message.kicked",
                        ServerCompat.nameComponent(playerToKick)
                            .withStyle(ChatFormatting.YELLOW),
                        getName().copy()
                            .withStyle(ChatFormatting.AQUA)));
                updateCommands(playerToKick);
            }

            playerTeam.onPlayerChangeTeam(this, id, playerToKick, false);

            ScoreboardTeamHelper.removePlayerFromTeam(manager.getServer(), id, this);
        }

        return Command.SINGLE_SUCCESS;
    }

    public void promote(EntityPlayerMP from, Collection<NameAndId> players) throws CommandSyntaxException {
        boolean changesMade = false;
        for (NameAndId player : players) {
            UUID id = player.id();
            if (getRankForPlayer(id) == TeamRank.MEMBER) {
                ranks.put(id, TeamRank.OFFICER);
                Component playerName = manager.getPlayerName(id)
                    .copy()
                    .withStyle(ChatFormatting.YELLOW);
                sendMessage(
                    from.getUniqueID(),
                    Component.translatable("ftbteams.message.promoted", playerName)
                        .withStyle(ChatFormatting.GREEN));
                changesMade = true;
            } else {
                throw TeamArgument.NOT_MEMBER.create(manager.getPlayerName(id), getName());
            }
        }
        if (changesMade) {
            markDirty();
            manager.syncToAll(this);
        }
    }

    public void demote(EntityPlayerMP from, Collection<NameAndId> players) throws CommandSyntaxException {
        boolean changesMade = false;
        for (NameAndId player : players) {
            UUID id = player.id();
            if (getRankForPlayer(id) == TeamRank.OFFICER) {
                ranks.put(id, TeamRank.MEMBER);
                Component playerName = manager.getPlayerName(id)
                    .copy()
                    .withStyle(ChatFormatting.YELLOW);
                sendMessage(
                    from.getUniqueID(),
                    Component.translatable("ftbteams.message.demoted", playerName)
                        .withStyle(ChatFormatting.GOLD));
                changesMade = true;
            } else {
                throw TeamArgument.NOT_OFFICER.create(manager.getPlayerName(id), getName());
            }
        }
        if (changesMade) {
            markDirty();
            manager.syncToAll(this);
        }
    }

    public int transferOwnership(CommandSourceStack from, Collection<NameAndId> toProfiles)
        throws CommandSyntaxException {
        return transferOwnership(
            from,
            toProfiles.stream()
                .findFirst()
                .orElseThrow());
    }

    public int transferOwnership(CommandSourceStack from, NameAndId toProfile) throws CommandSyntaxException {
        // new owner must be in this party
        UUID newOwnerID = toProfile.getId();
        if (!getMembers().contains(newOwnerID)) {
            String name = String.format("%s (%s)", toProfile.getName(), newOwnerID);
            throw TeamArgument.NOT_MEMBER.create(name, getName());
        }

        if (owner.equals(newOwnerID)) {
            from.sendSystemMessage(
                Component.literal("Already owner!")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }

        ranks.put(owner, TeamRank.OFFICER);
        owner = newOwnerID;
        ranks.put(owner, TeamRank.OWNER);

        markDirty();

        EntityPlayerMP fromPlayer = from.getPlayer(); // null if command run from console
        if (fromPlayer != null) {
            updateCommands(fromPlayer);
        }

        EntityPlayerMP toPlayer = ServerCompat.player(from.getServer(), newOwnerID);
        if (toPlayer != null) {
            NativeEventPosting.INSTANCE
                .postEvent(PlayerTransferredOwnershipEvent.Data.transferToPlayer(this, fromPlayer, toPlayer));
            updateCommands(toPlayer);
        } else {
            NativeEventPosting.INSTANCE
                .postEvent(PlayerTransferredOwnershipEvent.Data.transferToProfile(this, fromPlayer, toProfile));
        }

        UUID fromId = fromPlayer == null ? Util.NIL_UUID : fromPlayer.getUniqueID();
        Component msg = Component.translatable(
            "ftbteams.message.transfer_owner",
            Component.literal(toProfile.getName())
                .withStyle(ChatFormatting.YELLOW))
            .withStyle(ChatFormatting.GREEN);
        sendMessage(fromId, msg);
        if (fromPlayer == null) {
            from.sendSystemMessage(msg);
        }

        manager.syncToAll(this);

        return Command.SINGLE_SUCCESS;
    }

    public int leave(UUID id) throws CommandSyntaxException {
        EntityPlayerMP player = ServerCompat.player(
            FTBTeamsAPI.api()
                .getManager()
                .getServer(),
            id);

        if (isOwner(id) && getMembers().size() > 1) {
            throw TeamArgument.OWNER_CANT_LEAVE.create();
        }

        // mark the player as being back in their personal team
        PlayerTeam playerTeam = manager.getPersonalTeamForPlayerID(id);
        if (playerTeam == null) {
            throw TeamArgument.TEAM_NOT_FOUND.create(id);
        }
        playerTeam.setEffectiveTeam(playerTeam);
        playerTeam.ranks.put(id, TeamRank.OWNER);
        String playerName = player == null ? id.toString()
            : player.getGameProfile()
                .getName();
        sendMessage(
            Util.NIL_UUID,
            Component.translatable(
                "ftbteams.message.left_party",
                Component.literal(playerName)
                    .withStyle(ChatFormatting.YELLOW))
                .withStyle(ChatFormatting.GOLD));
        playerTeam.markDirty();

        // remove the player from this party team
        ranks.remove(id);
        manager.markDirty();
        ScoreboardTeamHelper.removePlayerFromTeam(manager.getServer(), id, this);

        // party team empty? delete it!
        boolean deletingTeam = false;
        if (getMembers().isEmpty()) {
            deletingTeam = true;
            invalidateTeam();
            manager.deleteTeam(this);
            ScoreboardTeamHelper.removeScoreboardTeam(manager.getServer(), this);
        }

        playerTeam.updatePresence();
        playerTeam.onPlayerChangeTeam(this, id, player, deletingTeam);
        manager.syncToAll(this, playerTeam);

        return Command.SINGLE_SUCCESS;
    }

    public int addAlly(CommandSourceStack source, Collection<NameAndId> players) throws CommandSyntaxException {
        if (source.getPlayer() != null
            && !FTBTUtils.canPlayerUseCommand(source.getPlayer(), "ftbteams.party.allies.add")) {
            throw TeamArgument.NO_PERMISSION.create();
        }

        UUID from = source.getEntity() == null ? Util.NIL_UUID
            : source.getEntity()
                .getUniqueID();

        List<NameAndId> addedPlayers = new ArrayList<>();
        for (NameAndId player : players) {
            UUID id = player.id();

            if (!isAllyOrBetter(id)) {
                ranks.put(id, TeamRank.ALLY);
                sendMessage(
                    from,
                    Component.translatable(
                        "ftbteams.message.add_ally",
                        manager.getPlayerName(id)
                            .copy()
                            .withStyle(ChatFormatting.YELLOW))
                        .withStyle(ChatFormatting.GREEN));
                addedPlayers.add(player);
                EntityPlayerMP invitedPlayer = ServerCompat.player(manager.getServer(), id);
                if (invitedPlayer != null) {
                    ServerCompat.sendSystemMessage(
                        invitedPlayer,
                        Component.translatable("ftbteams.message.now_allied", getDisplayName())
                            .withStyle(ChatFormatting.GREEN));
                }
            }
        }

        if (!addedPlayers.isEmpty()) {
            markDirty();
            manager.syncToAll(this);
            NativeEventPosting.INSTANCE.postEvent(new TeamAllyEvent.Data(this, addedPlayers, true));
            return Command.SINGLE_SUCCESS;
        }

        return 0;
    }

    public int removeAlly(CommandSourceStack source, Collection<NameAndId> players) {
        UUID from = source.getEntity() == null ? Util.NIL_UUID
            : source.getEntity()
                .getUniqueID();
        List<NameAndId> removedPlayers = new ArrayList<>();

        for (NameAndId player : players) {
            UUID id = player.id();

            if (isAllyOrBetter(id) && !isMember(id)) {
                ranks.remove(id);
                sendMessage(
                    from,
                    Component.translatable(
                        "ftbteams.message.remove_ally",
                        manager.getPlayerName(id)
                            .copy()
                            .withStyle(ChatFormatting.YELLOW))
                        .withStyle(ChatFormatting.GOLD));
                removedPlayers.add(player);
                EntityPlayerMP removedPlayer = ServerCompat.player(manager.getServer(), id);
                if (removedPlayer != null) {
                    ServerCompat.sendSystemMessage(
                        removedPlayer,
                        Component.translatable("ftbteams.message.no_longer_allied", getDisplayName())
                            .withStyle(ChatFormatting.GOLD));
                }
            }
        }

        if (!removedPlayers.isEmpty()) {
            markDirty();
            manager.syncToAll(this);
            NativeEventPosting.INSTANCE.postEvent(new TeamAllyEvent.Data(this, removedPlayers, false));
            return Command.SINGLE_SUCCESS;
        }

        return 0;
    }

    public int listAllies(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("Allies:"), false);
        boolean any = false;

        for (Map.Entry<UUID, TeamRank> entry : getPlayersByRank(TeamRank.ALLY).entrySet()) {
            if (!entry.getValue()
                .isAtLeast(TeamRank.MEMBER)) {
                source.sendSuccess(() -> manager.getPlayerName(entry.getKey()), false);
                any = true;
            }
        }

        if (!any) {
            source.sendSuccess(() -> Component.literal("None"), false);
        }

        return Command.SINGLE_SUCCESS;
    }

    public int forceDisband(CommandSourceStack from) throws CommandSyntaxException {
        // kick all non-owner members
        List<NameAndId> members = getMembers().stream()
            .filter(id -> !id.equals(owner))
            .map(id -> new NameAndId(id, ""))
            .toList();

        kick(from, members);

        // now make the owner leave too
        leave(owner);

        from.sendSuccess(
            () -> Component.translatable("ftbteams.message.team_disbanded", getName(), getId().toString())
                .withStyle(ChatFormatting.GOLD),
            false);

        ScoreboardTeamHelper.removeScoreboardTeam(manager.getServer(), this);

        return Command.SINGLE_SUCCESS;
    }

    public void kickPlayerForcibly(EntityPlayerMP player) throws CommandSyntaxException {
        CommandSourceStack stack = CommandSourceStack.of(ServerCompat.server());

        if (getMembers().size() == 1) {
            forceDisband(stack);
        } else if (getMembers().size() > 1) { // should always be the case
            if (getRankForPlayer(player.getUniqueID()).isOwner()) {
                // if player being kicked is the owner, first transfer ownership to next highest ranked player
                List<GameProfile> members = getMembers().stream()
                    .sorted(
                        (o1, o2) -> Integer.compare(getRankForPlayer(o1).getPower(), getRankForPlayer(o2).getPower()))
                    .map(id -> new GameProfile(id, ""))
                    .toList();
                transferOwnership(stack, new NameAndId(members.getFirst()));
            }

            kick(stack, Collections.singleton(NameAndId.of(player)));
        }
    }
}
