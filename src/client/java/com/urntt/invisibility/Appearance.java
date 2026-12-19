package com.urntt.invisibility;

/**
 * How the renderer draws an entity, as decided by {@link InvisibilityController#appearance}.
 */
public enum Appearance {
	/** Vanilla decides: an invisible entity stays hidden. */
	VANILLA,
	/** The entity is drawn the way vanilla draws invisible teammates of a team that sees friendly invisibles. */
	TRANSLUCENT,
	/** The entity is drawn as if it were not invisible. */
	OPAQUE
}
