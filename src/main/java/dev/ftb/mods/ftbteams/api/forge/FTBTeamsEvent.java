package dev.ftb.mods.ftbteams.api.forge;

import dev.ftb.mods.ftblibrary.api.forge.FTBLibraryEvent.BaseEventWithData;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftbteams.api.event.CollectTeamPropertiesEvent;
import dev.ftb.mods.ftbteams.api.event.PlayerChangedTeamEvent;
import dev.ftb.mods.ftbteams.api.event.PlayerJoinedPartyTeamEvent;
import dev.ftb.mods.ftbteams.api.event.PlayerLeftPartyTeamEvent;
import dev.ftb.mods.ftbteams.api.event.PlayerTransferredOwnershipEvent;
import dev.ftb.mods.ftbteams.api.event.TeamAllyEvent;
import dev.ftb.mods.ftbteams.api.event.TeamCreatedEvent;
import dev.ftb.mods.ftbteams.api.event.TeamDeletedEvent;
import dev.ftb.mods.ftbteams.api.event.TeamInfoEvent;
import dev.ftb.mods.ftbteams.api.event.TeamLoadedEvent;
import dev.ftb.mods.ftbteams.api.event.TeamManagerEvent;
import dev.ftb.mods.ftbteams.api.event.TeamPlayerLoggedInEvent;
import dev.ftb.mods.ftbteams.api.event.TeamPropertiesChangedEvent;
import dev.ftb.mods.ftbteams.api.event.TeamSavedEvent;
import dev.ftb.mods.ftbteams.api.property.TeamProperty;

/** FTB Teams events on Forge's {@code MinecraftForge.EVENT_BUS}, as upstream's NeoForge {@code FTBTeamsEvent}. */
public class FTBTeamsEvent {

    /// See [CollectTeamPropertiesEvent]
    public static class CollectTeamProperties extends BaseEventWithData<CollectTeamPropertiesEvent.Data> {

        public CollectTeamProperties(CollectTeamPropertiesEvent.Data eventData) {
            super(eventData);
        }

        public void addProperty(TeamProperty<?> property) {
            data.addProperty(property);
        }
    }

    /// See [TeamInfoEvent]
    public static class TeamInfo extends BaseEventWithData<TeamInfoEvent.Data> {

        public TeamInfo(TeamInfoEvent.Data eventData) {
            super(eventData);
        }

        public void add(Component line) {
            data.consumer()
                .accept(line);
        }
    }

    /// See [TeamPlayerLoggedInEvent]
    public static class TeamPlayerLoggedIn extends BaseEventWithData<TeamPlayerLoggedInEvent.Data> {

        public TeamPlayerLoggedIn(TeamPlayerLoggedInEvent.Data eventData) {
            super(eventData);
        }
    }

    /// See [TeamCreatedEvent]
    public static class TeamCreated extends BaseEventWithData<TeamCreatedEvent.Data> {

        public TeamCreated(TeamCreatedEvent.Data eventData) {
            super(eventData);
        }
    }

    /// See [TeamDeletedEvent]
    public static class TeamDeleted extends BaseEventWithData<TeamDeletedEvent.Data> {

        public TeamDeleted(TeamDeletedEvent.Data eventData) {
            super(eventData);
        }
    }

    /// See [TeamLoadedEvent]
    public static class TeamLoaded extends BaseEventWithData<TeamLoadedEvent.Data> {

        public TeamLoaded(TeamLoadedEvent.Data eventData) {
            super(eventData);
        }
    }

    /// See [TeamSavedEvent]
    public static class TeamSaved extends BaseEventWithData<TeamSavedEvent.Data> {

        public TeamSaved(TeamSavedEvent.Data eventData) {
            super(eventData);
        }
    }

    /// See [PlayerTransferredOwnershipEvent]
    public static class PlayerTransferredOwnership extends BaseEventWithData<PlayerTransferredOwnershipEvent.Data> {

        public PlayerTransferredOwnership(PlayerTransferredOwnershipEvent.Data eventData) {
            super(eventData);
        }
    }

    /// See [TeamPropertiesChangedEvent]
    public static class TeamPropertiesChanged extends BaseEventWithData<TeamPropertiesChangedEvent.Data> {

        public TeamPropertiesChanged(TeamPropertiesChangedEvent.Data eventData) {
            super(eventData);
        }
    }

    /// See [PlayerChangedTeamEvent]
    public static class PlayerChangedTeam extends BaseEventWithData<PlayerChangedTeamEvent.Data> {

        public PlayerChangedTeam(PlayerChangedTeamEvent.Data eventData) {
            super(eventData);
        }
    }

    /// See [PlayerJoinedPartyTeamEvent]
    public static class PlayerJoinedPartyTeam extends BaseEventWithData<PlayerJoinedPartyTeamEvent.Data> {

        public PlayerJoinedPartyTeam(PlayerJoinedPartyTeamEvent.Data eventData) {
            super(eventData);
        }
    }

    /// See [PlayerLeftPartyTeamEvent]
    public static class PlayerLeftPartyTeam extends BaseEventWithData<PlayerLeftPartyTeamEvent.Data> {

        public PlayerLeftPartyTeam(PlayerLeftPartyTeamEvent.Data eventData) {
            super(eventData);
        }
    }

    /// See [TeamAllyEvent]
    public static class TeamAlly extends BaseEventWithData<TeamAllyEvent.Data> {

        public TeamAlly(TeamAllyEvent.Data eventData) {
            super(eventData);
        }
    }

    /// See [TeamManagerEvent]
    public static class TeamManager extends BaseEventWithData<TeamManagerEvent.Data> {

        public TeamManager(TeamManagerEvent.Data eventData) {
            super(eventData);
        }

        public TeamManagerEvent.Action getAction() {
            return getEventData().action();
        }
    }
}
