package dev.ftb.mods.ftbteams.api.event;

import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.entity.player.EntityPlayerMP;

import org.jspecify.annotations.Nullable;

import dev.ftb.mods.ftbteams.api.Team;

/// Fired server-side when a new team is created; could be a player, party, or server team.
///
/// Corresponding platform-native events to listen to:
/// * `FTBTeamsEvent.TeamCreated` (NeoForge)
/// * `FTBTeamsEvents.TEAM_CREATED` (Fabric)
@FunctionalInterface
public interface TeamCreatedEvent extends Consumer<TeamCreatedEvent.Data> {

    /// @param team the team that has just been created
    /// @param creator the player who created the team (this may be null for a server team created via console)
    /// @param creatorId UUID of the creator (`Util.NIL_UUID` if there is no player associated)
    record Data(Team team, @Nullable EntityPlayerMP creator, UUID creatorId) {}
}
