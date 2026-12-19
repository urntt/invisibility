package com.urntt.invisibility.config;

import org.jspecify.annotations.Nullable;

/**
 * An immutable set of settings.
 *
 * @param enabled      the main toggle
 * @param displayRules how invisible entities are shown, and which of them
 * @param sceneRules   where the feature may be active and what a reset restores, or {@code null} for everywhere and
 *                     nothing
 */
public record InvisibilityValues(boolean enabled, DisplayRules displayRules, @Nullable SceneRules sceneRules)
		implements InvisibilitySettings {
	/** The defaults of the mod's own settings: the feature is off, and every server is ruled out. */
	public static final InvisibilityValues DEFAULTS = new InvisibilityValues(false, DisplayRules.DEFAULTS,
			SceneRules.DEFAULTS);

	/**
	 * The defaults of the OneConfig settings: the feature is off until the player turns it on with the toggle on the
	 * mod's OneConfig card, and then applies in singleplayer and on every server.
	 */
	public static final InvisibilityValues ONECONFIG_DEFAULTS = new InvisibilityValues(false, DisplayRules.DEFAULTS,
			null);

	/** Applied in disabled mode: the feature is off, and nothing would turn it on. */
	public static final InvisibilityValues DISABLED = new InvisibilityValues(false, DisplayRules.DEFAULTS,
			SceneRules.DEFAULTS);

	/** Copies the current values of {@code settings}. */
	public static InvisibilityValues copyOf(final InvisibilitySettings settings) {
		return new InvisibilityValues(settings.enabled(), settings.displayRules(), settings.sceneRules());
	}
}
