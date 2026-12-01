package dev.ftb.mods.ftbteams;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;

import org.jspecify.annotations.Nullable;

import com.mojang.authlib.GameProfile;

import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.modern.ChatFormatting;
import dev.ftb.mods.ftblibrary.modern.server.players.NameAndId;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.TeamManager;
import dev.ftb.mods.ftbteams.api.property.TeamProperties;
import dev.ftb.mods.ftbteams.config.ServerConfig;
import dev.ftb.mods.ftbteams.data.TeamManagerImpl;

/**
 * Mirrors party teams as vanilla scoreboard teams. 1.7.10 differences: team names are limited to 16 characters (the
 * client reads at most that), so a team is {@code ftbt} + the first 12 hex digits of its UUID; the colour is a name
 * prefix (1.7.10 teams have no colour field); there are no collision, name tag or death message settings.
 */
public class ScoreboardTeamHelper {

    public static final String TEAM_PREFIX = "ftbt";
    private static final int NAME_LIMIT = 16;
    private static final int DISPLAY_NAME_LIMIT = 32;

    /// Called on server startup to ensure that every party team has a corresponding vanilla team
    /// associated with it. Also remove any orphaned vanilla teams (where the FTB team has gone).
    public static void checkAllTeams(@Nullable TeamManager manager) {
        if (ServerConfig.SCOREBOARD_TEAM_SYNC.get() && manager != null) {
            Scoreboard scoreboard = manager.getServer()
                .worldServerForDimension(0)
                .getScoreboard();

            List<String> expected = new ArrayList<>();
            manager.getTeams()
                .forEach(ftbTeam -> {
                    if (ftbTeam.isPartyTeam()) {
                        String teamName = makeScoreboardTeamName(ftbTeam);
                        expected.add(teamName);
                        if (scoreboard.getTeam(teamName) == null) {
                            createNewScoreboardTeam(manager.getServer(), ftbTeam, null);
                        }
                    }
                });

            List<ScorePlayerTeam> toRemove = new ArrayList<>();
            for (Object o : (Collection<?>) scoreboard.getTeams()) {
                ScorePlayerTeam sbTeam = (ScorePlayerTeam) o;
                if (sbTeam.getRegisteredName()
                    .startsWith(TEAM_PREFIX)
                    && sbTeam.getRegisteredName()
                        .length() == NAME_LIMIT
                    && !expected.contains(sbTeam.getRegisteredName())) {
                    toRemove.add(sbTeam);
                }
            }
            toRemove.forEach(scoreboard::removeTeam);
        }
    }

    /// Called on player login to ensure the player is a member of a scoreboard team, if they're in a FTB party team.
    public static void checkPlayer(TeamManagerImpl manager, EntityPlayerMP player) {
        if (ServerConfig.SCOREBOARD_TEAM_SYNC.get()) {
            manager.getTeamForPlayer(player)
                .ifPresent(ftbTeam -> {
                    if (ftbTeam.isPartyTeam()) {
                        var sbTeam = scoreboard(manager.getServer()).getPlayersTeam(player.getCommandSenderName());
                        if (sbTeam == null || !sbTeam.getRegisteredName()
                            .equals(makeScoreboardTeamName(ftbTeam))) {
                            addPlayerToTeam(manager.getServer(), ftbTeam, NameAndId.of(player));
                        }
                    }
                });
        }
    }

    /// Called when a team's properties have changed; sync any relevant property data to the scoreboard team
    public static void onPropertiesChanged(MinecraftServer server, Team ftbTeam) {
        if (ServerConfig.SCOREBOARD_TEAM_SYNC.get()) {
            var sbTeam = getScoreboardTeam(server, ftbTeam);
            if (sbTeam != null) {
                syncTeamProps(ftbTeam, sbTeam);
            }
        }
    }

    private static Scoreboard scoreboard(MinecraftServer server) {
        return server.worldServerForDimension(0)
            .getScoreboard();
    }

    @Nullable
    public static ScorePlayerTeam getScoreboardTeam(MinecraftServer server, Team ftbTeam) {
        return scoreboard(server).getTeam(makeScoreboardTeamName(ftbTeam));
    }

    public static void removeScoreboardTeam(MinecraftServer server, Team ftbTeam) {
        if (ServerConfig.SCOREBOARD_TEAM_SYNC.get()) {
            ScorePlayerTeam team = getScoreboardTeam(server, ftbTeam);
            if (team != null) {
                scoreboard(server).removeTeam(team);
                FTBTeams.LOGGER.info(
                    "removed scoreboard team {} (FTB Team id {})",
                    team.getRegisteredName(),
                    ftbTeam.getShortName());
            }
        }
    }

    public static void addPlayerToTeam(MinecraftServer server, Team ftbTeam, NameAndId playerProfile) {
        if (ServerConfig.SCOREBOARD_TEAM_SYNC.get()) {
            var playerTeam = getScoreboardTeam(server, ftbTeam);
            if (playerTeam == null) {
                // also handles adding the player
                createNewScoreboardTeam(server, ftbTeam, playerProfile);
            } else {
                scoreboard(server).func_151392_a(playerProfile.getName(), playerTeam.getRegisteredName());
                FTBTeams.LOGGER.info(
                    "added player {} to scoreboard team {} (FTB Team id {})",
                    playerProfile.getName(),
                    playerTeam.getRegisteredName(),
                    ftbTeam.getShortName());
            }
        }
    }

    /** A player's name from the server's profile cache (filled for anyone who has played here). */
    @Nullable
    private static String nameOf(MinecraftServer server, UUID id) {
        GameProfile profile = server.func_152358_ax()
            .func_152652_a(id);
        return profile == null ? null : profile.getName();
    }

    public static void addPlayerToTeam(MinecraftServer server, Team team, UUID playerId) {
        if (ServerConfig.SCOREBOARD_TEAM_SYNC.get()) {
            String name = nameOf(server, playerId);
            if (name != null) {
                addPlayerToTeam(server, team, new NameAndId(playerId, name));
            }
        }
    }

    public static void removePlayerFromTeam(MinecraftServer server, UUID id, Team ftbTeam) {
        if (ServerConfig.SCOREBOARD_TEAM_SYNC.get()) {
            var playerTeam = getScoreboardTeam(server, ftbTeam);
            String name = nameOf(server, id);
            if (playerTeam != null && name != null
                && playerTeam.getMembershipCollection()
                    .contains(name)) {
                scoreboard(server).removePlayerFromTeam(name, playerTeam);
                FTBTeams.LOGGER.info(
                    "removed player {} from scoreboard team {} (FTB Team id {})",
                    name,
                    playerTeam.getRegisteredName(),
                    ftbTeam.getShortName());
            }
        }
    }

    private static void syncTeamProps(Team ftbTeam, ScorePlayerTeam sbTeam) {
        String display = ftbTeam.getShortName();
        sbTeam.setTeamName(display.length() > DISPLAY_NAME_LIMIT ? display.substring(0, DISPLAY_NAME_LIMIT) : display);
        ChatFormatting color = getBestColor(ftbTeam.getProperty(TeamProperties.COLOR));
        sbTeam.setNamePrefix(color.toString());
        sbTeam.setNameSuffix(ChatFormatting.RESET.toString());

        sbTeam.setAllowFriendlyFire(ServerConfig.SCOREBOARD_FRIENDLY_FIRE.get());
        sbTeam.setSeeFriendlyInvisiblesEnabled(ServerConfig.SCOREBOARD_FRIENDLY_INVIS.get());
    }

    public static void resync() {
        if (ServerConfig.SCOREBOARD_TEAM_SYNC.get()) {
            TeamManager manager = FTBTeamsAPI.api()
                .getManager();
            manager.getTeams()
                .forEach(team -> {
                    if (team.isPartyTeam()) {
                        onPropertiesChanged(manager.getServer(), team);
                    }
                });
        }
    }

    private static void createNewScoreboardTeam(MinecraftServer server, Team ftbTeam, @Nullable NameAndId teamOwner) {
        if (ServerConfig.SCOREBOARD_TEAM_SYNC.get()) {
            String teamName = makeScoreboardTeamName(ftbTeam);
            var sbTeam = scoreboard(server).createTeam(teamName);

            syncTeamProps(ftbTeam, sbTeam);

            if (teamOwner != null) {
                scoreboard(server).func_151392_a(teamOwner.name(), teamName);
            }
            ftbTeam.getMembers()
                .forEach(id -> {
                    if (teamOwner == null || !teamOwner.id()
                        .equals(id)) {
                        String name = nameOf(server, id);
                        if (name != null) {
                            scoreboard(server).func_151392_a(name, teamName);
                        }
                    }
                });

            FTBTeams.LOGGER.info("created new scoreboard team {} for FTB Team {}", teamName, ftbTeam.getShortName());
        }
    }

    /** {@code ftbt} + 12 hex digits of the team UUID: 16 characters, 1.7.10's limit. */
    private static String makeScoreboardTeamName(Team ftbTeam) {
        String hex = ftbTeam.getTeamId()
            .toString()
            .replace("-", "");
        return TEAM_PREFIX + hex.substring(0, NAME_LIMIT - TEAM_PREFIX.length());
    }

    private static ChatFormatting getBestColor(Color4I target) {
        double best = Double.MAX_VALUE;
        ChatFormatting res = ChatFormatting.WHITE;
        for (var cf : ChatFormatting.values()) {
            if (cf.getColor() != null) {
                Color4I col1 = Color4I.rgb(cf.getColor());
                double dist = yCbCrColorDistance(col1, target);
                if (dist < best) {
                    best = dist;
                    res = cf;
                }
            }
        }
        return res;
    }

    private static double yCbCrColorDistance(Color4I c1, Color4I c2) {
        double[] result1 = chrominanceLuminance(c1);
        double[] result2 = chrominanceLuminance(c2);
        double deltaLuminance = result1[0] - result2[0];
        double delta_Cb = result1[1] - result2[1];
        double delta_Cr = result1[2] - result2[2];
        return Math.sqrt(deltaLuminance * deltaLuminance + delta_Cb * delta_Cb + delta_Cr * delta_Cr);
    }

    private static double[] chrominanceLuminance(Color4I color) {
        double luminance = 0.299 * color.redf() + 0.587 * color.greenf() + 0.114 * color.bluef();
        double Cb = 0.564 * (color.bluef() - luminance);
        double Cr = 0.713 * (color.redf() - luminance);
        return new double[] { luminance, Cb, Cr };
    }
}
