package com.bagel.client.modules.hud;

import com.bagel.client.BagelClient;
import com.bagel.client.event.GuiRenderListener;
import com.bagel.client.gui.HudEditor;
import net.minecraft.client.gui.DrawContext;

public final class RenderDistanceIndicator extends HudModule {
   public RenderDistanceIndicator() {
      super("Render Dist", "Shows current render distance and coverage area.");
      BagelClient.EVENTS.add(GuiRenderListener.class, this::onGuiRender);
   }

   private void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && BagelClient.MC.field_1724 != null) {
         int rd = (Integer)BagelClient.MC.field_1690.method_42503().method_41753();
         int diameter = rd * 2 * 16;
         DrawContext ctx = event.context;
         int[] _pos = this.resolvePosition(4, HudLayout.claim(HudLayout.Anchor.BOTTOM_LEFT, 12));
         int x = _pos[0];
         int y = _pos[1];
         ctx.method_25294(x - 2, y - 2, x + 100, y + 22, -871230956);
         ctx.method_51433(BagelClient.MC.field_1772, "RD: " + rd + " chunks", x + 2, y + 2, -1710619, false);
         ctx.method_51433(BagelClient.MC.field_1772, diameter + " blocks", x + 2, y + 12, -9934736, false);
         HudEditor.registerBounds(this, x - 2, y - 2, 104, 24);
      }
   }
}
