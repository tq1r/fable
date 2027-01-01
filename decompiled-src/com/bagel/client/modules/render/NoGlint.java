package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;

public final class NoGlint extends Module {
   public NoGlint() {
      super("No Glint", "Removes the enchantment glint from items.", Category.VISUAL);
   }

   public static boolean shouldCancelGlint() {
      NoGlint m = (NoGlint)BagelClient.MODULES.getByName("NoGlint");
      return m != null && m.isEnabled();
   }
}
