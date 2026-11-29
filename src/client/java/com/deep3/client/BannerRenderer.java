package com.deep3.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Frosted-glass strip that slides down from the top of the screen.
 * Shows:  Anmol  |  @yoianmol
 */
public final class BannerRenderer {
	// ---- Text -------------------------------------------------------------
	private static final String NAME = "Anmol";
	private static final String INSTAGRAM = "@yoianmol";

	// ---- Timing (seconds) -------------------------------------------------
	private static final double SLIDE_IN = 0.7;
	private static final double HOLD = 6.0;
	private static final double SLIDE_OUT = 0.7;
	private static final double PAUSE_BETWEEN = 90.0; // wait before it slides in again

	// ---- Layout -----------------------------------------------------------
	private static final int HEIGHT = 24;
	private static final int PAD_X = 14;
	private static final int TOP_MARGIN = 6;
	private static final int RADIUS = 7;

	private static long startNanos = System.nanoTime();

	private BannerRenderer() {}

	public static void restart() {
		startNanos = System.nanoTime();
	}

	/** 0 = fully hidden above the screen, 1 = fully visible. */
	private static double progress() {
		double t = (System.nanoTime() - startNanos) / 1_000_000_000.0;
		double cycle = SLIDE_IN + HOLD + SLIDE_OUT + PAUSE_BETWEEN;
		t = t % cycle;

		if (t < SLIDE_IN) return easeOutCubic(t / SLIDE_IN);
		t -= SLIDE_IN;
		if (t < HOLD) return 1.0;
		t -= HOLD;
		if (t < SLIDE_OUT) return 1.0 - easeInCubic(t / SLIDE_OUT);
		return 0.0;
	}

	private static double easeOutCubic(double x) { return 1 - Math.pow(1 - x, 3); }
	private static double easeInCubic(double x) { return x * x * x; }

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		double p = progress();
		if (p <= 0.001) return;

		Minecraft mc = Minecraft.getInstance();
		Font font = mc.font;

		// Build the text: bold white name, grey divider, pink handle.
		MutableComponent text = Component.literal(NAME).withStyle(ChatFormatting.BOLD, ChatFormatting.WHITE)
			.append(Component.literal("  |  ").withStyle(ChatFormatting.GRAY))
			.append(Component.literal(INSTAGRAM).withStyle(ChatFormatting.LIGHT_PURPLE));

		int textWidth = font.width(text);
		int width = textWidth + PAD_X * 2;
		int screenW = mc.getWindow().getGuiScaledWidth();

		int x = (screenW - width) / 2;
		int hiddenY = -HEIGHT - 6;
		int shownY = TOP_MARGIN;
		int y = (int) Math.round(hiddenY + (shownY - hiddenY) * p);

		float alpha = (float) Math.min(1.0, p * 1.6); // fade in a little faster than the slide

		// 1) Soft glow / shadow around the strip (fake blur halo)
		for (int i = 5; i >= 1; i--) {
			int a = (int) (10 * alpha);
			fillRounded(g, x - i, y - i, width + i * 2, HEIGHT + i * 2, RADIUS + i, argb(a, 0, 0, 0));
		}

		// 2) Frosted body: dark translucent base
		fillRounded(g, x, y, width, HEIGHT, RADIUS, argb((int) (150 * alpha), 18, 16, 28));

		// 3) Frost layers: stacked light veils from top (bright) to bottom (soft)
		int veilTop = y + 1;
		int veilH = HEIGHT - 2;
		for (int i = 0; i < veilH; i++) {
			float k = 1f - (i / (float) veilH);
			int a = (int) ((10 + 38 * k * k) * alpha);
			int inset = insetForRow(i + 1, HEIGHT, RADIUS);
			g.fill(x + inset, veilTop + i, x + width - inset, veilTop + i + 1, argb(a, 255, 255, 255));
		}

		// 4) Glass border (top highlight stronger)
		outlineRounded(g, x, y, width, HEIGHT, RADIUS, argb((int) (90 * alpha), 255, 255, 255));
		g.fill(x + RADIUS, y, x + width - RADIUS, y + 1, argb((int) (170 * alpha), 255, 255, 255));

		// 5) Instagram-colour accent line along the bottom edge
		int accentY = y + HEIGHT - 2;
		int accentX1 = x + RADIUS;
		int accentX2 = x + width - RADIUS;
		int span = Math.max(1, accentX2 - accentX1);
		for (int px = 0; px < span; px++) {
			float f = px / (float) span;
			g.fill(accentX1 + px, accentY, accentX1 + px + 1, accentY + 1, instagramGradient(f, (int) (230 * alpha)));
		}

		// 6) Text
		int textY = y + (HEIGHT - font.lineHeight) / 2;
		int textAlpha = Math.max(5, (int) (255 * alpha));
		g.text(font, text, x + PAD_X, textY, argb(textAlpha, 255, 255, 255), true);
	}

	// ---------------------------------------------------------------- helpers

	private static int argb(int a, int r, int g, int b) {
		a = Math.max(0, Math.min(255, a));
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	/** Purple -> pink -> orange -> yellow (Instagram-style). */
	private static int instagramGradient(float f, int alpha) {
		int[][] stops = {
			{131, 58, 180},  // purple
			{225, 48, 108},  // pink
			{253, 120, 40},  // orange
			{252, 175, 69}   // yellow
		};
		float scaled = f * (stops.length - 1);
		int i = Math.min(stops.length - 2, (int) scaled);
		float t = scaled - i;
		int r = (int) (stops[i][0] + (stops[i + 1][0] - stops[i][0]) * t);
		int gr = (int) (stops[i][1] + (stops[i + 1][1] - stops[i][1]) * t);
		int b = (int) (stops[i][2] + (stops[i + 1][2] - stops[i][2]) * t);
		return argb(alpha, r, gr, b);
	}

	/** Horizontal inset of a row so that the rectangle has rounded corners. */
	private static int insetForRow(int row, int height, int radius) {
		int distFromEdge = Math.min(row, height - 1 - row);
		if (distFromEdge >= radius) return 0;
		double dy = radius - distFromEdge - 0.5;
		double dx = Math.sqrt(Math.max(0, radius * radius - dy * dy));
		return (int) Math.round(radius - dx);
	}

	private static void fillRounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
		for (int row = 0; row < h; row++) {
			int inset = insetForRow(row, h, r);
			g.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
		}
	}

	private static void outlineRounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
		for (int row = 0; row < h; row++) {
			int inset = insetForRow(row, h, r);
			int nextInset = (row + 1 < h) ? insetForRow(row + 1, h, r) : inset;
			int prevInset = (row > 0) ? insetForRow(row - 1, h, r) : inset;
			// left & right pixels
			g.fill(x + inset, y + row, x + inset + 1, y + row + 1, color);
			g.fill(x + w - inset - 1, y + row, x + w - inset, y + row + 1, color);
			// fill the gap on steep corner rows so the curve looks continuous
			int gap = Math.max(0, Math.max(prevInset, nextInset) - inset);
			if (gap > 1 && (row < r || row >= h - r)) {
				g.fill(x + inset, y + row, x + inset + gap, y + row + 1, color);
				g.fill(x + w - inset - gap, y + row, x + w - inset, y + row + 1, color);
			}
		}
	}
}
