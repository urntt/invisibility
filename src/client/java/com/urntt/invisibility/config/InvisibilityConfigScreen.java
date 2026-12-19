package com.urntt.invisibility.config;

import com.urntt.invisibility.InvisibilityClient;
import com.urntt.invisibility.ServerAddresses;
import com.urntt.invisibility.compat.OneConfigBridge;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The configuration screen, built from vanilla widgets. The mode button comes first. The settings below it can only
 * be edited in custom mode; otherwise they are greyed out and show the values that currently apply. OneConfig mode
 * has no defaults, reset rules, or multiplayer rules, so their sections are left out there.
 */
public final class InvisibilityConfigScreen extends OptionsSubScreen {
	private static final Component MULTIPLAYER_WARNING = Component.translatable(SettingKeys.MULTIPLAYER_WARNING);
	/** Longest address a server list entry accepts; long enough for any host name with a port. */
	private static final int MAX_ADDRESS_LENGTH = 261;
	/** Longest entity type ID an entity list entry accepts; IDs of vanilla and mods are far shorter. */
	private static final int MAX_ENTITY_ID_LENGTH = 256;

	private final InvisibilityConfig config = InvisibilityClient.config();

	public InvisibilityConfigScreen(final @Nullable Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.translatable(SettingKeys.TITLE));
	}

	@Override
	protected void addOptions() {
		if (this.list == null) {
			return;
		}
		ConfigMode mode = this.config.effectiveMode();
		boolean editable = mode == ConfigMode.CUSTOM;
		InvisibilitySettings shown = this.config.effective();

		this.list.addBig(this.createModeButton(mode));
		if (mode == ConfigMode.ONECONFIG) {
			this.list.addBig(Button.builder(Component.translatable(SettingKeys.OPEN_ONECONFIG),
					button -> OneConfigBridge.openOneConfig()).build());
		}

		this.addGroup(SettingKeys.SECTION_CURRENT, List.of(
				toggle(SettingKeys.ENABLED, shown.enabled(), editable, this.config::setEnabled)));
		this.addDisplayRules(shown.displayRules(), editable);

		SceneRules rules = shown.sceneRules();
		if (rules != null) {
			this.addSceneRules(rules, editable);
		}
	}

	/** Adds the display style, the filter mode, and the entity list. */
	private void addDisplayRules(final DisplayRules rules, final boolean editable) {
		CycleButton<DisplayStyle> style = CycleButton.builder(DisplayStyle::label, rules.style())
				.withValues(DisplayStyle.VALUES)
				.withTooltip(value -> Tooltip.create(value.description()))
				.create(Component.translatable(SettingKeys.STYLE),
						(button, value) -> this.config.updateDisplayRules(current -> current.withStyle(value)));
		style.active = editable;
		this.addGroup(SettingKeys.SECTION_DISPLAY, List.of(style));

		CycleButton<EntityFilterMode> filterMode = CycleButton.builder(EntityFilterMode::label, rules.filterMode())
				.withValues(EntityFilterMode.VALUES)
				.withTooltip(value -> Tooltip.create(value.description()))
				.create(Component.translatable(SettingKeys.FILTER_MODE),
						(button, value) -> this.config.updateDisplayRules(current -> current.withFilterMode(value)));
		filterMode.active = editable;
		Button entities = Button.builder(Component.translatable(SettingKeys.EDIT_ENTITIES),
						button -> this.minecraft.gui.setScreen(this.entityListScreen()))
				.tooltip(Tooltip.create(Component.translatable(SettingKeys.EDIT_ENTITIES + SettingKeys.DESCRIPTION)))
				.build();
		entities.active = editable;
		this.addGroup(SettingKeys.SECTION_ENTITIES, List.of(filterMode, entities));
	}

	/** Adds the defaults, the reset rules, and the multiplayer rules, which OneConfig mode does not have. */
	private void addSceneRules(final SceneRules rules, final boolean editable) {
		this.addGroup(SettingKeys.SECTION_DEFAULTS, List.of(
				toggle(SettingKeys.SINGLEPLAYER_DEFAULT, rules.singleplayerDefault(), editable,
						this.config::setSingleplayerDefault),
				toggle(SettingKeys.MULTIPLAYER_DEFAULT, rules.multiplayerDefault(), editable,
						this.config::setMultiplayerDefault)));
		this.addGroup(SettingKeys.SECTION_RESET, List.of(
				toggle(SettingKeys.RESET_ON_WORLD_EXIT, rules.resetOnWorldExit(), editable,
						this.config::setResetOnWorldExit),
				toggle(SettingKeys.RESET_ON_GAME_EXIT, rules.resetOnGameExit(), editable,
						this.config::setResetOnGameExit)));

		CycleButton<MultiplayerMode> multiplayerMode = CycleButton.builder(MultiplayerMode::label, rules.multiplayerMode())
				.withValues(List.of(MultiplayerMode.values()))
				.withTooltip(value -> Tooltip.create(
						CommonComponents.joinLines(value.description(), CommonComponents.EMPTY, MULTIPLAYER_WARNING)))
				.create(Component.translatable(SettingKeys.MULTIPLAYER_MODE),
						(button, value) -> this.config.setMultiplayerMode(value));
		multiplayerMode.active = editable;
		Button servers = Button.builder(Component.translatable(SettingKeys.EDIT_SERVERS),
						button -> this.minecraft.gui.setScreen(this.serverListScreen()))
				.tooltip(Tooltip.create(Component.translatable(SettingKeys.EDIT_SERVERS + SettingKeys.DESCRIPTION)))
				.build();
		servers.active = editable;
		this.addGroup(SettingKeys.SECTION_MULTIPLAYER, List.of(multiplayerMode, servers));
	}

	private StringListScreen entityListScreen() {
		return new StringListScreen(this, new StringListScreen.Spec(
				Component.translatable(SettingKeys.ENTITIES_TITLE),
				this.config.displayRules().filterMode().description(),
				Component.translatable(SettingKeys.ENTITIES_HINT),
				Component.translatable(SettingKeys.ENTITIES_ENTRY),
				MAX_ENTITY_ID_LENGTH,
				EntityIds::isKnown,
				this.config.displayRules().entities(),
				entities -> this.config.updateDisplayRules(current -> current.withEntities(entities))));
	}

	private StringListScreen serverListScreen() {
		return new StringListScreen(this, new StringListScreen.Spec(
				Component.translatable(SettingKeys.SERVERS_TITLE),
				this.config.multiplayerMode().description(),
				Component.translatable(SettingKeys.SERVERS_HINT),
				Component.translatable(SettingKeys.SERVERS_ENTRY),
				MAX_ADDRESS_LENGTH,
				ServerAddresses::isValid,
				this.config.servers(),
				this.config::setServers));
	}

	private CycleButton<ConfigMode> createModeButton(final ConfigMode mode) {
		List<ConfigMode> modes = OneConfigBridge.isAvailable()
				? List.of(ConfigMode.values())
				: List.of(ConfigMode.DISABLED, ConfigMode.CUSTOM);
		boolean oneConfigMissing = this.config.storedMode() == ConfigMode.ONECONFIG && !OneConfigBridge.isAvailable();
		return CycleButton.builder(ConfigMode::label, mode)
				.withValues(modes)
				.withTooltip(value -> Tooltip.create(oneConfigMissing && value == mode
						? Component.translatable(SettingKeys.ONECONFIG_MISSING)
						// OneConfig mode has no multiplayer rules, so it warns like the multiplayer mode does.
						: value == ConfigMode.ONECONFIG
								? CommonComponents.joinLines(value.description(), CommonComponents.EMPTY, MULTIPLAYER_WARNING)
								: value.description()))
				.create(Component.translatable(SettingKeys.MODE), (button, value) -> {
					this.config.setMode(value);
					// The settings below change their values and whether they can be edited, so start over.
					this.minecraft.gui.setScreen(new InvisibilityConfigScreen(this.lastScreen));
				});
	}

	/** Adds a header and the widgets below it: one full-width widget, or two per row. */
	private void addGroup(final String headerKey, final List<AbstractWidget> widgets) {
		if (this.list == null) {
			return;
		}
		this.list.addHeader(Component.translatable(headerKey));
		if (widgets.size() == 1) {
			this.list.addBig(widgets.getFirst());
		} else {
			this.list.addSmall(widgets);
		}
	}

	private static CycleButton<Boolean> toggle(final String key, final boolean value, final boolean editable,
			final Consumer<Boolean> setter) {
		Tooltip tooltip = Tooltip.create(Component.translatable(key + SettingKeys.DESCRIPTION));
		CycleButton<Boolean> button = CycleButton.onOffBuilder(value)
				.withTooltip(ignored -> tooltip)
				.create(Component.translatable(key), (cycleButton, newValue) -> setter.accept(newValue));
		button.active = editable;
		return button;
	}

	/** Shows the screen on top of whatever screen is open. */
	public static void open(final Minecraft minecraft) {
		minecraft.gui.setScreen(new InvisibilityConfigScreen(minecraft.gui.screen()));
	}
}
