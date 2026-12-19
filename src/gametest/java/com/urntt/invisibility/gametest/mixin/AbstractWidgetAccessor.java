package com.urntt.invisibility.gametest.mixin;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.WidgetTooltipHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads a widget's tooltip, which vanilla has no getter for, so tests can compare it with what is drawn. */
@Mixin(AbstractWidget.class)
public interface AbstractWidgetAccessor {
	@Accessor("tooltip")
	WidgetTooltipHolder invisibilityGametest$tooltip();
}
