package com.urntt.invisibility;

import com.urntt.invisibility.config.DisplayRules;
import com.urntt.invisibility.config.EditableSettings;
import com.urntt.invisibility.config.InvisibilitySettings;
import com.urntt.invisibility.config.SceneRules;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * Decides whether invisible entities are shown right now, and how each one is drawn, from the settings of the
 * configuration mode and the current {@link Scene}. It is the only place that combines the toggle state with the
 * scene rules (defaults, reset rules, and multiplayer rules) and the display rules. Settings without scene rules,
 * which OneConfig's are, allow every scene and reset nothing.
 */
public final class InvisibilityController {
	/** Outcome of {@link #toggle()}. */
	public enum ToggleResult {
		ENABLED,
		DISABLED,
		/** The current server is not allowed, so the toggle state was left unchanged. */
		BLOCKED,
		/** Disabled mode is selected, so nothing was changed. */
		UNAVAILABLE
	}

	private final Supplier<InvisibilitySettings> settings;
	private final Supplier<Optional<EditableSettings>> editable;
	private Scene scene = Scene.NONE;
	private boolean allowedWorldJoinedSinceStart = false;

	/**
	 * @param settings the settings that apply right now
	 * @param editable the settings the toggle key and the reset rules change right now, or none if nothing may change
	 *                 them
	 */
	public InvisibilityController(final Supplier<InvisibilitySettings> settings,
			final Supplier<Optional<EditableSettings>> editable) {
		this.settings = settings;
		this.editable = editable;
	}

	public Scene scene() {
		return this.scene;
	}

	/**
	 * Called when the player joins a world. On an allowed scene, restores the scene's default state if a reset rule
	 * applies: always with "reset on world exit", and for the first allowed world since the game started with
	 * "reset on game exit". Applying the reset on join instead of on exit lets it pick the next scene's default and
	 * also works after a crash. Disabled mode and settings without scene rules change nothing.
	 */
	public void onJoin(final Scene scene) {
		this.scene = scene;
		if (!this.isAllowed()) {
			return;
		}

		boolean firstWorld = !this.allowedWorldJoinedSinceStart;
		this.allowedWorldJoinedSinceStart = true;
		this.editable.get().ifPresent(settings -> {
			SceneRules rules = settings.sceneRules();
			if (rules != null && (rules.resetOnWorldExit() || (rules.resetOnGameExit() && firstWorld))) {
				settings.setEnabled(scene instanceof Scene.Singleplayer
						? rules.singleplayerDefault()
						: rules.multiplayerDefault());
			}
		});
	}

	public void onDisconnect() {
		this.scene = Scene.NONE;
	}

	/**
	 * Returns whether invisible entities are shown now.
	 */
	public boolean isActive() {
		InvisibilitySettings settings = this.settings.get();
		return settings.enabled() && this.isAllowed(settings);
	}

	/**
	 * Returns whether the multiplayer rules allow the feature in the current scene.
	 */
	public boolean isAllowed() {
		return this.isAllowed(this.settings.get());
	}

	private boolean isAllowed(final InvisibilitySettings settings) {
		SceneRules rules = settings.sceneRules();
		return switch (this.scene) {
			case Scene.None none -> false;
			case Scene.Singleplayer singleplayer -> true;
			case Scene.Multiplayer multiplayer -> rules == null || switch (rules.multiplayerMode()) {
				case DISABLED -> false;
				case WHITELIST -> isListed(rules.servers(), multiplayer.address());
				case BLACKLIST -> !isListed(rules.servers(), multiplayer.address());
			};
		};
	}

	/**
	 * Decides how the renderer draws {@code entity}. Only entities marked invisible ({@link Entity#isInvisible()})
	 * are ever changed, and only while the feature is active and the display rules include the entity's type. Players
	 * in spectator mode, which the server also marks invisible, are hidden by their game mode and stay vanilla.
	 * Translucent applies to living entities; other entities have no translucent look and are drawn normally.
	 */
	public Appearance appearance(final Entity entity) {
		if (!entity.isInvisible() || entity.isSpectator()) {
			return Appearance.VANILLA;
		}
		InvisibilitySettings settings = this.settings.get();
		if (!settings.enabled() || !this.isAllowed(settings)) {
			return Appearance.VANILLA;
		}
		DisplayRules rules = settings.displayRules();
		if (!rules.includes(entity.getType())) {
			return Appearance.VANILLA;
		}
		return switch (rules.style()) {
			case TRANSLUCENT -> entity instanceof LivingEntity ? Appearance.TRANSLUCENT : Appearance.OPAQUE;
			case VISIBLE -> Appearance.OPAQUE;
		};
	}

	/**
	 * Flips and saves the toggle state in the settings of the configuration mode. Disabled mode changes nothing, and
	 * the state stays unchanged on a server the multiplayer rules rule out.
	 */
	public ToggleResult toggle() {
		Optional<EditableSettings> editable = this.editable.get();
		if (editable.isEmpty()) {
			return ToggleResult.UNAVAILABLE;
		}
		if (this.scene instanceof Scene.Multiplayer && !this.isAllowed()) {
			return ToggleResult.BLOCKED;
		}
		EditableSettings settings = editable.get();
		boolean enabled = !settings.enabled();
		settings.setEnabled(enabled);
		return enabled ? ToggleResult.ENABLED : ToggleResult.DISABLED;
	}

	private static boolean isListed(final List<String> servers, final @Nullable String address) {
		return address != null && servers.stream().anyMatch(entry -> ServerAddresses.matches(entry, address));
	}
}
