package dev.ftb.mods.ftbteams.api.property;

import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.util.ResourceLocation;

import dev.ftb.mods.ftblibrary.client.config.EditableConfigGroup;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableConfigValue;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;

public class ColorProperty extends TeamProperty<Color4I> {

    public ColorProperty(ResourceLocation id, Supplier<Color4I> def) {
        super(id, def);
    }

    public ColorProperty(ResourceLocation id, Color4I def) {
        this(id, () -> def);
    }

    static ColorProperty fromNetwork(ResourceLocation id, FriendlyByteBuf def) {
        return new ColorProperty(id, Color4I.rgb(def.readVarInt()));
    }

    @Override
    public TeamPropertyType<Color4I> getType() {
        return TeamPropertyType.COLOR;
    }

    @Override
    public Optional<Color4I> fromString(String string) {
        Color4I c = Color4I.parse(string);
        return c.isEmpty() ? Optional.empty() : Optional.of(c);
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(getDefaultValue().rgb());
    }

    @Override
    public String toString(Color4I value) {
        return value.toString();
    }

    @Override
    public EditableConfigValue<?> config(EditableConfigGroup config, TeamPropertyValue<Color4I> value) {
        return config.addColor(id.getResourcePath(), value.getValue(), value::setValue, getDefaultValue());
    }
}
