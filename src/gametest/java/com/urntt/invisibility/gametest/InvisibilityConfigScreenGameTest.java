package com.urntt.invisibility.gametest;

import static com.urntt.invisibility.gametest.GameTestSupport.LOGGER;
import static com.urntt.invisibility.gametest.GameTestSupport.check;
import static com.urntt.invisibility.gametest.GameTestSupport.clickWidget;
import static com.urntt.invisibility.gametest.GameTestSupport.hasKey;
import static com.urntt.invisibility.gametest.GameTestSupport.parkCursor;
import static com.urntt.invisibility.gametest.GameTestSupport.setLanguage;
import static com.urntt.invisibility.gametest.GameTestSupport.widgets;

import com.mojang.blaze3d.platform.Window;
import com.urntt.invisibility.InvisibilityClient;
import com.urntt.invisibility.compat.OneConfigBridge;
import com.urntt.invisibility.config.ConfigMode;
import com.urntt.invisibility.config.DisplayRules;
import com.urntt.invisibility.config.DisplayStyle;
import com.urntt.invisibility.config.EntityFilterMode;
import com.urntt.invisibility.config.InvisibilityConfig;
import com.urntt.invisibility.config.InvisibilityConfigScreen;
import com.urntt.invisibility.config.InvisibilityValues;
import com.urntt.invisibility.config.MultiplayerMode;
import com.urntt.invisibility.config.SceneRules;
import com.urntt.invisibility.config.SettingKeys;
import com.urntt.invisibility.config.StringListScreen;
import com.urntt.invisibility.gametest.mixin.AbstractWidgetAccessor;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

/**
 * Checks the configuration modes, the settings screen, its tooltips, and the entity list editor. The test client runs
 * without OneConfig by default and with it when Gradle is given {@code -PoneConfigRuntime=true}; the checks follow
 * whichever modes are offered. It runs before the tests that join a world, because the run directory starts empty, so
 * no mode has been chosen yet. It leaves custom mode selected.
 */
@SuppressWarnings("UnstableApiUsage")
public final class InvisibilityConfigScreenGameTest implements FabricClientGameTest {
	/** The main toggle, the style, the filter mode, and the entity list button. */
	private static final int DISPLAY_WIDGETS = 4;
	/** Four toggles for the defaults and reset rules, the multiplayer mode, and the server list button. */
	private static final int SCENE_RULE_WIDGETS = 4 + 2;
	/** The translation key of vanilla's "Done" button. */
	private static final String DONE_KEY = "gui.done";
	/** Ticks to wait for a hovered widget's tooltip to be drawn. */
	private static final int TOOLTIP_TIMEOUT_TICKS = 40;

	@Override
	public void runTest(final ClientGameTestContext context) {
		InvisibilityConfig config = InvisibilityClient.config();
		boolean oneConfigInstalled = FabricLoader.getInstance().isModLoaded(OneConfigBridge.MOD_ID);
		check(OneConfigBridge.isAvailable() == oneConfigInstalled,
				"OneConfig mode should be available exactly when OneConfig is installed (installed: " + oneConfigInstalled + ")");

		ConfigMode unchosen = oneConfigInstalled ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
		check(config.storedMode() == null, "no mode should be chosen yet, was " + config.storedMode());
		check(config.effectiveMode() == unchosen, "without a choice, the mode should be " + unchosen + ", was "
				+ config.effectiveMode());
		InvisibilityValues applied = context.computeOnClient(client -> InvisibilityValues.copyOf(config.effective()));
		InvisibilityValues expectedDefaults = oneConfigInstalled
				? InvisibilityValues.ONECONFIG_DEFAULTS
				: InvisibilityValues.DEFAULTS;
		check(applied.equals(expectedDefaults), "without a choice, " + unchosen + " mode's defaults should apply, was "
				+ applied);

		setLanguage(context, "en_us");
		context.setScreen(() -> new InvisibilityConfigScreen(null));
		parkCursor(context);
		context.takeScreenshot("invisibility-config-default");
		checkSettingWidgets(context, unchosen);

		checkModeCycle(context, config, oneConfigInstalled ? List.of(ConfigMode.values())
				: List.of(ConfigMode.DISABLED, ConfigMode.CUSTOM), unchosen);
		if (!oneConfigInstalled) {
			// OneConfig mode stored while OneConfig is missing: custom settings apply, and the mode button says why.
			context.runOnClient(client -> config.setMode(ConfigMode.ONECONFIG));
			context.setScreen(() -> new InvisibilityConfigScreen(null));
			checkSettingWidgets(context, ConfigMode.CUSTOM);
			checkTooltips(context, "oneconfig-missing");
		}
		context.runOnClient(client -> config.setMode(ConfigMode.CUSTOM));

		checkEntityListEditor(context, config);

		context.runOnClient(client -> {
			config.setMultiplayerMode(MultiplayerMode.WHITELIST);
			config.setServers(List.of("mc.example.com", "192.168.1.5"));
			config.setDisplayRules(DisplayRules.DEFAULTS.withEntities(List.of("minecraft:armor_stand", "minecraft:husk")));
		});
		for (String language : List.of("en_us", "zh_cn")) {
			setLanguage(context, language);
			screenshotAllScreens(context, language);
		}
		setLanguage(context, "en_us");
		context.runOnClient(client -> {
			config.setMultiplayerMode(SceneRules.DEFAULTS.multiplayerMode());
			config.setServers(SceneRules.DEFAULTS.servers());
			config.setDisplayRules(DisplayRules.DEFAULTS);
		});
		context.setScreen(() -> null);
	}

	/**
	 * Clicks the mode button through every offered mode, in the button's order, and back to {@code start}. OneConfig
	 * mode is only offered while OneConfig is installed. Checks every tooltip in each mode.
	 */
	private static void checkModeCycle(final ClientGameTestContext context, final InvisibilityConfig config,
			final List<ConfigMode> modes, final ConfigMode start) {
		// A custom value that differs from OneConfig's default shows which settings apply in OneConfig mode.
		boolean oneConfigDefault = InvisibilityValues.ONECONFIG_DEFAULTS.enabled();
		context.runOnClient(client -> config.setEnabled(!oneConfigDefault));

		int first = modes.indexOf(start);
		for (int i = 1; i <= modes.size(); i++) {
			ConfigMode expected = modes.get((first + i) % modes.size());
			clickWidget(context, widget -> widget instanceof CycleButton<?> cycle && cycle.getValue() instanceof ConfigMode);
			context.waitForScreen(InvisibilityConfigScreen.class);
			check(config.storedMode() == expected, "the mode button should switch to " + expected + ", was " + config.storedMode());
			check(InvisibilityConfig.load(InvisibilityConfig.defaultPath()).storedMode() == expected,
					"the " + expected + " mode should be saved");
			checkSettingWidgets(context, expected);
			parkCursor(context);
			context.takeScreenshot("invisibility-config-" + expected.name().toLowerCase(Locale.ROOT));
			checkTooltips(context, expected.name().toLowerCase(Locale.ROOT));

			InvisibilityValues applied = context.computeOnClient(client -> InvisibilityValues.copyOf(config.effective()));
			switch (expected) {
				case DISABLED -> check(applied.equals(InvisibilityValues.DISABLED),
						"disabled mode should apply the disabled values, was " + applied);
				case ONECONFIG -> {
					check(applied.equals(InvisibilityValues.ONECONFIG_DEFAULTS),
							"OneConfig mode should apply OneConfig's settings, which have no scene rules, was " + applied);
					checkOpenInOneConfig(context);
				}
				case CUSTOM -> check(applied.enabled() != oneConfigDefault,
						"custom mode should apply the custom settings, was " + applied);
			}
		}

		context.runOnClient(client -> config.setEnabled(InvisibilityValues.DEFAULTS.enabled()));
	}

	/**
	 * In OneConfig mode, the screen links to the mod's page in OneConfig, which holds the display settings.
	 * {@code InvisibilityClientGameTest} checks that the mod's card follows the toggle.
	 */
	private static void checkOpenInOneConfig(final ClientGameTestContext context) {
		clickWidget(context, widget -> widget instanceof Button && hasKey(widget, SettingKeys.OPEN_ONECONFIG));
		context.waitFor(client -> client.gui.screen() != null && !(client.gui.screen() instanceof InvisibilityConfigScreen));
		context.waitTicks(20);
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(2);
		context.takeScreenshot("invisibility-oneconfig-mod-page");
		String screen = context.computeOnClient(client -> client.gui.screen().getClass().getName());
		LOGGER.info("Open in OneConfig shows {}", screen);
		context.setScreen(() -> new InvisibilityConfigScreen(null));
		// The option list positions its widgets while rendering, so let it render before clicking.
		context.waitTicks(2);
	}

	/**
	 * Opens the entity list with its button, rejects an unknown type, and saves an ID without a namespace as a full
	 * ID.
	 */
	private static void checkEntityListEditor(final ClientGameTestContext context, final InvisibilityConfig config) {
		context.runOnClient(client -> config.setDisplayRules(DisplayRules.DEFAULTS));
		context.setScreen(() -> new InvisibilityConfigScreen(null));
		context.waitTicks(2);
		scrollIntoView(context, widget -> widget instanceof Button && hasKey(widget, SettingKeys.EDIT_ENTITIES));
		clickWidget(context, widget -> widget instanceof Button && hasKey(widget, SettingKeys.EDIT_ENTITIES));
		context.waitForScreen(StringListScreen.class);
		clickWidget(context, widget -> widget instanceof Button && hasKey(widget, SettingKeys.LIST_ADD));
		context.waitTicks(2);
		clickWidget(context, widget -> widget instanceof EditBox);
		context.getInput().typeChars("minecraft:not_a_mob");
		context.waitTick();
		check(!isDoneActive(context), "Done should be disabled while an entity type is unknown");
		parkCursor(context);
		context.takeScreenshot("invisibility-entity-list-invalid");

		context.runOnClient(client -> {
			EditBox box = (EditBox) widgets(client).stream()
					.filter(widget -> widget instanceof EditBox)
					.findFirst()
					.orElseThrow(() -> new AssertionError("the entity list should have a text box"));
			box.setValue("Armor_Stand");
		});
		context.waitTick();
		check(isDoneActive(context), "Done should be enabled once every entity type is known");
		clickWidget(context, widget -> widget instanceof Button && hasKey(widget, DONE_KEY));
		context.waitForScreen(InvisibilityConfigScreen.class);
		List<String> saved = InvisibilityConfig.load(InvisibilityConfig.defaultPath()).displayRules().entities();
		check(saved.equals(List.of("minecraft:armor_stand")), "the entity list should be saved with full IDs, was " + saved);
		context.runOnClient(client -> config.setDisplayRules(DisplayRules.DEFAULTS));
	}

	private static boolean isDoneActive(final ClientGameTestContext context) {
		return context.computeOnClient(client -> widgets(client).stream()
				.filter(widget -> widget instanceof Button && hasKey(widget, DONE_KEY))
				.findFirst()
				.orElseThrow(() -> new AssertionError("the list screen should have a Done button"))
				.active);
	}

	/** Shows the whole settings screen from top to bottom, then the entity list and the server list. */
	private static void screenshotAllScreens(final ClientGameTestContext context, final String language) {
		context.setScreen(() -> new InvisibilityConfigScreen(null));
		parkCursor(context);
		context.takeScreenshot("invisibility-config-" + language + "-top");
		scrollIntoView(context, widget -> widget instanceof Button && hasKey(widget, SettingKeys.EDIT_ENTITIES));
		parkCursor(context);
		context.takeScreenshot("invisibility-config-" + language + "-middle");
		double[] center = screenCenter(context);
		context.getInput().setCursorPos(center[0], center[1]);
		context.getInput().scroll(-100);
		parkCursor(context);
		context.takeScreenshot("invisibility-config-" + language + "-bottom");

		for (String key : List.of(SettingKeys.EDIT_ENTITIES, SettingKeys.EDIT_SERVERS)) {
			context.setScreen(() -> new InvisibilityConfigScreen(null));
			context.waitTicks(2);
			scrollIntoView(context, widget -> widget instanceof Button && hasKey(widget, key));
			clickWidget(context, widget -> widget instanceof Button && hasKey(widget, key));
			context.waitForScreen(StringListScreen.class);
			parkCursor(context);
			String name = key.equals(SettingKeys.EDIT_ENTITIES) ? "entity-list" : "server-list";
			context.takeScreenshot("invisibility-" + name + "-" + language);
		}
	}

	/** The center of the window, in the cursor coordinates the test input uses. */
	private static double[] screenCenter(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			Window window = client.getWindow();
			return new double[] {window.getScreenWidth() / 2.0, window.getScreenHeight() / 2.0};
		});
	}

	/**
	 * Hovers every widget of the open settings screen that has a tooltip and checks that vanilla draws the whole
	 * tooltip inside the screen. The game test window is the smallest the game allows (854 x 480, a GUI of 427 x 240),
	 * where a long tooltip of the top button would run off the top. The recorded line count must match the widget's
	 * own tooltip, so the check cannot pass on another widget's tooltip.
	 */
	private static void checkTooltips(final ClientGameTestContext context, final String situation) {
		int count = context.computeOnClient(client -> tooltipWidgets(client).size());
		check(count > 0, "the settings screen should have widgets with tooltips");
		for (int index = 0; index < count; index++) {
			int widgetIndex = index;
			scrollIntoView(context, widget -> tooltipWidgets(Minecraft.getInstance()).indexOf(widget) == widgetIndex);
			double[] position = context.computeOnClient(client ->
					GameTestSupport.windowPosition(client, tooltipWidgets(client).get(widgetIndex)));
			context.getInput().setCursorPos(position[0], position[1]);
			context.runOnClient(client -> TooltipRecorder.clear());
			context.waitFor(client -> TooltipRecorder.last() != null, TOOLTIP_TIMEOUT_TICKS);
			TooltipRecorder.Frame frame = context.computeOnClient(client -> TooltipRecorder.last());
			int expectedLines = context.computeOnClient(client -> {
				Tooltip tooltip = ((AbstractWidgetAccessor) tooltipWidgets(client).get(widgetIndex))
						.invisibilityGametest$tooltip().get();
				return tooltip == null ? -1 : tooltip.toCharSequence(client).size();
			});
			String name = context.computeOnClient(client -> tooltipWidgets(client).get(widgetIndex).getMessage().getString());
			LOGGER.info("Tooltip of '{}' in {}: {} lines, frame {}", name, situation, frame.lines(), frame);
			check(frame.lines() == expectedLines, "the drawn tooltip of '" + name + "' should have " + expectedLines
					+ " lines, had " + frame.lines());
			check(frame.fitsOnScreen(), "the tooltip of '" + name + "' in " + situation + " should fit on the screen, was "
					+ frame);
			if (index == 0) {
				context.takeScreenshot("invisibility-tooltip-mode-" + situation);
			}
		}
		// Scroll back, so that clicks afterwards find the widgets at the top where they are drawn.
		context.runOnClient(client -> {
			OptionsList list = optionsList(client);
			if (list != null) {
				list.setScrollAmount(0);
			}
		});
		parkCursor(context);
	}

	/** The widgets of the open screen that have a tooltip, in screen order. */
	private static List<AbstractWidget> tooltipWidgets(final Minecraft client) {
		return widgets(client).stream()
				.filter(widget -> ((AbstractWidgetAccessor) widget).invisibilityGametest$tooltip().get() != null)
				.toList();
	}

	/**
	 * Scrolls the settings list so that the row holding the first matching widget is in view. A list positions its
	 * rows' widgets only while it renders them, so widgets of rows that were never in view keep stale coordinates.
	 */
	private static void scrollIntoView(final ClientGameTestContext context,
			final Predicate<AbstractWidget> matches) {
		context.runOnClient(client -> {
			OptionsList list = optionsList(client);
			if (list == null) {
				return;
			}
			for (GuiEventListener child : list.children()) {
				if (child instanceof ContainerObjectSelectionList.Entry<?> row && row.children().stream()
						.anyMatch(widget -> widget instanceof AbstractWidget abstractWidget && matches.test(abstractWidget))) {
					int top = row.getY();
					int bottom = top + row.getHeight();
					if (top < list.getY()) {
						list.setScrollAmount(list.scrollAmount() - (list.getY() - top));
					} else if (bottom > list.getBottom()) {
						list.setScrollAmount(list.scrollAmount() + (bottom - list.getBottom()));
					}
					return;
				}
			}
		});
		context.waitTicks(2);
	}

	private static @Nullable OptionsList optionsList(final Minecraft client) {
		Screen screen = client.gui.screen();
		if (screen == null) {
			return null;
		}
		for (GuiEventListener child : screen.children()) {
			if (child instanceof OptionsList list) {
				return list;
			}
		}
		return null;
	}

	/**
	 * Checks that every widget that edits a setting is there, and that they can only be edited in custom mode.
	 * OneConfig mode has no defaults, reset rules, or multiplayer rules, so their widgets are left out there.
	 */
	private static void checkSettingWidgets(final ClientGameTestContext context, final ConfigMode mode) {
		int expected = DISPLAY_WIDGETS + (mode == ConfigMode.ONECONFIG ? 0 : SCENE_RULE_WIDGETS);
		boolean editable = mode == ConfigMode.CUSTOM;
		context.runOnClient(client -> {
			List<AbstractWidget> settings = widgets(client).stream()
					.filter(widget -> widget instanceof CycleButton<?> cycle
							&& (cycle.getValue() instanceof Boolean || cycle.getValue() instanceof MultiplayerMode
									|| cycle.getValue() instanceof DisplayStyle || cycle.getValue() instanceof EntityFilterMode)
							|| widget instanceof Button
									&& (hasKey(widget, SettingKeys.EDIT_SERVERS) || hasKey(widget, SettingKeys.EDIT_ENTITIES)))
					.toList();
			check(settings.size() == expected, "expected " + expected + " setting widgets in " + mode + " mode, found "
					+ settings.size() + ": " + widgets(client).stream()
							.map(widget -> widget.getClass().getSimpleName() + "[" + widget.getMessage().getString() + "]")
							.toList());
			check(settings.stream().allMatch(widget -> widget.active == editable), "settings should "
					+ (editable ? "be editable" : "be greyed out") + " in " + mode + " mode");
		});
	}
}
