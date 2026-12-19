package com.urntt.invisibility.gametest;

import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI;

/**
 * Opens OneConfig's screens that the mod itself never opens. The tests only load this class while OneConfig is
 * installed, so the run without OneConfig never touches OneConfig's classes.
 */
final class OneConfigScreens {
	private OneConfigScreens() {
	}

	/** Opens OneConfig's mod list, where the mod's card holds the main toggle. */
	static void openModList() {
		OneConfigUI.open();
	}
}
