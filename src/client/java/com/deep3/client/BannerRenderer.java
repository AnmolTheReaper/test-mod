package com.deep3.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Frosted-glass strip pinned to the top of the screen. Shows:  Anmol  |  @yoianmol
 * Click it (on any screen where the mouse cursor is free) to open the Instagram profile.
 */
public final class BannerRenderer {
	// ---- Text / link ------------------------------------------------------
	private static final String NAME = "Anmol";
	private static final String INSTAGRAM = "@yoianmol";
	private static final String LINK = "https://www.instagram.com/yoianmol/";

	// ---- Timing (seconds) -------------------------------------------------
	private static final double SLIDE_IN = 0.7;

	// ---- Layout -----------------------------------------------------------
	private static final int HEIGHT = 24;
	private static final int PAD_X = 14;
	private static final int TOP_MARGIN = 6;
	private static final int RADIUS = 7;

	private static long startNanos = System.nanoTime();
	private static long lastScreenDrawNanos = 0L;

	// Bounds of the strip as last drawn on a screen (used for click detection).
	private static int boundsX, boundsY, boundsW;
	private static boolean boundsValid = false;

	private BannerRenderer() {}

	public static void restart() {
		startNanos = System.nanoTime();
	}

	/** 0 = hidden above the screen, 1 = fully visible. Slides in once, then stays forever. */
	private static double progress() {
		double t = (System.nanoTime() - startNanos) / 1_000_000_000.0;
		if (t >= SLIDE_IN) return 1.0;
		return easeOutCubic(t / SLIDE_IN);
	}

	private static double easeOutCubic(double x) { return 1 - Math.pow(1 - x, 3); }

	// ------------------------------------------------------------ entry points

	/** In-game HUD (no mouse cursor). */
	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		// If a screen is open it draws the strip itself; don't draw it twice.
		if (System.nanoTime() - lastScreenDrawNanos < 120_000_000L) return;
		boundsValid = false;
		draw(g, -1, -1, false);
	}

	/** Any open screen (pause menu, inventory, chat, ...). */
	public static void renderOnScreen(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		lastScreenDrawNanos = System.nanoTime();
		draw(g, mouseX, mouseY, true);
	}

	/** Returns true to let the click through, false to swallow it (we handled it). */
	public static boolean allowClick(double mx, double my, int button) {
		if (button != 0 || !boundsValid) return true;
		if (inside(mx, my)) {
			openLink();
			return false;
		}
		return true;
	}

	private static boolean inside(double mx, double my) {
		return mx >= boundsX && mx < boundsX + boundsW && my >= boundsY && my < boundsY + HEIGHT;
	}

	private static void openLink() {
		try {
			String os = System.getProperty("os.name", "").toLowerCase();
			if (os.contains("win")) {
				new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", LINK).start();
			} else if (os.contains("mac")) {
				new ProcessBuilder("open", LINK).start();
			} else {
				new ProcessBuilder("xdg-open", LINK).start();
			}
		} catch (Exception ignored) {
			// If the system can't open a browser there is nothing more we can do.
		}
	}

	// ------------------------------------------------------------------ drawing

	private static void draw(GuiGraphicsExtractor g, int mouseX, int mouseY, boolean onScreen) {
		double p = progress();
		if (p <= 0.001) return;

		Minecraft mc = Minecraft.getInstance();
		Font font = mc.font;

		// Layout first (so hover can be detected before drawing).
		MutableComponent nameAndDivider = Component.literal(NAME).withStyle(ChatFormatting.BOLD, ChatFormatting.WHITE)
			.append(Component.literal("  |  ").withStyle(ChatFormatting.GRAY));
		MutableComponent handleNormal = Component.literal(INSTAGRAM).withStyle(ChatFormatting.LIGHT_PURPLE);
		int textWidth = font.width(nameAndDivider) + font.width(handleNormal);
		int width = textWidth + PAD_X * 2;
		int screenW = mc.getWindow().getGuiScaledWidth();

		int x = (screenW - width) / 2;
		int hiddenY = -HEIGHT - 6;
		int y = (int) Math.round(hiddenY + (TOP_MARGIN - hiddenY) * p);

		if (onScreen) {
			boundsX = x;
			boundsY = y;
			boundsW = width;
			boundsValid = p >= 0.99;
		}
		boolean hover = onScreen && p >= 0.99 && mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + HEIGHT;

		float alpha = (float) Math.min(1.0, p * 1.6);
		float boost = hover ? 1.6f : 1.0f;

		// 1) Soft glow / shadow (fake blur halo)
		for (int i = 5; i >= 1; i--) {
			int a = (int) (10 * alpha * (hover ? 1.5f : 1f));
			fillRounded(g, x - i, y - i, width + i * 2, HEIGHT + i * 2, RADIUS + i, argb(a, 0, 0, 0));
		}

		// 2) Frosted body
		fillRounded(g, x, y, width, HEIGHT, RADIUS, argb((int) (150 * alpha), 18, 16, 28));

		// 3) Frost veil: bright at the top, soft at the bottom
		int veilTop = y + 1;
		int veilH = HEIGHT - 2;
		for (int i = 0; i < veilH; i++) {
			float k = 1f - (i / (float) veilH);
			int a = (int) ((10 + 38 * k * k) * alpha * boost);
			int inset = insetForRow(i + 1, HEIGHT, RADIUS);
			g.fill(x + inset, veilTop + i, x + width - inset, veilTop + i + 1, argb(a, 255, 255, 255));
		}

		// 4) Glass border
		outlineRounded(g, x, y, width, HEIGHT, RADIUS, argb((int) ((hover ? 150 : 90) * alpha), 255, 255, 255));
		g.fill(x + RADIUS, y, x + width - RADIUS, y + 1, argb((int) (170 * alpha), 255, 255, 255));

		// 5) Instagram-colour accent line
		int accentY = y + HEIGHT - 2;
		int accentX1 = x + RADIUS;
		int accentX2 = x + width - RADIUS;
		int span = Math.max(1, accentX2 - accentX1);
		for (int px = 0; px < span; px++) {
			float f = px / (float) span;
			g.fill(accentX1 + px, accentY, accentX1 + px + 1, accentY + 1, instagramGradient(f, (int) (230 * alpha)));
		}

		// 6) Text (handle gets underlined + brighter while hovered)
		MutableComponent handle = hover
			? Component.literal(INSTAGRAM).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.UNDERLINE)
			: handleNormal;
		MutableComponent text = nameAndDivider.copy().append(handle);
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
			{131, 58, 180},
			{225, 48, 108},
			{253, 120, 40},
			{252, 175, 69}
		};
		float scaled = f * (stops.length - 1);
		int i = Math.min(stops.length - 2, (int) scaled);
		float t = scaled - i;
		int r = (int) (stops[i][0] + (stops[i + 1][0] - stops[i][0]) * t);
		int gr = (int) (stops[i][1] + (stops[i + 1][1] - stops[i][1]) * t);
		int b = (int) (stops[i][2] + (stops[i + 1][2] - stops[i][2]) * t);
		return argb(alpha, r, gr, b);
	}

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
			g.fill(x + inset, y + row, x + inset + 1, y + row + 1, color);
			g.fill(x + w - inset - 1, y + row, x + w - inset, y + row + 1, color);
			int gap = Math.max(0, Math.max(prevInset, nextInset) - inset);
			if (gap > 1 && (row < r || row >= h - r)) {
				g.fill(x + inset, y + row, x + inset + gap, y + row + 1, color);
				g.fill(x + w - inset - gap, y + row, x + w - inset, y + row + 1, color);
			}
		}
	}
}
