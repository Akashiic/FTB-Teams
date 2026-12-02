package dev.ftb.mods.ftbteams.api.property;

import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.util.ResourceLocation;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;

import de.marhali.json5.Json5Element;
import de.marhali.json5.Json5Primitive;
import dev.ftb.mods.ftblibrary.client.config.EditableConfigGroup;
import dev.ftb.mods.ftblibrary.client.config.editable.EditableConfigValue;
import dev.ftb.mods.ftblibrary.modern.network.FriendlyByteBuf;

/// Represents an individual property; the combination of a unique ID, and the default value for the property.
/// Properties should be declared statically by a mod (see [TeamProperties] as an example), and registered via
/// the [CollectTeamPropertiesEvent] event.
///
/// @param <T> the type of value that the property holds
public abstract class TeamProperty<T> {

    protected final ResourceLocation id;
    private final Supplier<T> defaultValue;
    private boolean playerEditable;
    private boolean hidden;
    private boolean shouldSyncToAll;

    protected TeamProperty(ResourceLocation id, Supplier<T> defaultValue) {
        this.id = id;
        this.defaultValue = defaultValue;

        playerEditable = true;
        hidden = false;
        shouldSyncToAll = false;
    }

    protected TeamProperty(ResourceLocation id, T defaultValue) {
        this(id, () -> defaultValue);
    }

    /// Get the unique type for this property, which must have already been registered
    /// via [TeamPropertyType#register(ResourceLocation, TeamPropertyType.FromNet)].
    ///
    /// @return the property type
    public abstract TeamPropertyType<T> getType();

    /// {@return the unique ID for this instance, defined when the property was declared, and namespaced within the mod
    /// that registered it}
    public ResourceLocation getId() {
        return id;
    }

    /// {@return the default value for this property instance, defined when the property was declared}
    public T getDefaultValue() {
        return defaultValue.get();
    }

    /// {@return if the property may be edited by players of the team, either via clientside GUI, or the serverside
    /// "/ftbteams settings" command}
    public boolean isPlayerEditable() {
        return playerEditable;
    }

    /// {@return if the property should be hidden from the properties editor GUI}
    public boolean isHidden() {
        return hidden;
    }

    /// Mark a property as not player-editable (see [#isPlayerEditable()]). Such properties can only be adjusted in
    /// code, via the API.
    ///
    /// Call this when the property is initially defined (see [TeamProperties#TEAM_STAGES] for an example).
    ///
    /// @return the same property
    public TeamProperty<T> notPlayerEditable() {
        playerEditable = false;
        return this;
    }

    /// Mark a property as hidden from the properties settings GUI (see also [#isHidden()]). Hidden properties are still
    /// visible via commands (e.g. `/ftbteams party settings ...`); see also [#notPlayerEditable()] if you want to
    /// ensure the property cannot be edited by players at all.
    ///
    /// Call this when the property is initially defined (see [TeamProperties#TEAM_STAGES] for an example).
    public TeamProperty<T> hidden() {
        hidden = true;
        return this;
    }

    /**
     * {@return if the property should be sync'd to all players when changed; if false, then the property is sync'd
     * only to members of the team to which the property belongs}
     */
    public boolean shouldSyncToAll() {
        return shouldSyncToAll;
    }

    /// Declare a property as sync'd to all (see [#shouldSyncToAll()]). By default, properties are not sync'd to
    /// all players, only to members of the team owning the property. Use this if a team property needs to be visible
    /// to all clients (e.g. team color and title are both marked as sync-to-all).
    ///
    /// @return the same property
    public TeamProperty<T> syncToAll() {
        shouldSyncToAll = true;
        return this;
    }

    public String getTranslationKey(String prefix) {
        return prefix + "." + id.getResourceDomain() + "." + id.getResourcePath();
    }

    /// Deserialize the property's value from a string. This should act as the exact opposite of [#toString(T)],
    /// so that `prop.fromString(prop.toString(val)).get()` returns `val`.
    ///
    /// @param string the string to parse
    /// @return an optional of the value, or `Optional.empty()` if the string could not be parsed
    public abstract Optional<T> fromString(String string);

    /// Write this property to the network. This writes the meta-information for the property itself, not any
    /// particular value of the property (see also [#writeValue(FriendlyByteBuf, T)]).
    ///
    /// This method should _not_ write the property ID ([#getId()]).
    ///
    /// @param buf the buffer
    public abstract void write(FriendlyByteBuf buf);

    /// Write the given value to a string, suitable for later parsing by [#fromString(String)]. This is
    /// _not_ the same as [#toString()] !
    ///
    /// @param value the value to write
    /// @return a string result
    public String toString(T value) {
        return value.toString();
    }

    /// Write one value of this property to the network. The default implementation (stringify, and write the string)
    /// should work for all property types, but is typically not the most efficient way to do it.
    ///
    /// @param buf the network buffer
    /// @param value the value to write
    public void writeValue(FriendlyByteBuf buf, T value) {
        buf.writeUtf(toString(value), Short.MAX_VALUE);
    }

    /// Read one value of this property from the network.
    ///
    /// @param buf the network buffer
    /// @return the value that has been read
    public T readValue(FriendlyByteBuf buf) {
        return fromString(buf.readUtf(Short.MAX_VALUE)).orElse(getDefaultValue());
    }

    /// Write one value of this property to a Json5 element. The default implementation (stringify, and write the string
    /// to a `Json5Primitive`) should work for all property types, but is typically not the most efficient way to do it.
    ///
    /// @param value the value to write
    /// @return the tag
    public Json5Element toJson(T value) {
        return Json5Primitive.fromString(toString(value));
    }

    /// Read one value of this property from a Json5 element.
    ///
    /// @param json the tag to read from
    /// @return the value that has been read
    public Optional<T> fromJson(@UnknownNullability Json5Element json) {
        return fromString(json.getAsString());
    }

    /// Add this property to an [EditableConfigGroup] object, to allow interactive configuration via GUI. Returning null
    /// here is allowed, but in that case, this property type will not be GUI-editable.
    ///
    /// @param config the config group to add the property to
    /// @param value the property value to be added
    /// @return the added config value, or null if no config value was added to the config group
    public @Nullable EditableConfigValue<?> config(EditableConfigGroup config, TeamPropertyValue<T> value) {
        return null;
    }

    @Override
    public final boolean equals(Object o) {
        if (o == this) {
            return true;
        } else if (o instanceof TeamProperty) {
            return id.equals(((TeamProperty<?>) o).id);
        }

        return false;
    }

    @Override
    public final int hashCode() {
        return id.hashCode();
    }

    @Override
    public final String toString() {
        return id.toString();
    }
}
