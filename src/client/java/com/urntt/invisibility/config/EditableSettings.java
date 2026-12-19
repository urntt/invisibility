package com.urntt.invisibility.config;

import java.util.function.UnaryOperator;

/**
 * Settings that the toggle key binding, the reset rules, and the configuration screen can change: the mod's own
 * settings and the ones registered with OneConfig.
 */
public interface EditableSettings extends InvisibilitySettings {
	/** Changes and saves the main toggle. */
	void setEnabled(boolean enabled);

	/** Changes and saves the display rules. */
	void setDisplayRules(DisplayRules displayRules);

	/** Changes and saves the display rules from their current value. */
	default void updateDisplayRules(final UnaryOperator<DisplayRules> update) {
		this.setDisplayRules(update.apply(this.displayRules()));
	}
}
