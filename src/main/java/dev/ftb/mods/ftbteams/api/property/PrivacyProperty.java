package dev.ftb.mods.ftbteams.api.property;

import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.util.ResourceLocation;

import dev.ftb.mods.ftblibrary.client.config.EditableConfigGroup;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableConfigValue;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;

// TODO should this be moved to FTB Chunks?
public class PrivacyProperty extends TeamProperty<PrivacyMode> {

    public PrivacyProperty(ResourceLocation id, Supplier<PrivacyMode> def) {
        super(id, def);
    }

    public PrivacyProperty(ResourceLocation id, PrivacyMode def) {
        this(id, () -> def);
    }

    static PrivacyProperty fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
        return new PrivacyProperty(id, buf.readEnum(PrivacyMode.class));
    }

    @Override
    public TeamPropertyType<PrivacyMode> getType() {
        return TeamPropertyType.PRIVACY_MODE;
    }

    @Override
    public Optional<PrivacyMode> fromString(String string) {
        return Optional.ofNullable(PrivacyMode.NAME_MAP.getNullable(string));
    }

    @Override
    public String toString(PrivacyMode value) {
        return value.getSerializedName();
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeEnum(getDefaultValue());
    }

    @Override
    public EditableConfigValue<?> config(EditableConfigGroup config, TeamPropertyValue<PrivacyMode> value) {
        return config.addEnum(id.getResourcePath(), value.getValue(), value::setValue, PrivacyMode.NAME_MAP);
    }
}
