package dev.fable.client.util;

import java.awt.Color;

public final class ColorUtil {
	public static final int SILVER = -5723984;
	public static final int SILVER_DARK = -9934736;
	public static final int BG = -535555050;
	public static final int BG_LIGHT = -535028704;
	public static final int TEXT = -2565924;
	public static final int TEXT_MUTED = -9934736;

	private ColorUtil() {
	}

	public static int silverSweep(double pos) {
		double t = (pos % 1.0 + 1.0) % 1.0;
		int r = (int) Math.round(104.0 + 112.0 * t);
		int g = (int) Math.round(104.0 + 112.0 * t);
		int b = (int) Math.round(112.0 + 116.0 * t);
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	public static int withAlpha(int color, double alpha) {
		int a = Math.max(0, Math.min(255, (int) (alpha * 255.0)));
		return a << 24 | color & 0xFFFFFF;
	}

	public static int rainbow(double pos, float alpha) {
		Color hsb = Color.getHSBColor((float) ((pos % 1.0 + 1.0) % 1.0), 0.6f, 1.0f);
		int a = Math.max(0, Math.min(255, (int) (alpha * 255.0f)));
		return a << 24 | hsb.getRed() << 16 | hsb.getGreen() << 8 | hsb.getBlue();
	}
}
