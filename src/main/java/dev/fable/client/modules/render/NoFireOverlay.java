package dev.fable.client.modules.render;

import dev.fable.client.module.Category;
import dev.fable.client.module.Module;

public final class NoFireOverlay extends Module {
   public NoFireOverlay() {
      super("No Fire Overlay", "Removes the fire screen overlay when standing in fire or lava.", Category.VISUAL);
   }
}
