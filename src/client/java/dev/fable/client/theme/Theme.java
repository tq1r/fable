package dev.fable.client.theme;

/**
 * Theme — semantic color palette definition for a UI theme.
 *
 * Ported verbatim (values included) from the old Aspirin client.
 * Switching themes changes multiple UI surfaces: background, panel,
 * border, text, accent.
 */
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

	public Theme(String id, String displayName, int primary, int secondary, int accent, int accentDark,
			   int background, int panel, int panelHover, int border, int text, int textMuted,
			   int enabled, int disabled, int warning, int error) {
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

	public static Theme fable() {
		return new Theme("fable", "Fable",
			0xFFD8D2C4, 0xFF8E887C, 0xFFF2EEE3, 0xFFB4AFA2, 0xFF161310,
			0xFF1E1B17, 0xFF26231F, 0xFF2E2A25, 0xFFEAE5DA, 0xFF9D988C,
			0xFFF2EEE3, 0xFF565249, 0xFFD5CFC0, 0xFFFFFFFF);
	}

	public static Theme ink() {
		return new Theme("ink", "Ink",
			0xFFDADDE2, 0xFF8B8E94, 0xFFFFFFFF, 0xFFB0B3B9, 0xFF101113,
			0xFF17181B, 0xFF1F2024, 0xFF25262B, 0xFFE7E8EA, 0xFF97999F,
			0xFFFFFFFF, 0xFF54565C, 0xFFC9CACE, 0xFFFFFFFF);
	}

	public static Theme ash() {
		return new Theme("ash", "Ash",
			0xFFC6C8CC, 0xFF7E8188, 0xFFE4E6E9, 0xFFA9ACB2, 0xFF17191B,
			0xFF1D1F22, 0xFF24262A, 0xFF2A2C31, 0xFFD3D5D8, 0xFF8B8E94,
			0xFFE4E6E9, 0xFF4F5157, 0xFFBEC0C5, 0xFFF5F6F8);
	}

	public static Theme paper() {
		return new Theme("paper", "Paper",
			0xFF2B2823, 0xFF736F64, 0xFF171410, 0xFF494540, 0xFFE9E5DA,
			0xFFF4F1E8, 0xFFE0DCCD, 0xFFCFC9BA, 0xFF201E1A, 0xFF6F6B60,
			0xFF171410, 0xFFBDB8AA, 0xFF57534A, 0xFF000000);
	}

	public static Theme chalk() {
		return new Theme("chalk", "Chalk",
			0xFFFFFFFF, 0xFFA8A8A8, 0xFFFFFFFF, 0xFFD0D0D0, 0xFF000000,
			0xFF0D0D0D, 0xFF161616, 0xFF2E2E2E, 0xFFFFFFFF, 0xFF9A9A9A,
			0xFFFFFFFF, 0xFF474747, 0xFFE0E0E0, 0xFFFFFFFF);
	}

	public static Theme midnight() {
		return new Theme("midnight", "Midnight",
			-5192482, -9733235, -11898971, -13743501, -16118252,
			-15460320, -14801874, -14011328, -4141864, -9733235,
			-11891058, -12566464, -2841228, -4889250);
	}

	public static Theme crimson() {
		return new Theme("crimson", "Crimson",
			-3833728, -9749187, -5746608, -9226955, -15725556,
			-14937068, -14016994, -12767955, -2768720, -8690336,
			-7443638, -12566464, -2841228, -3850176);
	}

	public static Theme ocean() {
		return new Theme("ocean", "Ocean",
			-8343344, -11505536, -12939603, -13998720, -16248806,
			-15722460, -15195602, -14667712, -4140832, -11505536,
			-12939603, -12566464, -2841228, -3840672);
	}

	public static Theme emerald() {
		return new Theme("emerald", "Emerald",
			-8335200, -11505568, -13726889, -14783681, -16249334,
			-15853552, -15326696, -14798816, -4138808, -11505568,
			-13726889, -12566464, -2841228, -3840672);
	}

	public static Theme violet() {
		return new Theme("violet", "Violet",
			-4153128, -10469269, -7643201, -10535028, -15857644,
			-15200736, -14543824, -13754816, -2768676, -10469269,
			-7643201, -12566464, -2841228, -3840672);
	}

	public static Theme mono() {
		return new Theme("mono", "Mono",
			-4144960, -10461088, -8355712, -11513776, -16119286,
			-15461356, -14803426, -14013910, -3092272, -10461088,
			-8355712, -12566464, -2841228, -3840672);
	}

	public static Theme christmas() {
		return new Theme("christmas", "Christmas",
			-2080704, -13997254, -3596256, -7662315, -16118262,
			-15722480, -15195624, -14667744, -1513240, -10452896,
			-13989062, -12566464, -2841228, -3850176);
	}

	public static Theme summer() {
		return new Theme("summer", "Summer",
			-10496, -11890512, -29696, -4694016, -15856120,
			-15198192, -14540264, -13750754, -1518160, -7702432,
			-29696, -12566464, -2841228, -3840672);
	}

	public static Theme military() {
		return new Theme("military", "Military",
			-7696272, -11509696, -9733318, -11905744, -16118776,
			-15592434, -15066092, -14407656, -5195616, -10459056,
			-9733318, -12566464, -2841228, -3840672);
	}

	public static Theme halloween() {
		return new Theme("halloween", "Halloween",
			-29696, -11917216, -38400, -4700928, -16250354,
			-15724008, -15197662, -14539730, -1523616, -9807296,
			-38400, -12566464, -2841228, -3850176);
	}

	public static Theme cyberpunk() {
		return new Theme("cyberpunk", "Cyberpunk",
			-16711681, -14024640, -65281, -7667573, -16514552,
			-16120816, -15595488, -15070160, -16711681, -12549984,
			-65281, -12566464, -2841228, -49088);
	}

	public static Theme sakura() {
		return new Theme("sakura", "Sakura",
			-4661035, -8361109, -18491, -3829856, -15857140,
			-15200236, -14542818, -13754328, -1518116, -8361109,
			-18491, -12566464, -2841228, -3840672);
	}

	public static Theme oceandeep() {
		return new Theme("oceandeep", "Ocean Deep",
			-12549984, -14663584, -15048838, -15844787, -16513008,
			-16249320, -15854558, -15458770, -6240032, -12558208,
			-15048838, -12566464, -2841228, -3840672);
	}

	public static Theme sunset() {
		return new Theme("sunset", "Sunset",
			-29630, -7651232, -38091, -3387352, -15857648,
			-15200744, -14543838, -13755346, -1521504, -7643040,
			-38091, -12566464, -2841228, -3840672);
	}

	public static Theme forest() {
		return new Theme("forest", "Forest",
			-9724342, -12756440, -11891926, -13738212, -16249850,
			-15854582, -15459314, -14800876, -4665176, -11506880,
			-11891926, -12566464, -2841228, -3840672);
	}

	public static Theme lavender() {
		return new Theme("lavender", "Lavender",
			-4677419, -10465173, -6586433, -9742456, -16119792,
			-15593958, -15068126, -14541266, -2766624, -10465173,
			-6586433, -12566464, -2841228, -3840672);
	}

	public static Theme ice() {
		return new Theme("ice", "Ice",
			-6235936, -11501408, -9718064, -12943202, -16249328,
			-15854568, -15458782, -14800848, -4136728, -11501408,
			-9718064, -12566464, -2841228, -3840672);
	}

	public static Theme darkness() {
		return new Theme("darkness", "Darkness",
			-8353648, -12564400, -10459024, -12564400, -16514044,
			-16250872, -15856114, -15198184, -7303016, -11513768,
			-10459024, -13619152, -2841228, -3840672);
	}

	public static Theme toast() {
		return new Theme("toast", "Toast",
			0xFFE0CFA8, 0xFF8A7355, 0xFFE3B75E, 0xFFA97F3C, 0xFF211A14,
			0xFF28211A, 0xFF2F271F, 0xFF3A3126, 0xFFF0E7D2, 0xFFA6987D,
			0xFFE3B75E, 0xFF5B5040, 0xFFFFD98A, 0xFFFF8A70);
	}

	public static Theme donut() {
		return new Theme("donut", "Donut",
			0xFFF0C9D4, 0xFF9A7580, 0xFFF08FA8, 0xFFB85A76, 0xFF221519,
			0xFF291A1F, 0xFF302026, 0xFF3D2A31, 0xFFF3DEE3, 0xFFAF9098,
			0xFFF08FA8, 0xFF57434A, 0xFFFFD9A0, 0xFFFF8F8F);
	}

	public static Theme purpur() {
		return new Theme("purpur", "Purpur",
			0xFFD9C2E8, 0xFF85719A, 0xFFA968C8, 0xFF6E4390, 0xFF1F1828,
			0xFF261E30, 0xFF2D2439, 0xFF3A3049, 0xFFE6DBEF, 0xFF9C8CAE,
			0xFFA968C8, 0xFF4E4360, 0xFFFFD98A, 0xFFFF8FA3);
	}

	public static Theme sand() {
		return new Theme("sand", "Sand",
			0xFFE0D3B0, 0xFF8F8674, 0xFFD6C291, 0xFF93805A, 0xFF252219,
			0xFF2C2820, 0xFF332F27, 0xFF3F3B30, 0xFFEDE6D3, 0xFF9E9582,
			0xFFD6C291, 0xFF57534A, 0xFFFFE29A, 0xFFFF9E70);
	}

	public static Theme beach() {
		return new Theme("beach", "Beach",
			0xFFBFE3E4, 0xFF6E8F92, 0xFF5FD0C5, 0xFF2E7A74, 0xFF121F24,
			0xFF18262D, 0xFF1F2D34, 0xFF2B3A42, 0xFFD9EBEA, 0xFF7E9CA0,
			0xFF5FD0C5, 0xFF3F555C, 0xFFF0D9A0, 0xFFFF9E8A);
	}

	public static Theme volcano() {
		return new Theme("volcano", "Volcano",
			0xFFF0C2A8, 0xFF9E7163, 0xFFFF6B35, 0xFFC24A1E, 0xFF1E1410,
			0xFF251914, 0xFF2D1F18, 0xFF3C2A21, 0xFFF2DED2, 0xFF9E8274,
			0xFFFF6B35, 0xFF574034, 0xFFFFC46B, 0xFFFF4E3E);
	}

	public static Theme jungle() {
		return new Theme("jungle", "Jungle",
			0xFFBDE8CB, 0xFF6E9478, 0xFF54C477, 0xFF2E7A48, 0xFF101F17,
			0xFF16241C, 0xFF1C2D23, 0xFF273B2F, 0xFFDCEFE1, 0xFF7F9E8D,
			0xFF54C477, 0xFF3D5345, 0xFFFFE29A, 0xFFFF8F7A);
	}

	public static Theme mocha() {
		return new Theme("mocha", "Mocha",
			0xFFE3C7AC, 0xFF8F7660, 0xFFC98F5F, 0xFF8A5A32, 0xFF201812,
			0xFF27201A, 0xFF2F2720, 0xFF3A3028, 0xFFEDE0D2, 0xFFA08D7E,
			0xFFC98F5F, 0xFF574A40, 0xFFFFDF9E, 0xFFFF9E7A);
	}

	public static Theme[] presets() {
		return new Theme[]{Theme.fable(), Theme.ink(), Theme.ash(), Theme.paper(), Theme.chalk(), Theme.midnight(), Theme.crimson(), Theme.ocean(), Theme.emerald(), Theme.violet(), Theme.mono(), Theme.christmas(), Theme.summer(), Theme.military(), Theme.halloween(), Theme.cyberpunk(), Theme.sakura(), Theme.oceandeep(), Theme.sunset(), Theme.forest(), Theme.lavender(), Theme.ice(), Theme.darkness(), Theme.toast(), Theme.donut(), Theme.purpur(), Theme.sand(), Theme.beach(), Theme.volcano(), Theme.jungle(), Theme.mocha()};
	}

	public static Theme byId(String id) {
		if (id == null) return null;
		for (Theme t : Theme.presets()) {
			if (!t.id.equals(id)) continue;
			return t;
		}
		return null;
	}
}
