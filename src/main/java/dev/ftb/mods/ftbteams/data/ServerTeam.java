package dev.ftb.mods.ftbteams.data;

import java.util.UUID;

import com.mojang.brigadier.Command;

import dev.ftb.mods.ftblibrary.modern.commands.CommandSourceStack;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftblibrary.platform.event.NativeEventPosting;
import dev.ftb.mods.ftbteams.api.event.TeamDeletedEvent;

public class ServerTeam extends AbstractTeam {

    public ServerTeam(TeamManagerImpl manager, UUID id) {
        super(manager, id);
    }

    @Override
    public TeamType getType() {
        return TeamType.SERVER;
    }

    @Override
    public boolean isServerTeam() {
        return true;
    }

    public int delete(CommandSourceStack source) {
        markDirty();

        invalidateTeam();

        manager.deleteTeam(this);
        manager.syncToAll(this);

        source.sendSuccess(() -> Component.translatable("ftbteams.message.deleted_server_team", getShortName()), true);

        NativeEventPosting.INSTANCE.postEvent(new TeamDeletedEvent.Data(this));

        return Command.SINGLE_SUCCESS;
    }
}
