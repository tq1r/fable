package com.bagel.client.modules.hud;

import com.bagel.client.BagelClient;
import com.bagel.client.event.GuiRenderListener;
import com.bagel.client.gui.HudEditor;
import com.bagel.client.module.settings.SliderSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;

public final class Radar extends HudModule implements GuiRenderListener {
   private final SliderSetting range = new SliderSetting("Range", "Detection radius in blocks.", 64.0, 16.0, 256.0, 16.0, " blocks");
   private final SliderSetting size = new SliderSetting("Size", "Radar diameter in pixels.", 60.0, 40.0, 120.0, 10.0, "px");
   private static final int RADAR_BG = -434891754;
   private static final int RADAR_BORDER = -14013904;
   private static final int PLAYER_DOT = -5723984;
   private static final int OTHER_DOT = -11870592;
   private static final int DIR_TEXT = -9934736;
   private static final int CONE_COLOR = 816359600;

   public Radar() {
      super("Radar", "Circular minimap showing nearby players.");
      this.addSetting(this.range);
      this.addSetting(this.size);
      BagelClient.EVENTS.add(GuiRenderListener.class, this);
   }

   @Override
   public void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null && BagelClient.MC.field_1687 != null) {
         if (!BagelClient.isDebugHudOpen()) {
            DrawContext ctx = event.context;
            int radarSize = (int)this.size.getValue();
            int radius = radarSize / 2;
            int detectionRange = (int)this.range.getValue();
            int[] _pos = this.resolvePosition(4 + radius + 4, HudLayout.claim(HudLayout.Anchor.TOP_LEFT, radarSize + 16) + radius + 8);
            int cx = _pos[0];
            int cy = _pos[1];

            for (int r = radius; r > 0; r--) {
               this.drawCircle(ctx, cx, cy, r, -434891754);
            }

            this.drawCircle(ctx, cx, cy, radius, -14013904);
            this.drawCircle(ctx, cx, cy, radius - 1, -14013904);
            ctx.method_51433(BagelClient.MC.field_1772, "N", cx - 2, cy - radius - 8, -9934736, false);
            ctx.method_51433(BagelClient.MC.field_1772, "S", cx - 2, cy + radius + 2, -9934736, false);
            ctx.method_51433(BagelClient.MC.field_1772, "E", cx + radius + 2, cy - 3, -9934736, false);
            ctx.method_51433(BagelClient.MC.field_1772, "W", cx - radius - 6, cy - 3, -9934736, false);
            float yaw = BagelClient.MC.field_1724.method_36454();
            this.drawCone(ctx, cx, cy, radius, yaw);
            ctx.method_25294(cx - 2, cy - 2, cx + 2, cy + 2, -5723984);
            int nearby = 0;
            double px = BagelClient.MC.field_1724.method_23317();
            double pz = BagelClient.MC.field_1724.method_23321();
            float yawRad = (float)Math.toRadians(yaw);

            for (PlayerEntity other : BagelClient.MC.field_1687.method_18456()) {
               double dz;
               double dx;
               if (other != BagelClient.MC.field_1724
                  && other.method_5805()
                  && !(Math.sqrt((dx = other.method_23317() - px) * dx + (dz = other.method_23321() - pz) * dz) > detectionRange)) {
                  nearby++;
                  double cosYaw = Math.cos(-yawRad);
                  double sinYaw;
                  double rotX = dx * cosYaw - dz * (sinYaw = Math.sin(-yawRad));
                  double scale;
                  double radarX = rotX * (scale = (double)radius / detectionRange);
                  double radarZ;
                  double radarDist = Math.sqrt(radarX * radarX + (radarZ = (dx * sinYaw + dz * cosYaw) * scale) * radarZ);
                  if (radarDist > radius - 3) {
                     radarX = radarX / radarDist * (radius - 3);
                     radarZ = radarZ / radarDist * (radius - 3);
                  }

                  int dotX = cx + (int)radarX;
                  int dotY = cy + (int)radarZ;
                  ctx.method_25294(dotX - 1, dotY - 1, dotX + 1, dotY + 1, -11870592);
               }
            }

            String label = "RADAR  " + nearby + " nearby";
            ctx.method_51433(BagelClient.MC.field_1772, label, cx - BagelClient.MC.field_1772.method_1727(label) / 2, cy - radius - 18, -9934736, false);
            HudEditor.registerBounds(this, cx - radius - 4, cy - radius - 18, radarSize + 8, radarSize + 24);
         }
      }
   }

   private void drawCircle(DrawContext ctx, int cx, int cy, int radius, int color) {
      for (int y = -radius; y <= radius; y++) {
         int halfWidth = (int)Math.sqrt(radius * radius - y * y);
         ctx.method_25294(cx - halfWidth, cy + y, cx + halfWidth + 1, cy + y + 1, color);
      }
   }

   private void drawCone(DrawContext ctx, int cx, int cy, int radius, float yaw) {
      float coneHalfAngle = (float)Math.toRadians(30.0);
      float yawRad = (float)Math.toRadians(yaw);
      float leftAngle = yawRad - coneHalfAngle;
      float rightAngle = yawRad + coneHalfAngle;
      int x1 = cx;
      int y1 = cy;
      int x2 = cx + (int)(Math.sin(-leftAngle) * radius);
      int y2 = cy + (int)(Math.cos(-leftAngle) * radius);
      int x3 = cx + (int)(Math.sin(-rightAngle) * radius);
      int y3 = cy + (int)(Math.cos(-rightAngle) * radius);
      this.fillTriangle(ctx, x1, y1, x2, y2, x3, y3, 816359600);
   }

   private void fillTriangle(DrawContext ctx, int x1, int y1, int x2, int y2, int x3, int y3, int color) {
      int minX = Math.min(Math.min(x1, x2), x3);
      int maxX = Math.max(Math.max(x1, x2), x3);
      int minY = Math.min(Math.min(y1, y2), y3);
      int maxY = Math.max(Math.max(y1, y2), y3);
      int area = (x2 - x1) * (y3 - y1) - (x3 - x1) * (y2 - y1);
      if (area != 0) {
         for (int py = minY; py <= maxY; py++) {
            for (int px = minX; px <= maxX; px++) {
               int w1 = (x2 - px) * (y3 - py) - (x3 - px) * (y2 - py);
               int w2 = (x3 - px) * (y1 - py) - (x1 - px) * (y3 - py);
               int w3 = (x1 - px) * (y2 - py) - (x2 - px) * (y1 - py);
               if (w1 >= 0 && w2 >= 0 && w3 >= 0 || w1 <= 0 && w2 <= 0 && w3 <= 0) {
                  ctx.method_25294(px, py, px + 1, py + 1, color);
               }
            }
         }
      }
   }
}
