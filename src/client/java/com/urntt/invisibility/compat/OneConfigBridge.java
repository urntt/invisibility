package com.urntt.invisibility.compat;

import com.urntt.invisibility.InvisibilityClient;
import com.urntt.invisibility.config.EditableSettings;
import java.util.Optional;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

/**
 * Connects the mod to its optional OneConfig integration without referencing OneConfig classes. The integration in
 * {@code compat.oneconfig} registers itself here when OneConfig calls its entrypoint, so while OneConfig is not
 * installed nothing is registered and OneConfig mode is unavailable.
 */
public final class OneConfigBridge {
	/** OneConfig's mod id. */
	public static final String MOD_ID = "oneconfig";

	/**
	 * The name of OneConfig's file for this mod. OneConfig keeps its files in the same config directory as the mod's
	 * own {@code invisibility.json} and watches them for changes, so its file needs a name of its own.
	 */
	public static final String CONFIG_FILE_NAME = InvisibilityClient.MOD_ID + "-oneconfig.json";

	// OneConfig names each property after its field, and the name is also its key in OneConfig's file.

	/** The id of the main toggle's property, the switch on the mod's card. */
	public static final String ENABLED_PROPERTY = "enabled";
	/** The id of the display style's property, an index into {@code DisplayStyle.VALUES}. */
	public static final String STYLE_PROPERTY = "style";
	/** The id of the filter mode's property, an index into {@code EntityFilterMode.VALUES}. */
	public static final String FILTER_MODE_PROPERTY = "filterMode";
	/** The id of the entity list's property. */
	public static final String ENTITIES_PROPERTY = "entities";

	private static @Nullable Supplier<EditableSettings> settings;
	private static @Nullable Runnable openOneConfig;

	private OneConfigBridge() {
	}

	/**
	 * Called by the OneConfig integration once its settings are registered with OneConfig.
	 *
	 * @param settings the settings OneConfig holds
	 * @param openOneConfig opens the mod's page in OneConfig, which holds the settings besides the main toggle
	 */
	public static void register(final Supplier<EditableSettings> settings, final Runnable openOneConfig) {
		OneConfigBridge.settings = settings;
		OneConfigBridge.openOneConfig = openOneConfig;
	}

	/** Whether OneConfig is installed and holds this mod's settings. */
	public static boolean isAvailable() {
		return settings != null;
	}

	/** The settings OneConfig holds, if it is available. */
	public static Optional<EditableSettings> settings() {
		return settings != null ? Optional.of(settings.get()) : Optional.empty();
	}

	/** Opens the mod's page in OneConfig, if OneConfig is available. */
	public static void openOneConfig() {
		if (openOneConfig != null) {
			openOneConfig.run();
		}
	}
}
