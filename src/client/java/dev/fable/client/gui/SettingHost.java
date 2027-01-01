package dev.fable.client.gui;

import dev.fable.client.module.settings.ColorSetting;

/**
 * Host for the {@link SettingRenderer} — provides the per-panel color picker
 * state. Implemented by {@link SettingsPanel} (the floating settings panel).
 */
public interface SettingHost {
	boolean isColorPickerOpenFor(ColorSetting setting);
	void openColorPicker(ColorSetting setting);
	void closeColorPicker();
}
