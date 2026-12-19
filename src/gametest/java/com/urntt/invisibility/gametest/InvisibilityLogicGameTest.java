package com.urntt.invisibility.gametest;

import static com.urntt.invisibility.gametest.GameTestSupport.check;

import com.urntt.invisibility.InvisibilityController;
import com.urntt.invisibility.Scene;
import com.urntt.invisibility.ServerAddresses;
import com.urntt.invisibility.compat.OneConfigBridge;
import com.urntt.invisibility.config.ConfigMode;
import com.urntt.invisibility.config.DisplayRules;
import com.urntt.invisibility.config.DisplayStyle;
import com.urntt.invisibility.config.EditableSettings;
import com.urntt.invisibility.config.EntityFilterMode;
import com.urntt.invisibility.config.EntityIds;
import com.urntt.invisibility.config.InvisibilityConfig;
import com.urntt.invisibility.config.InvisibilityValues;
import com.urntt.invisibility.config.MultiplayerMode;
import com.urntt.invisibility.config.SceneRules;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.EntityTypes;
import org.jspecify.annotations.Nullable;

/**
 * Checks the address matching, the entity list, the configuration, and the controller without a world. Each check
 * uses its own configuration file, so the game's configuration is left alone. Restarting the game is not possible in
 * a game test, so this is also where "reset on game exit" is covered. Most controllers here read the custom settings
 * directly, whatever the configuration mode, because a new file is in OneConfig mode while OneConfig is installed.
 */
@SuppressWarnings("UnstableApiUsage")
public final class InvisibilityLogicGameTest implements FabricClientGameTest {
	private static final Scene SERVER_A = Scene.multiplayer("a.example.com");
	private static final Scene SERVER_B = Scene.multiplayer("b.example.com:25570");
	private static final Scene UNKNOWN_SERVER = Scene.multiplayer(null);

	@Override
	public void runTest(final ClientGameTestContext context) {
		Path directory = createTempDirectory();
		checkAddressMatching();
		checkEntityList();
		checkDefaults(directory);
		checkConfigFile(directory);
		checkMultiplayerRules(directory);
		checkResetRules(directory);
		checkModes(directory);
		checkWithoutSceneRules();
		GameTestSupport.LOGGER.info("Logic checks passed");
	}

	private static void checkAddressMatching() {
		checkMatch("mc.example.com", "mc.example.com", true);
		checkMatch("MC.Example.com", "mc.example.COM:25565", true);
		checkMatch("mc.example.com", "mc.example.com:25566", true);
		checkMatch("mc.example.com:25565", "mc.example.com", true);
		checkMatch("mc.example.com:25566", "mc.example.com", false);
		checkMatch("mc.example.com", "play.example.com", false);
		checkMatch("  mc.example.com  ", "mc.example.com", true);
		checkMatch("192.168.1.5", "192.168.1.5:51234", true);
		checkMatch("[::1]:25565", "[::1]", true);
		checkMatch("::1", "[::1]:25570", true);
		checkMatch("bücher.example", "xn--bcher-kva.example", true);
		checkMatch("localhost", "localhost:41234", true);

		for (String valid : List.of("mc.example.com:25566", "localhost", "192.168.1.5", "[::1]:25565", "bücher.example")) {
			check(ServerAddresses.isValid(valid), "'" + valid + "' should be valid");
		}
		for (String invalid : List.of("", "   ", "mc.example.com:abc", "mc.example.com:99999", "[::1", "mc example.com",
				"not a host:port:x")) {
			check(!ServerAddresses.isValid(invalid), "'" + invalid + "' should be invalid");
		}
	}

	private static void checkMatch(final String entry, final String address, final boolean expected) {
		check(ServerAddresses.matches(entry, address) == expected,
				"'" + entry + "' should " + (expected ? "" : "not ") + "match '" + address + "'");
	}

	/** Entity list entries: normalization, the registry check, and both filter modes. */
	private static void checkEntityList() {
		check(EntityIds.normalize(" armor_stand ").equals("minecraft:armor_stand"),
				"an ID without a namespace should mean minecraft");
		check(EntityIds.normalize("Minecraft:Husk").equals("minecraft:husk"), "IDs should be lower case");
		check(EntityIds.normalize("not an id!").equals("not an id!"), "text that is no ID should be kept as it is");
		for (String known : List.of("minecraft:armor_stand", "husk", "PLAYER", " item_frame ")) {
			check(EntityIds.isKnown(known), "'" + known + "' should be a known entity type");
		}
		for (String unknown : List.of("minecraft:not_a_mob", "othermod:ghost", "not an id!", "", "minecraft:stone")) {
			check(!EntityIds.isKnown(unknown), "'" + unknown + "' should not be a known entity type");
		}

		DisplayRules rules = new DisplayRules(DisplayStyle.VISIBLE, EntityFilterMode.BLACKLIST,
				List.of("armor_stand", "", "minecraft:armor_stand", " othermod:ghost "));
		check(rules.entities().equals(List.of("minecraft:armor_stand", "othermod:ghost")),
				"the entity list should be normalized, without blanks and repeats, was " + rules.entities());
		check(!rules.includes(EntityTypes.ARMOR_STAND), "a blacklist should leave out the listed types");
		check(rules.includes(EntityTypes.HUSK) && rules.includes(EntityTypes.PLAYER),
				"a blacklist should include the other types");
		DisplayRules whitelist = rules.withFilterMode(EntityFilterMode.WHITELIST);
		check(whitelist.includes(EntityTypes.ARMOR_STAND), "a whitelist should include the listed types");
		check(!whitelist.includes(EntityTypes.HUSK), "a whitelist should leave out the other types");
		check(!whitelist.withEntities(List.of()).includes(EntityTypes.HUSK), "an empty whitelist should include nothing");
		check(DisplayRules.DEFAULTS.includes(EntityTypes.ITEM_FRAME), "the default empty blacklist should include everything");
		check(DisplayStyle.byIndex(1) == DisplayStyle.VISIBLE && DisplayStyle.byIndex(7) == DisplayRules.DEFAULTS.style(),
				"style indices out of range should fall back to the default");
		check(EntityFilterMode.byIndex(-1) == DisplayRules.DEFAULTS.filterMode(),
				"filter mode indices out of range should fall back to the default");
	}

	private static void checkDefaults(final Path directory) {
		InvisibilityConfig config = InvisibilityConfig.load(directory.resolve("defaults.json"));
		check(!config.enabled(), "the feature should be off by default");
		check(config.displayRules().style() == DisplayStyle.TRANSLUCENT, "the default style should be translucent");
		check(config.displayRules().filterMode() == EntityFilterMode.BLACKLIST, "the default filter should be a blacklist");
		check(config.displayRules().entities().isEmpty(), "the entity list should be empty by default");
		SceneRules rules = config.sceneRules();
		check(!rules.singleplayerDefault(), "the singleplayer default should be off");
		check(!rules.multiplayerDefault(), "the server default should be off");
		check(!rules.resetOnWorldExit(), "reset on world exit should be off by default");
		check(!rules.resetOnGameExit(), "reset on game exit should be off by default");
		check(rules.multiplayerMode() == MultiplayerMode.DISABLED, "multiplayer should be disabled by default");
		check(rules.servers().isEmpty(), "the server list should be empty by default");
		check(InvisibilityValues.copyOf(config).equals(InvisibilityValues.DEFAULTS),
				"a new configuration should hold the defaults, was " + InvisibilityValues.copyOf(config));
		check(!InvisibilityValues.ONECONFIG_DEFAULTS.enabled()
						&& InvisibilityValues.ONECONFIG_DEFAULTS.displayRules().equals(DisplayRules.DEFAULTS),
				"OneConfig's settings should start off, with the default display rules");
		check(Files.exists(directory.resolve("defaults.json")), "a missing config file should be created");
	}

	/** Reading, tidying, and rewriting the file, and the display rules surviving a reload. */
	private static void checkConfigFile(final Path directory) {
		Path path = directory.resolve("file.json");
		write(path, "{\"enabled\": true, \"style\": \"bogus\", \"filterMode\": \"whitelist\", "
				+ "\"entities\": [\" Armor_Stand \", \"\", \"othermod:ghost\", \"minecraft:armor_stand\"], "
				+ "\"multiplayerMode\": \"bogus\", \"servers\": [\" a.example.com \", \"\"]}");

		InvisibilityConfig config = InvisibilityConfig.load(path);
		check(config.storedMode() == null, "a file without a mode should count as no choice");
		check(config.enabled(), "existing settings should be kept");
		DisplayRules rules = config.displayRules();
		check(rules.style() == DisplayRules.DEFAULTS.style(), "an unknown style should fall back to the default");
		check(rules.filterMode() == EntityFilterMode.WHITELIST, "the filter mode should be read");
		check(rules.entities().equals(List.of("minecraft:armor_stand", "othermod:ghost")),
				"entity list entries should be normalized, keeping unknown types, was " + rules.entities());
		check(config.sceneRules().multiplayerMode() == MultiplayerMode.DISABLED,
				"an unknown multiplayer mode should fall back to disabled");
		check(config.sceneRules().servers().equals(List.of("a.example.com")), "entries should be trimmed and blanks dropped");
		String saved = read(path);
		check(saved.contains("\"resetOnWorldExit\"") && saved.contains("\"minecraft:armor_stand\"")
				&& !saved.contains("\"mode\""), "the tidied settings should be written to the file, but no mode");

		config.setDisplayRules(rules.withStyle(DisplayStyle.VISIBLE).withEntities(List.of("husk")));
		DisplayRules reloaded = InvisibilityConfig.load(path).displayRules();
		check(reloaded.equals(new DisplayRules(DisplayStyle.VISIBLE, EntityFilterMode.WHITELIST, List.of("minecraft:husk"))),
				"changed display rules should be saved, reloaded " + reloaded);

		write(path, "not json {");
		InvisibilityConfig broken = InvisibilityConfig.load(path);
		check(!broken.enabled(), "an unreadable file should fall back to the defaults");
		check(read(path).equals("not json {"), "an unreadable file should be left untouched");
	}

	private static void checkMultiplayerRules(final Path directory) {
		InvisibilityConfig config = InvisibilityConfig.load(directory.resolve("rules.json"));
		config.setEnabled(true);
		InvisibilityController controller = customController(config);

		check(!controller.isActive(), "nothing should be active outside a world");
		controller.onJoin(Scene.SINGLEPLAYER);
		check(controller.isActive(), "singleplayer should always be allowed");

		controller.onJoin(SERVER_A);
		check(!controller.isAllowed(), "the disabled mode should rule out every server");
		check(controller.toggle() == InvisibilityController.ToggleResult.BLOCKED, "toggling should be blocked");
		check(config.enabled(), "a blocked toggle should leave the state unchanged");

		config.setServers(List.of("a.example.com"));
		config.setMultiplayerMode(MultiplayerMode.WHITELIST);
		check(controller.isActive(), "a whitelisted server should be allowed");
		check(controller.toggle() == InvisibilityController.ToggleResult.DISABLED, "toggling should work when allowed");
		check(controller.toggle() == InvisibilityController.ToggleResult.ENABLED, "toggling should work when allowed");
		controller.onJoin(SERVER_B);
		check(!controller.isAllowed(), "a server missing from the whitelist should be ruled out");
		controller.onJoin(UNKNOWN_SERVER);
		check(!controller.isAllowed(), "an unknown address should not count as whitelisted");

		config.setMultiplayerMode(MultiplayerMode.BLACKLIST);
		check(controller.isAllowed(), "an unknown address should not count as blacklisted");
		controller.onJoin(SERVER_B);
		check(controller.isAllowed(), "a server missing from the blacklist should be allowed");
		controller.onJoin(SERVER_A);
		check(!controller.isAllowed(), "a blacklisted server should be ruled out");

		controller.onDisconnect();
		check(!controller.isActive(), "nothing should be active after disconnecting");
	}

	private static void checkResetRules(final Path directory) {
		InvisibilityConfig config = InvisibilityConfig.load(directory.resolve("reset.json"));
		config.setResetOnGameExit(true);
		config.setSingleplayerDefault(true);
		config.setEnabled(false);

		// A fresh controller stands for a game that has just started.
		InvisibilityController controller = customController(config);
		controller.onJoin(SERVER_A);
		check(!config.enabled(), "a ruled-out server should not apply the game exit reset");
		controller.onDisconnect();
		controller.onJoin(Scene.SINGLEPLAYER);
		check(config.enabled(), "the first allowed world after starting should restore the default");
		controller.onDisconnect();
		config.setEnabled(false);
		controller.onJoin(Scene.SINGLEPLAYER);
		check(!config.enabled(), "later worlds should keep the state without reset on world exit");
		controller.onDisconnect();

		config.setResetOnWorldExit(true);
		controller.onJoin(Scene.SINGLEPLAYER);
		check(config.enabled(), "reset on world exit should restore the singleplayer default");
		controller.onDisconnect();

		config.setMultiplayerMode(MultiplayerMode.WHITELIST);
		config.setServers(List.of("a.example.com"));
		config.setMultiplayerDefault(false);
		controller.onJoin(SERVER_A);
		check(!config.enabled(), "an allowed server should restore the server default");
		controller.onDisconnect();
	}

	/**
	 * Checks the configuration modes: until the player chooses one, OneConfig mode while OneConfig is installed and
	 * custom mode otherwise; OneConfig mode only while OneConfig is installed; and disabled mode keeping the feature
	 * off and ignoring the toggle key and the reset rules.
	 */
	private static void checkModes(final Path directory) {
		ConfigMode unchosen = OneConfigBridge.isAvailable() ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
		Path path = directory.resolve("modes.json");
		InvisibilityConfig config = InvisibilityConfig.load(path);
		check(config.storedMode() == null, "no mode should be chosen by default");
		check(!read(path).contains("\"mode\""), "a mode that was not chosen should be left out of the file");
		check(config.effectiveMode() == unchosen, "without a choice, the mode should be " + unchosen + ", was "
				+ config.effectiveMode());

		config.setMode(ConfigMode.CUSTOM);
		check(read(path).contains("\"mode\": \"custom\""), "a chosen mode should be saved");
		check(config.effectiveMode() == ConfigMode.CUSTOM, "a chosen custom mode should apply");

		config.setMode(ConfigMode.ONECONFIG);
		InvisibilityConfig reloaded = InvisibilityConfig.load(path);
		check(reloaded.storedMode() == ConfigMode.ONECONFIG, "OneConfig mode should be saved");
		check(reloaded.effectiveMode() == unchosen, "OneConfig mode should apply only while OneConfig is installed, "
				+ "expected " + unchosen + ", was " + reloaded.effectiveMode());

		config.setEnabled(true);
		config.setDisplayRules(DisplayRules.DEFAULTS.withStyle(DisplayStyle.VISIBLE));
		config.setSingleplayerDefault(false);
		config.setResetOnWorldExit(true);
		config.setMode(ConfigMode.DISABLED);
		InvisibilityController controller = new InvisibilityController(config::effective, config::editable);
		controller.onJoin(Scene.SINGLEPLAYER);
		check(config.enabled(), "disabled mode should not apply the reset rules");
		check(!controller.isActive(), "disabled mode should keep the feature off");
		check(InvisibilityValues.copyOf(config.effective()).equals(InvisibilityValues.DISABLED),
				"disabled mode should apply the disabled values");
		check(config.editable().isEmpty(), "disabled mode should offer nothing to edit");
		check(controller.toggle() == InvisibilityController.ToggleResult.UNAVAILABLE,
				"toggling should be unavailable in disabled mode");
		check(config.enabled(), "toggling in disabled mode should change nothing");

		config.setMode(ConfigMode.CUSTOM);
		check(controller.isActive(), "custom mode should apply the custom settings again");
	}

	/**
	 * Settings without scene rules, as OneConfig's are, start with the feature off. Once it is on, every scene allows
	 * it, and joining a world resets nothing.
	 */
	private static void checkWithoutSceneRules() {
		check(InvisibilityValues.ONECONFIG_DEFAULTS.sceneRules() == null, "OneConfig's settings should have no scene rules");
		SettingsWithoutSceneRules settings = new SettingsWithoutSceneRules();
		check(!settings.enabled(), "OneConfig's toggle should be off by default");
		InvisibilityController controller = new InvisibilityController(() -> settings, () -> Optional.of(settings));
		controller.onJoin(SERVER_A);
		check(controller.isAllowed() && !controller.isActive(),
				"without scene rules, a server should be allowed while the feature stays off");
		check(controller.toggle() == InvisibilityController.ToggleResult.ENABLED,
				"the toggle should work on any server without scene rules");
		controller.onDisconnect();

		for (Scene scene : List.of(Scene.SINGLEPLAYER, SERVER_A, SERVER_B, UNKNOWN_SERVER)) {
			controller.onJoin(scene);
			check(controller.isActive(), "without scene rules, the feature should be active in " + scene);
			check(settings.enabled(), "without scene rules, joining " + scene + " should reset nothing");
			controller.onDisconnect();
		}
	}

	/** A controller that reads the custom settings of {@code config}, whatever its mode. */
	private static InvisibilityController customController(final InvisibilityConfig config) {
		return new InvisibilityController(() -> config, () -> Optional.of(config));
	}

	/** Editable settings without scene rules, standing in for OneConfig's, which only exist while it is installed. */
	private static final class SettingsWithoutSceneRules implements EditableSettings {
		private boolean enabled = InvisibilityValues.ONECONFIG_DEFAULTS.enabled();
		private DisplayRules displayRules = InvisibilityValues.ONECONFIG_DEFAULTS.displayRules();

		@Override
		public boolean enabled() {
			return this.enabled;
		}

		@Override
		public void setEnabled(final boolean enabled) {
			this.enabled = enabled;
		}

		@Override
		public DisplayRules displayRules() {
			return this.displayRules;
		}

		@Override
		public void setDisplayRules(final DisplayRules displayRules) {
			this.displayRules = displayRules;
		}

		@Override
		public @Nullable SceneRules sceneRules() {
			return null;
		}
	}

	private static Path createTempDirectory() {
		try {
			return Files.createTempDirectory("invisibility-gametest");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void write(final Path path, final String content) {
		try {
			Files.writeString(path, content);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static String read(final Path path) {
		try {
			return Files.readString(path);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
