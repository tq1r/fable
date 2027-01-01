package com.bagel.client.theme;

public final class Theme {
   public final String id;
   public final String displayName;
   public final int primary;
   public final int secondary;
   public final int accent;
   public final int accentDark;
   public final int background;
   public final int panel;
   public final int panelHover;
   public final int border;
   public final int text;
   public final int textMuted;
   public final int enabled;
   public final int disabled;
   public final int warning;
   public final int error;

   public Theme(
      String id,
      String displayName,
      int primary,
      int secondary,
      int accent,
      int accentDark,
      int background,
      int panel,
      int panelHover,
      int border,
      int text,
      int textMuted,
      int enabled,
      int disabled,
      int warning,
      int error
   ) {
      this.id = id;
      this.displayName = displayName;
      this.primary = primary;
      this.secondary = secondary;
      this.accent = accent;
      this.accentDark = accentDark;
      this.background = background;
      this.panel = panel;
      this.panelHover = panelHover;
      this.border = border;
      this.text = text;
      this.textMuted = textMuted;
      this.enabled = enabled;
      this.disabled = disabled;
      this.warning = warning;
      this.error = error;
   }

   public static Theme bagel() {
      return new Theme(
         "bagel",
         "Bagel",
         -2768744,
         -7702432,
         -3561392,
         -7638464,
         -15068144,
         -14015976,
         -13292769,
         -12766424,
         -1518160,
         -7701659,
         -9728477,
         -11184811,
         -2841228,
         -3839138
      );
   }

   public static Theme midnight() {
      return new Theme(
         "midnight",
         "Midnight",
         -5192482,
         -9733235,
         -11898971,
         -13743501,
         -16118252,
         -15460320,
         -14801874,
         -14011328,
         -4141864,
         -9733235,
         -11891058,
         -12566464,
         -2841228,
         -4889250
      );
   }

   public static Theme crimson() {
      return new Theme(
         "crimson",
         "Crimson",
         -3833728,
         -9749187,
         -5746608,
         -9226955,
         -15725556,
         -14937068,
         -14016994,
         -12767955,
         -2768720,
         -8690336,
         -7443638,
         -12566464,
         -2841228,
         -3850176
      );
   }

   public static Theme ocean() {
      return new Theme(
         "ocean",
         "Ocean",
         -8343344,
         -11505536,
         -12939603,
         -13998720,
         -16248806,
         -15722460,
         -15195602,
         -14667712,
         -4140832,
         -11505536,
         -12939603,
         -12566464,
         -2841228,
         -3840672
      );
   }

   public static Theme emerald() {
      return new Theme(
         "emerald",
         "Emerald",
         -8335200,
         -11505568,
         -13726889,
         -14783681,
         -16249334,
         -15853552,
         -15326696,
         -14798816,
         -4138808,
         -11505568,
         -13726889,
         -12566464,
         -2841228,
         -3840672
      );
   }

   public static Theme violet() {
      return new Theme(
         "violet",
         "Violet",
         -4153128,
         -10469269,
         -7643201,
         -10535028,
         -15857644,
         -15200736,
         -14543824,
         -13754816,
         -2768676,
         -10469269,
         -7643201,
         -12566464,
         -2841228,
         -3840672
      );
   }

   public static Theme mono() {
      return new Theme(
         "mono",
         "Mono",
         -4144960,
         -10461088,
         -8355712,
         -11513776,
         -16119286,
         -15461356,
         -14803426,
         -14013910,
         -3092272,
         -10461088,
         -8355712,
         -12566464,
         -2841228,
         -3840672
      );
   }

   public static Theme christmas() {
      return new Theme(
         "christmas",
         "Christmas",
         -2080704,
         -13997254,
         -3596256,
         -7662315,
         -16118262,
         -15722480,
         -15195624,
         -14667744,
         -1513240,
         -10452896,
         -13989062,
         -12566464,
         -2841228,
         -3850176
      );
   }

   public static Theme summer() {
      return new Theme(
         "summer",
         "Summer",
         -10496,
         -11890512,
         -29696,
         -4694016,
         -15856120,
         -15198192,
         -14540264,
         -13750754,
         -1518160,
         -7702432,
         -29696,
         -12566464,
         -2841228,
         -3840672
      );
   }

   public static Theme military() {
      return new Theme(
         "military",
         "Military",
         -7696272,
         -11509696,
         -9733318,
         -11905744,
         -16118776,
         -15592434,
         -15066092,
         -14407656,
         -5195616,
         -10459056,
         -9733318,
         -12566464,
         -2841228,
         -3840672
      );
   }

   public static Theme halloween() {
      return new Theme(
         "halloween",
         "Halloween",
         -29696,
         -11917216,
         -38400,
         -4700928,
         -16250354,
         -15724008,
         -15197662,
         -14539730,
         -1523616,
         -9807296,
         -38400,
         -12566464,
         -2841228,
         -3850176
      );
   }

   public static Theme cyberpunk() {
      return new Theme(
         "cyberpunk",
         "Cyberpunk",
         -16711681,
         -14024640,
         -65281,
         -7667573,
         -16514552,
         -16120816,
         -15595488,
         -15070160,
         -16711681,
         -12549984,
         -65281,
         -12566464,
         -2841228,
         -49088
      );
   }

   public static Theme sakura() {
      return new Theme(
         "sakura",
         "Sakura",
         -4661035,
         -8361109,
         -18491,
         -3829856,
         -15857140,
         -15200236,
         -14542818,
         -13754328,
         -1518116,
         -8361109,
         -18491,
         -12566464,
         -2841228,
         -3840672
      );
   }

   public static Theme oceandeep() {
      return new Theme(
         "oceandeep",
         "Ocean Deep",
         -12549984,
         -14663584,
         -15048838,
         -15844787,
         -16513008,
         -16249320,
         -15854558,
         -15458770,
         -6240032,
         -12558208,
         -15048838,
         -12566464,
         -2841228,
         -3840672
      );
   }

   public static Theme sunset() {
      return new Theme(
         "sunset",
         "Sunset",
         -29630,
         -7651232,
         -38091,
         -3387352,
         -15857648,
         -15200744,
         -14543838,
         -13755346,
         -1521504,
         -7643040,
         -38091,
         -12566464,
         -2841228,
         -3840672
      );
   }

   public static Theme forest() {
      return new Theme(
         "forest",
         "Forest",
         -9724342,
         -12756440,
         -11891926,
         -13738212,
         -16249850,
         -15854582,
         -15459314,
         -14800876,
         -4665176,
         -11506880,
         -11891926,
         -12566464,
         -2841228,
         -3840672
      );
   }

   public static Theme lavender() {
      return new Theme(
         "lavender",
         "Lavender",
         -4677419,
         -10465173,
         -6586433,
         -9742456,
         -16119792,
         -15593958,
         -15068126,
         -14541266,
         -2766624,
         -10465173,
         -6586433,
         -12566464,
         -2841228,
         -3840672
      );
   }

   public static Theme ice() {
      return new Theme(
         "ice",
         "Ice",
         -6235936,
         -11501408,
         -9718064,
         -12943202,
         -16249328,
         -15854568,
         -15458782,
         -14800848,
         -4136728,
         -11501408,
         -9718064,
         -12566464,
         -2841228,
         -3840672
      );
   }

   public static Theme darkness() {
      return new Theme(
         "darkness",
         "Darkness",
         -8353648,
         -12564400,
         -10459024,
         -12564400,
         -16514044,
         -16250872,
         -15856114,
         -15198184,
         -7303016,
         -11513768,
         -10459024,
         -13619152,
         -2841228,
         -3840672
      );
   }

   public static Theme[] presets() {
      return new Theme[]{
         bagel(),
         midnight(),
         crimson(),
         ocean(),
         emerald(),
         violet(),
         mono(),
         christmas(),
         summer(),
         military(),
         halloween(),
         cyberpunk(),
         sakura(),
         oceandeep(),
         sunset(),
         forest(),
         lavender(),
         ice(),
         darkness()
      };
   }

   public static Theme byId(String id) {
      if (id == null) {
         return null;
      }

      for (Theme t : presets()) {
         if (t.id.equals(id)) {
            return t;
         }
      }

      return null;
   }
}
