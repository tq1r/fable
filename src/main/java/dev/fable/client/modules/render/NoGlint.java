package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;

public final class NoGlint extends Module {
   public NoGlint() {
      super("No Glint", "Removes the enchantment glint from items.", Category.VISUAL);
   }

   public static boolean shouldCancelGlint() {
      NoGlint m = (NoGlint)FableClient.MODULES.getByName("NoGlint");
      return m != null && m.isEnabled();
   }
}
