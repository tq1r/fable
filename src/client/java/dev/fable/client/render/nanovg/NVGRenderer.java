package dev.fable.client.render.nanovg;

import dev.fable.client.gui.nano.NanoUi;

/**
 * NanoVG facade with the old Aspirin client's NVGRenderer API, delegating to
 * Fable's {@link NanoUi} (which owns the GL3 context, GL state save/restore
 * and the bundled fonts). Only the surface the ClickGUI uses is implemented.
 */
public final class NVGRenderer {
	public static final String FONT_MONOCRAFT = NanoUi.FONT_MONO;

	private static final NVGRenderer INSTANCE = new NVGRenderer();

	private NVGRenderer() {
	}

	public static NVGRenderer get() {
		if (NanoUi.get().isUnavailable() || !NanoUi.glContextAvailable()) {
			throw new IllegalStateException("NanoVG unavailable (no GL context or init failed)");
		}
		return INSTANCE;
	}

	public static boolean isAvailable() {
		try {
			NVGRenderer.get();
			return true;
		} catch (Throwable t) {
			return false;
		}
	}

	public boolean beginFrame(float width, float height, float pixelRatio) {
		if (!NanoUi.get().beginFrameInline(width, height, pixelRatio)) {
			throw new IllegalStateException("NanoVG beginFrame failed");
		}
		return true;
	}

	public void endFrame() {
		NanoUi.get().endFrame();
	}

	public void save() {
		NanoUi.get().save();
	}

	public void restore() {
		NanoUi.get().restore();
	}

	public void scale(float s) {
		NanoUi.get().scale(s, s);
	}

	public void translate(float x, float y) {
		NanoUi.get().translate(x, y);
	}

	public void alpha(float a) {
		NanoUi.get().globalAlpha(a);
	}

	public void scissor(float x, float y, float w, float h) {
		NanoUi.get().scissor(x, y, w, h);
	}

	public void rect(float x, float y, float w, float h, float radius, int argb) {
		if (radius <= 0.0f) {
			NanoUi.get().rect(x, y, w, h, argb);
		} else {
			NanoUi.get().roundedRect(x, y, w, h, radius, argb);
		}
	}

	public void rectOutline(float x, float y, float w, float h, float radius, float stroke, int argb) {
		NanoUi.get().roundedRectOutline(x, y, w, h, radius, stroke, argb);
	}

	public void glow(float x, float y, float w, float h, float radius, float spread, int argb) {
		NanoUi.get().glow(x, y, w, h, radius, spread, argb);
	}

	public void circle(float cx, float cy, float r, int argb) {
		NanoUi.get().circle(cx, cy, r, argb);
	}

	public void line(float x1, float y1, float x2, float y2, float width, int argb) {
		NanoUi.get().line(x1, y1, x2, y2, width, argb);
	}

	public float text(String str, float x, float y, float size, int argb) {
		NanoUi ui = NanoUi.get();
		ui.textLeft(NanoUi.FONT_MONO, size, x, y, str, argb);
		return ui.textWidth(NanoUi.FONT_MONO, size, str);
	}

	public float textWidth(String str, float size) {
		return NanoUi.get().textWidth(NanoUi.FONT_MONO, size, str);
	}

	public static int withAlpha(int argb, int alpha) {
		int a = Math.max(0, Math.min(255, alpha));
		return a << 24 | argb & 0xFFFFFF;
	}

	public static int withAlphaF(int argb, float alpha) {
		return NVGRenderer.withAlpha(argb, (int) (alpha * 255.0f));
	}
}
