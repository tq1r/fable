package com.bagel.client.modules.render;

import com.bagel.client.BagelClient;
import com.bagel.client.event.GuiRenderListener;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CycleSetting;
import com.bagel.client.module.settings.SliderSetting;

public final class Crosshair extends Module {
   private final CycleSetting style = new CycleSetting("Style", "Crosshair shape.", new String[]{"Dot", "Cross", "Circle", "None"}, 0);
   private final SliderSetting size = new SliderSetting("Size", "How big the crosshair is.", 5.0, 1.0, 20.0, 1.0, " px");
   private final SliderSetting thickness = new SliderSetting("Thickness", "Line thickness.", 2.0, 1.0, 5.0, 1.0, " px");

   public Crosshair() {
      super("Crosshair", "Custom crosshair overlay.", Category.VISUAL);
      this.addSetting(this.style);
      this.addSetting(this.size);
      this.addSetting(this.thickness);
      BagelClient.EVENTS.add(GuiRenderListener.class, this::onGuiRender);
   }

   private void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled()) {
         int cx = event.context.method_51421() / 2;
         int cy = event.context.method_51443() / 2;
         int s = (int)this.size.getValue();
         int t = (int)this.thickness.getValue();
         int color = -2565924;
         String styleSel = this.style.getSelected();
         if (styleSel.equals("Dot")) {
            event.context.method_25294(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2, color);
         } else if (styleSel.equals("Cross")) {
            event.context.method_25294(cx - s, cy - t / 2, cx + s, cy + t / 2 + 1, color);
            event.context.method_25294(cx - t / 2, cy - s, cx + t / 2 + 1, cy + s, color);
         } else if (styleSel.equals("Circle")) {
            for (int i = 0; i < 360; i += 5) {
               double rad = Math.toRadians(i);
               int px = cx + (int)(Math.cos(rad) * s);
               int py = cy + (int)(Math.sin(rad) * s);
               event.context.method_25294(px, py, px + t, py + t, color);
            }
         }
      }
   }
}
