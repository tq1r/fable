package com.bagel.client.modules.render;

import com.bagel.client.module.Category;
import com.bagel.client.module.Module;

public final class NoBossBar extends Module {
   public NoBossBar() {
      super("No Boss Bar", "Hides the boss bar overlay (wither, dragon, etc.).", Category.VISUAL);
   }
}
