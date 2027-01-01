package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;

public final class HealthTags extends Module {
   public HealthTags() {
      super("Health Tags", "Shows entity health as a number above their name tag. Zero packets — render only.", Category.ESP);
   }

   public static boolean shouldShowHealth() {
      HealthTags m = (HealthTags)FableClient.MODULES.getByName("HealthTags");
      return m != null && m.isEnabled();
   }
}
