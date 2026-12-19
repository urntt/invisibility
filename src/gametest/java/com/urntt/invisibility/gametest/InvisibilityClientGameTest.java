package com.urntt.invisibility.gametest;

import static com.urntt.invisibility.gametest.GameTestSupport.LOGGER;
import static com.urntt.invisibility.gametest.GameTestSupport.bindKey;
import static com.urntt.invisibility.gametest.GameTestSupport.check;
import static com.urntt.invisibility.gametest.GameTestSupport.configure;
import static com.urntt.invisibility.gametest.GameTestSupport.isEnabled;
import static com.urntt.invisibility.gametest.GameTestSupport.isOneConfigEnabled;
import static com.urntt.invisibility.gametest.GameTestSupport.loadSavedConfig;
import static com.urntt.invisibility.gametest.GameTestSupport.unbindKey;
import static com.urntt.invisibility.gametest.TestEntities.Seen.HIDDEN;
import static com.urntt.invisibility.gametest.TestEntities.Seen.OPAQUE;
import static com.urntt.invisibility.gametest.TestEntities.Seen.TRANSLUCENT;
import static com.urntt.invisibility.gametest.TestEntities.changedPixels;
import static com.urntt.invisibility.gametest.TestEntities.expect;
import static com.urntt.invisibility.gametest.TestEntities.percent;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.invisibility.InvisibilityClient;
import com.urntt.invisibility.compat.OneConfigBridge;
import com.urntt.invisibility.config.ConfigMode;
import com.urntt.invisibility.config.DisplayRules;
import com.urntt.invisibility.config.DisplayStyle;
import com.urntt.invisibility.config.EntityFilterMode;
import com.urntt.invisibility.config.InvisibilityConfigScreen;
import com.urntt.invisibility.config.InvisibilityValues;
import com.urntt.invisibility.config.SceneRules;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import org.jspecify.annotations.Nullable;

/**
 * Checks how invisible entities are drawn in each state of the feature, the entity filter, players in spectator mode,
 * the toggle key in each configuration mode, the reset on world exit, and the settings key in singleplayer worlds.
 * {@code InvisibilityConfigScreenGameTest} covers the settings screen itself.
 */
@SuppressWarnings("UnstableApiUsage")
public final class InvisibilityClientGameTest implements FabricClientGameTest {
	/** Ticks to wait for OneConfig to write its file. */
	private static final int ONECONFIG_FILE_TIMEOUT_TICKS = 100;
	/** Ticks for OneConfig's screen to fade in before a screenshot. */
	private static final int ONECONFIG_SCREEN_TICKS = 20;
	/**
	 * The smallest share of the screenshot, in percent, that the name bar of the mod's card in OneConfig's mod list
	 * must cover. It covers about 0.65% of the 854 x 480 window.
	 */
	private static final double MIN_NAME_BAR_PERCENT = 0.3;
	/**
	 * The most pixels that may differ between two screenshots of the same still scene in which nothing is drawn
	 * differently: the scene has no clouds, weather, time, or mobs that move.
	 */
	private static final int MAX_NOISE_PIXELS = 50;
	/** The fewest pixels that something drawn must change, well above {@link #MAX_NOISE_PIXELS}. */
	private static final int MIN_DRAWN_PIXELS = 10 * MAX_NOISE_PIXELS;

	@Override
	public void runTest(final ClientGameTestContext context) {
		configure(context, config -> {
			// The reset rules only exist in custom mode.
			config.setMode(ConfigMode.CUSTOM);
			config.setEnabled(true);
			config.setDisplayRules(DisplayRules.DEFAULTS);
			config.setSingleplayerDefault(true);
			config.setResetOnWorldExit(false);
			config.setResetOnGameExit(false);
		});
		KeyMapping toggleKey = bindKey(context, InvisibilityClient.TOGGLE_KEY_NAME, "key.keyboard.j");
		KeyMapping openSettingsKey = bindKey(context, InvisibilityClient.OPEN_SETTINGS_KEY_NAME, "key.keyboard.k");

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			TestEntities.prepareWorld(context, server);
			checkRendering(context, server);
			expect(context, "translucent", TRANSLUCENT, TRANSLUCENT, OPAQUE);

			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(!isEnabled(context), "toggle key should disable the feature");
			check(!loadSavedConfig().enabled(), "disabled state should be saved to the config file");
			context.takeScreenshot("invisibility-toggled-off");
			expect(context, "toggled off", HIDDEN, HIDDEN, HIDDEN);

			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(isEnabled(context), "toggle key should enable the feature again");
			check(loadSavedConfig().enabled(), "enabled state should be saved to the config file");
			context.takeScreenshot("invisibility-toggled-on");

			configure(context, config -> config.updateDisplayRules(rules -> rules.withStyle(DisplayStyle.VISIBLE)));
			expect(context, "visible", OPAQUE, OPAQUE, OPAQUE);
			checkFilter(context);
			checkPlayer(context, server);

			configure(context, config -> config.setDisplayRules(DisplayRules.DEFAULTS));
			checkKeysInOtherModes(context, toggleKey);

			context.getInput().pressKey(openSettingsKey);
			context.waitForScreen(InvisibilityConfigScreen.class);
			context.setScreen(() -> null);

			// Leave this world disabled to check the reset on world exit below.
			configure(context, config -> config.setResetOnWorldExit(true));
			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(!isEnabled(context), "toggle key should disable the feature before leaving");
		}

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			check(isEnabled(context), "reset on world exit should restore the singleplayer default");

			configure(context, config -> config.setResetOnWorldExit(false));
			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(!isEnabled(context), "toggle key should disable the feature before leaving");
		}

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			check(!isEnabled(context), "without reset on world exit the state should carry over");
		}

		configure(context, config -> {
			config.setEnabled(InvisibilityValues.DEFAULTS.enabled());
			config.setSingleplayerDefault(SceneRules.DEFAULTS.singleplayerDefault());
		});
		unbindKey(context, toggleKey);
		unbindKey(context, openSettingsKey);
	}

	/**
	 * Compares screenshots of the still scene without the entities, with them hidden, translucent, and visible.
	 * Hidden entities must change nothing. For the mobs' bodies, the item frame is left out of the filter: translucent
	 * bodies must change clearly more than nothing, and visible ones clearly more again, because they cover more and
	 * differ more from the background. Finally the item frame must add its frame. Leaves the entities in the scene,
	 * with the default display rules.
	 */
	private static void checkRendering(final ClientGameTestContext context, final TestServerContext server) {
		DisplayRules withoutFrame = DisplayRules.DEFAULTS.withEntities(List.of("minecraft:item_frame"));
		TestEntities.setHudHidden(context, true);
		Path empty = context.takeScreenshot("invisibility-scene-empty");
		Path emptyAgain = context.takeScreenshot("invisibility-scene-empty-again");

		TestEntities.summon(context, server);
		configure(context, config -> config.setEnabled(false));
		Path hidden = screenshot(context, "invisibility-scene-hidden");
		configure(context, config -> {
			config.setEnabled(true);
			config.setDisplayRules(withoutFrame.withStyle(DisplayStyle.TRANSLUCENT));
		});
		Path translucent = screenshot(context, "invisibility-scene-translucent");
		configure(context, config -> config.setDisplayRules(withoutFrame.withStyle(DisplayStyle.VISIBLE)));
		Path visible = screenshot(context, "invisibility-scene-visible");
		configure(context, config -> config.setDisplayRules(DisplayRules.DEFAULTS.withStyle(DisplayStyle.VISIBLE)));
		Path visibleWithFrame = screenshot(context, "invisibility-scene-visible-with-frame");
		configure(context, config -> config.setDisplayRules(DisplayRules.DEFAULTS));
		TestEntities.setHudHidden(context, false);

		int noise = changedPixels(empty, emptyAgain);
		int hiddenPixels = changedPixels(empty, hidden);
		int translucentPixels = changedPixels(empty, translucent);
		int visiblePixels = changedPixels(empty, visible);
		int framePixels = changedPixels(visible, visibleWithFrame);
		LOGGER.info("Changed pixels: noise {}, hidden {}, translucent bodies {} ({}), visible bodies {} ({}), "
						+ "item frame {}", noise, hiddenPixels, translucentPixels, percent(translucentPixels, empty),
				visiblePixels, percent(visiblePixels, empty), framePixels);
		check(noise <= MAX_NOISE_PIXELS, "the scene should be still, but " + noise + " pixels changed by themselves");
		check(hiddenPixels <= MAX_NOISE_PIXELS, "hidden entities should draw nothing, but " + hiddenPixels
				+ " pixels changed");
		check(translucentPixels > MIN_DRAWN_PIXELS, "translucent mobs should be drawn, but only " + translucentPixels
				+ " pixels changed");
		check(visiblePixels > translucentPixels + MIN_DRAWN_PIXELS, "visible mobs should change clearly more than "
				+ "translucent ones, but changed " + visiblePixels + " pixels against " + translucentPixels);
		check(framePixels > MIN_DRAWN_PIXELS, "the item frame should be drawn, but only " + framePixels
				+ " pixels changed");
	}

	/** Takes a screenshot once the renderer has drawn the latest settings. */
	private static Path screenshot(final ClientGameTestContext context, final String name) {
		context.waitTicks(2);
		return context.takeScreenshot(name);
	}

	/** The entity filter, in both modes. Expects the visible style. */
	private static void checkFilter(final ClientGameTestContext context) {
		configure(context, config -> config.updateDisplayRules(rules -> rules
				.withFilterMode(EntityFilterMode.WHITELIST)
				.withEntities(List.of("armor_stand"))));
		expect(context, "whitelist of armor stands", HIDDEN, OPAQUE, HIDDEN);
		configure(context, config -> config.updateDisplayRules(rules -> rules
				.withFilterMode(EntityFilterMode.BLACKLIST)
				.withEntities(List.of("minecraft:husk"))));
		expect(context, "blacklist of husks", HIDDEN, OPAQUE, OPAQUE);
		configure(context, config -> config.updateDisplayRules(rules -> rules.withEntities(List.of())));
	}

	/**
	 * The local player under the invisibility effect is shown, but a player in spectator mode, whom the server also
	 * marks invisible, stays vanilla. Expects the visible style.
	 */
	private static void checkPlayer(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("effect give @a minecraft:invisibility infinite 0 true");
		context.waitFor(client -> client.player.isInvisible());
		TestEntities.Observation invisible = context.computeOnClient(client -> TestEntities.observe(client, client.player));
		LOGGER.info("The local player with the invisibility effect: {}", invisible);
		check(invisible.seen() == OPAQUE, "a player with the invisibility effect should be shown, was " + invisible);
		server.runCommand("effect clear @a");

		server.runCommand("gamemode spectator @a");
		context.waitFor(client -> client.player.isSpectator() && client.player.isInvisible());
		TestEntities.Observation spectator = context.computeOnClient(client -> TestEntities.observe(client, client.player));
		LOGGER.info("The local player in spectator mode: {}", spectator);
		check(spectator.seen() != OPAQUE, "a player in spectator mode should stay vanilla, was " + spectator);
		server.runCommand("gamemode creative @a");
		context.waitFor(client -> !client.player.isSpectator() && !client.player.isInvisible());
	}

	/**
	 * In disabled mode the toggle key changes nothing, says so, and invisible entities stay hidden. In OneConfig
	 * mode, when OneConfig is installed, the toggle key changes OneConfig's setting and leaves the custom one alone,
	 * OneConfig's settings decide how entities are drawn, and OneConfig's file and the mod's card in its mod list
	 * follow the changes. Expects the custom setting to be on, with the default display rules.
	 */
	private static void checkKeysInOtherModes(final ClientGameTestContext context, final KeyMapping toggleKey) {
		configure(context, config -> config.setMode(ConfigMode.DISABLED));
		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(isEnabled(context), "the toggle key should change nothing in disabled mode");
		context.takeScreenshot("invisibility-toggle-unavailable");
		expect(context, "disabled mode", HIDDEN, HIDDEN, HIDDEN);
		configure(context, config -> config.setMode(ConfigMode.CUSTOM));

		if (!OneConfigBridge.isAvailable()) {
			LOGGER.info("OneConfig is not installed, so the toggle key in OneConfig mode is not checked");
			return;
		}
		configure(context, config -> config.setMode(ConfigMode.ONECONFIG));
		check(!isOneConfigEnabled(context), "OneConfig's toggle should be off by default");
		expect(context, "OneConfig mode with OneConfig's toggle off", HIDDEN, HIDDEN, HIDDEN);
		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(isOneConfigEnabled(context), "in OneConfig mode the toggle key should change OneConfig's setting");
		check(isEnabled(context), "in OneConfig mode the toggle key should leave the custom setting alone");
		// Before anything opens OneConfig's screen: closing it saves, which would hide a change that was never saved.
		checkOneConfigFile(context, "the toggle on", file -> isTrue(file.get(OneConfigBridge.ENABLED_PROPERTY)));
		context.takeScreenshot("invisibility-toggled-in-oneconfig");
		expect(context, "OneConfig mode with OneConfig's toggle on", TRANSLUCENT, TRANSLUCENT, OPAQUE);

		DisplayRules rules = new DisplayRules(DisplayStyle.VISIBLE, EntityFilterMode.WHITELIST, List.of("husk"));
		context.runOnClient(client -> OneConfigBridge.settings().orElseThrow().setDisplayRules(rules));
		checkOneConfigFile(context, "the changed display rules", file ->
				isInt(file.get(OneConfigBridge.STYLE_PROPERTY), DisplayStyle.VALUES.indexOf(DisplayStyle.VISIBLE))
						&& isInt(file.get(OneConfigBridge.FILTER_MODE_PROPERTY),
								EntityFilterMode.VALUES.indexOf(EntityFilterMode.WHITELIST))
						&& String.valueOf(file.get(OneConfigBridge.ENTITIES_PROPERTY)).equals("[\"minecraft:husk\"]"));
		expect(context, "OneConfig mode with OneConfig's display rules", OPAQUE, HIDDEN, HIDDEN);
		check(context.computeOnClient(client -> InvisibilityClient.config().displayRules()).equals(DisplayRules.DEFAULTS),
				"OneConfig's display rules should leave the custom ones alone");

		Path cardOn = screenshotOneConfigModList(context, "invisibility-oneconfig-card-on");
		context.runOnClient(client -> OneConfigBridge.openOneConfig());
		context.waitFor(client -> client.gui.screen() != null);
		context.waitTicks(ONECONFIG_SCREEN_TICKS);
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(2);
		context.takeScreenshot("invisibility-oneconfig-page");
		context.setScreen(() -> null);

		context.runOnClient(client -> OneConfigBridge.settings().orElseThrow().setDisplayRules(DisplayRules.DEFAULTS));
		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(!isOneConfigEnabled(context), "in OneConfig mode the toggle key should turn OneConfig's setting off again");
		Path cardOff = screenshotOneConfigModList(context, "invisibility-oneconfig-card-off");
		checkCardFollowsToggle(cardOn, cardOff);
		configure(context, config -> config.setMode(ConfigMode.CUSTOM));
	}

	private static boolean isTrue(final @Nullable JsonElement value) {
		return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean() && value.getAsBoolean();
	}

	private static boolean isInt(final @Nullable JsonElement value, final int expected) {
		return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
				&& value.getAsInt() == expected;
	}

	/**
	 * Waits until OneConfig's file for the mod matches. OneConfig writes its file only when it saves, so this fails if
	 * a change was never saved.
	 */
	private static void checkOneConfigFile(final ClientGameTestContext context, final String what,
			final Predicate<JsonObject> matches) {
		Path file = FabricLoader.getInstance().getConfigDir().resolve(OneConfigBridge.CONFIG_FILE_NAME);
		for (int tick = 0; tick < ONECONFIG_FILE_TIMEOUT_TICKS; tick++) {
			JsonObject content = readJson(file);
			if (content != null && matches.test(content)) {
				LOGGER.info("OneConfig's file holds {}: {}", what, content);
				return;
			}
			context.waitTick();
		}
		throw new AssertionError("OneConfig's file " + file + " should hold " + what + ", but holds: " + readJson(file));
	}

	private static @Nullable JsonObject readJson(final Path file) {
		try {
			return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	/** Opens OneConfig's mod list, takes a screenshot with the cursor in a corner, and closes it again. */
	private static Path screenshotOneConfigModList(final ClientGameTestContext context, final String name) {
		context.runOnClient(client -> OneConfigScreens.openModList());
		context.waitFor(client -> client.gui.screen() != null);
		context.waitTicks(ONECONFIG_SCREEN_TICKS);
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(2);
		Path screenshot = context.takeScreenshot(name);
		context.setScreen(() -> null);
		return screenshot;
	}

	/**
	 * Checks that the mod's card in OneConfig's mod list follows the toggle: its name bar is OneConfig's blue while the
	 * toggle is on and grey while it is off. Only pixels that are blue with the toggle on and grey with it off count,
	 * so whatever looks the same in both screenshots drops out. This depends on OneConfig's look: if it fails after a
	 * OneConfig update, start with the two screenshots.
	 */
	private static void checkCardFollowsToggle(final Path on, final Path off) {
		BufferedImage onImage = TestEntities.readImage(on);
		BufferedImage offImage = TestEntities.readImage(off);
		check(onImage.getWidth() == offImage.getWidth() && onImage.getHeight() == offImage.getHeight(),
				"the two screenshots of OneConfig's mod list should have the same size");
		int count = 0;
		for (int y = 0; y < onImage.getHeight(); y++) {
			for (int x = 0; x < onImage.getWidth(); x++) {
				if (isOneConfigBlue(onImage.getRGB(x, y)) && isOneConfigGrey(offImage.getRGB(x, y))) {
					count++;
				}
			}
		}
		double percent = 100.0 * count / (onImage.getWidth() * onImage.getHeight());
		LOGGER.info("The card's name bar changed from blue to grey in {} pixels ({}%)", count,
				String.format(Locale.ROOT, "%.2f", percent));
		check(percent >= MIN_NAME_BAR_PERCENT, "the mod's card in OneConfig's mod list should follow the toggle: only "
				+ String.format(Locale.ROOT, "%.2f", percent) + "% of the screenshot changed from blue to grey");
	}

	/** The blue of a toggle that is on, at OneConfig's default theme: about rgb(50, 81, 255). */
	private static boolean isOneConfigBlue(final int rgb) {
		int red = (rgb >> 16) & 0xFF;
		int blue = rgb & 0xFF;
		return blue > 200 && blue - red > 150;
	}

	/** The grey of a toggle that is off, at OneConfig's default theme: about rgb(51, 59, 71). */
	private static boolean isOneConfigGrey(final int rgb) {
		int red = (rgb >> 16) & 0xFF;
		int blue = rgb & 0xFF;
		return Math.abs(blue - red) < 40 && blue < 120;
	}
}
