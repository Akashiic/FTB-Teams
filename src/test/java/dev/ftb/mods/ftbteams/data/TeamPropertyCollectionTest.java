package dev.ftb.mods.ftbteams.data;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import net.minecraft.util.ResourceLocation;

import org.junit.jupiter.api.Test;

import dev.ftb.mods.ftbteams.api.property.BooleanProperty;
import dev.ftb.mods.ftbteams.api.property.IntProperty;
import dev.ftb.mods.ftbteams.api.property.StringListProperty;
import dev.ftb.mods.ftbteams.api.property.TeamProperty;

class TeamPropertyCollectionTest {

    private static final ResourceLocation ID = new ResourceLocation("ftbchunks", "allow_named_fake_players");

    @Test
    void listsRoundTripAndCanBeCleared() {
        var property = new StringListProperty(ID, List.of());
        var names = List.of("[BuildCraft]", "77456a1f-b9f9-3f84-8863-ddef5b8e2209");
        assertEquals(
            names,
            property.fromString(property.toString(names))
                .orElseThrow());
        var list = property.fromJson(property.toJson(names))
            .orElseThrow();
        list.clear();
        assertEquals(
            list,
            property.fromString("[]")
                .orElseThrow());
        assertTrue(
            property.fromString("missing brackets")
                .isEmpty());
    }

    @Test
    void onlyRegisteredEditablePropertiesOfTheRightTypeAreAccepted() {
        var server = new TeamPropertyCollectionImpl();
        var hidden = new BooleanProperty(new ResourceLocation("test", "hidden"), false).hidden();
        var locked = new BooleanProperty(new ResourceLocation("ftbchunks", "bypass_protection"), false)
            .notPlayerEditable();
        server.set(locked, false);
        server.set(hidden, false);
        server.set(new StringListProperty(ID, List.of()), List.of());
        var client = new TeamPropertyCollectionImpl();
        client.set(new BooleanProperty(locked.getId(), true), true);
        client.set(new BooleanProperty(hidden.getId(), true), true);
        client.set(new BooleanProperty(new ResourceLocation("test", "unknown"), true), true);
        client.set(new BooleanProperty(ID, true), true);
        assertEquals(
            0,
            server.editableUpdatesFrom(client)
                .size());
    }

    @Test
    void syncFlagsAndBoundsComeFromTheServer() {
        var server = new TeamPropertyCollectionImpl();
        var names = new StringListProperty(ID, List.of());
        var limit = new IntProperty(new ResourceLocation("test", "limit"), 5, 1, 10).syncToAll();
        server.set(names, List.of());
        server.set(limit, 5);
        var client = new TeamPropertyCollectionImpl();
        client.set(new StringListProperty(ID, List.of()).syncToAll(), List.of("[BuildCraft]"));
        client.set(new IntProperty(limit.getId(), 0), 200);
        var result = server.editableUpdatesFrom(client);
        assertEquals(List.of("[BuildCraft]"), result.get(names));
        var published = result.copyIf(TeamProperty::shouldSyncToAll);
        assertEquals(1, published.size());
        assertEquals(10, published.get(limit));
        assertTrue(
            published.get(names)
                .isEmpty());
    }
}
