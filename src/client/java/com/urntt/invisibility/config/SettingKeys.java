package com.urntt.invisibility.config;

/**
 * Translation keys of the settings, shared by the configuration screen, the key bindings, and the OneConfig
 * integration. They are compile-time constants so that OneConfig's option annotations can use them.
 */
public final class SettingKeys {
	private static final String PREFIX = "options.invisibility.";

	public static final String TITLE = PREFIX + "title";
	public static final String MODE = PREFIX + "mode";
	public static final String ONECONFIG_MISSING = PREFIX + "mode.oneconfig.missing";
	public static final String OPEN_ONECONFIG = PREFIX + "open_oneconfig";

	public static final String SECTION_CURRENT = PREFIX + "section.current";
	public static final String SECTION_DISPLAY = PREFIX + "section.display";
	public static final String SECTION_ENTITIES = PREFIX + "section.entities";
	public static final String SECTION_DEFAULTS = PREFIX + "section.defaults";
	public static final String SECTION_RESET = PREFIX + "section.reset";
	public static final String SECTION_MULTIPLAYER = PREFIX + "section.multiplayer";

	public static final String ENABLED = PREFIX + "enabled";

	public static final String STYLE = PREFIX + "style";
	public static final String STYLE_TRANSLUCENT = STYLE + ".translucent";
	public static final String STYLE_VISIBLE = STYLE + ".visible";

	public static final String FILTER_MODE = PREFIX + "filter_mode";
	public static final String FILTER_MODE_BLACKLIST = FILTER_MODE + ".blacklist";
	public static final String FILTER_MODE_WHITELIST = FILTER_MODE + ".whitelist";
	public static final String EDIT_ENTITIES = PREFIX + "edit_entities";
	public static final String ENTITIES = PREFIX + "entities";
	public static final String ENTITIES_TITLE = ENTITIES + ".title";
	public static final String ENTITIES_HINT = ENTITIES + ".hint";
	public static final String ENTITIES_ENTRY = ENTITIES + ".entry";

	public static final String SINGLEPLAYER_DEFAULT = PREFIX + "singleplayer_default";
	public static final String MULTIPLAYER_DEFAULT = PREFIX + "multiplayer_default";
	public static final String RESET_ON_WORLD_EXIT = PREFIX + "reset_on_world_exit";
	public static final String RESET_ON_GAME_EXIT = PREFIX + "reset_on_game_exit";

	public static final String MULTIPLAYER_MODE = PREFIX + "multiplayer_mode";
	public static final String MULTIPLAYER_WARNING = MULTIPLAYER_MODE + ".warning";
	public static final String EDIT_SERVERS = PREFIX + "edit_servers";
	public static final String SERVERS_TITLE = PREFIX + "servers.title";
	public static final String SERVERS_HINT = PREFIX + "servers.hint";
	public static final String SERVERS_ENTRY = PREFIX + "servers.address";

	/** Buttons of the list screens, shared by the server list and the entity list. */
	public static final String LIST_ADD = PREFIX + "list.add";
	public static final String LIST_REMOVE = PREFIX + "list.remove";

	/** Suffix of the key that describes a setting, shown as its tooltip. */
	public static final String DESCRIPTION = ".description";

	private SettingKeys() {
	}
}
