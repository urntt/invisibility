package com.urntt.invisibility.config;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * How invisible entities are drawn while the feature is active.
 */
public enum DisplayStyle {
	/**
	 * Living entities are drawn the way vanilla draws invisible teammates of a team that sees friendly invisibles.
	 * Other entities have no translucent look and are drawn normally.
	 */
	@SerializedName("translucent")
	TRANSLUCENT(SettingKeys.STYLE_TRANSLUCENT),

	/** Entities are drawn as if they were not invisible. */
	@SerializedName("visible")
	VISIBLE(SettingKeys.STYLE_VISIBLE);

	/** The values in the order the configuration screen and OneConfig's dropdown list them. */
	public static final List<DisplayStyle> VALUES = List.of(values());

	private final String key;

	DisplayStyle(final String key) {
		this.key = key;
	}

	public Component label() {
		return Component.translatable(this.key);
	}

	public Component description() {
		return Component.translatable(this.key + SettingKeys.DESCRIPTION);
	}

	/** The value at {@code index} in {@link #VALUES}, or the default for an index out of range. */
	public static DisplayStyle byIndex(final int index) {
		return index >= 0 && index < VALUES.size() ? VALUES.get(index) : DisplayRules.DEFAULTS.style();
	}
}
