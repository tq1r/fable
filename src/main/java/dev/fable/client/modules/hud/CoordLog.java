package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import dev.fable.client.event.UpdateListener;
import dev.fable.client.module.settings.SliderSetting;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

public final class CoordLog extends HudModule {
   private final SliderSetting interval = new SliderSetting("Interval", "Log coords every N seconds.", 30.0, 5.0, 120.0, 5.0, " s");
   private int tickCounter;

   public CoordLog() {
      super("Coord Log", "Logs your coordinates to a file at regular intervals.");
      this.addSetting(this.interval);
      FableClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null) {
         this.tickCounter++;
         int intervalTicks = (int)(this.interval.getValue() * 20.0);
         if (this.tickCounter >= intervalTicks) {
            this.tickCounter = 0;
            int x = FableClient.MC.player.getBlockX();
            int y = FableClient.MC.player.getBlockY();
            int z = FableClient.MC.player.getBlockZ();
            String dim = FableClient.MC.world.getRegistryKey().getValue().toString();
            String line = Instant.now().toString() + " | " + dim + " | " + x + " " + y + " " + z + "\n";

            try {
               Path logFile = Paths.get("fable-coords.log");
               Files.writeString(logFile, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (Exception e) {
               FableClient.LOGGER.warn("CoordLog write failed: {}", e.getMessage());
            }
         }
      }
   }
}
