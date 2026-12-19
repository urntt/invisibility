package com.urntt.invisibility.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.invisibility.Appearance;
import com.urntt.invisibility.InvisibilityClient;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Treats an invisible living entity that the mod shows as visible to the local player, the way vanilla treats an
 * invisible teammate of a team that sees friendly invisibles. While its render state still says it is invisible
 * ({@link Appearance#TRANSLUCENT}), vanilla draws its body translucent; its name tag follows vanilla's rules for a
 * visible entity, including the team's name tag visibility. The entity itself stays vanilla.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	@ModifyExpressionValue(
			method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;"
					+ "Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/entity/LivingEntity;isInvisibleTo(Lnet/minecraft/world/entity/player/Player;)Z"))
	private boolean invisibility$showTranslucent(final boolean invisibleToPlayer,
			@Local(argsOnly = true) final LivingEntity entity) {
		return invisibleToPlayer && InvisibilityClient.controller().appearance(entity) == Appearance.VANILLA;
	}

	@ModifyExpressionValue(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/entity/LivingEntity;isInvisibleTo(Lnet/minecraft/world/entity/player/Player;)Z"))
	private boolean invisibility$showName(final boolean invisibleToPlayer,
			@Local(argsOnly = true) final LivingEntity entity) {
		return invisibleToPlayer && InvisibilityClient.controller().appearance(entity) == Appearance.VANILLA;
	}
}
