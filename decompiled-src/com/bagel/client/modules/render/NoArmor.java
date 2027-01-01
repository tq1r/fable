package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;

public final class NoArmor extends Module {
   public NoArmor() {
      super("No Armor", "Hides other players' armor rendering.", Category.VISUAL);
   }

   public static boolean shouldHideArmor() {
      NoArmor m = (NoArmor)BagelClient.MODULES.getByName("NoArmor");
      return m != null && m.isEnabled();
   }
}
