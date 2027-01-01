package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;

public final class NoHurtCam extends Module {
   public NoHurtCam() {
      super("No Hurt Cam", "Removes the camera shake when you take damage.", Category.VISUAL);
   }

   public static boolean shouldCancelHurtCam() {
      NoHurtCam m = (NoHurtCam)BagelClient.MODULES.getByName("NoHurtCam");
      return m != null && m.isEnabled();
   }
}
