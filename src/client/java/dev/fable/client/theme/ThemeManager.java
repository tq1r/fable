package dev.fable.client.theme;

import dev.fable.client.FableClient;

public final class ThemeManager {
	private static Theme activeTheme = Theme.fable();
	private static String activeThemeId = "fable";
	private static int customPrimary = -1;
	private static int customAccent = -1;
	private static int customBackground = -1;

	private ThemeManager() {
	}

	public static Theme getActiveTheme() {
		return activeTheme;
	}

	public static String getActiveThemeId() {
		return activeThemeId;
	}

	public static int getPrimary() {
		return customPrimary >= 0 ? customPrimary : ThemeManager.activeTheme.primary;
	}

	public static int getSecondary() {
		return ThemeManager.activeTheme.secondary;
	}

	public static int getAccent() {
		return customAccent >= 0 ? customAccent : ThemeManager.activeTheme.accent;
	}

	public static int getAccentDark() {
		return ThemeManager.activeTheme.accentDark;
	}

	public static int getBackground() {
		return customBackground >= 0 ? customBackground : ThemeManager.activeTheme.background;
	}

	public static int getPanel() {
		return ThemeManager.activeTheme.panel;
	}

	public static int getPanelHover() {
		return ThemeManager.activeTheme.panelHover;
	}

	public static int getBorder() {
		return ThemeManager.activeTheme.border;
	}

	public static int getText() {
		return ThemeManager.activeTheme.text;
	}

	public static int getTextMuted() {
		return ThemeManager.activeTheme.textMuted;
	}

	public static int getEnabledColor() {
		return ThemeManager.activeTheme.enabled;
	}

	public static int getDisabledColor() {
		return ThemeManager.activeTheme.disabled;
	}

	public static int getWarning() {
		return ThemeManager.activeTheme.warning;
	}

	public static int getError() {
		return ThemeManager.activeTheme.error;
	}

	public static int getCustomPrimary() {
		return customPrimary;
	}

	public static int getCustomAccent() {
		return customAccent;
	}

	public static int getCustomBackground() {
		return customBackground;
	}

	public static void setThemeById(String id) {
		Theme t = Theme.byId(id);
		if (t == null) {
			t = Theme.fable();
			id = "fable";
		}
		activeTheme = t;
		activeThemeId = id;
		customPrimary = -1;
		customAccent = -1;
		customBackground = -1;
	}

	public static void setCustomPrimary(int argb) {
		customPrimary = argb;
	}

	public static void setCustomAccent(int argb) {
		customAccent = argb;
	}

	public static void setCustomBackground(int argb) {
		customBackground = argb;
	}

	public static void clearCustomOverrides() {
		customPrimary = -1;
		customAccent = -1;
		customBackground = -1;
	}

	public static String save() {
		return activeThemeId + "|" + customPrimary + "|" + customAccent + "|" + customBackground;
	}

	public static void load(String saved) {
		if (saved == null || saved.isEmpty()) {
			ThemeManager.setThemeById("fable");
			return;
		}
		String[] parts = saved.split("\\|");
		if (parts.length == 0) {
			ThemeManager.setThemeById("fable");
			return;
		}
		ThemeManager.setThemeById(parts[0]);
		if (parts.length >= 2) {
			try {
				customPrimary = Integer.parseInt(parts[1]);
			} catch (NumberFormatException numberFormatException) {
				FableClient.LOGGER.debug("[ThemeManager] suppressed NumberFormatException", numberFormatException);
			}
		}
		if (parts.length >= 3) {
			try {
				customAccent = Integer.parseInt(parts[2]);
			} catch (NumberFormatException numberFormatException) {
				FableClient.LOGGER.debug("[ThemeManager] suppressed NumberFormatException", numberFormatException);
			}
		}
		if (parts.length >= 4) {
			try {
				customBackground = Integer.parseInt(parts[3]);
			} catch (NumberFormatException numberFormatException) {
				FableClient.LOGGER.debug("[ThemeManager] suppressed NumberFormatException", numberFormatException);
			}
		}
	}
}
