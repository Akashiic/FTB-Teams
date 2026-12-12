package dev.ftb.mods.ftbteams.api.property;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import net.minecraft.util.ResourceLocation;

import de.marhali.json5.Json5Array;
import de.marhali.json5.Json5Element;
import de.marhali.json5.Json5Primitive;
import dev.ftb.mods.ftblibrary.client.config.EditableConfigGroup;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableConfigValue;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableString;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;

public class StringListProperty extends TeamProperty<List<String>> {

    public StringListProperty(ResourceLocation id, Supplier<List<String>> def) {
        super(id, def);
    }

    public StringListProperty(ResourceLocation id, List<String> def) {
        this(id, () -> def);
    }

    static StringListProperty fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
        return new StringListProperty(id, buf.readList(b -> b.readUtf(Short.MAX_VALUE)));
    }

    @Override
    public TeamPropertyType<List<String>> getType() {
        return TeamPropertyType.STRING_LIST;
    }

    @Override
    public Optional<List<String>> fromString(String string) {
        if (!string.startsWith("[") || !string.endsWith("]")) {
            return Optional.empty();
        }
        if (string.length() == 2) {
            return Optional.of(new ArrayList<>());
        }
        return Optional.of(
            new ArrayList<>(
                Arrays.asList(
                    string.substring(1, string.length() - 1)
                        .split("\t", -1))));
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeCollection(getDefaultValue(), FriendlyByteBuf::writeUtf);
    }

    @Override
    public String toString(List<String> value) {
        return "[" + String.join("\t", value) + "]";
    }

    @Override
    public EditableConfigValue<?> config(EditableConfigGroup config, TeamPropertyValue<List<String>> value) {
        return config.addList(id.getResourcePath(), value.getValue(), new EditableString(), value::setValue, "");
    }

    @Override
    public Json5Element toJson(List<String> value) {
        return value.stream()
            .map(Json5Primitive::fromString)
            .collect(Json5Array::new, Json5Array::add, Json5Array::addAll);
    }

    @Override
    public Optional<List<String>> fromJson(Json5Element json) {
        if (json instanceof Json5Array a) {
            return Optional.of(
                a.asList()
                    .stream()
                    .map(Json5Element::getAsString)
                    .collect(Collectors.toCollection(ArrayList::new)));
        } else {
            return Optional.empty();
        }
    }

    @Override
    public void writeValue(FriendlyByteBuf buf, List<String> value) {
        buf.writeCollection(value, FriendlyByteBuf::writeUtf);
    }

    @Override
    public List<String> readValue(FriendlyByteBuf buf) {
        return buf.readList(FriendlyByteBuf::readUtf);
    }
}
