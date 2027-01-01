package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;

public final class HealthTags extends Module {
   public HealthTags() {
      super("Health Tags", "Shows entity health as a number above their name tag. Zero packets — render only.", Category.ESP);
   }

   public static boolean shouldShowHealth() {
      HealthTags m = (HealthTags)BagelClient.MODULES.getByName("HealthTags");
      return m != null && m.isEnabled();
   }
}
