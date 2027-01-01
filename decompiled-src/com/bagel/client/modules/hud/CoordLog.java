package com.bagel.client.modules.hud;

import com.bagel.client.BagelClient;
import com.bagel.client.event.UpdateListener;
import com.bagel.client.module.settings.SliderSetting;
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
      BagelClient.EVENTS.add(UpdateListener.class, this::onUpdate);
   }

   private void onUpdate(UpdateListener.UpdateEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null) {
         this.tickCounter++;
         int intervalTicks = (int)(this.interval.getValue() * 20.0);
         if (this.tickCounter >= intervalTicks) {
            this.tickCounter = 0;
            int x = BagelClient.MC.field_1724.method_31477();
            int y = BagelClient.MC.field_1724.method_31478();
            int z = BagelClient.MC.field_1724.method_31479();
            String dim = BagelClient.MC.field_1687.method_27983().method_29177().toString();
            String line = Instant.now().toString() + " | " + dim + " | " + x + " " + y + " " + z + "\n";

            try {
               Path logFile = Paths.get("bagel-coords.log");
               Files.writeString(logFile, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (Exception e) {
               BagelClient.LOGGER.warn("CoordLog write failed: {}", e.getMessage());
            }
         }
      }
   }
}
