package com.urntt.invisibility.compat.oneconfig;

import com.urntt.invisibility.InvisibilityClient;
import com.urntt.invisibility.compat.OneConfigBridge;
import com.urntt.invisibility.config.DisplayRules;
import com.urntt.invisibility.config.DisplayStyle;
import com.urntt.invisibility.config.EditableSettings;
import com.urntt.invisibility.config.EntityFilterMode;
import com.urntt.invisibility.config.InvisibilityValues;
import com.urntt.invisibility.config.SceneRules;
import com.urntt.invisibility.config.SettingKeys;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.annotations.Dropdown;
import org.polyfrost.oneconfig.api.config.v1.annotations.MasterToggle;
import org.polyfrost.oneconfig.api.config.v1.annotations.TextList;

/**
 * The settings OneConfig manages in OneConfig mode: the main toggle on the mod's card, off by default, and the
 * display style, the filter mode, and the entity list on the mod's page. There are no defaults, reset rules, or
 * multiplayer rules; OneConfig's profiles take their place, so once the toggle is on, invisible entities are shown in
 * singleplayer and on every server.
 */
public final class InvisibilityOneConfig extends Config implements EditableSettings {
	/** The mod icon, as named in {@code fabric.mod.json}, as a resource path for OneConfig's mod card. */
	private static final String ICON_PATH = "/assets/" + InvisibilityClient.MOD_ID + "/icon.png";

	/**
	 * The toggle on the mod's OneConfig card, which is the main toggle. While it is off, OneConfig locks the settings
	 * below, which then have no effect. Never assign the fields from outside OneConfig: see {@link #setEnabled}.
	 */
	@MasterToggle
	public boolean enabled = InvisibilityValues.ONECONFIG_DEFAULTS.enabled();

	/** An index into {@link DisplayStyle#VALUES}; the options are listed in the same order. */
	@Dropdown(
			title = SettingKeys.STYLE,
			description = SettingKeys.STYLE + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_DISPLAY,
			options = {SettingKeys.STYLE_TRANSLUCENT, SettingKeys.STYLE_VISIBLE})
	public int style = DisplayStyle.VALUES.indexOf(InvisibilityValues.ONECONFIG_DEFAULTS.displayRules().style());

	/** An index into {@link EntityFilterMode#VALUES}; the options are listed in the same order. */
	@Dropdown(
			title = SettingKeys.FILTER_MODE,
			description = SettingKeys.FILTER_MODE + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_ENTITIES,
			options = {SettingKeys.FILTER_MODE_BLACKLIST, SettingKeys.FILTER_MODE_WHITELIST})
	public int filterMode = EntityFilterMode.VALUES.indexOf(
			InvisibilityValues.ONECONFIG_DEFAULTS.displayRules().filterMode());

	@TextList(
			title = SettingKeys.ENTITIES,
			description = SettingKeys.ENTITIES + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_ENTITIES,
			placeholder = SettingKeys.ENTITIES_HINT)
	public List<String> entities = new ArrayList<>(InvisibilityValues.ONECONFIG_DEFAULTS.displayRules().entities());

	/** The display rules last built from the fields, which OneConfig's page changes directly. */
	private DisplayRules cachedRules = InvisibilityValues.ONECONFIG_DEFAULTS.displayRules();
	private int cachedStyle = this.style;
	private int cachedFilterMode = this.filterMode;
	private List<String> cachedEntities = List.copyOf(this.entities);

	public InvisibilityOneConfig() {
		super(OneConfigBridge.CONFIG_FILE_NAME, ICON_PATH, InvisibilityClient.MOD_ID, Category.UTILITY);
	}

	@Override
	public boolean enabled() {
		return this.enabled;
	}

	/**
	 * Changes the toggle through its property in OneConfig's config tree, which also updates the field. Assigning the
	 * field instead would leave the mod's card in OneConfig showing the old state until the game restarts. Setting the
	 * property does not write OneConfig's file until OneConfig saves for another reason, so save right away, as every
	 * setter of the mod's own configuration does.
	 */
	@Override
	public void setEnabled(final boolean enabled) {
		this.getTree().getProp(OneConfigBridge.ENABLED_PROPERTY).setAs(enabled);
		this.save();
	}

	/**
	 * Builds the display rules from the fields. The renderer reads them every frame, so they are rebuilt only when
	 * OneConfig's page or {@link #setDisplayRules} changed a field.
	 */
	@Override
	public synchronized DisplayRules displayRules() {
		if (this.style != this.cachedStyle || this.filterMode != this.cachedFilterMode
				|| !this.cachedEntities.equals(this.entities)) {
			this.cachedStyle = this.style;
			this.cachedFilterMode = this.filterMode;
			this.cachedEntities = List.copyOf(this.entities);
			this.cachedRules = new DisplayRules(DisplayStyle.byIndex(this.style),
					EntityFilterMode.byIndex(this.filterMode), this.cachedEntities);
		}
		return this.cachedRules;
	}

	/** Changes every display setting through its property, as {@link #setEnabled} does, then saves once. */
	@Override
	public void setDisplayRules(final DisplayRules displayRules) {
		this.getTree().getProp(OneConfigBridge.STYLE_PROPERTY).setAs(DisplayStyle.VALUES.indexOf(displayRules.style()));
		this.getTree().getProp(OneConfigBridge.FILTER_MODE_PROPERTY)
				.setAs(EntityFilterMode.VALUES.indexOf(displayRules.filterMode()));
		this.getTree().getProp(OneConfigBridge.ENTITIES_PROPERTY).setAs(new ArrayList<>(displayRules.entities()));
		this.save();
	}

	/** OneConfig has no scene rules; its profiles take their place. */
	@Override
	public @Nullable SceneRules sceneRules() {
		return InvisibilityValues.ONECONFIG_DEFAULTS.sceneRules();
	}
}
