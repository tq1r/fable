package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;

public final class NoParticles extends Module {
   public NoParticles() {
      super("No Particles", "Disables all particle effects for cleaner visuals and better FPS.", Category.VISUAL);
   }

   public static boolean shouldCancelParticles() {
      NoParticles m = (NoParticles)FableClient.MODULES.getByName("NoParticles");
      return m != null && m.isEnabled();
   }
}
