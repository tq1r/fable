package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import dev.fable.client.module.settings.CheckboxSetting;
import dev.fable.client.module.settings.CycleSetting;
import dev.fable.client.toast.Toast;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;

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
      if (FableClient.MC.player != null) {
         BlockPos pos = this.resolveTargetPos();
         if (pos == null) {
            if (this.notify.isChecked() && FableClient.TOASTS != null) {
               FableClient.TOASTS.add(Toast.detected("Coord Snapper", "No target block in crosshair"));
            }
         } else {
            String text = this.formatCoords(pos.getX(), pos.getY(), pos.getZ());

            try {
               FableClient.MC.keyboard.setClipboard(text);
            } catch (Exception exception) {
               FableClient.LOGGER.warn("[CoordSnapper] Failed to set clipboard", exception);
            }

            if (this.notify.isChecked() && FableClient.TOASTS != null) {
               FableClient.TOASTS.add(Toast.activated("Copied", text));
            }
         }
      }
   }

   private BlockPos resolveTargetPos() {
      if (this.target.isSelected("Player")) {
         return FableClient.MC.player.getBlockPos();
      } else {
         return FableClient.MC.crosshairTarget instanceof BlockHitResult blockHit && blockHit.getType() == Type.BLOCK
            ? blockHit.getBlockPos()
            : FableClient.MC.player.getBlockPos();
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
