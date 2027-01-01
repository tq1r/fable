package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;

public final class NoHurtCam extends Module {
   public NoHurtCam() {
      super("No Hurt Cam", "Removes the camera shake when you take damage.", Category.VISUAL);
   }

   public static boolean shouldCancelHurtCam() {
      NoHurtCam m = (NoHurtCam)FableClient.MODULES.getByName("NoHurtCam");
      return m != null && m.isEnabled();
   }
}
