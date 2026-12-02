package dev.ftb.mods.ftbteams.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.ftb.mods.ftblibrary.api.forge.FTBLibraryEvent;
import dev.ftb.mods.ftbteams.net.OpenGUIMessage;

/** Upstream's {@code FTBTeamsNeoForgeClient}, on Forge 1.7.10 events. Client side only. */
public final class FTBTeamsForgeClient {

    private FTBTeamsForgeClient() {}

    public static void init() {
        FTBTeamsClient.init();

        FTBTeamsForgeClient handler = new FTBTeamsForgeClient();
        MinecraftForge.EVENT_BUS.register(handler);
        FMLCommonHandler.instance()
            .bus()
            .register(handler);
    }

    @SubscribeEvent
    public void onCustomClick(FTBLibraryEvent.CustomClick event) {
        if (FTBTeamsClient.OPEN_GUI_ID.equals(
            event.getEventData()
                .id())) {
            OpenGUIMessage.sendToServer();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            FTBTeamsClient.keyPressed(Minecraft.getMinecraft());
        }
    }

    @SubscribeEvent
    public void onSidebarButtonCreated(FTBLibraryEvent.SidebarButtonCreated event) {
        FTBTeamsClient.onSidebarButtonCreated(event.getEventData());
    }
}
