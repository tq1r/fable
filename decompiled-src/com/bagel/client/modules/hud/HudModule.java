package com.bagel.client.modules.hud;

import com.bagel.client.BagelClient;
import com.bagel.client.gui.HudEditor;
import com.bagel.client.module.Category;
import com.bagel.client.module.Module;
import com.bagel.client.module.settings.CheckboxSetting;
import com.bagel.client.module.settings.SliderSetting;

public abstract class HudModule extends Module {
   protected int lastRenderX = 0;
   protected int lastRenderY = 0;
   protected int lastRenderW = 0;
   protected int lastRenderH = 0;
   public final CheckboxSetting customPos = new CheckboxSetting("Custom Position", "Manually set X/Y position instead of auto-stacking.", false);
   public final SliderSetting posX = new SliderSetting("X", "Horizontal position.", 4.0, 0.0, 3000.0, 1.0, "");
   public final SliderSetting posY = new SliderSetting("Y", "Vertical position.", 4.0, 0.0, 2000.0, 1.0, "");

   public HudModule(String name, String description) {
      super(name, description, Category.HUD);
      this.addSetting(this.customPos);
      this.addSetting(this.posX);
      this.addSetting(this.posY);
   }

   protected int claimHudSpace(HudLayout.Anchor anchor, int height) {
      int[] editPos = HudEditor.getCustomPosition(this.getName());
      if (editPos != null) {
         this.lastRenderX = editPos[0];
         this.lastRenderY = editPos[1];
         this.posX.setValue(editPos[0]);
         this.posY.setValue(editPos[1]);
         this.customPos.setChecked(true);
         return editPos[1];
      } else if (this.customPos.isChecked()) {
         this.lastRenderX = (int)this.posX.getValue();
         this.lastRenderY = (int)this.posY.getValue();
         return this.lastRenderY;
      } else {
         this.lastRenderX = anchor != HudLayout.Anchor.TOP_LEFT && anchor != HudLayout.Anchor.BOTTOM_LEFT && anchor != HudLayout.Anchor.TOP_CENTER
            ? BagelClient.MC.method_22683().method_4486() - 4
            : 4;
         int y;
         this.lastRenderY = y = HudLayout.claim(anchor, height);
         return y;
      }
   }

   protected int[] resolvePosition(int defaultX, int defaultY) {
      int[] editPos = HudEditor.getCustomPosition(this.getName());
      if (editPos != null) {
         this.lastRenderX = editPos[0];
         this.lastRenderY = editPos[1];
      } else if (this.customPos.isChecked()) {
         this.lastRenderX = (int)this.posX.getValue();
         this.lastRenderY = (int)this.posY.getValue();
      } else {
         this.lastRenderX = defaultX;
         this.lastRenderY = defaultY;
      }

      return new int[]{this.lastRenderX, this.lastRenderY};
   }

   protected void registerBounds(int x, int y, int w, int h) {
      this.lastRenderX = x;
      this.lastRenderY = y;
      this.lastRenderW = w;
      this.lastRenderH = h;
      HudEditor.registerBounds(this, x, y, w, h);
   }

   public int getLastRenderX() {
      return this.lastRenderX;
   }

   public int getLastRenderY() {
      return this.lastRenderY;
   }
}
