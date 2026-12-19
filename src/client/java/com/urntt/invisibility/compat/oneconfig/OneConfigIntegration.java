package com.urntt.invisibility.compat.oneconfig;

import com.urntt.invisibility.compat.OneConfigBridge;
import com.urntt.invisibility.config.InvisibilityConfigScreen;
import net.minecraft.client.Minecraft;
import org.polyfrost.oneconfig.api.config.v1.ConfigEntrypoint;
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI;
import org.polyfrost.oneconfig.api.ui.v1.page.ModConfigTarget;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigDestination;

/**
 * OneConfig's {@code oneconfig:config} entrypoint. OneConfig only calls it when it is installed, so this package is
 * the only place that may reference OneConfig classes.
 */
public final class OneConfigIntegration implements ConfigEntrypoint {
	@Override
	public void registerConfigs(final Context context) {
		InvisibilityOneConfig config = context.register(new InvisibilityOneConfig());
		// The mod's own screen holds the mode button, so OneConfig links to it.
		context.originalScreen(() -> InvisibilityConfigScreen.open(Minecraft.getInstance()));

		// The main toggle sits on the mod's card, and the other settings on the mod's page, which "Open in OneConfig"
		// opens. The page's id is the config tree's id.
		OneConfigBridge.register(() -> config, () -> OneConfigUI.open(
				new OneConfigDestination.ModConfig(new ModConfigTarget(config.getTree().getID(), null))));
	}
}
