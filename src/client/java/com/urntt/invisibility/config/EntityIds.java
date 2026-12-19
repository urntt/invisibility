package com.urntt.invisibility.config;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Reads entries of the entity list. An entry names an entity type by its ID; an ID without a namespace means
 * {@code minecraft}, so {@code armor_stand} is {@code minecraft:armor_stand}.
 */
public final class EntityIds {
	private EntityIds() {
	}

	/**
	 * Returns the full ID that {@code entry} names, or the trimmed entry itself if it is no valid ID. Entries are
	 * stored in this form, so an entity type's {@link net.minecraft.world.entity.EntityType#getKey key} matches them
	 * by its string form.
	 */
	public static String normalize(final String entry) {
		String trimmed = entry.trim();
		Identifier id = parse(trimmed);
		return id != null ? id.toString() : trimmed;
	}

	/**
	 * Returns whether {@code entry} names a registered entity type, which the list editor requires. Entries of
	 * unknown types, for example those of a mod that is no longer installed, stay in the configuration file and never
	 * match.
	 */
	public static boolean isKnown(final String entry) {
		Identifier id = parse(entry.trim());
		return id != null && BuiltInRegistries.ENTITY_TYPE.containsKey(id);
	}

	/** Normalizes every entry, and drops blank entries and repeated ones, keeping the order. */
	public static List<String> normalizeAll(final @Nullable List<String> entries) {
		Set<String> normalized = new LinkedHashSet<>();
		if (entries != null) {
			for (String entry : entries) {
				if (entry != null && !entry.isBlank()) {
					normalized.add(normalize(entry));
				}
			}
		}
		return List.copyOf(normalized);
	}

	private static @Nullable Identifier parse(final String text) {
		return text.isEmpty() ? null : Identifier.tryParse(text.toLowerCase(Locale.ROOT));
	}
}
