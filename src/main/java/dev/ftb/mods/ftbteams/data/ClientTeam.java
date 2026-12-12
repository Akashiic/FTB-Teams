package dev.ftb.mods.ftbteams.data;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import org.jspecify.annotations.Nullable;

import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.util.Util;
import dev.ftb.mods.ftblibrary.platform.event.NativeEventPosting;
import dev.ftb.mods.ftbteams.api.TeamMessage;
import dev.ftb.mods.ftbteams.api.TeamRank;
import dev.ftb.mods.ftbteams.api.event.TeamPropertiesChangedEvent;
import dev.ftb.mods.ftbteams.api.property.TeamProperty;
import dev.ftb.mods.ftbteams.api.property.TeamPropertyCollection;
import dev.ftb.mods.ftbteams.client.gui.MyTeamScreen;

public class ClientTeam extends AbstractTeamBase {

    public static final StreamCodec<FriendlyByteBuf, ClientTeam> STREAM_CODEC = StreamCodec
        .of(ClientTeam::toNet, ClientTeam::fromNet);

    public static final ClientTeam NONE = invalidTeam(null);

    private final TeamType type;
    private final UUID ownerID;
    private final boolean toBeRemoved; // true when server is sync'ing a team deletion
    private BooleanSupplier fullSyncSupplier = () -> false;

    private ClientTeam(UUID id, UUID ownerId, TeamType type, boolean toBeRemoved, TeamPropertyCollection properties) {
        super(id, properties);

        this.ownerID = ownerId;
        this.type = type;
        this.toBeRemoved = toBeRemoved;
    }

    public static ClientTeam invalidTeam(@Nullable AbstractTeam team) {
        return new ClientTeam(
            team == null ? Util.NIL_UUID : team.getId(),
            Util.NIL_UUID,
            team == null ? TeamType.PLAYER : team.getType(),
            true,
            new TeamPropertyCollectionImpl());
    }

    public static ClientTeam copyOf(AbstractTeam team) {
        ClientTeam clientTeam = new ClientTeam(team.id, team.getOwner(), team.getType(), false, team.properties.copy());
        clientTeam.ranks.putAll(team.ranks);
        return clientTeam;
    }

    @Override
    public <T> void syncOnePropertyToAll(MinecraftServer server, TeamProperty<T> property, T value) {
        // no-op
    }

    @Override
    public <T> void syncOnePropertyToTeam(TeamProperty<T> property, T value) {
        // no-op
    }

    @Override
    public TeamType getType() {
        return type;
    }

    @Override
    public UUID getOwner() {
        return ownerID;
    }

    @Override
    public void sendMessage(UUID senderId, String message) {
        // no-op
    }

    @Override
    public void sendMessage(UUID senderId, Component message) {
        // no-op
    }

    @Override
    public List<Component> getTeamInfo() {
        return List.of();
    }

    @Override
    public boolean isClientTeam() {
        return true;
    }

    @Override
    public Collection<EntityPlayerMP> getOnlineMembers() {
        return List.of();
    }

    @Override
    public boolean isValid() {
        return !toBeRemoved();
    }

    @Override
    public boolean isPlayerTeam() {
        return type == TeamType.PLAYER;
    }

    @Override
    public boolean isPartyTeam() {
        return type == TeamType.PARTY;
    }

    @Override
    public boolean isServerTeam() {
        return type == TeamType.SERVER;
    }

    public void setMessageHistory(List<TeamMessage> messages) {
        messageHistory.clear();
        messageHistory.addAll(messages);
    }

    public boolean toBeRemoved() {
        return toBeRemoved;
    }

    public void updateProperties(TeamPropertyCollection newProps) {
        TeamPropertyCollection old = properties.copy();
        properties.updateFrom(newProps);

        NativeEventPosting.INSTANCE.postEvent(new TeamPropertiesChangedEvent.Data(this, old, true));

        MyTeamScreen.refreshIfOpen();
    }

    public void setFullSyncRequired(BooleanSupplier fullSyncSupplier) {
        this.fullSyncSupplier = fullSyncSupplier;
    }

    private static ClientTeam fromNet(FriendlyByteBuf buffer) {
        UUID id = buffer.readUUID();
        UUID ownerID = buffer.readBoolean() ? buffer.readUUID() : Util.NIL_UUID;
        TeamType type = buffer.readEnum(TeamType.class);
        boolean mustRemove = buffer.readBoolean();

        TeamPropertyCollection props = TeamPropertyCollectionImpl.STREAM_CODEC.decode(buffer);
        ClientTeam clientTeam = new ClientTeam(id, ownerID, type, mustRemove, props);

        int nMembers = buffer.readVarInt();
        for (int i = 0; i < nMembers; i++) {
            clientTeam.addMember(buffer.readUUID(), buffer.readEnum(TeamRank.class));
        }

        return clientTeam;
    }

    private static void toNet(FriendlyByteBuf buffer, ClientTeam team) {
        buffer.writeUUID(team.id);

        boolean hasOwner = !team.ownerID.equals(Util.NIL_UUID);
        buffer.writeBoolean(hasOwner);
        if (hasOwner) {
            buffer.writeUUID(team.ownerID);
        }
        buffer.writeEnum(team.type);
        buffer.writeBoolean(team.toBeRemoved);

        if (team.fullSyncSupplier.getAsBoolean()) {
            team.properties.toJson(buffer);
        } else {
            team.properties.writeSyncableOnly(buffer);
        }

        buffer.writeVarInt(team.ranks.size());
        for (Map.Entry<UUID, TeamRank> entry : team.ranks.entrySet()) {
            buffer.writeUUID(entry.getKey());
            buffer.writeEnum(entry.getValue());
        }

        // buffer.writeNbt(team.extraData);
    }
}
