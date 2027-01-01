package com.bagel.client.modules.hud;

import com.bagel.client.BagelClient;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.CycleSetting;
import com.bagel.client.toast.Toast;
import net.minecraft.class_2338;
import net.minecraft.class_3965;
import net.minecraft.class_239.class_240;

public final class CoordSnapper extends HudModule {
   private final CycleSetting format = new CycleSetting("Format", "Clipboard format for the copied coordinates.", new String[]{"X Y Z", "JSON", "Command"}, 0);
   private final CycleSetting target = new CycleSetting("Target", "Which coordinates to copy.", new String[]{"Looked-at Block", "Player"}, 0);
   private final CheckboxSetting notify = new CheckboxSetting("Notify", "Show a toast when coordinates are copied.", true);

   public CoordSnapper() {
      super("Coord Snapper", "Copies the looked-at block or player coordinates to clipboard.");
      this.addSetting(this.format);
      this.addSetting(this.target);
      this.addSetting(this.notify);
      this.setDefaultKeybind(184);
   }

   @Override
   public void onKeyDown() {
      this.copyCoords();
   }

   @Override
   public void toggle() {
      this.copyCoords();
   }

   private void copyCoords() {
      if (BagelClient.MC.field_1724 != null) {
         class_2338 pos = this.resolveTargetPos();
         if (pos == null) {
            if (this.notify.isChecked() && BagelClient.TOASTS != null) {
               BagelClient.TOASTS.add(Toast.detected("Coord Snapper", "No target block in crosshair"));
            }
         } else {
            String text = this.formatCoords(pos.method_10263(), pos.method_10264(), pos.method_10260());

            try {
               BagelClient.MC.field_1774.method_1455(text);
            } catch (Exception exception) {
               BagelClient.LOGGER.warn("[CoordSnapper] Failed to set clipboard", exception);
            }

            if (this.notify.isChecked() && BagelClient.TOASTS != null) {
               BagelClient.TOASTS.add(Toast.activated("Copied", text));
            }
         }
      }
   }

   private class_2338 resolveTargetPos() {
      if (this.target.isSelected("Player")) {
         return BagelClient.MC.field_1724.method_24515();
      } else {
         return BagelClient.MC.field_1765 instanceof class_3965 blockHit && blockHit.method_17783() == class_240.field_1332
            ? blockHit.method_17777()
            : BagelClient.MC.field_1724.method_24515();
      }
   }

   private String formatCoords(int x, int y, int z) {
      String mode = this.format.getSelected();
      if ("JSON".equals(mode)) {
         return "{\"x\":" + x + ",\"y\":" + y + ",\"z\":" + z + "}";
      } else {
         return "Command".equals(mode) ? "/tp " + x + " " + y + " " + z : x + " " + y + " " + z;
      }
   }
}
