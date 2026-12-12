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

public class DoubleProperty extends TeamProperty<Double> {

    public final double minValue;
    public final double maxValue;

    public DoubleProperty(ResourceLocation id, Supplier<Double> def, double min, double max) {
        super(id, def);
        minValue = min;
        maxValue = max;
    }

    public DoubleProperty(ResourceLocation id, double def, double min, double max) {
        this(id, () -> def, min, max);
    }

    public DoubleProperty(ResourceLocation id, Supplier<Double> def) {
        this(id, def, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
    }

    static DoubleProperty fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
        return new DoubleProperty(id, buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    @Override
    public TeamPropertyType<Double> getType() {
        return TeamPropertyType.DOUBLE;
    }

    @Override
    public Optional<Double> fromString(String string) {
        try {
            double num = Double.parseDouble(string);
            return Optional.of(Mth.clamp(num, minValue, maxValue));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeDouble(getDefaultValue());
        buf.writeDouble(minValue);
        buf.writeDouble(maxValue);
    }

    @Override
    public EditableConfigValue<?> config(EditableConfigGroup config, TeamPropertyValue<Double> value) {
        return config
            .addDouble(id.getResourcePath(), value.getValue(), value::setValue, getDefaultValue(), minValue, maxValue);
    }

    @Override
    public Json5Element toJson(Double value) {
        return Json5Primitive.fromNumber(value);
    }

    @Override
    public Optional<Double> fromJson(@UnknownNullability Json5Element json) {
        return json instanceof Json5Primitive p && p.isNumber()
            ? Optional.of(Mth.clamp(p.getAsDouble(), minValue, maxValue))
            : Optional.empty();
    }

    @Override
    public Double readValue(FriendlyByteBuf buf) {
        return buf.readDouble();
    }

    @Override
    public void writeValue(FriendlyByteBuf buf, Double value) {
        buf.writeDouble(value);
    }
}
