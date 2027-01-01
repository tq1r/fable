package dev.fable.client.toast;

/**
 * Toast — tone enum + factory methods (ported from the old Aspirin client).
 *
 * Tone layout (monochrome by design — brightness + glyph carry meaning):
 *   ACTIVATED   → label="Module", glyph=✔, color=paper,     pitch=1.5
 *   DEACTIVATED → label="Module", glyph=✖, color=gray,      pitch=0.8
 *   FOUND       → label="Find",   glyph=◆, color=bright,    pitch=1.15
 *   DETECTED    → label="Staff",  glyph=⚠, color=mid-paper, pitch=1.15
 *   POPPED      → label="Totem",  glyph=✚, color=max-white, pitch=0.9
 */
public final class Toast {
	public static final int ACCENT_SILVER = 0xFFC7C2B5;  // warm mid-light gray
	public static final int ACCENT_BLUE   = 0xFFA9A496;  // warm mid gray (License)
	public static final int ACCENT_RED    = 0xFFFFFFFF;  // mono "alarm" = max brightness
	public static final int ACCENT_GREEN  = 0xFFEDE9DE;  // mono "ok" = paper
	public static final int ACCENT_EMBER  = 0xFFF2EEE3;  // mono ember = paper highlight

	public final String title;
	public final String subtitle;
	public final int accent;
	public final Tone tone;
	public final long created = System.currentTimeMillis();

	// Timing: 200ms slide-in, 2500ms hold, 200ms fade-out
	public static final long SLIDE_IN  = 200L;
	public static final long HOLD      = 2500L;
	public static final long FADE_OUT  = 200L;
	public static final long TOTAL_LIFETIME = SLIDE_IN + HOLD + FADE_OUT;

	public enum Tone {
		ACTIVATED  (0xFFEDE9DE, 1.50f, "Module", "\u2714"),
		DEACTIVATED(0xFF8E887C, 0.80f, "Module", "\u2716"),
		FOUND      (ACCENT_EMBER, 1.15f, "Find",   "\u25c6"),
		DETECTED   (0xFFCFC9BA, 1.15f, "Staff",  "\u26a0"),
		POPPED     (0xFFFFFFFF, 0.90f, "Totem",  "\u271a"),
		INFO       (ACCENT_SILVER, 1.00f, "",       ""),
		LICENSE    (ACCENT_BLUE,   1.00f, "License", "\u2139");

		public final int color;
		public final float pitch;
		public final String label;
		public final String glyph;

		Tone(int color, float pitch, String label, String glyph) {
			this.color = color;
			this.pitch = pitch;
			this.label = label;
			this.glyph = glyph;
		}
	}

	public Toast(String title, String subtitle, Tone tone) {
		this.title = title;
		this.subtitle = subtitle;
		this.tone = tone;
		this.accent = tone.color;
	}
	public Toast(String title, String subtitle, int accent) {
		this.title = title;
		this.subtitle = subtitle;
		this.accent = accent;
		this.tone = Tone.INFO;
	}
	public Toast(String title, String subtitle) { this(title, subtitle, ACCENT_SILVER); }

	public boolean isExpired(long now) { return now - created > TOTAL_LIFETIME; }

	public static Toast activated(String moduleName) {
		return new Toast(Tone.ACTIVATED.label, moduleName, Tone.ACTIVATED);
	}
	public static Toast activated(String title, String subtitle) {
		return new Toast(title, subtitle, Tone.ACTIVATED);
	}
	public static Toast deactivated(String moduleName) {
		return new Toast(Tone.DEACTIVATED.label, moduleName, Tone.DEACTIVATED);
	}
	public static Toast found(String title, String subtitle) {
		return new Toast(title, subtitle, Tone.FOUND);
	}
	public static Toast detected(String title, String subtitle) {
		return new Toast(Tone.DETECTED.label, title + " " + subtitle, Tone.DETECTED);
	}
	public static Toast popped(String playerName) {
		return new Toast(Tone.POPPED.label, playerName, Tone.POPPED);
	}
}
