package dev.ftb.mods.ftbteams.data;

import dev.ftb.mods.ftbteams.FTBTeamsAPIImpl;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftblibrary.modern.network.chat.ComponentSerialization;
import dev.ftb.mods.ftblibrary.modern.network.codec.ByteBufCodecs;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import net.minecraft.entity.player.EntityPlayerMP;

public record PlayerPermissions(boolean createParty, boolean invitePlayer, boolean addAlly, Component partyPreventionReason) {
    public static final StreamCodec<FriendlyByteBuf, PlayerPermissions> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, PlayerPermissions::createParty,
            ByteBufCodecs.BOOL, PlayerPermissions::invitePlayer,
            ByteBufCodecs.BOOL, PlayerPermissions::addAlly,
            ComponentSerialization.STREAM_CODEC, PlayerPermissions::partyPreventionReason,
            PlayerPermissions::new
    );

    public static PlayerPermissions forPlayer(EntityPlayerMP player) {
        var res = FTBTeamsAPIImpl.INSTANCE.validatePartyCreation(player);
        return new PlayerPermissions(
                FTBTUtils.canPlayerUseCommand(player, "ftbteams.party.create") && res.isSuccess(),
                FTBTUtils.canPlayerUseCommand(player, "ftbteams.party.invite"),
                FTBTUtils.canPlayerUseCommand(player, "ftbteams.party.allies.add"),
                res.reason()
        );
    }
}
