package com.urntt.invisibility.gametest;

import static com.urntt.invisibility.gametest.GameTestSupport.bindKey;
import static com.urntt.invisibility.gametest.GameTestSupport.check;
import static com.urntt.invisibility.gametest.GameTestSupport.configure;
import static com.urntt.invisibility.gametest.GameTestSupport.isEnabled;
import static com.urntt.invisibility.gametest.GameTestSupport.isOneConfigEnabled;
import static com.urntt.invisibility.gametest.GameTestSupport.unbindKey;
import static com.urntt.invisibility.gametest.TestEntities.Seen.HIDDEN;
import static com.urntt.invisibility.gametest.TestEntities.Seen.OPAQUE;
import static com.urntt.invisibility.gametest.TestEntities.Seen.TRANSLUCENT;
import static com.urntt.invisibility.gametest.TestEntities.expect;

import com.urntt.invisibility.InvisibilityClient;
import com.urntt.invisibility.Scene;
import com.urntt.invisibility.compat.OneConfigBridge;
import com.urntt.invisibility.config.ConfigMode;
import com.urntt.invisibility.config.DisplayRules;
import com.urntt.invisibility.config.InvisibilityValues;
import com.urntt.invisibility.config.MultiplayerMode;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.client.KeyMapping;

/**
 * Checks the multiplayer modes on a local dedicated server, which the client reaches as {@code localhost}, and, when
 * OneConfig is installed, that OneConfig mode has no multiplayer rules.
 */
@SuppressWarnings("UnstableApiUsage")
public final class InvisibilityMultiplayerGameTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		configure(context, config -> {
			// The multiplayer rules only exist in custom mode.
			config.setMode(ConfigMode.CUSTOM);
			config.setEnabled(true);
			config.setDisplayRules(DisplayRules.DEFAULTS);
			config.setMultiplayerDefault(true);
			config.setResetOnWorldExit(false);
			config.setMultiplayerMode(MultiplayerMode.DISABLED);
			config.setServers(List.of());
		});
		KeyMapping toggleKey = bindKey(context, InvisibilityClient.TOGGLE_KEY_NAME, "key.keyboard.j");

		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
				TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			TestEntities.prepareWorld(context, server);
			TestEntities.summon(context, server);
			Scene scene = context.computeOnClient(client -> InvisibilityClient.controller().scene());
			GameTestSupport.LOGGER.info("Connected to {}", scene);
			check(scene instanceof Scene.Multiplayer, "a dedicated server should count as multiplayer, got " + scene);

			expect(context, "on a server with multiplayer disabled", HIDDEN, HIDDEN, HIDDEN);
			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(isEnabled(context), "a blocked toggle should leave the state unchanged");
			context.takeScreenshot("invisibility-blocked-on-server");

			configure(context, config -> {
				config.setServers(List.of("localhost"));
				config.setMultiplayerMode(MultiplayerMode.WHITELIST);
			});
			expect(context, "on a whitelisted server", TRANSLUCENT, TRANSLUCENT, OPAQUE);

			configure(context, config -> config.setMultiplayerMode(MultiplayerMode.BLACKLIST));
			expect(context, "on a blacklisted server", HIDDEN, HIDDEN, HIDDEN);

			checkOneConfigMode(context, toggleKey);
		}

		configure(context, config -> {
			config.setEnabled(InvisibilityValues.DEFAULTS.enabled());
			config.setMultiplayerMode(MultiplayerMode.DISABLED);
			config.setServers(List.of());
		});
		unbindKey(context, toggleKey);
	}

	/**
	 * OneConfig mode has no multiplayer rules, so once its toggle is on, invisible entities are shown even on a server
	 * the custom rules rule out. Expects to run on such a server.
	 */
	private static void checkOneConfigMode(final ClientGameTestContext context, final KeyMapping toggleKey) {
		if (!OneConfigBridge.isAvailable()) {
			GameTestSupport.LOGGER.info("OneConfig is not installed, so OneConfig mode is not checked on a server");
			return;
		}
		configure(context, config -> config.setMode(ConfigMode.ONECONFIG));
		check(!isOneConfigEnabled(context), "OneConfig's toggle should be off before the server check");
		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(isOneConfigEnabled(context), "in OneConfig mode the toggle key should work on any server");
		expect(context, "on a server in OneConfig mode", TRANSLUCENT, TRANSLUCENT, OPAQUE);
		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(!isOneConfigEnabled(context), "in OneConfig mode the toggle key should turn OneConfig's setting off again");
		configure(context, config -> config.setMode(ConfigMode.CUSTOM));
	}
}
