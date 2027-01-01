package dev.fable.client.modules.render;

import dev.fable.client.FableClient;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.module.Category;
import dev.fable.client.module.Module;

public final class NoWeather extends Module {
   public NoWeather() {
      super("No Weather", "Clear skies - hides rain and thunder (visual only).", Category.VISUAL);
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled()
         && FableClient.MC.world != null
         && (FableClient.MC.world.getRainGradient(1.0F) > 0.0F || FableClient.MC.world.getThunderGradient(1.0F) > 0.0F)) {
         FableClient.MC.world.setRainGradient(0.0F);
         FableClient.MC.world.setThunderGradient(0.0F);
      }
   }
}
