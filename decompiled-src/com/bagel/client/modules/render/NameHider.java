package com.bagel.client.modules.render;

import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.util.NameSanitizer;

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
