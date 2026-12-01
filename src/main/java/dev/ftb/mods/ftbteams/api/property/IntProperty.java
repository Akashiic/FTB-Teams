package dev.ftb.mods.ftbteams.api.property;

import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.util.ResourceLocation;

import org.jetbrains.annotations.UnknownNullability;

import de.marhali.json5.Json5Element;
import de.marhali.json5.Json5Primitive;
import dev.ftb.mods.ftblibrary.client.config.EditableConfigGroup;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableConfigValue;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;
import dev.ftb.mods.ftblibrary.modern.util.Mth;

public class IntProperty extends TeamProperty<Integer> {

    public final int minValue;
    public final int maxValue;

    public IntProperty(ResourceLocation id, Supplier<Integer> def, int min, int max) {
        super(id, def);
        minValue = min;
        maxValue = max;
    }

    public IntProperty(ResourceLocation id, Supplier<Integer> def) {
        this(id, def, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    public IntProperty(ResourceLocation id, int def, int min, int max) {
        this(id, () -> def, min, max);
    }

    public IntProperty(ResourceLocation id, int def) {
        this(id, () -> def);
    }

    static IntProperty fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
        return new IntProperty(id, buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    @Override
    public TeamPropertyType<Integer> getType() {
        return TeamPropertyType.INT;
    }

    @Override
    public Optional<Integer> fromString(String string) {
        try {
            int num = Integer.parseInt(string);
            return Optional.of(Mth.clamp(num, minValue, maxValue));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(getDefaultValue());
        buf.writeVarInt(minValue);
        buf.writeVarInt(maxValue);
    }

    @Override
    public void writeValue(FriendlyByteBuf buf, Integer value) {
        buf.writeInt(value);
    }

    @Override
    public Integer readValue(FriendlyByteBuf buf) {
        return buf.readInt();
    }

    @Override
    public EditableConfigValue<?> config(EditableConfigGroup config, TeamPropertyValue<Integer> value) {
        return config
            .addInt(id.getResourcePath(), value.getValue(), value::setValue, getDefaultValue(), minValue, maxValue);
    }

    @Override
    public Json5Element toJson(Integer value) {
        return Json5Primitive.fromNumber(value);
    }

    @Override
    public Optional<Integer> fromJson(@UnknownNullability Json5Element json) {
        return json instanceof Json5Primitive p && p.isNumber()
            ? Optional.of(Mth.clamp(p.getAsInt(), minValue, maxValue))
            : Optional.empty();

    }
}
