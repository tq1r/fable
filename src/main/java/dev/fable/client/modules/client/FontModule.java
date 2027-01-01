package dev.fable.client.modules.client;

import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.util.FontManager;

public final class FontModule extends Module {
   public final CycleSetting font = new CycleSetting("Font", "Which font to use for Fable Client UI text.", new String[]{"Minecraft", "Monocraft"}, 0);

   public FontModule() {
      super("Font", "Switch the Fable Client UI font.", Category.THEME);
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
