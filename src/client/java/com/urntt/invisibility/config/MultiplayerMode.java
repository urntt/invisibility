package com.urntt.invisibility.config;

import com.google.gson.annotations.SerializedName;
import net.minecraft.network.chat.Component;

/**
 * Decides on which multiplayer servers the feature may be active. On servers it rules out, invisible entities stay
 * hidden regardless of the toggle state.
 */
public enum MultiplayerMode {
	/** The feature is never active in multiplayer. */
	@SerializedName("disabled")
	DISABLED("disabled"),
	/** The feature may be active only on servers in the server list. */
	@SerializedName("whitelist")
	WHITELIST("whitelist"),
	/** The feature may be active on every server except those in the server list. */
	@SerializedName("blacklist")
	BLACKLIST("blacklist");

	private final String id;

	MultiplayerMode(final String id) {
		this.id = id;
	}

	public Component label() {
		return Component.translatable(SettingKeys.MULTIPLAYER_MODE + "." + this.id);
	}

	public Component description() {
		return Component.translatable(SettingKeys.MULTIPLAYER_MODE + "." + this.id + SettingKeys.DESCRIPTION);
	}
}
