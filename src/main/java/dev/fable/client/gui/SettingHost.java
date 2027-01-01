package dev.fable.client.gui;

import dev.fable.client.module.settings.ColorSetting;

public interface SettingHost {
   boolean isColorPickerOpenFor(ColorSetting var1);

   void openColorPicker(ColorSetting var1);

   void closeColorPicker();
}
