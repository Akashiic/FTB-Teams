package dev.ftb.mods.ftbteams;

import java.io.IOException;
import java.util.function.Function;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.event.world.WorldEvent;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.Nullable;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerAboutToStartEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import dev.ftb.mods.ftblibrary.config.manager.ConfigManager;
import dev.ftb.mods.ftblibrary.modern.ChatFormatting;
import dev.ftb.mods.ftblibrary.modern.commands.BrigadierCommands;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftblibrary.modern.network.chat.VanillaComponents;
import dev.ftb.mods.ftblibrary.modern.util.Util;
import dev.ftb.mods.ftblibrary.platform.Platform;
import dev.ftb.mods.ftblibrary.platform.event.NativeEventPosting;
import dev.ftb.mods.ftblibrary.platform.forge.ServerTasks;
import dev.ftb.mods.ftblibrary.util.result.Outcome;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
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
import dev.ftb.mods.ftbteams.api.forge.FTBTeamsEvent;
import dev.ftb.mods.ftbteams.api.property.TeamProperties;
import dev.ftb.mods.ftbteams.client.FTBTeamsForgeClient;
import dev.ftb.mods.ftbteams.command.FTBTeamsCommands;
import dev.ftb.mods.ftbteams.config.ServerConfig;
import dev.ftb.mods.ftbteams.data.PartyTeam;
import dev.ftb.mods.ftbteams.data.TeamManagerImpl;
import dev.ftb.mods.ftbteams.net.FTBTeamsNet;

/**
 * FTB Teams for Forge 1.7.10: upstream's mod class and its NeoForge wiring together, on FML and Forge events. The
 * platform-neutral team events are posted on {@code MinecraftForge.EVENT_BUS} as {@link FTBTeamsEvent}s.
 */
@Mod(
    modid = FTBTeamsAPI.MOD_ID,
    name = FTBTeamsAPI.MOD_NAME,
    version = Tags.VERSION,
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:ftblibrary")
public class FTBTeams {

    public static final Logger LOGGER = LogManager.getLogger(FTBTeamsAPI.MOD_NAME);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ConfigManager.getInstance()
            .registerServerConfig(
                ServerConfig.CONFIG,
                FTBTeamsAPI.MOD_ID + ".config.server",
                true,
                ServerConfig::onChanged);

        FTBTeamsAPI._init(FTBTeamsAPIImpl.INSTANCE);
        FTBTeamsNet.register();
        BrigadierCommands.register(dispatcher -> new FTBTeamsCommands().register(dispatcher));

        registerEventPosters();
        MinecraftForge.EVENT_BUS.register(this);
        FMLCommonHandler.instance()
            .bus()
            .register(this);

        if (event.getSide()
            .isClient()) {
            FTBTeamsForgeClient.init();
        }
    }

    private static <T> void post(Class<T> dataClass, Function<T, ? extends Event> factory) {
        NativeEventPosting.INSTANCE
            .registerEvent(dataClass, data -> MinecraftForge.EVENT_BUS.post(factory.apply(data)));
    }

    private static void registerEventPosters() {
        post(PlayerJoinedPartyTeamEvent.Data.class, FTBTeamsEvent.PlayerJoinedPartyTeam::new);
        post(PlayerLeftPartyTeamEvent.Data.class, FTBTeamsEvent.PlayerLeftPartyTeam::new);
        post(TeamPlayerLoggedInEvent.Data.class, FTBTeamsEvent.TeamPlayerLoggedIn::new);
        post(TeamInfoEvent.Data.class, FTBTeamsEvent.TeamInfo::new);
        post(TeamCreatedEvent.Data.class, FTBTeamsEvent.TeamCreated::new);
        post(TeamDeletedEvent.Data.class, FTBTeamsEvent.TeamDeleted::new);
        post(TeamLoadedEvent.Data.class, FTBTeamsEvent.TeamLoaded::new);
        post(TeamSavedEvent.Data.class, FTBTeamsEvent.TeamSaved::new);
        post(PlayerTransferredOwnershipEvent.Data.class, FTBTeamsEvent.PlayerTransferredOwnership::new);
        post(CollectTeamPropertiesEvent.Data.class, FTBTeamsEvent.CollectTeamProperties::new);
        post(PlayerChangedTeamEvent.Data.class, FTBTeamsEvent.PlayerChangedTeam::new);
        post(TeamAllyEvent.Data.class, FTBTeamsEvent.TeamAlly::new);
        post(TeamPropertiesChangedEvent.Data.class, FTBTeamsEvent.TeamPropertiesChanged::new);
        post(TeamManagerEvent.Data.class, FTBTeamsEvent.TeamManager::new);
    }

    @Mod.EventHandler
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {
        TeamManagerImpl.INSTANCE = new TeamManagerImpl(event.getServer());
        NativeEventPosting.INSTANCE
            .postEvent(new TeamManagerEvent.Data(TeamManagerImpl.INSTANCE, TeamManagerEvent.Action.CREATED));
        try {
            TeamManagerImpl.INSTANCE.load();
        } catch (IOException e) {
            FTBTeams.LOGGER.error("Load failure for team manager: {}", e.getMessage());
        }
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        // Not ported: the NBT editor handler for team data (FTB Library's NBT editor is not ported).
        ScoreboardTeamHelper.checkAllTeams(TeamManagerImpl.INSTANCE);
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        if (TeamManagerImpl.INSTANCE != null) {
            NativeEventPosting.INSTANCE
                .postEvent(new TeamManagerEvent.Data(TeamManagerImpl.INSTANCE, TeamManagerEvent.Action.DESTROYED));
            TeamManagerImpl.INSTANCE = null;
        }
    }

    @SubscribeEvent
    public void worldSaved(WorldEvent.Save event) {
        // Every dimension fires a save; the overworld's is enough.
        if (!event.world.isRemote && event.world.provider.dimensionId == 0 && TeamManagerImpl.INSTANCE != null) {
            TeamManagerImpl.INSTANCE.saveNow();
        }
    }

    @SubscribeEvent
    public void onCollectProperties(FTBTeamsEvent.CollectTeamProperties event) {
        addBuiltinTeamProperties(event.getEventData());
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP player && !Platform.get()
            .misc()
            .isFakePlayer(player)) {
            playerLoggedIn(player);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP player && !Platform.get()
            .misc()
            .isFakePlayer(player)) {
            playerLoggedOut(player);
        }
    }

    @SubscribeEvent
    public void onServerChat(ServerChatEvent event) {
        if (redirectChatMessage(event.player, VanillaComponents.fromVanilla(event.component)).isSuccess()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(Clone event) {
        if (event.original instanceof EntityPlayerMP original && event.entityPlayer instanceof EntityPlayerMP newPlayer
            && !Platform.get()
                .misc()
                .isFakePlayer(original)) {
            playerCloned(original, newPlayer, !event.wasDeath);
        }
    }

    public void addBuiltinTeamProperties(CollectTeamPropertiesEvent.Data eventData) {
        eventData.addProperty(TeamProperties.DISPLAY_NAME);
        eventData.addProperty(TeamProperties.DESCRIPTION);
        eventData.addProperty(TeamProperties.COLOR);
        eventData.addProperty(TeamProperties.FREE_TO_JOIN);
        eventData.addProperty(TeamProperties.MAX_MSG_HISTORY_SIZE);
        eventData.addProperty(TeamProperties.TEAM_STAGES);
        eventData.addProperty(TeamProperties.LIVES_REMAINING);
    }

    public void playerLoggedIn(EntityPlayerMP player) {
        if (TeamManagerImpl.INSTANCE != null) {
            TeamManagerImpl.INSTANCE.playerLoggedIn(player, player.getUniqueID(), player.getCommandSenderName());

            ScoreboardTeamHelper.checkPlayer(TeamManagerImpl.INSTANCE, player);
        }
    }

    public void playerLoggedOut(EntityPlayerMP player) {
        if (TeamManagerImpl.INSTANCE != null) {
            TeamManagerImpl.INSTANCE.playerLoggedOut(player);
        }
    }

    public Outcome redirectChatMessage(@Nullable EntityPlayerMP player, Component component) {
        if (TeamManagerImpl.INSTANCE != null && player != null
            && !Platform.get()
                .misc()
                .isFakePlayer(player)
            && TeamManagerImpl.INSTANCE.isChatRedirected(player)) {
            return FTBTeamsAPI.api()
                .getManager()
                .getTeamForPlayer(player)
                .map(team -> {
                    team.sendMessage(player.getUniqueID(), component);
                    return Outcome.SUCCESS;
                })
                .orElse(Outcome.PASS);
        }
        return Outcome.PASS;
    }

    public static void playerCloned(EntityPlayerMP ignoredOldPlayer, EntityPlayerMP newPlayer, boolean wonGame) {
        if (!wonGame) {
            ServerConfig.limitedLives()
                .ifPresent(
                    maxLives -> FTBTeamsAPI.api()
                        .getManager()
                        .getTeamForPlayer(newPlayer)
                        .ifPresent(team -> {
                            if (team instanceof PartyTeam partyTeam) {
                                // defer a tick so player is alive again and gets client team syncs
                                ServerTasks.schedule(() -> {
                                    int newLives = partyTeam.getProperty(TeamProperties.LIVES_REMAINING) - 1;
                                    if (newLives >= 0) {
                                        partyTeam.setProperty(TeamProperties.LIVES_REMAINING, newLives);
                                        partyTeam.syncOnePropertyToTeam(TeamProperties.LIVES_REMAINING, newLives);
                                        partyTeam.sendMessage(
                                            Util.NIL_UUID,
                                            Component.translatable("ftbteams.lost_a_life", newLives, maxLives)
                                                .withStyle(ChatFormatting.RED));
                                    } else {
                                        kickPlayerNoLivesLeft(newPlayer, partyTeam);
                                    }
                                });
                            }
                        }));
        }
    }

    private static void kickPlayerNoLivesLeft(EntityPlayerMP player, PartyTeam partyTeam) {
        try {
            if (partyTeam.getOnlineMembers()
                .size() > 1) {
                partyTeam.sendMessage(
                    Util.NIL_UUID,
                    Component.translatable("ftbteams.kicked_no_lives", player.getCommandSenderName())
                        .withStyle(ChatFormatting.RED));
            } else {
                partyTeam.sendMessage(
                    Util.NIL_UUID,
                    Component.translatable("ftbteams.disbanded_no_lives")
                        .withStyle(ChatFormatting.RED));
            }
            partyTeam.kickPlayerForcibly(player);
        } catch (CommandSyntaxException e) {
            FTBTeams.LOGGER.error(
                "can't kick player {} from 0-lives team {}: {}",
                player.getUniqueID(),
                partyTeam.getTeamId(),
                e.getMessage());
        }
    }
}
