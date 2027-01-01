package dev.fable.client.toast;

public final class Toast {
   public static final int ACCENT_SILVER = -5723984;
   public static final int ACCENT_BLUE = -9459513;
   public static final int ACCENT_RED = -3839138;
   public static final int ACCENT_GREEN = -11870592;
   public static final int ACCENT_GOLD = -3561392;
   public final String title;
   public final String subtitle;
   public final int accent;
   public final Toast.Tone tone;
   public final long created = System.currentTimeMillis();
   public static final long SLIDE_IN = 200L;
   public static final long HOLD = 2500L;
   public static final long FADE_OUT = 200L;
   public static final long TOTAL_LIFETIME = 2900L;

   public Toast(String title, String subtitle, Toast.Tone tone) {
      this.title = title;
      this.subtitle = subtitle;
      this.tone = tone;
      this.accent = tone.color;
   }

   public Toast(String title, String subtitle, int accent) {
      this.title = title;
      this.subtitle = subtitle;
      this.accent = accent;
      this.tone = Toast.Tone.INFO;
   }

   public Toast(String title, String subtitle) {
      this(title, subtitle, -5723984);
   }

   public boolean isExpired(long now) {
      return now - this.created > 2900L;
   }

   public static Toast activated(String moduleName) {
      return new Toast(Toast.Tone.ACTIVATED.label, moduleName, Toast.Tone.ACTIVATED);
   }

   public static Toast activated(String title, String subtitle) {
      return new Toast(title, subtitle, Toast.Tone.ACTIVATED);
   }

   public static Toast deactivated(String moduleName) {
      return new Toast(Toast.Tone.DEACTIVATED.label, moduleName, Toast.Tone.DEACTIVATED);
   }

   public static Toast found(String title, String subtitle) {
      return new Toast(title, subtitle, Toast.Tone.FOUND);
   }

   public static Toast detected(String title, String subtitle) {
      return new Toast(Toast.Tone.DETECTED.label, title + " " + subtitle, Toast.Tone.DETECTED);
   }

   public static Toast popped(String playerName) {
      return new Toast(Toast.Tone.POPPED.label, playerName, Toast.Tone.POPPED);
   }

   public enum Tone {
      ACTIVATED(-5711696, 1.5F, "Module", "✔"),
      DEACTIVATED(-7566190, 0.8F, "Module", "✖"),
      FOUND(-3561392, 1.15F, "Find", "◆"),
      DETECTED(-2841228, 1.15F, "Staff", "⚠"),
      POPPED(-3833728, 0.9F, "Totem", "✚"),
      INFO(-5723984, 1.0F, "", ""),
      LICENSE(-9459513, 1.0F, "License", "ℹ");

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
}
