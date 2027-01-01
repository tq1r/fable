package com.bagel.client.modules.client;

import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CycleSetting;
import com.bagel.client.util.FontManager;

public final class FontModule extends Module {
   public final CycleSetting font = new CycleSetting("Font", "Which font to use for Bagel Client UI text.", new String[]{"Minecraft", "Monocraft"}, 0);

   public FontModule() {
      super("Font", "Switch the Bagel Client UI font.", Category.THEME);
      this.addSetting(this.font);
      FontManager.setFont(this.font.getSelected());
   }

   @Override
   protected void onEnable() {
      FontManager.setFont(this.font.getSelected());
   }

   @Override
   protected void onDisable() {
      FontManager.setFont("Minecraft");
   }

   public void onFontChanged() {
      FontManager.setFont(this.font.getSelected());
   }
}
