package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;

public final class NoParticles extends Module {
   public NoParticles() {
      super("No Particles", "Disables all particle effects for cleaner visuals and better FPS.", Category.VISUAL);
   }

   public static boolean shouldCancelParticles() {
      NoParticles m = (NoParticles)BagelClient.MODULES.getByName("NoParticles");
      return m != null && m.isEnabled();
   }
}
