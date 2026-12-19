package com.urntt.invisibility.config;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * Decides which entity types the entity list selects.
 */
public enum EntityFilterMode {
	/** Every entity type except those in the entity list is shown. */
	@SerializedName("blacklist")
	BLACKLIST(SettingKeys.FILTER_MODE_BLACKLIST),

	/** Only the entity types in the entity list are shown. */
	@SerializedName("whitelist")
	WHITELIST(SettingKeys.FILTER_MODE_WHITELIST);

	/** The values in the order the configuration screen and OneConfig's dropdown list them. */
	public static final List<EntityFilterMode> VALUES = List.of(values());

	private final String key;

	EntityFilterMode(final String key) {
		this.key = key;
	}

	public Component label() {
		return Component.translatable(this.key);
	}

	public Component description() {
		return Component.translatable(this.key + SettingKeys.DESCRIPTION);
	}

	/** The value at {@code index} in {@link #VALUES}, or the default for an index out of range. */
	public static EntityFilterMode byIndex(final int index) {
		return index >= 0 && index < VALUES.size() ? VALUES.get(index) : DisplayRules.DEFAULTS.filterMode();
	}
}
