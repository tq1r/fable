package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;

public final class NoVignette extends Module {
   public NoVignette() {
      super("No Vignette", "Removes the dark vignette overlay around screen edges.", Category.VISUAL);
   }

   public static boolean shouldCancelVignette() {
      NoVignette m = (NoVignette)FableClient.MODULES.getByName("NoVignette");
      return m != null && m.isEnabled();
   }
}
