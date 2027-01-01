package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;

public final class NoVignette extends Module {
   public NoVignette() {
      super("No Vignette", "Removes the dark vignette overlay around screen edges.", Category.VISUAL);
   }

   public static boolean shouldCancelVignette() {
      NoVignette m = (NoVignette)BagelClient.MODULES.getByName("NoVignette");
      return m != null && m.isEnabled();
   }
}
