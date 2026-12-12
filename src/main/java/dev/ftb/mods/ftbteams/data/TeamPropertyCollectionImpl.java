package dev.ftb.mods.ftbteams.data;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

import net.minecraft.util.ResourceLocation;

import org.jspecify.annotations.Nullable;

import de.marhali.json5.Json5Element;
import de.marhali.json5.Json5Object;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.codec.StreamCodec;
import dev.ftb.mods.ftblibrary.modern.resources.Identifiers;
import dev.ftb.mods.ftblibrary.platform.event.NativeEventPosting;
import dev.ftb.mods.ftbteams.api.event.CollectTeamPropertiesEvent;
import dev.ftb.mods.ftbteams.api.property.TeamProperty;
import dev.ftb.mods.ftbteams.api.property.TeamPropertyCollection;
import dev.ftb.mods.ftbteams.api.property.TeamPropertyType;
import dev.ftb.mods.ftbteams.api.property.TeamPropertyValue;

public class TeamPropertyCollectionImpl implements TeamPropertyCollection {

    private final PropertyMap map = new PropertyMap();

    public static final StreamCodec<FriendlyByteBuf, TeamPropertyCollection> STREAM_CODEC = StreamCodec
        .of((buffer, props) -> {
            buffer.writeVarInt(props.size());
            props.forEach((prop, value) -> {
                TeamPropertyType.write(buffer, prop);
                prop.writeValue(buffer, value.getValue());
            });
        }, buffer -> {
            TeamPropertyCollectionImpl props = new TeamPropertyCollectionImpl();
            int nProperties = buffer.readVarInt();
            for (int i = 0; i < nProperties; i++) {
                TeamProperty<?> tp = TeamPropertyType.read(buffer);
                props.map.putPropertyFromNetwork(tp, buffer);
            }
            return props;
        });

    /** Only the server's registered definitions decide which values a client can change. */
    public TeamPropertyCollectionImpl editableUpdatesFrom(TeamPropertyCollection submitted) {
        TeamPropertyCollectionImpl updates = new TeamPropertyCollectionImpl();
        submitted.forEach((incoming, value) -> {
            TeamProperty<?> registered = map.byId.get(incoming.getId());
            if (registered != null && registered.isPlayerEditable()
                && !registered.isHidden()
                && registered.getType() == incoming.getType()) {
                updates.setValidated(registered, incoming.toJson(value.getValue()));
            }
        });
        return updates;
    }

    private <T> void setValidated(TeamProperty<T> property, Json5Element value) {
        property.fromJson(value)
            .ifPresent(parsed -> set(property, parsed));
    }

    public void collectProperties() {
        map.clear();

        NativeEventPosting.INSTANCE.postEvent(new CollectTeamPropertiesEvent.Data(map::putDefaultProperty));
    }

    @Override
    public <T> void forEach(BiConsumer<TeamProperty<T>, TeamPropertyValue<T>> consumer) {
        map.forEachProperty(consumer);
    }

    @Override
    public TeamPropertyCollectionImpl copy() {
        return copyIf(_ -> true);
    }

    @Override
    public void updateFrom(TeamPropertyCollection otherProperties) {
        otherProperties.forEach((key, value) -> set(key, value.getValue()));
    }

    @Override
    public <T> T get(TeamProperty<T> key) {
        TeamPropertyValue<T> v = map.getProperty(key);
        return v == null ? key.getDefaultValue() : v.getValue();
    }

    @Override
    public <T> void set(TeamProperty<T> key, T value) {
        if (map.hasProperty(key)) {
            Objects.requireNonNull(map.getProperty(key))
                .setValue(value);
        } else {
            map.putProperty(key, new TeamPropertyValue<>(key, value));
        }
    }

    @Override
    public int size() {
        return map.size();
    }

    @Override
    public TeamPropertyCollectionImpl copyIf(Predicate<TeamProperty<?>> predicate) {
        TeamPropertyCollectionImpl p = new TeamPropertyCollectionImpl();

        map.forEachProperty((key, value) -> {
            if (predicate.test(key)) {
                p.map.putProperty(key, value.copy());
            }
        });

        return p;
    }

    public void toJson(FriendlyByteBuf buffer) {
        TeamPropertyCollectionImpl.STREAM_CODEC.encode(buffer, this);
    }

    public void writeSyncableOnly(FriendlyByteBuf buffer) {
        // this is used when sync'ing team data for a different team
        // player A only needs to know limited info (display name, color...) about team B if A isn't a member of B
        PropertyMap subMap = new PropertyMap();
        map.forEachProperty((prop, _) -> {
            if (prop.shouldSyncToAll()) {
                subMap.backingMap.put(prop, map.backingMap.get(prop));
            }
        });

        buffer.writeVarInt(subMap.size());
        subMap.forEachProperty((key, value) -> {
            TeamPropertyType.write(buffer, key);
            key.writeValue(buffer, value.getValue());
        });
    }

    public void read(Json5Object json) {
        json.asMap()
            .forEach(
                (key, val) -> map.findProperty(key)
                    .ifPresent(prop -> map.putPropertyFromJson(prop, val)));
    }

    public Json5Object toJson(Json5Object tag) {
        map.forEachProperty(
            (key, value) -> tag.add(
                key.getId()
                    .toString(),
                key.toJson(value.getValue())));

        return tag;
    }

    private static class PropertyMap {

        final Map<Object, Object> backingMap = new LinkedHashMap<>();
        final Map<ResourceLocation, TeamProperty<?>> byId = new HashMap<>();

        void clear() {
            backingMap.clear();
            byId.clear();
        }

        boolean hasProperty(TeamProperty<?> prop) {
            return backingMap.containsKey(prop);
        }

        int size() {
            return backingMap.size();
        }

        <T> void putProperty(TeamProperty<T> prop, TeamPropertyValue<T> value) {
            backingMap.put(prop, value);
            byId.put(prop.getId(), prop);
        }

        void putDefaultProperty(TeamProperty<?> prop) {
            backingMap.put(prop, TeamPropertyValue.createDefaultValue(prop));
            byId.put(prop.getId(), prop);
        }

        void putPropertyFromNetwork(TeamProperty<?> prop, FriendlyByteBuf buffer) {
            backingMap.put(prop, TeamPropertyValue.fromNetwork(prop, buffer));
            byId.put(prop.getId(), prop);
        }

        void putPropertyFromJson(TeamProperty<?> prop, Json5Element tag) {
            backingMap.put(prop, TeamPropertyValue.fromJson(prop, tag));
            byId.put(prop.getId(), prop);
        }

        @Nullable
        <T> TeamPropertyValue<T> getProperty(TeamProperty<T> property) {
            // noinspection unchecked
            return (TeamPropertyValue<T>) backingMap.get(property);
        }

        <T> void forEachProperty(BiConsumer<TeamProperty<T>, TeamPropertyValue<T>> consumer) {
            // noinspection unchecked
            backingMap.forEach((k, v) -> consumer.accept((TeamProperty<T>) k, (TeamPropertyValue<T>) v));
        }

        Optional<TeamProperty<?>> findProperty(String key) {
            try {
                return Optional.ofNullable(byId.get(Identifiers.tryParse(key)));
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        }
    }
}
