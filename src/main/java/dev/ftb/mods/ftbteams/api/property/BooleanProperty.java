package dev.ftb.mods.ftbteams.api.property;

import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.util.ResourceLocation;

import de.marhali.json5.Json5Element;
import de.marhali.json5.Json5Primitive;
import dev.ftb.mods.ftblibrary.client.config.EditableConfigGroup;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableConfigValue;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;

public class BooleanProperty extends TeamProperty<Boolean> {

    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    private static final Optional<Boolean> TRUE = Optional.of(Boolean.TRUE);
    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    private static final Optional<Boolean> FALSE = Optional.of(Boolean.FALSE);

    public BooleanProperty(ResourceLocation id, Supplier<Boolean> def) {
        super(id, def);
    }

    public BooleanProperty(ResourceLocation id, Boolean def) {
        this(id, () -> def);
    }

    static BooleanProperty fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
        return new BooleanProperty(id, buf.readBoolean());
    }

    @Override
    public TeamPropertyType<Boolean> getType() {
        return TeamPropertyType.BOOLEAN;
    }

    @Override
    public Optional<Boolean> fromString(String string) {
        if (string.equals("true")) {
            return TRUE;
        } else if (string.equals("false")) {
            return FALSE;
        }

        return Optional.empty();
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(getDefaultValue());
    }

    @Override
    public EditableConfigValue<?> config(EditableConfigGroup config, TeamPropertyValue<Boolean> value) {
        return config.addBool(id.getResourcePath(), value.getValue(), value::setValue, getDefaultValue());
    }

    @Override
    public Json5Element toJson(Boolean value) {
        return Json5Primitive.fromBoolean(value);
    }

    @Override
    public Optional<Boolean> fromJson(Json5Element json) {
        return json instanceof Json5Primitive p
            && (p.isBoolean() && p.getAsBoolean() || p.isNumber() && p.getAsByte() == 1) ? TRUE : FALSE;
    }

    @Override
    public void writeValue(FriendlyByteBuf buf, Boolean value) {
        buf.writeBoolean(value);
    }

    @Override
    public Boolean readValue(FriendlyByteBuf buf) {
        return buf.readBoolean();
    }
}
