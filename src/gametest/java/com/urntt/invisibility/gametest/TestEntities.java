package com.urntt.invisibility.gametest;

import static com.urntt.invisibility.gametest.GameTestSupport.check;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jspecify.annotations.Nullable;

/**
 * Builds a still, bright scene with invisible entities in front of the player, and reads how the renderer would draw
 * them. The scene holds an invisible husk with a visible custom name, an invisible armor stand, and an empty invisible
 * item frame, so it covers a mob, a living entity that is not a mob, and an entity that is not alive.
 */
@SuppressWarnings("UnstableApiUsage")
final class TestEntities {
	/** How the renderer would draw an entity, read from its extracted render state. */
	enum Seen {
		/** Vanilla invisibility: nothing of the body is drawn. */
		HIDDEN,
		/** Vanilla's look for invisible teammates of a team that sees friendly invisibles. */
		TRANSLUCENT,
		/** Drawn as if it were not invisible. */
		OPAQUE
	}

	/** How the renderer would draw an entity, and whether it would draw its name tag. */
	record Observation(Seen seen, boolean nameTag) {
	}

	/** Blocks between the player and the entities, along the direction the player looks. */
	private static final int DISTANCE = 4;
	/** Two channels that differ by this much in total make a pixel count as changed. */
	private static final int PIXEL_THRESHOLD = 24;

	private TestEntities() {
	}

	/**
	 * Makes the scene still and bright: noon without weather, mobs, or clouds, with the player standing on the ground
	 * and looking south, level with the horizon.
	 */
	static void prepareWorld(final ClientGameTestContext context, final TestServerContext server) {
		for (String command : new String[] {
				"gamerule advance_time false",
				"gamerule advance_weather false",
				"gamerule spawn_mobs false",
				"time set noon",
				"weather clear",
				"kill @e[type=!player]",
				"gamemode creative @a"}) {
			server.runCommand(command);
		}
		context.runOnClient(client -> client.options.cloudStatus().set(CloudStatus.OFF));
		context.waitFor(client -> client.player != null && client.player.onGround());
		BlockPos feet = context.computeOnClient(client -> client.player.blockPosition());
		server.runCommand("tp @a %d.5 %d %d.5 0 0".formatted(feet.getX(), feet.getY(), feet.getZ()));
		context.waitFor(client -> client.player.getYRot() == 0.0F && client.player.getXRot() == 0.0F);
	}

	/** Summons the invisible entities in front of the player and waits until the client sees them. */
	static void summon(final ClientGameTestContext context, final TestServerContext server) {
		BlockPos feet = context.computeOnClient(client -> client.player.blockPosition());
		int x = feet.getX();
		int y = feet.getY();
		int z = feet.getZ() + DISTANCE;
		server.runCommand(("summon minecraft:husk %d.0 %d %d.5 {NoAI:1b,Silent:1b,Invulnerable:1b,"
				+ "PersistenceRequired:1b,Rotation:[180f,0f],CustomName:\"Hidden\",CustomNameVisible:1b}")
				.formatted(x, y, z));
		server.runCommand("effect give @e[type=minecraft:husk] minecraft:invisibility infinite 0 true");
		server.runCommand("summon minecraft:armor_stand %d.0 %d %d.5 {Invisible:1b,ShowArms:1b,Rotation:[180f,0f]}"
				.formatted(x + 2, y, z));
		// Facing north, towards the player; fixed, so it needs no block to hang on.
		server.runCommand("summon minecraft:item_frame %d.5 %d.5 %d.5 {Invisible:1b,Fixed:1b,Facing:2b,block_pos:[I;%d,%d,%d]}"
				.formatted(x - 2, y + 1, z, x - 2, y + 1, z));
		context.waitFor(client -> {
			Entity husk = find(client, EntityTypes.HUSK);
			return husk != null && husk.isInvisible()
					&& find(client, EntityTypes.ARMOR_STAND) instanceof Entity stand && stand.isInvisible()
					&& find(client, EntityTypes.ITEM_FRAME) instanceof Entity frame && frame.isInvisible();
		});
		// Let the entities' positions settle and render once.
		context.waitTicks(10);
	}

	/** How the renderer would draw the entity of {@code type} in the scene. */
	static Observation observe(final ClientGameTestContext context, final EntityType<?> type) {
		return context.computeOnClient(client -> observe(client, Objects.requireNonNull(find(client, type), type.toString())));
	}

	static Observation observe(final Minecraft client, final Entity entity) {
		EntityRenderState state = client.getEntityRenderDispatcher().extractEntity(entity, 1.0F);
		Seen seen;
		if (!state.isInvisible) {
			seen = Seen.OPAQUE;
		} else if (state instanceof LivingEntityRenderState living && !living.isInvisibleToPlayer) {
			seen = Seen.TRANSLUCENT;
		} else {
			seen = Seen.HIDDEN;
		}
		if (state instanceof ItemFrameRenderState frame) {
			check(frame.frameModel.isEmpty() == (seen == Seen.HIDDEN),
					"an item frame's model should be drawn exactly when the frame is shown, seen " + seen);
		}
		return new Observation(seen, state.nameTag != null);
	}

	/** Checks how the husk, the armor stand, and the item frame are seen. */
	static void expect(final ClientGameTestContext context, final String situation, final Seen husk, final Seen armorStand,
			final Seen itemFrame) {
		Observation huskSeen = observe(context, EntityTypes.HUSK);
		Observation standSeen = observe(context, EntityTypes.ARMOR_STAND);
		Observation frameSeen = observe(context, EntityTypes.ITEM_FRAME);
		GameTestSupport.LOGGER.info("{}: husk {}, armor stand {}, item frame {}", situation, huskSeen, standSeen,
				frameSeen);
		check(huskSeen.seen() == husk, situation + ": the husk should be " + husk + ", was " + huskSeen.seen());
		check(standSeen.seen() == armorStand,
				situation + ": the armor stand should be " + armorStand + ", was " + standSeen.seen());
		check(frameSeen.seen() == itemFrame,
				situation + ": the item frame should be " + itemFrame + ", was " + frameSeen.seen());
		boolean nameTag = husk != Seen.HIDDEN;
		check(huskSeen.nameTag() == nameTag,
				situation + ": the husk's name tag should " + (nameTag ? "" : "not ") + "be shown");
	}

	static @Nullable Entity find(final Minecraft client, final EntityType<?> type) {
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity.getType() == type) {
				return entity;
			}
		}
		return null;
	}

	/** Hides or shows the HUD, which would otherwise put the hotbar and action bar messages into screenshots. */
	static void setHudHidden(final ClientGameTestContext context, final boolean hidden) {
		context.runOnClient(client -> {
			if (client.gui.hud.isHidden() != hidden) {
				client.gui.hud.toggle();
			}
		});
		context.waitTicks(2);
	}

	/**
	 * Counts the pixels that differ between two screenshots of the same view. The scene is still, so they differ only
	 * where the renderer draws something else.
	 */
	static int changedPixels(final Path first, final Path second) {
		BufferedImage a = readImage(first);
		BufferedImage b = readImage(second);
		check(a.getWidth() == b.getWidth() && a.getHeight() == b.getHeight(), "screenshots should have the same size");
		int changed = 0;
		for (int y = 0; y < a.getHeight(); y++) {
			for (int x = 0; x < a.getWidth(); x++) {
				int p = a.getRGB(x, y);
				int q = b.getRGB(x, y);
				int difference = Math.abs(((p >> 16) & 0xFF) - ((q >> 16) & 0xFF))
						+ Math.abs(((p >> 8) & 0xFF) - ((q >> 8) & 0xFF))
						+ Math.abs((p & 0xFF) - (q & 0xFF));
				if (difference > PIXEL_THRESHOLD) {
					changed++;
				}
			}
		}
		return changed;
	}

	static String percent(final int pixels, final Path screenshot) {
		BufferedImage image = readImage(screenshot);
		return String.format(Locale.ROOT, "%.2f%%", 100.0 * pixels / (image.getWidth() * image.getHeight()));
	}

	static BufferedImage readImage(final Path path) {
		try {
			BufferedImage image = ImageIO.read(path.toFile());
			check(image != null, "could not read " + path);
			return image;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
