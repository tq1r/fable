package dev.fable.client.util;

import dev.fable.client.FableClient;
import java.io.InputStream;

/**
 * Font preference registry (ported from the old Aspirin client). Tracks the
 * user's font choice; ClickGUI text rendering uses Minecraft's built-in
 * font either way in this build, exactly as in the source — the setting
 * records the preference and the bundled Monocraft TTF is verified loadable.
 */
public final class FontManager {

	private static String currentFont = "Minecraft";
	private static boolean monocraftLoaded = false;

	private FontManager() {
	}

	public static String getCurrentFont() {
		return currentFont;
	}

	public static void setFont(String fontName) {
		currentFont = fontName;
		if ("Monocraft".equals(fontName) && !monocraftLoaded) {
			loadMonocraft();
		}
		FableClient.LOGGER.info("[Font] Switched to: {}", fontName);
	}

	private static void loadMonocraft() {
		try {
			InputStream in = FontManager.class.getResourceAsStream(
					"/assets/fable/fonts/Monocraft.ttf");
			if (in != null) {
				byte[] data = in.readAllBytes();
				in.close();
				monocraftLoaded = true;
				FableClient.LOGGER.info("[Font] Monocraft loaded ({} bytes)", data.length);
			} else {
				FableClient.LOGGER.warn("[Font] Monocraft.ttf missing from classpath");
			}
		} catch (Exception e) {
			FableClient.LOGGER.error("[Font] Failed to load Monocraft", e);
		}
	}
}
