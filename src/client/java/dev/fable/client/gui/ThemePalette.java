package dev.fable.client.gui;

import java.util.List;

/**
 * Aspirin theme presets (all 31, ported from the old client's Theme.java).
 * The GUI palette follows the selected preset live; default is "Aspirin".
 */
public final class ThemePalette {

	public record Palette(String id, String display, int bg, int panel, int panelHover, int line,
							int cream, int creamDim, int text, int muted, int dim) {
	}

	public static final List<Palette> PRESETS = List.of(
		new Palette("aspirin", "Aspirin", -15330544, -14804201, -14277857, -13751771, -856349, -4935774, -1382950, -6449012, -11120055),
		new Palette("ink", "Ink", -15724269, -15263717, -14737372, -14342613, -1, -5196871, -1578774, -6841953, -11250084),
		new Palette("ash", "Ash", -15263461, -14868702, -14408150, -14013391, -1775895, -5657422, -2894376, -7631212, -11579049),
		new Palette("paper", "Paper", -1448486, -724504, -2040627, -3159622, -15264752, -11975360, -14672358, -9475232, -4343638),
		new Palette("chalk", "Chalk", -16777216, -15921907, -15329770, -13750738, -1, -3092272, -1, -6645094, -12105913),
		new Palette("midnight", "Midnight", -16118252, -15460320, -14801874, -14011328, -11898971, -13743501, -4141864, -9733235, -12566464),
		new Palette("crimson", "Crimson", -15725556, -14937068, -14016994, -12767955, -5746608, -9226955, -2768720, -8690336, -12566464),
		new Palette("ocean", "Ocean", -16248806, -15722460, -15195602, -14667712, -12939603, -13998720, -4140832, -11505536, -12566464),
		new Palette("emerald", "Emerald", -16249334, -15853552, -15326696, -14798816, -13726889, -14783681, -4138808, -11505568, -12566464),
		new Palette("violet", "Violet", -15857644, -15200736, -14543824, -13754816, -7643201, -10535028, -2768676, -10469269, -12566464),
		new Palette("mono", "Mono", -16119286, -15461356, -14803426, -14013910, -8355712, -11513776, -3092272, -10461088, -12566464),
		new Palette("christmas", "Christmas", -16118262, -15722480, -15195624, -14667744, -3596256, -7662315, -1513240, -10452896, -12566464),
		new Palette("summer", "Summer", -15856120, -15198192, -14540264, -13750754, -29696, -4694016, -1518160, -7702432, -12566464),
		new Palette("military", "Military", -16118776, -15592434, -15066092, -14407656, -9733318, -11905744, -5195616, -10459056, -12566464),
		new Palette("halloween", "Halloween", -16250354, -15724008, -15197662, -14539730, -38400, -4700928, -1523616, -9807296, -12566464),
		new Palette("cyberpunk", "Cyberpunk", -16514552, -16120816, -15595488, -15070160, -65281, -7667573, -16711681, -12549984, -12566464),
		new Palette("sakura", "Sakura", -15857140, -15200236, -14542818, -13754328, -18491, -3829856, -1518116, -8361109, -12566464),
		new Palette("oceandeep", "Ocean Deep", -16513008, -16249320, -15854558, -15458770, -15048838, -15844787, -6240032, -12558208, -12566464),
		new Palette("sunset", "Sunset", -15857648, -15200744, -14543838, -13755346, -38091, -3387352, -1521504, -7643040, -12566464),
		new Palette("forest", "Forest", -16249850, -15854582, -15459314, -14800876, -11891926, -13738212, -4665176, -11506880, -12566464),
		new Palette("lavender", "Lavender", -16119792, -15593958, -15068126, -14541266, -6586433, -9742456, -2766624, -10465173, -12566464),
		new Palette("ice", "Ice", -16249328, -15854568, -15458782, -14800848, -9718064, -12943202, -4136728, -11501408, -12566464),
		new Palette("darkness", "Darkness", -16514044, -16250872, -15856114, -15198184, -10459024, -12564400, -7303016, -11513768, -13619152),
		new Palette("toast", "Toast", -14607852, -14147302, -13687009, -12963546, -1853602, -5669060, -989230, -5859203, -10792896),
		new Palette("donut", "Donut", -14543591, -14083553, -13623258, -12768719, -1011800, -4695434, -794909, -5271400, -11058358),
		new Palette("purpur", "Purpur", -14739416, -14279120, -13818823, -12963767, -5674808, -9550960, -1647633, -6517586, -11648160),
		new Palette("sand", "Sand", -14343655, -13883360, -13422809, -12633296, -2702703, -7110566, -1186093, -6384254, -11054262),
		new Palette("beach", "Beach", -15589596, -15194579, -14734028, -13944254, -10497851, -13731212, -2495510, -8479584, -12626596),
		new Palette("volcano", "Volcano", -14806000, -14345964, -13820136, -12834271, -38091, -4044258, -860462, -6389132, -11059148),
		new Palette("jungle", "Jungle", -15720681, -15326180, -14930653, -14206161, -11221897, -13731256, -2297887, -8413555, -12758203),
		new Palette("mocha", "Mocha", -14673902, -14213094, -13687008, -12963800, -3567777, -7710158, -1187630, -6255234, -11056576)
	);

	private static int currentIndex;

	private ThemePalette() {
	}

	public static Palette current() {
		return PRESETS.get(currentIndex);
	}

	public static int currentIndex() {
		return currentIndex;
	}

	public static void apply(int index) {
		if (index >= 0 && index < PRESETS.size()) {
			currentIndex = index;
		}
	}

	/** Replace the alpha channel of an ARGB color (alpha 0..255). */
	public static int withAlpha(int argb, int alpha) {
		return (argb & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
	}

	/** Linear interpolate two ARGB colors (t clamped 0..1). */
	public static int lerpColor(int a, int b, double t) {
		t = Math.max(0.0, Math.min(1.0, t));
		int aa = (a >>> 24) & 0xFF, ar = (a >>> 16) & 0xFF, ag = (a >>> 8) & 0xFF, ab = a & 0xFF;
		int ba = (b >>> 24) & 0xFF, br = (b >>> 16) & 0xFF, bg = (b >>> 8) & 0xFF, bb = b & 0xFF;
		int r = (int) Math.round(ar + (br - ar) * t);
		int g = (int) Math.round(ag + (bg - ag) * t);
		int b2 = (int) Math.round(ab + (bb - ab) * t);
		int al = (int) Math.round(aa + (ba - aa) * t);
		return (al << 24) | (r << 16) | (g << 8) | b2;
	}
}
