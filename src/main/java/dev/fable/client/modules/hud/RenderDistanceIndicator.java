package dev.fable.client.modules.hud;

import dev.fable.client.FableClient;
import dev.fable.client.event.GuiRenderListener;
import dev.fable.client.gui.HudEditor;
import net.minecraft.client.gui.DrawContext;

public final class RenderDistanceIndicator extends HudModule {
   public RenderDistanceIndicator() {
      super("Render Dist", "Shows current render distance and coverage area.");
      FableClient.EVENTS.add(GuiRenderListener.class, this::onGuiRender);
   }

   private void onGuiRender(GuiRenderListener.GuiRenderEvent event) {
      if (this.isEnabled() && FableClient.MC.player != null) {
         int rd = (Integer)FableClient.MC.options.getViewDistance().getValue();
         int diameter = rd * 2 * 16;
         DrawContext ctx = event.context;
         int[] _pos = this.resolvePosition(4, HudLayout.claim(HudLayout.Anchor.BOTTOM_LEFT, 12));
         int x = _pos[0];
         int y = _pos[1];
         ctx.fill(x - 2, y - 2, x + 100, y + 22, -871230956);
         ctx.drawText(FableClient.MC.textRenderer, "RD: " + rd + " chunks", x + 2, y + 2, -1710619, false);
         ctx.drawText(FableClient.MC.textRenderer, diameter + " blocks", x + 2, y + 12, -9934736, false);
         HudEditor.registerBounds(this, x - 2, y - 2, 104, 24);
      }
   }
}
