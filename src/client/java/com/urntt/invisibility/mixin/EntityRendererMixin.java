package com.urntt.invisibility.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.invisibility.Appearance;
import com.urntt.invisibility.InvisibilityClient;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Draws an invisible entity normally when the mod says so ({@link Appearance#OPAQUE}), by extracting its render
 * state as if it were not invisible. Everything that reads {@code EntityRenderState.isInvisible} then behaves as for a
 * visible entity: the body, its layers and cape, the shadow, and the frame of an item frame. The entity itself, and
 * every other use of its invisibility, stays vanilla.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
	@ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/Entity;isInvisible()Z"))
	private boolean invisibility$showOpaque(final boolean invisible, @Local(argsOnly = true) final Entity entity) {
		return invisible && InvisibilityClient.controller().appearance(entity) != Appearance.OPAQUE;
	}
}
