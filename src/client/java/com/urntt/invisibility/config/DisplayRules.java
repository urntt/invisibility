package com.urntt.invisibility.config;

import java.util.List;
import net.minecraft.world.entity.EntityType;

/**
 * How invisible entities are drawn and which of them, shared by the mod's own settings and OneConfig's. The canonical
 * constructor normalizes the entity list ({@link EntityIds#normalizeAll}), so every reader gets the same form.
 *
 * @param style      how the entities the filter includes are drawn
 * @param filterMode whether the entity list names the types to leave out or the only types to include
 * @param entities   the entity list: full entity type IDs, for example {@code minecraft:armor_stand}
 */
public record DisplayRules(DisplayStyle style, EntityFilterMode filterMode, List<String> entities) {
	/** The defaults: translucent, for every entity type. */
	public static final DisplayRules DEFAULTS = new DisplayRules(DisplayStyle.TRANSLUCENT, EntityFilterMode.BLACKLIST,
			List.of());

	public DisplayRules {
		entities = EntityIds.normalizeAll(entities);
	}

	/** Returns whether the filter includes entities of {@code type}. */
	public boolean includes(final EntityType<?> type) {
		boolean listed = this.entities.contains(EntityType.getKey(type).toString());
		return switch (this.filterMode) {
			case BLACKLIST -> !listed;
			case WHITELIST -> listed;
		};
	}

	public DisplayRules withStyle(final DisplayStyle style) {
		return new DisplayRules(style, this.filterMode, this.entities);
	}

	public DisplayRules withFilterMode(final EntityFilterMode filterMode) {
		return new DisplayRules(this.style, filterMode, this.entities);
	}

	public DisplayRules withEntities(final List<String> entities) {
		return new DisplayRules(this.style, this.filterMode, entities);
	}
}
