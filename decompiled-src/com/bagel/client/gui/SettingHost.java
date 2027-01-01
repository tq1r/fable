package com.bagel.client.gui;

import com.bagel.client.module.settings.ColorSetting;

public interface SettingHost {
   boolean isColorPickerOpenFor(ColorSetting var1);

   void openColorPicker(ColorSetting var1);

   void closeColorPicker();
}
