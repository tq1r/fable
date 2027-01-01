package dev.fable.client.toast;

import dev.fable.client.FableClient;
import dev.fable.client.util.ColorUtil;
import dev.fable.client.util.NameSanitizer;
import dev.fable.client.util.SoundManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;

/**
 * ToastManager — stacked notification cards (top-center by default).
 *
 * Layout:
 *   ┌──────────────────────────────────────────────────┐
 *   │ [icon] seg1(white)  seg2(accent)  seg3(tone)    │
 *   │ ─────────────────────────────────── progress bar │
 *   └──────────────────────────────────────────────────┘
 *
 * Height 20px, corner radius 6px, dark fill + translucent white outline.
 * Icon: 12x12 rounded square at (x+10, y+4), tone color at 18% opacity,
 * glyph centered. Text: 3 segments on one line at y+6 with 4px gaps.
 * Width: 28 + seg1W + 4 + seg2W + 4 + seg3W + 10 (min 120).
 * Animation: 200ms slide-in (smoothstep), 2500ms hold, 200ms fade-out.
 */
public final class ToastManager {
	private static final int MAX_TOASTS = 5;
	// Dimensions
	private static final int HEIGHT = 20;
	private static final int CORNER_RADIUS = 6;
	private static final int ICON_SIZE = 12;
	private static final int ICON_X = 10;
	private static final int ICON_Y = 4;
	private static final int ICON_RADIUS = 3;
	private static final int TEXT_X = 28;  // ICON_X + ICON_SIZE + 6
	private static final int TEXT_Y = 6;
	private static final int TEXT_GAP = 4;
	private static final int RIGHT_PAD = 10;
	private static final int SLIDE_OFFSET = 8;

	// Theme colors
	private static final int COLOR_BG      = 0xD9151518;  // near-black @ 85%
	private static final int COLOR_OUTLINE = 0x4DFFFFFF;  // white @ 30%
	private static final int COLOR_WHITE   = 0xFFFFFFFF;  // seg1 text color
	private static final int COLOR_MUTED   = 0xFFA8A8B0;  // fallback for empty segments

	public enum Placement { TOP_CENTER, BOTTOM_CENTER, TOP_RIGHT, BOTTOM_RIGHT }

	private final List<Toast> toasts = new ArrayList<>();
	private final Map<String, Long> lastChimeMs = new HashMap<>();
	private Placement placement = Placement.TOP_CENTER;
	private boolean soundEnabled = true;
	private float volume = 0.5f;
	private boolean progressBar = true;

	// Smoothed Y positions per toast (for exponential stacking animation)
	private final Map<Toast, Float> smoothedY = new HashMap<>();
	private long lastFrameTime = 0;

	public void setPlacement(Placement p) { this.placement = p; }
	public Placement getPlacement() { return this.placement; }
	public void setSoundEnabled(boolean v) { this.soundEnabled = v; }
	public boolean isSoundEnabled() { return this.soundEnabled; }
	public void setVolume(float v) { this.volume = Math.max(0f, Math.min(1f, v)); }
	public float getVolume() { return this.volume; }
	public void setProgressBar(boolean v) { this.progressBar = v; }
	public boolean isProgressBar() { return this.progressBar; }

	public void add(Toast toast) {
		// Coalescing: replace existing toast with same title+subtitle
		String key = toastKey(toast);
		for (int i = 0; i < toasts.size(); i++) {
			Toast existing = toasts.get(i);
			if (toastKey(existing).equals(key) && !existing.isExpired(System.currentTimeMillis())) {
				toasts.set(i, toast);
				maybeChime(toast);
				return;
			}
		}
		if (toasts.size() >= MAX_TOASTS) toasts.remove(0);
		toasts.add(toast);
		maybeChime(toast);
	}

	public void clear() { toasts.clear(); lastChimeMs.clear(); smoothedY.clear(); }

	public void update() {
		long now = System.currentTimeMillis();
		toasts.removeIf(t -> t.isExpired(now));
		if (lastChimeMs.size() > 64) {
			lastChimeMs.values().removeIf(ts -> now - ts > 100L);
		}
		// Clean up smoothed Y for removed toasts
		smoothedY.keySet().removeIf(t -> !toasts.contains(t));
	}

	private static String toastKey(Toast t) {
		return (t.title == null ? "" : t.title) + "\u0000" + (t.subtitle == null ? "" : t.subtitle);
	}

	private void maybeChime(Toast toast) {
		if (!soundEnabled || volume <= 0.0f) return;
		if (toast.tone == null) return;
		long now = System.currentTimeMillis();
		String key = toastKey(toast);
		Long last = lastChimeMs.get(key);
		if (last != null && now - last < 100L) return;
		lastChimeMs.put(key, now);
		float pitch = Math.max(0.5f, Math.min(2.0f, toast.tone.pitch));
		SoundManager.get().playNotify(pitch);
	}

	// === Smoothstep animation ===

	private static float smoothstep(float t) {
		return t * t * (3.0f - 2.0f * t);
	}

	private static float getProgress(long age) {
		if (age >= Toast.SLIDE_IN + Toast.HOLD) {
			// Fade out phase
			float t = (float) (age - Toast.SLIDE_IN - Toast.HOLD) / (float) Toast.FADE_OUT;
			return 1.0f - smoothstep(Math.max(0.0f, Math.min(1.0f, t)));
		}
		// Slide in phase
		float t = (float) age / (float) Toast.SLIDE_IN;
		return smoothstep(Math.max(0.0f, Math.min(1.0f, t)));
	}

	private static float getAlpha(long age) {
		float progress = getProgress(age);
		if (age >= Toast.SLIDE_IN + Toast.HOLD) {
			// Fade out — use inverse smoothstep for ease-out
			return progress * progress * (3.0f - 2.0f * progress);
		}
		// Slide in — use cubic ease-in-out for premium feel
		float inv = 1.0f - progress;
		return 1.0f - inv * inv * inv;
	}

	public void render(GuiGraphics context) {
		if (toasts.isEmpty()) return;

		int screenWidth = FableClient.MC.getWindow().getGuiScaledWidth();
		int screenHeight = FableClient.MC.getWindow().getGuiScaledHeight();
		long now = System.currentTimeMillis();

		// Frame-rate independent smoothing (exponential approach)
		long frameDelta = lastFrameTime == 0 ? 16 : Math.min(50, now - lastFrameTime);
		lastFrameTime = now;
		float smoothFactor = 1.0f - (float) Math.exp(-frameDelta / 55.0);

		boolean isBottom = placement == Placement.BOTTOM_CENTER || placement == Placement.BOTTOM_RIGHT;
		boolean isCenter = placement == Placement.TOP_CENTER || placement == Placement.BOTTOM_CENTER;
		boolean isRight = placement == Placement.TOP_RIGHT || placement == Placement.BOTTOM_RIGHT;

		// Target Y positions for each toast (stacked)
		float targetY = 0;
		int visibleCount = 0;

		for (int i = 0; i < toasts.size(); i++) {
			Toast toast = toasts.get(i);
			long age = now - toast.created;
			float alpha = getAlpha(age);

			if (alpha <= 0.02f) continue;
			visibleCount++;
			if (visibleCount > MAX_TOASTS) {
				// Force-fade excess toasts
				continue;
			}

			// === Calculate toast width ===
			String seg1 = NameSanitizer.sanitize(toast.title != null ? toast.title : "");
			String seg2 = NameSanitizer.sanitize(toast.subtitle != null ? toast.subtitle : "");
			String seg3 = toast.tone != null ? toast.tone.name() : "";

			int seg1W = FableClient.MC.font.width(seg1);
			int seg2W = FableClient.MC.font.width(seg2);
			int seg3W = seg3.isEmpty() ? 0 : FableClient.MC.font.width(seg3);

			// Width = 28 (left padding + icon) + seg1W + 4 + seg2W + 4 + seg3W + 10 (right padding)
			int toastW = TEXT_X + seg1W + TEXT_GAP + seg2W + (seg3.isEmpty() ? 0 : TEXT_GAP + seg3W) + RIGHT_PAD;
			toastW = Math.max(120, toastW);  // minimum width

			// === Slide offset (8px) ===
			float progress = getProgress(age);
			float slideOffset = (1.0f - progress) * SLIDE_OFFSET;

			// === X position ===
			int x;
			if (isCenter) {
				x = (screenWidth - toastW) / 2;
			} else if (isRight) {
				x = screenWidth - 6 - toastW + (int) slideOffset;
			} else {
				x = 6 - (int) slideOffset;
			}

			// === Y position (with exponential smoothing) ===
			float baseY;
			if (isBottom) {
				baseY = screenHeight - 6 - HEIGHT - targetY;
			} else {
				baseY = 6 + targetY;
			}
			// Exponential smoothing
			Float prevY = smoothedY.get(toast);
			float actualY;
			if (prevY == null) {
				actualY = baseY;
			} else {
				actualY = prevY + (baseY - prevY) * smoothFactor;
			}
			smoothedY.put(toast, actualY);
			int y = Math.round(actualY);

			targetY += HEIGHT + 4;  // 4px gap between toasts

			// === Render ===
			renderToast(context, toast, x, y, toastW, alpha, age, seg1, seg2, seg3, seg1W, seg2W, seg3W);
		}
	}

	private void renderToast(GuiGraphics ctx, Toast toast, int x, int y, int w,
                             float alpha, long age,
                             String seg1, String seg2, String seg3,
                             int seg1W, int seg2W, int seg3W) {
		int toneColor = toast.tone != null ? toast.tone.color : COLOR_MUTED;

		// === Background: dark fill + white outline ===
		fillRoundedRect(ctx, x, y, w, HEIGHT, CORNER_RADIUS, ColorUtil.withAlpha(COLOR_BG, alpha));
		strokeRoundedRect(ctx, x, y, w, HEIGHT, CORNER_RADIUS, ColorUtil.withAlpha(COLOR_OUTLINE, alpha));

		// === Icon: 12x12 rounded square at (x+10, y+4) ===
		String glyph = toast.tone != null ? toast.tone.glyph : "";
		if (!glyph.isEmpty()) {
			int iconX = x + ICON_X;
			int iconY = y + ICON_Y;
			// Icon background: tone.color at 18% opacity
			fillRoundedRect(ctx, iconX, iconY, ICON_SIZE, ICON_SIZE, ICON_RADIUS,
					ColorUtil.withAlpha(toneColor, alpha * 0.18f));
			// Glyph centered in the icon box
			int glyphW = FableClient.MC.font.width(glyph);
			int glyphX = iconX + (ICON_SIZE - glyphW + 1) / 2;
			int glyphY = iconY + (ICON_SIZE - 8) / 2 + 1;
			ctx.drawString(FableClient.MC.font, glyph, glyphX, glyphY,
					ColorUtil.withAlpha(toneColor, alpha), false);
		}

		// === Text: 3 segments on one line at y+6 ===
		int textX = x + TEXT_X;
		int textY = y + TEXT_Y;

		// Seg1 (white): title
		if (!seg1.isEmpty()) {
			ctx.drawString(FableClient.MC.font, seg1, textX, textY,
					ColorUtil.withAlpha(COLOR_WHITE, alpha), false);
			textX += seg1W + TEXT_GAP;
		}

		// Seg2 (accent/theme color): subtitle
		if (!seg2.isEmpty()) {
			ctx.drawString(FableClient.MC.font, seg2, textX, textY,
					ColorUtil.withAlpha(toast.accent, alpha), false);
			textX += seg2W + TEXT_GAP;
		}

		// Seg3 (tone color): tone.name()
		if (!seg3.isEmpty()) {
			ctx.drawString(FableClient.MC.font, seg3, textX, textY,
					ColorUtil.withAlpha(toneColor, alpha), false);
		}

		// === Progress bar: y+18, 1px, tone.color@85% ===
		if (progressBar && age < Toast.SLIDE_IN + Toast.HOLD) {
			long elapsed = age;
			long total = Toast.SLIDE_IN + Toast.HOLD;
			float progress = 1.0f - Math.min(1.0f, (float) elapsed / (float) total);
			if (progress > 0.0f) {
				int barW = w - 12;  // 6px left + 6px right padding
				int barX = x + 6;
				int barY = y + HEIGHT - 2;
				int filledW = (int) (barW * progress);
				ctx.fill(barX, barY, barX + filledW, barY + 1,
						ColorUtil.withAlpha(toneColor, alpha * 0.85f));
			}
		}
	}

	// === Rounded rect helpers ===

	private static void fillRoundedRect(GuiGraphics ctx, int x, int y, int w, int h, int r, int color) {
		for (int row = 0; row < h; row++) {
			int xStart = x, xEnd = x + w;
			if (row < r) {
				int inset = r - row;
				xStart = x + inset; xEnd = x + w - inset;
			}
			if (row >= h - r) {
				int inset = row - (h - r) + 1;
				xStart = x + inset; xEnd = x + w - inset;
			}
			ctx.fill(xStart, y + row, xEnd, y + row + 1, color);
		}
	}

	private static void strokeRoundedRect(GuiGraphics ctx, int x, int y, int w, int h, int r, int color) {
		// Top edge
		ctx.fill(x + r, y, x + w - r, y + 1, color);
		// Bottom edge
		ctx.fill(x + r, y + h - 1, x + w - r, y + h, color);
		// Left edge
		ctx.fill(x, y + r, x + 1, y + h - r, color);
		// Right edge
		ctx.fill(x + w - 1, y + r, x + w, y + h - r, color);
		// Corners — draw small arcs as pixel steps
		for (int i = 0; i < r; i++) {
			int inset = r - i;
			// Top-left
			ctx.fill(x + inset, y + i, x + inset + 1, y + i + 1, color);
			// Top-right
			ctx.fill(x + w - inset - 1, y + i, x + w - inset, y + i + 1, color);
			// Bottom-left
			ctx.fill(x + inset, y + h - i - 1, x + inset + 1, y + h - i, color);
			// Bottom-right
			ctx.fill(x + w - i - 1, y + h - inset - 1, x + w - i, y + h - inset, color);
		}
	}
}
