package dev.ftb.mods.ftbteams.api.property;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.util.ResourceLocation;

import com.google.common.base.Joiner;
import com.google.common.base.Splitter;

import de.marhali.json5.Json5Element;
import de.marhali.json5.Json5Object;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;

public class StringMapProperty<T> extends TeamProperty<Map<String, T>> {

    private final TeamPropertyType<Map<String, T>> propType;
    private final Function<String, T> fromString;
    private final BiConsumer<FriendlyByteBuf, T> toNet;
    private final Function<FriendlyByteBuf, T> fromNet;

    protected StringMapProperty(ResourceLocation id, Supplier<Map<String, T>> defaultValue,
        TeamPropertyType<Map<String, T>> propType, Function<String, T> fromString, BiConsumer<FriendlyByteBuf, T> toNet,
        Function<FriendlyByteBuf, T> fromNet) {
        super(id, defaultValue);
        this.propType = propType;
        this.fromString = fromString;
        this.toNet = toNet;
        this.fromNet = fromNet;
    }

    @Override
    public TeamPropertyType<Map<String, T>> getType() {
        return propType;
    }

    @Override
    public Optional<Map<String, T>> fromString(String string) {
        try {
            Map<String, T> res = new HashMap<>();
            Splitter.on(",")
                .withKeyValueSeparator("=")
                .split(string)
                .forEach((k, v) -> res.put(k, fromString.apply(v)));
            return Optional.of(res);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    @Override
    public String toString(Map<String, T> value) {
        return Joiner.on(",")
            .withKeyValueSeparator("=")
            .join(value);
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeMap(getDefaultValue(), FriendlyByteBuf::writeUtf, toNet::accept);
    }

    @Override
    public Json5Element toJson(Map<String, T> value) {
        Json5Object res = new Json5Object();
        value.forEach((k, v) -> res.addProperty(k, v.toString()));
        return res;
    }

    @Override
    public Optional<Map<String, T>> fromJson(Json5Element json) {
        if (json instanceof Json5Object o) {
            Map<String, T> res = new HashMap<>();
            o.asMap()
                .forEach((k, v) -> res.put(k, fromString.apply(v.getAsString())));
            return Optional.of(res);
        } else {
            return Optional.empty();
        }
    }

    @Override
    public Map<String, T> readValue(FriendlyByteBuf buf) {
        return buf.readMap(FriendlyByteBuf::readUtf, fromNet::apply);
    }

    @Override
    public void writeValue(FriendlyByteBuf buf, Map<String, T> value) {
        buf.writeMap(value, FriendlyByteBuf::writeUtf, toNet::accept);
    }

    protected static <T> Map<String, T> mapFromNetwork(FriendlyByteBuf buf, Function<FriendlyByteBuf, T> fromNet) {
        return buf.readMap(FriendlyByteBuf::readUtf, fromNet::apply);
    }

    public static class ToInteger extends StringMapProperty<Integer> {

        public ToInteger(ResourceLocation id, Map<String, Integer> defaultValue) {
            super(
                id,
                () -> defaultValue,
                TeamPropertyType.INT_MAP,
                Integer::parseInt,
                FriendlyByteBuf::writeVarInt,
                FriendlyByteBuf::readVarInt);
        }

        static ToInteger fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new ToInteger(id, mapFromNetwork(buf, FriendlyByteBuf::readVarInt));
        }
    }

    public static class ToBoolean extends StringMapProperty<Boolean> {

        public ToBoolean(ResourceLocation id, Map<String, Boolean> defaultValue) {
            super(
                id,
                () -> defaultValue,
                TeamPropertyType.BOOL_MAP,
                Boolean::parseBoolean,
                FriendlyByteBuf::writeBoolean,
                FriendlyByteBuf::readBoolean);
        }

        static ToBoolean fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new ToBoolean(id, mapFromNetwork(buf, FriendlyByteBuf::readBoolean));
        }
    }

    public static class ToString extends StringMapProperty<String> {

        public ToString(ResourceLocation id, Map<String, String> defaultValue) {
            super(
                id,
                () -> defaultValue,
                TeamPropertyType.STRING_MAP,
                Function.identity(),
                FriendlyByteBuf::writeUtf,
                FriendlyByteBuf::readUtf);
        }

        static ToString fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new ToString(id, mapFromNetwork(buf, FriendlyByteBuf::readUtf));
        }
    }
}
