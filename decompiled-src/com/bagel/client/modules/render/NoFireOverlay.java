package com.bagel.client.modules.render;

import com.bagel.client.module.Category;
import com.bagel.client.module.Module;

public final class NoFireOverlay extends Module {
   public NoFireOverlay() {
      super("No Fire Overlay", "Removes the fire screen overlay when standing in fire or lava.", Category.VISUAL);
   }
}
