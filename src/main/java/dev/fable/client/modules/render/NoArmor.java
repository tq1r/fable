package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;

public final class NoArmor extends Module {
   public NoArmor() {
      super("No Armor", "Hides other players' armor rendering.", Category.VISUAL);
   }

   public static boolean shouldHideArmor() {
      NoArmor m = (NoArmor)FableClient.MODULES.getByName("NoArmor");
      return m != null && m.isEnabled();
   }
}
