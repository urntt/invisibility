package com.urntt.invisibility;

import com.mojang.blaze3d.platform.InputConstants;
import com.urntt.invisibility.config.InvisibilityConfig;
import com.urntt.invisibility.config.InvisibilityConfigScreen;
import com.urntt.invisibility.config.SettingKeys;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class InvisibilityClient implements ClientModInitializer {
	public static final String MOD_ID = "invisibility";
	public static final String TOGGLE_KEY_NAME = "key.invisibility.toggle";
	public static final String OPEN_SETTINGS_KEY_NAME = "key.invisibility.open_settings";

	/** The feature's name, shared by the toggle message and the configuration screen. */
	public static final Component FEATURE_NAME = Component.translatable(SettingKeys.ENABLED);
	/** Action bar message shown when the toggle key is pressed on a server the multiplayer rules rule out. */
	public static final Component BLOCKED_MESSAGE = Component.translatable("message.invisibility.blocked");
	/** Action bar message shown when the toggle key is pressed while disabled mode is selected. */
	public static final Component UNAVAILABLE_MESSAGE = Component.translatable("message.invisibility.unavailable");

	private static InvisibilityConfig config;
	private static InvisibilityController controller;

	@Override
	public void onInitializeClient() {
		config = InvisibilityConfig.load(InvisibilityConfig.defaultPath());
		controller = new InvisibilityController(config::effective, config::editable);

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "general"));
		KeyMapping toggleKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping(TOGGLE_KEY_NAME, InputConstants.UNKNOWN.getValue(), category));
		KeyMapping openSettingsKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping(OPEN_SETTINGS_KEY_NAME, InputConstants.UNKNOWN.getValue(), category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleKey.consumeClick()) {
				toggle(client);
			}
			while (openSettingsKey.consumeClick()) {
				InvisibilityConfigScreen.open(client);
			}
		});

		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> controller.onJoin(Scene.of(client)));
		// The disconnect event may arrive on the network thread; the controller is only used on the client thread.
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(controller::onDisconnect));
	}

	public static InvisibilityConfig config() {
		return config;
	}

	public static InvisibilityController controller() {
		return controller;
	}

	/**
	 * Flips the toggle state in the settings of the configuration mode and shows the outcome on the action bar.
	 */
	private static void toggle(final Minecraft client) {
		Component message = switch (controller.toggle()) {
			case ENABLED -> CommonComponents.optionStatus(FEATURE_NAME, true);
			case DISABLED -> CommonComponents.optionStatus(FEATURE_NAME, false);
			case BLOCKED -> BLOCKED_MESSAGE;
			case UNAVAILABLE -> UNAVAILABLE_MESSAGE;
		};
		if (client.player != null) {
			client.player.sendOverlayMessage(message);
		}
	}
}
