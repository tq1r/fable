package dev.fable.client.modules.render;

import dev.fable.client.module.Category;
import dev.fable.client.module.Module;
import dev.fable.client.util.NameSanitizer;

public final class NameHider extends Module {
   public NameHider() {
      super("Name Hider", "Hides other players' nametags, replacing them with '***'.", Category.ESP);
   }

   @Override
   protected void onEnable() {
      NameSanitizer.setHideOthers(true);
   }

   @Override
   protected void onDisable() {
      NameSanitizer.setHideOthers(false);
   }
}
