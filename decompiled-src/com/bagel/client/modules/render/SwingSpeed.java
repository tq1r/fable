package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.SliderSetting;

public final class SwingSpeed extends Module {
   private static final String MODULE_NAME = "Swing Speed";
   private final SliderSetting duration = new SliderSetting(
      "Swing Duration", "Arm swing duration in ticks. Vanilla = 6. Higher = slower swing.", 6.0, 1.0, 60.0, 1.0, " ticks"
   );

   public SwingSpeed() {
      super("Swing Speed", "Make the local arm swing animation slower or faster.", Category.RENDER);
      this.addSetting(this.duration);
   }

   public static int getSwingDuration() {
      Module m = BagelClient.MODULES == null ? null : BagelClient.MODULES.getByName("Swing Speed");
      return m instanceof SwingSpeed && m.isEnabled() ? (int)((SwingSpeed)m).duration.getValue() : 6;
   }
}
