package com.urntt.invisibility.gametest;

import org.jspecify.annotations.Nullable;

/**
 * The last tooltip vanilla drew, recorded by the test-only {@code GuiGraphicsExtractorMixin}. It is written on the
 * client thread while rendering and read by the tests through {@code computeOnClient}.
 */
public final class TooltipRecorder {
	/** Vanilla draws a tooltip's frame this many GUI pixels around its text ({@code TooltipRenderUtil.PADDING}). */
	private static final int PADDING = 3;

	/**
	 * A tooltip's visible frame, in GUI pixels, and how many lines it has.
	 */
	public record Frame(int left, int top, int right, int bottom, int lines, int screenWidth, int screenHeight) {
		public boolean fitsOnScreen() {
			return this.left >= 0 && this.top >= 0 && this.right <= this.screenWidth && this.bottom <= this.screenHeight;
		}
	}

	private static @Nullable Frame last;

	private TooltipRecorder() {
	}

	/** Called with the position vanilla chose for the tooltip's text, which its frame surrounds. */
	public static void record(final int x, final int y, final int width, final int height, final int lines,
			final int screenWidth, final int screenHeight) {
		last = new Frame(x - PADDING, y - PADDING, x + width + PADDING, y + height + PADDING, lines, screenWidth,
				screenHeight);
	}

	public static void clear() {
		last = null;
	}

	public static @Nullable Frame last() {
		return last;
	}
}
