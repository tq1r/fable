/*
 * Fable Client — shared drawing helpers for the ClickGUI.
 *
 * Everything here is procedural (no external assets besides the baked
 * textures under assets/fable/textures/gui/). Alpha is baked into colors
 * by callers via ColorUtil.withAlpha.
 */
package dev.fable.client.gui;

import dev.fable.client.util.ColorUtil;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class UiKit {
	private UiKit() {
	}

	// ------------------------------------------------------------- textures

	/** Draw texture cover-cropped into the (x,y,w,h) box. */
	public static void drawCover(GuiGraphics ctx, Identifier id, int x, int y, int w, int h, int texW, int texH) {
		float scale = Math.max((float) w / (float) texW, (float) h / (float) texH);
		int srcW = Math.max(1, Math.round(w / scale));
		int srcH = Math.max(1, Math.round(h / scale));
		int u = (texW - srcW) / 2;
		int v = (texH - srcH) / 2;
		ctx.blit(RenderPipelines.GUI_TEXTURED, id, x, y, (float) u, (float) v, w, h, texW, texH);
	}

	/** Draw a whole texture stretched into the box. */
	public static void drawStretch(GuiGraphics ctx, Identifier id, int x, int y, int w, int h, int texW, int texH) {
		ctx.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0.0f, 0.0f, w, h, texW, texH);
	}

	// ---------------------------------------------------------------- brand

	/**
	 * Fable tablet emblem: a round, scored tablet. Outer ring in {@code ring},
	 * face translucent, score line across the middle, subtle top highlight.
	 */
	public static void drawEmblem(GuiGraphics ctx, int cx, int cy, int r, int ring, double alpha) {
		int face = ColorUtil.withAlpha(0xFFE9E4D8, alpha * 0.16);
		ClickGui.fillRoundedRect(ctx, cx - r, cy - r, r * 2, r * 2, r, face);
		ClickGui.strokeRoundedRect(ctx, cx - r, cy - r, r * 2, r * 2, r, ColorUtil.withAlpha(ring, alpha));
		// Inner ring
		int ir = Math.max(2, r - Math.max(3, r / 6));
		ClickGui.strokeRoundedRect(ctx, cx - ir, cy - ir, ir * 2, ir * 2, ir, ColorUtil.withAlpha(ring, alpha * 0.55));
		// Score line across the middle (the groove on a real tablet).
		int half = Math.max(4, (int) (r * 0.72));
		ctx.fill(cx - half, cy - 1, cx + half, cy + 1, ColorUtil.withAlpha(ring, alpha * 0.9));
		// Highlight arc (top-left) — two short strokes.
		ctx.fill(cx - r + r / 3, cy - r + 2, cx - r / 3, cy - r + 3, ColorUtil.withAlpha(0xFFFFFFFF, alpha * 0.5));
	}

	// -------------------------------------------------------------- starfield

	private static final int STAR_COUNT = 140;
	private static final float[] STAR_X = new float[STAR_COUNT];
	private static final float[] STAR_Y = new float[STAR_COUNT];
	private static final float[] STAR_R = new float[STAR_COUNT];
	private static final float[] STAR_PHASE = new float[STAR_COUNT];
	private static final float[] STAR_SPEED = new float[STAR_COUNT];

	static {
		java.util.Random rand = new java.util.Random(20261207L);
		for (int i = 0; i < STAR_COUNT; i++) {
			STAR_X[i] = rand.nextFloat();
			STAR_Y[i] = rand.nextFloat();
			STAR_R[i] = rand.nextFloat() < 0.82f ? 1.0f : 2.0f;
			STAR_PHASE[i] = rand.nextFloat() * (float) (Math.PI * 2.0);
			STAR_SPEED[i] = 0.6f + rand.nextFloat() * 1.4f;
		}
	}

	/** Twinkling stars over the (already dark) backdrop. */
	public static void drawStarfield(GuiGraphics ctx, int width, int height, double timeMs, int argb, double alphaMul) {
		long t = (long) timeMs;
		for (int i = 0; i < STAR_COUNT; i++) {
			double tw = 0.45 + 0.55 * Math.sin(t / 620.0 * STAR_SPEED[i] + STAR_PHASE[i]);
			double a = tw * alphaMul;
			if (a <= 0.04) continue;
			int x = (int) (STAR_X[i] * width);
			int y = (int) (STAR_Y[i] * height);
			int s = (int) STAR_R[i];
			ctx.fill(x, y, x + s, y + s, ColorUtil.withAlpha(argb, a));
		}
	}

	// ------------------------------------------------------------- geometry

	/** 1px Bresenham line — thin but crisp on dark backdrops. */
	public static void line(GuiGraphics ctx, int x0, int y0, int x1, int y1, int color) {
		int dx = Math.abs(x1 - x0);
		int sx = x0 < x1 ? 1 : -1;
		int dy = -Math.abs(y1 - y0);
		int sy = y0 < y1 ? 1 : -1;
		int err = dx + dy;
		int x = x0, y = y0;
		while (true) {
			ctx.fill(x, y, x + 1, y + 1, color);
			if (x == x1 && y == y1) break;
			int e2 = 2 * err;
			if (e2 >= dy) { err += dy; x += sx; }
			if (e2 <= dx) { err += dx; y += sy; }
		}
	}

	/** Scanline polygon fill (convex or concave). */
	public static void fillPolygon(GuiGraphics ctx, double[] xs, double[] ys, int color) {
		if (xs.length < 3) return;
		double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
		for (double y : ys) {
			minY = Math.min(minY, y);
			maxY = Math.max(maxY, y);
		}
		int y0 = (int) Math.floor(minY), y1 = (int) Math.ceil(maxY);
		double[] intersections = new double[xs.length * 2];
		for (int y = y0; y <= y1; y++) {
			int count = 0;
			double yc = y + 0.5;
			for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
				double yi = ys[i], yj = ys[j];
				if ((yi <= yc && yj > yc) || (yj <= yc && yi > yc)) {
					double xi = xs[i], xj = xs[j];
					intersections[count++] = xi + (yc - yi) * (xj - xi) / (yj - yi);
				}
			}
			if (count < 2) continue;
			Arrays.sort(intersections, 0, count);
			for (int k = 0; k + 1 < count; k += 2) {
				int xStart = (int) Math.ceil(intersections[k] - 0.5);
				int xEnd = (int) Math.floor(intersections[k + 1] - 0.5);
				if (xEnd >= xStart) {
					ctx.fill(xStart, y, xEnd + 1, y + 1, color);
				}
			}
		}
	}

	/** Polygon outline via Bresenham edges. */
	public static void strokePolygon(GuiGraphics ctx, double[] xs, double[] ys, int color) {
		for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
			line(ctx, (int) xs[j], (int) ys[j], (int) xs[i], (int) ys[i], color);
		}
	}

	/** Linear interpolate two ARGB colors. */
	public static int lerpColor(int a, int b, double t) {
		t = Math.max(0.0, Math.min(1.0, t));
		int aa = (a >>> 24) & 0xFF, ar = (a >>> 16) & 0xFF, ag = (a >>> 8) & 0xFF, ab = a & 0xFF;
		int ba = (b >>> 24) & 0xFF, br = (b >>> 16) & 0xFF, bg = (b >>> 8) & 0xFF, bb = b & 0xFF;
		int r = (int) Math.round(ar + (br - ar) * t);
		int g = (int) Math.round(ag + (bg - ag) * t);
		int bl = (int) Math.round(ab + (bb - ab) * t);
		int al = (int) Math.round(aa + (ba - aa) * t);
		return (al << 24) | (r << 16) | (g << 8) | bl;
	}

	// ------------------------------------------------------------ formatting

	public static String fmtDurationShort(long ms) {
		long totalMin = ms / 60000L;
		long hours = totalMin / 60L;
		long minutes = totalMin % 60L;
		if (hours > 0) {
			return hours + "h " + String.format("%02dm", minutes);
		}
		return minutes + "m";
	}

	public static String fmtDistance(double cm) {
		double km = cm / 100000.0;
		if (km >= 1.0) {
			return String.format("%.1f km", km);
		}
		return (long) (cm / 100.0) + " m";
	}

	public static String fmtInt(long n) {
		String s = Long.toString(n);
		StringBuilder out = new StringBuilder(s.length() + s.length() / 3);
		int count = 0;
		for (int i = s.length() - 1; i >= 0; i--) {
			out.append(s.charAt(i));
			if (++count % 3 == 0 && i > 0) out.append(',');
		}
		return out.reverse().toString();
	}

	/** "today" / "yesterday" / "3d ago" / "Dec 2" for older timestamps. */
	public static String fmtAgo(long epochMs) {
		long diff = System.currentTimeMillis() - epochMs;
		if (diff < 0) return "today";
		long days = diff / 86400000L;
		if (days == 0) return "today";
		if (days == 1) return "yesterday";
		if (days < 30) return days + "d ago";
		java.time.LocalDate d = java.time.Instant.ofEpochMilli(epochMs)
				.atZone(java.time.ZoneId.systemDefault()).toLocalDate();
		return d.format(java.time.format.DateTimeFormatter.ofPattern("MMM d"));
	}

	// ---------------------------------------------------------- text utils

	/** Draw text with a uniform scale centered on (centerX, y). */
	public static void textScaled(GuiGraphics ctx, String text, int centerX, int y, float scale, int color, boolean shadow) {
		var matrices = ctx.pose();
		matrices.pushMatrix();
		matrices.translate((float) centerX, (float) y);
		matrices.scale(scale, scale);
		int tw = Minecraft.getInstance().font.width(text);
		ctx.drawString(Minecraft.getInstance().font, text, -tw / 2, 0, color, shadow);
		matrices.popMatrix();
	}

	/** Truncate with trailing ".." to fit maxPx. */
	public static String ellipsize(String text, int maxPx) {
		var tr = Minecraft.getInstance().font;
		if (tr.width(text) <= maxPx) return text;
		String ell = "..";
		int ellW = tr.width(ell);
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < text.length(); i++) {
			if (tr.width(sb.toString() + text.charAt(i)) + ellW > maxPx) break;
			sb.append(text.charAt(i));
		}
		return sb.toString() + ell;
	}
}
