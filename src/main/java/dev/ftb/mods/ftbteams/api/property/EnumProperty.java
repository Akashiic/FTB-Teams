package dev.ftb.mods.ftbteams.api.property;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.util.ResourceLocation;

import org.jetbrains.annotations.UnknownNullability;

import de.marhali.json5.Json5Element;
import de.marhali.json5.Json5Primitive;
import dev.ftb.mods.ftblibrary.client.config.EditableConfigGroup;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableConfigValue;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.network.chat.Component;
import dev.ftb.mods.ftblibrary.modern.network.chat.ComponentSerialization;
import dev.ftb.mods.ftblibrary.util.NameMap;

public class EnumProperty extends TeamProperty<String> {

    private final List<String> values;
    private final Map<String, Component> names;

    public EnumProperty(ResourceLocation id, Supplier<String> def, List<String> values, Map<String, Component> names) {
        super(id, def);
        this.values = values;
        this.names = names;
    }

    public <T> EnumProperty(ResourceLocation id, NameMap<T> nameMap) {
        this(id, () -> nameMap.getName(nameMap.defaultValue), nameMap.keys, buildMap(nameMap));
    }

    private static <T> Map<String, Component> buildMap(NameMap<T> nameMap) {
        Map<String, Component> res = new HashMap<>();
        nameMap.forEach(val -> res.put(nameMap.getName(val), nameMap.getDisplayName(val)));
        return res;
    }

    static EnumProperty fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
        String def = buf.readUtf(Short.MAX_VALUE);
        List<String> values = buf.readList(b -> b.readUtf(Short.MAX_VALUE));
        int len = buf.readVarInt();
        Map<String, Component> names = new HashMap<>();
        for (int i = 0; i < len; i++) {
            names.put(buf.readUtf(), ComponentSerialization.STREAM_CODEC.decode(buf));
        }
        return new EnumProperty(id, () -> def, values, names);
    }

    @Override
    public TeamPropertyType<String> getType() {
        return TeamPropertyType.ENUM;
    }

    @Override
    public Optional<String> fromString(String string) {
        return Optional.of(string);
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(getDefaultValue(), Short.MAX_VALUE);
        buf.writeCollection(values, FriendlyByteBuf::writeUtf);

        buf.writeVarInt(names.size());
        names.forEach((k, v) -> {
            buf.writeUtf(k);
            ComponentSerialization.STREAM_CODEC.encode(buf, v);
        });
    }

    @Override
    public EditableConfigValue<?> config(EditableConfigGroup config, TeamPropertyValue<String> value) {
        return config.addEnum(
            id.getResourcePath(),
            value.getValue(),
            value::setValue,
            NameMap.of(getDefaultValue(), values)
                .name(s -> names.getOrDefault(s, Component.literal(s)))
                .create());
    }

    @Override
    public Json5Element toJson(String value) {
        return Json5Primitive.fromString(value);
    }

    @Override
    public Optional<String> fromJson(@UnknownNullability Json5Element json) {
        return json instanceof Json5Primitive p ? Optional.of(p.getAsString()) : Optional.empty();

    }
}
