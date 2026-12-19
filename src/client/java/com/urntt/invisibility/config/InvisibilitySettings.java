package com.urntt.invisibility.config;

import org.jspecify.annotations.Nullable;

/**
 * The values the mod reads. Implemented by the mod's own configuration, by the OneConfig integration, and by the
 * constant {@link InvisibilityValues} sets.
 */
public interface InvisibilitySettings {
	/** The main toggle: whether invisible entities are shown wherever the scene rules allow it. */
	boolean enabled();

	/** How invisible entities are shown, and which of them. */
	DisplayRules displayRules();

	/**
	 * Where the feature may be active and what a reset restores, or {@code null} if it may be active everywhere and
	 * nothing is reset: OneConfig has no such rules, because its profiles take their place.
	 */
	@Nullable SceneRules sceneRules();
}
