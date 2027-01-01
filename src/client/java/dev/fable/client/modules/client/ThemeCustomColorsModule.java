/*
 * ThemeCustomColorsModule — always-on module exposing three ColorSettings
 * (Custom Accent / Custom Primary / Custom Background) that override the
 * active theme palette. toggle()/onKeyDown() are no-ops so the module can't
 * be turned off or keybound. applyOverrides() pushes the current ColorSetting
 * values to ThemeManager and triggers a ClickGui theme reload.
 */
package dev.fable.client.modules.client;

import dev.fable.client.gui.ClickGui;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.ColorSetting;
import dev.fable.client.theme.ThemeManager;

public final class ThemeCustomColorsModule extends Module {
	// 0xFF000000 (solid black) = "no override" sentinel.
	private static final int NO_OVERRIDE = 0xFF000000;

	private final ColorSetting customAccent = new ColorSetting(
			"Custom Accent", "Override the active theme's accent color. Solid black = use preset.", NO_OVERRIDE);
	private final ColorSetting customPrimary = new ColorSetting(
			"Custom Primary", "Override the active theme's primary color. Solid black = use preset.", NO_OVERRIDE);
	private final ColorSetting customBackground = new ColorSetting(
			"Custom Background", "Override the active theme's deep background color. Solid black = use preset.", NO_OVERRIDE);

	public ThemeCustomColorsModule() {
		super("Custom Colors", "Override the active theme's accent, primary, and background colors.",
				Category.THEME);
		this.addSetting(this.customAccent);
		this.addSetting(this.customPrimary);
		this.addSetting(this.customBackground);
		// Always-on. setEnabledSilently triggers onEnable -> applyOverrides.
		this.setEnabledSilently(true);
	}

	@Override
	public void toggle() {
		// No-op — always on.
	}

	@Override
	public void onKeyDown() {
		// No-op.
	}

	@Override
	public void setEnabled(boolean on) {
		// Always-on: ignore "off".
		if (on && !this.isEnabled()) {
			this.setEnabledSilently(true);
		}
	}

	@Override
	public void setEnabledSilently(boolean on) {
		// Always-on: ignore "off" (e.g. from Config.load).
		if (on && !this.isEnabled()) {
			super.setEnabledSilently(true);
		}
	}

	@Override
	protected void onEnable() {
		this.applyOverrides();
	}

	@Override
	protected void onDisable() {
		// No-op.
	}

	/**
	 * Pushes the current ColorSetting values to ThemeManager and reloads the
	 * ClickGui palette. Called on enable and after Config.load restores the
	 * saved ColorSetting values.
	 */
	public void applyOverrides() {
		ThemeManager.setCustomAccent(this.customAccent.getColor() != NO_OVERRIDE ? this.customAccent.getColor() : -1);
		ThemeManager.setCustomPrimary(this.customPrimary.getColor() != NO_OVERRIDE ? this.customPrimary.getColor() : -1);
		ThemeManager.setCustomBackground(this.customBackground.getColor() != NO_OVERRIDE ? this.customBackground.getColor() : -1);
		ClickGui.reloadTheme();
	}

	public int getCustomAccentArgb() {
		return this.customAccent.getColor();
	}

	public int getCustomPrimaryArgb() {
		return this.customPrimary.getColor();
	}

	public int getCustomBackgroundArgb() {
		return this.customBackground.getColor();
	}
}
