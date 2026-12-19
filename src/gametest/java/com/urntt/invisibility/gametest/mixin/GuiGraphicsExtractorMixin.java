package com.urntt.invisibility.gametest.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.invisibility.gametest.TooltipRecorder;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Records where vanilla draws each tooltip, so tests can check that every tooltip fits on the screen. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin {
	@WrapOperation(method = "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;I)V",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;positionTooltip(IIIIII)Lorg/joml/Vector2ic;"))
	private Vector2ic invisibilityGametest$recordTooltip(final ClientTooltipPositioner positioner, final int screenWidth,
			final int screenHeight, final int x, final int y, final int width, final int height,
			final Operation<Vector2ic> original, @Local(argsOnly = true) final List<ClientTooltipComponent> lines) {
		Vector2ic position = original.call(positioner, screenWidth, screenHeight, x, y, width, height);
		TooltipRecorder.record(position.x(), position.y(), width, height, lines.size(), screenWidth, screenHeight);
		return position;
	}
}
