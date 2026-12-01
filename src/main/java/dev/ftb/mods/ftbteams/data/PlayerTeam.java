package dev.ftb.mods.ftbteams.data;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import org.jspecify.annotations.Nullable;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import de.marhali.json5.Json5Object;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.json5.Json5Util;
import dev.ftb.mods.ftblibrary.modern.server.players.NameAndId;
import dev.ftb.mods.ftblibrary.platform.network.Server2PlayNetworking;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.TeamRank;
import dev.ftb.mods.ftbteams.api.client.KnownClientPlayer;
import dev.ftb.mods.ftbteams.net.UpdatePresenceMessage;

public class PlayerTeam extends AbstractTeam {

    private String playerName;
    private boolean online;
    private AbstractTeam effectiveTeam;

    public PlayerTeam(TeamManagerImpl manager, UUID id) {
        super(manager, id);

        playerName = "";
        online = false;
        effectiveTeam = this;
    }

    @Override
    public UUID getTeamId() {
        return effectiveTeam.getId();
    }

    @Override
    public TeamType getType() {
        return TeamType.PLAYER;
    }

    @Override
    public boolean isPlayerTeam() {
        return true;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public AbstractTeam getEffectiveTeam() {
        return effectiveTeam;
    }

    public void setEffectiveTeam(AbstractTeam effectiveTeam) {
        this.effectiveTeam = effectiveTeam;
    }

    @Override
    protected void serializeExtraJson(Json5Object json) {
        json.addProperty("player_name", playerName);
    }

    @Override
    public void deserializeJson(Json5Object json) {
        super.deserializeJson(json);

        playerName = Json5Util.getString(json, "player_name")
            .orElse("");
    }

    @Nullable
    public EntityPlayerMP getPlayer() {
        return FTBTUtils.getPlayerByUUID(manager.getServer(), id);
    }

    @Override
    public TeamRank getRankForPlayer(UUID playerId) {
        return playerId.equals(id) ? TeamRank.OWNER : super.getRankForPlayer(playerId);
    }

    @Override
    public List<EntityPlayerMP> getOnlineMembers() {
        EntityPlayerMP p = getPlayer();
        return p == null ? Collections.emptyList() : Collections.singletonList(p);
    }

    public void updatePresence() {
        Server2PlayNetworking.sendToAllPlayers(manager.getServer(), new UpdatePresenceMessage(createClientPlayer()));
    }

    public Team createParty(UUID playerId, @Nullable EntityPlayerMP player, String name, String description, int color,
        Set<GameProfile> invited) throws CommandSyntaxException {
        PartyTeam team = manager.createParty(playerId, player, name, description, Color4I.rgb(color));
        if (player != null) {
            team.invite(
                player,
                invited.stream()
                    .map(NameAndId::new)
                    .toList());
        }
        return team;
    }

    public KnownClientPlayer createClientPlayer() {
        return new KnownClientPlayer(isOnline(), getTeamId(), new GameProfile(getId(), getPlayerName()));
    }
}
