package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;

public final class NoWeather extends Module {
   public NoWeather() {
      super("No Weather", "Clear skies - hides rain and thunder (visual only).", Category.VISUAL);
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled()
         && BagelClient.MC.field_1687 != null
         && (BagelClient.MC.field_1687.method_8430(1.0F) > 0.0F || BagelClient.MC.field_1687.method_8478(1.0F) > 0.0F)) {
         BagelClient.MC.field_1687.method_8519(0.0F);
         BagelClient.MC.field_1687.method_8496(0.0F);
      }
   }
}
