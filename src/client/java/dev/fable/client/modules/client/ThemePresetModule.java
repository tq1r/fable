/*
 * ThemePresetModule — one Module per theme preset. Radio-button behavior:
 * toggle() always enables; enabling one preset disables all other
 * ThemePresetModule instances and applies the theme via ThemeManager +
 * ClickGui.reloadTheme(). The "active" preset can never be disabled
 * (radio-button semantics keep exactly one preset active).
 */
package dev.fable.client.modules.client;

import dev.fable.client.FableClient;
import dev.fable.client.gui.ClickGui;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.theme.Theme;
import dev.fable.client.theme.ThemeManager;

public final class ThemePresetModule extends Module {
	private final Theme preset;

	public ThemePresetModule(Theme preset) {
		super(preset.displayName, "Switch the Fable Client UI theme to " + preset.displayName + ".", Category.THEME);
		this.preset = preset;
		// All presets start disabled (Module.enabled defaults to false).
		// ModuleManager enables the Fable preset by default after registration
		// so the radio-button always has at least one active.
	}

	public Theme getPreset() {
		return this.preset;
	}

	@Override
	public void toggle() {
		// Radio-button: toggle always enables.
		this.setEnabled(true);
	}

	@Override
	public void onKeyDown() {
		// No-op — preset modules don't have keybinds.
	}

	@Override
	public void setEnabled(boolean on) {
		if (!on) {
			// Radio-button: cannot turn off the active preset. No-op.
			return;
		}
		if (this.isEnabled()) {
			// Already enabled — re-apply to be safe.
			this.applyTheme();
			if (FableClient.CONFIG != null) {
				FableClient.CONFIG.scheduleSave();
			}
			return;
		}
		// Disable other presets first (radio-button).
		if (FableClient.MODULES != null) {
			for (Module m : FableClient.MODULES.getModules()) {
				if (m instanceof ThemePresetModule && m != this && m.isEnabled()) {
					m.setEnabledSilently(false);
				}
			}
		}
		// setEnabledSilently triggers onEnable() which calls applyTheme().
		this.setEnabledSilently(true);
	}

	@Override
	protected void onEnable() {
		this.applyTheme();
	}

	@Override
	protected void onDisable() {
		// No-op — radio button keeps at least one preset active.
	}

	private void applyTheme() {
		ThemeManager.setThemeById(this.preset.id);
		ClickGui.reloadTheme();
		if (FableClient.CONFIG != null) {
			FableClient.CONFIG.scheduleSave();
		}
	}

	/**
	 * Finds the currently-active ThemePresetModule (the enabled one), or null
	 * if none is enabled.
	 */
	public static ThemePresetModule getActivePresetModule() {
		if (FableClient.MODULES == null) {
			return null;
		}
		for (Module m : FableClient.MODULES.getModules()) {
			if (m instanceof ThemePresetModule && m.isEnabled()) {
				return (ThemePresetModule) m;
			}
		}
		return null;
	}

	/**
	 * Activates the preset with the given id. Radio-button: disables any other
	 * active preset first. Safe to call before CLICK_GUI is initialized
	 * (ClickGui.reloadTheme() is a static method and tolerates a null instance).
	 */
	public static void activatePresetById(String id) {
		if (FableClient.MODULES == null || id == null) {
			return;
		}
		for (Module m : FableClient.MODULES.getModules()) {
			if (!(m instanceof ThemePresetModule)) continue;
			ThemePresetModule tpm = (ThemePresetModule) m;
			if (tpm.preset.id.equals(id)) {
				tpm.setEnabled(true);
				return;
			}
		}
	}

	/**
	 * Ensures exactly one ThemePresetModule is enabled. If 0 are enabled
	 * (e.g. fresh install or migrated config), activates the Fable preset.
	 * If &gt;1 are enabled (defensive — shouldn't happen), disables extras.
	 * Re-applies the active preset's theme to ThemeManager. Called from
	 * Config.load after all module enabled-states are restored.
	 */
	public static void normalizeActivePreset() {
		if (FableClient.MODULES == null) {
			return;
		}
		ThemePresetModule active = null;
		for (Module m : FableClient.MODULES.getModules()) {
			if (!(m instanceof ThemePresetModule)) continue;
			ThemePresetModule tpm = (ThemePresetModule) m;
			if (tpm.isEnabled()) {
				if (active == null) {
					active = tpm;
				} else {
					tpm.setEnabledSilently(false);
				}
			}
		}
		if (active == null) {
			// None enabled — fall back to Fable.
			activatePresetById("fable");
		} else {
			// Re-apply the active preset's theme (in case Config.load used
			// setEnabledSilently which skipped our setEnabled override).
			active.applyTheme();
		}
	}
}
