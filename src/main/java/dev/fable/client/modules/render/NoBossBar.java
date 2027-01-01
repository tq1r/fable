package dev.fable.client.modules.render;

import dev.fable.client.module.Category;
import dev.fable.client.module.Module;

public final class NoBossBar extends Module {
   public NoBossBar() {
      super("No Boss Bar", "Hides the boss bar overlay (wither, dragon, etc.).", Category.VISUAL);
   }
}
